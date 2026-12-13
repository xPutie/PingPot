package com.simflow.sms.engine

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.SmsManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.simflow.sms.MainActivity
import com.simflow.sms.model.CampaignProgress
import com.simflow.sms.model.ContactItem
import com.simflow.sms.model.ContactSendStatus
import com.simflow.sms.model.DelayMode
import com.simflow.sms.model.SendConfig
import com.simflow.sms.model.SimRoutingMode
import com.simflow.sms.model.SimSlotInfo
import com.simflow.sms.model.SmsLogEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

data class SmsItemOutcome(
    val contactId: String,
    val status: ContactSendStatus,
    val logEntry: SmsLogEntry
)

class SmsSenderForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "simflow_sms_campaign"
        const val NOTIFICATION_ID = 2026
        const val ACTION_START = "com.simflow.sms.action.START_CAMPAIGN"
        const val ACTION_PAUSE = "com.simflow.sms.action.PAUSE_CAMPAIGN"
        const val ACTION_RESUME = "com.simflow.sms.action.RESUME_CAMPAIGN"
        const val ACTION_STOP = "com.simflow.sms.action.STOP_CAMPAIGN"

        private const val ACTION_SMS_SENT = "com.simflow.sms.SMS_SENT_STATUS"
        private const val ACTION_SMS_DELIVERED = "com.simflow.sms.SMS_DELIVERED_STATUS"

        private val _progress = MutableStateFlow(CampaignProgress())
        val progress = _progress.asStateFlow()

        private val _outcomes = MutableSharedFlow<SmsItemOutcome>(extraBufferCapacity = 64)
        val outcomes = _outcomes.asSharedFlow()

        private val _campaignFinished = MutableSharedFlow<Boolean>(extraBufferCapacity = 4)
        val campaignFinished = _campaignFinished.asSharedFlow()

        // In-memory campaign payload passed cleanly without Binder TransactionTooLargeException
        @Volatile
        var pendingQueue: List<ContactItem> = emptyList()

        @Volatile
        var pendingTemplateBody: String = ""

        @Volatile
        var pendingConfig: SendConfig = SendConfig()

        @Volatile
        var pendingSims: List<SimSlotInfo> = emptyList()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var campaignJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val pendingResults = ConcurrentHashMap<String, CompletableDeferred<Pair<Boolean, String>>>()

    private val sentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val itemId = intent?.getStringExtra("itemId") ?: return
            val deferred = pendingResults.remove(itemId) ?: return
            val detail = when (resultCode) {
                Activity.RESULT_OK -> "Gửi thành công"
                SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "Lỗi nhà mạng / hết tiền / chặn SMS (Generic)"
                SmsManager.RESULT_ERROR_RADIO_OFF -> "Tắt sóng / Chế độ máy bay"
                SmsManager.RESULT_ERROR_NULL_PDU -> "Lỗi PDU"
                SmsManager.RESULT_ERROR_NO_SERVICE -> "Không có sóng di động"
                SmsManager.RESULT_ERROR_LIMIT_EXCEEDED -> "Vượt giới hạn SMS hệ thống"
                else -> "Mã lỗi #$resultCode"
            }
            deferred.complete((resultCode == Activity.RESULT_OK) to detail)
        }
    }

    private val deliveredReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val contactId = intent?.getStringExtra("itemId") ?: return
            val name = intent.getStringExtra("name") ?: ""
            val phone = intent.getStringExtra("phone") ?: ""
            val simLabel = intent.getStringExtra("simLabel") ?: ""
            val preview = intent.getStringExtra("preview") ?: ""
            if (resultCode == Activity.RESULT_OK) {
                scope.launch {
                    _outcomes.emit(
                        SmsItemOutcome(
                            contactId = contactId,
                            status = ContactSendStatus.DELIVERED,
                            logEntry = SmsLogEntry(
                                timestamp = nowTime(),
                                name = name,
                                phone = phone,
                                simLabel = simLabel,
                                messagePreview = preview,
                                status = "DELIVERED",
                                detail = "Thiết bị nhận đã phản hồi"
                            )
                        )
                    )
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        ContextCompat.registerReceiver(
            this,
            sentReceiver,
            IntentFilter(ACTION_SMS_SENT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            deliveredReceiver,
            IntentFilter(ACTION_SMS_DELIVERED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startCampaign()
            ACTION_PAUSE -> _progress.value = _progress.value.copy(isPaused = true, statusMessage = "Đang tạm dừng")
            ACTION_RESUME -> _progress.value = _progress.value.copy(isPaused = false, statusMessage = "Tiếp tục gửi...")
            ACTION_STOP -> stopCampaign("Đã dừng bởi người dùng")
        }
        return START_NOT_STICKY
    }

    private fun startCampaign() {
        val queue = pendingQueue.toList()
        val template = pendingTemplateBody
        val config = pendingConfig
        val sims = pendingSims.toList()

        if (queue.isEmpty()) {
            stopSelf()
            return
        }

        val notification = buildNotification("Chuẩn bị gửi ${queue.size} SMS...", 0, queue.size)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (config.screenOffSend) {
            acquireWakeLock()
        }

        campaignJob?.cancel()
        campaignJob = scope.launch {
            var processed = 0
            var success = 0
            var failed = 0
            var consecutiveErrors = 0
            var sim1Sent = 0
            var sim2Sent = 0
            var sim1ConsecutiveErrors = 0
            var sim2ConsecutiveErrors = 0

            _progress.value = CampaignProgress(
                isRunning = true,
                isPaused = false,
                totalCount = queue.size,
                processedCount = 0,
                successCount = 0,
                failedCount = 0,
                statusMessage = "Chuẩn bị gửi (5s)..."
            )

            // 5-second Undo safety window before sending SMS #1
            for (sec in 5 downTo 1) {
                if (!_progress.value.isRunning) break
                while (_progress.value.isPaused && _progress.value.isRunning) {
                    delay(400)
                }
                val prepMsg = "Chuẩn bị gửi (${sec}s)... Bấm Dừng ngay nếu nhầm mẫu!"
                _progress.value = _progress.value.copy(
                    countdownSec = sec,
                    statusMessage = prepMsg
                )
                delay(1000)
            }
            _progress.value = _progress.value.copy(countdownSec = 0)

            for ((index, contact) in queue.withIndex()) {
                while (_progress.value.isPaused && _progress.value.isRunning) {
                    delay(400)
                }
                if (!_progress.value.isRunning) break

                var chosenSlot = resolveSimSlot(contact, index, config, sims)
                if (chosenSlot == 1 && sim1Sent >= config.sim1MaxPerRun) {
                    if (sim2Sent < config.sim2MaxPerRun && sims.size > 1) {
                        chosenSlot = 2
                    } else {
                        stopCampaign("Đã đạt giới hạn rải SMS trên SIM")
                        return@launch
                    }
                } else if (chosenSlot == 2 && sim2Sent >= config.sim2MaxPerRun) {
                    if (sim1Sent < config.sim1MaxPerRun) {
                        chosenSlot = 1
                    } else {
                        stopCampaign("Đã đạt giới hạn rải SMS trên SIM")
                        return@launch
                    }
                }
                val simInfo = sims.firstOrNull { it.slotNumber == chosenSlot } ?: sims.firstOrNull()
                val simLabel = if (simInfo != null) "SIM ${simInfo.slotNumber} (${simInfo.carrierName})" else "SIM $chosenSlot (Mặc định)"

                _progress.value = _progress.value.copy(
                    currentRecipient = "${contact.name} (${contact.phone})",
                    currentSimSlot = chosenSlot,
                    statusMessage = "Đang gửi qua $simLabel..."
                )
                updateNotification("Đang gửi ${index + 1}/${queue.size}: ${contact.phone}", processed, queue.size)

                val body = VietnamCarrierDetector.renderMessage(
                    template = template,
                    cccd = contact.cccd,
                    name = contact.name,
                    phone = contact.phone,
                    note = contact.note,
                    stripDiacritics = config.stripDiacritics
                )

                _progress.value = _progress.value.copy(
                    currentMessagePreview = body
                )

                val (ok, detail) = sendSmsAndWait(contact, body, simInfo?.subscriptionId ?: -1, simLabel)
                processed++
                if (chosenSlot == 1) sim1Sent++ else sim2Sent++
                if (ok) {
                    success++
                    consecutiveErrors = 0
                    if (chosenSlot == 1) sim1ConsecutiveErrors = 0 else sim2ConsecutiveErrors = 0
                } else {
                    failed++
                    consecutiveErrors++
                    if (chosenSlot == 1) sim1ConsecutiveErrors++ else sim2ConsecutiveErrors++
                }

                _outcomes.emit(
                    SmsItemOutcome(
                        contactId = contact.id,
                        status = if (ok) ContactSendStatus.SENT else ContactSendStatus.FAILED,
                        logEntry = SmsLogEntry(
                            timestamp = nowTime(),
                            name = contact.name,
                            phone = contact.phone,
                            simLabel = simLabel,
                            messagePreview = body.take(90),
                            status = if (ok) "SENT" else "FAILED",
                            detail = detail
                        )
                    )
                )

                _progress.value = _progress.value.copy(
                    processedCount = processed,
                    successCount = success,
                    failedCount = failed,
                    sim1SentCount = sim1Sent,
                    sim2SentCount = sim2Sent
                )

                val simErrCount = if (chosenSlot == 1) sim1ConsecutiveErrors else sim2ConsecutiveErrors
                if (!ok && simErrCount >= 2 && index < queue.lastIndex) {
                    val pauseMsg = "SIM $chosenSlot lỗi $simErrCount lần liên tiếp ($detail) — Tạm dừng để kiểm tra gói S5 / số dư!"
                    _progress.value = _progress.value.copy(
                        isPaused = true,
                        statusMessage = pauseMsg
                    )
                    updateNotification(pauseMsg, processed, queue.size)
                    AppNotificationHelper.notifySimPausedAlert(this@SmsSenderForegroundService, chosenSlot, detail)
                }

                if (config.autoStopEnabled && consecutiveErrors >= config.autoStopMaxErrors) {
                    stopCampaign("Tự dừng: $consecutiveErrors lỗi liên tiếp")
                    return@launch
                }

                if (index < queue.lastIndex && _progress.value.isRunning) {
                    val isAutoBatchBreak = config.enableAutoBatchCooldown &&
                        config.autoBatchSize > 0 &&
                        processed > 0 &&
                        processed % config.autoBatchSize == 0 &&
                        config.autoBatchCooldownMinutes > 0
                    val isCooldownBatch = config.cooldownEveryCount > 0 &&
                        processed > 0 &&
                        processed % config.cooldownEveryCount == 0 &&
                        config.cooldownPauseSec > 0

                    val waitSec = when {
                        isAutoBatchBreak -> config.autoBatchCooldownMinutes * 60
                        isCooldownBatch -> config.cooldownPauseSec
                        config.delayMode == DelayMode.FIXED -> config.fixedDelaySec.coerceAtLeast(1)
                        else -> {
                            val lo = config.minDelaySec.coerceAtLeast(1)
                            val hi = config.maxDelaySec.coerceAtLeast(lo)
                            if (lo == hi) lo else Random.nextInt(lo, hi + 1)
                        }
                    }
                    for (sec in waitSec downTo 1) {
                        if (!_progress.value.isRunning) break
                        while (_progress.value.isPaused && _progress.value.isRunning) {
                            delay(400)
                        }
                        val msg = when {
                            isAutoBatchBreak -> {
                                val mm = sec / 60
                                val ss = sec % 60
                                "Nghỉ giữa đợt ${config.autoBatchSize} tin: còn %02d:%02d...".format(mm, ss)
                            }
                            isCooldownBatch -> "Nghỉ giải lao cụm $processed tin (${sec}s) chống spam..."
                            else -> "Chờ giãn cách ${sec}s trước số tiếp theo..."
                        }
                        _progress.value = _progress.value.copy(
                            countdownSec = sec,
                            statusMessage = msg
                        )
                        delay(1000)
                    }
                    _progress.value = _progress.value.copy(countdownSec = 0)
                }
            }

            if (config.vibrateOnComplete) {
                vibrateDone()
            }
            AppNotificationHelper.notifyCampaignComplete(this@SmsSenderForegroundService, success, failed)
            val summary = "Hoàn tất: $success thành công, $failed lỗi"
            _progress.value = _progress.value.copy(
                isRunning = false,
                isPaused = false,
                countdownSec = 0,
                statusMessage = summary
            )
            updateNotification(summary, processed, queue.size)
            _campaignFinished.emit(true)
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }
    }

    private suspend fun sendSmsAndWait(
        contact: ContactItem,
        body: String,
        subscriptionId: Int,
        simLabel: String
    ): Pair<Boolean, String> {
        val deferred = CompletableDeferred<Pair<Boolean, String>>()
        pendingResults[contact.id] = deferred

        return try {
            val smsManager = resolveSmsManager(subscriptionId)
            val sentIntent = Intent(ACTION_SMS_SENT).apply {
                setPackage(packageName)
                putExtra("itemId", contact.id)
            }
            val deliveredIntent = Intent(ACTION_SMS_DELIVERED).apply {
                setPackage(packageName)
                putExtra("itemId", contact.id)
                putExtra("name", contact.name)
                putExtra("phone", contact.phone)
                putExtra("simLabel", simLabel)
                putExtra("preview", body.take(90))
            }

            val reqCode = contact.id.hashCode()
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val sentPi = PendingIntent.getBroadcast(this, reqCode, sentIntent, flags)
            val deliveredPi = PendingIntent.getBroadcast(this, reqCode + 1, deliveredIntent, flags)

            val parts = smsManager.divideMessage(body)
            if (parts.size <= 1) {
                smsManager.sendTextMessage(contact.normalizedPhone, null, body, sentPi, deliveredPi)
            } else {
                val sentList = ArrayList<PendingIntent>().apply { repeat(parts.size) { add(sentPi) } }
                val delList = ArrayList<PendingIntent>().apply { repeat(parts.size) { add(deliveredPi) } }
                smsManager.sendMultipartTextMessage(contact.normalizedPhone, null, parts, sentList, delList)
            }

            withTimeoutOrNull(25_000L) { deferred.await() }
                ?: (false to "Quá thời gian chờ phản hồi nhà mạng (25s)")
        } catch (se: SecurityException) {
            pendingResults.remove(contact.id)
            false to "Thiếu quyền SEND_SMS: ${se.message}"
        } catch (t: Throwable) {
            pendingResults.remove(contact.id)
            false to (t.message ?: "Lỗi gửi SMS không xác định")
        }
    }

    private fun resolveSmsManager(subscriptionId: Int): SmsManager {
        if (subscriptionId > 0) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = getSystemService(SmsManager::class.java)
                if (mgr != null) return mgr.createForSubscriptionId(subscriptionId)
            } else {
                @Suppress("DEPRECATION")
                return SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(SmsManager::class.java) ?: @Suppress("DEPRECATION") SmsManager.getDefault()
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
    }

    private fun resolveSimSlot(
        contact: ContactItem,
        index: Int,
        config: SendConfig,
        sims: List<SimSlotInfo>
    ): Int {
        return when (config.simRoutingMode) {
            SimRoutingMode.ASSIGNED -> contact.assignedSimSlot.coerceIn(1, 2)
            SimRoutingMode.SIM1_ONLY -> 1
            SimRoutingMode.SIM2_ONLY -> 2
            SimRoutingMode.ALTERNATE -> if (index % 2 == 0) 1 else 2
            SimRoutingMode.BATCH_ROTATE -> {
                val batch = config.batchRotateCount.coerceAtLeast(1)
                if ((index / batch) % 2 == 0) 1 else 2
            }
            SimRoutingMode.MATCH_CARRIER -> {
                val matched = sims.firstOrNull { it.detectedCarrier == contact.carrier }
                matched?.slotNumber ?: contact.assignedSimSlot
            }
        }
    }

    private fun stopCampaign(reason: String) {
        campaignJob?.cancel()
        _progress.value = _progress.value.copy(
            isRunning = false,
            isPaused = false,
            countdownSec = 0,
            statusMessage = reason
        )
        releaseWakeLock()
        scope.launch { _campaignFinished.emit(true) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PutieDebt::CampaignWakeLock")
            wakeLock?.acquire(10 * 60 * 60 * 1000L)
        } catch (_: Throwable) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Throwable) {
        }
        wakeLock = null
    }

    private fun vibrateDone() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(450)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Chiến dịch gửi SMS tự động",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String, progress: Int, max: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Putie Debt đang gửi SMS")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setOngoing(true)
            .setContentIntent(pi)
            .setProgress(max, progress, max == 0)
            .build()
    }

    private fun updateNotification(text: String, progress: Int, max: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(text, progress, max))
    }

    private fun nowTime(): String {
        return SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(Date())
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(sentReceiver)
            unregisterReceiver(deliveredReceiver)
        } catch (_: Throwable) {
        }
        releaseWakeLock()
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

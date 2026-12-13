package com.simflow.sms.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

object UssdAndDialerHelper {

    @SuppressLint("MissingPermission")
    fun runUssdCheck(
        context: Context,
        ussdCode: String,
        subscriptionId: Int,
        onResult: (String) -> Unit
    ) {
        val hasPhoneState = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val hasCallPhone = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasPhoneState && hasCallPhone) {
            try {
                val baseTm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                val tm = if (subscriptionId > 0) baseTm.createForSubscriptionId(subscriptionId) else baseTm
                tm.sendUssdRequest(
                    ussdCode,
                    object : TelephonyManager.UssdResponseCallback() {
                        override fun onReceiveUssdResponse(telephonyManager: TelephonyManager, request: String, response: CharSequence) {
                            onResult(response.toString())
                        }

                        override fun onReceiveUssdResponseFailed(telephonyManager: TelephonyManager, request: String, failureCode: Int) {
                            onResult("Không nhận được phản hồi USSD (mã $failureCode). Đang mở trình quay số...")
                            openDialer(context, ussdCode)
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
                return
            } catch (_: Throwable) {
            }
        }
        openDialer(context, ussdCode)
        onResult("Đã mở trình quay số với mã $ussdCode")
    }

    fun sendCarrierSmsCheck(
        context: Context,
        targetNumber: String,
        keyword: String,
        subscriptionId: Int
    ): String {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return "Chưa cấp quyền SEND_SMS"
        }
        return try {
            val sms = if (subscriptionId > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)!!.createForSubscriptionId(subscriptionId)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                }
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            sms.sendTextMessage(targetNumber, null, keyword, null, null)
            "Đã gửi '$keyword' tới $targetNumber (kiểm tra hộp thư đến để xem phản hồi)"
        } catch (t: Throwable) {
            "Lỗi gửi kiểm tra gói: ${t.message}"
        }
    }

    fun sendAndListenS5Check(
        context: Context,
        subscriptionId: Int,
        onResult: (remainingSms: Int?, rawReply: String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            onError("Chưa cấp quyền SEND_SMS")
            return
        }

        val appCtx = context.applicationContext
        val hasReceiveSms = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val mainHandler = Handler(Looper.getMainLooper())
        var finished = false
        var receiver: BroadcastReceiver? = null

        val timeoutRunnable = Runnable {
            if (!finished) {
                finished = true
                receiver?.let { runCatching { appCtx.unregisterReceiver(it) } }
                onError("Đã gửi KTS5 -> 170 nhưng chưa nhận phản hồi sau 25s (xem hộp thư đến).")
            }
        }

        if (hasReceiveSms) {
            receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (finished || intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
                    val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                    if (messages.isNullOrEmpty()) return
                    val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
                    if (!sender.contains("170")) return

                    val fullBody = messages.joinToString("") { it.messageBody.orEmpty() }.trim()
                    finished = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    runCatching { appCtx.unregisterReceiver(this) }

                    val primaryRegex = Regex("""(?:con(?:\s+lai)?|còn(?:\s+lại)?)\s*[:\-]?\s*(\d+)\s*(?:tin|sms)""", RegexOption.IGNORE_CASE)
                    val fallbackRegex = Regex("""(\d+)\s*(?:tin|sms)""", RegexOption.IGNORE_CASE)
                    val remaining = (primaryRegex.find(fullBody) ?: fallbackRegex.find(fullBody))
                        ?.groupValues?.getOrNull(1)?.toIntOrNull()

                    mainHandler.post { onResult(remaining, fullBody) }
                }
            }

            ContextCompat.registerReceiver(
                appCtx,
                receiver,
                IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION),
                ContextCompat.RECEIVER_EXPORTED
            )
            mainHandler.postDelayed(timeoutRunnable, 25_000L)
        }

        try {
            val sms = if (subscriptionId > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(SmsManager::class.java)!!.createForSubscriptionId(subscriptionId)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                }
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            sms.sendTextMessage("170", null, "KTS5", null, null)
            if (!hasReceiveSms) {
                finished = true
                onError("Đã gửi KTS5 -> 170. Hãy cấp quyền Nhận SMS để app tự đọc số tin còn lại!")
            }
        } catch (t: Throwable) {
            if (!finished) {
                finished = true
                mainHandler.removeCallbacks(timeoutRunnable)
                receiver?.let { runCatching { appCtx.unregisterReceiver(it) } }
                onError("Lỗi gửi KTS5 tới 170: ${t.message}")
            }
        }
    }

    fun placeCall(context: Context, phone: String) {
        val hasCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val action = if (hasCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(phone)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun openDialer(context: Context, code: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(code)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

package com.simflow.sms.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.simflow.sms.data.AppRepository
import com.simflow.sms.data.PersistedState
import com.simflow.sms.engine.AppNotificationHelper
import com.simflow.sms.engine.ContactsSyncManager
import com.simflow.sms.engine.ExcelParser
import com.simflow.sms.engine.FloatingHudService
import com.simflow.sms.engine.GeminiAiHelper
import com.simflow.sms.engine.SimScanner
import com.simflow.sms.engine.SmsReplyMonitor
import com.simflow.sms.engine.SmsSenderForegroundService
import com.simflow.sms.engine.UssdAndDialerHelper
import com.simflow.sms.engine.VietnamCarrierDetector
import com.simflow.sms.engine.VoicebotClient
import com.simflow.sms.engine.ZaloAutomationService
import com.simflow.sms.engine.ZaloHelper
import com.simflow.sms.model.AiApiKeyEntry
import com.simflow.sms.model.AppNotificationItem
import com.simflow.sms.model.CallHistoryEntry
import com.simflow.sms.model.Carrier
import com.simflow.sms.model.ContactItem
import com.simflow.sms.model.ContactSendStatus
import com.simflow.sms.model.DelayMode
import com.simflow.sms.model.FailedBatch
import com.simflow.sms.model.SendConfig
import com.simflow.sms.model.SimRoutingMode
import com.simflow.sms.model.SimSlotInfo
import com.simflow.sms.model.SmsLogEntry
import com.simflow.sms.model.SmsTemplate
import com.simflow.sms.model.UssdCheckConfig
import com.simflow.sms.model.ZaloContactItem
import com.simflow.sms.model.ZaloScanStatus
import com.simflow.sms.MainActivity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class AppTab(val label: String) {
    HOME("Trang chủ"),
    SMS("Gửi SMS"),
    ZALO("Zalo"),
    HISTORY("Lịch sử"),
    SETTINGS("Cài đặt")
}

data class DuplicateGroup(
    val phone: String,
    val count: Int,
    val rowNumbers: List<Int>
)

data class S5CheckState(
    val isChecking: Boolean = false,
    val remainingSms: Int? = null,
    val summary: String = ""
)

data class UiState(
    val currentTab: AppTab = AppTab.HOME,
    val smsStep: Int = 0, // 0: File & SIM, 1: Mẫu & Trễ, 2: Chạy gửi
    val fileName: String = "Chưa chọn file Excel",
    val lastScanSummary: String = "",
    val contacts: List<ContactItem> = emptyList(),
    val sims: List<SimSlotInfo> = emptyList(),
    val templates: List<SmsTemplate> = emptyList(),
    val selectedTemplateId: String = "",
    val sendConfig: SendConfig = SendConfig(),
    val failedBatches: List<FailedBatch> = emptyList(),
    val logs: List<SmsLogEntry> = emptyList(),
    val ussdConfigs: List<UssdCheckConfig> = emptyList(),
    val callHistory: List<CallHistoryEntry> = emptyList(),
    val dialQueue: List<ContactItem> = emptyList(),
    val searchQuery: String = "",
    val carrierFilter: Carrier? = null, // null = all
    val toastMessage: String? = null,
    val ussdResultText: String? = null,
    val syncedContactsCount: Int = 0,
    val zaloFileName: String = "Chưa chọn file Zalo",
    val zaloContacts: List<ZaloContactItem> = emptyList(),
    val zaloFilter: ZaloScanStatus? = null,
    val zaloSearch: String = "",
    val zaloMessageTemplate: String = "Chao {ten}, ben minh gui thong tin ho tro qua Zalo cho ban nhe!",
    val zaloBatchRunning: Boolean = false,
    val zaloBatchStatus: String = "",
    val zaloBatchDone: Int = 0,
    val zaloBatchTotal: Int = 0,
    val recentSentPhones: Map<String, Long> = emptyMap(),
    val notifications: List<AppNotificationItem> = emptyList(),
    val geminiApiKey: String = "",
    val aiApiKeys: List<AiApiKeyEntry> = emptyList(),
    val aiGenerating: Boolean = false,
    val voicebotEndpoint: String = "",
    val voicebotApiKey: String = "",
    val voicebotCampaignId: String = "",
    val voicebotScript: String = "Chao bbb, khoan vay cua quy khach tai SEasy da den han thanh toan truoc ngay {ngay_mai}. Vui long lien he Zalo 0346843857 de duoc ho tro.",
    val voicebotRunning: Boolean = false,
    val voicebotStatus: String = "",
    val voicebotDone: Int = 0,
    val voicebotTotal: Int = 0,
    val christmasMode: Boolean = true,
    val s5StatusBySlot: Map<Int, S5CheckState> = emptyMap()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppRepository(application)
    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    val campaignProgress = SmsSenderForegroundService.progress
    private var zaloBatchJob: Job? = null
    private var voicebotJob: Job? = null

    init {
        val loaded = repo.load()
        _uiState.update {
            it.copy(
                fileName = loaded.fileName,
                contacts = loaded.contacts,
                templates = loaded.templates,
                selectedTemplateId = loaded.selectedTemplateId,
                sendConfig = loaded.sendConfig,
                failedBatches = loaded.failedBatches,
                logs = loaded.logs,
                ussdConfigs = loaded.ussdConfigs,
                callHistory = loaded.callHistory,
                zaloFileName = loaded.zaloFileName,
                zaloContacts = loaded.zaloContacts,
                zaloMessageTemplate = loaded.zaloMessageTemplate,
                recentSentPhones = loaded.recentSentPhones,
                geminiApiKey = loaded.geminiApiKey,
                aiApiKeys = loaded.aiApiKeys,
                voicebotEndpoint = loaded.voicebotEndpoint,
                voicebotApiKey = loaded.voicebotApiKey,
                voicebotCampaignId = loaded.voicebotCampaignId,
                voicebotScript = loaded.voicebotScript,
                christmasMode = loaded.christmasMode
            )
        }
        refreshSims()
        refreshSyncedCount()
        observeServiceEvents()
    }

    private fun observeServiceEvents() {
        viewModelScope.launch {
            SmsSenderForegroundService.outcomes.collect { outcome ->
                _uiState.update { state ->
                    val updatedContacts = state.contacts.map { c ->
                        if (c.id == outcome.contactId) {
                            val isSent = outcome.status == ContactSendStatus.SENT ||
                                outcome.status == ContactSendStatus.DELIVERED
                            c.copy(
                                status = outcome.status,
                                selected = if (isSent) false else c.selected,
                                lastError = if (outcome.status == ContactSendStatus.FAILED) outcome.logEntry.detail else ""
                            )
                        } else c
                    }
                    val updatedRecent = if (
                        outcome.status == ContactSendStatus.SENT ||
                        outcome.status == ContactSendStatus.DELIVERED
                    ) {
                        val hit = updatedContacts.firstOrNull { it.id == outcome.contactId }
                        if (hit != null) state.recentSentPhones + (hit.normalizedPhone to System.currentTimeMillis())
                        else state.recentSentPhones
                    } else state.recentSentPhones
                    val updatedLogs = (listOf(outcome.logEntry) + state.logs).take(500)
                    state.copy(
                        contacts = updatedContacts,
                        logs = updatedLogs,
                        recentSentPhones = updatedRecent
                    )
                }
                persistCurrentState()
            }
        }
        viewModelScope.launch {
            SmsSenderForegroundService.campaignFinished.collect {
                val p = SmsSenderForegroundService.progress.value
                pushNotification(
                    title = "Hoàn tất đợt gửi SMS",
                    message = "Thành công ${p.successCount} · Lỗi ${p.failedCount}",
                    isAlert = p.failedCount > 0
                )
                archiveFailedFromCurrentRun()
            }
        }
        viewModelScope.launch {
            SmsReplyMonitor.replies.collect { reply ->
                var matchedName: String? = null
                _uiState.update { state ->
                    val updated = state.contacts.map { c ->
                        if (c.normalizedPhone == reply.normalizedSender) {
                            matchedName = c.name
                            c.copy(
                                replyText = reply.body,
                                replyTimestamp = reply.timestamp
                            )
                        } else c
                    }
                    if (matchedName != null) {
                        state.copy(
                            contacts = updated,
                            toastMessage = "Khách $matchedName vừa rep: ${reply.body.take(45)}"
                        )
                    } else state
                }
                val name = matchedName
                if (name != null) {
                    AppNotificationHelper.notifyCustomerReply(getApplication(), name, reply.normalizedSender, reply.body)
                    pushNotification(
                        title = "Khách $name vừa rep SMS",
                        message = "${reply.normalizedSender}: ${reply.body}"
                    )
                    persistCurrentState()
                }
            }
        }
    }

    private fun archiveFailedFromCurrentRun() {
        val failedItems = _uiState.value.contacts.filter { it.status == ContactSendStatus.FAILED }
        if (failedItems.isNotEmpty()) {
            val batch = FailedBatch(
                timestamp = repo.nowTimestamp(),
                items = failedItems.map { it.copy(status = ContactSendStatus.PENDING, selected = true) }
            )
            _uiState.update {
                it.copy(
                    failedBatches = listOf(batch) + it.failedBatches,
                    toastMessage = "Hoàn tất chiến dịch (${failedItems.size} số lỗi đã lưu vào mục Gửi lại SMS lỗi)"
                )
            }
            persistCurrentState()
        }
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        repo.save(
            PersistedState(
                fileName = s.fileName,
                contacts = s.contacts,
                templates = s.templates,
                selectedTemplateId = s.selectedTemplateId,
                sendConfig = s.sendConfig,
                failedBatches = s.failedBatches,
                logs = s.logs,
                ussdConfigs = s.ussdConfigs,
                callHistory = s.callHistory,
                zaloFileName = s.zaloFileName,
                zaloContacts = s.zaloContacts,
                zaloMessageTemplate = s.zaloMessageTemplate,
                recentSentPhones = s.recentSentPhones,
                geminiApiKey = s.geminiApiKey,
                aiApiKeys = s.aiApiKeys,
                voicebotEndpoint = s.voicebotEndpoint,
                voicebotApiKey = s.voicebotApiKey,
                voicebotCampaignId = s.voicebotCampaignId,
                voicebotScript = s.voicebotScript,
                christmasMode = s.christmasMode
            )
        )
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setSmsStep(step: Int) {
        _uiState.update { it.copy(smsStep = step.coerceIn(0, 2)) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearUssdResult() {
        _uiState.update { it.copy(ussdResultText = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun pushNotification(title: String, message: String, isAlert: Boolean = false) {
        val item = AppNotificationItem(
            title = title,
            message = message,
            timestamp = repo.nowTimestamp(),
            isAlert = isAlert
        )
        _uiState.update { state ->
            state.copy(notifications = (listOf(item) + state.notifications).take(40))
        }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(read = true) })
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun toggleChristmasMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                christmasMode = enabled,
                toastMessage = if (enabled) "Đã bật không khí Giáng Sinh" else "Đã tắt hiệu ứng Giáng Sinh"
            )
        }
        persistCurrentState()
    }

    fun addAiApiKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isBlank()) {
            showToast("Vui lòng dán API Key trước khi lưu")
            return
        }
        val provider = GeminiAiHelper.detectProvider(clean)
        _uiState.update { state ->
            if (state.aiApiKeys.any { it.apiKey == clean }) {
                state.copy(toastMessage = "API Key $provider này đã tồn tại trong danh sách")
            } else {
                val entry = AiApiKeyEntry(provider = provider, apiKey = clean)
                state.copy(
                    aiApiKeys = state.aiApiKeys + entry,
                    geminiApiKey = if (provider == "Gemini" && state.geminiApiKey.isBlank()) clean else state.geminiApiKey,
                    toastMessage = "Đã lưu & bảo mật API Key $provider"
                )
            }
        }
        persistCurrentState()
    }

    fun removeAiApiKey(id: String) {
        _uiState.update { state ->
            val updated = state.aiApiKeys.filterNot { it.id == id }
            state.copy(
                aiApiKeys = updated,
                geminiApiKey = updated.firstOrNull { it.provider == "Gemini" }?.apiKey.orEmpty(),
                toastMessage = "Đã gỡ API Key khỏi danh sách"
            )
        }
        persistCurrentState()
    }

    fun generateAiSmsTemplate(tone: String) {
        val state = _uiState.value
        val keys = state.aiApiKeys.ifEmpty {
            if (state.geminiApiKey.isNotBlank()) listOf(AiApiKeyEntry(provider = "Gemini", apiKey = state.geminiApiKey))
            else emptyList()
        }
        if (keys.isEmpty()) {
            showToast("Chưa có API Key AI nào. Vào tab Cài đặt để thêm Gemini hoặc Groq Key!")
            return
        }
        val refBody = state.templates.firstOrNull { it.id == state.selectedTemplateId }?.body.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(aiGenerating = true) }
            val res = GeminiAiHelper.generateSmsTemplateWithKeys(
                keys = keys,
                tone = tone,
                referenceBody = refBody
            )
            res.onSuccess { (usedProvider, generatedBody) ->
                val newTpl = SmsTemplate(
                    name = "AI ($usedProvider) · $tone",
                    body = generatedBody
                )
                _uiState.update { s ->
                    s.copy(
                        aiGenerating = false,
                        templates = listOf(newTpl) + s.templates,
                        selectedTemplateId = newTpl.id,
                        toastMessage = "$usedProvider AI đã tạo xong mẫu mới!"
                    )
                }
                persistCurrentState()
            }.onFailure { err ->
                _uiState.update { s ->
                    s.copy(
                        aiGenerating = false,
                        toastMessage = "Lỗi AI: ${err.message ?: "Không kết nối được"}"
                    )
                }
            }
        }
    }

    fun refreshSims() {
        val scanned = SimScanner.scanActiveSims(getApplication())
        _uiState.update { it.copy(sims = scanned) }
    }

    fun refreshSyncedCount() {
        val count = ContactsSyncManager.countSyncedContacts(getApplication())
        _uiState.update { it.copy(syncedContactsCount = count) }
    }

    fun importExcelUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExcelParser.parseUri(getApplication(), uri)
            }
            if (result.validContacts.isEmpty()) {
                _uiState.update {
                    it.copy(toastMessage = "Không tìm thấy số điện thoại hợp lệ trong ${result.fileName}")
                }
                return@launch
            }
            val sims = _uiState.value.sims
            val recentMap = _uiState.value.recentSentPhones
            val nowMs = System.currentTimeMillis()
            val threeDaysMs = 3L * 24 * 60 * 60 * 1000
            var recentHitCount = 0
            val routed = result.validContacts.map { c ->
                val matched = sims.firstOrNull { it.detectedCarrier == c.carrier }
                val lastTs = recentMap[c.normalizedPhone]
                val daysAgo = if (lastTs != null && (nowMs - lastTs) <= threeDaysMs) {
                    recentHitCount++
                    ((nowMs - lastTs) / (24L * 60 * 60 * 1000)).toInt()
                } else null
                c.copy(
                    assignedSimSlot = matched?.slotNumber ?: 1,
                    recentlySentDaysAgo = daysAgo
                )
            }
            val toast = if (recentHitCount > 0) {
                "Đã nạp ${routed.size} khách ($recentHitCount số vừa nhắc <3 ngày)"
            } else {
                "Đã nạp ${routed.size} khách hàng từ ${result.fileName}"
            }
            _uiState.update {
                it.copy(
                    fileName = result.fileName,
                    contacts = routed,
                    lastScanSummary = "Quét ${result.totalRowsRead} dòng · ${routed.size} hợp lệ · Bỏ qua ${result.skippedRows}",
                    currentTab = AppTab.SMS,
                    smsStep = 0,
                    toastMessage = toast
                )
            }
            pushNotification(
                title = "Đã nạp ${result.fileName}",
                message = "${routed.size} khách hợp lệ" + if (recentHitCount > 0) " · $recentHitCount số vừa nhắc <3 ngày" else "",
                isAlert = recentHitCount > 0
            )
            persistCurrentState()
        }
    }

    fun loadSampleDemoContacts() {
        val sample = listOf(
            ContactItem(cccd = "0481xxxx6770", name = "Nguyễn Huỳnh Bảo Ngọc", phone = "0935373099", normalizedPhone = "0935373099", carrier = Carrier.MOBIFONE, assignedSimSlot = 2),
            ContactItem(cccd = "0703xxxx4715", name = "Nguyễn Thị Hồng Nhung", phone = "0853935564", normalizedPhone = "0853935564", carrier = Carrier.VINAPHONE, assignedSimSlot = 2),
            ContactItem(cccd = "0360xxxx4693", name = "Nguyễn Tiến Dũng", phone = "0379692015", normalizedPhone = "0379692015", carrier = Carrier.VIETTEL, assignedSimSlot = 1),
            ContactItem(cccd = "0562xxxx5941", name = "Nguyễn Duy Phú", phone = "0926649409", normalizedPhone = "0926649409", carrier = Carrier.VIETNAMOBILE, assignedSimSlot = 1),
            ContactItem(cccd = "0830xxxx2269", name = "Nguyễn Minh Quân", phone = "0943474651", normalizedPhone = "0943474651", carrier = Carrier.VINAPHONE, assignedSimSlot = 2)
        )
        _uiState.update {
            it.copy(
                fileName = "DanhSach_NhacNo_Mau.xlsx",
                contacts = sample,
                lastScanSummary = "Cột aaa (CCCD) · bbb (Tên) · ccc (SĐT) — ${sample.size} số",
                toastMessage = "Đã nạp ${sample.size} khách hàng mẫu"
            )
        }
        persistCurrentState()
    }

    fun addManualContact(name: String, rawPhone: String, note: String, simSlot: Int) {
        val norm = VietnamCarrierDetector.normalizePhone(rawPhone)
        if (!VietnamCarrierDetector.isValidVnPhone(norm)) {
            showToast("Số điện thoại không hợp lệ")
            return
        }
        val item = ContactItem(
            name = name.ifBlank { "Khách hàng" },
            phone = norm,
            normalizedPhone = norm,
            carrier = VietnamCarrierDetector.detectCarrier(norm),
            assignedSimSlot = simSlot.coerceIn(1, 2),
            note = note
        )
        _uiState.update {
            it.copy(
                contacts = listOf(item) + it.contacts,
                toastMessage = "Đã thêm ${item.name} ($norm)"
            )
        }
        persistCurrentState()
    }

    fun setSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun setCarrierFilter(carrier: Carrier?) {
        _uiState.update { it.copy(carrierFilter = carrier) }
    }

    fun selectOnlyCarrier(carrier: Carrier?) {
        _uiState.update { state ->
            val updated = state.contacts.map { c ->
                val match = carrier == null || c.carrier == carrier
                c.copy(selected = match)
            }
            val count = updated.count { it.selected }
            val label = carrier?.displayName ?: "Tất cả"
            state.copy(
                contacts = updated,
                carrierFilter = carrier,
                toastMessage = "Đã chọn riêng $count số mạng $label"
            )
        }
        persistCurrentState()
    }

    fun toggleSelectContact(id: String) {
        _uiState.update { state ->
            state.copy(contacts = state.contacts.map { if (it.id == id) it.copy(selected = !it.selected) else it })
        }
        persistCurrentState()
    }

    fun toggleAllFiltered(selectAll: Boolean, filteredIds: Set<String>) {
        _uiState.update { state ->
            var skippedSent = 0
            val updated = state.contacts.map { c ->
                if (c.id in filteredIds) {
                    val alreadySent = c.status == ContactSendStatus.SENT ||
                        c.status == ContactSendStatus.DELIVERED
                    if (selectAll && alreadySent) {
                        skippedSent++
                        c.copy(selected = false)
                    } else {
                        c.copy(selected = selectAll)
                    }
                } else c
            }
            state.copy(
                contacts = updated,
                toastMessage = if (selectAll && skippedSent > 0) {
                    "Đã bỏ qua $skippedSent số đã gửi để tránh gửi trùng"
                } else state.toastMessage
            )
        }
        persistCurrentState()
    }

    fun deleteSelectedContacts() {
        _uiState.update { state ->
            val remaining = state.contacts.filterNot { it.selected }
            state.copy(contacts = remaining, toastMessage = "Đã xóa các dòng đang chọn")
        }
        persistCurrentState()
    }

    fun clearAllContacts() {
        _uiState.update {
            it.copy(
                contacts = emptyList(),
                fileName = "Chưa chọn file Excel",
                lastScanSummary = "",
                toastMessage = "Đã xóa toàn bộ danh sách khách hàng"
            )
        }
        persistCurrentState()
    }

    fun toggleContactSim(id: String) {
        _uiState.update { state ->
            state.copy(
                contacts = state.contacts.map { c ->
                    if (c.id == id) c.copy(assignedSimSlot = if (c.assignedSimSlot == 1) 2 else 1) else c
                }
            )
        }
        persistCurrentState()
    }

    fun assignContactSim(id: String, slot: Int) {
        val safeSlot = slot.coerceIn(1, 2)
        _uiState.update { state ->
            state.copy(
                contacts = state.contacts.map { c ->
                    if (c.id == id) c.copy(assignedSimSlot = safeSlot) else c
                }
            )
        }
        persistCurrentState()
    }

    fun applySafeAntiBanOptimize() {
        _uiState.update { state ->
            state.copy(
                sendConfig = state.sendConfig.copy(
                    delayMode = DelayMode.RANDOM,
                    minDelaySec = 25,
                    maxDelaySec = 45,
                    stripDiacritics = true,
                    enableAutoBatchCooldown = true,
                    autoBatchSize = 40,
                    autoBatchCooldownMinutes = 10,
                    autoStopEnabled = true,
                    autoStopMaxErrors = 4
                ),
                toastMessage = "Đã tối ưu cấu hình Khiên An Toàn SIM (95/100 điểm)!"
            )
        }
        persistCurrentState()
    }

    fun runQuickFirePreset(presetType: String) {
        val state = _uiState.value
        if (state.contacts.isEmpty()) {
            showToast("Chưa có danh sách khách hàng. Hãy nạp file Excel trước!")
            return
        }
        val unsentCandidates = state.contacts.filter { c ->
            c.status != ContactSendStatus.SENT && c.status != ContactSendStatus.DELIVERED
        }
        if (unsentCandidates.isEmpty()) {
            showToast("Tất cả khách hàng trong file đã được gửi!")
            return
        }

        val picked = when (presetType) {
            "VIETTEL_SIM1_40" -> {
                val vt = unsentCandidates.filter { it.carrier == Carrier.VIETTEL }.take(40)
                if (vt.isNotEmpty()) vt else unsentCandidates.take(40)
            }
            else -> unsentCandidates.take(40)
        }
        val pickedIds = picked.map { it.id }.toSet()

        _uiState.update { s ->
            var idx = 0
            val updatedContacts = s.contacts.map { c ->
                if (c.id in pickedIds) {
                    val slot = if (presetType == "VIETTEL_SIM1_40") 1 else if (idx++ % 2 == 0) 1 else 2
                    c.copy(selected = true, assignedSimSlot = slot)
                } else {
                    c.copy(selected = false)
                }
            }
            val preferredTpl = s.templates.firstOrNull { it.id == "tpl_seasy_ten" } ?: s.templates.firstOrNull()
            s.copy(
                contacts = updatedContacts,
                selectedTemplateId = preferredTpl?.id ?: s.selectedTemplateId,
                sendConfig = s.sendConfig.copy(
                    delayMode = DelayMode.RANDOM,
                    minDelaySec = 25,
                    maxDelaySec = 45,
                    simRoutingMode = if (presetType == "VIETTEL_SIM1_40") SimRoutingMode.SIM1_ONLY else SimRoutingMode.ALTERNATE
                ),
                currentTab = AppTab.SMS,
                smsStep = 2
            )
        }
        persistCurrentState()
        startSmsCampaign()
    }

    fun autoAssignSimsByCarrier() {
        val sims = _uiState.value.sims
        _uiState.update { state ->
            val updated = state.contacts.map { c ->
                val matched = sims.firstOrNull { it.detectedCarrier == c.carrier }
                val fallbackSlot = when (c.carrier) {
                    Carrier.VIETTEL, Carrier.VIETNAMOBILE -> 1
                    Carrier.MOBIFONE, Carrier.VINAPHONE -> if (sims.size > 1) 2 else 1
                    Carrier.OTHER -> 1
                }
                c.copy(assignedSimSlot = matched?.slotNumber ?: fallbackSlot)
            }
            state.copy(contacts = updated, toastMessage = "Đã tự động phân bổ SIM theo nhà mạng")
        }
        persistCurrentState()
    }

    fun splitSimsEvenly() {
        _uiState.update { state ->
            var idx = 0
            val updated = state.contacts.map { c ->
                if (c.selected) {
                    val slot = if (idx % 2 == 0) 1 else 2
                    idx++
                    c.copy(assignedSimSlot = slot)
                } else c
            }
            state.copy(contacts = updated, toastMessage = "Đã chia đều số đang chọn cho SIM 1 & SIM 2")
        }
        persistCurrentState()
    }

    fun selectBatchCount(count: Int, onlyUnsent: Boolean = true, candidateIds: Set<String>? = null) {
        val safeCount = count.coerceAtLeast(1)
        _uiState.update { state ->
            val pickedIds = state.contacts
                .asSequence()
                .filter { candidateIds == null || it.id in candidateIds }
                .filter {
                    !onlyUnsent ||
                        (it.status != ContactSendStatus.SENT && it.status != ContactSendStatus.DELIVERED)
                }
                .take(safeCount)
                .map { it.id }
                .toSet()
            val updated = state.contacts.map { c ->
                c.copy(selected = c.id in pickedIds)
            }
            val msg = if (pickedIds.isEmpty()) {
                "Không còn số chưa gửi nào phù hợp bộ lọc"
            } else {
                "Đã tự động chọn ${pickedIds.size} người" + if (onlyUnsent) " chưa gửi" else ""
            }
            state.copy(contacts = updated, toastMessage = msg)
        }
        persistCurrentState()
    }

    fun assignSelectedToSim(slot: Int) {
        val targetSlot = slot.coerceIn(1, 2)
        _uiState.update { state ->
            val updated = state.contacts.map { c ->
                if (c.selected) c.copy(assignedSimSlot = targetSlot) else c
            }
            val count = updated.count { it.selected }
            val simCarrier = state.sims.firstOrNull { it.slotNumber == targetSlot }?.carrierName ?: "SIM $targetSlot"
            state.copy(
                contacts = updated,
                toastMessage = "Đã chuyển $count số đang chọn sang chỉ gửi bằng SIM $targetSlot ($simCarrier)"
            )
        }
        persistCurrentState()
    }

    fun findDuplicates(): List<DuplicateGroup> {
        val map = linkedMapOf<String, MutableList<Int>>()
        _uiState.value.contacts.forEachIndexed { idx, c ->
            map.getOrPut(c.normalizedPhone) { mutableListOf() }.add(idx + 1)
        }
        return map.filterValues { it.size > 1 }
            .map { (phone, rows) -> DuplicateGroup(phone, rows.size, rows) }
    }

    fun removeDuplicates() {
        val seen = HashSet<String>()
        val deduped = _uiState.value.contacts.filter { seen.add(it.normalizedPhone) }
        val removedCount = _uiState.value.contacts.size - deduped.size
        _uiState.update {
            it.copy(
                contacts = deduped,
                toastMessage = if (removedCount > 0) "Đã xóa $removedCount bản ghi trùng" else "Không có số điện thoại trùng"
            )
        }
        persistCurrentState()
    }

    // Templates
    fun selectTemplate(id: String) {
        _uiState.update { it.copy(selectedTemplateId = id) }
        persistCurrentState()
    }

    fun saveTemplate(id: String?, name: String, body: String, isLockedSpam: Boolean) {
        if (name.isBlank() || body.isBlank()) {
            showToast("Tên mẫu và nội dung không được để trống")
            return
        }
        _uiState.update { state ->
            val existing = id != null && state.templates.any { it.id == id }
            val newId = id ?: UUID.randomUUID().toString()
            val updatedList = if (existing) {
                state.templates.map { if (it.id == id) it.copy(name = name, body = body, isLockedSpam = isLockedSpam) else it }
            } else {
                state.templates + SmsTemplate(id = newId, name = name, body = body, isLockedSpam = isLockedSpam)
            }
            state.copy(
                templates = updatedList,
                selectedTemplateId = newId,
                toastMessage = "Đã lưu mẫu '$name'"
            )
        }
        persistCurrentState()
    }

    fun deleteTemplate(id: String) {
        _uiState.update { state ->
            if (state.templates.size <= 1) {
                return@update state.copy(toastMessage = "Cần giữ lại ít nhất 1 mẫu SMS")
            }
            val remaining = state.templates.filterNot { it.id == id }
            val nextSel = if (state.selectedTemplateId == id) remaining.first().id else state.selectedTemplateId
            state.copy(templates = remaining, selectedTemplateId = nextSel, toastMessage = "Đã xóa mẫu SMS")
        }
        persistCurrentState()
    }

    // Config updates
    fun updateSendConfig(transform: (SendConfig) -> SendConfig) {
        _uiState.update { it.copy(sendConfig = transform(it.sendConfig)) }
        persistCurrentState()
    }

    // Campaign execution
    fun startSmsCampaign() {
        val hasSmsPerm = ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSmsPerm) {
            showToast("Chưa có quyền gửi SMS. Vào tab Cài đặt -> bấm Cấp quyền ngay!")
            return
        }
        val state = _uiState.value
        val queue = state.contacts.filter { it.selected }
        if (queue.isEmpty()) {
            showToast("Chưa chọn khách hàng nào để gửi SMS")
            return
        }
        val tpl = state.templates.firstOrNull { it.id == state.selectedTemplateId } ?: state.templates.firstOrNull()
        if (tpl == null) {
            showToast("Chưa có mẫu tin nhắn nào")
            return
        }

        // Reset queued statuses
        _uiState.update { s ->
            s.copy(
                contacts = s.contacts.map { if (it.selected) it.copy(status = ContactSendStatus.QUEUED, lastError = "") else it },
                smsStep = 2
            )
        }

        SmsSenderForegroundService.pendingQueue = queue
        SmsSenderForegroundService.pendingTemplateBody = tpl.body
        SmsSenderForegroundService.pendingConfig = state.sendConfig
        SmsSenderForegroundService.pendingSims = state.sims

        val intent = Intent(getApplication(), SmsSenderForegroundService::class.java).apply {
            action = SmsSenderForegroundService.ACTION_START
        }
        ContextCompat.startForegroundService(getApplication(), intent)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(getApplication())) {
            runCatching {
                getApplication<Application>().startService(Intent(getApplication(), FloatingHudService::class.java))
            }
        }
    }

    fun pauseOrResumeCampaign() {
        val action = if (campaignProgress.value.isPaused) {
            SmsSenderForegroundService.ACTION_RESUME
        } else {
            SmsSenderForegroundService.ACTION_PAUSE
        }
        val intent = Intent(getApplication(), SmsSenderForegroundService::class.java).apply { this.action = action }
        getApplication<Application>().startService(intent)
    }

    fun stopCampaign() {
        val intent = Intent(getApplication(), SmsSenderForegroundService::class.java).apply {
            action = SmsSenderForegroundService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)
    }

    // Failed batches retry
    fun restoreFailedBatch(batchId: String) {
        val batch = _uiState.value.failedBatches.firstOrNull { it.id == batchId } ?: return
        _uiState.update { state ->
            state.copy(
                contacts = batch.items.map { it.copy(status = ContactSendStatus.PENDING, selected = true) },
                fileName = "Gui_lai_loi_${batch.timestamp}.xlsx",
                failedBatches = state.failedBatches.filterNot { it.id == batchId },
                currentTab = AppTab.SMS,
                smsStep = 0,
                toastMessage = "Đã đưa ${batch.items.size} khách lỗi vào hàng đợi SMS"
            )
        }
        persistCurrentState()
    }

    fun deleteFailedBatch(batchId: String) {
        _uiState.update { it.copy(failedBatches = it.failedBatches.filterNot { b -> b.id == batchId }) }
        persistCurrentState()
    }

    // Contacts sync
    fun syncNext50Contacts() {
        val targets = _uiState.value.contacts
        if (targets.isEmpty()) {
            showToast("Chưa có danh sách khách hàng để đồng bộ")
            return
        }
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                ContactsSyncManager.syncBatch(getApplication(), targets)
            }
            refreshSyncedCount()
            showToast(if (count >= 0) "Đã đồng bộ $count liên hệ vào danh bạ máy" else "Chưa cấp quyền READ/WRITE_CONTACTS")
        }
    }

    fun clearSyncedContacts() {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                ContactsSyncManager.deleteAllSyncedContacts(getApplication())
            }
            refreshSyncedCount()
            showToast(if (deleted >= 0) "Đã xóa $deleted liên hệ gắn nhãn SIMFlow" else "Chưa cấp quyền danh bạ")
        }
    }

    // USSD & Carrier check
    fun runUssdConfig(cfg: UssdCheckConfig) {
        val sim = _uiState.value.sims.firstOrNull { it.slotNumber == cfg.simSlot }
        val subId = sim?.subscriptionId ?: -1
        if (cfg.isUssd) {
            UssdAndDialerHelper.runUssdCheck(getApplication(), cfg.code, subId) { resp ->
                _uiState.update { it.copy(ussdResultText = "${cfg.label}:\n$resp") }
            }
        } else {
            val msg = UssdAndDialerHelper.sendCarrierSmsCheck(getApplication(), cfg.targetNumber, cfg.code, subId)
            _uiState.update { it.copy(ussdResultText = "${cfg.label}:\n$msg") }
        }
    }

    fun addUssdConfig(label: String, code: String, simSlot: Int, isUssd: Boolean, targetNumber: String) {
        if (label.isBlank() || code.isBlank()) return
        val item = UssdCheckConfig(label = label, code = code, simSlot = simSlot, isUssd = isUssd, targetNumber = targetNumber)
        _uiState.update { it.copy(ussdConfigs = it.ussdConfigs + item, toastMessage = "Đã thêm cấu hình kiểm tra gói") }
        persistCurrentState()
    }

    fun checkViettelS5(simSlot: Int) {
        val sim = _uiState.value.sims.firstOrNull { it.slotNumber == simSlot } ?: return
        if (_uiState.value.s5StatusBySlot[simSlot]?.isChecking == true) return

        _uiState.update { state ->
            state.copy(
                s5StatusBySlot = state.s5StatusBySlot + (
                    simSlot to S5CheckState(isChecking = true, summary = "Đang gửi KTS5 -> 170...")
                )
            )
        }

        UssdAndDialerHelper.sendAndListenS5Check(
            context = getApplication(),
            subscriptionId = sim.subscriptionId,
            onResult = { remaining, rawReply ->
                val summary = if (remaining != null) {
                    "Còn $remaining tin S5"
                } else {
                    rawReply.take(80)
                }
                _uiState.update { state ->
                    state.copy(
                        s5StatusBySlot = state.s5StatusBySlot + (
                            simSlot to S5CheckState(
                                isChecking = false,
                                remainingSms = remaining,
                                summary = summary
                            )
                        ),
                        toastMessage = "SIM $simSlot (170): $summary"
                    )
                }
                pushNotification(
                    title = "Kiểm tra gói S5 · SIM $simSlot",
                    message = rawReply.ifBlank { summary },
                    isAlert = remaining != null && remaining < 20
                )
            },
            onError = { errMsg ->
                _uiState.update { state ->
                    state.copy(
                        s5StatusBySlot = state.s5StatusBySlot + (
                            simSlot to S5CheckState(
                                isChecking = false,
                                remainingSms = state.s5StatusBySlot[simSlot]?.remainingSms,
                                summary = errMsg
                            )
                        ),
                        toastMessage = errMsg
                    )
                }
            }
        )
    }

    // Dialer queue
    fun buildDialQueue(count: Int) {
        val take = count.coerceIn(1, 500)
        val q = _uiState.value.contacts.take(take)
        _uiState.update {
            it.copy(
                dialQueue = q,
                toastMessage = "Đã lấy ${q.size} khách vào danh sách quay số"
            )
        }
    }

    fun callContact(contact: ContactItem) {
        UssdAndDialerHelper.placeCall(getApplication(), contact.normalizedPhone)
        val entry = CallHistoryEntry(
            timestamp = repo.nowTimestamp(),
            name = contact.name,
            phone = contact.normalizedPhone,
            simSlot = contact.assignedSimSlot
        )
        _uiState.update { it.copy(callHistory = listOf(entry) + it.callHistory) }
        persistCurrentState()
    }

    fun updateVoicebotConfig(endpoint: String, apiKey: String, campaignId: String, script: String) {
        _uiState.update {
            it.copy(
                voicebotEndpoint = endpoint.trim(),
                voicebotApiKey = apiKey.trim(),
                voicebotCampaignId = campaignId.trim(),
                voicebotScript = script,
                toastMessage = "Đã lưu cấu hình tổng đài Voicebot AI"
            )
        }
        persistCurrentState()
    }

    fun startVoicebotCampaign() {
        val state = _uiState.value
        if (state.voicebotEndpoint.isBlank() || state.voicebotApiKey.isBlank()) {
            showToast("Chưa cấu hình Endpoint & API Key tổng đài Voicebot trong tab Cài đặt!")
            return
        }
        val queue = state.contacts.filter { it.selected }
        if (queue.isEmpty()) {
            showToast("Chưa chọn khách hàng nào để Bot gọi")
            return
        }
        voicebotJob?.cancel()
        voicebotJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    voicebotRunning = true,
                    voicebotDone = 0,
                    voicebotTotal = queue.size,
                    voicebotStatus = "Đang đẩy ${queue.size} cuộc gọi lên tổng đài AI..."
                )
            }
            var okCount = 0
            var errCount = 0
            queue.forEachIndexed { idx, c ->
                val rendered = VietnamCarrierDetector.renderMessage(
                    template = _uiState.value.voicebotScript,
                    cccd = c.cccd,
                    name = c.name,
                    phone = c.normalizedPhone,
                    note = c.note,
                    stripDiacritics = false
                )
                _uiState.update {
                    it.copy(
                        voicebotDone = idx,
                        voicebotStatus = "Bot đang gọi ${idx + 1}/${queue.size}: ${c.name} (${c.normalizedPhone})"
                    )
                }
                val res = VoicebotClient.triggerCall(
                    endpointUrl = state.voicebotEndpoint,
                    apiKey = state.voicebotApiKey,
                    campaignId = state.voicebotCampaignId,
                    phone = c.normalizedPhone,
                    customerName = c.name,
                    cccd = c.cccd,
                    renderedScript = rendered
                )
                if (res.isSuccess) okCount++ else errCount++
                val callEntry = CallHistoryEntry(
                    timestamp = repo.nowTimestamp(),
                    name = "${c.name} (AI Bot)",
                    phone = c.normalizedPhone,
                    simSlot = 0
                )
                _uiState.update { s ->
                    s.copy(
                        voicebotDone = idx + 1,
                        callHistory = listOf(callEntry) + s.callHistory
                    )
                }
                delay(1500L)
            }
            _uiState.update {
                it.copy(
                    voicebotRunning = false,
                    voicebotStatus = "Hoàn tất đẩy $okCount cuộc gọi ($errCount lỗi)",
                    toastMessage = "Bot AI đã gọi xong: $okCount thành công, $errCount lỗi"
                )
            }
            persistCurrentState()
        }
    }

    fun stopVoicebotCampaign() {
        voicebotJob?.cancel()
        voicebotJob = null
        _uiState.update {
            it.copy(
                voicebotRunning = false,
                voicebotStatus = "Đã dừng Bot gọi",
                toastMessage = "Đã dừng chiến dịch Bot AI gọi tự động"
            )
        }
    }

    fun deselectRecentlySent() {
        _uiState.update { state ->
            var skipped = 0
            val updated = state.contacts.map { c ->
                if (c.recentlySentDaysAgo != null && c.selected) {
                    skipped++
                    c.copy(selected = false)
                } else c
            }
            state.copy(
                contacts = updated,
                toastMessage = if (skipped > 0) "Đã bỏ chọn $skipped số vừa nhắc trong 3 ngày gần đây" else "Không có số nào vừa nhắc gần đây đang được chọn"
            )
        }
        persistCurrentState()
    }

    // Export Excel / Backup (Unified Multi-Channel Report: SMS + Zalo + Call)
    suspend fun exportContactsXlsxFile(): File = withContext(Dispatchers.IO) {
        val state = _uiState.value
        val zaloByPhone = state.zaloContacts.associateBy { VietnamCarrierDetector.normalizePhone(it.phone) }
        val callCountByPhone = state.callHistory.groupingBy { VietnamCarrierDetector.normalizePhone(it.phone) }.eachCount()

        val outFile = File(getApplication<Application>().cacheDir, "PutieDebt_BaoCao_TongHop.xlsx")
        val headers = listOf(
            "aaa (CCCD)",
            "bbb (Họ tên)",
            "ccc (SĐT)",
            "Nhà mạng",
            "SIM gán",
            "Trạng thái SMS",
            "Phản hồi khách (SMS)",
            "Trạng thái Zalo",
            "Số lần gọi",
            "Lỗi / Ghi chú"
        )
        val rows = state.contacts.map { c ->
            val zaloStatus = zaloByPhone[c.normalizedPhone]?.zaloStatus?.label ?: "Chưa quét"
            val calls = callCountByPhone[c.normalizedPhone] ?: 0
            val reply = if (c.replyText.isNotBlank()) "${c.replyTimestamp}: ${c.replyText}" else ""
            listOf(
                c.cccd,
                c.name,
                c.normalizedPhone,
                c.carrier.displayName,
                "SIM ${c.assignedSimSlot}",
                c.status.label,
                reply,
                zaloStatus,
                calls.toString(),
                c.lastError.ifBlank { c.note }
            )
        }
        FileOutputStream(outFile).use { ExcelParser.exportXlsx(it, headers, rows) }
        outFile
    }

    suspend fun exportCallHistoryXlsxFile(): File = withContext(Dispatchers.IO) {
        val outFile = File(getApplication<Application>().cacheDir, "SIMFlow_LichSuGoi.xlsx")
        val headers = listOf("Thời gian", "Họ tên", "Số điện thoại", "SIM")
        val rows = _uiState.value.callHistory.map { ch ->
            listOf(ch.timestamp, ch.name, ch.phone, "SIM ${ch.simSlot}")
        }
        FileOutputStream(outFile).use { ExcelParser.exportXlsx(it, headers, rows) }
        outFile
    }

    suspend fun exportBackupJsonFile(): File = withContext(Dispatchers.IO) {
        val s = _uiState.value
        val json = repo.exportBackupJson(
            PersistedState(
                fileName = s.fileName,
                contacts = s.contacts,
                templates = s.templates,
                selectedTemplateId = s.selectedTemplateId,
                sendConfig = s.sendConfig,
                failedBatches = s.failedBatches,
                logs = s.logs,
                ussdConfigs = s.ussdConfigs,
                callHistory = s.callHistory,
                zaloFileName = s.zaloFileName,
                zaloContacts = s.zaloContacts,
                zaloMessageTemplate = s.zaloMessageTemplate,
                recentSentPhones = s.recentSentPhones,
                geminiApiKey = s.geminiApiKey,
                aiApiKeys = s.aiApiKeys,
                voicebotEndpoint = s.voicebotEndpoint,
                voicebotApiKey = s.voicebotApiKey,
                voicebotCampaignId = s.voicebotCampaignId,
                voicebotScript = s.voicebotScript,
                christmasMode = s.christmasMode
            )
        )
        val outFile = File(getApplication<Application>().cacheDir, "SIMFlow_Backup.json")
        outFile.writeText(json, Charsets.UTF_8)
        outFile
    }

    fun restoreBackupUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                }
                if (raw.isBlank()) {
                    showToast("File sao lưu trống")
                    return@launch
                }
                val restored = repo.importBackupJson(raw)
                _uiState.update {
                    it.copy(
                        fileName = restored.fileName,
                        contacts = restored.contacts,
                        templates = restored.templates,
                        selectedTemplateId = restored.selectedTemplateId,
                        sendConfig = restored.sendConfig,
                        failedBatches = restored.failedBatches,
                        logs = restored.logs,
                        ussdConfigs = restored.ussdConfigs,
                        callHistory = restored.callHistory,
                        toastMessage = "Đã khôi phục ${restored.contacts.size} khách hàng & ${restored.templates.size} mẫu SMS"
                    )
                }
                persistCurrentState()
            } catch (t: Throwable) {
                showToast("File sao lưu không hợp lệ: ${t.message}")
            }
        }
    }

    // ============ ZALO SCAN & SEND ============
    fun importZaloExcelUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExcelParser.parseUri(getApplication(), uri)
            }
            if (result.validContacts.isEmpty()) {
                showToast("Không tìm thấy số hợp lệ trong ${result.fileName}")
                return@launch
            }
            val mapped = result.validContacts.map {
                ZaloContactItem(name = it.name, phone = it.normalizedPhone, note = it.note)
            }
            _uiState.update {
                it.copy(
                    zaloFileName = result.fileName,
                    zaloContacts = mapped,
                    toastMessage = "Đã nạp ${mapped.size} số vào danh sách Zalo"
                )
            }
            persistCurrentState()
        }
    }

    fun copySmsListToZalo() {
        val current = _uiState.value.contacts
        if (current.isEmpty()) {
            showToast("Danh sách SMS hiện đang trống")
            return
        }
        val mapped = current.map {
            ZaloContactItem(name = it.name, phone = it.normalizedPhone, note = it.note)
        }
        _uiState.update {
            it.copy(
                zaloFileName = _uiState.value.fileName,
                zaloContacts = mapped,
                toastMessage = "Đã chép ${mapped.size} số từ danh sách SMS sang Zalo"
            )
        }
        persistCurrentState()
    }

    fun setZaloFilter(status: ZaloScanStatus?) {
        _uiState.update { it.copy(zaloFilter = status) }
    }

    fun setZaloSearch(q: String) {
        _uiState.update { it.copy(zaloSearch = q) }
    }

    fun toggleZaloSelect(id: String) {
        _uiState.update { s ->
            s.copy(zaloContacts = s.zaloContacts.map { if (it.id == id) it.copy(selected = !it.selected) else it })
        }
        persistCurrentState()
    }

    fun toggleAllZalo(selectAll: Boolean, ids: Set<String>) {
        _uiState.update { s ->
            s.copy(zaloContacts = s.zaloContacts.map { if (it.id in ids) it.copy(selected = selectAll) else it })
        }
        persistCurrentState()
    }

    fun deleteSelectedZalo() {
        _uiState.update { s ->
            s.copy(zaloContacts = s.zaloContacts.filterNot { it.selected }, toastMessage = "Đã xóa các dòng Zalo đã chọn")
        }
        persistCurrentState()
    }

    fun dedupeZaloContacts() {
        val seen = HashSet<String>()
        val deduped = _uiState.value.zaloContacts.filter { seen.add(it.phone) }
        val removed = _uiState.value.zaloContacts.size - deduped.size
        _uiState.update {
            it.copy(
                zaloContacts = deduped,
                toastMessage = if (removed > 0) "Đã lọc bỏ $removed số trùng trong Zalo" else "Không có số trùng"
            )
        }
        persistCurrentState()
    }

    fun updateZaloTemplate(body: String) {
        _uiState.update { it.copy(zaloMessageTemplate = body) }
        persistCurrentState()
    }

    fun markZaloStatus(id: String, status: ZaloScanStatus) {
        _uiState.update { s ->
            s.copy(zaloContacts = s.zaloContacts.map { if (it.id == id) it.copy(zaloStatus = status) else it })
        }
        persistCurrentState()
    }

    fun openZaloForContact(item: ZaloContactItem, actionMode: String) {
        val msg = VietnamCarrierDetector.renderMessage(
            template = _uiState.value.zaloMessageTemplate,
            name = item.name,
            phone = item.phone,
            note = item.note,
            stripDiacritics = false
        )
        ZaloAutomationService.pendingActionMode = actionMode
        ZaloAutomationService.pendingMessage = msg
        ZaloAutomationService.onScanDetected = { detected ->
            markZaloStatus(item.id, detected)
        }
        ZaloHelper.openZaloChat(getApplication(), item.phone, msg)
        showToast(if (actionMode == "SEND") "Đã copy tin nhắn & mở Zalo của ${item.phone}" else "Đang mở Zalo để kiểm tra ${item.phone}")
    }

    fun startZaloBatch(actionMode: String) {
        val ctx = getApplication<Application>()
        if (!ZaloHelper.isAccessibilityEnabled(ctx)) {
            showToast("Hãy bật Trợ năng Quét Zalo trước khi chạy hàng loạt")
            ZaloHelper.openAccessibilitySettings(ctx)
            return
        }
        val state = _uiState.value
        val safeBatchLimit = 15
        val queue = state.zaloContacts.filter { item ->
            item.selected && when (actionMode) {
                "SCAN" -> item.zaloStatus == ZaloScanStatus.UNSCANNED
                "SEND" -> item.zaloStatus == ZaloScanStatus.HAS_ZALO
                else -> false
            }
        }.take(safeBatchLimit)
        if (queue.isEmpty()) {
            showToast(
                if (actionMode == "SCAN") "Không có số 'Chưa quét' nào được chọn"
                else "Không có số 'Có Zalo' nào được chọn để gửi"
            )
            return
        }

        zaloBatchJob?.cancel()
        zaloBatchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    zaloBatchRunning = true,
                    zaloBatchDone = 0,
                    zaloBatchTotal = queue.size,
                    zaloBatchStatus = if (actionMode == "SCAN") "Đang chuẩn bị quét ${queue.size} số..." else "Đang chuẩn bị gửi ${queue.size} tin Zalo..."
                )
            }

            queue.forEachIndexed { idx, item ->
                _uiState.update {
                    it.copy(
                        zaloBatchDone = idx,
                        zaloBatchStatus = "${if (actionMode == "SCAN") "Quét" else "Gửi"} ${idx + 1}/${queue.size}: ${item.phone}"
                    )
                }
                val deferred = CompletableDeferred<ZaloScanStatus?>()
                val msg = VietnamCarrierDetector.renderMessage(
                    template = _uiState.value.zaloMessageTemplate,
                    name = item.name,
                    phone = item.phone,
                    note = item.note,
                    stripDiacritics = false
                )
                ZaloAutomationService.pendingMessage = msg
                ZaloAutomationService.onScanDetected = { detected ->
                    if (!deferred.isCompleted) deferred.complete(detected)
                }
                ZaloAutomationService.onRateLimitWarning = { warningMsg ->
                    if (!deferred.isCompleted) deferred.complete(null)
                    stopZaloBatch()
                    showToast(warningMsg)
                }
                ZaloAutomationService.pendingActionMode = actionMode
                ZaloHelper.openZaloChat(ctx, item.phone, msg)

                val result = withTimeoutOrNull(6500L) { deferred.await() }
                ZaloAutomationService.pendingActionMode = null
                if (result != null) {
                    markZaloStatus(item.id, result)
                }
                _uiState.update { it.copy(zaloBatchDone = idx + 1) }
                delay((5500L..9500L).random())
            }

            ZaloAutomationService.pendingActionMode = null
            ZaloAutomationService.onScanDetected = null
            ZaloAutomationService.onRateLimitWarning = null
            _uiState.update {
                it.copy(
                    zaloBatchRunning = false,
                    zaloBatchStatus = "Hoàn tất ${queue.size} số",
                    toastMessage = if (actionMode == "SCAN") {
                        "Đã quét xong ${queue.size} số Zalo!"
                    } else {
                        "Đã gửi xong ${queue.size} tin nhắn Zalo!"
                    }
                )
            }
            val backIntent = Intent(ctx, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            runCatching { ctx.startActivity(backIntent) }
        }
    }

    fun stopZaloBatch() {
        zaloBatchJob?.cancel()
        zaloBatchJob = null
        ZaloAutomationService.pendingActionMode = null
        ZaloAutomationService.onScanDetected = null
        _uiState.update {
            it.copy(
                zaloBatchRunning = false,
                zaloBatchStatus = "Đã dừng",
                toastMessage = "Đã dừng chạy Zalo hàng loạt"
            )
        }
    }

    fun sendNoZaloToSmsTab() {
        val noZalo = _uiState.value.zaloContacts.filter { it.zaloStatus == ZaloScanStatus.NO_ZALO }
        if (noZalo.isEmpty()) {
            showToast("Chưa có số 'Không có Zalo' nào để chuyển sang SMS")
            return
        }
        val sims = _uiState.value.sims
        val converted = noZalo.map { z ->
            val norm = VietnamCarrierDetector.normalizePhone(z.phone)
            val carrier = VietnamCarrierDetector.detectCarrier(norm)
            val matched = sims.firstOrNull { it.detectedCarrier == carrier }
            ContactItem(
                name = z.name,
                phone = z.phone,
                normalizedPhone = norm,
                carrier = carrier,
                assignedSimSlot = matched?.slotNumber ?: 1,
                note = z.note,
                selected = true
            )
        }
        _uiState.update {
            it.copy(
                contacts = converted,
                fileName = "Khong_co_Zalo_${converted.size}_so.xlsx",
                currentTab = AppTab.SMS,
                smsStep = 0,
                toastMessage = "Đã chuyển ${converted.size} số không có Zalo sang tab SMS!"
            )
        }
        persistCurrentState()
    }

    suspend fun exportZaloXlsxFile(): File = withContext(Dispatchers.IO) {
        val outFile = File(getApplication<Application>().cacheDir, "SIMFlow_Zalo_KetQua.xlsx")
        val headers = listOf("Họ tên", "Số điện thoại", "Trạng thái Zalo", "Ghi chú")
        val rows = _uiState.value.zaloContacts.map { z ->
            listOf(z.name, z.phone, z.zaloStatus.label, z.note)
        }
        FileOutputStream(outFile).use { ExcelParser.exportXlsx(it, headers, rows) }
        outFile
    }
}

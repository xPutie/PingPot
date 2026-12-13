package com.simflow.sms.model

import java.util.UUID

enum class Carrier(val displayName: String) {
    VIETTEL("Viettel"),
    VINAPHONE("Vinaphone"),
    MOBIFONE("Mobifone"),
    VIETNAMOBILE("Vietnamobile"),
    OTHER("Khác")
}

enum class ContactSendStatus(val label: String) {
    PENDING("Sẵn sàng"),
    QUEUED("Đang chờ"),
    SENDING("Đang gửi"),
    SENT("Đã gửi"),
    DELIVERED("Đã nhận"),
    FAILED("Lỗi")
}

enum class DelayMode {
    FIXED,
    RANDOM
}

enum class ZaloScanStatus(val label: String) {
    UNSCANNED("Chưa tìm"),
    HAS_ZALO("Có Zalo"),
    NO_ZALO("Không Zalo"),
    SENT("Đã nhắn")
}

data class ZaloContactItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val selected: Boolean = true,
    val zaloStatus: ZaloScanStatus = ZaloScanStatus.UNSCANNED,
    val note: String = ""
)

enum class SimRoutingMode(val label: String) {
    ASSIGNED("Theo SIM đã gán"),
    ALTERNATE("Rải luân phiên 2 SIM"),
    BATCH_ROTATE("Rải theo cụm (N tin/SIM)"),
    SIM1_ONLY("Chỉ dùng SIM 1"),
    SIM2_ONLY("Chỉ dùng SIM 2"),
    MATCH_CARRIER("Tự khớp nhà mạng SIM")
}

data class SimSlotInfo(
    val subscriptionId: Int,
    val slotIndex: Int, // 0 = SIM 1, 1 = SIM 2
    val displayName: String,
    val carrierName: String,
    val phoneNumber: String,
    val detectedCarrier: Carrier
) {
    val slotNumber: Int get() = slotIndex + 1
}

data class ContactItem(
    val id: String = UUID.randomUUID().toString(),
    val cccd: String = "", // Cột aaa: CCCD đã che
    val name: String,      // Cột bbb: Họ tên
    val phone: String,     // Cột ccc: SĐT
    val normalizedPhone: String,
    val carrier: Carrier,
    val assignedSimSlot: Int = 1, // 1 or 2
    val selected: Boolean = true,
    val status: ContactSendStatus = ContactSendStatus.PENDING,
    val note: String = "",
    val lastError: String = "",
    val replyText: String = "",
    val replyTimestamp: String = "",
    val recentlySentDaysAgo: Int? = null
)

data class SmsTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val body: String,
    val isLockedSpam: Boolean = false
)

data class SendConfig(
    val delayMode: DelayMode = DelayMode.RANDOM,
    val fixedDelaySec: Int = 35,
    val minDelaySec: Int = 25,
    val maxDelaySec: Int = 50,
    val stripDiacritics: Boolean = true,
    val simRoutingMode: SimRoutingMode = SimRoutingMode.ALTERNATE,
    val batchRotateCount: Int = 5, // Gửi N tin SIM 1 rồi đổi N tin SIM 2
    val sim1MaxPerRun: Int = 150,
    val sim2MaxPerRun: Int = 150,
    val cooldownEveryCount: Int = 20, // Nghỉ giải lao sau mỗi K tin
    val cooldownPauseSec: Int = 90,
    val enableAutoBatchCooldown: Boolean = false,
    val autoBatchSize: Int = 40,
    val autoBatchCooldownMinutes: Int = 10,
    val autoStopEnabled: Boolean = true,
    val autoStopMaxErrors: Int = 5,
    val screenOffSend: Boolean = true,
    val vibrateOnComplete: Boolean = true
)

data class FailedBatch(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val items: List<ContactItem>
)

data class SmsLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val name: String,
    val phone: String,
    val simLabel: String,
    val messagePreview: String,
    val status: String, // SENT, DELIVERED, FAILED
    val detail: String = ""
)

data class UssdCheckConfig(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val code: String,
    val simSlot: Int = 1,
    val isUssd: Boolean = true,
    val targetNumber: String = ""
)

data class CallHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val name: String,
    val phone: String,
    val simSlot: Int
)

data class CampaignProgress(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalCount: Int = 0,
    val processedCount: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val currentRecipient: String = "",
    val currentSimSlot: Int = 1,
    val statusMessage: String = "Sẵn sàng",
    val countdownSec: Int = 0,
    val currentMessagePreview: String = "",
    val sim1SentCount: Int = 0,
    val sim2SentCount: Int = 0
)

data class AppNotificationItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val timestamp: String,
    val isAlert: Boolean = false,
    val read: Boolean = false
)

data class AiApiKeyEntry(
    val id: String = UUID.randomUUID().toString(),
    val provider: String, // "Gemini", "Groq", "OpenRouter"
    val apiKey: String
)

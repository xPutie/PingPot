package com.simflow.sms.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IncomingReplyEvent(
    val normalizedSender: String,
    val body: String,
    val timestamp: String
)

object SmsReplyMonitor {
    private val _replies = MutableSharedFlow<IncomingReplyEvent>(extraBufferCapacity = 32)
    val replies = _replies.asSharedFlow()

    fun emit(event: IncomingReplyEvent) {
        _replies.tryEmit(event)
    }
}

class SmsReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val senderRaw = messages.firstOrNull()?.originatingAddress.orEmpty()
        val normalized = VietnamCarrierDetector.normalizePhone(senderRaw)
        if (normalized.isBlank()) return

        val fullBody = messages.joinToString(separator = "") { it.messageBody.orEmpty() }.trim()
        if (fullBody.isBlank()) return

        val ts = SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(Date())
        SmsReplyMonitor.emit(
            IncomingReplyEvent(
                normalizedSender = normalized,
                body = fullBody,
                timestamp = ts
            )
        )
    }
}

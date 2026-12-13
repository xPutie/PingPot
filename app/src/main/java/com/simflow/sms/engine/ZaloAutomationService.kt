package com.simflow.sms.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.simflow.sms.model.ZaloScanStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ZaloHelper {
    fun openZaloChat(context: Context, phone: String, message: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Putie Debt Zalo", message))

        val normalized = VietnamCarrierDetector.normalizePhone(phone)
        val directZalo = Intent(Intent.ACTION_VIEW, Uri.parse("https://zalo.me/$normalized")).apply {
            setPackage("com.zing.zalo")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val started = runCatching { context.startActivity(directZalo) }.isSuccess
        if (!started) {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://zalo.me/$normalized")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = "${context.packageName}/${ZaloAutomationService::class.java.canonicalName}"
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

/**
 * Optional Android AccessibilityService to assist scanning & sending via Zalo
 * when the user explicitly enables it in Android Accessibility Settings.
 */
class ZaloAutomationService : AccessibilityService() {

    companion object {
        private val _serviceConnected = MutableStateFlow(false)
        val serviceConnected = _serviceConnected.asStateFlow()

        @Volatile
        var pendingActionMode: String? = null // "SCAN" or "SEND"

        @Volatile
        var pendingMessage: String = ""

        @Volatile
        var onScanDetected: ((ZaloScanStatus) -> Unit)? = null

        @Volatile
        var onRateLimitWarning: ((String) -> Unit)? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _serviceConnected.value = true
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            packageNames = arrayOf("com.zing.zalo")
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val mode = pendingActionMode ?: return
        val root = rootInActiveWindow ?: return

        val warningNodes = findNodesByTexts(
            root,
            listOf("quá nhiều lần", "tạm khóa", "cảnh báo", "bất thường", "lừa đảo", "xác minh")
        )
        if (warningNodes.isNotEmpty()) {
            pendingActionMode = null
            onRateLimitWarning?.invoke("Zalo đang hiện cảnh báo/giới hạn — đã tự động dừng để bảo vệ tài khoản!")
            return
        }

        val notFoundNodes = findNodesByTexts(
            root,
            listOf(
                "chưa đăng ký",
                "không tìm thấy",
                "không tồn tại",
                "Số điện thoại chưa",
                "not found",
                "invalid",
                "không hợp lệ"
            )
        )
        if (notFoundNodes.isNotEmpty()) {
            pendingActionMode = null
            onScanDetected?.invoke(ZaloScanStatus.NO_ZALO)
            return
        }

        val inputs = findEditTexts(root)
        if (inputs.isNotEmpty()) {
            if (mode == "SCAN") {
                pendingActionMode = null
                onScanDetected?.invoke(ZaloScanStatus.HAS_ZALO)
                return
            } else if (mode == "SEND" || mode == "SEND_CHAT") {
                val input = inputs.firstOrNull { it.isEditable } ?: inputs.firstOrNull()
                if (input != null && pendingMessage.isNotBlank()) {
                    val args = Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, pendingMessage)
                    }
                    input.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                    input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                    val sendBtn = findSendButton(root)
                    if (sendBtn != null) {
                        sendBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        pendingActionMode = null
                        onScanDetected?.invoke(ZaloScanStatus.SENT)
                    }
                }
                return
            }
        }

        val chatNodes = findNodesByTexts(root, listOf("Nhắn tin", "Chat"))
        if (chatNodes.isNotEmpty()) {
            if (mode == "SCAN") {
                pendingActionMode = null
                onScanDetected?.invoke(ZaloScanStatus.HAS_ZALO)
                return
            } else if (mode == "SEND") {
                pendingActionMode = "SEND_CHAT"
                chatNodes.firstOrNull()?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
        }
    }

    private fun findSendButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val byText = findNodesByTexts(root, listOf("Gửi", "Send")).firstOrNull { it.isClickable }
        if (byText != null) return byText
        return findClickableByContentDesc(root, listOf("Gửi", "Send"))
    }

    private fun findClickableByContentDesc(node: AccessibilityNodeInfo, keywords: List<String>): AccessibilityNodeInfo? {
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (node.isClickable && keywords.any { desc.contains(it.lowercase()) }) {
            return node
        }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                val hit = findClickableByContentDesc(child, keywords)
                if (hit != null) return hit
            }
        }
        return null
    }

    private fun findNodesByTexts(root: AccessibilityNodeInfo, keywords: List<String>): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        for (kw in keywords) {
            result.addAll(root.findAccessibilityNodeInfosByText(kw))
        }
        return result
    }

    private fun findEditTexts(node: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val list = mutableListOf<AccessibilityNodeInfo>()
        if (node.className?.contains("EditText") == true) list.add(node)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { list.addAll(findEditTexts(it)) }
        }
        return list
    }

    override fun onInterrupt() {
        _serviceConnected.value = false
    }

    override fun onDestroy() {
        super.onDestroy()
        _serviceConnected.value = false
    }
}

package com.simflow.sms.engine

import com.simflow.sms.model.Carrier
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object VietnamCarrierDetector {

    private val viettelPrefixes = setOf(
        "086", "096", "097", "098",
        "032", "033", "034", "035", "036", "037", "038", "039"
    )
    private val vinaphonePrefixes = setOf(
        "088", "091", "094",
        "081", "082", "083", "084", "085"
    )
    private val mobifonePrefixes = setOf(
        "089", "090", "093",
        "070", "076", "077", "078", "079"
    )
    private val vietnamobilePrefixes = setOf(
        "092", "056", "058", "052"
    )

    fun normalizePhone(raw: String): String {
        val digitsOnly = raw.trim().replace(Regex("[^0-9+]"), "")
        return when {
            digitsOnly.startsWith("+84") -> "0" + digitsOnly.removePrefix("+84")
            digitsOnly.startsWith("84") && digitsOnly.length >= 11 -> "0" + digitsOnly.removePrefix("84")
            digitsOnly.length == 9 && !digitsOnly.startsWith("0") -> "0$digitsOnly"
            else -> digitsOnly
        }
    }

    fun isValidVnPhone(normalized: String): Boolean {
        return normalized.matches(Regex("^0[0-9]{9,10}$"))
    }

    fun detectCarrier(rawPhone: String): Carrier {
        val phone = normalizePhone(rawPhone)
        if (phone.length < 3) return Carrier.OTHER
        val prefix = phone.substring(0, 3)
        return when {
            prefix in viettelPrefixes -> Carrier.VIETTEL
            prefix in vinaphonePrefixes -> Carrier.VINAPHONE
            prefix in mobifonePrefixes -> Carrier.MOBIFONE
            prefix in vietnamobilePrefixes -> Carrier.VIETNAMOBILE
            else -> Carrier.OTHER
        }
    }

    fun detectCarrierFromName(carrierName: String): Carrier {
        val lower = carrierName.lowercase()
        return when {
            "viettel" in lower -> Carrier.VIETTEL
            "vina" in lower || "vnpt" in lower -> Carrier.VINAPHONE
            "mobi" in lower -> Carrier.MOBIFONE
            "vietnamobile" in lower || "vnm" in lower -> Carrier.VIETNAMOBILE
            else -> Carrier.OTHER
        }
    }

    fun removeVietnameseAccents(input: String): String {
        val replaced = input
            .replace('đ', 'd')
            .replace('Đ', 'D')
        val normalized = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    /**
     * Resolves Spin-Text blocks like {Chào|Xin chào|Gửi} into a random choice,
     * while leaving placeholders without '|' intact.
     */
    fun resolveSpinText(input: String): String {
        val spinRegex = Regex("\\{([^{}]*\\|[^{}]*)\\}")
        var current = input
        var guard = 0
        while (guard < 5 && spinRegex.containsMatchIn(current)) {
            current = spinRegex.replace(current) { match ->
                val options = match.groupValues[1].split('|').map { it.trim() }.filter { it.isNotEmpty() }
                if (options.isEmpty()) "" else options.random()
            }
            guard++
        }
        return current
    }

    private fun formatOffsetDate(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)
    }

    /**
     * Checks if template contains any hardcoded dd/MM/yyyy date strictly before today.
     * Returns the first expired date string found, or null if all dates are valid/dynamic.
     */
    fun findExpiredHardcodedDate(template: String): String? {
        val regex = Regex("\\b(\\d{1,2})/(\\d{1,2})/(\\d{4})\\b")
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply { isLenient = false }
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        for (match in regex.findAll(template)) {
            val dateStr = match.value
            val parsed = runCatching { sdf.parse(dateStr) }.getOrNull() ?: continue
            if (parsed.before(todayCal.time)) {
                return dateStr
            }
        }
        return null
    }

    fun replaceExpiredDatesWithTomorrow(template: String): String {
        val expired = findExpiredHardcodedDate(template) ?: return template
        val regex = Regex("\\b(\\d{1,2})/(\\d{1,2})/(\\d{4})\\b")
        return regex.replace(template) { m ->
            if (m.value == expired) "{ngay_mai}" else m.value
        }
    }

    fun renderMessage(
        template: String,
        cccd: String = "",
        name: String,
        phone: String,
        note: String,
        stripDiacritics: Boolean
    ): String {
        val safeCccd = cccd.ifBlank { "xxxx" }
        val safeName = name.ifBlank { "Quý khách" }
        var rendered = resolveSpinText(template)
            .replace("{hom_nay}", formatOffsetDate(0), ignoreCase = true)
            .replace("{ngay_mai}", formatOffsetDate(1), ignoreCase = true)
            .replace("{sau_2_ngay}", formatOffsetDate(2), ignoreCase = true)
            .replace("{sau_3_ngay}", formatOffsetDate(3), ignoreCase = true)
            .replace("{aaa}", safeCccd, ignoreCase = true)
            .replace("{cccd}", safeCccd, ignoreCase = true)
            .replace("{bbb}", safeName, ignoreCase = true)
            .replace("{ten}", safeName, ignoreCase = true)
            .replace("{name}", safeName, ignoreCase = true)
            .replace("{ccc}", phone, ignoreCase = true)
            .replace("{sdt}", phone, ignoreCase = true)
            .replace("{phone}", phone, ignoreCase = true)
            .replace("{ghi_chu}", note, ignoreCase = true)
            .replace("{note}", note, ignoreCase = true)

        // Also support bare placeholders aaa, bbb, ccc as whole words
        rendered = Regex("\\baaa\\b", RegexOption.IGNORE_CASE).replace(rendered, Regex.escapeReplacement(safeCccd))
        rendered = Regex("\\bbbb\\b", RegexOption.IGNORE_CASE).replace(rendered, Regex.escapeReplacement(safeName))
        rendered = Regex("\\bccc\\b", RegexOption.IGNORE_CASE).replace(rendered, Regex.escapeReplacement(phone))

        return if (stripDiacritics) removeVietnameseAccents(rendered) else rendered
    }

    fun countSegments(message: String): Int {
        if (message.isEmpty()) return 0
        val isAscii = message.all { it.code in 0..127 }
        val singleLimit = if (isAscii) 160 else 70
        val multiLimit = if (isAscii) 153 else 67
        return if (message.length <= singleLimit) 1
        else ((message.length + multiLimit - 1) / multiLimit)
    }
}

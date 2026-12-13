package com.simflow.sms.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object VoicebotClient {

    suspend fun triggerCall(
        endpointUrl: String,
        apiKey: String,
        campaignId: String,
        phone: String,
        customerName: String,
        cccd: String,
        renderedScript: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl.trim()
        val cleanKey = apiKey.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Chưa nhập Endpoint URL tổng đài Voicebot trong Cài đặt"))
        }
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Chưa nhập API Key tổng đài Voicebot trong Cài đặt"))
        }

        runCatching {
            val url = URL(cleanUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $cleanKey")
                setRequestProperty("x-api-key", cleanKey)
            }

            val payload = JSONObject().apply {
                if (campaignId.isNotBlank()) put("campaign_id", campaignId.trim())
                put("phone", phone)
                put("to", phone)
                put("customer_name", customerName)
                put("cccd", cccd)
                put("script", renderedScript)
                put("text", renderedScript)
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${raw.take(120)}")
            }
            "Đã đẩy lệnh gọi ($code)"
        }
    }
}

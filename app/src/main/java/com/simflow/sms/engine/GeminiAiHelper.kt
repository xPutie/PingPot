package com.simflow.sms.engine

import com.simflow.sms.model.AiApiKeyEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiAiHelper {

    fun detectProvider(apiKey: String): String {
        val k = apiKey.trim()
        return when {
            k.startsWith("gsk_", ignoreCase = true) -> "Groq"
            k.startsWith("sk-or-", ignoreCase = true) -> "OpenRouter"
            else -> "Gemini"
        }
    }

    suspend fun generateSmsTemplateWithKeys(
        keys: List<AiApiKeyEntry>,
        tone: String,
        referenceBody: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Chưa thêm API Key AI nào trong tab Cài đặt"))
        }

        val prompt = buildString {
            append("Bạn là chuyên gia soạn tin nhắn SMS nhắc thanh toán chuyên nghiệp tại Việt Nam. ")
            append("Hãy viết MỘT mẫu tin nhắn SMS mới hoàn toàn (khác cách diễn đạt với mẫu tham khảo nhưng giữ đúng thông tin liên hệ/nội dung cốt lõi) theo phong cách: $tone. ")
            append("BẮT BUỘC giữ nguyên các biến sau đúng chính tả: bbb (tên khách hàng), {ngay_mai} (hạn ngày mai), và có thể dùng aaa (CCCD), ccc (SĐT) nếu phù hợp. ")
            append("Viết tiếng Việt không dấu (hoặc dễ đọc qua SMS), độ dài 150-280 ký tự, KHÔNG giải thích thêm, KHÔNG dùng dấu ngoặc kép bao quanh.\n")
            if (referenceBody.isNotBlank()) {
                append("Mẫu tham khảo: $referenceBody")
            }
        }

        var lastErr = "Không kết nối được AI"
        for (entry in keys) {
            val res = when (entry.provider.lowercase()) {
                "groq" -> callOpenAiCompatible(
                    url = "https://api.groq.com/openai/v1/chat/completions",
                    apiKey = entry.apiKey,
                    model = "llama-3.3-70b-versatile",
                    prompt = prompt
                )
                "openrouter" -> callOpenAiCompatible(
                    url = "https://openrouter.ai/api/v1/chat/completions",
                    apiKey = entry.apiKey,
                    model = "meta-llama/llama-3.3-70b-instruct:free",
                    prompt = prompt
                )
                else -> callGemini(entry.apiKey, prompt)
            }
            if (res.isSuccess) {
                return@withContext Result.success(entry.provider to res.getOrThrow())
            } else {
                lastErr = "${entry.provider}: ${res.exceptionOrNull()?.message ?: "Lỗi"}"
            }
        }
        Result.failure(IllegalStateException(lastErr))
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        prompt: String
    ): Result<String> = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
        }
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.7)
            put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", prompt)
                )
            )
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
            it.write(payload.toString())
            it.flush()
        }
        val code = conn.responseCode
        val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
            val errMsg = runCatching {
                JSONObject(raw).optJSONObject("error")?.optString("message")
            }.getOrNull().orEmpty()
            throw IllegalStateException(errMsg.ifBlank { "HTTP $code" })
        }

        val text = JSONObject(raw)
            .optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.trim()
            ?.removeSurrounding("\"")
            .orEmpty()
        if (text.isBlank()) throw IllegalStateException("AI không trả về nội dung")
        text
    }

    private fun discoverAvailableGeminiModels(apiKey: String): List<String> {
        val discovered = runCatching {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models?key=${apiKey.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code !in 200..299) return@runCatching emptyList()

            val arr = JSONObject(raw).optJSONArray("models") ?: return@runCatching emptyList()
            val candidates = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").removePrefix("models/")
                val methods = obj.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                if ("generateContent" in methods &&
                    name.contains("gemini", ignoreCase = true) &&
                    !name.contains("image", ignoreCase = true) &&
                    !name.contains("tts", ignoreCase = true) &&
                    !name.contains("embedding", ignoreCase = true)
                ) {
                    candidates.add(name)
                }
            }
            candidates.sortedByDescending {
                when {
                    it.contains("flash") && it.contains("3") -> 5
                    it.contains("flash") && it.contains("2.5") -> 4
                    it.contains("flash") && it.contains("2.0") -> 3
                    it.contains("flash") -> 2
                    else -> 1
                }
            }
        }.getOrDefault(emptyList())

        val defaults = listOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.0-flash-lite")
        return (discovered + defaults).distinct()
    }

    private fun callGemini(apiKey: String, prompt: String): Result<String> {
        val cleanKey = apiKey.trim()
        val models = discoverAvailableGeminiModels(cleanKey)
        var lastError = "Không kết nối được Gemini"

        for (modelName in models.take(4)) {
            val attempt = runCatching {
                val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$cleanKey")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                val payload = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", prompt))
                            )
                        )
                    )
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                    it.write(payload.toString())
                    it.flush()
                }
                val code = conn.responseCode
                val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                conn.disconnect()

                if (code !in 200..299) {
                    val errMsg = runCatching {
                        JSONObject(raw).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    throw IllegalStateException(errMsg.ifBlank { "HTTP $code" })
                }

                val text = JSONObject(raw)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                    ?.removeSurrounding("\"")
                    .orEmpty()
                if (text.isBlank()) throw IllegalStateException("AI không trả về nội dung")
                text
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()?.message ?: lastError
        }
        return Result.failure(IllegalStateException(lastError))
    }
}

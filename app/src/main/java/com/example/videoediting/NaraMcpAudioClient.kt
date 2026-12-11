package com.example.videoediting

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger

/**
 * Minimal Nara MCP Streamable HTTP client.
 *
 * The MCP URL contains the user's credential, so it is supplied at runtime only
 * and is never written to source, logs, or error messages.
 */
internal class NaraMcpAudioClient(private val mcpUrl: String) {
    private val normalizedUrl = mcpUrl.trim()
    private val requestId = AtomicInteger(1)

    suspend fun synthesizeToFile(
        voiceId: String,
        text: String,
        destination: File,
        onProgress: (Int) -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(normalizedUrl.startsWith("https://")) {
                "Nara MCP URL သည် https:// ဖြင့် စရပါမည်"
            }
            require(normalizedUrl.contains("/api/mcp/")) {
                "Nara MCP URL မမှန်ပါ။ naraaudio.app/api/mcp/... ပုံစံဖြစ်ရပါမည်"
            }
            require(text.isNotBlank()) { "TTS စာသားမရှိပါ" }
            require(text.length <= 1_000) { "Nara MCP generate_speech သည် စာလုံး ၁,၀၀၀ အထိသာ လက်ခံပါသည်" }

            // MCP Streamable HTTP currently accepts stateless JSON-RPC calls.
            // Initialize first so this remains compatible if the endpoint later
            // starts requiring a negotiated session.
            rpc("initialize", JSONObject().apply {
                put("protocolVersion", "2025-06-18")
                put("capabilities", JSONObject())
                put("clientInfo", JSONObject().apply {
                    put("name", "VideoEditing-")
                    put("version", "1.0")
                })
            })

            val actualVoiceId = mcpVoiceId(voiceId)
            val result = rpc("tools/call", JSONObject().apply {
                put("name", "generate_speech")
                put("arguments", JSONObject().apply {
                    put("text", text)
                    put("voice_id", actualVoiceId)
                    put("confirm", true)
                })
            })
            if (result.optBoolean("isError", false)) {
                error(extractText(result).ifBlank { "Nara MCP generate_speech မအောင်မြင်ပါ" })
            }
            onProgress(55)
            val payload = extractSpeechPayload(result)
            val audioUrl = payload.optString("url").ifBlank {
                payload.optString("audio_url")
            }
            require(audioUrl.startsWith("https://") || audioUrl.startsWith("http://")) {
                "Nara MCP မှ အသံဖိုင် URL မပြန်ပါ"
            }
            download(audioUrl, destination, onProgress)
        }
    }

    private fun rpc(method: String, params: JSONObject): JSONObject {
        val request = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", requestId.getAndIncrement())
            put("method", method)
            put("params", params)
        }
        val connection = (URL(normalizedUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 180_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json, text/event-stream")
        }
        try {
            connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val response = runCatching {
                (if (code in 200..299) connection.inputStream else (connection.errorStream ?: connection.inputStream))
                    .bufferedReader().use { it.readText() }
            }.getOrDefault("")
            if (code !in 200..299) {
                error("Nara MCP error ($code): ${response.take(240)}")
            }
            val jsonText = response.trim().removePrefix("data:").trim()
            val json = JSONObject(jsonText)
            if (json.has("error")) error(json.optJSONObject("error")?.optString("message") ?: "MCP JSON-RPC error")
            return json.optJSONObject("result") ?: error("Nara MCP result မရှိပါ")
        } finally {
            connection.disconnect()
        }
    }

    private fun extractSpeechPayload(result: JSONObject): JSONObject {
        val content = result.optJSONArray("content") ?: JSONArray()
        for (i in 0 until content.length()) {
            val item = content.optJSONObject(i) ?: continue
            val text = item.optString("text")
            if (text.isBlank()) continue
            runCatching {
                val parsed = JSONObject(text)
                if (parsed.has("url") || parsed.has("audio_url")) return parsed
            }
        }
        error(extractText(result).ifBlank { "Nara MCP အသံရလဒ်ကို ဖတ်၍မရပါ" })
    }

    private fun extractText(result: JSONObject): String {
        val content = result.optJSONArray("content") ?: return ""
        return (0 until content.length()).joinToString(" ") { content.optJSONObject(it)?.optString("text") ?: "" }.trim()
    }

    private fun download(audioUrl: String, destination: File, onProgress: (Int) -> Unit) {
        val connection = (URL(audioUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 180_000
            setRequestProperty("Accept", "audio/wav, audio/*, application/octet-stream")
        }
        val partial = File(destination.parentFile, "${destination.name}.part")
        try {
            val code = connection.responseCode
            require(code in 200..299) { "Nara MCP audio download error ($code)" }
            val total = connection.contentLengthLong
            destination.parentFile?.mkdirs()
            connection.inputStream.use { input ->
                FileOutputStream(partial, false).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    var count: Int
                    while (input.read(buffer).also { count = it } >= 0) {
                        if (count == 0) continue
                        output.write(buffer, 0, count)
                        copied += count
                        onProgress(if (total > 0) (55 + (copied * 44 / total).toInt()).coerceIn(55, 99) else 80)
                    }
                    output.fd.sync()
                }
            }
            require(partial.length() > 44L) { "Nara MCP မှ WAV အသံဖိုင်အလွတ် ပြန်လာပါသည်" }
            if (destination.exists()) destination.delete()
            check(partial.renameTo(destination)) { "Nara MCP WAV ဖိုင်ကို သိမ်း၍မရပါ" }
            onProgress(100)
        } finally {
            connection.disconnect()
            partial.delete()
        }
    }

    private fun mcpVoiceId(id: String): String = when (id.lowercase()) {
        "eaindar" -> "eaindra"
        "thiri" -> "thri"
        "tharthar" -> "thar-thar"
        "meemee" -> "mee-mee"
        else -> id
    }
}

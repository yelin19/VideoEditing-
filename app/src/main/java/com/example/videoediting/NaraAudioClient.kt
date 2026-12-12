package com.example.videoediting

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.json.JSONArray
import org.json.JSONObject

internal data class NaraRemoteVoice(
    val voiceId: String,
    val name: String,
    val category: String,
    val gender: String,
    val description: String
)

internal data class NaraUserAccount(
    val balance: String,
    val charsPerCredit: Int
)

/**
 * Nara TTS client for a server-side proxy.
 *
 * The Android app never receives or stores the Nara API key. The configured
 * proxy is expected to authenticate with Nara and return the WAV response.
 * Expected proxy route: POST {baseUrl}/api/v1/text-to-speech/{voice_id}
 */
internal class NaraAudioClient(
    private val baseUrl: String,
    private val apiKey: String = ""
) {
    private val normalizedBaseUrl = baseUrl.trim().trimEnd('/')

    suspend fun fetchVoices(): Result<List<NaraRemoteVoice>> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val json = getJson("$normalizedBaseUrl/api/v1/voices")
                val voices = json.optJSONArray("voices") ?: JSONArray()
                buildList {
                    for (index in 0 until voices.length()) {
                        val item = voices.optJSONObject(index) ?: continue
                        val voiceId = item.optString("voice_id").trim()
                        if (voiceId.isBlank()) continue
                        add(
                            NaraRemoteVoice(
                                voiceId = voiceId,
                                name = item.optString("name", voiceId).trim().ifBlank { voiceId },
                                category = item.optString("category").trim(),
                                gender = item.optString("gender").trim(),
                                description = item.optString("description").trim()
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchUserAccount(): Result<NaraUserAccount> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val json = getJson("$normalizedBaseUrl/api/v1/user")
                NaraUserAccount(
                    balance = json.opt("balance")?.toString()?.takeIf { it != "null" } ?: "—",
                    charsPerCredit = json.optInt("chars_per_credit", 0)
                )
            }
        }

    private fun getJson(endpoint: String): JSONObject {
        require(endpoint.startsWith("https://")) { "Nara REST URL သည် https:// ဖြင့် စရပါမည်" }
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("Accept", "application/json")
            if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
        }
        return try {
            val responseCode = connection.responseCode
            val body = (if (responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (responseCode !in 200..299) {
                val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                    ?: body.take(240).ifBlank { "HTTP $responseCode" }
                error("Nara REST error ($responseCode): $detail")
            }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun synthesizeToFile(
        voiceId: String,
        text: String,
        destination: File,
        delivery: String? = null,
        onProgress: (Int) -> Unit = {}
    ): Result<Unit> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            require(normalizedBaseUrl.startsWith("https://")) {
                "Nara proxy URL သည် https:// ဖြင့် စရပါမည်"
            }
            require(text.isNotBlank()) { "TTS စာသားမရှိပါ" }
            val encodedVoice = URLEncoder.encode(voiceId, "UTF-8").replace("+", "%20")
            val endpoint = "$normalizedBaseUrl/api/v1/text-to-speech/$encodedVoice"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 180_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "audio/wav, application/json")
                if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            }
            try {
                val body = JSONObject().apply {
                    put("model", "nara-drama-1")
                    put("text", text)
                    if (!delivery.isNullOrBlank()) put("delivery", delivery)
                }.toString().toByteArray(Charsets.UTF_8)
                connection.outputStream.use { it.write(body) }
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    val errorText = runCatching {
                        (connection.errorStream ?: connection.inputStream).bufferedReader().use { it.readText() }
                    }.getOrDefault("")
                    val detail = runCatching { JSONObject(errorText).optJSONObject("error")?.optString("message") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: errorText.take(240).ifBlank { "HTTP $responseCode" }
                    error("Nara proxy error ($responseCode): $detail")
                }
                val contentLength = connection.contentLengthLong
                destination.parentFile?.mkdirs()
                val partial = File(destination.parentFile, "${destination.name}.part")
                connection.inputStream.use { input ->
                    FileOutputStream(partial, false).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } >= 0) {
                            if (read == 0) continue
                            output.write(buffer, 0, read)
                            copied += read
                            val percent = if (contentLength > 0) ((copied * 100L) / contentLength).toInt() else 50
                            onProgress(percent.coerceIn(1, 99))
                        }
                        output.fd.sync()
                    }
                }
                require(partial.length() > 44L) { "Nara မှ WAV အသံဖိုင်အလွတ် ပြန်လာပါသည်" }
                if (destination.exists()) destination.delete()
                check(partial.renameTo(destination)) { "Nara WAV ဖိုင်ကို သိမ်း၍မရပါ" }
                onProgress(100)
            } finally {
                connection.disconnect()
            }
        }
    }

    /** Streams nara-mini-2 raw PCM and wraps it as a 24 kHz mono WAV file. */
    suspend fun streamMini2ToWav(
        voiceId: String,
        text: String,
        destination: File,
        onProgress: (Int) -> Unit = {}
    ): Result<Unit> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            require(normalizedBaseUrl.startsWith("https://")) {
                "Nara proxy URL သည် https:// ဖြင့် စရပါမည်"
            }
            require(text.isNotBlank()) { "TTS စာသားမရှိပါ" }
            require(text.length <= 5_000) { "nara-mini-2 သည် စာလုံး ၅,၀၀၀ အထိသာ လက်ခံပါသည်" }
            val encodedVoice = URLEncoder.encode(voiceId, "UTF-8").replace("+", "%20")
            val endpoint = "$normalizedBaseUrl/api/v1/text-to-speech/$encodedVoice"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 180_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/octet-stream")
                if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            }
            val pcm = File(destination.parentFile, "${destination.name}.pcm.part")
            try {
                val body = JSONObject().apply {
                    put("model", "nara-mini-2")
                    put("stream", true)
                    put("text", text)
                }.toString().toByteArray(Charsets.UTF_8)
                connection.outputStream.use { it.write(body) }
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    val errorText = runCatching {
                        (connection.errorStream ?: connection.inputStream).bufferedReader().use { it.readText() }
                    }.getOrDefault("")
                    val detail = runCatching { JSONObject(errorText).optJSONObject("error")?.optString("message") }
                        .getOrNull()?.takeIf { it.isNotBlank() }
                        ?: errorText.take(240).ifBlank { "HTTP $responseCode" }
                    error("Nara Mini 2 proxy error ($responseCode): $detail")
                }
                destination.parentFile?.mkdirs()
                FileOutputStream(pcm, false).use { output ->
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } >= 0) {
                            if (read == 0) continue
                            output.write(buffer, 0, read)
                            total += read
                            onProgress((50 + (total / 8192L).toInt()).coerceIn(1, 95))
                        }
                        output.fd.sync()
                    }
                }
                require(pcm.length() >= 2L) { "Nara Mini 2 မှ PCM အသံမရပါ" }
                writePcmAsWav(pcm, destination)
                onProgress(100)
            } finally {
                connection.disconnect()
                pcm.delete()
            }
        }
    }

    private fun writePcmAsWav(pcm: File, destination: File) {
        val dataLength = pcm.length().coerceAtMost(0xFFFFFFFFL)
        destination.parentFile?.mkdirs()
        FileOutputStream(destination, false).use { output ->
            output.write(ByteArray(44))
            pcm.inputStream().use { input -> input.copyTo(output, 64 * 1024) }
            output.fd.sync()
        }
        RandomAccessFile(destination, "rw").use { file ->
            file.seek(0)
            file.writeBytes("RIFF")
            file.writeIntLE((36L + dataLength).toInt())
            file.writeBytes("WAVEfmt ")
            file.writeIntLE(16)
            file.writeShortLE(1)
            file.writeShortLE(1)
            file.writeIntLE(24_000)
            file.writeIntLE(48_000)
            file.writeShortLE(2)
            file.writeShortLE(16)
            file.writeBytes("data")
            file.writeIntLE(dataLength.toInt())
        }
    }

    private fun RandomAccessFile.writeIntLE(value: Int) {
        write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array())
    }

    private fun RandomAccessFile.writeShortLE(value: Int) {
        write(ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(value.toShort()).array())
    }
}

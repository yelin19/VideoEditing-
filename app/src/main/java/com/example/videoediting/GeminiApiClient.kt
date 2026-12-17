package com.example.videoediting

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal Gemini REST client used by the staged dubbing workflow.
 * The API key is supplied by the user at runtime and is never compiled into the APK.
 */
internal class GeminiApiClient(
    private val apiKey: String,
    private val model: String = "gemini-2.5-flash"
) {
    private val baseUrl = "https://generativelanguage.googleapis.com/v1beta/models"

    suspend fun transcribeAudio(audioFile: File, mimeType: String, prompt: String): String =
        generateWithAudio(audioFile, mimeType, prompt)

    suspend fun translateScript(script: String, prompt: String): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Gemini API key is missing." }
        val fullPrompt = "$prompt\n\nSOURCE SCRIPT:\n$script"
        postGenerateContent(
            JSONObject().put(
                "contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", fullPrompt)))
                )
            )
        )
    }

    private suspend fun generateWithAudio(audioFile: File, mimeType: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            require(apiKey.isNotBlank()) { "Gemini API key is missing." }
            require(audioFile.isFile && audioFile.length() > 0L) { "Extracted audio file is missing or empty." }
            // Gemini inline requests are limited to 20 MB. The app extracts five-minute
            // chunks, so normal AAC chunks remain comfortably below this limit.
            require(audioFile.length() <= 19L * 1024L * 1024L) {
                "This audio part is over Gemini's 20 MB inline limit. Use a shorter audio part."
            }
            val encoded = Base64.encodeToString(audioFile.readBytes(), Base64.NO_WRAP)
            val parts = JSONArray()
                .put(JSONObject().put("text", prompt))
                .put(JSONObject().put("inline_data", JSONObject()
                    .put("mime_type", mimeType)
                    .put("data", encoded)))
            postGenerateContent(JSONObject().put(
                "contents", JSONArray().put(JSONObject().put("parts", parts))
            ))
        }

    private fun postGenerateContent(body: JSONObject): String {
        val connection = (URL("$baseUrl/$model:generateContent?key=${urlEncode(apiKey)}")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 180_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val responseCode = connection.responseCode
            val responseText = (if (responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (responseCode !in 200..299) {
                val detail = runCatching { JSONObject(responseText).optString("message") }.getOrNull()
                error("Gemini request failed ($responseCode): ${detail?.takeIf { it.isNotBlank() } ?: responseText.take(300)}")
            }
            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates") ?: error("Gemini returned no candidates.")
            val candidate = candidates.optJSONObject(0) ?: error("Gemini returned an empty response.")
            val parts = candidate.optJSONObject("content")?.optJSONArray("parts")
                ?: error("Gemini response did not contain text.")
            return buildString {
                for (index in 0 until parts.length()) {
                    parts.optJSONObject(index)?.optString("text")?.takeIf { it.isNotBlank() }?.let(::append)
                }
            }.trim().ifBlank { error("Gemini returned empty text.") }
        } finally {
            connection.disconnect()
        }
    }

    private fun urlEncode(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name())
}

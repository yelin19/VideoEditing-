package com.example.videoediting

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class YelinvoiceVoicePackState(
    val id: String,
    val displayName: String,
    val sizeLabel: String = "~173 MB"
)

internal val YelinvoiceVoicePacks = listOf(
    YelinvoiceVoicePackState("shoon", "Shoon"),
    YelinvoiceVoicePackState("thazin", "Thazin"),
    YelinvoiceVoicePackState("ko-banyar", "Ko Banyar"),
    YelinvoiceVoicePackState("htet-myat", "Htet Myat")
)

private const val MODEL_ROOT = "https://huggingface.co/yelin201875/Yelinvoice/resolve/main/onnx"
private val MODEL_FILES = listOf("encoder.onnx", "decoder.onnx", "voice.json")

internal fun yelinvoicePackDirectory(context: Context, voice: String): File =
    File(context.filesDir, "yelinvoice/voices/$voice")

internal fun isYelinvoiceVoiceInstalled(context: Context, voice: String): Boolean {
    val directory = yelinvoicePackDirectory(context, voice)
    return MODEL_FILES.all { File(directory, it).isFile && File(directory, it).length() > 1024L }
}

internal suspend fun downloadYelinvoiceVoice(
    context: Context,
    voice: String,
    onProgress: (Float) -> Unit
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        require(voice in YelinvoiceVoices) { "Unknown voice: $voice" }
        val directory = yelinvoicePackDirectory(context, voice).apply { mkdirs() }
        MODEL_FILES.forEachIndexed { fileIndex, fileName ->
            val target = File(directory, fileName)
            val partial = File(directory, "$fileName.part")
            val connection = (URL("$MODEL_ROOT/$voice/$fileName?download=true").openConnection() as HttpURLConnection).apply {
                connectTimeout = 30_000
                readTimeout = 120_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                connection.connect()
                check(connection.responseCode in 200..299) { "Download failed (${connection.responseCode}) for $voice/$fileName" }
                val total = connection.contentLengthLong.coerceAtLeast(1L)
                connection.inputStream.use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(128 * 1024)
                        var copied = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } >= 0) {
                            if (read == 0) continue
                            output.write(buffer, 0, read)
                            copied += read
                            val fileProgress = (copied.toFloat() / total).coerceIn(0f, 1f)
                            onProgress(((fileIndex + fileProgress) / MODEL_FILES.size).coerceIn(0f, 1f))
                        }
                        output.fd.sync()
                    }
                }
                check(partial.length() > 1024L) { "Downloaded file is empty: $fileName" }
                if (target.exists()) target.delete()
                check(partial.renameTo(target)) { "Unable to install $fileName" }
            } finally {
                connection.disconnect()
            }
        }
        onProgress(1f)
    }
}

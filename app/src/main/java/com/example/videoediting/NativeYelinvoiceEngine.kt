package com.example.videoediting

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/** Native encoder/decoder path used for fast offline subtitle generation. */
internal class NativeYelinvoiceEngine(private val modelDirectory: File) : AutoCloseable {
    private val environment = OrtEnvironment.getEnvironment()
    private val options = OrtSession.SessionOptions().apply {
        setIntraOpNumThreads(2)
        setInterOpNumThreads(1)
    }
    private val encoder = environment.createSession(File(modelDirectory, "encoder.onnx").absolutePath, options)
    private val decoder = environment.createSession(File(modelDirectory, "decoder.onnx").absolutePath, options)

    fun synthesize(
        tokens: LongArray,
        style: FloatArray,
        outputFile: File,
        speed: Float,
        pitchSemitones: Float = 0f,
        onProgress: (Int, String) -> Unit = { _, _ -> }
    ) {
        require(tokens.isNotEmpty()) { "No phoneme tokens" }
        require(tokens.size <= 508) { "Too many phoneme tokens" }
        require(style.size == 256) { "Invalid voice style" }
        outputFile.parentFile?.mkdirs()
        onProgress(35, "Native generating")

        val padded = LongArray(tokens.size + 2)
        tokens.copyInto(padded, destinationOffset = 1)
        val tokenTensor = longTensor(padded, longArrayOf(1, padded.size.toLong()))
        val styleTensor = floatTensor(style, longArrayOf(1, style.size.toLong()))
        val encoded = try {
            encoder.run(mapOf("tokens" to tokenTensor, "style" to styleTensor)).use { result ->
                val durations = readLongs(result.get("durations").get() as OnnxTensor)
                val prosody = readFloats(result.get("prosody").get() as OnnxTensor)
                val text = readFloats(result.get("text").get() as OnnxTensor)
                Triple(durations, prosody, text)
            }
        } finally {
            tokenTensor.close()
            styleTensor.close()
        }
        onProgress(60, "Native encoded")

        val durations = encoded.first
        require(durations.size == padded.size && durations.all { it >= 1L }) { "Invalid predicted duration" }
        val frameCount = durations.sum().toInt()
        require(frameCount in 1..20_000) { "Invalid predicted duration" }
        val encodedProsody = repeatFrames(encoded.second, 640, durations.size, durations, frameCount)
        val encodedText = repeatFrames(encoded.third, 512, durations.size, durations, frameCount)
        val pTensor = floatTensor(encodedProsody, longArrayOf(1, 640, frameCount.toLong()))
        val tTensor = floatTensor(encodedText, longArrayOf(1, 512, frameCount.toLong()))
        val sTensor = floatTensor(style, longArrayOf(1, style.size.toLong()))
        val samples = try {
            decoder.run(mapOf("prosody" to pTensor, "text" to tTensor, "style" to sTensor)).use { result ->
                readFloats(result.get("audio").get() as OnnxTensor)
            }
        } finally {
            pTensor.close()
            tTensor.close()
            sTensor.close()
        }
        require(samples.size >= 2_400 && samples.all { it.isFinite() }) { "Invalid generated audio" }
        val pitched = adjustPitch(samples, pitchSemitones)
        val adjusted = adjustSpeed(pitched, speed)
        onProgress(78, "Audio generated")
        writeWav(outputFile, adjusted, 24_000)
        onProgress(90, "Encoding")
    }

    private fun readLongs(tensor: OnnxTensor): LongArray {
        val buffer = tensor.longBuffer.duplicate().apply { position(0) }
        return LongArray(buffer.remaining()) { buffer.get() }
    }

    private fun readFloats(tensor: OnnxTensor): FloatArray {
        val buffer = tensor.floatBuffer.duplicate().apply { position(0) }
        return FloatArray(buffer.remaining()) { buffer.get() }
    }

    private fun longTensor(values: LongArray, shape: LongArray): OnnxTensor {
        val buffer = ByteBuffer.allocateDirect(values.size * 8).order(ByteOrder.nativeOrder()).asLongBuffer()
        buffer.put(values).rewind()
        return OnnxTensor.createTensor(environment, buffer, shape)
    }

    private fun floatTensor(values: FloatArray, shape: LongArray): OnnxTensor {
        val buffer = ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(values).rewind()
        return OnnxTensor.createTensor(environment, buffer, shape)
    }

    private fun repeatFrames(source: FloatArray, channels: Int, sourceFrames: Int, durations: LongArray, outputFrames: Int): FloatArray {
        require(source.size == channels * sourceFrames)
        val output = FloatArray(channels * outputFrames)
        for (channel in 0 until channels) {
            var target = 0
            for (frame in 0 until sourceFrames) {
                val count = durations[frame].toInt()
                repeat(count) { output[channel * outputFrames + target++] = source[channel * sourceFrames + frame] }
            }
        }
        return output
    }

    private fun adjustSpeed(samples: FloatArray, speed: Float): FloatArray {
        val factor = speed.coerceIn(0.75f, 1.5f)
        if (kotlin.math.abs(factor - 1f) < 0.001f) return samples
        val length = max(1, (samples.size / factor).toInt())
        return FloatArray(length) { index ->
            val source = index * factor
            val left = source.toInt().coerceIn(0, samples.lastIndex)
            val right = (left + 1).coerceAtMost(samples.lastIndex)
            val fraction = source - left
            samples[left] * (1f - fraction) + samples[right] * fraction
        }
    }

    /** Simple resampling pitch shift used by the NC Voice character presets. */
    private fun adjustPitch(samples: FloatArray, semitones: Float): FloatArray {
        if (samples.isEmpty() || kotlin.math.abs(semitones) < 0.01f) return samples
        val factor = Math.pow(2.0, (semitones / 12f).toDouble()).toFloat().coerceIn(0.5f, 2f)
        val length = (samples.size / factor).toInt().coerceAtLeast(2)
        return FloatArray(length) { index ->
            val source = index * factor
            val left = source.toInt().coerceIn(0, samples.lastIndex)
            val right = (left + 1).coerceAtMost(samples.lastIndex)
            val fraction = source - left
            samples[left] * (1f - fraction) + samples[right] * fraction
        }
    }

    private fun writeWav(file: File, samples: FloatArray, sampleRate: Int) {
        var dataBytes = 0L
        BufferedOutputStream(FileOutputStream(file), 128 * 1024).use { output ->
            output.write(wavHeader(0L, sampleRate))
            val buffer = ByteArray(64 * 1024)
            var used = 0
            for (value in samples) {
                val clipped = value.coerceIn(-1f, 1f)
                val pcm = (clipped * if (clipped < 0f) 32768f else 32767f).toInt()
                buffer[used++] = (pcm and 0xff).toByte()
                buffer[used++] = ((pcm ushr 8) and 0xff).toByte()
                dataBytes += 2
                if (used == buffer.size) { output.write(buffer); used = 0 }
            }
            if (used > 0) output.write(buffer, 0, used)
        }
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(wavHeader(dataBytes, sampleRate))
        }
    }

    private fun wavHeader(dataBytes: Long, sampleRate: Int): ByteArray {
        val out = ByteArrayOutputStream(44)
        fun ascii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun int(value: Long) { repeat(4) { out.write((value shr (it * 8)).toInt() and 0xff) } }
        fun short(value: Int) { out.write(value and 0xff); out.write((value shr 8) and 0xff) }
        ascii("RIFF"); int(36 + dataBytes); ascii("WAVE"); ascii("fmt "); int(16)
        short(1); short(1); int(sampleRate.toLong()); int(sampleRate * 2L); short(2); short(16)
        ascii("data"); int(dataBytes)
        return out.toByteArray()
    }

    override fun close() {
        encoder.close()
        decoder.close()
        options.close()
    }
}

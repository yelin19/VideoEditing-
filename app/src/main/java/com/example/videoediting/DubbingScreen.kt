package com.example.videoediting

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.key
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.snapshotFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import org.json.JSONObject
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.webkit.WebViewAssetLoader
import kotlinx.coroutines.isActive
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.sin

private val DubbingPanel = Color(0xFF1B1F2C)
private val DubbingCard = Color(0xFF262B3B)
private val TimelineTrack = Color(0xFF30364A)
private val Cyan = Color(0xFF62E8FF)
private val Violet = Color(0xFFB887FF)
private fun voiceDisplayName(id: String): String = yelinvoiceDisplayName(id)
private fun defaultVoiceForSpeaker(speaker: SpeakerType, online: Boolean): String = if (online) {
    when (speaker) {
        SpeakerType.LEAD_MALE -> "kyaw-zaw"
        SpeakerType.SUPPORTING_MALE -> "ko-lwin"
        SpeakerType.LEAD_FEMALE, SpeakerType.SUPPORTING_FEMALE, SpeakerType.WOMAN -> "nadi"
        SpeakerType.CHILD_BOY -> "tharthar"
        SpeakerType.CHILD_GIRL, SpeakerType.CHILD -> "meemee"
        SpeakerType.ELDERLY -> "u-hla-than"
        else -> "kyaw-zaw"
    }
} else {
    when (speaker) {
        SpeakerType.LEAD_MALE, SpeakerType.MAN -> "ko-banyar"
        SpeakerType.SUPPORTING_MALE -> "htet-myat"
        SpeakerType.LEAD_FEMALE, SpeakerType.SUPPORTING_FEMALE, SpeakerType.WOMAN -> "thazin"
        SpeakerType.CHILD_BOY -> "htet-myat"
        SpeakerType.CHILD_GIRL, SpeakerType.CHILD -> "shoon"
        SpeakerType.ELDERLY -> "htet-myat"
        else -> "shoon"
    }
}
private fun cuesForSpeaker(cues: List<SubtitleCue>, speaker: SpeakerType): List<Int> =
    cues.indices.filter { cues[it].speaker == speaker }

@Composable
internal fun DubbingScreen(
    videoUri: Uri?,
    initialCues: List<SubtitleCue>,
    initialVoiceTracks: Map<Int, String>,
    initialVoiceOffsets: Map<Int, Long>,
    initialVoiceTrimDurations: Map<Int, Long>,
    initialVoiceTrimStarts: Map<Int, Long>,
    initialVoiceSelections: Map<Int, String>,
    initialVoiceSpeeds: Map<Int, Float>,
    initialMuteOriginal: Boolean,
    onCuesChange: (List<SubtitleCue>) -> Unit,
    onVoiceTracksChange: (Map<Int, String>) -> Unit,
    onVoiceOffsetsChange: (Map<Int, Long>) -> Unit,
    onVoiceTrimDurationsChange: (Map<Int, Long>) -> Unit,
    onVoiceTrimStartsChange: (Map<Int, Long>) -> Unit,
    onVoiceSelectionsChange: (Map<Int, String>) -> Unit,
    onVoiceSpeedsChange: (Map<Int, Float>) -> Unit,
    onMuteOriginalChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dubbingScope = rememberCoroutineScope()
    var cues by remember { mutableStateOf(initialCues) }
    val voicePaths = remember {
        mutableStateMapOf<Int, String>().apply {
            initialVoiceTracks
                .filter { (_, path) -> File(path).isFile && File(path).length() > 0L }
                .forEach { (index, path) -> put(index, path) }
        }
    }
    val voiceOffsets = remember { mutableStateMapOf<Int, Long>().apply { putAll(initialVoiceOffsets) } }
    val voiceTrimDurations = remember { mutableStateMapOf<Int, Long>().apply { putAll(initialVoiceTrimDurations) } }
    val voiceTrimStarts = remember { mutableStateMapOf<Int, Long>().apply { putAll(initialVoiceTrimStarts) } }
    val naraPrefs = remember(context) { context.getSharedPreferences("nara_audio", android.content.Context.MODE_PRIVATE) }
    var naraOnlineMode by remember(naraPrefs) { mutableStateOf(naraPrefs.getBoolean("online_mode", false)) }
    var naraMini2Mode by remember(naraPrefs) { mutableStateOf(naraPrefs.getBoolean("mini2_mode", true)) }
    var naraProxyUrl by remember(naraPrefs) { mutableStateOf(naraPrefs.getString("proxy_url", "") ?: "") }
    var naraApiKey by remember(naraPrefs) { mutableStateOf(naraPrefs.getString("api_key", "") ?: "") }
    var naraMcpMode by remember(naraPrefs) { mutableStateOf(naraPrefs.getBoolean("mcp_mode", false)) }
    var naraMcpUrl by remember(naraPrefs) { mutableStateOf(naraPrefs.getString("mcp_url", "") ?: "") }
    val voiceSelections = remember {
        mutableStateMapOf<Int, String>().apply {
            putAll(initialVoiceSelections.filterValues { id ->
                if (naraOnlineMode) isNaraSelectableVoice(id) else id in YelinvoiceVoices
            })
        }
    }
    val speakerVoices = remember {
        mutableStateMapOf<SpeakerType, String>().apply {
            SpeakerType.entries.forEach { speaker -> put(speaker, defaultVoiceForSpeaker(speaker, naraOnlineMode)) }
            SpeakerType.entries.forEach { speaker ->
                cuesForSpeaker(initialCues, speaker).firstOrNull()?.let { index ->
                    initialVoiceSelections[index]?.takeIf { id ->
                        if (naraOnlineMode) isNaraSelectableVoice(id) else id in YelinvoiceVoices
                    }?.let { put(speaker, it) }
                }
            }
        }
    }
    // Master voice used only by the All Generate action. Selecting Thazin here
    // must make every subtitle use Thazin for that batch.
    val allGenerateVoice = remember {
        mutableStateOf(initialVoiceSelections[0]?.takeIf { id ->
            if (naraOnlineMode) isNaraSelectableVoice(id) else id in YelinvoiceVoices
        } ?: defaultVoiceForSpeaker(initialCues.firstOrNull()?.speaker ?: SpeakerType.UNKNOWN, naraOnlineMode))
    }
    val voiceSpeeds = remember {
        mutableStateMapOf<Int, Float>().apply {
            initialVoiceSpeeds.forEach { (index, speed) -> put(index, speed.coerceIn(0.75f, 1.5f)) }
        }
    }
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var playerPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var playingIndex by remember { mutableIntStateOf(-1) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var screenMessage by remember { mutableStateOf<String?>(null) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var showSubtitleVoiceCard by remember { mutableStateOf(true) }
    var showVoiceLibrary by remember { mutableStateOf(false) }
    var showNaraSettings by remember { mutableStateOf(false) }
    var subtitleSeekRequestKey by remember { mutableIntStateOf(0) }
    // Keep the subtitle voice card reachable on small screens; the timeline can be shown on demand.
    var showVoiceTimeline by remember { mutableStateOf(false) }
    var muteOriginal by remember(initialMuteOriginal) { mutableStateOf(initialMuteOriginal) }
    var ttsBusy by remember { mutableStateOf(false) }
    val ttsTargetHolder = remember { mutableStateOf(-1) }
    val ttsTargetDurationHolder = remember { mutableStateOf(0L) }
    val ttsWebViewHolder = remember { mutableStateOf<WebView?>(null) }
    val ttsQueueHolder = remember { mutableStateOf<List<Int>>(emptyList()) }
    val ttsAllModeHolder = remember { mutableStateOf(false) }
    val ttsJobHolder = remember { mutableStateOf<Job?>(null) }
    val ttsPendingHolder = remember { mutableStateOf<PendingTts?>(null) }
    val ttsSerial = remember { intArrayOf(0) }
    val ttsLoadedVoice = remember { mutableStateOf("") }
    val ttsDoneCount = remember { mutableIntStateOf(0) }
    val ttsTotalCount = remember { mutableIntStateOf(0) }
    val ttsProcessedCount = remember { mutableIntStateOf(0) }
    val ttsProgress = remember { mutableStateMapOf<Int, Int>() }
    val ttsPhase = remember { mutableStateMapOf<Int, String>() }
    val nativeEngineHolder = remember { mutableStateOf<NativeYelinvoiceEngine?>(null) }
    val nativeEngineVoice = remember { mutableStateOf("") }
    var webViewGeneration by remember { mutableIntStateOf(0) }
    val pronunciationRules = remember(context) {
        mutableStateOf(PronunciationDictionary.readUtf8(File(context.filesDir, "pronunciation-dictionary.txt")))
    }
    var dictionaryText by remember(context) {
        mutableStateOf(
            File(context.filesDir, "pronunciation-dictionary.txt")
                .takeIf { it.isFile }
                ?.readText(Charsets.UTF_8)
                ?: ""
        )
    }
    var showDictionaryEditor by remember { mutableStateOf(false) }
    val dictionaryFile = remember(context) { File(context.filesDir, "pronunciation-dictionary.txt") }
    val dictionaryFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        dubbingScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: ""
                }.getOrElse { "" }
            }
            dictionaryText = imported
            screenMessage = "Dictionary ကို import လုပ်ပြီးပါပြီ။ Save နှိပ်လျှင် app ထဲတွင် သိမ်းပါမည်။"
        }
    }
    val installedVoices = remember(context) {
        mutableStateMapOf<String, Boolean>().apply {
            YelinvoiceVoicePacks.forEach { put(it.id, isYelinvoiceVoiceInstalled(context, it.id)) }
        }
    }
    fun isVoiceInstalled(voice: String): Boolean =
        if (naraOnlineMode && isNaraSelectableVoice(voice)) true
        else installedVoices[yelinvoicePackId(voice)] == true
    val resumableVoices = remember(context) {
        mutableStateMapOf<String, Boolean>().apply {
            YelinvoiceVoicePacks.forEach { put(it.id, hasYelinvoiceVoicePackPartial(context, it.id)) }
        }
    }
    val downloadingVoices = remember { mutableStateMapOf<String, Float>() }
    val activeIndex = cues.indexOfFirst { positionMs >= it.startMs && positionMs < it.endMs }.let { if (it < 0) 0 else it }
    val latestActivePlayer = rememberUpdatedState(activePlayer)

    fun publishVoicePaths() {
        onVoiceTracksChange(voicePaths.toMap())
    }

    fun publishVoiceOffsets() {
        onVoiceOffsetsChange(voiceOffsets.toMap())
    }

    fun publishVoiceTrimDurations() {
        onVoiceTrimDurationsChange(voiceTrimDurations.toMap())
    }

    fun publishVoiceTrimStarts() {
        onVoiceTrimStartsChange(voiceTrimStarts.toMap())
    }

    fun publishVoiceSelections() {
        onVoiceSelectionsChange(voiceSelections.toMap())
    }

    fun publishVoiceSpeeds() {
        onVoiceSpeedsChange(voiceSpeeds.toMap())
    }

    fun switchVoiceMode(online: Boolean) {
        cues.indices.forEach { index ->
            val role = cues[index].speaker
            val voice = defaultVoiceForSpeaker(role, online)
            voiceSelections[index] = voice
            if (role != SpeakerType.UNKNOWN) speakerVoices[role] = voice
        }
        publishVoiceSelections()
    }

    fun downloadVoicePack(voice: String) {
        val pack = if (YelinvoiceVoicePacks.any { it.id == voice }) voice else yelinvoicePackId(voice)
        if (downloadingVoices.containsKey(pack) || installedVoices[pack] == true) return
        downloadingVoices[pack] = 0f
        dubbingScope.launch {
            downloadYelinvoiceVoice(context, pack) { progress ->
                dubbingScope.launch(Dispatchers.Main.immediate) { downloadingVoices[pack] = progress }
            }.onSuccess {
                installedVoices[pack] = true
                resumableVoices[pack] = false
                downloadingVoices.remove(pack)
                screenMessage = "${voiceDisplayName(voice)} voice pack ကို သိမ်းပြီးပါပြီ။ Internet မလိုဘဲ Generate လုပ်နိုင်ပါပြီ။"
            }.onFailure { error ->
                resumableVoices[pack] = hasYelinvoiceVoicePackPartial(context, pack)
                downloadingVoices.remove(pack)
                screenMessage = "${voiceDisplayName(voice)} download မအောင်မြင်ပါ: ${error.message ?: "unknown error"}"
            }
        }
    }

    fun selectSubtitle(index: Int) {
        val safeIndex = index.coerceIn(0, cues.lastIndex)
        selectedIndex = safeIndex
        positionMs = cues[safeIndex].startMs
        subtitleSeekRequestKey++
    }

    fun stopVoicePreview() {
        activePlayer?.runCatching { stop() }
        activePlayer?.release()
        activePlayer = null
        playingIndex = -1
    }

    fun startVoicePreview(index: Int) {
        val path = voicePaths[index]?.let(::File)
        if (path == null || !path.isFile) {
            voicePaths.remove(index)
            publishVoicePaths()
            screenMessage = "ဒီ subtitle အတွက် အသံဖိုင် မတွေ့ပါ။ ပြန်သွင်းပါ။"
            return
        }
        runCatching {
            stopVoicePreview()
            activePlayer = MediaPlayer().apply {
                setDataSource(path.absolutePath)
                setOnCompletionListener {
                    playingIndex = -1
                    release()
                    if (activePlayer === this) activePlayer = null
                }
                prepare()
                start()
            }
            playingIndex = index
            positionMs = (cues.getOrNull(index)?.startMs ?: positionMs) + (voiceOffsets[index] ?: 0L)
        }.onFailure { screenMessage = it.message ?: "အသံဖိုင်ကို ပြန်ဖွင့်၍မရပါ။" }
    }


    fun cancelVoiceJob() {
        ttsJobHolder.value?.cancel()
        ttsJobHolder.value = null
        ttsPendingHolder.value = null
        ttsAllModeHolder.value = false
        ttsBusy = false
    }

    /** Generates one subtitle. Returns null on success, or a short error text. Never throws (except cancellation). */
    suspend fun runVoiceCue(index: Int, forcedVoice: String? = null): String? {
        val cue = cues.getOrNull(index) ?: return "Subtitle မတွေ့ပါ"
        if (cue.text.isBlank()) return "စာသားမရှိပါ"
        val voice = forcedVoice ?: voiceSelections[index] ?: "shoon"
        if (!naraOnlineMode && !isVoiceInstalled(voice)) return "${voiceDisplayName(voice)} voice pack မရှိသေးပါ"
        val speed = voiceSpeeds[index] ?: 1f
        val spokenText = PronunciationDictionary.apply(cue.text, pronunciationRules.value).ifBlank { cue.text }
        val targetDurationMs = (cue.endMs - cue.startMs).coerceAtLeast(MIN_CLIP_MS)
        if (naraOnlineMode) {
            val proxy = naraProxyUrl.trim()
            val apiKey = naraApiKey.trim()
            val mcpUrl = naraMcpUrl.trim()
            if (naraMcpMode && mcpUrl.isBlank()) return "Nara MCP URL ကို Nara settings ထဲ အရင်ထည့်ပါ"
            if (!naraMcpMode && proxy.isBlank()) return "Nara proxy URL ကို အရင်ထည့်ပါ"
            stopVoicePreview()
            ttsSerial[0] = ttsSerial[0] + 1
            val serial = ttsSerial[0]
            val fingerprint = voiceGenerationFingerprint(cue, spokenText, voice, speed)
            val rawOutput = File(context.cacheDir, "nara-$serial.wav")
            val output = File(context.filesDir, "subtitle-voices/${yelinvoiceOutputFileName(index, voice, fingerprint)}")
            ttsProgress[index] = 1
            ttsPhase[index] = "Nara request"
            val naraClient = NaraAudioClient(proxy, apiKey)
            val result = if (naraMcpMode) {
                NaraMcpAudioClient(mcpUrl).synthesizeToFile(voice, spokenText, rawOutput) { percent ->
                    ttsProgress[index] = percent.coerceIn(1, 99)
                    ttsPhase[index] = "MCP speech"
                }
            } else if (naraMini2Mode) {
                NaraAudioClient(proxy, apiKey).streamMini2ToWav(voice, spokenText, rawOutput) { percent ->
                    ttsProgress[index] = percent.coerceIn(1, 99)
                    ttsPhase[index] = "Mini 2 streaming"
                }
            } else {
                naraClient.synthesizeToFile(voice, spokenText, rawOutput) { percent ->
                    ttsProgress[index] = percent.coerceIn(1, 99)
                    ttsPhase[index] = "Nara rendering"
                }
            }
            result.getOrElse { error -> rawOutput.delete(); return error.message ?: "Nara voice မအောင်မြင်ပါ" }
            return try {
                ttsPhase[index] = "Saving"
                val fitted = withContext(Dispatchers.IO) { fitWavToSubtitleDuration(rawOutput.readBytes(), targetDurationMs, 0, 24_000) }
                withContext(Dispatchers.IO) { output.parentFile?.mkdirs(); output.writeBytes(fitted.bytes) }
                voicePaths[index]?.let { old -> if (old != output.absolutePath) File(old).delete() }
                voicePaths[index] = output.absolutePath
                voiceOffsets[index] = 0L
                voiceTrimStarts[index] = 0L
                voiceTrimDurations[index] = fitted.durationMs.coerceAtLeast(MIN_CLIP_MS)
                publishVoicePaths(); publishVoiceOffsets(); publishVoiceTrimStarts(); publishVoiceTrimDurations()
                ttsProgress[index] = 100
                ttsPhase[index] = "Nara completed"
                null
            } catch (error: Throwable) {
                error.message ?: "Nara WAV ကို သိမ်း၍မရပါ"
            } finally {
                rawOutput.delete()
            }
        }
        var webView = ttsWebViewHolder.value
        var waited = 0
        while (webView == null && waited < 30_000) {
            delay(200)
            waited += 200
            webView = ttsWebViewHolder.value
        }
        if (webView == null) return "Offline voice engine မဖွင့်နိုင်ပါ"
        stopVoicePreview()
        ttsSerial[0] = ttsSerial[0] + 1
        val serial = ttsSerial[0]
        val deferred = CompletableDeferred<String>()
        ttsTargetHolder.value = index
        ttsProgress[index] = 1
        ttsPhase[index] = "Queued"
        val fingerprint = voiceGenerationFingerprint(cue, spokenText, voice, speed)
        ttsPendingHolder.value = PendingTts(serial, index, voice, targetDurationMs, fingerprint, deferred, CompletableDeferred())
        val preparedJson = withTimeoutOrNull(30_000L) {
            webView.evaluateJavascript(
                "(function run(n){ if (window.prepareNativeInputs) { window.prepareNativeInputs(" +
                    "${JSONObject.quote(spokenText)}, ${JSONObject.quote(yelinvoicePackId(voice))}, ${JSONObject.quote("$serial|$index")}); } " +
                    "else if (n > 0) { setTimeout(function(){ run(n - 1); }, 200); } })(150);",
                null
            )
            ttsPendingHolder.value?.prepared?.await()
        }
        if (!preparedJson.isNullOrBlank()) {
            val rawOutput = File(context.cacheDir, "native-yelinvoice-$serial.wav")
            try {
                val payload = JSONObject(preparedJson)
                val tokenJson = payload.getJSONArray("tokens")
                val tokens = LongArray(tokenJson.length()) { tokenJson.getLong(it) }
                val styleJson = payload.getJSONArray("style")
                val style = FloatArray(styleJson.length()) { styleJson.getDouble(it).toFloat() }
                if (nativeEngineVoice.value != yelinvoicePackId(voice)) {
                    nativeEngineHolder.value?.close()
                    nativeEngineHolder.value = withContext(Dispatchers.IO) {
                        NativeYelinvoiceEngine(yelinvoicePackDirectory(context, yelinvoicePackId(voice)))
                    }
                    nativeEngineVoice.value = yelinvoicePackId(voice)
                }
                ttsProgress[index] = 35
                ttsPhase[index] = "Native generating"
                withContext(Dispatchers.IO) {
                    nativeEngineHolder.value?.synthesize(tokens, style, rawOutput, speed, yelinvoicePitchSemitones(voice))
                }
                ttsProgress[index] = 78
                ttsPhase[index] = "Audio generated"
                val fitted = withContext(Dispatchers.IO) {
                    fitWavToSubtitleDuration(rawOutput.readBytes(), targetDurationMs, 0, 24_000)
                }
                ttsProgress[index] = 95
                ttsPhase[index] = "Saving"
                val output = File(context.filesDir, "subtitle-voices/${yelinvoiceOutputFileName(index, voice, fingerprint)}")
                withContext(Dispatchers.IO) {
                    output.parentFile?.mkdirs()
                    output.writeBytes(fitted.bytes)
                }
                if (ttsPendingHolder.value?.serial == serial) {
                    voicePaths[index]?.let { old -> if (old != output.absolutePath) File(old).delete() }
                    voicePaths[index] = output.absolutePath
                    voiceOffsets[index] = 0L
                    voiceTrimStarts[index] = 0L
                    voiceTrimDurations[index] = fitted.durationMs.coerceAtLeast(MIN_CLIP_MS)
                    publishVoicePaths()
                    publishVoiceOffsets()
                    publishVoiceTrimStarts()
                    publishVoiceTrimDurations()
                    ttsProgress[index] = 100
                    ttsPhase[index] = "Completed"
                    Log.d("YelinvoiceTTS", "subtitle=${index + 1} request=$serial|$index progress=100% phase=Completed engine=native")
                    deferred.complete("")
                }
                return deferred.await().ifEmpty { null }
            } catch (error: Throwable) {
                Log.e("YelinvoiceTTS", "Native generation failed for subtitle ${index + 1}; falling back to WebView", error)
            } finally {
                rawOutput.delete()
            }
        }
        val script = "(function run(n){ if (window.generateVoice) { window.generateVoice(" +
            "${JSONObject.quote(spokenText)}, ${JSONObject.quote(yelinvoicePackId(voice))}, $speed, ${JSONObject.quote("$serial|$index")}); } " +
            "else if (n > 0) { setTimeout(function(){ run(n - 1); }, 200); } })(150);"
        webView.evaluateJavascript(script, null)
        // first use of a voice also has to load the ~170 MB model, so allow much longer
        val timeoutMs = if (ttsLoadedVoice.value == yelinvoicePackId(voice)) 120_000L else 420_000L
        val result = withTimeoutOrNull(timeoutMs) { deferred.await() }
        if (ttsPendingHolder.value?.serial == serial) ttsPendingHolder.value = null
        if (result == null) {
            // engine is stuck: restart the page so the next subtitle can still work
            ttsLoadedVoice.value = ""
            ttsWebViewHolder.value?.reload()
            return "အချိန်ကြာလွန်းလို့ ကျော်လိုက်ပါတယ် (timeout)"
        }
        return result.ifEmpty { null }
    }

    fun generateOfflineVoice(index: Int) {
        val voice = voiceSelections[index] ?: "shoon"
        if (cues.getOrNull(index)?.text.isNullOrBlank()) {
            screenMessage = "Subtitle ${index + 1} စာသားမရှိပါ။"
            return
        }
        if (!naraOnlineMode && !isVoiceInstalled(voice)) {
            downloadVoicePack(voice)
            screenMessage = "${voiceDisplayName(voice)} voice pack ကို အရင် download လုပ်ပါ။"
            return
        }
        cancelVoiceJob()
        ttsBusy = true
        screenMessage = "Subtitle ${index + 1} အတွက် ${if (naraOnlineMode) "Nara online" else "offline"} voice ဖန်တီးနေပါသည်…"
        ttsJobHolder.value = dubbingScope.launch {
            val error = runVoiceCue(index)
            ttsBusy = false
            screenMessage = if (error == null) "Subtitle ${index + 1} အတွက် ${voiceDisplayName(voice)} ${if (naraOnlineMode) "Nara online" else "offline"} voice ကို သိမ်းပြီးပါပြီ။"
            else "Subtitle ${index + 1} မအောင်မြင်ပါ: $error"
        }
    }

    fun generateAllOfflineVoices() {
        if (cues.isEmpty()) return
        val orderedIndices = listOf(
            SpeakerType.LEAD_MALE, SpeakerType.SUPPORTING_MALE,
            SpeakerType.LEAD_FEMALE, SpeakerType.SUPPORTING_FEMALE,
            SpeakerType.MAN, SpeakerType.WOMAN, SpeakerType.CHILD_BOY, SpeakerType.CHILD_GIRL, SpeakerType.CHILD, SpeakerType.ELDERLY, SpeakerType.UNKNOWN
        )
            .flatMap { speaker -> cues.indices.filter { cues[it].speaker == speaker } }
        val indices = orderedIndices.ifEmpty { cues.indices.toList() }
        val requestedVoices = indices.associateWith { index ->
            speakerVoices[cues[index].speaker] ?: voiceSelections[index] ?: "shoon"
        }
        val selectedVoiceIds = requestedVoices.values.distinct()
        val mixedVoices = selectedVoiceIds.size > 1
        val missing = if (naraOnlineMode) emptyList() else selectedVoiceIds.filter { !isVoiceInstalled(it) }
        if (missing.isNotEmpty()) {
            missing.forEach { downloadVoicePack(it) }
            screenMessage = "လိုအပ်တဲ့ ${missing.joinToString(", ") { voiceDisplayName(it) }} voice pack ကို download လုပ်ပြီးနောက် All Generate voice ကို ထပ်နှိပ်ပါ။"
            return
        }
        cancelVoiceJob()
        fun hasCompletedRequestedVoice(index: Int): Boolean {
            val path = voicePaths[index] ?: return false
            val file = File(path)
            val requestedVoice = requestedVoices[index] ?: "shoon"
            val cue = cues[index]
            val spokenText = PronunciationDictionary.apply(cue.text, pronunciationRules.value).ifBlank { cue.text }
            val speed = voiceSpeeds[index] ?: 1f
            val expectedName = yelinvoiceOutputFileName(
                index,
                requestedVoice,
                voiceGenerationFingerprint(cue, spokenText, requestedVoice, speed)
            )
            return file.isFile && file.length() > 0L && file.name == expectedName
        }
        val completedIndices = indices.filter { hasCompletedRequestedVoice(it) }
        val pendingIndices = indices.filterNot { hasCompletedRequestedVoice(it) }
        completedIndices.forEach { ttsProgress[it] = 100 }
        if (pendingIndices.isEmpty()) {
            ttsDoneCount.intValue = indices.size
            ttsProcessedCount.intValue = indices.size
            ttsTotalCount.intValue = indices.size
            screenMessage = "Subtitle အားလုံး (${indices.size} ခု) အတွက် voice ပြီးပါပြီ။"
            return
        }
        ttsAllModeHolder.value = true
        ttsBusy = true
        ttsDoneCount.intValue = completedIndices.size
        ttsProcessedCount.intValue = completedIndices.size
        ttsTotalCount.intValue = indices.size
        val modeLabel = if (mixedVoices) "Subtitle တစ်ခုချင်းရွေးထားသော voice အလိုက်" else "${voiceDisplayName(selectedVoiceIds.first())} voice ဖြင့်"
        screenMessage = "$modeLabel Subtitle ${completedIndices.size + 1} မှ ${indices.size} ထိ ဆက်လက်ဖန်တီးနေပါသည်…"
        ttsJobHolder.value = dubbingScope.launch {
            val failures = ArrayList<String>()
            var done = completedIndices.size
            for (index in pendingIndices) {
                val error = runVoiceCue(index, forcedVoice = requestedVoices[index] ?: "shoon")
                if (error == null) {
                    done++
                    ttsDoneCount.intValue = done
                } else {
                    // one bad subtitle must never stop the rest of the queue
                    failures += "Subtitle ${index + 1} ($error)"
                }
                ttsProcessedCount.intValue = done + failures.size
            }
            ttsBusy = false
            ttsAllModeHolder.value = false
            ttsJobHolder.value = null
            screenMessage = if (failures.isEmpty()) "Subtitle အားလုံး ($done ခု) အတွက် ${if (naraOnlineMode) "Nara online" else "offline"} voice ဖန်တီးပြီးပါပြီ။"
            else "အောင်မြင် $done ခု၊ မအောင်မြင် ${failures.size} ခု: " + failures.joinToString(", ")
        }
    }

    fun cancelAllVoiceGeneration() {
        cancelVoiceJob()
        screenMessage = "All Generate voice ကို ရပ်ထားပါပြီ။ ပြီးသွားတဲ့ subtitle တွေက ကျန်ပါမယ်။"
    }

    LaunchedEffect(activeIndex, cues.size) {
        if (cues.isNotEmpty() && activeIndex in cues.indices) selectedIndex = activeIndex
    }

    DisposableEffect(exoPlayer) {
        val p = exoPlayer
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playerPlaying = isPlaying }
        }
        p?.addListener(listener)
        playerPlaying = p?.isPlaying == true
        onDispose { p?.removeListener(listener) }
    }

    DisposableEffect(Unit) {
        onDispose {
            latestActivePlayer.value?.runCatching { stop() }
            latestActivePlayer.value?.release()
            ttsWebViewHolder.value?.stopLoading()
            ttsWebViewHolder.value?.destroy()
            nativeEngineHolder.value?.close()
            nativeEngineHolder.value = null
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF11141D)).padding(top = 4.dp)) {
        key(webViewGeneration) {
        AndroidView(
            factory = { viewContext ->
                WebView(viewContext).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    val assetLoader = WebViewAssetLoader.Builder()
                        .addPathHandler("/assets/", object : WebViewAssetLoader.PathHandler {
                            private val bundledAssets = WebViewAssetLoader.AssetsPathHandler(viewContext)

                            private fun isolated(response: android.webkit.WebResourceResponse?): android.webkit.WebResourceResponse? {
                                if (response == null) return null
                                val headers = (response.responseHeaders ?: emptyMap()).toMutableMap()
                                headers["Cross-Origin-Opener-Policy"] = "same-origin"
                                headers["Cross-Origin-Embedder-Policy"] = "require-corp"
                                headers["Cross-Origin-Resource-Policy"] = "same-origin"
                                response.responseHeaders = headers
                                return response
                            }

                            override fun handle(path: String): android.webkit.WebResourceResponse? {
                                val prefix = "yelinvoice/models/"
                                if (path.startsWith(prefix)) {
                                    val relative = path.removePrefix(prefix)
                                    val separator = relative.indexOf('/')
                                    if (separator > 0) {
                                        val voice = relative.substring(0, separator)
                                        val fileName = relative.substring(separator + 1)
                                        val file = File(yelinvoicePackDirectory(viewContext, voice), fileName)
                                        if (file.isFile) {
                                            val mime = if (fileName.endsWith(".json")) "application/json" else "application/octet-stream"
                                            return isolated(android.webkit.WebResourceResponse(mime, null, FileInputStream(file)))
                                        }
                                    }
                                }
                                return isolated(bundledAssets.handle(path))
                            }
                        })
                        .build()
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? {
                            return assetLoader.shouldInterceptRequest(request.url)
                        }

                        // The renderer can be killed when the phone runs low on memory: rebuild the engine
                        // instead of letting the whole queue hang.
                        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                            ttsLoadedVoice.value = ""
                            ttsWebViewHolder.value = null
                            ttsPendingHolder.value?.deferred?.complete("Voice engine memory မလောက်လို့ ပိတ်သွားပါတယ်")
                            runCatching { view.destroy() }
                            webViewGeneration++
                            return true
                        }
                    }
                    addJavascriptInterface(object {
                        @JavascriptInterface fun onStatus(message: String) {
                            viewContext.mainExecutor.execute {
                                if (!ttsBusy || message.startsWith("Loading")) screenMessage = message
                            }
                        }
                        @JavascriptInterface fun onProgress(requestId: String, percent: Int, phase: String) {
                            val serial = requestId.substringBefore('|').toIntOrNull()
                            viewContext.mainExecutor.execute {
                                val pending = ttsPendingHolder.value
                                if (pending != null && serial == pending.serial) {
                                    val safePercent = percent.coerceIn(0, 100)
                                    val displayPhase = when (safePercent) {
                                        78 -> "Audio generated"
                                        90 -> "Encoding"
                                        else -> phase.replaceFirstChar { it.uppercase() }
                                    }
                                    ttsProgress[pending.index] = safePercent
                                    ttsPhase[pending.index] = displayPhase
                                    Log.d("YelinvoiceTTS", "subtitle=${pending.index + 1} request=$requestId progress=$safePercent% phase=$displayPhase")
                                    if (phase.isNotBlank() && safePercent < 100) {
                                        screenMessage = "Subtitle ${pending.index + 1}: $safePercent% ($displayPhase)"
                                    }
                                }
                            }
                        }
                        @JavascriptInterface fun onReady(voice: String) {
                            viewContext.mainExecutor.execute { ttsLoadedVoice.value = voice }
                        }
                        @JavascriptInterface fun onPrepared(requestId: String, payload: String) {
                            val serial = requestId.substringBefore('|').toIntOrNull()
                            viewContext.mainExecutor.execute {
                                val pending = ttsPendingHolder.value
                                if (pending != null && serial == pending.serial) pending.prepared.complete(payload)
                            }
                        }
                        @JavascriptInterface fun onError(requestId: String, message: String) {
                            val serial = requestId.substringBefore('|').toIntOrNull()
                            viewContext.mainExecutor.execute {
                                val pending = ttsPendingHolder.value
                                if (pending != null && serial == pending.serial) {
                                    ttsProgress[pending.index] = 0
                                    ttsPhase[pending.index] = "Error"
                                    pending.deferred.complete(message.ifBlank { "unknown error" })
                                } else if (pending == null) {
                                    screenMessage = "Offline voice မအောင်မြင်ပါ: $message"
                                }
                            }
                        }
                        @JavascriptInterface fun onWav(requestId: String, base64: String, sampleCount: Int, sampleRate: Int) {
                            val pending = ttsPendingHolder.value
                            val serial = requestId.substringBefore('|').toIntOrNull()
                            if (pending == null || serial != pending.serial) return // late result of a skipped subtitle
                            val target = pending.index
                            val voice = pending.voice
                            val targetDurationMs = pending.targetDurationMs
                            viewContext.mainExecutor.execute {
                                ttsProgress[target] = 95
                                ttsPhase[target] = "Saving"
                                Log.d("YelinvoiceTTS", "subtitle=${target + 1} request=$requestId progress=95% phase=Saving")
                            }
                            dubbingScope.launch(Dispatchers.IO) {
                                runCatching {
                                    val directory = File(viewContext.filesDir, "subtitle-voices").apply { mkdirs() }
                                    // unique name per generation so the timeline refreshes duration + waveform
                                    val output = File(directory, yelinvoiceOutputFileName(target, voice, pending.fingerprint))
                                    val rawWav = Base64.decode(base64, Base64.DEFAULT)
                                    val fitted = fitWavToSubtitleDuration(
                                        wavBytes = rawWav,
                                        targetDurationMs = targetDurationMs,
                                        fallbackSampleCount = sampleCount,
                                        fallbackSampleRate = sampleRate
                                    )
                                    FileOutputStream(output).use { it.write(fitted.bytes) }
                                    output to fitted.durationMs.coerceAtLeast(MIN_CLIP_MS)
                                }.onSuccess { (output, durationMs) ->
                                    viewContext.mainExecutor.execute {
                                        if (ttsPendingHolder.value?.serial != serial) {
                                            output.delete()
                                            return@execute
                                        }
                                        voicePaths[target]?.let { old -> if (old != output.absolutePath) File(old).delete() }
                                        voicePaths[target] = output.absolutePath
                                        voiceOffsets[target] = 0L
                                        voiceTrimStarts[target] = 0L
                                        voiceTrimDurations[target] = durationMs
                                        publishVoicePaths()
                                        publishVoiceOffsets()
                                        publishVoiceTrimStarts()
                                        publishVoiceTrimDurations()
                                        ttsLoadedVoice.value = voice
                                        ttsProgress[target] = 100
                                        ttsPhase[target] = "Completed"
                                        Log.d("YelinvoiceTTS", "subtitle=${target + 1} request=$requestId progress=100% phase=Completed")
                                        pending.deferred.complete("")
                                    }
                                }.onFailure { error ->
                                    viewContext.mainExecutor.execute {
                                        pending.deferred.complete("အသံဖိုင်သိမ်းမရပါ: ${error.message ?: "unknown error"}")
                                    }
                                }
                            }
                        }
                    }, "AndroidTts")
                    ttsWebViewHolder.value = this
                    loadUrl("https://appassets.androidplatform.net/assets/yelinvoice/index.html")
                }
            },
            modifier = Modifier.size(1.dp)
        )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp)).background(Color(0xFF171B26))
                .border(1.dp, Color(0xFF2B3344), RoundedCornerShape(16.dp)).padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (backInteraction, backSnappy) = rememberSnappyButton()
            IconButton(onClick = {
                onBack()
            }, interactionSource = backInteraction, modifier = backSnappy) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("VOICE DUBBING", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Subtitle & Voice Editor", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { showNaraSettings = true }) { Text("Nara settings", color = Violet, fontSize = 10.sp) }
            TextButton(onClick = { showVoiceLibrary = true }) { Text("Voice library", color = Cyan, fontSize = 10.sp) }
            val (doneInteraction, doneSnappy) = rememberSnappyButton()
            TextButton(onClick = {
                publishVoicePaths()
                publishVoiceOffsets()
                publishVoiceTrimDurations()
                publishVoiceTrimStarts()
                publishVoiceSelections()
                onBack()
            }, interactionSource = doneInteraction, modifier = doneSnappy) { Text("Done", color = Cyan, fontWeight = FontWeight.Bold) }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
            Box(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black).border(1.dp, Color(0xFF30384B), RoundedCornerShape(18.dp))) {
                if (videoUri != null) {
                    VideoPreview(
                        uri = videoUri,
                        replacementAudioUri = null,
                        mirror = false,
                        zoom = 1f,
                        muteVideoAudio = muteOriginal,
                        videoAudioVolume = 1f,
                        replacementAudioEnabled = false,
                        replacementAudioVolume = 0f,
                        restartToZeroKey = 0,
                        subtitleCues = cues,
                        recordedVoiceTracks = voicePaths,
                        voiceOffsets = voiceOffsets,
                        voiceTrimDurations = voiceTrimDurations,
                        voiceTrimStarts = voiceTrimStarts,
                        modifier = Modifier.fillMaxSize(),
                        fillVideo = false,
                        seekToMs = positionMs,
                        seekRequestKey = subtitleSeekRequestKey,
                        positionIntervalMs = 100L,
                        onPlayerReady = { exoPlayer = it },
                        onPosition = { positionMs = it }
                    )
                } else {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PlayArrow, null, tint = Color(0xFF71788D), modifier = Modifier.size(42.dp))
                        Text("Choose a video in the editor first", color = Color(0xFFA7ACBC), fontSize = 12.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        exoPlayer?.let { p ->
                            if (p.isPlaying) p.pause() else {
                                if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
                                p.play()
                            }
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) { Icon(if (playerPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play or pause", tint = Color.White) }
                Text(formatDubbingTime(positionMs), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(54.dp))
                LinearProgressIndicator(progress = { timelineProgress(positionMs, cues) }, modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(3.dp)), color = Cyan, trackColor = Color(0xFF41485B))
                Text(formatDubbingTime(cues.maxOfOrNull { it.endMs } ?: 0L), color = Color(0xFFA7ACBC), fontSize = 12.sp, modifier = Modifier.width(54.dp))
            }

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1A1F2B)).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (muteOriginal) "Original video audio · OFF" else "Original video audio · ON", color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Switch(checked = !muteOriginal, onCheckedChange = { muteOriginal = !it; onMuteOriginalChange(muteOriginal) })
            }
            if (showVoiceTimeline) {
                VoiceAlignmentTimeline(
                    cues = cues,
                    videoUri = videoUri,
                    exoPlayer = exoPlayer,
                    selectedIndex = selectedIndex.coerceIn(0, cues.lastIndex.coerceAtLeast(0)),
                    positionProvider = { positionMs },
                    voicePaths = voicePaths,
                    voiceOffsets = voiceOffsets,
                    voiceTrimDurations = voiceTrimDurations,
                    voiceTrimStarts = voiceTrimStarts,
                    onSeek = { target ->
                        positionMs = target
                        cues.indexOfFirst { target >= it.startMs && target < it.endMs }
                            .takeIf { it >= 0 }
                            ?.let { selectedIndex = it }
                        subtitleSeekRequestKey++
                    },
                    onSelect = { index -> if (index in cues.indices) selectedIndex = index },
                    onClipChange = { index, offset, trimStart, duration ->
                        voiceOffsets[index] = offset.coerceIn(-60_000L, 60_000L)
                        voiceTrimStarts[index] = trimStart.coerceAtLeast(0L)
                        voiceTrimDurations[index] = duration.coerceAtLeast(1L)
                    },
                    onClipCommit = {
                        publishVoiceOffsets()
                        publishVoiceTrimStarts()
                        publishVoiceTrimDurations()
                    },
                    onToggleVisibility = { showVoiceTimeline = false }
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VOICE ALIGNMENT hidden", color = Color(0xFF7DDAFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showVoiceTimeline = true }) {
                        Text("Show voice tracks", color = Cyan, fontSize = 10.sp)
                    }
                }
            }

            screenMessage?.let { Text(it, color = Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp)) }
        }

        if (cues.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.GraphicEq, null, tint = Violet, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Generate or import subtitles first", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Timed subtitle cards will appear here for offline voice generation.", color = Color(0xFFA7ACBC), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .pointerInput(showSubtitleVoiceCard) {
                        var dragDistance = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragDistance += dragAmount
                            },
                            onDragEnd = {
                                when {
                                    dragDistance > 48f -> showSubtitleVoiceCard = false
                                    dragDistance < -48f -> showSubtitleVoiceCard = true
                                }
                                dragDistance = 0f
                            },
                            onDragCancel = { dragDistance = 0f }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF687287))
                )
            }
            if (!showSubtitleVoiceCard) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .pointerInput(Unit) {
                        var dragDistance = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragDistance += dragAmount
                            },
                            onDragEnd = {
                                if (dragDistance < -48f) showSubtitleVoiceCard = true
                                dragDistance = 0f
                            },
                            onDragCancel = { dragDistance = 0f }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Subtitle voice editor hidden • အပေါ်ဆွဲဖွင့်", color = Color(0xFFA7ACBC), fontSize = 11.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { showSubtitleVoiceCard = true }) { Text("Show subtitles", color = Cyan, fontSize = 11.sp) }
            }
        } else {
            val safeIndex = selectedIndex.coerceIn(0, cues.lastIndex)
            val selectedCue = cues[safeIndex]
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Voice engine", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (naraOnlineMode) "Nara online · API key ကို server မှာပဲထားပါ" else "Yelinvoice offline · original voices ၄ မျိုး",
                            color = Color(0xFFA7ACBC), fontSize = 9.sp
                        )
                    }
                    Switch(
                        checked = naraOnlineMode,
                        onCheckedChange = {
                            naraOnlineMode = it
                            switchVoiceMode(it)
                            naraPrefs.edit().putBoolean("online_mode", it).apply()
                        }
                    )
                }
                if (naraOnlineMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Nara model", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (naraMini2Mode) "nara-mini-2 · streaming PCM → WAV" else "nara-drama-1 · rendered WAV",
                                color = Color(0xFFA7ACBC), fontSize = 9.sp
                            )
                        }
                        Switch(
                            checked = naraMini2Mode,
                            onCheckedChange = {
                                naraMini2Mode = it
                                naraPrefs.edit().putBoolean("mini2_mode", it).apply()
                            }
                        )
                    }
                    OutlinedTextField(
                        value = naraProxyUrl,
                        onValueChange = {
                            naraProxyUrl = it
                            naraPrefs.edit().putString("proxy_url", it).apply()
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 11.sp),
                        label = { Text("Nara server proxy URL") },
                        placeholder = { Text("https://your-server.example.com", fontSize = 10.sp) },
                        supportingText = { Text("Server က /api/v1/text-to-speech/{voice_id} ကို Nara သို့ forward လုပ်ရပါမယ်", fontSize = 8.sp) }
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .pointerInput(safeIndex) {
                        var dragDistance = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragDistance += dragAmount
                            },
                            onDragEnd = {
                                if (dragDistance > 48f) showSubtitleVoiceCard = false
                                dragDistance = 0f
                            },
                            onDragCancel = { dragDistance = 0f }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (prevInteraction, prevSnappy) = rememberSnappyButton()
                val (nextInteraction, nextSnappy) = rememberSnappyButton()
                TextButton(enabled = safeIndex > 0, onClick = { selectSubtitle(safeIndex - 1) }, interactionSource = prevInteraction, modifier = prevSnappy) { Text("‹ Prev") }
                Text("Subtitle ${safeIndex + 1} / ${cues.size}", color = Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                TextButton(enabled = safeIndex < cues.lastIndex, onClick = { selectSubtitle(safeIndex + 1) }, interactionSource = nextInteraction, modifier = nextSnappy) { Text("Next ›") }
                IconButton(onClick = { showSubtitleVoiceCard = false }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, "Close subtitle voice editor", tint = Color(0xFFA7ACBC), modifier = Modifier.size(17.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { generateAllOfflineVoices() },
                    enabled = !ttsBusy,
                    modifier = Modifier.weight(1f).height(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF245E6A)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.GraphicEq, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("All Generate voice", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (ttsBusy && ttsAllModeHolder.value) {
                    val currentIndex = ttsTargetHolder.value
                    val currentPercent = ttsProgress[currentIndex] ?: 0
                    val currentPhase = ttsPhase[currentIndex].orEmpty()
                    Column(modifier = Modifier.align(Alignment.CenterVertically), horizontalAlignment = Alignment.End) {
                        Text("ပြီး ${ttsDoneCount.intValue}/${ttsTotalCount.intValue} • ကျန် ${ (ttsTotalCount.intValue - ttsProcessedCount.intValue).coerceAtLeast(0) }", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        if (currentIndex >= 0) {
                            Text("Sub ${currentIndex + 1}: $currentPercent% $currentPhase", color = Color(0xFFB7F6FF), fontSize = 9.sp)
                            LinearProgressIndicator(
                                progress = { currentPercent.coerceIn(0, 100) / 100f },
                                modifier = Modifier.width(82.dp).height(4.dp).clip(RoundedCornerShape(3.dp)),
                                color = Cyan,
                                trackColor = Color(0xFF41485B)
                            )
                            Text("Logcat: YelinvoiceTTS", color = Color(0xFF858DA3), fontSize = 8.sp)
                        }
                    }
                    TextButton(onClick = { cancelAllVoiceGeneration() }, modifier = Modifier.height(40.dp)) {
                        Text("Cancel", color = Color(0xFFFFB0B0), fontSize = 11.sp)
                    }
                }
            }
            SpeakerVoiceAssignments(
                cues = cues,
                onlineMode = naraOnlineMode,
                speakerVoices = speakerVoices.toMap(),
                installedVoices = installedVoices.toMap(),
                resumableVoices = resumableVoices.toMap(),
                downloadingVoices = downloadingVoices.toMap(),
                onSpeakerVoiceChange = { speaker, voice ->
                    if (ttsAllModeHolder.value) cancelAllVoiceGeneration()
                    speakerVoices[speaker] = voice
                    cues.indices.filter { cues[it].speaker == speaker }.forEach { index -> voiceSelections[index] = voice }
                    publishVoiceSelections()
                },
                onDownloadVoice = { voice -> downloadVoicePack(voice) }
            )
            if (!naraOnlineMode) {
                VoicePackDownloadManager(
                    installedVoices = installedVoices.toMap(),
                    resumableVoices = resumableVoices.toMap(),
                    downloadingVoices = downloadingVoices.toMap(),
                    onDownloadVoice = { voice -> downloadVoicePack(voice) }
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Pronunciation Dictionary", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${pronunciationRules.value.size} rules • UTF-8 .txt",
                        color = Color(0xFFA7ACBC),
                        fontSize = 10.sp
                    )
                }
                TextButton(onClick = { showDictionaryEditor = true }) {
                    Text("QuickEdit", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            SubtitleVoiceCard(
                cue = selectedCue,
                index = safeIndex,
                active = safeIndex == activeIndex,
                recordedFile = voicePaths[safeIndex]?.let(::File)?.takeIf { it.isFile },
                playing = safeIndex == playingIndex,
                generating = ttsBusy && ttsTargetHolder.value == safeIndex,
                generationProgress = ttsProgress[safeIndex] ?: 0,
                generationPhase = ttsPhase[safeIndex].orEmpty(),
                selectedVoice = voiceSelections[safeIndex] ?: "shoon",
                onlineMode = naraOnlineMode,
                voicePackInstalled = isVoiceInstalled(voiceSelections[safeIndex] ?: "shoon"),
                voiceDownloadProgress = downloadingVoices[yelinvoicePackId(voiceSelections[safeIndex] ?: "shoon")],
                speed = voiceSpeeds[safeIndex] ?: 1f,
                onTextChange = { index, text ->
                    stopVoicePreview()
                    voicePaths.remove(index)?.let { File(it).delete() }
                    voiceTrimDurations.remove(index)
                    voiceTrimStarts.remove(index)
                    publishVoicePaths()
                    publishVoiceTrimDurations()
                    publishVoiceTrimStarts()
                    cues = cues.toMutableList().also { it[index] = it[index].copy(text = text) }
                    onCuesChange(cues)
                },
                onSeek = { positionMs = it; subtitleSeekRequestKey++ },
                onPlayStop = { index -> if (playingIndex == index) stopVoicePreview() else startVoicePreview(index) },
                onVoiceChange = { index, voice ->
                    voiceSelections[index] = voice
                    cues.getOrNull(index)?.speaker?.let { speaker ->
                        if (speaker != SpeakerType.UNKNOWN) speakerVoices[speaker] = voice
                    }
                    publishVoiceSelections()
                    if (!naraOnlineMode && !isVoiceInstalled(voice)) downloadVoicePack(voice)
                },
                onVoiceMenuOpen = {
                    if (ttsAllModeHolder.value) cancelAllVoiceGeneration()
                },
                onSpeedChange = { index, speed -> voiceSpeeds[index] = speed; publishVoiceSpeeds() },
                onGenerate = { index -> generateOfflineVoice(index) },
                onRemove = { index ->
                    if (playingIndex == index) stopVoicePreview()
                    voicePaths.remove(index)?.let { File(it).delete() }
                    voiceTrimDurations.remove(index)
                    voiceTrimStarts.remove(index)
                    publishVoicePaths()
                    publishVoiceTrimDurations()
                    publishVoiceTrimStarts()
                    screenMessage = "Subtitle ${index + 1} အသံကို ဖယ်ရှားပြီးပါပြီ။"
                }
            )
            }
        }

        if (showDictionaryEditor) {
            AlertDialog(
                onDismissRequest = { showDictionaryEditor = false },
                title = {
                    Column {
                        Text("QuickEdit pronunciation dictionary", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "တစ်လိုင်းလျှင် မူရင်းစာသား=အသံထွက်စာသား။ # comment နှင့် အလွတ်လိုင်းများကို ကျော်မည်။",
                            color = Color(0xFFA7ACBC),
                            fontSize = 11.sp
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "ရေးနည်းအဆင့်များ:\n" +
                                "၁။ တစ်လိုင်းလျှင် စည်းမျဉ်းတစ်ခုသာ ရေးပါ။\n" +
                                "၂။ မူရင်းစာသား=အသံထွက်စေလိုသောစာသား ပုံစံသုံးပါ။\n" +
                                "၃။ ပထမဆုံး = ကိုသာ ခွဲရန်သုံးမည်။\n" +
                                "၄။ အပေါ်လိုင်းမှအောက်လိုင်းသို့ အစဉ်လိုက်အစားထိုးမည်။\n" +
                                "၅။ # ဖြင့်စသောလိုင်းနှင့် အလွတ်လိုင်းကို ကျော်မည်။\n" +
                                "၆။ ဖိုင်ကို UTF-8 .txt အဖြစ်သိမ်းပြီး Import .txt သို့မဟုတ် ဒီနေရာမှာ ရေးပါ။\n\n" +
                                "နမူနာ:\n" +
                                "နဂါး=နက်ဂါး\n" +
                                "Yelinvoice=ယဲလင်းဗွိုက်စ်\n" +
                                "# ဒီလိုင်းကို comment အဖြစ်ကျော်မည်\n\n" +
                                "Subtitle မှာ နဂါး Yelinvoice ဟုရေးထားလျှင် TTS က နက်ဂါး ယဲလင်းဗွိုက်စ်ဟု ဖတ်မည်။ Video ပေါ်က Subtitle စာသားကို မပြောင်းပါ။",
                            color = Color(0xFFB7F6FF),
                            fontSize = 11.sp
                        )
                        OutlinedTextField(
                            value = dictionaryText,
                            onValueChange = { dictionaryText = it },
                            modifier = Modifier.fillMaxWidth().height(280.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                            placeholder = { Text("နဂါး=နက်ဂါး\nYelinvoice=ယဲလင်းဗွိုက်စ်\n# comment", color = Color(0xFF777E93), fontSize = 12.sp) },
                            label = { Text("UTF-8 rules") }
                        )
                        val parsedCount = PronunciationDictionary.parseUtf8(dictionaryText).size
                        Text("အသုံးပြုမည့် valid rules: $parsedCount", color = Cyan, fontSize = 11.sp)
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { dictionaryFilePicker.launch(arrayOf("text/plain", "text/*", "application/octet-stream")) }) {
                            Text("Import .txt", color = Cyan, fontSize = 11.sp)
                        }
                        TextButton(onClick = {
                            val textToSave = dictionaryText
                            dubbingScope.launch(Dispatchers.IO) {
                                dictionaryFile.parentFile?.mkdirs()
                                dictionaryFile.writeText(textToSave, Charsets.UTF_8)
                                withContext(Dispatchers.Main) {
                                    pronunciationRules.value = PronunciationDictionary.parseUtf8(textToSave)
                                    screenMessage = "Pronunciation dictionary ကို သိမ်းပြီးပါပြီ။ နောက် Generate voice မှာ အသုံးပြုပါမည်။"
                                    showDictionaryEditor = false
                                }
                            }
                        }) {
                            Text("Save", color = Color(0xFF8CFFB0), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDictionaryEditor = false }) { Text("Cancel", color = Color(0xFFFFB0B0)) }
                },
                containerColor = DubbingCard
            )
        }
        if (showNaraSettings) {
            Dialog(onDismissRequest = { showNaraSettings = false }) {
                Surface(color = DubbingCard, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("NARA SETTINGS", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                Text("Online voice configuration", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = naraOnlineMode,
                                onCheckedChange = {
                                    naraOnlineMode = it
                                    switchVoiceMode(it)
                                    naraPrefs.edit().putBoolean("online_mode", it).apply()
                                }
                            )
                        }
                        Text(
                            if (naraOnlineMode) "Nara Online ဖွင့်ထားသည် · Offline voice များ မသုံးပါ" else "Offline mode ဖွင့်ထားသည် · မူရင်း voice ၄ မျိုးသာ",
                            color = Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp)
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Nara MCP connector", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (naraMcpMode) "MCP Streamable HTTP · URL ထဲက key ကို local မှာသာ သိမ်းမည်"
                                    else "REST proxy mode · API key ကို server မှာသာထားမည်",
                                    color = Color(0xFFA7ACBC), fontSize = 9.sp
                                )
                            }
                            Switch(
                                checked = naraMcpMode,
                                onCheckedChange = { naraMcpMode = it }
                            )
                        }
                        if (naraMcpMode) {
                            OutlinedTextField(
                                value = naraMcpUrl,
                                onValueChange = { naraMcpUrl = it },
                                modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 10.sp),
                                label = { Text("Nara MCP URL") },
                                placeholder = { Text("https://naraaudio.app/api/mcp/nara_sk_...", fontSize = 9.sp) },
                                supportingText = { Text("URL ကို APK ထဲ hard-code မလုပ်ပါ။ Key ပေါ်ခဲ့လျှင် Revoke လုပ်ပြီး အသစ်ထည့်ပါ။", fontSize = 8.sp) }
                            )
                        }
                        OutlinedTextField(
                            value = naraProxyUrl,
                            onValueChange = {
                                naraProxyUrl = it
                                naraPrefs.edit().putString("proxy_url", it).apply()
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 11.sp),
                            label = { Text("Nara REST base URL") },
                            placeholder = { Text("https://naraaudio.app", fontSize = 10.sp) },
                            supportingText = { Text("တိုက်ရိုက် API သုံးရန် https://naraaudio.app၊ proxy သုံးရန် ကိုယ်ပိုင် base URL ထည့်ပါ", fontSize = 8.sp) }
                        )
                        if (!naraMcpMode) {
                            OutlinedTextField(
                                value = naraApiKey,
                                onValueChange = { naraApiKey = it },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 10.sp),
                                label = { Text("Nara REST API key (nara_sk_...)") },
                                placeholder = { Text("Paste API key here", fontSize = 9.sp) },
                                supportingText = { Text("ဖုန်း၏ app local storage ထဲမှာသာ သိမ်းမည်။ GitHub/APK source ထဲ မပါပါ။", fontSize = 8.sp) }
                            )
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (naraMini2Mode) "Model: nara-mini-2 streaming" else "Model: nara-drama-1 WAV", color = Color(0xFFB7F6FF), fontSize = 10.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = naraMini2Mode,
                                onCheckedChange = {
                                    naraMini2Mode = it
                                    naraPrefs.edit().putBoolean("mini2_mode", it).apply()
                                }
                            )
                        }
                        Text("NARA VOICE IDS", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 10.dp))
                        NaraVoiceGroups.forEach { (title, ids) ->
                            val names = ids.mapNotNull { id -> naraVoiceOption(id)?.displayName?.substringBefore(" ·") }
                            Text(title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
                            Text(
                                names.zip(ids).joinToString(" · ") { (name, id) -> "$name ($id)" },
                                color = Color(0xFFA7ACBC), fontSize = 9.sp, lineHeight = 13.sp
                            )
                        }
                        Text("Voice assignment ထဲက role row ကိုနှိပ်ပြီး အထက်ပါ ID များထဲမှ ရွေးပါ။", color = Color(0xFFB7F6FF), fontSize = 9.sp, modifier = Modifier.padding(top = 7.dp))
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                naraPrefs.edit()
                                    .putString("proxy_url", naraProxyUrl.trim())
                                    .putString("api_key", naraApiKey.trim())
                                    .putString("mcp_url", naraMcpUrl.trim())
                                    .putBoolean("online_mode", naraOnlineMode)
                                    .putBoolean("mcp_mode", naraMcpMode)
                                    .putBoolean("mini2_mode", naraMini2Mode)
                                    .apply()
                                screenMessage = "Nara settings ကို သိမ်းပြီးပါပြီ။"
                                showNaraSettings = false
                            }) { Text("Save", color = Violet, fontWeight = FontWeight.Bold) }
                            TextButton(onClick = { showNaraSettings = false }) { Text("Close", color = Cyan) }
                        }
                    }
                }
            }
        }
        if (showVoiceLibrary) {
            Dialog(onDismissRequest = { showVoiceLibrary = false }) {
                Surface(color = Color(0xFFF8F7F3), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().fillMaxHeight(.92f)) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("yelin voice", color = Color(0xFF4E5D8F), fontSize = 25.sp, fontWeight = FontWeight.Bold)
                                Text("OFFLINE LIBRARY", color = Color(0xFF72788C), fontSize = 9.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { showVoiceLibrary = false }) { Text("Close", color = Color(0xFF4E5D8F)) }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("Download a voice once. Use it offline whenever you need it.", color = Color(0xFF242632), fontSize = 17.sp, lineHeight = 23.sp)
                        Spacer(Modifier.height(18.dp))
                        Text("VOICE PACKS", color = Color(0xFF6B7390), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Spacer(Modifier.height(4.dp))
                        Column(Modifier.verticalScroll(rememberScrollState()).weight(1f)) {
                            YelinvoiceVoicePacks.forEach { pack ->
                                val progress = downloadingVoices[pack.id]
                                val installed = installedVoices[pack.id] == true
                                val resumable = resumableVoices[pack.id] == true
                                Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(pack.displayName, color = Color(0xFF242632), fontSize = 20.sp)
                                        Text(if (installed) "Installed · Ready offline" else "${pack.sizeLabel} · ${YelinvoiceVoiceOptions.count { it.packId == pack.id }} styles", color = Color(0xFF5F6473), fontSize = 12.sp)
                                    }
                                    when {
                                        installed -> Text("✓", color = Color(0xFF53628F), fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                        progress != null -> Column(horizontalAlignment = Alignment.End) {
                                            Text("${(progress * 100).toInt()}%", color = Color(0xFF53628F), fontSize = 11.sp)
                                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.width(82.dp).height(4.dp), color = Color(0xFF53628F), trackColor = Color(0xFFD8D8D2))
                                        }
                                        else -> OutlinedButton(onClick = { downloadVoicePack(pack.id) }, shape = RoundedCornerShape(24.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp, vertical = 4.dp)) {
                                            Text(if (resumable) "Resume" else "Download", color = Color(0xFF53628F), fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                        Text("Voice styles share these four base packs. Download only the packs you use.", color = Color(0xFF777B86), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private const val MIN_CLIP_MS = 300L
private const val WAVE_PEAKS_PER_SEC = 25
private val SubtitleBlockColor = Color(0xFF5B4A8C)
private val SubtitleBlockSelected = Color(0xFF7B63C4)
private val VoiceClipColor = Color(0xFF124E5B)
private val VoiceClipSelected = Color(0xFF17677A)
private val WaveColor = Color(0xFF7DE7F5)
private val SnapColor = Color(0xFFFFD54F)

private enum class ClipZone { BODY, LEFT, RIGHT }
private data class ClipHit(val index: Int, val zone: ClipZone)

private fun clampTo(value: Long, low: Long, high: Long): Long = if (high < low) low else value.coerceIn(low, high)

/**
 * CapCut-style timeline:
 *  - fixed white playhead in the middle, content scrolls under it (with fling)
 *  - tap anywhere on ruler / filmstrip / empty lane = instant seek
 *  - pinch (or +/-) to zoom, ruler ticks adapt to the zoom level
 *  - voice clips: tap = select, drag = move, white handles = trim start / trim end,
 *    magnetic snapping (playhead, other clips, subtitle edges) with haptic tick
 *  - real audio waveform
 */
@Composable
private fun VoiceAlignmentTimeline(
    cues: List<SubtitleCue>,
    videoUri: Uri?,
    exoPlayer: ExoPlayer?,
    selectedIndex: Int,
    positionProvider: () -> Long,
    voicePaths: Map<Int, String>,
    voiceOffsets: Map<Int, Long>,
    voiceTrimDurations: Map<Int, Long>,
    voiceTrimStarts: Map<Int, Long>,
    onSeek: (Long) -> Unit,
    onSelect: (Int) -> Unit,
    onClipChange: (Int, Long, Long, Long) -> Unit,
    onClipCommit: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val dens = density.density
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    // ---- time <-> pixel mapping -------------------------------------------------------------
    val videoDurationMs by produceState(0L, videoUri) {
        value = if (videoUri == null) 0L else withContext(Dispatchers.IO) { videoDurationOf(context, videoUri) }
    }
    val total = maxOf(cues.maxOfOrNull { it.endMs } ?: 0L, videoDurationMs, 1_000L)
    var requestedDpPerSecond by remember { mutableFloatStateOf(60f) }
    val maxDpPerSecond = (190_000f / dens / (total / 1000f)).coerceIn(20f, 400f)
    val dpPerSecond = requestedDpPerSecond.coerceIn(12f, maxDpPerSecond)
    val timelineWidthPx = ((total / 1000f) * dpPerSecond * dens).coerceAtLeast(1f)
    val pxPerMs = timelineWidthPx / total
    val timelineWidth = with(density) { timelineWidthPx.toDp() }

    val rulerH = 24.dp
    val filmH = 40.dp
    val subH = 28.dp
    val voiceLaneH = 54.dp
    val voiceH = voiceLaneH * 2f
    val rulerPx = with(density) { rulerH.toPx() }
    val filmPx = with(density) { filmH.toPx() }
    val subPx = with(density) { subH.toPx() }
    val voicePx = with(density) { voiceH.toPx() }
    val voiceLanePx = with(density) { voiceLaneH.toPx() }
    val subTopPx = rulerPx + filmPx
    val voiceTopPx = subTopPx + subPx
    val timelineHeight = rulerH + filmH + subH + voiceH

    // ---- data derived from the voice files ----------------------------------------------------
    val voiceSnapshot = voicePaths.toMap()
    val sourceDurations by produceState<Map<Int, Long>>(emptyMap(), voiceSnapshot) {
        value = withContext(Dispatchers.IO) {
            voiceSnapshot.mapValues { (_, path) ->
                val f = File(path)
                if (f.isFile) audioDurationMs(f) else -1L
            }
        }
    }
    val waveformCache = remember { ConcurrentHashMap<String, FloatArray>() }
    val waveforms by produceState<Map<Int, FloatArray>>(emptyMap(), voiceSnapshot) {
        value = withContext(Dispatchers.IO) {
            voiceSnapshot.mapValues { (_, path) ->
                waveformCache.getOrPut(path) { extractWaveformPeaks(File(path), WAVE_PEAKS_PER_SEC) }
            }
        }
    }
    val validVoiceIndices = remember(sourceDurations) { sourceDurations.filterValues { it >= 0L }.keys }
    var filmstrip by remember(videoUri, total) { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    LaunchedEffect(videoUri, total) {
        val sourceUri = videoUri ?: run { filmstrip = emptyList(); return@LaunchedEffect }
        filmstrip = withContext(Dispatchers.IO) { extractTimelineThumbnails(context, sourceUri, total) }
    }

    // ---- "latest value" holders so long-lived pointer handlers never go stale -------------------
    val latestCues = rememberUpdatedState(cues)
    val latestOffsets = rememberUpdatedState(voiceOffsets)
    val latestTrims = rememberUpdatedState(voiceTrimDurations)
    val latestStarts = rememberUpdatedState(voiceTrimStarts)
    val latestSource = rememberUpdatedState(sourceDurations)
    val latestValid = rememberUpdatedState(validVoiceIndices)
    val latestSelected = rememberUpdatedState(selectedIndex)
    val latestTotal = rememberUpdatedState(total)
    val latestPpm = rememberUpdatedState(pxPerMs)
    val latestMaxDp = rememberUpdatedState(maxDpPerSecond)
    val latestPlayer = rememberUpdatedState(exoPlayer)
    val latestPosition = rememberUpdatedState(positionProvider)
    val latestOnSeek = rememberUpdatedState(onSeek)
    val latestOnSelect = rememberUpdatedState(onSelect)
    val latestOnClipChange = rememberUpdatedState(onClipChange)
    val latestOnClipCommit = rememberUpdatedState(onClipCommit)

    val driven = remember { intArrayOf(-1) }
    val userScrolled = remember { booleanArrayOf(false) }
    val gestureActive = remember { booleanArrayOf(false) }
    var clipGesture by remember { mutableStateOf(false) }
    var snapGuideMs by remember { mutableStateOf<Long?>(null) }

    // ---- clip geometry helpers -----------------------------------------------------------------
    fun sourceMs(i: Int): Long {
        val fileMs = latestSource.value[i] ?: 0L
        if (fileMs > 0L) return fileMs
        val cue = latestCues.value.getOrNull(i) ?: return 1_000L
        return (cue.endMs - cue.startMs).coerceAtLeast(MIN_CLIP_MS)
    }
    fun trimStartOf(i: Int): Long =
        (latestStarts.value[i] ?: 0L).coerceIn(0L, (sourceMs(i) - MIN_CLIP_MS).coerceAtLeast(0L))
    fun durationOf(i: Int): Long {
        val room = (sourceMs(i) - trimStartOf(i)).coerceAtLeast(MIN_CLIP_MS)
        return (latestTrims.value[i] ?: room).coerceIn(MIN_CLIP_MS, room)
    }
    fun startOf(i: Int): Long =
        ((latestCues.value.getOrNull(i)?.startMs ?: 0L) + (latestOffsets.value[i] ?: 0L)).coerceIn(0L, latestTotal.value)
    fun laneOf(i: Int): Int = i and 1
    fun laneTopOf(i: Int): Float = voiceTopPx + laneOf(i) * voiceLanePx
    fun prevLimit(i: Int): Long {
        val j = latestValid.value.filter { it < i && laneOf(it) == laneOf(i) }.maxOrNull() ?: return 0L
        return startOf(j) + durationOf(j)
    }
    fun nextLimit(i: Int): Long {
        val j = latestValid.value.filter { it > i && laneOf(it) == laneOf(i) }.minOrNull() ?: return latestTotal.value
        return startOf(j)
    }
    fun snapTargets(exclude: Int): List<Long> {
        val list = ArrayList<Long>()
        list += 0L
        list += latestTotal.value
        list += latestPosition.value()
        latestValid.value.forEach { j -> if (j != exclude) { list += startOf(j); list += startOf(j) + durationOf(j) } }
        latestCues.value.forEach { c -> list += c.startMs; list += c.endMs }
        return list
    }
    fun snapValue(value: Long, targets: List<Long>, thresholdMs: Long): Long? =
        targets.minByOrNull { abs(it - value) }?.takeIf { abs(it - value) <= thresholdMs }

    fun hitTest(x: Float, y: Float): ClipHit? {
        if (y < voiceTopPx || y > voiceTopPx + voicePx) return null
        val ppm = latestPpm.value
        val handlePx = 26f * dens
        val slackPx = 10f * dens
        val valid = latestValid.value
        val sel = latestSelected.value
        if (sel in valid) {
            val l = startOf(sel) * ppm
            val r = (startOf(sel) + durationOf(sel)) * ppm
            val h = minOf(handlePx, (r - l) / 3f)
            val top = laneTopOf(sel)
            if (y >= top && y <= top + voiceLanePx) {
                if (x >= l - slackPx && x <= l + h) return ClipHit(sel, ClipZone.LEFT)
                if (x >= r - h && x <= r + slackPx) return ClipHit(sel, ClipZone.RIGHT)
                if (x in l..r) return ClipHit(sel, ClipZone.BODY)
            }
        }
        for (i in valid) {
            if (i == sel) continue
            val l = startOf(i) * ppm
            val r = (startOf(i) + durationOf(i)) * ppm
            val top = laneTopOf(i)
            if (y >= top && y <= top + voiceLanePx && x in l..r) return ClipHit(i, ClipZone.BODY)
        }
        return null
    }
    fun subtitleAt(x: Float, y: Float): Int? {
        if (y < subTopPx || y > voiceTopPx) return null
        val ms = x / latestPpm.value
        val i = latestCues.value.indexOfFirst { ms >= it.startMs && ms < it.endMs }
        return i.takeIf { it >= 0 }
    }

    fun driveScrollTo(ms: Long) {
        val px = (ms * latestPpm.value).toInt().coerceIn(0, scroll.maxValue)
        driven[0] = px
        scope.launch { scroll.scrollTo(px) }
    }
    fun seekInstantly(ms: Long) {
        val target = ms.coerceIn(0L, latestTotal.value)
        driveScrollTo(target)
        latestOnSeek.value(target)
    }

    // ---- playhead <-> scroll synchronisation -----------------------------------------------------
    // 1) paused: keep scroll at the playhead position (Prev/Next, tapping a card, zoom changes ...)
    LaunchedEffect(pxPerMs) {
        snapshotFlow { latestPosition.value() to scroll.maxValue }.collect { (pos, _) ->
            if (latestPlayer.value?.isPlaying == true || scroll.isScrollInProgress || gestureActive[0]) return@collect
            val target = (pos * pxPerMs).toInt().coerceIn(0, scroll.maxValue)
            if (abs(target - scroll.value) > 1) {
                driven[0] = target
                scroll.scrollTo(target)
            }
        }
    }
    // 2) playing: follow the real player position every frame -> perfectly smooth playhead
    LaunchedEffect(exoPlayer, pxPerMs) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (isActive) {
            if (player.isPlaying && !scroll.isScrollInProgress && !gestureActive[0]) {
                val target = (player.currentPosition * pxPerMs).toInt().coerceIn(0, scroll.maxValue)
                if (target != scroll.value) {
                    driven[0] = target
                    scroll.scrollTo(target)
                }
                withFrameNanos { }
            } else {
                delay(40)
            }
        }
    }
    // 3) user scrolls / flings: seek while dragging (pauses playback like CapCut)
    LaunchedEffect(pxPerMs) {
        snapshotFlow { scroll.value }.collect { value ->
            if (value == driven[0] || !scroll.isScrollInProgress) return@collect
            userScrolled[0] = true
            val ms = (value / pxPerMs).toLong().coerceIn(0L, latestTotal.value)
            if (abs(ms - latestPosition.value()) > 16L) {
                latestPlayer.value?.let { if (it.isPlaying) it.pause() }
                latestOnSeek.value(ms)
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { scroll.isScrollInProgress }.collect { inProgress ->
            if (!inProgress && userScrolled[0]) {
                userScrolled[0] = false
                val ms = (scroll.value / latestPpm.value).toLong().coerceIn(0L, latestTotal.value)
                if (abs(ms - latestPosition.value()) > 8L) latestOnSeek.value(ms)
            }
        }
    }

    // ---- paints -------------------------------------------------------------------------------
    val rulerPaint = remember(dens) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(154, 162, 181)
            textSize = 9f * dens
            isAntiAlias = true
        }
    }
    val clipLabelPaint = remember(dens) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 10f * dens
            isFakeBoldText = true
            isAntiAlias = true
        }
    }
    val subtitlePaint = remember(dens) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 11f * dens
            isAntiAlias = true
        }
    }
    val hintPaint = remember(dens) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(125, 132, 152)
            textSize = 10f * dens
            isAntiAlias = true
        }
    }

    Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(DubbingPanel).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("VOICE ALIGNMENT", color = Color(0xFF7DDAFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(
                onClick = { requestedDpPerSecond = (dpPerSecond / 1.4f).coerceAtLeast(12f) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) { Text("−", color = Color.White, fontSize = 16.sp) }
            TextButton(
                onClick = { requestedDpPerSecond = (dpPerSecond * 1.4f).coerceAtMost(maxDpPerSecond) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) { Text("+", color = Color.White, fontSize = 16.sp) }
            TextButton(onClick = onToggleVisibility, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                Text("Hide", color = Color(0xFFB7C0D8), fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(44.dp).height(timelineHeight)) {
                Spacer(Modifier.height(rulerH + filmH))
                Box(Modifier.height(subH).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    Text("Sub", color = Color(0xFFB9A6F2), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.height(voiceH).fillMaxWidth()) {
                    Box(Modifier.height(voiceLaneH).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        Text("V1", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.height(voiceLaneH).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        Text("V2", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f).height(timelineHeight)) {
                val viewportWidth = maxWidth
                Box(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxSize().horizontalScroll(scroll, enabled = !clipGesture),
                        verticalAlignment = Alignment.Top
                    ) {
                        Spacer(Modifier.width(viewportWidth * .5f))
                        Box(
                            Modifier.width(timelineWidth).height(timelineHeight)
                                // pinch to zoom
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (event.changes.size >= 2) {
                                                val zoomChange = event.calculateZoom()
                                                if (zoomChange != 1f && zoomChange > 0f) {
                                                    requestedDpPerSecond = (requestedDpPerSecond * zoomChange).coerceIn(12f, latestMaxDp.value)
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                                // tap = instant seek / select, clip drag + trim
                                .pointerInput(Unit) {
                                    val slop = viewConfiguration.touchSlop
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val hit = hitTest(down.position.x, down.position.y)
                                        if (hit == null) {
                                            val subIndex = subtitleAt(down.position.x, down.position.y)
                                            var moved = false
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (event.changes.size > 1) moved = true
                                                if ((change.position - down.position).getDistance() > slop) moved = true
                                                if (!change.pressed) {
                                                    if (!moved) {
                                                        if (subIndex != null) {
                                                            latestOnSelect.value(subIndex)
                                                            seekInstantly(latestCues.value[subIndex].startMs)
                                                        } else {
                                                            seekInstantly((down.position.x / latestPpm.value).toLong())
                                                        }
                                                    }
                                                    break
                                                }
                                            }
                                            return@awaitEachGesture
                                        }

                                        // ---- gesture on a voice clip ----
                                        val index = hit.index
                                        latestPlayer.value?.let { if (it.isPlaying) it.pause() }
                                        gestureActive[0] = true
                                        clipGesture = true
                                        latestOnSelect.value(index)
                                        val cueStart = latestCues.value[index].startMs
                                        val s0 = startOf(index)
                                        val t0 = trimStartOf(index)
                                        val d0 = durationOf(index)
                                        val lo = prevLimit(index)
                                        val hi = nextLimit(index)
                                        val targets = snapTargets(index)
                                        val thresholdMs = (10f * dens / latestPpm.value).toLong().coerceAtLeast(1L)
                                        var dragging = false
                                        var anchorX = 0f
                                        var lastGuide: Long? = null
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (event.changes.size > 1 || !change.pressed) break
                                                if (!dragging && abs(change.position.x - down.position.x) > slop) {
                                                    dragging = true
                                                    anchorX = change.position.x
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                if (!dragging) continue
                                                change.consume()
                                                val dxMs = ((change.position.x - anchorX) / latestPpm.value).toLong()
                                                var guide: Long? = null
                                                when (hit.zone) {
                                                    ClipZone.BODY -> {
                                                        val raw = s0 + dxMs
                                                        val a = snapValue(raw, targets, thresholdMs)
                                                        val b = snapValue(raw + d0, targets, thresholdMs)?.let { it - d0 }
                                                        val pick = listOfNotNull(a, b).minByOrNull { abs(it - raw) }
                                                        val ns = clampTo(pick ?: raw, lo, hi - d0)
                                                        if (pick != null && pick == ns) guide = if (a != null && pick == a) ns else ns + d0
                                                        latestOnClipChange.value(index, ns - cueStart, t0, d0)
                                                    }
                                                    ClipZone.LEFT -> {
                                                        val end0 = s0 + d0
                                                        val raw = s0 + dxMs
                                                        val sn = snapValue(raw, targets, thresholdMs)
                                                        val ns = clampTo(sn ?: raw, maxOf(lo, s0 - t0), end0 - MIN_CLIP_MS)
                                                        if (sn != null && sn == ns) guide = ns
                                                        latestOnClipChange.value(index, ns - cueStart, t0 + (ns - s0), end0 - ns)
                                                    }
                                                    ClipZone.RIGHT -> {
                                                        val raw = s0 + d0 + dxMs
                                                        val sn = snapValue(raw, targets, thresholdMs)
                                                        val ne = clampTo(sn ?: raw, s0 + MIN_CLIP_MS, minOf(hi, s0 + (sourceMs(index) - t0)))
                                                        if (sn != null && sn == ne) guide = ne
                                                        latestOnClipChange.value(index, s0 - cueStart, t0, ne - s0)
                                                    }
                                                }
                                                if (guide != null && guide != lastGuide) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                lastGuide = guide
                                                snapGuideMs = guide
                                            }
                                        } finally {
                                            gestureActive[0] = false
                                            clipGesture = false
                                            snapGuideMs = null
                                            if (dragging) latestOnClipCommit.value()
                                        }
                                    }
                                }
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val ppm = size.width / total
                                val rulerPaintLocal = rulerPaint
                                // ---------- ruler + filmstrip background ----------
                                drawRect(Color(0xFF202636), Offset(0f, 0f), Size(size.width, rulerPx + filmPx))
                                val stepsMs = longArrayOf(100, 200, 500, 1_000, 2_000, 5_000, 10_000, 15_000, 30_000, 60_000, 120_000, 300_000)
                                val minLabelPx = 64f * dens
                                val labelStep = stepsMs.firstOrNull { it * ppm >= minLabelPx } ?: stepsMs.last()
                                val minorStep = (labelStep / 5L).coerceAtLeast(1L)
                                var tickMs = 0L
                                while (tickMs <= total) {
                                    val x = tickMs * ppm
                                    val major = tickMs % labelStep == 0L
                                    drawLine(
                                        if (major) Color(0xFF9AA2B5) else Color(0xFF5E667B),
                                        Offset(x, rulerPx - if (major) 9f * dens else 4f * dens), Offset(x, rulerPx), 1f
                                    )
                                    if (major) drawContext.canvas.nativeCanvas.drawText(formatRulerTime(tickMs, labelStep < 1_000L), x + 3f * dens, rulerPx - 11f * dens, rulerPaintLocal)
                                    tickMs += minorStep
                                }
                                if (filmstrip.isEmpty()) {
                                    drawRect(Color(0xFF151A26), Offset(0f, rulerPx), Size(size.width, filmPx))
                                } else {
                                    val thumbWidth = size.width / filmstrip.size.toFloat()
                                    filmstrip.forEachIndexed { thumbIndex, thumbnail ->
                                        drawImage(thumbnail, dstOffset = IntOffset((thumbIndex * thumbWidth).toInt(), rulerPx.toInt()), dstSize = IntSize(thumbWidth.toInt().coerceAtLeast(1) + 1, filmPx.toInt()))
                                    }
                                }

                                // ---------- subtitle lane ----------
                                drawRect(Color(0xFF181D2A), Offset(0f, subTopPx), Size(size.width, subPx))
                                cues.forEachIndexed { index, cue ->
                                    val left = cue.startMs * ppm
                                    val right = cue.endMs * ppm
                                    val blockTop = subTopPx + 3f * dens
                                    val blockH = subPx - 6f * dens
                                    val selected = index == selectedIndex
                                    drawRoundRect(
                                        if (selected) SubtitleBlockSelected else SubtitleBlockColor,
                                        Offset(left + 0.5f * dens, blockTop), Size((right - left - 1f * dens).coerceAtLeast(2f), blockH), CornerRadius(5f * dens, 5f * dens)
                                    )
                                    if (selected) drawRoundRect(Color.White, Offset(left + 0.5f * dens, blockTop), Size((right - left - 1f * dens).coerceAtLeast(2f), blockH), CornerRadius(5f * dens, 5f * dens), style = Stroke(width = 1.5f * dens))
                                    clipRect(left, blockTop, right, blockTop + blockH) {
                                        drawContext.canvas.nativeCanvas.drawText(cue.text.replace('\n', ' '), left + 6f * dens, blockTop + blockH / 2f + 4f * dens, subtitlePaint)
                                    }
                                }

                                // ---------- two independent voice lanes ----------
                                drawRect(Color(0xFF1C2232), Offset(0f, voiceTopPx), Size(size.width, voicePx))
                                drawLine(Color(0xFF3A4357), Offset(0f, voiceTopPx + voiceLanePx), Offset(size.width, voiceTopPx + voiceLanePx), 1f * dens)
                                if (voicePaths.isEmpty()) {
                                    drawContext.canvas.nativeCanvas.drawText("Generate a subtitle voice — clips appear in V1 / V2", 8f * dens, voiceTopPx + voiceLanePx / 2f + 4f * dens, hintPaint)
                                }
                                cues.forEachIndexed { index, cue ->
                                    if (index !in validVoiceIndices) return@forEachIndexed
                                    val start = ((cue.startMs + (voiceOffsets[index] ?: 0L)).coerceIn(0L, total))
                                    val srcMs = (sourceDurations[index] ?: 0L).takeIf { it > 0L } ?: (cue.endMs - cue.startMs).coerceAtLeast(MIN_CLIP_MS)
                                    val trimStart = (voiceTrimStarts[index] ?: 0L).coerceIn(0L, (srcMs - MIN_CLIP_MS).coerceAtLeast(0L))
                                    val room = (srcMs - trimStart).coerceAtLeast(MIN_CLIP_MS)
                                    val duration = (voiceTrimDurations[index] ?: room).coerceIn(MIN_CLIP_MS, room)
                                    val left = start * ppm
                                    val right = ((start + duration) * ppm).coerceAtLeast(left + 22f * dens)
                                    val top = voiceTopPx + laneOf(index) * voiceLanePx + 4f * dens
                                    val clipH = voiceLanePx - 8f * dens
                                    val selected = index == selectedIndex
                                    val clipSize = Size(right - left, clipH)
                                    val corner = CornerRadius(6f * dens, 6f * dens)
                                    drawRoundRect(if (selected) VoiceClipSelected else VoiceClipColor, Offset(left, top), clipSize, corner)

                                    // real waveform
                                    val peaks = waveforms[index]
                                    val barW = 2f * dens
                                    val step = 3.5f * dens
                                    val centerY = top + clipH * 0.60f
                                    val maxHalf = clipH * 0.30f
                                    var bx = left + 4f * dens
                                    val endX = right - 4f * dens
                                    while (bx < endX) {
                                        val peak = if (peaks != null && peaks.isNotEmpty()) {
                                            val t0 = trimStart + ((bx - left) / ppm)
                                            val t1 = trimStart + ((bx + step - left) / ppm)
                                            val i0 = (t0 * WAVE_PEAKS_PER_SEC / 1000f).toInt().coerceIn(0, peaks.size - 1)
                                            val i1 = (t1 * WAVE_PEAKS_PER_SEC / 1000f).toInt().coerceIn(i0, peaks.size - 1)
                                            var m = 0f
                                            for (k in i0..i1) if (peaks[k] > m) m = peaks[k]
                                            m
                                        } else 0.25f
                                        val h = (1.5f * dens + peak * maxHalf).coerceAtMost(maxHalf)
                                        drawLine(WaveColor, Offset(bx, centerY - h), Offset(bx, centerY + h), barW, StrokeCap.Round)
                                        bx += step
                                    }
                                    clipRect(left, top, right, top + clipH) {
                                        drawContext.canvas.nativeCanvas.drawText("Sub ${index + 1}", left + 8f * dens, top + 13f * dens, clipLabelPaint)
                                    }

                                    if (selected) {
                                        drawRoundRect(Color.White, Offset(left, top), clipSize, corner, style = Stroke(width = 1.5f * dens))
                                        val handleW = 10f * dens
                                        drawRoundRect(Color.White, Offset(left, top), Size(handleW, clipH), CornerRadius(4f * dens, 4f * dens))
                                        drawRoundRect(Color.White, Offset(right - handleW, top), Size(handleW, clipH), CornerRadius(4f * dens, 4f * dens))
                                        val gripColor = Color(0xFF17343B)
                                        drawLine(gripColor, Offset(left + handleW / 2f, top + clipH * .3f), Offset(left + handleW / 2f, top + clipH * .7f), 1.6f * dens, StrokeCap.Round)
                                        drawLine(gripColor, Offset(right - handleW / 2f, top + clipH * .3f), Offset(right - handleW / 2f, top + clipH * .7f), 1.6f * dens, StrokeCap.Round)
                                    }
                                }

                                // ---------- snap guide ----------
                                snapGuideMs?.let { g ->
                                    val gx = g * ppm
                                    drawLine(SnapColor, Offset(gx, 0f), Offset(gx, size.height), 1.5f * dens)
                                }
                            }
                        }
                        Spacer(Modifier.width(viewportWidth * .5f))
                    }
                    // playhead
                    Box(Modifier.align(Alignment.Center).zIndex(20f).width(2.dp).fillMaxHeight().background(Color.White))
                    Box(Modifier.align(Alignment.TopCenter).zIndex(21f).size(9.dp).background(Color.White, CircleShape))
                }
            }
        }
        Text(
            if (voicePaths.isEmpty()) "Generate a subtitle voice first; its clip will appear in V1 or V2."
            else "V1 / V2 tracks support overlapping voices · tap, drag, trim, or pinch to zoom",
            color = Color(0xFF7D8498), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private const val VOICE_GENERATION_FINGERPRINT_VERSION = "v2"

private fun voiceGenerationFingerprint(cue: SubtitleCue, spokenText: String, voice: String, speed: Float): String {
    val payload = buildString {
        append(VOICE_GENERATION_FINGERPRINT_VERSION).append('|')
        append(cue.startMs).append('|').append(cue.endMs).append('|')
        append(speed.toRawBits()).append('|').append(voice).append('|')
        append(cue.text.length).append(':').append(cue.text).append('|')
        append(spokenText.length).append(':').append(spokenText)
    }
    return MessageDigest.getInstance("SHA-256")
        .digest(payload.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> (byte.toInt() and 0xff).toString(16).padStart(2, '0') }
        .take(24)
}

private fun yelinvoiceOutputFileName(index: Int, voice: String, fingerprint: String): String =
    "cue_${index}_yelinvoice_${voice}_${fingerprint}.wav"

private class PendingTts(
    val serial: Int,
    val index: Int,
    val voice: String,
    val targetDurationMs: Long,
    val fingerprint: String,
    val deferred: CompletableDeferred<String>,
    val prepared: CompletableDeferred<String>
)

private data class FittedWav(val bytes: ByteArray, val durationMs: Long)

/**
 * Keep generated speech at its natural speed. Never resample, time-compress,
 * or trim a long sentence to fit its subtitle interval. Short and long audio
 * are both returned byte-for-byte unchanged; the timeline lets long speech
 * continue until it finishes (or until the video itself ends).
 */
private fun fitWavToSubtitleDuration(
    wavBytes: ByteArray,
    targetDurationMs: Long,
    fallbackSampleCount: Int,
    fallbackSampleRate: Int
): FittedWav {
    if (targetDurationMs <= 0L || wavBytes.size < 44) {
        val fallbackDuration = (fallbackSampleCount.toLong() * 1000L / fallbackSampleRate.coerceAtLeast(1)).coerceAtLeast(MIN_CLIP_MS)
        return FittedWav(wavBytes, fallbackDuration)
    }

    fun ascii(offset: Int, length: Int): String =
        String(wavBytes, offset, length, StandardCharsets.US_ASCII)
    fun intLe(offset: Int): Int = ByteBuffer.wrap(wavBytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
    fun shortLe(offset: Int): Int = ByteBuffer.wrap(wavBytes, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF

    if (ascii(0, 4) != "RIFF" || ascii(8, 4) != "WAVE") {
        val fallbackDuration = (fallbackSampleCount.toLong() * 1000L / fallbackSampleRate.coerceAtLeast(1)).coerceAtLeast(MIN_CLIP_MS)
        return FittedWav(wavBytes, fallbackDuration)
    }

    var position = 12
    var channels = 0
    var sampleRate = 0
    var bitsPerSample = 0
    var dataOffset = -1
    var dataSize = 0
    while (position + 8 <= wavBytes.size) {
        val chunkSize = intLe(position + 4).coerceAtLeast(0)
        val chunkData = position + 8
        if (chunkData > wavBytes.size) break
        when (ascii(position, 4)) {
            "fmt " -> {
                if (chunkSize >= 16 && chunkData + 16 <= wavBytes.size) {
                    channels = shortLe(chunkData + 2)
                    sampleRate = intLe(chunkData + 4)
                    bitsPerSample = shortLe(chunkData + 14)
                }
            }
            "data" -> {
                dataOffset = chunkData
                dataSize = minOf(chunkSize, wavBytes.size - dataOffset)
                break
            }
        }
        position = chunkData + chunkSize + (chunkSize and 1)
    }

    if (dataOffset < 0 || channels <= 0 || sampleRate <= 0 || bitsPerSample != 16) {
        val fallbackDuration = (fallbackSampleCount.toLong() * 1000L / fallbackSampleRate.coerceAtLeast(1)).coerceAtLeast(MIN_CLIP_MS)
        return FittedWav(wavBytes, fallbackDuration)
    }

    val bytesPerFrame = channels * 2
    val sourceFrames = dataSize / bytesPerFrame
    val sourceDurationMs = sourceFrames.toLong() * 1000L / sampleRate
    // Deliberately do not fit to targetDurationMs: preserve the complete speech.
    return FittedWav(wavBytes, sourceDurationMs.coerceAtLeast(MIN_CLIP_MS))
}

private fun formatRulerTime(ms: Long, tenths: Boolean): String {
    val totalSeconds = ms / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (tenths) String.format(java.util.Locale.US, "%d:%02d.%d", minutes, seconds, (ms % 1000L) / 100L)
    else String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
}

private fun videoDurationOf(context: android.content.Context, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        runCatching { retriever.release() }
    }
}

/** Decodes the voice file and returns normalised (0..1) peak amplitudes, [peaksPerSecond] values per second. */
private fun extractWaveformPeaks(file: File, peaksPerSecond: Int): FloatArray {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    return try {
        extractor.setDataSource(file.absolutePath)
        val trackIndex = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: return FloatArray(0)
        extractor.selectTrack(trackIndex)
        val format = extractor.getTrackFormat(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME) ?: return FloatArray(0)
        var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44_100
        var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
        val decoder = MediaCodec.createDecoderByType(mime)
        codec = decoder
        decoder.configure(format, null, null, 0)
        decoder.start()
        val info = MediaCodec.BufferInfo()
        val peaks = ArrayList<Float>()
        var samplesPerPeak = (sampleRate * channels / peaksPerSecond).coerceAtLeast(1)
        var counted = 0
        var currentMax = 0
        var inputDone = false
        var outputDone = false
        var guard = 0
        while (!outputDone && guard++ < 400_000) {
            if (!inputDone) {
                val inIndex = decoder.dequeueInputBuffer(5_000L)
                if (inIndex >= 0) {
                    val buffer = decoder.getInputBuffer(inIndex)
                    val size = if (buffer != null) extractor.readSampleData(buffer, 0) else -1
                    if (size < 0) {
                        decoder.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        decoder.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIndex = decoder.dequeueOutputBuffer(info, 5_000L)
            if (outIndex >= 0) {
                val out = decoder.getOutputBuffer(outIndex)
                if (out != null && info.size > 0) {
                    out.position(info.offset)
                    out.limit(info.offset + info.size)
                    val shorts = out.order(ByteOrder.nativeOrder()).asShortBuffer()
                    while (shorts.hasRemaining()) {
                        val v = abs(shorts.get().toInt())
                        if (v > currentMax) currentMax = v
                        counted++
                        if (counted >= samplesPerPeak) {
                            peaks.add(currentMax / 32768f)
                            currentMax = 0
                            counted = 0
                        }
                    }
                }
                decoder.releaseOutputBuffer(outIndex, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
            } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val outFormat = decoder.outputFormat
                if (outFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                if (outFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                samplesPerPeak = (sampleRate * channels / peaksPerSecond).coerceAtLeast(1)
            }
        }
        if (counted > 0) peaks.add(currentMax / 32768f)
        val maxPeak = peaks.maxOrNull() ?: 0f
        if (maxPeak <= 0f) FloatArray(peaks.size) else FloatArray(peaks.size) { kotlin.math.sqrt(peaks[it] / maxPeak) }
    } catch (_: Exception) {
        FloatArray(0)
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { extractor.release() }
    }
}

@Composable
private fun SpeakerVoiceAssignments(
    cues: List<SubtitleCue>,
    onlineMode: Boolean,
    speakerVoices: Map<SpeakerType, String>,
    installedVoices: Map<String, Boolean>,
    resumableVoices: Map<String, Boolean>,
    downloadingVoices: Map<String, Float>,
    onSpeakerVoiceChange: (SpeakerType, String) -> Unit,
    onDownloadVoice: (String) -> Unit
) {
    val speakers = listOf(
        SpeakerType.LEAD_MALE, SpeakerType.SUPPORTING_MALE,
        SpeakerType.LEAD_FEMALE, SpeakerType.SUPPORTING_FEMALE,
        SpeakerType.MAN, SpeakerType.WOMAN, SpeakerType.CHILD_BOY, SpeakerType.CHILD_GIRL, SpeakerType.CHILD, SpeakerType.ELDERLY
    ).filter { speaker -> cues.any { it.speaker == speaker } }
    val displayLabels = mapOf(
        SpeakerType.LEAD_MALE to "Lead male / မင်းသား",
        SpeakerType.SUPPORTING_MALE to "Supporting male / အမျိုးသားဇာတ်ရံ",
        SpeakerType.LEAD_FEMALE to "Lead female / မင်းသမီး",
        SpeakerType.SUPPORTING_FEMALE to "Supporting female / အမျိုးသမီးဇာတ်ရံ",
        SpeakerType.CHILD_BOY to "Child boy / ကလေးယောက်ျားလေး",
        SpeakerType.CHILD_GIRL to "Child girl / ကလေးမလေး",
        SpeakerType.CHILD to "Child / ကျားမမသိရသေး"
    )
    var assignmentsExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { assignmentsExpanded = !assignmentsExpanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Voice assignment · lead and supporting roles are separate", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (!assignmentsExpanded) {
                    Text("${speakers.size} roles • tap to choose voice", color = Color(0xFFA7ACBC), fontSize = 9.sp)
                }
            }
            Text(if (assignmentsExpanded) "Hide ▲" else "Show ▼", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        if (assignmentsExpanded) speakers.forEach { speaker ->
            var expanded by remember { mutableStateOf(false) }
            val count = cues.count { it.speaker == speaker }
            val selected = speakerVoices[speaker] ?: "shoon"
            Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text("${displayLabels[speaker] ?: speaker.label} ($count)  →  ${voiceDisplayName(selected)} ▾", color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    when {
                        onlineMode && isNaraSelectableVoice(selected) -> Text("Nara ready", color = Color(0xFF8DE7B0), fontSize = 9.sp)
                        installedVoices[yelinvoicePackId(selected)] == true -> Text("Ready", color = Color(0xFF8DE7B0), fontSize = 9.sp)
                        downloadingVoices[yelinvoicePackId(selected)] != null -> Text("${((downloadingVoices[yelinvoicePackId(selected)] ?: 0f) * 100).toInt()}%", color = Cyan, fontSize = 9.sp)
                        else -> Text("Download", color = Color(0xFFFFD27D), fontSize = 9.sp)
                    }
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    availableVoiceOptions(onlineMode).forEach { option ->
                        val pack = YelinvoiceVoicePacks.firstOrNull { it.id == option.packId }
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(if (selected == option.id) "✓ ${option.displayName}" else option.displayName, color = if (selected == option.id) Cyan else Color.White, fontSize = 11.sp)
                                    Text(if (pack == null) "Nara online voice ID" else pack.sizeLabel, color = Color(0xFFA7ACBC), fontSize = 9.sp)
                                }
                            },
                            onClick = {
                                expanded = false
                                onSpeakerVoiceChange(speaker, option.id)
                                if (pack != null && installedVoices[option.packId] != true) onDownloadVoice(option.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoicePackDownloadManager(
    installedVoices: Map<String, Boolean>,
    resumableVoices: Map<String, Boolean>,
    downloadingVoices: Map<String, Float>,
    onDownloadVoice: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp)).background(Color(0xFF1B1F2C))
            .border(1.dp, Color(0xFF30384B), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("OFFLINE VOICE PACKS", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Download once · use without internet", color = Color(0xFFA7ACBC), fontSize = 10.sp)
            }
            Text(if (expanded) "Hide ▲" else "Manage ▼", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        if (expanded) {
            Spacer(Modifier.height(5.dp))
            Text("NC Voice styles share four base packs. Download only the packs you need.", color = Color(0xFF858DA3), fontSize = 9.sp)
            YelinvoiceVoicePacks.forEach { pack ->
                val progress = downloadingVoices[pack.id]
                val installed = installedVoices[pack.id] == true
                val resumable = resumableVoices[pack.id] == true
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF252B3A)).padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pack.displayName, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("${pack.sizeLabel} · ${YelinvoiceVoiceOptions.count { it.packId == pack.id }} styles", color = Color(0xFFA7ACBC), fontSize = 9.sp)
                    }
                    when {
                        installed -> Text("Offline ready", color = Color(0xFF8DE7B0), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        progress != null -> Column(horizontalAlignment = Alignment.End) {
                            Text("${(progress * 100).toInt()}%", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.width(72.dp).height(4.dp).clip(RoundedCornerShape(3.dp)), color = Cyan, trackColor = Color(0xFF41485B))
                        }
                        else -> OutlinedButton(
                            onClick = { onDownloadVoice(pack.id) },
                            modifier = Modifier.height(30.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text(if (resumable) "Resume" else "Download", fontSize = 9.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllSubtitleVoicePicker(
    cues: List<SubtitleCue>,
    selectedVoices: Map<Int, String>,
    installedVoices: Map<String, Boolean>,
    resumableVoices: Map<String, Boolean>,
    downloadingVoices: Map<String, Float>,
    onAllVoiceChange: (String) -> Unit,
    onDownloadVoice: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        var allVoiceMenuExpanded by remember { mutableStateOf(false) }
        val allSelectedVoice = YelinvoiceVoices.firstOrNull { voice ->
            cues.indices.all { (selectedVoices[it] ?: "shoon") == voice }
        }
        Box(Modifier.fillMaxWidth().padding(top = 3.dp)) {
            Button(
                onClick = { allVoiceMenuExpanded = true },
                modifier = Modifier.fillMaxWidth().height(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF245E6A)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "All subtitles: ${allSelectedVoice?.let(::voiceDisplayName) ?: "Mixed"} ▾",
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("Apply to all", color = Color(0xFFB7F6FF), fontSize = 9.sp)
            }
            DropdownMenu(expanded = allVoiceMenuExpanded, onDismissRequest = { allVoiceMenuExpanded = false }) {
                YelinvoiceVoiceOptions.forEach { option ->
                    val pack = YelinvoiceVoicePacks.first { it.id == option.packId }
                    val selected = (allSelectedVoice ?: "") == option.id
                    val installed = installedVoices[option.packId] == true
                    val resumable = resumableVoices[option.packId] == true
                    val progress = downloadingVoices[option.packId]
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    if (selected) "✓ ${option.displayName}" else option.displayName,
                                    color = if (selected) Cyan else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(pack.sizeLabel, color = Color(0xFFA7ACBC), fontSize = 9.sp)
                            }
                        },
                        onClick = {
                            allVoiceMenuExpanded = false
                            onAllVoiceChange(option.id)
                        },
                        trailingIcon = {
                            when {
                                installed -> Text("Offline ready", color = Color(0xFF8DE7B0), fontSize = 8.sp)
                                progress != null -> Text("${(progress * 100).toInt()}%", color = Cyan, fontSize = 9.sp)
                                else -> OutlinedButton(
                                    onClick = { onDownloadVoice(option.id) },
                                    modifier = Modifier.height(29.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp),
                                    shape = RoundedCornerShape(7.dp)
                                ) { Text(if (resumable) "Resume" else "Download", fontSize = 8.sp) }
                            }
                        }
                    )
                }
            }
        }
    }
}


@Composable
private fun SubtitleVoiceCard(
    cue: SubtitleCue,
    index: Int,
    active: Boolean,
    recordedFile: File?,
    playing: Boolean,
    generating: Boolean,
    generationProgress: Int,
    generationPhase: String,
    selectedVoice: String,
    onlineMode: Boolean,
    voicePackInstalled: Boolean,
    voiceDownloadProgress: Float?,
    speed: Float,
    onTextChange: (Int, String) -> Unit,
    onSeek: (Long) -> Unit,
    onPlayStop: (Int) -> Unit,
    onVoiceChange: (Int, String) -> Unit,
    onVoiceMenuOpen: () -> Unit,
    onSpeedChange: (Int, Float) -> Unit,
    onGenerate: (Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(DubbingCard).border(if (active) 2.dp else 1.dp, if (active) Cyan else Color(0xFF3B4255), RoundedCornerShape(17.dp)).clickable { onSeek(cue.startMs) }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${formatDubbingTime(cue.startMs)} – ${formatDubbingTime(cue.endMs)}", color = if (active) Cyan else Color(0xFFA8AFC0), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (recordedFile != null) {
                IconButton(onClick = { onPlayStop(index) }, modifier = Modifier.size(34.dp)) {
                    Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, "Play or stop recorded voice", tint = Cyan, modifier = Modifier.size(18.dp))
                }
            } else Icon(Icons.Default.GraphicEq, null, tint = Color(0xFFB3B9CB), modifier = Modifier.size(19.dp))
        }
        androidx.compose.material3.OutlinedTextField(value = cue.text, onValueChange = { onTextChange(index, it) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), maxLines = 3, label = { androidx.compose.material3.Text("Subtitle text") })
        recordedFile?.let { file ->
            val duration by produceState(initialValue = 0L, file.absolutePath) {
                value = withContext(Dispatchers.IO) { audioDurationMs(file) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 5.dp)) {
                AudioWaveform(Modifier.weight(1f).height(24.dp), playing)
                Text(formatDubbingTime(duration), color = Cyan, fontSize = 10.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        var voiceMenuExpanded by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().padding(top = 7.dp)) {
            Button(
                onClick = { onVoiceMenuOpen(); voiceMenuExpanded = true },
                modifier = Modifier.fillMaxWidth().height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30364A)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Voice: ${voiceDisplayName(selectedVoice)} ▾", color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                Text(
                    when {
                        voiceDownloadProgress != null -> "Downloading ${(voiceDownloadProgress * 100).toInt()}%"
                        voicePackInstalled -> "Offline ready"
                        else -> "Download required"
                    },
                    color = if (voicePackInstalled) Color(0xFF8DE7B0) else Color(0xFFFFD37D),
                    fontSize = 8.sp
                )
            }
            DropdownMenu(expanded = voiceMenuExpanded, onDismissRequest = { voiceMenuExpanded = false }) {
                availableVoiceIds(onlineMode).forEach { voice ->
                    DropdownMenuItem(
                        text = { Text(voiceDisplayName(voice)) },
                        onClick = { voiceMenuExpanded = false; onVoiceChange(index, voice) }
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("Speed", color = Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.width(42.dp))
            Slider(
                value = speed,
                onValueChange = { onSpeedChange(index, it) },
                valueRange = 0.75f..1.5f,
                steps = 14,
                modifier = Modifier.weight(1f)
            )
            Text("%.2fx".format(speed), color = Cyan, fontSize = 11.sp, modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
        }
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val (genInteraction, genSnappy) = rememberSnappyButton()
            Button(
                onClick = { onGenerate(index) },
                enabled = !generating,
                interactionSource = genInteraction,
                modifier = genSnappy.weight(1f).height(42.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C7480)),
                shape = RoundedCornerShape(11.dp)
            ) {
                Icon(Icons.Default.GraphicEq, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (generating) "Generating $generationProgress% $generationPhase" else "Generate voice", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (recordedFile != null) {
                val (remInteraction, remSnappy) = rememberSnappyButton()
                TextButton(onClick = { onRemove(index) }, interactionSource = remInteraction, modifier = remSnappy.widthIn(min = 68.dp)) { Text("Remove", color = Color(0xFFCF9DA6), fontSize = 10.sp) }
            }
        }
        if (generating) {
            LinearProgressIndicator(
                progress = { generationProgress.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(3.dp)),
                color = Cyan,
                trackColor = Color(0xFF41485B)
            )
            Text("Progress test: $generationProgress% $generationPhase • Logcat: YelinvoiceTTS", color = Color(0xFF858DA3), fontSize = 8.sp)
        }
    }
}

@Composable
private fun AudioWaveform(modifier: Modifier, playing: Boolean) {
    Canvas(modifier) {
        val center = size.height / 2f
        for (bar in 0 until 34) {
            val height = (3f + abs(sin((bar + 2) * 1.7)).toFloat() * (size.height * .38f)) * if (playing) 1.15f else .8f
            drawLine(if (playing) Cyan else Color(0xFF74E8FF), androidx.compose.ui.geometry.Offset(bar * size.width / 34f, center - height), androidx.compose.ui.geometry.Offset(bar * size.width / 34f, center + height), 1.7f, StrokeCap.Round)
        }
    }
}

private fun audioDurationMs(file: File): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        runCatching { retriever.release() }
    }
}

private fun timelineProgress(positionMs: Long, cues: List<SubtitleCue>): Float {
    val total = cues.maxOfOrNull { it.endMs } ?: return 0f
    return (positionMs.toFloat() / total.coerceAtLeast(1L)).coerceIn(0f, 1f)
}

private fun formatDubbingTime(milliseconds: Long): String {
    val safeMs = milliseconds.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val remainingMs = safeMs % 1000L
    return "%02d:%02d.%03d".format(totalSeconds / 60L, totalSeconds % 60L, remainingMs)
}

private fun extractTimelineThumbnails(context: android.content.Context, uri: Uri, totalMs: Long): List<ImageBitmap> {
    val retriever = MediaMetadataRetriever()
    return runCatching {
        retriever.setDataSource(context, uri)
        val count = (totalMs / 2_000L).toInt().coerceIn(8, 36)
        (0 until count).mapNotNull { index ->
            val timeMs = if (count <= 1) 0L else (totalMs * index / (count - 1)).coerceAtLeast(0L)
            retriever.getFrameAtTime(timeMs * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { source ->
                val width = 120
                val height = 68
                val scaled = Bitmap.createScaledBitmap(source, width, height, true)
                if (scaled !== source) source.recycle()
                scaled.asImageBitmap()
            }
        }
    }.getOrDefault(emptyList()).also { runCatching { retriever.release() } }
}

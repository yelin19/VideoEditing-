package com.example.videoediting

import android.graphics.Bitmap
import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.snapshotFlow
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

private val DubbingPanel = Color(0xFF1B1F2C)
private val DubbingCard = Color(0xFF262B3B)
private val TimelineTrack = Color(0xFF30364A)
private val Cyan = Color(0xFF62E8FF)
private val Violet = Color(0xFFB887FF)

@Composable
internal fun DubbingScreen(
    videoUri: Uri?,
    initialCues: List<SubtitleCue>,
    initialVoiceTracks: Map<Int, String>,
    initialVoiceOffsets: Map<Int, Long>,
    initialVoiceTrimDurations: Map<Int, Long>,
    initialMuteOriginal: Boolean,
    onCuesChange: (List<SubtitleCue>) -> Unit,
    onVoiceTracksChange: (Map<Int, String>) -> Unit,
    onVoiceOffsetsChange: (Map<Int, Long>) -> Unit,
    onVoiceTrimDurationsChange: (Map<Int, Long>) -> Unit,
    onMuteOriginalChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dubbingScope = rememberCoroutineScope()
    var cues by remember(initialCues) { mutableStateOf(initialCues) }
    val voicePaths = remember(initialVoiceTracks) {
        mutableStateMapOf<Int, String>().apply {
            initialVoiceTracks
                .filter { (_, path) -> File(path).isFile && File(path).length() > 0L }
                .forEach { (index, path) -> put(index, path) }
        }
    }
    val voiceOffsets = remember(initialVoiceOffsets) { mutableStateMapOf<Int, Long>().apply { putAll(initialVoiceOffsets) } }
    val voiceTrimDurations = remember(initialVoiceTrimDurations) { mutableStateMapOf<Int, Long>().apply { putAll(initialVoiceTrimDurations) } }
    var positionMs by remember { mutableLongStateOf(0L) }
    var playingIndex by remember { mutableIntStateOf(-1) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val recorderHolder = remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingIndex by remember { mutableIntStateOf(-1) }
    var recordingPath by remember { mutableStateOf<String?>(null) }
    var recordingStartedAt by remember { mutableLongStateOf(0L) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }
    var pendingRecordIndex by remember { mutableStateOf<Int?>(null) }
    var screenMessage by remember { mutableStateOf<String?>(null) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var subtitleSeekRequestKey by remember { mutableIntStateOf(0) }
    var showVoiceTimeline by remember { mutableStateOf(true) }
    var muteOriginal by remember(initialMuteOriginal) { mutableStateOf(initialMuteOriginal) }
    val activeIndex = cues.indexOfFirst { positionMs >= it.startMs && positionMs < it.endMs }.let { if (it < 0) 0 else it }
    val latestActivePlayer = rememberUpdatedState(activePlayer)
    val latestRecorder = rememberUpdatedState(recorderHolder.value)

    fun publishVoicePaths() {
        onVoiceTracksChange(voicePaths.toMap())
    }

    fun publishVoiceOffsets() {
        onVoiceOffsetsChange(voiceOffsets.toMap())
    }

    fun publishVoiceTrimDurations() {
        onVoiceTrimDurationsChange(voiceTrimDurations.toMap())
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

    fun stopRecording() {
        val index = recordingIndex
        val path = recordingPath?.let(::File)
        val recorder = recorderHolder.value
        recordingIndex = -1
        recordingPath = null
        recordingStartedAt = 0L
        recordingElapsedMs = 0L
        recorderHolder.value = null
        if (recorder == null || index < 0 || path == null) return
        dubbingScope.launch {
            val savedDuration = withContext(Dispatchers.IO) {
                runCatching {
                    recorder.stop()
                    recorder.release()
                    if (path.isFile && path.length() > 0L) {
                        voicePaths[index]?.let { oldPath -> if (oldPath != path.absolutePath) File(oldPath).delete() }
                        audioDurationMs(path)
                    } else {
                        path.delete()
                        -1L
                    }
                }.getOrElse {
                    runCatching { recorder.release() }
                    runCatching { path.delete() }
                    -2L
                }
            }
            when {
                savedDuration >= 0L -> {
                    voicePaths[index] = path.absolutePath
                    voiceOffsets[index] = 0L
                    publishVoiceOffsets()
                    if (savedDuration > 0L) {
                        voiceTrimDurations[index] = savedDuration
                        publishVoiceTrimDurations()
                    }
                    publishVoicePaths()
                    screenMessage = "Subtitle ${index + 1} အသံကို သိမ်းပြီးပါပြီ။"
                }
                savedDuration == -1L -> {
                    screenMessage = "အသံမရရှိပါ။ ထပ်မံ record လုပ်ပါ။"
                }
                else -> {
                    screenMessage = "အသံသွင်းခြင်း မအောင်မြင်ပါ။"
                }
            }
        }
    }

    fun beginRecording(index: Int) {
        val cue = cues.getOrNull(index) ?: return
        stopVoicePreview()
        if (recordingIndex >= 0) stopRecording()
        val directory = File(context.filesDir, "subtitle-voices").apply { mkdirs() }
        val output = File(directory, "cue_${index}_${System.currentTimeMillis()}.m4a")
        runCatching {
            MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(128_000)
                setOutputFile(output.absolutePath)
                prepare()
                start()
            }
        }.onSuccess { recorder ->
            recorderHolder.value = recorder
            recordingIndex = index
            recordingPath = output.absolutePath
            recordingStartedAt = System.currentTimeMillis()
            recordingElapsedMs = 0L
            positionMs = cue.startMs
            screenMessage = "Subtitle ${index + 1} ကို ပြောပြီး Stop ကိုနှိပ်ပါ။"
        }.onFailure {
            output.delete()
            screenMessage = it.message ?: "Microphone ကို အသုံးပြု၍မရပါ။"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val index = pendingRecordIndex
        pendingRecordIndex = null
        if (granted && index != null) beginRecording(index)
        else if (!granted) screenMessage = "အသံသွင်းရန် Microphone permission လိုအပ်ပါသည်။"
    }

    fun requestOrBeginRecording(index: Int) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            beginRecording(index)
        } else {
            pendingRecordIndex = index
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(recordingIndex, recordingStartedAt) {
        while (recordingIndex >= 0) {
            recordingElapsedMs = (System.currentTimeMillis() - recordingStartedAt).coerceAtLeast(0L)
            delay(200)
        }
    }

    LaunchedEffect(activeIndex, cues.size) {
        if (cues.isNotEmpty() && activeIndex in cues.indices) selectedIndex = activeIndex
    }

    DisposableEffect(Unit) {
        onDispose {
            latestActivePlayer.value?.runCatching { stop() }
            latestActivePlayer.value?.release()
            latestRecorder.value?.runCatching { stop() }
            latestRecorder.value?.release()
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF11141D)) ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val (backInteraction, backSnappy) = rememberSnappyButton()
            IconButton(onClick = {
                if (recordingIndex >= 0) stopRecording()
                onBack()
            }, interactionSource = backInteraction, modifier = backSnappy) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("VOICE DUBBING", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Subtitle & Voice Editor", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            val (doneInteraction, doneSnappy) = rememberSnappyButton()
            TextButton(onClick = {
                if (recordingIndex >= 0) stopRecording()
                publishVoicePaths()
                publishVoiceOffsets()
                publishVoiceTrimDurations()
                onBack()
            }, interactionSource = doneInteraction, modifier = doneSnappy) { Text("Done", color = Color.White) }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            Box(Modifier.fillMaxWidth().height(400.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black)) {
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
                        modifier = Modifier.fillMaxSize(),
                        fillVideo = false,
                        seekToMs = positionMs,
                        seekRequestKey = subtitleSeekRequestKey,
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
                Text(formatDubbingTime(positionMs), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(54.dp))
                LinearProgressIndicator(progress = { timelineProgress(positionMs, cues) }, modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(3.dp)), color = Cyan, trackColor = Color(0xFF41485B))
                Text(formatDubbingTime(cues.maxOfOrNull { it.endMs } ?: 0L), color = Color(0xFFA7ACBC), fontSize = 12.sp, modifier = Modifier.width(54.dp))
            }

            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (muteOriginal) "Original video audio: OFF" else "Original video audio: ON", color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Switch(checked = !muteOriginal, onCheckedChange = { muteOriginal = !it; onMuteOriginalChange(muteOriginal) })
            }
            if (showVoiceTimeline) {
                VoiceAlignmentTimeline(
                    cues = cues,
                    videoUri = videoUri,
                    selectedIndex = selectedIndex.coerceIn(0, cues.lastIndex.coerceAtLeast(0)),
                    positionMs = positionMs,
                    voicePaths = voicePaths,
                    voiceOffsets = voiceOffsets,
                    voiceTrimDurations = voiceTrimDurations,
                    onSeek = { target ->
                        positionMs = target
                        cues.indexOfFirst { target >= it.startMs && target < it.endMs }
                            .takeIf { it >= 0 }
                            ?.let { selectedIndex = it }
                        subtitleSeekRequestKey++
                    },
                    onOffsetChange = { index, offset ->
                        voiceOffsets[index] = offset.coerceIn(-60_000L, 60_000L)
                        publishVoiceOffsets()
                    },
                    onTrimDurationChange = { index, duration ->
                        voiceTrimDurations[index] = duration.coerceAtLeast(1_000L)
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

            screenMessage?.let { Text(it, color = if (recordingIndex >= 0) Cyan else Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp)) }
        }

        if (cues.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.GraphicEq, null, tint = Violet, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Generate or import subtitles first", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Timed subtitle cards will appear here for manual voice recording.", color = Color(0xFFA7ACBC), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            val safeIndex = selectedIndex.coerceIn(0, cues.lastIndex)
            val selectedCue = cues[safeIndex]
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val (prevInteraction, prevSnappy) = rememberSnappyButton()
                val (nextInteraction, nextSnappy) = rememberSnappyButton()
                TextButton(enabled = safeIndex > 0, onClick = { selectSubtitle(safeIndex - 1) }, interactionSource = prevInteraction, modifier = prevSnappy) { Text("‹ Prev") }
                Text("Subtitle ${safeIndex + 1} / ${cues.size}", color = Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                TextButton(enabled = safeIndex < cues.lastIndex, onClick = { selectSubtitle(safeIndex + 1) }, interactionSource = nextInteraction, modifier = nextSnappy) { Text("Next ›") }
            }
            SubtitleVoiceCard(
                cue = selectedCue,
                index = safeIndex,
                active = safeIndex == activeIndex,
                recordedFile = voicePaths[safeIndex]?.let(::File)?.takeIf { it.isFile },
                playing = safeIndex == playingIndex,
                recording = safeIndex == recordingIndex,
                recordingElapsedMs = recordingElapsedMs,
                onTextChange = { index, text ->
                    stopVoicePreview()
                    voicePaths.remove(index)?.let { File(it).delete() }
                    voiceTrimDurations.remove(index)
                    publishVoicePaths()
                    publishVoiceTrimDurations()
                    cues = cues.toMutableList().also { it[index] = it[index].copy(text = text) }
                    onCuesChange(cues)
                },
                onSeek = { positionMs = it; subtitleSeekRequestKey++ },
                onPlayStop = { index -> if (playingIndex == index) stopVoicePreview() else startVoicePreview(index) },
                onRecord = { index ->
                    if (recordingIndex == index) stopRecording() else {
                        if (recordingIndex >= 0) stopRecording()
                        requestOrBeginRecording(index)
                    }
                },
                onRemove = { index ->
                    if (recordingIndex == index) stopRecording()
                    if (playingIndex == index) stopVoicePreview()
                    voicePaths.remove(index)?.let { File(it).delete() }
                    voiceTrimDurations.remove(index)
                    publishVoicePaths()
                    publishVoiceTrimDurations()
                    screenMessage = "Subtitle ${index + 1} အသံကို ဖယ်ရှားပြီးပါပြီ။"
                }
            )
        }
    }
}

@Composable
private fun VoiceAlignmentTimeline(
    cues: List<SubtitleCue>,
    videoUri: Uri?,
    selectedIndex: Int,
    positionMs: Long,
    voicePaths: Map<Int, String>,
    voiceOffsets: Map<Int, Long>,
    voiceTrimDurations: Map<Int, Long>,
    onSeek: (Long) -> Unit,
    onOffsetChange: (Int, Long) -> Unit,
    onTrimDurationChange: (Int, Long) -> Unit,
    onToggleVisibility: () -> Unit
) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val total = (cues.maxOfOrNull { it.endMs } ?: 30_000L).coerceAtLeast(1L)
    val laneHeight = 38.dp
    val density = LocalDensity.current
    val pxPerSecond = 55f
    val timelineWidth = maxOf(760.dp, with(density) { (total.toFloat() / 1000f * pxPerSecond).toDp() })
    val timelineWidthPx = with(density) { timelineWidth.toPx() }
    val laneHeightPx = with(density) { laneHeight.toPx() }
    val latestVoiceOffsets = rememberUpdatedState(voiceOffsets)
    val latestVoiceTrimDurations = rememberUpdatedState(voiceTrimDurations)
    val latestPositionMs = rememberUpdatedState(positionMs)
    var timelineGestureActive by remember { mutableStateOf(false) }
    val latestTimelineGestureActive = rememberUpdatedState(timelineGestureActive)
    var filmstrip by remember(videoUri, total) { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    val rulerHeight = 22.dp
    val filmstripHeight = 44.dp
    val rulerHeightPx = with(density) { rulerHeight.toPx() }
    val filmstripHeightPx = with(density) { filmstripHeight.toPx() }
    val timelineHeight = rulerHeight + filmstripHeight + laneHeight * 2

    LaunchedEffect(videoUri, total) {
        val sourceUri = videoUri ?: run {
            filmstrip = emptyList()
            return@LaunchedEffect
        }
        filmstrip = withContext(Dispatchers.IO) { extractTimelineThumbnails(context, sourceUri, total) }
    }

    val voiceSnapshot = voicePaths.toMap()
    val cachedFileDurations by produceState<Map<Int, Long>>(initialValue = emptyMap(), voiceSnapshot) {
        value = withContext(Dispatchers.IO) {
            voiceSnapshot.mapValues { (_, path) ->
                val f = File(path)
                if (f.isFile) audioDurationMs(f) else -1L
            }
        }
    }
    val validVoiceIndices = remember(cachedFileDurations) {
        cachedFileDurations.filterValues { it >= 0L }.keys
    }
    val rulerPaint = remember(density) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(154, 162, 181)
            textSize = 9f * density.density
            isAntiAlias = true
        }
    }
    val subLabelPaint = remember(density) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 10f * density.density
            isFakeBoldText = true
            isAntiAlias = true
        }
    }
    val waveformPath = remember { Path() }

    fun availableClipDuration(index: Int): Long {
        val cueDuration = (cues.getOrNull(index)?.endMs ?: 0L) - (cues.getOrNull(index)?.startMs ?: 0L)
        val fileDuration = cachedFileDurations[index] ?: 0L
        return (fileDuration.takeIf { it > 0L } ?: cueDuration).coerceAtLeast(1_000L)
    }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(DubbingPanel).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("VOICE ALIGNMENT · drag each clip left / right", color = Color(0xFF7DDAFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onToggleVisibility, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                Text("Hide", color = Color(0xFFB7C0D8), fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(48.dp).height(timelineHeight), verticalArrangement = Arrangement.Bottom) {
                Spacer(Modifier.height(rulerHeight + filmstripHeight))
                Text("V1", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("V2", color = Violet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            BoxWithConstraints(Modifier.weight(1f).height(timelineHeight)) {
                val viewportWidth = maxWidth
                var suppressScrollSeek by remember { mutableStateOf(false) }
                LaunchedEffect(positionMs, timelineWidthPx, total, scroll.maxValue) {
                    val target = (positionMs.toFloat() / total * timelineWidthPx).toInt().coerceIn(0, scroll.maxValue)
                    if (!timelineGestureActive && !scroll.isScrollInProgress && kotlin.math.abs(scroll.value - target) > 4) {
                        suppressScrollSeek = true
                        scroll.scrollTo(target)
                        suppressScrollSeek = false
                    }
                }
                LaunchedEffect(timelineWidthPx, total) {
                    snapshotFlow { scroll.value }.collectLatest { value ->
                        if (!suppressScrollSeek && !latestTimelineGestureActive.value) {
                            val current = (value.toFloat() / timelineWidthPx * total).toLong().coerceIn(0L, total)
                            if (kotlin.math.abs(current - latestPositionMs.value) > 40L) onSeek(current)
                        }
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxSize().horizontalScroll(scroll, enabled = !timelineGestureActive), verticalAlignment = Alignment.Top) {
                        Spacer(Modifier.width(viewportWidth * .5f))
                        Box(Modifier.width(timelineWidth).height(timelineHeight)
                .pointerInput(total) {
                    detectTapGestures { offset -> onSeek((offset.x / timelineWidthPx * total).toLong().coerceIn(0L, total)) }
                }
                .pointerInput(total, voicePaths) {
                    var draggingIndex = -1
                    var trimmingIndex = -1
                    var scrubbing = false
                    var scrubPositionMs = positionMs
                    var scrubStartScroll = 0
                    var scrubDragX = 0f
                        detectDragGestures(
                            onDragStart = { offset ->
                                timelineGestureActive = true
                                val lane = ((offset.y - rulerHeightPx - filmstripHeightPx) / laneHeightPx).toInt()
                            draggingIndex = cues.indices.firstOrNull { index ->
                                if (lane !in 0..1 || index % 2 != lane || index !in validVoiceIndices) return@firstOrNull false
                                val timingOffset = latestVoiceOffsets.value[index] ?: 0L
                                val duration = latestVoiceTrimDurations.value[index] ?: availableClipDuration(index)
                                val clipLeft = (cues[index].startMs + timingOffset).coerceIn(0L, total).toFloat() / total * timelineWidthPx
                                val clipRight = (cues[index].startMs + timingOffset + duration).coerceIn(0L, total).toFloat() / total * timelineWidthPx
                                offset.x in (clipLeft - 12f)..(clipRight + 12f)
                            } ?: -1
                            trimmingIndex = if (draggingIndex >= 0) {
                                val index = draggingIndex
                                val timingOffset = latestVoiceOffsets.value[index] ?: 0L
                                val duration = latestVoiceTrimDurations.value[index] ?: availableClipDuration(index)
                                val clipRight = (cues[index].startMs + timingOffset + duration).coerceIn(0L, total).toFloat() / total * timelineWidthPx
                                if (offset.x >= clipRight - 24f) index else -1
                            } else -1
                            scrubbing = draggingIndex < 0
                            scrubPositionMs = latestPositionMs.value
                            scrubStartScroll = scroll.value
                            scrubDragX = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (scrubbing) {
                                scrubDragX += dragAmount.x
                                val targetScroll = (scrubStartScroll - scrubDragX).toInt().coerceIn(0, scroll.maxValue)
                                scroll.dispatchRawDelta(targetScroll - scroll.value.toFloat())
                                scrubPositionMs = (scroll.value.toFloat() / timelineWidthPx * total).toLong().coerceIn(0L, total)
                                onSeek(scrubPositionMs)
                            } else if (trimmingIndex >= 0) {
                                val index = trimmingIndex
                                val maxDuration = availableClipDuration(index)
                                val currentDuration = latestVoiceTrimDurations.value[index] ?: maxDuration
                                val minimumDuration = minOf(2_000L, maxDuration)
                                val deltaMs = (dragAmount.x / timelineWidthPx * total).toLong()
                                onTrimDurationChange(index, (currentDuration + deltaMs).coerceIn(minimumDuration, maxDuration))
                            } else if (draggingIndex >= 0) {
                                val deltaMs = (dragAmount.x / timelineWidthPx * total).toLong()
                                onOffsetChange(draggingIndex, (latestVoiceOffsets.value[draggingIndex] ?: 0L) + deltaMs)
                            }
                        },
                        onDragEnd = { draggingIndex = -1; trimmingIndex = -1; scrubbing = false; timelineGestureActive = false },
                        onDragCancel = { draggingIndex = -1; trimmingIndex = -1; scrubbing = false; timelineGestureActive = false }
                    )
                }) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFF202636), androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Size(size.width, rulerHeightPx + filmstripHeightPx))

                    val tickStepMs = 2_000L
                    var tickMs = 0L
                    while (tickMs <= total) {
                        val tickX = size.width * tickMs / total
                        drawLine(Color(0xFF7B849A), androidx.compose.ui.geometry.Offset(tickX, rulerHeightPx - 7f), androidx.compose.ui.geometry.Offset(tickX, rulerHeightPx), 1f)
                        drawContext.canvas.nativeCanvas.drawText(formatDubbingTime(tickMs), tickX + 3f, rulerHeightPx - 9f, rulerPaint)
                        tickMs += tickStepMs
                    }
                    if (filmstrip.isEmpty()) {
                        drawRect(Color(0xFF151A26), androidx.compose.ui.geometry.Offset(0f, rulerHeightPx), androidx.compose.ui.geometry.Size(size.width, filmstripHeightPx))
                    } else {
                        val thumbWidth = size.width / filmstrip.size.toFloat()
                        filmstrip.forEachIndexed { thumbIndex, thumbnail ->
                            drawImage(thumbnail, dstOffset = IntOffset((thumbIndex * thumbWidth).toInt(), rulerHeightPx.toInt()), dstSize = IntSize(thumbWidth.toInt().coerceAtLeast(1), filmstripHeightPx.toInt()))
                        }
                    }
                    drawLine(Color(0xFF0C111A), androidx.compose.ui.geometry.Offset(0f, rulerHeightPx + filmstripHeightPx), androidx.compose.ui.geometry.Offset(size.width, rulerHeightPx + filmstripHeightPx), 1f)
                    repeat(2) { lane -> drawRoundRect(TimelineTrack, androidx.compose.ui.geometry.Offset(0f, rulerHeightPx + filmstripHeightPx + lane * laneHeightPx + 3f), androidx.compose.ui.geometry.Size(size.width, laneHeightPx - 5f), CornerRadius(4f, 4f)) }
                    cues.forEachIndexed { index, cue ->
                        if (index in validVoiceIndices) {
                            val offset = voiceOffsets[index] ?: 0L
                            val duration = voiceTrimDurations[index] ?: availableClipDuration(index)
                            val left = size.width * (cue.startMs + offset).coerceIn(0L, total) / total
                            val right = (size.width * (cue.startMs + offset + duration).coerceIn(0L, total) / total).coerceAtLeast(left + 22f)
                            val top = rulerHeightPx + filmstripHeightPx + (index % 2) * laneHeightPx + 5f
                            val clipHeight = laneHeightPx - 10f
                            val clipSize = androidx.compose.ui.geometry.Size(right - left, clipHeight)
                            val clipOffset = androidx.compose.ui.geometry.Offset(left, top)
                            drawRoundRect(Color(0xFF124E5B), clipOffset, clipSize, CornerRadius(6f, 6f))

                            val waveform = waveformPath.apply { reset() }
                            val waveformLeft = left + 5f
                            val waveformRight = right - 5f
                            val waveformBottom = top + clipHeight - 5f
                            val waveformWidth = (waveformRight - waveformLeft).coerceAtLeast(8f)
                            val waveformTop = top + clipHeight - 14f
                            val segment = waveformWidth / 3f
                            waveform.moveTo(waveformLeft, waveformBottom)
                            waveform.lineTo(waveformLeft, waveformTop + 5f)
                            waveform.cubicTo(waveformLeft + segment * .25f, waveformTop - 1f, waveformLeft + segment * .35f, waveformTop - 1f, waveformLeft + segment * .5f, waveformTop + 5f)
                            waveform.cubicTo(waveformLeft + segment * .68f, waveformTop + 12f, waveformLeft + segment * .82f, waveformTop + 12f, waveformLeft + segment, waveformTop + 4f)
                            waveform.cubicTo(waveformLeft + segment * 1.18f, waveformTop - 3f, waveformLeft + segment * 1.34f, waveformTop - 3f, waveformLeft + segment * 1.5f, waveformTop + 5f)
                            waveform.cubicTo(waveformLeft + segment * 1.68f, waveformTop + 12f, waveformLeft + segment * 1.84f, waveformTop + 12f, waveformLeft + segment * 2f, waveformTop + 4f)
                            waveform.cubicTo(waveformLeft + segment * 2.18f, waveformTop - 2f, waveformLeft + segment * 2.34f, waveformTop - 2f, waveformLeft + segment * 2.5f, waveformTop + 5f)
                            waveform.cubicTo(waveformLeft + segment * 2.7f, waveformTop + 12f, waveformRight - 4f, waveformTop + 10f, waveformRight, waveformTop + 4f)
                            waveform.lineTo(waveformRight, waveformBottom)
                            waveform.close()
                            drawPath(waveform, Color(0xFF26C6DA))

                            val iconX = left + 10f
                            val iconTop = top + 2f
                            drawLine(Color.White, androidx.compose.ui.geometry.Offset(iconX, iconTop + 2f), androidx.compose.ui.geometry.Offset(iconX, iconTop + 9f), 2f)
                            drawLine(Color.White, androidx.compose.ui.geometry.Offset(iconX + 5f, iconTop), androidx.compose.ui.geometry.Offset(iconX + 5f, iconTop + 11f), 2f)
                            drawLine(Color.White, androidx.compose.ui.geometry.Offset(iconX + 10f, iconTop + 3f), androidx.compose.ui.geometry.Offset(iconX + 10f, iconTop + 8f), 2f)
                            drawContext.canvas.nativeCanvas.drawText("Sub ${index + 1}", left + 22f, top + 12f, subLabelPaint)

                            if (index == selectedIndex) {
                                drawRoundRect(Color.White, clipOffset, clipSize, CornerRadius(4f, 4f), style = Stroke(width = 1.5f))
                                val handleWidth = 8f
                                drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(left, top), androidx.compose.ui.geometry.Size(handleWidth, clipHeight), CornerRadius(3f, 3f))
                                drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(right - handleWidth, top), androidx.compose.ui.geometry.Size(handleWidth, clipHeight), CornerRadius(3f, 3f))
                                drawLine(Color(0xFF17343B), androidx.compose.ui.geometry.Offset(left + handleWidth / 2f, top + 7f), androidx.compose.ui.geometry.Offset(left + handleWidth / 2f, top + clipHeight - 7f), 2f)
                                drawLine(Color(0xFF17343B), androidx.compose.ui.geometry.Offset(right - handleWidth / 2f, top + 7f), androidx.compose.ui.geometry.Offset(right - handleWidth / 2f, top + clipHeight - 7f), 2f)
                            }
                        }
                    }
                }
            }
                        Spacer(Modifier.width(viewportWidth * .5f))
                    }
                    Box(Modifier.align(Alignment.Center).zIndex(20f).width(2.dp).fillMaxHeight().background(Color.White))
                }
            }
        }
        Text(if (voicePaths.isEmpty()) "Record a subtitle voice first; its clip will appear in V1/V2." else "Drag the clip body to move · drag the right white handle to trim · minimum 2 seconds", color = Color(0xFF7D8498), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SubtitleVoiceCard(
    cue: SubtitleCue,
    index: Int,
    active: Boolean,
    recordedFile: File?,
    playing: Boolean,
    recording: Boolean,
    recordingElapsedMs: Long,
    onTextChange: (Int, String) -> Unit,
    onSeek: (Long) -> Unit,
    onPlayStop: (Int) -> Unit,
    onRecord: (Int) -> Unit,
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
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val (recInteraction, recSnappy) = rememberSnappyButton()
            Button(onClick = { onRecord(index) }, interactionSource = recInteraction, modifier = recSnappy.weight(1f).height(42.dp), colors = ButtonDefaults.buttonColors(containerColor = if (recording) Color(0xFFB84C65) else Violet), shape = RoundedCornerShape(11.dp)) {
                Icon(if (recording) Icons.Default.Stop else Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (recording) "Stop ${formatDubbingTime(recordingElapsedMs)}" else if (recordedFile != null) "Record again" else "Record voice", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (recordedFile != null) {
                val (remInteraction, remSnappy) = rememberSnappyButton()
                TextButton(onClick = { onRemove(index) }, interactionSource = remInteraction, modifier = remSnappy.widthIn(min = 68.dp)) { Text("Remove", color = Color(0xFFCF9DA6), fontSize = 10.sp) }
            }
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
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1000L
    return "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

private fun extractTimelineThumbnails(context: android.content.Context, uri: Uri, totalMs: Long): List<ImageBitmap> {
    val retriever = MediaMetadataRetriever()
    return runCatching {
        retriever.setDataSource(context, uri)
        val count = 14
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

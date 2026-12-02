package com.example.videoediting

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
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
    onCuesChange: (List<SubtitleCue>) -> Unit,
    onVoiceTracksChange: (Map<Int, String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var cues by remember(initialCues) { mutableStateOf(initialCues) }
    val voicePaths = remember(initialVoiceTracks) {
        mutableStateMapOf<Int, String>().apply {
            initialVoiceTracks
                .filter { (_, path) -> File(path).isFile && File(path).length() > 0L }
                .forEach { (index, path) -> put(index, path) }
        }
    }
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
    val cardListState = rememberLazyListState()
    val activeIndex = cues.indexOfFirst { positionMs >= it.startMs && positionMs < it.endMs }.let { if (it < 0) 0 else it }
    val latestActivePlayer = rememberUpdatedState(activePlayer)
    val latestRecorder = rememberUpdatedState(recorderHolder.value)

    fun publishVoicePaths() {
        onVoiceTracksChange(voicePaths.toMap())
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
            positionMs = cues.getOrNull(index)?.startMs ?: positionMs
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
        runCatching { recorder.stop() }
            .onSuccess {
                recorder.release()
                if (path.isFile && path.length() > 0L) {
                    voicePaths[index]?.let { oldPath -> if (oldPath != path.absolutePath) File(oldPath).delete() }
                    voicePaths[index] = path.absolutePath
                    publishVoicePaths()
                    screenMessage = "Subtitle ${index + 1} အသံကို သိမ်းပြီးပါပြီ။"
                } else {
                    path.delete()
                    screenMessage = "အသံမရရှိပါ။ ထပ်မံ record လုပ်ပါ။"
                }
            }
            .onFailure {
                recorder.release()
                path.delete()
                screenMessage = it.message ?: "အသံသွင်းခြင်း မအောင်မြင်ပါ။"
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
        if (cues.isNotEmpty() && activeIndex in cues.indices) cardListState.animateScrollToItem(activeIndex)
    }

    DisposableEffect(Unit) {
        onDispose {
            latestActivePlayer.value?.runCatching { stop() }
            latestActivePlayer.value?.release()
            latestRecorder.value?.runCatching { stop() }
            latestRecorder.value?.release()
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF11141D))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (recordingIndex >= 0) stopRecording()
                onBack()
            }) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("VOICE DUBBING", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Subtitle & Voice Editor", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = {
                screenMessage = if (voicePaths.isEmpty()) "Subtitle တစ်ခုချင်းစီကို Record လုပ်ပြီးနောက် main editor မှ Export လုပ်ပါ။"
                else "${voicePaths.size} ခုသော ကိုယ်တိုင်သွင်းထားသည့်အသံများကို main editor မှ Export လုပ်နိုင်ပါပြီ။"
            }) { Text("Done", color = Color.White) }
        }

        Column(Modifier.padding(horizontal = 12.dp).weight(1.18f)) {
            Box(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black)) {
                if (videoUri != null) {
                    VideoPreview(
                        uri = videoUri,
                        replacementAudioUri = null,
                        mirror = false,
                        zoom = 1f,
                        muteVideoAudio = true,
                        videoAudioVolume = 0f,
                        replacementAudioEnabled = false,
                        replacementAudioVolume = 0f,
                        restartToZeroKey = 0,
                        subtitleCues = cues,
                        recordedVoiceTracks = voicePaths,
                        modifier = Modifier.fillMaxSize(),
                        fillVideo = true,
                        onPosition = { positionMs = it }
                    )
                    val cue = cues.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }
                    if (cue != null) {
                        Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 22.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black.copy(alpha = .72f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(cue.text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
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

            SyncedMiniTimeline(cues, positionMs, voicePaths, onSeek = { positionMs = it })

            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, null, tint = Cyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("RECORD YOUR VOICE FOR EACH SUBTITLE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${voicePaths.size}/${cues.size}", color = Color(0xFF9299AE), fontSize = 10.sp)
            }
            Text("Subtitle card တစ်ခုချင်းစီမှာ Record နှိပ်ပြီး ကိုယ်တိုင်အသံသွင်းပါ။ သွင်းပြီးသားအသံကို Play နဲ့ ပြန်နားထောင်နိုင်ပါတယ်။", color = Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
            screenMessage?.let { Text(it, color = if (recordingIndex >= 0) Cyan else Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp)) }
        }

        if (cues.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.GraphicEq, null, tint = Violet, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Generate or import subtitles first", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Timed subtitle cards will appear here for manual voice recording.", color = Color(0xFFA7ACBC), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            SubtitleVoiceCards(
                cues = cues,
                activeIndex = activeIndex,
                recordedFiles = voicePaths.mapValues { File(it.value) },
                playingIndex = playingIndex,
                recordingIndex = recordingIndex,
                recordingElapsedMs = recordingElapsedMs,
                listState = cardListState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                onTextChange = { index, text ->
                    stopVoicePreview()
                    voicePaths.remove(index)?.let { File(it).delete() }
                    publishVoicePaths()
                    cues = cues.toMutableList().also { it[index] = it[index].copy(text = text) }
                    onCuesChange(cues)
                },
                onSeek = { positionMs = it },
                onPlayStop = { index ->
                    if (playingIndex == index) stopVoicePreview() else startVoicePreview(index)
                },
                onRecord = { index ->
                    if (recordingIndex == index) stopRecording()
                    else {
                        if (recordingIndex >= 0) stopRecording()
                        requestOrBeginRecording(index)
                    }
                },
                onRemove = { index ->
                    if (recordingIndex == index) stopRecording()
                    if (playingIndex == index) stopVoicePreview()
                    voicePaths.remove(index)?.let { File(it).delete() }
                    publishVoicePaths()
                    screenMessage = "Subtitle ${index + 1} အသံကို ဖယ်ရှားပြီးပါပြီ။"
                }
            )
        }
    }
}

@Composable
private fun SyncedMiniTimeline(cues: List<SubtitleCue>, positionMs: Long, voicePaths: Map<Int, String>, onSeek: (Long) -> Unit) {
    val scroll = rememberScrollState()
    val timelineWidthPx = with(LocalDensity.current) { 760.dp.toPx() }
    val total = (cues.maxOfOrNull { it.endMs } ?: 30_000L).coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(DubbingPanel).padding(8.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(45.dp).height(72.dp), contentAlignment = Alignment.CenterStart) { Text("VOICE", color = Color(0xFF7DDAFF), fontSize = 9.sp, fontWeight = FontWeight.Bold) }
            Box(Modifier.width(760.dp).height(72.dp).pointerInput(total) {
                detectTapGestures { offset -> onSeek((offset.x / timelineWidthPx * total).toLong().coerceIn(0L, total)) }
            }) {
                val cursorX = 760f * positionMs.toFloat() / total
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(TimelineTrack, androidx.compose.ui.geometry.Offset(0f, 22f), androidx.compose.ui.geometry.Size(size.width, 26f), CornerRadius(6f, 6f))
                    cues.forEachIndexed { index, cue ->
                        val left = size.width * cue.startMs / total
                        val right = (size.width * cue.endMs / total).coerceAtLeast(left + 18f)
                        val active = positionMs >= cue.startMs && positionMs < cue.endMs
                        val hasVoice = voicePaths[index]?.let { File(it).isFile } == true
                        drawRoundRect(if (active) Cyan.copy(alpha = .88f) else if (hasVoice) Color(0xFF4D78A5) else Color(0xFF4B4F60), androidx.compose.ui.geometry.Offset(left, 23f), androidx.compose.ui.geometry.Size(right - left, 24f), CornerRadius(5f, 5f))
                        val center = (left + right) / 2f
                        for (bar in 0 until 10) {
                            val height = 5f + abs(sin((index + 1) * (bar + 2).toDouble())).toFloat() * 17f
                            drawLine(if (hasVoice) Color(0xFF74E8FF) else Color(0xFF8C91A2), androidx.compose.ui.geometry.Offset(center - 25f + bar * 6f, 35f - height), androidx.compose.ui.geometry.Offset(center - 25f + bar * 6f, 35f + height), 2.5f, StrokeCap.Round)
                        }
                    }
                    drawLine(Color.White, androidx.compose.ui.geometry.Offset(cursorX, 0f), androidx.compose.ui.geometry.Offset(cursorX, size.height), 2f)
                }
                Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("00:00", color = Color(0xFF9DA4B5), fontSize = 9.sp)
                    Text(formatDubbingTime(total / 2), color = Color(0xFF9DA4B5), fontSize = 9.sp)
                    Text(formatDubbingTime(total), color = Color(0xFF9DA4B5), fontSize = 9.sp)
                }
            }
        }
        Text("Swipe left / right to scrub · blue segments contain your recorded voice", color = Color(0xFF7D8498), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SubtitleVoiceCards(
    cues: List<SubtitleCue>,
    activeIndex: Int,
    recordedFiles: Map<Int, File>,
    playingIndex: Int,
    recordingIndex: Int,
    recordingElapsedMs: Long,
    listState: LazyListState,
    modifier: Modifier,
    onTextChange: (Int, String) -> Unit,
    onSeek: (Long) -> Unit,
    onPlayStop: (Int) -> Unit,
    onRecord: (Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    LazyColumn(state = listState, modifier = modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
        itemsIndexed(cues, key = { index, cue -> "${cue.startMs}-$index" }) { index, cue ->
            SubtitleVoiceCard(
                cue = cue,
                index = index,
                active = index == activeIndex,
                recordedFile = recordedFiles[index]?.takeIf { it.isFile },
                playing = index == playingIndex,
                recording = index == recordingIndex,
                recordingElapsedMs = recordingElapsedMs,
                onTextChange = onTextChange,
                onSeek = onSeek,
                onPlayStop = onPlayStop,
                onRecord = onRecord,
                onRemove = onRemove
            )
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
            val duration = remember(file.absolutePath) { audioDurationMs(file) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 5.dp)) {
                AudioWaveform(Modifier.weight(1f).height(24.dp), playing)
                Text(formatDubbingTime(duration), color = Cyan, fontSize = 10.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onRecord(index) }, modifier = Modifier.weight(1f).height(42.dp), colors = ButtonDefaults.buttonColors(containerColor = if (recording) Color(0xFFB84C65) else Violet), shape = RoundedCornerShape(11.dp)) {
                Icon(if (recording) Icons.Default.Stop else Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (recording) "Stop ${formatDubbingTime(recordingElapsedMs)}" else if (recordedFile != null) "Record again" else "Record voice", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (recordedFile != null) {
                TextButton(onClick = { onRemove(index) }, modifier = Modifier.widthIn(min = 68.dp)) { Text("Remove", color = Color(0xFFCF9DA6), fontSize = 10.sp) }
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

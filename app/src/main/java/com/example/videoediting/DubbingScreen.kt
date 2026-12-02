package com.example.videoediting

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.sin

private val DubbingPanel = Color(0xFF1B1F2C)
private val DubbingCard = Color(0xFF262B3B)
private val TimelineTrack = Color(0xFF30364A)
private val Cyan = Color(0xFF62E8FF)
private val Violet = Color(0xFFB887FF)

@Composable
internal fun DubbingScreen(
    videoUri: android.net.Uri?,
    audioUri: android.net.Uri?,
    initialCues: List<SubtitleCue>,
    onCuesChange: (List<SubtitleCue>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("video_editing", Context.MODE_PRIVATE) }
    var geminiApiKey by remember { mutableStateOf(prefs.getString("gemini_api_key", BuildConfig.GEMINI_API_KEY) ?: "") }
    var apiKeyDraft by remember { mutableStateOf(geminiApiKey) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var cues by remember(initialCues) { mutableStateOf(initialCues) }
    var positionMs by remember { mutableStateOf(0L) }
    var generatedIndex by remember { mutableIntStateOf(-1) }
    var generatingIndex by remember { mutableIntStateOf(-1) }
    var generationMessage by remember { mutableStateOf<String?>(null) }
    val generatedFiles = remember { mutableStateMapOf<Int, File>() }
    var playingIndex by remember { mutableIntStateOf(-1) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { activePlayer?.release() } }
    val cardListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeIndex = cues.indexOfFirst { positionMs >= it.startMs && positionMs < it.endMs }.let { if (it < 0) 0 else it }

    fun invalidateGeneratedAudio(index: Int) {
        generatedFiles.remove(index)
        if (playingIndex == index) {
            activePlayer?.stop()
            activePlayer?.release()
            activePlayer = null
            playingIndex = -1
        }
        if (generatedIndex == index) generatedIndex = -1
    }

    LaunchedEffect(activeIndex, cues.size) {
        if (cues.isNotEmpty() && activeIndex in cues.indices) cardListState.animateScrollToItem(activeIndex)
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF11141D))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("AI VIDEO DUBBING", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Subtitle & Voice Editor", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { apiKeyDraft = geminiApiKey; showApiKeyDialog = true }) {
                Icon(Icons.Default.Settings, "Gemini API key", tint = if (geminiApiKey.isBlank()) Color(0xFFFFB86B) else Color.White)
            }
            TextButton(onClick = { }) { Text("Export", color = Color.White) }
        }

        Column(Modifier.padding(horizontal = 12.dp).weight(1.18f)) {
            Box(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black)) {
                if (videoUri != null) {
                    VideoPreview(videoUri, audioUri, false, 1f, false, 1f, true, 1f, 0, Modifier.fillMaxSize(), fillVideo = true, onPosition = { positionMs = it })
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

            SyncedMiniTimeline(cues, positionMs, onSeek = { positionMs = it })

            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, null, tint = Cyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SCRIPT & VOICEOVER EDITOR", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${cues.size} clips", color = Color(0xFF9299AE), fontSize = 10.sp)
            }
            generationMessage?.let { Text(it, color = Color(0xFFA7ACBC), fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp)) }
        }

        if (cues.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.GraphicEq, null, tint = Violet, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Generate or import subtitles first", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Your timed subtitle and voice cards will appear here.", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            }
        } else {
            SubtitleVoiceCards(
                cues = cues,
                activeIndex = activeIndex,
                generatedIndex = generatedIndex,
                generatedFiles = generatedFiles,
                playingIndex = playingIndex,
                listState = cardListState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                onTextChange = { index, text ->
                    invalidateGeneratedAudio(index)
                    cues = cues.toMutableList().also { it[index] = it[index].copy(text = text) }
                    onCuesChange(cues)
                },
                onVoiceSettingsChanged = { index -> invalidateGeneratedAudio(index) },
                onSeek = { positionMs = it },
                onPlayStop = { index ->
                    if (playingIndex == index) {
                        activePlayer?.stop(); activePlayer?.release(); activePlayer = null; playingIndex = -1
                    } else {
                        runCatching {
                            activePlayer?.stop(); activePlayer?.release()
                            val file = generatedFiles[index] ?: error("Generate this subtitle voice first")
                            activePlayer = MediaPlayer().apply {
                                setDataSource(file.absolutePath)
                                setOnCompletionListener { playingIndex = -1; release(); activePlayer = null }
                                prepare(); start()
                            }
                            playingIndex = index
                        }.onFailure { generationMessage = it.message ?: "Could not play generated voice" }
                    }
                },
                onGenerate = { index, profile ->
                    generatingIndex = index
                    generationMessage = "Creating ${profile.label} voice with Gemini…"
                    scope.launch {
                        val result = GeminiTtsClient.generate(context, cues[index].text, profile, geminiApiKey)
                        generatingIndex = -1
                        result.onSuccess { file ->
                            generatedFiles[index] = file
                            generatedIndex = index
                            generationMessage = "Gemini voice ready · ${profile.label}"
                        }.onFailure {
                            generationMessage = it.message ?: "Gemini voice generation failed"
                        }
                        cardListState.animateScrollToItem(index)
                    }
                }
            )
        }
    }
    if (showApiKeyDialog) {
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text("Gemini API Key") },
            text = {
                Column {
                    Text("Paste your Google Gemini API key to enable Generate Voice.", fontSize = 12.sp, color = Color(0xFFA7ACBC))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("API key") },
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showApiKeyDialog = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    geminiApiKey = apiKeyDraft.trim()
                    prefs.edit().putString("gemini_api_key", geminiApiKey).apply()
                    generationMessage = if (geminiApiKey.isBlank()) "Gemini API key cleared" else "Gemini API key saved"
                    showApiKeyDialog = false
                }) { Text("Save") }
            }
        )
    }
}

@Composable
private fun SyncedMiniTimeline(cues: List<SubtitleCue>, positionMs: Long, onSeek: (Long) -> Unit) {
    val scroll = rememberScrollState()
    val total = (cues.maxOfOrNull { it.endMs } ?: 30_000L).coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(DubbingPanel).padding(8.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(45.dp).height(72.dp), contentAlignment = Alignment.CenterStart) { Text("WAVE", color = Color(0xFF7DDAFF), fontSize = 9.sp, fontWeight = FontWeight.Bold) }
            Box(Modifier.width(760.dp).height(72.dp)) {
                val cursorX = 760f * positionMs.toFloat() / total
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(TimelineTrack, androidx.compose.ui.geometry.Offset(0f, 22f), androidx.compose.ui.geometry.Size(size.width, 26f), CornerRadius(6f, 6f))
                    cues.forEachIndexed { index, cue ->
                        val left = size.width * cue.startMs / total
                        val right = (size.width * cue.endMs / total).coerceAtLeast(left + 18f)
                        val active = positionMs >= cue.startMs && positionMs < cue.endMs
                        drawRoundRect(if (active) Cyan.copy(alpha = .88f) else Color(0xFF4D78A5), androidx.compose.ui.geometry.Offset(left, 23f), androidx.compose.ui.geometry.Size(right - left, 24f), CornerRadius(5f, 5f))
                        val center = (left + right) / 2f
                        for (bar in 0 until 10) {
                            val height = 5f + abs(sin((index + 1) * (bar + 2).toDouble())).toFloat() * 17f
                            drawLine(Color(0xFF74E8FF), androidx.compose.ui.geometry.Offset(center - 25f + bar * 6f, 35f - height), androidx.compose.ui.geometry.Offset(center - 25f + bar * 6f, 35f + height), 2.5f, StrokeCap.Round)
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
        Text("Swipe left / right to scrub · one synced AI audio waveform", color = Color(0xFF7D8498), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SubtitleVoiceCards(
    cues: List<SubtitleCue>,
    activeIndex: Int,
    generatedIndex: Int,
    generatedFiles: Map<Int, File>,
    playingIndex: Int,
    listState: LazyListState,
    modifier: Modifier,
    onTextChange: (Int, String) -> Unit,
    onVoiceSettingsChanged: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onPlayStop: (Int) -> Unit,
    onGenerate: (Int, GeminiVoiceProfile) -> Unit
) {
    LazyColumn(state = listState, modifier = modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
        itemsIndexed(cues, key = { index, cue -> "${cue.startMs}-$index" }) { index, cue ->
            SubtitleVoiceCard(cue, index, index == activeIndex, generatedFiles[index], index == playingIndex, onTextChange, onVoiceSettingsChanged, onSeek, onPlayStop, onGenerate)
        }
    }
}

@Composable
private fun SubtitleVoiceCard(
    cue: SubtitleCue,
    index: Int,
    active: Boolean,
    generatedFile: File?,
    playing: Boolean,
    onTextChange: (Int, String) -> Unit,
    onVoiceSettingsChanged: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onPlayStop: (Int) -> Unit,
    onGenerate: (Int, GeminiVoiceProfile) -> Unit
) {
    var voiceMenu by remember { mutableStateOf(false) }
    var emotionMenu by remember { mutableStateOf(false) }
    var voice by remember { mutableStateOf(GeminiVoiceProfile.FEMALE_MIDDLE) }
    var emotion by remember { mutableStateOf(GeminiEmotion.NEUTRAL) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(DubbingCard).border(if (active) 2.dp else 1.dp, if (active) Cyan else Color(0xFF3B4255), RoundedCornerShape(17.dp)).clickable { onSeek(cue.startMs) }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${formatDubbingTime(cue.startMs)} – ${formatDubbingTime(cue.endMs)}", color = if (active) Cyan else Color(0xFFA8AFC0), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (generatedFile != null) {
                IconButton(onClick = { onPlayStop(index) }, modifier = Modifier.size(34.dp)) {
                    Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, "Play or stop voice", tint = Cyan, modifier = Modifier.size(18.dp))
                }
            } else Icon(Icons.Default.GraphicEq, null, tint = Color(0xFFB3B9CB), modifier = Modifier.size(19.dp))
        }
        OutlinedTextField(value = cue.text, onValueChange = { onTextChange(index, it) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), maxLines = 3, label = { Text("Subtitle text") })
        generatedFile?.let { file ->
            val duration = remember(file.absolutePath) { audioDurationMs(file) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 5.dp)) {
                AudioWaveform(Modifier.weight(1f).height(24.dp), playing)
                Text(formatDubbingTime(duration), color = Cyan, fontSize = 10.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Button(onClick = { voiceMenu = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171A24)), shape = RoundedCornerShape(10.dp)) {
                    Text(voice.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 10.sp, color = Color.White)
                }
                DropdownMenu(expanded = voiceMenu, onDismissRequest = { voiceMenu = false }) {
                    GeminiVoiceProfile.options.forEach { option ->
                        DropdownMenuItem(text = { Text(option.label, fontSize = 12.sp) }, onClick = { voice = option; voiceMenu = false; onVoiceSettingsChanged(index) })
                    }
                }
            }
            Box(Modifier.weight(.72f)) {
                Button(onClick = { emotionMenu = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171A24)), shape = RoundedCornerShape(10.dp)) {
                    Text(emotion.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 10.sp, color = Color.White)
                }
                DropdownMenu(expanded = emotionMenu, onDismissRequest = { emotionMenu = false }) {
                    GeminiEmotion.options.forEach { option ->
                        DropdownMenuItem(text = { Text(option.label, fontSize = 12.sp) }, onClick = { emotion = option; emotionMenu = false; onVoiceSettingsChanged(index) })
                    }
                }
            }
            Button(onClick = { onGenerate(index, voice.copy(emotion = emotion)) }, modifier = Modifier.widthIn(min = 118.dp).height(42.dp), colors = ButtonDefaults.buttonColors(containerColor = if (generatedFile != null) Color(0xFF287C87) else Violet), shape = RoundedCornerShape(11.dp)) {
                Icon(if (generatedFile != null) Icons.Default.GraphicEq else Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (generatedFile != null) "Regenerate Voice" else "Generate Voice", fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
    return try { retriever.setDataSource(file.absolutePath); retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L }
    catch (_: Exception) { 0L } finally { runCatching { retriever.release() } }
}

private fun timelineProgress(positionMs: Long, cues: List<SubtitleCue>): Float {
    val total = cues.maxOfOrNull { it.endMs } ?: return 0f
    return (positionMs.toFloat() / total.coerceAtLeast(1L)).coerceIn(0f, 1f)
}

private fun formatDubbingTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    return "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}


data class GeminiEmotion(val label: String, val style: String) {
    companion object {
        val NEUTRAL = GeminiEmotion("ပုံမှန်အသံ", "natural, clear narration")
        val CONVERSATIONAL = GeminiEmotion("ပုံမှန်စကားပြောအသံ", "natural conversational speaking voice, relaxed and clear")
        val IRRITATED = GeminiEmotion("စိတ်ဆိုးသံ", "irritated and annoyed delivery")
        val ANGRY = GeminiEmotion("ဒေါသထွက်သံ", "angry, forceful delivery")
        val LAUGHING = GeminiEmotion("ရယ်မောသံ", "laughing warmly and playfully")
        val CRYING = GeminiEmotion("ငိုသံ", "crying softly with a trembling voice")
        val ARROGANT = GeminiEmotion("မောက်မာသံ", "arrogant, haughty delivery")
        val PROUD = GeminiEmotion("ဂုဏ်ယူသံ", "proud, confident delivery")
        val options = listOf(CONVERSATIONAL, NEUTRAL, IRRITATED, ANGRY, LAUGHING, CRYING, ARROGANT, PROUD)
    }
}

data class GeminiVoiceProfile(
    val label: String,
    val voiceName: String,
    val gender: String,
    val age: String,
    val emotion: GeminiEmotion = GeminiEmotion.NEUTRAL
) {
    val style: String
        get() = "$gender $age voice, ${emotion.style}, speak Burmese clearly"

    companion object {
        val FEMALE_CHILD = GeminiVoiceProfile("မိန်းကလေးအသံ · ကလေး", "Leda", "female", "child")
        val MALE_CHILD = GeminiVoiceProfile("ယောက်ျားလေးအသံ · ကလေး", "Puck", "male", "child")
        val FEMALE_MIDDLE = GeminiVoiceProfile("အမျိုးသမီးအသံ · လူလတ်ပိုင်း", "Kore", "female", "middle-aged")
        val MALE_MIDDLE = GeminiVoiceProfile("အမျိုးသားအသံ · လူလတ်ပိုင်း", "Charon", "male", "middle-aged")
        val FEMALE_ELDERLY = GeminiVoiceProfile("အမျိုးသမီးအသံ · လူကြီး", "Gacrux", "female", "elderly")
        val MALE_ELDERLY = GeminiVoiceProfile("အမျိုးသားအသံ · လူကြီး", "Algenib", "male", "elderly")
        val options = listOf(FEMALE_CHILD, MALE_CHILD, FEMALE_MIDDLE, MALE_MIDDLE, FEMALE_ELDERLY, MALE_ELDERLY)
    }
}

private object GeminiTtsClient {
    suspend fun generate(context: Context, text: String, profile: GeminiVoiceProfile, configuredApiKey: String): Result<File> = withContext(Dispatchers.IO) {
        val apiKey = configuredApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("Add GEMINI_API_KEY to Gradle properties first"))
        runCatching {
            val request = JSONObject().apply {
                put("contents", org.json.JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", org.json.JSONArray().put(JSONObject().apply {
                        put("text", text)
                        put("speech_metadata", JSONObject().put("style", profile.style))
                    }))
                }))
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", org.json.JSONArray().put("AUDIO"))
                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().put("voiceName", profile.voiceName))
                        })
                    })
                })
            }
            val connection = (URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-tts:generateContent?key=$apiKey").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
            val responseCode = connection.responseCode
            val responseText = (if (responseCode in 200..299) connection.inputStream else connection.errorStream).bufferedReader().use { it.readText() }
            if (responseCode !in 200..299) error("Gemini API $responseCode: $responseText")
            val parts = JSONObject(responseText).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
            var audioData: String? = null
            for (index in 0 until parts.length()) {
                val inline = parts.getJSONObject(index).optJSONObject("inlineData")
                if (inline != null) { audioData = inline.optString("data"); break }
            }
            val bytes = Base64.decode(audioData ?: error("Gemini returned no audio"), Base64.DEFAULT)
            File(context.cacheDir, "gemini_voice_${System.currentTimeMillis()}.wav").apply { writeBytes(bytes) }
        }
    }
}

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import kotlinx.coroutines.launch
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
    var cues by remember(initialCues) { mutableStateOf(initialCues) }
    var positionMs by remember { mutableStateOf(0L) }
    var generatedIndex by remember { mutableIntStateOf(-1) }
    val cardListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeIndex = cues.indexOfFirst { positionMs >= it.startMs && positionMs < it.endMs }.let { if (it < 0) 0 else it }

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
            TextButton(onClick = { }) { Text("Export", color = Color.White) }
        }

        Column(Modifier.padding(horizontal = 12.dp).weight(.95f)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(Color.Black)) {
                if (videoUri != null) {
                    VideoPreview(videoUri, audioUri, false, 1f, false, 1f, true, 1f, 0, Modifier.fillMaxSize()) { positionMs = it }
                    val cue = cues.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }
                    if (cue != null) {
                        Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 18.dp, vertical = 30.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF3569B8)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(cue.text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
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

            Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, null, tint = Cyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(7.dp))
                Text("SCRIPT & VOICEOVER EDITOR", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${cues.size} clips", color = Color(0xFF9299AE), fontSize = 11.sp)
            }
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
                listState = cardListState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                onTextChange = { index, text ->
                    cues = cues.toMutableList().also { it[index] = it[index].copy(text = text) }
                    onCuesChange(cues)
                },
                onSeek = { positionMs = it },
                onGenerate = { index ->
                    generatedIndex = index
                    scope.launch { cardListState.animateScrollToItem(index) }
                }
            )
        }
    }
}

@Composable
private fun SyncedMiniTimeline(cues: List<SubtitleCue>, positionMs: Long, onSeek: (Long) -> Unit) {
    val scroll = rememberScrollState()
    val total = (cues.maxOfOrNull { it.endMs } ?: 30_000L).coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(DubbingPanel).padding(8.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(45.dp).height(94.dp)) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                    Text("TXT", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("VOICE", color = Violet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("WAVE", color = Color(0xFF7DDAFF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(Modifier.width(760.dp).height(94.dp)) {
                val cursorX = 760f * positionMs.toFloat() / total
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(TimelineTrack, size = androidx.compose.ui.geometry.Size(size.width, 28f), topLeft = androidx.compose.ui.geometry.Offset(0f, 4f))
                    drawRect(TimelineTrack, size = androidx.compose.ui.geometry.Size(size.width, 28f), topLeft = androidx.compose.ui.geometry.Offset(0f, 34f))
                    cues.forEachIndexed { index, cue ->
                        val left = size.width * cue.startMs / total
                        val right = (size.width * cue.endMs / total).coerceAtLeast(left + 18f)
                        val active = positionMs >= cue.startMs && positionMs < cue.endMs
                        drawRoundRect(if (active) Cyan.copy(alpha = .88f) else Color(0xFF4D78A5), androidx.compose.ui.geometry.Offset(left, 6f), androidx.compose.ui.geometry.Size(right - left, 24f), CornerRadius(5f, 5f))
                        drawRoundRect(if (active) Violet.copy(alpha = .95f) else Color(0xFF6A4E9D), androidx.compose.ui.geometry.Offset(left, 36f), androidx.compose.ui.geometry.Size(right - left, 24f), CornerRadius(5f, 5f))
                        val center = (left + right) / 2f
                        for (bar in 0 until 10) {
                            val height = 5f + abs(sin((index + 1) * (bar + 2).toDouble())).toFloat() * 17f
                            drawLine(Color(0xFF74E8FF), androidx.compose.ui.geometry.Offset(center - 25f + bar * 6f, 84f - height), androidx.compose.ui.geometry.Offset(center - 25f + bar * 6f, 84f + height), 2.5f, StrokeCap.Round)
                        }
                    }
                    drawLine(Color.White, androidx.compose.ui.geometry.Offset(cursorX, 0f), androidx.compose.ui.geometry.Offset(cursorX, size.height), 2f)
                }
                Row(Modifier.fillMaxWidth().height(20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("00:00", color = Color(0xFF9DA4B5), fontSize = 9.sp)
                    Text(formatDubbingTime(total / 2), color = Color(0xFF9DA4B5), fontSize = 9.sp)
                    Text(formatDubbingTime(total), color = Color(0xFF9DA4B5), fontSize = 9.sp)
                }
            }
        }
        Text("Swipe left / right to scrub · subtitle blocks and voice waveforms are synced", color = Color(0xFF7D8498), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SubtitleVoiceCards(
    cues: List<SubtitleCue>,
    activeIndex: Int,
    generatedIndex: Int,
    listState: LazyListState,
    modifier: Modifier,
    onTextChange: (Int, String) -> Unit,
    onSeek: (Long) -> Unit,
    onGenerate: (Int) -> Unit
) {
    LazyColumn(state = listState, modifier = modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
        itemsIndexed(cues, key = { index, cue -> "${cue.startMs}-$index" }) { index, cue ->
            SubtitleVoiceCard(cue, index, index == activeIndex, index == generatedIndex, onTextChange, onSeek, onGenerate)
        }
    }
}

@Composable
private fun SubtitleVoiceCard(
    cue: SubtitleCue,
    index: Int,
    active: Boolean,
    generated: Boolean,
    onTextChange: (Int, String) -> Unit,
    onSeek: (Long) -> Unit,
    onGenerate: (Int) -> Unit
) {
    var voiceMenu by remember { mutableStateOf(false) }
    var voice by remember { mutableStateOf("Female · Clara (UK)") }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(DubbingCard).border(if (active) 2.dp else 1.dp, if (active) Cyan else Color(0xFF3B4255), RoundedCornerShape(17.dp)).clickable { onSeek(cue.startMs) }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${formatDubbingTime(cue.startMs)} – ${formatDubbingTime(cue.endMs)}", color = if (active) Cyan else Color(0xFFA8AFC0), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(if (generated) Icons.Default.Stop else Icons.Default.GraphicEq, null, tint = if (generated) Cyan else Color(0xFFB3B9CB), modifier = Modifier.size(19.dp))
        }
        OutlinedTextField(value = cue.text, onValueChange = { onTextChange(index, it) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), maxLines = 3, label = { Text("Subtitle text") })
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Button(onClick = { voiceMenu = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171A24)), shape = RoundedCornerShape(10.dp)) {
                    Text(voice, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, color = Color.White)
                }
                DropdownMenu(expanded = voiceMenu, onDismissRequest = { voiceMenu = false }) {
                    listOf("Female · Clara (UK)", "Male · Ethan (US)", "Female · May (Myanmar)").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { voice = option; voiceMenu = false })
                    }
                }
            }
            Button(onClick = { onGenerate(index) }, modifier = Modifier.widthIn(min = 135.dp).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = if (generated) Color(0xFF287C87) else Violet), shape = RoundedCornerShape(11.dp)) {
                Icon(if (generated) Icons.Default.Stop else Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (generated) "Voice ready" else "Generate Voice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun timelineProgress(positionMs: Long, cues: List<SubtitleCue>): Float {
    val total = cues.maxOfOrNull { it.endMs } ?: return 0f
    return (positionMs.toFloat() / total.coerceAtLeast(1L)).coerceIn(0f, 1f)
}

private fun formatDubbingTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    return "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

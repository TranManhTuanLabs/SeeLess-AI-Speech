package com.seeless.ai.speech.ui.lite

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seeless.ai.speech.reader.ReaderStyle
import com.seeless.ai.speech.reader.ReaderViewModel
import kotlin.math.abs

// Lite reader panel: floating panel over other apps (topbar + content +
// bottom bar). Centre gestures: tap = pause/resume; while playing, swipe
// up/down = font size, left/right = prev/next sentence; while paused the
// full text shows and swipes scroll it. Dragging moves only via the topbar.
@Composable
fun LiteReaderPanel(
    viewModel: ReaderViewModel,
    onClose: () -> Unit,
    onTopBarDrag: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val swipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    var dragTotal by remember { mutableStateOf(Offset.Zero) }
    var sliderWpm by remember { mutableStateOf(uiState.wpm.toFloat()) }
    LaunchedEffect(uiState.wpm) { sliderWpm = uiState.wpm.toFloat() }

    // Reading gestures only while playing; paused, vertical drags scroll text.
    val dragModifier = if (uiState.isPlaying) {
        Modifier.pointerInput(uiState.isPlaying) {
            detectDragGestures(
                onDrag = { _, dragAmount -> dragTotal += dragAmount },
                onDragEnd = {
                    val dx = dragTotal.x
                    val dy = dragTotal.y
                    dragTotal = Offset.Zero
                    if (abs(dx) > abs(dy) && abs(dx) > swipeThresholdPx) {
                        if (dx < 0) viewModel.seekToNextSentence()
                        else viewModel.seekToPreviousSentence()
                    } else if (abs(dy) > swipeThresholdPx) {
                        // Read live settings, not the captured uiState (stale).
                        val size = viewModel.settings.value.fontSizeSp
                        if (dy < 0) viewModel.setFontSizeSp(size + 2f)
                        else viewModel.setFontSizeSp(size - 2f)
                    }
                },
                onDragCancel = { dragTotal = Offset.Zero },
            )
        }
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 16.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            // Drag handle (the only way to move the panel).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )
            }
            // Topbar: title + position + X (top-right stops reading + exits).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onTopBarDrag(dragAmount)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Fast Read",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = uiState.positionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            // Content: tap anywhere = pause/resume.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { viewModel.togglePlayPause() })
                    }
                    .then(dragModifier),
                contentAlignment = Alignment.Center,
            ) {
                if (uiState.totalWords == 0) {
                    Text(
                        text = "No text to read",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (uiState.style == ReaderStyle.Focus) {
                    if (uiState.isPlaying) {
                        OrpChunkText(
                            slideText = uiState.slideText,
                            pivotWordIndex = uiState.pivotWordIndex,
                            pivotCharIndex = uiState.pivotCharIndex,
                            fontSizeSp = uiState.fontSizeSp,
                        )
                    } else {
                        FullTextView(
                            words = uiState.words,
                            currentWordIndex = uiState.currentWordIndex,
                            fontSizeSp = uiState.fontSizeSp,
                        )
                    }
                } else {
                    LinesView(uiState = uiState)
                }
            }

            // Bottom bar: transport + style + sound, then speed.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.seekToPreviousSentence() }) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous sentence")
                    }
                    IconButton(onClick = { viewModel.togglePlayPause() }) {
                        Icon(
                            if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                        )
                    }
                    IconButton(onClick = { viewModel.seekToNextSentence() }) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next sentence")
                    }
                    FilterChip(
                        selected = uiState.style == ReaderStyle.Focus,
                        onClick = {
                            viewModel.setStyle(
                                if (uiState.style == ReaderStyle.Focus) ReaderStyle.Basic
                                else ReaderStyle.Focus,
                            )
                        },
                        label = {
                            Text(if (uiState.style == ReaderStyle.Focus) "RSVP" else "Basic")
                        },
                    )
                    IconButton(onClick = { viewModel.setSpeechEnabled(!uiState.speechEnabled) }) {
                        Icon(
                            if (uiState.speechEnabled) Icons.Filled.VolumeUp
                            else Icons.Filled.VolumeOff,
                            contentDescription = "Sound",
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Speed",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Slider(
                        value = sliderWpm,
                        onValueChange = { sliderWpm = it },
                        valueRange = 50f..2000f,
                        onValueChangeFinished = { viewModel.setWpm(sliderWpm.toInt()) },
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${uiState.wpm}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

// Style 1 (RSVP Focus): the chunk with the ORP pivot char centred and orange.
@Composable
private fun OrpChunkText(
    slideText: String,
    pivotWordIndex: Int,
    pivotCharIndex: Int,
    fontSizeSp: Float,
) {
    if (slideText.isBlank() || pivotCharIndex < 0) {
        Text(
            text = slideText,
            style = MaterialTheme.typography.bodyLarge,
            fontSize = fontSizeSp.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        return
    }
    val words = slideText.split(" ")
    var offset = 0
    for (i in 0 until pivotWordIndex.coerceIn(0, words.size - 1)) {
        offset += words[i].length + 1
    }
    offset += pivotCharIndex.coerceIn(0, (words.getOrNull(pivotWordIndex)?.length ?: 1) - 1)
    val before = slideText.take(offset)
    val pivot = slideText.getOrNull(offset)?.toString() ?: ""
    val after = slideText.drop(offset + 1)
    val orange = Color(0xFFF6861F)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = before,
            fontSize = fontSizeSp.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = pivot,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            color = orange,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = after,
            fontSize = fontSizeSp.sp,
            textAlign = TextAlign.Start,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
    }
}

// Style 1 paused: the full text, current word highlighted, scrollable.
@Composable
private fun FullTextView(words: List<String>, currentWordIndex: Int, fontSizeSp: Float) {
    val annotated = remember(words, currentWordIndex) {
        buildAnnotatedString {
            words.forEachIndexed { i, word ->
                if (i == currentWordIndex) {
                    withStyle(
                        SpanStyle(
                            background = Color(0xFFF6861F).copy(alpha = 0.35f),
                            fontWeight = FontWeight.Bold,
                        ),
                    ) { append(word) }
                } else {
                    append(word)
                }
                if (i < words.lastIndex) append(" ")
            }
        }
    }
    Text(
        text = annotated,
        fontSize = (fontSizeSp - 6f).coerceAtLeast(14f).sp,
        lineHeight = fontSizeSp.sp,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// Style 2 (Basic Reading): full page of lines, current line highlighted.
@Composable
private fun LinesView(uiState: com.seeless.ai.speech.reader.ReaderUiState) {
    val listState = rememberLazyListState()
    // While playing, keep the current line visible; while paused, free scroll.
    LaunchedEffect(uiState.currentLineIndex, uiState.isPlaying) {
        if (uiState.isPlaying && uiState.style == ReaderStyle.Basic) {
            listState.animateScrollToItem(uiState.currentLineIndex)
        }
    }
    LazyColumn(
        state = listState,
        userScrollEnabled = !uiState.isPlaying,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        itemsIndexed(uiState.lines) { index, line ->
            val current = index == uiState.currentLineIndex
            Text(
                text = line,
                fontSize = (uiState.fontSizeSp - 6f).coerceAtLeast(14f).sp,
                lineHeight = uiState.fontSizeSp.sp,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                color = if (current) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (current) Color(0xFFF6861F).copy(alpha = 0.15f)
                        else Color.Transparent,
                        RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

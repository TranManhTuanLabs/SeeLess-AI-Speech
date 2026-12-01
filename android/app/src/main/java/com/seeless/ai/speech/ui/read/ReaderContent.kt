package com.seeless.ai.speech.ui.read

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seeless.ai.speech.reader.ReaderStyle
import com.seeless.ai.speech.reader.ReaderUiState
import com.seeless.ai.speech.reader.ReaderViewModel
import com.seeless.ai.speech.reader.RsvpEngine
import kotlin.math.abs

// Continuous font swipe: sp gained per px of vertical drag (25px ≈ 1sp —
// a 200px swipe ≈ 8sp, the old discrete step, but live like pinch).
private const val FONT_DRAG_SP_PER_PX = 0.04f

// Shared reader content + controls, used by the Lite overlay panel and the
// full Read tab. Centre gestures: tap = select a line (play starts from its
// first word); while playing, swipe up/down = font size, left/right =
// prev/next sentence, pinch = font size (playing or paused); while paused
// the full text shows and drags scroll it.
@Composable
fun ReaderContent(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    modifier: Modifier = Modifier,
    /** Centre tap in either style (e.g. dismiss the speed slider). */
    onCentreTap: (() -> Unit)? = null,
) {
    val swipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }

    // One gesture loop for the centre: a second finger would fight separate
    // tap/drag detectors, so tap, swipe and pinch share one pointer scope.
    // Basic rows consume the down (clickable), so the loop must not require
    // an unconsumed down — otherwise pinch/swipe never start in Basic.
    // Tap = select current line (Focus only; Basic taps are the row clicks);
    // swipe (Focus, playing) up/down = font size live, left/right =
    // prev/next sentence; pinch (both styles, playing or paused) = font
    // size by finger-span ratio. Paused drags still scroll the text
    // (never consumed here).
    val gestureModifier = Modifier.pointerInput(uiState.isPlaying, uiState.style) {
        awaitPointerEventScope {
            while (true) {
                awaitFirstDown(requireUnconsumed = false)
                var dragTotal = Offset.Zero
                var pinchLastSpan: Float? = null
                var isTap = true
                // Font size at gesture start; continuous swipe scales from it.
                val fontStartSize = viewModel.settings.value.fontSizeSp
                var swipeVertical: Boolean? = null
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break
                    if (pressed.size >= 2) {
                        // Pinch: font size follows the finger-span ratio.
                        val span = (pressed[0].position - pressed[1].position).getDistance()
                        val last = pinchLastSpan
                        if (last != null && last > 0f && span > 0f) {
                            val size = viewModel.settings.value.fontSizeSp
                            viewModel.setFontSizeSp(size * span / last)
                        }
                        pinchLastSpan = span
                        isTap = false
                        event.changes.forEach { it.consume() }
                    } else if (pinchLastSpan == null) {
                        // Single finger: accumulate the drag (tap vs swipe).
                        val change = pressed[0]
                        dragTotal += change.position - change.previousPosition
                        if (dragTotal.getDistance() > swipeThresholdPx) isTap = false
                        // Continuous font swipe (Focus, while playing): lock
                        // the axis once past threshold, then the font follows
                        // the drag distance live, same path as pinch.
                        if (swipeVertical == null &&
                            dragTotal.getDistance() > swipeThresholdPx
                        ) {
                            swipeVertical = abs(dragTotal.y) > abs(dragTotal.x)
                        }
                        if (swipeVertical == true && uiState.isPlaying &&
                            uiState.style == ReaderStyle.Focus
                        ) {
                            viewModel.setFontSizeSp(
                                fontStartSize - dragTotal.y * FONT_DRAG_SP_PER_PX,
                            )
                        }
                    } else {
                        // Was pinching, one finger left: stay in the gesture.
                        isTap = false
                    }
                }
                if (isTap) {
                    if (uiState.style == ReaderStyle.Focus) {
                        viewModel.selectCurrentLine()
                    }
                    onCentreTap?.invoke()
                } else if (pinchLastSpan == null && uiState.isPlaying &&
                    uiState.style == ReaderStyle.Focus
                ) {
                    // Single-finger swipe while playing (Focus): horizontal
                    // seeks a sentence; vertical font was applied live above.
                    if (swipeVertical == false && abs(dragTotal.x) > swipeThresholdPx) {
                        if (dragTotal.x < 0) viewModel.seekToNextSentence()
                        else viewModel.seekToPreviousSentence()
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier.then(gestureModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (uiState.totalWords == 0) {
            Text(
                text = "No text to read",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (uiState.style == ReaderStyle.Focus) {
            // Context around the current slide, shown paused and (toggle
            // on) playing; a public property from another module cannot be
            // smart-cast, so copy it to a local val first.
            val slideContext = uiState.slideContext
            if (uiState.isPlaying) {
                if (uiState.showContext && slideContext != null) {
                    FocusWithContext(
                        context = slideContext,
                        slideText = uiState.slideText,
                        pivotWordIndex = uiState.pivotWordIndex,
                        pivotCharIndex = uiState.pivotCharIndex,
                        fontSizeSp = uiState.fontSizeSp,
                    )
                } else {
                    OrpChunkText(
                        slideText = uiState.slideText,
                        pivotWordIndex = uiState.pivotWordIndex,
                        pivotCharIndex = uiState.pivotCharIndex,
                        fontSizeSp = uiState.fontSizeSp,
                    )
                }
            } else if (uiState.showContext && slideContext != null) {
                ContextTextView(
                    context = slideContext,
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
            LinesView(
                uiState = uiState,
                selectedLineIndex = uiState.selectedLineIndex,
                onLineClick = {
                    viewModel.selectLine(it)
                    onCentreTap?.invoke()
                },
            )
        }
    }
}

// Transport + style + sound + speed. Shared by Lite panel and Read tab:
// one component, one state — layout is the same on both surfaces.
// Tapping the speed chip swaps this row for a slider: the number follows
// the drag live; releasing commits the value and the controls return.
// Tapping the number again dismisses without changing the value.
@Composable
fun ReaderControls(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    modifier: Modifier = Modifier,
    showSpeedSlider: Boolean = false,
    onShowSpeedSliderChange: (Boolean) -> Unit = {},
) {
    var sliderWpm by remember { mutableStateOf(uiState.wpm.toFloat()) }
    LaunchedEffect(uiState.wpm) { sliderWpm = uiState.wpm.toFloat() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showSpeedSlider) {
                Text(
                    text = "${sliderWpm.toInt()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clickable { onShowSpeedSliderChange(false) }
                        .padding(end = 8.dp),
                )
                Slider(
                    value = sliderWpm,
                    onValueChange = { sliderWpm = it },
                    valueRange = 50f..2000f,
                    onValueChangeFinished = {
                        viewModel.setWpm(sliderWpm.toInt())
                        onShowSpeedSliderChange(false)
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                FilterChip(
                    selected = false,
                    onClick = { onShowSpeedSliderChange(true) },
                    label = { Text("${uiState.wpm} WPM") },
                )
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
                IconButton(onClick = { viewModel.togglePlayPause() }) {
                    Icon(
                        if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(onClick = { viewModel.setSpeechEnabled(!uiState.speechEnabled) }) {
                    Icon(
                        if (uiState.speechEnabled) Icons.Filled.VolumeUp
                        else Icons.Filled.VolumeOff,
                        contentDescription = "Sound",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

// Style 1 (RSVP Focus) playing with "Show surrounding text" on: the words
// around the current slide above and below the centred chunk (mac Focus 1).
@Composable
private fun FocusWithContext(
    context: RsvpEngine.RsvpContext,
    slideText: String,
    pivotWordIndex: Int,
    pivotCharIndex: Int,
    fontSizeSp: Float,
) {
    val before = context.words.take(context.currentStart).takeLast(20).joinToString(" ")
    val after = context.words.drop(context.currentStart + context.currentCount)
        .take(20).joinToString(" ")
    val aroundSize = (fontSizeSp - 8f).coerceAtLeast(12f).sp
    val aroundColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = before,
            fontSize = aroundSize,
            color = aroundColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        OrpChunkText(
            slideText = slideText,
            pivotWordIndex = pivotWordIndex,
            pivotCharIndex = pivotCharIndex,
            fontSizeSp = fontSizeSp,
        )
        Text(
            text = after,
            fontSize = aroundSize,
            color = aroundColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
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
            // Explicit theme color: the Read tab has no Surface ancestor,
            // so the default text color would stay black in dark mode.
            color = MaterialTheme.colorScheme.onSurface,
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
            color = MaterialTheme.colorScheme.onSurface,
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
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Start,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
    }
}

// Style 1 paused, "Hiện text xung quanh" on: only the words around the
// current slide (radius 150 words each side), slide words highlighted.
@Composable
private fun ContextTextView(context: RsvpEngine.RsvpContext, fontSizeSp: Float) {
    val annotated = remember(context) {
        buildAnnotatedString {
            context.words.forEachIndexed { i, word ->
                val inSlide = i in context.currentStart until
                    context.currentStart + context.currentCount
                if (inSlide) {
                    withStyle(
                        SpanStyle(
                            background = Color(0xFFF6861F).copy(alpha = 0.35f),
                            fontWeight = FontWeight.Bold,
                        ),
                    ) { append(word) }
                } else {
                    append(word)
                }
                if (i < context.words.lastIndex) append(" ")
            }
        }
    }
    Text(
        text = annotated,
        fontSize = (fontSizeSp - 6f).coerceAtLeast(14f).sp,
        lineHeight = fontSizeSp.sp,
        // Explicit theme color (see OrpChunkText): no Surface ancestor.
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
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
        // Explicit theme color (see OrpChunkText): no Surface ancestor.
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// Style 2 (Basic Reading): full page of lines, current line highlighted.
// Tap a line to select it (play starts from its first word); the selected
// line gets a stronger highlight + an orange bar at its left start.
@Composable
private fun LinesView(
    uiState: ReaderUiState,
    selectedLineIndex: Int?,
    onLineClick: (Int) -> Unit,
) {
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
            val selected = index == selectedLineIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLineClick(index) }
                    .background(
                        when {
                            selected -> Color(0xFFF6861F).copy(alpha = 0.30f)
                            current -> Color(0xFFF6861F).copy(alpha = 0.15f)
                            else -> Color.Transparent
                        },
                        RoundedCornerShape(6.dp),
                    )
                    // Orange bar at the selected line's left start (drawn
                    // over the background, full row height incl. wraps;
                    // inset so it clears the rounded corners).
                    .drawBehind {
                        if (selected) {
                            val inset = 3.dp.toPx()
                            drawRect(
                                color = Color(0xFFF6861F),
                                topLeft = Offset(0f, inset),
                                size = Size(4.dp.toPx(), size.height - inset * 2),
                            )
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = line,
                    fontSize = (uiState.fontSizeSp - 6f).coerceAtLeast(14f).sp,
                    lineHeight = uiState.fontSizeSp.sp,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    color = if (current) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

package com.seeless.ai.speech.ui.read

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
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
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

// Continuous font swipe: sp gained per px of vertical drag (25px ≈ 1sp —
// a 200px swipe ≈ 8sp, the old discrete step, but live like pinch).
private const val FONT_DRAG_SP_PER_PX = 0.04f

// Scrub (Focus): px of horizontal drag per word step (~10px/word —
// mac steps 1 word per trackpad event; the remainder carries over).
private const val SCRUB_WORD_PX = 10f

// Scrub stepping: how many pointer steps a horizontal drag earns at the
// step threshold, and the leftover that carries to the next event.
// Drag right = forward (+steps), drag left = back (−steps); reversed
// 2026-12-02 after live test (the page-turn direction felt backwards).
internal fun scrubSteps(remainderPx: Float, thresholdPx: Float): Pair<Int, Float> {
    val steps = (abs(remainderPx) / thresholdPx).toInt()
    val signedSteps = if (remainderPx < 0) -steps else steps
    return signedSteps to (remainderPx - signedSteps * thresholdPx)
}

// Around-text size from the focus size + Mac-style ratio (40% default):
// the old fixed focus−8sp is replaced by focus × ratio, floored at 12sp
// so small focus sizes stay readable (25% of 14sp would be 3.5sp).
internal fun aroundFontSizeSp(focusFontSizeSp: Float, contextSizeRatio: Float): Float =
    (focusFontSizeSp * contextSizeRatio).coerceAtLeast(12f)

// Scroll target that centres the chunk in the viewport: the current
// scroll plus the chunk's distance from the middle, clamped to range.
internal fun focusCenterScrollTarget(
    currentScroll: Int,
    chunkCenterOnScreen: Float,
    viewportHeight: Float,
    maxScroll: Int,
): Int = (currentScroll + chunkCenterOnScreen - viewportHeight / 2f)
    .roundToInt().coerceIn(0, maxScroll)

// Shared reader content + controls, used by the Lite overlay panel and the
// full Read tab. Centre gestures: tap = select a line (play starts from its
// first word); horizontal drag = scrub (the pointer steps with the finger,
// sound off, release resumes if it was playing); while playing (Focus),
// swipe up/down = font size; paused Focus 1: swipe up/down on the centred
// chunk = font size (a drag starting on the around-text scrolls it);
// pinch = font size (playing or paused); while paused the full text shows
// and drags scroll it.
@Composable
fun ReaderContent(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    modifier: Modifier = Modifier,
    /** Centre tap in either style (e.g. dismiss the speed slider). */
    onCentreTap: (() -> Unit)? = null,
    /** True while the selection menu is up: scrub must not resume the voice under it. */
    isSelectionMenuShowing: () -> Boolean = { false },
) {
    val swipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    // Scrub (Basic): one line per 50dp of horizontal drag (mac: 1 line/50pt).
    val scrubLinePx = with(LocalDensity.current) { 50.dp.toPx() }
    // Paused Focus 1: the centred chunk's Y range in this Box, reported by
    // FocusWithContext; a vertical drag starting on the chunk resizes the
    // font, a drag starting on the around-text scrolls it. State objects
    // (read .value in the loop): the range is written from layout
    // callbacks, so the loop must see the current value.
    val boxCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val focusChunkYRange = remember { mutableStateOf<ClosedFloatingPointRange<Float>?>(null) }

    // One gesture loop for the centre: a second finger would fight separate
    // tap/drag detectors, so tap, swipe and pinch share one pointer scope.
    // Basic rows consume the down (clickable), so the loop must not require
    // an unconsumed down — otherwise pinch/swipe never start in Basic.
    // Tap = select current line (Focus only; Basic taps are the row clicks);
    // horizontal drag = scrub (one swipe type): the pointer steps with the
    // finger, sound off; swipe up/down (Focus, playing) = font size live,
    // and paused Focus 1 on the centred chunk; pinch (both styles, playing
    // or paused) = font size by finger-span ratio. Paused drags still scroll
    // the text (never consumed here, except a paused Focus 1 chunk drag).
    // isPlaying is read via rememberUpdatedState, not a pointerInput key:
    // scrub pauses mid-gesture, and a key change would restart the loop
    // and kill the drag.
    val isPlayingNow by rememberUpdatedState(uiState.isPlaying)
    val onCentreTapNow by rememberUpdatedState(onCentreTap)
    val isSelectionMenuShowingNow by rememberUpdatedState(isSelectionMenuShowing)
    // Own selection: a drag that starts after the long-press timeout is
    // a selection drag, not a scrub — the loop reads this flag (set by
    // the text's own detector) and must not step the pointer under it.
    val selectionActive = remember { mutableStateOf(false) }
    val isSelectionActiveNow by rememberUpdatedState(selectionActive.value)
    val gestureModifier = Modifier.pointerInput(uiState.style) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Paused Focus 1: a drag starting on the centred chunk
                // resizes the font (the chunk is the font handle); a drag
                // starting on the around-text scrolls it instead.
                val chunkFontDrag = !isPlayingNow &&
                    uiState.style == ReaderStyle.Rsvp1 &&
                    focusChunkYRange.value?.contains(down.position.y) == true
                var dragTotal = Offset.Zero
                var pinchLastSpan: Float? = null
                var isTap = true
                // Font size at gesture start; continuous swipe scales from it.
                val fontStartSize = viewModel.settings.value.fontSizeSp
                var swipeVertical: Boolean? = null
                // Scrub state for this gesture (set once the axis locks).
                var scrubbing = false
                var scrubRemainderPx = 0f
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
                        val delta = change.position - change.previousPosition
                        dragTotal += delta
                        // Chunk font drag: take the drag here, before the
                        // axis locks — otherwise the around-text scrolls
                        // under the finger for the first 48dp.
                        if (chunkFontDrag) event.changes.forEach { it.consume() }
                        if (dragTotal.getDistance() > swipeThresholdPx) isTap = false
                        // Continuous font swipe (Focus): lock the axis once
                        // past threshold, then the font follows the drag
                        // distance live, same path as pinch. While playing
                        // it works anywhere; paused Focus 1 only for a drag
                        // that started on the chunk (around-text drags scroll).
                        if (swipeVertical == null &&
                            dragTotal.getDistance() > swipeThresholdPx
                        ) {
                            swipeVertical = abs(dragTotal.y) > abs(dragTotal.x)
                        }
                        if (swipeVertical == false && !isSelectionActiveNow) {
                            // Horizontal drag = scrub: silence the voice on
                            // the first step, then move the pointer with the
                            // finger (remainder carries over between events).
                            // Skipped while a selection drag runs: the drag
                            // belongs to the text's own detector then.
                            if (!scrubbing) {
                                scrubbing = true
                                viewModel.beginScrub()
                                onCentreTapNow?.invoke()
                                // The drag before the lock already moved:
                                // seed the remainder so the pointer catches
                                // up instead of starting from a dead zone.
                                scrubRemainderPx = dragTotal.x
                            } else {
                                scrubRemainderPx += delta.x
                            }
                            val threshold =
                                if (uiState.style.isBasic) scrubLinePx else SCRUB_WORD_PX
                            // Drag right = forward, drag left = back
                            // (reversed 2026-12-02 after live test: the
                            // page-turn direction felt backwards).
                            val (steps, leftover) = scrubSteps(scrubRemainderPx, threshold)
                            scrubRemainderPx = leftover
                            repeat(abs(steps)) {
                                if (steps > 0) {
                                    if (uiState.style.isBasic) viewModel.seekToNextLine()
                                    else viewModel.seekToNextWord()
                                } else {
                                    if (uiState.style.isBasic) viewModel.seekToPreviousLine()
                                    else viewModel.seekToPreviousWord()
                                }
                            }
                            event.changes.forEach { it.consume() }
                        } else if (swipeVertical == true && uiState.style.isFocus &&
                            (isPlayingNow || chunkFontDrag)
                        ) {
                            // Continuous font swipe (Focus): up = bigger.
                            // Playing: anywhere; paused Focus 1: only a
                            // drag that started on the chunk (a drag
                            // starting on the around-text scrolls it).
                            viewModel.setFontSizeSp(
                                fontStartSize - dragTotal.y * FONT_DRAG_SP_PER_PX,
                            )
                        }
                    } else {
                        // Was pinching, one finger left: stay in the gesture.
                        isTap = false
                    }
                }
                if (scrubbing) {
                    viewModel.endScrub()
                    // Scrub resumes if it was playing — not under an open
                    // menu: the menu's own pause already fired, or fires
                    // next (showMenu); either way the voice stays off.
                    if (isSelectionMenuShowingNow()) viewModel.pause()
                } else if (isTap) {
                    // Focus 2 paused shows tappable words (context/full
                    // text); the inner tap already selected the word, and
                    // selecting the line here would clobber it.
                    val wordTapView =
                        uiState.style == ReaderStyle.Rsvp2 && !isPlayingNow
                    if (uiState.style.isFocus && !wordTapView) {
                        viewModel.selectCurrentLine()
                    }
                    onCentreTapNow?.invoke()
                }
            }
        }
    }

    Box(
        modifier = modifier.then(gestureModifier)
            .onGloballyPositioned { boxCoordinates.value = it },
        contentAlignment = Alignment.Center,
    ) {
        if (uiState.totalWords == 0) {
            Text(
                text = "No text to read",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (uiState.style.isFocus) {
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
                        contextSizeRatio = uiState.contextSizeRatio,
                        // Both Focus styles show 3 lines of around-text
                        // while playing (Focus 1 was 2; live test 2026-12-02).
                        aroundMaxLines = 3,
                    )
                } else {
                    OrpChunkText(
                        slideText = uiState.slideText,
                        pivotWordIndex = uiState.pivotWordIndex,
                        pivotCharIndex = uiState.pivotCharIndex,
                        fontSizeSp = uiState.fontSizeSp,
                    )
                }
            } else if (uiState.style == ReaderStyle.Rsvp1) {
                // Focus 1 paused: like playing, around text shown fully.
                if (slideContext != null) {
                    // The whole document around the slide (not the 150-word
                    // context window): Manh wants the page shown fully,
                    // unlimited — the 20-word cap is what showed as 4–5 lines.
                    val fullContext = RsvpEngine.RsvpContext(
                        words = uiState.words,
                        currentStart = uiState.slideContextStartWordIndex +
                            slideContext.currentStart,
                        currentCount = slideContext.currentCount,
                    )
                    FocusWithContext(
                        context = fullContext,
                        slideText = uiState.slideText,
                        pivotWordIndex = uiState.pivotWordIndex,
                        pivotCharIndex = uiState.pivotCharIndex,
                        fontSizeSp = uiState.fontSizeSp,
                        contextSizeRatio = uiState.contextSizeRatio,
                        aroundMaxLines = null,
                        aroundWordLimit = null,
                        scrollable = true,
                        onChunkPositioned = { chunkCoords ->
                            // Chunk Y range in this Box's coordinates (for
                            // the paused font drag): root positions minus
                            // the Box's own root position.
                            val box = boxCoordinates.value
                            if (box != null) {
                                val top = chunkCoords.positionInRoot().y -
                                    box.positionInRoot().y
                                focusChunkYRange.value = top..(
                                    top + chunkCoords.size.height.toFloat()
                                )
                            }
                        },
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
                    contextStartWordIndex = uiState.slideContextStartWordIndex,
                    selectedWordIndex = uiState.selectedWordIndex,
                    onWordTap = { viewModel.selectWord(it) },
                    fontSizeSp = uiState.fontSizeSp,
                    onSelectionActiveChange = { selectionActive.value = it },
                )
            } else {
                FullTextView(
                    words = uiState.words,
                    currentWordIndex = uiState.currentWordIndex,
                    selectedWordIndex = uiState.selectedWordIndex,
                    onWordTap = { viewModel.selectWord(it) },
                    fontSizeSp = uiState.fontSizeSp,
                    onSelectionActiveChange = { selectionActive.value = it },
                )
            }
        } else {
            LinesView(
                uiState = uiState,
                selectedLineIndex = uiState.selectedLineIndex,
                selectedWordIndex = uiState.selectedWordIndex,
                onLineClick = {
                    viewModel.selectLine(it)
                    onCentreTap?.invoke()
                },
                onWordTap = { viewModel.selectWord(it) },
                onSelectionActiveChange = { selectionActive.value = it },
            )
        }
    }
}

// Transport + style + sound + speed. Shared by Lite panel and Read tab:
// one component, one state — layout is the same on both surfaces.
// Tapping the speed chip swaps this row for a slider: the number follows
// the drag live; releasing commits the value and the controls return.
// Tapping the number again dismisses without changing the value.
// While scrubbing, the row shows the process bar instead.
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

    // Tight vertical padding: the dictionary row sits close above
    // the controls (shared by Full + Lite).
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (uiState.isScrubbing) {
                // Scrubbing: the process bar replaces the controls
                // (display only — the reading area is the scrub input).
                Text(
                    text = uiState.positionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(end = 8.dp),
                )
                LinearProgressIndicator(
                    progress = uiState.progressFraction,
                    modifier = Modifier.weight(1f),
                )
            } else if (showSpeedSlider) {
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
                // Style chip cycles Focus 1 → Focus 2 → Basic 1 → Basic 2
                // (the settings panel lists all four).
                FilterChip(
                    selected = false,
                    onClick = { viewModel.setStyle(uiState.style.next()) },
                    label = { Text(uiState.style.displayName) },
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

// Build the display text + per-word char ranges for words joined with
// single spaces (the same join the reader uses everywhere).
private fun wordsText(
    words: List<String>,
    spanFor: (Int) -> SpanStyle?,
): Pair<AnnotatedString, List<IntRange>> {
    val ranges = mutableListOf<IntRange>()
    val annotated = buildAnnotatedString {
        var offset = 0
        words.forEachIndexed { i, word ->
            ranges.add(offset until offset + word.length)
            val span = spanFor(i)
            if (span != null) withStyle(span) { append(word) } else append(word)
            offset += word.length + 1
            if (i < words.lastIndex) append(" ")
        }
    }
    return annotated to ranges
}

// Tappable + long-press-selectable word text (Basic 2 lines, Focus 2 pause
// views): tap selects a word (Play starts there); long-press + drag
// selects a passage with the app's own tracking and shows the app's own
// menu (custom TextToolbar). No SelectionContainer: Compose's selection
// died 18/18 on device — copy found nothing while the menu stayed up —
// and round-B logging proved the Text never leaves composition in the
// failing window, so the death is not fixable from our side. The reader
// captures the text itself while the selection is alive. The tap detector
// never consumes the press: a hold past the long-press timeout is a
// selection, not a tap — and an immediate drag is a scrub, not a selection
// (the gesture loop checks the selection flag before scrubbing).
@Composable
private fun WordSelectableText(
    text: AnnotatedString,
    wordRanges: List<IntRange>,
    onWordTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fontSizeSp: Float,
    lineHeightSp: Float = fontSizeSp,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = MaterialTheme.colorScheme.onSurface,
    textAlign: TextAlign = TextAlign.Start,
    // Tells the reader's gesture loop a selection drag is running, so
    // it does not start a scrub under the finger.
    onSelectionActiveChange: (Boolean) -> Unit = {},
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var textCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Char range of the drag selection (inclusive); null = no selection.
    // The highlight is drawn from it, so it updates live with the drag.
    var selection by remember { mutableStateOf<IntRange?>(null) }
    // Callbacks must not restart the detector when they change identity.
    val onWordTapNow by rememberUpdatedState(onWordTap)
    val onSelectionActiveChangeNow by rememberUpdatedState(onSelectionActiveChange)
    // The app's own toolbar (provided above the reader on both surfaces):
    // the selection reports to it directly, no SelectionManager between.
    val toolbar = LocalTextToolbar.current as? ReaderTextToolbar
    // The menu hiding clears the highlight (dismiss, action, outside tap).
    LaunchedEffect(toolbar?.menuState) {
        if (toolbar?.menuState == null) selection = null
    }
    // Select All (menu button): the toolbar raises a counter; highlight
    // the whole text in this view. Each mounted text highlights its own
    // span, so Basic 2 lines cover the full passage together.
    val selectAllRequests = toolbar?.selectAllRequests ?: 0
    LaunchedEffect(selectAllRequests) {
        if (selectAllRequests > 0 && wordRanges.isNotEmpty()) {
            selection = selectionRangeForWords(0, wordRanges.lastIndex, wordRanges)
        }
    }
    Text(
        text = text,
        fontSize = fontSizeSp.sp,
        lineHeight = lineHeightSp.sp,
        fontWeight = fontWeight,
        color = color,
        textAlign = textAlign,
        onTextLayout = { layoutResult = it },
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Drag-selection highlight, one translucent rect per
                // line (the text scrolls, so the rects come from the
                // current layout, not the annotated string).
                val range = selection ?: return@drawBehind
                val layout = layoutResult ?: return@drawBehind
                val highlight = Color(0xFFF6861F).copy(alpha = 0.5f)
                val firstLine = layout.getLineForOffset(range.first)
                val lastLine = layout.getLineForOffset(range.last)
                for (line in firstLine..lastLine) {
                    val lineStart = maxOf(range.first, layout.getLineStart(line))
                    val lineEnd = minOf(range.last + 1, layout.getLineEnd(line))
                    if (lineStart >= lineEnd) continue
                    val left = layout.getBoundingBox(lineStart).left
                    val right = layout.getBoundingBox(lineEnd - 1).right
                    drawRect(
                        color = highlight,
                        topLeft = Offset(left, layout.getLineTop(line)),
                        size = Size(
                            right - left,
                            layout.getLineBottom(line) - layout.getLineTop(line),
                        ),
                    )
                }
            }
            .onGloballyPositioned { textCoords = it }
            .pointerInput(wordRanges) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val up = withTimeoutOrNull(
                        viewConfiguration.longPressTimeoutMillis,
                    ) {
                        waitForUpOrCancellation()
                    }
                    if (up != null) {
                        // Short tap: clear any stale selection highlight,
                        // then select the word under the finger.
                        selection = null
                        val layout = layoutResult ?: return@awaitEachGesture
                        val charOffset = layout.getOffsetForPosition(up.position)
                        val wordIndex = wordIndexForOffset(charOffset, wordRanges)
                        if (wordIndex >= 0) onWordTapNow(wordIndex)
                    } else {
                        // Long-press: the finger is still down — select
                        // the word under it, then extend with the drag
                        // until the finger lifts. (No tap-selection clear
                        // here: clearing would recompute the text and
                        // restart this detector mid-gesture. The toolbar
                        // prefers the drag text over a stale tapped word.)
                        val layout = layoutResult ?: return@awaitEachGesture
                        val anchorWord = wordIndexForOffset(
                            layout.getOffsetForPosition(down.position), wordRanges,
                        )
                        if (anchorWord < 0) return@awaitEachGesture
                        onSelectionActiveChangeNow(true)
                        var range = selectionRangeForWords(anchorWord, anchorWord, wordRanges)
                        selection = range
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            val current = layoutResult ?: break
                            val word = wordIndexForOffset(
                                current.getOffsetForPosition(change.position), wordRanges,
                            )
                            if (word >= 0) {
                                range = selectionRangeForWords(anchorWord, word, wordRanges)
                                selection = range
                            }
                        }
                        onSelectionActiveChangeNow(false)
                        // Finger lifted: capture the text now (the
                        // selection is alive) and show the menu with it.
                        // The current layout, not the long-press one: the
                        // text may have scrolled under the finger.
                        val finalLayout = layoutResult ?: layout
                        val coords = textCoords
                        val selected = selectionTextForRange(text.text, range)
                        if (selected.isNotBlank() && coords != null) {
                            toolbar?.showSelectionMenu(
                                selectionRect(finalLayout, range, coords),
                                selected,
                            )
                        } else {
                            selection = null
                        }
                    }
                }
            },
    )
}

// Menu rect for a char range, in root-view coords (the toolbar's space):
// first/last char boxes, translated by the text's root position.
private fun selectionRect(
    layout: TextLayoutResult,
    range: IntRange,
    coords: LayoutCoordinates,
): Rect {
    val firstBox = layout.getBoundingBox(range.first)
    val lastBox = layout.getBoundingBox(range.last)
    val local = Rect(
        minOf(firstBox.left, lastBox.left),
        firstBox.top,
        maxOf(firstBox.right, lastBox.right),
        maxOf(firstBox.bottom, lastBox.bottom),
    )
    return local.translate(coords.localToRoot(Offset.Zero))
}

// Style 1 (RSVP Focus) playing with "Show surrounding text" on: the words
// around the current slide above and below the centred chunk (mac Focus 1).
// Focus 1 paused reuses this with the around-text shown fully.
@Composable
private fun FocusWithContext(
    context: RsvpEngine.RsvpContext,
    slideText: String,
    pivotWordIndex: Int,
    pivotCharIndex: Int,
    fontSizeSp: Float,
    // Around-text size as a fraction of the focus size (Mac-style).
    contextSizeRatio: Float = 0.40f,
    // Around-text lines above/below (null = show fully, like a paper page).
    aroundMaxLines: Int? = 2,
    // Around-text words above/below (null = the whole context window).
    // The 20-word cap is what Manh saw as 4–5 lines while paused.
    aroundWordLimit: Int? = 20,
    // Paused Focus 1 scrolls (the full around-text may exceed the screen).
    scrollable: Boolean = false,
    // Reports the centred chunk's coordinates (paused Focus 1 font drag).
    onChunkPositioned: ((LayoutCoordinates) -> Unit)? = null,
) {
    val before = context.words.take(context.currentStart)
        .takeLast(aroundWordLimit ?: Int.MAX_VALUE).joinToString(" ")
    val after = context.words.drop(context.currentStart + context.currentCount)
        .take(aroundWordLimit ?: Int.MAX_VALUE).joinToString(" ")
    val aroundSize = aroundFontSizeSp(fontSizeSp, contextSizeRatio).sp
    val aroundColor = MaterialTheme.colorScheme.onSurfaceVariant
    val aroundLines = aroundMaxLines ?: Int.MAX_VALUE
    // Paused Focus 1 centres the focus line while scrubbing: the scroll
    // state is hoisted so the chunk can be scrolled back to the middle
    // whenever the slide moves (the old inline scroll state could not).
    val scrollState = rememberScrollState()
    val columnCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val chunkCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Slide change (scrub step / tap) while scrollable: scroll the chunk
    // back to the middle of the viewport (instant, so it tracks the finger).
    // A manual around-text scroll moves no slide, so it never fights this.
    LaunchedEffect(context.currentStart, scrollable, chunkCoords.value, columnCoords.value) {
        if (!scrollable) return@LaunchedEffect
        val column = columnCoords.value ?: return@LaunchedEffect
        val chunk = chunkCoords.value ?: return@LaunchedEffect
        val chunkCenter = chunk.positionInRoot().y + chunk.size.height / 2f -
            column.positionInRoot().y
        scrollState.scrollTo(
            focusCenterScrollTarget(
                currentScroll = scrollState.value,
                chunkCenterOnScreen = chunkCenter,
                viewportHeight = column.size.height.toFloat(),
                maxScroll = scrollState.maxValue,
            ),
        )
    }
    Column(
        modifier = Modifier
            .then(if (scrollable) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .then(if (scrollable) Modifier.verticalScroll(scrollState) else Modifier)
            .onGloballyPositioned { columnCoords.value = it },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = before,
            fontSize = aroundSize,
            color = aroundColor,
            textAlign = TextAlign.Center,
            maxLines = aroundLines,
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
            modifier = Modifier.onGloballyPositioned {
                chunkCoords.value = it
                onChunkPositioned?.invoke(it)
            },
        )
        Text(
            text = after,
            fontSize = aroundSize,
            color = aroundColor,
            textAlign = TextAlign.Center,
            maxLines = aroundLines,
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
    modifier: Modifier = Modifier,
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
            modifier = modifier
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
        modifier = modifier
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
// Focus 2 only: tap a word to select it; long-press + drag selects a
// passage for the app's own menu.
@Composable
private fun ContextTextView(
    context: RsvpEngine.RsvpContext,
    contextStartWordIndex: Int,
    selectedWordIndex: Int?,
    onWordTap: (Int) -> Unit,
    fontSizeSp: Float,
    // Selection drag running (the gesture loop must not scrub under it).
    onSelectionActiveChange: (Boolean) -> Unit = {},
) {
    val (annotated, ranges) = remember(context, selectedWordIndex) {
        wordsText(context.words) { i ->
            val global = contextStartWordIndex + i
            val inSlide = i in context.currentStart until
                context.currentStart + context.currentCount
            when {
                global == selectedWordIndex -> SpanStyle(
                    background = Color(0xFFF6861F).copy(alpha = 0.5f),
                    fontWeight = FontWeight.Bold,
                )
                inSlide -> SpanStyle(
                    background = Color(0xFFF6861F).copy(alpha = 0.35f),
                    fontWeight = FontWeight.Bold,
                )
                else -> null
            }
        }
    }
    WordSelectableText(
        text = annotated,
        wordRanges = ranges,
        onWordTap = { onWordTap(contextStartWordIndex + it) },
        fontSizeSp = (fontSizeSp - 6f).coerceAtLeast(14f),
        lineHeightSp = fontSizeSp,
        onSelectionActiveChange = onSelectionActiveChange,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// Style 1 paused: the full text, current word highlighted, scrollable.
// Focus 2 only: tap a word to select it; long-press + drag selects a
// passage for the app's own menu.
@Composable
private fun FullTextView(
    words: List<String>,
    currentWordIndex: Int,
    selectedWordIndex: Int?,
    onWordTap: (Int) -> Unit,
    fontSizeSp: Float,
    // Selection drag running (the gesture loop must not scrub under it).
    onSelectionActiveChange: (Boolean) -> Unit = {},
) {
    val (annotated, ranges) = remember(words, currentWordIndex, selectedWordIndex) {
        wordsText(words) { i ->
            when (i) {
                selectedWordIndex -> SpanStyle(
                    background = Color(0xFFF6861F).copy(alpha = 0.5f),
                    fontWeight = FontWeight.Bold,
                )
                currentWordIndex -> SpanStyle(
                    background = Color(0xFFF6861F).copy(alpha = 0.35f),
                    fontWeight = FontWeight.Bold,
                )
                else -> null
            }
        }
    }
    WordSelectableText(
        text = annotated,
        wordRanges = ranges,
        onWordTap = onWordTap,
        fontSizeSp = (fontSizeSp - 6f).coerceAtLeast(14f),
        lineHeightSp = fontSizeSp,
        onSelectionActiveChange = onSelectionActiveChange,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// Style 2 (Basic Reading): full page of lines, current line highlighted.
// Basic 1: tap a line to select it (play starts from its first word); the
// selected line gets a stronger highlight + an orange bar at its left start.
// Basic 2: tap a word to select it (play starts from it); long-press +
// drag selects words on that line for the app's own menu (a drag cannot
// cross lines: each line is its own text).
@Composable
private fun LinesView(
    uiState: ReaderUiState,
    selectedLineIndex: Int?,
    selectedWordIndex: Int?,
    onLineClick: (Int) -> Unit,
    onWordTap: (Int) -> Unit,
    // Selection drag running (the gesture loop must not scrub under it).
    onSelectionActiveChange: (Boolean) -> Unit = {},
) {
    val listState = rememberLazyListState()
    // While playing or scrubbing, keep the current line visible (each step
    // retargets the glide); while paused, free scroll.
    LaunchedEffect(uiState.currentLineIndex, uiState.isPlaying, uiState.isScrubbing) {
        if ((uiState.isPlaying || uiState.isScrubbing) && uiState.style.isBasic) {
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
            val isBasic2 = uiState.style == ReaderStyle.Basic2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!isBasic2) Modifier.clickable { onLineClick(index) } else Modifier)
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
                if (isBasic2) {
                    val lineStart = uiState.lineStartWordIndices.getOrNull(index) ?: 0
                    val words = line.split(" ")
                    val (annotated, ranges) = remember(line, selectedWordIndex) {
                        wordsText(words) { i ->
                            if (lineStart + i == selectedWordIndex) {
                                SpanStyle(
                                    background = Color(0xFFF6861F).copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                null
                            }
                        }
                    }
                    WordSelectableText(
                        text = annotated,
                        wordRanges = ranges,
                        onWordTap = { onWordTap(lineStart + it) },
                        fontSizeSp = (uiState.fontSizeSp - 6f).coerceAtLeast(14f),
                        lineHeightSp = uiState.fontSizeSp,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                        color = if (current) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        onSelectionActiveChange = onSelectionActiveChange,
                        modifier = Modifier.weight(1f),
                    )
                } else {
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
}

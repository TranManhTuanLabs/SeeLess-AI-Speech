package com.seeless.ai.speech.reader

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

// Temporary diagnostic tag for the drag-select race (Dec 2026): one tag
// so Termux filters one stream (logcat -s SeeLessSelect). Remove the
// logs + this tag once the cause is confirmed.
// Log.d throws on the JVM (unit tests run there), so the diagnostic
// logs go through runCatching — a test must never fail on a log line.
private const val SELECT_LOG_TAG = "SeeLessSelect"

private fun selectLog(message: String) {
    runCatching { Log.d(SELECT_LOG_TAG, message) }
}

/** Reading style: Focus (one chunk centred) or Basic (the full page).
 * Internal ids stay rsvp1/rsvp2 (RSVP is the engine name); the
 * user-facing label shows Focus (Focus 1 / Focus 2 / Basic 1 / Basic 2). */
enum class ReaderStyle {
    Rsvp1, Rsvp2, Basic1, Basic2;

    /** User-facing name (single source for every style label). */
    val displayName: String
        get() = when (this) {
            Rsvp1 -> "Focus 1"
            Rsvp2 -> "Focus 2"
            Basic1 -> "Basic 1"
            Basic2 -> "Basic 2"
        }

    /** Focus family: one chunk centred (slides advance the pointer). */
    val isFocus: Boolean get() = this == Rsvp1 || this == Rsvp2

    /** Basic family: the full page (lines advance the pointer). */
    val isBasic: Boolean get() = !isFocus

    /** Next style in the control-row cycle (Focus 1 → Focus 2 → Basic 1 → Basic 2). */
    fun next(): ReaderStyle = when (this) {
        Rsvp1 -> Rsvp2
        Rsvp2 -> Basic1
        Basic1 -> Basic2
        Basic2 -> Rsvp1
    }
}

/** Everything a reader screen renders, derived from the player + settings. */
data class ReaderUiState(
    val words: List<String> = emptyList(),
    val currentWordIndex: Int = 0,
    val totalWords: Int = 0,
    val slideText: String = "",
    val pivotWordIndex: Int = 0,
    val pivotCharIndex: Int = -1,
    val currentLineIndex: Int = 0,
    val lineText: String = "",
    val lines: List<String> = emptyList(),
    /** First word index of each line (word taps map through it). */
    val lineStartWordIndices: List<Int> = emptyList(),    val positionText: String = "0 / 0",
    val remainingMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isFinished: Boolean = false,
    /** Wall-clock seconds from first play to finish (null until finished). */
    val elapsedSeconds: Long? = null,
    /** The pointer follows the finger (sound off); controls show the bar. */
    val isScrubbing: Boolean = false,
    /** Pointer as a fraction of the document (process bar while scrubbing). */
    val progressFraction: Float = 0f,
    val speechEnabled: Boolean = false,
    val style: ReaderStyle = ReaderStyle.Rsvp2,
    val wpm: Int = RsvpEngine.DEFAULT_WPM,
    val chunkSize: Int = RsvpEngine.DEFAULT_CHUNK_SIZE,
    val fontSizeSp: Float = 28f,
    /** Around-text size as a fraction of the focus size (Mac-style). */
    val contextSizeRatio: Float = 0.40f,
    /** Words around the current slide (pause view + Focus playing view). */
    val slideContext: RsvpEngine.RsvpContext? = null,
    /** Global word index of slideContext.words[0] (word taps map through it). */
    val slideContextStartWordIndex: Int = 0,
    /** Line the user tapped (paused only); play starts from its first word. */
    val selectedLineIndex: Int? = null,
    /** Word the user tapped (paused only); play starts from it. */
    val selectedWordIndex: Int? = null,
    /** Show the words around the current slide while paused. */
    val showContext: Boolean = true,
) {
    companion object {
        val EMPTY = ReaderUiState()
    }
}

data class ReaderSettings(
    val wpm: Int = RsvpEngine.DEFAULT_WPM,
    val chunkSize: Int = RsvpEngine.DEFAULT_CHUNK_SIZE,
    val style: ReaderStyle = ReaderStyle.Rsvp2,
    val fontSizeSp: Float = 28f,
    /** Around-text size as a fraction of the focus size (Mac-style). */
    val contextSizeRatio: Float = 0.40f,
    /** Pause view shows the words around the current slide (Focus only). */
    val showContext: Boolean = true,
    /** Reader speaker on/off (Lite + Full share it; NOT Speak's speaker). */
    val speechEnabled: Boolean = false,
)

// One ViewModel per reader surface (Lite panel + Read tab); each surface
// builds its own. Owns its document and WordPlayer pointer; screens only
// render uiState. Style switch keeps the word and the speaker state.
// Settings live in one shared store: both surfaces see the same values.
class ReaderViewModel(
    private val scope: CoroutineScope,
    private val speaker: WordPlayerSpeaker,
    private val settingsStore: ReaderSettingsStore = ReaderSettingsStore(),
    // Wall clock for the finished-read timer (injectable for tests).
    private val wallClock: () -> Long = System::currentTimeMillis,
) {
    private val clock = CoroutineTicker(scope)
    private val player: WordPlayer = DefaultWordPlayer(scope, clock, speaker)

    val settings: StateFlow<ReaderSettings> = settingsStore.settings

    init {
        // The other surface's speaker toggle arrives via the store; the
        // forward is a no-op when the player already has the value.
        scope.launch { settings.collect { player.setSpeechEnabled(it.speechEnabled) } }
        // Reading finished: freeze the elapsed time for the celebration.
        scope.launch {
            player.finished.collect {
                readStartMs?.let { _elapsedSeconds.value = (wallClock() - it) / 1000 }
            }
        }
    }

    private val _document = MutableStateFlow<RsvpEngine.RsvpDocument?>(null)

    // Line the user tapped; shown only while paused (playing follows the
    // current line). Cleared on play, load, and sentence seeks.
    private val _selectedLine = MutableStateFlow<Int?>(null)

    // Word the user tapped; shown only while paused (playing follows the
    // current word). Cleared on play, load, and sentence seeks.
    private val _selectedWord = MutableStateFlow<Int?>(null)

    // Scrubbing: the pointer follows the finger, sound off. Set by the
    // gesture loop; the controls show the process bar while it is on.
    private val _isScrubbing = MutableStateFlow(false)

    // Wall-clock seconds of the finished read (null until it finishes):
    // the clock starts on first play, pauses included.
    private val _elapsedSeconds = MutableStateFlow<Long?>(null)
    private var readStartMs: Long? = null

    // Fresh read: forget the finished read's clock (replay / tap / reload).
    private fun resetElapsed() {
        readStartMs = null
        _elapsedSeconds.value = null
    }

    // True when the scrub started while playing (release resumes then).
    private var wasPlayingBeforeScrub = false

    private var rawText: String = ""
    private var languageTag: String? = null

    /** Fires when speech starts (one-voice hook: stop other playback first). */
    val speechStarting: SharedFlow<Unit> = player.speechStarting

    /** Fires when the last unit has been read (Lite auto-hides on this). */
    val finished: SharedFlow<Unit> = player.finished

    // Player pointer grouped for combine: coroutines 1.9.0 has no 6-flow
    // combine overload (max 5), so the 4 player flows combine first (the
    // 2 transient UI flows group the same way).
    private data class PlayerState(
        val word: Int,
        val playing: Boolean,
        val finished: Boolean,
        val speech: Boolean,
        val scrubbing: Boolean,
        val elapsedSeconds: Long?,
    )

    val uiState: StateFlow<ReaderUiState> = combine(
        _document,
        combine(
            player.currentWordIndex,
            player.isPlaying,
            player.isFinished,
            player.speechEnabled,
            combine(_isScrubbing, _elapsedSeconds) { scrubbing, elapsed ->
                scrubbing to elapsed
            },
        ) { word, playing, finished, speech, (scrubbing, elapsed) ->
            PlayerState(word, playing, finished, speech, scrubbing, elapsed)
        },
        settingsStore.settings,
        _selectedLine,
        _selectedWord,
    ) { doc, playerState, settings, selectedLine, selectedWord ->
        if (doc == null || doc.totalWords == 0) {
            ReaderUiState.EMPTY.copy(
                style = settings.style,
                wpm = settings.wpm,
                fontSizeSp = settings.fontSizeSp,
                contextSizeRatio = settings.contextSizeRatio,
                showContext = settings.showContext,
            )
        } else {
            val slideIndex = doc.map.slideIndexForWord(playerState.word)
            val slideRange = doc.map.slideRange(slideIndex)
            val slideWords = doc.words.subList(
                slideRange.startWordIndex,
                slideRange.endWordIndexExclusive,
            )
            val pivotWord = RsvpEngine.pivotWordIndex(slideRange.wordCount)
            val lineIndex = doc.map.lineIndexForWord(playerState.word)
            val lineRange = doc.map.lineRange(lineIndex)
            val context = doc.context(slideIndex)
            val remaining = if (settings.style.isFocus) {
                doc.remainingDurationMs(slideIndex)
            } else {
                doc.map.lines.drop(lineIndex).sumOf { line ->
                    RsvpEngine.computeLineDelay(line.wordCount, settings.wpm)
                }
            }
            ReaderUiState(
                words = doc.words,
                currentWordIndex = playerState.word,
                totalWords = doc.totalWords,
                slideText = slideWords.joinToString(" "),
                pivotWordIndex = pivotWord,
                pivotCharIndex = slideWords.getOrNull(pivotWord)
                    ?.let { RsvpEngine.pivotCharIndex(it) } ?: -1,
                currentLineIndex = lineIndex,
                lineText = doc.lineText(lineIndex),
                lines = doc.map.lines.indices.map { doc.lineText(it) },
                lineStartWordIndices = doc.map.lines.map { it.startWordIndex },
                positionText = "${playerState.word + 1} / ${doc.totalWords}",
                remainingMs = remaining,
                isPlaying = playerState.playing,
                isFinished = playerState.finished,
                elapsedSeconds = playerState.elapsedSeconds,
                isScrubbing = playerState.scrubbing,
                progressFraction = if (doc.totalWords > 1) {
                    playerState.word.toFloat() / (doc.totalWords - 1)
                } else {
                    0f
                },
                speechEnabled = playerState.speech,
                style = settings.style,
                wpm = settings.wpm,
                chunkSize = settings.chunkSize,
                fontSizeSp = settings.fontSizeSp,
                contextSizeRatio = settings.contextSizeRatio,
                slideContext = context,
                slideContextStartWordIndex = slideRange.startWordIndex - context.currentStart,
                selectedLineIndex = if (!playerState.playing) selectedLine else null,
                selectedWordIndex = if (!playerState.playing) selectedWord else null,
                showContext = settings.showContext,
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, ReaderUiState.EMPTY)

    fun loadText(text: String, languageTag: String?) {
        rawText = text
        this.languageTag = languageTag
        _selectedLine.value = null
        _selectedWord.value = null
        resetElapsed()
        val settings = settingsStore.settings.value
        val doc = RsvpEngine.build(text, settings.wpm, settings.chunkSize)
        _document.value = doc
        player.load(buildInput(doc))
    }

    fun play() {
        _selectedLine.value = null
        _selectedWord.value = null
        // Replay after a finish starts a fresh read (new clock).
        if (player.isFinished.value) resetElapsed()
        if (readStartMs == null) readStartMs = wallClock()
        player.play()
    }

    fun pause() = player.pause()

    fun togglePlayPause() {
        if (player.isPlaying.value) player.pause() else play()
    }

    /** Stop reading and return to the first word (used by the Lite X button). */
    fun stop() {
        _selectedLine.value = null
        _selectedWord.value = null
        resetElapsed()
        player.pause()
        player.seekToWord(0)
    }

    fun seekToNextSentence() {
        _selectedLine.value = null
        _selectedWord.value = null
        player.seekToNextSentence()
    }

    fun seekToPreviousSentence() {
        _selectedLine.value = null
        _selectedWord.value = null
        player.seekToPreviousSentence()
    }

    /** Tap a line: jump the pointer to its first word; play starts there. */
    fun selectLine(lineIndex: Int) {
        val doc = _document.value ?: return
        val range = doc.map.lineRange(lineIndex)
        if (range.wordCount <= 0) return
        // Tap after a finish starts over: hide the celebration.
        if (player.isFinished.value) resetElapsed()
        player.seekToWord(range.startWordIndex)
        _selectedLine.value = lineIndex
        _selectedWord.value = null
    }

    /** Tap a word: jump the pointer to it; play starts there. */
    fun selectWord(wordIndex: Int) {
        val doc = _document.value ?: return
        if (wordIndex !in 0 until doc.totalWords) return
        // Tap after a finish starts over: hide the celebration.
        if (player.isFinished.value) resetElapsed()
        player.seekToWord(wordIndex)
        _selectedWord.value = wordIndex
        _selectedLine.value = null
    }

    /** Clear the tap selection (scrubbing moves the pointer past it). */
    fun clearSelection() {
        _selectedLine.value = null
        _selectedWord.value = null
    }

    /** Scrub (Basic): move the pointer one line forward. */
    fun seekToNextLine() {
        val doc = _document.value ?: return
        val lineIdx = doc.map.lineIndexForWord(player.currentWordIndex.value)
        if (lineIdx + 1 >= doc.map.lines.size) return
        player.seekToWord(doc.map.lineRange(lineIdx + 1).startWordIndex)
    }

    /** Scrub (Basic): move the pointer one line back. */
    fun seekToPreviousLine() {
        val doc = _document.value ?: return
        val lineIdx = doc.map.lineIndexForWord(player.currentWordIndex.value)
        if (lineIdx <= 0) return
        player.seekToWord(doc.map.lineRange(lineIdx - 1).startWordIndex)
    }

    /** Scrub (Focus): move the pointer one word forward. */
    fun seekToNextWord() {
        player.seekToWord(player.currentWordIndex.value + 1)
    }

    /** Scrub (Focus): move the pointer one word back. */
    fun seekToPreviousWord() {
        player.seekToWord(player.currentWordIndex.value - 1)
    }

    /** Scrub start: silence the voice, keep the pointer; the loop steps it. */
    fun beginScrub() {
        if (_isScrubbing.value) return
        if (_document.value == null) return
        wasPlayingBeforeScrub = player.isPlaying.value
        selectLog("beginScrub wasPlaying=$wasPlayingBeforeScrub word=${player.currentWordIndex.value}")
        clearSelection()
        _isScrubbing.value = true
        if (wasPlayingBeforeScrub) player.pause()
    }

    /** Scrub end: play again only if it was playing before the scrub. */
    fun endScrub() {
        if (!_isScrubbing.value) return
        _isScrubbing.value = false
        selectLog("endScrub wasPlaying=$wasPlayingBeforeScrub word=${player.currentWordIndex.value}")
        if (wasPlayingBeforeScrub && !player.isFinished.value) play()
    }

    /** Tap the centre (no line row hit): select the current line. */
    fun selectCurrentLine() {
        val doc = _document.value ?: return
        selectLine(doc.map.lineIndexForWord(player.currentWordIndex.value))
    }

    fun setSpeechEnabled(enabled: Boolean) {
        // Immediate locally + shared: the other surface follows via the
        // store collect in init (its forward is a no-op here — same value).
        player.setSpeechEnabled(enabled)
        settingsStore.update { it.copy(speechEnabled = enabled) }
    }

    fun setStyle(style: ReaderStyle) {
        if (settingsStore.settings.value.style == style) return
        settingsStore.update { it.copy(style = style) }
        rebuild()
    }

    fun setWpm(wpm: Int) {
        val clamped = wpm.coerceIn(RsvpEngine.MIN_WPM, RsvpEngine.MAX_WPM)
        if (settingsStore.settings.value.wpm == clamped) return
        settingsStore.update { it.copy(wpm = clamped) }
        rebuild()
    }

    fun setChunkSize(chunkSize: Int) {
        val clamped = chunkSize.coerceIn(RsvpEngine.MIN_CHUNK_SIZE, RsvpEngine.MAX_CHUNK_SIZE)
        if (settingsStore.settings.value.chunkSize == clamped) return
        settingsStore.update { it.copy(chunkSize = clamped) }
        rebuild()
    }

    fun setFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(14f, 72f)
        if (settingsStore.settings.value.fontSizeSp == clamped) return
        settingsStore.update { it.copy(fontSizeSp = clamped) }
    }

    /** Around-text size as a fraction of the focus size (Mac options). */
    fun setContextSizeRatio(ratio: Float) {
        val clamped = ratio.coerceIn(0.25f, 1.0f)
        if (settingsStore.settings.value.contextSizeRatio == clamped) return
        settingsStore.update { it.copy(contextSizeRatio = clamped) }
    }

    /** Pause view: whole text, or only the words around the current slide. */
    fun setShowContext(show: Boolean) {
        if (settingsStore.settings.value.showContext == show) return
        settingsStore.update { it.copy(showContext = show) }
    }

    // Rebuild the document (new WPM/chunk/style) keeping the current word.
    private fun rebuild() {
        if (rawText.isBlank()) return
        val keepWord = player.currentWordIndex.value
        val wasPlaying = player.isPlaying.value
        val wasFinished = player.isFinished.value
        val settings = settingsStore.settings.value
        val doc = RsvpEngine.build(rawText, settings.wpm, settings.chunkSize)
        _document.value = doc
        player.load(buildInput(doc))
        player.seekToWord(keepWord.coerceIn(0, (doc.totalWords - 1).coerceAtLeast(0)))
        if (wasPlaying && !wasFinished) player.play()
    }

    private fun buildInput(doc: RsvpEngine.RsvpDocument): WordPlayerInput {
        val settings = settingsStore.settings.value
        return WordPlayerInput(
            map = doc.map,
            phrases = RsvpEngine.buildPhrases(RsvpEngine.splitParagraphs(rawText)),
            unitDelayForWord = { word ->
                if (settings.style.isFocus) {
                    doc.slideDelaysMs.getOrNull(
                        doc.map.slideIndexForWord(word),
                    ) ?: RsvpEngine.MIN_SLIDE_MS
                } else {
                    val line = doc.map.lineRange(doc.map.lineIndexForWord(word))
                    RsvpEngine.computeLineDelay(line.wordCount, settings.wpm)
                }
            },
            advanceBy = if (settings.style.isFocus) {
                WordPlayerAdvance.Slide
            } else {
                WordPlayerAdvance.Line
            },
            languageTag = languageTag,
            speechRate = speechRateFor(settings.wpm),
        )
    }

    companion object {
        // One WPM drives both visual pacing and voice (SwiftRead pattern).
        // 150 WPM is natural speech; 0.1–3.0 is the provider's enforced range.
        // Uncalibrated — needs a live listening test.
        fun speechRateFor(wpm: Int): Float =
            (wpm / 150f).coerceIn(0.1f, 3.0f)
    }
}

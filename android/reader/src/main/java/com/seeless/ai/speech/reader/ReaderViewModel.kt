package com.seeless.ai.speech.reader

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Reading style: one chunk centred (Focus) or the full page (Basic). */
enum class ReaderStyle { Focus, Basic }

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
    val lines: List<String> = emptyList(),    val positionText: String = "0 / 0",
    val remainingMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isFinished: Boolean = false,
    val speechEnabled: Boolean = false,
    val style: ReaderStyle = ReaderStyle.Focus,
    val wpm: Int = RsvpEngine.DEFAULT_WPM,
    val chunkSize: Int = RsvpEngine.DEFAULT_CHUNK_SIZE,
    val fontSizeSp: Float = 28f,
    /** Words around the current slide (pause view + Focus playing view). */
    val slideContext: RsvpEngine.RsvpContext? = null,
    /** Line the user tapped (paused only); play starts from its first word. */
    val selectedLineIndex: Int? = null,
    /** Show the words around the current slide while paused. */
    val showContext: Boolean = false,
) {
    companion object {
        val EMPTY = ReaderUiState()
    }
}

data class ReaderSettings(
    val wpm: Int = RsvpEngine.DEFAULT_WPM,
    val chunkSize: Int = RsvpEngine.DEFAULT_CHUNK_SIZE,
    val style: ReaderStyle = ReaderStyle.Focus,
    val fontSizeSp: Float = 28f,
    /** Pause view shows the words around the current slide (Focus only). */
    val showContext: Boolean = false,
    /** Reader speaker on/off (Lite + Full share it; NOT Speak's speaker). */
    val speechEnabled: Boolean = false,
)

// One ViewModel for both reader surfaces (Lite overlay panel + Read tab).
// Owns the document, the WordPlayer pointer, and the settings; screens
// only render uiState. Style switch keeps the word and stops the sound.
// Settings live in one shared store: both surfaces see the same values.
class ReaderViewModel(
    private val scope: CoroutineScope,
    private val speaker: WordPlayerSpeaker,
    private val settingsStore: ReaderSettingsStore = ReaderSettingsStore(),
) {
    private val clock = CoroutineTicker(scope)
    private val player: WordPlayer = DefaultWordPlayer(scope, clock, speaker)

    val settings: StateFlow<ReaderSettings> = settingsStore.settings

    init {
        // The other surface's speaker toggle arrives via the store; the
        // forward is a no-op when the player already has the value.
        scope.launch { settings.collect { player.setSpeechEnabled(it.speechEnabled) } }
    }

    private val _document = MutableStateFlow<RsvpEngine.RsvpDocument?>(null)

    // Line the user tapped; shown only while paused (playing follows the
    // current line). Cleared on play, load, and sentence seeks.
    private val _selectedLine = MutableStateFlow<Int?>(null)

    private var rawText: String = ""
    private var languageTag: String? = null

    /** Fires when speech starts (one-voice hook: stop other playback first). */
    val speechStarting: SharedFlow<Unit> = player.speechStarting

    /** Fires when the last unit has been read (Lite auto-hides on this). */
    val finished: SharedFlow<Unit> = player.finished

    // Player pointer grouped for combine: coroutines 1.9.0 has no 6-flow
    // combine overload (max 5), so the 4 player flows combine first.
    private data class PlayerState(
        val word: Int,
        val playing: Boolean,
        val finished: Boolean,
        val speech: Boolean,
    )

    val uiState: StateFlow<ReaderUiState> = combine(
        _document,
        combine(
            player.currentWordIndex,
            player.isPlaying,
            player.isFinished,
            player.speechEnabled,
        ) { word, playing, finished, speech -> PlayerState(word, playing, finished, speech) },
        settingsStore.settings,
        _selectedLine,
    ) { doc, playerState, settings, selectedLine ->
        if (doc == null || doc.totalWords == 0) {
            ReaderUiState.EMPTY.copy(
                style = settings.style,
                wpm = settings.wpm,
                fontSizeSp = settings.fontSizeSp,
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
            val remaining = when (settings.style) {
                ReaderStyle.Focus -> doc.remainingDurationMs(slideIndex)
                ReaderStyle.Basic -> doc.map.lines.drop(lineIndex).sumOf { line ->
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
                positionText = "${playerState.word + 1} / ${doc.totalWords}",
                remainingMs = remaining,
                isPlaying = playerState.playing,
                isFinished = playerState.finished,
                speechEnabled = playerState.speech,
                style = settings.style,
                wpm = settings.wpm,
                chunkSize = settings.chunkSize,
                fontSizeSp = settings.fontSizeSp,
                slideContext = doc.context(slideIndex),
                selectedLineIndex = if (!playerState.playing) selectedLine else null,
                showContext = settings.showContext,
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, ReaderUiState.EMPTY)

    fun loadText(text: String, languageTag: String?) {
        rawText = text
        this.languageTag = languageTag
        _selectedLine.value = null
        val settings = settingsStore.settings.value
        val doc = RsvpEngine.build(text, settings.wpm, settings.chunkSize)
        _document.value = doc
        player.load(buildInput(doc))
    }

    fun play() {
        _selectedLine.value = null
        player.play()
    }

    fun pause() = player.pause()

    fun togglePlayPause() {
        if (player.isPlaying.value) player.pause() else play()
    }

    /** Stop reading and return to the first word (used by the Lite X button). */
    fun stop() {
        _selectedLine.value = null
        player.pause()
        player.seekToWord(0)
    }

    fun seekToNextSentence() {
        _selectedLine.value = null
        player.seekToNextSentence()
    }

    fun seekToPreviousSentence() {
        _selectedLine.value = null
        player.seekToPreviousSentence()
    }

    /** Tap a line: jump the pointer to its first word; play starts there. */
    fun selectLine(lineIndex: Int) {
        val doc = _document.value ?: return
        val range = doc.map.lineRange(lineIndex)
        if (range.wordCount <= 0) return
        player.seekToWord(range.startWordIndex)
        _selectedLine.value = lineIndex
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
        // Style switch stops the sound; re-enable it to resume with voice.
        setSpeechEnabled(false)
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
        val clamped = sizeSp.coerceIn(14f, 48f)
        if (settingsStore.settings.value.fontSizeSp == clamped) return
        settingsStore.update { it.copy(fontSizeSp = clamped) }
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
                when (settings.style) {
                    ReaderStyle.Focus -> doc.slideDelaysMs.getOrNull(
                        doc.map.slideIndexForWord(word),
                    ) ?: RsvpEngine.MIN_SLIDE_MS
                    ReaderStyle.Basic -> {
                        val line = doc.map.lineRange(doc.map.lineIndexForWord(word))
                        RsvpEngine.computeLineDelay(line.wordCount, settings.wpm)
                    }
                }
            },
            advanceBy = when (settings.style) {
                ReaderStyle.Focus -> WordPlayerAdvance.Slide
                ReaderStyle.Basic -> WordPlayerAdvance.Line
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

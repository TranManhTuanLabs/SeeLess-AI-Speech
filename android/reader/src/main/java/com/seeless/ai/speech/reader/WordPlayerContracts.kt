package com.seeless.ai.speech.reader

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

// WordPlayer contracts — one shared word pointer, two drivers (timer / speech).
// Ported from TransPeek-Windows IWordPlayer + adapters; C# Task/async maps to
// Kotlin suspend + Flow. All calls and events run on the scope the player is
// given (Main in the app, TestScope in tests); the player does no marshalling.
interface WordPlayerClock {
    val ticks: SharedFlow<Unit>
    fun start(intervalMs: Long)
    fun stop()
}

interface WordPlayerSpeaker {
    /**
     * Speak one phrase as one utterance; suspends until it ends.
     * True = spoken to the end, false = failed (caller falls back to timer).
     * [utteranceId] is caller-owned so stale callbacks can be dropped.
     */
    suspend fun speak(
        text: String,
        languageTag: String?,
        speechRate: Float = 1.0f,
        utteranceId: String,
    ): Boolean

    fun stop()

    /** Utterance ids that ended (only the current one advances the player). */
    val speechEnded: SharedFlow<String>

    val isSpeaking: Boolean

    /** Word timing inside the current utterance (empty = engine gives none). */
    val rangeStarts: SharedFlow<RangeStart>
}

/** One word-timing callback: char range inside the utterance string. */
data class RangeStart(val utteranceId: String, val startChar: Int, val endChar: Int)

/** Which unit the timer/audio driver advances: a slide (Style 1) or a line (Style 2). */
enum class WordPlayerAdvance { Slide, Line }

data class WordPlayerInput(
    val map: TokenIndexMap,
    val phrases: List<RsvpEngine.RsvpPhrase>,
    val unitDelayForWord: (Int) -> Long,
    val advanceBy: WordPlayerAdvance,
    val languageTag: String?,
    val speechRate: Float = 1.0f,
)

interface WordPlayer {
    val currentWordIndex: StateFlow<Int>
    val isPlaying: StateFlow<Boolean>
    val isFinished: StateFlow<Boolean>
    val speechEnabled: StateFlow<Boolean>

    /** Fires when speech starts (one-voice hook: stop other playback first). */
    val speechStarting: SharedFlow<Unit>

    /** Fires when the last unit has been read. */
    val finished: SharedFlow<Unit>

    fun load(input: WordPlayerInput)
    fun play()
    fun pause()
    fun seekToWord(wordIndex: Int)
    fun seekToNextSentence()
    fun seekToPreviousSentence()
    fun setSpeechEnabled(enabled: Boolean)
}

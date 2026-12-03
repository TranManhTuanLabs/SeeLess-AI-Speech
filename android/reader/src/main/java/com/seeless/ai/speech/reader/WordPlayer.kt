package com.seeless.ai.speech.reader

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

// WordPlayer: one shared word pointer, two drivers (WPM timer / speech).
// Ported from TransPeek-Windows WordPlayer: pause keeps the pointer, resume
// re-speaks the phrase containing the current word, seek restarts pacing.
class DefaultWordPlayer(
    private val scope: CoroutineScope,
    private val clock: WordPlayerClock,
    private val speaker: WordPlayerSpeaker,
) : WordPlayer {

    private val _currentWordIndex = MutableStateFlow(0)
    override val currentWordIndex: StateFlow<Int> = _currentWordIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isFinished = MutableStateFlow(false)
    override val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    private val _speechEnabled = MutableStateFlow(false)
    override val speechEnabled: StateFlow<Boolean> = _speechEnabled.asStateFlow()

    // Keep the last start event for a late subscriber (replay=0 drops it
    // when nobody is collecting yet, e.g. the first play).
    private val _speechStarting = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    override val speechStarting: SharedFlow<Unit> = _speechStarting.asSharedFlow()

    private val _finished = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val finished: SharedFlow<Unit> = _finished.asSharedFlow()

    private var input: WordPlayerInput? = null
    private var speakJob: Job? = null
    private var currentUtteranceId: String? = null
    // Latched for one play session (not per phrase): the one-voice hook
    // must fire once when speech starts, or its stop() races every phrase.
    private var speechActive = false
    private var firstPhraseSpoken = false
    private var rangeSeenInPhrase = false
    private var phraseModeLatched = false
    // Failure accounting for the phrase being spoken: retry it once,
    // then step one phrase (never a whole line — the old timer
    // fallback skipped a line in Basic).
    private var lastAttemptedPhraseIndex: Int = -1
    private var phraseFailures: Int = 0

    // Background collectors, owned by the player so close() can release them.
    private val collectorJobs: List<Job> = listOf(
        scope.launch { clock.ticks.collect { onTick() } },
        scope.launch { speaker.speechEnded.collect { onSpeechEnded(it) } },
        scope.launch { speaker.rangeStarts.collect { onRangeStart(it) } },
    )

    // Release the player's background work (collectors + in-flight speak).
    fun close() {
        collectorJobs.forEach { it.cancel() }
        stopPacing()
    }

    override fun load(input: WordPlayerInput) {
        stopPacing()
        this.input = input
        setWordIndex(0)
        _isFinished.value = false
        _isPlaying.value = false
        firstPhraseSpoken = false
        rangeSeenInPhrase = false
        phraseModeLatched = false
        currentUtteranceId = null
        speechActive = false
        lastAttemptedPhraseIndex = -1
        phraseFailures = 0
    }

    override fun play() {
        val inp = input ?: return
        if (inp.map.totalWords == 0) return
        if (_isFinished.value) {
            setWordIndex(0)
            _isFinished.value = false
            firstPhraseSpoken = false
            phraseModeLatched = false
        }
        _isPlaying.value = true
        restartPacing()
    }

    override fun pause() {
        _isPlaying.value = false
        stopPacing()
        speechActive = false
    }

    override fun seekToWord(wordIndex: Int) {
        val inp = input ?: return
        if (inp.map.totalWords == 0) return
        stopPacing()
        setWordIndex(wordIndex.coerceIn(0, inp.map.totalWords - 1))
        if (_isPlaying.value) restartPacing()
    }

    override fun seekToNextSentence() {
        val inp = input ?: return
        val sentIdx = inp.map.sentenceIndexForWord(_currentWordIndex.value)
        if (sentIdx + 1 >= inp.map.sentences.size) return
        seekToWord(inp.map.sentenceRange(sentIdx + 1).startWordIndex)
    }

    override fun seekToPreviousSentence() {
        val inp = input ?: return
        val current = _currentWordIndex.value
        val sentIdx = inp.map.sentenceIndexForWord(current)
        val sentRange = inp.map.sentenceRange(sentIdx)
        // First 2 words of a sentence go to the previous sentence, else to this one.
        if (current - sentRange.startWordIndex <= 1 && sentIdx > 0) {
            seekToWord(inp.map.sentenceRange(sentIdx - 1).startWordIndex)
        } else {
            seekToWord(sentRange.startWordIndex)
        }
    }

    override fun setSpeechEnabled(enabled: Boolean) {
        if (_speechEnabled.value == enabled) return
        _speechEnabled.value = enabled
        // Speech off ends the session: turning it back on must re-emit
        // speechStarting so other playback is stopped again.
        if (!enabled) speechActive = false
        if (_isPlaying.value) restartPacing()
    }

    // Timer tick: advance one unit, then re-pace.
    private fun onTick() {
        val inp = input ?: return
        if (!_isPlaying.value || _isFinished.value) return
        val next = advanceOneUnit(_currentWordIndex.value) ?: run { finish(); return }
        setWordIndex(next)
        restartPacing()
    }

    // Phrase ended: advance to the next phrase, or finish on the last one.
    private fun onSpeechEnded(utteranceId: String) {
        val inp = input ?: return
        if (utteranceId != currentUtteranceId) return
        if (!_isPlaying.value || _isFinished.value) return
        if (!firstPhraseSpoken) {
            firstPhraseSpoken = true
            if (!rangeSeenInPhrase) phraseModeLatched = true
        }
        val phraseIndex = inp.map.phraseIndexForWord(_currentWordIndex.value)
        val nextPhrase = phraseIndex + 1
        if (nextPhrase >= inp.phrases.size) {
            finish()
            return
        }
        setWordIndex(inp.map.phraseRange(nextPhrase).startWordIndex)
        restartPacing()
    }

    // Word timing inside the current phrase: move the pointer, keep speaking.
    private fun onRangeStart(range: RangeStart) {
        val inp = input ?: return
        if (range.utteranceId != currentUtteranceId) return
        if (phraseModeLatched) return
        rangeSeenInPhrase = true
        val phraseIndex = inp.map.phraseIndexForWord(_currentWordIndex.value)
        val phraseRange = inp.map.phraseRange(phraseIndex)
        val phraseWords = inp.map.words.subList(
            phraseRange.startWordIndex,
            phraseRange.endWordIndexExclusive,
        )
        // Word starts inside the joined phrase text (words + single spaces).
        var offset = 0
        var wordOffset = 0
        for ((i, word) in phraseWords.withIndex()) {
            if (range.startChar >= offset) wordOffset = i
            offset += word.length + 1
        }
        setWordIndex(phraseRange.startWordIndex + wordOffset)
    }

    // Speech on: speak the phrase at the pointer; else arm the timer for it.
    private fun restartPacing() {
        val inp = input ?: return
        stopPacing()
        if (_isFinished.value) return
        if (inp.map.totalWords == 0) {
            finish()
            return
        }
        if (_speechEnabled.value) {
            speakCurrentPhrase()
        } else {
            clock.start(inp.unitDelayForWord(_currentWordIndex.value))
        }
    }

    private fun stopPacing() {
        clock.stop()
        stopSpeech()
    }

    private fun stopSpeech() {
        speakJob?.cancel()
        speakJob = null
        speaker.stop()
    }

    private fun speakCurrentPhrase() {
        val inp = input ?: return
        val phraseIndex = inp.map.phraseIndexForWord(_currentWordIndex.value)
        val phrase = inp.phrases.getOrNull(phraseIndex) ?: return
        // A new phrase resets the failure count; a retry keeps it.
        if (phraseIndex != lastAttemptedPhraseIndex) {
            lastAttemptedPhraseIndex = phraseIndex
            phraseFailures = 0
        }
        if (!speechActive) {
            _speechStarting.tryEmit(Unit)
            speechActive = true
        }
        val utteranceId = UUID.randomUUID().toString()
        currentUtteranceId = utteranceId
        rangeSeenInPhrase = false
        speakJob = scope.launch {
            val ok = speaker.speak(phrase.text, inp.languageTag, inp.speechRate, utteranceId)
            if (!ok && _isPlaying.value && !_isFinished.value) {
                // Speech failed: retry this phrase once, then step exactly
                // one phrase. This job is finishing, so pace directly
                // (no stopPacing — it would cancel this job itself).
                if (phraseFailures < 1) {
                    phraseFailures++
                    speakCurrentPhrase()
                } else {
                    advanceOnePhrase(phraseIndex)
                }
            }
        }
    }

    // Step one phrase forward after a repeated failure (speech is on
    // here: this only runs from speakCurrentPhrase's job).
    private fun advanceOnePhrase(phraseIndex: Int) {
        val inp = input ?: return
        val nextPhrase = phraseIndex + 1
        if (nextPhrase >= inp.phrases.size) {
            finish()
            return
        }
        setWordIndex(inp.map.phraseRange(nextPhrase).startWordIndex)
        speakCurrentPhrase()
    }

    // Next unit's first word, or null on the last unit.
    private fun advanceOneUnit(wordIndex: Int): Int? {
        val inp = input ?: return null
        val (ranges, current) = when (inp.advanceBy) {
            WordPlayerAdvance.Slide -> inp.map.slides to inp.map.slideIndexForWord(wordIndex)
            WordPlayerAdvance.Line -> inp.map.lines to inp.map.lineIndexForWord(wordIndex)
        }
        if (ranges.isEmpty()) return null
        val nextIndex = current + 1
        return if (nextIndex >= ranges.size) null else ranges[nextIndex].startWordIndex
    }

    private fun finish() {
        stopPacing()
        _isPlaying.value = false
        _isFinished.value = true
        speechActive = false
        _finished.tryEmit(Unit)
    }

    // StateFlow only emits on change, so this is the single pointer writer.
    private fun setWordIndex(index: Int) {
        _currentWordIndex.value = index
    }
}

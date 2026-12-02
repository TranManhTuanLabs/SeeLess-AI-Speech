package com.seeless.ai.speech.reader

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// WordPlayer: one pointer, two drivers (timer / speech).
class WordPlayerTest {

    // Manual clock: the test emits ticks by hand.
    private class FakeClock : WordPlayerClock {
        private val _ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
        override val ticks: SharedFlow<Unit> = _ticks.asSharedFlow()
        val startIntervals = mutableListOf<Long>()
        var startCount = 0
        var stopCount = 0
        override fun start(intervalMs: Long) {
            startCount++
            startIntervals.add(intervalMs)
        }
        override fun stop() { stopCount++ }
        fun emitTick() { _ticks.tryEmit(Unit) }
    }

    // Manual speaker: utterances recorded, completion driven by the test.
    private class FakeSpeaker : WordPlayerSpeaker {
        val texts = mutableListOf<String>()
        val utteranceIds = mutableListOf<String>()
        var speakResult: Boolean = true
        private val pending = mutableListOf<CompletableDeferred<Boolean>>()
        private val _speechEnded = MutableSharedFlow<String>(extraBufferCapacity = 64)
        override val speechEnded: SharedFlow<String> = _speechEnded.asSharedFlow()
        private val _rangeStarts = MutableSharedFlow<RangeStart>(extraBufferCapacity = 64)
        override val rangeStarts: SharedFlow<RangeStart> = _rangeStarts.asSharedFlow()
        private var speaking = false
        override val isSpeaking: Boolean get() = speaking
        var stopCount = 0

        override suspend fun speak(
            text: String,
            languageTag: String?,
            speechRate: Float,
            utteranceId: String,
        ): Boolean {
            texts.add(text)
            utteranceIds.add(utteranceId)
            speaking = true
            val done = CompletableDeferred<Boolean>()
            pending.add(done)
            return try {
                done.await()
            } finally {
                speaking = false
            }
        }

        fun completeSpeak(index: Int, ok: Boolean = speakResult) {
            pending[index].complete(ok)
        }

        fun emitSpeechEnded(utteranceId: String) { _speechEnded.tryEmit(utteranceId) }
        fun emitRange(range: RangeStart) { _rangeStarts.tryEmit(range) }
        // Keep the defers so completeSpeak indexes speaks in call order.
        override fun stop() {
            stopCount++
            speaking = false
            pending.forEach { it.cancel() }
        }
    }

    private fun input(
        text: String = RsvpEngineTest.SAMPLE,
        chunkSize: Int = 1,
        advanceBy: WordPlayerAdvance = WordPlayerAdvance.Slide,
    ): WordPlayerInput {
        val paras = RsvpEngine.splitParagraphs(text)
        return WordPlayerInput(
            map = RsvpEngine.buildTokenMap(text, chunkSize),
            phrases = RsvpEngine.buildPhrases(paras),
            unitDelayForWord = { 100L },
            advanceBy = advanceBy,
            languageTag = "en",
        )
    }

    @Test
    fun `timer advances by slide and finishes`() = runTest {
        val clock = FakeClock()
        val player = DefaultWordPlayer(this, clock, FakeSpeaker())
        player.load(input())
        player.play()
        advanceUntilIdle()
        assertEquals(0, player.currentWordIndex.value)
        repeat(13) {
            clock.emitTick()
            advanceUntilIdle()
        }
        assertEquals(13, player.currentWordIndex.value)
        assertFalse(player.isFinished.value)
        clock.emitTick()
        advanceUntilIdle()
        assertTrue(player.isFinished.value)
        assertFalse(player.isPlaying.value)
        player.close()
    }

    @Test
    fun `speech advances by phrase and finishes`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        assertEquals(listOf("One two three."), speaker.texts)
        speaker.emitSpeechEnded(speaker.utteranceIds[0])
        speaker.completeSpeak(0)
        advanceUntilIdle()
        assertEquals(3, player.currentWordIndex.value)
        assertEquals(
            "Four five six seven eight nine ten eleven twelve thirteen fourteen.",
            speaker.texts[1],
        )
        speaker.emitSpeechEnded(speaker.utteranceIds[1])
        speaker.completeSpeak(1)
        advanceUntilIdle()
        assertTrue(player.isFinished.value)
        player.close()
    }

    @Test
    fun `pause keeps the word and resume re-speaks the phrase`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        assertEquals(1, speaker.texts.size)
        player.pause()
        advanceUntilIdle()
        assertEquals(0, player.currentWordIndex.value)
        assertTrue(speaker.stopCount > 0)
        player.play()
        advanceUntilIdle()
        assertEquals(2, speaker.texts.size)
        assertEquals("One two three.", speaker.texts[1])
        player.close()
    }

    @Test
    fun `seek moves the pointer and restarts pacing`() = runTest {
        val clock = FakeClock()
        val player = DefaultWordPlayer(this, clock, FakeSpeaker())
        player.load(input())
        player.play()
        advanceUntilIdle()
        clock.emitTick()
        advanceUntilIdle()
        assertEquals(1, player.currentWordIndex.value)
        val starts = clock.startCount
        player.seekToWord(10)
        advanceUntilIdle()
        assertEquals(10, player.currentWordIndex.value)
        assertTrue(clock.startCount > starts)
        player.close()
    }

    @Test
    fun `stale speechEnded after seek is ignored`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        val firstId = speaker.utteranceIds[0]
        player.seekToWord(5)
        advanceUntilIdle()
        assertEquals(5, player.currentWordIndex.value)
        speaker.emitSpeechEnded(firstId)
        advanceUntilIdle()
        assertEquals(5, player.currentWordIndex.value)
        player.close()
    }

    @Test
    fun `speech failure in slide mode retries the phrase then advances one phrase`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker().apply { speakResult = false }
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        assertEquals(listOf("One two three."), speaker.texts)
        val starts = clock.startCount
        // First failure: the same phrase is spoken again (retry), no timer.
        speaker.completeSpeak(0, ok = false)
        advanceUntilIdle()
        assertEquals(listOf("One two three.", "One two three."), speaker.texts)
        assertEquals(0, player.currentWordIndex.value)
        assertEquals(starts, clock.startCount)
        // Second failure: step exactly one phrase (word 3).
        speaker.completeSpeak(1, ok = false)
        advanceUntilIdle()
        assertEquals(3, player.currentWordIndex.value)
        assertEquals(
            "Four five six seven eight nine ten eleven twelve thirteen fourteen.",
            speaker.texts[2],
        )
        player.close()
    }

    @Test
    fun `speech failure in line mode retries the phrase then advances one phrase`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker().apply { speakResult = false }
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input(advanceBy = WordPlayerAdvance.Line))
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        assertEquals(listOf("One two three."), speaker.texts)
        // First failure: the same phrase is spoken again (retry).
        speaker.completeSpeak(0, ok = false)
        advanceUntilIdle()
        assertEquals(listOf("One two three.", "One two three."), speaker.texts)
        // Second failure: step exactly one phrase (word 3), never a line (word 12).
        speaker.completeSpeak(1, ok = false)
        advanceUntilIdle()
        assertEquals(3, player.currentWordIndex.value)
        assertEquals(
            "Four five six seven eight nine ten eleven twelve thirteen fourteen.",
            speaker.texts[2],
        )
        player.close()
    }

    @Test
    fun `failed speak after seek retries the phrase at the new pointer`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker().apply { speakResult = false }
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        player.seekToWord(5)
        advanceUntilIdle()
        assertEquals(
            "Four five six seven eight nine ten eleven twelve thirteen fourteen.",
            speaker.texts.last(),
        )
        // A stale stop killing this phrase must not move the pointer.
        speaker.completeSpeak(1, ok = false)
        advanceUntilIdle()
        assertEquals(5, player.currentWordIndex.value)
        assertEquals(3, speaker.texts.size)
        assertEquals(
            "Four five six seven eight nine ten eleven twelve thirteen fourteen.",
            speaker.texts.last(),
        )
        player.close()
    }

    @Test
    fun `speech chains three sentences with comma phrases`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(
            input(
                text = "One two three, four five. Six seven eight, nine ten. Eleven twelve thirteen.",
            ),
        )
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        assertEquals(listOf("One two three,"), speaker.texts)
        var guard = 0
        while (!player.isFinished.value && guard++ < 10) {
            val id = speaker.utteranceIds.last()
            speaker.emitSpeechEnded(id)
            speaker.completeSpeak(speaker.texts.size - 1)
            advanceUntilIdle()
        }
        assertEquals(
            listOf(
                "One two three,",
                "four five.",
                "Six seven eight,",
                "nine ten.",
                "Eleven twelve thirteen.",
            ),
            speaker.texts,
        )
        assertTrue(player.isFinished.value)
        player.close()
    }

    @Test
    fun `line advance mode moves by line`() = runTest {
        val clock = FakeClock()
        val player = DefaultWordPlayer(this, clock, FakeSpeaker())
        player.load(input(advanceBy = WordPlayerAdvance.Line))
        player.play()
        advanceUntilIdle()
        clock.emitTick()
        advanceUntilIdle()
        assertEquals(12, player.currentWordIndex.value)
        player.close()
    }

    @Test
    fun `setSpeechEnabled switches driver while playing`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.play()
        advanceUntilIdle()
        assertEquals(1, clock.startCount)
        assertTrue(speaker.texts.isEmpty())
        player.setSpeechEnabled(true)
        advanceUntilIdle()
        assertEquals(listOf("One two three."), speaker.texts)
        player.close()
    }

    @Test
    fun `play after finish restarts from word zero`() = runTest {
        val clock = FakeClock()
        val player = DefaultWordPlayer(this, clock, FakeSpeaker())
        player.load(input())
        player.play()
        advanceUntilIdle()
        repeat(14) {
            clock.emitTick()
            advanceUntilIdle()
        }
        assertTrue(player.isFinished.value)
        player.play()
        advanceUntilIdle()
        assertEquals(0, player.currentWordIndex.value)
        assertFalse(player.isFinished.value)
        assertTrue(player.isPlaying.value)
        player.close()
    }

    @Test
    fun `onRangeStart advances the word inside the phrase`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        val id = speaker.utteranceIds[0]
        // Phrase "One two three.": word starts at 0, 4, 8 in the phrase text.
        speaker.emitRange(RangeStart(id, 4, 7))
        advanceUntilIdle()
        assertEquals(1, player.currentWordIndex.value)
        speaker.emitRange(RangeStart(id, 8, 14))
        advanceUntilIdle()
        assertEquals(2, player.currentWordIndex.value)
        speaker.emitRange(RangeStart("stale-id", 0, 3))
        advanceUntilIdle()
        assertEquals(2, player.currentWordIndex.value)
        player.close()
    }

    @Test
    fun `no range in the first phrase latches to phrase mode`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        val firstId = speaker.utteranceIds[0]
        speaker.emitSpeechEnded(firstId)
        speaker.completeSpeak(0)
        advanceUntilIdle()
        assertEquals(3, player.currentWordIndex.value)
        val secondId = speaker.utteranceIds[1]
        speaker.emitRange(RangeStart(secondId, 4, 8))
        advanceUntilIdle()
        assertEquals(3, player.currentWordIndex.value)
        player.close()
    }

    @Test
    fun `next and previous sentence seek`() = runTest {
        val clock = FakeClock()
        val player = DefaultWordPlayer(this, clock, FakeSpeaker())
        player.load(input())
        player.seekToNextSentence()
        assertEquals(3, player.currentWordIndex.value)
        player.seekToNextSentence()
        assertEquals(3, player.currentWordIndex.value)
        player.seekToWord(5)
        player.seekToPreviousSentence()
        assertEquals(3, player.currentWordIndex.value)
        player.seekToWord(4)
        player.seekToPreviousSentence()
        assertEquals(0, player.currentWordIndex.value)
        player.close()
    }

    @Test
    fun `speechStarting fires once per play session across phrases`() = runTest {
        val clock = FakeClock()
        val speaker = FakeSpeaker()
        val player = DefaultWordPlayer(this, clock, speaker)
        var starts = 0
        val job = launch { player.speechStarting.collect { starts++ } }
        player.load(input())
        player.setSpeechEnabled(true)
        player.play()
        advanceUntilIdle()
        assertEquals(1, starts)
        assertEquals(1, speaker.texts.size)
        // First phrase ends: the next phrase speaks without a new start —
        // a stop per phrase would race the next utterance and stall Lite.
        speaker.emitSpeechEnded(speaker.utteranceIds[0])
        speaker.completeSpeak(0)
        advanceUntilIdle()
        assertEquals(2, speaker.texts.size)
        assertEquals(1, starts)
        // Pause + play again is a new session: it emits again.
        player.pause()
        player.play()
        advanceUntilIdle()
        assertEquals(2, starts)
        job.cancel()
        player.close()
    }

    @Test
    fun `wpm maps to speech rate clamped to provider range`() {
        assertEquals(1.0f, ReaderViewModel.speechRateFor(150), 0.001f)
        assertEquals(3.0f, ReaderViewModel.speechRateFor(500), 0.001f)
        assertEquals(0.333f, ReaderViewModel.speechRateFor(50), 0.001f)
    }
}

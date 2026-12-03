package com.seeless.ai.speech.reader

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Pumping: the ViewModel runs on backgroundScope, whose tasks
// advanceUntilIdle() deliberately skips (it only runs foreground
// events) — uiState would stay frozen at its initial value. Use
// runCurrent() for immediate propagation and advanceTimeBy() to
// also move the ticker's virtual clock while playing.
class ReaderViewModelTest {

    // Silent speaker: never speaks (timer pacing only).
    private class SilentSpeaker : WordPlayerSpeaker {
        override val speechEnded: SharedFlow<String> =
            MutableSharedFlow<String>(extraBufferCapacity = 64).asSharedFlow()
        override val rangeStarts: SharedFlow<RangeStart> =
            MutableSharedFlow<RangeStart>(extraBufferCapacity = 64).asSharedFlow()
        override val isSpeaking: Boolean get() = false
        override suspend fun speak(
            text: String,
            languageTag: String?,
            speechRate: Float,
            utteranceId: String,
        ): Boolean = true

        override fun stop() {}
    }

    @Test
    fun `around text shows by default`() = runTest {
        val vm = ReaderViewModel(backgroundScope, SilentSpeaker())
        runCurrent()
        assertTrue(vm.settings.value.showContext)
        assertTrue(vm.uiState.value.showContext)
    }

    @Test
    fun `context size ratio defaults to Mac 40 percent`() = runTest {
        val vm = ReaderViewModel(backgroundScope, SilentSpeaker())
        runCurrent()
        assertEquals(0.40f, vm.settings.value.contextSizeRatio, 0.001f)
        assertEquals(0.40f, vm.uiState.value.contextSizeRatio, 0.001f)
    }

    @Test
    fun `setContextSizeRatio updates settings and clamps to Mac options range`() = runTest {
        val vm = ReaderViewModel(backgroundScope, SilentSpeaker())
        runCurrent()
        vm.setContextSizeRatio(0.60f)
        runCurrent()
        assertEquals(0.60f, vm.settings.value.contextSizeRatio, 0.001f)
        assertEquals(0.60f, vm.uiState.value.contextSizeRatio, 0.001f)
        vm.setContextSizeRatio(2.0f)
        assertEquals(1.0f, vm.settings.value.contextSizeRatio, 0.001f)
        vm.setContextSizeRatio(0.05f)
        assertEquals(0.25f, vm.settings.value.contextSizeRatio, 0.001f)
    }

    @Test
    fun `elapsed seconds freeze at finish, reset on replay and reload`() = runTest {
        var fakeNow = 1_000L
        val vm = ReaderViewModel(backgroundScope, SilentSpeaker(), wallClock = { fakeNow })
        vm.loadText("one two", null)
        runCurrent()
        assertEquals(null, vm.uiState.value.elapsedSeconds)
        vm.play()
        // 64 wall-clock seconds pass while the 2-word read plays out.
        fakeNow = 65_000L
        advanceTimeBy(10_000)
        runCurrent()
        assertTrue(vm.uiState.value.isFinished)
        assertEquals(64L, vm.uiState.value.elapsedSeconds)
        // Replay starts a fresh read (new clock, no old elapsed).
        fakeNow = 200_000L
        vm.play()
        advanceTimeBy(10_000)
        runCurrent()
        assertTrue(vm.uiState.value.isFinished)
        assertEquals(0L, vm.uiState.value.elapsedSeconds)
        // Reload clears the finished state entirely.
        vm.loadText("three four", null)
        runCurrent()
        assertEquals(null, vm.uiState.value.elapsedSeconds)
    }

    @Test
    fun `loadText exposes current text and bumps generation`() = runTest {
        // The Lite re-show timer + bubble same-text rule read these:
        // generation guards a stale re-show, currentText decides
        // whether a bubble tap resumes the paused passage or reloads.
        val vm = ReaderViewModel(backgroundScope, SilentSpeaker())
        assertEquals("", vm.currentText)
        assertEquals(0, vm.textGeneration)
        vm.loadText("one two", null)
        assertEquals("one two", vm.currentText)
        assertEquals(1, vm.textGeneration)
        vm.loadText("three four", null)
        assertEquals("three four", vm.currentText)
        assertEquals(2, vm.textGeneration)
    }
}

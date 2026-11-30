package com.seeless.ai.speech.overlay

import com.seeless.ai.speech.core.SpeechSessionState
import org.junit.Assert.assertEquals
import org.junit.Test

class BubbleAffordanceMapperTest {
    @Test
    fun m1_idle_noText_stillReadyForCapture() {
        // M1: primary Bubble remains available for Capture Clipboard Now
        val a = BubbleAffordanceMapper.map(false, SpeechSessionState.Idle)
        assertEquals(BubbleAffordance.ReadySpeak, a)
        assertEquals(BubbleUiState.EdgeIdle, BubbleAffordanceMapper.uiStateFor(a))
    }

    @Test
    fun readyText_isEdgeIdle() {
        val a = BubbleAffordanceMapper.map(true, SpeechSessionState.Completed)
        assertEquals(BubbleAffordance.ReadySpeak, a)
        assertEquals(BubbleUiState.EdgeIdle, BubbleAffordanceMapper.uiStateFor(a))
    }

    @Test
    fun playing_isActive_dockedInvariant() {
        val a = BubbleAffordanceMapper.map(true, SpeechSessionState.Playing)
        assertEquals(BubbleAffordance.Playing, a)
        assertEquals(BubbleUiState.Active, BubbleAffordanceMapper.uiStateFor(a))
    }

    @Test
    fun paused_isActive_dockedInvariant() {
        val a = BubbleAffordanceMapper.map(true, SpeechSessionState.Paused)
        assertEquals(BubbleAffordance.Paused, a)
        assertEquals(BubbleUiState.Active, BubbleAffordanceMapper.uiStateFor(a))
    }
}

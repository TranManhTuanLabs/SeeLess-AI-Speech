package com.seeless.ai.speech.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechSessionStateTest {

    @Test
    fun isActivePlayback_forPreparingPlayingPaused() {
        assertTrue(SpeechSessionState.Preparing.isActivePlayback())
        assertTrue(SpeechSessionState.Playing.isActivePlayback())
        assertTrue(SpeechSessionState.Paused.isActivePlayback())
        assertFalse(SpeechSessionState.Idle.isActivePlayback())
        assertFalse(SpeechSessionState.Completed.isActivePlayback())
        assertFalse(SpeechSessionState.Stopped.isActivePlayback())
        assertFalse(SpeechSessionState.Error.isActivePlayback())
    }

    @Test
    fun canReplayFromUi_afterTerminalOrIdle() {
        assertTrue(SpeechSessionState.Completed.canReplayFromUi())
        assertTrue(SpeechSessionState.Stopped.canReplayFromUi())
        assertTrue(SpeechSessionState.Idle.canReplayFromUi())
        assertTrue(SpeechSessionState.Error.canReplayFromUi())
        assertFalse(SpeechSessionState.Playing.canReplayFromUi())
        assertFalse(SpeechSessionState.Paused.canReplayFromUi())
    }
}

package com.seeless.ai.speech.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleReadyTimeoutTest {

    @Test
    fun timer_runs_only_in_idle_ready_window() {
        assertTrue(
            IdleReadyTimeoutPolicy.shouldRunTimer(
                hasUsableActiveText = true,
                speech = SpeechSessionState.Completed,
                bubbleVisible = true,
            )
        )
        assertTrue(
            IdleReadyTimeoutPolicy.shouldRunTimer(
                hasUsableActiveText = true,
                speech = SpeechSessionState.Idle,
                bubbleVisible = true,
            )
        )
        assertFalse(
            IdleReadyTimeoutPolicy.shouldRunTimer(
                hasUsableActiveText = true,
                speech = SpeechSessionState.Playing,
                bubbleVisible = true,
            )
        )
        assertFalse(
            IdleReadyTimeoutPolicy.shouldRunTimer(
                hasUsableActiveText = true,
                speech = SpeechSessionState.Paused,
                bubbleVisible = true,
            )
        )
        assertFalse(
            IdleReadyTimeoutPolicy.shouldRunTimer(
                hasUsableActiveText = true,
                speech = SpeechSessionState.Completed,
                bubbleVisible = false,
            )
        )
        assertFalse(
            IdleReadyTimeoutPolicy.shouldRunTimer(
                hasUsableActiveText = false,
                speech = SpeechSessionState.Completed,
                bubbleVisible = true,
            )
        )
    }

    @Test
    fun tracker_expires_after_timeout() {
        var now = 1_000L
        val tracker = IdleReadyTimeoutTracker(timeoutMs = 100L, nowMs = { now })
        tracker.onEnterOrResetIdleReady()
        assertFalse(tracker.isExpired())
        now = 1_050L
        assertFalse(tracker.isExpired())
        now = 1_100L
        assertTrue(tracker.isExpired())
        tracker.onInteraction()
        assertFalse(tracker.isExpired())
        now = 1_250L
        assertTrue(tracker.isExpired())
        tracker.suspend()
        assertFalse(tracker.isExpired())
    }
}

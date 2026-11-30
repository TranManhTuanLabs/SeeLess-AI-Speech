package com.seeless.ai.speech.core

/**
 * 8-minute Idle / Ready inactivity timeout rules (product lock).
 *
 * - Timer starts on entering Idle/Ready (speech completed, ActiveText still usable)
 * - Resets on user interaction with the Bubble
 * - Suspended while Playing / Paused (and Preparing)
 * - On fire: hide Bubble; ActiveText may be released
 *
 * See STATE_MACHINE/SMART_BUBBLE_STATE.md
 */
object IdleReadyTimeoutPolicy {
    const val TIMEOUT_MS: Long = 8 * 60 * 1000L

    /**
     * M1: Bubble is the primary explicit capture entry.
     * Auto-hide after Idle/Ready would remove the entry point before the user acts.
     * Set true to restore product 8-minute rule (future contextual lifecycle).
     */
    const val ENABLED: Boolean = false

    fun shouldRunTimer(
        hasUsableActiveText: Boolean,
        speech: SpeechSessionState,
        bubbleVisible: Boolean,
    ): Boolean {
        if (!ENABLED) return false
        if (!bubbleVisible) return false
        if (!hasUsableActiveText) return false
        // Suspended during active playback
        if (speech.isActivePlayback()) return false
        // Idle/Ready window: completed, stopped, idle, or error with text still present for replay
        return speech == SpeechSessionState.Completed ||
            speech == SpeechSessionState.Stopped ||
            speech == SpeechSessionState.Idle ||
            speech == SpeechSessionState.Error
    }
}

/**
 * Clock-driven helper; pure logic + injectable time for tests.
 */
class IdleReadyTimeoutTracker(
    private val timeoutMs: Long = IdleReadyTimeoutPolicy.TIMEOUT_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    private var deadlineMs: Long? = null

    fun clear() {
        deadlineMs = null
    }

    fun onEnterOrResetIdleReady() {
        deadlineMs = nowMs() + timeoutMs
    }

    fun onInteraction() {
        if (deadlineMs != null) {
            deadlineMs = nowMs() + timeoutMs
        }
    }

    fun suspend() {
        deadlineMs = null
    }

    fun isExpired(): Boolean {
        val d = deadlineMs ?: return false
        return nowMs() >= d
    }

    fun remainingMs(): Long? {
        val d = deadlineMs ?: return null
        return (d - nowMs()).coerceAtLeast(0L)
    }

    val isArmed: Boolean get() = deadlineMs != null
}

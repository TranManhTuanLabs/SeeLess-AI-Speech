package com.seeless.ai.speech.core

/**
 * Domain context the Bubble reacts to — not UI state.
 * Formal Bubble UI states live in STATE_MACHINE/SMART_BUBBLE_STATE.md and :overlay later.
 *
 * Feature ON ≠ context present ≠ Bubble visible.
 */
data class BubbleContext(
    val activeText: ActiveText?,
    val speechState: SpeechSessionState = SpeechSessionState.Idle,
) {
    val hasSpeakableText: Boolean get() = activeText?.isUsable == true
}

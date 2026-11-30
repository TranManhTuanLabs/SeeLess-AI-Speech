package com.seeless.ai.speech.overlay

import com.seeless.ai.speech.core.SpeechSessionState

/**
 * Domain → Smart Sidebar presentation.
 *
 * Product: Playing/Paused → presentation MUST be Docked (impl: Active).
 * Ready / idle / available for capture → Floating (impl: EdgeIdle).
 *
 * M1 simplified: when Smart Bubble is enabled, EdgeIdle may show even without
 * ActiveText so the user can invoke Capture Clipboard Now from another app.
 * M2 may tighten visibility to contextual-only.
 */
object BubbleAffordanceMapper {
    fun map(hasUsableActiveText: Boolean, speech: SpeechSessionState): BubbleAffordance {
        if (speech == SpeechSessionState.Playing || speech == SpeechSessionState.Preparing) {
            return BubbleAffordance.Playing
        }
        if (speech == SpeechSessionState.Paused) {
            return BubbleAffordance.Paused
        }
        // Idle / Ready / Stopped / Completed / Error — capture surface available
        return if (hasUsableActiveText) BubbleAffordance.ReadySpeak else BubbleAffordance.ReadySpeak
    }

    /**
     * @param m1AlwaysAvailable when true, show EdgeIdle even if affordance is None
     * (M1 simplified lifecycle).
     */
    fun uiStateFor(affordance: BubbleAffordance): BubbleUiState = when (affordance) {
        BubbleAffordance.Playing, BubbleAffordance.Paused -> BubbleUiState.Active // Docked
        BubbleAffordance.ReadySpeak -> BubbleUiState.EdgeIdle // Floating
        BubbleAffordance.None -> BubbleUiState.Hidden
    }
}

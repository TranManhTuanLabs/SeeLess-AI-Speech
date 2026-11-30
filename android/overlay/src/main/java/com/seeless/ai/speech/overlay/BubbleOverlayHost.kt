package com.seeless.ai.speech.overlay

/**
 * Platform overlay surface. Implementation uses WindowManager.
 */
interface BubbleOverlayHost {
    fun canDrawOverlays(): Boolean
    fun show(uiState: BubbleUiState, affordance: BubbleAffordance)
    fun hide()
}

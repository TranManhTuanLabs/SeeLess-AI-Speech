package com.seeless.ai.speech.overlay

/**
 * Presentation states for Smart Sidebar / Smart Bubble.
 *
 * Product canonical names (docs): Hidden | Appearing | Floating | Expanded | Docked
 * Implementation mapping (M1):
 * - Hidden    → Hidden
 * - EdgeIdle  → Floating / Idle-Ready edge tab (half-retract)
 * - Active    → Docked while Playing or Paused (full on-edge)
 * - Expanded  → Expanded (menu)
 *
 * Deprecated Docked/Floating kept for binary compatibility only.
 */
enum class BubbleUiState {
    Hidden,
    /** Product: Floating (ready) — half-retracted edge tab */
    EdgeIdle,
    /** Product: Docked while Playing/Paused — full edge tab */
    Active,
    Expanded,
    @Deprecated("Use Active for docked-while-playing; EdgeIdle for ready")
    Docked,
    @Deprecated("Use EdgeIdle")
    Floating,
}

enum class BubbleAffordance {
    None,
    ReadySpeak,
    Playing,
    Paused,
}

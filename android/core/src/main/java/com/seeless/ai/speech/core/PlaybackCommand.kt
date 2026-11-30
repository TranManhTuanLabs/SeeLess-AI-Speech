package com.seeless.ai.speech.core

/**
 * Commands that UI surfaces (Bubble, Speak screen, system media) may request.
 * PlaybackController is the only owner that executes them against a provider.
 *
 * Smart Bubble sends commands — it does not own playback.
 */
sealed class PlaybackCommand {
    data class Play(val text: String, val activeTextId: String? = null) : PlaybackCommand()
    data object Pause : PlaybackCommand()
    data object Resume : PlaybackCommand()
    data object Stop : PlaybackCommand()
    /** Replay current ActiveText if still available — starts a new speak path */
    data object Replay : PlaybackCommand()
}

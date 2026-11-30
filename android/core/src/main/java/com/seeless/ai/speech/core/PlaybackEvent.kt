package com.seeless.ai.speech.core

/**
 * Events emitted by playback orchestration for observers (UI, analytics, MediaSession bridge later).
 */
sealed class PlaybackEvent {
    data class StateChanged(val state: SpeechSessionState) : PlaybackEvent()
    data class Started(val sessionId: String) : PlaybackEvent()
    data class Completed(val sessionId: String) : PlaybackEvent()
    data class Failed(val sessionId: String?, val error: DomainError) : PlaybackEvent()
}

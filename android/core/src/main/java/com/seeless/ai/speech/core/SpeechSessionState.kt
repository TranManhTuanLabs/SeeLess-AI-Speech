package com.seeless.ai.speech.core

/**
 * Speech session lifecycle — independent of Smart Bubble UI state.
 *
 * Bubble Hidden ≠ session Stopped.
 * See STATE_MACHINE/SPEECH_SESSION_STATE.md
 */
enum class SpeechSessionState {
    Idle,
    Preparing,
    Playing,
    Paused,
    Completed,
    Stopped,
    Error,
}

fun SpeechSessionState.isActivePlayback(): Boolean =
    this == SpeechSessionState.Preparing ||
        this == SpeechSessionState.Playing ||
        this == SpeechSessionState.Paused

fun SpeechSessionState.canReplayFromUi(): Boolean =
    this == SpeechSessionState.Completed ||
        this == SpeechSessionState.Stopped ||
        this == SpeechSessionState.Idle ||
        this == SpeechSessionState.Error

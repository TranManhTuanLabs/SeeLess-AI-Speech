package com.seeless.ai.speech.core

/**
 * One speech session bound to an ActiveText snapshot.
 * Replay typically starts a new session path on remaining ActiveText
 * (not "resume an old completed session object" by default).
 */
data class SpeechSession(
    val id: String,
    val activeText: ActiveText,
    val state: SpeechSessionState = SpeechSessionState.Idle,
    val lastError: DomainError? = null,
) {
    val text: String get() = activeText.value
}

fun newSpeechSessionId(): String =
    "ss-${System.nanoTime().toString(16)}"

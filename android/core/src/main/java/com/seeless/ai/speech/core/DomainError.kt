package com.seeless.ai.speech.core

/**
 * Domain-level errors. Not Android exception types.
 * Map platform failures into these at the boundary.
 */
sealed class DomainError {
    abstract val message: String

    data class EmptyText(
        override val message: String = "No usable text to speak",
    ) : DomainError()

    data class CaptureFailed(
        override val message: String,
        val source: CaptureSource = CaptureSource.Unknown,
    ) : DomainError()

    data class ProviderUnavailable(
        override val message: String = "Speech provider unavailable",
        val providerId: String? = null,
    ) : DomainError()

    data class ProviderFailed(
        override val message: String,
        val providerId: String? = null,
        val causeMessage: String? = null,
    ) : DomainError()

    data class PlaybackFailed(
        override val message: String,
        val causeMessage: String? = null,
    ) : DomainError()

    data class InvalidState(
        override val message: String,
    ) : DomainError()

    data class Unknown(
        override val message: String,
        val causeMessage: String? = null,
    ) : DomainError()
}

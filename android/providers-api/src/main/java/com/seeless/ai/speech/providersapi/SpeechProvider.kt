package com.seeless.ai.speech.providersapi

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult

/**
 * Voice synthesis only. Not an AI abstraction.
 *
 * SpeechProvider = synthesis
 * AI Provider    = text intelligence (optional, later phase)
 * PlaybackController = session orchestration
 *
 * See CONTRACTS/SPEECH_PROVIDER.md
 */
interface SpeechProvider {
    val id: String
    val displayName: String

    fun capabilities(): ProviderCapabilities
    fun status(): ProviderStatus

    /** True when the provider can accept speak requests now. */
    fun isAvailable(): Boolean = status() is ProviderStatus.Ready

    /**
     * Synthesize [text]. Implementations report progress via [listener] when provided.
     * Does not own application-wide queueing or MediaSession.
     */
    suspend fun speak(
        text: String,
        options: SpeakOptions = SpeakOptions(),
        listener: SpeakListener? = null,
    ): DomainResult<Unit>

    fun stop()

    /** Optional; return empty list if not supported yet. */
    suspend fun listVoices(): List<VoiceInfo> = emptyList()
}

interface SpeakListener {
    fun onStart() {}
    fun onDone() {}
    fun onError(error: DomainError) {}
    fun onRangeStart(start: Int, end: Int) {}
    /** Utterance stopped before it ended (tts.stop): not onDone/onError. */
    fun onStop() {}
}

data class SpeakOptions(
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val voiceId: String? = null,
    val languageTag: String? = null,
)

data class VoiceInfo(
    val id: String,
    val name: String,
    val languageTag: String,
    val quality: VoiceQuality = VoiceQuality.Unknown,
)

enum class VoiceQuality {
    Low,
    Normal,
    High,
    VeryHigh,
    Unknown,
}

data class ProviderCapabilities(
    val offline: Boolean = true,
    val supportsRate: Boolean = true,
    val supportsPitch: Boolean = false,
    val supportsVoiceListing: Boolean = false,
    val supportsBilingualDirect: Boolean = false,
    val languages: Set<String> = emptySet(),
)

sealed class ProviderStatus {
    data object Ready : ProviderStatus()
    data object Initializing : ProviderStatus()
    data class Unavailable(val reason: String) : ProviderStatus()
    data class Failed(val error: DomainError) : ProviderStatus()
}

sealed class ProviderError {
    data class InitFailed(val message: String) : ProviderError()
    data class SpeakFailed(val message: String) : ProviderError()
    data class NotAvailable(val message: String) : ProviderError()
}

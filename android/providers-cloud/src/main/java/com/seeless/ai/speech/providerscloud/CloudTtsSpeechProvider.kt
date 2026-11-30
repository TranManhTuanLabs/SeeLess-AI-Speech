package com.seeless.ai.speech.providerscloud

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.providersapi.ProviderCapabilities
import com.seeless.ai.speech.providersapi.ProviderStatus
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider

/**
 * Optional cloud TTS stub. Must not be required for basic speech.
 */
class CloudTtsSpeechProvider(
    override val id: String = "cloud-tts",
    override val displayName: String = "Cloud TTS (optional)",
    private val configured: Boolean = false,
) : SpeechProvider {
    override fun capabilities() = ProviderCapabilities(
        offline = false,
        supportsRate = true,
        supportsPitch = true,
        supportsVoiceListing = true,
        languages = setOf("en", "vi"),
    )
    override fun status() =
        if (configured) ProviderStatus.Ready
        else ProviderStatus.Unavailable("Cloud TTS not configured")
    override fun isAvailable() = configured
    override suspend fun speak(text: String, options: SpeakOptions, listener: SpeakListener?): DomainResult<Unit> {
        val err = DomainError.ProviderUnavailable(message = "Cloud TTS not configured", providerId = id)
        listener?.onError(err)
        return DomainResult.Err(err)
    }
    override fun stop() = Unit
}

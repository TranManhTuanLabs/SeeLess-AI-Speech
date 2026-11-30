package com.seeless.ai.speech.providerslocal

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.providersapi.ProviderCapabilities
import com.seeless.ai.speech.providersapi.ProviderStatus
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider

/**
 * Placeholder for Sherpa-ONNX / Hayai-class offline engines.
 * Registered in resolver but Unavailable until a concrete engine is integrated.
 */
class LocalOfflineSpeechProvider(
    override val id: String = "local-offline",
    override val displayName: String = "Local Offline (future)",
) : SpeechProvider {
    override fun capabilities() = ProviderCapabilities(
        offline = true,
        supportsRate = true,
        supportsPitch = false,
        supportsVoiceListing = false,
        languages = setOf("en", "vi"),
    )
    override fun status() = ProviderStatus.Unavailable("Local offline engine not bundled in this build")
    override fun isAvailable() = false
    override suspend fun speak(text: String, options: SpeakOptions, listener: SpeakListener?): DomainResult<Unit> {
        val err = DomainError.ProviderUnavailable(message = "Local offline not implemented", providerId = id)
        listener?.onError(err)
        return DomainResult.Err(err)
    }
    override fun stop() = Unit
}

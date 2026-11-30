package com.seeless.ai.speech.playback

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.providersapi.ProviderCapabilities
import com.seeless.ai.speech.providersapi.ProviderStatus
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider

class FakeSpeechProvider(
    private var available: Boolean = true,
    private var failSpeak: Boolean = false,
    private var autoComplete: Boolean = true,
) : SpeechProvider {
    override val id: String = "fake"
    override val displayName: String = "Fake"

    var speakCount = 0
    var stopCount = 0
    var lastText: String? = null

    override fun capabilities() = ProviderCapabilities(offline = true)
    override fun status() =
        if (available) ProviderStatus.Ready else ProviderStatus.Unavailable("off")
    override fun isAvailable() = available

    fun setAvailable(value: Boolean) {
        available = value
    }

    fun setFailSpeak(value: Boolean) {
        failSpeak = value
    }

    override suspend fun speak(
        text: String,
        options: SpeakOptions,
        listener: SpeakListener?,
    ): DomainResult<Unit> {
        speakCount++
        lastText = text
        if (!available) {
            val err = DomainError.ProviderUnavailable(providerId = id)
            listener?.onError(err)
            return DomainResult.Err(err)
        }
        if (failSpeak) {
            val err = DomainError.ProviderFailed("forced failure", providerId = id)
            listener?.onError(err)
            return DomainResult.Err(err)
        }
        listener?.onStart()
        if (autoComplete) listener?.onDone()
        return DomainResult.Ok(Unit)
    }

    override fun stop() {
        stopCount++
    }
}

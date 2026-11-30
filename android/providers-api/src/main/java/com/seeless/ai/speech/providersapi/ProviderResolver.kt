package com.seeless.ai.speech.providersapi

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult

/**
 * Centralized provider selection + fallback.
 * UI must not embed provider-specific branching.
 *
 * Phase 3 — Speech Provider Ecosystem
 */
interface ProviderResolver {
    /** Preferred provider if available, else first ready fallback. */
    fun resolve(preferredId: String? = null): SpeechProvider?

    fun availableProviders(): List<SpeechProvider>

    /** All registered providers, including unavailable (for UI / diagnostics). */
    fun registeredProviders(): List<SpeechProvider> = availableProviders()

    fun findById(id: String): SpeechProvider? = null

    fun register(provider: SpeechProvider)

    fun preferredId(): String?
    fun setPreferredId(id: String?)
}

class DefaultProviderResolver(
    initial: List<SpeechProvider> = emptyList(),
    private var preferred: String? = null,
) : ProviderResolver {

    private val providers = linkedMapOf<String, SpeechProvider>()

    init {
        initial.forEach { register(it) }
    }

    override fun register(provider: SpeechProvider) {
        providers[provider.id] = provider
    }

    override fun preferredId(): String? = preferred

    override fun setPreferredId(id: String?) {
        preferred = id
    }

    override fun availableProviders(): List<SpeechProvider> =
        providers.values.filter { it.isAvailable() }

    override fun registeredProviders(): List<SpeechProvider> =
        providers.values.toList()

    override fun findById(id: String): SpeechProvider? = providers[id]

    override fun resolve(preferredId: String?): SpeechProvider? {
        val want = preferredId ?: preferred
        if (want != null) {
            providers[want]?.takeIf { it.isAvailable() }?.let { return it }
        }
        // Fallback order: registration order among available
        return providers.values.firstOrNull { it.isAvailable() }
            ?: providers.values.firstOrNull()
    }
}

/**
 * SpeechProvider that tries primary then fallbacks on speak failure / unavailability.
 * Does not leak into UI layer.
 */
class FallbackSpeechProvider(
    private val resolver: ProviderResolver,
    private val primaryId: String? = null,
) : SpeechProvider {
    override val id: String = "resolver-fallback"
    override val displayName: String = "Auto (with fallback)"

    private fun primary(): SpeechProvider? = resolver.resolve(primaryId)

    override fun capabilities(): ProviderCapabilities =
        primary()?.capabilities() ?: ProviderCapabilities()

    override fun status(): ProviderStatus {
        val p = primary() ?: return ProviderStatus.Unavailable("No providers registered")
        return p.status()
    }

    override fun isAvailable(): Boolean = resolver.resolve(primaryId)?.isAvailable() == true

    override suspend fun speak(
        text: String,
        options: SpeakOptions,
        listener: SpeakListener?,
    ): DomainResult<Unit> {
        val ordered = buildList {
            resolver.resolve(primaryId)?.let { add(it) }
            resolver.availableProviders().forEach { if (it.id != primaryId) add(it) }
        }.distinctBy { it.id }

        if (ordered.isEmpty()) {
            val err = DomainError.ProviderUnavailable(message = "No speech provider available")
            listener?.onError(err)
            return DomainResult.Err(err)
        }

        var lastErr: DomainError = DomainError.ProviderUnavailable("All providers failed")
        for (provider in ordered) {
            if (!provider.isAvailable()) continue
            val result = provider.speak(text, options, listener)
            if (result is DomainResult.Ok) return result
            lastErr = (result as DomainResult.Err).error
        }
        return DomainResult.Err(lastErr)
    }

    override fun stop() {
        resolver.availableProviders().forEach { runCatching { it.stop() } }
        resolver.resolve(primaryId)?.stop()
    }

    override suspend fun listVoices(): List<VoiceInfo> =
        primary()?.listVoices() ?: emptyList()
}

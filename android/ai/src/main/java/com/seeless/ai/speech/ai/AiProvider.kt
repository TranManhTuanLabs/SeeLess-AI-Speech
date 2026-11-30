package com.seeless.ai.speech.ai

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult

/**
 * Text intelligence only — returns text, never audio.
 * AI is optional and not required for Capture → Speak.
 */
interface AiProvider {
    val id: String
    val displayName: String
    fun isConfigured(): Boolean

    suspend fun translate(text: String, targetLanguageTag: String): DomainResult<String>
    suspend fun summarize(text: String): DomainResult<String>
    suspend fun explain(text: String): DomainResult<String>
}

data class AiConfig(
    val providerId: String = "http-openai-compatible",
    val apiKey: String = "",
    val model: String = "",
    val baseUrl: String = "",
)

/**
 * On-device placeholder transforms (no network). Used when API not configured
 * so pipeline AI → text → Speech can be exercised without keys.
 * Not production-quality translation.
 */
class PassthroughAiProvider : AiProvider {
    override val id = "passthrough"
    override val displayName = "Passthrough (dev)"
    override fun isConfigured() = true

    override suspend fun translate(text: String, targetLanguageTag: String) =
        DomainResult.Ok("[$targetLanguageTag] $text")

    override suspend fun summarize(text: String): DomainResult<String> {
        val s = text.trim()
        if (s.isEmpty()) return DomainResult.Err(DomainError.EmptyText())
        val summary = if (s.length <= 160) s else s.take(157) + "..."
        return DomainResult.Ok(summary)
    }

    override suspend fun explain(text: String): DomainResult<String> {
        if (text.isBlank()) return DomainResult.Err(DomainError.EmptyText())
        return DomainResult.Ok("Explanation: $text")
    }
}

/**
 * HTTP OpenAI-compatible stub — requires API key; fails closed without it.
 * Does not hardcode secrets.
 */
class HttpOpenAiCompatibleAiProvider(
    private val configProvider: () -> AiConfig,
) : AiProvider {
    override val id = "http-openai-compatible"
    override val displayName = "OpenAI-compatible API"

    override fun isConfigured(): Boolean = configProvider().apiKey.isNotBlank()

    override suspend fun translate(text: String, targetLanguageTag: String) =
        complete("Translate to $targetLanguageTag:" + "\n" + text)

    override suspend fun summarize(text: String) =
        complete("Summarize:" + "\n" + text)

    override suspend fun explain(text: String) =
        complete("Explain simply:" + "\n" + text)

    private suspend fun complete(prompt: String): DomainResult<String> {
        val cfg = configProvider()
        if (cfg.apiKey.isBlank()) {
            return DomainResult.Err(
                DomainError.Unknown("AI API key not configured")
            )
        }
        // Network call deferred: without embedding a full HTTP client stack here,
        // return explicit not-implemented for real remote until client is chosen.
        return DomainResult.Err(
            DomainError.Unknown(
                "Remote AI HTTP client not enabled in this build; configure key and enable client, or use passthrough provider"
            )
        )
    }
}

class AiRepository(
    private var provider: AiProvider,
) {
    fun current(): AiProvider = provider
    fun setProvider(p: AiProvider) { provider = p }

    suspend fun translateThenText(text: String, lang: String) = provider.translate(text, lang)
    suspend fun summarizeThenText(text: String) = provider.summarize(text)
    suspend fun explainThenText(text: String) = provider.explain(text)
}

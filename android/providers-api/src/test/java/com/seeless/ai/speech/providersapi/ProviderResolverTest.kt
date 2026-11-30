package com.seeless.ai.speech.providersapi

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class StubProvider(
    override val id: String,
    override val displayName: String = id,
    private val available: Boolean,
    private val fail: Boolean = false,
) : SpeechProvider {
    var speakCount = 0
    override fun capabilities() = ProviderCapabilities()
    override fun status() = if (available) ProviderStatus.Ready else ProviderStatus.Unavailable("off")
    override fun isAvailable() = available
    override suspend fun speak(text: String, options: SpeakOptions, listener: SpeakListener?): DomainResult<Unit> {
        speakCount++
        if (!available || fail) {
            val e = DomainError.ProviderFailed("fail", providerId = id)
            listener?.onError(e)
            return DomainResult.Err(e)
        }
        listener?.onStart(); listener?.onDone()
        return DomainResult.Ok(Unit)
    }
    override fun stop() = Unit
}

class ProviderResolverTest {
    @Test
    fun resolve_prefersPreferredWhenAvailable() {
        val a = StubProvider("a", available = true)
        val b = StubProvider("b", available = true)
        val r = DefaultProviderResolver(listOf(a, b), preferred = "b")
        assertEquals("b", r.resolve()?.id)
    }

    @Test
    fun resolve_fallsBackWhenPreferredUnavailable() {
        val a = StubProvider("a", available = true)
        val b = StubProvider("b", available = false)
        val r = DefaultProviderResolver(listOf(a, b), preferred = "b")
        assertEquals("a", r.resolve()?.id)
    }

    @Test
    fun fallbackProvider_triesNextOnFailure() = runBlocking {
        val a = StubProvider("a", available = true, fail = true)
        val b = StubProvider("b", available = true, fail = false)
        val r = DefaultProviderResolver(listOf(a, b), preferred = "a")
        val fb = FallbackSpeechProvider(r, primaryId = "a")
        val result = fb.speak("hi")
        assertTrue(result.isOk)
        assertEquals(1, a.speakCount)
        assertEquals(1, b.speakCount)
    }
}

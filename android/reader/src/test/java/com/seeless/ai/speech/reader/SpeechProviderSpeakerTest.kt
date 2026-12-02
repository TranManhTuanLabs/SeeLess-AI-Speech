package com.seeless.ai.speech.reader

import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.providersapi.ProviderCapabilities
import com.seeless.ai.speech.providersapi.ProviderStatus
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// SpeechProviderSpeaker: one phrase per utterance; cancelling a speak must
// not stop the provider again (stopSpeech already did before cancelling).
class SpeechProviderSpeakerTest {

    // Provider that suspends in speak() until the test releases it.
    private class FakeProvider : SpeechProvider {
        override val id: String = "fake"
        override val displayName: String = "Fake"
        override fun capabilities() = ProviderCapabilities(offline = true)
        override fun status() = ProviderStatus.Ready
        var stopCount = 0
        private val gate = CompletableDeferred<Unit>()

        override suspend fun speak(
            text: String,
            options: SpeakOptions,
            listener: SpeakListener?,
        ): DomainResult<Unit> {
            gate.await()
            return DomainResult.Ok(Unit)
        }

        override fun stop() {
            stopCount++
        }
    }

    @Test
    fun `cancelling speak stops the provider exactly once`() = runTest {
        val provider = FakeProvider()
        val speaker = SpeechProviderSpeaker { provider }
        val job: Job = launch {
            speaker.speak("One two three.", "en", 1.0f, "u1")
        }
        advanceUntilIdle()
        // stopSpeech(): cancel the job, then stop the provider.
        job.cancel()
        speaker.stop()
        advanceUntilIdle()
        assertEquals(1, provider.stopCount)
    }
}

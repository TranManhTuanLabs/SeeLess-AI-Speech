package com.seeless.ai.speech.reader

import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// Audio driver: one phrase per utterance through a SpeechProvider.
// speak() suspends until the utterance ends; word timing (when the engine
// fires onRangeStart) arrives on rangeStarts with the caller-owned id.
// Phrases are short (<=20 words), far under the provider's chunk limit,
// so one speak() call is one utterance and onDone means "phrase ended".
// Provider is resolved lazily at each call (supplier, not a captured
// instance): the live provider is bound after TTS discovery, so a speaker
// built at app start must not keep the empty startup provider.
class SpeechProviderSpeaker(
    private val provider: () -> SpeechProvider,
) : WordPlayerSpeaker {

    private val _speechEnded = MutableSharedFlow<String>(extraBufferCapacity = 1)
    override val speechEnded: SharedFlow<String> = _speechEnded.asSharedFlow()

    private val _rangeStarts = MutableSharedFlow<RangeStart>(extraBufferCapacity = 64)
    override val rangeStarts: SharedFlow<RangeStart> = _rangeStarts.asSharedFlow()

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: Boolean get() = _isSpeaking.value

    override suspend fun speak(
        text: String,
        languageTag: String?,
        speechRate: Float,
        utteranceId: String,
    ): Boolean {
        val done = CompletableDeferred<Boolean>()
        val listener = object : SpeakListener {
            override fun onDone() {
                // Flow first: the player advances on speechEnded, then this returns.
                _speechEnded.tryEmit(utteranceId)
                done.complete(true)
            }

            override fun onError(error: DomainError) {
                done.complete(false)
            }

            override fun onStop() {
                // Stopped mid-utterance: fail so the player falls back to
                // the timer instead of waiting forever for an onDone.
                done.complete(false)
            }

            override fun onRangeStart(start: Int, end: Int) {
                _rangeStarts.tryEmit(RangeStart(utteranceId, start, end))
            }
        }
        _isSpeaking.value = true
        // No stop() on cancellation: stopSpeech() already stopped the
        // provider before cancelling this job, so stopping again here
        // would kill the utterance queued next (stale-stop race).
        return try {
            val queued = provider().speak(
                text,
                SpeakOptions(speechRate = speechRate, languageTag = languageTag),
                listener,
            )
            if (queued is DomainResult.Err) false else done.await()
        } finally {
            _isSpeaking.value = false
        }
    }

    override fun stop() {
        provider().stop()
        _isSpeaking.value = false
    }
}

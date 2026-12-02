package com.seeless.ai.speech.playback

import com.seeless.ai.speech.core.ActiveText
import com.seeless.ai.speech.core.ActiveTextHolder
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.core.PlaybackEvent
import com.seeless.ai.speech.core.SpeechSession
import com.seeless.ai.speech.core.SpeechSessionState
import com.seeless.ai.speech.core.newSpeechSessionId
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns playback orchestration. Independent of Smart Bubble visibility.
 * Hiding / dismissing Bubble does not stop playback solely due to UI.
 *
 * See CONTRACTS/PLAYBACK_CONTROLLER.md
 */
interface PlaybackController {
    val state: StateFlow<SpeechSessionState>
    val session: StateFlow<SpeechSession?>
    val events: SharedFlow<PlaybackEvent>

    suspend fun dispatch(command: PlaybackCommand): DomainResult<Unit>
    suspend fun play(text: String, options: SpeakOptions = SpeakOptions()): DomainResult<Unit>
    suspend fun play(activeText: ActiveText, options: SpeakOptions = SpeakOptions()): DomainResult<Unit>
    fun pause(): DomainResult<Unit>
    fun resume(): DomainResult<Unit>
    fun stop(): DomainResult<Unit>
    suspend fun replay(options: SpeakOptions = SpeakOptions()): DomainResult<Unit>
}

/**
 * Real orchestration against a [SpeechProvider].
 *
 * Pause/Resume: Android TTS has limited native pause; pause is modeled as stop +
 * retained session text for resume/replay semantics appropriate for MVP.
 * Full offset-based pause can improve in a later milestone.
 */
class DefaultPlaybackController(
    private var provider: SpeechProvider,
    private val activeTextHolder: ActiveTextHolder,
    // One voice, Speak side: runs before any play stops the engine, so
    // a reading surface can pause first (its in-flight utterance must
    // not be flushed out from under it).
    private val onPlayStarting: (() -> Unit)? = null,
) : PlaybackController {

    fun setProvider(next: SpeechProvider) {
        provider = next
    }

    private val mutex = Mutex()
    private val _state = MutableStateFlow(SpeechSessionState.Idle)
    private val _session = MutableStateFlow<SpeechSession?>(null)
    private val _events = MutableSharedFlow<PlaybackEvent>(extraBufferCapacity = 32)

    /** Text retained for resume/replay after pause/stop within session. */
    @Volatile
    private var lastSpeakableText: String? = null

    override val state: StateFlow<SpeechSessionState> = _state.asStateFlow()
    override val session: StateFlow<SpeechSession?> = _session.asStateFlow()
    override val events: SharedFlow<PlaybackEvent> = _events.asSharedFlow()

    override suspend fun dispatch(command: PlaybackCommand): DomainResult<Unit> = when (command) {
        is PlaybackCommand.Play -> play(command.text)
        PlaybackCommand.Pause -> pause()
        PlaybackCommand.Resume -> resume()
        PlaybackCommand.Stop -> stop()
        PlaybackCommand.Replay -> replay()
    }

    override suspend fun play(text: String, options: SpeakOptions): DomainResult<Unit> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return fail(DomainError.EmptyText())
        val at = activeTextHolder.current?.takeIf { it.value == trimmed }
            ?: ActiveText(value = trimmed, source = CaptureSource.Manual)
        return play(at, options)
    }

    override suspend fun play(activeText: ActiveText, options: SpeakOptions): DomainResult<Unit> =
        mutex.withLock {
            if (!activeText.isUsable) return failLocked(DomainError.EmptyText())
            if (!provider.isAvailable()) {
                return failLocked(
                    DomainError.ProviderUnavailable(providerId = provider.id)
                )
            }

            // One voice: pause any reader first, then stop in-flight synthesis.
            onPlayStarting?.invoke()
            runCatching { provider.stop() }

            val session = SpeechSession(
                id = newSpeechSessionId(),
                activeText = activeText,
                state = SpeechSessionState.Preparing,
            )
            lastSpeakableText = activeText.value
            _session.value = session
            setStateLocked(SpeechSessionState.Preparing)
            _events.emit(PlaybackEvent.Started(session.id))

            val listener = object : SpeakListener {
                override fun onStart() {
                    setStateLocked(SpeechSessionState.Playing)
                }

                override fun onDone() {
                    // Natural end: state rests at Completed (state machine doc);
                    // Completed is in the Idle/Ready window, ActiveText stays for Replay.
                    setStateLocked(SpeechSessionState.Completed)
                    _events.tryEmit(PlaybackEvent.Completed(session.id))
                }

                override fun onError(error: DomainError) {
                    setStateLocked(SpeechSessionState.Error)
                    _session.value = _session.value?.copy(lastError = error, state = SpeechSessionState.Error)
                    _events.tryEmit(PlaybackEvent.Failed(session.id, error))
                }
            }

            val result = provider.speak(activeText.value, options, listener)
            if (result is DomainResult.Err) {
                setStateLocked(SpeechSessionState.Error)
                _session.value = session.copy(lastError = result.error, state = SpeechSessionState.Error)
                _events.emit(PlaybackEvent.Failed(session.id, result.error))
            }
            return result
        }

    override fun pause(): DomainResult<Unit> {
        val current = _state.value
        if (current != SpeechSessionState.Playing && current != SpeechSessionState.Preparing) {
            return DomainResult.Err(DomainError.InvalidState("Cannot pause from $current"))
        }
        // MVP: stop engine; keep lastSpeakableText for resume as re-speak
        provider.stop()
        setStateLocked(SpeechSessionState.Paused)
        return DomainResult.Ok(Unit)
    }

    override fun resume(): DomainResult<Unit> {
        // resume is suspend-friendly via re-play; interface is sync for command mapping —
        // callers should prefer dispatch(Resume) from a coroutine via a suspend wrapper.
        // For sync path we only validate; actual resume is [resumeAsync].
        if (_state.value != SpeechSessionState.Paused) {
            return DomainResult.Err(DomainError.InvalidState("Cannot resume from ${_state.value}"))
        }
        return DomainResult.Ok(Unit)
    }

    /**
     * Full resume that re-speaks retained text (Android TTS MVP limitation).
     */
    suspend fun resumeAsync(options: SpeakOptions = SpeakOptions()): DomainResult<Unit> {
        if (_state.value != SpeechSessionState.Paused) {
            return DomainResult.Err(DomainError.InvalidState("Cannot resume from ${_state.value}"))
        }
        val text = lastSpeakableText
            ?: activeTextHolder.current?.value
            ?: return DomainResult.Err(DomainError.EmptyText("Nothing to resume"))
        return play(text, options)
    }

    override fun stop(): DomainResult<Unit> {
        provider.stop()
        setStateLocked(SpeechSessionState.Stopped)
        return DomainResult.Ok(Unit)
    }

    override suspend fun replay(options: SpeakOptions): DomainResult<Unit> {
        val text = activeTextHolder.current?.value
            ?: lastSpeakableText
            ?: _session.value?.activeText?.value
            ?: return fail(DomainError.EmptyText("No ActiveText available to replay"))
        // Replay = new speak path
        return play(text, options)
    }

    private fun setStateLocked(newState: SpeechSessionState) {
        _state.value = newState
        _session.value = _session.value?.copy(state = newState)
        _events.tryEmit(PlaybackEvent.StateChanged(newState))
    }

    private suspend fun fail(error: DomainError): DomainResult.Err = mutex.withLock {
        failLocked(error)
    }

    private suspend fun failLocked(error: DomainError): DomainResult.Err {
        setStateLocked(SpeechSessionState.Error)
        _session.value = _session.value?.copy(lastError = error, state = SpeechSessionState.Error)
        _events.emit(PlaybackEvent.Failed(_session.value?.id, error))
        return DomainResult.Err(error)
    }
}

/**
 * Command dispatcher that maps Resume to [DefaultPlaybackController.resumeAsync].
 */
suspend fun PlaybackController.dispatchFully(command: PlaybackCommand): DomainResult<Unit> {
    if (command is PlaybackCommand.Resume && this is DefaultPlaybackController) {
        return resumeAsync()
    }
    return dispatch(command)
}

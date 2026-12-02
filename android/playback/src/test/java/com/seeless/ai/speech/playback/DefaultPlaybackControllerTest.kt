package com.seeless.ai.speech.playback

import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.InMemoryActiveTextHolder
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.core.SpeechSessionState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultPlaybackControllerTest {

    @Test
    fun play_emptyText_errors() = runBlocking {
        val c = DefaultPlaybackController(FakeSpeechProvider(), InMemoryActiveTextHolder())
        val result = c.play("   ")
        assertTrue(result.isErr)
        assertEquals(SpeechSessionState.Error, c.state.value)
    }

    @Test
    fun play_success_reachesCompleted_whenProviderAutoCompletes() = runBlocking {
        val provider = FakeSpeechProvider(autoComplete = true)
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        val result = c.play("Hello")
        assertTrue(result.isOk)
        assertEquals(1, provider.speakCount)
        assertEquals("Hello", provider.lastText)
        assertEquals(SpeechSessionState.Completed, c.state.value)
    }

    @Test
    fun play_providerUnavailable() = runBlocking {
        val provider = FakeSpeechProvider(available = false)
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        val result = c.play("Hi")
        assertTrue(result.isErr)
        assertEquals(SpeechSessionState.Error, c.state.value)
    }

    @Test
    fun play_providerFailure() = runBlocking {
        val provider = FakeSpeechProvider(failSpeak = true)
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        val result = c.play("Hi")
        assertTrue(result.isErr)
        assertEquals(SpeechSessionState.Error, c.state.value)
    }

    @Test
    fun pause_fromPlaying_invokesStop() = runBlocking {
        val provider = FakeSpeechProvider(autoComplete = false)
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        c.play("Long text")
        assertEquals(SpeechSessionState.Playing, c.state.value)
        assertTrue(c.pause().isOk)
        assertEquals(SpeechSessionState.Paused, c.state.value)
        assertTrue(provider.stopCount >= 1)
    }

    @Test
    fun stop_setsStopped() = runBlocking {
        val provider = FakeSpeechProvider()
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        c.play("X")
        assertTrue(c.stop().isOk)
        assertEquals(SpeechSessionState.Stopped, c.state.value)
        assertTrue(provider.stopCount >= 1)
    }

    @Test
    fun replay_usesLastText() = runBlocking {
        val provider = FakeSpeechProvider()
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        c.play("First")
        val before = provider.speakCount
        val result = c.replay()
        assertTrue(result.isOk)
        assertEquals(before + 1, provider.speakCount)
        assertEquals("First", provider.lastText)
    }

    @Test
    fun play_callsOnPlayStarting_beforeProviderStop() = runBlocking {
        val provider = FakeSpeechProvider()
        var stopCountAtHook = -1
        val c = DefaultPlaybackController(
            provider,
            InMemoryActiveTextHolder(),
            onPlayStarting = { stopCountAtHook = provider.stopCount },
        )
        val result = c.play("Hello")
        assertTrue(result.isOk)
        assertEquals(0, stopCountAtHook)
        assertTrue(provider.stopCount >= 1)
    }

    @Test
    fun dispatch_playCommand() = runBlocking {
        val provider = FakeSpeechProvider()
        val c = DefaultPlaybackController(provider, InMemoryActiveTextHolder())
        val result = c.dispatch(PlaybackCommand.Play("Cmd"))
        assertTrue(result is DomainResult.Ok)
        assertEquals("Cmd", provider.lastText)
    }
}

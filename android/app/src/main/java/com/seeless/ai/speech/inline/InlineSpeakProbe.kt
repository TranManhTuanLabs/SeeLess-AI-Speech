package com.seeless.ai.speech.inline

import com.seeless.ai.speech.core.ActiveTextHolder
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.core.ActiveText
import com.seeless.ai.speech.playback.PlaybackController
import com.seeless.ai.speech.playback.dispatchFully

/**
 * Phase 6 prototype entry for Inline Speak research.
 * Accepts a text block from a future selection mechanism and reuses the core pipeline.
 */
class InlineSpeakProbe(
    private val activeTextHolder: ActiveTextHolder,
    private val playbackController: PlaybackController,
) {
    suspend fun speakTextBlock(raw: String): DomainResult<Unit> {
        val text = raw.trim()
        if (text.isEmpty()) return DomainResult.Err(DomainError.EmptyText())
        activeTextHolder.set(
            ActiveText(value = text, source = CaptureSource.Manual)
        )
        return playbackController.dispatchFully(PlaybackCommand.Play(text))
    }
}

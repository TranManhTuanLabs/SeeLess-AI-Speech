package com.seeless.ai.speech.action

import com.seeless.ai.speech.ai.AiRepository
import com.seeless.ai.speech.core.ActiveTextHolder
import com.seeless.ai.speech.core.ContextualAction
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.playback.PlaybackController
import com.seeless.ai.speech.playback.dispatchFully

/**
 * ActiveText → optional AI text transform → PlaybackController.
 * AI failures must not break core Speak.
 */
class ActionOrchestrator(
    private val activeTextHolder: ActiveTextHolder,
    private val playbackController: PlaybackController,
    private val aiRepository: AiRepository,
) {
    suspend fun execute(action: ContextualAction): DomainResult<Unit> {
        val source = activeTextHolder.current?.value
        if (source.isNullOrBlank()) return DomainResult.Err(DomainError.EmptyText())

        val textToSpeak: String = when (action) {
            ContextualAction.Speak -> source
            is ContextualAction.TranslateSpeak -> {
                when (val r = aiRepository.translateThenText(source, action.targetLanguageTag)) {
                    is DomainResult.Ok -> r.value
                    is DomainResult.Err -> return r
                }
            }
            ContextualAction.SummarizeSpeak -> {
                when (val r = aiRepository.summarizeThenText(source)) {
                    is DomainResult.Ok -> r.value
                    is DomainResult.Err -> return r
                }
            }
            ContextualAction.ExplainSpeak -> {
                when (val r = aiRepository.explainThenText(source)) {
                    is DomainResult.Ok -> r.value
                    is DomainResult.Err -> return r
                }
            }
        }
        return playbackController.dispatchFully(PlaybackCommand.Play(textToSpeak))
    }
}

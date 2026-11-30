package com.seeless.ai.speech.core

sealed class ContextualAction {
    data object Speak : ContextualAction()
    data class TranslateSpeak(val targetLanguageTag: String = "en") : ContextualAction()
    data object SummarizeSpeak : ContextualAction()
    data object ExplainSpeak : ContextualAction()
}

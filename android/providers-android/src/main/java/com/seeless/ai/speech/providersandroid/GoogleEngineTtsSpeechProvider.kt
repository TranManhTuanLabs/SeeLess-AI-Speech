package com.seeless.ai.speech.providersandroid

import android.content.Context

/**
 * Convenience factory for Google TTS engine package when installed.
 * Prefer [AndroidTtsEngineDiscovery] + [AndroidTtsSpeechProvider] for full discovery.
 */
object GoogleEngineTtsSpeechProvider {
    const val PACKAGE = "com.google.android.tts"

    fun create(context: Context): AndroidTtsSpeechProvider =
        AndroidTtsSpeechProvider(
            context = context,
            enginePackage = PACKAGE,
            labelOverride = "Google Text-to-Speech",
        )
}

package com.seeless.ai.speech.ai

import android.content.Context

/**
 * Simple prefs storage for AI config. API key not hardcoded.
 * Production should move to EncryptedSharedPreferences.
 */
class AiPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("seeless_ai", Context.MODE_PRIVATE)

    fun load(): AiConfig = AiConfig(
        providerId = prefs.getString("providerId", "passthrough") ?: "passthrough",
        apiKey = prefs.getString("apiKey", "") ?: "",
        model = prefs.getString("model", "") ?: "",
        baseUrl = prefs.getString("baseUrl", "") ?: "",
    )

    fun save(config: AiConfig) {
        prefs.edit()
            .putString("providerId", config.providerId)
            .putString("apiKey", config.apiKey)
            .putString("model", config.model)
            .putString("baseUrl", config.baseUrl)
            .apply()
    }
}

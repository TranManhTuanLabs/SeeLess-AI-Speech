package com.seeless.ai.speech.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log

/**
 * Provider-agnostic secondary actions for a TTS engine package.
 * UI only renders [TtsProviderAction] list — no OEM branching in composables.
 *
 * Actions (when resolvable):
 * - Manage voices — provider voice/language UI
 * - Open app — launcher activity only (never silent App Info)
 * - App info — always Settings application details (OEM fallback)
 */
data class TtsProviderAction(
    val id: String,
    val label: String,
    val intent: Intent,
)

object TtsProviderActions {

    private const val TAG = "SeeLessTtsUi"

    fun actionsFor(context: Context, providerPackage: String): List<TtsProviderAction> {
        val out = mutableListOf<TtsProviderAction>()
        manageVoicesIntent(context, providerPackage)?.let {
            out += TtsProviderAction(id = "manage_voices", label = "Manage voices", intent = it)
        }
        openAppIntent(context, providerPackage)?.let {
            out += TtsProviderAction(id = "open_app", label = "Open app", intent = it)
        }
        // Always available fallback for OEM variance
        out += TtsProviderAction(
            id = "app_info",
            label = "App info",
            intent = appInfoIntent(providerPackage),
        )
        return out
    }

    private fun manageVoicesIntent(context: Context, packageName: String): Intent? {
        for ((pkg, cls) in manageVoicesCandidates(packageName)) {
            val intent = Intent()
                .setComponent(ComponentName(pkg, cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isResolvable(context, intent)) {
                Log.i(TAG, "manage_voices package=$packageName via=$cls")
                return intent
            }
        }
        val ttsSettings = Intent("com.android.settings.TTS_SETTINGS")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (isResolvable(context, ttsSettings)) return ttsSettings
        return null
    }

    /**
     * Launcher only. Does **not** fall back to App Info — that is a separate action.
     */
    private fun openAppIntent(context: Context, packageName: String): Intent? {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        Log.i(TAG, "open_app package=$packageName launcher=ok")
        return launch
    }

    private fun appInfoIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /**
     * Known deep-link candidates. Always verified with [isResolvable].
     * Xiaomi / other OEMs: add candidates when researched; until then App info remains.
     */
    private fun manageVoicesCandidates(packageName: String): List<Pair<String, String>> =
        when (packageName) {
            "com.google.android.tts" -> listOf(
                packageName to
                    "com.google.android.apps.speech.tts.googletts.local.voicepack.ui.VoiceDataInstallActivity",
                packageName to
                    "com.google.android.libraries.speech.modelmanager.languagepack.settings.AddLanguagesActivity",
                packageName to
                    "com.google.android.apps.speechservices.languages.LanguagePackSettingsActivity",
            )
            "com.xiaomi.mibrain.speech" -> listOf(
                // Research-backed candidates when available; resolveActivity filters dead ones
            )
            else -> emptyList()
        }

    private fun isResolvable(context: Context, intent: Intent): Boolean =
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
}

package com.seeless.ai.speech

import android.content.Context
import android.content.SharedPreferences

/**
 * Persistent master/feature settings for SeeLess.
 * Independent toggles: Active (master), Smart Bubble, Auto Speak, TTS selection.
 */
class AppFeaturePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var active: Boolean
        get() = prefs.getBoolean(KEY_ACTIVE, true) // default ON
        set(value) = prefs.edit().putBoolean(KEY_ACTIVE, value).apply()

    var smartBubbleEnabled: Boolean
        get() = prefs.getBoolean(KEY_BUBBLE, true)
        set(value) = prefs.edit().putBoolean(KEY_BUBBLE, value).apply()

    var autoSpeakEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SPEAK, true) // default ON (best-effort)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SPEAK, value).apply()

    /** Smart Bubble tap mode: speak | fast_read (shared with the bubble menu toggle). */
    var bubbleMode: String
        get() = prefs.getString(KEY_BUBBLE_MODE, MODE_SPEAK) ?: MODE_SPEAK
        set(value) = prefs.edit().putString(KEY_BUBBLE_MODE, value).apply()

    /** null package = AUTO mode */
    var ttsManualPackage: String?
        get() {
            val mode = prefs.getString(KEY_TTS_MODE, MODE_AUTO) ?: MODE_AUTO
            if (mode == MODE_AUTO) return null
            return prefs.getString(KEY_TTS_PACKAGE, null)?.takeIf { it.isNotBlank() }
        }
        private set(_) {}

    fun isTtsAuto(): Boolean =
        (prefs.getString(KEY_TTS_MODE, MODE_AUTO) ?: MODE_AUTO) == MODE_AUTO

    fun setTtsAuto() {
        prefs.edit().putString(KEY_TTS_MODE, MODE_AUTO).remove(KEY_TTS_PACKAGE).apply()
    }

    fun setTtsManual(enginePackage: String) {
        prefs.edit()
            .putString(KEY_TTS_MODE, MODE_MANUAL)
            .putString(KEY_TTS_PACKAGE, enginePackage)
            .apply()
    }

    var selectedVoiceName: String?
        get() = prefs.getString(KEY_VOICE_NAME, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().putString(KEY_VOICE_NAME, value ?: "").apply()
        }

    var selectedVoiceLanguageTag: String?
        get() = prefs.getString(KEY_VOICE_LANG, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().putString(KEY_VOICE_LANG, value ?: "").apply()
        }

    fun setSelectedVoice(name: String?, languageTag: String?) {
        prefs.edit()
            .putString(KEY_VOICE_NAME, name ?: "")
            .putString(KEY_VOICE_LANG, languageTag ?: "")
            .apply()
    }

    /** system | light | dark | pure_dark */
    var themeMode: String
        get() = prefs.getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    /**
     * Developer/Testing only: optional Dark page-background override as #RRGGBB.
     * Empty = no override. Does not create a fifth user theme; applies only when
     * effective theme is Dark (not Light, not Pure Dark).
     */
    var customDarkBackgroundHex: String
        get() = prefs.getString(KEY_CUSTOM_DARK_BG, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_DARK_BG, value).apply()

    /** system | en | vi */
    var appLanguage: String
        get() = prefs.getString(KEY_LANG, LANG_SYSTEM) ?: LANG_SYSTEM
        set(value) = prefs.edit().putString(KEY_LANG, value).apply()

    /** UI-only Google Cloud TTS key storage (speech still on-device until cloud wired). */
    var googleCloudTtsApiKey: String
        get() = prefs.getString(KEY_GCLOUD_TTS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GCLOUD_TTS, value).apply()

    /** Speaking language preference: auto | vi | en */
    var speakingLanguage: String
        get() = prefs.getString(KEY_SPEAK_LANG, SPEAK_LANG_AUTO) ?: SPEAK_LANG_AUTO
        set(value) = prefs.edit().putString(KEY_SPEAK_LANG, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_RATE, value).apply()

    var speechPitch: Float
        get() = prefs.getFloat(KEY_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_PITCH, value).apply()

    /** Dictionary links open with: custom_tab | webview (default Custom Tab). */
    var dictionaryOpenMode: String
        get() = prefs.getString(KEY_DICT_MODE, DICT_CUSTOM_TAB) ?: DICT_CUSTOM_TAB
        set(value) = prefs.edit().putString(KEY_DICT_MODE, value).apply()

    /**
     * Dictionary links customization: the encoded effective list (see
     * encodeDictionaryLinks in ReaderDictionary.kt), or null = the 5
     * built-in defaults. One field holds the whole customization
     * (custom links added + built-ins deleted); Reset clears it.
     */
    var dictionaryLinksOverride: String?
        get() = prefs.getString(KEY_DICT_LINKS, null)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value.isNullOrBlank()) prefs.edit().remove(KEY_DICT_LINKS).apply()
            else prefs.edit().putString(KEY_DICT_LINKS, value).apply()
        }

    /** Forget all dictionary link customization: back to the 5 defaults. */
    fun resetDictionaryLinks() {
        prefs.edit().remove(KEY_DICT_LINKS).apply()
    }

    /** 0.01f .. 1.0f UI volume preference (Android TTS may not honor fully). */
    var speechVolume: Float
        get() = prefs.getFloat(KEY_VOLUME, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_VOLUME, value.coerceIn(0.01f, 1.0f)).apply()

    var voiceViName: String?
        get() = prefs.getString(KEY_VOICE_VI, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_VOICE_VI, value ?: "").apply()

    var voiceEnName: String?
        get() = prefs.getString(KEY_VOICE_EN, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_VOICE_EN, value ?: "").apply()

    /**
     * Experimental manual voice picker. Default OFF → always Default (Auto-pick best).
     * When turned OFF, selected VI/EN voice preferences are cleared.
     */
    var voiceExperimentEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE_EXPERIMENT, false)
        set(value) {
            if (!value) {
                prefs.edit()
                    .putBoolean(KEY_VOICE_EXPERIMENT, false)
                    .putString(KEY_VOICE_VI, "")
                    .putString(KEY_VOICE_EN, "")
                    .putString(KEY_VOICE_NAME, "")
                    .putString(KEY_VOICE_LANG, "")
                    .apply()
            } else {
                prefs.edit().putBoolean(KEY_VOICE_EXPERIMENT, true).apply()
            }
        }

    fun restoreAudioDefaults() {
        prefs.edit()
            .putFloat(KEY_RATE, 1.0f)
            .putFloat(KEY_PITCH, 1.0f)
            .putFloat(KEY_VOLUME, 1.0f)
            .putString(KEY_VOICE_VI, "")
            .putString(KEY_VOICE_EN, "")
            .putString(KEY_SPEAK_LANG, SPEAK_LANG_AUTO)
            .putString(KEY_VOICE_NAME, "")
            .putString(KEY_VOICE_LANG, "")
            .apply()
    }

    /**
     * Clear provider-specific voice selections (Default / Auto-pick).
     * Call when TTS engine package changes so stale voice names cannot stick.
     */


    // --- DEV/TEST entitlement (not Play Billing) ---
    /** When false, EntitlementResolver always reports FREE. Default OFF. */
    var devPaidFeaturesEnabled: Boolean
        get() = prefs.getBoolean(KEY_DEV_PAID_ON, false)
        set(value) = prefs.edit().putBoolean(KEY_DEV_PAID_ON, value).apply()

    /** free | plus | pro — only consulted when [devPaidFeaturesEnabled] is true. */
    var devTestPlan: String
        get() = prefs.getString(KEY_DEV_PLAN, PLAN_FREE) ?: PLAN_FREE
        set(value) = prefs.edit().putString(KEY_DEV_PLAN, value).apply()

    // --- Smart Bubble / Smart Sidebar shared appearance ---
    /** milk | pearl | blue | purple */
    var bubbleSidebarPreset: String
        get() = prefs.getString(KEY_BS_PRESET, PRESET_BLUE) ?: PRESET_BLUE
        set(value) = prefs.edit().putString(KEY_BS_PRESET, value).apply()

    /** 0.2f .. 1.0f shared opacity */
    var bubbleSidebarOpacity: Float
        get() = prefs.getFloat(KEY_BS_OPACITY, 0.88f).coerceIn(0.2f, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_BS_OPACITY, value.coerceIn(0.2f, 1.0f)).apply()

    var bubbleSidebarAutoRotate: Boolean
        get() = prefs.getBoolean(KEY_BS_AUTO, false)
        set(value) = prefs.edit().putBoolean(KEY_BS_AUTO, value).apply()

    /** User-facing rotation interval in ms (not DEV trial constant). */
    var bubbleSidebarRotateIntervalMs: Long
        get() = prefs.getLong(KEY_BS_INTERVAL, 2L * 60L * 1000L).coerceAtLeast(60_000L)
        set(value) = prefs.edit().putLong(KEY_BS_INTERVAL, value.coerceAtLeast(60_000L)).apply()

    fun clearSelectedVoices() {
        prefs.edit()
            .putString(KEY_VOICE_VI, "")
            .putString(KEY_VOICE_EN, "")
            .putString(KEY_VOICE_NAME, "")
            .putString(KEY_VOICE_LANG, "")
            .apply()
    }

    companion object {
        private const val PREFS = "seeless_feature_prefs"
        private const val KEY_ACTIVE = "active"
        private const val KEY_BUBBLE = "smart_bubble"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_BUBBLE_MODE = "bubble_mode"
        private const val KEY_TTS_MODE = "tts_mode"
        private const val KEY_TTS_PACKAGE = "tts_package"
        private const val KEY_VOICE_NAME = "tts_voice_name"
        private const val KEY_VOICE_LANG = "tts_voice_lang"
        private const val KEY_THEME = "theme_mode"
        /** Dev-only Dark background HEX override (#RRGGBB); empty = off. */
        private const val KEY_CUSTOM_DARK_BG = "dev_custom_dark_bg_hex"
        private const val KEY_LANG = "app_language"
        private const val KEY_GCLOUD_TTS = "gcloud_tts_key"
        private const val KEY_SPEAK_LANG = "speaking_language"
        private const val KEY_RATE = "speech_rate"
        private const val KEY_PITCH = "speech_pitch"
        private const val KEY_VOLUME = "speech_volume"
        private const val KEY_VOICE_VI = "voice_vi_name"
        private const val KEY_VOICE_EN = "voice_en_name"
        private const val KEY_VOICE_EXPERIMENT = "voice_experiment_enabled"
        private const val KEY_BS_PRESET = "bubble_sidebar_preset"
        private const val KEY_BS_OPACITY = "bubble_sidebar_opacity"
        private const val KEY_BS_AUTO = "bubble_sidebar_auto_rotate"
        private const val KEY_BS_INTERVAL = "bubble_sidebar_rotate_interval_ms"
        private const val KEY_DEV_PAID_ON = "dev_paid_features_enabled"
        private const val KEY_DEV_PLAN = "dev_test_plan"
        private const val KEY_DICT_MODE = "dictionary_open_mode"
        private const val KEY_DICT_LINKS = "dictionary_links_override"
        const val DICT_CUSTOM_TAB = "custom_tab"
        const val DICT_WEBVIEW = "webview"
        const val MODE_AUTO = "auto"
        const val MODE_MANUAL = "manual"
        const val MODE_SPEAK = "speak"
        const val MODE_FAST_READ = "fast_read"
        const val PLAN_FREE = "free"
        const val PLAN_PLUS = "plus"
        const val PLAN_PRO = "pro"
        /** Legacy key "milk"; UI label is Dark. Prefer PRESET_DARK for new writes. */
        const val PRESET_MILK = "milk"
        const val PRESET_DARK = "dark"
        const val PRESET_PEARL = "pearl"
        const val PRESET_BLUE = "blue"
        const val PRESET_PURPLE = "purple"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        /** Dark palette with absolute black page background (#000000). */
        const val THEME_PURE_DARK = "pure_dark"
        const val LANG_SYSTEM = "system"
        const val LANG_EN = "en"
        const val LANG_VI = "vi"
        const val SPEAK_LANG_AUTO = "auto"
        const val SPEAK_LANG_VI = "vi"
        const val SPEAK_LANG_EN = "en"
    }
}

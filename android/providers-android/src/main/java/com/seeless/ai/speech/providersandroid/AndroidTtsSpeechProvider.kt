package com.seeless.ai.speech.providersandroid

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.providersapi.ProviderCapabilities
import com.seeless.ai.speech.providersapi.ProviderStatus
import com.seeless.ai.speech.providersapi.SpeakListener
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.SpeechProvider
import com.seeless.ai.speech.providersapi.VoiceInfo
import com.seeless.ai.speech.providersapi.VoiceQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Android TextToSpeech bound to a specific [enginePackage].
 * Availability is true only after OnInit SUCCESS (not package install alone).
 */
class AndroidTtsSpeechProvider(
    context: Context,
    private val enginePackage: String,
    private val labelOverride: String? = null,
) : SpeechProvider {

    private val appContext = context.applicationContext

    override val id: String = "android-tts:$enginePackage"

    override val displayName: String =
        labelOverride ?: enginePackage

    private val ttsRef = AtomicReference<TextToSpeech?>(null)
    private val statusRef = AtomicReference<ProviderStatus>(ProviderStatus.Initializing)
    private val initLock = Any()

    /**
     * Blocking-style ensure from non-suspend call sites; kicks off async init only.
     * Prefer [awaitReady] at startup.
     */
    fun ensureInitialized() {
        synchronized(initLock) {
            if (ttsRef.get() != null) return
            startInit()
        }
    }

    /** Suspend until OnInit completes or times out. */
    suspend fun awaitReady(timeoutMs: Long = 8_000L): Boolean = withContext(Dispatchers.Main) {
        synchronized(initLock) {
            if (statusRef.get() is ProviderStatus.Ready) return@withContext true
            if (ttsRef.get() == null) startInit()
        }
        // Poll status with short waits — OnInit is async on same main thread via listener
        withTimeoutOrNull(timeoutMs) {
            while (statusRef.get() is ProviderStatus.Initializing) {
                kotlinx.coroutines.delay(50)
            }
            statusRef.get() is ProviderStatus.Ready
        } ?: false
    }

    private fun startInit() {
        statusRef.set(ProviderStatus.Initializing)
        Log.i(TAG, "init start id=$id package=$enginePackage")
        val tts = TextToSpeech(appContext, { code ->
            if (code == TextToSpeech.SUCCESS) {
                statusRef.set(ProviderStatus.Ready)
                Log.i("SeeLessTtsInit", "package=$enginePackage status=SUCCESS")
            } else {
                statusRef.set(
                    ProviderStatus.Failed(
                        DomainError.ProviderUnavailable(
                            message = "TextToSpeech OnInit code=$code",
                            providerId = id,
                        )
                    )
                )
                Log.w("SeeLessTtsInit", "package=$enginePackage status=ERROR code=$code")
            }
        }, enginePackage)
        ttsRef.set(tts)
    }

    override fun capabilities(): ProviderCapabilities = ProviderCapabilities(
        offline = true,
        supportsRate = true,
        supportsPitch = true,
        supportsVoiceListing = true,
        supportsBilingualDirect = true,
        languages = setOf("en", "vi"),
    )

    override fun status(): ProviderStatus = statusRef.get()

    override fun isAvailable(): Boolean =
        statusRef.get() is ProviderStatus.Ready && ttsRef.get() != null

    @Volatile
    var preferredVoiceName: String? = null

    override suspend fun speak(
        text: String,
        options: SpeakOptions,
        listener: SpeakListener?,
    ): DomainResult<Unit> {
        if (!isAvailable()) {
            awaitReady()
        }
        val tts = ttsRef.get()
        if (tts == null || !isAvailable()) {
            val err = DomainError.ProviderUnavailable(
                message = "TTS not ready ($id)",
                providerId = id,
            )
            listener?.onError(err)
            Log.w("SeeLessTtsSpeak", "package=$enginePackage speak=FAIL not-ready")
            return DomainResult.Err(err)
        }
        if (text.isBlank()) {
            val err = DomainError.EmptyText()
            listener?.onError(err)
            return DomainResult.Err(err)
        }

        runCatching {
            tts.setSpeechRate(options.speechRate.coerceIn(0.1f, 3.0f))
            tts.setPitch(options.pitch.coerceIn(0.5f, 2.5f))
            options.languageTag?.let { tts.language = Locale.forLanguageTag(it) }
        }

        val preferred = options.voiceId?.takeIf { it.isNotBlank() } ?: preferredVoiceName
        if (!preferred.isNullOrBlank()) {
            try {
                val match = tts.voices?.firstOrNull { it.name == preferred }
                if (match != null) {
                    tts.voice = match
                    Log.i(TAG, "voice_applied name=$preferred")
                }
            } catch (t: Throwable) {
                Log.w(TAG, "voice_apply_fail ${t.message}")
            }
        }

        // Long-form: split under framework max; never truncate speech content.
        val chunks = TtsTextChunker.chunk(text)
        if (chunks.isEmpty()) {
            val err = DomainError.ProviderFailed("empty text after chunk", providerId = id)
            listener?.onError(err)
            return DomainResult.Err(err)
        }
        val baseId = UUID.randomUUID().toString()
        val lastId = "$baseId-${chunks.lastIndex}"
        Log.i(
            "SeeLessTtsSpeak",
            "package=$enginePackage speak=QUEUE len=${text.length} chunks=${chunks.size} max=${TtsTextChunker.effectiveLimit()}",
        )

        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == "$baseId-0") {
                    Log.i("SeeLessTtsSpeak", "package=$enginePackage speak=START chunks=${chunks.size}")
                    listener?.onStart()
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == lastId) {
                    Log.i("SeeLessTtsSpeak", "package=$enginePackage speak=DONE chunks=${chunks.size}")
                    listener?.onDone()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                // Stale errors from a previous utterance arrive after this
                // listener replaced it: only this call's chunks count.
                if (utteranceId != null && !utteranceId.startsWith("$baseId-")) return
                Log.w("SeeLessTtsSpeak", "package=$enginePackage speak=ERROR")
                listener?.onError(DomainError.ProviderFailed("TTS error", providerId = id))
            }

            // Word timing (API 26+). Offsets are relative to the queued chunk;
            // reader phrases are a single chunk, so they map to the phrase.
            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (utteranceId != null && !utteranceId.startsWith("$baseId-")) return
                listener?.onRangeStart(start, end)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId != null && !utteranceId.startsWith("$baseId-")) return
                Log.w("SeeLessTtsSpeak", "package=$enginePackage speak=ERROR code=$errorCode")
                listener?.onError(
                    DomainError.ProviderFailed("TTS error code=$errorCode", providerId = id)
                )
            }

            // A stopped utterance gets neither onDone nor onError: forward
            // it, or the caller's wait hangs forever (reader: timer fallback).
            // A stale stop from the previous utterance (flushed by this
            // call's QUEUE_FLUSH) must not kill this call: fence by id.
            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId != null && !utteranceId.startsWith("$baseId-")) return
                Log.w("SeeLessTtsSpeak", "package=$enginePackage speak=STOPPED")
                listener?.onStop()
            }
        })

        for ((index, chunk) in chunks.withIndex()) {
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "$baseId-$index"
            val result = tts.speak(chunk, mode, Bundle(), utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                val err = DomainError.ProviderFailed("speak()=$result chunk=$index", providerId = id)
                listener?.onError(err)
                return DomainResult.Err(err)
            }
        }
        return DomainResult.Ok(Unit)
    }

    override fun stop() {
        ttsRef.get()?.stop()
    }

    override suspend fun listVoices(): List<VoiceInfo> {
        val tts = ttsRef.get() ?: return emptyList()
        return try {
            tts.voices?.map { v ->
                VoiceInfo(
                    id = v.name,
                    name = v.name,
                    languageTag = v.locale.toLanguageTag(),
                    quality = VoiceQuality.Unknown,
                )
            }?.also { list ->
                list.forEach {
                    Log.i(
                        "SeeLessVoice",
                        "package=$enginePackage locale=${it.languageTag} name=${it.name}",
                    )
                }
            } ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun shutdown() {
        runCatching { ttsRef.getAndSet(null)?.shutdown() }
        statusRef.set(ProviderStatus.Unavailable("shutdown"))
    }

    companion object {
        private const val TAG = "SeeLessAndroidTts"
    }
}

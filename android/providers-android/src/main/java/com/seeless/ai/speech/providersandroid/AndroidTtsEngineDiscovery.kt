package com.seeless.ai.speech.providersandroid

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Platform TTS discovery + ranking helpers.
 * Source of truth: TextToSpeech.getEngines() (+ TTS_SERVICE cross-check).
 * Known packages are ranking/diagnostics only.
 */
object AndroidTtsEngineDiscovery {
    private const val TAG = "SeeLessTtsDiscovery"

    /** Canonical Google TTS package identity (not a localized display name). */
    const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

    val RANKING = listOf(
        GOOGLE_TTS_PACKAGE,
        "dev.ahmedmohamed.hayaitts",
        "com.k2fsa.sherpa.onnx.tts.engine",
    )

    /**
     * Package present on device (PackageManager). Independent of selected engine,
     * locale, or whether voices are downloaded.
     */
    fun isPackageInstalled(context: Context, packageName: String): Boolean =
        try {
            context.applicationContext.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Throwable) {
            false
        }

    fun isGoogleTtsInstalled(context: Context): Boolean =
        isPackageInstalled(context, GOOGLE_TTS_PACKAGE)

    /** Localized application label when package is installed; otherwise [fallback]. */
    fun applicationLabel(context: Context, packageName: String, fallback: String): String =
        try {
            val pm = context.applicationContext.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
                .ifBlank { fallback }
        } catch (_: Throwable) {
            fallback
        }

    data class EngineInfo(
        val packageName: String,
        val label: String,
    )

    data class Usability(
        val engine: EngineInfo,
        val initSuccess: Boolean,
        val errorMessage: String? = null,
    ) {
        val usable: Boolean get() = initSuccess
    }

    fun discover(context: Context): List<EngineInfo> {
        val app = context.applicationContext
        val pm = app.packageManager
        val map = linkedMapOf<String, EngineInfo>()

        try {
            val probe = TextToSpeech(app, null)
            try {
                @Suppress("DEPRECATION")
                for (info in probe.engines) {
                    val pkg = info.name ?: continue
                    val label = info.label?.toString()?.takeIf { it.isNotBlank() }
                        ?: loadLabel(pm, pkg)
                    map[pkg] = EngineInfo(pkg, label)
                    Log.i(TAG, "engine package=$pkg label=$label discovered=true source=getEngines")
                }
            } finally {
                runCatching { probe.shutdown() }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "getEngines probe failed: ${t.message}")
        }

        try {
            val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
            val services = pm.queryIntentServices(intent, PackageManager.MATCH_ALL)
            for (ri in services) {
                val pkg = ri.serviceInfo?.packageName ?: continue
                if (pkg in map) continue
                val label = loadLabel(pm, pkg)
                map[pkg] = EngineInfo(pkg, label)
                Log.i(TAG, "engine package=$pkg label=$label discovered=true source=TTS_SERVICE")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "TTS_SERVICE query failed: ${t.message}")
        }

        for (pkg in RANKING) {
            if (pkg !in map) {
                val installed = try {
                    pm.getPackageInfo(pkg, 0); true
                } catch (_: Throwable) {
                    false
                }
                Log.i(
                    TAG,
                    "known package=$pkg installed=$installed discovered=false",
                )
            }
        }

        Log.i(TAG, "discovery complete count=${map.size}")
        return map.values.toList()
    }

    /**
     * Probe OnInit for [packageName] then shutdown. Runs on Main (TTS requirement).
     */
    suspend fun probeInit(context: Context, packageName: String): Usability =
        withContext(Dispatchers.Main) {
            val app = context.applicationContext
            val engine = EngineInfo(packageName, loadLabel(app.packageManager, packageName))
            val timed = withTimeoutOrNull(8_000L) {
                suspendCancellableCoroutine { cont ->
                    val ttsBox = arrayOfNulls<TextToSpeech>(1)
                    ttsBox[0] = TextToSpeech(app, { code ->
                        val ok = code == TextToSpeech.SUCCESS
                        Log.i(
                            "SeeLessTtsInit",
                            "package=$packageName status=${if (ok) "SUCCESS" else "ERROR code=$code"}",
                        )
                        if (cont.isActive) {
                            cont.resume(
                                Usability(
                                    engine = engine,
                                    initSuccess = ok,
                                    errorMessage = if (ok) null else "OnInit code=$code",
                                )
                            )
                        }
                        runCatching { ttsBox[0]?.shutdown() }
                    }, packageName)
                    cont.invokeOnCancellation {
                        runCatching { ttsBox[0]?.shutdown() }
                    }
                }
            }
            timed ?: Usability(engine, false, "OnInit timeout").also {
                Log.w("SeeLessTtsInit", "package=$packageName status=TIMEOUT")
            }
        }

    fun rankPackages(packages: List<String>): List<String> {
        val ordered = mutableListOf<String>()
        for (p in RANKING) if (p in packages) ordered.add(p)
        for (p in packages) if (p !in ordered) ordered.add(p)
        return ordered
    }

    private fun loadLabel(pm: PackageManager, pkg: String): String {
        return try {
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Throwable) {
            pkg
        }
    }
}


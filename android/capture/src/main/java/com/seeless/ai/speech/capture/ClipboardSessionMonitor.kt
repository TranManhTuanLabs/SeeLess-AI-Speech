package com.seeless.ai.speech.capture

import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.LatestClipboardSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Observes primary-clip changes via [ClipboardManager.OnPrimaryClipChangedListener].
 *
 * M1 separation:
 * - ClipboardChanged → update [LatestClipboardSnapshot]; promote ActiveText only when
 *   [shouldPromoteActiveText] is true (AutoSpeak ON) or the call is an explicit user capture.
 * - Explicit Capture Clipboard Now → prefer snapshot, else direct read → ActiveText.
 */
class ClipboardSessionMonitor(
    context: Context,
    private val captureCoordinator: CaptureCoordinator,
    private val snapshot: LatestClipboardSnapshot,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val onSessionCreated: (text: String) -> Unit = {},
    private val onReadBlocked: () -> Unit = {},
    private val isEnabled: () -> Boolean = { true },
    /**
     * Fired after a ClipboardChanged callback is observed (platform delivered the event).
     * Used by AutoSpeak to request the M1 focused capture pipeline — not to read/speak here.
     */
    private val onClipChangedEvent: () -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val cm =
        appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    @Volatile
    private var lastFingerprint: String? = null

    @Volatile
    private var registered = false

    private val listener = ClipboardManager.OnPrimaryClipChangedListener {
        val t = SystemClock.elapsedRealtime()
        Log.i(TAG, "clip_changed t=$t enabled=${isEnabled()}")
        if (!isEnabled()) {
            Log.i(TAG, "ACTIVE_BLOCKED")
            return@OnPrimaryClipChangedListener
        }
        scope.launch {
            // Observation only: optional snapshot update; never authoritative speak path
            handleClipChanged()
            onClipChangedEvent()
        }
    }

    fun start() {
        if (registered) {
            Log.i(TAG, "listener_registered already=true")
            Log.i(TAG, "monitoring_started")
            return
        }
        val manager = cm
        if (manager == null) {
            Log.e(TAG, "listener_registered FAILED no_ClipboardManager")
            return
        }
        try {
            manager.addPrimaryClipChangedListener(listener)
            registered = true
            Log.i(TAG, "listener_registered")
            Log.i(TAG, "monitoring_started")
        } catch (t: Throwable) {
            Log.e(TAG, "listener_registered FAILED msg=${t.message}")
        }
    }

    fun stop() {
        if (!registered) {
            Log.i(TAG, "monitoring_stopped already=false")
            return
        }
        try {
            cm?.removePrimaryClipChangedListener(listener)
        } catch (_: Throwable) {
        }
        registered = false
        Log.i(TAG, "monitoring_stopped")
    }

    /**
     * Explicit capture while user invoked Capture Clipboard Now.
     * Prefers [LatestClipboardSnapshot]; falls back to direct getPrimaryClip.
     * Always promotes ActiveText on success.
     */
    suspend fun captureNowIfAllowed(): Boolean = withContext(Dispatchers.Main.immediate) {
        if (!isEnabled()) {
            Log.i(TAG, "ACTIVE_BLOCKED")
            return@withContext false
        }
        val fromSnap = snapshot.peek()
        if (!fromSnap.isNullOrBlank()) {
            Log.i(TAG, "SNAPSHOT_CONSUME len=${fromSnap.length}")
            val consumed = snapshot.consume() ?: fromSnap
            return@withContext promoteActiveText(consumed, fromUserGesture = true)
        }
        Log.i(TAG, "SNAPSHOT_EMPTY fallback_direct_read")
        readClipboard(fromUserGesture = true, promoteActiveText = true)
    }

    private suspend fun handleClipChanged() = withContext(Dispatchers.Main.immediate) {
        if (!isEnabled()) {
            Log.i(TAG, "ACTIVE_BLOCKED")
            return@withContext
        }
        // M2: never promote ActiveText from background event read — focused Activity is authoritative
        readClipboard(fromUserGesture = false, promoteActiveText = false)
    }

    /**
     * Shared clipboard reader.
     * Always updates [LatestClipboardSnapshot] on usable text.
     * Promotes ActiveText only when [promoteActiveText] is true.
     */
    private suspend fun readClipboard(
        fromUserGesture: Boolean,
        promoteActiveText: Boolean,
    ): Boolean {
        val manager = cm ?: return false
        Log.i(TAG, "CLIP_READ_ATTEMPT focusedGesture=$fromUserGesture promote=$promoteActiveText")

        val has = try {
            manager.hasPrimaryClip()
        } catch (t: Throwable) {
            Log.w(TAG, "CLIP_READ_BLOCKED hasPrimaryClip throw=${t.javaClass.simpleName}")
            if (!fromUserGesture) onReadBlocked()
            return false
        }

        val desc = try {
            manager.primaryClipDescription
        } catch (_: Throwable) {
            null
        }
        val mime = desc?.getMimeType(0) ?: "unknown"

        val clip = try {
            manager.primaryClip
        } catch (t: Throwable) {
            Log.w(TAG, "CLIP_READ_BLOCKED getPrimaryClip throw=${t.javaClass.simpleName}")
            if (!fromUserGesture) onReadBlocked()
            return false
        }

        if (clip == null || clip.itemCount == 0) {
            Log.i(TAG, "CLIP_READ_BLOCKED or CLIP_EMPTY has=$has mime=$mime")
            if (!fromUserGesture) onReadBlocked()
            return false
        }

        val raw = try {
            clip.getItemAt(0).coerceToText(appContext)?.toString().orEmpty()
        } catch (t: Throwable) {
            Log.w(TAG, "CLIP_READ_BLOCKED coerce throw=${t.javaClass.simpleName}")
            if (!fromUserGesture) onReadBlocked()
            return false
        }

        val normalized = TextNormalizer.normalize(raw)
        if (!TextNormalizer.isUsable(normalized)) {
            Log.i(TAG, "CLIP_EMPTY after_normalize")
            return false
        }
        if (looksSensitive(normalized)) {
            Log.i(TAG, "CLIP_SENSITIVE len=${normalized.length}")
            return false
        }

        val digest = shortDigest(normalized)
        val fingerprint = "$digest:${normalized.length}"
        if (fingerprint == lastFingerprint) {
            Log.i(TAG, "CLIP_DUPLICATE digest=$digest len=${normalized.length}")
            // Still refresh snapshot so explicit capture can use it
            snapshot.update(normalized)
            return false
        }
        lastFingerprint = fingerprint

        // Observation cache — always
        snapshot.update(normalized)
        Log.i(TAG, "CLIP_READ_SUCCESS digest=$digest len=${normalized.length} mime=$mime snapshot=updated")

        if (!promoteActiveText) {
            Log.i(TAG, "SNAPSHOT_ONLY no_ActiveText no_Speak")
            return true
        }

        return promoteActiveText(normalized, fromUserGesture)
    }

    private fun promoteActiveText(normalized: String, fromUserGesture: Boolean): Boolean {
        return when (
            val result = captureCoordinator.captureFromResult(
                CaptureResult(
                    text = normalized,
                    source = CaptureSource.Clipboard,
                    metadata = CaptureMetadata(capturedAtEpochMs = System.currentTimeMillis()),
                ),
            )
        ) {
            is DomainResult.Ok -> {
                Log.i(TAG, "ACTIVE_TEXT_CREATED digest=${shortDigest(normalized)} len=${normalized.length} userGesture=$fromUserGesture")
                onSessionCreated(normalized)
                true
            }
            is DomainResult.Err -> {
                Log.w(TAG, "ACTIVE_TEXT_FAIL msg=${result.error.message}")
                false
            }
        }
    }

    private fun shortDigest(text: String): String {
        var h = 0
        for (c in text) h = 31 * h + c.code
        return Integer.toHexString(h)
    }

    private fun looksSensitive(text: String): Boolean {
        val t = text.trim()
        if (t.length in 4..8 && t.all { it.isDigit() }) return true
        if (t.length in 6..20 && !t.contains(' ') && t.any { it.isDigit() } && t.any { it.isLetter() }) {
            return true
        }
        return false
    }

    companion object {
        private const val TAG = "SeeLessCapture"
    }
}

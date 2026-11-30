package com.seeless.ai.speech.capture

import android.util.Log
import com.seeless.ai.speech.core.ActiveText
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult

/**
 * Unified text-capture facade for Android 10+/16 privacy model.
 *
 * Paths:
 * 1. Clipboard focused read (input focus)
 * 2. Clipboard listener (may only detect change; content often blocked in background)
 * 3. User-mediated notification → focused re-read
 * 4. Share Intent / ProcessText
 * 5. Manual entry
 *
 * Does not bypass platform clipboard restrictions. Does not poll.
 * Does not own playback or Smart Sidebar.
 */
class TextCaptureEngine(
    private val coordinator: CaptureCoordinator,
    private val clipboardMonitor: ClipboardSessionMonitor?,
    private val isPipelineActive: () -> Boolean,
) {
    /** Focused clipboard path (activity resumed / notification tap). */
    suspend fun captureClipboardFocused(): DomainResult<Unit> {
        if (!isPipelineActive()) {
            Log.i(TAG, "CAPTURE_SKIPPED active_off source=clipboard_focused")
            return DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "SeeLess Active is OFF",
                    source = CaptureSource.Clipboard,
                ),
            )
        }
        val ok = clipboardMonitor?.captureNowIfAllowed() == true
        return if (ok) {
            DomainResult.Ok(Unit)
        } else {
            DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "Clipboard unavailable without focus or empty",
                    source = CaptureSource.Clipboard,
                ),
            )
        }
    }

    fun captureShareOrProcess(result: CaptureResult): DomainResult<ActiveText> {
        if (!isPipelineActive()) {
            Log.i(TAG, "CAPTURE_SKIPPED active_off source=${result.source}")
            return DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "SeeLess Active is OFF",
                    source = result.source,
                ),
            )
        }
        return coordinator.captureFromResult(result)
    }

    fun captureManual(raw: String): DomainResult<ActiveText> {
        if (!isPipelineActive()) {
            Log.i(TAG, "CAPTURE_SKIPPED active_off source=manual")
            return DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "SeeLess Active is OFF",
                    source = CaptureSource.Manual,
                ),
            )
        }
        return coordinator.captureManual(raw)
    }

    companion object {
        private const val TAG = "SeeLessCaptureEngine"
    }
}

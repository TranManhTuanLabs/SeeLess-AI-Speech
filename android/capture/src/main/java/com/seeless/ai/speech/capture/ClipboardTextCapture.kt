package com.seeless.ai.speech.capture

import android.content.ClipboardManager
import android.content.Context
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Controlled clipboard read — only when [capture] is invoked.
 *
 * Rules (locked):
 * - No continuous background polling
 * - No ClipboardManager listener loop that scrapes the clipboard forever
 * - Call only from a user-driven or app-foreground-safe path
 *
 * Platform note: Android restricts background clipboard access.
 * Callers must ensure an appropriate lifecycle (e.g. activity resumed,
 * explicit user action, or share/process-text entry) before invoking.
 */
class ClipboardTextCapture(
    context: Context,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : TextCapture {

    private val appContext = context.applicationContext

    override suspend fun capture(
        source: CaptureSource,
    ): DomainResult<CaptureResult> = withContext(Dispatchers.Main.immediate) {
        if (source != CaptureSource.Clipboard && source != CaptureSource.Unknown) {
            return@withContext DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "ClipboardTextCapture only handles Clipboard source",
                    source = source,
                )
            )
        }

        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@withContext DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "ClipboardManager unavailable",
                    source = CaptureSource.Clipboard,
                )
            )

        // Single explicit read — not a poll loop
        val clip = cm.primaryClip
        if (clip == null || clip.itemCount == 0) {
            return@withContext DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "Clipboard is empty",
                    source = CaptureSource.Clipboard,
                )
            )
        }

        val item = clip.getItemAt(0)
        val raw = try {
            item.coerceToText(appContext)?.toString().orEmpty()
        } catch (t: Throwable) {
            return@withContext DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "Failed to read clipboard text: ${t.message ?: t::class.java.simpleName}",
                    source = CaptureSource.Clipboard,
                )
            )
        }

        val normalized = TextNormalizer.normalize(raw)
        if (normalized.isEmpty()) {
            return@withContext DomainResult.Err(
                DomainError.EmptyText("Clipboard text is blank after normalization")
            )
        }

        val label = clip.description?.label?.toString()
        DomainResult.Ok(
            CaptureResult(
                text = normalized,
                source = CaptureSource.Clipboard,
                metadata = CaptureMetadata(
                    capturedAtEpochMs = clock(),
                    notes = label,
                ),
            )
        )
    }
}

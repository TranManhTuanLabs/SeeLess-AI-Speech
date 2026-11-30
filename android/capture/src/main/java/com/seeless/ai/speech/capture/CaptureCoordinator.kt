package com.seeless.ai.speech.capture

import com.seeless.ai.speech.core.ActiveText
import com.seeless.ai.speech.core.ActiveTextHolder
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult

/**
 * Bridges capture → ActiveText.
 *
 * Does not start speech, choose providers, or show Bubble.
 * Callers (Activity, future Bubble action, Speak screen) decide when to capture.
 */
class CaptureCoordinator(
    private val clipboardCapture: TextCapture,
    private val activeTextHolder: ActiveTextHolder,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    /**
     * Explicit clipboard capture path (user/app-triggered only).
     */
    suspend fun captureClipboard(): DomainResult<ActiveText> {
        return when (val result = clipboardCapture.capture(CaptureSource.Clipboard)) {
            is DomainResult.Ok -> commit(result.value)
            is DomainResult.Err -> result
        }
    }

    /**
     * Share / ProcessText / manual string path.
     */
    fun captureFromResult(result: CaptureResult): DomainResult<ActiveText> = commit(result)

    fun captureManual(raw: String): DomainResult<ActiveText> {
        val normalized = TextNormalizer.normalize(raw)
        if (normalized.isEmpty()) {
            return DomainResult.Err(DomainError.EmptyText())
        }
        return commit(
            CaptureResult(
                text = normalized,
                source = CaptureSource.Manual,
                metadata = CaptureMetadata(capturedAtEpochMs = clock()),
            )
        )
    }

    private fun commit(result: CaptureResult): DomainResult<ActiveText> {
        if (!result.isUsable) {
            return DomainResult.Err(DomainError.EmptyText())
        }
        val active = ActiveText(
            value = result.text,
            source = result.source,
            createdAtEpochMs = result.metadata.capturedAtEpochMs.takeIf { it > 0 } ?: clock(),
        )
        activeTextHolder.set(active)
        return DomainResult.Ok(active)
    }
}

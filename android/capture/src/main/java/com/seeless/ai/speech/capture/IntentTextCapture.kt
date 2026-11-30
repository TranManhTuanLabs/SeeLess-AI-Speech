package com.seeless.ai.speech.capture

import android.content.Intent
import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainError
import com.seeless.ai.speech.core.DomainResult

/**
 * Parses Share / ProcessText (and related) intents into [CaptureResult].
 * Pure parsing — no clipboard access, no polling.
 */
object IntentTextCapture {

    fun fromIntent(
        intent: Intent?,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): DomainResult<CaptureResult> {
        if (intent == null) {
            return DomainResult.Err(
                DomainError.CaptureFailed("Intent is null", CaptureSource.Unknown)
            )
        }

        val action = intent.action
        return when (action) {
            Intent.ACTION_SEND -> parseShare(intent, nowEpochMs)
            Intent.ACTION_PROCESS_TEXT -> parseProcessText(intent, nowEpochMs)
            else -> DomainResult.Err(
                DomainError.CaptureFailed(
                    message = "Unsupported intent action: $action",
                    source = CaptureSource.Unknown,
                )
            )
        }
    }

    private fun parseShare(intent: Intent, nowEpochMs: Long): DomainResult<CaptureResult> {
        val raw = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: ""
        val normalized = TextNormalizer.normalize(raw)
        if (normalized.isEmpty()) {
            return DomainResult.Err(DomainError.EmptyText("Share intent has no usable text"))
        }
        return DomainResult.Ok(
            CaptureResult(
                text = normalized,
                source = CaptureSource.Share,
                metadata = CaptureMetadata(
                    capturedAtEpochMs = nowEpochMs,
                    packageName = intent.`package`,
                    notes = "ACTION_SEND",
                ),
            )
        )
    }

    private fun parseProcessText(intent: Intent, nowEpochMs: Long): DomainResult<CaptureResult> {
        val raw = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        val normalized = TextNormalizer.normalize(raw)
        if (normalized.isEmpty()) {
            return DomainResult.Err(DomainError.EmptyText("ProcessText has no usable text"))
        }
        val readonly = intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        return DomainResult.Ok(
            CaptureResult(
                text = normalized,
                source = CaptureSource.ProcessText,
                metadata = CaptureMetadata(
                    capturedAtEpochMs = nowEpochMs,
                    notes = if (readonly) "PROCESS_TEXT_READONLY" else "PROCESS_TEXT",
                ),
            )
        )
    }
}

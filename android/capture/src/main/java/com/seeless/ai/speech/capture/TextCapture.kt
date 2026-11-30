package com.seeless.ai.speech.capture

import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainResult

/**
 * Text capture boundary.
 *
 * Continuous uncontrolled background clipboard polling is forbidden.
 * See CONTRACTS/TEXT_CAPTURE.md, FEATURES/TEXT_CAPTURE.md
 */
interface TextCapture {
    suspend fun capture(source: CaptureSource = CaptureSource.Clipboard): DomainResult<CaptureResult>
}

data class CaptureResult(
    val text: String,
    val source: CaptureSource,
    val metadata: CaptureMetadata = CaptureMetadata(),
) {
    val isUsable: Boolean get() = text.isNotBlank()
}

data class CaptureMetadata(
    val capturedAtEpochMs: Long = 0L,
    val packageName: String? = null,
    val notes: String? = null,
)

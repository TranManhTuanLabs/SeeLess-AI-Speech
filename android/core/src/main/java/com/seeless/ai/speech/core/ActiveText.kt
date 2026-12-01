package com.seeless.ai.speech.core

/**
 * Session-oriented current text. Not a History / SavedText library.
 *
 * Ownership rules (locked docs):
 * - Created from capture or manual Speak submission
 * - New capture may create a new context or explicitly replace the current one
 * - May be released when product rules apply (no timed release)
 * - Never persisted as a text library
 *
 * See FEATURES/TEXT_CAPTURE.md, AI_CONTEXT.md, CONTRACTS/TEXT_CAPTURE.md
 */
data class ActiveText(
    val value: String,
    val source: CaptureSource = CaptureSource.Unknown,
    val id: String = newActiveTextId(),
    val createdAtEpochMs: Long = 0L,
) {
    val isBlank: Boolean get() = value.isBlank()
    val isUsable: Boolean get() = value.isNotBlank()

    fun normalized(): ActiveText = copy(value = value.trim())

    companion object {
        fun fromCapture(
            raw: String,
            source: CaptureSource,
            nowEpochMs: Long = 0L,
        ): ActiveText? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return ActiveText(
                value = trimmed,
                source = source,
                createdAtEpochMs = nowEpochMs,
            )
        }
    }
}

internal fun newActiveTextId(): String =
    "at-${System.nanoTime().toString(16)}"

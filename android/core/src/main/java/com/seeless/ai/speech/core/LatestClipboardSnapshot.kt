package com.seeless.ai.speech.core

/**
 * Lightweight latest-clipboard observation cache.
 *
 * Distinct from [ActiveText]: a ClipboardChanged event may update this snapshot
 * without promoting a speech session when AutoSpeak is OFF.
 *
 * Not History. Not persistent storage.
 */
class LatestClipboardSnapshot {
    @Volatile
    private var text: String? = null

    @Volatile
    private var updatedAtEpochMs: Long = 0L

    fun update(normalizedText: String, nowEpochMs: Long = System.currentTimeMillis()) {
        if (normalizedText.isBlank()) return
        text = normalizedText
        updatedAtEpochMs = nowEpochMs
    }

    /** Returns and clears the snapshot (consume-once for explicit capture). */
    fun consume(): String? {
        val t = text
        text = null
        updatedAtEpochMs = 0L
        return t
    }

    /** Peek without clearing. */
    fun peek(): String? = text

    fun clear() {
        text = null
        updatedAtEpochMs = 0L
    }

    val hasUsable: Boolean
        get() = !text.isNullOrBlank()

    /** Diagnostic only — never exposes raw text. */
    fun debugLength(): Int = text?.length ?: 0

    fun debugUpdatedAtEpochMs(): Long = updatedAtEpochMs
}


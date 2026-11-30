package com.seeless.ai.speech.providersandroid

import android.speech.tts.TextToSpeech

/**
 * Split long text into utterance-sized chunks for Android TextToSpeech.
 *
 * Android rejects / fails utterances longer than [TextToSpeech.getMaxSpeechInputLength]
 * (typically 4000). Speech content is never truncated — only split for queueing.
 */
object TtsTextChunker {

    /** Prefer leaving headroom under the framework max. */
    fun effectiveLimit(maxSpeechInputLength: Int = TextToSpeech.getMaxSpeechInputLength()): Int {
        val raw = maxSpeechInputLength.coerceAtLeast(500)
        return (raw - 32).coerceAtLeast(400)
    }

    fun chunk(text: String, maxLen: Int = effectiveLimit()): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.length <= maxLen) return listOf(trimmed)

        val out = ArrayList<String>()
        var start = 0
        val n = trimmed.length
        while (start < n) {
            while (start < n && trimmed[start].isWhitespace()) start++
            if (start >= n) break
            var end = (start + maxLen).coerceAtMost(n)
            if (end < n) {
                val window = trimmed.substring(start, end)
                val breakRel = findBreak(window)
                if (breakRel != null) {
                    end = start + breakRel
                }
            }
            if (end <= start) end = (start + maxLen).coerceAtMost(n)
            val piece = trimmed.substring(start, end).trim()
            if (piece.isNotEmpty()) out.add(piece)
            start = end
        }
        return out.ifEmpty { listOf(trimmed.take(maxLen)) }
    }

    /**
     * Prefer paragraph → sentence → whitespace break in the latter half of the window.
     * Returns exclusive end index relative to [window], or null.
     */
    private fun findBreak(window: String): Int? {
        val min = window.length / 3
        val candidates = listOf("\n\n", "\n", ". ", "! ", "? ", "。", "！", "？", "; ", ", ", " ")
        var best = -1
        for (sep in candidates) {
            val idx = window.lastIndexOf(sep)
            if (idx >= min) {
                val end = idx + sep.length
                if (end > best) best = end
                // Prefer stronger breaks (earlier in list) once found in range
                if (sep == "\n\n" || sep == "\n" || sep.startsWith(".")) break
            }
        }
        return if (best > min) best else null
    }
}

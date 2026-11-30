package com.seeless.ai.speech.capture

/**
 * Lightweight text cleanup before ActiveText creation.
 * Does not perform language detection or AI transforms.
 */
object TextNormalizer {
    fun normalize(raw: String): String {
        return raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
            .replace(Regex("\n{3,}"), "\n\n")
    }

    fun isUsable(text: String): Boolean = normalize(text).isNotEmpty()
}

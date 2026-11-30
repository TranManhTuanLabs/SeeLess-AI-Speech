package com.seeless.ai.speech.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun normalize_trimsAndCollapsesBlankLines() {
        // Input with CRLF blank lines; normalize collapses them to one blank line.
        val input = "  Hello\r\n\r\n\r\nWorld  "
        assertEquals("Hello\n\nWorld", TextNormalizer.normalize(input))
    }

    @Test
    fun isUsable_falseForBlank() {
        assertFalse(TextNormalizer.isUsable("   "))
        assertTrue(TextNormalizer.isUsable("a"))
    }
}

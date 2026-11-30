package com.seeless.ai.speech.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun normalize_trimsAndCollapsesBlankLines() {
        val input = "  Hello\r\n\r\n\r\nWorld  "
        // In source we use real escapes
        val real = "  Hello


World  "
        assertEquals("Hello

World", TextNormalizer.normalize(real))
    }

    @Test
    fun isUsable_falseForBlank() {
        assertFalse(TextNormalizer.isUsable("   "))
        assertTrue(TextNormalizer.isUsable("a"))
    }
}

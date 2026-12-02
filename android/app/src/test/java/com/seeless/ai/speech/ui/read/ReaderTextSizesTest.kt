package com.seeless.ai.speech.ui.read

import org.junit.Assert.assertEquals
import org.junit.Test

// Around-text size (Mac-style % of the focus size) + Context size options.
class ReaderTextSizesTest {

    @Test
    fun `default 40 percent of 28sp floors at 12sp`() {
        assertEquals(12f, aroundFontSizeSp(28f, 0.40f), 0.001f)
    }

    @Test
    fun `50 percent of 40sp is 20sp`() {
        assertEquals(20f, aroundFontSizeSp(40f, 0.50f), 0.001f)
    }

    @Test
    fun `100 percent keeps the focus size`() {
        assertEquals(72f, aroundFontSizeSp(72f, 1.0f), 0.001f)
    }

    @Test
    fun `25 percent of 14sp floors at 12sp`() {
        assertEquals(12f, aroundFontSizeSp(14f, 0.25f), 0.001f)
    }

    @Test
    fun `ratio maps to the nearest Mac option`() {
        assertEquals(3, contextSizeOptionIndex(0.40f))
        assertEquals(0, contextSizeOptionIndex(0.25f))
        assertEquals(7, contextSizeOptionIndex(1.0f))
        assertEquals(4, contextSizeOptionIndex(0.47f))
    }
}

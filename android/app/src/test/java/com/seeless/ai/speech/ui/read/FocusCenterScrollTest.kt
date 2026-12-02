package com.seeless.ai.speech.ui.read

import org.junit.Assert.assertEquals
import org.junit.Test

// Paused Focus 1: scrubbing scrolls the focus line back to the middle.
class FocusCenterScrollTest {

    @Test
    fun `chunk below middle scrolls down by the gap`() {
        assertEquals(100, focusCenterScrollTarget(0, 600f, 1000f, 2000))
    }

    @Test
    fun `chunk above middle scrolls up`() {
        assertEquals(100, focusCenterScrollTarget(300, 300f, 1000f, 2000))
    }

    @Test
    fun `target clamps to the scroll range`() {
        assertEquals(0, focusCenterScrollTarget(0, 100f, 1000f, 2000))
        assertEquals(2000, focusCenterScrollTarget(1900, 900f, 1000f, 2000))
    }
}

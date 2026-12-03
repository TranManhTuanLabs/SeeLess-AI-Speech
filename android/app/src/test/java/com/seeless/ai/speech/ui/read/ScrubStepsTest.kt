package com.seeless.ai.speech.ui.read

import org.junit.Assert.assertEquals
import org.junit.Test

// Scrub direction: drag right = forward, drag left = back (live test
// 2026-12-02: the page-turn direction felt backwards, so it was reversed).
class ScrubStepsTest {

    @Test
    fun `drag right steps forward and keeps the leftover`() {
        assertEquals(2 to 5f, scrubSteps(25f, 10f))
    }

    @Test
    fun `drag left steps back and keeps the leftover`() {
        assertEquals(-2 to -5f, scrubSteps(-25f, 10f))
    }

    @Test
    fun `sub-threshold drag earns no step`() {
        assertEquals(0 to 7f, scrubSteps(7f, 10f))
        assertEquals(0 to -7f, scrubSteps(-7f, 10f))
    }

    @Test
    fun `exact threshold earns one step with no leftover`() {
        assertEquals(1 to 0f, scrubSteps(10f, 10f))
        assertEquals(-1 to 0f, scrubSteps(-10f, 10f))
    }
}

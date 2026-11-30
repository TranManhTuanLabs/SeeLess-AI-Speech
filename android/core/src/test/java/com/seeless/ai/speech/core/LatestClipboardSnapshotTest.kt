package com.seeless.ai.speech.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LatestClipboardSnapshotTest {
    @Test
    fun update_and_peek() {
        val s = LatestClipboardSnapshot()
        assertFalse(s.hasUsable)
        s.update("hello")
        assertTrue(s.hasUsable)
        assertEquals("hello", s.peek())
        assertEquals("hello", s.peek()) // peek does not clear
    }

    @Test
    fun consume_clears() {
        val s = LatestClipboardSnapshot()
        s.update("B")
        assertEquals("B", s.consume())
        assertNull(s.peek())
        assertFalse(s.hasUsable)
    }

    @Test
    fun blank_ignored() {
        val s = LatestClipboardSnapshot()
        s.update("   ")
        assertFalse(s.hasUsable)
    }
}

package com.seeless.ai.speech.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveTextTest {

    @Test
    fun fromCapture_rejectsBlank() {
        assertNull(ActiveText.fromCapture("   ", CaptureSource.Clipboard))
        assertNull(ActiveText.fromCapture("", CaptureSource.Manual))
    }

    @Test
    fun fromCapture_trimsAndSetsSource() {
        val at = ActiveText.fromCapture("  Hello  ", CaptureSource.Clipboard, nowEpochMs = 42L)
        assertNotNull(at)
        assertEquals("Hello", at!!.value)
        assertEquals(CaptureSource.Clipboard, at.source)
        assertEquals(42L, at.createdAtEpochMs)
        assertTrue(at.isUsable)
    }

    @Test
    fun normalized_trimsValue() {
        val at = ActiveText(value = "  x  ", source = CaptureSource.Share).normalized()
        assertEquals("x", at.value)
    }
}

package com.seeless.ai.speech.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveTextHolderTest {

    @Test
    fun replaceFromCapture_setsCurrent() {
        val holder = InMemoryActiveTextHolder()
        val result = holder.replaceFromCapture("SeeLess", CaptureSource.Clipboard)
        assertTrue(result.isOk)
        assertEquals("SeeLess", holder.current?.value)
    }

    @Test
    fun replaceFromCapture_empty_isError_andDoesNotSet() {
        val holder = InMemoryActiveTextHolder()
        val result = holder.replaceFromCapture("   ", CaptureSource.Clipboard)
        assertTrue(result.isErr)
        assertNull(holder.current)
    }

    @Test
    fun set_replacesPrevious_clear_releases() {
        val holder = InMemoryActiveTextHolder()
        holder.set(ActiveText("one", CaptureSource.Manual))
        holder.set(ActiveText("two", CaptureSource.Manual))
        assertEquals("two", holder.current?.value)
        holder.clear()
        assertNull(holder.current)
    }

    @Test
    fun set_blank_clearsUsableCurrent() {
        val holder = InMemoryActiveTextHolder()
        holder.set(ActiveText("ok", CaptureSource.Manual))
        holder.set(ActiveText("  ", CaptureSource.Manual))
        assertNull(holder.current)
    }
}

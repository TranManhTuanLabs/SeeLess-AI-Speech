package com.seeless.ai.speech.ui.read

import org.junit.Assert.assertEquals
import org.junit.Test

// Tests for the own-selection math (round C): offset -> word, word span,
// and range -> text. The gesture + drawing are live-test only.
class ReaderSelectionTest {

    // "hello world again", single spaces — the same join the reader uses.
    private val ranges = listOf(0..4, 6..10, 12..16)
    private val text = "hello world again"

    @Test
    fun wordIndexForOffset_insideWord() {
        assertEquals(1, wordIndexForOffset(8, ranges))
    }

    @Test
    fun wordIndexForOffset_onSpacePicksWordToLeft() {
        assertEquals(0, wordIndexForOffset(5, ranges))
    }

    @Test
    fun wordIndexForOffset_atWordStart() {
        assertEquals(2, wordIndexForOffset(12, ranges))
    }

    @Test
    fun wordIndexForOffset_pastEndPicksLastWord() {
        assertEquals(2, wordIndexForOffset(99, ranges))
    }

    @Test
    fun wordIndexForOffset_emptyRangesIsMinusOne() {
        assertEquals(-1, wordIndexForOffset(0, emptyList()))
    }

    @Test
    fun selectionRangeForWords_forwardDrag() {
        assertEquals(6..16, selectionRangeForWords(1, 2, ranges))
    }

    @Test
    fun selectionRangeForWords_backwardDrag() {
        assertEquals(6..16, selectionRangeForWords(2, 1, ranges))
    }

    @Test
    fun selectionRangeForWords_singleWord() {
        assertEquals(0..4, selectionRangeForWords(0, 0, ranges))
    }

    @Test
    fun selectionTextForRange_multiWord() {
        assertEquals("world again", selectionTextForRange(text, 6..16))
    }

    @Test
    fun selectionTextForRange_singleWord() {
        assertEquals("hello", selectionTextForRange(text, 0..4))
    }

    @Test
    fun selectionTextForRange_clampsPastEnd() {
        assertEquals("again", selectionTextForRange(text, 12..99))
    }

    @Test
    fun selectionTextForRange_emptyRangeIsEmpty() {
        assertEquals("", selectionTextForRange(text, 5..4))
    }
}

package com.seeless.ai.speech.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// TokenIndexMap: partitions, lookups, clamping, char offsets.
class TokenIndexMapTest {

    private val text = RsvpEngineTest.SAMPLE
    private val map = RsvpEngine.buildTokenMap(text, chunkSize = 1)

    @Test
    fun `every unit list partitions the words exactly once in order`() {
        assertEquals(14, map.totalWords)
        for (units in listOf(map.slides, map.phrases, map.lines, map.sentences)) {
            assertEquals(14, units.sumOf { it.wordCount })
            var next = 0
            for (unit in units) {
                assertEquals(next, unit.startWordIndex)
                next += unit.wordCount
            }
        }
    }

    @Test
    fun `lookups find the unit containing the word`() {
        assertEquals(5, map.slideIndexForWord(5))
        assertEquals(0, map.phraseIndexForWord(2))
        assertEquals(1, map.phraseIndexForWord(3))
        assertEquals(0, map.lineIndexForWord(11))
        assertEquals(1, map.lineIndexForWord(12))
        assertEquals(1, map.sentenceIndexForWord(13))
    }

    @Test
    fun `word index clamps to the first and last word`() {
        assertEquals(0, map.slideIndexForWord(-5))
        assertEquals(13, map.slideIndexForWord(999))
    }

    @Test
    fun `range getters clamp and empty maps return zero ranges`() {
        assertEquals(TokenRange(0, 1), map.slideRange(0))
        assertEquals(TokenRange(13, 1), map.slideRange(999))
        val empty = RsvpEngine.buildTokenMap("", chunkSize = 1)
        assertEquals(0, empty.slideIndexForWord(0))
        assertEquals(TokenRange(0, 0), empty.slideRange(0))
        assertEquals(TokenRange(0, 0), empty.phraseRange(0))
    }

    @Test
    fun `char offset maps to the word starting at or before it`() {
        val small = RsvpEngine.buildTokenMap("Hello world", chunkSize = 1)
        assertEquals(0, small.wordIndexForCharOffset(0))
        assertEquals(0, small.wordIndexForCharOffset(4))
        assertEquals(1, small.wordIndexForCharOffset(6))
        assertEquals(1, small.wordIndexForCharOffset(10))
    }

    @Test
    fun `binary search lookups agree with a linear scan`() {
        val longText = (1..200).joinToString(" ") { "w$it." }
        val longMap = RsvpEngine.buildTokenMap(longText, chunkSize = 3)
        for (word in 0 until longMap.totalWords) {
            val expected = longMap.slides.indexOfLast { it.startWordIndex <= word }
            assertEquals(expected, longMap.slideIndexForWord(word))
        }
    }

    @Test
    fun `token range contains works`() {
        assertTrue(TokenRange(3, 11).contains(3))
        assertTrue(TokenRange(3, 11).contains(13))
        assertTrue(!TokenRange(3, 11).contains(14))
        assertTrue(!TokenRange(3, 11).contains(2))
    }
}

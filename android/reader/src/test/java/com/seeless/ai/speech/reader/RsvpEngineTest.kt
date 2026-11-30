package com.seeless.ai.speech.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// RsvpEngine: tokenizer, phrases, lines, sentences, delays, ORP, document.
class RsvpEngineTest {

    @Test
    fun `empty and blank text has no words`() {
        assertTrue(RsvpEngine.splitParagraphs(null).isEmpty())
        assertTrue(RsvpEngine.splitParagraphs("").isEmpty())
        assertTrue(RsvpEngine.splitParagraphs("   \n  ").isEmpty())
    }

    @Test
    fun `words keep char spans into the original text`() {
        val text = "Hello world"
        val paras = RsvpEngine.splitParagraphs(text)
        assertEquals(1, paras.size)
        assertEquals("Hello", paras[0][0].text)
        assertEquals(0, paras[0][0].charStart)
        assertEquals(5, paras[0][0].charEnd)
        assertEquals("world", paras[0][1].text)
        assertEquals(6, paras[0][1].charStart)
        assertEquals(11, paras[0][1].charEnd)
        // Round-trip: span slices the original word back out.
        for (word in paras.flatten()) {
            assertEquals(word.text, text.substring(word.charStart, word.charEnd))
        }
    }

    @Test
    fun `blank line separates paragraphs`() {
        val paras = RsvpEngine.splitParagraphs("one two\n\nthree four")
        assertEquals(2, paras.size)
        assertEquals(listOf("one", "two"), paras[0].map { it.text })
        assertEquals(listOf("three", "four"), paras[1].map { it.text })
    }

    @Test
    fun `whitespace-only line also separates paragraphs`() {
        val paras = RsvpEngine.splitParagraphs("one\n   \ntwo")
        assertEquals(2, paras.size)
    }

    @Test
    fun `sentence and clause endings`() {
        assertTrue(RsvpEngine.isSentenceEnd("three."))
        assertTrue(RsvpEngine.isSentenceEnd("what?"))
        assertTrue(RsvpEngine.isSentenceEnd("wow!"))
        assertTrue(!RsvpEngine.isSentenceEnd("three,"))
        assertTrue(RsvpEngine.isClauseEnd("one,"))
        assertTrue(RsvpEngine.isClauseEnd("two;"))
        assertTrue(RsvpEngine.isClauseEnd("three:"))
        assertTrue(!RsvpEngine.isClauseEnd("three."))
    }

    @Test
    fun `numbers`() {
        assertTrue(RsvpEngine.isNumber("2026"))
        assertTrue(RsvpEngine.isNumber("1,000"))
        assertTrue(RsvpEngine.isNumber("3.14"))
        assertTrue(!RsvpEngine.isNumber("1st"))
        assertTrue(!RsvpEngine.isNumber("abc"))
    }

    @Test
    fun `slides break early at sentence end`() {
        val paras = RsvpEngine.splitParagraphs(SAMPLE)
        val slides = RsvpEngine.buildSlides(paras, chunkSize = 3)
        assertEquals(
            listOf(
                TokenRange(0, 3),
                TokenRange(3, 3),
                TokenRange(6, 3),
                TokenRange(9, 3),
                TokenRange(12, 2),
            ),
            slides,
        )
    }

    @Test
    fun `phrases end at sentence and clause words`() {
        val paras = RsvpEngine.splitParagraphs("One two, three four. Five six")
        val phrases = RsvpEngine.buildPhrases(paras)
        assertEquals(3, phrases.size)
        assertEquals("One two,", phrases[0].text)
        assertEquals("three four.", phrases[1].text)
        assertEquals("Five six", phrases[2].text)
    }

    @Test
    fun `long sentence splits at the 20 word phrase cap`() {
        val text = (1..25).joinToString(" ") { "word$it" }
        val paras = RsvpEngine.splitParagraphs(text)
        val phrases = RsvpEngine.buildPhrases(paras)
        assertEquals(2, phrases.size)
        assertEquals(20, phrases[0].wordCount)
        assertEquals(5, phrases[1].wordCount)
    }

    @Test
    fun `lines hold at most 12 words`() {
        val paras = RsvpEngine.splitParagraphs(SAMPLE)
        val lines = RsvpEngine.buildLines(paras)
        assertEquals(listOf(TokenRange(0, 12), TokenRange(12, 2)), lines)
    }

    @Test
    fun `sentences end at paragraph end without punctuation`() {
        val paras = RsvpEngine.splitParagraphs("One two three\n\nFour five")
        val sentences = RsvpEngine.buildSentenceRanges(paras)
        assertEquals(listOf(TokenRange(0, 3), TokenRange(3, 2)), sentences)
    }

    @Test
    fun `plain word delay is 60000 per wpm minus overhead`() {
        // 500 WPM: 120ms base - 30ms overhead = 90ms.
        assertEquals(90L, RsvpEngine.computeSlideDelay(listOf("One"), false, 500, 1))
    }

    @Test
    fun `micro-pause extras apply per word`() {
        // Number +0.5: 120 * 1.5 - 30 = 150ms.
        assertEquals(150L, RsvpEngine.computeSlideDelay(listOf("1,000"), false, 500, 1))
        // Sentence end +1.1: 120 * 2.1 - 30 = 222ms.
        assertEquals(222L, RsvpEngine.computeSlideDelay(listOf("three."), false, 500, 1))
        // Clause +0.9 and long word +0.5 stack: 120 * 2.4 - 30 = 258ms.
        assertEquals(
            258L,
            RsvpEngine.computeSlideDelay(listOf("antidisestablishmentarianism,"), false, 500, 1),
        )
    }

    @Test
    fun `micro-pauses turn off when chunk times wpm is at most 100`() {
        // 50 WPM x chunk 1 = 50: plain 60000/50 - 30 = 1170ms, no extras.
        assertEquals(1170L, RsvpEngine.computeSlideDelay(listOf("three."), false, 50, 1))
    }

    @Test
    fun `slide delay floors at 50ms`() {
        // 2000 WPM: 30ms base - 30ms overhead = 0 -> floor 50ms.
        assertEquals(50L, RsvpEngine.computeSlideDelay(listOf("One"), false, 2000, 1))
    }

    @Test
    fun `line delay has no micro-pauses`() {
        assertEquals(240L, RsvpEngine.computeLineDelay(2, 500))
    }

    @Test
    fun `orp pivot`() {
        assertEquals(2, RsvpEngine.pivotCharIndex("hello"))
        assertEquals(1, RsvpEngine.pivotCharIndex("hi"))
        assertEquals(0, RsvpEngine.pivotCharIndex("a"))
        assertEquals(-1, RsvpEngine.pivotCharIndex(""))
        assertEquals(1, RsvpEngine.pivotWordIndex(3))
        assertEquals(0, RsvpEngine.pivotWordIndex(1))
    }

    @Test
    fun `document total duration sums slide delays`() {
        val doc = RsvpEngine.build(SAMPLE, wpm = 500, chunkSize = 1)
        assertEquals(14, doc.totalWords)
        assertEquals(14, doc.slideDelaysMs.size)
        assertEquals(doc.slideDelaysMs.sum(), doc.totalDurationMs)
        assertEquals("One two three.", doc.slideText(0))
        assertEquals(0, doc.remainingDurationMs(14))
    }

    @Test
    fun `pause context is plus minus 150 words`() {
        val text = (1..400).joinToString(" ") { "w$it" }
        val doc = RsvpEngine.build(text, wpm = 500, chunkSize = 1)
        val ctx = doc.context(200)
        assertEquals(150, ctx.currentStart)
        assertEquals(301, ctx.words.size)
        assertEquals(1, ctx.currentCount)
    }

    companion object {
        const val SAMPLE =
            "One two three. Four five six seven eight nine ten eleven twelve thirteen fourteen."
    }
}

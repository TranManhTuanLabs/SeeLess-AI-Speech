package com.seeless.ai.speech.ui.read

// Own text selection (round C): the reader no longer uses Compose's
// SelectionContainer — its copy-readback died 18/18 on device while the
// menu stayed up, and round-B logging proved the Text never leaves
// composition in the failing window, so the death is not observable or
// fixable from our side. The reader tracks long-press + drag itself and
// captures the text while the selection is alive. These helpers are the
// pure offset/word math (unit-testable, no Android/Compose types); the
// gesture tracking + highlight drawing live in ReaderContent.kt.

/** Word index at a char offset: the word at or before it (a tap on a space picks the word to its left); -1 when there is no word. */
fun wordIndexForOffset(offset: Int, wordRanges: List<IntRange>): Int =
    wordRanges.indexOfLast { it.first <= offset }

/** Whole-word char range (inclusive) spanning the anchor word to the end word, either order — a drag can run backwards. Callers pass valid word indices. */
fun selectionRangeForWords(anchorWord: Int, endWord: Int, wordRanges: List<IntRange>): IntRange {
    val first = minOf(anchorWord, endWord)
    val last = maxOf(anchorWord, endWord)
    return wordRanges[first].first..wordRanges[last].last
}

/** Text of an inclusive char range, clamped to the string. */
fun selectionTextForRange(text: String, range: IntRange): String {
    val start = range.first.coerceIn(0, text.length)
    val end = (range.last + 1).coerceIn(0, text.length)
    return if (end <= start) "" else text.substring(start, end)
}

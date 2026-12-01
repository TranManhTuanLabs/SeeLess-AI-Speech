package com.seeless.ai.speech.reader

// Token map: every unit list (slides, phrases, lines, sentences) partitions
// the words exactly once, in order. Ported from TransPeek-Windows
// TokenIndexMap; char spans are new (Android onRangeStart mapping).
data class TokenRange(val startWordIndex: Int, val wordCount: Int) {
    val endWordIndexExclusive: Int get() = startWordIndex + wordCount

    fun contains(wordIndex: Int): Boolean =
        wordIndex in startWordIndex until endWordIndexExclusive
}

data class TokenIndexMap(
    val words: List<String>,
    val wordCharSpans: List<IntRange>,
    val slides: List<TokenRange>,
    val phrases: List<TokenRange>,
    val lines: List<TokenRange>,
    val sentences: List<TokenRange>,
) {
    val totalWords: Int get() = words.size

    fun slideIndexForWord(wordIndex: Int): Int = indexForWord(slides, wordIndex)
    fun phraseIndexForWord(wordIndex: Int): Int = indexForWord(phrases, wordIndex)
    fun lineIndexForWord(wordIndex: Int): Int = indexForWord(lines, wordIndex)
    fun sentenceIndexForWord(wordIndex: Int): Int = indexForWord(sentences, wordIndex)

    fun slideRange(index: Int): TokenRange = rangeOrEmpty(slides, index)
    fun phraseRange(index: Int): TokenRange = rangeOrEmpty(phrases, index)
    fun lineRange(index: Int): TokenRange = rangeOrEmpty(lines, index)
    fun sentenceRange(index: Int): TokenRange = rangeOrEmpty(sentences, index)

    /** Word index for a char offset: last word starting at or before it. */
    fun wordIndexForCharOffset(charOffset: Int): Int {
        if (wordCharSpans.isEmpty()) return 0
        var lo = 0
        var hi = wordCharSpans.size - 1
        var ans = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (wordCharSpans[mid].first <= charOffset) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    // Lookup = last unit starting at or before the word (binary search).
    private fun indexForWord(ranges: List<TokenRange>, wordIndex: Int): Int {
        if (ranges.isEmpty() || words.isEmpty()) return 0
        val clamped = wordIndex.coerceIn(0, words.size - 1)
        var lo = 0
        var hi = ranges.size - 1
        var ans = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (ranges[mid].startWordIndex <= clamped) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    // Out-of-range index clamps; empty list means "no words" (0, 0).
    private fun rangeOrEmpty(ranges: List<TokenRange>, index: Int): TokenRange =
        if (ranges.isEmpty()) TokenRange(0, 0)
        else ranges[index.coerceIn(0, ranges.size - 1)]
}

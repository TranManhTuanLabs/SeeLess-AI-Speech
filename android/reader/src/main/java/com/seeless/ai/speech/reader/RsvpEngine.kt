package com.seeless.ai.speech.reader

// RSVP reading engine — pure Kotlin, no Android APIs.
// Ported from TransPeek-Windows WordPlayer/RsvpEngine (branch
// feature/wordplayer-tokenize); constants from the mac RSVP baseline
// (WPM default 236, ORP pivot, orange #F6861F).
object RsvpEngine {
    const val DEFAULT_WPM = 236
    const val MIN_WPM = 50
    const val MAX_WPM = 2000
    const val DEFAULT_CHUNK_SIZE = 1
    const val MIN_CHUNK_SIZE = 1
    const val MAX_CHUNK_SIZE = 6
    const val DEFAULT_CONTEXT_RADIUS = 150
    const val LONG_WORD_LENGTH = 13
    const val MICRO_PAUSE_OFF_THRESHOLD = 100
    const val EXECUTION_OVERHEAD_MS = 30.0
    const val MIN_SLIDE_MS = 50L
    const val MAX_WORDS_PER_LINE = 12
    const val MAX_WORDS_PER_PHRASE = 20
    const val ORP_COLOR = 0xFFF6861F

    private val WORD_REGEX = Regex("""\S+""")

    /** One word plus its char span in the original text (for onRangeStart mapping). */
    data class RsvpWord(val text: String, val charStart: Int, val charEnd: Int)

    /** A phrase: words joined with single spaces, punctuation attached. */
    data class RsvpPhrase(val text: String, val startWordIndex: Int, val wordCount: Int)

    /** Pause context: words around the current slide, and where the slide sits in them. */
    data class RsvpContext(val words: List<String>, val currentStart: Int, val currentCount: Int)

    /** A built document: words, token map, per-slide delays, total reading time. */
    data class RsvpDocument(
        val words: List<String>,
        val map: TokenIndexMap,
        val slideDelaysMs: List<Long>,
        val totalDurationMs: Long,
    ) {
        val totalWords: Int get() = words.size

        /** Text of one slide (words joined with single spaces). */
        fun slideText(index: Int): String = textOfRange(map.slideRange(index))

        /** Text of one line (words joined with single spaces). */
        fun lineText(index: Int): String = textOfRange(map.lineRange(index))

        /** Remaining reading time from the given slide index onwards. */
        fun remainingDurationMs(slideIndex: Int): Long =
            slideDelaysMs.drop(slideIndex.coerceIn(0, slideDelaysMs.size)).sum()

        /** Words around the current slide (radius each side) for the pause view. */
        fun context(slideIndex: Int, radius: Int = DEFAULT_CONTEXT_RADIUS): RsvpContext {
            val range = map.slideRange(slideIndex)
            val start = (range.startWordIndex - radius).coerceAtLeast(0)
            val end = (range.endWordIndexExclusive + radius).coerceAtMost(words.size)
            return RsvpContext(
                words = words.subList(start, end),
                currentStart = range.startWordIndex - start,
                currentCount = range.wordCount,
            )
        }

        private fun textOfRange(range: TokenRange): String =
            if (range.wordCount <= 0) {
                ""
            } else {
                words.subList(range.startWordIndex, range.endWordIndexExclusive)
                    .joinToString(" ")
            }
    }

    /** Split text into paragraphs (a blank line separates); words keep char spans. */
    fun splitParagraphs(text: String?): List<List<RsvpWord>> {
        if (text.isNullOrBlank()) return emptyList()
        val paragraphs = mutableListOf<MutableList<RsvpWord>>()
        var current = mutableListOf<RsvpWord>()
        var offset = 0
        for (line in text.split('\n')) {
            val wordsInLine = WORD_REGEX.findAll(line).map { match ->
                RsvpWord(match.value, offset + match.range.first, offset + match.range.last + 1)
            }.toList()
            if (wordsInLine.isEmpty()) {
                if (current.isNotEmpty()) {
                    paragraphs.add(current)
                    current = mutableListOf()
                }
            } else {
                current.addAll(wordsInLine)
            }
            offset += line.length + 1
        }
        if (current.isNotEmpty()) paragraphs.add(current)
        return paragraphs
    }

    /** Word ends a sentence: trailing . ? or ! */
    fun isSentenceEnd(word: String): Boolean =
        word.isNotEmpty() && word.last() in ".?!"

    /** Word ends a clause: trailing , ; or : */
    fun isClauseEnd(word: String): Boolean =
        word.isNotEmpty() && word.last() in ",;:"

    /** Word is a number: digits plus . / , separators, at least one digit. */
    fun isNumber(word: String): Boolean =
        word.isNotEmpty() && word.any { it.isDigit() } &&
            word.all { it.isDigit() || it == '.' || it == ',' }

    /** Word longer than the micro-pause threshold (13 chars). */
    fun isLongWord(word: String): Boolean = word.length > LONG_WORD_LENGTH

    /** Slides: up to chunkSize words, breaking early at a sentence end or paragraph end. */
    fun buildSlides(
        paragraphs: List<List<RsvpWord>>,
        chunkSize: Int = DEFAULT_CHUNK_SIZE,
    ): List<TokenRange> {
        val size = chunkSize.coerceIn(MIN_CHUNK_SIZE, MAX_CHUNK_SIZE)
        val slides = mutableListOf<TokenRange>()
        var wordIndex = 0
        for (para in paragraphs) {
            var i = 0
            while (i < para.size) {
                var count = 0
                while (i + count < para.size && count < size) {
                    count++
                    if (isSentenceEnd(para[i + count - 1].text)) break
                }
                slides.add(TokenRange(wordIndex + i, count))
                i += count
            }
            wordIndex += para.size
        }
        return slides
    }

    /** Phrases: end after a sentence/clause word, at the paragraph end, or at 20 words. */
    fun buildPhrases(
        paragraphs: List<List<RsvpWord>>,
        maxWordsPerPhrase: Int = MAX_WORDS_PER_PHRASE,
    ): List<RsvpPhrase> {
        val phrases = mutableListOf<RsvpPhrase>()
        var wordIndex = 0
        for (para in paragraphs) {
            var i = 0
            while (i < para.size) {
                var count = 0
                while (i + count < para.size && count < maxWordsPerPhrase) {
                    count++
                    val word = para[i + count - 1].text
                    if (isSentenceEnd(word) || isClauseEnd(word)) break
                }
                val words = para.subList(i, i + count)
                phrases.add(
                    RsvpPhrase(
                        text = words.joinToString(" ") { it.text },
                        startWordIndex = wordIndex + i,
                        wordCount = count,
                    ),
                )
                i += count
            }
            wordIndex += para.size
        }
        return phrases
    }

    /** Lines: each paragraph cut into lines of at most 12 words (logical split). */
    fun buildLines(
        paragraphs: List<List<RsvpWord>>,
        maxWordsPerLine: Int = MAX_WORDS_PER_LINE,
    ): List<TokenRange> {
        val lines = mutableListOf<TokenRange>()
        var wordIndex = 0
        for (para in paragraphs) {
            var i = 0
            while (i < para.size) {
                val count = minOf(maxWordsPerLine, para.size - i)
                lines.add(TokenRange(wordIndex + i, count))
                i += count
            }
            wordIndex += para.size
        }
        return lines
    }

    /** Sentences: end at a sentence-end word or at the paragraph end. */
    fun buildSentenceRanges(paragraphs: List<List<RsvpWord>>): List<TokenRange> {
        val sentences = mutableListOf<TokenRange>()
        var wordIndex = 0
        for (para in paragraphs) {
            var i = 0
            while (i < para.size) {
                var count = 0
                while (i + count < para.size) {
                    count++
                    if (isSentenceEnd(para[i + count - 1].text)) break
                }
                sentences.add(TokenRange(wordIndex + i, count))
                i += count
            }
            wordIndex += para.size
        }
        return sentences
    }

    /** Build the token map (slides/phrases/lines/sentences partition the words). */
    fun buildTokenMap(text: String?, chunkSize: Int = DEFAULT_CHUNK_SIZE): TokenIndexMap {
        val paragraphs = splitParagraphs(text)
        val words = paragraphs.flatten()
        return TokenIndexMap(
            words = words.map { it.text },
            wordCharSpans = words.map { it.charStart until it.charEnd },
            slides = buildSlides(paragraphs, chunkSize),
            phrases = buildPhrases(paragraphs).map { TokenRange(it.startWordIndex, it.wordCount) },
            lines = buildLines(paragraphs),
            sentences = buildSentenceRanges(paragraphs),
        )
    }

    /** Per-slide delay: base 60000/WPM per word, micro-pause extras, minus 30ms overhead. */
    fun computeSlideDelay(
        slideWords: List<String>,
        paragraphEnd: Boolean,
        wpm: Int,
        chunkSize: Int,
    ): Long {
        val clampedWpm = wpm.coerceIn(MIN_WPM, MAX_WPM)
        val microPauses = chunkSize * clampedWpm > MICRO_PAUSE_OFF_THRESHOLD
        var total = 0.0
        for ((index, word) in slideWords.withIndex()) {
            var extra = 0.0
            if (microPauses) {
                if (isNumber(word)) extra += 0.5
                if (isClauseEnd(word)) extra += 0.9
                if (isSentenceEnd(word)) extra += 1.1
                if (isLongWord(word)) extra += 0.5
                if (paragraphEnd && index == slideWords.lastIndex) extra += 1.1
            }
            total += 60000.0 / clampedWpm * (1.0 + extra)
        }
        return (total - EXECUTION_OVERHEAD_MS).toLong().coerceAtLeast(MIN_SLIDE_MS)
    }

    /** Per-line delay (Style 2): words x 60000/WPM, no micro-pauses. */
    fun computeLineDelay(wordCount: Int, wpm: Int): Long =
        (wordCount * 60000.0 / wpm.coerceIn(MIN_WPM, MAX_WPM))
            .toLong().coerceAtLeast(MIN_SLIDE_MS)

    /** ORP pivot word inside a chunk: middle word, floor(n/2). */
    fun pivotWordIndex(wordCount: Int): Int = wordCount / 2

    /** ORP pivot char inside a word: half its length; empty word has none (-1). */
    fun pivotCharIndex(word: String): Int = if (word.isEmpty()) -1 else word.length / 2

    /** Build a full document with per-slide delays and total reading time. */
    fun build(text: String?, wpm: Int, chunkSize: Int = DEFAULT_CHUNK_SIZE): RsvpDocument {
        val paragraphs = splitParagraphs(text)
        val words = paragraphs.flatten()
        val map = buildTokenMap(text, chunkSize)
        val paragraphEnds = paragraphs
            .scan(0) { acc, para -> acc + para.size }
            .drop(1).map { it - 1 }.toSet()
        val delays = map.slides.map { slide ->
            val slideWords = words
                .subList(slide.startWordIndex, slide.endWordIndexExclusive)
                .map { it.text }
            computeSlideDelay(
                slideWords = slideWords,
                paragraphEnd = paragraphEnds.contains(slide.endWordIndexExclusive - 1),
                wpm = wpm,
                chunkSize = chunkSize,
            )
        }
        return RsvpDocument(
            words = words.map { it.text },
            map = map,
            slideDelaysMs = delays,
            totalDurationMs = delays.sum(),
        )
    }
}

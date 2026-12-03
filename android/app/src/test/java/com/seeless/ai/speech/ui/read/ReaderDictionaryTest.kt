package com.seeless.ai.speech.ui.read

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// URL building for the dictionary links (Mac DictionaryLinkTests port):
// pure logic, no Context — opening a Custom Tab is live-test only.
class ReaderDictionaryTest {

    @Test
    fun wordPlaceholderUsesFirstWordOnly() {
        val oxford = DictionaryLink(
            "Oxford",
            "https://www.oxfordlearnersdictionaries.com/definition/english/{word}",
        )
        assertEquals(
            "https://www.oxfordlearnersdictionaries.com/definition/english/hello",
            oxford.urlFor("hello world"),
        )
        assertEquals(
            "https://www.oxfordlearnersdictionaries.com/definition/english/spaced",
            oxford.urlFor("  spaced   out words  "),
        )
        assertEquals(
            "https://www.oxfordlearnersdictionaries.com/definition/english/caf%C3%A9",
            oxford.urlFor("café"),
        )
        // Dictionary paths are case-sensitive, so the word is lowercased.
        assertEquals(
            "https://www.oxfordlearnersdictionaries.com/definition/english/word",
            oxford.urlFor("Word"),
        )
        assertEquals(
            "https://www.oxfordlearnersdictionaries.com/definition/english/hello",
            oxford.urlFor("HELLO WORLD"),
        )
    }

    @Test
    fun textPlaceholderUsesWholeTextEncoded() {
        val google = DictionaryLink(
            "Google",
            "https://www.google.com/search?q={text}+meaning",
        )
        assertEquals(
            "https://www.google.com/search?q=hello%20world+meaning",
            google.urlFor("hello world"),
        )
        // "&" must be encoded, or it would split the query string.
        assertEquals(
            "https://www.google.com/search?q=fish%20%26%20chips+meaning",
            google.urlFor("fish & chips"),
        )
    }

    @Test
    fun templateWithoutPlaceholderReturnsNull() {
        assertNull(
            DictionaryLink("No placeholder", "https://example.com/definition").urlFor("hello"),
        )
    }

    @Test
    fun invalidTemplateReturnsNull() {
        assertNull(DictionaryLink("Bad", "not a url {word}").urlFor("hello"))
        assertNull(DictionaryLink("FTP", "ftp://example.com/{word}").urlFor("hello"))
        val oxford = DictionaryLink("Oxford", "https://example.com/{word}")
        assertNull(oxford.urlFor(""))
        assertNull(oxford.urlFor("   "))
    }

    @Test
    fun defaultsAreMacsFiveLinksInOrder() {
        assertEquals(5, DictionaryLink.defaults.size)
        assertEquals(
            listOf("Oxford", "Cambridge", "Google", "YouGlish", "Cambridge Vi"),
            DictionaryLink.defaults.map { it.name },
        )
        assertEquals(
            "https://www.oxfordlearnersdictionaries.com/definition/english/hello?q=hello",
            DictionaryLink.defaults[0].urlFor("hello world"),
        )
        assertEquals(
            "https://dictionary.cambridge.org/dictionary/english/hello",
            DictionaryLink.defaults[1].urlFor("hello world"),
        )
        assertEquals(
            "https://www.google.com/search?q=hello%20world+meaning",
            DictionaryLink.defaults[2].urlFor("hello world"),
        )
        assertEquals(
            "https://youglish.com/pronounce/hello%20world/english",
            DictionaryLink.defaults[3].urlFor("hello world"),
        )
        assertEquals(
            "https://dictionary.cambridge.org/dictionary/english-vietnamese/hello",
            DictionaryLink.defaults[4].urlFor("hello world"),
        )
    }
}

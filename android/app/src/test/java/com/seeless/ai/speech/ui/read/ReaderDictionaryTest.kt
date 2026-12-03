package com.seeless.ai.speech.ui.read

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun faviconUrlUsesPublisherDomainOnly() {
        // Only the publisher domain goes to the favicon service — never
        // the user's lookup text (the URL is built from the template
        // alone, with no text argument at all).
        assertEquals(
            "https://www.google.com/s2/favicons?domain_url=www.oxfordlearnersdictionaries.com&sz=32",
            DictionaryLink.defaults[0].faviconUrl(),
        )
        assertEquals(
            "https://www.google.com/s2/favicons?domain_url=dictionary.cambridge.org&sz=32",
            DictionaryLink.defaults[1].faviconUrl(),
        )
        assertEquals(
            "https://www.google.com/s2/favicons?domain_url=www.google.com&sz=32",
            DictionaryLink.defaults[2].faviconUrl(),
        )
        assertEquals(
            "https://www.google.com/s2/favicons?domain_url=youglish.com&sz=32",
            DictionaryLink.defaults[3].faviconUrl(),
        )
        assertEquals(
            "https://www.google.com/s2/favicons?domain_url=dictionary.cambridge.org&sz=32",
            DictionaryLink.defaults[4].faviconUrl(),
        )
    }

    @Test
    fun sameHostLinksShareOneFaviconUrl() {
        // Cambridge + Cambridge Vi share a host, so one cached fetch
        // serves both.
        assertEquals(
            DictionaryLink.defaults[1].faviconUrl(),
            DictionaryLink.defaults[4].faviconUrl(),
        )
        assertEquals(
            "dictionary.cambridge.org",
            DictionaryLink.defaults[1].domain(),
        )
    }

    @Test
    fun faviconUrlReturnsNullWithoutHost() {
        assertNull(DictionaryLink("Bad", "not a url {word}").faviconUrl())
        assertNull(DictionaryLink("Bad", "not a url {word}").domain())
        // A template with a host still has a favicon, whatever its scheme.
        assertEquals(
            "example.com",
            DictionaryLink("FTP", "ftp://example.com/{word}").domain(),
        )
    }

    @Test
    fun effectiveLinksAreDefaultsWithoutCustomization() {
        // No stored string, a blank one, or one from before this field
        // existed: the row shows the 5 built-in defaults.
        assertEquals(DictionaryLink.defaults, effectiveDictionaryLinks(null))
        assertEquals(DictionaryLink.defaults, effectiveDictionaryLinks(""))
        assertEquals(DictionaryLink.defaults, effectiveDictionaryLinks("not a stored list"))
    }

    @Test
    fun encodeDecodeRoundTripKeepsCustomLinksAndOrder() {
        val custom = DictionaryLink.defaults + DictionaryLink(
            "Wiktionary",
            "https://en.wiktionary.org/wiki/{word}",
        )
        val stored = encodeDictionaryLinks(custom)
        assertEquals(custom, decodeDictionaryLinks(stored))
        assertEquals(custom, effectiveDictionaryLinks(stored))
    }

    @Test
    fun deletedBuiltInStaysDeleted() {
        val kept = DictionaryLink.defaults.filter { it.name != "Oxford" }
        val stored = encodeDictionaryLinks(kept)
        assertEquals(4, effectiveDictionaryLinks(stored).size)
        assertEquals(kept, effectiveDictionaryLinks(stored))
        assertFalse(effectiveDictionaryLinks(stored).any { it.name == "Oxford" })
    }

    @Test
    fun deletingEveryLinkLeavesAnEmptyRow() {
        // The v1 header distinguishes "deleted everything" from "no
        // customization" — the row must stay empty, not restore defaults.
        assertEquals(
            emptyList<DictionaryLink>(),
            effectiveDictionaryLinks(encodeDictionaryLinks(emptyList())),
        )
    }

    @Test
    fun resetRestoresTheFiveDefaults() {
        // Reset clears the stored string, so the effective list is the
        // defaults again (same as no customization at all).
        assertEquals(DictionaryLink.defaults, effectiveDictionaryLinks(null))
    }

    @Test
    fun customLinkBuildsUrlsLikeBuiltIns() {
        val wiktionary = DictionaryLink(
            "Wiktionary",
            "https://en.wiktionary.org/wiki/{word}",
        )
        assertEquals(
            "https://en.wiktionary.org/wiki/hello",
            wiktionary.urlFor("hello world"),
        )
        val search = DictionaryLink(
            "Search",
            "https://example.com/search?q={text}",
        )
        assertEquals(
            "https://example.com/search?q=hello%20world",
            search.urlFor("hello world"),
        )
    }

    @Test
    fun customLinkValidation() {
        assertTrue(
            isValidCustomDictionaryLink(
                "Wiktionary",
                "https://en.wiktionary.org/wiki/{word}",
            ),
        )
        assertTrue(
            isValidCustomDictionaryLink(
                "Search",
                "https://example.com/search?q={text}",
            ),
        )
        // Blank name, separator/newline in the name (it would break the
        // stored line), no placeholder, or a non-http(s) URL: rejected.
        assertFalse(isValidCustomDictionaryLink("", "https://example.com/{word}"))
        assertFalse(isValidCustomDictionaryLink("Bad|Name", "https://example.com/{word}"))
        assertFalse(isValidCustomDictionaryLink("Bad\nName", "https://example.com/{word}"))
        assertFalse(
            isValidCustomDictionaryLink(
                "No placeholder",
                "https://example.com/definition",
            ),
        )
        assertFalse(isValidCustomDictionaryLink("FTP", "ftp://example.com/{word}"))
        assertFalse(isValidCustomDictionaryLink("Bad", "not a url {word}"))
        assertFalse(isValidCustomDictionaryLink("Blank", ""))
    }
}

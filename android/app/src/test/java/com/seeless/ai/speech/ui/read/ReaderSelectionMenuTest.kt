package com.seeless.ai.speech.ui.read

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbarStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Tests for the custom selection menu (Lite + Full): toolbar state,
// action wiring, and the pure text/URL helpers.
class ReaderSelectionMenuTest {

    private val rect = Rect(0f, 0f, 100f, 20f)

    @Test
    fun selectedWordText_returnsTappedWord() {
        assertEquals("world", selectedWordText(1, listOf("hello", "world")))
    }

    @Test
    fun selectedWordText_nullWithoutTap() {
        assertNull(selectedWordText(null, listOf("hello", "world")))
    }

    @Test
    fun selectedWordText_nullOutOfRange() {
        assertNull(selectedWordText(5, listOf("hello", "world")))
    }

    @Test
    fun translateUrl_encodesTextAndTargetsVietnamese() {
        assertEquals(
            "https://translate.google.com/?sl=auto&tl=vi&text=hello+world&op=translate",
            translateUrl("hello world"),
        )
    }

    @Test
    fun webSearchUrl_encodesQuery() {
        assertEquals(
            "https://www.google.com/search?q=hello+world",
            webSearchUrl("hello world"),
        )
    }

    @Test
    fun showMenu_showsAndHide_hides() {
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = {},
            shareText = {},
        )
        assertNull(toolbar.menuState)
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        assertEquals(rect, toolbar.menuState?.rect)
        assertEquals(TextToolbarStatus.Shown, toolbar.status)
        toolbar.hide()
        assertNull(toolbar.menuState)
        assertEquals(TextToolbarStatus.Hidden, toolbar.status)
    }

    @Test
    fun showMenu_pausesReading() {
        var paused = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = {},
            shareText = {},
            onPauseReading = { paused = true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        assertTrue(paused)
    }

    @Test
    fun showSelectionMenu_pausesReadingAndKeepsText() {
        var paused = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = {},
            shareText = {},
            onPauseReading = { paused = true },
        )
        toolbar.showSelectionMenu(rect, "hello world")
        assertTrue(paused)
        assertEquals(rect, toolbar.menuState?.rect)
        assertEquals("hello world", toolbar.selectedText)
    }

    @Test
    fun copy_writesCapturedTextAndHides() {
        var copied: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = {},
            shareText = {},
            copyText = { copied = it },
        )
        toolbar.showSelectionMenu(rect, "hello world")
        toolbar.copy()
        assertEquals("hello world", copied)
        assertNull(toolbar.menuState)
        assertNull(toolbar.selectedText)
    }

    @Test
    fun copy_prefersCapturedTextOverTappedWord() {
        var copied: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "stale" },
            openUrl = {},
            shareText = {},
            copyText = { copied = it },
        )
        toolbar.showSelectionMenu(rect, "hello world")
        toolbar.copy()
        assertEquals("hello world", copied)
    }

    @Test
    fun translate_usesTappedWordFirst() {
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            shareText = {},
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertEquals(translateUrl("hello"), opened)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_usesCapturedSelectionText() {
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = { opened = it },
            shareText = {},
        )
        toolbar.showSelectionMenu(rect, "hello world")
        toolbar.translate()
        assertEquals(translateUrl("hello world"), opened)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_capturedSelectionBeatsTappedWord() {
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "stale" },
            openUrl = { opened = it },
            shareText = {},
        )
        toolbar.showSelectionMenu(rect, "hello world")
        toolbar.translate()
        assertEquals(translateUrl("hello world"), opened)
    }

    @Test
    fun share_andSearchWeb_useResolvedText() {
        var shared: String? = null
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            shareText = { shared = it },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.share()
        assertEquals("hello", shared)
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.searchWeb()
        assertEquals(webSearchUrl("hello"), opened)
    }

    @Test
    fun translate_opensTranslateAppAndHidesLitePanel() {
        var appText: String? = null
        var opened: String? = null
        var hidden = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            shareText = {},
            openTranslateApp = { appText = it; true },
            onHideLitePanel = { hidden = true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertEquals("hello", appText)
        assertNull(opened)
        assertTrue(hidden)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_fallsBackToWebUrlAndHidesLitePanel() {
        var appCalled = false
        var opened: String? = null
        var hidden = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            shareText = {},
            openTranslateApp = { appCalled = true; false },
            onHideLitePanel = { hidden = true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertTrue(appCalled)
        assertEquals(translateUrl("hello"), opened)
        assertTrue(hidden)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_noText_opensNothingAndDoesNotHide() {
        var appCalled = false
        var opened: String? = null
        var hidden = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = { opened = it },
            shareText = {},
            openTranslateApp = { appCalled = true; true },
            onHideLitePanel = { hidden = true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertFalse(appCalled)
        assertNull(opened)
        assertFalse(hidden)
    }

    @Test
    fun copyShareAndSearchWeb_doNotOpenAppOrHidePanel() {
        var appCalled = false
        var hidden = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = {},
            shareText = {},
            openTranslateApp = { appCalled = true; true },
            onHideLitePanel = { hidden = true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.copy()
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.share()
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.searchWeb()
        assertFalse(appCalled)
        assertFalse(hidden)
    }
}

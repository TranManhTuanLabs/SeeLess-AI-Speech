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
    fun selectAll_setsFullTextAndKeepsMenuShowing() {
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "stale" },
            openUrl = {},
            shareText = {},
            getFullText = { "hello world foo" },
        )
        toolbar.showSelectionMenu(rect, "hello")
        toolbar.selectAll()
        assertEquals("hello world foo", toolbar.selectedText)
        assertEquals(rect, toolbar.menuState?.rect)
        assertEquals(1, toolbar.selectAllRequests)
    }

    @Test
    fun selectAll_thenCopyAndTranslateUseFullText() {
        var copied: String? = null
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "stale" },
            openUrl = { opened = it },
            shareText = {},
            copyText = { copied = it },
            getFullText = { "hello world foo" },
        )
        toolbar.showSelectionMenu(rect, "hello")
        toolbar.selectAll()
        toolbar.copy()
        assertEquals("hello world foo", copied)
        // Copy hides the menu; reopen it, select all again, translate.
        toolbar.showSelectionMenu(rect, "hello")
        toolbar.selectAll()
        toolbar.translate()
        assertEquals(translateUrl("hello world foo"), opened)
    }

    @Test
    fun selectAll_noFullTextKeepsCapturedText() {
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "stale" },
            openUrl = {},
            shareText = {},
            getFullText = { null },
        )
        toolbar.showSelectionMenu(rect, "hello")
        toolbar.selectAll()
        assertEquals("hello", toolbar.selectedText)
        assertEquals(0, toolbar.selectAllRequests)
    }

    @Test
    fun selectAll_afterTappedWordOnlyMenuSetsFullText() {
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = {},
            shareText = {},
            getFullText = { "hello world foo" },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.selectAll()
        assertEquals("hello world foo", toolbar.selectedText)
        assertEquals(1, toolbar.selectAllRequests)
    }

    @Test
    fun selectAll_fullToolbarWiring_usesFullText() {
        // Full wires the toolbar exactly like ReadScreen does
        // (getFullText = words joined); the toolbar is shared by both
        // surfaces, so this also covers Full's Select All button.
        val words = listOf("hello", "world", "foo")
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "stale" },
            openUrl = {},
            shareText = {},
            getFullText = { words.joinToString(" ") },
        )
        toolbar.showSelectionMenu(rect, "hello")
        toolbar.selectAll()
        assertEquals("hello world foo", toolbar.selectedText)
        assertEquals(1, toolbar.selectAllRequests)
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
    fun translate_opensTranslateAppAndHidesPanel() {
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
    fun translate_hidesPanelAfterPausing() {
        // Order matters: pause first (silence), then hide the panel,
        // then open Translate — hiding after the intent lands would
        // leave the voice speaking under the popup.
        val order = mutableListOf<String>()
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = {},
            shareText = {},
            openTranslateApp = { order += "open"; true },
            onPauseReading = { order += "pause" },
            onHideLitePanel = { order += "hide" },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        // showMenu pauses too (menu open): clear it, so the assertion
        // below covers only the translate-time calls.
        order.clear()
        toolbar.translate()
        assertEquals(listOf("pause", "hide", "open"), order)
    }

    @Test
    fun translate_fallsBackToWebUrlAndHidesPanel() {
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
    fun translate_noText_opensNothing() {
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
        assertFalse(hidden)
        assertNull(opened)
    }

    @Test
    fun copyShareAndSearchWeb_doNotOpenApp() {
        var appCalled = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = {},
            shareText = {},
            openTranslateApp = { appCalled = true; true },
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
    }
}

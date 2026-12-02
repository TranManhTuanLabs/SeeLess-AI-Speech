package com.seeless.ai.speech.ui.read

import android.content.Intent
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
            readClipboardText = { null },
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
    fun copy_invokesCopyCallbackAndHides() {
        var copied = false
        val toolbar = toolbarWith(copy = { copied = true })
        toolbar.showMenu(rect, onCopyRequested = { copied = true },
            onPasteRequested = null, onCutRequested = null, onSelectAllRequested = null)
        toolbar.copy()
        assertTrue(copied)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_usesTappedWordFirst() {
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            readClipboardText = { "clipboard" },
            shareText = {},
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertEquals(translateUrl("hello"), opened)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_fallsBackToClipboardForDragSelection() {
        var opened: String? = null
        var copied = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = { opened = it },
            readClipboardText = { "hello world" },
            shareText = {},
        )
        toolbar.showMenu(rect, onCopyRequested = { copied = true },
            onPasteRequested = null, onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertTrue(copied)
        assertEquals(translateUrl("hello world"), opened)
    }

    @Test
    fun share_andSearchWeb_useResolvedText() {
        var shared: String? = null
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            readClipboardText = { null },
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
    fun translatePopupIntent_targetsTranslatePopupActivity() {
        val intent = translatePopupIntent("hello")
        assertEquals(Intent.ACTION_PROCESS_TEXT, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals(TRANSLATE_PACKAGE, intent.component?.packageName)
        assertEquals(TRANSLATE_POPUP_ACTIVITY, intent.component?.className)
        assertEquals("hello", intent.getStringExtra(Intent.EXTRA_PROCESS_TEXT))
        assertEquals("hello", intent.getStringExtra(EXTRA_POPUP_TEXT))
        assertEquals("vi", intent.getStringExtra(EXTRA_POPUP_TO_LANG))
    }

    @Test
    fun translate_opensPopupWhenAvailable() {
        var popupText: String? = null
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            readClipboardText = { null },
            shareText = {},
            openTranslatePopup = { popupText = it; true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertEquals("hello", popupText)
        assertNull(opened)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_fallsBackToWebUrlWhenPopupAbsent() {
        var popupCalled = false
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            readClipboardText = { null },
            shareText = {},
            openTranslatePopup = { popupCalled = true; false },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertTrue(popupCalled)
        assertEquals(translateUrl("hello"), opened)
        assertNull(toolbar.menuState)
    }

    @Test
    fun translate_noText_opensNothing() {
        var popupCalled = false
        var opened: String? = null
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { null },
            openUrl = { opened = it },
            readClipboardText = { null },
            shareText = {},
            openTranslatePopup = { popupCalled = true; true },
        )
        toolbar.showMenu(rect, onCopyRequested = {}, onPasteRequested = null,
            onCutRequested = null, onSelectAllRequested = null)
        toolbar.translate()
        assertFalse(popupCalled)
        assertNull(opened)
    }

    @Test
    fun copyShareAndSearchWeb_doNotOpenPopup() {
        var popupCalled = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = {},
            readClipboardText = { null },
            shareText = {},
            openTranslatePopup = { popupCalled = true; true },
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
        assertFalse(popupCalled)
    }

    private fun toolbarWith(copy: () -> Unit) = ReaderTextToolbar(
        getSelectedWord = { null },
        openUrl = {},
        readClipboardText = { null },
        shareText = {},
    )
}

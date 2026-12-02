package com.seeless.ai.speech.ui.read

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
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
    fun translateProcessTextIntent_carriesTextAndReadonly() {
        val intent = translateProcessTextIntent("hello")
        assertEquals(Intent.ACTION_PROCESS_TEXT, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals("hello", intent.getStringExtra(Intent.EXTRA_PROCESS_TEXT))
        assertTrue(intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false))
    }

    @Test
    fun findTranslateActivity_returnsTranslateEntry() {
        val other = resolveInfo("com.example.other", "OtherActivity")
        val translate = resolveInfo(TRANSLATE_PACKAGE, "SomeTranslateActivity")
        assertEquals(translate.activityInfo, findTranslateActivity(listOf(other, translate)))
    }

    @Test
    fun findTranslateActivity_nullWhenAbsent() {
        assertNull(findTranslateActivity(listOf(resolveInfo("com.example.other", "OtherActivity"))))
        assertNull(findTranslateActivity(emptyList()))
    }

    @Test
    fun translate_opensTranslateAppAndHidesLitePanel() {
        var appText: String? = null
        var opened: String? = null
        var hidden = false
        val toolbar = ReaderTextToolbar(
            getSelectedWord = { "hello" },
            openUrl = { opened = it },
            readClipboardText = { null },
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
            readClipboardText = { null },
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
            readClipboardText = { null },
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
            readClipboardText = { null },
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

    private fun resolveInfo(packageName: String, name: String) = ResolveInfo().apply {
        activityInfo = ActivityInfo().apply {
            this.packageName = packageName
            this.name = name
        }
    }

    private fun toolbarWith(copy: () -> Unit) = ReaderTextToolbar(
        getSelectedWord = { null },
        openUrl = {},
        readClipboardText = { null },
        shareText = {},
    )
}

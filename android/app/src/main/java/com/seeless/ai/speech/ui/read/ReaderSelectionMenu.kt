package com.seeless.ai.speech.ui.read

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import java.net.URLEncoder
import kotlin.math.roundToInt

// Custom selection menu (Lite + Full): the system floating toolbar never
// appears here — the Lite overlay window has no DecorView (its
// startActionMode always returns null), and Compose's toolbar has only
// Copy/Select All, no Translate. So the app draws its own menu via a
// custom TextToolbar, provided above the reader content on each surface.
// The row is the same on both surfaces (Translate, Copy, Select All, ⋮),
// so there is no variant split anymore.

// Word the user tapped (play starts there); null when nothing is tapped.
internal fun selectedWordText(selectedWordIndex: Int?, words: List<String>): String? =
    selectedWordIndex?.let { words.getOrNull(it) }?.takeIf { it.isNotBlank() }

// Google Translate web URL for a text (target: Vietnamese, the reader's
// learning language; source auto-detected). Fallback only — the Translate
// button no longer opens this URL: the app intercepts it via App Links
// and opens with EMPTY input, because `text=` is a web-SPA parameter
// the app's native handler does not read (it looks for `q` on the old
// `/m/translate` endpoint, if anything). See the research report:
// research_notes/google-translate-floating-panel-triggers-20261202-2235.
internal fun translateUrl(text: String, targetLang: String = "vi"): String =
    "https://translate.google.com/?sl=auto&tl=$targetLang" +
        "&text=${URLEncoder.encode(text, "UTF-8")}&op=translate"

// Google Translate app package. The Translate activity is resolved at
// runtime (never hard-code its class — it has changed before, e.g.
// TranslateActivity → translation.TranslateActivity).
internal const val TRANSLATE_PACKAGE = "com.google.android.apps.translate"

// PROCESS_TEXT intent for the selected text (the same intent the system
// selection menu fires: Editor builds it, puts EXTRA_PROCESS_TEXT, and
// starts the resolved activity — a dialog/floating-themed panel, not
// the full app — and it works with Tap to Translate switched off).
// The text is read-only here, so EXTRA_PROCESS_TEXT_READONLY is true.
// Covered by live test, not unit tests: Intent/ResolveInfo are android
// stubs on the JVM (any call throws), so only the toolbar wiring
// (lambda injection) is unit-tested — see ReaderSelectionMenuTest.
internal fun translateProcessTextIntent(text: String): Intent =
    Intent(Intent.ACTION_PROCESS_TEXT).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_PROCESS_TEXT, text)
        putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
    }

// The Translate entry in a PROCESS_TEXT query result, or null when the
// app is not installed. Pure logic (no Context), but not unit-testable
// on the JVM: ResolveInfo/ActivityInfo are android stubs — covered by
// live test. The package filter is essential, not just a pin: SeeLess
// itself is a PROCESS_TEXT handler (TextCaptureEntryActivity), so taking
// the first result could open our own capture flow. Verified on a real
// phone (Android 17, 2026-12-03): the Translate entry is
// com.google.android.apps.translate/.copydrop.gm3.TapToTranslateActivity
// — the class name has changed across versions (TranslateActivity →
// translation.TranslateActivity → copydrop.gm3.TapToTranslateActivity),
// which is why the activity is resolved at runtime, never hard-coded.
internal fun findTranslateActivity(activities: List<ResolveInfo>): ActivityInfo? =
    activities.firstOrNull { it.activityInfo?.packageName == TRANSLATE_PACKAGE }?.activityInfo

// Open Google Translate's floating panel with a text: resolve its
// PROCESS_TEXT activity at runtime and pin the intent to it (no app
// chooser). False when the Translate app is not on the device — the
// caller falls back to the web URL. No ACTION_TRANSLATE (its handler
// is the device's default translator, not proven to be Translate)
// and no undocumented key_* extras.
internal fun openTranslateApp(context: Context, text: String): Boolean {
    val activity = runCatching {
        context.packageManager.queryIntentActivities(translateProcessTextIntent(text), 0)
    }.getOrNull()?.let(::findTranslateActivity) ?: return false
    return runCatching {
        val intent = translateProcessTextIntent(text).apply {
            setClassName(activity.packageName, activity.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.onFailure { Log.w(TAG, "openTranslateApp failed: ${it.message}") }.getOrDefault(false)
}

// Web search URL for a text.
internal fun webSearchUrl(text: String): String =
    "https://www.google.com/search?q=${URLEncoder.encode(text, "UTF-8")}"

// TextToolbar that shows the app's own menu instead of the system one.
// The Android wiring (intents + clipboard) is injected as lambdas, so the
// action wiring is unit-testable without a Context.
// The selected text is captured by the reader's own selection tracking
// (round C) and handed over in showSelectionMenu — never read back
// through Compose's copy callback: that readback died 18/18 on device
// (the selection was dead at tap time while the menu stayed up).
class ReaderTextToolbar(
    private val getSelectedWord: () -> String?,
    private val openUrl: (String) -> Unit,
    private val shareText: (String) -> Unit,
    // Translate app opener: true when the Translate panel opened, false
    // when the app is absent (web URL fallback).
    private val openTranslateApp: (String) -> Boolean = { false },
    // Pause the reader before Translate opens (pause only — the position
    // is kept, so Play resumes from the same word after the popup
    // closes). Without it the voice keeps speaking under the Translate
    // panel.
    private val onPauseReading: () -> Unit = {},
    // Hide the Lite panel before Translate opens: the popup is a normal
    // app-window activity, so the overlay panel covers it (live test
    // 2026-12-03). Full wires a no-op — it has no panel to hide.
    private val onHideLitePanel: () -> Unit = {},
    // Copy writes the captured text straight to the clipboard (user
    // intent only — no selection readback, so the clipboard Lite reads
    // from is never overwritten by a selection read).
    private val copyText: (String) -> Unit = {},
    // Full passage text (words joined) for Select All: the menu button
    // sets the whole passage as the selection in one tap.
    private val getFullText: () -> String? = { null },
) : TextToolbar {

    // Menu state: the selection rect (root-view coords — the same rect
    // that positions the system menu); null = hidden.
    data class MenuState(val rect: Rect)

    var menuState by mutableStateOf<MenuState?>(null)
        private set

    // Text captured by the reader's own selection, alive at menu time.
    // Null when the menu came from a stray showMenu call (no selection).
    // Mutable state (not a plain var): the dictionary links row reads
    // it during composition and must recompose when a selection lands.
    var selectedText by mutableStateOf<String?>(null)
        private set

    // Select All requests (counter): the reader content watches it and
    // highlights the whole passage; the count, not a flag, so a second
    // tap after the menu reopened still fires.
    var selectAllRequests by mutableStateOf(0)
        private set

    override var status: TextToolbarStatus = TextToolbarStatus.Hidden
        private set

    // Show the menu for an own-selection (rect in root-view coords).
    fun showSelectionMenu(rect: Rect, text: String) {
        // Pause the moment the menu appears: the tap that set the word
        // seeks while playing, so the voice would keep speaking under
        // the menu.
        onPauseReading()
        selectedText = text
        menuState = MenuState(rect)
        status = TextToolbarStatus.Shown
    }

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        // Dead path since the app owns selection now (no SelectionContainer
        // left to call it): show the menu with no captured text, so a
        // stray call degrades to the tapped-word path instead of crashing.
        onPauseReading()
        selectedText = null
        menuState = MenuState(rect)
        status = TextToolbarStatus.Shown
    }

    override fun hide() {
        menuState = null
        selectedText = null
        status = TextToolbarStatus.Hidden
    }

    // Lookup text for the dictionary links: the drag selection first,
    // then the tapped word; null when neither is set.
    fun lookupText(): String? =
        selectedText?.takeIf { it.isNotBlank() } ?: getSelectedWord()

    // Text for Translate/Copy/Share/Search: the drag selection first
    // (captured while alive), then the tapped word; null when neither.
    private fun resolveText(): String? = lookupText()

    /** Copy the selection (system clipboard), then hide the menu. */
    fun copy() {
        resolveText()?.let { copyText(it) }
        hide()
    }

    /** Select the whole passage: the menu stays where it is (it is already showing), the resolved text becomes the full text, and the reader content highlights the passage from the counter below. */
    fun selectAll() {
        getFullText()?.takeIf { it.isNotBlank() }?.let {
            selectedText = it
            selectAllRequests++
        }
    }

    /** Open Google Translate's floating panel with the selected text (web URL fallback when the app is absent) and hide the menu; in Lite the panel hides too (it would cover the popup) and comes back by itself after ~3 s at the same word. */
    fun translate() {
        val text = resolveText() ?: run {
            return
        }
        // Silence the reader BEFORE the Translate panel opens: the
        // panel is a separate activity, so stopping after the intent
        // lands too late and the word is spoken under it.
        onPauseReading()
        // Hide the Lite panel first (pause only, position kept): the
        // popup is a normal app window UNDER the overlay, so a visible
        // panel covers it (live test 2026-12-03).
        onHideLitePanel()
        hide()
        val opened = openTranslateApp(text)
        if (!opened) openUrl(translateUrl(text))
    }

    /** Share the selected text via the system sheet, then hide the menu. */
    fun share() {
        val text = resolveText() ?: return
        shareText(text)
        hide()
    }

    /** Search the web for the selected text, then hide the menu. */
    fun searchWeb() {
        val text = resolveText() ?: return
        openUrl(webSearchUrl(text))
        hide()
    }
}

// Android wiring for the toolbar: intents + clipboard via a Context.
// getFullText comes before getSelectedWord so the trailing lambda still
// binds to getSelectedWord (Kotlin binds it to the last param).
fun createReaderTextToolbar(
    context: Context,
    onPauseReading: () -> Unit = {},
    onHideLitePanel: () -> Unit = {},
    getFullText: () -> String? = { null },
    getSelectedWord: () -> String?,
): ReaderTextToolbar = ReaderTextToolbar(
    getSelectedWord = getSelectedWord,
    openUrl = { url -> openUrl(context, url) },
    shareText = { text -> shareText(context, text) },
    openTranslateApp = { text -> openTranslateApp(context, text) },
    onPauseReading = onPauseReading,
    onHideLitePanel = onHideLitePanel,
    getFullText = getFullText,
    copyText = { text ->
        runCatching {
            clipboardManager(context)?.setPrimaryClip(
                ClipData.newPlainText("SeeLess", text),
            )
        }
    },
)

// Open a URL in the browser (shared by the selection menu + share row).
internal fun openUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure { Log.w(TAG, "openUrl failed: ${it.message}") }
}

private fun shareText(context: Context, text: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure { Log.w(TAG, "share failed: ${it.message}") }
}

private fun clipboardManager(context: Context): ClipboardManager? =
    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

private const val TAG = "ReaderSelectionMenu"

// Menu host: renders the toolbar's menu as a Popup above the selection.
// Placed as a full-size sibling of the reader content; the selection rect
// SelectionManager gives us is in root-view coords, so it is converted
// with this box's own position in the root.
@Composable
fun ReaderSelectionMenuHost(
    toolbar: ReaderTextToolbar,
    modifier: Modifier = Modifier,
) {
    // Hooks first, then the early return: the remember count must be the
    // same on every composition, hidden or shown.
    var anchorPos by remember { mutableStateOf(Offset.Zero) }
    var anchorSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val state = toolbar.menuState ?: return
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                // positionInRoot() is a top-level extension (needs an import
                // the file lacks); localToRoot(Offset.Zero) is its member-function form.
                anchorPos = it.localToRoot(Offset.Zero)
                anchorSize = it.size
            },
    ) {
        // Menu offset (host coords): centred on the selection, above it;
        // below it when there is no room above.
        val gapPx = with(density) { 8.dp.toPx() }
        val menuX = (state.rect.center.x - menuSize.width / 2f - anchorPos.x)
            .coerceIn(0f, (anchorSize.width - menuSize.width).toFloat().coerceAtLeast(0f))
        val aboveY = state.rect.top - menuSize.height - gapPx - anchorPos.y
        val menuY = if (aboveY >= 0f) aboveY
        else state.rect.bottom + gapPx - anchorPos.y
        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(menuX.roundToInt(), menuY.roundToInt()),
            onDismissRequest = { toolbar.hide() },
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 8.dp,
                modifier = Modifier.onGloballyPositioned { menuSize = it.size },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Icons only, no text labels (Manh 2026-12-03) —
                    // the same row on Lite + Full, Select All included.
                    IconButton(onClick = { toolbar.translate() }) {
                        Icon(Icons.Filled.Language, contentDescription = "Translate")
                    }
                    IconButton(onClick = { toolbar.copy() }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy")
                    }
                    IconButton(onClick = { toolbar.selectAll() }) {
                        Icon(Icons.Filled.SelectAll, contentDescription = "Select all")
                    }
                    MenuOverflow(toolbar)
                }
            }
        }
    }
}

// Overflow (⋮) shared by Lite + Full: the menu row is icons only, but
// the dropdown keeps icon + text (Manh 2026-12-03).
@Composable
private fun MenuOverflow(toolbar: ReaderTextToolbar) {
    var showOverflow by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { showOverflow = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
        }
        DropdownMenu(
            expanded = showOverflow,
            onDismissRequest = { showOverflow = false },
        ) {
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = {
                    Icon(Icons.Filled.Share, contentDescription = null)
                },
                onClick = { showOverflow = false; toolbar.share() },
            )
            DropdownMenuItem(
                text = { Text("Search the web") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                onClick = { showOverflow = false; toolbar.searchWeb() },
            )
        }
    }
}

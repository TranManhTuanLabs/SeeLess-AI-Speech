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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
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
enum class ReaderMenuVariant { Lite, Full }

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
class ReaderTextToolbar(
    private val getSelectedWord: () -> String?,
    private val openUrl: (String) -> Unit,
    private val readClipboardText: () -> String?,
    private val shareText: (String) -> Unit,
    // Translate app opener: true when the Translate panel opened, false
    // when the app is absent (web URL fallback).
    private val openTranslateApp: (String) -> Boolean = { false },
    // Lite only: hide the overlay panel when opening Translate — the
    // PROCESS_TEXT panel is a dialog-style activity (a normal app window,
    // UNDER the overlay), so the panel must hide for it to be visible.
    private val onHideLitePanel: () -> Unit = {},
    // Pause the reader before Translate opens (Full: the tab has no
    // panel to hide; Lite's hide already stops it). Without it the
    // voice keeps speaking under the Translate panel.
    private val onPauseReading: () -> Unit = {},
    // Clipboard save/restore around the copy-readback below (the
    // selection must not eat the text Lite was reading).
    private val getClipboardClip: () -> ClipData? = { null },
    private val setClipboardClip: (ClipData?) -> Unit = {},
) : TextToolbar {

    // Menu state: the selection rect (root-view coords — the same rect
    // that positions the system menu) + the copy callback; null = hidden.
    data class MenuState(
        val rect: Rect,
        val onCopyRequested: (() -> Unit)?,
    )

    var menuState by mutableStateOf<MenuState?>(null)
        private set

    override var status: TextToolbarStatus = TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        // Pause the moment the menu appears: the tap that set the word
        // seeks while playing, so the voice would keep speaking under
        // the menu (fires twice per selection; pause is idempotent).
        onPauseReading()
        selectLog("showMenu rect=$rect copyCb=${onCopyRequested != null}")
        menuState = MenuState(rect, onCopyRequested)
        status = TextToolbarStatus.Shown
    }

    override fun hide() {
        menuState = null
        status = TextToolbarStatus.Hidden
    }

    // Text for Translate/Share/Search: the tapped word first; a drag
    // selection (no tap) is copied to the clipboard and read back.
    // The copy must not eat the user's clipboard: save the clip
    // first, read the selection, then put the saved clip back —
    // translating a word used to replace the long text Lite reads.
    private fun resolveText(): String? {
        getSelectedWord()?.let {
            selectLog("resolveText tappedWord len=${it.length} text=${it.take(30)}")
            return it
        }
        val savedClip = getClipboardClip()
        val hadMenuState = menuState != null
        val hadCopyCb = menuState?.onCopyRequested != null
        menuState?.onCopyRequested?.invoke()
        val text = readClipboardText()?.takeIf { it.isNotBlank() }
        selectLog("resolveText copyPath menuState=$hadMenuState copyCb=$hadCopyCb clipboardLen=${text?.length} text=${text?.take(30)}")
        savedClip?.let(setClipboardClip)
        return text
    }

    /** Copy the selection (system clipboard), then hide the menu. */
    fun copy() {
        selectLog("copy menuState=${menuState != null} copyCb=${menuState?.onCopyRequested != null}")
        menuState?.onCopyRequested?.invoke()
        hide()
    }

    /** Open Google Translate's floating panel with the selected text (web URL fallback when the app is absent), hide the menu, and (Lite only) hide the panel so the dialog-style panel is visible. */
    fun translate() {
        val text = resolveText() ?: run {
            selectLog("translate resolveText=null, no panel")
            return
        }
        // Silence the reader BEFORE the Translate panel opens: the
        // panel is a separate activity, so stopping after the intent
        // lands too late and the word is spoken under it.
        onPauseReading()
        onHideLitePanel()
        hide()
        val opened = openTranslateApp(text)
        selectLog("translate len=${text.length} text=${text.take(30)} opened=$opened")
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
// onHideLitePanel comes before getSelectedWord so the trailing lambda
// still binds to getSelectedWord (Kotlin binds it to the last param).
fun createReaderTextToolbar(
    context: Context,
    onHideLitePanel: () -> Unit = {},
    onPauseReading: () -> Unit = {},
    getSelectedWord: () -> String?,
): ReaderTextToolbar = ReaderTextToolbar(
    getSelectedWord = getSelectedWord,
    openUrl = { url -> openUrl(context, url) },
    readClipboardText = { readClipboardText(context) },
    shareText = { text -> shareText(context, text) },
    openTranslateApp = { text -> openTranslateApp(context, text) },
    onHideLitePanel = onHideLitePanel,
    onPauseReading = onPauseReading,
    getClipboardClip = {
        runCatching { clipboardManager(context)?.primaryClip }.getOrNull()
    },
    setClipboardClip = { clip ->
        clip?.let {
            runCatching { clipboardManager(context)?.setPrimaryClip(it) }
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

private fun readClipboardText(context: Context): String? {
    val clipboard =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0)?.text?.toString()
}

private const val TAG = "ReaderSelectionMenu"

// Temporary diagnostic tag for the drag-select race (Dec 2026): one tag
// so Termux filters one stream (logcat -s SeeLessSelect). Remove the
// logs + this tag once the cause is confirmed.
// Log.d throws on the JVM (unit tests run there), so the diagnostic
// logs go through runCatching — a test must never fail on a log line.
// Internal, not private: ReaderContent logs to the same tag.
internal const val SELECT_LOG_TAG = "SeeLessSelect"

internal fun selectLog(message: String) {
    runCatching { Log.d(SELECT_LOG_TAG, message) }
}

// Menu host: renders the toolbar's menu as a Popup above the selection.
// Placed as a full-size sibling of the reader content; the selection rect
// SelectionManager gives us is in root-view coords, so it is converted
// with this box's own position in the root.
@Composable
fun ReaderSelectionMenuHost(
    toolbar: ReaderTextToolbar,
    variant: ReaderMenuVariant,
    modifier: Modifier = Modifier,
) {
    // Hooks first, then the early return: the remember count must be the
    // same on every composition, hidden or shown.
    var anchorPos by remember { mutableStateOf(Offset.Zero) }
    var anchorSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    var showOverflow by remember { mutableStateOf(false) }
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
                    if (variant == ReaderMenuVariant.Lite) {
                        // Lite: two icon buttons only.
                        IconButton(onClick = { toolbar.translate() }) {
                            Icon(Icons.Filled.Language, contentDescription = "Translate")
                        }
                        IconButton(onClick = { toolbar.copy() }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy")
                        }
                    } else {
                        // Full: Translate + Copy (icon + text) + overflow.
                        MenuTextButton(
                            icon = Icons.Filled.Language,
                            text = "Translate",
                            onClick = { toolbar.translate() },
                        )
                        MenuTextButton(
                            icon = Icons.Filled.ContentCopy,
                            text = "Copy",
                            onClick = { toolbar.copy() },
                        )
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
                }
            }
        }
    }
}

// Menu button with icon + text (Full variant).
@Composable
private fun MenuTextButton(icon: ImageVector, text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text)
    }
}

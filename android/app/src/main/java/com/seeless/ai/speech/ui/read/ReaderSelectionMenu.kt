package com.seeless.ai.speech.ui.read

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
// learning language; source auto-detected).
internal fun translateUrl(text: String, targetLang: String = "vi"): String =
    "https://translate.google.com/?sl=auto&tl=$targetLang" +
        "&text=${URLEncoder.encode(text, "UTF-8")}&op=translate"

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
    // Lite only: hide the overlay panel after opening Translate, so the
    // browser page is fully visible (the overlay would cover it otherwise).
    private val onHideLitePanel: () -> Unit = {},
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
        menuState = MenuState(rect, onCopyRequested)
        status = TextToolbarStatus.Shown
    }

    override fun hide() {
        menuState = null
        status = TextToolbarStatus.Hidden
    }

    // Text for Translate/Share/Search: the tapped word first; a drag
    // selection (no tap) is copied to the clipboard and read back.
    private fun resolveText(): String? {
        getSelectedWord()?.let { return it }
        menuState?.onCopyRequested?.invoke()
        return readClipboardText()?.takeIf { it.isNotBlank() }
    }

    /** Copy the selection (system clipboard), then hide the menu. */
    fun copy() {
        menuState?.onCopyRequested?.invoke()
        hide()
    }

    /** Open Google Translate with the selected text, hide the menu, and (Lite only) hide the panel. */
    fun translate() {
        val text = resolveText() ?: return
        openUrl(translateUrl(text))
        hide()
        onHideLitePanel()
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
    getSelectedWord: () -> String?,
): ReaderTextToolbar = ReaderTextToolbar(
    getSelectedWord = getSelectedWord,
    openUrl = { url -> openUrl(context, url) },
    readClipboardText = { readClipboardText(context) },
    shareText = { text -> shareText(context, text) },
    onHideLitePanel = onHideLitePanel,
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

private fun readClipboardText(context: Context): String? {
    val clipboard =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0)?.text?.toString()
}

private const val TAG = "ReaderSelectionMenu"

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

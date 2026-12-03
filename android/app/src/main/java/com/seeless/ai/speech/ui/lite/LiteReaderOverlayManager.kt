package com.seeless.ai.speech.ui.lite

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import com.seeless.ai.speech.overlay.OverlayPermission
import com.seeless.ai.speech.reader.ReaderSettingsStore
import com.seeless.ai.speech.reader.ReaderViewModel
import com.seeless.ai.speech.reader.WordPlayerSpeaker
import com.seeless.ai.speech.ui.read.createReaderTextToolbar
import com.seeless.ai.speech.ui.read.selectedWordText
import com.seeless.ai.speech.ui.theme.SeeLessTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

// Lite reader overlay: a centred floating panel over other apps, hosted in
// a WindowManager overlay window (no Activity, so the app under it never
// reloads). The panel hides when a read finishes; the Smart Bubble stays.
//
// One voice, reader side: when the reader starts speaking it asks the app
// (via onSpeechStarting) to stop other playback first. The reverse path
// (Speak while reading) pauses this reader first: the app's playback
// controller calls pauseReading() before every Speak play; see FAST_READ.md.
class LiteReaderOverlayManager(
    private val context: Context,
    speaker: WordPlayerSpeaker,
    private val scope: CoroutineScope,
    settingsStore: ReaderSettingsStore = ReaderSettingsStore(),
    private val onSpeechStarting: () -> Unit = {},
    private val onOpenMainApp: () -> Unit = {},
) {
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val viewModel = ReaderViewModel(scope, speaker, settingsStore)

    // Custom selection menu (Lite): the overlay window has no DecorView,
    // so the system menu never appears — the app draws its own (2 icons).
    private val liteToolbar = createReaderTextToolbar(
        context = context,
        getSelectedWord = {
            val state = viewModel.uiState.value
            selectedWordText(state.selectedWordIndex, state.words)
        },
        // Full passage text for Select All (menu button): one tap
        // selects the whole passage being read.
        getFullText = { viewModel.uiState.value.words.joinToString(" ") },
        // Hide the panel while Translate opens: the popup is a normal
        // app window, so the overlay panel covers it (live test
        // 2026-12-03 — keeping the panel visible failed). The hide
        // only pauses, so the panel comes back at the same word.
        onHideLitePanel = { hideTemporarily() },
        // Pause (not stop) when the selection menu opens: the position
        // is kept so Play resumes from the selected spot.
        onPauseReading = { viewModel.pause() },
    )

    private var panelView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var panelLifecycleOwner: OverlayLifecycleOwner? = null

    // Translate-hide episode: the panel is hidden while the popup is
    // open, then comes back by itself after 6 s. The flag scopes the
    // bubble same-text resume rule to this episode only.
    private var hiddenForTranslate = false
    private var hiddenGeneration = -1
    private var reShowJob: Job? = null

    val isVisible: Boolean get() = panelView != null

    // Reading finished: the panel shows the celebration for ~3 s, then
    // closes itself — the manager does NOT hide on finish anymore.
    init {
        // Reader starts speaking: stop other playback first (one voice).
        viewModel.speechStarting.onEach { onSpeechStarting() }.launchIn(scope)
    }

    /** Open the panel with [text] (no-op without overlay permission). */
    fun show(text: String, languageTag: String?, autoPlay: Boolean = false) {
        // A fresh bubble tap supersedes the pending Translate re-show.
        cancelReShow()
        if (!OverlayPermission.canDrawOverlays(context)) {
            Log.w(TAG, "show blocked: no overlay permission")
            return
        }
        if (text.isBlank()) return
        if (panelView != null) {
            hiddenForTranslate = false
            viewModel.loadText(text, languageTag)
            // Panel already open: reload then read aloud when asked.
            if (autoPlay) startReadingAloud()
            return
        }
        if (hiddenForTranslate && text == viewModel.currentText) {
            // Same passage the reader paused on for Translate: resume
            // it at the paused word instead of reloading from word 0.
            // A new clipboard text takes the normal load path below.
            hiddenForTranslate = false
            if (addPanelView() && autoPlay) startReadingAloud()
            return
        }
        hiddenForTranslate = false
        viewModel.loadText(text, languageTag)
        if (addPanelView() && autoPlay) startReadingAloud()
    }

    // Attach the panel view for the ViewModel's current passage (no
    // reload): show() uses it for a fresh passage, the Translate
    // re-show timer for the paused one. False when the window could
    // not be added.
    private fun addPanelView(): Boolean {
        val (screenWidth, screenHeight) = screenSize()
        val params = WindowManager.LayoutParams(
            (screenWidth * 0.92).toInt(),
            (screenHeight * 0.72).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // No FLAG_NOT_FOCUSABLE: the window takes focus so system Back
            // reaches it (item 13). The app under it keeps running — only
            // window focus moves, its Activity is not paused.
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.CENTER }
        val owner = OverlayLifecycleOwner()
        val view = ComposeView(context).apply {
            // Compose in an overlay window has no Activity owner: attach a
            // manager-owned lifecycle before the view attaches, or it crashes.
            setViewTreeOwners(this, owner)
            // System Back exits Lite like X (from the reader or its settings).
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    hide()
                    true
                } else {
                    false
                }
            }
            setContent {
                SeeLessTheme {
                    LiteReaderPanel(
                        viewModel = viewModel,
                        onClose = { hide() },
                        onTopBarDrag = { drag -> moveBy(drag.x, drag.y) },
                        onOpenMainApp = onOpenMainApp,
                        textToolbar = liteToolbar,
                    )
                }
            }
        }
        owner.onCreate()
        try {
            windowManager.addView(view, params)
        } catch (t: Throwable) {
            Log.w(TAG, "addView failed: ${t.message}")
            owner.onDestroy()
            return false
        }
        panelView = view
        layoutParams = params
        panelLifecycleOwner = owner
        owner.onStart()
        owner.onResume()
        // Take focus so the Back key listener above receives key events.
        view.requestFocus()
        return true
    }

    // ViewTree* classes exist at runtime but the Kotlin compiler cannot see
    // them on the compile classpath, so set them via reflection (workaround).
    private fun setViewTreeOwners(view: View, owner: OverlayLifecycleOwner) {
        try {
            listOf(
                "androidx.lifecycle.ViewTreeLifecycleOwner",
                "androidx.lifecycle.ViewTreeViewModelStoreOwner",
                "androidx.savedstate.ViewTreeSavedStateRegistryOwner",
            ).forEach { className ->
                Class.forName(className).methods
                    .firstOrNull { it.name == "set" && it.parameterCount == 2 }
                    ?.invoke(null, view, owner)
            }
        } catch (e: Exception) {
            Log.w(TAG, "setViewTreeOwners failed: ${e.message}")
        }
    }

    // Auto-play on bubble tap, honoring the stored speaker value (OFF =
    // silent WPM pacing, ON = voice). Never force the speaker on here.
    private fun startReadingAloud() {
        viewModel.play()
    }

    /** Pause the reader (one voice: Speak pauses it before playing). */
    fun pauseReading() {
        viewModel.pause()
    }

    /** Stop reading and remove the panel (bubble stays). */
    fun hide() {
        cancelReShow()
        hiddenForTranslate = false
        if (panelView == null) return
        viewModel.stop()
        detachPanelView()
    }

    // Hide the panel while Translate opens (pause only — the position
    // is kept), then bring it back by itself after 6 s at the same
    // word, still paused. Never stops: hide() is the one that resets
    // to word 0 (X button, finish, Back).
    fun hideTemporarily() {
        if (panelView == null) return
        cancelReShow()
        viewModel.pause()
        detachPanelView()
        hiddenForTranslate = true
        hiddenGeneration = viewModel.textGeneration
        reShowJob = scope.launch {
            delay(RE_SHOW_DELAY_MS)
            // Only the paused passage comes back: a newer load (bubble
            // tap with new text) clears the flag and cancels this job.
            if (hiddenForTranslate && viewModel.textGeneration == hiddenGeneration) {
                hiddenForTranslate = false
                addPanelView()
            }
        }
    }

    // Drop the pending Translate re-show (fresh bubble tap, full hide,
    // or a new temp-hide restarting the timer).
    private fun cancelReShow() {
        reShowJob?.cancel()
        reShowJob = null
    }

    // Remove the panel view and tear its lifecycle owner down (the
    // ViewModel state — words, position, elapsed — is untouched).
    private fun detachPanelView() {
        val view = panelView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Throwable) {
        }
        // Panel gone: tear the owner down (recomposer stops with it).
        panelLifecycleOwner?.let {
            it.onPause()
            it.onStop()
            it.onDestroy()
        }
        panelLifecycleOwner = null
        panelView = null
        layoutParams = null
    }

    // Topbar drag moves the whole window (the only way to move the panel).
    private fun moveBy(dx: Float, dy: Float) {
        val view = panelView ?: return
        val params = layoutParams ?: return
        params.x += dx.toInt()
        params.y += dy.toInt()
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Throwable) {
        }
    }

    private fun screenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val dm = context.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    }

    companion object {
        private const val TAG = "SeeLessLiteReader"

        // Translate re-show delay: 3 s returned while the popup was
        // still open, so a second lookup sent its text to a popup
        // already holding the old text (it does not take the new word).
        // 6 s lets the user close Translate first, then the panel
        // comes back just in time (Manh 2026-12-03; raised from 5 s).
        private const val RE_SHOW_DELAY_MS = 6000L
    }
}

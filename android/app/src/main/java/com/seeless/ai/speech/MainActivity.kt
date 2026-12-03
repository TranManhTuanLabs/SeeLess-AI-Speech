package com.seeless.ai.speech

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.seeless.ai.speech.capture.IntentTextCapture
import com.seeless.ai.speech.clipboard.ClipboardCaptureNotifier
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.playback.dispatchFully
import com.seeless.ai.speech.ui.SeeLessAppRoot
import com.seeless.ai.speech.ui.theme.SeeLessTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        enableEdgeToEdge()
        setContent {
            val app = application as SeeLessApp
            val themeMode by app.themeMode.collectAsState()
            val customDarkBg by app.customDarkBackgroundHex.collectAsState()
            SeeLessTheme(
                themeMode = themeMode,
                customDarkBackgroundHex = customDarkBg,
            ) {
                SeeLessAppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        val app = application as SeeLessApp
        app.ensureClipboardMonitoring()
        if (app.isPipelineActive()) {
            app.smartBubbleController.refresh()
            if (intent?.action == ClipboardCaptureNotifier.ACTION_CAPTURE_CLIPBOARD) {
                scope.launch { captureClipboardWithFocus(app) }
            }
        } else {
            app.smartBubbleController.hideOnlyUi()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val app = application as SeeLessApp
        // Tab request (Lite in-app button → Speak): action-independent —
        // the launch intent's action is MAIN, so check the extra first.
        // Runs from onCreate and onNewIntent (activity already open).
        intent.getStringExtra(SeeLessApp.EXTRA_OPEN_TAB)?.let { app.requestOpenTab(it) }
        when (intent.action) {
            ClipboardCaptureNotifier.ACTION_CAPTURE_CLIPBOARD -> {
                scope.launch { captureClipboardWithFocus(app) }
                return
            }
            Intent.ACTION_SEND, Intent.ACTION_PROCESS_TEXT -> {
                // Handled by TextCaptureEntryActivity (headless). Should not reach MainActivity.
                Log.i(TAG, "Share/ProcessText reached MainActivity unexpectedly action=${intent.action}")
            }
        }
    }

    /**
     * Notification / focused clipboard capture path.
     * Manual command: capture latest clipboard; speak if successful.
     * (Same semantic as Bubble Capture Clipboard Now.)
     */
    private suspend fun captureClipboardWithFocus(app: SeeLessApp) {
        if (!app.isPipelineActive()) return
        val ok = app.captureClipboardNowAndSpeak()
        Log.i(TAG, "captureClipboardWithFocus ok=$ok")
    }

    companion object {
        private const val TAG = "SeeLessMain"
    }
}

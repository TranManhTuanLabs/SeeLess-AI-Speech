package com.seeless.ai.speech.clipboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.capture.IntentTextCapture
import com.seeless.ai.speech.core.DomainResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Headless Share / ProcessText entry — does not show MainActivity UI.
 *
 * Flow (like system TTS / Translate share targets):
 *   ACTION_SEND / ACTION_PROCESS_TEXT
 *     → parse text
 *     → ActiveText
 *     → Speak
 *     → finish()  (user stays in / returns to original app)
 */
class TextCaptureEntryActivity : Activity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var handled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "ENTRY_CREATED action=${intent?.action}")
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handled = false
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (handled) return
        handled = true
        val app = application as SeeLessApp
        if (!app.isPipelineActive()) {
            Log.i(TAG, "ENTRY_IGNORED active=OFF")
            finishQuiet()
            return
        }
        when (val parsed = IntentTextCapture.fromIntent(intent)) {
            is DomainResult.Ok -> {
                Log.i(TAG, "ENTRY_PARSED source=${parsed.value.source} len=${parsed.value.text.length}")
                when (val cap = app.captureCoordinator.captureFromResult(parsed.value)) {
                    is DomainResult.Ok -> {
                        app.notifyActiveTextChanged()
                        scope.launch {
                            val spoken = app.speakCurrentActiveText()
                            Log.i(TAG, "ENTRY_SPEAK ok=$spoken")
                            finishQuiet()
                        }
                    }
                    is DomainResult.Err -> {
                        Log.w(TAG, "ENTRY_CAPTURE_FAIL ${cap.error.message}")
                        finishQuiet()
                    }
                }
            }
            is DomainResult.Err -> {
                Log.w(TAG, "ENTRY_PARSE_FAIL ${parsed.error.message}")
                finishQuiet()
            }
        }
    }

    private fun finishQuiet() {
        // ProcessText callers expect a result; empty replacement keeps original text.
        if (intent?.action == Intent.ACTION_PROCESS_TEXT) {
            setResult(RESULT_OK, Intent())
        }
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val TAG = "SeeLessCapture"
    }
}

package com.seeless.ai.speech.clipboard

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import com.seeless.ai.speech.SeeLessApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Transient focused Activity for M1 "Capture Clipboard Now".
 *
 * Android 10+ only allows getPrimaryClip() when the app has window focus
 * (or is the default IME). Overlay taps do not grant focus, so Bubble/Menu
 * launch this Activity briefly:
 *
 *   user tap → this Activity gains focus → read clipboard → Speak → finish
 *
 * Not a permanent UI. Does not rely on OnPrimaryClipChangedListener.
 */
class ClipboardCaptureActivity : Activity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var captureStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep translucent / no layout chrome — avoid OEM black system-bar flash
        window.setFlags(
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        )
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        overridePendingTransition(0, 0)
        Log.i(TAG, "CAPTURE_ACTIVITY_CREATED")
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        Log.i(TAG, "CAPTURE_ACTIVITY_FOCUS hasFocus=$hasFocus")
        if (hasFocus) {
            scheduleCaptureOnce()
        }
    }

    override fun onResume() {
        super.onResume()
        // Backup if focus callback already fired before resume
        if (hasWindowFocus()) {
            scheduleCaptureOnce()
        }
    }

    private fun scheduleCaptureOnce() {
        if (captureStarted) return
        captureStarted = true
        // Let focus settle before getPrimaryClip (platform timing)
        window.decorView.post {
            scope.launch {
                val app = application as SeeLessApp
                Log.i(TAG, "CAPTURE_ACTIVITY_READ_START")
                // Fast Read tap: capture without Speak, open Lite instead
                // (the main app stays closed so the app under it keeps its place).
                val openLite = intent.getBooleanExtra(SeeLessApp.EXTRA_OPEN_LITE_READER, false)
                val ok = try {
                    if (openLite) {
                        val text = app.captureClipboardNowForRead()
                        if (text != null) {
                            app.liteReaderOverlay.show(
                                text,
                                app.defaultSpeakOptions().languageTag,
                                autoPlay = true,
                            )
                            true
                        } else {
                            false
                        }
                    } else {
                        app.captureClipboardNowAndSpeak()
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "CAPTURE_ACTIVITY_ERROR ${t.javaClass.simpleName}: ${t.message}")
                    false
                }
                Log.i(TAG, "CAPTURE_ACTIVITY_RESULT ok=$ok")
                finish()
            }
        }
    }

    override fun finish() {
        super.finish()
        // No enter/exit animation to minimize disruption over Chrome
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val TAG = "SeeLessCapture"
    }
}

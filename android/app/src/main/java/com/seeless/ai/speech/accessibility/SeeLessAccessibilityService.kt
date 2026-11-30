package com.seeless.ai.speech.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.playback.dispatchFully
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Narrow Accessibility Shortcut entry:
 * On service connect / gesture, capture clipboard → ActiveText → Speak via existing pipeline.
 *
 * Must NOT become a screen reader, OCR engine, or general automation layer.
 */
class SeeLessAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        serviceInfo = serviceInfo.apply {
            eventTypes = 0 // do not monitor screen content
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = 0
            notificationTimeout = 0
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty — no continuous screen monitoring
    }

    override fun onInterrupt() = Unit

    /** Invoked from Settings button or future accessibility button callback. */
    fun triggerSpeakClipboard() {
        val app = application as? SeeLessApp ?: return
        if (!app.isPipelineActive()) return
        if (!app.isTtsReady()) return
        scope.launch {
            when (val cap = app.captureCoordinator.captureClipboard()) {
                is DomainResult.Ok -> {
                    app.notifyActiveTextChanged()
                    app.playbackController.dispatchFully(
                        PlaybackCommand.Play(cap.value.value)
                    )
                }
                is DomainResult.Err -> Unit
            }
        }
    }
}

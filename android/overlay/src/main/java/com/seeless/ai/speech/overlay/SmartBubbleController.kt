package com.seeless.ai.speech.overlay

import android.util.Log
import com.seeless.ai.speech.core.ActiveTextHolder
import com.seeless.ai.speech.core.IdleReadyTimeoutPolicy
import com.seeless.ai.speech.core.IdleReadyTimeoutTracker
import com.seeless.ai.speech.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Smart Bubble controller — core product interaction (M1 semantics).
 *
 * Primary tap is ALWAYS:
 *   Capture Clipboard Now → ActiveText → Speak from beginning
 *
 * Primary tap is NEVER Pause/Resume.
 * Pause/Resume/Stop/Replay belong to playback controls (Speak tab, menu Replay,
 * system MediaSession) — not the primary Bubble tap.
 *
 * Playing/Paused → presentation Docked (impl Active).
 */
class SmartBubbleController(
    private val activeTextHolder: ActiveTextHolder,
    private val playbackController: PlaybackController,
    private val scope: CoroutineScope,
    private val overlay: BubbleOverlayHost,
    private val timeoutTracker: IdleReadyTimeoutTracker = IdleReadyTimeoutTracker(),
    /**
     * Unified M1 capture+speak command used by primary tap and
     * Expanded → Capture Clipboard Now.
     */
    private val onCaptureClipboardNow: (suspend () -> Boolean)? = null,
    /** Replay current ActiveText from beginning (menu only). */
    private val onReplayActiveText: (suspend () -> Boolean)? = null,
    private val onStopPlayback: (() -> Unit)? = null,
    /** Open main SeeLess app from expand menu. */
    private val onOpenMainApp: (() -> Unit)? = null,
    /** Fast Read tap mode: current bubbleMode == fast_read (shared Settings pref). */
    private val isFastReadMode: () -> Boolean = { false },
    /** Capture for Fast Read: focused capture that opens Lite, never Speaks. */
    private val onCaptureForFastRead: (suspend () -> Boolean)? = null,
    /** Current mode label for the expand-menu toggle row ("Speak" / "Fast Read"). */
    private val bubbleModeLabel: () -> String = { "Speak" },
    /** Flip bubbleMode; returns the new label (same setting as Settings). */
    private val onToggleBubbleMode: () -> String = { "Speak" },
) {
    private val _uiState = MutableStateFlow(BubbleUiState.Hidden)
    val uiState: StateFlow<BubbleUiState> = _uiState.asStateFlow()

    private val _affordance = MutableStateFlow(BubbleAffordance.None)
    val affordance: StateFlow<BubbleAffordance> = _affordance.asStateFlow()

    @Volatile
    var featureEnabled: Boolean = true

    private var timeoutJob: Job? = null

    fun startObserving() {
        hideOnlyUi()
        activeTextHolder.changes
            .onEach { text ->
                Log.i(
                    TAG,
                    "ACTIVE_TEXT_RECEIVED usable=${text?.isUsable == true} len=${text?.value?.length ?: 0}",
                )
                refresh()
            }
            .launchIn(scope)
        playbackController.state
            .onEach { refresh() }
            .launchIn(scope)
        startTimeoutLoop()
        Log.i(TAG, "startObserving overlay=${overlay.javaClass.name}")
    }

    fun refresh() {
        val hasText = activeTextHolder.current?.isUsable == true
        val speech = playbackController.state.value
        // M1: primary surface stays available for Capture Clipboard Now while feature is on
        val affordance = BubbleAffordanceMapper.map(hasText, speech)
        _affordance.value = affordance

        if (!featureEnabled || !overlay.canDrawOverlays()) {
            Log.i(
                TAG,
                "refresh gated featureEnabled=$featureEnabled overlay=${overlay.canDrawOverlays()}",
            )
            timeoutTracker.clear()
            hideOnlyUi()
            return
        }

        val nextUi = BubbleAffordanceMapper.uiStateFor(affordance)
        val old = _uiState.value
        if (nextUi == BubbleUiState.Hidden) {
            timeoutTracker.clear()
            hideOnlyUi()
            if (old != BubbleUiState.Hidden) {
                Log.i(TAG, "STATE_CHANGE $old->Hidden")
            }
            return
        }

        val wasVisible = old != BubbleUiState.Hidden
        _uiState.value = nextUi
        if (old != nextUi) {
            Log.i(TAG, "STATE_CHANGE $old->$nextUi")
        }
        // Playing/Paused → Active (= Docked). Applied immediately on state change.
        overlay.show(nextUi, affordance)

        val shouldArm = IdleReadyTimeoutPolicy.shouldRunTimer(
            hasUsableActiveText = hasText,
            speech = speech,
            bubbleVisible = true,
        )
        if (shouldArm) {
            if (!timeoutTracker.isArmed || !wasVisible) {
                timeoutTracker.onEnterOrResetIdleReady()
            }
        } else {
            timeoutTracker.suspend()
        }
    }

    fun hideOnlyUi() {
        _uiState.value = BubbleUiState.Hidden
        overlay.hide()
        timeoutTracker.clear()
    }

    /**
     * Primary Smart Bubble action (M1):
     * Capture Clipboard Now → replace ActiveText → Speak from beginning.
     * Valid while Idle/Ready, Playing, or Paused — always a capture/play command.
     */
    fun onUserTap() {
        timeoutTracker.onInteraction()
        Log.i(TAG, "BUBBLE_TAP")
        Log.i(TAG, "CAPTURE_CLIPBOARD_COMMAND source=primary_tap")
        scope.launch {
            // Fast Read tap: capture then open Lite (no Speak, no main app).
            val fastRead = isFastReadMode()
            val ok = if (fastRead) {
                onCaptureForFastRead?.invoke() == true
            } else {
                onCaptureClipboardNow?.invoke() == true
            }
            Log.i(TAG, "BUBBLE_TAP result=$ok fastRead=$fastRead")
            refresh()
        }
    }

    fun onUserLongPress() {
        timeoutTracker.onInteraction()
        Log.i(TAG, "LONG_PRESS_MENU")
        val host = overlay
        if (host is SmartSidebarOverlayManager) {
            // Menu Capture row does the opposite of the tap mode (fixed at
            // menu-open time, so its label and its action always agree).
            val fastRead = isFastReadMode()
            host.showExpandedMenu(
                onReplay = {
                    scope.launch {
                        val ok = onReplayActiveText?.invoke() == true
                        Log.i(TAG, "MENU_REPLAY ok=$ok")
                        refresh()
                    }
                },
                onCaptureClipboard = {
                    Log.i(TAG, "CAPTURE_MENU_TAP")
                    Log.i(TAG, "CAPTURE_CLIPBOARD_COMMAND source=menu")
                    scope.launch {
                        val ok = if (fastRead) {
                            onCaptureClipboardNow?.invoke() == true
                        } else {
                            onCaptureForFastRead?.invoke() == true
                        }
                        Log.i(TAG, "MENU_CAPTURE ok=$ok fastRead=$fastRead")
                        refresh()
                    }
                },
                onStop = {
                    Log.i(TAG, "STOP_MENU_TAP")
                    onStopPlayback?.invoke()
                    refresh()
                },
                onTranslatePlaceholder = {
                    Log.i(TAG, "Translate+Speak placeholder — not functional yet")
                },
                onSummarizePlaceholder = {
                    Log.i(TAG, "Summarize+Speak placeholder — not functional yet")
                },
                onHide = { onUserDismiss() },
                onOpenApp = {
                    Log.i(TAG, "OPEN_APP_MENU")
                    onOpenMainApp?.invoke()
                },
                bubbleModeLabel = bubbleModeLabel(),
                onToggleBubbleMode = onToggleBubbleMode,
                // Opposite of the tap: Fast Read mode → Speak, Speak mode → Fast Read.
                captureRowTitle = if (fastRead) {
                    "🔊 Capture Clipboard Now"
                } else {
                    "📖 Capture Clipboard to Read"
                },
            )
        } else {
            Log.w(TAG, "LONG_PRESS host_not_SmartSidebarOverlayManager")
        }
    }

    fun onUserDismiss() {
        hideOnlyUi()
    }

    private fun startTimeoutLoop() {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            while (isActive) {
                delay(15_000)
                if (timeoutTracker.isExpired()) {
                    Log.i(TAG, "idle timeout → Hidden")
                    hideOnlyUi()
                }
            }
        }
    }

    companion object {
        private const val TAG = "SeeLessSidebar"
    }
}

package com.seeless.ai.speech.overlay

import android.annotation.SuppressLint
import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.UnderlineSpan
import android.util.Log
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import kotlin.math.abs

/**
 * HyperOS Quick Ball–inspired Smart Sidebar.
 *
 * Interaction model (not a visual clone):
 * - Edge-attached vertical tab
 * - Half-retracted when idle (EdgeIdle)
 * - Expanded action sheet on tap
 * - Compact indicator while Playing/Paused
 * - Minimal content obstruction
 *
 * NEVER a centered circular chat-head.
 */
class SmartSidebarOverlayManager(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit = {},
    private val onDismissRequest: () -> Unit = {},
    private val appearanceProvider: () -> BubbleSidebarAppearance = { BubbleSidebarAppearance() },
) : BubbleOverlayHost {

    private val appContext = context.applicationContext
    private val windowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var container: FrameLayout? = null
    /** Visible tab only — width is visual, not the full touch window. */
    private var visualTab: FrameLayout? = null
    private var label: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var menuPopup: PopupWindow? = null
    private var dockLeft = false
    /** Remembered edge preference across orientation changes. */
    private var preferredDockLeft = false
    private var lastState: BubbleUiState? = null
    private var configCallbacksRegistered = false
    /** Last visual width applied (peek or full); used for layout gravity of visual tab. */
    private var lastVisualWidthPx = 0

    private var downX = 0f
    private var downY = 0f
    private var paramX = 0
    private var paramY = 0
    private var moved = false
    private var longPressFired = false

    // Idle tuck: 4s after the last touch, tuck back to a half-peek at the
    // edge (still visible + tappable). This is a TUCK, not a hide — the
    // 8-minute auto-hide was removed by owner decision and must not return.
    private val autoTuckRunnable = Runnable {
        val lp = layoutParams ?: return@Runnable
        val view = container ?: return@Runnable
        if (view.parent == null) return@Runnable
        if (menuPopup != null) return@Runnable
        snapToEdge(lp, halfRetract = true)
        applyShape(dockLeft)
        try {
            windowManager.updateViewLayout(view, lp)
            Log.i(TAG, "AUTO_TUCK idle 4s → half-peek x=${lp.x} w=${lp.width}")
        } catch (_: Throwable) {
        }
    }

    /** Restart the 4s idle-tuck countdown (call when a touch ends). */
    private fun scheduleAutoTuck() {
        mainHandler.removeCallbacks(autoTuckRunnable)
        mainHandler.postDelayed(autoTuckRunnable, AUTO_TUCK_DELAY_MS)
    }

    /** Cancel a pending idle tuck (call while the user is touching). */
    private fun cancelAutoTuck() {
        mainHandler.removeCallbacks(autoTuckRunnable)
    }

    private val configCallbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            mainHandler.post { relayoutForConfiguration(newConfig) }
        }

        override fun onLowMemory() = Unit
    }

    private val gestureDetector = GestureDetector(
        appContext,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            // Tap is handled on ACTION_UP in handleTouch so drag jitter does not
            // suppress outside-app single taps (onSingleTapUp was gated by moved).
            override fun onSingleTapUp(e: MotionEvent): Boolean = true
            override fun onLongPress(e: MotionEvent) {
                if (moved) return
                longPressFired = true
                // Do NOT call showExpandedMenu() here with empty defaults —
                // SmartBubbleController.onUserLongPress supplies real actions.
                mainHandler.post {
                    Log.i(TAG, "LONG_PRESS_TRIGGER")
                    onLongPress()
                }
            }
        },
    )

    init {
        Log.i(TAG, "created class=${javaClass.name}")
        Log.i("SeeLessOverlay", "class=${javaClass.name}")
    }

    override fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(appContext)
        } else true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun show(uiState: BubbleUiState, affordance: BubbleAffordance) {
        if (!canDrawOverlays()) {
            Log.w(TAG, "SHOW skipped no_overlay_permission")
            return
        }
        if (uiState == BubbleUiState.Hidden) {
            hide()
            return
        }

        ensureView()
        val view = container ?: return
        val lp = layoutParams ?: return

        val height = when (uiState) {
            BubbleUiState.Active -> dp(TAB_HEIGHT_ACTIVE_DP)
            else -> dp(TAB_HEIGHT_DP)
        }
        lp.height = height

        label?.text = when (affordance) {
            BubbleAffordance.Playing -> "❚❚"
            BubbleAffordance.Paused -> "▶"
            BubbleAffordance.ReadySpeak -> "▶"
            BubbleAffordance.None -> ""
        }

        // EdgeIdle = visual peek at edge; Active/Expanded = full visual tab.
        // Window includes invisible hit padding (see snapToEdge) — visual width unchanged.
        val half = uiState == BubbleUiState.EdgeIdle
        snapToEdge(lp, halfRetract = half)
        applyShape(dockLeft)

        try {
            if (view.parent == null) {
                windowManager.addView(view, lp)
            } else {
                windowManager.updateViewLayout(view, lp)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "window update failed: ${t.message}")
        }

        when (uiState) {
            BubbleUiState.EdgeIdle -> Log.i(TAG, "SHOW_EDGE_IDLE x=${lp.x} w=${lp.width} h=${lp.height}")
            BubbleUiState.Active -> Log.i(TAG, "SHOW_ACTIVE affordance=$affordance")
            BubbleUiState.Expanded -> Log.i(TAG, "SHOW_EXPANDED")
            else -> Log.i(TAG, "SHOW state=$uiState")
        }
        logStateChange(uiState)
    }

    override fun hide() {
        dismissMenu()
        cancelAutoTuck()
        val view = container ?: return
        try {
            if (view.parent != null) windowManager.removeView(view)
        } catch (_: Throwable) {
        }
        Log.i(TAG, "HIDE")
        logStateChange(BubbleUiState.Hidden)
    }


    fun showExpandedMenu(
        onReplay: () -> Unit = {},
        onCaptureClipboard: () -> Unit = {},
        onStop: () -> Unit = {},
        onTranslatePlaceholder: () -> Unit = {},
        onSummarizePlaceholder: () -> Unit = {},
        onHide: () -> Unit = onDismissRequest,
        onOpenApp: () -> Unit = {},
        /** Current bubble-mode label for the toggle row; null hides the row. */
        bubbleModeLabel: String? = null,
        /** Flip bubbleMode; returns the new label to show in place. */
        onToggleBubbleMode: (() -> String)? = null,
        /** Live mode reader: the Capture row follows a toggle in the open menu. */
        isFastReadMode: () -> Boolean = { false },
        /** Capture row title for the live mode (opposite of the tap mode). */
        captureTitleForMode: (Boolean) -> String = { fastRead ->
            if (fastRead) "🔊 Speak From Clipboard" else "📖 Read From Clipboard"
        },
    ) {
        val anchor = container ?: return
        dismissMenu()
        cancelAutoTuck()
        logStateChange(BubbleUiState.Expanded)
        Log.i(TAG, "SHOW_EXPANDED")

        val panel = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(0xF0222222.toInt())
                cornerRadius = dp(12).toFloat()
            }
        }
        fun item(title: String, action: () -> Unit): TextView {
            val view = TextView(appContext).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 15f
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setOnClickListener {
                    dismissMenu()
                    action()
                }
            }
            panel.addView(view)
            return view
        }
        // Capture row view is created after the toggle row (menu order is
        // locked), but the toggle handler must update it: keep the reference.
        var captureView: TextView? = null
        // Fast Read mode toggle — first row (Manh): shortcut into the same
        // bubbleMode setting as Settings. Tap flips the label in place; the
        // Capture row below follows it at once; the menu closes ~2s later
        // so the user sees the change.
        if (bubbleModeLabel != null && onToggleBubbleMode != null) {
            val toggleView = TextView(appContext).apply {
                text = modeToggleTitle(bubbleModeLabel)
                setTextColor(Color.WHITE)
                textSize = 15f
                setPadding(dp(16), dp(12), dp(16), dp(12))
            }
            toggleView.setOnClickListener {
                val newLabel = onToggleBubbleMode()
                toggleView.text = modeToggleTitle(newLabel)
                captureView?.text = captureTitleForMode(isFastReadMode())
                Log.i(TAG, "MODE_TOGGLE to=$newLabel")
                val shownPopup = menuPopup
                mainHandler.postDelayed({
                    if (menuPopup === shownPopup) dismissMenu()
                }, MODE_TOGGLE_DISMISS_DELAY_MS)
            }
            panel.addView(toggleView)
        }
        // Expand Features Menu — structure LOCKED (do not reorder/rename/remove slots).
        // Incomplete AI actions may be hidden via SHOW_INCOMPLETE_AI_MENU; architecture slots remain.
        // Capture row title is caller-owned: it names the action the row does (Speak / Fast Read).
        captureView = item(captureTitleForMode(isFastReadMode())) {
            Log.i(TAG, "CAPTURE_MENU_TAP")
            onCaptureClipboard()
        }
        item("⏹️ STOP") {
            Log.i(TAG, "STOP_MENU_TAP")
            onStop()
        }
        item("🔁 Replay") { onReplay() }
        if (SHOW_INCOMPLETE_AI_MENU) {
            item("🌐 Translate + Speak") { onTranslatePlaceholder() }
            item("✨ Summarize + Speak") { onSummarizePlaceholder() }
        }
        item("🚫 Hide sidebar") {
            onHide()
            hide()
        }
        item("🫧 Open AI Speech 🍭") {
            Log.i(TAG, "OPEN_APP_MENU_TAP")
            onOpenApp()
        }

        val popup = PopupWindow(
            panel,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            true,
        ).apply {
            elevation = 10f
            isOutsideTouchable = true
            setOnDismissListener {
                // System-driven dismiss (outside tap / bubble tap) must clear
                // the reference too: only dismissMenu() did, so the stale
                // reference blocked the auto-tuck guard forever.
                menuPopup = null
                // Restore edge dock after menu closes (do not leave mid-screen).
                val lp = layoutParams
                val view = container
                if (lp != null && view?.parent != null) {
                    val half = lastState == BubbleUiState.EdgeIdle
                    snapToEdge(lp, halfRetract = half)
                    applyShape(dockLeft)
                    try { windowManager.updateViewLayout(view, lp) } catch (_: Throwable) {}
                }
                scheduleAutoTuck()
            }
        }
        menuPopup = popup
        try {
            popup.showAsDropDown(anchor, if (dockLeft) dp(6) else -dp(160), -dp(8))
        } catch (_: Throwable) {
            onLongPress()
        }
    }

    /** Expand-menu mode toggle row title ("Use Bubble For: Speak / Fast Read"). */
    private fun modeToggleTitle(label: String): CharSequence {
        val full = "🫧 Use Bubble For: $label"
        // Mode name stands out: orange + underlined (the rest stays plain).
        return SpannableString(full).apply {
            val start = full.lastIndexOf(label)
            if (start >= 0) {
                setSpan(
                    ForegroundColorSpan(0xFFF6861F.toInt()),
                    start, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                setSpan(
                    UnderlineSpan(),
                    start, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }
    }

    private fun dismissMenu() {
        try { menuPopup?.dismiss() } catch (_: Throwable) {}
        menuPopup = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureView() {
        if (container != null) return
        val tv = TextView(appContext).apply {
            setTextColor(resolveGlyphColorArgb())
            textSize = 11f
            gravity = Gravity.CENTER
            text = "▶"
        }
        label = tv
        val visual = FrameLayout(appContext).apply {
            background = shapeDrawable(left = false)
            addView(
                tv,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        visualTab = visual
        // Outer window is larger than visual tab: transparent inner padding = hit target.
        // Visual width stays TAB_WIDTH / peek; do not expand drawn appearance.
        container = FrameLayout(appContext).apply {
            setBackgroundColor(Color.TRANSPARENT)
            addView(
                visual,
                FrameLayout.LayoutParams(dp(TAB_WIDTH_DP), FrameLayout.LayoutParams.MATCH_PARENT).apply {
                    gravity = Gravity.END // default right-dock: visual flush to outer edge
                },
            )
            setOnTouchListener { _, e -> handleTouch(e) }
        }
        val (screenW, screenH) = screenSizePx()
        val tabW = dp(TAB_WIDTH_DP)
        val hitPad = dp(HIT_PADDING_DP)
        lastVisualWidthPx = tabW
        layoutParams = WindowManager.LayoutParams(
            tabW + hitPad,
            dp(TAB_HEIGHT_DP),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            // NOT_FOCUSABLE overlay; LAYOUT_IN_SCREEN keeps edge docking without full-screen
            // reconfiguration that can flash system bars on some OEMs.
            // Do NOT reintroduce FLAG_LAYOUT_NO_LIMITS (flash fix retained).
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            // Default dock: right edge (Blue appearance is independent; position is always edge).
            x = (screenW - tabW - hitPad).coerceAtLeast(0)
            y = screenH / 3
            alpha = 1f
        }
        dockLeft = false
        preferredDockLeft = false
        if (!configCallbacksRegistered) {
            try {
                appContext.registerComponentCallbacks(configCallbacks)
                configCallbacksRegistered = true
            } catch (t: Throwable) {
                Log.w(TAG, "registerComponentCallbacks failed: ${t.message}")
            }
        }
        Log.i(
            TAG,
            "ensureView visual=${TAB_WIDTH_DP}dp hitPad=${HIT_PADDING_DP}dp " +
                "window=${TAB_WIDTH_DP + HIT_PADDING_DP}dp",
        )
    }

    private fun currentAppearance(): BubbleSidebarAppearance = appearanceProvider()

    /**
     * DEV trial index (0=blue,1=milk,2=pearl). Architecture retained.
     * Only used when [DEV_VISUAL_TRIAL_ENABLED] is true.
     */
    private fun trialStyleIndex(): Int {
        val period = TRIAL_STYLE_PERIOD_MS
        return ((System.currentTimeMillis() / period) % 3L).toInt()
    }

    private fun resolveFillColorArgb(): Int {
        if (DEV_VISUAL_TRIAL_ENABLED) {
            return when (trialStyleIndex()) {
                1 -> 0xDC272727.toInt() // dark (legacy milk slot)
                2 -> 0xD8EDEAE6.toInt() // pearl
                else -> 0xE01A73E8.toInt() // blue
            }
        }
        return BubbleSidebarAppearanceResolver.colorArgb(currentAppearance())
    }

    private fun resolveGlyphColorArgb(): Int {
        if (DEV_VISUAL_TRIAL_ENABLED) {
            return if (trialStyleIndex() == 0) 0xFFFFFFFF.toInt() else 0xFF333333.toInt()
        }
        return BubbleSidebarAppearanceResolver.glyphColorArgb(currentAppearance())
    }

    private fun shapeDrawable(left: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(resolveFillColorArgb())
            val r = dp(10).toFloat()
            // Outer edge flush; only inner side rounded (Quick Ball edge feel)
            cornerRadii = if (left) {
                floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
            } else {
                floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
            }
        }

    private fun applyShape(left: Boolean) {
        // Shape only on visual tab — outer container stays transparent for hit padding.
        visualTab?.background = shapeDrawable(left)
        label?.setTextColor(resolveGlyphColorArgb())
        layoutVisualTab(left)
    }

    /**
     * Pin visual tab to the outer screen edge; transparent remainder is inner hit padding.
     * left-dock → visual at START; right-dock → visual at END.
     */
    private fun layoutVisualTab(left: Boolean) {
        val visual = visualTab ?: return
        val w = if (lastVisualWidthPx > 0) lastVisualWidthPx else dp(TAB_WIDTH_DP)
        val lp = visual.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.MATCH_PARENT)
        lp.width = w
        lp.height = FrameLayout.LayoutParams.MATCH_PARENT
        lp.gravity = if (left) Gravity.START else Gravity.END
        visual.layoutParams = lp
    }

    /** Re-apply shared Bubble/Sidebar colors after Settings change or auto-rotate tick. */
    fun refreshAppearance() {
        mainHandler.post {
            val left = dockLeft
            applyShape(left)
        }
    }

    private fun handleTouch(event: MotionEvent): Boolean {
        val lp = layoutParams ?: return false
        val view = container ?: return false
        gestureDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX; downY = event.rawY
                paramX = lp.x; paramY = lp.y
                moved = false; longPressFired = false
                // Touching again: the idle-tuck countdown restarts on release.
                cancelAutoTuck()
                Log.i(
                    TAG,
                    "ACTION_DOWN x=${event.rawX.toInt()} y=${event.rawY.toInt()} " +
                        "moved=$moved longPressFired=$longPressFired state=${lastState ?: "null"}",
                )
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                cancelAutoTuck()
                val dx = (event.rawX - downX).toInt()
                val dy = (event.rawY - downY).toInt()
                val wasMoved = moved
                if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                if (moved && !wasMoved) {
                    // Expand to full visual + hit pad while dragging (stable coordinates).
                    val fullW = dp(TAB_WIDTH_DP)
                    val hitPad = dp(HIT_PADDING_DP)
                    lastVisualWidthPx = fullW
                    lp.width = fullW + hitPad
                    layoutVisualTab(dockLeft)
                    Log.i(
                        TAG,
                        "ACTION_MOVE moved false→true dx=$dx dy=$dy " +
                            "x=${event.rawX.toInt()} y=${event.rawY.toInt()} state=${lastState ?: "null"}",
                    )
                }
                if (moved) {
                    lp.x = paramX + dx; lp.y = paramY + dy
                    try { windowManager.updateViewLayout(view, lp) } catch (_: Throwable) {}
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val actionName =
                    if (event.actionMasked == MotionEvent.ACTION_UP) "ACTION_UP" else "ACTION_CANCEL"
                Log.i(
                    TAG,
                    "$actionName x=${event.rawX.toInt()} y=${event.rawY.toInt()} " +
                        "moved=$moved longPressFired=$longPressFired state=${lastState ?: "null"} " +
                        "lpBefore=${lp.x},${lp.y} w=${lp.width}",
                )
                if (moved) {
                    Log.i(TAG, "ACTION_UP_DECISION rejected_moved → SNAP_EDGE")
                    // After drag, tuck to the edge like every other idle path:
                    // half-peek when idle, full tab while playing/paused.
                    snapToEdge(lp, halfRetract = lastState == BubbleUiState.EdgeIdle)
                    applyShape(dockLeft)
                    try {
                        windowManager.updateViewLayout(view, lp)
                        Log.i(
                            TAG,
                            "SNAP_AFTER_DRAG applied x=${lp.x} y=${lp.y} w=${lp.width} " +
                                "dockLeft=$dockLeft",
                        )
                    } catch (t: Throwable) {
                        Log.e(TAG, "SNAP_AFTER_DRAG updateViewLayout failed: ${t.message}")
                    }
                } else if (event.actionMasked == MotionEvent.ACTION_UP && !longPressFired) {
                    Log.i(TAG, "ACTION_UP_DECISION accepted_tap")
                    // Outside-app reliable primary tap → Capture Clipboard Now path
                    Log.i(TAG, "BUBBLE_TAP_TRIGGER")
                    onTap()
                } else if (event.actionMasked == MotionEvent.ACTION_UP && longPressFired) {
                    Log.i(TAG, "ACTION_UP_DECISION rejected_long_press")
                }
                // Touch ended: tuck back to a half-peek after 4s idle.
                scheduleAutoTuck()
                return true
            }
        }
        return false
    }

    /**
     * Full physical display size for TYPE_APPLICATION_OVERLAY coordinates.
     *
     * Prefer maximumWindowMetrics / getRealMetrics over currentWindowMetrics:
     * on some OEMs (incl. HyperOS) currentWindowMetrics can reflect the last
     * app window (smaller than the overlay coordinate space), so right-edge
     * snap lands short of the visual screen edge.
     *
     * Does NOT require FLAG_LAYOUT_NO_LIMITS (flash fix preserved).
     */
    private fun screenSizePx(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            return bounds.width() to bounds.height()
        }
        val metrics = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return metrics.widthPixels to metrics.heightPixels
    }

    /**
     * Snap overlay to the nearest vertical screen edge.
     *
     * halfRetract (EdgeIdle) WITHOUT FLAG_LAYOUT_NO_LIMITS:
     * negative window x is clamped by the system, so visual peek is implemented by
     * shrinking visual width and pinning to the edge — still on-screen, still edge-docked.
     *
     * Window width = visualWidth + [HIT_PADDING_DP] (invisible inner touch area).
     * Visual appearance does not grow; only the effective hit target does.
     */
    private fun snapToEdge(lp: WindowManager.LayoutParams, halfRetract: Boolean) {
        val (screenW, screenH) = screenSizePx()
        val fullW = dp(TAB_WIDTH_DP)
        val hitPad = dp(HIT_PADDING_DP)
        val h = if (lp.height > 0) lp.height else dp(TAB_HEIGHT_DP)
        if (lp.height <= 0) lp.height = h

        // Decide edge from current window center.
        val basisW = if (lp.width > 0) lp.width else fullW + hitPad
        val centerX = lp.x + basisW / 2
        dockLeft = when {
            centerX < 0 -> true
            centerX > screenW -> false
            else -> centerX < screenW / 2
        }
        preferredDockLeft = dockLeft

        val visualW = if (halfRetract) {
            (fullW / 2).coerceAtLeast(dp(12))
        } else {
            fullW
        }
        lastVisualWidthPx = visualW
        // Window includes invisible hit padding on the inner side only.
        lp.width = visualW + hitPad
        lp.x = if (dockLeft) 0 else (screenW - lp.width).coerceAtLeast(0)
        layoutVisualTab(dockLeft)

        val minY = dp(48)
        val maxY = (screenH - lp.height - dp(48)).coerceAtLeast(minY)
        lp.y = lp.y.coerceIn(minY, maxY)
        Log.i(
            TAG,
            "snapToEdge dockLeft=$dockLeft half=$halfRetract x=${lp.x} y=${lp.y} " +
                "windowW=${lp.width} visualW=$visualW hitPad=$hitPad screen=${screenW}x${screenH}",
        )
    }

    /**
     * On any orientation/size change: discard stale coordinates and re-snap to preferred edge.
     * Never leave the bubble mid-screen or outside bounds.
     */
    private fun relayoutForConfiguration(newConfig: Configuration) {
        val lp = layoutParams ?: return
        val view = container ?: return
        if (view.parent == null) return
        val (screenW, screenH) = screenSizePx()
        dockLeft = preferredDockLeft
        // Seed toward preferred edge; snapToEdge applies visual + hit padding window size.
        val seedW = dp(TAB_WIDTH_DP) + dp(HIT_PADDING_DP)
        lp.width = seedW
        lp.x = if (preferredDockLeft) 0 else (screenW - seedW).coerceAtLeast(0)
        lp.y = lp.y.coerceIn(dp(48), (screenH - lp.height - dp(48)).coerceAtLeast(dp(48)))
        val half = lastState == BubbleUiState.EdgeIdle
        snapToEdge(lp, halfRetract = half)
        applyShape(dockLeft)
        try { windowManager.updateViewLayout(view, lp) } catch (_: Throwable) {}
        Log.i(
            TAG,
            "CONFIG orient=${newConfig.orientation} dockLeft=$dockLeft x=${lp.x} y=${lp.y} " +
                "screen=${screenW}x${screenH}",
        )
    }

    private fun logStateChange(newState: BubbleUiState) {
        val old = lastState
        if (old == newState) return
        Log.i(TAG, "STATE_CHANGE ${old ?: "null"}->$newState")
        lastState = newState
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), appContext.resources.displayMetrics,
        ).toInt()

    companion object {
        private const val TAG = "SeeLessSidebar"
        /**
         * Dev visual A/B rotation period (milk/pearl/blue).
         * Not the 7-day user-facing trial and not user auto-color interval.
         * Architecture retained; runtime gated by [DEV_VISUAL_TRIAL_ENABLED].
         */
        private const val TRIAL_STYLE_PERIOD_MS = 2L * 60L * 1000L
        /** When true, DEV trial color cycle overrides user appearance presets. Currently OFF. */
        private const val DEV_VISUAL_TRIAL_ENABLED = false
        /** Delay before the expand menu closes after a mode-toggle tap. */
        private const val MODE_TOGGLE_DISMISS_DELAY_MS = 2000L
        /** No-touch idle time before the sidebar tucks to a half-peek. */
        private const val AUTO_TUCK_DELAY_MS = 4000L
        private const val TAB_WIDTH_DP = 36
        /**
         * Invisible inner touch padding when edge-docked.
         * Visual tab stays [TAB_WIDTH_DP]/ effective hit target is wider so docked
         * state remains as easy to tap as floating. Never equate visual width with hit area.
         */
        private const val HIT_PADDING_DP = 28
        private const val TAB_HEIGHT_DP = 120
        private const val TAB_HEIGHT_ACTIVE_DP = 136
        /**
         * Feature flag for incomplete expand-menu slots (Translate / Summarize).
         * Architecture slots remain locked; set false to hide until backend is ready.
         * Do not delete the menu architecture entries.
         */
        private const val SHOW_INCOMPLETE_AI_MENU = true
    }
}

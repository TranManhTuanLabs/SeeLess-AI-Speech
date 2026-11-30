package com.seeless.ai.speech.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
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
 * Smart Sidebar only — HyperOS Quick Ball–like edge tab.
 * NEVER a centered circular chat-head.
 *
 * Geometry: narrow vertical rectangle, flush to left/right edge.
 * EdgeIdle: half-retracted off-screen.
 * Active: fully visible on edge.
 */
class BubbleOverlayManager(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit = {},
    private val onDismissRequest: () -> Unit = {},
) : BubbleOverlayHost {

    private val appContext = context.applicationContext
    private val windowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var container: FrameLayout? = null
    private var label: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var menuPopup: PopupWindow? = null
    private var dockLeft = false
    private var lastLoggedState: BubbleUiState? = null

    private var downX = 0f
    private var downY = 0f
    private var paramX = 0
    private var paramY = 0
    private var moved = false
    private var longPressFired = false

    private val gestureDetector = GestureDetector(
        appContext,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (!moved && !longPressFired) onTap()
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                if (moved) return
                longPressFired = true
                mainHandler.post {
                    showExpandedMenu()
                    onLongPress()
                }
            }
        },
    )

    init {
        Log.i(TAG, "created class=${javaClass.name}")
        Log.i("SeeLessOverlay", "class=${javaClass.name}")
        Log.i("SeeLessSidebar", "created")
    }

    override fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(appContext)
        } else {
            true
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun show(uiState: BubbleUiState, affordance: BubbleAffordance) {
        if (!canDrawOverlays()) {
            Log.w(TAG, "show skipped: no overlay permission")
            return
        }
        if (uiState == BubbleUiState.Hidden) {
            hide()
            logState(BubbleUiState.Hidden)
            return
        }
        ensureView()
        val view = container ?: return
        val lp = layoutParams ?: return

        // Hard geometry: vertical strip, never square
        val width = dp(SIDEBAR_WIDTH_DP)
        val height = dp(SIDEBAR_HEIGHT_DP)
        lp.width = width
        lp.height = height

        label?.text = when (affordance) {
            BubbleAffordance.Playing -> "❚❚"
            BubbleAffordance.Paused -> "▶"
            BubbleAffordance.ReadySpeak -> "▶"
            BubbleAffordance.None -> ""
        }
        label?.textSize = 10f

        val half = uiState == BubbleUiState.EdgeIdle
        snapToEdge(lp, halfRetract = half)
        applySidebarShape(dockLeft)

        try {
            if (view.parent == null) {
                windowManager.addView(view, lp)
                Log.i(
                    TAG,
                    "addView w=${lp.width} h=${lp.height} x=${lp.x} y=${lp.y} half=$half",
                )
            } else {
                windowManager.updateViewLayout(view, lp)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "addView/update failed: ${t.message}")
        }
        logState(uiState)
    }

    override fun hide() {
        dismissMenu()
        val view = container ?: return
        try {
            if (view.parent != null) windowManager.removeView(view)
        } catch (_: Throwable) {
        }
        logState(BubbleUiState.Hidden)
    }

    fun showExpandedMenu() {
        val anchor = container ?: return
        dismissMenu()
        logState(BubbleUiState.Expanded)
        val panel = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xEE222222.toInt())
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        fun addItem(title: String, action: () -> Unit) {
            val tv = TextView(appContext).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 15f
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setOnClickListener {
                    dismissMenu()
                    action()
                }
            }
            panel.addView(tv)
        }
        addItem("Speak / Replay") { onTap() }
        addItem("Hide") { onDismissRequest(); hide() }
        addItem("Features…") { onLongPress() }

        val popup = PopupWindow(
            panel,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            true,
        ).apply {
            elevation = 8f
            isOutsideTouchable = true
        }
        menuPopup = popup
        try {
            popup.showAsDropDown(anchor, if (dockLeft) dp(4) else -dp(140), 0)
        } catch (_: Throwable) {
            onLongPress()
        }
    }

    private fun dismissMenu() {
        try {
            menuPopup?.dismiss()
        } catch (_: Throwable) {
        }
        menuPopup = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureView() {
        if (container != null) return
        val tv = TextView(appContext).apply {
            setTextColor(Color.WHITE)
            textSize = 10f
            gravity = Gravity.CENTER
            text = "▶"
        }
        label = tv
        // Vertical bar background — NOT oval. Inner corners only.
        val frame = FrameLayout(appContext).apply {
            background = sidebarDrawable(left = false)
            addView(
                tv,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
            setOnTouchListener { _, event -> handleTouch(event) }
        }
        container = frame
        val metrics = appContext.resources.displayMetrics
        layoutParams = WindowManager.LayoutParams(
            dp(SIDEBAR_WIDTH_DP),
            dp(SIDEBAR_HEIGHT_DP),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - dp(SIDEBAR_WIDTH_DP)
            y = metrics.heightPixels / 3
        }
        dockLeft = false
        Log.i(
            "SeeLessSidebar",
            "ensureView w=${dp(SIDEBAR_WIDTH_DP)} h=${dp(SIDEBAR_HEIGHT_DP)} " +
                "class=${javaClass.name}",
        )
    }

    private fun sidebarDrawable(left: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(0xE01A73E8.toInt())
            // Only inner edge rounded — outer edge flush. Never full oval.
            val r = dp(INNER_CORNER_DP).toFloat()
            cornerRadii = if (left) {
                floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
            } else {
                floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
            }
        }
    }

    private fun applySidebarShape(left: Boolean) {
        container?.background = sidebarDrawable(left)
    }

    private fun handleTouch(event: MotionEvent): Boolean {
        val lp = layoutParams ?: return false
        val view = container ?: return false
        gestureDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                paramX = lp.x
                paramY = lp.y
                moved = false
                longPressFired = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - downX).toInt()
                val dy = (event.rawY - downY).toInt()
                if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                if (moved) {
                    lp.x = paramX + dx
                    lp.y = paramY + dy
                    try {
                        windowManager.updateViewLayout(view, lp)
                    } catch (_: Throwable) {
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (moved) {
                    snapToEdge(lp, halfRetract = false)
                    applySidebarShape(dockLeft)
                    try {
                        windowManager.updateViewLayout(view, lp)
                    } catch (_: Throwable) {
                    }
                }
                return true
            }
        }
        return false
    }

    private fun snapToEdge(lp: WindowManager.LayoutParams, halfRetract: Boolean) {
        val metrics = appContext.resources.displayMetrics
        val mid = metrics.widthPixels / 2
        dockLeft = lp.x + (lp.width / 2) < mid
        val fullX = if (dockLeft) 0 else (metrics.widthPixels - lp.width).coerceAtLeast(0)
        // EdgeIdle: half the width off-screen
        val retract = if (halfRetract) lp.width / 2 else 0
        lp.x = if (dockLeft) fullX - retract else fullX + retract
        if (lp.y < dp(48)) lp.y = dp(48)
        val maxY = metrics.heightPixels - lp.height - dp(48)
        if (lp.y > maxY) lp.y = maxY.coerceAtLeast(dp(48))
    }

    private fun logState(state: BubbleUiState) {
        if (state == lastLoggedState) return
        lastLoggedState = state
        Log.i("SeeLessSidebar", "state=$state")
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            appContext.resources.displayMetrics,
        ).toInt()

    companion object {
        private const val TAG = "SeeLessSidebar"
        /** Narrow vertical tab — width must stay << height (never square/circle). */
        private const val SIDEBAR_WIDTH_DP = 20
        private const val SIDEBAR_HEIGHT_DP = 128
        private const val INNER_CORNER_DP = 8
    }
}

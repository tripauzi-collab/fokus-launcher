package com.fokus.launcher.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs

/**
 * Ultra-lightweight, zero-idle-CPU, crash-proof system-wide edge gesture controller
 * using proper Android 12-16 WindowContext + TYPE_ACCESSIBILITY_OVERLAY.
 *
 * - Left / Right edge inward swipe  -> Back (GLOBAL_ACTION_BACK)
 * - Bottom center swipe up          -> Home (GLOBAL_ACTION_HOME)
 * - Bottom center swipe up & hold   -> Recent Apps (GLOBAL_ACTION_RECENTS)
 */
class EdgeGestureOverlayManager(
    private val serviceContext: Context,
    private val onBack: () -> Unit,
    private val onHome: () -> Unit,
    private val onRecents: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private var overlayContext: Context? = null
    private var windowManager: WindowManager? = null
    private var leftStrip: EdgeTouchStripView? = null
    private var rightStrip: EdgeTouchStripView? = null
    private var bottomStrip: BottomTouchStripView? = null
    private var feedbackView: EdgeFeedbackOverlayView? = null
    private var feedbackParams: WindowManager.LayoutParams? = null
    private var isFeedbackWindowAdded = false

    private var isAttached = false
    private var isScreenInteractive = true
    private var currentEdgeWidthDp = 20f
    private var suppressLeftEdge = false
    private var suppressRightEdge = false
    private var suppressBottomEdge = false

    private fun resolveOverlayContextAndWm(): Pair<Context, WindowManager>? {
        return runCatching {
            val existingCtx = overlayContext
            val existingWm = windowManager
            if (existingCtx != null && existingWm != null) {
                return@runCatching existingCtx to existingWm
            }

            val ctx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dm = serviceContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
                val defaultDisplay = dm.getDisplay(Display.DEFAULT_DISPLAY)
                if (defaultDisplay != null) {
                    serviceContext
                        .createDisplayContext(defaultDisplay)
                        .createWindowContext(
                            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                            null
                        )
                } else {
                    serviceContext
                }
            } else {
                serviceContext
            }

            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            overlayContext = ctx
            windowManager = wm
            ctx to wm
        }.getOrNull()
    }

    fun attach(edgeWidthDp: Float) {
        runCatching {
            currentEdgeWidthDp = edgeWidthDp.coerceIn(14f, 32f)
            if (isAttached) {
                updateEdgeWidth(currentEdgeWidthDp)
                applyEdgeVisibility()
                return
            }

            val (ctx, wm) = resolveOverlayContextAndWm() ?: return

            val dm = ctx.resources.displayMetrics
            val sideHeightPx = (dm.heightPixels * 0.50f).toInt().coerceAtLeast(dp(ctx, 220f))
            val sideBottomOffsetPx = dp(ctx, 48f)
            val sideWidthPx = dp(ctx, currentEdgeWidthDp)
            val bottomWidthPx = (dm.widthPixels * 0.44f).toInt().coerceAtLeast(dp(ctx, 140f))
            val bottomHeightPx = dp(ctx, 18f)

            // Lazy full-screen feedback view: NEVER held in SurfaceFlinger while idle (0 GPU composition cost!)
            val fbView = EdgeFeedbackOverlayView(
                context = ctx,
                onRequestAttach = { ensureFeedbackWindowAttached() },
                onRequestDetach = { detachFeedbackWindow() }
            )
            val fbParams = baseOverlayParams(
                width = WindowManager.LayoutParams.MATCH_PARENT,
                height = WindowManager.LayoutParams.MATCH_PARENT,
                gravity = Gravity.TOP or Gravity.START,
                touchable = false
            )

            val lStrip = EdgeTouchStripView(
                context = ctx,
                isLeftEdge = true,
                feedbackView = fbView,
                onTriggerBack = onBack
            )
            val lParams = baseOverlayParams(
                width = sideWidthPx,
                height = sideHeightPx,
                gravity = Gravity.START or Gravity.BOTTOM,
                touchable = true
            ).apply {
                y = sideBottomOffsetPx
            }

            val rStrip = EdgeTouchStripView(
                context = ctx,
                isLeftEdge = false,
                feedbackView = fbView,
                onTriggerBack = onBack
            )
            val rParams = baseOverlayParams(
                width = sideWidthPx,
                height = sideHeightPx,
                gravity = Gravity.END or Gravity.BOTTOM,
                touchable = true
            ).apply {
                y = sideBottomOffsetPx
            }

            val bStrip = BottomTouchStripView(
                context = ctx,
                mainHandler = mainHandler,
                feedbackView = fbView,
                onTriggerHome = onHome,
                onTriggerRecents = onRecents
            )
            val bParams = baseOverlayParams(
                width = bottomWidthPx,
                height = bottomHeightPx,
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
                touchable = true
            )

            wm.addView(lStrip, lParams)
            wm.addView(rStrip, rParams)
            wm.addView(bStrip, bParams)

            feedbackView = fbView
            feedbackParams = fbParams
            isFeedbackWindowAdded = false
            leftStrip = lStrip
            rightStrip = rStrip
            bottomStrip = bStrip
            isAttached = true
            applyEdgeVisibility()
        }.onFailure {
            detach()
        }
    }

    fun detach() {
        runCatching {
            mainHandler.removeCallbacksAndMessages(null)
            detachFeedbackWindow()
            safeRemove(leftStrip)
            safeRemove(rightStrip)
            safeRemove(bottomStrip)
        }
        leftStrip = null
        rightStrip = null
        bottomStrip = null
        feedbackView = null
        feedbackParams = null
        isFeedbackWindowAdded = false
        isAttached = false
    }

    fun setScreenInteractive(interactive: Boolean) {
        if (isScreenInteractive == interactive) return
        isScreenInteractive = interactive
        if (!interactive) {
            mainHandler.removeCallbacksAndMessages(null)
            feedbackView?.clear()
            detachFeedbackWindow()
        }
        applyEdgeVisibility()
    }

    private fun ensureFeedbackWindowAttached() {
        if (isFeedbackWindowAdded || !isAttached || !isScreenInteractive) return
        val wm = windowManager ?: return
        val fb = feedbackView ?: return
        val lp = feedbackParams ?: return
        runCatching {
            wm.addView(fb, lp)
            isFeedbackWindowAdded = true
        }
    }

    private fun detachFeedbackWindow() {
        if (!isFeedbackWindowAdded) return
        val wm = windowManager
        val fb = feedbackView
        isFeedbackWindowAdded = false
        if (wm != null && fb != null) {
            runCatching { wm.removeViewImmediate(fb) }
        }
    }

    fun updateEdgeWidth(edgeWidthDp: Float) {
        runCatching {
            val clamped = edgeWidthDp.coerceIn(14f, 32f)
            if (clamped == currentEdgeWidthDp && !isAttached) return
            currentEdgeWidthDp = clamped
            if (!isAttached) return
            val ctx = overlayContext ?: return
            val widthPx = dp(ctx, clamped)
            updateStripWidth(leftStrip, widthPx)
            updateStripWidth(rightStrip, widthPx)
        }
    }

    fun refreshLayoutForConfiguration() {
        runCatching {
            if (!isAttached) return
            val ctx = overlayContext ?: return
            val wm = windowManager ?: return
            val dm = ctx.resources.displayMetrics
            val sideHeightPx = (dm.heightPixels * 0.50f).toInt().coerceAtLeast(dp(ctx, 200f))
            val sideBottomOffsetPx = dp(ctx, 48f)
            val sideWidthPx = dp(ctx, currentEdgeWidthDp)
            val bottomWidthPx = (dm.widthPixels * 0.44f).toInt().coerceAtLeast(dp(ctx, 140f))
            val bottomHeightPx = dp(ctx, 18f)

            listOf(leftStrip, rightStrip).forEach { strip ->
                val lp = strip?.layoutParams as? WindowManager.LayoutParams ?: return@forEach
                if (lp.width != sideWidthPx || lp.height != sideHeightPx || lp.y != sideBottomOffsetPx) {
                    lp.width = sideWidthPx
                    lp.height = sideHeightPx
                    lp.y = sideBottomOffsetPx
                    runCatching { wm.updateViewLayout(strip, lp) }
                }
            }
            bottomStrip?.let { strip ->
                val lp = strip.layoutParams as? WindowManager.LayoutParams ?: return@let
                if (lp.width != bottomWidthPx || lp.height != bottomHeightPx) {
                    lp.width = bottomWidthPx
                    lp.height = bottomHeightPx
                    runCatching { wm.updateViewLayout(strip, lp) }
                }
            }
        }
    }

    fun setLauncherEdgeSuppression(
        suppressLeft: Boolean,
        suppressRight: Boolean,
        suppressBottom: Boolean
    ) {
        if (suppressLeftEdge == suppressLeft &&
            suppressRightEdge == suppressRight &&
            suppressBottomEdge == suppressBottom
        ) return
        suppressLeftEdge = suppressLeft
        suppressRightEdge = suppressRight
        suppressBottomEdge = suppressBottom
        applyEdgeVisibility()
    }

    private fun applyEdgeVisibility() {
        if (!isAttached) return
        runCatching {
            val showLeft = isScreenInteractive && !suppressLeftEdge
            val showRight = isScreenInteractive && !suppressRightEdge
            val showBottom = isScreenInteractive && !suppressBottomEdge
            leftStrip?.visibility = if (showLeft) View.VISIBLE else View.GONE
            rightStrip?.visibility = if (showRight) View.VISIBLE else View.GONE
            bottomStrip?.visibility = if (showBottom) View.VISIBLE else View.GONE
        }
    }

    private fun updateStripWidth(view: View?, widthPx: Int) {
        val wm = windowManager ?: return
        if (view == null) return
        val lp = view.layoutParams as? WindowManager.LayoutParams ?: return
        if (lp.width != widthPx) {
            lp.width = widthPx
            runCatching { wm.updateViewLayout(view, lp) }
        }
    }

    private fun safeRemove(view: View?) {
        val wm = windowManager ?: return
        if (view != null) {
            runCatching { wm.removeViewImmediate(view) }
        }
    }

    private fun baseOverlayParams(
        width: Int,
        height: Int,
        gravity: Int,
        touchable: Boolean
    ): WindowManager.LayoutParams {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (!touchable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun dp(ctx: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            ctx.resources.displayMetrics
        ).toInt().coerceAtLeast(1)
    }

    @SuppressLint("ViewConstructor")
    private class EdgeTouchStripView(
        context: Context,
        private val isLeftEdge: Boolean,
        private val feedbackView: EdgeFeedbackOverlayView,
        private val onTriggerBack: () -> Unit
    ) : View(context) {

        init {
            setWillNotDraw(true)
        }

        private val triggerDistPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 44f, resources.displayMetrics
        )
        private val maxDragPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 92f, resources.displayMetrics
        )

        private var downRawX = 0f
        private var downRawY = 0f
        private var tracking = false
        private var armed = false

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            return runCatching {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        tracking = true
                        armed = false
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        if (!tracking) return@runCatching false
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        val inward = if (isLeftEdge) dx else -dx

                        if (!armed && abs(dy) > abs(inward) * 1.45f && abs(dy) > triggerDistPx * 0.45f) {
                            tracking = false
                            feedbackView.clear()
                            return@runCatching false
                        }

                        if (inward > 6f) {
                            val progress = (inward / maxDragPx).coerceIn(0f, 1f)
                            val nowArmed = inward >= triggerDistPx
                            if (nowArmed && !armed) {
                                armed = true
                                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            } else if (!nowArmed && armed) {
                                armed = false
                            }
                            feedbackView.showSideIndicator(
                                isLeft = isLeftEdge,
                                rawY = event.rawY,
                                progress = progress,
                                armed = armed
                            )
                        } else {
                            feedbackView.clear()
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (tracking && armed) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onTriggerBack()
                        }
                        tracking = false
                        armed = false
                        feedbackView.clear()
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        tracking = false
                        armed = false
                        feedbackView.clear()
                        true
                    }

                    else -> false
                }
            }.getOrDefault(false)
        }
    }

    @SuppressLint("ViewConstructor")
    private class BottomTouchStripView(
        context: Context,
        private val mainHandler: Handler,
        private val feedbackView: EdgeFeedbackOverlayView,
        private val onTriggerHome: () -> Unit,
        private val onTriggerRecents: () -> Unit
    ) : View(context) {

        init {
            setWillNotDraw(true)
        }

        private val triggerDistPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 38f, resources.displayMetrics
        )
        private val maxDragPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 96f, resources.displayMetrics
        )

        private var downRawX = 0f
        private var downRawY = 0f
        private var tracking = false
        private var homeArmed = false
        private var recentsFired = false
        private var holdScheduled = false

        private val recentsHoldRunnable = Runnable {
            runCatching {
                if (tracking && homeArmed && !recentsFired) {
                    recentsFired = true
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    feedbackView.showBottomIndicator(progress = 1f, isRecentsMode = true)
                    onTriggerRecents()
                }
            }
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            return runCatching {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        tracking = true
                        homeArmed = false
                        recentsFired = false
                        holdScheduled = false
                        mainHandler.removeCallbacks(recentsHoldRunnable)
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        if (!tracking) return@runCatching false
                        val dyUp = downRawY - event.rawY
                        val dx = abs(event.rawX - downRawX)

                        if (dyUp > 6f && dyUp >= dx * 0.7f) {
                            val progress = (dyUp / maxDragPx).coerceIn(0f, 1f)
                            val nowArmed = dyUp >= triggerDistPx
                            if (nowArmed && !homeArmed) {
                                homeArmed = true
                                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            } else if (!nowArmed && homeArmed) {
                                homeArmed = false
                                mainHandler.removeCallbacks(recentsHoldRunnable)
                                holdScheduled = false
                            }

                            if (homeArmed && !holdScheduled && !recentsFired) {
                                holdScheduled = true
                                mainHandler.postDelayed(recentsHoldRunnable, RECENTS_HOLD_DELAY_MS)
                            }

                            feedbackView.showBottomIndicator(
                                progress = progress,
                                isRecentsMode = recentsFired
                            )
                        } else if (!recentsFired) {
                            homeArmed = false
                            mainHandler.removeCallbacks(recentsHoldRunnable)
                            holdScheduled = false
                            feedbackView.clear()
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        mainHandler.removeCallbacks(recentsHoldRunnable)
                        if (tracking && homeArmed && !recentsFired) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onTriggerHome()
                        }
                        tracking = false
                        homeArmed = false
                        recentsFired = false
                        holdScheduled = false
                        feedbackView.clear()
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        mainHandler.removeCallbacks(recentsHoldRunnable)
                        tracking = false
                        homeArmed = false
                        recentsFired = false
                        holdScheduled = false
                        feedbackView.clear()
                        true
                    }

                    else -> false
                }
            }.getOrDefault(false)
        }

        companion object {
            private const val RECENTS_HOLD_DELAY_MS = 230L
        }
    }

    @SuppressLint("ViewConstructor")
    private class EdgeFeedbackOverlayView(
        context: Context,
        private val onRequestAttach: () -> Unit,
        private val onRequestDetach: () -> Unit
    ) : View(context) {

        private enum class Mode { NONE, LEFT, RIGHT, BOTTOM }

        private var mode = Mode.NONE
        private var touchY = 0f
        private var progress = 0f
        private var armed = false

        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 18, 20, 26)
            style = Paint.Style.FILL
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = dpF(1.1f)
        }
        private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(245, 246, 244, 240)
            style = Paint.Style.STROKE
            strokeWidth = dpF(2.2f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val bottomBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 246, 244, 240)
            style = Paint.Style.FILL
        }

        private val tabPath = Path()
        private val arrowPath = Path()
        private val rectF = RectF()

        fun showSideIndicator(isLeft: Boolean, rawY: Float, progress: Float, armed: Boolean) {
            mode = if (isLeft) Mode.LEFT else Mode.RIGHT
            touchY = rawY
            this.progress = progress
            this.armed = armed
            if (visibility != VISIBLE) visibility = VISIBLE
            onRequestAttach()
            invalidate()
        }

        fun showBottomIndicator(progress: Float, isRecentsMode: Boolean) {
            mode = Mode.BOTTOM
            this.progress = progress
            this.armed = isRecentsMode
            if (visibility != VISIBLE) visibility = VISIBLE
            onRequestAttach()
            invalidate()
        }

        fun clear() {
            val wasActive = mode != Mode.NONE || visibility != GONE
            mode = Mode.NONE
            progress = 0f
            armed = false
            if (visibility != GONE) visibility = GONE
            if (wasActive) onRequestDetach()
        }

        override fun onDraw(canvas: Canvas) {
            if (mode == Mode.NONE || progress <= 0.01f) return
            val w = width.toFloat()
            val h = height.toFloat()

            when (mode) {
                Mode.LEFT, Mode.RIGHT -> {
                    val isLeft = mode == Mode.LEFT
                    val halfSpan = dpF(48f)
                    val peakDepth = dpF(16f + 18f * progress)
                    val cy = touchY.coerceIn(halfSpan + dpF(24f), h - halfSpan - dpF(24f))

                    tabPath.reset()
                    if (isLeft) {
                        tabPath.moveTo(0f, cy - halfSpan)
                        tabPath.cubicTo(0f, cy - halfSpan * 0.45f, peakDepth, cy - halfSpan * 0.32f, peakDepth, cy)
                        tabPath.cubicTo(peakDepth, cy + halfSpan * 0.32f, 0f, cy + halfSpan * 0.45f, 0f, cy + halfSpan)
                        tabPath.close()
                    } else {
                        tabPath.moveTo(w, cy - halfSpan)
                        tabPath.cubicTo(w, cy - halfSpan * 0.45f, w - peakDepth, cy - halfSpan * 0.32f, w - peakDepth, cy)
                        tabPath.cubicTo(w - peakDepth, cy + halfSpan * 0.32f, w, cy + halfSpan * 0.45f, w, cy + halfSpan)
                        tabPath.close()
                    }

                    pillPaint.alpha = (165 + 65 * progress).toInt().coerceIn(0, 235)
                    canvas.drawPath(tabPath, pillPaint)
                    if (armed) {
                        canvas.drawPath(tabPath, borderPaint)
                    }

                    val arrowSize = dpF(5.5f)
                    val ax = if (isLeft) peakDepth * 0.48f else w - peakDepth * 0.48f
                    arrowPath.reset()
                    if (isLeft) {
                        arrowPath.moveTo(ax + arrowSize * 0.45f, cy - arrowSize)
                        arrowPath.lineTo(ax - arrowSize * 0.55f, cy)
                        arrowPath.lineTo(ax + arrowSize * 0.45f, cy + arrowSize)
                    } else {
                        arrowPath.moveTo(ax - arrowSize * 0.45f, cy - arrowSize)
                        arrowPath.lineTo(ax + arrowSize * 0.55f, cy)
                        arrowPath.lineTo(ax - arrowSize * 0.45f, cy + arrowSize)
                    }
                    arrowPaint.alpha = if (armed) 255 else (110 + 120 * progress).toInt().coerceIn(0, 255)
                    canvas.drawPath(arrowPath, arrowPaint)
                }

                Mode.BOTTOM -> {
                    val barW = dpF(if (armed) 84f else (44f + 26f * progress))
                    val barH = dpF(if (armed) 5.5f else 4.2f)
                    val rise = dpF(10f + 16f * progress)
                    val cx = w / 2f
                    val cy = h - rise
                    rectF.set(cx - barW / 2f, cy - barH / 2f, cx + barW / 2f, cy + barH / 2f)
                    bottomBarPaint.alpha = if (armed) 255 else (140 + 100 * progress).toInt().coerceIn(0, 255)
                    canvas.drawRoundRect(rectF, barH / 2f, barH / 2f, bottomBarPaint)
                }

                Mode.NONE -> Unit
            }
        }

        private fun dpF(value: Float): Float {
            return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                resources.displayMetrics
            )
        }
    }
}

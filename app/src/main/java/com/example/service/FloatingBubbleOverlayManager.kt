package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Lightweight, Pixel-inspired Floating Bubble overlay manager.
 *
 * Uses a single idle TYPE_APPLICATION_OVERLAY circular view snapped to the screen edge
 * (0% CPU/GPU when idle, zero foreground services, tiny memory footprint for 4GB/64GB phones).
 * The bottom "X" dismiss target is attached only while actively dragging.
 *
 * When launched, attempts standard Android freeform window flags if the device supports
 * freeform window management, and falls back cleanly to standard app launch.
 */
object FloatingBubbleOverlayManager {

    private val _activePackage = MutableStateFlow<String?>(null)
    val activePackage: StateFlow<String?> = _activePackage.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    private var attachedWm: WindowManager? = null
    private var bubbleView: FrameLayout? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var dismissTargetView: FrameLayout? = null
    private var dismissParams: WindowManager.LayoutParams? = null
    private var snapAnimator: ValueAnimator? = null

    private var currentLabel: String = ""
    private var currentAccentArgb: Int = Color.parseColor("#00E5FF")
    private var onBubbleTapLaunch: ((String) -> Unit)? = null

    private var lastEdgeRight: Boolean = true
    private var lastFractionY: Float = 0.28f

    /**
     * Checks whether this device reports support for resizable freeform windows.
     */
    fun isFreeformSupported(context: Context): Boolean {
        val pmSupported = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        }.getOrDefault(false)
        if (pmSupported) return true

        return runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
    }

    /**
     * Launches the target app using standard freeform multi-window flags when supported on the
     * device; otherwise launches cleanly with normal task flags.
     *
     * @return true if the app activity started successfully.
     */
    fun launchAppPreferFreeform(context: Context, packageName: String): Boolean {
        val appCtx = context.applicationContext
        val launchIntent = appCtx.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false

        val freeformEnabled = isFreeformSupported(appCtx)
        if (freeformEnabled) {
            val dm = appCtx.resources.displayMetrics
            val w = (dm.widthPixels * 0.80f).toInt().coerceAtLeast(360)
            val h = (dm.heightPixels * 0.62f).toInt().coerceAtLeast(480)
            val left = (dm.widthPixels - w) / 2
            val top = ((dm.heightPixels - h) * 0.42f).toInt().coerceAtLeast(72)
            val bounds = Rect(left, top, left + w, top + h)

            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK,
            )

            val options = ActivityOptions.makeBasic().apply {
                setLaunchBounds(bounds)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching {
                        val method = ActivityOptions::class.java.getMethod(
                            "setLaunchWindowingMode",
                            Int::class.javaPrimitiveType,
                        )
                        // WindowConfiguration.WINDOWING_MODE_FREEFORM == 5
                        method.invoke(this, 5)
                    }
                }
            }

            val launchedFreeform = runCatching {
                appCtx.startActivity(launchIntent, options.toBundle())
                true
            }.getOrDefault(false)
            if (launchedFreeform) return true
        }

        // Standard fallback launch
        return runCatching {
            val fallbackIntent = appCtx.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            fallbackIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
            )
            appCtx.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    /**
     * Attaches (or replaces) the single floating bubble shortcut on the screen edge.
     * Icon bitmap comes directly from IconCacheManager (never recycled here).
     */
    @SuppressLint("ClickableViewAccessibility")
    fun showBubble(
        context: Context,
        packageName: String,
        label: String,
        iconBitmap: Bitmap?,
        accentArgb: Int,
        onTapLaunch: (String) -> Unit,
    ): Boolean {
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx)) return false

        val result = if (Looper.myLooper() == Looper.getMainLooper()) {
            attachOnMain(appCtx, packageName, label, iconBitmap, accentArgb, onTapLaunch)
        } else {
            mainHandler.post {
                attachOnMain(appCtx, packageName, label, iconBitmap, accentArgb, onTapLaunch)
            }
            true
        }
        return result
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOnMain(
        appCtx: Context,
        packageName: String,
        label: String,
        iconBitmap: Bitmap?,
        accentArgb: Int,
        onTapLaunch: (String) -> Unit,
    ): Boolean {
        dismissInternal()

        val wm = appCtx.getSystemService(WindowManager::class.java) ?: return false
        val dm = appCtx.resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(1)
        val screenH = dm.heightPixels.coerceAtLeast(1)

        val bubblePx = dp(appCtx, 60)
        val edgeMargin = dp(appCtx, 10)
        val topSafe = dp(appCtx, 56)
        val bottomSafe = dp(appCtx, 88)
        val maxY = (screenH - bubblePx - bottomSafe).coerceAtLeast(topSafe)
        val touchSlop = ViewConfiguration.get(appCtx).scaledTouchSlop

        currentLabel = label
        currentAccentArgb = accentArgb
        onBubbleTapLaunch = onTapLaunch

        val r = Color.red(accentArgb)
        val g = Color.green(accentArgb)
        val b = Color.blue(accentArgb)

        val container = FrameLayout(appCtx).apply {
            contentDescription = "Floating bubble for $label. Tap to open, drag to X to close."
            isClickable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(238, 13, 17, 24))
                setStroke(dp(appCtx, 2), Color.argb(195, r, g, b))
            }
            elevation = dp(appCtx, 8).toFloat()
        }

        val innerSize = dp(appCtx, 48)
        if (iconBitmap != null && !iconBitmap.isRecycled) {
            val iconView = ImageView(appCtx).apply {
                setImageBitmap(iconBitmap)
                scaleType = ImageView.ScaleType.CENTER_CROP
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setOval(0, 0, view.width, view.height)
                    }
                }
                clipToOutline = true
            }
            container.addView(
                iconView,
                FrameLayout.LayoutParams(innerSize, innerSize, Gravity.CENTER),
            )
        } else {
            val fallbackInitial = TextView(appCtx).apply {
                text = label.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
                setTextColor(accentArgb)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                gravity = Gravity.CENTER
            }
            container.addView(
                fallbackInitial,
                FrameLayout.LayoutParams(innerSize, innerSize, Gravity.CENTER),
            )
        }

        val startX = if (lastEdgeRight) (screenW - bubblePx - edgeMargin) else edgeMargin
        val startY = (screenH * lastFractionY).toInt().coerceIn(topSafe, maxY)

        val params = WindowManager.LayoutParams(
            bubblePx,
            bubblePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }

        var downRawX = 0f
        var downRawY = 0f
        var initialX = startX
        var initialY = startY
        var isDragging = false
        var insideDismiss = false

        val dismissCenterX = screenW / 2f
        val dismissSizePx = dp(appCtx, 62)
        val dismissBottomMargin = dp(appCtx, 58)
        val dismissCenterY = screenH - dismissBottomMargin - dismissSizePx / 2f
        val dismissRadiusPx = dp(appCtx, 74).toFloat()

        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
                    downRawX = event.rawX
                    downRawY = event.rawY
                    initialX = params.x
                    initialY = params.y
                    isDragging = false
                    insideDismiss = false
                    view.scaleX = 0.93f
                    view.scaleY = 0.93f
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                        showDismissTarget(appCtx, wm, dismissSizePx, dismissBottomMargin)
                    }
                    if (isDragging) {
                        val nextX = (initialX + dx).toInt().coerceIn(0, (screenW - bubblePx).coerceAtLeast(0))
                        val nextY = (initialY + dy).toInt().coerceIn(topSafe, (screenH - bubblePx).coerceAtLeast(topSafe))
                        params.x = nextX
                        params.y = nextY
                        runCatching { wm.updateViewLayout(container, params) }

                        val bubbleCenterX = nextX + bubblePx / 2f
                        val bubbleCenterY = nextY + bubblePx / 2f
                        val hit = hypot(bubbleCenterX - dismissCenterX, bubbleCenterY - dismissCenterY) <= dismissRadiusPx
                        if (hit != insideDismiss) {
                            insideDismiss = hit
                            updateDismissTargetStyle(appCtx, hit)
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.scaleX = 1f
                    view.scaleY = 1f
                    if (!isDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onBubbleTapLaunch?.invoke(packageName)
                    } else if (isDragging) {
                        removeDismissTarget(wm)
                        if (insideDismiss && event.actionMasked == MotionEvent.ACTION_UP) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            dismissInternal()
                        } else {
                            val center = params.x + bubblePx / 2f
                            val snapRight = center >= screenW / 2f
                            lastEdgeRight = snapRight
                            val targetX = if (snapRight) (screenW - bubblePx - edgeMargin) else edgeMargin
                            val targetY = params.y.coerceIn(topSafe, maxY)
                            lastFractionY = (targetY.toFloat() / screenH.toFloat()).coerceIn(0.08f, 0.85f)
                            animateBubbleSnap(wm, container, params, targetX, targetY)
                        }
                    }
                    true
                }

                else -> true
            }
        }

        val added = runCatching {
            wm.addView(container, params)
            true
        }.getOrDefault(false)

        return if (added) {
            attachedWm = wm
            bubbleView = container
            bubbleParams = params
            _activePackage.value = packageName
            true
        } else {
            false
        }
    }

    private fun animateBubbleSnap(
        wm: WindowManager,
        view: View,
        params: WindowManager.LayoutParams,
        targetX: Int,
        targetY: Int,
    ) {
        snapAnimator?.cancel()
        val startX = params.x
        val startY = params.y
        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 160L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                params.x = (startX + (targetX - startX) * t).toInt()
                params.y = (startY + (targetY - startY) * t).toInt()
                runCatching { wm.updateViewLayout(view, params) }
            }
            start()
        }
    }

    private fun showDismissTarget(
        appCtx: Context,
        wm: WindowManager,
        sizePx: Int,
        bottomMarginPx: Int,
    ) {
        if (dismissTargetView != null) return

        val target = FrameLayout(appCtx).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(228, 22, 26, 36))
                setStroke(dp(appCtx, 2), Color.argb(180, 148, 163, 184))
            }
            alpha = 0f
            scaleX = 0.82f
            scaleY = 0.82f
        }

        val icon = TextView(appCtx).apply {
            text = "✕"
            setTextColor(Color.parseColor("#F1F5F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        target.addView(
            icon,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val dParams = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = bottomMarginPx
        }

        val added = runCatching {
            wm.addView(target, dParams)
            true
        }.getOrDefault(false)

        if (added) {
            dismissTargetView = target
            dismissParams = dParams
            target.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(120L).start()
        }
    }

    private fun updateDismissTargetStyle(appCtx: Context, highlighted: Boolean) {
        val target = dismissTargetView ?: return
        val icon = target.getChildAt(0) as? TextView
        target.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (highlighted) {
                setColor(Color.argb(242, 185, 28, 28))
                setStroke(dp(appCtx, 2), Color.parseColor("#FCA5A5"))
            } else {
                setColor(Color.argb(228, 22, 26, 36))
                setStroke(dp(appCtx, 2), Color.argb(180, 148, 163, 184))
            }
        }
        icon?.setTextColor(if (highlighted) Color.WHITE else Color.parseColor("#F1F5F9"))
        target.animate()
            .scaleX(if (highlighted) 1.18f else 1f)
            .scaleY(if (highlighted) 1.18f else 1f)
            .setDuration(110L)
            .start()
    }

    private fun removeDismissTarget(wm: WindowManager) {
        dismissTargetView?.let { v ->
            v.animate().cancel()
            runCatching { wm.removeView(v) }
        }
        dismissTargetView = null
        dismissParams = null
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dismissInternal()
        } else {
            mainHandler.post { dismissInternal() }
        }
    }

    private fun dismissInternal() {
        snapAnimator?.cancel()
        snapAnimator = null
        val wm = attachedWm
        if (wm != null) {
            removeDismissTarget(wm)
            bubbleView?.let { v ->
                // Clear image ref without recycling cached IconCacheManager bitmap
                val child = v.getChildAt(0)
                if (child is ImageView) child.setImageDrawable(null)
                runCatching { wm.removeView(v) }
            }
        }
        attachedWm = null
        bubbleView = null
        bubbleParams = null
        onBubbleTapLaunch = null
        _activePackage.value = null
    }

    private fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}

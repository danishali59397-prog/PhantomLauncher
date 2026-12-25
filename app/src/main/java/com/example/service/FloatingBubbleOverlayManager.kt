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
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Pixel-style grouped Floating Bubble manager (max 5 apps).
 *
 * - Attempts real Android Freeform popup window launch (WINDOWING_MODE_FREEFORM + setLaunchBounds)
 *   unconditionally on every bubble tap / "Open as Bubble" action, falling back cleanly only if
 *   the OS rejects or throws on freeform ActivityOptions.
 * - Renders either a compact collapsible horizontal Top-Bubble Bar (up to 5 apps + "+" add button)
 *   or a single edge-snapped collapsed bubble stack with count badge.
 * - Dragging down reveals a bottom "X" dismiss target to close all bubbles; long-pressing a bubble
 *   inside the expanded bar removes just that one app.
 * - Zero foreground service, zero polling, zero idle animations (4GB/64GB friendly).
 */
object FloatingBubbleOverlayManager {

    const val MAX_BUBBLES = 5
    const val EXTRA_OPEN_DRAWER = "extra_open_drawer"
    private const val WINDOWING_MODE_FREEFORM = 5

    data class BubbleItem(
        val packageName: String,
        val label: String,
        val iconBitmap: Bitmap?,
    )

    sealed class FreeformLaunchResult {
        data object FreeformAttempted : FreeformLaunchResult()
        data object StandardFallback : FreeformLaunchResult()
        data object Failed : FreeformLaunchResult()
    }

    private val _bubbleCount = MutableStateFlow(0)
    val bubbleCount: StateFlow<Int> = _bubbleCount.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    private var attachedWm: WindowManager? = null
    private var rootView: FrameLayout? = null
    private var rootParams: WindowManager.LayoutParams? = null
    private var dismissTargetView: FrameLayout? = null
    private var snapAnimator: ValueAnimator? = null

    private val bubbles = mutableListOf<BubbleItem>()
    private var activePackage: String? = null
    private var isExpanded: Boolean = true
    private var currentAccentArgb: Int = Color.parseColor("#00E5FF")
    private var onBubbleTapLaunch: ((String) -> Unit)? = null
    private var onAddBubbleRequested: (() -> Unit)? = null
    private var onStatusMessage: ((String) -> Unit)? = null

    private var collapsedEdgeRight: Boolean = true
    private var collapsedFractionY: Float = 0.24f

    /**
     * Checks whether the device explicitly advertises freeform window support.
     * Note: we still attempt WINDOWING_MODE_FREEFORM launch even when this returns false,
     * because several Android builds allow freeform options without advertising the feature flag.
     */
    fun isFreeformAdvertised(context: Context): Boolean {
        val pmSupported = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        }.getOrDefault(false)
        if (pmSupported) return true

        return runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
    }

    /**
     * Launches the target app in a centered floating Freeform popup window using
     * ActivityOptions.setLaunchWindowingMode(WINDOWING_MODE_FREEFORM) + setLaunchBounds(Rect).
     * Falls back cleanly to a standard launch only if the OS rejects freeform options.
     */
    fun launchInFreeformWindow(context: Context, packageName: String): FreeformLaunchResult {
        val appCtx = context.applicationContext
        val pm = appCtx.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
            ?: return FreeformLaunchResult.Failed

        val dm = appCtx.resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(1)
        val screenH = dm.heightPixels.coerceAtLeast(1)

        // Neat floating popup rectangle positioned cleanly below the top bubble bar
        val popupW = (screenW * 0.84f).toInt().coerceAtLeast(360)
        val popupH = (screenH * 0.64f).toInt().coerceAtLeast(480)
        val left = (screenW - popupW) / 2
        val minTop = dp(appCtx, 118)
        val top = ((screenH - popupH) * 0.52f).toInt()
            .coerceIn(minTop, (screenH - popupH - dp(appCtx, 40)).coerceAtLeast(minTop))
        val bounds = Rect(left, top, left + popupW, top + popupH)

        // Attempt 1: explicit freeform windowing mode + popup bounds (without LAUNCH_ADJACENT
        // so Android doesn't accidentally throw the app into split-screen instead of freeform).
        val freeformIntent = Intent(launchIntent).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        val options = ActivityOptions.makeBasic().apply {
            runCatching { setLaunchBounds(bounds) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching {
                    val method = ActivityOptions::class.java.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType,
                    )
                    method.invoke(this, WINDOWING_MODE_FREEFORM)
                }
            }
        }

        val freeformOk = runCatching {
            appCtx.startActivity(freeformIntent, options.toBundle())
            true
        }.getOrDefault(false)

        if (freeformOk) {
            return FreeformLaunchResult.FreeformAttempted
        }

        // Attempt 2: clean standard launch fallback if OS threw on freeform ActivityOptions
        val fallbackOk = runCatching {
            val fallbackIntent = pm.getLaunchIntentForPackage(packageName) ?: return FreeformLaunchResult.Failed
            fallbackIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
            )
            appCtx.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)

        return if (fallbackOk) FreeformLaunchResult.StandardFallback else FreeformLaunchResult.Failed
    }

    /**
     * Adds (or promotes to active) an app in the grouped top-bubble bar (max 5 apps),
     * expands the bar so the user sees the Pixel-style grouped row immediately, and renders it.
     */
    fun addOrFocusBubble(
        context: Context,
        packageName: String,
        label: String,
        iconBitmap: Bitmap?,
        accentArgb: Int,
        onTapLaunch: (String) -> Unit,
        onAddRequested: () -> Unit,
        onStatus: (String) -> Unit,
    ): Boolean {
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx)) return false

        currentAccentArgb = accentArgb
        onBubbleTapLaunch = onTapLaunch
        onAddBubbleRequested = onAddRequested
        onStatusMessage = onStatus

        val existingIdx = bubbles.indexOfFirst { it.packageName == packageName }
        val updatedItem = BubbleItem(packageName = packageName, label = label, iconBitmap = iconBitmap)
        if (existingIdx >= 0) {
            bubbles.removeAt(existingIdx)
        }
        bubbles.add(0, updatedItem)
        while (bubbles.size > MAX_BUBBLES) {
            bubbles.removeAt(bubbles.lastIndex)
        }
        activePackage = packageName
        isExpanded = true
        _bubbleCount.value = bubbles.size

        return if (Looper.myLooper() == Looper.getMainLooper()) {
            renderOnMain(appCtx)
        } else {
            mainHandler.post { renderOnMain(appCtx) }
            true
        }
    }

    fun removeSingleBubble(context: Context, packageName: String) {
        val appCtx = context.applicationContext
        bubbles.removeAll { it.packageName == packageName }
        _bubbleCount.value = bubbles.size
        if (bubbles.isEmpty()) {
            dismiss()
            return
        }
        if (activePackage == packageName) {
            activePackage = bubbles.first().packageName
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            renderOnMain(appCtx)
        } else {
            mainHandler.post { renderOnMain(appCtx) }
        }
    }

    private fun renderOnMain(appCtx: Context): Boolean {
        detachRootOnly()
        if (bubbles.isEmpty()) return false

        val wm = appCtx.getSystemService(WindowManager::class.java) ?: return false
        return if (isExpanded) {
            attachExpandedBar(appCtx, wm)
        } else {
            attachCollapsedStack(appCtx, wm)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachExpandedBar(appCtx: Context, wm: WindowManager): Boolean {
        val dm = appCtx.resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(1)
        val screenH = dm.heightPixels.coerceAtLeast(1)
        val touchSlop = ViewConfiguration.get(appCtx).scaledTouchSlop

        val r = Color.red(currentAccentArgb)
        val g = Color.green(currentAccentArgb)
        val b = Color.blue(currentAccentArgb)

        val root = FrameLayout(appCtx).apply {
            clipChildren = false
            clipToPadding = false
        }

        val defaultTopY = dp(appCtx, 46)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = defaultTopY
        }

        // Dragging the bar downward (even starting on a bubble icon) reveals the bottom "X" dismiss target
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = defaultTopY
        var isDragging = false
        var insideDismiss = false

        val dismissSizePx = dp(appCtx, 62)
        val dismissBottomMargin = dp(appCtx, 58)
        val dismissCenterX = screenW / 2f
        val dismissCenterY = screenH - dismissBottomMargin - dismissSizePx / 2f
        val dismissRadiusPx = dp(appCtx, 86).toFloat()

        val bar = object : LinearLayout(appCtx) {
            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        snapAnimator?.cancel()
                        downRawX = ev.rawX
                        downRawY = ev.rawY
                        startX = params.x
                        startY = params.y
                        isDragging = false
                        insideDismiss = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.rawX - downRawX
                        val dy = ev.rawY - downRawY
                        if (abs(dy) > touchSlop || abs(dx) > touchSlop * 2) {
                            isDragging = true
                            showDismissTarget(appCtx, wm, dismissSizePx, dismissBottomMargin)
                            return true
                        }
                    }
                }
                return false
            }
        }.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(appCtx, 8), dp(appCtx, 6), dp(appCtx, 8), dp(appCtx, 6))
            background = GradientDrawable().apply {
                setColor(Color.argb(238, 12, 16, 24))
                cornerRadius = dp(appCtx, 999).toFloat()
                setStroke(dp(appCtx, 1), Color.argb(135, r, g, b))
            }
            elevation = dp(appCtx, 10).toFloat()
        }

        // Up to 5 circular app bubbles
        bubbles.forEachIndexed { index, item ->
            val isActive = item.packageName == activePackage
            val bubbleChip = buildBubbleCircleView(
                appCtx = appCtx,
                item = item,
                isActive = isActive,
                sizeDp = 44,
                accentArgb = currentAccentArgb,
            )
            val lp = LinearLayout.LayoutParams(dp(appCtx, 44), dp(appCtx, 44)).apply {
                if (index > 0) marginStart = dp(appCtx, 6)
            }
            bubbleChip.setOnClickListener { v ->
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                activePackage = item.packageName
                onBubbleTapLaunch?.invoke(item.packageName)
                renderOnMain(appCtx)
            }
            bubbleChip.setOnLongClickListener { v ->
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onStatusMessage?.invoke("Removed ${item.label} from bubbles")
                removeSingleBubble(appCtx, item.packageName)
                true
            }
            bar.addView(bubbleChip, lp)
        }

        // Small "+" button to quickly add another app (up to 5)
        if (bubbles.size < MAX_BUBBLES) {
            val addBtn = buildActionPillButton(
                appCtx = appCtx,
                symbol = "+",
                contentDesc = "Add app to bubble bar",
                textColor = currentAccentArgb,
                sizeDp = 36,
            ) {
                isExpanded = false
                renderOnMain(appCtx)
                onAddBubbleRequested?.invoke()
            }
            bar.addView(
                addBtn,
                LinearLayout.LayoutParams(dp(appCtx, 36), dp(appCtx, 36)).apply {
                    marginStart = dp(appCtx, 7)
                },
            )
        }

        // Compact collapse button so users can tuck the row onto the screen edge anytime
        val collapseBtn = buildActionPillButton(
            appCtx = appCtx,
            symbol = "−",
            contentDesc = "Collapse bubble bar",
            textColor = Color.parseColor("#CBD5E1"),
            sizeDp = 34,
        ) {
            isExpanded = false
            renderOnMain(appCtx)
        }
        bar.addView(
            collapseBtn,
            LinearLayout.LayoutParams(dp(appCtx, 34), dp(appCtx, 34)).apply {
                marginStart = dp(appCtx, 5)
            },
        )

        root.addView(
            bar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        bar.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    isDragging = false
                    insideDismiss = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!isDragging && (abs(dy) > touchSlop || abs(dx) > touchSlop * 2)) {
                        isDragging = true
                        showDismissTarget(appCtx, wm, dismissSizePx, dismissBottomMargin)
                    }
                    if (isDragging) {
                        params.x = (startX + dx).toInt().coerceIn(-screenW / 3, screenW / 3)
                        params.y = (startY + dy).toInt().coerceIn(dp(appCtx, 28), (screenH - dp(appCtx, 96)).coerceAtLeast(dp(appCtx, 28)))
                        runCatching { wm.updateViewLayout(root, params) }

                        val barCenterX = screenW / 2f + params.x
                        val barCenterY = params.y + (root.height.takeIf { it > 0 } ?: dp(appCtx, 56)) / 2f
                        val hit = hypot(barCenterX - dismissCenterX, barCenterY - dismissCenterY) <= dismissRadiusPx
                        if (hit != insideDismiss) {
                            insideDismiss = hit
                            updateDismissTargetStyle(appCtx, hit)
                            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        removeDismissTarget(wm)
                        if (insideDismiss && event.actionMasked == MotionEvent.ACTION_UP) {
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onStatusMessage?.invoke("Bubbles closed")
                            dismissInternal()
                        } else {
                            // Snap neatly back to top-center
                            animateSnap(wm, root, params, targetX = 0, targetY = defaultTopY)
                        }
                    }
                    true
                }

                else -> true
            }
        }

        val added = runCatching {
            wm.addView(root, params)
            true
        }.getOrDefault(false)

        return if (added) {
            attachedWm = wm
            rootView = root
            rootParams = params
            true
        } else {
            false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachCollapsedStack(appCtx: Context, wm: WindowManager): Boolean {
        val dm = appCtx.resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(1)
        val screenH = dm.heightPixels.coerceAtLeast(1)
        val touchSlop = ViewConfiguration.get(appCtx).scaledTouchSlop

        val primary = bubbles.firstOrNull { it.packageName == activePackage } ?: bubbles.first()
        val bubblePx = dp(appCtx, 60)
        val edgeMargin = dp(appCtx, 10)
        val topSafe = dp(appCtx, 56)
        val bottomSafe = dp(appCtx, 88)
        val maxY = (screenH - bubblePx - bottomSafe).coerceAtLeast(topSafe)

        val root = FrameLayout(appCtx).apply {
            clipChildren = false
            clipToPadding = false
            contentDescription = "${bubbles.size} floating bubbles. Tap to expand, drag to X to close."
        }

        val circle = buildBubbleCircleView(
            appCtx = appCtx,
            item = primary,
            isActive = true,
            sizeDp = 56,
            accentArgb = currentAccentArgb,
        )
        root.addView(circle, FrameLayout.LayoutParams(dp(appCtx, 56), dp(appCtx, 56), Gravity.CENTER))

        // Tiny count badge when multiple bubbles are grouped (e.g. "2".."5")
        if (bubbles.size > 1) {
            val badge = TextView(appCtx).apply {
                text = bubbles.size.toString()
                setTextColor(Color.parseColor("#0B0D12"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(currentAccentArgb)
                    setStroke(dp(appCtx, 1), Color.parseColor("#0B0D12"))
                }
            }
            root.addView(
                badge,
                FrameLayout.LayoutParams(dp(appCtx, 20), dp(appCtx, 20), Gravity.TOP or Gravity.END),
            )
        }

        val startX = if (collapsedEdgeRight) (screenW - bubblePx - edgeMargin) else edgeMargin
        val startY = (screenH * collapsedFractionY).toInt().coerceIn(topSafe, maxY)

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
        val dismissRadiusPx = dp(appCtx, 76).toFloat()

        root.setOnTouchListener { view, event ->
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
                        runCatching { wm.updateViewLayout(root, params) }

                        val cx = nextX + bubblePx / 2f
                        val cy = nextY + bubblePx / 2f
                        val hit = hypot(cx - dismissCenterX, cy - dismissCenterY) <= dismissRadiusPx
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
                        isExpanded = true
                        renderOnMain(appCtx)
                        if (bubbles.size == 1) {
                            onBubbleTapLaunch?.invoke(primary.packageName)
                        }
                    } else if (isDragging) {
                        removeDismissTarget(wm)
                        if (insideDismiss && event.actionMasked == MotionEvent.ACTION_UP) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onStatusMessage?.invoke("Bubbles closed")
                            dismissInternal()
                        } else {
                            val snapRight = (params.x + bubblePx / 2f) >= screenW / 2f
                            collapsedEdgeRight = snapRight
                            val targetX = if (snapRight) (screenW - bubblePx - edgeMargin) else edgeMargin
                            val targetY = params.y.coerceIn(topSafe, maxY)
                            collapsedFractionY = (targetY.toFloat() / screenH.toFloat()).coerceIn(0.08f, 0.85f)
                            animateSnap(wm, root, params, targetX, targetY)
                        }
                    }
                    true
                }

                else -> true
            }
        }

        val added = runCatching {
            wm.addView(root, params)
            true
        }.getOrDefault(false)

        return if (added) {
            attachedWm = wm
            rootView = root
            rootParams = params
            true
        } else {
            false
        }
    }

    private fun buildBubbleCircleView(
        appCtx: Context,
        item: BubbleItem,
        isActive: Boolean,
        sizeDp: Int,
        accentArgb: Int,
    ): FrameLayout {
        val r = Color.red(accentArgb)
        val g = Color.green(accentArgb)
        val b = Color.blue(accentArgb)
        val outerPx = dp(appCtx, sizeDp)
        val innerPx = outerPx - dp(appCtx, 6)

        return FrameLayout(appCtx).apply {
            contentDescription = item.label
            isClickable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(242, 17, 22, 32))
                setStroke(
                    dp(appCtx, if (isActive) 2 else 1),
                    if (isActive) Color.argb(235, r, g, b) else Color.argb(110, 148, 163, 184),
                )
            }
            val bmp = item.iconBitmap
            if (bmp != null && !bmp.isRecycled) {
                val iconView = ImageView(appCtx).apply {
                    setImageBitmap(bmp)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            outline.setOval(0, 0, view.width, view.height)
                        }
                    }
                    clipToOutline = true
                }
                addView(iconView, FrameLayout.LayoutParams(innerPx, innerPx, Gravity.CENTER))
            } else {
                val initial = TextView(appCtx).apply {
                    text = item.label.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
                    setTextColor(accentArgb)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    gravity = Gravity.CENTER
                }
                addView(initial, FrameLayout.LayoutParams(innerPx, innerPx, Gravity.CENTER))
            }
        }
    }

    private fun buildActionPillButton(
        appCtx: Context,
        symbol: String,
        contentDesc: String,
        textColor: Int,
        sizeDp: Int,
        onClick: () -> Unit,
    ): TextView {
        return TextView(appCtx).apply {
            text = symbol
            contentDescription = contentDesc
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (sizeDp >= 36) 20f else 18f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(220, 26, 33, 46))
                setStroke(dp(appCtx, 1), Color.argb(115, 148, 163, 184))
            }
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        }
    }

    private fun animateSnap(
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
                setColor(Color.argb(232, 20, 25, 34))
                setStroke(dp(appCtx, 2), Color.argb(185, 148, 163, 184))
            }
            alpha = 0f
            scaleX = 0.82f
            scaleY = 0.82f
        }

        val label = TextView(appCtx).apply {
            text = "✕"
            setTextColor(Color.parseColor("#F1F5F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        target.addView(
            label,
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
            target.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(120L).start()
        }
    }

    private fun updateDismissTargetStyle(appCtx: Context, highlighted: Boolean) {
        val target = dismissTargetView ?: return
        val icon = target.getChildAt(0) as? TextView
        target.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (highlighted) {
                setColor(Color.argb(244, 185, 28, 28))
                setStroke(dp(appCtx, 2), Color.parseColor("#FCA5A5"))
            } else {
                setColor(Color.argb(232, 20, 25, 34))
                setStroke(dp(appCtx, 2), Color.argb(185, 148, 163, 184))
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
    }

    private fun clearImageRefs(view: View) {
        when (view) {
            is ImageView -> view.setImageDrawable(null)
            is FrameLayout -> {
                for (i in 0 until view.childCount) clearImageRefs(view.getChildAt(i))
            }
            is LinearLayout -> {
                for (i in 0 until view.childCount) clearImageRefs(view.getChildAt(i))
            }
        }
    }

    private fun detachRootOnly() {
        snapAnimator?.cancel()
        snapAnimator = null
        val wm = attachedWm
        if (wm != null) {
            removeDismissTarget(wm)
            rootView?.let { v ->
                // Clear references without recycling IconCacheManager's cached Bitmaps
                clearImageRefs(v)
                runCatching { wm.removeView(v) }
            }
        }
        attachedWm = null
        rootView = null
        rootParams = null
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dismissInternal()
        } else {
            mainHandler.post { dismissInternal() }
        }
    }

    private fun dismissInternal() {
        detachRootOnly()
        bubbles.clear()
        activePackage = null
        isExpanded = true
        onBubbleTapLaunch = null
        onAddBubbleRequested = null
        onStatusMessage = null
        _bubbleCount.value = 0
    }

    private fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}

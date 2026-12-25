package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Software Privacy Screen Filter ("Privacy Reading Blind").
 * Uses separate lightweight TYPE_APPLICATION_OVERLAY windows so the clear reading slit
 * lets 100% of touches pass straight through to the app underneath.
 * Pure flat #000000 curtains -> 0% GPU blur, zero CPU when idle, instant removal on dismiss/screen OFF.
 */
object PrivacyBlindOverlayManager {

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private var attachedWm: WindowManager? = null
    private var topShadeView: View? = null
    private var bottomShadeView: View? = null
    private var handleView: TextView? = null
    private var controlsView: LinearLayout? = null

    private val slitHeightFractions = floatArrayOf(0.18f, 0.28f, 0.42f)
    private val tintAlphas = intArrayOf(212, 238, 255) // 83%, 93%, 100% solid black
    private val tintLabels = arrayOf("83%", "93%", "100%")

    private var slitSizeIdx = 1
    private var tintIdx = 1
    private var slitCenterFraction = 0.46f

    @SuppressLint("ClickableViewAccessibility")
    fun show(context: Context): Boolean {
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx)) return false
        dismiss()

        val wm = appCtx.getSystemService(WindowManager::class.java) ?: return false
        val dm = appCtx.resources.displayMetrics
        val screenH = dm.heightPixels.coerceAtLeast(1)

        val topShade = View(appCtx)
        val bottomShade = View(appCtx)
        val handle = buildDragBar(appCtx, "↕ DRAG BLIND")
        val controls = LinearLayout(appCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(appCtx, 8), dp(appCtx, 4), dp(appCtx, 8), dp(appCtx, 4))
            background = GradientDrawable().apply {
                setColor(Color.argb(240, 14, 18, 26))
                cornerRadius = dp(appCtx, 99).toFloat()
                setStroke(dp(appCtx, 1), Color.argb(135, 0, 229, 255))
            }
        }

        val baseShadeFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        val interactiveFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        val topParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseShadeFlags,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START }

        val bottomParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseShadeFlags,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START }

        val handleParams = WindowManager.LayoutParams(
            dp(appCtx, 138),
            dp(appCtx, 34),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            interactiveFlags,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }

        val controlsParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            dp(appCtx, 42),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            interactiveFlags,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }

        lateinit var sizeBtn: TextView
        lateinit var tintBtn: TextView

        fun applyLayout(updateAttached: Boolean) {
            val shadeColor = Color.argb(tintAlphas[tintIdx], 0, 0, 0)
            topShade.setBackgroundColor(shadeColor)
            bottomShade.setBackgroundColor(shadeColor)

            val slitPx = (screenH * slitHeightFractions[slitSizeIdx]).toInt()
            val half = slitPx / 2
            val minCenter = (half + dp(appCtx, 56)).coerceAtMost(screenH / 2)
            val maxCenter = (screenH - half - dp(appCtx, 64)).coerceAtLeast(minCenter)
            val centerPx = (screenH * slitCenterFraction).toInt().coerceIn(minCenter, maxCenter)

            val topH = (centerPx - half).coerceAtLeast(0)
            val bottomTop = (centerPx + half).coerceAtMost(screenH)
            val bottomH = (screenH - bottomTop).coerceAtLeast(0)

            topParams.y = 0
            topParams.height = topH
            bottomParams.y = bottomTop
            bottomParams.height = bottomH
            handleParams.y = (topH - dp(appCtx, 17)).coerceAtLeast(dp(appCtx, 12))
            controlsParams.y = (bottomTop - dp(appCtx, 21))
                .coerceIn(dp(appCtx, 64), (screenH - dp(appCtx, 64)).coerceAtLeast(dp(appCtx, 64)))

            sizeBtn.text = when (slitSizeIdx) {
                0 -> "Size: S"
                1 -> "Size: M"
                else -> "Size: L"
            }
            tintBtn.text = "Dark: ${tintLabels[tintIdx]}"

            if (updateAttached) {
                runCatching { wm.updateViewLayout(topShade, topParams) }
                runCatching { wm.updateViewLayout(bottomShade, bottomParams) }
                runCatching { wm.updateViewLayout(handle, handleParams) }
                runCatching { wm.updateViewLayout(controls, controlsParams) }
            }
        }

        sizeBtn = buildPillChip(appCtx, "Size: M", Color.parseColor("#E2E8F0")) {
            slitSizeIdx = (slitSizeIdx + 1) % slitHeightFractions.size
            applyLayout(updateAttached = true)
        }
        tintBtn = buildPillChip(appCtx, "Dark: 93%", Color.parseColor("#00E5FF")) {
            tintIdx = (tintIdx + 1) % tintAlphas.size
            applyLayout(updateAttached = true)
        }
        val closeBtn = buildPillChip(appCtx, "✕", Color.parseColor("#F87171")) {
            dismiss()
        }

        controls.addView(sizeBtn)
        controls.addView(spacer(appCtx, 4))
        controls.addView(tintBtn)
        controls.addView(spacer(appCtx, 4))
        controls.addView(closeBtn)

        var startRawY = 0f
        var startFraction = slitCenterFraction
        handle.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startRawY = event.rawY
                    startFraction = slitCenterFraction
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = (event.rawY - startRawY) / screenH.toFloat()
                    slitCenterFraction = (startFraction + delta).coerceIn(0.14f, 0.86f)
                    applyLayout(updateAttached = true)
                    true
                }
                else -> true
            }
        }

        applyLayout(updateAttached = false)

        val added = runCatching {
            wm.addView(topShade, topParams)
            wm.addView(bottomShade, bottomParams)
            wm.addView(handle, handleParams)
            wm.addView(controls, controlsParams)
            true
        }.getOrDefault(false)

        return if (added) {
            attachedWm = wm
            topShadeView = topShade
            bottomShadeView = bottomShade
            handleView = handle
            controlsView = controls
            _isActive.value = true
            true
        } else {
            runCatching { wm.removeView(topShade) }
            runCatching { wm.removeView(bottomShade) }
            runCatching { wm.removeView(handle) }
            runCatching { wm.removeView(controls) }
            false
        }
    }

    fun dismiss() {
        val wm = attachedWm
        if (wm != null) {
            topShadeView?.let { runCatching { wm.removeView(it) } }
            bottomShadeView?.let { runCatching { wm.removeView(it) } }
            handleView?.let { runCatching { wm.removeView(it) } }
            controlsView?.let { runCatching { wm.removeView(it) } }
        }
        attachedWm = null
        topShadeView = null
        bottomShadeView = null
        handleView = null
        controlsView = null
        _isActive.value = false
    }

    fun toggle(context: Context): Boolean {
        return if (_isActive.value) {
            dismiss()
            false
        } else {
            show(context)
        }
    }

    private fun buildDragBar(context: Context, label: String): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.argb(235, 0, 229, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.10f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.argb(235, 14, 18, 26))
                cornerRadius = dp(context, 99).toFloat()
                setStroke(dp(context, 1), Color.argb(135, 0, 229, 255))
            }
            isClickable = true
        }
    }

    private fun buildPillChip(
        context: Context,
        label: String,
        textColor: Int,
        onClick: () -> Unit,
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(dp(context, 10), dp(context, 6), dp(context, 10), dp(context, 6))
            minimumHeight = dp(context, 34)
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        }
    }

    private fun spacer(context: Context, widthDp: Int): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(context, widthDp), 1)
        }
    }

    private fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}

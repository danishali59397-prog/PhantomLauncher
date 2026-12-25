package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.BiometricUnlockActivity
import com.example.PhantomApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ultra-lightweight native WindowManager TYPE_APPLICATION_OVERLAY App Locker.
 * Avoids running a second Compose runtime inside AccessibilityService (<2MB RAM, instant show).
 */
class LockOverlayManager(
    private val context: Context,
    private val onGoHome: () -> Unit,
    private val onOpenAppInfo: (String) -> Unit,
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootView: View? = null
    private var currentPackage: String? = null
    private var currentAppName: String = ""
    private var wrongAttempts: Int = 0
    private val enteredPin = StringBuilder()

    private val app: PhantomApp?
        get() = context.applicationContext as? PhantomApp

    fun isShowing(): Boolean = rootView != null

    fun showOverlay(
        packageName: String,
        appName: String,
        fakeCrashMode: Boolean,
        biometricEnabled: Boolean,
        intruderTrapEnabled: Boolean,
    ) {
        if (!Settings.canDrawOverlays(context)) return
        if (rootView != null && currentPackage == packageName) return

        dismiss()

        currentPackage = packageName
        currentAppName = appName
        wrongAttempts = 0
        enteredPin.clear()
        app?.container?.unlockSessions?.apply {
            isOverlayShowing = true
            activeLockedPackage = packageName
        }

        val container = if (fakeCrashMode) {
            buildFakeCrashView(
                packageName = packageName,
                appName = appName,
                biometricEnabled = biometricEnabled,
                intruderTrapEnabled = intruderTrapEnabled,
            )
        } else {
            buildPinLockView(
                packageName = packageName,
                appName = appName,
                biometricEnabled = biometricEnabled,
                intruderTrapEnabled = intruderTrapEnabled,
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        runCatching {
            windowManager?.addView(container, params)
            rootView = container
        }.onFailure {
            app?.container?.unlockSessions?.apply {
                isOverlayShowing = false
                activeLockedPackage = null
            }
        }
    }

    fun showFocusLimitOverlay(
        packageName: String,
        appName: String,
        limitMinutes: Int,
        biometricEnabled: Boolean,
        intruderTrapEnabled: Boolean,
    ) {
        if (!Settings.canDrawOverlays(context)) return
        if (rootView != null && currentPackage == "focus_$packageName") return
        dismiss()

        currentPackage = "focus_$packageName"
        currentAppName = appName
        app?.container?.unlockSessions?.apply {
            isOverlayShowing = true
            activeLockedPackage = packageName
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F505070B"))
            setPadding(dp(28), dp(48), dp(28), dp(48))
            isClickable = true
            isFocusable = true
        }

        val badge = TextView(context).apply {
            text = "FOCUS SHIELD"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.2f
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = roundedDrawable(Color.parseColor("#062933"), dp(99), Color.parseColor("#165B6B"), dp(1))
        }

        val title = TextView(context).apply {
            text = "Daily Focus Limit Reached"
            setTextColor(Color.parseColor("#F3F6FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(8))
        }

        val subtitle = TextView(context).apply {
            text = "You used $appName for ${limitMinutes}m today.\nCounts reset at midnight."
            setTextColor(Color.parseColor("#9AA7B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(28))
        }

        val homeBtn = TextView(context).apply {
            text = "Back to Home"
            setTextColor(Color.parseColor("#06080D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            minimumHeight = dp(48)
            setPadding(dp(28), dp(12), dp(28), dp(12))
            background = roundedDrawable(Color.parseColor("#00E5FF"), dp(22), Color.TRANSPARENT, 0)
            isClickable = true
            setOnClickListener {
                dismiss()
                onGoHome()
            }
        }

        val bypassBtn = TextView(context).apply {
            text = "Urgent? Unlock with Real PIN"
            setTextColor(Color.parseColor("#9AA7B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            minimumHeight = dp(48)
            setPadding(dp(18), dp(12), dp(18), dp(12))
            isClickable = true
            setOnClickListener {
                switchToRealPinScreen(
                    packageName = "focus_bypass_$packageName",
                    appName = "$appName (Focus Bypass)",
                    biometricEnabled = biometricEnabled,
                    intruderTrapEnabled = intruderTrapEnabled,
                )
            }
        }

        root.addView(badge)
        root.addView(title)
        root.addView(subtitle)
        root.addView(homeBtn)
        root.addView(bypassBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)).apply {
            topMargin = dp(12)
        })

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        )

        runCatching {
            windowManager?.addView(root, params)
            rootView = root
        }
    }

    fun dismiss() {
        mainHandler.removeCallbacksAndMessages(null)
        rootView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootView = null
        currentPackage = null
        enteredPin.clear()
        app?.container?.unlockSessions?.apply {
            isOverlayShowing = false
            activeLockedPackage = null
        }
    }

    private fun switchToRealPinScreen(
        packageName: String,
        appName: String,
        biometricEnabled: Boolean,
        intruderTrapEnabled: Boolean,
    ) {
        triggerShortVibration()
        val oldView = rootView
        val params = oldView?.layoutParams as? WindowManager.LayoutParams
        val nextView = buildPinLockView(packageName, appName, biometricEnabled, intruderTrapEnabled)
        if (oldView != null && params != null) {
            runCatching {
                windowManager?.removeView(oldView)
                windowManager?.addView(nextView, params)
                rootView = nextView
            }.onFailure {
                dismiss()
                showOverlay(packageName, appName, false, biometricEnabled, intruderTrapEnabled)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildFakeCrashView(
        packageName: String,
        appName: String,
        biometricEnabled: Boolean,
        intruderTrapEnabled: Boolean,
    ): View {
        val backdrop = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(148, 0, 0, 0))
            isClickable = true
            isFocusable = true
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            // Authentic Android 13-15+ Material 3 dark dialog tonal surface
            background = roundedDrawable(Color.parseColor("#282A2F"), dp(28), Color.parseColor("#353840"), dp(1))
            setPadding(dp(24), dp(24), dp(24), dp(16))
        }

        // Triple-tap tracker on dialog title silently unlocks real PIN screen
        var tapCount = 0
        var lastTapMs = 0L
        val titleView = TextView(context).apply {
            text = "$appName keeps stopping"
            setTextColor(Color.parseColor("#E3E2E6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            letterSpacing = 0.01f
            setPadding(0, 0, 0, dp(18))
            setOnClickListener {
                val now = SystemClock.elapsedRealtime()
                if (now - lastTapMs <= 900L) {
                    tapCount++
                } else {
                    tapCount = 1
                }
                lastTapMs = now
                if (tapCount >= 3) {
                    tapCount = 0
                    switchToRealPinScreen(packageName, appName, biometricEnabled, intruderTrapEnabled)
                }
            }
        }

        val appInfoBtn = TextView(context).apply {
            text = "App info"
            setTextColor(Color.parseColor("#E3E2E6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(12), dp(6), dp(12))
            minimumHeight = dp(48)
            isClickable = true
            background = roundedDrawable(Color.TRANSPARENT, dp(12), Color.TRANSPARENT, 0)
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> v.setBackgroundColor(Color.argb(26, 255, 255, 255))
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.setBackgroundColor(Color.TRANSPARENT)
                }
                false
            }
            setOnClickListener {
                dismiss()
                onOpenAppInfo(packageName)
            }
        }

        var longPressTriggered = false
        val longPressRunnable = Runnable {
            longPressTriggered = true
            switchToRealPinScreen(packageName, appName, biometricEnabled, intruderTrapEnabled)
        }

        val closeAppBtn = TextView(context).apply {
            text = "Close app"
            setTextColor(Color.parseColor("#E3E2E6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(12), dp(6), dp(12))
            minimumHeight = dp(48)
            isClickable = true
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        longPressTriggered = false
                        mainHandler.postDelayed(longPressRunnable, 1500L)
                        view.setBackgroundColor(Color.argb(26, 255, 255, 255))
                    }
                    MotionEvent.ACTION_UP -> {
                        mainHandler.removeCallbacks(longPressRunnable)
                        view.setBackgroundColor(Color.TRANSPARENT)
                        if (!longPressTriggered) {
                            view.performClick()
                            dismiss()
                            onGoHome()
                        }
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        mainHandler.removeCallbacks(longPressRunnable)
                        view.setBackgroundColor(Color.TRANSPARENT)
                    }
                }
                true
            }
        }

        card.addView(titleView)
        card.addView(appInfoBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(closeAppBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val cardParams = FrameLayout.LayoutParams(
            dp(312),
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        )
        backdrop.addView(card, cardParams)
        return backdrop
    }

    private fun buildPinLockView(
        packageName: String,
        appName: String,
        biometricEnabled: Boolean,
        intruderTrapEnabled: Boolean,
    ): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#F50B0D12"))
            setPadding(dp(28), dp(64), dp(28), dp(36))
            isClickable = true
            isFocusable = true
        }

        val badge = TextView(context).apply {
            text = "LOCKED"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.2f
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = roundedDrawable(Color.parseColor("#0C2A3B"), dp(99), Color.parseColor("#1C4D6B"), dp(1))
        }

        val title = TextView(context).apply {
            text = appName
            setTextColor(Color.parseColor("#F1F5F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(6))
        }

        val subtitle = TextView(context).apply {
            text = "Enter PIN to continue"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
        }

        val dotsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, dp(10))
        }
        val dotViews = List(6) {
            View(context).apply {
                background = roundedDrawable(Color.TRANSPARENT, dp(99), Color.parseColor("#38BDF8"), dp(1.5f.toInt().coerceAtLeast(2)))
                val lp = LinearLayout.LayoutParams(dp(13), dp(13)).apply {
                    marginStart = dp(7)
                    marginEnd = dp(7)
                }
                layoutParams = lp
                dotsRow.addView(this)
            }
        }

        fun updateDots() {
            val len = enteredPin.length
            dotViews.forEachIndexed { index, view ->
                if (index < len) {
                    view.background = roundedDrawable(Color.parseColor("#38BDF8"), dp(99), Color.parseColor("#38BDF8"), 0)
                } else {
                    view.background = roundedDrawable(Color.TRANSPARENT, dp(99), Color.parseColor("#334155"), dp(2))
                }
            }
        }

        fun submitPinAttempt() {
            val candidate = enteredPin.toString()
            if (candidate.length < 4) return
            val repo = app?.container?.preferencesRepository ?: return
            scope.launch {
                val ok = withContext(Dispatchers.IO) { repo.verifyRealPin(candidate) }
                if (ok) {
                    app?.container?.unlockSessions?.grantSessionUnlock(packageName)
                    dismiss()
                } else if (candidate.length >= 6) {
                    wrongAttempts++
                    enteredPin.clear()
                    updateDots()
                    subtitle.text = if (wrongAttempts >= 2) {
                        "Incorrect PIN ($wrongAttempts attempts)"
                    } else {
                        "Incorrect PIN. Try again."
                    }
                    subtitle.setTextColor(Color.parseColor("#F87171"))
                    triggerShortVibration()
                    if (wrongAttempts == 2 && intruderTrapEnabled) {
                        IntruderCameraCapture.captureSilentSelfie(
                            context = context,
                            preferencesRepository = repo,
                            targetAppName = appName,
                            targetPackage = packageName,
                        )
                    }
                }
            }
        }

        fun verifyExplicitSubmit() {
            val candidate = enteredPin.toString()
            if (candidate.length < 4) {
                subtitle.text = "Enter at least 4 digits"
                subtitle.setTextColor(Color.parseColor("#FBBF24"))
                return
            }
            val repo = app?.container?.preferencesRepository ?: return
            scope.launch {
                val ok = withContext(Dispatchers.IO) { repo.verifyRealPin(candidate) }
                if (ok) {
                    app?.container?.unlockSessions?.grantSessionUnlock(packageName)
                    dismiss()
                } else {
                    wrongAttempts++
                    enteredPin.clear()
                    updateDots()
                    subtitle.text = "Incorrect PIN. Try again."
                    subtitle.setTextColor(Color.parseColor("#F87171"))
                    triggerShortVibration()
                    if (wrongAttempts >= 2 && wrongAttempts % 2 == 0 && intruderTrapEnabled) {
                        IntruderCameraCapture.captureSilentSelfie(
                            context = context,
                            preferencesRepository = repo,
                            targetAppName = appName,
                            targetPackage = packageName,
                        )
                    }
                }
            }
        }

        val keypad = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(16))
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(if (biometricEnabled && PermissionHelper.isBiometricReady(context)) "BIO" else "OK", "0", "DEL"),
        )

        rows.forEach { rowItems ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowItems.forEach { token ->
                val btn = TextView(context).apply {
                    text = when (token) {
                        "BIO" -> "FP"
                        "DEL" -> "⌫"
                        else -> token
                    }
                    setTextColor(
                        when (token) {
                            "BIO" -> Color.parseColor("#38BDF8")
                            "OK" -> Color.parseColor("#34D399")
                            "DEL" -> Color.parseColor("#94A3B8")
                            else -> Color.parseColor("#F1F5F9")
                        },
                    )
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (token.length == 1) 24f else 15f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    gravity = Gravity.CENTER
                    background = roundedDrawable(
                        fill = if (token.length == 1) Color.parseColor("#161B26") else Color.TRANSPARENT,
                        radiusPx = dp(36),
                        strokeColor = if (token.length == 1) Color.parseColor("#263042") else Color.TRANSPARENT,
                        strokePx = if (token.length == 1) dp(1) else 0,
                    )
                    isClickable = true
                    setOnClickListener {
                        it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        when (token) {
                            "DEL" -> {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin.deleteCharAt(enteredPin.length - 1)
                                    updateDots()
                                }
                            }
                            "BIO" -> {
                                launchBiometricTrampoline(packageName, appName)
                            }
                            "OK" -> {
                                verifyExplicitSubmit()
                            }
                            else -> {
                                if (enteredPin.length < 6) {
                                    enteredPin.append(token)
                                    subtitle.text = "Enter PIN to continue"
                                    subtitle.setTextColor(Color.parseColor("#94A3B8"))
                                    updateDots()
                                    submitPinAttempt()
                                }
                            }
                        }
                    }
                }
                val lp = LinearLayout.LayoutParams(dp(72), dp(72)).apply {
                    marginStart = dp(10)
                    marginEnd = dp(10)
                    topMargin = dp(6)
                    bottomMargin = dp(6)
                }
                row.addView(btn, lp)
            }
            keypad.addView(row)
        }

        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

        val unlockBtn = TextView(context).apply {
            text = "Unlock"
            setTextColor(Color.parseColor("#0B0D12"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            background = roundedDrawable(Color.parseColor("#38BDF8"), dp(22), Color.TRANSPARENT, 0)
            setPadding(dp(24), dp(12), dp(24), dp(12))
            minimumHeight = dp(48)
            isClickable = true
            setOnClickListener { verifyExplicitSubmit() }
        }

        val homeBtn = TextView(context).apply {
            text = "Home"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            background = roundedDrawable(Color.parseColor("#161B26"), dp(22), Color.parseColor("#263042"), dp(1))
            setPadding(dp(24), dp(12), dp(24), dp(12))
            minimumHeight = dp(48)
            isClickable = true
            setOnClickListener {
                dismiss()
                onGoHome()
            }
        }

        actionRow.addView(homeBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)).apply {
            marginEnd = dp(12)
        })
        actionRow.addView(unlockBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)))

        root.addView(badge)
        root.addView(title)
        root.addView(subtitle)
        root.addView(dotsRow)
        root.addView(keypad)
        root.addView(actionRow)

        updateDots()
        return root
    }

    private fun launchBiometricTrampoline(packageName: String, appName: String) {
        val intent = Intent(context, BiometricUnlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra(BiometricUnlockActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(BiometricUnlockActivity.EXTRA_APP_NAME, appName)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun triggerShortVibration() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Vibrator::class.java)
                v?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }

    private fun roundedDrawable(fill: Int, radiusPx: Int, strokeColor: Int, strokePx: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radiusPx.toFloat()
            if (strokePx > 0) setStroke(strokePx, strokeColor)
        }
    }
}

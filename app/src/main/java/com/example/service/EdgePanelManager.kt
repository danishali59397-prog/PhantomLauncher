package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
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
import com.example.MainActivity
import com.example.PhantomApp
import com.example.data.EdgePanelSide
import com.example.data.StoredLauncherData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lightweight native TYPE_APPLICATION_OVERLAY invisible Edge Quick Panel.
 * Zero CPU when idle; shows a thin swipe handle on Left or Right screen edge.
 * Swiping inward opens a 1-hand quick panel with Top 4 Favorites, Lock, Blackout, Flashlight & Guest Shield.
 */
class EdgePanelManager(
    private val context: Context,
    private val onLockScreen: () -> Unit,
) {
    companion object {
        const val EXTRA_ACTIVATE_BLACKOUT = "extra_activate_blackout"
    }

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var handleView: View? = null
    private var panelView: View? = null
    private var currentSide: EdgePanelSide = EdgePanelSide.RIGHT
    private var currentHeightPct: Int = 28
    private var isTorchOn: Boolean = false

    private val app: PhantomApp?
        get() = context.applicationContext as? PhantomApp

    @SuppressLint("ClickableViewAccessibility")
    fun sync(
        enabled: Boolean,
        side: EdgePanelSide,
        heightPercent: Int,
        isScreenInteractive: Boolean,
        isUltra: Boolean,
        config: StoredLauncherData,
    ) {
        if (!enabled || !isScreenInteractive || !Settings.canDrawOverlays(context)) {
            removeAll()
            return
        }

        val clampedHeight = heightPercent.coerceIn(18, 48)
        if (handleView != null && currentSide == side && currentHeightPct == clampedHeight) {
            return
        }

        removeHandle()
        currentSide = side
        currentHeightPct = clampedHeight

        val screenHeight = context.resources.displayMetrics.heightPixels
        val handleHeightPx = ((screenHeight * clampedHeight) / 100f).toInt().coerceAtLeast(dp(110))
        val handleWidthPx = dp(20)

        var downX = 0f
        var opened = false

        val handle = FrameLayout(context).apply {
            // Subtle thin edge pill (barely visible, ultra-clean)
            val pill = View(context).apply {
                background = GradientDrawable().apply {
                    setColor(Color.argb(120, 148, 163, 184))
                    cornerRadius = dp(99).toFloat()
                }
            }
            val pillLp = FrameLayout.LayoutParams(dp(4), (handleHeightPx * 0.65f).toInt()).apply {
                gravity = (if (side == EdgePanelSide.RIGHT) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
                marginEnd = if (side == EdgePanelSide.RIGHT) dp(2) else 0
                marginStart = if (side == EdgePanelSide.LEFT) dp(2) else 0
            }
            addView(pill, pillLp)

            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        opened = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX
                        val swipedInward = if (side == EdgePanelSide.RIGHT) dx < -dp(36) else dx > dp(36)
                        if (swipedInward && !opened && abs(dx) > dp(24)) {
                            opened = true
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showQuickPanel(side, isUltra, config)
                        }
                        true
                    }
                    else -> true
                }
            }
        }

        val params = WindowManager.LayoutParams(
            handleWidthPx,
            handleHeightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = (if (side == EdgePanelSide.RIGHT) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
        }

        runCatching {
            windowManager?.addView(handle, params)
            handleView = handle
        }
    }

    private fun showQuickPanel(
        side: EdgePanelSide,
        isUltra: Boolean,
        latestFallback: StoredLauncherData,
    ) {
        removePanel()
        val phantomApp = app
        val config = latestFallback
        val rawApps = phantomApp?.container?.appRepository?.rawApps?.value ?: emptyList()
        val favs = config.favoritePackages
            .filter { it !in config.hiddenPackages && !(config.guestShieldActive && it in config.guestShieldPackages) }
            .take(4)

        val accentColor = when (config.luxuryTheme) {
            com.example.data.LuxuryThemeOption.ROYAL_GOLD_NOIR -> Color.parseColor("#E5C158")
            com.example.data.LuxuryThemeOption.CYBER_EMERALD -> Color.parseColor("#00F5A0")
            com.example.data.LuxuryThemeOption.CRIMSON_PHANTOM -> Color.parseColor("#FF2E54")
            com.example.data.LuxuryThemeOption.ARCTIC_GLASS -> Color.parseColor("#7DD3FC")
            else -> Color.parseColor("#00E5FF")
        }

        val backdrop = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(if (isUltra) 120 else 145, 0, 0, 0))
            isClickable = true
            isFocusable = true
            setOnClickListener { removePanel() }
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(16), dp(14), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.argb(if (isUltra) 215 else 240, 14, 18, 26))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.argb(110, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            if (isUltra && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Keep card crisp; blur applied gently to an optional decorative shadow layer only
                setRenderEffect(null)
            }
            isClickable = true
        }

        val header = TextView(context).apply {
            text = "EDGE QUICK"
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        card.addView(header)

        // Top 4 Favorite Apps
        favs.forEach { pkg ->
            val rawLabel = rawApps.firstOrNull { it.packageName == pkg }?.label ?: pkg.substringAfterLast('.')
            val customLabel = config.customOverrides[pkg]?.customName?.takeIf { it.isNotBlank() } ?: rawLabel
            card.addView(
                makeEdgeButton(customLabel.take(12), Color.parseColor("#F1F5F9"), Color.parseColor("#1B2230"), accentColor) {
                    removePanel()
                    phantomApp?.container?.appRepository?.launchApp(pkg)
                },
                edgeBtnLp(),
            )
        }

        // Divider spacing
        card.addView(View(context).apply {
            setBackgroundColor(Color.argb(45, 255, 255, 255))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            topMargin = dp(6)
            bottomMargin = dp(10)
        })

        // 1-Tap Lock Screen
        card.addView(
            makeEdgeButton("Lock", accentColor, Color.parseColor("#14222D"), accentColor) {
                removePanel()
                onLockScreen()
            },
            edgeBtnLp(),
        )

        // Blackout Screen
        card.addView(
            makeEdgeButton("Blackout", Color.parseColor("#C7D2FE"), Color.parseColor("#1B1D36"), Color.parseColor("#818CF8")) {
                removePanel()
                val intent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_ACTIVATE_BLACKOUT, true)
                }
                runCatching { context.startActivity(intent) }
            },
            edgeBtnLp(),
        )

        // Privacy Reading Blind (software peep-guard over any app)
        val blindOn = PrivacyBlindOverlayManager.isActive.value
        card.addView(
            makeEdgeButton(
                label = if (blindOn) "Close Blind" else "Privacy Blind",
                textColor = if (blindOn) Color.parseColor("#F87171") else Color.parseColor("#67E8F9"),
                fill = if (blindOn) Color.parseColor("#331418") else Color.parseColor("#0D242C"),
                stroke = if (blindOn) Color.parseColor("#F87171") else Color.parseColor("#00E5FF"),
            ) {
                removePanel()
                PrivacyBlindOverlayManager.toggle(context)
            },
            edgeBtnLp(),
        )

        // Flashlight
        card.addView(
            makeEdgeButton(
                label = if (isTorchOn) "Light ON" else "Flashlight",
                textColor = if (isTorchOn) Color.parseColor("#FBBF24") else Color.parseColor("#E2E8F0"),
                fill = if (isTorchOn) Color.parseColor("#332609") else Color.parseColor("#1B2230"),
                stroke = if (isTorchOn) Color.parseColor("#FBBF24") else Color.parseColor("#2A3548"),
            ) {
                val next = !isTorchOn
                if (FlashlightHelper.setTorchEnabled(context, next)) {
                    isTorchOn = next
                }
                removePanel()
            },
            edgeBtnLp(),
        )

        // Guest Shield toggle
        val guestOn = config.guestShieldActive
        card.addView(
            makeEdgeButton(
                label = if (guestOn) "Guest: ON" else "Guest Shield",
                textColor = if (guestOn) Color.parseColor("#FBBF24") else Color.parseColor("#E2E8F0"),
                fill = if (guestOn) Color.parseColor("#332609") else Color.parseColor("#1B2230"),
                stroke = if (guestOn) Color.parseColor("#FBBF24") else Color.parseColor("#2A3548"),
            ) {
                removePanel()
                if (!guestOn) {
                    scope.launch {
                        phantomApp?.container?.preferencesRepository?.setGuestShieldActive(true)
                    }
                } else {
                    // Opening Home lets user disable Guest Shield via Real PIN gate
                    val intent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { context.startActivity(intent) }
                }
            },
            edgeBtnLp(),
        )

        val cardLp = FrameLayout.LayoutParams(
            dp(158),
            FrameLayout.LayoutParams.WRAP_CONTENT,
            (if (side == EdgePanelSide.RIGHT) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL,
        ).apply {
            marginEnd = if (side == EdgePanelSide.RIGHT) dp(10) else 0
            marginStart = if (side == EdgePanelSide.LEFT) dp(10) else 0
        }
        backdrop.addView(card, cardLp)

        // Decorative subtle blurred aura behind panel on Android 12+ Ultra mode
        if (isUltra && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val aura = View(context).apply {
                background = GradientDrawable().apply {
                    setColor(Color.argb(65, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
                    cornerRadius = dp(32).toFloat()
                }
                setRenderEffect(RenderEffect.createBlurEffect(36f, 36f, Shader.TileMode.CLAMP))
            }
            val auraLp = FrameLayout.LayoutParams(dp(166), dp(360), cardLp.gravity).apply {
                marginEnd = cardLp.marginEnd
                marginStart = cardLp.marginStart
            }
            backdrop.addView(aura, 0, auraLp)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        )

        runCatching {
            windowManager?.addView(backdrop, params)
            panelView = backdrop
        }
    }

    fun removeAll() {
        removePanel()
        removeHandle()
    }

    private fun removeHandle() {
        handleView?.let { runCatching { windowManager?.removeView(it) } }
        handleView = null
    }

    private fun removePanel() {
        panelView?.let { runCatching { windowManager?.removeView(it) } }
        panelView = null
    }

    private fun makeEdgeButton(
        label: String,
        textColor: Int,
        fill: Int,
        stroke: Int,
        onClick: () -> Unit,
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            isSingleLine = true
            minimumHeight = dp(48)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.argb(95, Color.red(stroke), Color.green(stroke), Color.blue(stroke)))
            }
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        }
    }

    private fun edgeBtnLp(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
            bottomMargin = dp(8)
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}

package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import com.example.PhantomApp
import com.example.data.HardwareProfileDetector
import com.example.data.LuxuryThemeOption
import com.example.data.StoredLauncherData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Minimal-overhead AccessibilityService listening strictly to TYPE_WINDOW_STATE_CHANGED.
 * Handles:
 *  - System-wide App Locker overlay trigger with configurable Re-Lock Timer
 *  - Anti-Tamper Guard blocking unauthorized uninstall / App Info / Accessibility changes
 *  - Zero-drain screen-ON-only Shake-to-Lock + Face-Down Flip-to-Lock (1 shared sensor)
 *  - Lightweight Phantom Edge Panel quick trigger (hidden when screen OFF)
 *  - Focus Shield foreground minute tracker (runs ONLY while a limited app is open & screen ON)
 *  - Zero-alarm Auto-Stealth Schedule evaluation on ACTION_TIME_TICK / SCREEN_ON
 */
class PhantomAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: PhantomAccessibilityService? = null
            private set

        private val IGNORED_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.google.android.inputmethod.latin",
            "com.samsung.android.honeyboard",
            "com.android.settings.intelligence",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
        )

        private val TAMPER_HOST_PACKAGES = setOf(
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
        )
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var latestConfig: StoredLauncherData = StoredLauncherData()

    @Volatile
    private var activeForegroundPackage: String? = null

    private var focusTimerJob: Job? = null

    private lateinit var overlayManager: LockOverlayManager
    private lateinit var edgePanelManager: EdgePanelManager
    private lateinit var panicDetector: PanicShakeDetector
    private var isScreenInteractive = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    panicDetector.stop()
                    stopFocusTimer()
                    mainHandler.post {
                        edgePanelManager.removeAll()
                        PrivacyBlindOverlayManager.dismiss()
                        overlayManager.dismiss()
                    }
                    (applicationContext as? PhantomApp)?.container?.unlockSessions?.clearAllSessions()
                }

                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    syncSensorAndEdgeState()
                    evaluateAutoStealthSchedule()
                }

                Intent.ACTION_TIME_TICK -> {
                    evaluateAutoStealthSchedule()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this

        serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 100
        }

        val app = applicationContext as PhantomApp
        overlayManager = LockOverlayManager(
            context = this,
            onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) },
            onOpenAppInfo = { pkg -> app.container.appRepository.openAppInfo(pkg) },
        )

        edgePanelManager = EdgePanelManager(
            context = this,
            onLockScreen = { lockScreenOnly() },
        )

        panicDetector = PanicShakeDetector(this) {
            triggerPanicAction()
        }

        val pm = getSystemService(PowerManager::class.java)
        isScreenInteractive = pm?.isInteractive ?: true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_TIME_TICK)
        }
        registerReceiver(screenReceiver, filter)

        serviceScope.launch {
            app.container.focusUsageTracker.loadToday()
        }

        serviceScope.launch {
            app.container.preferencesRepository.dataFlow.collectLatest { config ->
                latestConfig = config
                panicDetector.sensitivity = config.panicSensitivity
                panicDetector.shakeEnabled = config.panicShakeEnabled
                panicDetector.flipToLockEnabled = config.flipToLockEnabled
                syncSensorAndEdgeState()
                evaluateAutoStealthSchedule()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in IGNORED_PACKAGES) return

        val app = applicationContext as? PhantomApp ?: return
        val sessions = app.container.unlockSessions
        sessions.onForegroundPackageChanged(pkg)
        activeForegroundPackage = pkg

        val config = latestConfig

        // Manage lightweight Focus Shield foreground timer
        if (pkg in config.focusLimits && isScreenInteractive) {
            val limitMin = config.focusLimits[pkg] ?: 0
            val usedMin = app.container.focusUsageTracker.getMinutesToday(pkg)
            if (limitMin > 0 && usedMin >= limitMin && !sessions.isTemporarilyUnlocked("focus_bypass_$pkg", config.relockTimer)) {
                stopFocusTimer()
                showFocusLimitFor(pkg, limitMin, config)
                return
            }
            startFocusTimer(pkg)
        } else {
            stopFocusTimer()
        }

        if (pkg == packageName) return
        if (config.realPinHash.isNullOrEmpty() || config.realPinSalt.isNullOrEmpty()) return

        // 1. Anti-Tamper Guard
        if (config.antiTamperEnabled && pkg in TAMPER_HOST_PACKAGES) {
            val cls = event.className?.toString().orEmpty()
            val textBlob = event.text.joinToString(" ").lowercase()
            val isTamperScreen = cls.contains("InstalledAppDetails", ignoreCase = true) ||
                cls.contains("Uninstall", ignoreCase = true) ||
                cls.contains("Accessibility", ignoreCase = true) ||
                cls.contains("SubSettings", ignoreCase = true)
            val mentionsSelf = textBlob.contains("phantom") || textBlob.contains(packageName.lowercase())
            if (isTamperScreen && mentionsSelf) {
                val guardKey = "anti_tamper_guard"
                if (!sessions.isTemporarilyUnlocked(guardKey, config.relockTimer) && !overlayManager.isShowing()) {
                    mainHandler.post {
                        overlayManager.showOverlay(
                            packageName = guardKey,
                            appName = "PhantomLauncher Settings",
                            fakeCrashMode = false,
                            biometricEnabled = config.biometricEnabled,
                            intruderTrapEnabled = config.intruderTrapEnabled,
                        )
                    }
                }
                return
            }
        }

        // 2. Standard System-Wide App Locker
        if (pkg !in config.lockedPackages) return
        if (sessions.isTemporarilyUnlocked(pkg, config.relockTimer)) return
        if (overlayManager.isShowing()) return

        val appName = resolveAppLabel(pkg)
        val customName = config.customOverrides[pkg]?.customName?.takeIf { it.isNotBlank() }
        mainHandler.post {
            overlayManager.showOverlay(
                packageName = pkg,
                appName = customName ?: appName,
                fakeCrashMode = config.fakeCrashMode,
                biometricEnabled = config.biometricEnabled,
                intruderTrapEnabled = config.intruderTrapEnabled,
            )
        }
    }

    private fun startFocusTimer(pkg: String) {
        stopFocusTimer()
        focusTimerJob = serviceScope.launch {
            while (isActive && isScreenInteractive && activeForegroundPackage == pkg) {
                delay(15_000L)
                if (!isScreenInteractive || activeForegroundPackage != pkg) break
                val app = applicationContext as? PhantomApp ?: break
                val config = latestConfig
                val limitMin = config.focusLimits[pkg] ?: break
                if (limitMin <= 0) break
                val usedMin = app.container.focusUsageTracker.addSeconds(pkg, 15)
                if (usedMin >= limitMin &&
                    !app.container.unlockSessions.isTemporarilyUnlocked("focus_bypass_$pkg", config.relockTimer)
                ) {
                    showFocusLimitFor(pkg, limitMin, config)
                    break
                }
            }
        }
    }

    private fun stopFocusTimer() {
        focusTimerJob?.cancel()
        focusTimerJob = null
    }

    private fun showFocusLimitFor(pkg: String, limitMin: Int, config: StoredLauncherData) {
        val label = config.customOverrides[pkg]?.customName?.takeIf { it.isNotBlank() } ?: resolveAppLabel(pkg)
        mainHandler.post {
            overlayManager.showFocusLimitOverlay(
                packageName = pkg,
                appName = label,
                limitMinutes = limitMin,
                biometricEnabled = config.biometricEnabled,
                intruderTrapEnabled = config.intruderTrapEnabled,
            )
        }
    }

    private fun resolveAppLabel(pkg: String): String = runCatching {
        val ai = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(ai).toString()
    }.getOrDefault(pkg)

    private fun evaluateAutoStealthSchedule() {
        val config = latestConfig
        if (!config.autoStealthEnabled) return
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = config.autoStealthStartMin
        val end = config.autoStealthEndMin
        val insideWindow = if (start <= end) {
            nowMin in start until end
        } else {
            nowMin >= start || nowMin < end
        }
        val app = applicationContext as? PhantomApp ?: return
        if (insideWindow) {
            if (config.autoStealthGuestShield && !config.guestShieldActive) {
                serviceScope.launch {
                    app.container.preferencesRepository.setGuestShieldActive(true)
                }
            }
            if (config.autoStealthCalmNight && config.luxuryTheme != LuxuryThemeOption.OBSIDIAN_STEALTH) {
                serviceScope.launch {
                    app.container.preferencesRepository.setLuxuryTheme(LuxuryThemeOption.OBSIDIAN_STEALTH)
                }
            }
        }
    }

    override fun onInterrupt() {
        panicDetector.stop()
        stopFocusTimer()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    fun dismissLockOverlay() {
        mainHandler.post { overlayManager.dismiss() }
    }

    fun lockScreenOnly(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    fun expandNotifications(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    }

    fun triggerPanicAction() {
        val config = latestConfig
        mainHandler.post {
            overlayManager.dismiss()
            if (config.panicExitAppFirst) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                mainHandler.postDelayed({ lockScreenOnly() }, 140L)
            } else {
                lockScreenOnly()
            }
        }
    }

    private fun syncSensorAndEdgeState() {
        val config = latestConfig
        val needSensor = isScreenInteractive &&
            (config.panicShakeEnabled || config.flipToLockEnabled)
        if (needSensor) panicDetector.start() else panicDetector.stop()

        val profile = HardwareProfileDetector.detect(this, config.performanceMode)
        mainHandler.post {
            edgePanelManager.sync(
                enabled = config.edgePanelEnabled,
                side = config.edgePanelSide,
                heightPercent = config.edgePanelHeightPercent,
                isScreenInteractive = isScreenInteractive,
                isUltra = profile.effectiveUltra,
                config = config,
            )
        }
    }

    private fun teardown() {
        instance = null
        stopFocusTimer()
        runCatching { unregisterReceiver(screenReceiver) }
        if (::panicDetector.isInitialized) panicDetector.stop()
        if (::edgePanelManager.isInitialized) mainHandler.post { edgePanelManager.removeAll() }
        mainHandler.post {
            PrivacyBlindOverlayManager.dismiss()
            FloatingBubbleOverlayManager.dismiss()
        }
        if (::overlayManager.isInitialized) mainHandler.post { overlayManager.dismiss() }
        serviceScope.cancel()
    }
}

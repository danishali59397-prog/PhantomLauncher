package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
enum class ClipboardClearTimer(val key: String, val label: String, val seconds: Int) {
    OFF("off", "Off", 0),
    SEC_30("30s", "30s", 30),
    SEC_60("60s", "60s", 60),
    SEC_120("2m", "2 min", 120);

    companion object {
        fun fromKey(key: String?): ClipboardClearTimer =
            entries.firstOrNull { it.key == key } ?: OFF
    }
}

/**
 * Lightweight, privacy-first Clipboard Auto-Clear guard.
 * - NEVER reads clipboard contents.
 * - Uses clearPrimaryClip() on Android 9+ (empty ClipData fallback on Android 8).
 * - Zero idle CPU/polling: runs a one-shot countdown only after a copy event occurs.
 */
class ClipboardGuard(private val context: Context) {

    private val clipboardManager: ClipboardManager? by lazy {
        context.getSystemService(ClipboardManager::class.java)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdownJob: Job? = null
    private var activeTimerSetting: ClipboardClearTimer = ClipboardClearTimer.OFF
    private var isSelfClearing = false
    private var listenerRegistered = false

    private val _remainingSeconds = MutableStateFlow(0)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (isSelfClearing) return@OnPrimaryClipChangedListener
        if (activeTimerSetting != ClipboardClearTimer.OFF) {
            startAutoClearCountdown(activeTimerSetting.seconds)
        }
    }

    fun updateTimerSetting(timer: ClipboardClearTimer) {
        activeTimerSetting = timer
        if (timer == ClipboardClearTimer.OFF) {
            cancelCountdown()
        }
    }

    /**
     * Registers listener strictly while app is in foreground (zero background polling).
     */
    fun attachForegroundListener() {
        if (listenerRegistered) return
        runCatching {
            clipboardManager?.addPrimaryClipChangedListener(clipListener)
            listenerRegistered = true
        }
    }

    fun detachForegroundListener() {
        if (!listenerRegistered) return
        runCatching {
            clipboardManager?.removePrimaryClipChangedListener(clipListener)
        }
        listenerRegistered = false
    }

    /**
     * Notifies the guard that PhantomLauncher copied something (e.g., secret note or math result).
     */
    fun notifyCopiedSensitive(fallbackSeconds: Int = 30) {
        val seconds = if (activeTimerSetting != ClipboardClearTimer.OFF) {
            activeTimerSetting.seconds
        } else {
            fallbackSeconds
        }
        if (seconds > 0) {
            startAutoClearCountdown(seconds)
        }
    }

    fun startAutoClearCountdown(seconds: Int) {
        countdownJob?.cancel()
        if (seconds <= 0) {
            _remainingSeconds.value = 0
            return
        }
        countdownJob = scope.launch {
            var left = seconds
            while (left > 0) {
                _remainingSeconds.value = left
                delay(1000L)
                left--
            }
            wipeNow()
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _remainingSeconds.value = 0
    }

    /**
     * Immediately erases clipboard contents without reading them.
     */
    fun wipeNow(): Boolean {
        cancelCountdown()
        val cm = clipboardManager ?: return false
        return runCatching {
            isSelfClearing = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cm.clearPrimaryClip()
            } else {
                cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            true
        }.getOrDefault(false).also {
            isSelfClearing = false
        }
    }
}

package com.example.data

import android.os.SystemClock
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks temporarily unlocked packages and supports configurable re-lock timers:
 * Immediately on Exit, After 30s, After 1m, or When Screen Turns Off.
 */
class UnlockSessionManager {

    private data class UnlockEntry(
        val unlockedAtElapsedMs: Long,
        @Volatile var lastSeenForegroundMs: Long,
        @Volatile var leftForegroundAtMs: Long? = null,
    )

    private val unlockedPackages = ConcurrentHashMap<String, UnlockEntry>()

    @Volatile
    var isOverlayShowing: Boolean = false

    @Volatile
    var activeLockedPackage: String? = null

    fun grantSessionUnlock(packageName: String) {
        val now = SystemClock.elapsedRealtime()
        unlockedPackages[packageName] = UnlockEntry(
            unlockedAtElapsedMs = now,
            lastSeenForegroundMs = now,
            leftForegroundAtMs = null,
        )
    }

    /**
     * Records foreground package transitions so Immediately / 30s / 1m re-lock timers work accurately.
     */
    fun onForegroundPackageChanged(newPackage: String) {
        val now = SystemClock.elapsedRealtime()
        unlockedPackages.forEach { (pkg, entry) ->
            if (pkg == newPackage) {
                entry.lastSeenForegroundMs = now
                entry.leftForegroundAtMs = null
            } else if (entry.leftForegroundAtMs == null) {
                entry.leftForegroundAtMs = now
            }
        }
    }

    fun isTemporarilyUnlocked(packageName: String, timer: RelockTimer): Boolean {
        val entry = unlockedPackages[packageName] ?: return false
        if (timer == RelockTimer.SCREEN_OFF) return true

        val leftAt = entry.leftForegroundAtMs ?: return true
        val elapsedAway = SystemClock.elapsedRealtime() - leftAt
        return if (timer == RelockTimer.IMMEDIATELY || elapsedAway >= timer.timeoutMs) {
            unlockedPackages.remove(packageName)
            false
        } else {
            // Returning within grace window keeps session open
            entry.leftForegroundAtMs = null
            entry.lastSeenForegroundMs = SystemClock.elapsedRealtime()
            true
        }
    }

    fun revokePackage(packageName: String) {
        unlockedPackages.remove(packageName)
    }

    fun clearAllSessions() {
        unlockedPackages.clear()
    }
}

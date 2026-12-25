package com.example.data

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.Immutable

@Immutable
enum class PerformanceMode(val key: String, val label: String) {
    AUTO("auto", "Auto (Best)"),
    LITE("lite", "Lite (Max Speed)"),
    ULTRA("ultra", "Ultra (Full Effects)");

    companion object {
        fun fromKey(key: String?): PerformanceMode =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

@Immutable
data class HardwareProfile(
    val totalRamGb: Int = 4,
    val isLowRamDevice: Boolean = true,
    val effectiveUltra: Boolean = false,
) {
    val autoModeLabel: String
        get() = if (isLowRamDevice) "Auto-Lite" else "Auto-Ultra"

    val detectedSummary: String
        get() = "Detected: ${totalRamGb}GB ($autoModeLabel)"

    val iconCacheCapMb: Int
        get() = if (effectiveUltra) 32 else 16
}

object HardwareProfileDetector {
    private const val ULTRA_RAM_THRESHOLD_BYTES = 5_400_000_000L // ~5.4GB (6GB+ devices report >= 5.5GB)

    @Volatile
    private var cachedTotalBytes: Long = -1L

    fun detect(context: Context, mode: PerformanceMode = PerformanceMode.AUTO): HardwareProfile {
        val totalBytes = readTotalRamBytes(context)
        val totalGb = ((totalBytes + 536_870_912L) / 1_073_741_824L).toInt().coerceAtLeast(2)
        val isLowRam = totalBytes < ULTRA_RAM_THRESHOLD_BYTES
        val effectiveUltra = when (mode) {
            PerformanceMode.AUTO -> !isLowRam
            PerformanceMode.LITE -> false
            PerformanceMode.ULTRA -> true
        }
        return HardwareProfile(
            totalRamGb = totalGb,
            isLowRamDevice = isLowRam,
            effectiveUltra = effectiveUltra,
        )
    }

    private fun readTotalRamBytes(context: Context): Long {
        if (cachedTotalBytes > 0L) return cachedTotalBytes
        val am = context.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo()
        val mem = if (am != null) {
            am.getMemoryInfo(info)
            info.totalMem
        } else {
            4L * 1_073_741_824L
        }
        cachedTotalBytes = mem
        return mem
    }
}

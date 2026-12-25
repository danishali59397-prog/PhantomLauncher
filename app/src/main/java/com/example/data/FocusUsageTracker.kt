package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tiny JSON daily app usage tracker for Focus Shield (zero Room/database overhead).
 * Automatically resets counts whenever the calendar day changes.
 */
class FocusUsageTracker(private val context: Context) {

    private val file: File by lazy { File(context.filesDir, "focus_usage.json") }
    private var currentDateKey: String = todayKey()
    private val usageSeconds = mutableMapOf<String, Int>()

    private val _usageMinutesFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    val usageMinutesFlow: StateFlow<Map<String, Int>> = _usageMinutesFlow.asStateFlow()

    @Synchronized
    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun loadToday() = withContext(Dispatchers.IO) {
        synchronized(this@FocusUsageTracker) {
            val today = todayKey()
            currentDateKey = today
            usageSeconds.clear()
            if (file.exists()) {
                runCatching {
                    val root = JSONObject(file.readText(Charsets.UTF_8))
                    if (root.optString("date") == today) {
                        val mapObj = root.optJSONObject("sec")
                        mapObj?.keys()?.forEach { pkg ->
                            val sec = mapObj.optInt(pkg, 0)
                            if (sec > 0) usageSeconds[pkg] = sec
                        }
                    }
                }
            }
            publishMinutesLocked()
        }
    }

    suspend fun addSeconds(packageName: String, seconds: Int): Int = withContext(Dispatchers.IO) {
        synchronized(this@FocusUsageTracker) {
            val today = todayKey()
            if (today != currentDateKey) {
                currentDateKey = today
                usageSeconds.clear()
            }
            val nextSec = (usageSeconds[packageName] ?: 0) + seconds.coerceAtLeast(0)
            usageSeconds[packageName] = nextSec
            persistLocked()
            publishMinutesLocked()
            nextSec / 60
        }
    }

    fun getMinutesToday(packageName: String): Int {
        synchronized(this) {
            if (todayKey() != currentDateKey) return 0
            return (usageSeconds[packageName] ?: 0) / 60
        }
    }

    suspend fun resetToday() = withContext(Dispatchers.IO) {
        synchronized(this@FocusUsageTracker) {
            currentDateKey = todayKey()
            usageSeconds.clear()
            runCatching { file.delete() }
            publishMinutesLocked()
        }
    }

    private fun publishMinutesLocked() {
        _usageMinutesFlow.value = usageSeconds.mapValues { it.value / 60 }
    }

    private fun persistLocked() {
        runCatching {
            val secObj = JSONObject()
            usageSeconds.forEach { (k, v) -> secObj.put(k, v) }
            val root = JSONObject().apply {
                put("date", currentDateKey)
                put("sec", secObj)
            }
            file.writeText(root.toString(), Charsets.UTF_8)
        }
    }
}

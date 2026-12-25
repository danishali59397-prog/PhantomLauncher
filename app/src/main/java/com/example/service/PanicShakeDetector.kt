package com.example.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.example.data.PanicSensitivity
import kotlin.math.sqrt

/**
 * Zero-drain Panic Shake + Face-Down Flip-to-Lock detector sharing ONE accelerometer listener.
 * Registered strictly while screen is ON via ACTION_SCREEN_ON / ACTION_SCREEN_OFF.
 */
class PanicShakeDetector(
    context: Context,
    private val onPanicTrigger: () -> Unit,
) : SensorEventListener {

    companion object {
        private const val TRIGGER_COOLDOWN_MS = 2000L
        private const val DOUBLE_PULSE_WINDOW_MS = 650L
        private const val FLIP_FACE_UP_Z = 6.0f
        private const val FLIP_FACE_DOWN_Z = -8.0f
        private const val FLIP_HOLD_DURATION_MS = 500L
    }

    private val sensorManager: SensorManager? =
        context.getSystemService(SensorManager::class.java)
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proximitySensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private var isRegistered = false
    private var isNearPocket = false
    private var lastPulseMs = 0L
    private var lastTriggerMs = 0L
    private var pulseCount = 0

    // Face-up -> stable face-down state machine
    private var wasFaceUp = false
    private var faceDownSinceMs = 0L

    @Volatile
    var shakeEnabled: Boolean = false

    @Volatile
    var flipToLockEnabled: Boolean = false

    @Volatile
    var sensitivity: PanicSensitivity = PanicSensitivity.MEDIUM

    fun start() {
        if (isRegistered || sensorManager == null || accelerometer == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        proximitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        isRegistered = true
        pulseCount = 0
        isNearPocket = false
        wasFaceUp = false
        faceDownSinceMs = 0L
    }

    fun stop() {
        if (!isRegistered || sensorManager == null) return
        sensorManager.unregisterListener(this)
        isRegistered = false
        pulseCount = 0
        wasFaceUp = false
        faceDownSinceMs = 0L
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                val maxRange = proximitySensor?.maximumRange ?: 5f
                isNearPocket = event.values[0] < minOf(maxRange, 4f)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastTriggerMs < TRIGGER_COOLDOWN_MS) return

                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                // 1. Face-Down Flip-to-Lock (reuses same accelerometer feed — zero extra drain)
                if (flipToLockEnabled) {
                    if (z > FLIP_FACE_UP_Z) {
                        wasFaceUp = true
                        faceDownSinceMs = 0L
                    } else if (wasFaceUp && z < FLIP_FACE_DOWN_Z) {
                        if (faceDownSinceMs == 0L) {
                            faceDownSinceMs = now
                        } else if (now - faceDownSinceMs >= FLIP_HOLD_DURATION_MS) {
                            wasFaceUp = false
                            faceDownSinceMs = 0L
                            lastTriggerMs = now
                            onPanicTrigger()
                            return
                        }
                    } else if (z > -5.5f) {
                        faceDownSinceMs = 0L
                    }
                }

                // 2. Pocket-Proof Shake-to-Lock
                if (shakeEnabled) {
                    if (isNearPocket) {
                        pulseCount = 0
                        return
                    }
                    val gx = x / SensorManager.GRAVITY_EARTH
                    val gy = y / SensorManager.GRAVITY_EARTH
                    val gz = z / SensorManager.GRAVITY_EARTH
                    val gForce = sqrt(gx * gx + gy * gy + gz * gz)

                    if (gForce > sensitivity.gThreshold) {
                        if (now - lastPulseMs <= DOUBLE_PULSE_WINDOW_MS) {
                            pulseCount++
                        } else {
                            pulseCount = 1
                        }
                        lastPulseMs = now

                        if (pulseCount >= 2) {
                            pulseCount = 0
                            lastTriggerMs = now
                            onPanicTrigger()
                        }
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

package com.example.service

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.provider.Settings
import android.view.WindowManager

sealed class FreeformLaunchResult {
    data object Launched : FreeformLaunchResult()
    data class Failed(val reason: String) : FreeformLaunchResult()
}

/**
 * Launches apps inside Android's REAL native Freeform / Floating Window mode
 * (zero fake TYPE_APPLICATION_OVERLAY bubbles, zero background services).
 *
 * IMPORTANT: Never blocks launch on fragile Settings.Global pre-checks because
 * Android 12–16 / Pixel / OEM builds frequently report `enable_freeform_support = 0`
 * even when Developer Options toggles are ON and rebooted. Always attempts the real
 * launch first and only reports Failed if the OS actually throws or rejects it.
 */
object FreeformLauncher {

    private const val WINDOWING_MODE_FREEFORM = 5

    /**
     * Informational-only check for Control Center UI (never used to block launches).
     */
    fun isFreeformFlagDetected(context: Context): Boolean {
        val globalEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
        val hasFeature = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        }.getOrDefault(false)
        return globalEnabled || hasFeature
    }

    /**
     * Always attempts to launch the target package in a real floating Android freeform window.
     * Uses FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_LAUNCH_ADJACENT, centered setLaunchBounds,
     * and ActivityOptions.setLaunchWindowingMode(WINDOWING_MODE_FREEFORM) via reflection.
     */
    fun launchInFreeformWindow(context: Context, packageName: String): FreeformLaunchResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return FreeformLaunchResult.Failed("This app cannot be opened directly")

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT,
        )

        val bounds = computeCenteredPopupBounds(context)
        val options = ActivityOptions.makeBasic()
        runCatching { options.setLaunchBounds(bounds) }
        applyFreeformWindowingMode(options)

        val bundle = runCatching { options.toBundle() }.getOrNull()

        return runCatching {
            if (bundle != null) {
                context.startActivity(launchIntent, bundle)
            } else {
                context.startActivity(launchIntent)
            }
            FreeformLaunchResult.Launched
        }.getOrElse { firstErr ->
            // Clean retry without bounds bundle in case a strict OEM rejects the extras
            runCatching {
                val fallbackIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                    ?: return@getOrElse FreeformLaunchResult.Failed(
                        firstErr.message ?: "System blocked floating window",
                    )
                fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                val simpleOpts = ActivityOptions.makeBasic()
                applyFreeformWindowingMode(simpleOpts)
                context.startActivity(fallbackIntent, simpleOpts.toBundle())
                FreeformLaunchResult.Launched
            }.getOrElse { secondErr ->
                FreeformLaunchResult.Failed(
                    secondErr.message ?: firstErr.message ?: "System blocked floating window",
                )
            }
        }
    }

    /**
     * Fallback direct launch used by the dialog's "Try Launch Anyway" action.
     */
    fun launchAnyway(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        return runCatching {
            val options = ActivityOptions.makeBasic()
            runCatching { options.setLaunchBounds(computeCenteredPopupBounds(context)) }
            applyFreeformWindowingMode(options)
            context.startActivity(launchIntent, options.toBundle())
            true
        }.getOrElse {
            runCatching {
                val plain = context.packageManager.getLaunchIntentForPackage(packageName) ?: return@getOrElse false
                plain.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(plain)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * Opens Android Developer Options so the user can toggle Freeform Windows in one tap.
     */
    fun openDeveloperOptions(context: Context) {
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(devIntent)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    private fun applyFreeformWindowingMode(options: ActivityOptions) {
        runCatching {
            val method = ActivityOptions::class.java.getMethod(
                "setLaunchWindowingMode",
                Int::class.javaPrimitiveType,
            )
            method.invoke(options, WINDOWING_MODE_FREEFORM)
        }
    }

    private fun computeCenteredPopupBounds(context: Context): Rect {
        val (screenW, screenH) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(WindowManager::class.java)
            val rect = wm?.currentWindowMetrics?.bounds
            if (rect != null && rect.width() > 0 && rect.height() > 0) {
                rect.width() to rect.height()
            } else {
                val dm = context.resources.displayMetrics
                dm.widthPixels to dm.heightPixels
            }
        } else {
            val dm = context.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }

        val w = (screenW * 0.80f).toInt().coerceAtLeast(320)
        val h = (screenH * 0.62f).toInt().coerceAtLeast(420)
        val left = ((screenW - w) / 2).coerceAtLeast(0)
        val top = ((screenH - h) / 2).coerceAtLeast(0)
        return Rect(left, top, left + w, top + h)
    }
}

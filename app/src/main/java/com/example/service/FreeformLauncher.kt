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
    data object DeveloperOptionsRequired : FreeformLaunchResult()
    data class Failed(val reason: String) : FreeformLaunchResult()
}

/**
 * Launches apps inside Android's REAL native Freeform / Floating Window mode
 * (zero fake TYPE_APPLICATION_OVERLAY bubbles, zero background services).
 *
 * Uses ActivityOptions.setLaunchWindowingMode(WINDOWING_MODE_FREEFORM = 5) via reflection
 * plus centered setLaunchBounds(Rect). Falls back cleanly by prompting the user to open
 * Developer Options if the OS blocks freeform windows.
 */
object FreeformLauncher {

    private const val WINDOWING_MODE_FREEFORM = 5

    /**
     * Checks whether the device has native freeform windows enabled or supported.
     */
    fun isFreeformEnabled(context: Context): Boolean {
        val globalEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
        val hasFeature = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        }.getOrDefault(false)
        return globalEnabled || hasFeature
    }

    /**
     * Checks whether "Force activities to be resizable" is enabled in Developer Options.
     */
    fun isForceResizableEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, "force_resizable_activities", 0) == 1
        }.getOrDefault(false)
    }

    /**
     * Launches the target package in a neat centered floating Android freeform window.
     */
    fun launchInFreeformWindow(context: Context, packageName: String): FreeformLaunchResult {
        if (!isFreeformEnabled(context)) {
            return FreeformLaunchResult.DeveloperOptionsRequired
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return FreeformLaunchResult.Failed("This app cannot be opened directly")

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT,
        )

        val bounds = computeCenteredPopupBounds(context)
        val options = ActivityOptions.makeBasic()
        options.setLaunchBounds(bounds)

        val reflectedOk = runCatching {
            val method = ActivityOptions::class.java.getMethod(
                "setLaunchWindowingMode",
                Int::class.javaPrimitiveType,
            )
            method.invoke(options, WINDOWING_MODE_FREEFORM)
            true
        }.getOrDefault(false)

        if (!reflectedOk) {
            return FreeformLaunchResult.DeveloperOptionsRequired
        }

        return runCatching {
            context.startActivity(launchIntent, options.toBundle())
            FreeformLaunchResult.Launched
        }.getOrElse { err ->
            FreeformLaunchResult.Failed(err.message ?: "System blocked floating window")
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
        val h = (screenH * 0.60f).toInt().coerceAtLeast(420)
        val left = ((screenW - w) / 2).coerceAtLeast(0)
        val top = ((screenH - h) / 2).coerceAtLeast(0)
        return Rect(left, top, left + w, top + h)
    }
}

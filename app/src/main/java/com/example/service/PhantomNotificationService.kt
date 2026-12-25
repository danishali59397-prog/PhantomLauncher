package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.PhantomApp
import com.example.R
import com.example.data.NotificationCloakMode
import com.example.data.StoredLauncherData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Lightweight Notification Cloaker.
 * Silently hides notifications from Hidden apps, Locked apps (when locked), or
 * Guest-Shielded apps (while Guest Shield is active), saving them inside the
 * encrypted Vault Alerts inbox.
 */
class PhantomNotificationService : NotificationListenerService() {

    companion object {
        private const val DECOY_CHANNEL_ID = "phantom_bg_sync"
        private const val DECOY_NOTIFICATION_ID = 7701
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var latestConfig: StoredLauncherData = StoredLauncherData()

    override fun onCreate() {
        super.onCreate()
        val app = applicationContext as? PhantomApp ?: return
        ensureDecoyChannel()
        scope.launch {
            app.container.preferencesRepository.dataFlow.collectLatest { config ->
                latestConfig = config
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (!sbn.isClearable || sbn.isOngoing) return

        val config = latestConfig
        if (!config.notificationCloakEnabled) return

        val app = applicationContext as? PhantomApp ?: return
        val isHidden = pkg in config.hiddenPackages
        val isLockedNow = pkg in config.lockedPackages &&
            !app.container.unlockSessions.isTemporarilyUnlocked(pkg, config.relockTimer)
        val isGuestHidden = config.guestShieldActive && pkg in config.guestShieldPackages

        if (!isHidden && !isLockedNow && !isGuestHidden) return

        val extras = sbn.notification?.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        // Silently remove real notification from shade
        runCatching { cancelNotification(sbn.key) }

        val label = config.customOverrides[pkg]?.customName?.takeIf { it.isNotBlank() }
            ?: runCatching {
                val ai = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)

        scope.launch {
            app.container.vaultAlertsRepository.addAlert(
                packageName = pkg,
                appName = label,
                title = title,
                text = text,
            )
        }

        if (config.notificationCloakMode == NotificationCloakMode.DECOY) {
            postDiscreetDecoyNotification()
        }
    }

    private fun ensureDecoyChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                DECOY_CHANNEL_ID,
                "System Sync",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
                description = "Background service status"
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun postDiscreetDecoyNotification() {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val notification = NotificationCompat.Builder(this, DECOY_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_phantom_sync)
                .setContentTitle("System Service")
                .setContentText("Background sync complete")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
            nm.notify(DECOY_NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

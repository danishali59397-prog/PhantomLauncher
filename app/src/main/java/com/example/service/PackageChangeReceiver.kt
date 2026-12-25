package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PhantomApp

/**
 * Silently syncs app install/uninstall/update changes and invalidates cached WebP icons.
 */
class PackageChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_PACKAGE_ADDED ||
            action == Intent.ACTION_PACKAGE_REMOVED ||
            action == Intent.ACTION_PACKAGE_REPLACED
        ) {
            val pkg = intent.data?.schemeSpecificPart
            val app = context.applicationContext as? PhantomApp ?: return
            app.container.appRepository.notifyPackageChanged(pkg)
        }
    }
}

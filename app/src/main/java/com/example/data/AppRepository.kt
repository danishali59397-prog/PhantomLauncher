package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Indexes launchable apps purely on Dispatchers.IO and warms the WebP icon cache silently.
 */
data class RawAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
)

class AppRepository(
    private val context: Context,
    private val iconCache: IconCacheManager,
) {
    private val _rawApps = MutableStateFlow<List<RawAppInfo>>(emptyList())
    val rawApps: StateFlow<List<RawAppInfo>> = _rawApps.asStateFlow()

    private val _refreshTrigger = MutableStateFlow(0L)
    val refreshTrigger: StateFlow<Long> = _refreshTrigger.asStateFlow()

    suspend fun indexInstalledApps(): List<RawAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val selfPkg = context.packageName

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = HashSet<String>(resolveInfos.size)
        val indexed = buildList(resolveInfos.size) {
            for (ri in resolveInfos) {
                val ai = ri.activityInfo ?: continue
                val pkg = ai.packageName ?: continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString().trim() }
                    .getOrDefault(pkg)
                    .ifBlank { pkg }
                add(
                    RawAppInfo(
                        packageName = pkg,
                        activityName = ai.name ?: "",
                        label = label,
                    ),
                )
            }
            if (seen.add(selfPkg)) {
                val selfLabel = runCatching {
                    val appInfo = pm.getApplicationInfo(selfPkg, 0)
                    pm.getApplicationLabel(appInfo).toString().trim()
                }.getOrDefault("PhantomLauncher").ifBlank { "PhantomLauncher" }
                add(
                    RawAppInfo(
                        packageName = selfPkg,
                        activityName = "com.example.MainActivity",
                        label = selfLabel,
                    ),
                )
            }
        }.sortedBy { it.label.lowercase() }

        _rawApps.value = indexed
        indexed
    }

    suspend fun warmInitialIcons(apps: List<RawAppInfo>, limit: Int = 24) =
        withContext(Dispatchers.IO) {
            apps.take(limit).forEach { app ->
                iconCache.loadIcon(app.packageName, null)
            }
        }

    fun notifyPackageChanged(packageName: String?) {
        if (!packageName.isNullOrBlank()) {
            iconCache.evictPackage(packageName)
        }
        _refreshTrigger.value = System.currentTimeMillis()
    }

    fun launchApp(packageName: String): Boolean {
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun requestUninstall(packageName: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

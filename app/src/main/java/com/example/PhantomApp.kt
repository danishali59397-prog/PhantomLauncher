package com.example

import android.app.Application
import com.example.data.AppRepository
import com.example.data.ClipboardGuard
import com.example.data.FocusUsageTracker
import com.example.data.IconCacheManager
import com.example.data.NotesVaultRepository
import com.example.data.PreferencesRepository
import com.example.data.UnlockSessionManager
import com.example.data.VaultAlertsRepository

class PhantomApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) {
            container.iconCache.clearMemory()
        }
    }
}

class AppContainer(app: Application) {
    val iconCache: IconCacheManager by lazy { IconCacheManager(app) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(app) }
    val notesVaultRepository: NotesVaultRepository by lazy { NotesVaultRepository(app) }
    val vaultAlertsRepository: VaultAlertsRepository by lazy { VaultAlertsRepository(app) }
    val focusUsageTracker: FocusUsageTracker by lazy { FocusUsageTracker(app) }
    val clipboardGuard: ClipboardGuard by lazy { ClipboardGuard(app) }
    val appRepository: AppRepository by lazy { AppRepository(app, iconCache) }
    val unlockSessions: UnlockSessionManager by lazy { UnlockSessionManager() }
}

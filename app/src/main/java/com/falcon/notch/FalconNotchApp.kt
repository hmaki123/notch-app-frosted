package com.falcon.notch

import android.app.Application
import com.falcon.notch.data.PocketRepository
import com.falcon.notch.data.SettingsRepository
import com.falcon.notch.services.BankGuard
import com.falcon.notch.services.NotchKeepAliveHelper
import com.falcon.notch.state.IslandStateEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class FalconNotchApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var pocketRepository: PocketRepository
        private set
    lateinit var stateEngine: IslandStateEngine
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settingsRepository = SettingsRepository(this)
        appScope.launch {
            runCatching { settingsRepository.applyOneTimeCameraMorphMigrationIfNeeded() }
            runCatching { settingsRepository.applyOneTimeFrostedGlassMigrationIfNeeded() }
        }
        pocketRepository = PocketRepository(this)
        stateEngine = IslandStateEngine(settingsRepository, appScope)
        BankGuard.start(this, appScope)
        appScope.launch {
            stateEngine.settings
                .map { it.masterEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        NotchKeepAliveHelper.ensureRunningIfEligible(this@FalconNotchApp)
                    } else {
                        NotchKeepAliveHelper.stopAll(this@FalconNotchApp)
                    }
                }
        }
    }

    companion object {
        lateinit var instance: FalconNotchApp
            private set
    }
}

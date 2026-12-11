package com.shoucaimiao.app

import android.app.Application
import com.shoucaimiao.app.data.local.AppDatabase
import com.shoucaimiao.app.data.preferences.SettingsDataStore
import com.shoucaimiao.app.data.remote.ExchangeRateService
import com.shoucaimiao.app.data.repository.SubscriptionRepositoryImpl
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import com.shoucaimiao.app.notification.DailyFallbackWorker
import com.shoucaimiao.app.notification.HyperOsBadgeManager
import com.shoucaimiao.app.notification.NotificationChannelHelper
import com.shoucaimiao.app.notification.ReminderCoordinator
import com.shoucaimiao.app.notification.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(val appContext: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val exchangeRateService: ExchangeRateService by lazy { ExchangeRateService(settingsDataStore) }
    val repository: SubscriptionRepository by lazy {
        SubscriptionRepositoryImpl(database.subscriptionDao())
    }
    val badgeManager: HyperOsBadgeManager by lazy { HyperOsBadgeManager(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }
    val reminderCoordinator: ReminderCoordinator by lazy {
        ReminderCoordinator(
            repository = repository,
            settingsDataStore = settingsDataStore,
            badgeManager = badgeManager,
            scheduler = reminderScheduler
        )
    }
}

class ShoucaimiaoApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannelHelper.ensureChannelsCreated(this, AppLanguage.SYSTEM.resolveEffective())
        appScope.launch {
            val lang = container.settingsDataStore.getSettingsOnce().resolvedLanguage()
            NotificationChannelHelper.ensureChannelsCreated(this@ShoucaimiaoApp, lang)
        }
        DailyFallbackWorker.enqueuePeriodic(this)
    }
}

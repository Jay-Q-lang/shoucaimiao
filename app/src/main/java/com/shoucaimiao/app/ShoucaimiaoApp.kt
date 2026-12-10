package com.shoucaimiao.app

import android.app.Application
import com.shoucaimiao.app.data.local.AppDatabase
import com.shoucaimiao.app.data.preferences.SettingsDataStore
import com.shoucaimiao.app.data.remote.ExchangeRateService
import com.shoucaimiao.app.data.repository.SubscriptionRepositoryImpl
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import com.shoucaimiao.app.notification.DailyFallbackWorker
import com.shoucaimiao.app.notification.HyperOsBadgeManager
import com.shoucaimiao.app.notification.NotificationChannelHelper
import com.shoucaimiao.app.notification.ReminderCoordinator
import com.shoucaimiao.app.notification.ReminderScheduler

class AppContainer(context: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(context) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(context) }
    val exchangeRateService: ExchangeRateService by lazy { ExchangeRateService(settingsDataStore) }
    val repository: SubscriptionRepository by lazy {
        SubscriptionRepositoryImpl(database.subscriptionDao())
    }
    val badgeManager: HyperOsBadgeManager by lazy { HyperOsBadgeManager(context) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(context) }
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

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannelHelper.ensureChannelsCreated(this)
        DailyFallbackWorker.enqueuePeriodic(this)
    }
}

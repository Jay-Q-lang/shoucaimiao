package com.shoucaimiao.app

import android.app.Application
import androidx.room.withTransaction
import com.shoucaimiao.app.data.local.AppDatabase
import com.shoucaimiao.app.data.local.VaultDatabase
import com.shoucaimiao.app.data.preferences.SettingsDataStore
import com.shoucaimiao.app.data.remote.ExchangeRateService
import com.shoucaimiao.app.data.repository.PaymentRecordRepositoryImpl
import com.shoucaimiao.app.data.repository.SubscriptionRepositoryImpl
import com.shoucaimiao.app.data.vault.VaultBlobStore
import com.shoucaimiao.app.data.vault.VaultMetaDataStore
import com.shoucaimiao.app.data.vault.VaultRepository
import com.shoucaimiao.app.data.vault.VaultSessionManager
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.repository.PaymentRecordRepository
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import com.shoucaimiao.app.notification.DailyFallbackWorker
import com.shoucaimiao.app.notification.HyperOsBadgeManager
import com.shoucaimiao.app.notification.NotificationChannelHelper
import com.shoucaimiao.app.notification.ReminderCoordinator
import com.shoucaimiao.app.notification.ReminderScheduler
import com.shoucaimiao.app.ui.vault.SensitiveClipboardHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(val appContext: Application) {
    private val containerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val vaultDatabase: VaultDatabase by lazy { VaultDatabase.getInstance(appContext) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val vaultMetaDataStore: VaultMetaDataStore by lazy { VaultMetaDataStore(appContext) }
    val vaultBlobStore: VaultBlobStore by lazy {
        VaultBlobStore(filesDir = appContext.filesDir, cacheDir = appContext.cacheDir)
    }
    val vaultSessionManager: VaultSessionManager by lazy {
        VaultSessionManager(onShredTempFiles = { vaultBlobStore.shredAllTempDirs() })
    }
    val vaultRepository: VaultRepository by lazy {
        VaultRepository(vaultDatabase.vaultMemoDao())
    }
    val sensitiveClipboard: SensitiveClipboardHelper by lazy {
        SensitiveClipboardHelper(appContext, containerScope)
    }
    val exchangeRateService: ExchangeRateService by lazy { ExchangeRateService(settingsDataStore) }
    val repository: SubscriptionRepository by lazy {
        SubscriptionRepositoryImpl(database.subscriptionDao())
    }
    val paymentRepository: PaymentRecordRepository by lazy {
        PaymentRecordRepositoryImpl(database.paymentRecordDao())
    }
    suspend fun <T> runAppDbTransaction(block: suspend () -> T): T =
        database.withTransaction(block)
    val badgeManager: HyperOsBadgeManager by lazy { HyperOsBadgeManager(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }
    val reminderCoordinator: ReminderCoordinator by lazy {
        ReminderCoordinator(
            repository = repository,
            paymentRepository = paymentRepository,
            settingsProvider = settingsDataStore,
            badgePort = badgeManager,
            schedulePort = reminderScheduler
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
            container.vaultBlobStore.shredAllTempDirs()
            val lang = container.settingsDataStore.getSettingsOnce().resolvedLanguage()
            NotificationChannelHelper.ensureChannelsCreated(this@ShoucaimiaoApp, lang)
        }
        DailyFallbackWorker.enqueuePeriodic(this)
    }
}

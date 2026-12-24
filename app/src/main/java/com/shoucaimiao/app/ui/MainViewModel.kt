package com.shoucaimiao.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shoucaimiao.app.AppContainer
import com.shoucaimiao.app.data.backup.BackupImportBundle
import com.shoucaimiao.app.data.backup.BackupManager
import com.shoucaimiao.app.data.preferences.AppSettings
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.logic.StatsCalculator
import com.shoucaimiao.app.domain.logic.SubscriptionStats
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.notification.NotificationChannelHelper
import com.shoucaimiao.app.ui.i18n.AppStrings
import com.shoucaimiao.app.ui.i18n.appStringsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

data class MainUiState(
    val isLoading: Boolean = true,
    val isRefreshingRates: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val allSubscriptions: List<Subscription> = emptyList(),
    val pendingSubscriptions: List<Subscription> = emptyList(),
    val pendingConfirmSubscriptions: List<Subscription> = emptyList(),
    val pendingTotalYuan: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
    val stats: SubscriptionStats = StatsCalculator.calculate(emptyList(), LocalDate.now()),
    val settings: AppSettings = AppSettings()
)

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val refreshingRatesFlow = MutableStateFlow(false)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val uiState: StateFlow<MainUiState> = combine(
        container.repository.observeAll(),
        container.settingsDataStore.settingsFlow,
        todayFlow,
        refreshingRatesFlow
    ) { subs, settings, today, isRefreshingRates ->
        val rateTable = settings.exchangeRateTable
        val pending = subs
            .filter { DueWindowEvaluator.isPending(it, today) }
            .sortedWith(
                compareBy<Subscription> { DueWindowEvaluator.daysUntilDue(it, today) }
                    .thenByDescending { rateTable.convertCentsToCnyExact(it.priceCents, it.currency) }
            )

        val pendingConfirm = subs.filter {
            it.status == SubscriptionStatus.ACTIVE && it.pendingConfirm
        }

        val pendingTotalYuan = pending
            .fold(BigDecimal.ZERO) { acc, sub ->
                acc.add(rateTable.convertCentsToCnyExact(sub.priceCents, sub.currency))
            }
            .setScale(2, RoundingMode.HALF_UP)

        MainUiState(
            isLoading = false,
            isRefreshingRates = isRefreshingRates,
            today = today,
            allSubscriptions = subs,
            pendingSubscriptions = pending,
            pendingConfirmSubscriptions = pendingConfirm,
            pendingTotalYuan = pendingTotalYuan,
            stats = StatsCalculator.calculate(subs, today, rateTable),
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    private fun currentStrings(): AppStrings =
        appStringsFor(uiState.value.settings.resolvedLanguage())

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    /**
     * 每次打开 App / 回到前台时调用：刷新当前日期，核对过期自动顺延并补发应发通知。
     */
    fun refreshAndReconcile() {
        todayFlow.value = LocalDate.now()
        viewModelScope.launch {
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            val updated = container.exchangeRateService.refreshIfStale()
            if (updated) {
                container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            }
        }
    }

    fun refreshExchangeRatesNow() {
        if (refreshingRatesFlow.value) return
        viewModelScope.launch {
            refreshingRatesFlow.value = true
            try {
                val result = container.exchangeRateService.refreshNow()
                val strings = currentStrings()
                result.onSuccess { table ->
                    container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
                    val hkd = table.rateToCny("HKD").setScale(4, RoundingMode.HALF_UP).toPlainString()
                    val usd = table.rateToCny("USD").setScale(4, RoundingMode.HALF_UP).toPlainString()
                    _toastMessage.value = strings.toastRatesUpdated(hkd, usd)
                }.onFailure {
                    _toastMessage.value = strings.toastRatesFailed
                }
            } finally {
                refreshingRatesFlow.value = false
            }
        }
    }

    fun saveSubscription(subscription: Subscription, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val now = Instant.now()
            val normalizedSub = subscription.copy(
                category = Subscription.normalizeCategory(subscription.category)
            )
            val toSave = if (normalizedSub.id == 0L) {
                normalizedSub.copy(createdAt = now, updatedAt = now)
            } else {
                normalizedSub.copy(updatedAt = now)
            }
            container.repository.upsert(toSave)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = currentStrings().toastSaved(toSave.name)
            onSaved()
        }
    }

    fun deleteSubscription(subscription: Subscription, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            container.repository.deleteById(subscription.id)
            container.badgeManager.cancelSubscriptionNotification(subscription.id)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = currentStrings().toastDeleted(subscription.name)
            onDeleted()
        }
    }

    fun markRenewed(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.markRenewed(subscriptionId)
            _toastMessage.value = currentStrings().toastMarkedRenewed
        }
    }

    fun markCancelled(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.markCancelled(subscriptionId)
            _toastMessage.value = currentStrings().toastMarkedCancelled
        }
    }

    fun reactivateSubscription(subscription: Subscription) {
        viewModelScope.launch {
            container.repository.upsert(
                subscription.copy(
                    status = SubscriptionStatus.ACTIVE,
                    updatedAt = Instant.now()
                )
            )
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = currentStrings().toastReactivated(subscription.name)
        }
    }

    fun snooze(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.snooze(subscriptionId)
            _toastMessage.value = currentStrings().toastSnoozed
        }
    }

    fun confirmAutoRenewalChecked(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.confirmAutoRenewalChecked(subscriptionId)
            _toastMessage.value = currentStrings().toastConfirmedCharge
        }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            container.settingsDataStore.updateReminderTime(hour, minute)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            val timeStr = "%02d:%02d".format(hour, minute)
            _toastMessage.value = currentStrings().toastReminderTimeUpdated(timeStr)
        }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setDailySummaryEnabled(enabled)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            container.settingsDataStore.setThemeMode(mode)
        }
    }

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch {
            container.settingsDataStore.setThemePalette(palette)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.settingsDataStore.setAppLanguage(language)
            val resolved = language.resolveEffective()
            NotificationChannelHelper.ensureChannelsCreated(container.appContext, resolved)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
        }
    }

    fun setAutostartConfirmed(confirmed: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setAutostartConfirmed(confirmed)
        }
    }

    fun setBadgeConfirmed(confirmed: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setBadgeConfirmed(confirmed)
        }
    }

    fun setRecentTaskLockConfirmed(confirmed: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setRecentTaskLockConfirmed(confirmed)
        }
    }

    fun setVaultGraceTimeoutSeconds(seconds: Int) {
        viewModelScope.launch {
            container.settingsDataStore.setVaultGraceTimeoutSeconds(seconds)
        }
    }

    fun sendTestNotification() {
        val resolvedLang = uiState.value.settings.resolvedLanguage()
        val strings = appStringsFor(resolvedLang)
        val ok = container.badgeManager.sendTestNotification(resolvedLang)
        _toastMessage.value = if (ok) {
            strings.toastTestNotifSent
        } else {
            strings.toastTestNotifBlocked
        }
    }

    suspend fun exportJsonBackupString(): String {
        val subs = container.repository.getAllOnce()
        val payments = container.paymentRepository.getAllOnce()
        return BackupManager.exportToJson(subs, payments)
    }

    fun replaceOrMergeImportedBackup(
        bundle: BackupImportBundle,
        overwriteAll: Boolean
    ) {
        viewModelScope.launch {
            val normalizedSubs = bundle.subscriptions.map { (_, sub) ->
                sub.copy(
                    id = 0L,
                    category = Subscription.normalizeCategory(sub.category)
                )
            }
            val exportKeyToNewSubId = LinkedHashMap<Int, Long>()
            if (overwriteAll) {
                val insertedIds = container.repository.replaceAllAndReturnIds(normalizedSubs)
                bundle.subscriptions.forEachIndexed { idx, (exportKey, _) ->
                    insertedIds.getOrNull(idx)?.let { newId ->
                        exportKeyToNewSubId[exportKey] = newId
                    }
                }
                if (bundle.hasPaymentsSection) {
                    val remappedPayments = bundle.payments.map { imp ->
                        imp.record.copy(
                            id = 0L,
                            subscriptionId = imp.subscriptionExportKey?.let { exportKeyToNewSubId[it] },
                            category = Subscription.normalizeCategory(imp.record.category)
                        )
                    }
                    container.paymentRepository.replaceAll(remappedPayments)
                }
            } else {
                bundle.subscriptions.forEachIndexed { idx, (exportKey, _) ->
                    val insertedId = container.repository.upsert(normalizedSubs[idx])
                    exportKeyToNewSubId[exportKey] = insertedId
                }
                if (bundle.payments.isNotEmpty()) {
                    val seenKeys = container.paymentRepository.getAllOnce()
                        .mapTo(HashSet()) { BackupManager.dedupKeyFor(it) }
                    val newPayments = ArrayList<PaymentRecord>()
                    for (imp in bundle.payments) {
                        val candidate = imp.record.copy(
                            id = 0L,
                            subscriptionId = imp.subscriptionExportKey?.let { exportKeyToNewSubId[it] },
                            category = Subscription.normalizeCategory(imp.record.category)
                        )
                        if (seenKeys.add(BackupManager.dedupKeyFor(candidate))) {
                            newPayments.add(candidate)
                        }
                    }
                    if (newPayments.isNotEmpty()) {
                        container.paymentRepository.insertAll(newPayments)
                    }
                }
            }
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = currentStrings().toastImported(normalizedSubs.size)
        }
    }

    fun replaceOrMergeImportedSubscriptions(
        imported: List<Subscription>,
        overwriteAll: Boolean
    ) {
        val bundle = BackupImportBundle(
            schemaVersion = 2,
            hasPaymentsSection = false,
            subscriptions = imported.mapIndexed { idx, sub -> (idx + 1) to sub },
            payments = emptyList()
        )
        replaceOrMergeImportedBackup(bundle, overwriteAll)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(container) as T
                }
            }
    }
}

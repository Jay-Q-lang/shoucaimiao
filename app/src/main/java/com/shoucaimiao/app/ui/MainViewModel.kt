package com.shoucaimiao.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shoucaimiao.app.AppContainer
import com.shoucaimiao.app.data.preferences.AppSettings
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.logic.StatsCalculator
import com.shoucaimiao.app.domain.logic.SubscriptionStats
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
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

enum class HomeFilter(val label: String) {
    ACTIVE("生效中"),
    ALL("全部"),
    INACTIVE("已停用")
}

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
                result.onSuccess { table ->
                    container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
                    val hkd = table.rateToCny("HKD").setScale(4, RoundingMode.HALF_UP).toPlainString()
                    val usd = table.rateToCny("USD").setScale(4, RoundingMode.HALF_UP).toPlainString()
                    _toastMessage.value = "实时汇率已更新喵！（1 HKD≈¥$hkd，1 USD≈¥$usd）"
                }.onFailure {
                    _toastMessage.value = "当前网络无法获取最新汇率，继续使用本地缓存/参考汇率喵～"
                }
            } finally {
                refreshingRatesFlow.value = false
            }
        }
    }

    fun saveSubscription(subscription: Subscription, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val now = Instant.now()
            val toSave = if (subscription.id == 0L) {
                subscription.copy(createdAt = now, updatedAt = now)
            } else {
                subscription.copy(updatedAt = now)
            }
            container.repository.upsert(toSave)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = "已保存「${subscription.name}」喵～"
            onSaved()
        }
    }

    fun deleteSubscription(subscription: Subscription, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            container.repository.deleteById(subscription.id)
            container.badgeManager.cancelSubscriptionNotification(subscription.id)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = "已删除「${subscription.name}」"
            onDeleted()
        }
    }

    fun markRenewed(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.markRenewed(subscriptionId)
            _toastMessage.value = "已顺延到下个周期喵！"
        }
    }

    fun markCancelled(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.markCancelled(subscriptionId)
            _toastMessage.value = "已标记为取消，不再提醒喵～"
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
            _toastMessage.value = "已重新启用「${subscription.name}」喵～"
        }
    }

    fun snooze(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.snooze(subscriptionId)
            _toastMessage.value = "好的喵，稍后再提醒主人～"
        }
    }

    fun confirmAutoRenewalChecked(subscriptionId: Long) {
        viewModelScope.launch {
            container.reminderCoordinator.confirmAutoRenewalChecked(subscriptionId)
            _toastMessage.value = "已确认本期扣款喵～"
        }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            container.settingsDataStore.updateReminderTime(hour, minute)
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = "每日提醒时间已更新为 %02d:%02d 喵～".format(hour, minute)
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

    fun sendTestNotification() {
        val ok = container.badgeManager.sendTestNotification()
        _toastMessage.value = if (ok) {
            "测试通知已发送喵！可退回桌面查看角标～"
        } else {
            "通知权限未开启，请先在上方第1项授予通知权限喵！"
        }
    }

    fun replaceOrMergeImportedSubscriptions(
        imported: List<Subscription>,
        overwriteAll: Boolean
    ) {
        viewModelScope.launch {
            if (overwriteAll) {
                container.repository.replaceAll(imported.map { it.copy(id = 0L) })
            } else {
                for (item in imported) {
                    container.repository.upsert(item.copy(id = 0L))
                }
            }
            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            _toastMessage.value = "成功导入 ${imported.size} 条订阅数据喵！"
        }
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

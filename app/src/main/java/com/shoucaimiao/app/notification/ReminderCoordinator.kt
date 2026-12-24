package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.logic.BillingDateCalculator
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.logic.OverdueReconciler
import com.shoucaimiao.app.domain.logic.PaymentRecordFactory
import com.shoucaimiao.app.domain.logic.PaymentStatsCalculator
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.domain.repository.PaymentRecordRepository
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/**
 * 提醒与状态流转总协调器：
 * 统一处理「过期自动顺延对账 -> 实付历史幂等记账 -> 状态栏通知与桌面角标同步 -> 下一次精准闹钟排期」，
 * 同时供 App 内按钮与通知栏快捷操作按钮复用。所有写操作通过 Mutex 串行化防止连点重复记账。
 */
class ReminderCoordinator(
    private val repository: SubscriptionRepository,
    private val paymentRepository: PaymentRecordRepository,
    private val settingsProvider: ReminderSettingsProvider,
    private val badgePort: NotificationBadgePort,
    private val schedulePort: ReminderSchedulePort,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val monotonicNanos: () -> Long = System::nanoTime
) {
    private val actionMutex = Mutex()
    private val recentManualRenewNanos = mutableMapOf<Long, Long>()

    companion object {
        private val MANUAL_RENEW_DEBOUNCE_NANOS: Long = Duration.ofSeconds(2).toNanos()
    }

    suspend fun reconcileSyncAndSchedule(forceAlert: Boolean = false) = actionMutex.withLock {
        reconcileSyncAndScheduleLocked(forceAlert)
    }

    private suspend fun reconcileSyncAndScheduleLocked(forceAlert: Boolean) {
        val nowZdt = ZonedDateTime.now(clock)
        val nowInstant = nowZdt.toInstant()
        val today = nowZdt.toLocalDate()
        val settings = settingsProvider.getSettingsOnce()

        var allSubs = repository.getAllOnce()

        // 1. 自动续费过期未操作对账（顺延周期并标记 pendingConfirm + pendingConfirmDueDate）
        val overdueUpdates = OverdueReconciler.findOverdueUpdates(allSubs, today, nowInstant)
        val overdueIds = overdueUpdates.map { it.id }.toSet()

        // 2. 清理已到期的 snoozedUntil 标记
        val expiredSnoozeUpdates = allSubs
            .filter { sub ->
                sub.id !in overdueIds &&
                    sub.snoozedUntil != null &&
                    !sub.snoozedUntil.isAfter(nowInstant)
            }
            .map { it.copy(snoozedUntil = null, updatedAt = nowInstant) }

        val pendingDbUpdates = overdueUpdates + expiredSnoozeUpdates
        if (pendingDbUpdates.isNotEmpty()) {
            repository.updateAll(pendingDbUpdates)
            allSubs = repository.getAllOnce()
        }

        // 3. 聚合历史实付统计，同步通知栏（临期 + 待核对互斥）与桌面图标角标
        val allPayments = paymentRepository.getAllOnce()
        val spendBySubId = PaymentStatsCalculator.summarizeBySubscription(allPayments, today.year)
        badgePort.syncPendingNotifications(
            subscriptions = allSubs,
            today = today,
            now = nowInstant,
            showDailySummary = settings.dailySummaryEnabled,
            forceAlert = forceAlert,
            rateTable = settings.exchangeRateTable,
            language = settings.resolvedLanguage(),
            spendBySubId = spendBySubId
        )

        // 4. 安排下一个最近的精准闹钟唤醒点
        val nextTrigger = ReminderScheduleCalculator.nextTriggerInstant(
            subscriptions = allSubs,
            now = nowZdt,
            defaultHour = settings.reminderHour,
            defaultMinute = settings.reminderMinute
        )
        schedulePort.scheduleNextAlarm(nextTrigger)
    }

    suspend fun markRenewed(subscriptionId: Long): Boolean = actionMutex.withLock {
        val lastRenewNanos = recentManualRenewNanos[subscriptionId]
        if (lastRenewNanos != null &&
            (monotonicNanos() - lastRenewNanos) < MANUAL_RENEW_DEBOUNCE_NANOS
        ) {
            return@withLock false
        }

        val sub = repository.getById(subscriptionId) ?: return@withLock false
        val nowZdt = ZonedDateTime.now(clock)
        val today = nowZdt.toLocalDate()
        val nowInstant = nowZdt.toInstant()

        val settings = settingsProvider.getSettingsOnce()
        val record = PaymentRecordFactory.fromManualRenew(
            subscription = sub,
            today = today,
            rateTable = settings.exchangeRateTable,
            now = nowInstant
        )
        val billingDueDate = record?.billingDueDate
        val recorded = if (record != null &&
            billingDueDate != null &&
            !paymentRepository.existsAutoRecord(subscriptionId, billingDueDate)
        ) {
            paymentRepository.upsert(record)
            true
        } else {
            false
        }

        val renewed = BillingDateCalculator.markRenewed(
            subscription = sub,
            referenceToday = today,
            now = nowInstant
        )
        repository.upsert(renewed)
        badgePort.cancelSubscriptionNotification(subscriptionId)
        try {
            reconcileSyncAndScheduleLocked(forceAlert = false)
        } finally {
            recentManualRenewNanos[subscriptionId] = monotonicNanos()
        }
        recorded
    }

    suspend fun markCancelled(subscriptionId: Long) = actionMutex.withLock {
        val sub = repository.getById(subscriptionId) ?: return@withLock
        val cancelled = sub.copy(
            status = SubscriptionStatus.CANCELLED,
            pendingConfirm = false,
            pendingConfirmDueDate = null,
            snoozedUntil = null,
            updatedAt = clock.instant()
        )
        repository.upsert(cancelled)
        badgePort.cancelSubscriptionNotification(subscriptionId)
        reconcileSyncAndScheduleLocked(forceAlert = false)
    }

    suspend fun snooze(subscriptionId: Long) = actionMutex.withLock {
        val sub = repository.getById(subscriptionId) ?: return@withLock
        val settings = settingsProvider.getSettingsOnce()
        val nowZdt = ZonedDateTime.now(clock)
        val snoozedUntil = DueWindowEvaluator.computeSnoozeUntil(
            clickedAt = nowZdt,
            defaultHour = settings.reminderHour,
            defaultMinute = settings.reminderMinute
        )
        val updated = sub.copy(
            snoozedUntil = snoozedUntil,
            updatedAt = nowZdt.toInstant()
        )
        repository.upsert(updated)
        badgePort.cancelSubscriptionNotification(subscriptionId)
        reconcileSyncAndScheduleLocked(forceAlert = false)
    }

    suspend fun confirmAutoRenewalChecked(subscriptionId: Long): Boolean = actionMutex.withLock {
        val sub = repository.getById(subscriptionId) ?: return@withLock false
        if (!sub.pendingConfirm) return@withLock false

        val nowZdt = ZonedDateTime.now(clock)
        val today = nowZdt.toLocalDate()
        val nowInstant = nowZdt.toInstant()
        val settings = settingsProvider.getSettingsOnce()

        val record = PaymentRecordFactory.fromAutoConfirm(
            subscription = sub,
            today = today,
            rateTable = settings.exchangeRateTable,
            now = nowInstant
        )
        val billingDueDate = record?.billingDueDate
        val recorded = if (record != null &&
            billingDueDate != null &&
            !paymentRepository.existsAutoRecord(subscriptionId, billingDueDate)
        ) {
            paymentRepository.upsert(record)
            true
        } else {
            false
        }

        repository.upsert(
            sub.copy(
                pendingConfirm = false,
                pendingConfirmDueDate = null,
                snoozedUntil = null,
                updatedAt = nowInstant
            )
        )
        badgePort.cancelSubscriptionNotification(subscriptionId)
        reconcileSyncAndScheduleLocked(forceAlert = false)
        recorded
    }
}

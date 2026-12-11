package com.shoucaimiao.app.notification

import com.shoucaimiao.app.data.preferences.SettingsDataStore
import com.shoucaimiao.app.domain.logic.BillingDateCalculator
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.logic.OverdueReconciler
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 提醒与状态流转总协调器：
 * 统一处理「过期自动顺延对账 -> 状态栏通知与红米K80桌面角标同步 -> 下一次精准闹钟排期」，
 * 同时供 App 内按钮与通知栏快捷操作按钮复用。
 */
class ReminderCoordinator(
    private val repository: SubscriptionRepository,
    private val settingsDataStore: SettingsDataStore,
    private val badgeManager: HyperOsBadgeManager,
    private val scheduler: ReminderScheduler
) {

    suspend fun reconcileSyncAndSchedule(forceAlert: Boolean = false) {
        val zone = ZoneId.systemDefault()
        val nowZdt = ZonedDateTime.now(zone)
        val nowInstant = nowZdt.toInstant()
        val today = nowZdt.toLocalDate()
        val settings = settingsDataStore.getSettingsOnce()

        var allSubs = repository.getAllOnce()

        // 1. 自动续费过期未操作对账（顺延周期并标记 pendingConfirm）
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

        // 3. 同步通知栏与桌面图标角标（按用户当前语言渲染通知文案与操作按钮）
        badgeManager.syncPendingNotifications(
            subscriptions = allSubs,
            today = today,
            now = nowInstant,
            showDailySummary = settings.dailySummaryEnabled,
            forceAlert = forceAlert,
            rateTable = settings.exchangeRateTable,
            language = settings.resolvedLanguage()
        )

        // 4. 安排下一个最近的精准闹钟唤醒点
        val nextTrigger = ReminderScheduleCalculator.nextTriggerInstant(
            subscriptions = allSubs,
            now = nowZdt,
            defaultHour = settings.reminderHour,
            defaultMinute = settings.reminderMinute
        )
        scheduler.scheduleNextAlarm(nextTrigger)
    }

    suspend fun markRenewed(subscriptionId: Long) {
        val sub = repository.getById(subscriptionId) ?: return
        val nowZdt = ZonedDateTime.now()
        val renewed = BillingDateCalculator.markRenewed(
            subscription = sub,
            referenceToday = nowZdt.toLocalDate(),
            now = nowZdt.toInstant()
        )
        repository.upsert(renewed)
        badgeManager.cancelSubscriptionNotification(subscriptionId)
        reconcileSyncAndSchedule(forceAlert = false)
    }

    suspend fun markCancelled(subscriptionId: Long) {
        val sub = repository.getById(subscriptionId) ?: return
        val cancelled = sub.copy(
            status = SubscriptionStatus.CANCELLED,
            pendingConfirm = false,
            snoozedUntil = null,
            updatedAt = Instant.now()
        )
        repository.upsert(cancelled)
        badgeManager.cancelSubscriptionNotification(subscriptionId)
        reconcileSyncAndSchedule(forceAlert = false)
    }

    suspend fun snooze(subscriptionId: Long) {
        val sub = repository.getById(subscriptionId) ?: return
        val settings = settingsDataStore.getSettingsOnce()
        val nowZdt = ZonedDateTime.now()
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
        badgeManager.cancelSubscriptionNotification(subscriptionId)
        reconcileSyncAndSchedule(forceAlert = false)
    }

    suspend fun confirmAutoRenewalChecked(subscriptionId: Long) {
        val sub = repository.getById(subscriptionId) ?: return
        if (!sub.pendingConfirm) return
        repository.upsert(sub.copy(pendingConfirm = false, updatedAt = Instant.now()))
        reconcileSyncAndSchedule(forceAlert = false)
    }
}

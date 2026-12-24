package com.shoucaimiao.app.notification

import com.shoucaimiao.app.data.preferences.AppSettings
import com.shoucaimiao.app.domain.logic.SubscriptionSpendSummary
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import java.time.Instant
import java.time.LocalDate

interface NotificationBadgePort {
    fun syncPendingNotifications(
        subscriptions: List<Subscription>,
        today: LocalDate,
        now: Instant = Instant.now(),
        showDailySummary: Boolean = false,
        forceAlert: Boolean = false,
        rateTable: ExchangeRateTable = ExchangeRateTable(),
        language: ResolvedLanguage = AppLanguage.SYSTEM.resolveEffective(),
        spendBySubId: Map<Long, SubscriptionSpendSummary> = emptyMap()
    )

    fun cancelSubscriptionNotification(subscriptionId: Long)
}

interface ReminderSchedulePort {
    fun scheduleNextAlarm(triggerAt: Instant)
}

interface ReminderSettingsProvider {
    suspend fun getSettingsOnce(): AppSettings
}

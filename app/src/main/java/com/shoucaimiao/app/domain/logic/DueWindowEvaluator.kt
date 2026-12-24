package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object DueWindowEvaluator {

    const val PENDING_WINDOW_DAYS = 3L

    /**
     * 计算距离有效到期日还有多少天：
     * - 正数：未来 X 天到期（如 2 表示后天）
     * - 0：今天到期
     * - 负数：已逾期 |X| 天
     */
    fun daysUntilDue(subscription: Subscription, today: LocalDate): Long {
        return ChronoUnit.DAYS.between(today, subscription.effectiveDueDate)
    }

    /**
     * 业务规则 2：距离有效到期日 <= 3天（含当天）且状态为 ACTIVE 的订阅视为"待处理"；
     * 已过期但未处理的 ACTIVE 订阅（days < 0）也属于"待处理"。
     */
    fun isPending(subscription: Subscription, today: LocalDate): Boolean {
        if (subscription.status != SubscriptionStatus.ACTIVE) return false
        return daysUntilDue(subscription, today) <= PENDING_WINDOW_DAYS
    }

    fun isSnoozed(subscription: Subscription, now: Instant): Boolean {
        val until = subscription.snoozedUntil ?: return false
        return until.isAfter(now)
    }

    /**
     * 判断当前时刻是否应当在通知栏展示该待处理订阅的通知（以及计入桌面角标）。
     */
    fun shouldShowNotification(subscription: Subscription, now: Instant, today: LocalDate): Boolean {
        return isPending(subscription, today) && !isSnoozed(subscription, now)
    }

    /**
     * 处于 ACTIVE 且已完成自动顺延、等待用户核对扣款的订阅。
     */
    fun isPendingConfirm(subscription: Subscription): Boolean {
        return subscription.status == SubscriptionStatus.ACTIVE && subscription.pendingConfirm
    }

    /**
     * 判断是否展示「自动扣款待核对」通知：
     * 若订阅同时落在 3 天临期窗口（isPending），优先展示临期提醒，避免同一订阅发出两条通知。
     */
    fun shouldShowPendingConfirmNotification(
        subscription: Subscription,
        now: Instant,
        today: LocalDate
    ): Boolean {
        return isPendingConfirm(subscription) &&
            !isPending(subscription, today) &&
            !isSnoozed(subscription, now)
    }

    /**
     * 统一判断当前时刻是否需要为该订阅展示任一类型的状态栏提醒（并计入桌面角标）。
     */
    fun shouldShowAnyAlertNotification(
        subscription: Subscription,
        now: Instant,
        today: LocalDate
    ): Boolean {
        return shouldShowNotification(subscription, now, today) ||
            shouldShowPendingConfirmNotification(subscription, now, today)
    }

    /**
     * 计算点击「稍后提醒」后的下次唤醒时刻：
     * - 18:00 前点击：当天 20:00 再次提醒
     * - 18:00 ~ 19:59 点击：顺延 2 小时
     * - 20:00 及以后点击：次日早上默认提醒时间（如 09:00）再次提醒
     */
    fun computeSnoozeUntil(
        clickedAt: ZonedDateTime,
        defaultHour: Int = 9,
        defaultMinute: Int = 0
    ): Instant {
        val nextZdt = when {
            clickedAt.hour < 18 -> clickedAt
                .withHour(20)
                .withMinute(0)
                .withSecond(0)
                .withNano(0)

            clickedAt.hour < 20 -> clickedAt
                .plusHours(2)
                .withSecond(0)
                .withNano(0)

            else -> clickedAt
                .plusDays(1)
                .withHour(defaultHour.coerceIn(0, 23))
                .withMinute(defaultMinute.coerceIn(0, 59))
                .withSecond(0)
                .withNano(0)
        }
        return nextZdt.toInstant()
    }
}

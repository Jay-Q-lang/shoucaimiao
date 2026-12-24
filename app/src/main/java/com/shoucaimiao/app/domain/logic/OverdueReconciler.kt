package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.time.Instant
import java.time.LocalDate

object OverdueReconciler {

    /**
     * 业务规则 5：过期未操作处理
     * - 自动续费且已过有效扣款日（effectiveDueDate < today）：自动顺延到 >= today 的下一个有效周期，
     *   并标记 pendingConfirm = true（提示用户核对是否真的扣款）。若原为试用订阅则同时转为正式周期。
     * - 手动续费（autoRenew = false）或今天刚到期（effectiveDueDate == today）：保持原状态不变，持续提醒。
     */
    fun reconcile(
        subscription: Subscription,
        today: LocalDate,
        now: Instant = Instant.now()
    ): Subscription {
        if (subscription.status != SubscriptionStatus.ACTIVE) return subscription
        if (!subscription.autoRenew) return subscription

        val baseDate = subscription.effectiveDueDate
        if (!baseDate.isBefore(today)) return subscription

        val effectiveAnchor = if (subscription.cycleType == CycleType.CUSTOM_DAYS) {
            baseDate.dayOfMonth
        } else {
            subscription.anchorDay
        }

        var lastPassedDueDate = baseDate
        var nextDate = BillingDateCalculator.nextDueDate(
            currentDueDate = baseDate,
            anchorDay = effectiveAnchor,
            cycleType = subscription.cycleType,
            customCycleDays = subscription.customCycleDays
        )
        while (nextDate.isBefore(today)) {
            lastPassedDueDate = nextDate
            nextDate = BillingDateCalculator.nextDueDate(
                currentDueDate = nextDate,
                anchorDay = effectiveAnchor,
                cycleType = subscription.cycleType,
                customCycleDays = subscription.customCycleDays
            )
        }

        return subscription.copy(
            nextDueDate = nextDate,
            anchorDay = effectiveAnchor,
            isTrial = false,
            trialEndDate = null,
            pendingConfirm = true,
            pendingConfirmDueDate = lastPassedDueDate,
            snoozedUntil = null,
            updatedAt = now
        )
    }

    /**
     * 批量扫描所有订阅，仅返回发生了自动顺延变更、需要写回数据库的订阅列表。
     */
    fun findOverdueUpdates(
        subscriptions: List<Subscription>,
        today: LocalDate,
        now: Instant = Instant.now()
    ): List<Subscription> {
        return subscriptions.mapNotNull { sub ->
            val updated = reconcile(sub, today, now)
            if (updated != sub) updated else null
        }
    }
}

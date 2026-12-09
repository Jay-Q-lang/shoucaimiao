package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.time.Instant
import java.time.ZonedDateTime

/**
 * 纯函数提醒时刻计算器：
 * 1. 每日默认提醒时间（如 09:00）必触发一次全量刷新与过期核对。
 * 2. 距离到期 <= 1 天（含最后一天 D-1、当天 D-0 及已逾期未处理）的生效订阅：额外增加晚上 20:00 提醒。
 * 3. 若上述紧急订阅同时为免费试用（isTrial = true）：再额外增加中午 12:30 提醒。
 * 4. 若存在用户点击「稍后提醒」产生的 snoozedUntil（且晚于当前时间），同步纳入候选时刻并取最早触发点。
 */
object ReminderScheduleCalculator {

    private const val TRIAL_NOON_HOUR = 12
    private const val TRIAL_NOON_MINUTE = 30
    private const val URGENT_EVENING_HOUR = 20
    private const val URGENT_EVENING_MINUTE = 0

    fun nextTriggerInstant(
        subscriptions: List<Subscription>,
        now: ZonedDateTime,
        defaultHour: Int = 9,
        defaultMinute: Int = 0
    ): Instant {
        val nowInstant = now.toInstant()
        val safeHour = defaultHour.coerceIn(0, 23)
        val safeMinute = defaultMinute.coerceIn(0, 59)

        val candidates = mutableListOf<Instant>()

        // 1. 今天与明天的每日默认固定提醒时刻
        val todayDefault = now.withHour(safeHour).withMinute(safeMinute).withSecond(0).withNano(0)
        if (todayDefault.toInstant().isAfter(nowInstant)) {
            candidates += todayDefault.toInstant()
        }
        val tomorrowDefault = todayDefault.plusDays(1)
        candidates += tomorrowDefault.toInstant()

        // 2. 检查今天与明天是否存在距离到期 <= 1 天（最后一天、当天或已逾期）的生效订阅
        val activeSubs = subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
        for (dayOffset in 0L..1L) {
            val checkDate = now.toLocalDate().plusDays(dayOffset)
            val urgentOnDate = activeSubs.filter { sub ->
                DueWindowEvaluator.daysUntilDue(sub, checkDate) <= 1L
            }
            if (urgentOnDate.isNotEmpty()) {
                val eveningSlot = now.plusDays(dayOffset)
                    .withHour(URGENT_EVENING_HOUR)
                    .withMinute(URGENT_EVENING_MINUTE)
                    .withSecond(0)
                    .withNano(0)
                    .toInstant()
                if (eveningSlot.isAfter(nowInstant)) {
                    candidates += eveningSlot
                }

                val hasUrgentTrial = urgentOnDate.any { it.isTrial }
                if (hasUrgentTrial) {
                    val noonSlot = now.plusDays(dayOffset)
                        .withHour(TRIAL_NOON_HOUR)
                        .withMinute(TRIAL_NOON_MINUTE)
                        .withSecond(0)
                        .withNano(0)
                        .toInstant()
                    if (noonSlot.isAfter(nowInstant)) {
                        candidates += noonSlot
                    }
                }
            }
        }

        // 3. 纳入所有未来的「稍后提醒」唤醒点
        for (sub in activeSubs) {
            val snooze = sub.snoozedUntil
            if (snooze != null && snooze.isAfter(nowInstant)) {
                candidates += snooze
            }
        }

        return candidates.minOrNull() ?: tomorrowDefault.toInstant()
    }
}

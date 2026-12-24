package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class StartDateCalculation(
    val nextDueDate: LocalDate,
    val anchorDay: Int,
    val cycleCount: Int
)

object BillingDateCalculator {

    /**
     * 根据首次订阅/开通日期 [startDate] 与扣款周期，自动推算防漂移锚定日与距离 [referenceToday] 最近的下一续费日。
     * - 首次订阅当天已经支付首期费用，因此至少往后推算 1 个周期；
     * - 若历史订阅推算出的续费日早于 [referenceToday]，则继续按周期无漂移顺延至首个 >= [referenceToday] 的日期。
     */
    fun calculateFromStartDate(
        startDate: LocalDate,
        cycleType: CycleType,
        customCycleDays: Int? = null,
        referenceToday: LocalDate
    ): StartDateCalculation {
        val safeAnchor = startDate.dayOfMonth.coerceIn(1, 31)
        var cycleCount = 1
        var candidate = nextDueDate(
            currentDueDate = startDate,
            anchorDay = safeAnchor,
            cycleType = cycleType,
            customCycleDays = customCycleDays
        )
        while (candidate.isBefore(referenceToday)) {
            candidate = nextDueDate(
                currentDueDate = candidate,
                anchorDay = safeAnchor,
                cycleType = cycleType,
                customCycleDays = customCycleDays
            )
            cycleCount++
        }
        return StartDateCalculation(
            nextDueDate = candidate,
            anchorDay = safeAnchor,
            cycleCount = cycleCount
        )
    }

    /**
     * 计算从 [currentDueDate] 顺延一个周期后的下次扣款日。
     * 利用 [anchorDay]（1..31）保证月底开通的月/季/年订阅在短月或平年顺延后，
     * 到长月或闰年能够准确回归原锚定日，绝不发生日期漂移。
     */
    fun nextDueDate(
        currentDueDate: LocalDate,
        anchorDay: Int,
        cycleType: CycleType,
        customCycleDays: Int? = null
    ): LocalDate {
        val safeAnchor = anchorDay.coerceIn(1, 31)
        return when (cycleType) {
            CycleType.MONTHLY -> {
                val targetYm = YearMonth.from(currentDueDate).plusMonths(1)
                targetYm.atDay(minOf(safeAnchor, targetYm.lengthOfMonth()))
            }

            CycleType.QUARTERLY -> {
                val targetYm = YearMonth.from(currentDueDate).plusMonths(3)
                targetYm.atDay(minOf(safeAnchor, targetYm.lengthOfMonth()))
            }

            CycleType.YEARLY -> {
                val targetYm = YearMonth.of(currentDueDate.year + 1, currentDueDate.month)
                targetYm.atDay(minOf(safeAnchor, targetYm.lengthOfMonth()))
            }

            CycleType.CUSTOM_DAYS -> {
                val days = requireNotNull(customCycleDays) { "自定义周期必须提供天数" }
                require(days >= 1) { "自定义周期天数必须大于等于 1" }
                currentDueDate.plusDays(days.toLong())
            }
        }
    }

    /**
     * 计算从 [currentDueDate] 回推一个周期的上次扣款日，复用 [anchorDay] 避免月底/闰日漂移。
     */
    fun previousDueDate(
        currentDueDate: LocalDate,
        anchorDay: Int,
        cycleType: CycleType,
        customCycleDays: Int? = null
    ): LocalDate {
        val safeAnchor = anchorDay.coerceIn(1, 31)
        return when (cycleType) {
            CycleType.MONTHLY -> {
                val targetYm = YearMonth.from(currentDueDate).minusMonths(1)
                targetYm.atDay(minOf(safeAnchor, targetYm.lengthOfMonth()))
            }

            CycleType.QUARTERLY -> {
                val targetYm = YearMonth.from(currentDueDate).minusMonths(3)
                targetYm.atDay(minOf(safeAnchor, targetYm.lengthOfMonth()))
            }

            CycleType.YEARLY -> {
                val targetYm = YearMonth.of(currentDueDate.year - 1, currentDueDate.month)
                targetYm.atDay(minOf(safeAnchor, targetYm.lengthOfMonth()))
            }

            CycleType.CUSTOM_DAYS -> {
                val days = requireNotNull(customCycleDays) { "自定义周期必须提供天数" }
                require(days >= 1) { "自定义周期天数必须大于等于 1" }
                currentDueDate.minusDays(days.toLong())
            }
        }
    }

    /**
     * 至少顺延一个周期；若原订阅已逾期多个周期，则按周期循环顺延至大于 [referenceToday] 的首个未来扣款日，
     * 确保点击「已续费」或自动续费过期顺延后真正进入下一有效周期。
     */
    fun advanceToNextFutureCycle(
        baseDueDate: LocalDate,
        anchorDay: Int,
        cycleType: CycleType,
        customCycleDays: Int? = null,
        referenceToday: LocalDate
    ): LocalDate {
        var candidate = nextDueDate(
            currentDueDate = baseDueDate,
            anchorDay = anchorDay,
            cycleType = cycleType,
            customCycleDays = customCycleDays
        )
        while (!candidate.isAfter(referenceToday)) {
            candidate = nextDueDate(
                currentDueDate = candidate,
                anchorDay = anchorDay,
                cycleType = cycleType,
                customCycleDays = customCycleDays
            )
        }
        return candidate
    }

    /**
     * 点击「已续费」：顺延到下一有效周期，若为试用订阅则自动转为正式订阅，并清除待确认与稍后提醒状态。
     */
    fun markRenewed(
        subscription: Subscription,
        referenceToday: LocalDate,
        now: Instant = Instant.now()
    ): Subscription {
        val baseDate = subscription.effectiveDueDate
        val effectiveAnchor = if (subscription.cycleType == CycleType.CUSTOM_DAYS) {
            baseDate.dayOfMonth
        } else {
            subscription.anchorDay
        }
        val nextDate = advanceToNextFutureCycle(
            baseDueDate = baseDate,
            anchorDay = effectiveAnchor,
            cycleType = subscription.cycleType,
            customCycleDays = subscription.customCycleDays,
            referenceToday = referenceToday
        )
        return subscription.copy(
            nextDueDate = nextDate,
            anchorDay = effectiveAnchor,
            isTrial = false,
            trialEndDate = null,
            pendingConfirm = false,
            pendingConfirmDueDate = null,
            snoozedUntil = null,
            updatedAt = now
        )
    }
}

package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

data class CategoryShare(
    val category: String,
    val monthlyYuan: BigDecimal,
    val ratio: Float,
    val count: Int
)

data class SubscriptionStats(
    val activeCount: Int,
    val monthlyAverageYuan: BigDecimal,
    val yearlyTotalYuan: BigDecimal,
    val next30DaysYuan: BigDecimal,
    val categoryShares: List<CategoryShare>
)

object StatsCalculator {

    private val TWELVE = BigDecimal.valueOf(12)
    private val THREE = BigDecimal.valueOf(3)
    private val DAYS_PER_YEAR = BigDecimal("365")

    fun calculate(
        subscriptions: List<Subscription>,
        today: LocalDate,
        rateTable: ExchangeRateTable = ExchangeRateTable()
    ): SubscriptionStats {
        val activeSubs = subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
        if (activeSubs.isEmpty()) {
            val zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            return SubscriptionStats(
                activeCount = 0,
                monthlyAverageYuan = zero,
                yearlyTotalYuan = zero,
                next30DaysYuan = zero,
                categoryShares = emptyList()
            )
        }

        var totalMonthlyExact = BigDecimal.ZERO
        var totalYearlyExact = BigDecimal.ZERO
        var next30DaysExact = BigDecimal.ZERO
        val windowEnd = today.plusDays(30)

        val categoryMonthlyMap = linkedMapOf<String, Pair<BigDecimal, Int>>()

        for (sub in activeSubs) {
            val priceYuan = rateTable.convertCentsToCnyExact(sub.priceCents, sub.currency)
            val yearlyForSub = when (sub.cycleType) {
                CycleType.MONTHLY -> priceYuan.multiply(TWELVE)
                CycleType.QUARTERLY -> priceYuan.multiply(BigDecimal.valueOf(4))
                CycleType.YEARLY -> priceYuan
                CycleType.CUSTOM_DAYS -> {
                    val days = (sub.customCycleDays ?: 30).coerceAtLeast(1)
                    priceYuan.multiply(DAYS_PER_YEAR).divide(BigDecimal.valueOf(days.toLong()), 6, RoundingMode.HALF_UP)
                }
            }
            val monthlyForSub = when (sub.cycleType) {
                CycleType.MONTHLY -> priceYuan
                CycleType.QUARTERLY -> priceYuan.divide(THREE, 6, RoundingMode.HALF_UP)
                CycleType.YEARLY -> priceYuan.divide(TWELVE, 6, RoundingMode.HALF_UP)
                CycleType.CUSTOM_DAYS -> yearlyForSub.divide(TWELVE, 6, RoundingMode.HALF_UP)
            }

            totalMonthlyExact = totalMonthlyExact.add(monthlyForSub)
            totalYearlyExact = totalYearlyExact.add(yearlyForSub)

            val catKey = sub.category.ifBlank { "其他" }
            val existing = categoryMonthlyMap[catKey]
            categoryMonthlyMap[catKey] = if (existing == null) {
                monthlyForSub to 1
            } else {
                existing.first.add(monthlyForSub) to (existing.second + 1)
            }

            // 未来30天预计扣款（[today, today + 30 days]）
            if (!(sub.isTrial && !sub.autoRenew)) {
                var cursor = sub.effectiveDueDate
                var guard = 0
                while (!cursor.isAfter(windowEnd) && guard < 400) {
                    if (!cursor.isBefore(today)) {
                        next30DaysExact = next30DaysExact.add(priceYuan)
                    }
                    cursor = BillingDateCalculator.nextDueDate(
                        currentDueDate = cursor,
                        anchorDay = sub.anchorDay,
                        cycleType = sub.cycleType,
                        customCycleDays = sub.customCycleDays ?: 30
                    )
                    guard++
                }
            }
        }

        val shares = categoryMonthlyMap.entries
            .sortedByDescending { it.value.first }
            .map { (cat, pair) ->
                val ratio = if (totalMonthlyExact.compareTo(BigDecimal.ZERO) > 0) {
                    pair.first.divide(totalMonthlyExact, 6, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                CategoryShare(
                    category = cat,
                    monthlyYuan = pair.first.setScale(2, RoundingMode.HALF_UP),
                    ratio = ratio,
                    count = pair.second
                )
            }

        val next30Yuan = next30DaysExact.setScale(2, RoundingMode.HALF_UP)

        return SubscriptionStats(
            activeCount = activeSubs.size,
            monthlyAverageYuan = totalMonthlyExact.setScale(2, RoundingMode.HALF_UP),
            yearlyTotalYuan = totalYearlyExact.setScale(2, RoundingMode.HALF_UP),
            next30DaysYuan = next30Yuan,
            categoryShares = shares
        )
    }
}

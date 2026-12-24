package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.PaymentRecord
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

data class MonthlyPaymentSummary(
    val month: Int,
    val cnyCents: Long,
    val count: Int
)

data class PaymentMonthGroup(
    val yearMonth: YearMonth,
    val totalCnyCents: Long,
    val records: List<PaymentRecord>
)

data class SubscriptionSpendSummary(
    val subscriptionId: Long,
    val count: Int,
    val totalCnyCents: Long,
    val currentYearCnyCents: Long
)

data class PaymentYearStats(
    val selectedYear: Int,
    val availableYears: List<Int>,
    val yearTotalCnyCents: Long,
    val yearCount: Int,
    val currentMonthCnyCents: Long,
    val monthlyAverageCnyCents: Long,
    val monthlyTotals: List<MonthlyPaymentSummary>,
    val monthGroups: List<PaymentMonthGroup>
)

object PaymentStatsCalculator {

    private val TWELVE = BigDecimal.valueOf(12)

    fun calculateYearStats(
        records: List<PaymentRecord>,
        selectedYear: Int,
        today: LocalDate,
        selectedMonth: Int? = null
    ): PaymentYearStats {
        val availableYears = (records.map { it.paidDate.year } + today.year)
            .toSortedSet(compareByDescending { it })
            .toList()

        val yearRecords = records.filter { it.paidDate.year == selectedYear }
        val yearTotalCnyCents = yearRecords.sumOf { it.paidCnyCents }
        val yearCount = yearRecords.size

        val currentMonthCnyCents = records
            .filter { it.paidDate.year == today.year && it.paidDate.monthValue == today.monthValue }
            .sumOf { it.paidCnyCents }

        val monthlyAverageCnyCents = BigDecimal.valueOf(yearTotalCnyCents)
            .divide(TWELVE, 0, RoundingMode.HALF_UP)
            .longValueExact()

        val byMonth = yearRecords.groupBy { it.paidDate.monthValue }
        val monthlyTotals = (1..12).map { month ->
            val monthList = byMonth[month].orEmpty()
            MonthlyPaymentSummary(
                month = month,
                cnyCents = monthList.sumOf { it.paidCnyCents },
                count = monthList.size
            )
        }

        val filteredRecords = if (selectedMonth != null) {
            yearRecords.filter { it.paidDate.monthValue == selectedMonth }
        } else {
            yearRecords
        }

        val monthGroups = filteredRecords
            .groupBy { YearMonth.from(it.paidDate) }
            .entries
            .sortedByDescending { it.key }
            .map { (yearMonth, list) ->
                val sortedRecords = list.sortedWith(
                    compareByDescending<PaymentRecord> { it.paidDate }
                        .thenByDescending { it.createdAt }
                        .thenByDescending { it.id }
                )
                PaymentMonthGroup(
                    yearMonth = yearMonth,
                    totalCnyCents = sortedRecords.sumOf { it.paidCnyCents },
                    records = sortedRecords
                )
            }

        return PaymentYearStats(
            selectedYear = selectedYear,
            availableYears = availableYears,
            yearTotalCnyCents = yearTotalCnyCents,
            yearCount = yearCount,
            currentMonthCnyCents = currentMonthCnyCents,
            monthlyAverageCnyCents = monthlyAverageCnyCents,
            monthlyTotals = monthlyTotals,
            monthGroups = monthGroups
        )
    }

    fun summarizeBySubscription(
        records: List<PaymentRecord>,
        currentYear: Int
    ): Map<Long, SubscriptionSpendSummary> {
        return records
            .filter { it.subscriptionId != null }
            .groupBy { it.subscriptionId!! }
            .mapValues { (subscriptionId, list) ->
                SubscriptionSpendSummary(
                    subscriptionId = subscriptionId,
                    count = list.size,
                    totalCnyCents = list.sumOf { it.paidCnyCents },
                    currentYearCnyCents = list
                        .filter { it.paidDate.year == currentYear }
                        .sumOf { it.paidCnyCents }
                )
            }
    }
}

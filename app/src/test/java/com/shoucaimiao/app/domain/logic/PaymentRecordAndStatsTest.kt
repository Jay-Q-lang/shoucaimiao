package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class PaymentRecordAndStatsTest {

    private val defaultRateTable = ExchangeRateTable(
        cnyPerUnit = mapOf(
            "CNY" to BigDecimal.ONE,
            "HKD" to BigDecimal("0.93"),
            "JPY" to BigDecimal("0.048"),
            "USD" to BigDecimal("7.25")
        )
    )

    @Test
    fun `fromManualRenew returns null for zero-priced subscription`() {
        val freeSub = Subscription(
            id = 1L,
            name = "Free Trial",
            category = "效率工具",
            priceCents = 0L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2027, 3, 1)
        )
        assertNull(
            PaymentRecordFactory.fromManualRenew(
                subscription = freeSub,
                today = LocalDate.of(2027, 3, 1),
                rateTable = defaultRateTable
            )
        )
    }

    @Test
    fun `fromManualRenew snapshots foreign currency rate and formats price helpers`() {
        val hkdSub = Subscription(
            id = 7L,
            name = "Club Sim",
            category = "手机号/通信",
            priceCents = 1500L,
            currency = "HKD",
            cycleType = CycleType.YEARLY,
            nextDueDate = LocalDate.of(2027, 2, 15)
        )
        val now = Instant.parse("2027-02-14T10:00:00Z")
        val today = LocalDate.of(2027, 2, 14)

        val record = PaymentRecordFactory.fromManualRenew(
            subscription = hkdSub,
            today = today,
            rateTable = defaultRateTable,
            now = now
        )
        assertNotNull(record)
        record!!
        assertEquals(7L, record.subscriptionId)
        assertEquals("Club Sim", record.subscriptionName)
        assertEquals("手机号/通信", record.category)
        assertEquals("HKD", record.currency)
        assertEquals(1500L, record.paidAmountCents)
        assertEquals(BigDecimal("0.930000"), record.exchangeRateToCny)
        assertEquals(1395L, record.paidCnyCents)
        assertEquals(LocalDate.of(2027, 2, 15), record.billingDueDate)
        assertEquals(today, record.paidDate)
        assertEquals(PaymentRecordSource.MANUAL_RENEW, record.source)
        assertEquals(now, record.createdAt)
        assertEquals(now, record.updatedAt)
        assertEquals("13.95", record.formattedCnyYuan)
        assertEquals("HK$15", record.formattedOriginalPrice)
    }

    @Test
    fun `fromManualRenew fixes CNY rate to 1_000000 and strips trailing zeroes in formattedCnyYuan`() {
        val cnySub = Subscription(
            id = 8L,
            name = "Bilibili",
            category = "影视娱乐",
            priceCents = 1500L,
            currency = "CNY",
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2027, 2, 1)
        )
        val record = PaymentRecordFactory.fromManualRenew(
            subscription = cnySub,
            today = LocalDate.of(2027, 2, 1),
            rateTable = ExchangeRateTable(cnyPerUnit = mapOf("CNY" to BigDecimal("9.99")))
        )!!
        assertEquals(BigDecimal("1.000000"), record.exchangeRateToCny)
        assertEquals(1500L, record.paidCnyCents)
        assertEquals("15", record.formattedCnyYuan)
        assertEquals("¥15", record.formattedOriginalPrice)
    }

    @Test
    fun `computeCnyCents uses HALF_UP rounding after normalizing rate to 6 decimals`() {
        assertEquals(
            1500L,
            PaymentRecordFactory.computeCnyCents(1500L, "CNY", BigDecimal("1.2345678"))
        )
        // 100 * 0.925500 = 92.55 -> 93
        assertEquals(
            93L,
            PaymentRecordFactory.computeCnyCents(100L, "HKD", BigDecimal("0.9255"))
        )
        // 1000 * 0.0480005 -> normalized rate 0.048001 -> 48.001 -> 48
        assertEquals(
            48L,
            PaymentRecordFactory.computeCnyCents(1000L, "JPY", BigDecimal("0.0480005"))
        )
    }

    @Test
    fun `fromAutoConfirm falls back to previousDueDate when pendingConfirmDueDate is null`() {
        val sub = Subscription(
            id = 2L,
            name = "iCloud+",
            category = "云存储",
            priceCents = 2100L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2027, 3, 31),
            anchorDay = 31,
            pendingConfirm = true,
            pendingConfirmDueDate = null
        )

        val record = PaymentRecordFactory.fromAutoConfirm(
            subscription = sub,
            today = LocalDate.of(2027, 3, 2),
            rateTable = defaultRateTable
        )!!
        assertEquals(LocalDate.of(2027, 2, 28), record.billingDueDate)
        assertEquals(LocalDate.of(2027, 2, 28), record.paidDate)
        assertEquals(PaymentRecordSource.AUTO_CONFIRM, record.source)
    }

    @Test
    fun `fromAutoConfirm uses explicit pendingConfirmDueDate and clamps paidDate to today when in future`() {
        val explicitSub = Subscription(
            id = 3L,
            name = "Disney+",
            category = "影视娱乐",
            priceCents = 7800L,
            currency = "HKD",
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2027, 2, 16),
            anchorDay = 16,
            pendingConfirm = true,
            pendingConfirmDueDate = LocalDate.of(2027, 1, 16)
        )
        val explicitRecord = PaymentRecordFactory.fromAutoConfirm(
            subscription = explicitSub,
            today = LocalDate.of(2027, 3, 2),
            rateTable = defaultRateTable
        )!!
        assertEquals(LocalDate.of(2027, 1, 16), explicitRecord.billingDueDate)
        assertEquals(LocalDate.of(2027, 1, 16), explicitRecord.paidDate)

        val futureCoveredSub = explicitSub.copy(
            pendingConfirmDueDate = LocalDate.of(2027, 3, 10)
        )
        val clampedRecord = PaymentRecordFactory.fromAutoConfirm(
            subscription = futureCoveredSub,
            today = LocalDate.of(2027, 3, 2),
            rateTable = defaultRateTable
        )!!
        assertEquals(LocalDate.of(2027, 3, 10), clampedRecord.billingDueDate)
        assertEquals(LocalDate.of(2027, 3, 2), clampedRecord.paidDate)
    }

    @Test
    fun `fromManualEntry sets MANUAL_ENTRY source and null billingDueDate`() {
        val now = Instant.parse("2027-03-05T08:00:00Z")
        val record = PaymentRecordFactory.fromManualEntry(
            subscriptionId = null,
            subscriptionName = "  Cloudflare Domain  ",
            category = "网络/服务器",
            currency = "USD",
            paidAmountCents = 1000L,
            paidDate = LocalDate.of(2027, 3, 5),
            note = "  annual renewal  ",
            rateTable = defaultRateTable,
            now = now
        )
        assertNull(record.subscriptionId)
        assertEquals("Cloudflare Domain", record.subscriptionName)
        assertEquals("USD", record.currency)
        assertEquals(BigDecimal("7.250000"), record.exchangeRateToCny)
        assertEquals(7250L, record.paidCnyCents)
        assertNull(record.billingDueDate)
        assertEquals(PaymentRecordSource.MANUAL_ENTRY, record.source)
        assertEquals("annual renewal", record.note)
        assertEquals(now, record.createdAt)
    }

    @Test
    fun `applyEdit locks exchange rate when currency is unchanged and updates rate when currency changes`() {
        val createdAt = Instant.parse("2027-01-10T08:00:00Z")
        val editedAt = Instant.parse("2027-02-10T08:00:00Z")
        val existing = PaymentRecord(
            id = 42L,
            subscriptionId = 9L,
            subscriptionName = "Nintendo Online",
            category = "游戏会员",
            currency = "JPY",
            paidAmountCents = 30000L, // JP¥300
            exchangeRateToCny = BigDecimal("0.048000"),
            paidCnyCents = 1440L,
            billingDueDate = LocalDate.of(2027, 1, 10),
            paidDate = LocalDate.of(2027, 1, 10),
            source = PaymentRecordSource.AUTO_CONFIRM,
            note = "old",
            createdAt = createdAt,
            updatedAt = createdAt
        )
        val newerRateTable = ExchangeRateTable(
            cnyPerUnit = mapOf(
                "CNY" to BigDecimal.ONE,
                "JPY" to BigDecimal("0.055000"),
                "USD" to BigDecimal("7.300000")
            )
        )

        val amountEdited = PaymentRecordFactory.applyEdit(
            existing = existing,
            subscriptionName = "Nintendo Online",
            category = "游戏会员",
            currency = "JPY",
            paidAmountCents = 50000L, // JP¥500
            paidDate = LocalDate.of(2027, 1, 10),
            note = "adjusted",
            rateTable = newerRateTable,
            now = editedAt
        )
        assertEquals(42L, amountEdited.id)
        assertEquals(9L, amountEdited.subscriptionId)
        assertEquals(LocalDate.of(2027, 1, 10), amountEdited.billingDueDate)
        assertEquals(PaymentRecordSource.AUTO_CONFIRM, amountEdited.source)
        assertEquals(BigDecimal("0.048000"), amountEdited.exchangeRateToCny)
        assertEquals(2400L, amountEdited.paidCnyCents)
        assertEquals(createdAt, amountEdited.createdAt)
        assertEquals(editedAt, amountEdited.updatedAt)

        val currencyChanged = PaymentRecordFactory.applyEdit(
            existing = existing,
            subscriptionName = "Nintendo Online",
            category = "游戏会员",
            currency = "USD",
            paidAmountCents = 2000L, // $20
            paidDate = LocalDate.of(2027, 1, 12),
            note = "switched to USD",
            rateTable = newerRateTable,
            now = editedAt
        )
        assertEquals("USD", currencyChanged.currency)
        assertEquals(BigDecimal("7.300000"), currencyChanged.exchangeRateToCny)
        assertEquals(14600L, currencyChanged.paidCnyCents)
        assertEquals(LocalDate.of(2027, 1, 12), currencyChanged.paidDate)
    }

    @Test
    fun `calculateYearStats aggregates year totals, 12 months, monthGroups, filtering and HALF_UP monthly average`() {
        val t1 = Instant.parse("2026-03-01T00:00:00Z")
        val t2 = Instant.parse("2026-03-10T00:00:00Z")
        val records = listOf(
            PaymentRecord(
                id = 1L,
                subscriptionId = 10L,
                subscriptionName = "A",
                category = "影视娱乐",
                paidAmountCents = 500L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 500L,
                paidDate = LocalDate.of(2026, 3, 1),
                createdAt = t1,
                updatedAt = t1
            ),
            PaymentRecord(
                id = 2L,
                subscriptionId = 10L,
                subscriptionName = "A",
                category = "影视娱乐",
                paidAmountCents = 502L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 502L,
                paidDate = LocalDate.of(2026, 3, 10),
                createdAt = t2,
                updatedAt = t2
            ),
            PaymentRecord(
                id = 3L,
                subscriptionId = 20L,
                subscriptionName = "B",
                category = "AI服务",
                paidAmountCents = 1000L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 1000L,
                paidDate = LocalDate.of(2026, 1, 5),
                createdAt = t1,
                updatedAt = t1
            ),
            PaymentRecord(
                id = 4L,
                subscriptionId = 10L,
                subscriptionName = "A",
                category = "影视娱乐",
                paidAmountCents = 2500L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 2500L,
                paidDate = LocalDate.of(2025, 12, 20),
                createdAt = t1,
                updatedAt = t1
            )
        )

        val today = LocalDate.of(2027, 3, 15)
        val full2026 = PaymentStatsCalculator.calculateYearStats(
            records = records,
            selectedYear = 2026,
            today = today
        )

        assertEquals(listOf(2027, 2026, 2025), full2026.availableYears)
        assertEquals(2026, full2026.selectedYear)
        assertEquals(2002L, full2026.yearTotalCnyCents)
        assertEquals(3, full2026.yearCount)
        assertEquals(0L, full2026.currentMonthCnyCents)
        // 2002 / 12 = 166.8333... -> HALF_UP = 167
        assertEquals(167L, full2026.monthlyAverageCnyCents)
        assertEquals(12, full2026.monthlyTotals.size)
        assertEquals(MonthlyPaymentSummary(month = 1, cnyCents = 1000L, count = 1), full2026.monthlyTotals[0])
        assertEquals(MonthlyPaymentSummary(month = 2, cnyCents = 0L, count = 0), full2026.monthlyTotals[1])
        assertEquals(MonthlyPaymentSummary(month = 3, cnyCents = 1002L, count = 2), full2026.monthlyTotals[2])
        assertEquals(2, full2026.monthGroups.size)
        assertEquals(YearMonth.of(2026, 3), full2026.monthGroups[0].yearMonth)
        assertEquals(1002L, full2026.monthGroups[0].totalCnyCents)
        assertEquals(listOf(2L, 1L), full2026.monthGroups[0].records.map { it.id })
        assertEquals(YearMonth.of(2026, 1), full2026.monthGroups[1].yearMonth)

        // Exact .5 HALF_UP check: 1002 / 12 = 83.5 -> 84
        val halfUpRecords = listOf(records[1], records[0])
        val halfUpStats = PaymentStatsCalculator.calculateYearStats(
            records = halfUpRecords,
            selectedYear = 2026,
            today = LocalDate.of(2026, 3, 15)
        )
        assertEquals(84L, halfUpStats.monthlyAverageCnyCents)
        assertEquals(1002L, halfUpStats.currentMonthCnyCents)

        // selectedMonth filters monthGroups without changing annual totals or monthlyTotals
        val marchOnly = PaymentStatsCalculator.calculateYearStats(
            records = records,
            selectedYear = 2026,
            today = today,
            selectedMonth = 3
        )
        assertEquals(2002L, marchOnly.yearTotalCnyCents)
        assertEquals(3, marchOnly.yearCount)
        assertEquals(12, marchOnly.monthlyTotals.size)
        assertEquals(1, marchOnly.monthGroups.size)
        assertEquals(YearMonth.of(2026, 3), marchOnly.monthGroups[0].yearMonth)
    }

    @Test
    fun `summarizeBySubscription computes total and current year spend and ignores unlinked records`() {
        val records = listOf(
            PaymentRecord(
                id = 1L,
                subscriptionId = 10L,
                subscriptionName = "A",
                category = "影视娱乐",
                paidAmountCents = 1000L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 1000L,
                paidDate = LocalDate.of(2026, 5, 1)
            ),
            PaymentRecord(
                id = 2L,
                subscriptionId = 10L,
                subscriptionName = "A",
                category = "影视娱乐",
                paidAmountCents = 1500L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 1500L,
                paidDate = LocalDate.of(2027, 1, 1)
            ),
            PaymentRecord(
                id = 3L,
                subscriptionId = null,
                subscriptionName = "One-off",
                category = "其他",
                paidAmountCents = 9900L,
                exchangeRateToCny = BigDecimal("1.000000"),
                paidCnyCents = 9900L,
                paidDate = LocalDate.of(2027, 2, 1),
                source = PaymentRecordSource.MANUAL_ENTRY
            )
        )

        val summary = PaymentStatsCalculator.summarizeBySubscription(records, currentYear = 2027)
        assertEquals(1, summary.size)
        assertEquals(
            SubscriptionSpendSummary(
                subscriptionId = 10L,
                count = 2,
                totalCnyCents = 2500L,
                currentYearCnyCents = 1500L
            ),
            summary[10L]
        )
    }

    @Test
    fun `yuanToCents returns null on overflow, huge scientific notation and negative input`() {
        assertEquals(0L, Subscription.yuanToCents("0"))
        assertEquals(1990L, Subscription.yuanToCents("19.90"))
        assertEquals(Long.MAX_VALUE, Subscription.yuanToCents("92233720368547758.07"))
        assertNull(Subscription.yuanToCents("92233720368547758.08"))
        assertNull(Subscription.yuanToCents("92233720368547758.075"))
        assertNull(Subscription.yuanToCents("1234567890123456789")) // 19-digit paste
        assertNull(Subscription.yuanToCents("1e20"))
        assertNull(Subscription.yuanToCents("1e999999999"))
        assertNull(Subscription.yuanToCents("-1"))
        assertNull(Subscription.yuanToCents(""))
        assertNull(Subscription.yuanToCents("abc"))
    }
}

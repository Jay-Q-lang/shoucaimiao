package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class StatsCalculatorTest {

    @Test
    fun `calculates monthly average, yearly total, next 30 days forecast and category shares`() {
        val today = LocalDate.of(2026, 6, 1)
        val subs = listOf(
            // 月付 20 元，6月10日扣款 -> 月均 20.00，年 240.00，未来30天扣 20.00
            Subscription(
                id = 1L,
                name = "iCloud",
                category = "云存储",
                priceCents = 2000L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 6, 10)
            ),
            // 季付 60 元，8月1日扣款 -> 月均 20.00，年 240.00，未来30天扣 0.00
            Subscription(
                id = 2L,
                name = "网易云黑胶",
                category = "影音娱乐",
                priceCents = 6000L,
                cycleType = CycleType.QUARTERLY,
                nextDueDate = LocalDate.of(2026, 8, 1)
            ),
            // 年付 120 元，6月25日扣款 -> 月均 10.00，年 120.00，未来30天扣 120.00
            Subscription(
                id = 3L,
                name = "百度网盘",
                category = "云存储",
                priceCents = 12000L,
                cycleType = CycleType.YEARLY,
                nextDueDate = LocalDate.of(2026, 6, 25)
            ),
            // 已取消，不计入任何统计
            Subscription(
                id = 4L,
                name = "爱奇艺",
                category = "影音娱乐",
                priceCents = 3000L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 6, 5),
                status = SubscriptionStatus.CANCELLED
            )
        )

        val stats = StatsCalculator.calculate(subs, today = today)

        // 月均: 20 + 20 + 10 = 50.00
        assertEquals(BigDecimal("50.00"), stats.monthlyAverageYuan)
        // 年度总计: 240 + 240 + 120 = 600.00
        assertEquals(BigDecimal("600.00"), stats.yearlyTotalYuan)
        // 未来30天 (6月1日 ~ 7月1日): 20 + 120 = 140.00
        assertEquals(BigDecimal("140.00"), stats.next30DaysYuan)

        // 分类占比: 云存储 月均 30.00 (60%), 影音娱乐 月均 20.00 (40%)
        assertEquals(2, stats.categoryShares.size)
        assertEquals("云存储", stats.categoryShares[0].category)
        assertEquals(BigDecimal("30.00"), stats.categoryShares[0].monthlyYuan)
        assertEquals(0.60f, stats.categoryShares[0].ratio, 0.001f)

        assertEquals("影音娱乐", stats.categoryShares[1].category)
        assertEquals(BigDecimal("20.00"), stats.categoryShares[1].monthlyYuan)
        assertEquals(0.40f, stats.categoryShares[1].ratio, 0.001f)
    }

    @Test
    fun `short custom cycle occurring multiple times in next 30 days sums all occurrences`() {
        val today = LocalDate.of(2026, 6, 1)
        val weekly = Subscription(
            id = 10L,
            name = "周卡会员",
            category = "生活会员",
            priceCents = 1000L, // 10元 / 10天
            cycleType = CycleType.CUSTOM_DAYS,
            customCycleDays = 10,
            nextDueDate = LocalDate.of(2026, 6, 5)
        )
        // Occurrences in [2026-06-01, 2026-07-01]: 6/5, 6/15, 6/25 -> 3 * 10 = 30.00
        val stats = StatsCalculator.calculate(listOf(weekly), today = today)
        assertEquals(BigDecimal("30.00"), stats.next30DaysYuan)
    }

    @Test
    fun `converts multi-currency subscriptions into CNY for monthly, yearly, next30Days and category shares`() {
        val today = LocalDate.of(2026, 12, 10)
        val rateTable = ExchangeRateTable(
            cnyPerUnit = mapOf(
                "CNY" to BigDecimal.ONE,
                "HKD" to BigDecimal("0.92"),
                "USD" to BigDecimal("7.20")
            )
        )
        val subs = listOf(
            // B站 ¥25/月，12月15日扣款 -> 月 25.00，年 300.00，30天 25.00
            Subscription(
                id = 1L,
                name = "哔哩哔哩",
                category = "影视娱乐",
                priceCents = 2500L,
                currency = "CNY",
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 12, 15)
            ),
            // Club Sim HK$15/年 (15 * 0.92 = ¥13.80/年 -> ¥1.15/月)，12月20日扣款 -> 30天 13.80
            Subscription(
                id = 2L,
                name = "Club Sim",
                category = "手机号/通信",
                priceCents = 1500L,
                currency = "HKD",
                cycleType = CycleType.YEARLY,
                nextDueDate = LocalDate.of(2026, 12, 20)
            ),
            // ChatGPT Plus $20/月 (20 * 7.20 = ¥144.00/月 -> ¥1728.00/年)，12月28日扣款 -> 30天 144.00
            Subscription(
                id = 3L,
                name = "ChatGPT Plus",
                category = "AI服务",
                priceCents = 2000L,
                currency = "USD",
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 12, 28)
            )
        )

        val stats = StatsCalculator.calculate(subs, today = today, rateTable = rateTable)
        assertEquals(BigDecimal("170.15"), stats.monthlyAverageYuan)
        assertEquals(BigDecimal("2041.80"), stats.yearlyTotalYuan)
        assertEquals(BigDecimal("182.80"), stats.next30DaysYuan)
        assertEquals("AI服务", stats.categoryShares[0].category)
        assertEquals(BigDecimal("144.00"), stats.categoryShares[0].monthlyYuan)
    }
}

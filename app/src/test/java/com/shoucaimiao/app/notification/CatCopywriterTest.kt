package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class CatCopywriterTest {

    private val today = LocalDate.of(2026, 6, 10)

    @Test
    fun `auto-renew subscription copy uses cat tone with exact price and cancel reminder`() {
        val sub = Subscription(
            id = 1L,
            name = "B站大会员",
            category = "影音娱乐",
            priceCents = 2500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(2),
            autoRenew = true,
            isTrial = false,
            cancelPath = "微信 -> 支付设置 -> 自动续费"
        )

        val copy = CatCopywriter.buildCopy(sub, today)
        assertTrue(copy.title.contains("B站大会员"))
        assertTrue(copy.body.contains("主人，后天要扣25块啦喵！不想要就赶紧取消～"))
        assertTrue(copy.expandedBody.contains("微信 -> 支付设置 -> 自动续费"))
    }

    @Test
    fun `manual-renew subscription copy asks owner whether to renew in cat tone`() {
        val sub = Subscription(
            id = 2L,
            name = "会员",
            category = "影音娱乐",
            priceCents = 3000L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(2),
            autoRenew = false,
            isTrial = false
        )

        val copy = CatCopywriter.buildCopy(sub, today)
        assertTrue(copy.body.contains("主人，会员后天到期喵，要续吗？"))
    }

    @Test
    fun `trial subscription copy warns trial ending soon in cat tone`() {
        val sub = Subscription(
            id = 3L,
            name = "Apple Arcade",
            category = "影音娱乐",
            priceCents = 3800L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(1),
            autoRenew = true,
            isTrial = true,
            trialEndDate = today.plusDays(1)
        )

        val copy = CatCopywriter.buildCopy(sub, today)
        assertTrue(copy.body.contains("试用快结束啦喵"))
        assertTrue(copy.body.contains("取消"))
    }

    @Test
    fun `foreign currency auto-renew subscription displays original currency and converted CNY hint`() {
        val rateTable = ExchangeRateTable(
            cnyPerUnit = mapOf("HKD" to BigDecimal("0.92"))
        )
        val sub = Subscription(
            id = 4L,
            name = "Club Sim",
            category = "手机号/通信",
            priceCents = 1500L,
            currency = "HKD",
            cycleType = CycleType.YEARLY,
            nextDueDate = today.plusDays(2),
            autoRenew = true,
            isTrial = false
        )

        val copy = CatCopywriter.buildCopy(sub, today, rateTable)
        assertTrue(copy.title.contains("HK$15"))
        assertTrue(copy.title.contains("≈ ¥13.80"))
        assertTrue(copy.body.contains("HK$15"))
        assertTrue(copy.body.contains("≈ ¥13.80"))
    }

    @Test
    fun `English cat copywriter renders trial, auto-renew, manual, and overdue notifications with zero Chinese leakage`() {
        val cjkRegex = Regex("[\\u4e00-\\u9fff]")
        val rateTable = ExchangeRateTable(cnyPerUnit = mapOf("HKD" to BigDecimal("0.93")))

        val autoSub = Subscription(
            id = 10L,
            name = "Club Sim",
            category = "Mobile & SIM",
            priceCents = 1500L,
            currency = "HKD",
            cycleType = CycleType.YEARLY,
            nextDueDate = today.plusDays(2),
            autoRenew = true,
            isTrial = false,
            payMethod = "Apple Pay",
            cancelPath = "Club Sim App -> Billing"
        )
        val autoCopy = CatCopywriter.buildCopy(autoSub, today, rateTable, ResolvedLanguage.EN)
        assertTrue(autoCopy.body.contains("Meow!"))
        assertTrue(autoCopy.body.contains("HK$15"))
        assertTrue(autoCopy.body.contains("≈ ¥13.95"))
        assertTrue(autoCopy.expandedBody.contains("How to cancel: Club Sim App -> Billing"))
        assertFalse(cjkRegex.containsMatchIn(autoCopy.title))
        assertFalse(cjkRegex.containsMatchIn(autoCopy.expandedBody))

        val trialSub = autoSub.copy(id = 11L, name = "Arcade", isTrial = true, trialEndDate = today)
        val trialCopy = CatCopywriter.buildCopy(trialSub, today, rateTable, ResolvedLanguage.EN)
        assertTrue(trialCopy.body.contains("Free trial ends today"))
        assertFalse(cjkRegex.containsMatchIn(trialCopy.title))
        assertFalse(cjkRegex.containsMatchIn(trialCopy.expandedBody))

        val manualOverdue = autoSub.copy(
            id = 12L,
            name = "Netflix",
            currency = "CNY",
            priceCents = 2500L,
            autoRenew = false,
            nextDueDate = today.minusDays(3)
        )
        val manualCopy = CatCopywriter.buildCopy(manualOverdue, today, rateTable, ResolvedLanguage.EN)
        assertTrue(manualCopy.body.contains("expired 3d ago"))
        assertFalse(cjkRegex.containsMatchIn(manualCopy.title))
        assertFalse(cjkRegex.containsMatchIn(manualCopy.expandedBody))
    }
}

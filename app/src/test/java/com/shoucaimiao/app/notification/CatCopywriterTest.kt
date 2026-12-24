package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.logic.SubscriptionSpendSummary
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

    @Test
    fun `buildCopy includes bilingual cumulative spend hint and value check for auto-renew`() {
        val cjkRegex = Regex("[\\u4e00-\\u9fff]")
        val summary = SubscriptionSpendSummary(
            subscriptionId = 1L,
            count = 6,
            totalCnyCents = 17916L,
            currentYearCnyCents = 17916L
        )
        val autoSub = Subscription(
            id = 1L,
            name = "B站大会员",
            category = "影音娱乐",
            priceCents = 2500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(2),
            autoRenew = true,
            isTrial = false
        )

        val zhAuto = CatCopywriter.buildCopy(autoSub, today, language = ResolvedLanguage.ZH, spendSummary = summary)
        assertTrue(zhAuto.expandedBody.contains("历史累计：已付 6 笔 · 共 ¥179.16（续前不妨评估一下值不值喵～）"))

        val enAuto = CatCopywriter.buildCopy(
            autoSub.copy(name = "Bilibili"),
            today,
            language = ResolvedLanguage.EN,
            spendSummary = summary
        )
        assertTrue(enAuto.expandedBody.contains("Paid to date: 6 payments · ¥179.16 total (worth keeping?)"))
        assertFalse(cjkRegex.containsMatchIn(enAuto.title))
        assertFalse(cjkRegex.containsMatchIn(enAuto.expandedBody))

        val manualSub = autoSub.copy(autoRenew = false)
        val zhManual = CatCopywriter.buildCopy(manualSub, today, language = ResolvedLanguage.ZH, spendSummary = summary)
        assertTrue(zhManual.expandedBody.contains("历史累计：已付 6 笔 · 共 ¥179.16"))
        assertFalse(zhManual.expandedBody.contains("续前不妨评估"))

        val enManual = CatCopywriter.buildCopy(
            manualSub.copy(name = "Bilibili"),
            today,
            language = ResolvedLanguage.EN,
            spendSummary = summary
        )
        assertTrue(enManual.expandedBody.contains("Paid to date: 6 payments · ¥179.16 total"))
        assertFalse(enManual.expandedBody.contains("worth keeping"))

        val emptySummary = summary.copy(count = 0, totalCnyCents = 0L, currentYearCnyCents = 0L)
        val zhEmpty = CatCopywriter.buildCopy(autoSub, today, language = ResolvedLanguage.ZH, spendSummary = emptySummary)
        assertFalse(zhEmpty.expandedBody.contains("历史累计"))
    }

    @Test
    fun `buildPendingConfirmCopy produces distinct bilingual verify-charge copy with zero CJK in EN`() {
        val cjkRegex = Regex("[\\u4e00-\\u9fff]")
        val coveredDate = LocalDate.of(2026, 6, 8)
        val rateTable = ExchangeRateTable(cnyPerUnit = mapOf("HKD" to BigDecimal("0.92")))
        val summary = SubscriptionSpendSummary(
            subscriptionId = 20L,
            count = 4,
            totalCnyCents = 5520L,
            currentYearCnyCents = 5520L
        )
        val sub = Subscription(
            id = 20L,
            name = "Club Sim",
            category = "Mobile",
            priceCents = 1500L,
            currency = "HKD",
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 7, 8),
            autoRenew = true,
            pendingConfirm = true,
            pendingConfirmDueDate = coveredDate,
            payMethod = "Apple Pay",
            cancelPath = "Club Sim App -> Billing"
        )

        val zhCopy = CatCopywriter.buildPendingConfirmCopy(
            subscription = sub,
            coveredDueDate = coveredDate,
            rateTable = rateTable,
            language = ResolvedLanguage.ZH,
            spendSummary = summary
        )
        assertTrue(zhCopy.title.contains("自动扣款待核对"))
        assertTrue(zhCopy.title.contains("Club Sim"))
        assertTrue(zhCopy.title.contains("HK$15"))
        assertTrue(zhCopy.title.contains("≈ ¥13.80"))
        assertTrue(zhCopy.body.contains("已过上期扣款日并顺延啦喵"))
        assertTrue(zhCopy.expandedBody.contains("2026-06-08"))
        assertTrue(zhCopy.expandedBody.contains("HK$15"))
        assertTrue(zhCopy.expandedBody.contains("≈ ¥13.80"))
        assertTrue(zhCopy.expandedBody.contains("历史累计：已付 4 笔 · 共 ¥55.20"))
        assertTrue(zhCopy.expandedBody.contains("Apple Pay"))
        assertTrue(zhCopy.expandedBody.contains("Club Sim App -> Billing"))

        val enCopy = CatCopywriter.buildPendingConfirmCopy(
            subscription = sub,
            coveredDueDate = coveredDate,
            rateTable = rateTable,
            language = ResolvedLanguage.EN,
            spendSummary = summary
        )
        assertTrue(enCopy.title.contains("Verify Auto-Pay"))
        assertTrue(enCopy.title.contains("Club Sim"))
        assertTrue(enCopy.title.contains("HK$15"))
        assertTrue(enCopy.title.contains("≈ ¥13.80"))
        assertTrue(enCopy.body.contains("Verify if you were charged"))
        assertTrue(enCopy.expandedBody.contains("2026-06-08"))
        assertTrue(enCopy.expandedBody.contains("HK$15"))
        assertTrue(enCopy.expandedBody.contains("Paid to date: 4 payments · ¥55.20 total"))
        assertTrue(enCopy.expandedBody.contains("Apple Pay"))
        assertTrue(enCopy.expandedBody.contains("Club Sim App -> Billing"))
        assertFalse(cjkRegex.containsMatchIn(enCopy.title))
        assertFalse(cjkRegex.containsMatchIn(enCopy.body))
        assertFalse(cjkRegex.containsMatchIn(enCopy.expandedBody))
    }
}

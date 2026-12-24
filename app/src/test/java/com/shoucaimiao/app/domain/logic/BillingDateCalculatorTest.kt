package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BillingDateCalculatorTest {

    @Test
    fun `monthly Jan 31 rolls over to Feb 28 in non-leap year and returns to Mar 31 without drift`() {
        val jan31 = LocalDate.of(2026, 1, 31)
        val feb = BillingDateCalculator.nextDueDate(
            currentDueDate = jan31,
            anchorDay = 31,
            cycleType = CycleType.MONTHLY
        )
        assertEquals(LocalDate.of(2026, 2, 28), feb)

        val mar = BillingDateCalculator.nextDueDate(
            currentDueDate = feb,
            anchorDay = 31,
            cycleType = CycleType.MONTHLY
        )
        assertEquals(LocalDate.of(2026, 3, 31), mar)

        val apr = BillingDateCalculator.nextDueDate(
            currentDueDate = mar,
            anchorDay = 31,
            cycleType = CycleType.MONTHLY
        )
        assertEquals(LocalDate.of(2026, 4, 30), apr)

        val may = BillingDateCalculator.nextDueDate(
            currentDueDate = apr,
            anchorDay = 31,
            cycleType = CycleType.MONTHLY
        )
        assertEquals(LocalDate.of(2026, 5, 31), may)
    }

    @Test
    fun `monthly Jan 31 in leap year rolls over to Feb 29 then Mar 31`() {
        val jan31 = LocalDate.of(2024, 1, 31)
        val feb = BillingDateCalculator.nextDueDate(jan31, anchorDay = 31, cycleType = CycleType.MONTHLY)
        assertEquals(LocalDate.of(2024, 2, 29), feb)

        val mar = BillingDateCalculator.nextDueDate(feb, anchorDay = 31, cycleType = CycleType.MONTHLY)
        assertEquals(LocalDate.of(2024, 3, 31), mar)
    }

    @Test
    fun `monthly anchorDay 30 rolls to Feb 28 then back to Mar 30`() {
        val jan30 = LocalDate.of(2026, 1, 30)
        val feb = BillingDateCalculator.nextDueDate(jan30, anchorDay = 30, cycleType = CycleType.MONTHLY)
        assertEquals(LocalDate.of(2026, 2, 28), feb)

        val mar = BillingDateCalculator.nextDueDate(feb, anchorDay = 30, cycleType = CycleType.MONTHLY)
        assertEquals(LocalDate.of(2026, 3, 30), mar)
    }

    @Test
    fun `quarterly Nov 30 rolls to Feb 28 then back to May 30`() {
        val nov30 = LocalDate.of(2025, 11, 30)
        val feb = BillingDateCalculator.nextDueDate(nov30, anchorDay = 30, cycleType = CycleType.QUARTERLY)
        assertEquals(LocalDate.of(2026, 2, 28), feb)

        val may = BillingDateCalculator.nextDueDate(feb, anchorDay = 30, cycleType = CycleType.QUARTERLY)
        assertEquals(LocalDate.of(2026, 5, 30), may)
    }

    @Test
    fun `quarterly Jan 31 rolls to Apr 30 then back to Jul 31`() {
        val jan31 = LocalDate.of(2026, 1, 31)
        val apr = BillingDateCalculator.nextDueDate(jan31, anchorDay = 31, cycleType = CycleType.QUARTERLY)
        assertEquals(LocalDate.of(2026, 4, 30), apr)

        val jul = BillingDateCalculator.nextDueDate(apr, anchorDay = 31, cycleType = CycleType.QUARTERLY)
        assertEquals(LocalDate.of(2026, 7, 31), jul)
    }

    @Test
    fun `yearly Feb 29 rolls to Feb 28 in non-leap years and returns to Feb 29 in next leap year`() {
        val start = LocalDate.of(2024, 2, 29)
        val y2025 = BillingDateCalculator.nextDueDate(start, anchorDay = 29, cycleType = CycleType.YEARLY)
        assertEquals(LocalDate.of(2025, 2, 28), y2025)

        val y2026 = BillingDateCalculator.nextDueDate(y2025, anchorDay = 29, cycleType = CycleType.YEARLY)
        assertEquals(LocalDate.of(2026, 2, 28), y2026)

        val y2027 = BillingDateCalculator.nextDueDate(y2026, anchorDay = 29, cycleType = CycleType.YEARLY)
        assertEquals(LocalDate.of(2027, 2, 28), y2027)

        val y2028 = BillingDateCalculator.nextDueDate(y2027, anchorDay = 29, cycleType = CycleType.YEARLY)
        assertEquals(LocalDate.of(2028, 2, 29), y2028)
    }

    @Test
    fun `custom days adds exact days regardless of month length`() {
        val start = LocalDate.of(2026, 1, 31)
        val next = BillingDateCalculator.nextDueDate(
            currentDueDate = start,
            anchorDay = 31,
            cycleType = CycleType.CUSTOM_DAYS,
            customCycleDays = 14
        )
        assertEquals(LocalDate.of(2026, 2, 14), next)
    }

    @Test
    fun `markRenewed advances subscription to next cycle and converts trial to regular subscription`() {
        val trialSub = Subscription(
            id = 1L,
            name = "Apple Music",
            category = "影音娱乐",
            priceCents = 1100L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 1, 31),
            anchorDay = 31,
            isTrial = true,
            trialEndDate = LocalDate.of(2026, 1, 31),
            pendingConfirm = true
        )

        val renewed = BillingDateCalculator.markRenewed(trialSub, referenceToday = LocalDate.of(2026, 1, 30))
        assertFalse(renewed.isTrial)
        assertFalse(renewed.pendingConfirm)
        assertEquals(null, renewed.snoozedUntil)
        assertEquals(LocalDate.of(2026, 2, 28), renewed.nextDueDate)
    }

    @Test
    fun `calculateFromStartDate computes upcoming due date and anchorDay without drift across multi-year monthly renewals`() {
        val calc = BillingDateCalculator.calculateFromStartDate(
            startDate = LocalDate.of(2024, 1, 31),
            cycleType = CycleType.MONTHLY,
            referenceToday = LocalDate.of(2026, 12, 10)
        )
        assertEquals(31, calc.anchorDay)
        assertEquals(LocalDate.of(2026, 12, 31), calc.nextDueDate)
        assertEquals(35, calc.cycleCount)
    }

    @Test
    fun `calculateFromStartDate advances one full cycle when startDate is today`() {
        val calc = BillingDateCalculator.calculateFromStartDate(
            startDate = LocalDate.of(2026, 12, 10),
            cycleType = CycleType.QUARTERLY,
            referenceToday = LocalDate.of(2026, 12, 10)
        )
        assertEquals(10, calc.anchorDay)
        assertEquals(LocalDate.of(2027, 3, 10), calc.nextDueDate)
        assertEquals(1, calc.cycleCount)
    }

    @Test
    fun `calculateFromStartDate keeps today when past subscription renewal anniversary falls on today`() {
        val calc = BillingDateCalculator.calculateFromStartDate(
            startDate = LocalDate.of(2025, 12, 10),
            cycleType = CycleType.YEARLY,
            referenceToday = LocalDate.of(2026, 12, 10)
        )
        assertEquals(10, calc.anchorDay)
        assertEquals(LocalDate.of(2026, 12, 10), calc.nextDueDate)
        assertEquals(1, calc.cycleCount)
    }

    @Test
    fun `calculateFromStartDate handles leap day yearly and custom days accurately`() {
        val yearlyLeap = BillingDateCalculator.calculateFromStartDate(
            startDate = LocalDate.of(2024, 2, 29),
            cycleType = CycleType.YEARLY,
            referenceToday = LocalDate.of(2026, 12, 10)
        )
        assertEquals(29, yearlyLeap.anchorDay)
        assertEquals(LocalDate.of(2027, 2, 28), yearlyLeap.nextDueDate)
        assertEquals(3, yearlyLeap.cycleCount)

        val custom90 = BillingDateCalculator.calculateFromStartDate(
            startDate = LocalDate.of(2026, 7, 1),
            cycleType = CycleType.CUSTOM_DAYS,
            customCycleDays = 90,
            referenceToday = LocalDate.of(2026, 12, 10)
        )
        assertEquals(LocalDate.of(2026, 12, 28), custom90.nextDueDate)
        assertEquals(2, custom90.cycleCount)
    }

    @Test
    fun `Subscription DEFAULT_CATEGORIES includes expanded categories and merges custom categories cleanly`() {
        assertTrue(Subscription.DEFAULT_CATEGORIES.contains("影视娱乐"))
        assertTrue(Subscription.DEFAULT_CATEGORIES.contains("手机号/通信"))
        assertTrue(Subscription.DEFAULT_CATEGORIES.contains("游戏会员"))
        assertTrue(Subscription.DEFAULT_CATEGORIES.contains("网络/服务器"))

        val displayCats = Subscription.resolveFilterCategories(listOf("影视娱乐", "信用卡年费", ""))
        assertTrue(displayCats.contains("手机号/通信"))
        assertTrue(displayCats.contains("信用卡年费"))
        assertEquals("其他", displayCats.last())
    }

    @Test
    fun `previousDueDate rolls back monthly, yearly leap, quarterly and custom days without drift`() {
        assertEquals(
            LocalDate.of(2027, 2, 28),
            BillingDateCalculator.previousDueDate(
                currentDueDate = LocalDate.of(2027, 3, 31),
                anchorDay = 31,
                cycleType = CycleType.MONTHLY
            )
        )
        assertEquals(
            LocalDate.of(2024, 2, 29),
            BillingDateCalculator.previousDueDate(
                currentDueDate = LocalDate.of(2025, 2, 28),
                anchorDay = 29,
                cycleType = CycleType.YEARLY
            )
        )
        assertEquals(
            LocalDate.of(2026, 2, 28),
            BillingDateCalculator.previousDueDate(
                currentDueDate = LocalDate.of(2026, 5, 30),
                anchorDay = 30,
                cycleType = CycleType.QUARTERLY
            )
        )
        assertEquals(
            LocalDate.of(2025, 11, 30),
            BillingDateCalculator.previousDueDate(
                currentDueDate = LocalDate.of(2026, 2, 28),
                anchorDay = 30,
                cycleType = CycleType.QUARTERLY
            )
        )
        assertEquals(
            LocalDate.of(2026, 1, 31),
            BillingDateCalculator.previousDueDate(
                currentDueDate = LocalDate.of(2026, 2, 14),
                anchorDay = 31,
                cycleType = CycleType.CUSTOM_DAYS,
                customCycleDays = 14
            )
        )
    }

    @Test
    fun `markRenewed clears pendingConfirmDueDate`() {
        val pendingSub = Subscription(
            id = 2L,
            name = "iCloud+",
            category = "云存储",
            priceCents = 2100L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2027, 3, 31),
            anchorDay = 31,
            pendingConfirm = true,
            pendingConfirmDueDate = LocalDate.of(2027, 2, 28)
        )

        val renewed = BillingDateCalculator.markRenewed(pendingSub, referenceToday = LocalDate.of(2027, 3, 2))
        assertFalse(renewed.pendingConfirm)
        assertNull(renewed.pendingConfirmDueDate)
    }
}

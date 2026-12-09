package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}

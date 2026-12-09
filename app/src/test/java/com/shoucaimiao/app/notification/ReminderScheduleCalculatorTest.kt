package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleCalculatorTest {

    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 6, 10)

    @Test
    fun `schedules today default reminder time when before 09_00, else tomorrow 09_00 for D-2 subscription`() {
        val d2Sub = Subscription(
            id = 1L,
            name = "B站",
            category = "影音娱乐",
            priceCents = 2500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(2)
        )

        val before9 = ZonedDateTime.of(2026, 6, 10, 8, 30, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 6, 10, 9, 0, 0, 0, zone).toInstant(),
            ReminderScheduleCalculator.nextTriggerInstant(listOf(d2Sub), before9, 9, 0)
        )

        val after9 = ZonedDateTime.of(2026, 6, 10, 9, 1, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 6, 11, 9, 0, 0, 0, zone).toInstant(),
            ReminderScheduleCalculator.nextTriggerInstant(listOf(d2Sub), after9, 9, 0)
        )
    }

    @Test
    fun `adds 20_00 evening reminder for D-1 and D-0 regular subscriptions`() {
        val d1Sub = Subscription(
            id = 2L,
            name = "iCloud",
            category = "云存储",
            priceCents = 2100L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(1)
        )

        val after9 = ZonedDateTime.of(2026, 6, 10, 9, 5, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 6, 10, 20, 0, 0, 0, zone).toInstant(),
            ReminderScheduleCalculator.nextTriggerInstant(listOf(d1Sub), after9, 9, 0)
        )
    }

    @Test
    fun `adds 12_30 noon and 20_00 evening reminders for D-1 and D-0 trial subscriptions`() {
        val trialD1 = Subscription(
            id = 3L,
            name = "Apple TV+",
            category = "影音娱乐",
            priceCents = 3500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(1),
            isTrial = true,
            trialEndDate = today.plusDays(1)
        )

        val morning = ZonedDateTime.of(2026, 6, 10, 9, 5, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 6, 10, 12, 30, 0, 0, zone).toInstant(),
            ReminderScheduleCalculator.nextTriggerInstant(listOf(trialD1), morning, 9, 0)
        )

        val afternoon = ZonedDateTime.of(2026, 6, 10, 12, 31, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 6, 10, 20, 0, 0, 0, zone).toInstant(),
            ReminderScheduleCalculator.nextTriggerInstant(listOf(trialD1), afternoon, 9, 0)
        )
    }

    @Test
    fun `picks earliest snoozedUntil when earlier than standard schedule slot`() {
        val snoozeTarget = ZonedDateTime.of(2026, 6, 10, 11, 0, 0, 0, zone).toInstant()
        val snoozedSub = Subscription(
            id = 4L,
            name = "会员",
            category = "其他",
            priceCents = 1500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = today.plusDays(2),
            snoozedUntil = snoozeTarget
        )

        val now = ZonedDateTime.of(2026, 6, 10, 9, 30, 0, 0, zone)
        assertEquals(
            snoozeTarget,
            ReminderScheduleCalculator.nextTriggerInstant(listOf(snoozedSub), now, 9, 0)
        )
    }
}

package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DueWindowEvaluatorTest {

    private val today = LocalDate.of(2026, 5, 10)
    private val zone = ZoneId.of("Asia/Shanghai")

    private fun sub(
        dueDate: LocalDate,
        status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
        isTrial: Boolean = false,
        trialEndDate: LocalDate? = null,
        snoozedUntil: ZonedDateTime? = null,
        pendingConfirm: Boolean = false
    ) = Subscription(
        id = 1L,
        name = "B站大会员",
        category = "影音娱乐",
        priceCents = 2500L,
        cycleType = CycleType.MONTHLY,
        nextDueDate = dueDate,
        status = status,
        isTrial = isTrial,
        trialEndDate = trialEndDate,
        snoozedUntil = snoozedUntil?.toInstant(),
        pendingConfirm = pendingConfirm
    )

    @Test
    fun `active subscription within 3 days or due today or overdue is pending`() {
        assertFalse(DueWindowEvaluator.isPending(sub(today.plusDays(4)), today))
        assertTrue(DueWindowEvaluator.isPending(sub(today.plusDays(3)), today))
        assertTrue(DueWindowEvaluator.isPending(sub(today.plusDays(2)), today))
        assertTrue(DueWindowEvaluator.isPending(sub(today.plusDays(1)), today))
        assertTrue(DueWindowEvaluator.isPending(sub(today), today))
        assertTrue(DueWindowEvaluator.isPending(sub(today.minusDays(1)), today))
        assertTrue(DueWindowEvaluator.isPending(sub(today.minusDays(10)), today))
    }

    @Test
    fun `cancelled and paused subscriptions are never pending`() {
        assertFalse(DueWindowEvaluator.isPending(sub(today, status = SubscriptionStatus.CANCELLED), today))
        assertFalse(DueWindowEvaluator.isPending(sub(today.minusDays(2), status = SubscriptionStatus.PAUSED), today))
    }

    @Test
    fun `trial subscription uses trialEndDate instead of nextDueDate for 3-day window`() {
        val trialEndingSoon = sub(
            dueDate = today.plusDays(30),
            isTrial = true,
            trialEndDate = today.plusDays(2)
        )
        assertTrue(DueWindowEvaluator.isPending(trialEndingSoon, today))
        assertEquals(2L, DueWindowEvaluator.daysUntilDue(trialEndingSoon, today))
    }

    @Test
    fun `shouldNotify respects active snooze window and resumes after snooze expires`() {
        val nowMorning = ZonedDateTime.of(2026, 5, 10, 10, 0, 0, 0, zone)
        val snoozedToEvening = ZonedDateTime.of(2026, 5, 10, 20, 0, 0, 0, zone)
        val item = sub(today.plusDays(1), snoozedUntil = snoozedToEvening)

        // Still pending in business list, but notification suppressed while snoozed
        assertTrue(DueWindowEvaluator.isPending(item, today))
        assertFalse(DueWindowEvaluator.shouldShowNotification(item, nowMorning.toInstant(), today))
        assertTrue(DueWindowEvaluator.shouldShowNotification(item, snoozedToEvening.toInstant(), today))
    }

    @Test
    fun `computeSnoozeUntil schedules 20_00 before 18_00, plus 2h between 18 and 20, and next morning after 20`() {
        val clickMorning = ZonedDateTime.of(2026, 5, 10, 9, 15, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 5, 10, 20, 0, 0, 0, zone).toInstant(),
            DueWindowEvaluator.computeSnoozeUntil(clickMorning, defaultHour = 9, defaultMinute = 0)
        )

        val click1830 = ZonedDateTime.of(2026, 5, 10, 18, 30, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 5, 10, 20, 30, 0, 0, zone).toInstant(),
            DueWindowEvaluator.computeSnoozeUntil(click1830, defaultHour = 9, defaultMinute = 0)
        )

        val clickNight = ZonedDateTime.of(2026, 5, 10, 20, 15, 0, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 5, 11, 9, 0, 0, 0, zone).toInstant(),
            DueWindowEvaluator.computeSnoozeUntil(clickNight, defaultHour = 9, defaultMinute = 0)
        )
    }

    @Test
    fun `pendingConfirm inside 3-day window uses pending notification only for mutual exclusion`() {
        val now = ZonedDateTime.of(2026, 5, 10, 10, 0, 0, 0, zone).toInstant()
        val item = sub(dueDate = today.plusDays(2), pendingConfirm = true)

        assertTrue(DueWindowEvaluator.isPendingConfirm(item))
        assertTrue(DueWindowEvaluator.shouldShowNotification(item, now, today))
        assertFalse(DueWindowEvaluator.shouldShowPendingConfirmNotification(item, now, today))
        assertTrue(DueWindowEvaluator.shouldShowAnyAlertNotification(item, now, today))
    }

    @Test
    fun `pendingConfirm outside 3-day window respects snooze and active status`() {
        val nowMorning = ZonedDateTime.of(2026, 5, 10, 10, 0, 0, 0, zone)
        val snoozedToEvening = ZonedDateTime.of(2026, 5, 10, 20, 0, 0, 0, zone)

        val activeUnSnoozed = sub(dueDate = today.plusDays(20), pendingConfirm = true)
        assertFalse(DueWindowEvaluator.shouldShowNotification(activeUnSnoozed, nowMorning.toInstant(), today))
        assertTrue(DueWindowEvaluator.shouldShowPendingConfirmNotification(activeUnSnoozed, nowMorning.toInstant(), today))
        assertTrue(DueWindowEvaluator.shouldShowAnyAlertNotification(activeUnSnoozed, nowMorning.toInstant(), today))

        val activeSnoozed = sub(
            dueDate = today.plusDays(20),
            pendingConfirm = true,
            snoozedUntil = snoozedToEvening
        )
        assertFalse(DueWindowEvaluator.shouldShowPendingConfirmNotification(activeSnoozed, nowMorning.toInstant(), today))
        assertFalse(DueWindowEvaluator.shouldShowAnyAlertNotification(activeSnoozed, nowMorning.toInstant(), today))
        assertTrue(DueWindowEvaluator.shouldShowPendingConfirmNotification(activeSnoozed, snoozedToEvening.toInstant(), today))

        val cancelled = sub(dueDate = today.plusDays(20), status = SubscriptionStatus.CANCELLED, pendingConfirm = true)
        assertFalse(DueWindowEvaluator.isPendingConfirm(cancelled))
        assertFalse(DueWindowEvaluator.shouldShowPendingConfirmNotification(cancelled, nowMorning.toInstant(), today))
        assertFalse(DueWindowEvaluator.shouldShowAnyAlertNotification(cancelled, nowMorning.toInstant(), today))

        val paused = sub(dueDate = today.plusDays(20), status = SubscriptionStatus.PAUSED, pendingConfirm = true)
        assertFalse(DueWindowEvaluator.isPendingConfirm(paused))
        assertFalse(DueWindowEvaluator.shouldShowPendingConfirmNotification(paused, nowMorning.toInstant(), today))

        val normalFuture = sub(dueDate = today.plusDays(20), pendingConfirm = false)
        assertFalse(DueWindowEvaluator.shouldShowPendingConfirmNotification(normalFuture, nowMorning.toInstant(), today))
        assertFalse(DueWindowEvaluator.shouldShowAnyAlertNotification(normalFuture, nowMorning.toInstant(), today))
    }
}

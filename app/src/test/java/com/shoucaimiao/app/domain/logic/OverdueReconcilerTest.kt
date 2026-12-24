package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OverdueReconcilerTest {

    @Test
    fun `auto-renew subscription past due rolls forward to next cycle and sets pendingConfirm`() {
        val sub = Subscription(
            id = 1L,
            name = "iCloud+ 200GB",
            category = "云存储",
            priceCents = 2100L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 1, 31),
            anchorDay = 31,
            autoRenew = true
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 2, 1))
        assertEquals(LocalDate.of(2026, 2, 28), reconciled.nextDueDate)
        assertTrue(reconciled.pendingConfirm)
        assertEquals(31, reconciled.anchorDay)
    }

    @Test
    fun `auto-renew subscription due TODAY is not prematurely rolled forward`() {
        val sub = Subscription(
            id = 2L,
            name = "iCloud+ 200GB",
            category = "云存储",
            priceCents = 2100L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 1, 31),
            anchorDay = 31,
            autoRenew = true
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 1, 31))
        assertEquals(LocalDate.of(2026, 1, 31), reconciled.nextDueDate)
        assertFalse(reconciled.pendingConfirm)
    }

    @Test
    fun `manual-renew subscription past due stays on original overdue date without pendingConfirm`() {
        val sub = Subscription(
            id = 3L,
            name = "京东PLUS",
            category = "生活会员",
            priceCents = 9900L,
            cycleType = CycleType.YEARLY,
            nextDueDate = LocalDate.of(2026, 1, 15),
            anchorDay = 15,
            autoRenew = false
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 1, 20))
        assertEquals(LocalDate.of(2026, 1, 15), reconciled.nextDueDate)
        assertFalse(reconciled.pendingConfirm)
    }

    @Test
    fun `auto-renew trial subscription past trialEndDate converts to regular cycle and flags pendingConfirm`() {
        val sub = Subscription(
            id = 4L,
            name = "ChatGPT Plus",
            category = "AI服务",
            priceCents = 14000L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 1, 31),
            anchorDay = 31,
            autoRenew = true,
            isTrial = true,
            trialEndDate = LocalDate.of(2026, 1, 31)
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 2, 1))
        assertFalse(reconciled.isTrial)
        assertNull(reconciled.trialEndDate)
        assertEquals(LocalDate.of(2026, 2, 28), reconciled.nextDueDate)
        assertTrue(reconciled.pendingConfirm)
    }

    @Test
    fun `cancelled subscription past due is untouched`() {
        val sub = Subscription(
            id = 5L,
            name = "已退订服务",
            category = "其他",
            priceCents = 1500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 1, 10),
            autoRenew = true,
            status = SubscriptionStatus.CANCELLED
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 2, 1))
        assertEquals(sub, reconciled)
    }

    @Test
    fun `reconcile captures single overdue due date as pendingConfirmDueDate`() {
        val sub = Subscription(
            id = 10L,
            name = "Spotify",
            category = "影视娱乐",
            priceCents = 1500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 12, 15),
            anchorDay = 15,
            autoRenew = true
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 12, 20))
        assertTrue(reconciled.pendingConfirm)
        assertEquals(LocalDate.of(2026, 12, 15), reconciled.pendingConfirmDueDate)
        assertEquals(LocalDate.of(2027, 1, 15), reconciled.nextDueDate)
    }

    @Test
    fun `reconcile captures most recent passed due date when jumping across two overdue cycles`() {
        val sub = Subscription(
            id = 11L,
            name = "Notion",
            category = "效率工具",
            priceCents = 6800L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 12, 15),
            anchorDay = 15,
            autoRenew = true
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2027, 2, 20))
        assertTrue(reconciled.pendingConfirm)
        assertEquals(LocalDate.of(2027, 2, 15), reconciled.pendingConfirmDueDate)
        assertEquals(LocalDate.of(2027, 3, 15), reconciled.nextDueDate)
    }

    @Test
    fun `reconcile trial rollover captures trialEndDate as pendingConfirmDueDate`() {
        val sub = Subscription(
            id = 12L,
            name = "Claude Pro",
            category = "AI服务",
            priceCents = 14500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 12, 30),
            anchorDay = 10,
            autoRenew = true,
            isTrial = true,
            trialEndDate = LocalDate.of(2026, 12, 10)
        )

        val reconciled = OverdueReconciler.reconcile(sub, today = LocalDate.of(2026, 12, 12))
        assertTrue(reconciled.pendingConfirm)
        assertFalse(reconciled.isTrial)
        assertNull(reconciled.trialEndDate)
        assertEquals(LocalDate.of(2026, 12, 10), reconciled.pendingConfirmDueDate)
        assertEquals(LocalDate.of(2027, 1, 10), reconciled.nextDueDate)
    }
}

package com.shoucaimiao.app.data.backup

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class BackupManagerTest {

    @Test
    fun `exportToJson and importFromJson round-trip subscriptions accurately`() {
        val t1 = Instant.ofEpochMilli(1_760_000_000_000L)
        val list = listOf(
            Subscription(
                id = 10L,
                name = "哔哩哔哩大会员",
                category = "影音娱乐",
                priceCents = 14800L,
                currency = "CNY",
                cycleType = CycleType.YEARLY,
                nextDueDate = LocalDate.of(2027, 2, 28),
                anchorDay = 29,
                autoRenew = true,
                isTrial = false,
                trialEndDate = null,
                payMethod = "微信自动扣费",
                cancelPath = "微信 -> 支付设置 -> 自动续费",
                note = "闰年2月29日开通",
                status = SubscriptionStatus.ACTIVE,
                pendingConfirm = false,
                source = SubscriptionSource.MANUAL,
                createdAt = t1,
                updatedAt = t1
            ),
            Subscription(
                id = 11L,
                name = "Apple One",
                category = "云存储",
                priceCents = 0L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 12, 20),
                anchorDay = 20,
                autoRenew = true,
                isTrial = true,
                trialEndDate = LocalDate.of(2026, 12, 20),
                status = SubscriptionStatus.ACTIVE,
                source = SubscriptionSource.AI,
                createdAt = t1,
                updatedAt = t1
            )
        )

        val json = BackupManager.exportToJson(list, exportedAt = t1)
        assertTrue(json.contains("哔哩哔哩大会员"))

        val importedResult = BackupManager.importFromJson(json)
        assertTrue(importedResult.isSuccess)
        val imported = importedResult.getOrThrow()
        assertEquals(2, imported.size)
        assertEquals(list[0].copy(id = 0L), imported[0].copy(id = 0L))
        assertEquals(list[1].copy(id = 0L), imported[1].copy(id = 0L))
    }

    @Test
    fun `importFromJson returns failure on malformed json`() {
        val badResult = BackupManager.importFromJson("{not-valid-json")
        assertTrue(badResult.isFailure)
    }
}

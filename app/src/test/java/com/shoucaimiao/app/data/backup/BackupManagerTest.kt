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
                name = "Club Sim",
                category = "手机号/通信",
                priceCents = 1500L,
                currency = "HKD",
                cycleType = CycleType.YEARLY,
                startDate = LocalDate.of(2024, 2, 29),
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
        assertTrue(json.contains("Club Sim"))
        assertTrue(json.contains("2024-02-29"))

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

    @Test
    fun `importFromJson remains backward compatible with schemaVersion 1 backups without startDate`() {
        val legacyV1Json = """
            {
              "schemaVersion": 1,
              "appName": "守财喵",
              "exportedAt": "2026-12-09T10:00:00Z",
              "subscriptions": [
                {
                  "id": 1,
                  "name": "旧版视频会员",
                  "category": "影音娱乐",
                  "priceCents": 2500,
                  "currency": "CNY",
                  "cycleType": "MONTHLY",
                  "nextDueDate": "2027-01-15",
                  "anchorDay": 15,
                  "autoRenew": true,
                  "isTrial": false,
                  "createdAtEpochMs": 1760000000000,
                  "updatedAtEpochMs": 1760000000000
                }
              ]
            }
        """.trimIndent()

        val result = BackupManager.importFromJson(legacyV1Json)
        assertTrue(result.isSuccess)
        val sub = result.getOrThrow().single()
        assertEquals(null, sub.startDate)
        assertEquals("影视娱乐", sub.category)
        assertEquals("CNY", sub.currency)
    }
}

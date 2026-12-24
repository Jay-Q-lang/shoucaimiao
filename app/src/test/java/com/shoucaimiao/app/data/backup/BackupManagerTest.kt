package com.shoucaimiao.app.data.backup

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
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

    @Test
    fun `exportToJson v3 and importBundleFromJson round-trip pendingConfirmDueDate and paymentRecords`() {
        val t1 = Instant.ofEpochMilli(1_760_000_000_000L)
        val t2 = Instant.ofEpochMilli(1_760_100_000_000L)
        val subs = listOf(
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
                status = SubscriptionStatus.ACTIVE,
                pendingConfirm = true,
                pendingConfirmDueDate = LocalDate.of(2026, 2, 28),
                source = SubscriptionSource.MANUAL,
                createdAt = t1,
                updatedAt = t2
            ),
            Subscription(
                id = 11L,
                name = "iCloud+",
                category = "云存储",
                priceCents = 600L,
                currency = "CNY",
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 12, 25),
                anchorDay = 25,
                autoRenew = true,
                status = SubscriptionStatus.ACTIVE,
                source = SubscriptionSource.MANUAL,
                createdAt = t1,
                updatedAt = t1
            )
        )
        val payments = listOf(
            PaymentRecord(
                id = 1L,
                subscriptionId = 10L,
                subscriptionName = "Club Sim",
                category = "手机号/通信",
                currency = "HKD",
                paidAmountCents = 1500L,
                exchangeRateToCny = BigDecimal("0.923456"),
                paidCnyCents = 1385L,
                billingDueDate = LocalDate.of(2026, 2, 28),
                paidDate = LocalDate.of(2026, 2, 28),
                source = PaymentRecordSource.AUTO_CONFIRM,
                note = "锁定汇率核对",
                createdAt = t1,
                updatedAt = t2
            ),
            PaymentRecord(
                id = 2L,
                subscriptionId = null,
                subscriptionName = "历史旧会员",
                category = "影音娱乐",
                currency = "USD",
                paidAmountCents = 999L,
                exchangeRateToCny = BigDecimal("7.250000"),
                paidCnyCents = 7243L,
                billingDueDate = null,
                paidDate = LocalDate.of(2025, 11, 12),
                source = PaymentRecordSource.MANUAL_ENTRY,
                note = "补记历史账单",
                createdAt = t1,
                updatedAt = t1
            )
        )

        val json = BackupManager.exportToJson(subs, payments, exportedAt = t2)
        val bundle = BackupManager.importBundleFromJson(json).getOrThrow()

        assertEquals(3, bundle.schemaVersion)
        assertTrue(bundle.hasPaymentsSection)
        assertEquals(2, bundle.subscriptions.size)
        val (clubKey, clubSub) = bundle.subscriptions[0]
        assertEquals(LocalDate.of(2026, 2, 28), clubSub.pendingConfirmDueDate)
        assertTrue(clubSub.pendingConfirm)

        assertEquals(2, bundle.payments.size)
        val p0 = bundle.payments[0]
        assertEquals(clubKey, p0.subscriptionExportKey)
        assertNull(p0.record.subscriptionId)
        assertEquals("Club Sim", p0.record.subscriptionName)
        assertEquals(BigDecimal("0.923456"), p0.record.exchangeRateToCny)
        assertEquals(1385L, p0.record.paidCnyCents)
        assertEquals(LocalDate.of(2026, 2, 28), p0.record.billingDueDate)
        assertEquals(LocalDate.of(2026, 2, 28), p0.record.paidDate)
        assertEquals(PaymentRecordSource.AUTO_CONFIRM, p0.record.source)
        assertEquals("锁定汇率核对", p0.record.note)
        assertEquals(t1, p0.record.createdAt)
        assertEquals(t2, p0.record.updatedAt)

        val p1 = bundle.payments[1]
        assertNull(p1.subscriptionExportKey)
        assertEquals("影视娱乐", p1.record.category)
        assertEquals("USD", p1.record.currency)
        assertEquals(BigDecimal("7.250000"), p1.record.exchangeRateToCny)
        assertEquals(7243L, p1.record.paidCnyCents)
        assertNull(p1.record.billingDueDate)
        assertEquals(PaymentRecordSource.MANUAL_ENTRY, p1.record.source)
        assertEquals("补记历史账单", p1.record.note)
    }

    @Test
    fun `importBundleFromJson accepts legacy v2 json without paymentRecords and marks hasPaymentsSection false`() {
        val legacyV2Json = """
            {
              "schemaVersion": 2,
              "appName": "守财喵",
              "exportedAt": "2026-12-13T10:00:00Z",
              "subscriptions": [
                {
                  "id": 7,
                  "name": "Netflix",
                  "category": "影视娱乐",
                  "priceCents": 9800,
                  "currency": "HKD",
                  "cycleType": "MONTHLY",
                  "startDate": "2026-01-01",
                  "nextDueDate": "2027-01-01",
                  "anchorDay": 1,
                  "autoRenew": true,
                  "isTrial": false,
                  "pendingConfirm": false,
                  "source": "MANUAL",
                  "createdAtEpochMs": 1760000000000,
                  "updatedAtEpochMs": 1760000000000
                }
              ]
            }
        """.trimIndent()

        val bundle = BackupManager.importBundleFromJson(legacyV2Json).getOrThrow()
        assertEquals(2, bundle.schemaVersion)
        assertFalse(bundle.hasPaymentsSection)
        assertEquals(1, bundle.subscriptions.size)
        assertNull(bundle.subscriptions[0].second.pendingConfirmDueDate)
        assertTrue(bundle.payments.isEmpty())
    }

    @Test
    fun `importBundleFromJson accepts v3 json with empty subscriptions and non-empty paymentRecords`() {
        val paymentsOnlyV3Json = """
            {
              "schemaVersion": 3,
              "appName": "守财喵",
              "exportedAt": "2026-12-24T12:00:00Z",
              "subscriptions": [],
              "paymentRecords": [
                {
                  "subscriptionExportKey": null,
                  "subscriptionName": "Old App A",
                  "category": "效率工具",
                  "currency": "CNY",
                  "paidAmountCents": 1800,
                  "exchangeRateToCny": "1.000000",
                  "paidCnyCents": 1800,
                  "billingDueDate": "2026-10-01",
                  "paidDate": "2026-10-01",
                  "source": "MANUAL_RENEW",
                  "note": "",
                  "createdAtEpochMs": 1760000000000,
                  "updatedAtEpochMs": 1760000000000
                },
                {
                  "subscriptionExportKey": null,
                  "subscriptionName": "Old App B",
                  "category": "AI服务",
                  "currency": "USD",
                  "paidAmountCents": 2000,
                  "exchangeRateToCny": "7.200000",
                  "paidCnyCents": 14400,
                  "billingDueDate": null,
                  "paidDate": "2026-11-15",
                  "source": "MANUAL_ENTRY",
                  "note": "legacy",
                  "createdAtEpochMs": 1760000000000,
                  "updatedAtEpochMs": 1760000000000
                }
              ]
            }
        """.trimIndent()

        val bundle = BackupManager.importBundleFromJson(paymentsOnlyV3Json).getOrThrow()
        assertEquals(3, bundle.schemaVersion)
        assertTrue(bundle.hasPaymentsSection)
        assertTrue(bundle.subscriptions.isEmpty())
        assertEquals(2, bundle.payments.size)
        assertEquals("Old App A", bundle.payments[0].record.subscriptionName)
        assertEquals(14400L, bundle.payments[1].record.paidCnyCents)
    }

    @Test
    fun `dedupKeyFor normalizes name whitespace and currency case and avoids delimiter collisions`() {
        val base = PaymentRecord(
            subscriptionName = "  Netflix  ",
            category = "影视娱乐",
            currency = "hkd",
            paidAmountCents = 7800L,
            exchangeRateToCny = BigDecimal("0.930000"),
            paidCnyCents = 7254L,
            billingDueDate = LocalDate.of(2026, 12, 1),
            paidDate = LocalDate.of(2026, 12, 1),
            source = PaymentRecordSource.AUTO_CONFIRM
        )
        val normalized = base.copy(
            subscriptionName = "Netflix",
            currency = "HKD",
            note = "different note",
            exchangeRateToCny = BigDecimal("0.910000"),
            paidCnyCents = 7098L
        )
        assertEquals(BackupManager.dedupKeyFor(base), BackupManager.dedupKeyFor(normalized))

        val differentSource = normalized.copy(source = PaymentRecordSource.MANUAL_RENEW)
        assertNotEquals(BackupManager.dedupKeyFor(base), BackupManager.dedupKeyFor(differentSource))

        val pipeNameA = base.copy(subscriptionName = "A|2026-12-01", paidDate = LocalDate.of(2026, 12, 1))
        val pipeNameB = base.copy(subscriptionName = "A", paidDate = LocalDate.of(2026, 12, 2))
        assertNotEquals(BackupManager.dedupKeyFor(pipeNameA), BackupManager.dedupKeyFor(pipeNameB))
    }
}

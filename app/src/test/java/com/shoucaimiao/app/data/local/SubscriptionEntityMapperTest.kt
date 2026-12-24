package com.shoucaimiao.app.data.local

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class SubscriptionEntityMapperTest {

    @Test
    fun `round-trip Subscription to SubscriptionEntity preserves all fields including currency, source and trial`() {
        val created = Instant.ofEpochMilli(1_760_000_000_000L)
        val updated = Instant.ofEpochMilli(1_760_000_500_000L)
        val snoozed = Instant.ofEpochMilli(1_760_010_000_000L)
        val original = Subscription(
            id = 42L,
            name = "Club Sim 保号",
            category = "手机号/通信",
            priceCents = 1500L,
            currency = "HKD",
            cycleType = CycleType.YEARLY,
            customCycleDays = null,
            startDate = LocalDate.of(2025, 3, 15),
            nextDueDate = LocalDate.of(2027, 3, 15),
            anchorDay = 15,
            autoRenew = true,
            isTrial = true,
            trialEndDate = LocalDate.of(2026, 7, 15),
            payMethod = "信用卡自动扣款",
            cancelPath = "设置 -> Billing -> Cancel plan",
            note = "主力模型",
            status = SubscriptionStatus.ACTIVE,
            pendingConfirm = true,
            snoozedUntil = snoozed,
            source = SubscriptionSource.AI,
            createdAt = created,
            updatedAt = updated
        )

        val entity = original.toEntity()
        val restored = entity.toDomain()

        assertEquals(original, restored)
    }

    @Test
    fun `round-trip Subscription to SubscriptionEntity preserves pendingConfirmDueDate`() {
        val created = Instant.ofEpochMilli(1_760_000_000_000L)
        val updated = Instant.ofEpochMilli(1_760_000_500_000L)
        val pendingDate = LocalDate.of(2026, 7, 15)
        val withPendingDate = Subscription(
            id = 7L,
            name = "Netflix",
            category = "影视娱乐",
            priceCents = 4900L,
            currency = "CNY",
            cycleType = CycleType.MONTHLY,
            nextDueDate = LocalDate.of(2026, 8, 15),
            anchorDay = 15,
            pendingConfirm = true,
            pendingConfirmDueDate = pendingDate,
            createdAt = created,
            updatedAt = updated
        )

        val entityWithDate = withPendingDate.toEntity()
        assertEquals(pendingDate, entityWithDate.pendingConfirmDueDate)
        assertEquals(pendingDate, entityWithDate.toDomain().pendingConfirmDueDate)

        val withoutPendingDate = withPendingDate.copy(
            pendingConfirm = false,
            pendingConfirmDueDate = null
        )
        assertEquals(null, withoutPendingDate.toEntity().toDomain().pendingConfirmDueDate)
    }

    @Test
    fun `Converters serialize and deserialize LocalDate, Instant and Enums safely`() {
        val converters = Converters()
        val date = LocalDate.of(2026, 2, 28)
        assertEquals(date, converters.toLocalDate(converters.fromLocalDate(date)))

        val instant = Instant.ofEpochMilli(1_765_000_123_456L)
        assertEquals(instant, converters.toInstant(converters.fromInstant(instant)))

        assertEquals(CycleType.QUARTERLY, converters.toCycleType(converters.fromCycleType(CycleType.QUARTERLY)))
        assertEquals(SubscriptionStatus.PAUSED, converters.toStatus(converters.fromStatus(SubscriptionStatus.PAUSED)))
        assertEquals(SubscriptionSource.AI, converters.toSource(converters.fromSource(SubscriptionSource.AI)))
    }
}

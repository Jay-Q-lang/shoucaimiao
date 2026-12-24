package com.shoucaimiao.app.data.local

import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class PaymentRecordEntityAndMigrationTest {

    @Test
    fun `round-trip PaymentRecord preserves null subscriptionId, normalized category, 6-scale rate and all fields`() {
        val created = Instant.ofEpochMilli(1_760_100_000_000L)
        val updated = Instant.ofEpochMilli(1_760_100_500_000L)
        val rate = BigDecimal("7.250000")
        val original = PaymentRecord(
            id = 12L,
            subscriptionId = null,
            subscriptionName = "ChatGPT Plus",
            category = "影音娱乐",
            currency = "USD",
            paidAmountCents = 2000L,
            exchangeRateToCny = rate,
            paidCnyCents = 14500L,
            billingDueDate = LocalDate.of(2026, 12, 20),
            paidDate = LocalDate.of(2026, 12, 21),
            source = PaymentRecordSource.AUTO_CONFIRM,
            note = "12月续费扣款",
            createdAt = created,
            updatedAt = updated
        )

        val entity = original.toEntity()
        assertNull(entity.subscriptionId)
        assertEquals("影视娱乐", entity.category)
        assertEquals(6, entity.exchangeRateToCny.scale())
        assertEquals(rate, entity.exchangeRateToCny)

        val restored = entity.toDomain()
        assertEquals(original.copy(category = "影视娱乐"), restored)
        assertEquals(6, restored.exchangeRateToCny.scale())
        assertEquals(14500L, restored.paidCnyCents)
        assertEquals(LocalDate.of(2026, 12, 20), restored.billingDueDate)
        assertEquals(LocalDate.of(2026, 12, 21), restored.paidDate)
        assertEquals(PaymentRecordSource.AUTO_CONFIRM, restored.source)
        assertEquals("12月续费扣款", restored.note)
    }

    @Test
    fun `PaymentRecordEntity toDomain normalizes legacy and English categories directly from storage`() {
        val now = Instant.ofEpochMilli(1_760_200_000_000L)
        val entity = PaymentRecordEntity(
            id = 5L,
            subscriptionId = 99L,
            subscriptionName = "Claude Pro",
            category = "AI Services",
            currency = "USD",
            paidAmountCents = 2000L,
            exchangeRateToCny = BigDecimal("7.230000"),
            paidCnyCents = 14460L,
            billingDueDate = null,
            paidDate = LocalDate.of(2026, 12, 1),
            source = PaymentRecordSource.MANUAL_ENTRY,
            note = "手动补记",
            createdAt = now,
            updatedAt = now
        )

        val domain = entity.toDomain()
        assertEquals(99L, domain.subscriptionId)
        assertEquals("AI服务", domain.category)
        assertNull(domain.billingDueDate)
        assertEquals(6, domain.exchangeRateToCny.scale())
        assertEquals(BigDecimal("7.230000"), domain.exchangeRateToCny)
    }

    @Test
    fun `Converters round-trip BigDecimal and fall back to ONE on blank or corrupt text`() {
        val converters = Converters()
        val usdRate = BigDecimal("7.250000")
        val krwRate = BigDecimal("0.005200")

        val usdEncoded = converters.fromBigDecimal(usdRate)
        assertEquals("7.250000", usdEncoded)
        val usdDecoded = converters.toBigDecimal(usdEncoded)
        assertEquals(usdRate, usdDecoded)
        assertEquals(6, usdDecoded.scale())

        val krwEncoded = converters.fromBigDecimal(krwRate)
        assertEquals("0.005200", krwEncoded)
        assertEquals(krwRate, converters.toBigDecimal(krwEncoded))

        assertEquals(BigDecimal.ONE, converters.toBigDecimal(""))
        assertEquals(BigDecimal.ONE, converters.toBigDecimal("   "))
        assertEquals(BigDecimal.ONE, converters.toBigDecimal("not-a-number"))
    }

    @Test
    fun `Converters round-trip PaymentRecordSource and fall back to MANUAL_ENTRY on unknown text`() {
        val converters = Converters()
        PaymentRecordSource.entries.forEach { source ->
            assertEquals(source, converters.toPaymentRecordSource(converters.fromPaymentRecordSource(source)))
        }
        assertEquals(PaymentRecordSource.MANUAL_ENTRY, converters.toPaymentRecordSource("UNKNOWN_FUTURE_SOURCE"))
        assertEquals(PaymentRecordSource.MANUAL_ENTRY, converters.toPaymentRecordSource(""))
    }

    @Test
    fun `MIGRATION_2_3 adds pendingConfirmDueDate, creates payment_records with indices and has no cascade FK`() {
        assertEquals(2, AppDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AppDatabase.MIGRATION_2_3.endVersion)

        val statements = AppDatabase.MIGRATION_2_3_STATEMENTS
        val joinedUpper = statements.joinToString("\n").uppercase()

        assertTrue(
            "Expected ALTER TABLE for pendingConfirmDueDate",
            statements.any {
                it.trim().equals(
                    "ALTER TABLE subscriptions ADD COLUMN pendingConfirmDueDate TEXT",
                    ignoreCase = true
                )
            }
        )
        assertTrue(
            "Expected CREATE TABLE payment_records",
            statements.any { it.contains("CREATE TABLE IF NOT EXISTS `payment_records`") }
        )
        assertTrue(
            "Expected index on paidDate",
            statements.any {
                it.contains("CREATE INDEX IF NOT EXISTS `index_payment_records_paidDate` ON `payment_records` (`paidDate`)")
            }
        )
        assertTrue(
            "Expected index on subscriptionId",
            statements.any {
                it.contains("CREATE INDEX IF NOT EXISTS `index_payment_records_subscriptionId` ON `payment_records` (`subscriptionId`)")
            }
        )
        assertFalse(
            "payment_records must not define ON DELETE CASCADE",
            joinedUpper.contains("ON DELETE CASCADE")
        )
        assertFalse(
            "payment_records must not define any FOREIGN KEY constraint",
            joinedUpper.contains("FOREIGN KEY")
        )
    }
}

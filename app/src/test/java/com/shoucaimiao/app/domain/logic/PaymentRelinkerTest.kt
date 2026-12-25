package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class PaymentRelinkerTest {

    private fun sub(id: Long, name: String): Subscription = Subscription(
        id = id,
        name = name,
        category = "影视娱乐",
        priceCents = 1500L,
        cycleType = CycleType.MONTHLY,
        nextDueDate = LocalDate.of(2027, 1, 15)
    )

    private fun payment(
        id: Long,
        subscriptionId: Long?,
        subscriptionName: String,
        category: String = "影视娱乐",
        currency: String = "CNY",
        paidAmountCents: Long = 1500L,
        exchangeRateToCny: BigDecimal = BigDecimal("1.000000"),
        paidCnyCents: Long = 1500L,
        billingDueDate: LocalDate? = LocalDate.of(2026, 12, 15),
        paidDate: LocalDate = LocalDate.of(2026, 12, 15),
        source: PaymentRecordSource = PaymentRecordSource.AUTO_CONFIRM,
        note: String = "",
        createdAt: Instant = Instant.parse("2026-12-15T08:00:00Z"),
        updatedAt: Instant = Instant.parse("2026-12-15T08:05:00Z")
    ): PaymentRecord = PaymentRecord(
        id = id,
        subscriptionId = subscriptionId,
        subscriptionName = subscriptionName,
        category = category,
        currency = currency,
        paidAmountCents = paidAmountCents,
        exchangeRateToCny = exchangeRateToCny,
        paidCnyCents = paidCnyCents,
        billingDueDate = billingDueDate,
        paidDate = paidDate,
        source = source,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    @Test
    fun `relinkAfterSubscriptionReplace remaps unique exact trimmed and case insensitive name matches`() {
        val oldSubs = listOf(
            sub(id = 1L, name = "Netflix"),
            sub(id = 2L, name = "  Club Sim "),
            sub(id = 3L, name = "Spotify")
        )
        val newSubs = listOf(
            sub(id = 101L, name = "Netflix"),
            sub(id = 102L, name = "club sim"),
            sub(id = 103L, name = "  SPOTIFY  ")
        )
        val payments = listOf(
            payment(id = 10L, subscriptionId = 1L, subscriptionName = "Netflix"),
            payment(id = 11L, subscriptionId = 2L, subscriptionName = "Old Alias"),
            payment(id = 12L, subscriptionId = 3L, subscriptionName = "Spotify")
        )

        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, payments)

        assertEquals(listOf(101L, 102L, 103L), relinked.map { it.subscriptionId })
    }

    @Test
    fun `relinkAfterSubscriptionReplace clears subscriptionId when new subscriptions have duplicate names`() {
        val oldSubs = listOf(sub(id = 5L, name = "Netflix"))
        val newSubs = listOf(
            sub(id = 201L, name = "Netflix"),
            sub(id = 202L, name = "  netflix ")
        )
        val payments = listOf(
            payment(id = 20L, subscriptionId = 5L, subscriptionName = "Netflix")
        )

        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, payments)

        assertNull(relinked.single().subscriptionId)
    }

    @Test
    fun `relinkAfterSubscriptionReplace clears subscriptionId when subscription is missing from new backup`() {
        val oldSubs = listOf(
            sub(id = 7L, name = "Deleted App"),
            sub(id = 8L, name = "Kept App")
        )
        val newSubs = listOf(sub(id = 301L, name = "Kept App"))
        val payments = listOf(
            payment(id = 30L, subscriptionId = 7L, subscriptionName = "Deleted App"),
            payment(id = 31L, subscriptionId = 8L, subscriptionName = "Kept App")
        )

        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, payments)

        assertNull(relinked[0].subscriptionId)
        assertEquals(301L, relinked[1].subscriptionId)
    }

    @Test
    fun `relinkAfterSubscriptionReplace keeps null subscriptionId even if payment name matches a new subscription`() {
        val oldSubs = listOf(sub(id = 9L, name = "Netflix"))
        val newSubs = listOf(sub(id = 401L, name = "Netflix"))
        val payments = listOf(
            payment(id = 40L, subscriptionId = null, subscriptionName = "Netflix")
        )

        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, payments)

        assertNull(relinked.single().subscriptionId)
    }

    @Test
    fun `relinkAfterSubscriptionReplace clears subscriptionId when oldId is missing from oldSubscriptions`() {
        val oldSubs = listOf(sub(id = 12L, name = "Other Sub"))
        val newSubs = listOf(
            sub(id = 501L, name = "Netflix"),
            sub(id = 502L, name = "Other Sub")
        )
        val payments = listOf(
            payment(id = 50L, subscriptionId = 999L, subscriptionName = "Netflix")
        )

        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, payments)

        assertNull(relinked.single().subscriptionId)
    }

    @Test
    fun `relinkAfterSubscriptionReplace preserves all other payment fields untouched`() {
        val created = Instant.parse("2026-11-10T01:02:03Z")
        val updated = Instant.parse("2026-11-11T04:05:06Z")
        val original = payment(
            id = 60L,
            subscriptionId = 15L,
            subscriptionName = "Club Sim HK",
            category = "手机号/通信",
            currency = "HKD",
            paidAmountCents = 1500L,
            exchangeRateToCny = BigDecimal("0.931250"),
            paidCnyCents = 1397L,
            billingDueDate = LocalDate.of(2026, 11, 10),
            paidDate = LocalDate.of(2026, 11, 12),
            source = PaymentRecordSource.MANUAL_RENEW,
            note = "annual保号",
            createdAt = created,
            updatedAt = updated
        )
        val oldSubs = listOf(sub(id = 15L, name = "Club Sim"))
        val newSubs = listOf(sub(id = 601L, name = "Club Sim"))

        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, listOf(original)).single()

        assertEquals(original.copy(subscriptionId = 601L), relinked)
        assertEquals(60L, relinked.id)
        assertEquals(601L, relinked.subscriptionId)
        assertEquals("Club Sim HK", relinked.subscriptionName)
        assertEquals("手机号/通信", relinked.category)
        assertEquals("HKD", relinked.currency)
        assertEquals(1500L, relinked.paidAmountCents)
        assertEquals(BigDecimal("0.931250"), relinked.exchangeRateToCny)
        assertEquals(1397L, relinked.paidCnyCents)
        assertEquals(LocalDate.of(2026, 11, 10), relinked.billingDueDate)
        assertEquals(LocalDate.of(2026, 11, 12), relinked.paidDate)
        assertEquals(PaymentRecordSource.MANUAL_RENEW, relinked.source)
        assertEquals("annual保号", relinked.note)
        assertEquals(created, relinked.createdAt)
        assertEquals(updated, relinked.updatedAt)
    }

    @Test
    fun `relinkAfterSubscriptionReplace handles blank names and empty payments safely`() {
        val oldSubs = listOf(sub(id = 1L, name = "   "))
        val newSubs = listOf(sub(id = 701L, name = "   "))
        val payments = listOf(payment(id = 70L, subscriptionId = 1L, subscriptionName = "Blank"))

        assertEquals(emptyList<PaymentRecord>(), PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, emptyList()))
        assertNull(PaymentRelinker.relinkAfterSubscriptionReplace(oldSubs, newSubs, payments).single().subscriptionId)
    }
}

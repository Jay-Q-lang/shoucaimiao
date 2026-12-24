package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

object PaymentRecordFactory {

    private val CNY_RATE = BigDecimal("1.000000")

    private fun normalizeRate(currency: String, rawRate: BigDecimal): BigDecimal {
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        if (normCurrency == "CNY") return CNY_RATE
        val safeRate = if (rawRate > BigDecimal.ZERO) rawRate else BigDecimal.ONE
        return safeRate.setScale(6, RoundingMode.HALF_UP)
    }

    fun computeCnyCents(
        paidAmountCents: Long,
        currency: String,
        exchangeRateToCny: BigDecimal
    ): Long {
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        if (normCurrency == "CNY") return paidAmountCents
        val rate = normalizeRate(normCurrency, exchangeRateToCny)
        return BigDecimal.valueOf(paidAmountCents)
            .multiply(rate)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun fromManualRenew(
        subscription: Subscription,
        today: LocalDate,
        rateTable: ExchangeRateTable,
        now: Instant = Instant.now()
    ): PaymentRecord? {
        if (subscription.priceCents <= 0L) return null
        val normCurrency = CurrencyCatalog.normalizeCode(subscription.currency)
        val rate = normalizeRate(normCurrency, rateTable.rateToCny(normCurrency))
        val cnyCents = computeCnyCents(subscription.priceCents, normCurrency, rate)
        return PaymentRecord(
            id = 0L,
            subscriptionId = subscription.id.takeIf { it > 0L },
            subscriptionName = subscription.name,
            category = subscription.category.ifBlank { "其他" },
            currency = normCurrency,
            paidAmountCents = subscription.priceCents,
            exchangeRateToCny = rate,
            paidCnyCents = cnyCents,
            billingDueDate = subscription.effectiveDueDate,
            paidDate = today,
            source = PaymentRecordSource.MANUAL_RENEW,
            note = "",
            createdAt = now,
            updatedAt = now
        )
    }

    fun fromAutoConfirm(
        subscription: Subscription,
        today: LocalDate,
        rateTable: ExchangeRateTable,
        now: Instant = Instant.now()
    ): PaymentRecord? {
        if (subscription.priceCents <= 0L) return null
        val normCurrency = CurrencyCatalog.normalizeCode(subscription.currency)
        val rate = normalizeRate(normCurrency, rateTable.rateToCny(normCurrency))
        val cnyCents = computeCnyCents(subscription.priceCents, normCurrency, rate)
        val anchorDay = if (subscription.cycleType == CycleType.CUSTOM_DAYS) {
            subscription.nextDueDate.dayOfMonth
        } else {
            subscription.anchorDay
        }
        val coveredDueDate = subscription.pendingConfirmDueDate
            ?: BillingDateCalculator.previousDueDate(
                currentDueDate = subscription.nextDueDate,
                anchorDay = anchorDay,
                cycleType = subscription.cycleType,
                customCycleDays = subscription.customCycleDays
            )
        val paidDate = if (coveredDueDate.isAfter(today)) today else coveredDueDate
        return PaymentRecord(
            id = 0L,
            subscriptionId = subscription.id.takeIf { it > 0L },
            subscriptionName = subscription.name,
            category = subscription.category.ifBlank { "其他" },
            currency = normCurrency,
            paidAmountCents = subscription.priceCents,
            exchangeRateToCny = rate,
            paidCnyCents = cnyCents,
            billingDueDate = coveredDueDate,
            paidDate = paidDate,
            source = PaymentRecordSource.AUTO_CONFIRM,
            note = "",
            createdAt = now,
            updatedAt = now
        )
    }

    fun fromManualEntry(
        subscriptionId: Long?,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String,
        rateTable: ExchangeRateTable,
        now: Instant = Instant.now()
    ): PaymentRecord {
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        val rate = normalizeRate(normCurrency, rateTable.rateToCny(normCurrency))
        val cnyCents = computeCnyCents(paidAmountCents, normCurrency, rate)
        return PaymentRecord(
            id = 0L,
            subscriptionId = subscriptionId,
            subscriptionName = subscriptionName.trim(),
            category = category.trim().ifBlank { "其他" },
            currency = normCurrency,
            paidAmountCents = paidAmountCents,
            exchangeRateToCny = rate,
            paidCnyCents = cnyCents,
            billingDueDate = null,
            paidDate = paidDate,
            source = PaymentRecordSource.MANUAL_ENTRY,
            note = note.trim(),
            createdAt = now,
            updatedAt = now
        )
    }

    fun applyEdit(
        existing: PaymentRecord,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String,
        rateTable: ExchangeRateTable,
        now: Instant = Instant.now()
    ): PaymentRecord {
        val oldCurrency = CurrencyCatalog.normalizeCode(existing.currency)
        val newCurrency = CurrencyCatalog.normalizeCode(currency)
        val rate = if (newCurrency == oldCurrency) {
            normalizeRate(newCurrency, existing.exchangeRateToCny)
        } else {
            normalizeRate(newCurrency, rateTable.rateToCny(newCurrency))
        }
        val cnyCents = computeCnyCents(paidAmountCents, newCurrency, rate)
        return existing.copy(
            subscriptionName = subscriptionName.trim(),
            category = category.trim().ifBlank { "其他" },
            currency = newCurrency,
            paidAmountCents = paidAmountCents,
            exchangeRateToCny = rate,
            paidCnyCents = cnyCents,
            paidDate = paidDate,
            note = note.trim(),
            updatedAt = now
        )
    }
}

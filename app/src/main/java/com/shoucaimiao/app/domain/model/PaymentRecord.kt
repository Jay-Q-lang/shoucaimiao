package com.shoucaimiao.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

enum class PaymentRecordSource {
    MANUAL_RENEW,
    AUTO_CONFIRM,
    MANUAL_ENTRY
}

data class PaymentRecord(
    val id: Long = 0L,
    val subscriptionId: Long? = null,
    val subscriptionName: String,
    val category: String,
    val currency: String = "CNY",
    val paidAmountCents: Long,
    val exchangeRateToCny: BigDecimal,
    val paidCnyCents: Long,
    val billingDueDate: LocalDate? = null,
    val paidDate: LocalDate,
    val source: PaymentRecordSource = PaymentRecordSource.MANUAL_RENEW,
    val note: String = "",
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
) {
    val paidCnyYuan: BigDecimal
        get() = BigDecimal.valueOf(paidCnyCents).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)

    val formattedCnyYuan: String
        get() {
            val stripped = paidCnyYuan.stripTrailingZeros()
            return if (stripped.scale() <= 0) {
                stripped.toPlainString()
            } else {
                paidCnyYuan.toPlainString()
            }
        }

    val formattedOriginalPrice: String
        get() = CurrencyCatalog.formatOriginalPrice(paidAmountCents, currency)
}

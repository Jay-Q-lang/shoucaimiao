package com.shoucaimiao.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "payment_records",
    indices = [
        Index(value = ["paidDate"], name = "index_payment_records_paidDate"),
        Index(value = ["subscriptionId"], name = "index_payment_records_subscriptionId")
    ]
)
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true)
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
    val createdAt: Instant,
    val updatedAt: Instant
)

fun PaymentRecordEntity.toDomain(): PaymentRecord = PaymentRecord(
    id = id,
    subscriptionId = subscriptionId,
    subscriptionName = subscriptionName,
    category = Subscription.normalizeCategory(category),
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

fun PaymentRecord.toEntity(): PaymentRecordEntity = PaymentRecordEntity(
    id = id,
    subscriptionId = subscriptionId,
    subscriptionName = subscriptionName,
    category = Subscription.normalizeCategory(category),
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

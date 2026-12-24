package com.shoucaimiao.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val category: String,
    val priceCents: Long,
    val currency: String = "CNY",
    val cycleType: CycleType,
    val customCycleDays: Int? = null,
    val startDate: LocalDate? = null,
    val nextDueDate: LocalDate,
    val anchorDay: Int,
    val autoRenew: Boolean,
    val isTrial: Boolean,
    val trialEndDate: LocalDate? = null,
    val payMethod: String = "",
    val cancelPath: String = "",
    val note: String = "",
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val pendingConfirm: Boolean = false,
    val pendingConfirmDueDate: LocalDate? = null,
    val snoozedUntil: Instant? = null,
    val source: SubscriptionSource = SubscriptionSource.MANUAL,
    val createdAt: Instant,
    val updatedAt: Instant
)

fun SubscriptionEntity.toDomain(): Subscription = Subscription(
    id = id,
    name = name,
    category = Subscription.normalizeCategory(category),
    priceCents = priceCents,
    currency = currency,
    cycleType = cycleType,
    customCycleDays = customCycleDays,
    startDate = startDate,
    nextDueDate = nextDueDate,
    anchorDay = anchorDay,
    autoRenew = autoRenew,
    isTrial = isTrial,
    trialEndDate = trialEndDate,
    payMethod = payMethod,
    cancelPath = cancelPath,
    note = note,
    status = status,
    pendingConfirm = pendingConfirm,
    pendingConfirmDueDate = pendingConfirmDueDate,
    snoozedUntil = snoozedUntil,
    source = source,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Subscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
    id = id,
    name = name,
    category = Subscription.normalizeCategory(category),
    priceCents = priceCents,
    currency = currency,
    cycleType = cycleType,
    customCycleDays = customCycleDays,
    startDate = startDate,
    nextDueDate = nextDueDate,
    anchorDay = anchorDay,
    autoRenew = autoRenew,
    isTrial = isTrial,
    trialEndDate = trialEndDate,
    payMethod = payMethod,
    cancelPath = cancelPath,
    note = note,
    status = status,
    pendingConfirm = pendingConfirm,
    pendingConfirmDueDate = pendingConfirmDueDate,
    snoozedUntil = snoozedUntil,
    source = source,
    createdAt = createdAt,
    updatedAt = updatedAt
)

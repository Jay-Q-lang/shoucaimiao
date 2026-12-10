package com.shoucaimiao.app.data.backup

import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 2,
    val appName: String = "守财喵",
    val exportedAt: String,
    val subscriptions: List<BackupSubscriptionDto>
)

@Serializable
data class BackupSubscriptionDto(
    val id: Long = 0L,
    val name: String,
    val category: String = "其他",
    val priceCents: Long,
    val currency: String = "CNY",
    val cycleType: CycleType = CycleType.MONTHLY,
    val customCycleDays: Int? = null,
    val startDate: String? = null,
    val nextDueDate: String,
    val anchorDay: Int,
    val autoRenew: Boolean = true,
    val isTrial: Boolean = false,
    val trialEndDate: String? = null,
    val payMethod: String = "",
    val cancelPath: String = "",
    val note: String = "",
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val pendingConfirm: Boolean = false,
    val source: SubscriptionSource = SubscriptionSource.MANUAL,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

object BackupManager {

    private val jsonFormat = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportToJson(
        subscriptions: List<Subscription>,
        exportedAt: Instant = Instant.now()
    ): String {
        val payload = BackupPayload(
            schemaVersion = 2,
            appName = "守财喵",
            exportedAt = exportedAt.toString(),
            subscriptions = subscriptions.map { it.toBackupDto() }
        )
        return jsonFormat.encodeToString(payload)
    }

    fun importFromJson(jsonText: String): Result<List<Subscription>> {
        return runCatching {
            val payload = jsonFormat.decodeFromString<BackupPayload>(jsonText)
            payload.subscriptions.map { it.toDomain() }
        }
    }

    private fun Subscription.toBackupDto(): BackupSubscriptionDto = BackupSubscriptionDto(
        id = id,
        name = name,
        category = category,
        priceCents = priceCents,
        currency = currency,
        cycleType = cycleType,
        customCycleDays = customCycleDays,
        startDate = startDate?.toString(),
        nextDueDate = nextDueDate.toString(),
        anchorDay = anchorDay,
        autoRenew = autoRenew,
        isTrial = isTrial,
        trialEndDate = trialEndDate?.toString(),
        payMethod = payMethod,
        cancelPath = cancelPath,
        note = note,
        status = status,
        pendingConfirm = pendingConfirm,
        source = source,
        createdAtEpochMs = createdAt.toEpochMilli(),
        updatedAtEpochMs = updatedAt.toEpochMilli()
    )

    private fun BackupSubscriptionDto.toDomain(): Subscription {
        val parsedStartDate = startDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val parsedNextDue = LocalDate.parse(nextDueDate)
        val parsedTrialEnd = trialEndDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val safeName = name.trim().ifEmpty {
            throw IllegalArgumentException("订阅名称不能为空")
        }
        return Subscription(
            id = 0L,
            name = safeName,
            category = Subscription.normalizeCategory(category),
            priceCents = priceCents.coerceAtLeast(0L),
            currency = currency.ifBlank { "CNY" }.uppercase(),
            cycleType = cycleType,
            customCycleDays = if (cycleType == CycleType.CUSTOM_DAYS) {
                (customCycleDays ?: 30).coerceAtLeast(1)
            } else {
                null
            },
            startDate = parsedStartDate,
            nextDueDate = parsedNextDue,
            anchorDay = anchorDay.coerceIn(1, 31),
            autoRenew = autoRenew,
            isTrial = isTrial,
            trialEndDate = if (isTrial) (parsedTrialEnd ?: parsedNextDue) else null,
            payMethod = payMethod,
            cancelPath = cancelPath,
            note = note,
            status = status,
            pendingConfirm = pendingConfirm,
            snoozedUntil = null,
            source = source,
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            updatedAt = Instant.ofEpochMilli(updatedAtEpochMs)
        )
    }
}

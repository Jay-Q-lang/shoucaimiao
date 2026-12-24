package com.shoucaimiao.app.data.backup

import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 3,
    val appName: String = "守财喵",
    val exportedAt: String,
    val subscriptions: List<BackupSubscriptionDto> = emptyList(),
    val paymentRecords: List<BackupPaymentRecordDto> = emptyList()
)

@Serializable
data class BackupSubscriptionDto(
    val id: Long = 0L,
    val exportKey: Int = 0,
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
    val pendingConfirmDueDate: String? = null,
    val source: SubscriptionSource = SubscriptionSource.MANUAL,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupPaymentRecordDto(
    val subscriptionExportKey: Int? = null,
    val subscriptionName: String,
    val category: String = "其他",
    val currency: String = "CNY",
    val paidAmountCents: Long,
    val exchangeRateToCny: String = "1.000000",
    val paidCnyCents: Long,
    val billingDueDate: String? = null,
    val paidDate: String,
    val source: PaymentRecordSource = PaymentRecordSource.MANUAL_RENEW,
    val note: String = "",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class ImportedBackupPayment(
    val subscriptionExportKey: Int?,
    val record: PaymentRecord
)

data class BackupImportBundle(
    val schemaVersion: Int,
    val hasPaymentsSection: Boolean,
    val subscriptions: List<Pair<Int, Subscription>>,
    val payments: List<ImportedBackupPayment>
)

object BackupManager {

    private val CNY_RATE = BigDecimal("1.000000")

    private val jsonFormat = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportToJson(
        subscriptions: List<Subscription>,
        paymentRecords: List<PaymentRecord> = emptyList(),
        exportedAt: Instant = Instant.now()
    ): String {
        val subIdToExportKey = LinkedHashMap<Long, Int>()
        val subDtos = subscriptions.mapIndexed { idx, sub ->
            val key = idx + 1
            if (sub.id != 0L) {
                subIdToExportKey[sub.id] = key
            }
            sub.toBackupDto(exportKey = key)
        }
        val paymentDtos = paymentRecords.map { record ->
            record.toBackupDto(
                subscriptionExportKey = record.subscriptionId?.let { subIdToExportKey[it] }
            )
        }
        val payload = BackupPayload(
            schemaVersion = 3,
            appName = "守财喵",
            exportedAt = exportedAt.toString(),
            subscriptions = subDtos,
            paymentRecords = paymentDtos
        )
        return jsonFormat.encodeToString(payload)
    }

    fun importBundleFromJson(jsonText: String): Result<BackupImportBundle> {
        return runCatching {
            val payload = jsonFormat.decodeFromString<BackupPayload>(jsonText)
            val resolvedSubs = payload.subscriptions.mapIndexed { idx, dto ->
                val key = if (dto.exportKey > 0) dto.exportKey else idx + 1
                key to dto.toDomain()
            }
            val resolvedPayments = payload.paymentRecords.map { dto ->
                ImportedBackupPayment(
                    subscriptionExportKey = dto.subscriptionExportKey,
                    record = dto.toDomain()
                )
            }
            BackupImportBundle(
                schemaVersion = payload.schemaVersion,
                hasPaymentsSection = payload.schemaVersion >= 3 || payload.paymentRecords.isNotEmpty(),
                subscriptions = resolvedSubs,
                payments = resolvedPayments
            )
        }
    }

    fun importFromJson(jsonText: String): Result<List<Subscription>> =
        importBundleFromJson(jsonText).map { bundle ->
            bundle.subscriptions.map { it.second }
        }

    fun dedupKeyFor(record: PaymentRecord): String {
        val normName = record.subscriptionName.trim()
        val normCurrency = CurrencyCatalog.normalizeCode(record.currency)
        val duePart = record.billingDueDate?.toString() ?: ""
        return listOf(
            normName.length.toString(),
            normName,
            record.paidDate.toString(),
            record.paidAmountCents.toString(),
            normCurrency,
            duePart,
            record.source.name
        ).joinToString("|")
    }

    private fun normalizeExchangeRate(currency: String, rawRate: BigDecimal): BigDecimal {
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        if (normCurrency == "CNY") return CNY_RATE
        val safeRate = if (rawRate > BigDecimal.ZERO) rawRate else BigDecimal.ONE
        return safeRate.setScale(6, RoundingMode.HALF_UP)
    }

    private fun Subscription.toBackupDto(exportKey: Int): BackupSubscriptionDto = BackupSubscriptionDto(
        id = id,
        exportKey = exportKey,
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
        pendingConfirmDueDate = pendingConfirmDueDate?.toString(),
        source = source,
        createdAtEpochMs = createdAt.toEpochMilli(),
        updatedAtEpochMs = updatedAt.toEpochMilli()
    )

    private fun PaymentRecord.toBackupDto(subscriptionExportKey: Int?): BackupPaymentRecordDto {
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        val normRate = normalizeExchangeRate(normCurrency, exchangeRateToCny)
        return BackupPaymentRecordDto(
            subscriptionExportKey = subscriptionExportKey,
            subscriptionName = subscriptionName,
            category = category,
            currency = normCurrency,
            paidAmountCents = paidAmountCents,
            exchangeRateToCny = normRate.toPlainString(),
            paidCnyCents = paidCnyCents,
            billingDueDate = billingDueDate?.toString(),
            paidDate = paidDate.toString(),
            source = source,
            note = note,
            createdAtEpochMs = createdAt.toEpochMilli(),
            updatedAtEpochMs = updatedAt.toEpochMilli()
        )
    }

    private fun BackupSubscriptionDto.toDomain(): Subscription {
        val parsedStartDate = startDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val parsedNextDue = LocalDate.parse(nextDueDate)
        val parsedTrialEnd = trialEndDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val parsedPendingConfirmDue = pendingConfirmDueDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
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
            pendingConfirmDueDate = parsedPendingConfirmDue,
            snoozedUntil = null,
            source = source,
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            updatedAt = Instant.ofEpochMilli(updatedAtEpochMs)
        )
    }

    private fun BackupPaymentRecordDto.toDomain(): PaymentRecord {
        val safeName = subscriptionName.trim().ifEmpty {
            throw IllegalArgumentException("订阅名称不能为空")
        }
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        val parsedRate = if (normCurrency == "CNY") {
            CNY_RATE
        } else {
            exchangeRateToCny.trim().toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
                ?.setScale(6, RoundingMode.HALF_UP)
                ?: CNY_RATE
        }
        return PaymentRecord(
            id = 0L,
            subscriptionId = null,
            subscriptionName = safeName,
            category = Subscription.normalizeCategory(category),
            currency = normCurrency,
            paidAmountCents = paidAmountCents.coerceAtLeast(0L),
            exchangeRateToCny = parsedRate,
            paidCnyCents = paidCnyCents.coerceAtLeast(0L),
            billingDueDate = billingDueDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse),
            paidDate = LocalDate.parse(paidDate),
            source = source,
            note = note,
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            updatedAt = Instant.ofEpochMilli(updatedAtEpochMs)
        )
    }
}

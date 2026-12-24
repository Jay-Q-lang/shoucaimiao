package com.shoucaimiao.app.data.local

import androidx.room.TypeConverter
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)

    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun fromCycleType(value: CycleType): String = value.name

    @TypeConverter
    fun toCycleType(value: String): CycleType =
        runCatching { CycleType.valueOf(value) }.getOrDefault(CycleType.MONTHLY)

    @TypeConverter
    fun fromStatus(value: SubscriptionStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): SubscriptionStatus =
        runCatching { SubscriptionStatus.valueOf(value) }.getOrDefault(SubscriptionStatus.ACTIVE)

    @TypeConverter
    fun fromSource(value: SubscriptionSource): String = value.name

    @TypeConverter
    fun toSource(value: String): SubscriptionSource =
        runCatching { SubscriptionSource.valueOf(value) }.getOrDefault(SubscriptionSource.MANUAL)

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal): String = value.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String): BigDecimal =
        value.trim().takeIf { it.isNotEmpty() }?.toBigDecimalOrNull() ?: BigDecimal.ONE

    @TypeConverter
    fun fromPaymentRecordSource(value: PaymentRecordSource): String = value.name

    @TypeConverter
    fun toPaymentRecordSource(value: String): PaymentRecordSource =
        runCatching { PaymentRecordSource.valueOf(value) }.getOrDefault(PaymentRecordSource.MANUAL_ENTRY)
}

package com.shoucaimiao.app.domain.repository

import com.shoucaimiao.app.domain.model.PaymentRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PaymentRecordRepository {
    fun observeAll(): Flow<List<PaymentRecord>>
    fun observeBySubscriptionId(subscriptionId: Long): Flow<List<PaymentRecord>>
    suspend fun getAllOnce(): List<PaymentRecord>
    suspend fun existsAutoRecord(subscriptionId: Long, billingDueDate: LocalDate): Boolean
    suspend fun upsert(record: PaymentRecord): Long
    suspend fun insertAll(records: List<PaymentRecord>)
    suspend fun deleteById(id: Long)
    suspend fun replaceAll(records: List<PaymentRecord>)
}

package com.shoucaimiao.app.data.repository

import com.shoucaimiao.app.data.local.PaymentRecordDao
import com.shoucaimiao.app.data.local.toDomain
import com.shoucaimiao.app.data.local.toEntity
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.repository.PaymentRecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class PaymentRecordRepositoryImpl(
    private val dao: PaymentRecordDao
) : PaymentRecordRepository {

    override fun observeAll(): Flow<List<PaymentRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBySubscriptionId(subscriptionId: Long): Flow<List<PaymentRecord>> =
        dao.observeBySubscriptionId(subscriptionId).map { list -> list.map { it.toDomain() } }

    override suspend fun getAllOnce(): List<PaymentRecord> =
        dao.getAllOnce().map { it.toDomain() }

    override suspend fun existsAutoRecord(subscriptionId: Long, billingDueDate: LocalDate): Boolean =
        dao.existsAutoRecord(subscriptionId, billingDueDate)

    override suspend fun upsert(record: PaymentRecord): Long =
        dao.upsert(record.toEntity())

    override suspend fun insertAll(records: List<PaymentRecord>) {
        if (records.isNotEmpty()) {
            dao.insertAll(records.map { it.toEntity() })
        }
    }

    override suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun replaceAll(records: List<PaymentRecord>) {
        dao.replaceAll(records.map { it.toEntity() })
    }
}

package com.shoucaimiao.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PaymentRecordDao {

    @Query(
        """
        SELECT * FROM payment_records
        ORDER BY paidDate DESC, createdAt DESC, id DESC
        """
    )
    fun observeAll(): Flow<List<PaymentRecordEntity>>

    @Query(
        """
        SELECT * FROM payment_records
        WHERE subscriptionId = :subscriptionId
        ORDER BY paidDate DESC, createdAt DESC, id DESC
        """
    )
    fun observeBySubscriptionId(subscriptionId: Long): Flow<List<PaymentRecordEntity>>

    @Query(
        """
        SELECT * FROM payment_records
        ORDER BY paidDate DESC, createdAt DESC, id DESC
        """
    )
    suspend fun getAllOnce(): List<PaymentRecordEntity>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM payment_records
            WHERE subscriptionId = :subscriptionId
              AND billingDueDate = :billingDueDate
              AND source IN ('MANUAL_RENEW', 'AUTO_CONFIRM')
        )
        """
    )
    suspend fun existsAutoRecord(subscriptionId: Long, billingDueDate: LocalDate): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PaymentRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PaymentRecordEntity>)

    @Query("DELETE FROM payment_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM payment_records")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<PaymentRecordEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

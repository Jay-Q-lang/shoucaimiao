package com.shoucaimiao.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query(
        """
        SELECT * FROM subscriptions
        ORDER BY
            CASE status
                WHEN 'ACTIVE' THEN 0
                WHEN 'PAUSED' THEN 1
                ELSE 2
            END ASC,
            CASE
                WHEN isTrial = 1 AND trialEndDate IS NOT NULL THEN trialEndDate
                ELSE nextDueDate
            END ASC,
            id ASC
        """
    )
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        ORDER BY
            CASE
                WHEN isTrial = 1 AND trialEndDate IS NOT NULL THEN trialEndDate
                ELSE nextDueDate
            END ASC,
            id ASC
        """
    )
    suspend fun getAllOnce(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubscriptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SubscriptionEntity>): List<Long>

    @Update
    suspend fun updateAll(entities: List<SubscriptionEntity>)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<SubscriptionEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }

    @Transaction
    suspend fun replaceAllAndReturnIds(entities: List<SubscriptionEntity>): List<Long> {
        deleteAll()
        return if (entities.isEmpty()) emptyList() else insertAll(entities)
    }
}

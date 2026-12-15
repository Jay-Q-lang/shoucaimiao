package com.shoucaimiao.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class SubscriptionMemoCountRow(
    val linkedSubscriptionId: Long,
    val count: Int
)

@Dao
interface VaultMemoDao {

    @Query("SELECT * FROM vault_memos ORDER BY isPinned DESC, updatedAtEpochMs DESC, id DESC")
    fun observeAllEntities(): Flow<List<VaultMemoEntity>>

    @Query("SELECT * FROM vault_memos ORDER BY id ASC")
    suspend fun getAllEntitiesOnce(): List<VaultMemoEntity>

    @Query("SELECT * FROM vault_memos WHERE id = :id LIMIT 1")
    suspend fun getEntityById(id: Long): VaultMemoEntity?

    @Query("SELECT COUNT(*) FROM vault_memos")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM vault_memos WHERE linkedSubscriptionId = :subId")
    fun observeCountForSubscription(subId: Long): Flow<Int>

    @Query(
        "SELECT linkedSubscriptionId, COUNT(*) AS count FROM vault_memos " +
            "WHERE linkedSubscriptionId IS NOT NULL GROUP BY linkedSubscriptionId"
    )
    fun observeCountsBySubscription(): Flow<List<SubscriptionMemoCountRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: VaultMemoEntity): Long

    @Update
    suspend fun update(entity: VaultMemoEntity)

    @Query("DELETE FROM vault_memos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vault_memos")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAllEntities(entities: List<VaultMemoEntity>) {
        deleteAll()
        for (entity in entities) {
            insert(entity)
        }
    }
}

package com.shoucaimiao.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vault_memos",
    indices = [Index(value = ["linkedSubscriptionId"])]
)
data class VaultMemoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val linkedSubscriptionId: Long? = null,
    val isPinned: Boolean = false,
    val attachmentCount: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val encryptedPayload: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VaultMemoEntity) return false
        return id == other.id &&
            linkedSubscriptionId == other.linkedSubscriptionId &&
            isPinned == other.isPinned &&
            attachmentCount == other.attachmentCount &&
            createdAtEpochMs == other.createdAtEpochMs &&
            updatedAtEpochMs == other.updatedAtEpochMs &&
            encryptedPayload.contentEquals(other.encryptedPayload)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (linkedSubscriptionId?.hashCode() ?: 0)
        result = 31 * result + isPinned.hashCode()
        result = 31 * result + attachmentCount
        result = 31 * result + createdAtEpochMs.hashCode()
        result = 31 * result + updatedAtEpochMs.hashCode()
        result = 31 * result + encryptedPayload.contentHashCode()
        return result
    }
}

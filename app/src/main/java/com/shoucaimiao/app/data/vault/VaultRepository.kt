package com.shoucaimiao.app.data.vault

import com.shoucaimiao.app.data.local.VaultMemoDao
import com.shoucaimiao.app.data.local.VaultMemoEntity
import com.shoucaimiao.app.data.vault.crypto.VaultCryptoEngine
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultMemoPayloadV1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object VaultPayloadCodec {
    private val PAYLOAD_AAD = "SCMV1-MEMO-PAYLOAD".encodeToByteArray()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeAndEncrypt(payload: VaultMemoPayloadV1, dek: ByteArray): ByteArray {
        val plainBytes = json.encodeToString(payload).encodeToByteArray()
        return try {
            VaultCryptoEngine.encrypt(plainBytes, dek, PAYLOAD_AAD)
        } finally {
            plainBytes.fill(0)
        }
    }

    fun decryptAndDecode(encryptedPayload: ByteArray, dek: ByteArray): VaultMemoPayloadV1 {
        val plainBytes = VaultCryptoEngine.decrypt(encryptedPayload, dek, PAYLOAD_AAD)
        return try {
            json.decodeFromString<VaultMemoPayloadV1>(plainBytes.decodeToString())
        } finally {
            plainBytes.fill(0)
        }
    }
}

class VaultRepository(
    private val dao: VaultMemoDao
) {
    fun observeEncryptedEntities(): Flow<List<VaultMemoEntity>> = dao.observeAllEntities()

    fun observeTotalCount(): Flow<Int> = dao.observeTotalCount()

    fun observeCountsBySubscription(): Flow<Map<Long, Int>> =
        dao.observeCountsBySubscription().map { rows ->
            rows.associate { it.linkedSubscriptionId to it.count }
        }

    suspend fun getAllDecryptedOnce(dek: ByteArray): List<VaultMemo> {
        return decryptEntities(dao.getAllEntitiesOnce(), dek)
    }

    fun decryptEntities(entities: List<VaultMemoEntity>, dek: ByteArray): List<VaultMemo> {
        return entities.mapNotNull { entity ->
            runCatching {
                val payload = VaultPayloadCodec.decryptAndDecode(entity.encryptedPayload, dek)
                VaultMemo(
                    id = entity.id,
                    linkedSubscriptionId = entity.linkedSubscriptionId,
                    isPinned = entity.isPinned,
                    createdAtEpochMs = entity.createdAtEpochMs,
                    updatedAtEpochMs = entity.updatedAtEpochMs,
                    publicZone = payload.publicZone,
                    secretZone = payload.secretZone,
                    attachments = payload.attachments
                )
            }.getOrNull()
        }
    }

    suspend fun saveMemo(memo: VaultMemo, dek: ByteArray): Long {
        val encrypted = VaultPayloadCodec.encodeAndEncrypt(memo.toPayloadV1(), dek)
        val entity = VaultMemoEntity(
            id = memo.id,
            linkedSubscriptionId = memo.linkedSubscriptionId,
            isPinned = memo.isPinned,
            attachmentCount = memo.attachments.size,
            createdAtEpochMs = memo.createdAtEpochMs,
            updatedAtEpochMs = memo.updatedAtEpochMs,
            encryptedPayload = encrypted
        )
        return if (memo.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
            memo.id
        }
    }

    suspend fun deleteMemo(id: Long) {
        dao.deleteById(id)
    }

    suspend fun replaceAllMemos(memos: List<VaultMemo>, dek: ByteArray) {
        val entities = memos.map { memo ->
            val encrypted = VaultPayloadCodec.encodeAndEncrypt(memo.toPayloadV1(), dek)
            VaultMemoEntity(
                id = 0L,
                linkedSubscriptionId = memo.linkedSubscriptionId,
                isPinned = memo.isPinned,
                attachmentCount = memo.attachments.size,
                createdAtEpochMs = memo.createdAtEpochMs,
                updatedAtEpochMs = memo.updatedAtEpochMs,
                encryptedPayload = encrypted
            )
        }
        dao.replaceAllEntities(entities)
    }

    suspend fun wipeAll() {
        dao.deleteAll()
    }
}

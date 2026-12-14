package com.shoucaimiao.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MemoCategory {
    ACCOUNT,
    SIM,
    DOCUMENT,
    FINANCE,
    OTHER
}

@Serializable
enum class AttachmentKind {
    IMAGE,
    PDF,
    TEXT,
    OTHER
}

enum class MemoTemplate {
    BLANK,
    ACCOUNT,
    SIM,
    DOCUMENT
}

enum class VaultSortOrder {
    UPDATED_DESC,
    CREATED_DESC
}

@Serializable
data class SecretField(
    val id: String,
    val label: String,
    val value: String,
    val isMasked: Boolean = true
)

@Serializable
data class MemoAttachmentMeta(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val kind: AttachmentKind,
    val sizeBytes: Long,
    val addedAtEpochMs: Long,
    val note: String = "",
    val isSensitive: Boolean = true
)

@Serializable
data class MemoPublicZone(
    val title: String,
    val category: MemoCategory = MemoCategory.OTHER,
    val tags: List<String> = emptyList(),
    val body: String = "",
    val aiSummary: String = ""
)

@Serializable
data class MemoSecretZone(
    val secretFields: List<SecretField> = emptyList()
)

@Serializable
data class VaultMemoPayloadV1(
    val schemaVersion: Int = 1,
    val publicZone: MemoPublicZone,
    val secretZone: MemoSecretZone = MemoSecretZone(),
    val attachments: List<MemoAttachmentMeta> = emptyList()
)

data class VaultMemo(
    val id: Long = 0L,
    val linkedSubscriptionId: Long? = null,
    val isPinned: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val publicZone: MemoPublicZone,
    val secretZone: MemoSecretZone = MemoSecretZone(),
    val attachments: List<MemoAttachmentMeta> = emptyList()
) {
    val imageCount: Int
        get() = attachments.count { it.kind == AttachmentKind.IMAGE }

    val docCount: Int
        get() = attachments.count { it.kind != AttachmentKind.IMAGE }

    fun toPayloadV1(): VaultMemoPayloadV1 = VaultMemoPayloadV1(
        schemaVersion = 1,
        publicZone = publicZone,
        secretZone = secretZone,
        attachments = attachments
    )
}

data class VaultMemoDraft(
    val id: Long = 0L,
    val title: String = "",
    val category: MemoCategory = MemoCategory.OTHER,
    val isPinned: Boolean = false,
    val linkedSubscriptionId: Long? = null,
    val tagsText: String = "",
    val body: String = "",
    val secretFields: List<SecretField> = emptyList(),
    val attachments: List<MemoAttachmentMeta> = emptyList(),
    val createdAtEpochMs: Long = 0L
) {
    val hasMeaningfulContent: Boolean
        get() = title.isNotBlank() ||
            body.isNotBlank() ||
            tagsText.isNotBlank() ||
            secretFields.any { it.value.isNotBlank() } ||
            attachments.isNotEmpty()
}

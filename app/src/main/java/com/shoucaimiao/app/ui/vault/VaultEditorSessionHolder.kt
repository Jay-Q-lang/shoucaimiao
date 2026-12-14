package com.shoucaimiao.app.ui.vault

import com.shoucaimiao.app.domain.model.VaultMemoDraft

data class ActiveEditorSession(
    val sessionKey: String,
    val initialDraft: VaultMemoDraft,
    val draft: VaultMemoDraft,
    val originalAttachmentIds: Set<String>,
    val newlyAddedBlobIds: List<String> = emptyList(),
    val removedExistingBlobIds: List<String> = emptyList()
)

/**
 * ViewModel-scoped holder preserving in-progress VaultEditorScreen state and pending darkroom
 * camera target file path across Activity rotation and external Camera/Document-Picker recreation.
 */
class VaultEditorSessionHolder {

    private val lock = Any()
    private var active: ActiveEditorSession? = null
    private var pendingCameraPath: String? = null

    fun getOrCreate(
        sessionKey: String,
        originalAttachmentIds: Set<String> = emptySet(),
        factory: () -> VaultMemoDraft
    ): ActiveEditorSession = synchronized(lock) {
        val current = active
        if (current != null && current.sessionKey == sessionKey) {
            return current
        }
        val created = factory()
        ActiveEditorSession(
            sessionKey = sessionKey,
            initialDraft = created,
            draft = created,
            originalAttachmentIds = originalAttachmentIds
        ).also { active = it }
    }

    fun currentSession(): ActiveEditorSession? = synchronized(lock) { active }

    fun updateDraft(updated: VaultMemoDraft) = synchronized(lock) {
        val cur = active ?: return
        active = cur.copy(draft = updated)
    }

    fun recordNewlyAddedBlob(blobId: String) = synchronized(lock) {
        val cur = active ?: return
        if (blobId !in cur.newlyAddedBlobIds) {
            active = cur.copy(newlyAddedBlobIds = cur.newlyAddedBlobIds + blobId)
        }
    }

    fun removeNewlyAddedBlobRecord(blobId: String) = synchronized(lock) {
        val cur = active ?: return
        active = cur.copy(newlyAddedBlobIds = cur.newlyAddedBlobIds - blobId)
    }

    fun recordRemovedExistingBlob(blobId: String) = synchronized(lock) {
        val cur = active ?: return
        if (blobId !in cur.removedExistingBlobIds) {
            active = cur.copy(removedExistingBlobIds = cur.removedExistingBlobIds + blobId)
        }
    }

    fun setPendingCameraPath(path: String?) = synchronized(lock) {
        pendingCameraPath = path
    }

    fun consumePendingCameraPath(): String? = synchronized(lock) {
        val p = pendingCameraPath
        pendingCameraPath = null
        p
    }

    fun clear(): ActiveEditorSession? = synchronized(lock) {
        val old = active
        active = null
        pendingCameraPath = null
        old
    }
}

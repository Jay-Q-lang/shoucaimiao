package com.shoucaimiao.app.ui.vault

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shoucaimiao.app.AppContainer
import com.shoucaimiao.app.BuildConfig
import com.shoucaimiao.app.data.backup.BackupManager
import com.shoucaimiao.app.data.backup.ScmArchiveSummary
import com.shoucaimiao.app.data.backup.ScmBackupManager
import com.shoucaimiao.app.data.vault.AttachmentTooLargeException
import com.shoucaimiao.app.data.vault.PinLockoutException
import com.shoucaimiao.app.data.vault.VaultAuthMode
import com.shoucaimiao.app.data.vault.VaultBlobStore
import com.shoucaimiao.app.data.vault.VaultFileShredder
import com.shoucaimiao.app.data.vault.VaultMetaState
import com.shoucaimiao.app.domain.logic.PaymentRelinker
import com.shoucaimiao.app.domain.model.AttachmentKind
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoPublicZone
import com.shoucaimiao.app.domain.model.MemoSecretZone
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultMemoDraft
import com.shoucaimiao.app.domain.model.VaultSortOrder
import com.shoucaimiao.app.domain.vault.VaultMemoOrganizer
import com.shoucaimiao.app.ui.i18n.AppStrings
import com.shoucaimiao.app.ui.i18n.appStringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class VaultFilterState(
    val selectedCategory: MemoCategory? = null,
    val onlyLinked: Boolean = false,
    val linkedSubscriptionId: Long? = null,
    val searchQuery: String = "",
    val sortOrder: VaultSortOrder = VaultSortOrder.UPDATED_DESC
)

data class VaultUiState(
    val isInitialized: Boolean = false,
    val authMode: VaultAuthMode = VaultAuthMode.SYSTEM_CREDENTIAL,
    val isUnlocked: Boolean = false,
    val isBusy: Boolean = false,
    val suppressAutoPrompt: Boolean = false,
    val pendingRecoveryCodeToConfirm: String? = null,
    val pendingScmSummary: ScmArchiveSummary? = null,
    val totalMemoCount: Int = 0,
    val memoCountsBySubscription: Map<Long, Int> = emptyMap(),
    val allDecryptedMemos: List<VaultMemo> = emptyList(),
    val visibleMemos: List<VaultMemo> = emptyList(),
    val filter: VaultFilterState = VaultFilterState()
)

class VaultViewModel(
    private val container: AppContainer
) : ViewModel() {

    val editorSessionHolder = VaultEditorSessionHolder()

    private data class AuxUiOverlay(
        val isBusy: Boolean = false,
        val suppressAutoPrompt: Boolean = false,
        val pendingRecoveryCode: String? = null,
        val pendingScmSummary: ScmArchiveSummary? = null
    )

    private val filterFlow = MutableStateFlow(VaultFilterState())
    private val auxFlow = MutableStateFlow(AuxUiOverlay())

    private val pendingScmLock = Any()
    private var pendingScmSourceUri: Uri? = null
    private var pendingScmPassChars: CharArray? = null

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // In-memory thumbnail LRU cache (max ~12 MB), evicted immediately on lock
    private val thumbnailCache = object : LruCache<String, Bitmap>(12 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    init {
        container.vaultSessionManager.addOnLockedListener {
            editorSessionHolder.clear()
            clearPendingScmSecrets()
            auxFlow.value = auxFlow.value.copy(
                pendingRecoveryCode = null,
                pendingScmSummary = null
            )
            synchronized(thumbnailCache) {
                thumbnailCache.evictAll()
            }
        }
    }

    private fun updateBusy(busy: Boolean) {
        auxFlow.value = auxFlow.value.copy(isBusy = busy)
    }

    private fun clearPendingScmSecrets() {
        synchronized(pendingScmLock) {
            pendingScmPassChars?.fill('\u0000')
            pendingScmPassChars = null
            pendingScmSourceUri = null
        }
    }

    private data class CoreVaultSnapshot(
        val meta: VaultMetaState,
        val isUnlocked: Boolean,
        val totalCount: Int,
        val countsBySub: Map<Long, Int>,
        val decryptedMemos: List<VaultMemo>
    )

    private val coreSnapshotFlow = combine(
        container.vaultMetaDataStore.metaFlow,
        container.vaultSessionManager.isUnlocked,
        container.vaultRepository.observeTotalCount(),
        container.vaultRepository.observeCountsBySubscription(),
        container.vaultRepository.observeEncryptedEntities()
    ) { meta, unlocked, totalCount, countsBySub, entities ->
        val memos = if (unlocked) {
            runCatching {
                container.vaultSessionManager.withDek { dek ->
                    container.vaultRepository.decryptEntities(entities, dek)
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        CoreVaultSnapshot(
            meta = meta,
            isUnlocked = unlocked,
            totalCount = totalCount,
            countsBySub = countsBySub,
            decryptedMemos = memos
        )
    }

    val uiState: StateFlow<VaultUiState> = combine(
        coreSnapshotFlow,
        filterFlow,
        auxFlow
    ) { core, filter, aux ->
        val filtered = if (core.isUnlocked) {
            VaultMemoOrganizer.filterAndSort(
                memos = core.decryptedMemos,
                categoryFilter = filter.selectedCategory,
                onlyLinked = filter.onlyLinked,
                linkedSubId = filter.linkedSubscriptionId,
                query = filter.searchQuery,
                sortOrder = filter.sortOrder
            )
        } else {
            emptyList()
        }
        VaultUiState(
            isInitialized = core.meta.isInitialized,
            authMode = core.meta.authMode,
            isUnlocked = core.isUnlocked,
            isBusy = aux.isBusy,
            suppressAutoPrompt = aux.suppressAutoPrompt,
            pendingRecoveryCodeToConfirm = aux.pendingRecoveryCode,
            pendingScmSummary = aux.pendingScmSummary,
            totalMemoCount = core.totalCount,
            memoCountsBySubscription = core.countsBySub,
            allDecryptedMemos = core.decryptedMemos,
            visibleMemos = filtered,
            filter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState()
    )

    private suspend fun currentStrings(): AppStrings {
        val settings = container.settingsDataStore.getSettingsOnce()
        return appStringsFor(settings.resolvedLanguage())
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun copySensitive(label: String, secret: String) {
        container.sensitiveClipboard.copySensitive(label, secret)
        viewModelScope.launch {
            _toastMessage.value = currentStrings().toastCopiedSensitive60s
        }
    }

    fun suppressAutoLockForSystemUi() {
        container.vaultSessionManager.suppressAutoLockForSystemUi()
    }

    // --- Filters & Sorting ---

    fun setCategoryFilter(category: MemoCategory?) {
        filterFlow.value = filterFlow.value.copy(selectedCategory = category, onlyLinked = false)
    }

    fun setOnlyLinkedFilter(onlyLinked: Boolean) {
        filterFlow.value = filterFlow.value.copy(
            onlyLinked = onlyLinked,
            selectedCategory = if (onlyLinked) null else filterFlow.value.selectedCategory,
            linkedSubscriptionId = null
        )
    }

    fun focusSubscriptionMemos(subscriptionId: Long?) {
        filterFlow.value = VaultFilterState(linkedSubscriptionId = subscriptionId)
    }

    fun setSearchQuery(query: String) {
        filterFlow.value = filterFlow.value.copy(searchQuery = query)
    }

    fun toggleSortOrder() {
        val next = if (filterFlow.value.sortOrder == VaultSortOrder.UPDATED_DESC) {
            VaultSortOrder.CREATED_DESC
        } else {
            VaultSortOrder.UPDATED_DESC
        }
        filterFlow.value = filterFlow.value.copy(sortOrder = next)
    }

    // --- Setup, Unlock, Recovery & Wipe ---

    fun initializeWithSystemCredential() {
        viewModelScope.launch {
            updateBusy(true)
            try {
                val (dek, recoveryCode) = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.initializeNewVault(
                        authMode = VaultAuthMode.SYSTEM_CREDENTIAL
                    )
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
                auxFlow.value = auxFlow.value.copy(
                    pendingRecoveryCode = recoveryCode,
                    suppressAutoPrompt = false
                )
            } catch (_: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                updateBusy(false)
            }
        }
    }

    fun initializeWithAppPin(pin: String, onValidationError: (String) -> Unit) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (pin.length != 6 || !pin.all { it.isDigit() }) {
                onValidationError(strings.vaultPinErrFormat)
                return@launch
            }
            updateBusy(true)
            try {
                val (dek, recoveryCode) = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.initializeNewVault(
                        authMode = VaultAuthMode.APP_PIN,
                        appPin = pin
                    )
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
                auxFlow.value = auxFlow.value.copy(
                    pendingRecoveryCode = recoveryCode,
                    suppressAutoPrompt = false
                )
            } catch (e: Exception) {
                onValidationError(e.message ?: strings.toastAuthFailed)
            } finally {
                updateBusy(false)
            }
        }
    }

    fun acknowledgeRecoveryCodeSaved() {
        auxFlow.value = auxFlow.value.copy(pendingRecoveryCode = null)
    }

    fun consumeAutoPromptSuppression() {
        if (auxFlow.value.suppressAutoPrompt) {
            auxFlow.value = auxFlow.value.copy(suppressAutoPrompt = false)
        }
    }

    fun onSystemCredentialAuthenticated() {
        viewModelScope.launch {
            updateBusy(true)
            try {
                val dek = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.unwrapDekWithSystemKeystore()
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
                auxFlow.value = auxFlow.value.copy(suppressAutoPrompt = false)
                reconcileOrphanBlobsIfIdle()
            } catch (_: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                updateBusy(false)
            }
        }
    }

    fun unlockWithAppPin(pin: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (pin.length != 6 || !pin.all { it.isDigit() }) {
                onError(strings.vaultPinErrFormat)
                return@launch
            }
            updateBusy(true)
            try {
                val dek = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.unwrapDekWithPin(pin)
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
                auxFlow.value = auxFlow.value.copy(suppressAutoPrompt = false)
                reconcileOrphanBlobsIfIdle()
            } catch (lockout: PinLockoutException) {
                val secs = ((lockout.remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
                onError(strings.vaultPinLockoutMessage(secs))
            } catch (_: Exception) {
                onError(strings.toastAuthFailed)
            } finally {
                updateBusy(false)
            }
        }
    }

    fun recoverWithEmergencyCode(
        rawCode: String,
        useSystemLock: Boolean,
        newAppPin: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!useSystemLock && (newAppPin == null || newAppPin.length != 6 || !newAppPin.all { it.isDigit() })) {
                onError(strings.vaultPinErrFormat)
                return@launch
            }
            updateBusy(true)
            try {
                val newMode = if (useSystemLock) VaultAuthMode.SYSTEM_CREDENTIAL else VaultAuthMode.APP_PIN
                val dek = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.recoverWithRecoveryCode(
                        rawRecoveryCode = rawCode,
                        newAuthMode = newMode,
                        newAppPin = newAppPin
                    )
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
                auxFlow.value = auxFlow.value.copy(suppressAutoPrompt = false)
                reconcileOrphanBlobsIfIdle()
                _toastMessage.value = strings.toastRecoverySuccess
                onSuccess()
            } catch (_: Exception) {
                onError(strings.toastRecoveryInvalid)
            } finally {
                updateBusy(false)
            }
        }
    }

    fun regenerateRecoveryCode() {
        viewModelScope.launch {
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            updateBusy(true)
            try {
                val newCode = withContext(Dispatchers.IO) {
                    container.vaultSessionManager.withDek { dek ->
                        container.vaultMetaDataStore.regenerateRecoveryCode(dek)
                    }
                }
                auxFlow.value = auxFlow.value.copy(pendingRecoveryCode = newCode)
            } catch (_: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                updateBusy(false)
            }
        }
    }

    fun switchToSystemLock() {
        viewModelScope.launch {
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            updateBusy(true)
            try {
                withContext(Dispatchers.IO) {
                    container.vaultSessionManager.withDek { dek ->
                        container.vaultMetaDataStore.switchToSystemCredential(dek)
                    }
                }
                _toastMessage.value = currentStrings().toastRecoverySuccess
            } catch (_: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                updateBusy(false)
            }
        }
    }

    fun lockVaultNow(showToast: Boolean = true) {
        viewModelScope.launch {
            val wasUnlocked = container.vaultSessionManager.isUnlocked.value
            auxFlow.value = auxFlow.value.copy(suppressAutoPrompt = true)
            container.vaultSessionManager.lockNow()
            if (wasUnlocked && showToast) {
                _toastMessage.value = currentStrings().toastVaultLocked
            }
        }
    }

    fun wipeAndResetVault(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            updateBusy(true)
            try {
                editorSessionHolder.clear()
                container.vaultSessionManager.registerPreLockFlush(null)
                container.vaultSessionManager.lockNow()
                withContext(Dispatchers.IO) {
                    container.vaultRepository.wipeAll()
                    container.vaultBlobStore.wipeAllBlobs()
                    container.vaultBlobStore.shredAllTempDirs()
                    container.vaultMetaDataStore.wipeAll()
                }
                _toastMessage.value = currentStrings().toastVaultResetDone
                onDone()
            } finally {
                updateBusy(false)
            }
        }
    }

    private fun reconcileOrphanBlobsIfIdle() {
        viewModelScope.launch(Dispatchers.IO) {
            if (editorSessionHolder.currentSession() != null) return@launch
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            runCatching {
                val memos = container.vaultSessionManager.withDek { dek ->
                    container.vaultRepository.getAllDecryptedOnce(dek)
                }
                val referencedIds = memos.asSequence()
                    .flatMap { it.attachments.asSequence() }
                    .map { it.id }
                    .toSet()
                if (editorSessionHolder.currentSession() == null && container.vaultSessionManager.isUnlocked.value) {
                    container.vaultBlobStore.deleteOrphanBlobs(referencedIds)
                }
            }
        }
    }

    // --- Memo CRUD & Pre-Lock Dirty-Draft Auto-Save ---

    fun bindDirtyEditorDraftFlush(draftProvider: (() -> Pair<VaultMemoDraft, Set<String>>?)?) {
        if (draftProvider == null) {
            container.vaultSessionManager.registerPreLockFlush(null)
            return
        }
        container.vaultSessionManager.registerPreLockFlush { activeDek ->
            val snapshot = draftProvider() ?: return@registerPreLockFlush
            val (draft, removedBlobIds) = snapshot
            if (!draft.hasMeaningfulContent) return@registerPreLockFlush
            val strings = currentStrings()
            val memoToSave = draftToDomainMemo(draft, fallbackTitle = strings.vaultDraftFallbackTitle)
            withContext(Dispatchers.IO) {
                container.vaultRepository.saveMemo(memoToSave, activeDek)
                for (oldId in removedBlobIds) {
                    if (memoToSave.attachments.none { it.id == oldId }) {
                        container.vaultBlobStore.deleteBlob(oldId)
                    }
                }
            }
        }
    }

    fun saveMemoDraft(
        draft: VaultMemoDraft,
        removedAttachmentIds: Set<String>,
        onValidationError: (String) -> Unit,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!draft.hasMeaningfulContent) {
                onValidationError(strings.vaultErrEmptyMemo)
                return@launch
            }
            if (!container.vaultSessionManager.isUnlocked.value) {
                onValidationError(strings.toastAuthFailed)
                return@launch
            }
            updateBusy(true)
            try {
                editorSessionHolder.clear()
                container.vaultSessionManager.registerPreLockFlush(null)
                val finalTitle = draft.title.trim().ifEmpty { strings.vaultDraftFallbackTitle }
                val memo = draftToDomainMemo(draft, fallbackTitle = finalTitle)
                val savedId = withContext(Dispatchers.IO) {
                    val id = container.vaultSessionManager.withDek { dek ->
                        container.vaultRepository.saveMemo(memo, dek)
                    }
                    for (removedId in removedAttachmentIds) {
                        if (memo.attachments.none { it.id == removedId }) {
                            container.vaultBlobStore.deleteBlob(removedId)
                        }
                    }
                    id
                }
                _toastMessage.value = strings.toastSaved(memo.publicZone.title)
                onSaved(savedId)
            } finally {
                updateBusy(false)
            }
        }
    }

    fun togglePin(memo: VaultMemo) {
        viewModelScope.launch {
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            withContext(Dispatchers.IO) {
                container.vaultSessionManager.withDek { dek ->
                    container.vaultRepository.saveMemo(
                        memo.copy(isPinned = !memo.isPinned),
                        dek
                    )
                }
            }
        }
    }

    fun toggleAttachmentSensitive(memo: VaultMemo, attachmentId: String) {
        viewModelScope.launch {
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            val updatedAtts = memo.attachments.map { att ->
                if (att.id == attachmentId) att.copy(isSensitive = !att.isSensitive) else att
            }
            withContext(Dispatchers.IO) {
                container.vaultSessionManager.withDek { dek ->
                    container.vaultRepository.saveMemo(
                        memo.copy(
                            updatedAtEpochMs = System.currentTimeMillis(),
                            attachments = updatedAtts
                        ),
                        dek
                    )
                }
            }
        }
    }

    fun deleteMemo(memo: VaultMemo, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            updateBusy(true)
            try {
                withContext(Dispatchers.IO) {
                    container.vaultRepository.deleteMemo(memo.id)
                    for (att in memo.attachments) {
                        container.vaultBlobStore.deleteBlob(att.id)
                    }
                }
                synchronized(thumbnailCache) {
                    for (att in memo.attachments) {
                        thumbnailCache.remove(att.id)
                    }
                }
                _toastMessage.value = currentStrings().toastDeleted(memo.publicZone.title)
                onDeleted()
            } finally {
                updateBusy(false)
            }
        }
    }

    private fun draftToDomainMemo(draft: VaultMemoDraft, fallbackTitle: String): VaultMemo {
        val now = System.currentTimeMillis()
        val created = if (draft.createdAtEpochMs > 0L) draft.createdAtEpochMs else now
        val tags = draft.tagsText
            .split(',', '，', ';', '；')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val cleanedSecrets = draft.secretFields
            .filter { it.label.isNotBlank() || it.value.isNotBlank() }
            .map { field ->
                field.copy(
                    label = field.label.trim().ifEmpty { "Secret" },
                    value = field.value
                )
            }
        return VaultMemo(
            id = draft.id,
            linkedSubscriptionId = draft.linkedSubscriptionId,
            isPinned = draft.isPinned,
            createdAtEpochMs = created,
            updatedAtEpochMs = now,
            publicZone = MemoPublicZone(
                title = draft.title.trim().ifEmpty { fallbackTitle },
                category = draft.category,
                tags = tags,
                body = draft.body.trim()
            ),
            secretZone = MemoSecretZone(secretFields = cleanedSecrets),
            attachments = draft.attachments
        )
    }

    // --- Private Darkroom Camera & Multi-Format Attachment Import ---

    fun prepareDarkroomCameraTarget(context: Context): Pair<File, Uri> {
        val tempFile = container.vaultBlobStore.newPrivateCameraTempFile()
        editorSessionHolder.setPendingCameraPath(tempFile.absolutePath)
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, tempFile)
        container.vaultSessionManager.suppressAutoLockForSystemUi()
        return tempFile to uri
    }

    fun handleDarkroomCameraResult(
        captured: Boolean,
        explicitTempFile: File? = null,
        onAdded: (MemoAttachmentMeta) -> Unit
    ) {
        val resolvedFile = explicitTempFile
            ?: editorSessionHolder.consumePendingCameraPath()?.let(::File)
            ?: return
        editorSessionHolder.setPendingCameraPath(null)
        viewModelScope.launch {
            if (!captured || !resolvedFile.exists() || resolvedFile.length() == 0L) {
                withContext(Dispatchers.IO) { VaultFileShredder.shredAndDelete(resolvedFile) }
                return@launch
            }
            updateBusy(true)
            try {
                val meta = withContext(Dispatchers.IO) {
                    try {
                        val rawBytes = resolvedFile.readBytes()
                        val normalized = normalizeCameraJpegBytes(rawBytes)
                        rawBytes.fill(0)
                        val attId = UUID.randomUUID().toString()
                        try {
                            container.vaultSessionManager.withDek { dek ->
                                container.vaultBlobStore.importPlainBytes(normalized, dek, attId)
                            }
                            if (!container.vaultSessionManager.isUnlocked.value) {
                                container.vaultBlobStore.deleteBlob(attId)
                                return@withContext null
                            }
                            val now = System.currentTimeMillis()
                            MemoAttachmentMeta(
                                id = attId,
                                displayName = "vault_cam_${now}.jpg",
                                mimeType = "image/jpeg",
                                kind = AttachmentKind.IMAGE,
                                sizeBytes = normalized.size.toLong(),
                                addedAtEpochMs = now,
                                note = "",
                                isSensitive = true
                            )
                        } finally {
                            normalized.fill(0)
                        }
                    } finally {
                        VaultFileShredder.shredAndDelete(resolvedFile)
                    }
                }
                if (meta != null && container.vaultSessionManager.isUnlocked.value) {
                    onAdded(meta)
                } else if (meta != null) {
                    withContext(Dispatchers.IO) { container.vaultBlobStore.deleteBlob(meta.id) }
                }
            } catch (_: AttachmentTooLargeException) {
                _toastMessage.value = currentStrings().vaultErrFileTooLarge
            } catch (e: Exception) {
                _toastMessage.value = e.message ?: currentStrings().toastAuthFailed
            } finally {
                updateBusy(false)
            }
        }
    }

    fun importAttachmentFromUri(
        context: Context,
        uri: Uri,
        fromGallery: Boolean,
        onAdded: (MemoAttachmentMeta) -> Unit
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            updateBusy(true)
            try {
                val meta = withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    var displayName = "attachment_${System.currentTimeMillis()}"
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                                    displayName = cursor.getString(nameIdx).ifBlank { displayName }
                                }
                                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                    val declaredSize = cursor.getLong(sizeIdx)
                                    if (declaredSize > VaultBlobStore.MAX_ATTACHMENT_BYTES) {
                                        throw AttachmentTooLargeException(
                                            declaredSize,
                                            VaultBlobStore.MAX_ATTACHMENT_BYTES
                                        )
                                    }
                                }
                            }
                        }

                    val rawMime = resolver.getType(uri) ?: "application/octet-stream"
                    val kind = container.vaultBlobStore.classifyKind(rawMime, displayName)
                    val bytes = resolver.openInputStream(uri)?.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val n = stream.read(buf)
                            if (n == -1) break
                            total += n
                            if (total > VaultBlobStore.MAX_ATTACHMENT_BYTES) {
                                throw AttachmentTooLargeException(total, VaultBlobStore.MAX_ATTACHMENT_BYTES)
                            }
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    } ?: throw IllegalStateException("Cannot open selected file")

                    val attId = UUID.randomUUID().toString()
                    try {
                        container.vaultSessionManager.withDek { dek ->
                            container.vaultBlobStore.importPlainBytes(bytes, dek, attId)
                        }
                        if (!container.vaultSessionManager.isUnlocked.value) {
                            container.vaultBlobStore.deleteBlob(attId)
                            return@withContext null
                        }
                        MemoAttachmentMeta(
                            id = attId,
                            displayName = displayName,
                            mimeType = rawMime,
                            kind = kind,
                            sizeBytes = bytes.size.toLong(),
                            addedAtEpochMs = System.currentTimeMillis(),
                            note = "",
                            isSensitive = (kind == AttachmentKind.IMAGE)
                        )
                    } finally {
                        bytes.fill(0)
                    }
                }
                if (meta != null && container.vaultSessionManager.isUnlocked.value) {
                    onAdded(meta)
                    if (fromGallery) {
                        _toastMessage.value = strings.vaultGalleryDeleteHint
                    }
                } else if (meta != null) {
                    withContext(Dispatchers.IO) { container.vaultBlobStore.deleteBlob(meta.id) }
                }
            } catch (_: AttachmentTooLargeException) {
                _toastMessage.value = strings.vaultErrFileTooLarge
            } catch (e: Exception) {
                _toastMessage.value = e.message ?: strings.toastImportFailed("IO")
            } finally {
                updateBusy(false)
            }
        }
    }

    fun deleteUncommittedDraftBlob(attachmentId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            container.vaultBlobStore.deleteBlob(attachmentId)
        }
        synchronized(thumbnailCache) {
            thumbnailCache.remove(attachmentId)
        }
    }

    // --- Decryption for In-App Viewers & Controlled External Open ---

    suspend fun loadDecryptedBytes(attachmentId: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                container.vaultSessionManager.withDek { dek ->
                    container.vaultBlobStore.readDecryptedBytes(attachmentId, dek)
                }
            }
        }

    suspend fun loadThumbnail(attachmentId: String, maxSidePx: Int = 200): Bitmap? {
        synchronized(thumbnailCache) {
            thumbnailCache.get(attachmentId)?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val plain = container.vaultSessionManager.withDek { dek ->
                    container.vaultBlobStore.readDecryptedBytes(attachmentId, dek)
                }
                try {
                    decodeSampledBitmap(plain, maxSidePx)?.also { bmp ->
                        synchronized(thumbnailCache) {
                            thumbnailCache.put(attachmentId, bmp)
                        }
                    }
                } finally {
                    plain.fill(0)
                }
            }.getOrNull()
        }
    }

    suspend fun prepareTempPdfFile(attachment: MemoAttachmentMeta): Result<File> =
        withContext(Dispatchers.IO) {
            var created: File? = null
            try {
                val file = container.vaultSessionManager.withDek { dek ->
                    container.vaultBlobStore.decryptToPrivateTempFile(
                        attachmentId = attachment.id,
                        fileName = attachment.displayName,
                        subdir = VaultBlobStore.TEMP_PDF_SUBDIR,
                        dek = dek
                    )
                }
                created = file
                coroutineContext.ensureActive()
                Result.success(file)
            } catch (t: Throwable) {
                VaultFileShredder.shredAndDelete(created)
                if (t is kotlinx.coroutines.CancellationException) throw t
                Result.failure(t)
            }
        }

    fun openAttachmentInExternalApp(context: Context, attachment: MemoAttachmentMeta) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            updateBusy(true)
            try {
                val tempFile = withContext(Dispatchers.IO) {
                    container.vaultSessionManager.withDek { dek ->
                        container.vaultBlobStore.decryptToPrivateTempFile(
                            attachmentId = attachment.id,
                            fileName = attachment.displayName,
                            subdir = VaultBlobStore.TEMP_EXTERNAL_SUBDIR,
                            dek = dek
                        )
                    }
                }
                val authority = "${context.packageName}.fileprovider"
                val contentUri = FileProvider.getUriForFile(context, authority, tempFile)
                val mime = attachment.mimeType.ifBlank { "*/*" }
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                container.vaultSessionManager.suppressAutoLockForSystemUi()
                runCatching {
                    context.startActivity(viewIntent)
                }.onFailure {
                    withContext(Dispatchers.IO) { VaultFileShredder.shredAndDelete(tempFile) }
                    _toastMessage.value = strings.vaultViewerExternalNoAppToast
                }
            } catch (e: Exception) {
                _toastMessage.value = e.message ?: strings.vaultViewerExternalNoAppToast
            } finally {
                updateBusy(false)
            }
        }
    }

    // --- .scm Full Encrypted Backup Export & Constant-Memory Atomic Import ---

    fun exportScmBackup(
        context: Context,
        targetUri: Uri,
        passphrase: String
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!container.vaultSessionManager.isUnlocked.value) {
                _toastMessage.value = strings.settingsScmNeedUnlockHint
                return@launch
            }
            updateBusy(true)
            val passChars = passphrase.toCharArray()
            try {
                withContext(Dispatchers.IO) {
                    val subs = container.repository.getAllOnce()
                    val payments = container.paymentRepository.getAllOnce()
                    val memos = container.vaultSessionManager.withDek { dek ->
                        container.vaultRepository.getAllDecryptedOnce(dek)
                    }
                    context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                        container.vaultSessionManager.withDek { dek ->
                            ScmBackupManager.exportScm(
                                output = rawOut,
                                passphrase = passChars,
                                subscriptions = subs,
                                memos = memos,
                                blobReader = { attId ->
                                    container.vaultBlobStore.readDecryptedBytes(attId, dek)
                                },
                                appVersion = BuildConfig.VERSION_NAME,
                                paymentRecords = payments
                            )
                        }
                    } ?: throw IllegalStateException("Unable to open output stream")
                }
                _toastMessage.value = strings.toastScmExportSuccess
            } catch (e: Exception) {
                _toastMessage.value = strings.toastScmFailed(e.message ?: "IO")
            } finally {
                passChars.fill('\u0000')
                updateBusy(false)
            }
        }
    }

    fun verifyScmBackupForImport(
        context: Context,
        sourceUri: Uri,
        passphrase: String
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            val meta = container.vaultMetaDataStore.getMetaOnce()
            if (!meta.isInitialized) {
                _toastMessage.value = strings.settingsScmNeedInitHint
                return@launch
            }
            if (!container.vaultSessionManager.isUnlocked.value) {
                _toastMessage.value = strings.settingsScmNeedUnlockHint
                return@launch
            }
            clearPendingScmSecrets()
            updateBusy(true)
            val verifyChars = passphrase.toCharArray()
            try {
                val summary = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openInputStream(sourceUri)
                        ?: throw IllegalStateException("Unable to open selected .scm file")
                    stream.use { input ->
                        ScmBackupManager.verifyAndSummarizeScm(input, verifyChars).getOrThrow()
                    }
                }
                if (!container.vaultSessionManager.isUnlocked.value) {
                    _toastMessage.value = strings.settingsScmNeedUnlockHint
                    return@launch
                }
                synchronized(pendingScmLock) {
                    pendingScmSourceUri = sourceUri
                    pendingScmPassChars = passphrase.toCharArray()
                }
                auxFlow.value = auxFlow.value.copy(pendingScmSummary = summary)
            } catch (e: Exception) {
                _toastMessage.value = strings.toastScmFailed(e.message ?: "Verify failed")
            } finally {
                verifyChars.fill('\u0000')
                updateBusy(false)
            }
        }
    }

    fun cancelPendingScmImport() {
        clearPendingScmSecrets()
        auxFlow.value = auxFlow.value.copy(pendingScmSummary = null)
    }

    fun commitPendingScmImport(
        context: Context,
        overwriteAll: Boolean
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            val (sourceUri, passChars) = synchronized(pendingScmLock) {
                val u = pendingScmSourceUri
                val p = pendingScmPassChars
                pendingScmSourceUri = null
                pendingScmPassChars = null
                u to p
            }
            auxFlow.value = auxFlow.value.copy(pendingScmSummary = null)
            if (sourceUri == null || passChars == null) return@launch

            updateBusy(true)
            try {
                val dekSnapshot = try {
                    container.vaultSessionManager.withDek { it.copyOf() }
                } catch (_: IllegalStateException) {
                    _toastMessage.value = strings.settingsScmNeedUnlockHint
                    return@launch
                }

                try {
                    val counts = withContext(Dispatchers.IO) {
                        // Step 1: Stream & authenticate entire archive while staging new <freshUuid>.enc blobs directly to disk.
                        // Existing user subscriptions, memos, and pre-existing .enc blobs remain 100% untouched if this fails!
                        val stagedBundle = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                            ScmBackupManager.stageImportIntoBlobStore(
                                input = input,
                                passphrase = passChars,
                                blobStore = container.vaultBlobStore,
                                dek = dekSnapshot
                            ).getOrThrow()
                        } ?: throw IllegalStateException("Unable to re-open selected .scm file")

                        val newlyStagedIds = stagedBundle.memos.asSequence()
                            .flatMap { it.memo.attachments.asSequence() }
                            .map { it.id }
                            .toSet()

                        try {
                            val exportKeyToNewSubId = LinkedHashMap<Int, Long>()
                            var importedPaymentCount = 0
                            if (overwriteAll) {
                                val normalizedSubs = stagedBundle.subscriptions.map {
                                    it.subscription.copy(id = 0L)
                                }
                                container.runAppDbTransaction {
                                    val oldSubs = container.repository.getAllOnce()
                                    val insertedIds = container.repository.replaceAllAndReturnIds(normalizedSubs)
                                    val newSubsWithIds = ArrayList<Subscription>(normalizedSubs.size)
                                    stagedBundle.subscriptions.forEachIndexed { idx, rec ->
                                        insertedIds.getOrNull(idx)?.let { newId ->
                                            exportKeyToNewSubId[rec.exportKey] = newId
                                            newSubsWithIds.add(normalizedSubs[idx].copy(id = newId))
                                        }
                                    }
                                    if (stagedBundle.hasPaymentsEntry) {
                                        val remappedPayments = stagedBundle.payments.map { imp ->
                                            imp.record.copy(
                                                id = 0L,
                                                subscriptionId = imp.subscriptionExportKey?.let {
                                                    exportKeyToNewSubId[it]
                                                },
                                                category = Subscription.normalizeCategory(imp.record.category)
                                            )
                                        }
                                        container.paymentRepository.replaceAll(remappedPayments)
                                        importedPaymentCount = remappedPayments.size
                                    } else {
                                        val existingPayments = container.paymentRepository.getAllOnce()
                                        val relinked = PaymentRelinker.relinkAfterSubscriptionReplace(
                                            oldSubscriptions = oldSubs,
                                            newSubscriptions = newSubsWithIds,
                                            payments = existingPayments
                                        )
                                        if (relinked != existingPayments) {
                                            container.paymentRepository.replaceAll(relinked)
                                        }
                                    }
                                }
                                val memosToReplace = stagedBundle.memos.map { memoRec ->
                                    memoRec.memo.copy(
                                        id = 0L,
                                        linkedSubscriptionId = memoRec.linkedSubscriptionExportKey?.let {
                                            exportKeyToNewSubId[it]
                                        }
                                    )
                                }
                                container.vaultRepository.replaceAllMemos(memosToReplace, dekSnapshot)
                                // Only after Room transactions succeed, garbage-collect superseded .enc blobs
                                container.vaultBlobStore.deleteOrphanBlobs(newlyStagedIds)
                            } else {
                                for (subRec in stagedBundle.subscriptions) {
                                    val insertedId = container.repository.upsert(subRec.subscription.copy(id = 0L))
                                    exportKeyToNewSubId[subRec.exportKey] = insertedId
                                }
                                if (stagedBundle.hasPaymentsEntry && stagedBundle.payments.isNotEmpty()) {
                                    val seenKeys = container.paymentRepository.getAllOnce()
                                        .mapTo(HashSet()) { BackupManager.dedupKeyFor(it) }
                                    val newPayments = ArrayList<PaymentRecord>()
                                    for (imp in stagedBundle.payments) {
                                        val candidate = imp.record.copy(
                                            id = 0L,
                                            subscriptionId = imp.subscriptionExportKey?.let {
                                                exportKeyToNewSubId[it]
                                            },
                                            category = Subscription.normalizeCategory(imp.record.category)
                                        )
                                        if (seenKeys.add(BackupManager.dedupKeyFor(candidate))) {
                                            newPayments.add(candidate)
                                        }
                                    }
                                    if (newPayments.isNotEmpty()) {
                                        container.paymentRepository.insertAll(newPayments)
                                        importedPaymentCount = newPayments.size
                                    }
                                }
                                for (memoRec in stagedBundle.memos) {
                                    val remappedSubId = memoRec.linkedSubscriptionExportKey?.let {
                                        exportKeyToNewSubId[it]
                                    }
                                    container.vaultRepository.saveMemo(
                                        memo = memoRec.memo.copy(
                                            id = 0L,
                                            linkedSubscriptionId = remappedSubId
                                        ),
                                        dek = dekSnapshot
                                    )
                                }
                            }
                            container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
                            Triple(
                                stagedBundle.subscriptions.size,
                                stagedBundle.memos.size,
                                importedPaymentCount
                            )
                        } catch (dbErr: Throwable) {
                            for (stagedId in newlyStagedIds) {
                                runCatching { container.vaultBlobStore.deleteBlob(stagedId) }
                            }
                            throw dbErr
                        }
                    }
                    synchronized(thumbnailCache) {
                        thumbnailCache.evictAll()
                    }
                    _toastMessage.value = strings.toastScmImportSuccess(
                        counts.first,
                        counts.second,
                        counts.third
                    )
                } finally {
                    dekSnapshot.fill(0)
                }
            } catch (e: Exception) {
                _toastMessage.value = strings.toastScmFailed(e.message ?: "Import failed")
            } finally {
                passChars.fill('\u0000')
                updateBusy(false)
            }
        }
    }

    private fun normalizeCameraJpegBytes(rawBytes: ByteArray): ByteArray {
        val rotationDeg = runCatching {
            val exif = ExifInterface(ByteArrayInputStream(rawBytes))
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        if (rotationDeg == 0f && maxDim in 1..4096) {
            return rawBytes.copyOf()
        }

        var sample = 1
        while (maxDim / sample > 4096) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return rawBytes.copyOf()

        val transformed = if (rotationDeg != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDeg) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        transformed.compress(Bitmap.CompressFormat.JPEG, 92, out)
        transformed.recycle()
        return out.toByteArray()
    }

    companion object {
        fun decodeSampledBitmap(bytes: ByteArray, maxSidePx: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / (sample * 2) >= maxSidePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return VaultViewModel(container) as T
                }
            }
    }
}

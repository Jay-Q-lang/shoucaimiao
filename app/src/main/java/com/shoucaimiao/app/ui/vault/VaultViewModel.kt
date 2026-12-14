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
import com.shoucaimiao.app.data.backup.ScmBackupManager
import com.shoucaimiao.app.data.backup.ScmImportBundle
import com.shoucaimiao.app.data.vault.AttachmentTooLargeException
import com.shoucaimiao.app.data.vault.PinLockoutException
import com.shoucaimiao.app.data.vault.VaultAuthMode
import com.shoucaimiao.app.data.vault.VaultBlobStore
import com.shoucaimiao.app.data.vault.VaultFileShredder
import com.shoucaimiao.app.data.vault.VaultMetaState
import com.shoucaimiao.app.domain.model.AttachmentKind
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoPublicZone
import com.shoucaimiao.app.domain.model.MemoSecretZone
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultMemoDraft
import com.shoucaimiao.app.domain.model.VaultSortOrder
import com.shoucaimiao.app.domain.vault.VaultMemoOrganizer
import com.shoucaimiao.app.ui.i18n.AppStrings
import com.shoucaimiao.app.ui.i18n.appStringsFor
import kotlinx.coroutines.Dispatchers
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
    val pendingRecoveryCodeToConfirm: String? = null,
    val totalMemoCount: Int = 0,
    val memoCountsBySubscription: Map<Long, Int> = emptyMap(),
    val allDecryptedMemos: List<VaultMemo> = emptyList(),
    val visibleMemos: List<VaultMemo> = emptyList(),
    val filter: VaultFilterState = VaultFilterState()
)

class VaultViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val filterFlow = MutableStateFlow(VaultFilterState())
    private val busyFlow = MutableStateFlow(false)
    private val pendingRecoveryCodeFlow = MutableStateFlow<String?>(null)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // In-memory thumbnail LRU cache (max ~12 MB), evicted immediately on lock
    private val thumbnailCache = object : LruCache<String, Bitmap>(12 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    init {
        container.vaultSessionManager.addOnLockedListener {
            pendingRecoveryCodeFlow.value = null
            synchronized(thumbnailCache) {
                thumbnailCache.evictAll()
            }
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
        busyFlow,
        pendingRecoveryCodeFlow
    ) { core, filter, busy, pendingCode ->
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
            isBusy = busy,
            pendingRecoveryCodeToConfirm = pendingCode,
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
            busyFlow.value = true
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
                pendingRecoveryCodeFlow.value = recoveryCode
            } catch (e: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                busyFlow.value = false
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
            busyFlow.value = true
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
                pendingRecoveryCodeFlow.value = recoveryCode
            } catch (e: Exception) {
                onValidationError(e.message ?: strings.toastAuthFailed)
            } finally {
                busyFlow.value = false
            }
        }
    }

    fun acknowledgeRecoveryCodeSaved() {
        pendingRecoveryCodeFlow.value = null
    }

    fun onSystemCredentialAuthenticated() {
        viewModelScope.launch {
            busyFlow.value = true
            try {
                val dek = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.unwrapDekWithSystemKeystore()
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
            } catch (e: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                busyFlow.value = false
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
            busyFlow.value = true
            try {
                val dek = withContext(Dispatchers.IO) {
                    container.vaultMetaDataStore.unwrapDekWithPin(pin)
                }
                try {
                    container.vaultSessionManager.unlockWithDek(dek)
                } finally {
                    dek.fill(0)
                }
            } catch (lockout: PinLockoutException) {
                val secs = ((lockout.remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
                onError(strings.vaultPinLockoutMessage(secs))
            } catch (_: Exception) {
                onError(strings.toastAuthFailed)
            } finally {
                busyFlow.value = false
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
            busyFlow.value = true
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
                _toastMessage.value = strings.toastRecoverySuccess
                onSuccess()
            } catch (_: Exception) {
                onError(strings.toastRecoveryInvalid)
            } finally {
                busyFlow.value = false
            }
        }
    }

    fun regenerateRecoveryCode() {
        viewModelScope.launch {
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            busyFlow.value = true
            try {
                val newCode = withContext(Dispatchers.IO) {
                    container.vaultSessionManager.withDek { dek ->
                        container.vaultMetaDataStore.regenerateRecoveryCode(dek)
                    }
                }
                pendingRecoveryCodeFlow.value = newCode
            } catch (_: Exception) {
                _toastMessage.value = currentStrings().toastAuthFailed
            } finally {
                busyFlow.value = false
            }
        }
    }

    fun switchToSystemLock() {
        viewModelScope.launch {
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            busyFlow.value = true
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
                busyFlow.value = false
            }
        }
    }

    fun lockVaultNow(showToast: Boolean = true) {
        viewModelScope.launch {
            val wasUnlocked = container.vaultSessionManager.isUnlocked.value
            container.vaultSessionManager.lockNow()
            if (wasUnlocked && showToast) {
                _toastMessage.value = currentStrings().toastVaultLocked
            }
        }
    }

    fun wipeAndResetVault(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            busyFlow.value = true
            try {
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
                busyFlow.value = false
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
            busyFlow.value = true
            try {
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
                busyFlow.value = false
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
            busyFlow.value = true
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
                busyFlow.value = false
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
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, tempFile)
        container.vaultSessionManager.suppressAutoLockForSystemUi()
        return tempFile to uri
    }

    fun handleDarkroomCameraResult(
        captured: Boolean,
        tempFile: File?,
        onAdded: (MemoAttachmentMeta) -> Unit
    ) {
        if (tempFile == null) return
        viewModelScope.launch {
            if (!captured || !tempFile.exists() || tempFile.length() == 0L) {
                withContext(Dispatchers.IO) { VaultFileShredder.shredAndDelete(tempFile) }
                return@launch
            }
            busyFlow.value = true
            try {
                val meta = withContext(Dispatchers.IO) {
                    try {
                        val rawBytes = tempFile.readBytes()
                        val normalized = normalizeCameraJpegBytes(rawBytes)
                        rawBytes.fill(0)
                        val attId = UUID.randomUUID().toString()
                        try {
                            container.vaultSessionManager.withDek { dek ->
                                container.vaultBlobStore.importPlainBytes(normalized, dek, attId)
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
                        VaultFileShredder.shredAndDelete(tempFile)
                    }
                }
                onAdded(meta)
            } catch (_: AttachmentTooLargeException) {
                _toastMessage.value = currentStrings().vaultErrFileTooLarge
            } catch (e: Exception) {
                _toastMessage.value = e.message ?: currentStrings().toastAuthFailed
            } finally {
                busyFlow.value = false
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
            busyFlow.value = true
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
                onAdded(meta)
                if (fromGallery) {
                    _toastMessage.value = strings.vaultGalleryDeleteHint
                }
            } catch (_: AttachmentTooLargeException) {
                _toastMessage.value = strings.vaultErrFileTooLarge
            } catch (e: Exception) {
                _toastMessage.value = e.message ?: strings.toastImportFailed("IO")
            } finally {
                busyFlow.value = false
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
            runCatching {
                container.vaultSessionManager.withDek { dek ->
                    container.vaultBlobStore.decryptToPrivateTempFile(
                        attachmentId = attachment.id,
                        fileName = attachment.displayName,
                        subdir = VaultBlobStore.TEMP_PDF_SUBDIR,
                        dek = dek
                    )
                }
            }
        }

    fun shredTempFileAsync(file: File?) {
        if (file == null) return
        viewModelScope.launch(Dispatchers.IO) {
            VaultFileShredder.shredAndDelete(file)
        }
    }

    fun openAttachmentInExternalApp(context: Context, attachment: MemoAttachmentMeta) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!container.vaultSessionManager.isUnlocked.value) return@launch
            busyFlow.value = true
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
                busyFlow.value = false
            }
        }
    }

    // --- .scm Full Encrypted Backup Export & Import ---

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
            busyFlow.value = true
            val passChars = passphrase.toCharArray()
            try {
                withContext(Dispatchers.IO) {
                    val subs = container.repository.getAllOnce()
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
                                appVersion = BuildConfig.VERSION_NAME
                            )
                        }
                    } ?: throw IllegalStateException("Unable to open output stream")
                }
                _toastMessage.value = strings.toastScmExportSuccess
            } catch (e: Exception) {
                _toastMessage.value = strings.toastScmFailed(e.message ?: "IO")
            } finally {
                passChars.fill('\u0000')
                busyFlow.value = false
            }
        }
    }

    fun parseScmBackupForImport(
        context: Context,
        sourceUri: Uri,
        passphrase: String,
        onParsed: (ScmImportBundle) -> Unit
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
            busyFlow.value = true
            val passChars = passphrase.toCharArray()
            try {
                val bundle = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openInputStream(sourceUri)
                        ?: throw IllegalStateException("Unable to open selected .scm file")
                    stream.use { input ->
                        ScmBackupManager.importScm(input, passChars).getOrThrow()
                    }
                }
                onParsed(bundle)
            } catch (e: Exception) {
                _toastMessage.value = strings.toastScmFailed(e.message ?: "Verify failed")
            } finally {
                passChars.fill('\u0000')
                busyFlow.value = false
            }
        }
    }

    fun commitScmImport(
        bundle: ScmImportBundle,
        overwriteAll: Boolean
    ) {
        viewModelScope.launch {
            val strings = currentStrings()
            if (!container.vaultSessionManager.isUnlocked.value) {
                _toastMessage.value = strings.settingsScmNeedUnlockHint
                return@launch
            }
            busyFlow.value = true
            try {
                val workingBundle = if (overwriteAll) {
                    bundle
                } else {
                    ScmBackupManager.remapAttachmentIdsForMerge(bundle)
                }
                withContext(Dispatchers.IO) {
                    if (overwriteAll) {
                        container.repository.replaceAll(emptyList())
                        container.vaultRepository.wipeAll()
                        container.vaultBlobStore.wipeAllBlobs()
                    }
                    val exportKeyToNewSubId = LinkedHashMap<Int, Long>()
                    for (subRec in workingBundle.subscriptions) {
                        val insertedId = container.repository.upsert(subRec.subscription.copy(id = 0L))
                        exportKeyToNewSubId[subRec.exportKey] = insertedId
                    }
                    container.vaultSessionManager.withDek { dek ->
                        for ((attId, plainBytes) in workingBundle.blobs) {
                            try {
                                container.vaultBlobStore.importPlainBytes(plainBytes, dek, attId)
                            } finally {
                                plainBytes.fill(0)
                            }
                        }
                        for (memoRec in workingBundle.memos) {
                            val remappedSubId = memoRec.linkedSubscriptionExportKey?.let {
                                exportKeyToNewSubId[it]
                            }
                            container.vaultRepository.saveMemo(
                                memo = memoRec.memo.copy(
                                    id = 0L,
                                    linkedSubscriptionId = remappedSubId
                                ),
                                dek = dek
                            )
                        }
                    }
                    container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
                }
                synchronized(thumbnailCache) {
                    thumbnailCache.evictAll()
                }
                _toastMessage.value = strings.toastScmImportSuccess(
                    workingBundle.subscriptions.size,
                    workingBundle.memos.size
                )
            } catch (e: Exception) {
                _toastMessage.value = strings.toastScmFailed(e.message ?: "Import failed")
            } finally {
                busyFlow.value = false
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

package com.shoucaimiao.app.ui.vault

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.SecretField
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultMemoDraft
import com.shoucaimiao.app.domain.vault.VaultMemoOrganizer
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import java.io.File
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultEditorScreen(
    existing: VaultMemo?,
    template: MemoTemplate,
    preselectedSubscriptionId: Long?,
    isVaultUnlocked: Boolean,
    subscriptions: List<Subscription>,
    vaultViewModel: VaultViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    LaunchedEffect(isVaultUnlocked) {
        if (!isVaultUnlocked) {
            onBack()
        }
    }

    val sessionKey = remember(existing?.id, template, preselectedSubscriptionId) {
        if (existing != null) {
            "edit:${existing.id}"
        } else {
            "new:${template.name}:${preselectedSubscriptionId ?: -1L}"
        }
    }

    val originalIds = remember(existing?.id) {
        existing?.attachments?.map { it.id }?.toSet() ?: emptySet()
    }

    val activeSession = remember(sessionKey) {
        vaultViewModel.editorSessionHolder.getOrCreate(
            sessionKey = sessionKey,
            originalAttachmentIds = originalIds
        ) {
            if (existing != null) {
                VaultMemoDraft(
                    id = existing.id,
                    title = existing.publicZone.title,
                    category = existing.publicZone.category,
                    isPinned = existing.isPinned,
                    linkedSubscriptionId = existing.linkedSubscriptionId,
                    tagsText = existing.publicZone.tags.joinToString(", "),
                    body = existing.publicZone.body,
                    secretFields = existing.secretZone.secretFields,
                    attachments = existing.attachments,
                    createdAtEpochMs = existing.createdAtEpochMs
                )
            } else {
                VaultMemoOrganizer.createFromTemplate(
                    template = template,
                    language = strings.language,
                    linkedSubscriptionId = preselectedSubscriptionId
                )
            }
        }
    }

    val initialDraft = activeSession.initialDraft
    val startDraft = activeSession.draft

    var title by remember(sessionKey) { mutableStateOf(startDraft.title) }
    var category by remember(sessionKey) { mutableStateOf(startDraft.category) }
    var isPinned by remember(sessionKey) { mutableStateOf(startDraft.isPinned) }
    var linkedSubId by remember(sessionKey) { mutableStateOf(startDraft.linkedSubscriptionId) }
    var tagsText by remember(sessionKey) { mutableStateOf(startDraft.tagsText) }
    var body by remember(sessionKey) { mutableStateOf(startDraft.body) }
    val secretFields = remember(sessionKey) {
        mutableStateListOf<SecretField>().apply { addAll(startDraft.secretFields) }
    }
    val attachments = remember(sessionKey) {
        mutableStateListOf<MemoAttachmentMeta>().apply { addAll(startDraft.attachments) }
    }

    val originalAttachmentIds = activeSession.originalAttachmentIds
    val newlyAddedSessionBlobIds = remember(sessionKey) {
        mutableStateListOf<String>().apply { addAll(activeSession.newlyAddedBlobIds) }
    }
    val removedExistingBlobIds = remember(sessionKey) {
        mutableStateListOf<String>().apply { addAll(activeSession.removedExistingBlobIds) }
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var savedExplicitly by remember { mutableStateOf(false) }

    fun snapshotCurrentDraft(): VaultMemoDraft = VaultMemoDraft(
        id = initialDraft.id,
        title = title,
        category = category,
        isPinned = isPinned,
        linkedSubscriptionId = linkedSubId,
        tagsText = tagsText,
        body = body,
        secretFields = secretFields.toList(),
        attachments = attachments.toList(),
        createdAtEpochMs = initialDraft.createdAtEpochMs
    )

    // Keep ViewModel-scoped session synced continuously so rotation / camera recreation never loses edits
    LaunchedEffect(
        title,
        category,
        isPinned,
        linkedSubId,
        tagsText,
        body,
        secretFields.toList(),
        attachments.toList()
    ) {
        vaultViewModel.editorSessionHolder.updateDraft(snapshotCurrentDraft())
    }

    val latestDraftProvider by rememberUpdatedState {
        if (savedExplicitly) {
            null
        } else {
            val draft = snapshotCurrentDraft()
            val changed = existing == null ||
                draft.title != initialDraft.title ||
                draft.category != initialDraft.category ||
                draft.isPinned != initialDraft.isPinned ||
                draft.linkedSubscriptionId != initialDraft.linkedSubscriptionId ||
                draft.tagsText != initialDraft.tagsText ||
                draft.body != initialDraft.body ||
                draft.secretFields != initialDraft.secretFields ||
                draft.attachments != initialDraft.attachments
            if (changed && draft.hasMeaningfulContent) {
                draft to removedExistingBlobIds.toSet()
            } else {
                null
            }
        }
    }

    // Bind pre-lock flush so pressing screen-off mid-edit auto-encrypts & saves the draft before DEK is zeroed
    DisposableEffect(vaultViewModel) {
        vaultViewModel.bindDirtyEditorDraftFlush { latestDraftProvider() }
        onDispose {
            vaultViewModel.bindDirtyEditorDraftFlush(null)
        }
    }

    fun discardAndExit() {
        savedExplicitly = true
        vaultViewModel.bindDirtyEditorDraftFlush(null)
        val cleared = vaultViewModel.editorSessionHolder.clear()
        val blobsToDrop = (newlyAddedSessionBlobIds.toSet() + (cleared?.newlyAddedBlobIds ?: emptyList()))
        for (uncommittedId in blobsToDrop) {
            if (uncommittedId !in originalAttachmentIds) {
                vaultViewModel.deleteUncommittedDraftBlob(uncommittedId)
            }
        }
        onBack()
    }

    BackHandler(onBack = ::discardAndExit)

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { captured ->
        vaultViewModel.handleDarkroomCameraResult(captured) { meta ->
            newlyAddedSessionBlobIds.add(meta.id)
            vaultViewModel.editorSessionHolder.recordNewlyAddedBlob(meta.id)
            attachments.add(meta)
            validationError = null
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vaultViewModel.importAttachmentFromUri(context, uri, fromGallery = true) { meta ->
                newlyAddedSessionBlobIds.add(meta.id)
                vaultViewModel.editorSessionHolder.recordNewlyAddedBlob(meta.id)
                attachments.add(meta)
                validationError = null
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vaultViewModel.importAttachmentFromUri(context, uri, fromGallery = false) { meta ->
                newlyAddedSessionBlobIds.add(meta.id)
                vaultViewModel.editorSessionHolder.recordNewlyAddedBlob(meta.id)
                attachments.add(meta)
                validationError = null
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = ::discardAndExit) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                }
                Text(
                    text = if (existing == null) strings.vaultNewTitle else strings.vaultEditTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        val draft = snapshotCurrentDraft()
                        vaultViewModel.saveMemoDraft(
                            draft = draft,
                            removedAttachmentIds = removedExistingBlobIds.toSet(),
                            onValidationError = { err -> validationError = err },
                            onSaved = { savedId ->
                                savedExplicitly = true
                                onSaved(savedId)
                            }
                        )
                    }
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Card 1: Title, Category, Pin & Subscription Binding
            VaultStyleCard {
                Text(
                    text = strings.vaultGroupBasicTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text(strings.vaultFieldTitleLabel) },
                    placeholder = { Text(strings.vaultFieldTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.vaultFieldCategoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (cat in MemoCategory.entries) {
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.memoCategoryLabel(cat)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text(strings.vaultFieldTagsLabel) },
                    placeholder = { Text(strings.vaultFieldTagsPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.vaultFieldPinTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }

                if (subscriptions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.vaultFieldLinkSubLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = linkedSubId == null,
                            onClick = { linkedSubId = null },
                            label = { Text(strings.vaultUnlinkedSubLabel) }
                        )
                        for (sub in subscriptions) {
                            FilterChip(
                                selected = linkedSubId == sub.id,
                                onClick = { linkedSubId = sub.id },
                                label = {
                                    Text(
                                        text = sub.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Card 2: Secret Credentials (Black Zone)
            VaultStyleCard {
                Text(
                    text = strings.vaultGroupSecretsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))

                secretFields.forEachIndexed { index, field ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = field.label,
                                onValueChange = { next ->
                                    secretFields[index] = field.copy(label = next)
                                },
                                label = { Text(strings.vaultSecretLabelHint) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { secretFields.removeAt(index) }
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = field.value,
                            onValueChange = { next ->
                                secretFields[index] = field.copy(value = next)
                                validationError = null
                            },
                            label = { Text(strings.vaultSecretValueHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = field.isMasked,
                                    onCheckedChange = { masked ->
                                        secretFields[index] = field.copy(isMasked = masked)
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.vaultSecretMaskLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            TextButton(
                                onClick = {
                                    val generated = VaultMemoOrganizer.generateStrongPassword(16)
                                    secretFields[index] = field.copy(value = generated, isMasked = true)
                                    validationError = null
                                }
                            ) {
                                Text(strings.vaultSecretGeneratePwdBtn)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        secretFields.add(
                            SecretField(
                                id = UUID.randomUUID().toString(),
                                label = "",
                                value = "",
                                isMasked = true
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.vaultSecretAddBtn)
                }
            }

            // Card 3: Freeform Notes, Private Darkroom Camera & Encrypted Files
            VaultStyleCard {
                Text(
                    text = strings.vaultGroupContentFilesTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it; validationError = null },
                    label = { Text(strings.vaultBodyLabel) },
                    placeholder = { Text(strings.vaultBodyPlaceholder) },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.vaultAttachmentsSectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = {
                            val (_, uri) = vaultViewModel.prepareDarkroomCameraTarget(context)
                            cameraLauncher.launch(uri)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.vaultCameraCaptureBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            vaultViewModel.suppressAutoLockForSystemUi()
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.vaultPickImageBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            vaultViewModel.suppressAutoLockForSystemUi()
                            documentPickerLauncher.launch(arrayOf("*/*"))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.vaultPickDocumentBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (attachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    attachments.forEachIndexed { idx, att ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = att.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.vaultAttachmentMetaLine(
                                                VaultFormatters.formatFileSize(att.sizeBytes),
                                                VaultFormatters.formatDateTime(att.addedAtEpochMs)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilterChip(
                                        selected = att.isSensitive,
                                        onClick = {
                                            attachments[idx] = att.copy(isSensitive = !att.isSensitive)
                                        },
                                        label = {
                                            Text(
                                                if (att.isSensitive) {
                                                    strings.vaultAttachmentSensitiveBadge
                                                } else {
                                                    strings.vaultAttachmentNormalBadge
                                                },
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            attachments.removeAt(idx)
                                            if (att.id in originalAttachmentIds) {
                                                removedExistingBlobIds.add(att.id)
                                                vaultViewModel.editorSessionHolder.recordRemovedExistingBlob(att.id)
                                            } else {
                                                newlyAddedSessionBlobIds.remove(att.id)
                                                vaultViewModel.editorSessionHolder.removeNewlyAddedBlobRecord(att.id)
                                                vaultViewModel.deleteUncommittedDraftBlob(att.id)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = strings.delete,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = att.note,
                                    onValueChange = { nextNote ->
                                        attachments[idx] = att.copy(note = nextNote)
                                    },
                                    placeholder = { Text(strings.vaultAttachmentNotePlaceholder) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val draft = snapshotCurrentDraft()
                    vaultViewModel.saveMemoDraft(
                        draft = draft,
                        removedAttachmentIds = removedExistingBlobIds.toSet(),
                        onValidationError = { err -> validationError = err },
                        onSaved = { savedId ->
                            savedExplicitly = true
                            onSaved(savedId)
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(strings.save, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

package com.shoucaimiao.app.ui.vault

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.domain.model.AttachmentKind
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.ui.i18n.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultDetailScreen(
    memo: VaultMemo?,
    isVaultUnlocked: Boolean,
    linkedSubscription: Subscription?,
    vaultViewModel: VaultViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenViewer: (Long, String) -> Unit,
    onOpenSubscription: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    LaunchedEffect(isVaultUnlocked) {
        if (!isVaultUnlocked) {
            onBack()
        }
    }

    if (memo == null) {
        return
    }

    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingExternalAttachment by remember { mutableStateOf<MemoAttachmentMeta?>(null) }
    val revealedMap = remember(memo.id) { mutableStateMapOf<String, Boolean>() }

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
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                }
                Text(
                    text = strings.vaultDetailTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { vaultViewModel.togglePin(memo) }) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = strings.vaultPinnedBadge,
                        tint = if (memo.isPinned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                }
                IconButton(onClick = { onEdit(memo.id) }) {
                    Icon(Icons.Default.Edit, contentDescription = strings.vaultEditBtn)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                IconButton(onClick = { vaultViewModel.lockVaultNow(showToast = true) }) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = strings.vaultLockNowDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header & Linked Subscription
            item(key = "header") {
                VaultStyleCard {
                    Text(
                        text = memo.publicZone.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VaultMiniPill(strings.memoCategoryLabel(memo.publicZone.category), highlight = true)
                        if (memo.isPinned) {
                            VaultMiniPill(strings.vaultPinnedBadge)
                        }
                        for (tag in memo.publicZone.tags) {
                            VaultMiniPill("#$tag")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.vaultTimestampLine(
                            VaultFormatters.formatDateTime(memo.createdAtEpochMs),
                            VaultFormatters.formatDateTime(memo.updatedAtEpochMs)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (memo.linkedSubscriptionId != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        if (linkedSubscription != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.vaultLinkedSubCardTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${linkedSubscription.name} · ${strings.dueDatePrefix}${linkedSubscription.effectiveDueDate}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                FilledTonalButton(onClick = { onOpenSubscription(linkedSubscription.id) }) {
                                    Text(strings.vaultOpenSubscriptionBtn)
                                }
                            }
                        } else {
                            Text(
                                text = strings.vaultDeletedSubLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Black Zone: Secret Credentials
            if (memo.secretZone.secretFields.isNotEmpty()) {
                item(key = "secrets") {
                    VaultStyleCard {
                        Text(
                            text = strings.vaultSecretZoneBadge,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        memo.secretZone.secretFields.forEachIndexed { idx, field ->
                            val isRevealed = revealedMap[field.id] ?: (!field.isMasked)
                            if (idx > 0) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = field.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isRevealed) field.value else "••••••••••••",
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (field.isMasked) {
                                        TextButton(
                                            onClick = { revealedMap[field.id] = !isRevealed }
                                        ) {
                                            Text(
                                                if (isRevealed) strings.vaultHideSecretDesc else strings.vaultShowSecretDesc
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { vaultViewModel.copySensitive(field.label, field.value) }
                                    ) {
                                        Text(strings.vaultCopySecretBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Public Zone: Notes
            if (memo.publicZone.body.isNotBlank()) {
                item(key = "body") {
                    VaultStyleCard {
                        Text(
                            text = strings.vaultPublicZoneTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SelectionContainer {
                            Text(
                                text = memo.publicZone.body,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // 4. Encrypted Attachments & Darkroom Photos
            if (memo.attachments.isNotEmpty()) {
                item(key = "attachments") {
                    VaultStyleCard {
                        Text(
                            text = "${strings.vaultAttachmentsSectionTitle} (${memo.attachments.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        memo.attachments.forEachIndexed { idx, att ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                            AttachmentDetailRow(
                                attachment = att,
                                vaultViewModel = vaultViewModel,
                                onToggleSensitive = {
                                    vaultViewModel.toggleAttachmentSensitive(memo, att.id)
                                },
                                onOpen = {
                                    if (att.kind == AttachmentKind.OTHER) {
                                        pendingExternalAttachment = att
                                    } else {
                                        onOpenViewer(memo.id, att.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.vaultDeleteMemoDialogTitle) },
            text = { Text(strings.vaultDeleteMemoDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        vaultViewModel.deleteMemo(memo) { onBack() }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.delete, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (pendingExternalAttachment != null) {
        val targetAtt = pendingExternalAttachment!!
        AlertDialog(
            onDismissRequest = { pendingExternalAttachment = null },
            title = { Text(strings.vaultViewerExternalDialogTitle) },
            text = { Text(strings.vaultViewerExternalDialogBody) },
            confirmButton = {
                TextButton(onClick = {
                    pendingExternalAttachment = null
                    vaultViewModel.openAttachmentInExternalApp(context, targetAtt)
                }) {
                    Text(strings.vaultViewerExternalOpenBtn, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExternalAttachment = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun AttachmentDetailRow(
    attachment: MemoAttachmentMeta,
    vaultViewModel: VaultViewModel,
    onToggleSensitive: () -> Unit,
    onOpen: () -> Unit
) {
    val strings = LocalAppStrings.current
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, attachment.id, attachment.kind) {
        if (attachment.kind == AttachmentKind.IMAGE) {
            value = vaultViewModel.loadThumbnail(attachment.id, maxSidePx = 192)
        }
    }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap!!.asImageBitmap(),
                        contentDescription = attachment.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val badgeText = when (attachment.kind) {
                        AttachmentKind.IMAGE -> "IMG"
                        AttachmentKind.PDF -> "PDF"
                        AttachmentKind.TEXT -> "TXT"
                        AttachmentKind.OTHER -> "DOC"
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.note.ifBlank { attachment.displayName },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (attachment.note.isNotBlank()) {
                    Text(
                        text = attachment.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.vaultAttachmentMetaLine(
                        VaultFormatters.formatFileSize(attachment.sizeBytes),
                        VaultFormatters.formatDateTime(attachment.addedAtEpochMs)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onToggleSensitive,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (attachment.isSensitive) {
                        strings.vaultAttachmentSensitiveBadge
                    } else {
                        strings.vaultAttachmentNormalBadge
                    },
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

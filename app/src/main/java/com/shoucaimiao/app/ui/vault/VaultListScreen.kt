package com.shoucaimiao.app.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.data.vault.VaultAuthMode
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultSortOrder
import com.shoucaimiao.app.domain.vault.VaultMemoOrganizer
import com.shoucaimiao.app.ui.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VaultListScreen(
    vaultState: VaultUiState,
    subscriptions: List<Subscription>,
    graceTimeoutSeconds: Int,
    onSelectCategory: (MemoCategory?) -> Unit,
    onToggleOnlyLinked: (Boolean) -> Unit,
    onClearFocusedSubscription: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSortOrder: () -> Unit,
    onLockNow: () -> Unit,
    onUpdateGraceTimeout: (Int) -> Unit,
    onRegenerateRecoveryCode: () -> Unit,
    onSwitchToSystemLock: () -> Unit,
    onCreateWithTemplate: (MemoTemplate, Long?) -> Unit,
    onOpenMemoDetail: (Long) -> Unit,
    onOpenSubscription: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val subById = remember(subscriptions) { subscriptions.associateBy { it.id } }

    var showSearchBar by rememberSaveable { mutableStateOf(vaultState.filter.searchQuery.isNotEmpty()) }
    var showTemplateSheet by rememberSaveable { mutableStateOf(false) }
    var showSecurityDialog by rememberSaveable { mutableStateOf(false) }
    var showRegenConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.vaultTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar && vaultState.filter.searchQuery.isNotEmpty()) {
                            onSearchQueryChange("")
                        }
                    }) {
                        Icon(Icons.Default.Search, contentDescription = strings.vaultSearchPlaceholder)
                    }
                    IconButton(onClick = { showSecurityDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = strings.vaultSecurityMenuDesc)
                    }
                    IconButton(onClick = onLockNow) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = strings.vaultLockNowDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (showSearchBar) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = vaultState.filter.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(strings.vaultSearchPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            if (vaultState.filter.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = strings.clear)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isAllSelected = vaultState.filter.selectedCategory == null &&
                        !vaultState.filter.onlyLinked &&
                        vaultState.filter.linkedSubscriptionId == null

                    FilterChip(
                        selected = isAllSelected,
                        onClick = {
                            onClearFocusedSubscription()
                            onSelectCategory(null)
                        },
                        label = { Text(strings.vaultFilterAll) }
                    )
                    FilterChip(
                        selected = vaultState.filter.onlyLinked,
                        onClick = { onToggleOnlyLinked(!vaultState.filter.onlyLinked) },
                        label = { Text(strings.vaultFilterLinkedOnly) }
                    )
                    for (cat in MemoCategory.entries) {
                        FilterChip(
                            selected = vaultState.filter.selectedCategory == cat,
                            onClick = {
                                val next = if (vaultState.filter.selectedCategory == cat) null else cat
                                onSelectCategory(next)
                            },
                            label = { Text(strings.memoCategoryLabel(cat)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val focusedSub = vaultState.filter.linkedSubscriptionId?.let { subById[it] }
                    if (focusedSub != null) {
                        Surface(
                            onClick = onClearFocusedSubscription,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = focusedSub.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = strings.clear,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.vaultSecretZoneBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(onClick = onToggleSortOrder) {
                        Text(
                            text = if (vaultState.filter.sortOrder == VaultSortOrder.UPDATED_DESC) {
                                strings.vaultSortUpdated
                            } else {
                                strings.vaultSortCreated
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showTemplateSheet = true },
                icon = { Icon(Icons.Default.Add, contentDescription = strings.vaultNewFabDesc) },
                text = { Text(strings.vaultNewFabDesc) }
            )
        }
    ) { innerPadding ->
        if (vaultState.allDecryptedMemos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cat_vault_empty),
                        contentDescription = null,
                        modifier = Modifier.size(164.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.vaultEmptyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.vaultEmptySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(onClick = { showTemplateSheet = true }) {
                        Text(strings.vaultEmptyAddBtn)
                    }
                }
            }
        } else if (vaultState.visibleMemos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.vaultNoMatchTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(vaultState.visibleMemos, key = { it.id }) { memo ->
                    val linkedSub = memo.linkedSubscriptionId?.let { subById[it] }
                    VaultMemoListCard(
                        memo = memo,
                        linkedSubscription = linkedSub,
                        onClick = { onOpenMemoDetail(memo.id) },
                        onOpenSubscription = { subId -> onOpenSubscription(subId) }
                    )
                }
            }
        }
    }

    if (showTemplateSheet) {
        ModalBottomSheet(onDismissRequest = { showTemplateSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.vaultTemplateSheetTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                for (template in MemoTemplate.entries) {
                    VaultStyleCard(
                        onClick = {
                            showTemplateSheet = false
                            onCreateWithTemplate(template, vaultState.filter.linkedSubscriptionId)
                        }
                    ) {
                        Text(
                            text = strings.memoTemplateTitle(template),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = strings.memoTemplateSubtitle(template),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showSecurityDialog) {
        val deviceSecure = remember(context) { VaultAuthenticator.isDeviceSecure(context) }
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            title = { Text(strings.vaultSecurityDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.vaultGraceTimeoutTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (sec in listOf(0, 60, 300)) {
                            FilterChip(
                                selected = graceTimeoutSeconds == sec,
                                onClick = { onUpdateGraceTimeout(sec) },
                                label = { Text(strings.vaultGraceOptionLabel(sec)) }
                            )
                        }
                    }

                    if (vaultState.authMode == VaultAuthMode.APP_PIN && deviceSecure) {
                        OutlinedButton(
                            onClick = {
                                showSecurityDialog = false
                                onSwitchToSystemLock()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.vaultSwitchToSystemLockBtn)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            showSecurityDialog = false
                            showRegenConfirm = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.vaultRegenerateRecoveryBtn)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSecurityDialog = false }) {
                    Text(strings.confirm)
                }
            }
        )
    }

    if (showRegenConfirm) {
        AlertDialog(
            onDismissRequest = { showRegenConfirm = false },
            title = { Text(strings.vaultRegenerateRecoveryBtn) },
            text = { Text(strings.vaultRegenerateConfirmBody) },
            confirmButton = {
                TextButton(onClick = {
                    showRegenConfirm = false
                    onRegenerateRecoveryCode()
                }) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegenConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultMemoListCard(
    memo: VaultMemo,
    linkedSubscription: Subscription?,
    onClick: () -> Unit,
    onOpenSubscription: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val preview = remember(memo) { VaultMemoOrganizer.safePreviewText(memo) }
    val secretCount = memo.secretZone.secretFields.size
    val imgCount = memo.imageCount
    val docCount = memo.docCount

    VaultStyleCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (memo.isPinned) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = strings.vaultPinnedBadge,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = memo.publicZone.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (linkedSubscription != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { onOpenSubscription(linkedSubscription.id) },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = linkedSubscription.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (preview.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VaultMiniPill(strings.memoCategoryLabel(memo.publicZone.category))
            if (secretCount > 0) {
                VaultMiniPill(strings.vaultSecretCountBadge(secretCount), highlight = true)
            }
            if (imgCount > 0) {
                VaultMiniPill(strings.vaultImageCountBadge(imgCount))
            }
            if (docCount > 0) {
                VaultMiniPill(strings.vaultDocCountBadge(docCount))
            }
            for (tag in memo.publicZone.tags.take(3)) {
                VaultMiniPill("#$tag")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.vaultTimestampLine(
                VaultFormatters.formatDate(memo.createdAtEpochMs),
                VaultFormatters.formatDateTime(memo.updatedAtEpochMs)
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        )
    }
}

@Composable
internal fun VaultMiniPill(
    text: String,
    highlight: Boolean = false
) {
    val bg = if (highlight) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val fg = if (highlight) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

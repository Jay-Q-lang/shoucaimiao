package com.shoucaimiao.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.BuildConfig
import com.shoucaimiao.app.R
import com.shoucaimiao.app.data.backup.BackupImportBundle
import com.shoucaimiao.app.data.backup.BackupManager
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AndroidOemResolver
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.vault.VaultUiState
import com.shoucaimiao.app.ui.vault.VaultViewModel
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.theme.TABULAR_NUMS
import com.shoucaimiao.app.ui.theme.paletteSwatchColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val RATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    vaultState: VaultUiState,
    vaultViewModel: VaultViewModel,
    onOpenHealthCheck: () -> Unit,
    onNavigateToVault: () -> Unit,
    onUpdateReminderTime: (Int, Int) -> Unit,
    onSetDailySummaryEnabled: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemePalette: (ThemePalette) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetVaultGraceTimeout: (Int) -> Unit,
    onRefreshExchangeRates: () -> Unit,
    onBuildJsonBackup: suspend () -> String,
    onImportBackupBundle: (BackupImportBundle, Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val oemProfile = remember(strings.language) {
        AndroidOemResolver.currentDevice(strings.language)
    }
    val isDark = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var showTimePicker by remember { mutableStateOf(false) }
    var pendingImportedBundle by remember { mutableStateOf<BackupImportBundle?>(null) }

    var showScmExportPassDialog by remember { mutableStateOf(false) }
    var pendingScmExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingScmImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val scmExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = pendingScmExportPassphrase
        pendingScmExportPassphrase = null
        if (uri != null && !pass.isNullOrEmpty()) {
            vaultViewModel.exportScmBackup(context, uri, pass)
        }
    }

    val scmImportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingScmImportUri = uri
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = onBuildJsonBackup()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }
                }
                if (result.isSuccess) {
                    onShowMessage(
                        strings.toastExportSuccess(
                            uiState.allSubscriptions.size,
                            uiState.paymentRecords.size
                        )
                    )
                } else {
                    onShowMessage(
                        strings.toastExportFailed(
                            result.exceptionOrNull()?.message ?: "IO error"
                        )
                    )
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Input stream unavailable")
                        BackupManager.importBundleFromJson(text).getOrThrow()
                    }
                }
                parsed.onSuccess { bundle ->
                    if (bundle.subscriptions.isEmpty() && bundle.payments.isEmpty()) {
                        onShowMessage(strings.toastImportEmpty)
                    } else {
                        pendingImportedBundle = bundle
                    }
                }.onFailure { e ->
                    onShowMessage(strings.toastImportFailed(e.message ?: "Invalid JSON"))
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_anime_nav_settings),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Health Check Entry
            item(key = "health_check_entry") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenHealthCheck),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.settingsHealthEntryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.settingsHealthEntrySubtitle(
                                    oemProfile.deviceSummary,
                                    oemProfile.brandDisplayName
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 2. Appearance & 3 Theme Palettes
            item(key = "appearance_and_palette") {
                SettingsGroupCard {
                    Text(
                        text = strings.settingsAppearanceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.settingsThemeModeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (mode in ThemeMode.entries) {
                            FilterChip(
                                selected = uiState.settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(strings.themeModeOptionLabel(mode)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.settingsPaletteLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (palette in ThemePalette.entries) {
                            val (primarySwatch, containerSwatch) = paletteSwatchColors(palette, isDark)
                            val selected = uiState.settings.themePalette == palette
                            FilterChip(
                                selected = selected,
                                onClick = { onSetThemePalette(palette) },
                                leadingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(primarySwatch)
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(containerSwatch)
                                                .border(0.5.dp, primarySwatch.copy(alpha = 0.5f), CircleShape)
                                        )
                                    }
                                },
                                label = { Text(strings.themePaletteOptionLabel(palette)) }
                            )
                        }
                    }
                }
            }

            // 3. Language / 语言 Hot-Switcher
            item(key = "language_section") {
                SettingsGroupCard {
                    Text(
                        text = strings.settingsLanguageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (lang in AppLanguage.entries) {
                            FilterChip(
                                selected = uiState.settings.appLanguage == lang,
                                onClick = { onSetAppLanguage(lang) },
                                label = { Text(strings.appLanguageOptionLabel(lang)) }
                            )
                        }
                    }
                }
            }

            // 4. Reminder Schedule
            item(key = "reminder_section") {
                SettingsGroupCard {
                    Text(
                        text = strings.settingsReminderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.settingsDailyTimeTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = strings.settingsDailyTimeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        FilledTonalButton(onClick = { showTimePicker = true }) {
                            Text(
                                text = uiState.settings.formattedReminderTime,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.settingsDailySummaryTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = strings.settingsDailySummaryDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = uiState.settings.dailySummaryEnabled,
                            onCheckedChange = onSetDailySummaryEnabled
                        )
                    }
                }
            }

            // 5. Currencies & Live Exchange Rates
            item(key = "exchange_rate_section") {
                val rateTable = uiState.settings.exchangeRateTable
                val updatedMs = uiState.settings.exchangeRatesUpdatedAtMs
                val localizedSource = strings.localizeRateSource(rateTable.source)
                val updatedLabel = if (updatedMs > 0L) {
                    val timeStr = Instant.ofEpochMilli(updatedMs)
                        .atZone(ZoneId.systemDefault())
                        .format(RATE_TIME_FMT)
                    strings.settingsRatesUpdated(localizedSource, timeStr)
                } else {
                    strings.settingsRatesOffline(localizedSource)
                }
                val previewCodes = listOf("HKD", "USD", "JPY", "EUR", "GBP", "TWD")

                SettingsGroupCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.settingsRatesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = updatedLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onRefreshExchangeRates,
                            enabled = !uiState.isRefreshingRates
                        ) {
                            Text(
                                if (uiState.isRefreshingRates) strings.refreshingText else strings.refreshRatesBtn
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (code in previewCodes) {
                            val r = rateTable.rateToCny(code)
                                .setScale(4, RoundingMode.HALF_UP)
                                .stripTrailingZeros()
                                .toPlainString()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "1 $code ≈ ¥$r",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5.5 Private Vault Auto-Lock & Full Encrypted .scm Backup
            item(key = "vault_security_and_scm_section") {
                SettingsGroupCard {
                    Text(
                        text = strings.settingsVaultSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.settingsVaultGraceDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (sec in listOf(0, 60, 300)) {
                            androidx.compose.material3.FilterChip(
                                selected = uiState.settings.vaultGraceTimeoutSeconds == sec,
                                onClick = { onSetVaultGraceTimeout(sec) },
                                label = { Text(strings.vaultGraceOptionLabel(sec)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    androidx.compose.material3.HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = strings.settingsScmBackupTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.settingsScmBackupDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (!vaultState.isInitialized) {
                                    onShowMessage(strings.settingsScmNeedInitHint)
                                    onNavigateToVault()
                                } else if (!vaultState.isUnlocked) {
                                    onShowMessage(strings.settingsScmNeedUnlockHint)
                                    onNavigateToVault()
                                } else {
                                    showScmExportPassDialog = true
                                }
                            },
                            enabled = !vaultState.isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.settingsScmExportBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                if (!vaultState.isInitialized) {
                                    onShowMessage(strings.settingsScmNeedInitHint)
                                    onNavigateToVault()
                                } else if (!vaultState.isUnlocked) {
                                    onShowMessage(strings.settingsScmNeedUnlockHint)
                                    onNavigateToVault()
                                } else {
                                    vaultViewModel.suppressAutoLockForSystemUi()
                                    scmImportFileLauncher.launch(arrayOf("*/*"))
                                }
                            },
                            enabled = !vaultState.isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.settingsScmImportBtn)
                        }
                    }
                }
            }

            // 6. Offline JSON Backup
            item(key = "backup_section") {
                SettingsGroupCard {
                    Text(
                        text = strings.settingsBackupTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.settingsJsonBackupSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.settingsBackupDesc(
                            uiState.allSubscriptions.size,
                            uiState.paymentRecords.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val dateTag = LocalDate.now()
                                    .format(DateTimeFormatter.BASIC_ISO_DATE)
                                exportLauncher.launch("${strings.settingsBackupFilePrefix}_$dateTag.json")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.settingsExportBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.settingsImportBtn)
                        }
                    }
                }
            }

            // 7. About PennyCat
            item(key = "about_section") {
                SettingsGroupCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cat_avatar),
                            contentDescription = strings.appName,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.settingsAboutTitle(BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.settingsAboutDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = uiState.settings.reminderHour,
            initialMinute = uiState.settings.reminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.settingsTimePickerTitle) },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateReminderTime(pickerState.hour, pickerState.minute)
                        showTimePicker = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showScmExportPassDialog) {
        ScmPassphraseDialog(
            isExport = true,
            onDismiss = { showScmExportPassDialog = false },
            onConfirmPassphrase = { passphrase ->
                showScmExportPassDialog = false
                pendingScmExportPassphrase = passphrase
                vaultViewModel.suppressAutoLockForSystemUi()
                val dateTag = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                scmExportLauncher.launch("${strings.settingsScmFilePrefix}_$dateTag.scm")
            }
        )
    }

    if (pendingScmImportUri != null) {
        val targetUri = pendingScmImportUri!!
        ScmPassphraseDialog(
            isExport = false,
            onDismiss = { pendingScmImportUri = null },
            onConfirmPassphrase = { passphrase ->
                pendingScmImportUri = null
                vaultViewModel.verifyScmBackupForImport(
                    context = context,
                    sourceUri = targetUri,
                    passphrase = passphrase
                )
            }
        )
    }

    val scmSummary = vaultState.pendingScmSummary
    if (scmSummary != null) {
        AlertDialog(
            onDismissRequest = { vaultViewModel.cancelPendingScmImport() },
            title = {
                Text(
                    strings.settingsScmImportModeTitle(
                        scmSummary.subscriptionCount,
                        scmSummary.memoCount,
                        scmSummary.paymentCount
                    )
                )
            },
            text = { Text(strings.settingsImportDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vaultViewModel.commitPendingScmImport(context, overwriteAll = false)
                    }
                ) { Text(strings.settingsImportMergeBtn) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { vaultViewModel.cancelPendingScmImport() }) {
                        Text(strings.cancel)
                    }
                    TextButton(
                        onClick = {
                            vaultViewModel.commitPendingScmImport(context, overwriteAll = true)
                        }
                    ) {
                        Text(strings.settingsImportOverwriteBtn, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }

    if (pendingImportedBundle != null) {
        val bundle = pendingImportedBundle!!
        AlertDialog(
            onDismissRequest = { pendingImportedBundle = null },
            title = {
                Text(
                    strings.settingsImportDialogTitle(
                        bundle.subscriptions.size,
                        bundle.payments.size
                    )
                )
            },
            text = { Text(strings.settingsImportDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportedBundle = null
                        onImportBackupBundle(bundle, false)
                    }
                ) { Text(strings.settingsImportMergeBtn) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingImportedBundle = null }) {
                        Text(strings.cancel)
                    }
                    TextButton(
                        onClick = {
                            pendingImportedBundle = null
                            onImportBackupBundle(bundle, true)
                        }
                    ) {
                        Text(strings.settingsImportOverwriteBtn, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }
}

@Composable
private fun ScmPassphraseDialog(
    isExport: Boolean,
    onDismiss: () -> Unit,
    onConfirmPassphrase: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var errText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isExport) strings.settingsScmPassphraseExportTitle
                else strings.settingsScmPassphraseImportTitle
            )
        },
        text = {
            Column {
                Text(
                    text = strings.settingsScmPassphraseHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = pass1,
                    onValueChange = { pass1 = it; errText = null },
                    label = { Text(strings.settingsScmPassphraseLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = errText != null && !isExport,
                    supportingText = if (!isExport && errText != null) ({ Text(errText!!) }) else null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isExport) {
                    Spacer(modifier = Modifier.height(10.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = pass2,
                        onValueChange = { pass2 = it; errText = null },
                        label = { Text(strings.settingsScmPassphraseConfirmLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = errText != null,
                        supportingText = errText?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (pass1.length < 8) {
                        errText = strings.settingsScmErrShortPass
                    } else if (isExport && pass1 != pass2) {
                        errText = strings.settingsScmErrMismatch
                    } else {
                        onConfirmPassphrase(pass1)
                    }
                }
            ) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun SettingsGroupCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

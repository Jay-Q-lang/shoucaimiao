package com.shoucaimiao.app.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shoucaimiao.app.domain.model.AndroidOemResolver
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.theme.LocalAlertColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthCheckScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSetAutostartConfirmed: (Boolean) -> Unit,
    onSetBadgeConfirmed: (Boolean) -> Unit,
    onSetRecentTaskLockConfirmed: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val oemProfile = remember(strings.language) {
        AndroidOemResolver.currentDevice(strings.language)
    }

    var notifGranted by remember {
        mutableStateOf(OemSettingsNavigator.isNotificationGranted(context))
    }
    var exactAlarmGranted by remember {
        mutableStateOf(OemSettingsNavigator.isExactAlarmGranted(context))
    }
    var batteryIgnored by remember {
        mutableStateOf(OemSettingsNavigator.isIgnoringBatteryOptimizations(context))
    }

    fun refreshSystemChecks() {
        notifGranted = OemSettingsNavigator.isNotificationGranted(context)
        exactAlarmGranted = OemSettingsNavigator.isExactAlarmGranted(context)
        batteryIgnored = OemSettingsNavigator.isIgnoringBatteryOptimizations(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemChecks()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshSystemChecks()
        if (!OemSettingsNavigator.isNotificationGranted(context)) {
            OemSettingsNavigator.openNotificationSettings(context)
        }
    }

    val passedCount = listOf(
        notifGranted,
        exactAlarmGranted,
        batteryIgnored,
        uiState.settings.autostartConfirmed,
        uiState.settings.badgeConfirmed,
        uiState.settings.recentTaskLockConfirmed
    ).count { it }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text(strings.healthTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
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
            item(key = "summary_card") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = "${oemProfile.deviceSummary} · ${oemProfile.brandDisplayName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.healthProgressTitle(passedCount, 6),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = oemProfile.healthCheckSummaryHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "step_1_notif") {
                HealthStepCard(
                    stepNumber = 1,
                    title = strings.healthStep1Title,
                    description = strings.healthStep1Desc,
                    isPassed = notifGranted,
                    actionText = if (notifGranted) strings.healthStep1ActionPassed else strings.healthStep1ActionPending,
                    onClick = {
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            OemSettingsNavigator.openNotificationSettings(context)
                        }
                    }
                )
            }

            item(key = "step_2_alarm") {
                HealthStepCard(
                    stepNumber = 2,
                    title = strings.healthStep2Title,
                    description = strings.healthStep2Desc,
                    isPassed = exactAlarmGranted,
                    actionText = if (exactAlarmGranted) strings.healthStep2ActionPassed else strings.healthStep2ActionPending,
                    onClick = {
                        OemSettingsNavigator.openExactAlarmSettings(context)
                    }
                )
            }

            item(key = "step_3_battery") {
                HealthStepCard(
                    stepNumber = 3,
                    title = strings.healthStep3Title,
                    description = oemProfile.batteryDescription,
                    isPassed = batteryIgnored,
                    actionText = if (batteryIgnored) strings.healthStep3ActionPassed else strings.healthStep3ActionPending,
                    onClick = {
                        OemSettingsNavigator.requestIgnoreBatteryOptimizations(context)
                    },
                    secondaryActionText = oemProfile.batterySecondaryButtonLabel,
                    onSecondaryClick = {
                        OemSettingsNavigator.openOemBatterySaverSettings(context, strings.language)
                    }
                )
            }

            item(key = "step_4_autostart") {
                HealthStepCard(
                    stepNumber = 4,
                    title = oemProfile.autostartTitle,
                    description = oemProfile.autostartDescription,
                    isPassed = uiState.settings.autostartConfirmed,
                    actionText = oemProfile.autostartButtonLabel,
                    onClick = {
                        OemSettingsNavigator.openOemAutostartSettings(context)
                    },
                    manualConfirmChecked = uiState.settings.autostartConfirmed,
                    manualConfirmLabel = oemProfile.autostartConfirmLabel,
                    onManualConfirmChange = onSetAutostartConfirmed
                )
            }

            item(key = "step_5_badge") {
                HealthStepCard(
                    stepNumber = 5,
                    title = strings.healthStep5Title,
                    description = oemProfile.badgeGuideDescription,
                    isPassed = uiState.settings.badgeConfirmed,
                    actionText = strings.healthStep5PrimaryBtn,
                    onClick = {
                        OemSettingsNavigator.openNotificationSettings(context)
                    },
                    secondaryActionText = strings.healthStep5SecondaryBtn,
                    onSecondaryClick = {
                        OemSettingsNavigator.openUrgentChannelSettings(context, strings.language)
                    },
                    manualConfirmChecked = uiState.settings.badgeConfirmed,
                    manualConfirmLabel = strings.healthStep5ConfirmLabel,
                    onManualConfirmChange = onSetBadgeConfirmed
                )
            }

            item(key = "step_6_lock") {
                HealthStepCard(
                    stepNumber = 6,
                    title = oemProfile.recentTaskLockTitle,
                    description = oemProfile.recentTaskLockGuide,
                    isPassed = uiState.settings.recentTaskLockConfirmed,
                    actionText = null,
                    onClick = null,
                    manualConfirmChecked = uiState.settings.recentTaskLockConfirmed,
                    manualConfirmLabel = strings.healthStep6ConfirmLabel,
                    onManualConfirmChange = onSetRecentTaskLockConfirmed
                )
            }

            item(key = "step_7_test_btn") {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.healthSendTestBtn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun HealthStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    isPassed: Boolean,
    actionText: String?,
    onClick: (() -> Unit)?,
    secondaryActionText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    manualConfirmChecked: Boolean? = null,
    manualConfirmLabel: String? = null,
    onManualConfirmChange: ((Boolean) -> Unit)? = null
) {
    val alerts = LocalAlertColors.current
    val statusSymbol = if (isPassed) "✓" else "✗"
    val statusColor = if (isPassed) alerts.safeGreen else alerts.urgentText

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isPassed) {
                alerts.safeGreen.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusSymbol,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (actionText != null && onClick != null) {
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(actionText)
                }
            }

            if (secondaryActionText != null && onSecondaryClick != null) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSecondaryClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(secondaryActionText)
                }
            }

            if (manualConfirmChecked != null && manualConfirmLabel != null && onManualConfirmChange != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onManualConfirmChange(!manualConfirmChecked) }
                ) {
                    Checkbox(
                        checked = manualConfirmChecked,
                        onCheckedChange = onManualConfirmChange
                    )
                    Text(
                        text = manualConfirmLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val oemProfile = remember { AndroidOemResolver.currentDevice() }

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

    // 从系统设置页返回本页时自动重新检测前 3 项状态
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
        topBar = {
            TopAppBar(
                title = { Text("🩺 通知与保活体检", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "📱 ${oemProfile.deviceSummary} · ${oemProfile.brandDisplayName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "体检进度：已完成 $passedCount / 6 项",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = oemProfile.healthCheckSummaryHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 1. 通知权限
            item(key = "step_1_notif") {
                HealthStepCard(
                    stepNumber = 1,
                    title = "通知权限（POST_NOTIFICATIONS）",
                    description = "允许守财喵发送到期提醒通知。点击前往开启「允许通知」「横幅/悬浮通知」与「锁屏通知」。",
                    isPassed = notifGranted,
                    actionText = if (notifGranted) "已开启（点击查看通知设置）" else "点击开启通知权限",
                    onClick = {
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            OemSettingsNavigator.openNotificationSettings(context)
                        }
                    }
                )
            }

            // 2. 精准闹钟权限
            item(key = "step_2_alarm") {
                HealthStepCard(
                    stepNumber = 2,
                    title = "精准闹钟权限（SCHEDULE_EXACT_ALARM）",
                    description = "Android 12+ 默认可能关闭新装应用的「闹钟和提醒」权限，必须开启才能在 09:00 / 20:00 准点响铃。",
                    isPassed = exactAlarmGranted,
                    actionText = if (exactAlarmGranted) "已授权精准闹钟" else "点击前往开启「闹钟和提醒」",
                    onClick = {
                        OemSettingsNavigator.openExactAlarmSettings(context)
                    }
                )
            }

            // 3. 忽略电池优化 / 省电策略无限制
            item(key = "step_3_battery") {
                HealthStepCard(
                    stepNumber = 3,
                    title = "忽略电池优化 & 电池后台设为「无限制」",
                    description = oemProfile.batteryDescription,
                    isPassed = batteryIgnored,
                    actionText = if (batteryIgnored) "已加入电池白名单" else "第1步：点击申请忽略电池优化",
                    onClick = {
                        OemSettingsNavigator.requestIgnoreBatteryOptimizations(context)
                    },
                    secondaryActionText = oemProfile.batterySecondaryButtonLabel,
                    onSecondaryClick = {
                        OemSettingsNavigator.openOemBatterySaverSettings(context)
                    }
                )
            }

            // 4. 自启动 / 应用启动管理（按手机厂商自动适配）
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

            // 5. 桌面图标角标开关
            item(key = "step_5_badge") {
                HealthStepCard(
                    stepNumber = 5,
                    title = "桌面图标数字角标开关",
                    description = oemProfile.badgeGuideDescription,
                    isPassed = uiState.settings.badgeConfirmed,
                    actionText = "打开通知与角标设置",
                    onClick = {
                        OemSettingsNavigator.openNotificationSettings(context)
                    },
                    secondaryActionText = "打开核心提醒渠道（检查悬浮与角标）",
                    onSecondaryClick = {
                        OemSettingsNavigator.openUrgentChannelSettings(context)
                    },
                    manualConfirmChecked = uiState.settings.badgeConfirmed,
                    manualConfirmLabel = "我已开启「桌面图标角标」",
                    onManualConfirmChange = onSetBadgeConfirmed
                )
            }

            // 6. 最近任务锁定提示
            item(key = "step_6_lock") {
                HealthStepCard(
                    stepNumber = 6,
                    title = oemProfile.recentTaskLockTitle,
                    description = oemProfile.recentTaskLockGuide,
                    isPassed = uiState.settings.recentTaskLockConfirmed,
                    actionText = null,
                    onClick = null,
                    manualConfirmChecked = uiState.settings.recentTaskLockConfirmed,
                    manualConfirmLabel = "我已在最近任务中锁定守财喵 🔒",
                    onManualConfirmChange = onSetRecentTaskLockConfirmed
                )
            }

            // 7. 发送测试通知按钮
            item(key = "step_7_test_btn") {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "发送测试通知（测试弹窗与桌面角标）",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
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
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isPassed) {
                alerts.safeGreen.copy(alpha = 0.5f)
            } else {
                alerts.urgentBorder.copy(alpha = 0.7f)
            }
        )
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
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = statusSymbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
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

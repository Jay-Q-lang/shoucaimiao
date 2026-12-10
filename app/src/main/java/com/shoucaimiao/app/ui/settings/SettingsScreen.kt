package com.shoucaimiao.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.BuildConfig
import com.shoucaimiao.app.R
import com.shoucaimiao.app.data.backup.BackupManager
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.domain.model.AndroidOemResolver
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.ui.MainUiState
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
    onOpenHealthCheck: () -> Unit,
    onUpdateReminderTime: (Int, Int) -> Unit,
    onSetDailySummaryEnabled: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onRefreshExchangeRates: () -> Unit,
    onImportSubscriptions: (List<Subscription>, Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val oemProfile = remember { AndroidOemResolver.currentDevice() }

    var showTimePicker by remember { mutableStateOf(false) }
    var pendingImportedList by remember { mutableStateOf<List<Subscription>?>(null) }

    // 导出 JSON 备份文件选择器
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = BackupManager.exportToJson(uiState.allSubscriptions)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("无法写入所选文件")
                    }
                }
                if (result.isSuccess) {
                    onShowMessage("成功导出 ${uiState.allSubscriptions.size} 条订阅到 JSON 备份喵！")
                } else {
                    onShowMessage("导出失败：${result.exceptionOrNull()?.message ?: "未知错误"}")
                }
            }
        }
    }

    // 导入 JSON 备份文件选择器
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("无法读取所选备份文件")
                        BackupManager.importFromJson(text).getOrThrow()
                    }
                }
                parsed.onSuccess { list ->
                    if (list.isEmpty()) {
                        onShowMessage("备份文件中没有任何订阅记录喵")
                    } else {
                        pendingImportedList = list
                    }
                }.onFailure { e ->
                    onShowMessage("备份文件解析失败：${e.message ?: "格式不正确"}")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_anime_nav_settings),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "设置",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 通知体检醒目入口（全安卓品牌自动识别）
            item(key = "health_check_entry") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenHealthCheck),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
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
                                text = "🩺 通知、后台保活与桌面角标体检",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "当前设备：${oemProfile.deviceSummary}（${oemProfile.brandDisplayName}）· 一键检测并直达系统设置",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "进入通知体检",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 2. 提醒时间与方式
            item(key = "reminder_section") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "提醒策略",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("每日固定提醒时间", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "提前 3 天进入提醒窗口；最后一天与当天 20:00 自动加急提醒，试用期额外增加 12:30 午间提醒",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            FilledTonalButton(onClick = { showTimePicker = true }) {
                                Text(
                                    text = uiState.settings.formattedReminderTime,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("额外发送每日紧急报告汇总通知", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "建议保持关闭以确保桌面数字角标严格等于待处理订阅条数（点击任意单条订阅通知正文同样直达紧急报告页）",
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
            }

            // 3. 多币种与实时汇率卡片
            item(key = "exchange_rate_section") {
                val rateTable = uiState.settings.exchangeRateTable
                val updatedMs = uiState.settings.exchangeRatesUpdatedAtMs
                val updatedLabel = if (updatedMs > 0L) {
                    val timeStr = Instant.ofEpochMilli(updatedMs)
                        .atZone(ZoneId.systemDefault())
                        .format(RATE_TIME_FMT)
                    "${rateTable.source} · 更新于 $timeStr"
                } else {
                    "${rateTable.source} · 联网后可刷新最新汇率"
                }
                val previewCodes = listOf("HKD", "USD", "JPY", "EUR", "GBP", "TWD")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "多币种与实时汇率",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = updatedLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = onRefreshExchangeRates,
                                enabled = !uiState.isRefreshingRates
                            ) {
                                Text(if (uiState.isRefreshingRates) "刷新中..." else "刷新汇率")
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
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "1 $code ≈ ¥$r",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. 外观深色模式
            item(key = "theme_section") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "界面外观",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (mode in ThemeMode.entries) {
                                FilterChip(
                                    selected = uiState.settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                    }
                }
            }

            // 4. 离线数据备份与恢复（JSON）
            item(key = "backup_section") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "离线数据备份（换手机不丢数据）",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "通过系统原生文件选择器导出或导入标准 JSON 文件，全程离线无云端传输（当前共 ${uiState.allSubscriptions.size} 条记录）。",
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
                                    exportLauncher.launch("守财喵备份_$dateTag.json")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导出 JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导入 JSON")
                            }
                        }
                    }
                }
            }

            // 6. 第二阶段预留位与版本信息
            item(key = "phase2_and_about") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cat_avatar),
                            contentDescription = "守财喵",
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "守财喵 v${BuildConfig.VERSION_NAME} · 全安卓通用版",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "所有订阅数据 100% 本地存储（仅拉取公开汇率），已自动适配主流安卓机型。后续版本将陆续推出「🔒 加密图文备忘录」与「v0.2 AI 智能管家」喵～",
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
            title = { Text("选择每日提醒时间") },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateReminderTime(pickerState.hour, pickerState.minute)
                        showTimePicker = false
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            }
        )
    }

    if (pendingImportedList != null) {
        val list = pendingImportedList!!
        AlertDialog(
            onDismissRequest = { pendingImportedList = null },
            title = { Text("发现 ${list.size} 条备份订阅") },
            text = {
                Text("请选择导入方式喵：\n• 合并追加：保留现有订阅，追加备份中的记录\n• 覆盖替换：清空当前全部数据，完全恢复为备份文件内容")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportedList = null
                        onImportSubscriptions(list, false)
                    }
                ) { Text("合并追加") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingImportedList = null }) {
                        Text("取消")
                    }
                    TextButton(
                        onClick = {
                            pendingImportedList = null
                            onImportSubscriptions(list, true)
                        }
                    ) {
                        Text("覆盖替换", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }
}

package com.shoucaimiao.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionEditorScreen(
    existing: Subscription?,
    onBack: () -> Unit,
    onSave: (Subscription) -> Unit,
    onDelete: (Subscription) -> Unit,
    onMarkRenewed: (Long) -> Unit,
    onMarkCancelled: (Long) -> Unit
) {
    val initialDate = existing?.nextDueDate ?: LocalDate.now().plusMonths(1)
    val initialTrialDate = existing?.trialEndDate ?: LocalDate.now().plusDays(7)

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var category by rememberSaveable {
        mutableStateOf(existing?.category ?: Subscription.DEFAULT_CATEGORIES.first())
    }
    var priceText by rememberSaveable {
        mutableStateOf(existing?.formattedPrice ?: "")
    }
    var cycleType by rememberSaveable {
        mutableStateOf(existing?.cycleType ?: CycleType.MONTHLY)
    }
    var customDaysText by rememberSaveable {
        mutableStateOf((existing?.customCycleDays ?: 30).toString())
    }
    var nextDueDateEpochDay by rememberSaveable {
        mutableLongStateOf(initialDate.toEpochDay())
    }
    var anchorDay by rememberSaveable {
        mutableIntStateOf(existing?.anchorDay ?: initialDate.dayOfMonth)
    }
    var autoRenew by rememberSaveable { mutableStateOf(existing?.autoRenew ?: true) }
    var isTrial by rememberSaveable { mutableStateOf(existing?.isTrial ?: false) }
    var trialEndDateEpochDay by rememberSaveable {
        mutableLongStateOf(initialTrialDate.toEpochDay())
    }
    var payMethod by rememberSaveable { mutableStateOf(existing?.payMethod ?: "") }
    var cancelPath by rememberSaveable { mutableStateOf(existing?.cancelPath ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var status by rememberSaveable {
        mutableStateOf(existing?.status ?: SubscriptionStatus.ACTIVE)
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showTrialDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val nextDueDate = LocalDate.ofEpochDay(nextDueDateEpochDay)
    val trialEndDate = LocalDate.ofEpochDay(trialEndDateEpochDay)

    fun validateAndSave() {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            errorMessage = "请输入订阅名称喵～"
            return
        }
        val cents = Subscription.yuanToCents(priceText)
        if (cents == null) {
            errorMessage = "请输入有效的金额（元，如 25 或 19.9）喵～"
            return
        }
        val customDays = if (cycleType == CycleType.CUSTOM_DAYS) {
            val d = customDaysText.trim().toIntOrNull()
            if (d == null || d < 1) {
                errorMessage = "自定义周期天数必须为 >= 1 的整数喵～"
                return
            }
            d
        } else {
            null
        }

        val effectiveNextDue = if (isTrial && existing == null) trialEndDate else nextDueDate
        val safeAnchor = anchorDay.coerceIn(1, 31)

        val result = Subscription(
            id = existing?.id ?: 0L,
            name = trimmedName,
            category = category.trim().ifBlank { "其他" },
            priceCents = cents,
            currency = existing?.currency ?: "CNY",
            cycleType = cycleType,
            customCycleDays = customDays,
            nextDueDate = effectiveNextDue,
            anchorDay = safeAnchor,
            autoRenew = autoRenew,
            isTrial = isTrial,
            trialEndDate = if (isTrial) trialEndDate else null,
            payMethod = payMethod.trim(),
            cancelPath = cancelPath.trim(),
            note = note.trim(),
            status = status,
            pendingConfirm = existing?.pendingConfirm ?: false,
            snoozedUntil = existing?.snoozedUntil,
            source = existing?.source ?: SubscriptionSource.MANUAL,
            createdAt = existing?.createdAt ?: Instant.now(),
            updatedAt = Instant.now()
        )
        onSave(result)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "新增订阅" else "编辑订阅") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除订阅",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    TextButton(onClick = ::validateAndSave) {
                        Text("保存", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (existing != null && existing.status == SubscriptionStatus.ACTIVE) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "快捷操作：",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onMarkCancelled(existing.id)
                                    onBack()
                                }
                            ) {
                                Text("标记已取消")
                            }
                            FilledTonalButton(
                                onClick = {
                                    onMarkRenewed(existing.id)
                                    onBack()
                                }
                            ) {
                                Text("标记已续费")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("订阅名称 *") },
                placeholder = { Text("例如：哔哩哔哩大会员、iCloud+ 200GB") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Text(
                    text = "分类",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (preset in Subscription.DEFAULT_CATEGORIES) {
                        FilterChip(
                            selected = category == preset,
                            onClick = { category = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("自定义或确认分类") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = priceText,
                onValueChange = {
                    priceText = it
                    errorMessage = null
                },
                label = { Text("金额（人民币元） *") },
                placeholder = { Text("例如：25 或 19.90") },
                prefix = { Text("¥ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Text(
                    text = "扣款周期",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (type in CycleType.entries) {
                        FilterChip(
                            selected = cycleType == type,
                            onClick = { cycleType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                if (cycleType == CycleType.CUSTOM_DAYS) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { customDaysText = it },
                        label = { Text("自定义间隔天数 *") },
                        suffix = { Text("天") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("自动续费", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (autoRenew) {
                            "开启：到期自动扣款，本喵会用防扣款警告语气提醒取消"
                        } else {
                            "关闭：手动续费，到期后停留在待处理状态询问是否续费"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(checked = autoRenew, onCheckedChange = { autoRenew = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("当前处于免费试用期", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "试用期在最后一天额外增加中午 12:30 加急提醒，防止忘记退订",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(checked = isTrial, onCheckedChange = { isTrial = it })
            }

            if (isTrial) {
                OutlinedButton(
                    onClick = { showTrialDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("免费试用到期日：${trialEndDate.format(DATE_FMT)}（点击修改）")
                }
            } else {
                OutlinedButton(
                    onClick = { showDueDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("下次扣款日/到期日：${nextDueDate.format(DATE_FMT)}（点击修改）")
                }
            }

            if (cycleType != CycleType.CUSTOM_DAYS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "锚定扣款日：每周期第 $anchorDay 日",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "如 1月31日开通锚定31日，2月顺延至28/29日，3月自动回到31日不漂移",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        TextButton(
                            onClick = { anchorDay = (anchorDay - 1).coerceIn(1, 31) }
                        ) { Text("-1") }
                        TextButton(
                            onClick = { anchorDay = (anchorDay + 1).coerceIn(1, 31) }
                        ) { Text("+1") }
                    }
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = payMethod,
                onValueChange = { payMethod = it },
                label = { Text("付款方式（选填）") },
                placeholder = { Text("例如：微信自动扣费 / 支付宝免密 / Apple ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cancelPath,
                onValueChange = { cancelPath = it },
                label = { Text("取消路径说明（强烈建议填写，紧急报告直接展示）") },
                placeholder = { Text("例如：微信 -> 我 -> 服务 -> 钱包 -> 支付设置 -> 自动续费") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注（选填）") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (existing != null) {
                Column {
                    Text(
                        text = "订阅状态",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (st in SubscriptionStatus.entries) {
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = ::validateAndSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (existing == null) "保存并开启提醒喵" else "保存修改")
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = nextDueDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            nextDueDateEpochDay = picked.toEpochDay()
                            anchorDay = picked.dayOfMonth
                        }
                        showDueDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTrialDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = trialEndDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showTrialDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            trialEndDateEpochDay = picked.toEpochDay()
                            if (existing == null) {
                                nextDueDateEpochDay = picked.toEpochDay()
                                anchorDay = picked.dayOfMonth
                            }
                        }
                        showTrialDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTrialDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除订阅？") },
            text = { Text("删除「${existing.name}」后将无法恢复，对应提醒也会立即取消喵。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("确认删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}

package com.shoucaimiao.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.theme.LocalAlertColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private const val FILTER_ACTIVE = "__ACTIVE__"
private const val FILTER_ALL = "__ALL__"
private const val FILTER_INACTIVE = "__INACTIVE__"
private const val FILTER_CAT_PREFIX = "CAT:"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onOpenUrgentReport: () -> Unit,
    onMarkRenewed: (Long) -> Unit,
    onMarkCancelled: (Long) -> Unit,
    onConfirmAutoRenewed: (Long) -> Unit,
    onReactivate: (Subscription) -> Unit
) {
    var selectedFilterKey by rememberSaveable { mutableStateOf(FILTER_ACTIVE) }
    val rateTable = uiState.settings.exchangeRateTable
    val allCategories = Subscription.resolveFilterCategories(
        uiState.allSubscriptions.map { it.category }
    )

    val filteredList = when {
        selectedFilterKey == FILTER_ACTIVE -> uiState.allSubscriptions
            .filter { it.status == SubscriptionStatus.ACTIVE }
            .sortedBy { DueWindowEvaluator.daysUntilDue(it, uiState.today) }

        selectedFilterKey == FILTER_ALL -> uiState.allSubscriptions
            .sortedWith(
                compareBy<Subscription> { it.status != SubscriptionStatus.ACTIVE }
                    .thenBy { DueWindowEvaluator.daysUntilDue(it, uiState.today) }
            )

        selectedFilterKey == FILTER_INACTIVE -> uiState.allSubscriptions
            .filter { it.status != SubscriptionStatus.ACTIVE }
            .sortedByDescending { it.updatedAt }

        selectedFilterKey.startsWith(FILTER_CAT_PREFIX) -> {
            val targetCat = selectedFilterKey.removePrefix(FILTER_CAT_PREFIX)
            uiState.allSubscriptions
                .filter { Subscription.normalizeCategory(it.category) == targetCat }
                .sortedWith(
                    compareBy<Subscription> { it.status != SubscriptionStatus.ACTIVE }
                        .thenBy { DueWindowEvaluator.daysUntilDue(it, uiState.today) }
                )
        }

        else -> uiState.allSubscriptions
            .filter { it.status == SubscriptionStatus.ACTIVE }
            .sortedBy { DueWindowEvaluator.daysUntilDue(it, uiState.today) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cat_avatar),
                            contentDescription = "守财喵头像",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "守财喵",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "月均 ¥${uiState.stats.monthlyAverageYuan.toPlainString()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(Icons.Default.Add, contentDescription = "新增订阅") },
                text = { Text("新增订阅") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.pendingSubscriptions.isNotEmpty()) {
                item(key = "urgent_banner") {
                    UrgentTopBanner(
                        pendingCount = uiState.pendingSubscriptions.size,
                        totalYuan = uiState.pendingTotalYuan.toPlainString(),
                        onClick = onOpenUrgentReport
                    )
                }
            }

            item(key = "filter_row") {
                val activeCount = uiState.allSubscriptions.count { it.status == SubscriptionStatus.ACTIVE }
                val inactiveCount = uiState.allSubscriptions.size - activeCount
                val categoryCounts = uiState.allSubscriptions.groupingBy {
                    Subscription.normalizeCategory(it.category)
                }.eachCount()

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "chip_active") {
                        FilterChip(
                            selected = selectedFilterKey == FILTER_ACTIVE,
                            onClick = { selectedFilterKey = FILTER_ACTIVE },
                            label = { Text("生效中 ($activeCount)") }
                        )
                    }
                    item(key = "chip_all") {
                        FilterChip(
                            selected = selectedFilterKey == FILTER_ALL,
                            onClick = { selectedFilterKey = FILTER_ALL },
                            label = { Text("全部 (${uiState.allSubscriptions.size})") }
                        )
                    }
                    items(
                        items = allCategories,
                        key = { "chip_cat_$it" }
                    ) { cat ->
                        val catKey = "$FILTER_CAT_PREFIX$cat"
                        val cnt = categoryCounts[cat] ?: 0
                        val labelText = if (cnt > 0) "$cat ($cnt)" else cat
                        FilterChip(
                            selected = selectedFilterKey == catKey,
                            onClick = { selectedFilterKey = catKey },
                            label = { Text(labelText) }
                        )
                    }
                    if (inactiveCount > 0 || selectedFilterKey == FILTER_INACTIVE) {
                        item(key = "chip_inactive") {
                            FilterChip(
                                selected = selectedFilterKey == FILTER_INACTIVE,
                                onClick = { selectedFilterKey = FILTER_INACTIVE },
                                label = { Text("已取消/暂停 ($inactiveCount)") }
                            )
                        }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item(key = "empty_state") {
                    EmptyHomeState(
                        filterKey = selectedFilterKey,
                        onAddClick = onAddClick
                    )
                }
            } else {
                items(
                    items = filteredList,
                    key = { it.id }
                ) { subscription ->
                    SubscriptionCard(
                        subscription = subscription,
                        today = uiState.today,
                        rateTable = rateTable,
                        onClick = { onEditClick(subscription.id) },
                        onMarkRenewed = { onMarkRenewed(subscription.id) },
                        onMarkCancelled = { onMarkCancelled(subscription.id) },
                        onConfirmAutoRenewed = { onConfirmAutoRenewed(subscription.id) },
                        onReactivate = { onReactivate(subscription) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UrgentTopBanner(
    pendingCount: Int,
    totalYuan: String,
    onClick: () -> Unit
) {
    val alerts = LocalAlertColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = alerts.urgentBg),
        border = BorderStroke(1.5.dp, alerts.urgentBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = alerts.urgentText,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "有 $pendingCount 项订阅在 3 天内待处理喵！",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = alerts.urgentText
                    )
                    Text(
                        text = "预计涉及 ¥$totalYuan · 点此打开紧急报告一键处理 →",
                        style = MaterialTheme.typography.bodySmall,
                        color = alerts.urgentText
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionCard(
    subscription: Subscription,
    today: LocalDate,
    rateTable: ExchangeRateTable,
    onClick: () -> Unit,
    onMarkRenewed: () -> Unit,
    onMarkCancelled: () -> Unit,
    onConfirmAutoRenewed: () -> Unit,
    onReactivate: () -> Unit
) {
    val alerts = LocalAlertColors.current
    val days = DueWindowEvaluator.daysUntilDue(subscription, today)
    val isPending = DueWindowEvaluator.isPending(subscription, today)
    val isCritical = subscription.status == SubscriptionStatus.ACTIVE && days <= 1L
    val isWarning = subscription.status == SubscriptionStatus.ACTIVE && days in 2L..3L

    val containerColor = when {
        isCritical -> alerts.urgentBg
        isWarning -> alerts.warningBg
        subscription.status != SubscriptionStatus.ACTIVE ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        isCritical -> BorderStroke(2.dp, alerts.urgentBorder)
        isWarning -> BorderStroke(1.5.dp, alerts.warningBorder)
        subscription.pendingConfirm -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPending) 3.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TagPill(
                            text = subscription.category.ifBlank { "其他" },
                            bgColor = MaterialTheme.colorScheme.secondaryContainer,
                            textColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TagPill(
                            text = if (subscription.autoRenew) "自动续费" else "手动续费",
                            bgColor = if (subscription.autoRenew) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            textColor = if (subscription.autoRenew) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (subscription.isTrial) {
                            TagPill(
                                text = "免费试用",
                                bgColor = alerts.urgentBorder.copy(alpha = 0.2f),
                                textColor = alerts.urgentText
                            )
                        }
                        if (subscription.pendingConfirm) {
                            TagPill(
                                text = "待确认扣款",
                                bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                                textColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        if (subscription.status != SubscriptionStatus.ACTIVE) {
                            TagPill(
                                text = subscription.status.label,
                                bgColor = MaterialTheme.colorScheme.surfaceVariant,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    val originalPrice = CurrencyCatalog.formatOriginalPrice(
                        priceCents = subscription.priceCents,
                        currencyCode = subscription.currency
                    )
                    val approxCny = rateTable.formatApproxCny(
                        priceCents = subscription.priceCents,
                        currencyCode = subscription.currency
                    )
                    Text(
                        text = originalPrice,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCritical) alerts.urgentText else MaterialTheme.colorScheme.onSurface
                    )
                    if (approxCny != null) {
                        Text(
                            text = approxCny,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
                        )
                    }
                    val cycleDesc = when (subscription.cycleType) {
                        CycleType.CUSTOM_DAYS -> "每${subscription.customCycleDays ?: 30}天"
                        else -> subscription.cycleType.label
                    }
                    Text(
                        text = cycleDesc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dateLabel = if (subscription.isTrial) "试用截止" else "下次扣款"
                Text(
                    text = "$dateLabel：${subscription.effectiveDueDate.format(DATE_FMT)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (subscription.status == SubscriptionStatus.ACTIVE) {
                    val badgeText = formatDaysCountdown(days, subscription.autoRenew)
                    val badgeColor = when {
                        days <= 1L -> alerts.urgentText
                        days <= 3L -> alerts.warningText
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            if (subscription.pendingConfirm && subscription.status == SubscriptionStatus.ACTIVE) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "已过上期扣款日并自动顺延，请核对是否已真实扣款喵：",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onConfirmAutoRenewed,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("确认已扣款", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onMarkCancelled,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("其实已取消", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (isPending) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onMarkCancelled,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("已取消", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onMarkRenewed,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("已续费（顺延下期）", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else if (subscription.status != SubscriptionStatus.ACTIVE) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onReactivate) {
                        Text("重新启用订阅")
                    }
                }
            }
        }
    }
}

@Composable
private fun TagPill(
    text: String,
    bgColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EmptyHomeState(
    filterKey: String,
    onAddClick: () -> Unit
) {
    val selectedCategory = filterKey.takeIf { it.startsWith(FILTER_CAT_PREFIX) }
        ?.removePrefix(FILTER_CAT_PREFIX)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.img_cat_empty_ledger),
                contentDescription = "守财喵空账本",
                modifier = Modifier.size(148.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = when {
                    filterKey == FILTER_INACTIVE -> "还没有已取消或暂停的订阅喵～"
                    selectedCategory != null -> "「$selectedCategory」分类下还没有订阅喵～"
                    else -> "还没有记录任何订阅喵～"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "把会员、手机号保号、AI或云服务记进来，到期前3天本喵准时提醒主人！",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (filterKey != FILTER_INACTIVE) {
                Spacer(modifier = Modifier.height(16.dp))
                AssistChip(
                    onClick = onAddClick,
                    label = { Text("+ 记一笔订阅") }
                )
            }
        }
    }
}

fun formatDaysCountdown(days: Long, autoRenew: Boolean): String = when {
    days < 0L -> "⚠️ 已逾期 ${-days} 天"
    days == 0L -> if (autoRenew) "🔥 今天扣款！" else "🔥 今天到期！"
    days == 1L -> if (autoRenew) "⏰ 明天扣款" else "⏰ 明天到期"
    days == 2L -> "⏳ 后天（剩 2 天）"
    days == 3L -> "⏳ 剩 3 天"
    else -> "还有 $days 天"
}

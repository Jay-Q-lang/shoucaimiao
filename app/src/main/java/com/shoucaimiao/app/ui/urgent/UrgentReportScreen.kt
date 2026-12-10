package com.shoucaimiao.app.ui.urgent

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.home.formatDaysCountdown
import com.shoucaimiao.app.ui.theme.LocalAlertColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val TIME_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrgentReportScreen(
    uiState: MainUiState,
    onEditSubscription: (Long) -> Unit,
    onMarkRenewed: (Long) -> Unit,
    onMarkCancelled: (Long) -> Unit,
    onSnooze: (Long) -> Unit
) {
    val pendingList = uiState.pendingSubscriptions
    val rateTable = uiState.settings.exchangeRateTable

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_anime_nav_urgent),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "紧急报告",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (pendingList.isNotEmpty()) {
                UrgentTotalFooter(
                    count = pendingList.size,
                    totalYuan = uiState.pendingTotalYuan.toPlainString()
                )
            }
        }
    ) { innerPadding ->
        if (pendingList.isEmpty()) {
            SafeCatEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "urgent_intro") {
                    Text(
                        text = "以下订阅将在 3 天内扣款/到期（按紧急程度排序），不想被扣钱请按取消路径及时退订喵：",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(
                    items = pendingList,
                    key = { it.id }
                ) { sub ->
                    UrgentSubscriptionCard(
                        subscription = sub,
                        today = uiState.today,
                        rateTable = rateTable,
                        onClick = { onEditSubscription(sub.id) },
                        onMarkRenewed = { onMarkRenewed(sub.id) },
                        onMarkCancelled = { onMarkCancelled(sub.id) },
                        onSnooze = { onSnooze(sub.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UrgentSubscriptionCard(
    subscription: Subscription,
    today: LocalDate,
    rateTable: ExchangeRateTable,
    onClick: () -> Unit,
    onMarkRenewed: () -> Unit,
    onMarkCancelled: () -> Unit,
    onSnooze: () -> Unit
) {
    val alerts = LocalAlertColors.current
    val days = DueWindowEvaluator.daysUntilDue(subscription, today)
    val isCritical = days <= 1L
    val now = Instant.now()
    val snoozed = DueWindowEvaluator.isSnoozed(subscription, now)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCritical) alerts.urgentBg else alerts.warningBg
        ),
        border = BorderStroke(
            width = if (isCritical) 2.dp else 1.5.dp,
            color = if (isCritical) alerts.urgentBorder else alerts.warningBorder
        )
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
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = if (subscription.autoRenew) "自动续费" else "手动续费",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (subscription.isTrial) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = alerts.urgentBorder.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "免费试用",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = alerts.urgentText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (snoozed && subscription.snoozedUntil != null) {
                            val snoozeTimeStr = subscription.snoozedUntil
                                .atZone(ZoneId.systemDefault())
                                .format(TIME_FMT)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "稍后提醒：$snoozeTimeStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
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
                        color = if (isCritical) alerts.urgentText else alerts.warningText
                    )
                    if (approxCny != null) {
                        Text(
                            text = approxCny,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                        )
                    }
                    Text(
                        text = formatDaysCountdown(days, subscription.autoRenew),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCritical) alerts.urgentText else alerts.warningText
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "到期/扣款日：${subscription.effectiveDueDate.format(DATE_FMT)}" +
                    if (subscription.payMethod.isNotBlank()) " · ${subscription.payMethod}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 取消路径说明框
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "取消路径：",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subscription.cancelPath.ifBlank { "暂未记录取消路径（点击卡片可补充）" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (subscription.cancelPath.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 三键快捷操作：已续费 / 已取消 / 稍后提醒
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSnooze,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("稍后提醒")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onMarkCancelled,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("已取消")
                    }
                    FilledTonalButton(
                        onClick = onMarkRenewed,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("已续费")
                    }
                }
            }
        }
    }
}

@Composable
private fun UrgentTotalFooter(
    count: Int,
    totalYuan: String
) {
    val alerts = LocalAlertColors.current
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "近期合计将扣款总额",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "共 $count 项待处理订阅",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "¥$totalYuan",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = alerts.urgentText
            )
        }
    }
}

@Composable
private fun SafeCatEmptyState(modifier: Modifier = Modifier) {
    val alerts = LocalAlertColors.current
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.img_cat_safe_guard),
                contentDescription = "今天很安全喵",
                modifier = Modifier.size(176.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "今天很安全喵～",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = alerts.safeGreen
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "未来 3 天内没有任何待扣款或逾期未处理的订阅，主人的小金库守住啦！",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

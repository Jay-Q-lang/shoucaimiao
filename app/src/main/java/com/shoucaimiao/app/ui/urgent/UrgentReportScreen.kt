package com.shoucaimiao.app.ui.urgent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.logic.BillingDateCalculator
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.logic.SubscriptionSpendSummary
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.components.CategoryIconBadge
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.stats.formatCents2
import com.shoucaimiao.app.ui.theme.LocalAlertColors
import com.shoucaimiao.app.ui.theme.TABULAR_NUMS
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
    onConfirmAutoRenewed: (Long) -> Unit,
    onSnooze: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val pendingList = uiState.pendingSubscriptions
    val pendingConfirmOnlyList = uiState.pendingConfirmOnlySubscriptions
    val allEmpty = pendingList.isEmpty() && pendingConfirmOnlyList.isEmpty()
    val rateTable = uiState.settings.exchangeRateTable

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
                            painter = painterResource(id = R.drawable.ic_anime_nav_urgent),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.urgentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        bottomBar = {
            when {
                pendingList.isNotEmpty() -> {
                    UrgentTotalFooter(
                        count = pendingList.size,
                        totalYuan = uiState.pendingTotalYuan.toPlainString()
                    )
                }
                pendingConfirmOnlyList.isNotEmpty() -> {
                    PendingConfirmOnlyFooter(count = pendingConfirmOnlyList.size)
                }
            }
        }
    ) { innerPadding ->
        if (allEmpty) {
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
                if (pendingList.isNotEmpty()) {
                    item(key = "urgent_peek_banner") {
                        UrgentPeekAlertBanner(pendingCount = pendingList.size)
                    }

                    item(key = "urgent_due_header") {
                        Text(
                            text = strings.urgentSectionDueTitle(pendingList.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    items(
                        items = pendingList,
                        key = { "due_${it.id}" }
                    ) { sub ->
                        UrgentSubscriptionCard(
                            subscription = sub,
                            today = uiState.today,
                            rateTable = rateTable,
                            spendSummary = uiState.subscriptionSpendMap[sub.id],
                            onClick = { onEditSubscription(sub.id) },
                            onMarkRenewed = { onMarkRenewed(sub.id) },
                            onMarkCancelled = { onMarkCancelled(sub.id) },
                            onSnooze = { onSnooze(sub.id) }
                        )
                    }
                }

                if (pendingConfirmOnlyList.isNotEmpty()) {
                    item(key = "urgent_confirm_header") {
                        Column(
                            modifier = Modifier.padding(
                                top = if (pendingList.isNotEmpty()) 8.dp else 0.dp,
                                start = 4.dp,
                                end = 4.dp
                            )
                        ) {
                            Text(
                                text = strings.urgentSectionPendingConfirmTitle(
                                    pendingConfirmOnlyList.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strings.urgentPendingConfirmSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(
                        items = pendingConfirmOnlyList,
                        key = { "confirm_${it.id}" }
                    ) { sub ->
                        PendingConfirmUrgentCard(
                            subscription = sub,
                            rateTable = rateTable,
                            spendSummary = uiState.subscriptionSpendMap[sub.id],
                            onClick = { onEditSubscription(sub.id) },
                            onConfirmCharged = { onConfirmAutoRenewed(sub.id) },
                            onNotChargedCancelled = { onMarkCancelled(sub.id) },
                            onSnooze = { onSnooze(sub.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrgentPeekAlertBanner(pendingCount: Int) {
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = alerts.urgentBg),
        border = BorderStroke(0.75.dp, alerts.urgentBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cat_urgent_peek),
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.urgentPeekBannerTitle(pendingCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = alerts.urgentText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.urgentPeekBannerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    spendSummary: SubscriptionSpendSummary?,
    onClick: () -> Unit,
    onMarkRenewed: () -> Unit,
    onMarkCancelled: () -> Unit,
    onSnooze: () -> Unit
) {
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current
    val days = DueWindowEvaluator.daysUntilDue(subscription, today)
    val isCritical = days <= 1L
    val accentColor = if (isCritical) alerts.urgentText else alerts.warningText
    val borderColor = if (isCritical) alerts.urgentBorder else alerts.warningBorder
    val now = Instant.now()
    val snoozed = DueWindowEvaluator.isSnoozed(subscription, now)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    CategoryIconBadge(
                        category = subscription.category,
                        tint = accentColor,
                        containerColor = accentColor.copy(alpha = 0.12f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subscription.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (subscription.autoRenew) {
                                        strings.autoRenewBadge
                                    } else {
                                        strings.manualRenewBadge
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (subscription.isTrial) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = alerts.urgentBorder.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = strings.freeTrialBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = alerts.urgentText,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                        text = strings.snoozedUntilBadge(snoozeTimeStr),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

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
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        if (approxCny != null) {
                            Text(
                                text = approxCny,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                            )
                        }
                        Text(
                            text = strings.formatDaysCountdown(days, subscription.autoRenew),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${strings.dueDatePrefix} · ${subscription.effectiveDueDate.format(DATE_FMT)}" +
                        if (subscription.payMethod.isNotBlank()) " · ${subscription.payMethod}" else "",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (spendSummary != null && spendSummary.count > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.urgentHistoricalSpendLine(
                            spendSummary.count,
                            formatCents2(spendSummary.totalCnyCents)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.cancelPathTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subscription.cancelPath.ifBlank { strings.cancelPathEmpty },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onSnooze,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(strings.snoozeBtn)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onMarkCancelled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(strings.markCancelledShortBtn)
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
                            Text(strings.markRenewedShortBtn)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingConfirmUrgentCard(
    subscription: Subscription,
    rateTable: ExchangeRateTable,
    spendSummary: SubscriptionSpendSummary?,
    onClick: () -> Unit,
    onConfirmCharged: () -> Unit,
    onNotChargedCancelled: () -> Unit,
    onSnooze: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accentColor = MaterialTheme.colorScheme.primary
    val borderColor = accentColor.copy(alpha = 0.45f)
    val now = Instant.now()
    val snoozed = DueWindowEvaluator.isSnoozed(subscription, now)
    val anchorDay = if (subscription.cycleType == CycleType.CUSTOM_DAYS) {
        subscription.nextDueDate.dayOfMonth
    } else {
        subscription.anchorDay
    }
    val coveredDueDate = subscription.pendingConfirmDueDate
        ?: BillingDateCalculator.previousDueDate(
            currentDueDate = subscription.nextDueDate,
            anchorDay = anchorDay,
            cycleType = subscription.cycleType,
            customCycleDays = subscription.customCycleDays
        )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    CategoryIconBadge(
                        category = subscription.category,
                        tint = accentColor,
                        containerColor = accentColor.copy(alpha = 0.12f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subscription.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = strings.pendingConfirmBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = strings.autoRenewBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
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
                                        text = strings.snoozedUntilBadge(snoozeTimeStr),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = TABULAR_NUMS
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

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
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        if (approxCny != null) {
                            Text(
                                text = approxCny,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${strings.urgentCoveredDueDatePrefix} · ${coveredDueDate.format(DATE_FMT)}" +
                        if (subscription.payMethod.isNotBlank()) " · ${subscription.payMethod}" else "",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (spendSummary != null && spendSummary.count > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.urgentHistoricalSpendLine(
                            spendSummary.count,
                            formatCents2(spendSummary.totalCnyCents)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.cancelPathTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subscription.cancelPath.ifBlank { strings.cancelPathEmpty },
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

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = onSnooze,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text(strings.snoozeBtn, maxLines = 1)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        OutlinedButton(
                            onClick = onNotChargedCancelled,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(strings.actuallyCancelledBtn, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onConfirmCharged,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(strings.confirmChargedBtn, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingConfirmOnlyFooter(count: Int) {
    val strings = LocalAppStrings.current
    Surface(
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.urgentFooterPendingConfirmOnlyTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = strings.urgentFooterPendingConfirmCount(count),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun UrgentTotalFooter(
    count: Int,
    totalYuan: String
) {
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current
    Surface(
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.urgentFooterTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.urgentFooterCount(count),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "¥$totalYuan",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    fontWeight = FontWeight.Bold,
                    color = alerts.urgentText
                )
            }
        }
    }
}

@Composable
private fun SafeCatEmptyState(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.img_cat_safe_guard),
                contentDescription = strings.safeEmptyTitle,
                modifier = Modifier.size(188.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = strings.safeEmptyTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = alerts.safeGreen
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.safeEmptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

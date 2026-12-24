package com.shoucaimiao.app.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.logic.CategoryShare
import com.shoucaimiao.app.domain.logic.MonthlyPaymentSummary
import com.shoucaimiao.app.domain.logic.PaymentMonthGroup
import com.shoucaimiao.app.domain.logic.PaymentStatsCalculator
import com.shoucaimiao.app.domain.logic.PaymentYearStats
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.theme.ChartColors
import com.shoucaimiao.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val MONTH_DAY_FMT = DateTimeFormatter.ofPattern("MM-dd")
private const val TAB_FORECAST = 0
private const val TAB_PAYMENTS = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    uiState: MainUiState,
    onAddPayment: (
        subscriptionId: Long?,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdatePayment: (
        existing: PaymentRecord,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeletePayment: (recordId: Long, onDone: () -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val stats = uiState.stats
    val monthlyStr = stats.monthlyAverageYuan.toPlainString()

    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_FORECAST) }
    var selectedYear by rememberSaveable { mutableIntStateOf(uiState.today.year) }
    var selectedMonth by rememberSaveable { mutableStateOf<Int?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<PaymentRecord?>(null) }

    val ytdStats = remember(uiState.paymentRecords, uiState.today) {
        PaymentStatsCalculator.calculateYearStats(
            records = uiState.paymentRecords,
            selectedYear = uiState.today.year,
            today = uiState.today
        )
    }
    val yearStats = remember(uiState.paymentRecords, selectedYear, selectedMonth, uiState.today) {
        PaymentStatsCalculator.calculateYearStats(
            records = uiState.paymentRecords,
            selectedYear = selectedYear,
            today = uiState.today,
            selectedMonth = selectedMonth
        )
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
                            painter = painterResource(id = R.drawable.ic_anime_nav_stats),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.statsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    if (selectedTab == TAB_PAYMENTS) {
                        TextButton(
                            onClick = {
                                editingRecord = null
                                showEditorSheet = true
                            }
                        ) {
                            Text(
                                text = strings.statsAddPaymentBtn,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StatsSegmentedCapsule(
                selectedTab = selectedTab,
                forecastLabel = strings.statsTabForecast,
                paymentsLabel = strings.statsTabPayments,
                onSelect = { selectedTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            if (selectedTab == TAB_FORECAST) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "monthly_hero") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = strings.statsMonthlyTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "¥$monthlyStr",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.statsMonthlySubtitle(stats.activeCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item(key = "ytd_real_spend_strip") {
                        YtdRealSpendStrip(
                            year = ytdStats.selectedYear,
                            totalYuan = formatCents2(ytdStats.yearTotalCnyCents),
                            count = ytdStats.yearCount,
                            onClick = {
                                selectedYear = uiState.today.year
                                selectedMonth = null
                                selectedTab = TAB_PAYMENTS
                            }
                        )
                    }

                    item(key = "yearly_and_next30") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricCard(
                                title = strings.statsYearlyTitle,
                                amount = "¥${stats.yearlyTotalYuan.toPlainString()}",
                                subtitle = strings.statsYearlySubtitle,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                title = strings.statsNext30Title,
                                amount = "¥${stats.next30DaysYuan.toPlainString()}",
                                subtitle = strings.statsNext30Subtitle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item(key = "category_breakdown") {
                        CategoryBreakdownCard(
                            shares = stats.categoryShares,
                            monthlyTotalYuan = monthlyStr
                        )
                    }
                }
            } else {
                val minYear = yearStats.availableYears.lastOrNull() ?: uiState.today.year
                val maxYear = yearStats.availableYears.firstOrNull() ?: uiState.today.year

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "payments_year_hero") {
                        PaymentYearHeroCard(
                            stats = yearStats,
                            today = uiState.today,
                            selectedMonth = selectedMonth,
                            canGoPrev = selectedYear > minYear,
                            canGoNext = selectedYear < maxYear,
                            onPrevYear = {
                                selectedYear -= 1
                                selectedMonth = null
                            },
                            onNextYear = {
                                selectedYear += 1
                                selectedMonth = null
                            },
                            onToggleMonth = { month ->
                                selectedMonth = if (selectedMonth == month) null else month
                            }
                        )
                    }

                    if (uiState.paymentRecords.isEmpty()) {
                        item(key = "payments_empty_all") {
                            PaymentsEmptyStateCard(
                                onBackfillClick = {
                                    editingRecord = null
                                    showEditorSheet = true
                                }
                            )
                        }
                    } else if (yearStats.monthGroups.isEmpty()) {
                        item(key = "payments_empty_filtered") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = strings.statsPaymentsYearEmptyHint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    if (selectedMonth != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(onClick = { selectedMonth = null }) {
                                            Text(strings.statsPaymentsAllMonthsChip)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = yearStats.monthGroups,
                            key = { "pm_group_${it.yearMonth}" }
                        ) { group ->
                            PaymentMonthGroupSection(
                                group = group,
                                onEditRecord = { record ->
                                    editingRecord = record
                                    showEditorSheet = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        PaymentRecordEditorSheet(
            existing = editingRecord,
            subscriptions = uiState.allSubscriptions,
            preselectedSubscription = null,
            today = uiState.today,
            rateTable = uiState.settings.exchangeRateTable,
            onDismiss = {
                showEditorSheet = false
                editingRecord = null
            },
            onSaveNew = { subId, subName, cat, cur, cents, date, note ->
                onAddPayment(subId, subName, cat, cur, cents, date, note) {
                    selectedYear = date.year
                    selectedMonth = null
                    showEditorSheet = false
                    editingRecord = null
                }
            },
            onSaveEdit = { existing, subName, cat, cur, cents, date, note ->
                onUpdatePayment(existing, subName, cat, cur, cents, date, note) {
                    selectedYear = date.year
                    showEditorSheet = false
                    editingRecord = null
                }
            },
            onDelete = { recordId ->
                onDeletePayment(recordId) {
                    showEditorSheet = false
                    editingRecord = null
                }
            }
        )
    }
}

@Composable
private fun StatsSegmentedCapsule(
    selectedTab: Int,
    forecastLabel: String,
    paymentsLabel: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentedTabItem(
                label = forecastLabel,
                selected = selectedTab == TAB_FORECAST,
                onClick = { onSelect(TAB_FORECAST) },
                modifier = Modifier.weight(1f)
            )
            SegmentedTabItem(
                label = paymentsLabel,
                selected = selectedTab == TAB_PAYMENTS,
                onClick = { onSelect(TAB_PAYMENTS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        border = if (selected) {
            BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun YtdRealSpendStrip(
    year: Int,
    totalYuan: String,
    count: Int,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.statsYtdStripText(year, totalYuan, count),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = TABULAR_NUMS
                ),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.statsViewPaymentsLink,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PaymentYearHeroCard(
    stats: PaymentYearStats,
    today: LocalDate,
    selectedMonth: Int?,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onToggleMonth: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val isCurrentYear = stats.selectedYear == today.year
    val secondaryLabel = if (isCurrentYear) {
        strings.statsPaymentsThisMonthLabel
    } else {
        strings.statsPaymentsMonthAvgLabel
    }
    val secondaryCents = if (isCurrentYear) {
        stats.currentMonthCnyCents
    } else {
        stats.monthlyAverageCnyCents
    }

    var startAnim by remember(stats.selectedYear) { mutableStateOf(false) }
    LaunchedEffect(stats.selectedYear) {
        startAnim = true
    }
    val animProgress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "paymentMonthlyBars"
    )
    val maxMonthCents = stats.monthlyTotals.maxOfOrNull { it.cnyCents } ?: 0L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevYear,
                    enabled = canGoPrev,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = strings.statsPaymentsPrevYearDesc
                    )
                }
                Text(
                    text = strings.statsPaymentsYearTitle(stats.selectedYear),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onNextYear,
                    enabled = canGoNext,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = strings.statsPaymentsNextYearDesc
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.statsPaymentsYearHeroLabel(stats.selectedYear),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "¥${formatCents2(stats.yearTotalCnyCents)}",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$secondaryLabel ¥${formatCents2(secondaryCents)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.statsPaymentsCountLabel(stats.yearCount),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                stats.monthlyTotals.forEach { summary: MonthlyPaymentSummary ->
                    val isSelected = selectedMonth == summary.month
                    val isCurrent = isCurrentYear && summary.month == today.monthValue
                    val highlight = isSelected || (selectedMonth == null && isCurrent)
                    val ratio = if (maxMonthCents > 0L && summary.cnyCents > 0L) {
                        (summary.cnyCents.toFloat() / maxMonthCents.toFloat()) * animProgress
                    } else {
                        0f
                    }
                    val barColor = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        selectedMonth == null && isCurrent -> MaterialTheme.colorScheme.primary
                        summary.cnyCents > 0L -> MaterialTheme.colorScheme.primary.copy(
                            alpha = if (selectedMonth != null) 0.25f else 0.42f
                        )
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleMonth(summary.month) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val barHeight = if (summary.cnyCents > 0L) {
                                (64f * ratio).coerceAtLeast(4f * animProgress).dp
                            } else {
                                3.dp
                            }
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barColor)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = summary.month.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                            color = if (highlight) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            if (selectedMonth != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleMonth(selectedMonth) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.statsPaymentsFilteredMonthBadge(
                                    stats.selectedYear,
                                    selectedMonth
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.clear,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMonthGroupSection(
    group: PaymentMonthGroup,
    onEditRecord: (PaymentRecord) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.statsPaymentsMonthGroupTitle(
                    group.yearMonth.year,
                    group.yearMonth.monthValue
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "¥${formatCents2(group.totalCnyCents)}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = TABULAR_NUMS
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                group.records.forEachIndexed { index, record ->
                    PaymentRecordRow(
                        record = record,
                        onClick = { onEditRecord(record) }
                    )
                    if (index < group.records.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentRecordRow(
    record: PaymentRecord,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dotColor = categoryColorFor(record.category)
    val catLabel = strings.categoryLabel(record.category)
    val isForeign = CurrencyCatalog.normalizeCode(record.currency) != "CNY"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.subscriptionName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$catLabel · ${record.paidDate.format(MONTH_DAY_FMT)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = strings.paymentSourceLabel(record.source),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            if (record.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = record.formattedOriginalPrice,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFeatureSettings = TABULAR_NUMS
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (isForeign) {
                Text(
                    text = "≈ ¥${formatCents2(record.paidCnyCents)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                )
            }
        }
    }
}

@Composable
private fun PaymentsEmptyStateCard(
    onBackfillClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cat_empty_ledger),
                contentDescription = strings.statsPaymentsEmptyTitle,
                modifier = Modifier.size(144.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.statsPaymentsEmptyTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.statsPaymentsEmptySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(onClick = onBackfillClick) {
                Text(strings.statsPaymentsBackfillBtn)
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    amount: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = TABULAR_NUMS
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    shares: List<CategoryShare>,
    monthlyTotalYuan: String
) {
    val strings = LocalAppStrings.current
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(shares) {
        startAnim = true
    }
    val progress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = strings.statsBreakdownTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (shares.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cat_empty_ledger),
                            contentDescription = null,
                            modifier = Modifier.size(124.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.statsEmptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(172.dp)) {
                        val strokeWidth = 24.dp.toPx()
                        drawArc(
                            color = trackColor.copy(alpha = 0.45f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )

                        val gapDeg = if (shares.size > 1) 3.0f else 0f
                        val totalSweepBudget = (360f - gapDeg * shares.size).coerceAtLeast(180f) * progress
                        var startAngle = -90f
                        shares.forEachIndexed { index, share ->
                            val rawSweep = share.ratio * totalSweepBudget
                            val sweep = if (share.ratio > 0f) rawSweep.coerceAtLeast(1.5f * progress) else 0f
                            val color = ChartColors[index % ChartColors.size]
                            drawArc(
                                color = color,
                                startAngle = startAngle + gapDeg / 2f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep + gapDeg
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.statsDonutCenterTop,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "¥$monthlyTotalYuan",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    shares.forEachIndexed { index, share ->
                        val color = ChartColors[index % ChartColors.size]
                        val percentText = "%.1f%%".format(share.ratio * 100f)
                        val catLabel = strings.categoryLabel(share.category)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$catLabel (${share.count})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = strings.statsPerMonthSuffix(
                                        share.monthlyYuan.toPlainString(),
                                        percentText
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = TABULAR_NUMS
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(
                                            fraction = (share.ratio * progress).coerceIn(0.02f, 1f)
                                        )
                                        .height(7.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

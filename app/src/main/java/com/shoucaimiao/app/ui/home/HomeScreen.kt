package com.shoucaimiao.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.components.CategoryIconBadge
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.theme.LocalAlertColors
import com.shoucaimiao.app.ui.theme.TABULAR_NUMS
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private const val STATUS_ACTIVE = "ACTIVE"
private const val STATUS_ALL = "ALL"
private const val STATUS_INACTIVE = "INACTIVE"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val strings = LocalAppStrings.current
    var selectedStatus by rememberSaveable { mutableStateOf(STATUS_ACTIVE) }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var categoryDrawerExpanded by rememberSaveable { mutableStateOf(false) }

    val rateTable = uiState.settings.exchangeRateTable
    val allCategories = Subscription.resolveFilterCategories(
        uiState.allSubscriptions.map { it.category }
    )

    val statusFilteredBase = when (selectedStatus) {
        STATUS_ACTIVE -> uiState.allSubscriptions
            .filter { it.status == SubscriptionStatus.ACTIVE }
        STATUS_INACTIVE -> uiState.allSubscriptions
            .filter { it.status != SubscriptionStatus.ACTIVE }
        else -> uiState.allSubscriptions
    }

    val filteredList = statusFilteredBase
        .filter { sub ->
            selectedCategory.isEmpty() ||
                Subscription.normalizeCategory(sub.category) == selectedCategory
        }
        .let { list ->
            when (selectedStatus) {
                STATUS_ACTIVE -> list.sortedBy { DueWindowEvaluator.daysUntilDue(it, uiState.today) }
                STATUS_INACTIVE -> list.sortedByDescending { it.updatedAt }
                else -> list.sortedWith(
                    compareBy<Subscription> { it.status != SubscriptionStatus.ACTIVE }
                        .thenBy { DueWindowEvaluator.daysUntilDue(it, uiState.today) }
                )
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
                            painter = painterResource(id = R.drawable.img_cat_avatar),
                            contentDescription = strings.appName,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = strings.homeAddSubscription) },
                text = { Text(strings.homeAddSubscription, fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero_summary_card") {
                HomeMonthlyHeroCard(
                    monthlyAverageYuan = uiState.stats.monthlyAverageYuan.toPlainString(),
                    activeCount = uiState.stats.activeCount,
                    next30DaysYuan = uiState.stats.next30DaysYuan.toPlainString(),
                    pendingCount = uiState.pendingSubscriptions.size,
                    pendingTotalYuan = uiState.pendingTotalYuan.toPlainString(),
                    onOpenUrgentReport = onOpenUrgentReport
                )
            }

            item(key = "filter_drawer_section") {
                val activeCount = uiState.allSubscriptions.count { it.status == SubscriptionStatus.ACTIVE }
                val inactiveCount = uiState.allSubscriptions.size - activeCount
                val categoryCounts = statusFilteredBase.groupingBy {
                    Subscription.normalizeCategory(it.category)
                }.eachCount()

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = selectedStatus == STATUS_ACTIVE,
                                onClick = { selectedStatus = STATUS_ACTIVE },
                                label = { Text(strings.filterActive(activeCount)) }
                            )
                            FilterChip(
                                selected = selectedStatus == STATUS_ALL,
                                onClick = { selectedStatus = STATUS_ALL },
                                label = { Text(strings.filterAll(uiState.allSubscriptions.size)) }
                            )
                            if (inactiveCount > 0 || selectedStatus == STATUS_INACTIVE) {
                                FilterChip(
                                    selected = selectedStatus == STATUS_INACTIVE,
                                    onClick = { selectedStatus = STATUS_INACTIVE },
                                    label = { Text(strings.filterInactive(inactiveCount)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        FilterChip(
                            selected = categoryDrawerExpanded || selectedCategory.isNotEmpty(),
                            onClick = { categoryDrawerExpanded = !categoryDrawerExpanded },
                            label = {
                                Text(
                                    text = if (selectedCategory.isNotEmpty()) {
                                        strings.categoryLabel(selectedCategory)
                                    } else {
                                        strings.categoryButtonDefault
                                    },
                                    fontWeight = if (selectedCategory.isNotEmpty()) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = if (categoryDrawerExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }

                    if (!categoryDrawerExpanded && selectedCategory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.categoryActiveBanner(
                                    strings.categoryLabel(selectedCategory),
                                    filteredList.size
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = { selectedCategory = "" },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = strings.clear,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(strings.showAllCategories, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = categoryDrawerExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.categoryDrawerTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (selectedCategory.isNotEmpty()) {
                                        TextButton(
                                            onClick = {
                                                selectedCategory = ""
                                                categoryDrawerExpanded = false
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text(strings.resetAll)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedCategory.isEmpty(),
                                        onClick = {
                                            selectedCategory = ""
                                            categoryDrawerExpanded = false
                                        },
                                        label = { Text(strings.allCategoriesChip(statusFilteredBase.size)) }
                                    )
                                    for (cat in allCategories) {
                                        val cnt = categoryCounts[cat] ?: 0
                                        val displayCat = strings.categoryLabel(cat)
                                        val labelText = if (cnt > 0) "$displayCat ($cnt)" else displayCat
                                        val isCatSelected = selectedCategory == cat
                                        FilterChip(
                                            selected = isCatSelected,
                                            onClick = {
                                                selectedCategory = if (isCatSelected) "" else cat
                                                categoryDrawerExpanded = false
                                            },
                                            label = { Text(labelText) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item(key = "empty_state") {
                    EmptyHomeState(
                        statusFilter = selectedStatus,
                        selectedCategoryLabel = selectedCategory
                            .takeIf { it.isNotEmpty() }
                            ?.let(strings::categoryLabel),
                        onClearCategory = { selectedCategory = "" },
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
private fun HomeMonthlyHeroCard(
    monthlyAverageYuan: String,
    activeCount: Int,
    next30DaysYuan: String,
    pendingCount: Int,
    pendingTotalYuan: String,
    onOpenUrgentReport: () -> Unit
) {
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.homeHeroMonthlyLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "¥$monthlyAverageYuan",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.homeHeroActiveLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.homeHeroActiveValue(activeCount),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.homeHeroNext30Label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "¥$next30DaysYuan",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (pendingCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenUrgentReport),
                    shape = RoundedCornerShape(14.dp),
                    color = alerts.urgentBg,
                    border = BorderStroke(0.75.dp, alerts.urgentBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cat_urgent_peek),
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(11.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.homeUrgentPeekTitle(pendingCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = alerts.urgentText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strings.homeUrgentPeekSubtitle(pendingTotalYuan),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = alerts.urgentText.copy(alpha = 0.9f)
                            )
                        }
                    }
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
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current
    val days = DueWindowEvaluator.daysUntilDue(subscription, today)
    val isPending = DueWindowEvaluator.isPending(subscription, today)
    val isActive = subscription.status == SubscriptionStatus.ACTIVE
    val isCritical = isActive && days <= 1L
    val isWarning = isActive && days in 2L..3L

    val containerColor = when {
        isCritical -> alerts.urgentBg
        isWarning -> alerts.warningBg
        !isActive -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        isCritical -> BorderStroke(1.25.dp, alerts.urgentBorder)
        isWarning -> BorderStroke(1.dp, alerts.warningBorder)
        subscription.pendingConfirm && isActive -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val iconTint = when {
        isCritical -> alerts.urgentText
        isWarning -> alerts.warningText
        !isActive -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }

    val iconContainer = when {
        isCritical -> alerts.urgentBorder.copy(alpha = 0.25f)
        isWarning -> alerts.warningBorder.copy(alpha = 0.25f)
        !isActive -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                CategoryIconBadge(
                    category = subscription.category,
                    tint = iconTint,
                    containerColor = iconContainer
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (!isActive) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val categoryText = strings.categoryLabel(subscription.category)
                    val renewText = if (subscription.autoRenew) strings.autoRenewBadge else strings.manualRenewBadge
                    Text(
                        text = "$categoryText · $renewText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val hasStatusBadges = subscription.isTrial ||
                        (subscription.pendingConfirm && isActive) ||
                        !isActive
                    if (hasStatusBadges) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (subscription.isTrial) {
                                TagPill(
                                    text = strings.freeTrialBadge,
                                    bgColor = alerts.urgentBorder.copy(alpha = 0.22f),
                                    textColor = alerts.urgentText
                                )
                            }
                            if (subscription.pendingConfirm && isActive) {
                                TagPill(
                                    text = strings.pendingConfirmBadge,
                                    bgColor = MaterialTheme.colorScheme.primaryContainer,
                                    textColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (!isActive) {
                                TagPill(
                                    text = strings.statusLabel(subscription.status),
                                    bgColor = MaterialTheme.colorScheme.surfaceVariant,
                                    textColor = MaterialTheme.colorScheme.onSurfaceVariant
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
                        color = if (isCritical) alerts.urgentText else MaterialTheme.colorScheme.onSurface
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
                        text = strings.cycleLabel(subscription.cycleType, subscription.customCycleDays),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val datePrefix = if (subscription.isTrial) strings.trialEndsPrefix else strings.nextDuePrefix
                Text(
                    text = "$datePrefix · ${subscription.effectiveDueDate.format(DATE_FMT)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isActive) {
                    val badgeText = strings.formatDaysCountdown(days, subscription.autoRenew)
                    val (pillBg, pillText) = when {
                        days <= 1L -> alerts.urgentBorder.copy(alpha = 0.25f) to alerts.urgentText
                        days <= 3L -> alerts.warningBorder.copy(alpha = 0.25f) to alerts.warningText
                        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) to
                            MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    TagPill(
                        text = badgeText,
                        bgColor = pillBg,
                        textColor = pillText
                    )
                }
            }

            if (subscription.pendingConfirm && isActive) {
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
                                text = strings.pendingConfirmPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onConfirmAutoRenewed,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.confirmChargedBtn, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onMarkCancelled,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.actuallyCancelledBtn, style = MaterialTheme.typography.labelMedium)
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
                        Text(strings.markCancelledShortBtn, style = MaterialTheme.typography.labelMedium)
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
                        Text(strings.markRenewedAdvanceBtn, style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else if (!isActive) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onReactivate) {
                        Text(strings.reactivateBtn)
                    }
                }
            }
        }
    }
}

@Composable
private fun TagPill(
    text: String,
    bgColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = TABULAR_NUMS
            ),
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EmptyHomeState(
    statusFilter: String,
    selectedCategoryLabel: String?,
    onClearCategory: () -> Unit,
    onAddClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.img_cat_empty_ledger),
                contentDescription = strings.appName,
                modifier = Modifier.size(164.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = when {
                    selectedCategoryLabel != null -> strings.emptyCategoryTitle(selectedCategoryLabel)
                    statusFilter == STATUS_INACTIVE -> strings.emptyInactiveTitle
                    else -> strings.emptyLedgerTitle
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.emptyLedgerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedCategoryLabel != null) {
                    AssistChip(
                        onClick = onClearCategory,
                        label = { Text(strings.showAllCategories) }
                    )
                }
                if (statusFilter != STATUS_INACTIVE) {
                    AssistChip(
                        onClick = onAddClick,
                        label = { Text(strings.emptyAddChip) }
                    )
                }
            }
        }
    }
}

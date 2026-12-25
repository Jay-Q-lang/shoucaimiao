package com.shoucaimiao.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.domain.logic.BillingDateCalculator
import com.shoucaimiao.app.domain.logic.SubscriptionSpendSummary
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.ui.components.CategoryVisuals
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.stats.PaymentRecordEditorSheet
import com.shoucaimiao.app.ui.stats.formatCents2
import com.shoucaimiao.app.ui.theme.TABULAR_NUMS
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionEditorScreen(
    existing: Subscription?,
    today: LocalDate = LocalDate.now(),
    rateTable: ExchangeRateTable = ExchangeRateTable(),
    isRefreshingRates: Boolean = false,
    onRefreshRates: () -> Unit = {},
    linkedMemoCount: Int = 0,
    onViewLinkedMemos: (() -> Unit)? = null,
    onAddLinkedMemo: (() -> Unit)? = null,
    paymentRecords: List<PaymentRecord> = emptyList(),
    spendSummary: SubscriptionSpendSummary? = null,
    onAddPayment: ((
        subscriptionId: Long?,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String,
        onDone: () -> Unit
    ) -> Unit)? = null,
    onUpdatePayment: ((
        existing: PaymentRecord,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String,
        onDone: () -> Unit
    ) -> Unit)? = null,
    onDeletePayment: ((recordId: Long, onDone: () -> Unit) -> Unit)? = null,
    onBack: () -> Unit,
    onSave: (Subscription) -> Unit,
    onDelete: (Subscription) -> Unit,
    onMarkRenewed: (Long) -> Unit,
    onMarkCancelled: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val initialDate = existing?.nextDueDate ?: today.plusMonths(1)
    val initialTrialDate = existing?.trialEndDate ?: today.plusDays(7)
    val initialStartDate = existing?.startDate ?: today
    val initialCanonicalCategory = existing?.category?.let(Subscription::normalizeCategory)
        ?: Subscription.DEFAULT_CATEGORIES.first()

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var categoryInput by rememberSaveable {
        mutableStateOf(strings.categoryLabel(initialCanonicalCategory))
    }

    // Keep preset category text synchronized if language changes while editor is open
    LaunchedEffect(strings.language) {
        val norm = Subscription.normalizeCategory(categoryInput)
        if (norm in Subscription.DEFAULT_CATEGORIES) {
            categoryInput = strings.categoryLabel(norm)
        }
    }

    var currency by rememberSaveable {
        mutableStateOf(CurrencyCatalog.normalizeCode(existing?.currency ?: "CNY"))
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
    var hasStartDate by rememberSaveable {
        mutableStateOf(existing?.startDate != null)
    }
    var startDateEpochDay by rememberSaveable {
        mutableLongStateOf(initialStartDate.toEpochDay())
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
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showTrialDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var editingPaymentRecord by remember { mutableStateOf<PaymentRecord?>(null) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }

    val startDate = LocalDate.ofEpochDay(startDateEpochDay)
    val nextDueDate = LocalDate.ofEpochDay(nextDueDateEpochDay)
    val trialEndDate = LocalDate.ofEpochDay(trialEndDateEpochDay)
    val selectedCurrencyOption = CurrencyCatalog.optionFor(currency)
    val liveParsedCents = Subscription.yuanToCents(priceText)
    val normalizedSelectedCategory = Subscription.normalizeCategory(categoryInput)

    fun applyStartDateAutoCalc(
        targetStartDate: LocalDate,
        targetCycle: CycleType,
        targetCustomDaysStr: String
    ) {
        val customDays = if (targetCycle == CycleType.CUSTOM_DAYS) {
            (targetCustomDaysStr.trim().toIntOrNull() ?: 30).coerceAtLeast(1)
        } else {
            null
        }
        val calc = BillingDateCalculator.calculateFromStartDate(
            startDate = targetStartDate,
            cycleType = targetCycle,
            customCycleDays = customDays,
            referenceToday = today
        )
        nextDueDateEpochDay = calc.nextDueDate.toEpochDay()
        anchorDay = calc.anchorDay
    }

    fun validateAndSave() {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            errorMessage = strings.editorErrEmptyName
            return
        }
        val cents = Subscription.yuanToCents(priceText)
        if (cents == null) {
            errorMessage = strings.editorErrInvalidPrice
            return
        }
        val customDays = if (cycleType == CycleType.CUSTOM_DAYS) {
            val d = customDaysText.trim().toIntOrNull()
            if (d == null || d < 1) {
                errorMessage = strings.editorErrInvalidCustomDays
                return
            }
            d
        } else {
            null
        }

        val effectiveNextDue = if (isTrial && existing == null && !hasStartDate) trialEndDate else nextDueDate
        val safeAnchor = anchorDay.coerceIn(1, 31)
        val effectiveTrialEndDate = if (isTrial) trialEndDate else null
        val scheduleChanged = existing != null && (
            existing.nextDueDate != effectiveNextDue ||
                existing.cycleType != cycleType ||
                existing.customCycleDays != customDays ||
                existing.isTrial != isTrial ||
                existing.trialEndDate != effectiveTrialEndDate
            )

        val result = Subscription(
            id = existing?.id ?: 0L,
            name = trimmedName,
            category = Subscription.normalizeCategory(categoryInput),
            priceCents = cents,
            currency = CurrencyCatalog.normalizeCode(currency),
            cycleType = cycleType,
            customCycleDays = customDays,
            startDate = if (hasStartDate) startDate else null,
            nextDueDate = effectiveNextDue,
            anchorDay = safeAnchor,
            autoRenew = autoRenew,
            isTrial = isTrial,
            trialEndDate = effectiveTrialEndDate,
            payMethod = payMethod.trim(),
            cancelPath = cancelPath.trim(),
            note = note.trim(),
            status = status,
            pendingConfirm = existing?.pendingConfirm ?: false,
            pendingConfirmDueDate = if (scheduleChanged) null else existing?.pendingConfirmDueDate,
            snoozedUntil = existing?.snoozedUntil,
            source = existing?.source ?: SubscriptionSource.MANUAL,
            createdAt = existing?.createdAt ?: Instant.now(),
            updatedAt = Instant.now()
        )
        onSave(result)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (existing == null) strings.editorNewTitle else strings.editorEditTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    TextButton(onClick = ::validateAndSave) {
                        Text(strings.save, fontWeight = FontWeight.Bold)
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(14.dp),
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
                EditorGroupCard(title = strings.editorQuickActionsLabel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onMarkCancelled(existing.id)
                                onBack()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.editorMarkCancelledBtn)
                        }
                        FilledTonalButton(
                            onClick = {
                                onMarkRenewed(existing.id)
                                onBack()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.editorMarkRenewedBtn)
                        }
                    }
                }
            }

            // Group 1: Basic Info & Category
            EditorGroupCard(title = strings.editorGroupBasicTitle) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text(strings.editorNameLabel) },
                    placeholder = { Text(strings.editorNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.editorCategoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (preset in Subscription.DEFAULT_CATEGORIES) {
                        val isSelected = normalizedSelectedCategory == preset &&
                            categoryInput.trim().isNotEmpty()
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                categoryInput = strings.categoryLabel(preset)
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = CategoryVisuals.iconResFor(preset)),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(strings.categoryLabel(preset)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = categoryInput,
                    onValueChange = { categoryInput = it },
                    label = { Text(strings.editorCustomCategoryLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Group 2: Currency, Price & Billing Cycle / Dates
            EditorGroupCard(title = strings.editorGroupBillingTitle) {
                Text(
                    text = strings.editorCurrencyLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(
                        items = CurrencyCatalog.SUPPORTED_CURRENCIES,
                        key = { it.code }
                    ) { opt ->
                        FilterChip(
                            selected = currency == opt.code,
                            onClick = { currency = opt.code },
                            label = { Text("${opt.code} ${opt.displayName(strings.language)}") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val liveApproxCny = if (!rateTable.isCny(currency) && liveParsedCents != null) {
                    rateTable.formatApproxCny(liveParsedCents, currency)
                } else {
                    null
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        errorMessage = null
                    },
                    label = {
                        Text(
                            strings.editorAmountLabel(
                                selectedCurrencyOption.displayName(strings.language),
                                selectedCurrencyOption.code
                            )
                        )
                    },
                    placeholder = { Text(strings.editorAmountPlaceholder) },
                    prefix = { Text("${selectedCurrencyOption.symbol} ") },
                    suffix = if (liveApproxCny != null) {
                        {
                            Text(
                                text = liveApproxCny,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = TABULAR_NUMS
                                ),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!rateTable.isCny(currency)) {
                    val unitRate = rateTable.rateToCny(currency)
                        .setScale(4, RoundingMode.HALF_UP)
                        .stripTrailingZeros()
                        .toPlainString()
                    val localizedSource = strings.localizeRateSource(rateTable.source)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.editorLiveRateHint(currency, unitRate, localizedSource),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRefreshRates,
                            enabled = !isRefreshingRates,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (isRefreshingRates) strings.refreshingText else strings.refreshRatesBtn,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.editorCycleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (type in CycleType.entries) {
                        FilterChip(
                            selected = cycleType == type,
                            onClick = {
                                cycleType = type
                                if (hasStartDate) {
                                    applyStartDateAutoCalc(startDate, type, customDaysText)
                                }
                            },
                            label = { Text(strings.cycleTypeOptionLabel(type)) }
                        )
                    }
                }
                if (cycleType == CycleType.CUSTOM_DAYS) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = {
                            customDaysText = it
                            if (hasStartDate && (it.trim().toIntOrNull() ?: 0) >= 1) {
                                applyStartDateAutoCalc(startDate, cycleType, it)
                            }
                        },
                        label = { Text(strings.editorCustomDaysLabel) },
                        suffix = { Text(strings.editorDaysSuffix) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // First Subscribed Date Auto-Calc Sub-panel
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.editorStartDateTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.editorStartDateDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (hasStartDate) {
                                TextButton(onClick = { hasStartDate = false }) {
                                    Text(strings.clear)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { showStartDatePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasStartDate) {
                                    strings.editorStartDateSelected(startDate.format(DATE_FMT))
                                } else {
                                    strings.editorStartDatePickBtn
                                }
                            )
                        }
                        if (hasStartDate && !isTrial) {
                            val previewCustomDays = if (cycleType == CycleType.CUSTOM_DAYS) {
                                (customDaysText.trim().toIntOrNull() ?: 30).coerceAtLeast(1)
                            } else {
                                null
                            }
                            val previewCalc = BillingDateCalculator.calculateFromStartDate(
                                startDate = startDate,
                                cycleType = cycleType,
                                customCycleDays = previewCustomDays,
                                referenceToday = today
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.editorStartDateAutoCalcHint(
                                    strings.cycleTypeOptionLabel(cycleType),
                                    previewCalc.cycleCount,
                                    nextDueDate.format(DATE_FMT)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isTrial) {
                    OutlinedButton(
                        onClick = { showTrialDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.editorTrialEndDateBtn(trialEndDate.format(DATE_FMT)))
                    }
                } else {
                    OutlinedButton(
                        onClick = { showDueDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.editorNextDueDateBtn(nextDueDate.format(DATE_FMT)))
                    }
                }

                if (cycleType != CycleType.CUSTOM_DAYS) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.editorAnchorDayTitle(anchorDay),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = strings.editorAnchorDayDesc,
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
            }

            // Group 3: Renewal Mode & Cancellation Notes
            EditorGroupCard(title = strings.editorGroupRenewalTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.editorAutoRenewTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (autoRenew) {
                                strings.editorAutoRenewOnDesc
                            } else {
                                strings.editorAutoRenewOffDesc
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(checked = autoRenew, onCheckedChange = { autoRenew = it })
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
                        Text(strings.editorTrialTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = strings.editorTrialDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(checked = isTrial, onCheckedChange = { isTrial = it })
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = payMethod,
                    onValueChange = { payMethod = it },
                    label = { Text(strings.editorPayMethodLabel) },
                    placeholder = { Text(strings.editorPayMethodPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = cancelPath,
                    onValueChange = { cancelPath = it },
                    label = { Text(strings.editorCancelPathLabel) },
                    placeholder = { Text(strings.editorCancelPathPlaceholder) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.editorNoteLabel) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.editorStatusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (st in SubscriptionStatus.entries) {
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(strings.statusLabel(st)) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (existing != null && (onViewLinkedMemos != null || onAddLinkedMemo != null)) {
                EditorGroupCard(title = strings.editorLinkedVaultTitle) {
                    Text(
                        text = if (linkedMemoCount > 0) {
                            strings.editorLinkedVaultCountDesc(linkedMemoCount)
                        } else {
                            strings.editorLinkedVaultEmptyDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (linkedMemoCount > 0 && onViewLinkedMemos != null) {
                            FilledTonalButton(
                                onClick = onViewLinkedMemos,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.editorLinkedVaultViewBtn)
                            }
                        }
                        if (onAddLinkedMemo != null) {
                            OutlinedButton(
                                onClick = onAddLinkedMemo,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.editorLinkedVaultAddBtn)
                            }
                        }
                    }
                }
            }

            if (existing != null && onAddPayment != null) {
                val sortedHistory = remember(paymentRecords) {
                    paymentRecords.sortedWith(
                        compareByDescending<PaymentRecord> { it.paidDate }
                            .thenByDescending { it.createdAt }
                            .thenByDescending { it.id }
                    )
                }
                val displayedHistory = if (historyExpanded) sortedHistory else sortedHistory.take(3)
                val historyCount = spendSummary?.count ?: sortedHistory.size
                val historyTotalCents = spendSummary?.totalCnyCents
                    ?: sortedHistory.sumOf { it.paidCnyCents }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.editorHistoryCardTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = {
                                    editingPaymentRecord = null
                                    showPaymentSheet = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = strings.statsAddPaymentBtn,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = if (historyCount > 0) {
                                strings.editorHistorySummary(
                                    historyCount,
                                    formatCents2(historyTotalCents)
                                )
                            } else {
                                strings.editorHistoryEmptyDesc
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (displayedHistory.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            displayedHistory.forEachIndexed { idx, record ->
                                val isForeign = CurrencyCatalog.normalizeCode(record.currency) != "CNY"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingPaymentRecord = record
                                            showPaymentSheet = true
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = record.paidDate.format(DATE_FMT),
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFeatureSettings = TABULAR_NUMS
                                                ),
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = strings.paymentSourceLabel(record.source),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (record.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = record.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = record.formattedOriginalPrice,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFeatureSettings = TABULAR_NUMS
                                            ),
                                            fontWeight = FontWeight.SemiBold,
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
                                if (idx < displayedHistory.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }

                            if (sortedHistory.size > 3) {
                                TextButton(
                                    onClick = { historyExpanded = !historyExpanded },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (historyExpanded) {
                                            strings.editorHistoryCollapse
                                        } else {
                                            strings.editorHistoryShowAll(sortedHistory.size)
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = ::validateAndSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (existing == null) strings.editorSubmitNewBtn else strings.editorSubmitEditBtn,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    if (showStartDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            hasStartDate = true
                            startDateEpochDay = picked.toEpochDay()
                            applyStartDateAutoCalc(picked, cycleType, customDaysText)
                        }
                        showStartDatePicker = false
                    }
                ) { Text(strings.editorConfirmAndCalc) }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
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
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text(strings.cancel) }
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
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showTrialDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.editorDeleteDialogTitle) },
            text = { Text(strings.editorDeleteDialogBody(existing.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showPaymentSheet && existing != null && onAddPayment != null) {
        PaymentRecordEditorSheet(
            existing = editingPaymentRecord,
            subscriptions = listOf(existing),
            preselectedSubscription = existing,
            today = today,
            rateTable = rateTable,
            onDismiss = {
                showPaymentSheet = false
                editingPaymentRecord = null
            },
            onSaveNew = { subId, subName, cat, cur, cents, date, pNote ->
                onAddPayment(subId, subName, cat, cur, cents, date, pNote) {
                    showPaymentSheet = false
                    editingPaymentRecord = null
                }
            },
            onSaveEdit = { record, subName, cat, cur, cents, date, pNote ->
                onUpdatePayment?.invoke(record, subName, cat, cur, cents, date, pNote) {
                    showPaymentSheet = false
                    editingPaymentRecord = null
                } ?: run {
                    showPaymentSheet = false
                    editingPaymentRecord = null
                }
            },
            onDelete = onDeletePayment?.let { del ->
                { recordId ->
                    del(recordId) {
                        showPaymentSheet = false
                        editingPaymentRecord = null
                    }
                }
            }
        )
    }
}

@Composable
private fun EditorGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

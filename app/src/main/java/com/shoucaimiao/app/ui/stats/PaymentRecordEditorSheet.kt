package com.shoucaimiao.app.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.domain.logic.PaymentRecordFactory
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.ui.components.CategoryVisuals
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.theme.ChartColors
import com.shoucaimiao.app.ui.theme.TABULAR_NUMS
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val PAYMENT_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

internal fun formatCents2(cents: Long): String {
    return BigDecimal.valueOf(cents)
        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
        .toPlainString()
}

internal fun categoryColorFor(rawCategory: String): Color {
    val normalized = Subscription.normalizeCategory(rawCategory)
    val idx = Subscription.DEFAULT_CATEGORIES.indexOf(normalized)
    val safeIdx = if (idx >= 0) idx else Subscription.DEFAULT_CATEGORIES.lastIndex
    return ChartColors[safeIdx % ChartColors.size]
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentRecordEditorSheet(
    existing: PaymentRecord?,
    subscriptions: List<Subscription>,
    preselectedSubscription: Subscription? = null,
    today: LocalDate,
    rateTable: ExchangeRateTable,
    onDismiss: () -> Unit,
    onSaveNew: (
        subscriptionId: Long?,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String
    ) -> Unit,
    onSaveEdit: (
        existing: PaymentRecord,
        subscriptionName: String,
        category: String,
        currency: String,
        paidAmountCents: Long,
        paidDate: LocalDate,
        note: String
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEdit = existing != null
    val sortedSubs = remember(subscriptions) {
        subscriptions.sortedWith(
            compareBy<Subscription> { it.status != SubscriptionStatus.ACTIVE }
                .thenBy { it.name.lowercase() }
        )
    }

    val initialSub = if (!isEdit) preselectedSubscription else null
    var selectedSubId by rememberSaveable {
        mutableStateOf(if (isEdit) existing?.subscriptionId else initialSub?.id)
    }
    var name by rememberSaveable {
        mutableStateOf(existing?.subscriptionName ?: initialSub?.name ?: "")
    }
    var canonicalCategory by rememberSaveable {
        mutableStateOf(
            Subscription.normalizeCategory(
                existing?.category ?: initialSub?.category ?: Subscription.DEFAULT_CATEGORIES.first()
            )
        )
    }
    var currency by rememberSaveable {
        mutableStateOf(
            CurrencyCatalog.normalizeCode(existing?.currency ?: initialSub?.currency ?: "CNY")
        )
    }
    var amountText by rememberSaveable {
        mutableStateOf(
            when {
                existing != null -> CurrencyCatalog.formatAmount(existing.paidAmountCents)
                initialSub != null -> initialSub.formattedPrice
                else -> ""
            }
        )
    }
    var paidDateEpochDay by rememberSaveable {
        mutableLongStateOf((existing?.paidDate ?: today).toEpochDay())
    }
    var note by rememberSaveable {
        mutableStateOf(existing?.note ?: "")
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val paidDate = LocalDate.ofEpochDay(paidDateEpochDay)
    val normCurrency = CurrencyCatalog.normalizeCode(currency)
    val selectedCurrencyOption = CurrencyCatalog.optionFor(normCurrency)
    val isForeignCurrency = normCurrency != "CNY"
    val isSameCurrencyEdit = existing != null &&
        normCurrency == CurrencyCatalog.normalizeCode(existing.currency)
    val effectiveRate = if (existing != null &&
        normCurrency == CurrencyCatalog.normalizeCode(existing.currency)
    ) {
        existing.exchangeRateToCny
    } else {
        rateTable.rateToCny(normCurrency)
    }
    val parsedAmountCents = Subscription.yuanToCents(amountText)
    val previewCnyCents = parsedAmountCents?.let { cents ->
        runCatching {
            PaymentRecordFactory.computeCnyCents(cents, normCurrency, effectiveRate)
        }.getOrNull()
    }
    val unitRateStr = effectiveRate
        .setScale(4, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()

    fun applySubscriptionPreset(sub: Subscription) {
        selectedSubId = sub.id
        name = sub.name
        canonicalCategory = Subscription.normalizeCategory(sub.category)
        currency = CurrencyCatalog.normalizeCode(sub.currency)
        amountText = sub.formattedPrice
        errorMessage = null
    }

    fun validateAndSubmit() {
        if (isSubmitting) return
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            errorMessage = strings.paymentEditorErrEmptyName
            return
        }
        val cents = Subscription.yuanToCents(amountText)
        if (cents == null) {
            errorMessage = strings.paymentEditorErrInvalidAmount
            return
        }
        val cnyCheck = runCatching {
            PaymentRecordFactory.computeCnyCents(cents, normCurrency, effectiveRate)
        }.getOrNull()
        if (cnyCheck == null) {
            errorMessage = strings.paymentEditorErrInvalidAmount
            return
        }
        isSubmitting = true
        if (existing != null) {
            onSaveEdit(
                existing,
                trimmedName,
                canonicalCategory,
                normCurrency,
                cents,
                paidDate,
                note.trim()
            )
        } else {
            onSaveNew(
                selectedSubId,
                trimmedName,
                canonicalCategory,
                normCurrency,
                cents,
                paidDate,
                note.trim()
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            isSubmitting = false
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEdit) strings.paymentEditorEditTitle else strings.paymentEditorAddTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = strings.paymentSourceLabel(existing.source),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Subscription chip picker + Custom mode (shown when adding and there are choices)
            if (!isEdit && sortedSubs.isNotEmpty() && (preselectedSubscription == null || sortedSubs.size > 1)) {
                Column {
                    Text(
                        text = strings.paymentEditorSelectSubLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item(key = "custom_entry_chip") {
                            FilterChip(
                                selected = selectedSubId == null,
                                onClick = {
                                    selectedSubId = null
                                    errorMessage = null
                                },
                                label = { Text(strings.paymentEditorCustomModeChip) }
                            )
                        }
                        items(
                            items = sortedSubs,
                            key = { "sub_chip_${it.id}" }
                        ) { sub ->
                            FilterChip(
                                selected = selectedSubId == sub.id,
                                onClick = { applySubscriptionPreset(sub) },
                                label = { Text(sub.name) }
                            )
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
                label = { Text(strings.paymentEditorNameLabel) },
                placeholder = { Text(strings.paymentEditorNamePlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Text(
                    text = strings.paymentEditorCategoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (preset in Subscription.DEFAULT_CATEGORIES) {
                        FilterChip(
                            selected = canonicalCategory == preset,
                            onClick = { canonicalCategory = preset },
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
            }

            Column {
                Text(
                    text = strings.paymentEditorCurrencyLabel,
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
                        key = { "cur_${it.code}" }
                    ) { opt ->
                        FilterChip(
                            selected = normCurrency == opt.code,
                            onClick = { currency = opt.code },
                            label = { Text("${opt.code} ${opt.displayName(strings.language)}") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorMessage = null
                },
                label = { Text(strings.paymentEditorAmountLabel) },
                placeholder = { Text(strings.paymentEditorAmountPlaceholder) },
                prefix = { Text("${selectedCurrencyOption.symbol} ") },
                suffix = if (isForeignCurrency && previewCnyCents != null) {
                    {
                        Text(
                            text = "≈ ¥${formatCents2(previewCnyCents)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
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

            if (isForeignCurrency) {
                val sourceHint = if (isSameCurrencyEdit) {
                    strings.paymentEditorLockedRateHint
                } else {
                    strings.localizeRateSource(rateTable.source)
                }
                Text(
                    text = strings.editorLiveRateHint(normCurrency, unitRateStr, sourceHint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.paymentEditorDateBtn(paidDate.format(PAYMENT_DATE_FMT)),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = TABULAR_NUMS
                    )
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(strings.paymentEditorNoteLabel) },
                placeholder = { Text(strings.paymentEditorNotePlaceholder) },
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = ::validateAndSubmit,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (isEdit) strings.paymentEditorSaveEditBtn else strings.paymentEditorSaveAddBtn,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (existing != null && onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.paymentEditorDeleteBtn)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = paidDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            paidDateEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.paymentEditorDeleteDialogTitle) },
            text = { Text(strings.paymentEditorDeleteDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isSubmitting) return@TextButton
                        isSubmitting = true
                        showDeleteConfirm = false
                        onDelete(existing.id)
                    },
                    enabled = !isSubmitting,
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
}

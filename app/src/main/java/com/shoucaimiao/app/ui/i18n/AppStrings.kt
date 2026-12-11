package com.shoucaimiao.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.SubscriptionStatus

interface AppStrings {
    val language: ResolvedLanguage
    val appName: String

    // Common actions
    val back: String
    val save: String
    val cancel: String
    val confirm: String
    val delete: String
    val clear: String
    val resetAll: String
    val refreshingText: String
    val refreshRatesBtn: String

    // Bottom navigation
    val navHome: String
    val navUrgent: String
    val navStats: String
    val navSettings: String

    // Home screen
    val homeAddSubscription: String
    val homeHeroMonthlyLabel: String
    val homeHeroActiveLabel: String
    val homeHeroNext30Label: String
    val categoryButtonDefault: String
    val showAllCategories: String
    val categoryDrawerTitle: String
    val autoRenewBadge: String
    val manualRenewBadge: String
    val freeTrialBadge: String
    val pendingConfirmBadge: String
    val trialEndsPrefix: String
    val nextDuePrefix: String
    val pendingConfirmPrompt: String
    val confirmChargedBtn: String
    val actuallyCancelledBtn: String
    val markCancelledShortBtn: String
    val markRenewedAdvanceBtn: String
    val reactivateBtn: String
    val emptyInactiveTitle: String
    val emptyLedgerTitle: String
    val emptyLedgerSubtitle: String
    val emptyAddChip: String

    // Urgent report screen
    val urgentTitle: String
    val urgentPeekBannerSubtitle: String
    val dueDatePrefix: String
    val cancelPathTitle: String
    val cancelPathEmpty: String
    val snoozeBtn: String
    val markRenewedShortBtn: String
    val urgentFooterTitle: String
    val safeEmptyTitle: String
    val safeEmptySubtitle: String

    // Stats screen
    val statsTitle: String
    val statsMonthlyTitle: String
    val statsYearlyTitle: String
    val statsYearlySubtitle: String
    val statsNext30Title: String
    val statsNext30Subtitle: String
    val statsBreakdownTitle: String
    val statsEmptyText: String
    val statsDonutCenterTop: String

    // Editor screen
    val editorNewTitle: String
    val editorEditTitle: String
    val editorGroupBasicTitle: String
    val editorGroupBillingTitle: String
    val editorGroupRenewalTitle: String
    val editorQuickActionsLabel: String
    val editorMarkCancelledBtn: String
    val editorMarkRenewedBtn: String
    val editorNameLabel: String
    val editorNamePlaceholder: String
    val editorCategoryLabel: String
    val editorCustomCategoryLabel: String
    val editorCurrencyLabel: String
    val editorAmountPlaceholder: String
    val editorCycleLabel: String
    val editorCustomDaysLabel: String
    val editorDaysSuffix: String
    val editorStartDateTitle: String
    val editorStartDateDesc: String
    val editorStartDatePickBtn: String
    val editorAnchorDayDesc: String
    val editorAutoRenewTitle: String
    val editorAutoRenewOnDesc: String
    val editorAutoRenewOffDesc: String
    val editorTrialTitle: String
    val editorTrialDesc: String
    val editorPayMethodLabel: String
    val editorPayMethodPlaceholder: String
    val editorCancelPathLabel: String
    val editorCancelPathPlaceholder: String
    val editorNoteLabel: String
    val editorStatusLabel: String
    val editorSubmitNewBtn: String
    val editorSubmitEditBtn: String
    val editorConfirmAndCalc: String
    val editorDeleteDialogTitle: String
    val editorErrEmptyName: String
    val editorErrInvalidPrice: String
    val editorErrInvalidCustomDays: String

    // Settings & Health Check
    val settingsTitle: String
    val settingsHealthEntryTitle: String
    val settingsAppearanceTitle: String
    val settingsThemeModeLabel: String
    val settingsPaletteLabel: String
    val settingsLanguageTitle: String
    val settingsReminderTitle: String
    val settingsDailyTimeTitle: String
    val settingsDailyTimeDesc: String
    val settingsDailySummaryTitle: String
    val settingsDailySummaryDesc: String
    val settingsTimePickerTitle: String
    val settingsRatesTitle: String
    val settingsBackupTitle: String
    val settingsExportBtn: String
    val settingsImportBtn: String
    val settingsBackupFilePrefix: String
    val settingsAboutDesc: String
    val settingsImportDialogBody: String
    val settingsImportMergeBtn: String
    val settingsImportOverwriteBtn: String

    val healthTitle: String
    val healthStep1Title: String
    val healthStep1Desc: String
    val healthStep1ActionPassed: String
    val healthStep1ActionPending: String
    val healthStep2Title: String
    val healthStep2Desc: String
    val healthStep2ActionPassed: String
    val healthStep2ActionPending: String
    val healthStep3Title: String
    val healthStep3ActionPassed: String
    val healthStep3ActionPending: String
    val healthStep5Title: String
    val healthStep5PrimaryBtn: String
    val healthStep5SecondaryBtn: String
    val healthStep5ConfirmLabel: String
    val healthStep6ConfirmLabel: String
    val healthSendTestBtn: String

    // Static Toasts
    val toastRatesFailed: String
    val toastMarkedRenewed: String
    val toastMarkedCancelled: String
    val toastSnoozed: String
    val toastConfirmedCharge: String
    val toastTestNotifSent: String
    val toastTestNotifBlocked: String
    val toastImportEmpty: String

    // Formatting & dynamic mapping functions
    fun categoryLabel(rawCategory: String): String
    fun cycleLabel(cycleType: CycleType, customDays: Int? = null): String
    fun cycleTypeOptionLabel(cycleType: CycleType): String
    fun statusLabel(status: SubscriptionStatus): String
    fun themeModeOptionLabel(mode: ThemeMode): String
    fun themePaletteOptionLabel(palette: ThemePalette): String
    fun appLanguageOptionLabel(lang: AppLanguage): String
    fun localizeRateSource(rawSource: String): String
    fun formatDaysCountdown(days: Long, autoRenew: Boolean): String

    fun homeHeroActiveValue(count: Int): String
    fun homeUrgentPeekTitle(count: Int): String
    fun homeUrgentPeekSubtitle(totalYuan: String): String
    fun filterActive(count: Int): String
    fun filterAll(count: Int): String
    fun filterInactive(count: Int): String
    fun categoryActiveBanner(catLabel: String, count: Int): String
    fun allCategoriesChip(count: Int): String
    fun emptyCategoryTitle(catLabel: String): String

    fun urgentPeekBannerTitle(count: Int): String
    fun snoozedUntilBadge(timeStr: String): String
    fun urgentFooterCount(count: Int): String

    fun statsMonthlySubtitle(activeCount: Int): String
    fun statsPerMonthSuffix(yuan: String, percent: String): String

    fun editorAmountLabel(currencyName: String, code: String): String
    fun editorLiveRateHint(code: String, unitRate: String, localizedSource: String): String
    fun editorStartDateSelected(dateStr: String): String
    fun editorStartDateAutoCalcHint(cycleLabel: String, cycleCount: Int, dueStr: String): String
    fun editorTrialEndDateBtn(dateStr: String): String
    fun editorNextDueDateBtn(dateStr: String): String
    fun editorAnchorDayTitle(day: Int): String
    fun editorDeleteDialogBody(name: String): String

    fun settingsHealthEntrySubtitle(deviceSummary: String, brandName: String): String
    fun settingsRatesUpdated(sourceLabel: String, timeStr: String): String
    fun settingsRatesOffline(sourceLabel: String): String
    fun settingsBackupDesc(count: Int): String
    fun settingsAboutTitle(versionName: String): String
    fun settingsImportDialogTitle(count: Int): String
    fun healthProgressTitle(passed: Int, total: Int): String

    fun toastRatesUpdated(hkd: String, usd: String): String
    fun toastSaved(name: String): String
    fun toastDeleted(name: String): String
    fun toastReactivated(name: String): String
    fun toastReminderTimeUpdated(timeStr: String): String
    fun toastImported(count: Int): String
    fun toastExportSuccess(count: Int): String
    fun toastExportFailed(reason: String): String
    fun toastImportFailed(reason: String): String
}

fun appStringsFor(language: ResolvedLanguage): AppStrings = when (language) {
    ResolvedLanguage.ZH -> ZhStrings
    ResolvedLanguage.EN -> EnStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ZhStrings }

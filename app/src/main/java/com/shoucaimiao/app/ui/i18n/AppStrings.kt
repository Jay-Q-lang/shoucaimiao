package com.shoucaimiao.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.PaymentRecordSource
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
    val navVault: String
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
    val statsTabForecast: String
    val statsTabPayments: String
    val statsAddPaymentBtn: String
    val statsViewPaymentsLink: String
    val statsPaymentsThisMonthLabel: String
    val statsPaymentsMonthAvgLabel: String
    val statsPaymentsAllMonthsChip: String
    val statsPaymentsPrevYearDesc: String
    val statsPaymentsNextYearDesc: String
    val statsPaymentsEmptyTitle: String
    val statsPaymentsEmptySubtitle: String
    val statsPaymentsBackfillBtn: String
    val statsPaymentsYearEmptyHint: String

    // Payment record editor sheet
    val paymentEditorAddTitle: String
    val paymentEditorEditTitle: String
    val paymentEditorSelectSubLabel: String
    val paymentEditorCustomModeChip: String
    val paymentEditorNameLabel: String
    val paymentEditorNamePlaceholder: String
    val paymentEditorCategoryLabel: String
    val paymentEditorCurrencyLabel: String
    val paymentEditorAmountLabel: String
    val paymentEditorAmountPlaceholder: String
    val paymentEditorDateLabel: String
    val paymentEditorNoteLabel: String
    val paymentEditorNotePlaceholder: String
    val paymentEditorSaveAddBtn: String
    val paymentEditorSaveEditBtn: String
    val paymentEditorDeleteBtn: String
    val paymentEditorDeleteDialogTitle: String
    val paymentEditorDeleteDialogBody: String
    val paymentEditorErrEmptyName: String
    val paymentEditorErrInvalidAmount: String
    val paymentEditorLockedRateHint: String

    // Urgent pending-confirm section
    val urgentPendingConfirmSubtitle: String
    val urgentCoveredDueDatePrefix: String
    val urgentFooterPendingConfirmOnlyTitle: String

    // Subscription editor payment history card
    val editorHistoryCardTitle: String
    val editorHistoryEmptyDesc: String
    val editorHistoryCollapse: String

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
    val toastMarkedRenewedRecorded: String
    val toastMarkedCancelled: String
    val toastSnoozed: String
    val toastConfirmedCharge: String
    val toastConfirmedChargeRecorded: String
    val toastPaymentAdded: String
    val toastPaymentUpdated: String
    val toastPaymentDeleted: String
    val toastTestNotifSent: String
    val toastTestNotifBlocked: String
    val toastImportEmpty: String

    // Encrypted Memo Vault (v0.1.4)
    val vaultTitle: String
    val vaultSetupTitle: String
    val vaultSetupSubtitle: String
    val vaultSetupSystemReadyDesc: String
    val vaultSetupNoSystemLockDesc: String
    val vaultSetupEnableSystemBtn: String
    val vaultSetupOpenSystemSettingsBtn: String
    val vaultSetupUseAppPinBtn: String
    val vaultPinDialogTitle: String
    val vaultPinInputLabel: String
    val vaultPinConfirmLabel: String
    val vaultPinErrFormat: String
    val vaultPinErrMismatch: String
    val vaultRecoveryTitle: String
    val vaultRecoveryWarning: String
    val vaultRecoveryCopyBtn: String
    val vaultRecoverySavedCheckbox: String
    val vaultRecoveryFinishBtn: String

    val vaultLockedTitle: String
    val vaultLockedSubtitleSystem: String
    val vaultLockedSubtitlePin: String
    val vaultUnlockSystemBtn: String
    val vaultUnlockPinBtn: String
    val vaultUseRecoveryBtn: String
    val vaultRecoverySheetTitle: String
    val vaultRecoveryInputLabel: String
    val vaultRecoveryInputPlaceholder: String
    val vaultRecoverySubmitBtn: String
    val vaultWipeEntryBtn: String
    val vaultWipeDialogTitle: String
    val vaultWipeDialogBody: String
    val vaultWipeConfirmWord: String
    val vaultWipeInputLabel: String
    val vaultWipeConfirmBtn: String

    val vaultSearchPlaceholder: String
    val vaultLockNowDesc: String
    val vaultSecurityMenuDesc: String
    val vaultFilterAll: String
    val vaultFilterLinkedOnly: String
    val vaultSortUpdated: String
    val vaultSortCreated: String
    val vaultEmptyTitle: String
    val vaultEmptySubtitle: String
    val vaultEmptyAddBtn: String
    val vaultNoMatchTitle: String
    val vaultNewFabDesc: String
    val vaultTemplateSheetTitle: String
    val vaultPinnedBadge: String
    val vaultSecretZoneBadge: String
    val vaultPublicZoneTitle: String
    val vaultSecurityDialogTitle: String
    val vaultRegenerateRecoveryBtn: String
    val vaultRegenerateConfirmBody: String
    val vaultSwitchToSystemLockBtn: String
    val vaultGraceTimeoutTitle: String

    val vaultDetailTitle: String
    val vaultEditBtn: String
    val vaultNewTitle: String
    val vaultEditTitle: String
    val vaultLinkedSubCardTitle: String
    val vaultOpenSubscriptionBtn: String
    val vaultUnlinkedSubLabel: String
    val vaultDeletedSubLabel: String
    val vaultGroupBasicTitle: String
    val vaultGroupSecretsTitle: String
    val vaultGroupContentFilesTitle: String
    val vaultFieldTitleLabel: String
    val vaultFieldTitlePlaceholder: String
    val vaultFieldCategoryLabel: String
    val vaultFieldPinTitle: String
    val vaultFieldTagsLabel: String
    val vaultFieldTagsPlaceholder: String
    val vaultFieldLinkSubLabel: String
    val vaultSecretAddBtn: String
    val vaultSecretGeneratePwdBtn: String
    val vaultSecretLabelHint: String
    val vaultSecretValueHint: String
    val vaultSecretMaskLabel: String
    val vaultCopySecretBtn: String
    val vaultShowSecretDesc: String
    val vaultHideSecretDesc: String
    val vaultBodyLabel: String
    val vaultBodyPlaceholder: String
    val vaultAttachmentsSectionTitle: String
    val vaultCameraCaptureBtn: String
    val vaultPickImageBtn: String
    val vaultPickDocumentBtn: String
    val vaultAttachmentNotePlaceholder: String
    val vaultAttachmentSensitiveBadge: String
    val vaultAttachmentNormalBadge: String
    val vaultGalleryDeleteHint: String
    val vaultDeleteMemoDialogTitle: String
    val vaultDeleteMemoDialogBody: String
    val vaultDraftFallbackTitle: String
    val vaultErrEmptyMemo: String
    val vaultErrFileTooLarge: String
    val vaultViewerExternalDialogTitle: String
    val vaultViewerExternalDialogBody: String
    val vaultViewerExternalOpenBtn: String
    val vaultViewerExternalNoAppToast: String

    val editorLinkedVaultTitle: String
    val editorLinkedVaultEmptyDesc: String
    val editorLinkedVaultViewBtn: String
    val editorLinkedVaultAddBtn: String

    val settingsVaultSectionTitle: String
    val settingsVaultGraceDesc: String
    val settingsScmBackupTitle: String
    val settingsScmBackupDesc: String
    val settingsScmExportBtn: String
    val settingsScmImportBtn: String
    val settingsScmFilePrefix: String
    val settingsScmPassphraseExportTitle: String
    val settingsScmPassphraseImportTitle: String
    val settingsScmPassphraseLabel: String
    val settingsScmPassphraseConfirmLabel: String
    val settingsScmPassphraseHint: String
    val settingsScmErrShortPass: String
    val settingsScmErrMismatch: String
    val settingsScmNeedUnlockHint: String
    val settingsScmNeedInitHint: String
    val settingsJsonBackupSubtitle: String

    val toastCopiedSensitive60s: String
    val toastVaultLocked: String
    val toastVaultUnlocked: String
    val toastVaultResetDone: String
    val toastRecoverySuccess: String
    val toastAuthFailed: String
    val toastRecoveryInvalid: String
    val toastScmExportSuccess: String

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
    fun urgentSectionDueTitle(count: Int): String
    fun urgentSectionPendingConfirmTitle(count: Int): String
    fun snoozedUntilBadge(timeStr: String): String
    fun urgentFooterCount(count: Int): String
    fun urgentFooterPendingConfirmCount(count: Int): String
    fun urgentHistoricalSpendLine(count: Int, totalYuan: String): String

    fun statsMonthlySubtitle(activeCount: Int): String
    fun statsPerMonthSuffix(yuan: String, percent: String): String
    fun statsYtdStripText(year: Int, totalYuan: String, count: Int): String
    fun statsPaymentsYearTitle(year: Int): String
    fun statsPaymentsYearHeroLabel(year: Int): String
    fun statsPaymentsCountLabel(count: Int): String
    fun statsPaymentsMonthLabel(month: Int): String
    fun statsPaymentsMonthGroupTitle(year: Int, month: Int): String
    fun statsPaymentsFilteredMonthBadge(year: Int, month: Int): String
    fun paymentSourceLabel(source: PaymentRecordSource): String
    fun paymentEditorDateBtn(dateStr: String): String
    fun editorHistorySummary(count: Int, totalYuan: String): String
    fun editorHistoryShowAll(count: Int): String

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
    fun settingsBackupDesc(subCount: Int, paymentCount: Int): String
    fun settingsAboutTitle(versionName: String): String
    fun settingsImportDialogTitle(subCount: Int, paymentCount: Int): String
    fun healthProgressTitle(passed: Int, total: Int): String

    fun toastRatesUpdated(hkd: String, usd: String): String
    fun toastSaved(name: String): String
    fun toastDeleted(name: String): String
    fun toastReactivated(name: String): String
    fun toastReminderTimeUpdated(timeStr: String): String
    fun toastImported(subCount: Int, paymentCount: Int): String
    fun toastExportSuccess(subCount: Int, paymentCount: Int): String
    fun toastExportFailed(reason: String): String
    fun toastImportFailed(reason: String): String

    fun memoCategoryLabel(category: MemoCategory): String
    fun memoTemplateTitle(template: MemoTemplate): String
    fun memoTemplateSubtitle(template: MemoTemplate): String
    fun vaultGraceOptionLabel(seconds: Int): String
    fun vaultSecretCountBadge(count: Int): String
    fun vaultImageCountBadge(count: Int): String
    fun vaultDocCountBadge(count: Int): String
    fun vaultTimestampLine(createdStr: String, updatedStr: String): String
    fun vaultAttachmentMetaLine(sizeStr: String, addedAtStr: String): String
    fun vaultPinLockoutMessage(seconds: Int): String
    fun vaultViewerPdfPageIndicator(page: Int, total: Int): String
    fun editorLinkedVaultCountDesc(count: Int): String
    fun settingsScmImportModeTitle(subCount: Int, memoCount: Int, paymentCount: Int): String
    fun toastScmImportSuccess(subCount: Int, memoCount: Int, paymentCount: Int): String
    fun toastScmFailed(reason: String): String
}

fun appStringsFor(language: ResolvedLanguage): AppStrings = when (language) {
    ResolvedLanguage.ZH -> ZhStrings
    ResolvedLanguage.EN -> EnStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ZhStrings }

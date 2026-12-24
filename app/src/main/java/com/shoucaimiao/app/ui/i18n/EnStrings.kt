package com.shoucaimiao.app.ui.i18n

import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus

object EnStrings : AppStrings {
    override val language: ResolvedLanguage = ResolvedLanguage.EN
    override val appName: String = "PennyCat"

    override val back: String = "Back"
    override val save: String = "Save"
    override val cancel: String = "Cancel"
    override val confirm: String = "OK"
    override val delete: String = "Delete"
    override val clear: String = "Clear"
    override val resetAll: String = "Reset"
    override val refreshingText: String = "Refreshing..."
    override val refreshRatesBtn: String = "Refresh Rates"

    override val navHome: String = "Home"
    override val navUrgent: String = "Urgent"
    override val navVault: String = "Vault"
    override val navStats: String = "Stats"
    override val navSettings: String = "Settings"

    override val homeAddSubscription: String = "New"
    override val homeHeroMonthlyLabel: String = "Monthly Avg"
    override val homeHeroActiveLabel: String = "Active"
    override val homeHeroNext30Label: String = "Next 30 Days"
    override val categoryButtonDefault: String = "Category"
    override val showAllCategories: String = "All Categories"
    override val categoryDrawerTitle: String = "Filter by Category"
    override val autoRenewBadge: String = "Auto-pay"
    override val manualRenewBadge: String = "Manual"
    override val freeTrialBadge: String = "Free Trial"
    override val pendingConfirmBadge: String = "Verify Charge"
    override val trialEndsPrefix: String = "Trial ends"
    override val nextDuePrefix: String = "Next due"
    override val pendingConfirmPrompt: String = "Auto-advanced past last due date — please verify whether you were charged:"
    override val confirmChargedBtn: String = "Charged & Log"
    override val actuallyCancelledBtn: String = "Not Charged"
    override val markCancelledShortBtn: String = "Cancelled"
    override val markRenewedAdvanceBtn: String = "Renewed"
    override val reactivateBtn: String = "Reactivate"
    override val emptyInactiveTitle: String = "No cancelled or paused subscriptions~"
    override val emptyLedgerTitle: String = "Your subscription ledger is empty~"
    override val emptyLedgerSubtitle: String = "Add memberships, SIM plans, AI, or cloud services — PennyCat alerts you 3 days before renewal!"
    override val emptyAddChip: String = "+ Add Subscription"

    override val urgentTitle: String = "Urgent Report"
    override val urgentPeekBannerSubtitle: String = "Follow the cancel path below if you don't want to renew — badges clear automatically once handled"
    override val dueDatePrefix: String = "Due date"
    override val cancelPathTitle: String = "How to Cancel"
    override val cancelPathEmpty: String = "No cancel path saved (tap card to add)"
    override val snoozeBtn: String = "Snooze"
    override val markRenewedShortBtn: String = "Renewed"
    override val urgentFooterTitle: String = "Estimated Upcoming Total"
    override val safeEmptyTitle: String = "All Safe Today, Meow~"
    override val safeEmptySubtitle: String = "No renewals or overdue charges in the next 3 days. Your wallet is safe and sound!"

    override val statsTitle: String = "Spending Stats"
    override val statsMonthlyTitle: String = "Monthly Average (amortized)"
    override val statsYearlyTitle: String = "Yearly Total"
    override val statsYearlySubtitle: String = "Annualized active spend"
    override val statsNext30Title: String = "Next 30 Days"
    override val statsNext30Subtitle: String = "Upcoming bills in 30d"
    override val statsBreakdownTitle: String = "Category Breakdown"
    override val statsEmptyText: String = "No active subscriptions to analyze yet~"
    override val statsDonutCenterTop: String = "Monthly"
    override val statsTabForecast: String = "Forecast"
    override val statsTabPayments: String = "Payments"
    override val statsAddPaymentBtn: String = "+ Add"
    override val statsViewPaymentsLink: String = "View Ledger →"
    override val statsPaymentsThisMonthLabel: String = "This Month"
    override val statsPaymentsMonthAvgLabel: String = "Monthly Avg"
    override val statsPaymentsAllMonthsChip: String = "Full Year"
    override val statsPaymentsPrevYearDesc: String = "Previous year"
    override val statsPaymentsNextYearDesc: String = "Next year"
    override val statsPaymentsEmptyTitle: String = "No payment records yet~"
    override val statsPaymentsEmptySubtitle: String = "Marking a renewal or verifying an auto-charge logs it here automatically, or backfill past bills manually."
    override val statsPaymentsBackfillBtn: String = "+ Backfill Past Payment"
    override val statsPaymentsYearEmptyHint: String = "No payments recorded for this filter~"

    override val paymentEditorAddTitle: String = "Add Payment Record"
    override val paymentEditorEditTitle: String = "Edit Payment Record"
    override val paymentEditorSelectSubLabel: String = "Link Subscription (optional)"
    override val paymentEditorCustomModeChip: String = "Custom"
    override val paymentEditorNameLabel: String = "Item Name *"
    override val paymentEditorNamePlaceholder: String = "e.g. Netflix, Legacy Cloud Plan"
    override val paymentEditorCategoryLabel: String = "Category"
    override val paymentEditorCurrencyLabel: String = "Currency"
    override val paymentEditorAmountLabel: String = "Amount Paid *"
    override val paymentEditorAmountPlaceholder: String = "e.g. 0 or 19.90"
    override val paymentEditorDateLabel: String = "Payment Date"
    override val paymentEditorNoteLabel: String = "Note (optional)"
    override val paymentEditorNotePlaceholder: String = "e.g. Annual promo / Gift card"
    override val paymentEditorSaveAddBtn: String = "Save Payment"
    override val paymentEditorSaveEditBtn: String = "Save Changes"
    override val paymentEditorDeleteBtn: String = "Delete Record"
    override val paymentEditorDeleteDialogTitle: String = "Delete Payment Record?"
    override val paymentEditorDeleteDialogBody: String = "This only removes the payment history record and will not change the subscription's next due date."
    override val paymentEditorErrEmptyName: String = "Please enter an item name~"
    override val paymentEditorErrInvalidAmount: String = "Please enter a valid amount >= 0~"
    override val paymentEditorLockedRateHint: String = "Locked original exchange rate"

    override val urgentPendingConfirmSubtitle: String = "Already rolled over past last billing date. Tap Charged & Log to record, or Not Charged to cancel without logging."
    override val urgentCoveredDueDatePrefix: String = "Covered Due Date"
    override val urgentFooterPendingConfirmOnlyTitle: String = "Auto-Renewals to Verify"

    override val editorHistoryCardTitle: String = "Payment History"
    override val editorHistoryEmptyDesc: String = "No payment records yet. Tap \"+ Add\" to backfill past charges."
    override val editorHistoryCollapse: String = "Collapse"

    override val editorNewTitle: String = "New Subscription"
    override val editorEditTitle: String = "Edit Subscription"
    override val editorGroupBasicTitle: String = "Basic Info & Category"
    override val editorGroupBillingTitle: String = "Currency, Price & Billing Cycle"
    override val editorGroupRenewalTitle: String = "Renewal & Cancellation Notes"
    override val editorQuickActionsLabel: String = "Quick Actions"
    override val editorMarkCancelledBtn: String = "Mark Cancelled"
    override val editorMarkRenewedBtn: String = "Mark Renewed"
    override val editorNameLabel: String = "Subscription Name *"
    override val editorNamePlaceholder: String = "e.g. Netflix, iCloud+ 200GB, Club Sim"
    override val editorCategoryLabel: String = "Category"
    override val editorCustomCategoryLabel: String = "Custom or Confirmed Category"
    override val editorCurrencyLabel: String = "Billing Currency (auto-converted to CNY)"
    override val editorAmountPlaceholder: String = "e.g. 15 or 19.90"
    override val editorCycleLabel: String = "Billing Cycle"
    override val editorCustomDaysLabel: String = "Custom Interval (days) *"
    override val editorDaysSuffix: String = "days"
    override val editorStartDateTitle: String = "First Subscribed Date (auto-calculates next due)"
    override val editorStartDateDesc: String = "Pick your initial billing date to auto-calculate the next due date without mental math~"
    override val editorStartDatePickBtn: String = "Select First Subscribed Date"
    override val editorAnchorDayDesc: String = "e.g. Jan 31 anchors to 31 -> Feb 28/29 -> Mar 31 without date drift"
    override val editorAutoRenewTitle: String = "Auto-Renewal"
    override val editorAutoRenewOnDesc: String = "ON: Charges automatically — PennyCat warns you ahead of time to cancel if unwanted"
    override val editorAutoRenewOffDesc: String = "OFF: Manual renewal — stays pending after due date until you renew or cancel"
    override val editorTrialTitle: String = "Free Trial Period"
    override val editorTrialDesc: String = "Adds an extra 12:30 PM alert on the final trial day so you never forget to cancel"
    override val editorPayMethodLabel: String = "Payment Method (optional)"
    override val editorPayMethodPlaceholder: String = "e.g. Apple Pay / PayPal / WeChat Pay / Credit Card"
    override val editorCancelPathLabel: String = "Cancellation Path (shown in Urgent Report)"
    override val editorCancelPathPlaceholder: String = "e.g. Settings -> Apple Account -> Subscriptions -> Cancel"
    override val editorNoteLabel: String = "Notes (optional)"
    override val editorStatusLabel: String = "Status"
    override val editorSubmitNewBtn: String = "Save & Enable Alerts"
    override val editorSubmitEditBtn: String = "Save Changes"
    override val editorConfirmAndCalc: String = "Apply & Calculate"
    override val editorDeleteDialogTitle: String = "Delete Subscription?"
    override val editorErrEmptyName: String = "Please enter a subscription name~"
    override val editorErrInvalidPrice: String = "Please enter a valid amount (e.g. 15 or 19.9)~"
    override val editorErrInvalidCustomDays: String = "Custom interval must be an integer >= 1~"

    override val settingsTitle: String = "Settings"
    override val settingsHealthEntryTitle: String = "Alerts, Background & Badge Checkup"
    override val settingsAppearanceTitle: String = "Appearance & Accent Theme"
    override val settingsThemeModeLabel: String = "Color Mode"
    override val settingsPaletteLabel: String = "Accent Palette"
    override val settingsLanguageTitle: String = "Language / 语言"
    override val settingsReminderTitle: String = "Reminder Schedule"
    override val settingsDailyTimeTitle: String = "Daily Reminder Time"
    override val settingsDailyTimeDesc: String = "Alerts start 3 days before due date, with extra 20:00 alerts on the final day & due day (plus 12:30 for trials)"
    override val settingsDailySummaryTitle: String = "Extra Daily Summary Notification"
    override val settingsDailySummaryDesc: String = "Keep OFF so your home screen numeric badge strictly matches the exact pending count"
    override val settingsTimePickerTitle: String = "Select Daily Reminder Time"
    override val settingsRatesTitle: String = "Currencies & Live Exchange Rates"
    override val settingsBackupTitle: String = "Offline JSON Backup"
    override val settingsExportBtn: String = "Export JSON"
    override val settingsImportBtn: String = "Import JSON"
    override val settingsBackupFilePrefix: String = "PennyCat_Backup"
    override val settingsAboutDesc: String = "100% local subscription storage (network used only for public exchange rates), tailored for major Android OEMs."
    override val settingsImportDialogBody: String = "Choose how to import:\n• Merge & Append: Keep existing data and add backup records (deduplicated)\n• Overwrite All: Replace with backup contents (legacy backups without payments keep current history)"
    override val settingsImportMergeBtn: String = "Merge & Append"
    override val settingsImportOverwriteBtn: String = "Overwrite All"

    override val healthTitle: String = "Alerts & Background Checkup"
    override val healthStep1Title: String = "Notification Permission"
    override val healthStep1Desc: String = "Allow renewal reminders. Enable Heads-up / Banner and Lock-screen notifications as well."
    override val healthStep1ActionPassed: String = "Granted (View Notification Settings)"
    override val healthStep1ActionPending: String = "Grant Notification Permission"
    override val healthStep2Title: String = "Exact Alarm Permission"
    override val healthStep2Desc: String = "Required on Android 12+ so reminders fire punctually at your scheduled time and 20:00."
    override val healthStep2ActionPassed: String = "Exact Alarms Granted"
    override val healthStep2ActionPending: String = "Enable Alarms & Reminders"
    override val healthStep3Title: String = "Ignore Battery Optimization & Unrestricted"
    override val healthStep3ActionPassed: String = "Battery Optimization Ignored"
    override val healthStep3ActionPending: String = "Step 1: Ignore Battery Optimization"
    override val healthStep5Title: String = "App Icon Numeric Badge"
    override val healthStep5PrimaryBtn: String = "Open Notification & Badge Settings"
    override val healthStep5SecondaryBtn: String = "Open Urgent Alert Channel Settings"
    override val healthStep5ConfirmLabel: String = "I have enabled App Icon Badges"
    override val healthStep6ConfirmLabel: String = "I have locked PennyCat in Recents 🔒"
    override val healthSendTestBtn: String = "Send Test Alert (Verify Banner & Badge)"

    override val toastRatesFailed: String = "Could not reach rate server — using cached/reference rates~"
    override val toastMarkedRenewed: String = "Advanced to next billing cycle!"
    override val toastMarkedRenewedRecorded: String = "Renewed & logged to payment history!"
    override val toastMarkedCancelled: String = "Marked cancelled — alerts stopped~"
    override val toastSnoozed: String = "Got it, meow — snoozed for later~"
    override val toastConfirmedCharge: String = "Billing charge confirmed~"
    override val toastConfirmedChargeRecorded: String = "Charge verified & logged to payment history~"
    override val toastPaymentAdded: String = "Payment record added!"
    override val toastPaymentUpdated: String = "Payment record updated~"
    override val toastPaymentDeleted: String = "Payment record deleted (due date unchanged)"
    override val toastTestNotifSent: String = "Test alert sent! Check your home screen badge~"
    override val toastTestNotifBlocked: String = "Notifications disabled — please complete Step 1 first!"
    override val toastImportEmpty: String = "No subscription or payment records found in backup file"

    override val vaultTitle: String = "Encrypted Vault"
    override val vaultSetupTitle: String = "Enable Private Credential Vault"
    override val vaultSetupSubtitle: String = "All titles, passwords, eSIM QR photos, and documents are encrypted locally with hardware-backed AES-256-GCM and never uploaded."
    override val vaultSetupSystemReadyDesc: String = "System screen lock detected. Unlock seamlessly with your fingerprint, face, pattern, or device PIN."
    override val vaultSetupNoSystemLockDesc: String = "No device screen lock detected. We recommend setting a system screen lock first, or using a 6-digit in-app PIN."
    override val vaultSetupEnableSystemBtn: String = "Enable with Device Screen Lock"
    override val vaultSetupOpenSystemSettingsBtn: String = "Open System Security Settings"
    override val vaultSetupUseAppPinBtn: String = "Enable with 6-Digit App PIN"
    override val vaultPinDialogTitle: String = "Set 6-Digit App PIN"
    override val vaultPinInputLabel: String = "Enter 6-digit numeric PIN"
    override val vaultPinConfirmLabel: String = "Confirm 6-digit numeric PIN"
    override val vaultPinErrFormat: String = "Please enter an exact 6-digit numeric PIN."
    override val vaultPinErrMismatch: String = "The two PIN entries do not match."
    override val vaultRecoveryTitle: String = "Save Your Emergency Recovery Code"
    override val vaultRecoveryWarning: String = "If your lock hardware resets or you forget your PIN, this 24-character code is the ONLY way to recover encrypted vault data (shown once)."
    override val vaultRecoveryCopyBtn: String = "Copy Recovery Code (Auto-clears in 60s)"
    override val vaultRecoverySavedCheckbox: String = "I have written down or safely stored this recovery code"
    override val vaultRecoveryFinishBtn: String = "Finish & Enter Vault"

    override val vaultLockedTitle: String = "Private Vault Locked"
    override val vaultLockedSubtitleSystem: String = "Screenshot protection active · Verify fingerprint, face, or screen lock"
    override val vaultLockedSubtitlePin: String = "Screenshot protection active · Enter your 6-digit App PIN"
    override val vaultUnlockSystemBtn: String = "Unlock with Biometrics / Screen Lock"
    override val vaultUnlockPinBtn: String = "Unlock with PIN"
    override val vaultUseRecoveryBtn: String = "Recover with Emergency Code"
    override val vaultRecoverySheetTitle: String = "Emergency Code Recovery"
    override val vaultRecoveryInputLabel: String = "24-Character Recovery Code"
    override val vaultRecoveryInputPlaceholder: String = "PCAT-XXXX-XXXX-XXXX-XXXX-XXXX"
    override val vaultRecoverySubmitBtn: String = "Verify & Rebind Unlock"
    override val vaultWipeEntryBtn: String = "Forgot everything? Wipe & Reset Vault"
    override val vaultWipeDialogTitle: String = "Wipe & Reset Encrypted Vault"
    override val vaultWipeDialogBody: String = "This permanently shreds all encrypted memos and private attachments. Your subscription reminders and billing records remain 100% intact."
    override val vaultWipeConfirmWord: String = "RESET"
    override val vaultWipeInputLabel: String = "Type RESET in uppercase to confirm"
    override val vaultWipeConfirmBtn: String = "Permanently Wipe Vault"

    override val vaultSearchPlaceholder: String = "Search titles, tags, notes, or filenames..."
    override val vaultLockNowDesc: String = "Lock Now"
    override val vaultSecurityMenuDesc: String = "Vault Security Settings"
    override val vaultFilterAll: String = "All"
    override val vaultFilterLinkedOnly: String = "Linked"
    override val vaultSortUpdated: String = "Recently Updated"
    override val vaultSortCreated: String = "Date Stored"
    override val vaultEmptyTitle: String = "Your Vault is Empty~"
    override val vaultEmptySubtitle: String = "Tap + to store passwords, eSIM QR photos, or private PDFs with zero-gallery-leak local encryption."
    override val vaultEmptyAddBtn: String = "+ New Encrypted Memo"
    override val vaultNoMatchTitle: String = "No matching memos found~"
    override val vaultNewFabDesc: String = "New Memo"
    override val vaultTemplateSheetTitle: String = "Choose a Quick Template"
    override val vaultPinnedBadge: String = "Pinned"
    override val vaultSecretZoneBadge: String = "🔒 Local Secret · Never Sent to AI"
    override val vaultPublicZoneTitle: String = "Notes & Reference"
    override val vaultSecurityDialogTitle: String = "Vault Security & Auto-Lock"
    override val vaultRegenerateRecoveryBtn: String = "Regenerate 24-Char Recovery Code"
    override val vaultRegenerateConfirmBody: String = "Generating a new recovery code immediately invalidates your previous recovery code. Save the new code carefully."
    override val vaultSwitchToSystemLockBtn: String = "Switch to Device Screen Lock"
    override val vaultGraceTimeoutTitle: String = "Background Auto-Lock Grace Period"

    override val vaultDetailTitle: String = "Memo Details"
    override val vaultEditBtn: String = "Edit"
    override val vaultNewTitle: String = "New Encrypted Memo"
    override val vaultEditTitle: String = "Edit Encrypted Memo"
    override val vaultLinkedSubCardTitle: String = "Linked Subscription"
    override val vaultOpenSubscriptionBtn: String = "Open Subscription →"
    override val vaultUnlinkedSubLabel: String = "None (Standalone Memo)"
    override val vaultDeletedSubLabel: String = "Linked subscription was deleted"
    override val vaultGroupBasicTitle: String = "1. Title, Category & Subscription Link"
    override val vaultGroupSecretsTitle: String = "2. Secret Credentials (Black Zone · Blocked from AI)"
    override val vaultGroupContentFilesTitle: String = "3. Notes & Encrypted Files (Darkroom Camera)"
    override val vaultFieldTitleLabel: String = "Memo Title *"
    override val vaultFieldTitlePlaceholder: String = "e.g. Club Sim HK Keep-Alive / US Apple ID"
    override val vaultFieldCategoryLabel: String = "Category"
    override val vaultFieldPinTitle: String = "Pin to Top"
    override val vaultFieldTagsLabel: String = "Tags (comma-separated)"
    override val vaultFieldTagsPlaceholder: String = "e.g. eSIM, HK, Family"
    override val vaultFieldLinkSubLabel: String = "Linked Subscription"
    override val vaultSecretAddBtn: String = "+ Add Secret Field"
    override val vaultSecretGeneratePwdBtn: String = "Generate Strong"
    override val vaultSecretLabelHint: String = "Field label (e.g. Password / PUK)"
    override val vaultSecretValueHint: String = "Secret value"
    override val vaultSecretMaskLabel: String = "Mask with dots by default"
    override val vaultCopySecretBtn: String = "Copy"
    override val vaultShowSecretDesc: String = "Show value"
    override val vaultHideSecretDesc: String = "Hide value"
    override val vaultBodyLabel: String = "Notes / Instructions"
    override val vaultBodyPlaceholder: String = "Write renewal steps, support contacts, or notes (keep passwords in Secret Credentials above)"
    override val vaultAttachmentsSectionTitle: String = "Encrypted Attachments & Darkroom Photos"
    override val vaultCameraCaptureBtn: String = "Private Camera"
    override val vaultPickImageBtn: String = "Import Image"
    override val vaultPickDocumentBtn: String = "Import File"
    override val vaultAttachmentNotePlaceholder: String = "Caption (e.g. 2026 eSIM QR)"
    override val vaultAttachmentSensitiveBadge: String = "🔒 Secret File"
    override val vaultAttachmentNormalBadge: String = "Standard File"
    override val vaultGalleryDeleteHint: String = "Image encrypted into Vault! Remember to delete the original from your Gallery & Trash."
    override val vaultDeleteMemoDialogTitle: String = "Delete Encrypted Memo?"
    override val vaultDeleteMemoDialogBody: String = "This memo and its encrypted attachment blobs will be overwritten with zeros and permanently deleted."
    override val vaultDraftFallbackTitle: String = "Untitled Draft"
    override val vaultErrEmptyMemo: String = "Please enter a title, secret field, or attachment."
    override val vaultErrFileTooLarge: String = "Each attachment must be 25 MB or smaller."
    override val vaultViewerExternalDialogTitle: String = "Open Temporarily in External App?"
    override val vaultViewerExternalDialogBody: String = "This file will be decrypted to a private sandbox with read-only permission for another app, and shredded automatically once you return or lock the Vault."
    override val vaultViewerExternalOpenBtn: String = "Open Temporarily"
    override val vaultViewerExternalNoAppToast: String = "No installed app can open this file type."

    override val editorLinkedVaultTitle: String = "4. Linked Private Memos (Vault)"
    override val editorLinkedVaultEmptyDesc: String = "No private memos linked yet. Store passwords, eSIM QR codes, or invoices for this subscription."
    override val editorLinkedVaultViewBtn: String = "View Linked Memos"
    override val editorLinkedVaultAddBtn: String = "+ Add Linked Memo"

    override val settingsVaultSectionTitle: String = "Private Vault Security"
    override val settingsVaultGraceDesc: String = "Screen-off always locks instantly; backgrounding locks after this grace window for pasting passwords"
    override val settingsScmBackupTitle: String = "Full Encrypted Migration Backup (.scm)"
    override val settingsScmBackupDesc: String = "Bundle all subscriptions, encrypted memos, and attachment blobs with streaming AES-256-GCM encryption protected by your passphrase."
    override val settingsScmExportBtn: String = "Export .scm Backup"
    override val settingsScmImportBtn: String = "Import .scm Backup"
    override val settingsScmFilePrefix: String = "pennycat_vault_backup"
    override val settingsScmPassphraseExportTitle: String = "Set .scm Backup Passphrase"
    override val settingsScmPassphraseImportTitle: String = "Enter .scm Backup Passphrase"
    override val settingsScmPassphraseLabel: String = "Passphrase (min 8 chars)"
    override val settingsScmPassphraseConfirmLabel: String = "Confirm passphrase"
    override val settingsScmPassphraseHint: String = "Keep this passphrase safe — forgotten passphrases cannot decrypt the .scm archive."
    override val settingsScmErrShortPass: String = "Passphrase must be at least 8 characters."
    override val settingsScmErrMismatch: String = "Passphrases do not match."
    override val settingsScmNeedUnlockHint: String = "Please unlock your Vault in the Vault tab first before exporting or importing a .scm backup."
    override val settingsScmNeedInitHint: String = "Please initialize your Vault in the Vault tab first before restoring a .scm backup."
    override val settingsJsonBackupSubtitle: String = "Subscriptions-Only JSON Backup (excludes Vault)"

    override val toastCopiedSensitive60s: String = "Copied securely — clipboard auto-clears in 60s."
    override val toastVaultLocked: String = "Vault locked & memory key zeroed."
    override val toastVaultUnlocked: String = "Vault unlocked~"
    override val toastVaultResetDone: String = "Vault wiped & reset. Subscriptions kept intact."
    override val toastRecoverySuccess: String = "Recovery verified & unlock method rebound!"
    override val toastAuthFailed: String = "Authentication cancelled or failed."
    override val toastRecoveryInvalid: String = "Invalid recovery code or verification failed."
    override val toastScmExportSuccess: String = "Full encrypted .scm backup exported!"

    override fun categoryLabel(rawCategory: String): String {
        val normalized = Subscription.normalizeCategory(rawCategory)
        return Subscription.PRESET_ENGLISH_LABELS[normalized] ?: normalized
    }

    override fun cycleLabel(cycleType: CycleType, customDays: Int?): String = when (cycleType) {
        CycleType.MONTHLY -> "Monthly"
        CycleType.QUARTERLY -> "Quarterly"
        CycleType.YEARLY -> "Yearly"
        CycleType.CUSTOM_DAYS -> "Every ${customDays ?: 30}d"
    }

    override fun cycleTypeOptionLabel(cycleType: CycleType): String = when (cycleType) {
        CycleType.MONTHLY -> "Monthly"
        CycleType.QUARTERLY -> "Quarterly"
        CycleType.YEARLY -> "Yearly"
        CycleType.CUSTOM_DAYS -> "Custom Days"
    }

    override fun statusLabel(status: SubscriptionStatus): String = when (status) {
        SubscriptionStatus.ACTIVE -> "Active"
        SubscriptionStatus.CANCELLED -> "Cancelled"
        SubscriptionStatus.PAUSED -> "Paused"
    }

    override fun themeModeOptionLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }

    override fun themePaletteOptionLabel(palette: ThemePalette): String = when (palette) {
        ThemePalette.SLATE_INDIGO -> "Slate Indigo"
        ThemePalette.LUCKY_AMBER -> "Lucky Amber"
        ThemePalette.MINT_SAGE -> "Mint Sage"
    }

    override fun appLanguageOptionLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.SYSTEM -> "System"
        AppLanguage.ZH -> "简体中文"
        AppLanguage.EN -> "English"
    }

    override fun localizeRateSource(rawSource: String): String {
        val s = rawSource.trim()
        return when {
            s.contains("ExchangeRate-API", ignoreCase = true) -> "ExchangeRate-API Live"
            s.contains("备用") || s.contains("Mirror", ignoreCase = true) -> "Currency-API Mirror"
            s.contains("Currency-API", ignoreCase = true) -> "Currency-API Live"
            s.contains("缓存") || s.contains("Cached", ignoreCase = true) -> "Cached Live Rates"
            else -> "Built-in Reference"
        }
    }

    override fun formatDaysCountdown(days: Long, autoRenew: Boolean): String = when {
        days < 0L -> "${-days}d overdue"
        days == 0L -> if (autoRenew) "Charges today" else "Due today"
        days == 1L -> if (autoRenew) "Charges tomorrow" else "Due tomorrow"
        days == 2L -> "In 2 days"
        days == 3L -> "In 3 days"
        else -> "In $days days"
    }

    override fun homeHeroActiveValue(count: Int): String =
        if (count == 1) "1 item" else "$count items"
    override fun homeUrgentPeekTitle(count: Int): String =
        if (count == 1) "1 subscription due within 3 days!" else "$count subscriptions due within 3 days!"
    override fun homeUrgentPeekSubtitle(totalYuan: String): String =
        "Est. ¥$totalYuan · Tap to open Urgent Report →"
    override fun filterActive(count: Int): String = "Active ($count)"
    override fun filterAll(count: Int): String = "All ($count)"
    override fun filterInactive(count: Int): String = "Inactive ($count)"
    override fun categoryActiveBanner(catLabel: String, count: Int): String = "Category: $catLabel ($count)"
    override fun allCategoriesChip(count: Int): String = "All ($count)"
    override fun emptyCategoryTitle(catLabel: String): String = "No subscriptions under \"$catLabel\" yet~"

    private val englishMonthsShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val englishMonthsLong = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    override fun urgentPeekBannerTitle(count: Int): String =
        if (count == 1) "Heads up! 1 subscription due soon or overdue" else "Heads up! $count subscriptions due soon or overdue"
    override fun urgentSectionDueTitle(count: Int): String = "Due Soon / Overdue ($count)"
    override fun urgentSectionPendingConfirmTitle(count: Int): String = "Verify Auto-Renewals ($count)"
    override fun snoozedUntilBadge(timeStr: String): String = "Snoozed: $timeStr"
    override fun urgentFooterCount(count: Int): String =
        if (count == 1) "1 pending subscription" else "$count pending subscriptions"
    override fun urgentFooterPendingConfirmCount(count: Int): String =
        if (count == 1) "1 item to verify" else "$count items to verify"
    override fun urgentHistoricalSpendLine(count: Int, totalYuan: String): String =
        if (count == 1) "Paid to date: 1 payment · ¥$totalYuan"
        else "Paid to date: $count payments · ¥$totalYuan"

    override fun statsMonthlySubtitle(activeCount: Int): String =
        "$activeCount active · Foreign currencies converted to CNY"
    override fun statsPerMonthSuffix(yuan: String, percent: String): String = "¥$yuan/mo · $percent"
    override fun statsYtdStripText(year: Int, totalYuan: String, count: Int): String =
        "$year paid YTD: ¥$totalYuan · " + if (count == 1) "1 record" else "$count records"
    override fun statsPaymentsYearTitle(year: Int): String = "$year"
    override fun statsPaymentsYearHeroLabel(year: Int): String = "$year Total Paid"
    override fun statsPaymentsCountLabel(count: Int): String =
        if (count == 1) "1 record" else "$count records"
    override fun statsPaymentsMonthLabel(month: Int): String =
        englishMonthsShort.getOrElse(month - 1) { month.toString() }
    override fun statsPaymentsMonthGroupTitle(year: Int, month: Int): String =
        "${englishMonthsLong.getOrElse(month - 1) { month.toString() }} $year"
    override fun statsPaymentsFilteredMonthBadge(year: Int, month: Int): String =
        "Filtered: ${englishMonthsShort.getOrElse(month - 1) { month.toString() }} $year (tap bar to clear)"
    override fun paymentSourceLabel(source: PaymentRecordSource): String = when (source) {
        PaymentRecordSource.MANUAL_RENEW -> "Renewed"
        PaymentRecordSource.AUTO_CONFIRM -> "Verified"
        PaymentRecordSource.MANUAL_ENTRY -> "Manual"
    }
    override fun paymentEditorDateBtn(dateStr: String): String = "Paid on: $dateStr (tap to change)"
    override fun editorHistorySummary(count: Int, totalYuan: String): String =
        if (count == 1) "1 payment logged · ¥$totalYuan total"
        else "$count payments logged · ¥$totalYuan total"
    override fun editorHistoryShowAll(count: Int): String = "Show All ($count)"

    override fun editorAmountLabel(currencyName: String, code: String): String =
        "Amount ($currencyName $code) *"
    override fun editorLiveRateHint(code: String, unitRate: String, localizedSource: String): String =
        "Rate: 1 $code ≈ ¥$unitRate ($localizedSource)"
    override fun editorStartDateSelected(dateStr: String): String =
        "Started: $dateStr (tap to change)"
    override fun editorStartDateAutoCalcHint(cycleLabel: String, cycleCount: Int, dueStr: String): String =
        "✨ Auto-calculated cycle #$cycleCount ($cycleLabel): $dueStr"
    override fun editorTrialEndDateBtn(dateStr: String): String =
        "Free Trial Ends: $dateStr (tap to edit)"
    override fun editorNextDueDateBtn(dateStr: String): String =
        "Next Due Date: $dateStr (tap to adjust)"
    override fun editorAnchorDayTitle(day: Int): String = "Anti-Drift Anchor Day: Day $day"
    override fun editorDeleteDialogBody(name: String): String =
        "Deleting \"$name\" cannot be undone and its reminders will be cancelled immediately."

    override fun settingsHealthEntrySubtitle(deviceSummary: String, brandName: String): String =
        "$deviceSummary ($brandName) · Tap to diagnose & open settings"
    override fun settingsRatesUpdated(sourceLabel: String, timeStr: String): String =
        "$sourceLabel · Updated $timeStr"
    override fun settingsRatesOffline(sourceLabel: String): String =
        "$sourceLabel · Connect to refresh live rates"
    override fun settingsBackupDesc(subCount: Int, paymentCount: Int): String =
        "Export or import standard JSON backups locally via system file picker ($subCount subscription(s), $paymentCount payment record(s))."
    override fun settingsAboutTitle(versionName: String): String = "PennyCat v$versionName · Universal Android"
    override fun settingsImportDialogTitle(subCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "Found $subCount Subscription(s) + $paymentCount Payment(s)"
        else "Found $subCount Backup Record(s)"
    override fun healthProgressTitle(passed: Int, total: Int): String = "Checkup Progress: $passed / $total Completed"

    override fun toastRatesUpdated(hkd: String, usd: String): String =
        "Live rates updated! (1 HKD≈¥$hkd, 1 USD≈¥$usd)"
    override fun toastSaved(name: String): String = "Saved \"$name\"~"
    override fun toastDeleted(name: String): String = "Deleted \"$name\""
    override fun toastReactivated(name: String): String = "Reactivated \"$name\"~"
    override fun toastReminderTimeUpdated(timeStr: String): String = "Daily reminder time set to $timeStr~"
    override fun toastImported(subCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "Imported $subCount subscription(s) & $paymentCount payment(s)!"
        else "Imported $subCount subscription(s)!"
    override fun toastExportSuccess(subCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "Exported $subCount subscription(s) & $paymentCount payment(s) to JSON!"
        else "Exported $subCount subscription(s) to JSON!"
    override fun toastExportFailed(reason: String): String = "Export failed: $reason"
    override fun toastImportFailed(reason: String): String = "Failed to parse backup: $reason"

    override fun memoCategoryLabel(category: MemoCategory): String = when (category) {
        MemoCategory.ACCOUNT -> "Accounts"
        MemoCategory.SIM -> "SIM & Telecom"
        MemoCategory.DOCUMENT -> "Documents"
        MemoCategory.FINANCE -> "Billing"
        MemoCategory.OTHER -> "Other"
    }

    override fun memoTemplateTitle(template: MemoTemplate): String = when (template) {
        MemoTemplate.BLANK -> "Blank Memo"
        MemoTemplate.ACCOUNT -> "Account & Password"
        MemoTemplate.SIM -> "SIM / Number Keep-Alive"
        MemoTemplate.DOCUMENT -> "Encrypted Document / Proof"
    }

    override fun memoTemplateSubtitle(template: MemoTemplate): String = when (template) {
        MemoTemplate.BLANK -> "Clean slate for custom secret fields, darkroom photos, or files"
        MemoTemplate.ACCOUNT -> "Pre-filled with Username, Password, and 2FA Backup Code fields"
        MemoTemplate.SIM -> "Pre-filled with Phone Number, PIN/PUK, and eSIM QR note slots"
        MemoTemplate.DOCUMENT -> "Ideal for encrypted PDF invoices, contracts, and license keys"
    }

    override fun vaultGraceOptionLabel(seconds: Int): String = when (seconds) {
        0 -> "Immediate"
        60 -> "1 min"
        300 -> "5 min"
        else -> "${seconds}s"
    }

    override fun vaultSecretCountBadge(count: Int): String =
        if (count == 1) "🔑 1 secret" else "🔑 $count secrets"
    override fun vaultImageCountBadge(count: Int): String =
        if (count == 1) "🖼 1 photo" else "🖼 $count photos"
    override fun vaultDocCountBadge(count: Int): String =
        if (count == 1) "📄 1 file" else "📄 $count files"
    override fun vaultTimestampLine(createdStr: String, updatedStr: String): String =
        "Stored $createdStr · Updated $updatedStr"
    override fun vaultAttachmentMetaLine(sizeStr: String, addedAtStr: String): String =
        "$sizeStr · Stored $addedAtStr"
    override fun vaultPinLockoutMessage(seconds: Int): String =
        "Too many failed PIN attempts. Wait ${seconds}s or use your Recovery Code."
    override fun vaultViewerPdfPageIndicator(page: Int, total: Int): String = "Page $page of $total"
    override fun editorLinkedVaultCountDesc(count: Int): String =
        if (count == 1) "🔒 1 encrypted memo linked (titles hidden while locked)"
        else "🔒 $count encrypted memos linked (titles hidden while locked)"
    override fun settingsScmImportModeTitle(subCount: Int, memoCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "Verified: $subCount subscription(s), $paymentCount payment(s) & $memoCount memo(s)"
        else "Verified: $subCount subscription(s) + $memoCount encrypted memo(s)"
    override fun toastScmImportSuccess(subCount: Int, memoCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "Restored $subCount subscription(s), $paymentCount payment(s) & $memoCount memo(s)!"
        else "Restored $subCount subscription(s) & $memoCount encrypted memo(s)!"
    override fun toastScmFailed(reason: String): String = "Encrypted backup error: $reason"
}

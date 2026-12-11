package com.shoucaimiao.app.ui.i18n

import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.CycleType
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
    override val confirmChargedBtn: String = "Confirmed"
    override val actuallyCancelledBtn: String = "Was Cancelled"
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
    override val settingsImportDialogBody: String = "Choose how to import:\n• Merge & Append: Keep current subscriptions and add imported ones\n• Overwrite All: Replace all existing records with this backup"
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
    override val toastMarkedCancelled: String = "Marked cancelled — alerts stopped~"
    override val toastSnoozed: String = "Got it, meow — snoozed for later~"
    override val toastConfirmedCharge: String = "Billing charge confirmed~"
    override val toastTestNotifSent: String = "Test alert sent! Check your home screen badge~"
    override val toastTestNotifBlocked: String = "Notifications disabled — please complete Step 1 first!"
    override val toastImportEmpty: String = "No subscription records found in backup file"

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

    override fun urgentPeekBannerTitle(count: Int): String =
        if (count == 1) "Heads up! 1 subscription due soon or overdue" else "Heads up! $count subscriptions due soon or overdue"
    override fun snoozedUntilBadge(timeStr: String): String = "Snoozed: $timeStr"
    override fun urgentFooterCount(count: Int): String =
        if (count == 1) "1 pending subscription" else "$count pending subscriptions"

    override fun statsMonthlySubtitle(activeCount: Int): String =
        "$activeCount active · Foreign currencies converted to CNY"
    override fun statsPerMonthSuffix(yuan: String, percent: String): String = "¥$yuan/mo · $percent"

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
    override fun settingsBackupDesc(count: Int): String =
        "Export or import standard JSON backups locally via system file picker ($count record(s) saved)."
    override fun settingsAboutTitle(versionName: String): String = "PennyCat v$versionName · Universal Android"
    override fun settingsImportDialogTitle(count: Int): String = "Found $count Backup Record(s)"
    override fun healthProgressTitle(passed: Int, total: Int): String = "Checkup Progress: $passed / $total Completed"

    override fun toastRatesUpdated(hkd: String, usd: String): String =
        "Live rates updated! (1 HKD≈¥$hkd, 1 USD≈¥$usd)"
    override fun toastSaved(name: String): String = "Saved \"$name\"~"
    override fun toastDeleted(name: String): String = "Deleted \"$name\""
    override fun toastReactivated(name: String): String = "Reactivated \"$name\"~"
    override fun toastReminderTimeUpdated(timeStr: String): String = "Daily reminder time set to $timeStr~"
    override fun toastImported(count: Int): String = "Imported $count subscription(s)!"
    override fun toastExportSuccess(count: Int): String = "Exported $count subscription(s) to JSON!"
    override fun toastExportFailed(reason: String): String = "Export failed: $reason"
    override fun toastImportFailed(reason: String): String = "Failed to parse backup: $reason"
}

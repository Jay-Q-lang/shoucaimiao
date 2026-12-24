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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

class AppStringsTest {

    private val cjkRegex = Regex("[\\u4e00-\\u9fff]")

    @Test
    fun `appStringsFor returns ZhStrings for ZH and EnStrings for EN`() {
        assertEquals("守财喵", appStringsFor(ResolvedLanguage.ZH).appName)
        assertEquals("PennyCat", appStringsFor(ResolvedLanguage.EN).appName)
    }

    @Test
    fun `EnStrings categoryLabel and Subscription normalizeCategory round-trip all 10 preset categories`() {
        for (canonical in Subscription.DEFAULT_CATEGORIES) {
            val enLabel = EnStrings.categoryLabel(canonical)
            assertFalse("Preset $canonical leaked CJK in English: $enLabel", cjkRegex.containsMatchIn(enLabel))
            assertEquals(canonical, Subscription.normalizeCategory(enLabel))
            assertEquals(canonical, ZhStrings.categoryLabel(enLabel))
        }
        assertEquals("Pet Food", EnStrings.categoryLabel("Pet Food"))
    }

    @Test
    fun `localizeRateSource converts legacy cached Chinese rate sources cleanly in English mode`() {
        val legacySources = listOf(
            "ExchangeRate-API 实时汇率",
            "Currency-API 实时汇率",
            "Currency-API 备用节点",
            "缓存实时汇率",
            "内置参考汇率",
            ""
        )
        for (raw in legacySources) {
            val en = EnStrings.localizeRateSource(raw)
            val zh = ZhStrings.localizeRateSource(raw)
            assertFalse("Rate source '$raw' leaked CJK in English: $en", cjkRegex.containsMatchIn(en))
            assertTrue("Rate source '$raw' should contain Chinese in ZH: $zh", cjkRegex.containsMatchIn(zh))
        }
    }

    @Test
    fun `EnStrings has zero Chinese characters across all String getters and formatting methods`() {
        // 1. Check every zero-arg String getter on EnStrings via reflection
        for (method in EnStrings::class.java.methods) {
            if (Modifier.isStatic(method.modifiers)) continue
            if (method.parameterCount == 0 && method.returnType == String::class.java && method.name != "toString") {
                // Intentional bilingual header "Language / 语言" is exempt only if named settingsLanguageTitle
                if (method.name == "getSettingsLanguageTitle") continue
                val value = method.invoke(EnStrings) as String
                assertFalse(
                    "EnStrings.${method.name} leaked CJK: $value",
                    cjkRegex.containsMatchIn(value)
                )
            }
        }

        // 2. Check parameterized formatting functions on EnStrings
        val samples = buildList {
            for (cycle in CycleType.entries) {
                add(EnStrings.cycleLabel(cycle, 45))
                add(EnStrings.cycleTypeOptionLabel(cycle))
            }
            for (st in SubscriptionStatus.entries) add(EnStrings.statusLabel(st))
            for (tm in ThemeMode.entries) add(EnStrings.themeModeOptionLabel(tm))
            for (tp in ThemePalette.entries) add(EnStrings.themePaletteOptionLabel(tp))
            add(EnStrings.appLanguageOptionLabel(AppLanguage.SYSTEM))
            add(EnStrings.appLanguageOptionLabel(AppLanguage.EN))
            for (d in listOf(-3L, 0L, 1L, 2L, 3L, 12L)) {
                add(EnStrings.formatDaysCountdown(d, true))
                add(EnStrings.formatDaysCountdown(d, false))
            }
            add(EnStrings.homeHeroActiveValue(5))
            add(EnStrings.homeUrgentPeekTitle(2))
            add(EnStrings.homeUrgentPeekSubtitle("39.90"))
            add(EnStrings.filterActive(4))
            add(EnStrings.filterAll(6))
            add(EnStrings.filterInactive(2))
            add(EnStrings.categoryActiveBanner("Entertainment", 2))
            add(EnStrings.allCategoriesChip(6))
            add(EnStrings.emptyCategoryTitle("Entertainment"))
            add(EnStrings.urgentPeekBannerTitle(2))
            add(EnStrings.snoozedUntilBadge("06-10 20:00"))
            add(EnStrings.urgentFooterCount(2))
            add(EnStrings.statsMonthlySubtitle(5))
            add(EnStrings.statsPerMonthSuffix("25.00", "40.0%"))
            add(EnStrings.editorAmountLabel("Hong Kong Dollar", "HKD"))
            add(EnStrings.editorLiveRateHint("HKD", "0.93", EnStrings.localizeRateSource("内置参考汇率")))
            add(EnStrings.editorStartDateSelected("2026-01-31"))
            add(EnStrings.editorStartDateAutoCalcHint("Monthly", 6, "2026-06-30"))
            add(EnStrings.editorTrialEndDateBtn("2026-06-17"))
            add(EnStrings.editorNextDueDateBtn("2026-07-10"))
            add(EnStrings.editorAnchorDayTitle(31))
            add(EnStrings.editorDeleteDialogBody("Netflix"))
            add(EnStrings.settingsHealthEntrySubtitle("Pixel 9 · Android 15", "Standard Android Device"))
            add(EnStrings.settingsRatesUpdated(EnStrings.localizeRateSource("ExchangeRate-API 实时汇率"), "2026-06-10 09:00"))
            add(EnStrings.settingsRatesOffline(EnStrings.localizeRateSource("内置参考汇率")))
            add(EnStrings.settingsBackupDesc(8, 12))
            add(EnStrings.settingsAboutTitle("0.1.3"))
            add(EnStrings.settingsImportDialogTitle(8, 12))
            add(EnStrings.settingsImportDialogTitle(8, 0))
            add(EnStrings.healthProgressTitle(5, 6))
            add(EnStrings.toastRatesUpdated("0.9300", "7.2500"))
            add(EnStrings.toastSaved("Netflix"))
            add(EnStrings.toastDeleted("Netflix"))
            add(EnStrings.toastReactivated("Netflix"))
            add(EnStrings.toastReminderTimeUpdated("09:00"))
            add(EnStrings.toastImported(8, 12))
            add(EnStrings.toastImported(8, 0))
            add(EnStrings.toastExportSuccess(8, 12))
            add(EnStrings.toastExportSuccess(8, 0))
            add(EnStrings.toastExportFailed("IO error"))
            add(EnStrings.toastImportFailed("Bad JSON"))
            add(EnStrings.navVault)
            for (mc in MemoCategory.entries) add(EnStrings.memoCategoryLabel(mc))
            for (mt in MemoTemplate.entries) {
                add(EnStrings.memoTemplateTitle(mt))
                add(EnStrings.memoTemplateSubtitle(mt))
            }
            for (sec in listOf(0, 60, 300)) add(EnStrings.vaultGraceOptionLabel(sec))
            add(EnStrings.vaultSecretCountBadge(2))
            add(EnStrings.vaultImageCountBadge(3))
            add(EnStrings.vaultDocCountBadge(1))
            add(EnStrings.vaultTimestampLine("2026-12-13", "2026-12-14 09:00"))
            add(EnStrings.vaultAttachmentMetaLine("342 KB", "2026-12-13 20:15"))
            add(EnStrings.vaultPinLockoutMessage(28))
            add(EnStrings.vaultViewerPdfPageIndicator(1, 5))
            add(EnStrings.editorLinkedVaultCountDesc(2))
            add(EnStrings.settingsScmImportModeTitle(6, 4, 12))
            add(EnStrings.settingsScmImportModeTitle(6, 4, 0))
            add(EnStrings.toastScmImportSuccess(6, 4, 12))
            add(EnStrings.toastScmImportSuccess(6, 4, 0))
            add(EnStrings.toastScmFailed("Bad passphrase"))

            // Task 5: payment stats, ledger editor sheet, history card, pendingConfirm alerts
            add(EnStrings.statsTabForecast)
            add(EnStrings.statsTabPayments)
            add(EnStrings.statsAddPaymentBtn)
            add(EnStrings.statsViewPaymentsLink)
            add(EnStrings.statsYtdStripText(2026, "1280.00", 14))
            add(EnStrings.statsPaymentsYearTitle(2026))
            add(EnStrings.statsPaymentsYearHeroLabel(2026))
            add(EnStrings.statsPaymentsThisMonthLabel)
            add(EnStrings.statsPaymentsMonthAvgLabel)
            add(EnStrings.statsPaymentsCountLabel(1))
            add(EnStrings.statsPaymentsCountLabel(14))
            add(EnStrings.statsPaymentsAllMonthsChip)
            add(EnStrings.statsPaymentsPrevYearDesc)
            add(EnStrings.statsPaymentsNextYearDesc)
            add(EnStrings.statsPaymentsEmptyTitle)
            add(EnStrings.statsPaymentsEmptySubtitle)
            add(EnStrings.statsPaymentsBackfillBtn)
            add(EnStrings.statsPaymentsYearEmptyHint)
            for (m in 1..12) {
                add(EnStrings.statsPaymentsMonthLabel(m))
                add(EnStrings.statsPaymentsMonthGroupTitle(2026, m))
                add(EnStrings.statsPaymentsFilteredMonthBadge(2026, m))
            }
            for (src in PaymentRecordSource.entries) {
                add(EnStrings.paymentSourceLabel(src))
            }
            add(EnStrings.paymentEditorAddTitle)
            add(EnStrings.paymentEditorEditTitle)
            add(EnStrings.paymentEditorSelectSubLabel)
            add(EnStrings.paymentEditorCustomModeChip)
            add(EnStrings.paymentEditorNameLabel)
            add(EnStrings.paymentEditorNamePlaceholder)
            add(EnStrings.paymentEditorCategoryLabel)
            add(EnStrings.paymentEditorCurrencyLabel)
            add(EnStrings.paymentEditorAmountLabel)
            add(EnStrings.paymentEditorAmountPlaceholder)
            add(EnStrings.paymentEditorDateLabel)
            add(EnStrings.paymentEditorDateBtn("2026-12-24"))
            add(EnStrings.paymentEditorNoteLabel)
            add(EnStrings.paymentEditorNotePlaceholder)
            add(EnStrings.paymentEditorSaveAddBtn)
            add(EnStrings.paymentEditorSaveEditBtn)
            add(EnStrings.paymentEditorDeleteBtn)
            add(EnStrings.paymentEditorDeleteDialogTitle)
            add(EnStrings.paymentEditorDeleteDialogBody)
            add(EnStrings.paymentEditorErrEmptyName)
            add(EnStrings.paymentEditorErrInvalidAmount)
            add(EnStrings.paymentEditorLockedRateHint)
            add(EnStrings.urgentSectionDueTitle(2))
            add(EnStrings.urgentSectionPendingConfirmTitle(1))
            add(EnStrings.urgentPendingConfirmSubtitle)
            add(EnStrings.urgentCoveredDueDatePrefix)
            add(EnStrings.urgentFooterPendingConfirmOnlyTitle)
            add(EnStrings.urgentFooterPendingConfirmCount(1))
            add(EnStrings.urgentFooterPendingConfirmCount(3))
            add(EnStrings.urgentHistoricalSpendLine(1, "19.90"))
            add(EnStrings.urgentHistoricalSpendLine(5, "99.50"))
            add(EnStrings.editorHistoryCardTitle)
            add(EnStrings.editorHistoryEmptyDesc)
            add(EnStrings.editorHistorySummary(1, "19.90"))
            add(EnStrings.editorHistorySummary(4, "79.60"))
            add(EnStrings.editorHistoryShowAll(7))
            add(EnStrings.editorHistoryCollapse)
            add(EnStrings.toastMarkedRenewedRecorded)
            add(EnStrings.toastConfirmedChargeRecorded)
            add(EnStrings.toastPaymentAdded)
            add(EnStrings.toastPaymentUpdated)
            add(EnStrings.toastPaymentDeleted)
        }

        for (sample in samples) {
            assertFalse("Parameterized EnStrings output leaked CJK: $sample", cjkRegex.containsMatchIn(sample))
            assertTrue("Parameterized EnStrings output was blank", sample.isNotBlank())
        }
    }

    @Test
    fun `ZhStrings and EnStrings provide non-blank Task 5 payment and pendingConfirm strings`() {
        val zhSamples = listOf(
            ZhStrings.statsTabForecast,
            ZhStrings.statsTabPayments,
            ZhStrings.statsAddPaymentBtn,
            ZhStrings.statsViewPaymentsLink,
            ZhStrings.statsYtdStripText(2026, "1280.00", 14),
            ZhStrings.statsPaymentsYearTitle(2026),
            ZhStrings.statsPaymentsYearHeroLabel(2026),
            ZhStrings.statsPaymentsThisMonthLabel,
            ZhStrings.statsPaymentsMonthAvgLabel,
            ZhStrings.statsPaymentsCountLabel(14),
            ZhStrings.statsPaymentsEmptyTitle,
            ZhStrings.statsPaymentsEmptySubtitle,
            ZhStrings.statsPaymentsBackfillBtn,
            ZhStrings.statsPaymentsYearEmptyHint,
            ZhStrings.statsPaymentsMonthLabel(12),
            ZhStrings.statsPaymentsMonthGroupTitle(2026, 12),
            ZhStrings.statsPaymentsFilteredMonthBadge(2026, 12),
            ZhStrings.paymentSourceLabel(PaymentRecordSource.MANUAL_RENEW),
            ZhStrings.paymentSourceLabel(PaymentRecordSource.AUTO_CONFIRM),
            ZhStrings.paymentSourceLabel(PaymentRecordSource.MANUAL_ENTRY),
            ZhStrings.paymentEditorAddTitle,
            ZhStrings.paymentEditorEditTitle,
            ZhStrings.paymentEditorSelectSubLabel,
            ZhStrings.paymentEditorCustomModeChip,
            ZhStrings.paymentEditorDateBtn("2026-12-24"),
            ZhStrings.paymentEditorDeleteBtn,
            ZhStrings.paymentEditorDeleteDialogTitle,
            ZhStrings.paymentEditorDeleteDialogBody,
            ZhStrings.paymentEditorErrEmptyName,
            ZhStrings.paymentEditorErrInvalidAmount,
            ZhStrings.paymentEditorLockedRateHint,
            ZhStrings.confirmChargedBtn,
            ZhStrings.actuallyCancelledBtn,
            ZhStrings.urgentSectionDueTitle(2),
            ZhStrings.urgentSectionPendingConfirmTitle(1),
            ZhStrings.urgentPendingConfirmSubtitle,
            ZhStrings.urgentCoveredDueDatePrefix,
            ZhStrings.urgentFooterPendingConfirmOnlyTitle,
            ZhStrings.urgentFooterPendingConfirmCount(2),
            ZhStrings.urgentHistoricalSpendLine(3, "59.70"),
            ZhStrings.editorHistoryCardTitle,
            ZhStrings.editorHistoryEmptyDesc,
            ZhStrings.editorHistorySummary(3, "59.70"),
            ZhStrings.editorHistoryShowAll(5),
            ZhStrings.editorHistoryCollapse,
            ZhStrings.toastMarkedRenewedRecorded,
            ZhStrings.toastConfirmedChargeRecorded,
            ZhStrings.toastPaymentAdded,
            ZhStrings.toastPaymentUpdated,
            ZhStrings.toastPaymentDeleted,
            ZhStrings.settingsBackupDesc(5, 12),
            ZhStrings.settingsImportDialogTitle(5, 12),
            ZhStrings.toastImported(5, 12),
            ZhStrings.toastExportSuccess(5, 12),
            ZhStrings.settingsScmImportModeTitle(5, 3, 12),
            ZhStrings.toastScmImportSuccess(5, 3, 12)
        )
        for (sample in zhSamples) {
            assertTrue("ZhStrings sample was blank", sample.isNotBlank())
        }
        assertEquals("已扣款记账", ZhStrings.confirmChargedBtn)
        assertEquals("未扣/已取消", ZhStrings.actuallyCancelledBtn)
        assertEquals("续费", ZhStrings.paymentSourceLabel(PaymentRecordSource.MANUAL_RENEW))
        assertEquals("核对", ZhStrings.paymentSourceLabel(PaymentRecordSource.AUTO_CONFIRM))
        assertEquals("补记", ZhStrings.paymentSourceLabel(PaymentRecordSource.MANUAL_ENTRY))
        assertTrue(ZhStrings.settingsImportDialogTitle(0, 5).contains("5"))
        assertTrue(ZhStrings.toastImported(0, 5).contains("5"))
        assertTrue(ZhStrings.toastScmImportSuccess(2, 1, 7).contains("7"))
    }
}

package com.shoucaimiao.app.ui.i18n

import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus

object ZhStrings : AppStrings {
    override val language: ResolvedLanguage = ResolvedLanguage.ZH
    override val appName: String = "守财喵"

    override val back: String = "返回"
    override val save: String = "保存"
    override val cancel: String = "取消"
    override val confirm: String = "确定"
    override val delete: String = "删除"
    override val clear: String = "清除"
    override val resetAll: String = "重置全部"
    override val refreshingText: String = "刷新中..."
    override val refreshRatesBtn: String = "刷新汇率"

    override val navHome: String = "首页"
    override val navUrgent: String = "紧急报告"
    override val navStats: String = "统计"
    override val navSettings: String = "设置"

    override val homeAddSubscription: String = "新增订阅"
    override val homeHeroMonthlyLabel: String = "月均支出"
    override val homeHeroActiveLabel: String = "生效中订阅"
    override val homeHeroNext30Label: String = "未来 30 天预计"
    override val categoryButtonDefault: String = "分类"
    override val showAllCategories: String = "显示全部分类"
    override val categoryDrawerTitle: String = "按订阅分类筛选"
    override val autoRenewBadge: String = "自动续费"
    override val manualRenewBadge: String = "手动续费"
    override val freeTrialBadge: String = "免费试用"
    override val pendingConfirmBadge: String = "待确认扣款"
    override val trialEndsPrefix: String = "试用截止"
    override val nextDuePrefix: String = "下次扣款"
    override val pendingConfirmPrompt: String = "已过上期扣款日并自动顺延，请核对是否已真实扣款喵："
    override val confirmChargedBtn: String = "确认已扣款"
    override val actuallyCancelledBtn: String = "其实已取消"
    override val markCancelledShortBtn: String = "已取消"
    override val markRenewedAdvanceBtn: String = "已续费（顺延下期）"
    override val reactivateBtn: String = "重新启用"
    override val emptyInactiveTitle: String = "还没有已取消或暂停的订阅喵～"
    override val emptyLedgerTitle: String = "还没有记录任何订阅喵～"
    override val emptyLedgerSubtitle: String = "把会员、手机号保号、AI 或云服务记进来，到期前 3 天本喵准时提醒主人！"
    override val emptyAddChip: String = "+ 记一笔订阅"

    override val urgentTitle: String = "紧急报告"
    override val urgentPeekBannerSubtitle: String = "不想继续付费请按下方取消路径退订，处理后通知角标自动消除喵"
    override val dueDatePrefix: String = "到期/扣款日"
    override val cancelPathTitle: String = "取消路径"
    override val cancelPathEmpty: String = "暂未记录取消路径（点击卡片可补充）"
    override val snoozeBtn: String = "稍后提醒"
    override val markRenewedShortBtn: String = "已续费"
    override val urgentFooterTitle: String = "近期合计将扣款总额"
    override val safeEmptyTitle: String = "今天很安全喵～"
    override val safeEmptySubtitle: String = "未来 3 天内没有任何待扣款或逾期未处理的订阅，主人的小金库守住啦！"

    override val statsTitle: String = "支出统计"
    override val statsMonthlyTitle: String = "月均支出（年费、季费已折算成月）"
    override val statsYearlyTitle: String = "年度总计"
    override val statsYearlySubtitle: String = "按生效订阅年化计算"
    override val statsNext30Title: String = "未来 30 天预计"
    override val statsNext30Subtitle: String = "含 30 天内到期的年/季费"
    override val statsBreakdownTitle: String = "分类支出占比"
    override val statsEmptyText: String = "暂无生效中的订阅数据喵～"
    override val statsDonutCenterTop: String = "月均合计"

    override val editorNewTitle: String = "新增订阅"
    override val editorEditTitle: String = "编辑订阅"
    override val editorGroupBasicTitle: String = "基础信息与分类"
    override val editorGroupBillingTitle: String = "币种、金额与周期日期"
    override val editorGroupRenewalTitle: String = "续费方式与退订备忘"
    override val editorQuickActionsLabel: String = "快捷处理"
    override val editorMarkCancelledBtn: String = "标记已取消"
    override val editorMarkRenewedBtn: String = "标记已续费"
    override val editorNameLabel: String = "订阅名称 *"
    override val editorNamePlaceholder: String = "例如：哔哩哔哩大会员、iCloud+ 200GB"
    override val editorCategoryLabel: String = "预设分类"
    override val editorCustomCategoryLabel: String = "自定义或确认分类"
    override val editorCurrencyLabel: String = "支付币种（外币自动按汇率折算人民币）"
    override val editorAmountPlaceholder: String = "例如：15 或 19.90"
    override val editorCycleLabel: String = "扣款周期"
    override val editorCustomDaysLabel: String = "自定义间隔天数 *"
    override val editorDaysSuffix: String = "天"
    override val editorStartDateTitle: String = "首次订阅日期（自动换算下次续费日）"
    override val editorStartDateDesc: String = "照着账单填入首次开通日，自动按月/季/年推算下次续费时间，免去心算喵～"
    override val editorStartDatePickBtn: String = "选择首次订阅日期（自动推算）"
    override val editorAnchorDayDesc: String = "如 1 月 31 日开通锚定 31 日，2 月顺延至月末，3 月自动回到 31 日不漂移"
    override val editorAutoRenewTitle: String = "自动续费"
    override val editorAutoRenewOnDesc: String = "开启：到期自动扣款，本喵会用防扣款预警语气提醒退订"
    override val editorAutoRenewOffDesc: String = "关闭：手动续费，到期后停留在待处理状态询问是否续费"
    override val editorTrialTitle: String = "当前处于免费试用期"
    override val editorTrialDesc: String = "试用期在最后一天额外增加 12:30 午间加急提醒，防止忘记退订"
    override val editorPayMethodLabel: String = "付款方式（选填）"
    override val editorPayMethodPlaceholder: String = "例如：微信自动扣费 / 支付宝免密 / Apple ID"
    override val editorCancelPathLabel: String = "取消路径说明（紧急报告直接展示）"
    override val editorCancelPathPlaceholder: String = "例如：微信 -> 我 -> 服务 -> 钱包 -> 支付设置 -> 自动续费"
    override val editorNoteLabel: String = "备注（选填）"
    override val editorStatusLabel: String = "订阅状态"
    override val editorSubmitNewBtn: String = "保存并开启提醒喵"
    override val editorSubmitEditBtn: String = "保存修改"
    override val editorConfirmAndCalc: String = "确定并换算"
    override val editorDeleteDialogTitle: String = "确认删除订阅？"
    override val editorErrEmptyName: String = "请输入订阅名称喵～"
    override val editorErrInvalidPrice: String = "请输入有效的金额（如 15 或 19.9）喵～"
    override val editorErrInvalidCustomDays: String = "自定义周期天数必须为 >= 1 的整数喵～"

    override val settingsTitle: String = "设置"
    override val settingsHealthEntryTitle: String = "通知、后台保活与桌面角标体检"
    override val settingsAppearanceTitle: String = "外观与主题配色"
    override val settingsThemeModeLabel: String = "深浅模式"
    override val settingsPaletteLabel: String = "主题色板"
    override val settingsLanguageTitle: String = "语言 / Language"
    override val settingsReminderTitle: String = "提醒策略"
    override val settingsDailyTimeTitle: String = "每日固定提醒时间"
    override val settingsDailyTimeDesc: String = "提前 3 天进入提醒窗口；最后一天与当天 20:00 自动加急提醒，试用期额外增加 12:30 午间提醒"
    override val settingsDailySummaryTitle: String = "额外发送每日紧急报告汇总通知"
    override val settingsDailySummaryDesc: String = "建议保持关闭以确保桌面数字角标严格等于待处理订阅条数"
    override val settingsTimePickerTitle: String = "选择每日提醒时间"
    override val settingsRatesTitle: String = "多币种与实时汇率"
    override val settingsBackupTitle: String = "离线数据备份"
    override val settingsExportBtn: String = "导出 JSON"
    override val settingsImportBtn: String = "导入 JSON"
    override val settingsBackupFilePrefix: String = "守财喵备份"
    override val settingsAboutDesc: String = "所有订阅数据 100% 本地存储（仅拉取公开汇率），已自动适配主流安卓机型。后续版本将陆续推出「加密图文备忘录」与「AI 智能管家」喵～"
    override val settingsImportDialogBody: String = "请选择导入方式喵：\n• 合并追加：保留现有订阅，追加备份中的记录\n• 覆盖替换：清空当前全部数据，完全恢复为备份文件内容"
    override val settingsImportMergeBtn: String = "合并追加"
    override val settingsImportOverwriteBtn: String = "覆盖替换"

    override val healthTitle: String = "通知与保活体检"
    override val healthStep1Title: String = "通知权限（POST_NOTIFICATIONS）"
    override val healthStep1Desc: String = "允许守财喵发送到期提醒通知。建议同时开启「横幅/悬浮通知」与「锁屏通知」。"
    override val healthStep1ActionPassed: String = "已开启（点击查看通知设置）"
    override val healthStep1ActionPending: String = "点击开启通知权限"
    override val healthStep2Title: String = "精准闹钟权限（SCHEDULE_EXACT_ALARM）"
    override val healthStep2Desc: String = "Android 12+ 默认可能关闭「闹钟和提醒」权限，开启后才能在设定时间与 20:00 准点提醒。"
    override val healthStep2ActionPassed: String = "已授权精准闹钟"
    override val healthStep2ActionPending: String = "点击前往开启「闹钟和提醒」"
    override val healthStep3Title: String = "忽略电池优化 & 后台设为「无限制」"
    override val healthStep3ActionPassed: String = "已加入电池白名单"
    override val healthStep3ActionPending: String = "第 1 步：申请忽略电池优化"
    override val healthStep5Title: String = "桌面图标数字角标开关"
    override val healthStep5PrimaryBtn: String = "打开通知与角标设置"
    override val healthStep5SecondaryBtn: String = "打开核心提醒渠道（检查悬浮与角标）"
    override val healthStep5ConfirmLabel: String = "我已开启「桌面图标角标」"
    override val healthStep6ConfirmLabel: String = "我已在最近任务中锁定守财喵 🔒"
    override val healthSendTestBtn: String = "发送测试通知（测试弹窗与桌面角标）"

    override val toastRatesFailed: String = "当前网络无法获取最新汇率，继续使用本地缓存/参考汇率喵～"
    override val toastMarkedRenewed: String = "已顺延到下个周期喵！"
    override val toastMarkedCancelled: String = "已标记为取消，不再提醒喵～"
    override val toastSnoozed: String = "好的喵，稍后再提醒主人～"
    override val toastConfirmedCharge: String = "已确认本期扣款喵～"
    override val toastTestNotifSent: String = "测试通知已发送喵！可退回桌面查看角标～"
    override val toastTestNotifBlocked: String = "通知权限未开启，请先在第 1 项授予通知权限喵！"
    override val toastImportEmpty: String = "备份文件中没有任何订阅记录喵"

    override fun categoryLabel(rawCategory: String): String =
        Subscription.normalizeCategory(rawCategory)

    override fun cycleLabel(cycleType: CycleType, customDays: Int?): String = when (cycleType) {
        CycleType.MONTHLY -> "每月"
        CycleType.QUARTERLY -> "每季"
        CycleType.YEARLY -> "每年"
        CycleType.CUSTOM_DAYS -> "每${customDays ?: 30}天"
    }

    override fun cycleTypeOptionLabel(cycleType: CycleType): String = when (cycleType) {
        CycleType.MONTHLY -> "每月"
        CycleType.QUARTERLY -> "每季"
        CycleType.YEARLY -> "每年"
        CycleType.CUSTOM_DAYS -> "自定义天数"
    }

    override fun statusLabel(status: SubscriptionStatus): String = when (status) {
        SubscriptionStatus.ACTIVE -> "生效中"
        SubscriptionStatus.CANCELLED -> "已取消"
        SubscriptionStatus.PAUSED -> "已暂停"
    }

    override fun themeModeOptionLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> "跟随系统"
        ThemeMode.LIGHT -> "浅色"
        ThemeMode.DARK -> "深色"
    }

    override fun themePaletteOptionLabel(palette: ThemePalette): String = when (palette) {
        ThemePalette.SLATE_INDIGO -> "极简黛蓝"
        ThemePalette.LUCKY_AMBER -> "招财暖橘"
        ThemePalette.MINT_SAGE -> "薄荷青"
    }

    override fun appLanguageOptionLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.SYSTEM -> "跟随系统"
        AppLanguage.ZH -> "简体中文"
        AppLanguage.EN -> "English"
    }

    override fun localizeRateSource(rawSource: String): String {
        val s = rawSource.trim()
        return when {
            s.contains("ExchangeRate-API", ignoreCase = true) -> "ExchangeRate-API 实时汇率"
            s.contains("备用") || s.contains("Mirror", ignoreCase = true) -> "Currency-API 备用节点"
            s.contains("Currency-API", ignoreCase = true) -> "Currency-API 实时汇率"
            s.contains("缓存") || s.contains("Cached", ignoreCase = true) -> "缓存实时汇率"
            else -> "内置参考汇率"
        }
    }

    override fun formatDaysCountdown(days: Long, autoRenew: Boolean): String = when {
        days < 0L -> "已逾期 ${-days} 天"
        days == 0L -> if (autoRenew) "今天扣款" else "今天到期"
        days == 1L -> if (autoRenew) "明天扣款" else "明天到期"
        days == 2L -> "后天 · 剩 2 天"
        days == 3L -> "剩 3 天"
        else -> "还有 $days 天"
    }

    override fun homeHeroActiveValue(count: Int): String = "$count 项"
    override fun homeUrgentPeekTitle(count: Int): String = "有 $count 项订阅在 3 天内待处理喵！"
    override fun homeUrgentPeekSubtitle(totalYuan: String): String = "预计涉及 ¥$totalYuan · 点此打开紧急报告 →"
    override fun filterActive(count: Int): String = "生效中 ($count)"
    override fun filterAll(count: Int): String = "全部 ($count)"
    override fun filterInactive(count: Int): String = "已停用 ($count)"
    override fun categoryActiveBanner(catLabel: String, count: Int): String = "当前分类：$catLabel（$count 项）"
    override fun allCategoriesChip(count: Int): String = "全部分类 ($count)"
    override fun emptyCategoryTitle(catLabel: String): String = "「$catLabel」分类下还没有订阅喵～"

    override fun urgentPeekBannerTitle(count: Int): String = "主人注意喵！$count 项订阅即将扣款或已逾期"
    override fun snoozedUntilBadge(timeStr: String): String = "稍后提醒：$timeStr"
    override fun urgentFooterCount(count: Int): String = "共 $count 项待处理订阅"

    override fun statsMonthlySubtitle(activeCount: Int): String =
        "当前共 $activeCount 项生效中订阅 · 外币订阅已按汇率折算人民币"
    override fun statsPerMonthSuffix(yuan: String, percent: String): String = "¥$yuan/月 · $percent"

    override fun editorAmountLabel(currencyName: String, code: String): String =
        "金额（$currencyName $code） *"
    override fun editorLiveRateHint(code: String, unitRate: String, localizedSource: String): String =
        "当前汇率：1 $code ≈ ¥$unitRate（$localizedSource）"
    override fun editorStartDateSelected(dateStr: String): String =
        "首次订阅日：$dateStr（点击重选）"
    override fun editorStartDateAutoCalcHint(cycleLabel: String, cycleCount: Int, dueStr: String): String =
        "✨ 已按 $cycleLabel 自动推算至第 $cycleCount 期续费日：$dueStr"
    override fun editorTrialEndDateBtn(dateStr: String): String =
        "免费试用到期日：$dateStr（点击修改）"
    override fun editorNextDueDateBtn(dateStr: String): String =
        "下次扣款/到期日：$dateStr（点击微调）"
    override fun editorAnchorDayTitle(day: Int): String = "防漂移锚定日：每周期第 $day 日"
    override fun editorDeleteDialogBody(name: String): String =
        "删除「$name」后将无法恢复，对应提醒也会立即取消喵。"

    override fun settingsHealthEntrySubtitle(deviceSummary: String, brandName: String): String =
        "$deviceSummary（$brandName）· 一键检测并直达系统设置"
    override fun settingsRatesUpdated(sourceLabel: String, timeStr: String): String =
        "$sourceLabel · 更新于 $timeStr"
    override fun settingsRatesOffline(sourceLabel: String): String =
        "$sourceLabel · 联网后可刷新最新汇率"
    override fun settingsBackupDesc(count: Int): String =
        "通过系统原生文件选择器导出或导入标准 JSON 文件，全程离线无云端传输（当前共 $count 条记录）。"
    override fun settingsAboutTitle(versionName: String): String = "守财喵 v$versionName · 全安卓通用版"
    override fun settingsImportDialogTitle(count: Int): String = "发现 $count 条备份订阅"
    override fun healthProgressTitle(passed: Int, total: Int): String = "体检进度：已完成 $passed / $total 项"

    override fun toastRatesUpdated(hkd: String, usd: String): String =
        "实时汇率已更新喵！（1 HKD≈¥$hkd，1 USD≈¥$usd）"
    override fun toastSaved(name: String): String = "已保存「$name」喵～"
    override fun toastDeleted(name: String): String = "已删除「$name」"
    override fun toastReactivated(name: String): String = "已重新启用「$name」喵～"
    override fun toastReminderTimeUpdated(timeStr: String): String = "每日提醒时间已更新为 $timeStr 喵～"
    override fun toastImported(count: Int): String = "成功导入 $count 条订阅数据喵！"
    override fun toastExportSuccess(count: Int): String = "成功导出 $count 条订阅到 JSON 备份喵！"
    override fun toastExportFailed(reason: String): String = "导出失败：$reason"
    override fun toastImportFailed(reason: String): String = "备份文件解析失败：$reason"
}

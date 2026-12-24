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
    override val navUrgent: String = "紧急"
    override val navVault: String = "备忘录"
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
    override val confirmChargedBtn: String = "已扣款记账"
    override val actuallyCancelledBtn: String = "未扣/已取消"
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
    override val statsTabForecast: String = "预算概览"
    override val statsTabPayments: String = "实付账单"
    override val statsAddPaymentBtn: String = "+ 补记"
    override val statsViewPaymentsLink: String = "查看账单 →"
    override val statsPaymentsThisMonthLabel: String = "本月实付"
    override val statsPaymentsMonthAvgLabel: String = "月均实付"
    override val statsPaymentsAllMonthsChip: String = "全年"
    override val statsPaymentsPrevYearDesc: String = "上一年"
    override val statsPaymentsNextYearDesc: String = "下一年"
    override val statsPaymentsEmptyTitle: String = "还没有实付账单记录喵～"
    override val statsPaymentsEmptySubtitle: String = "点击「已续费」或「已扣款记账」时会自动记入这里，也可以手动补记历史账单。"
    override val statsPaymentsBackfillBtn: String = "+ 补记一笔历史账单"
    override val statsPaymentsYearEmptyHint: String = "当前筛选范围内没有实付记录喵～"

    override val paymentEditorAddTitle: String = "补记实付账单"
    override val paymentEditorEditTitle: String = "编辑实付流水"
    override val paymentEditorSelectSubLabel: String = "关联订阅（可选）"
    override val paymentEditorCustomModeChip: String = "自定义条目"
    override val paymentEditorNameLabel: String = "账单名称 *"
    override val paymentEditorNamePlaceholder: String = "例如：哔哩哔哩大会员、旧版网盘"
    override val paymentEditorCategoryLabel: String = "分类"
    override val paymentEditorCurrencyLabel: String = "支付币种"
    override val paymentEditorAmountLabel: String = "实付金额 *"
    override val paymentEditorAmountPlaceholder: String = "例如：0 或 19.90"
    override val paymentEditorDateLabel: String = "实付日期"
    override val paymentEditorNoteLabel: String = "备注（选填）"
    override val paymentEditorNotePlaceholder: String = "例如：年付折扣 / 礼品卡抵扣"
    override val paymentEditorSaveAddBtn: String = "保存流水"
    override val paymentEditorSaveEditBtn: String = "保存修改"
    override val paymentEditorDeleteBtn: String = "删除此笔流水"
    override val paymentEditorDeleteDialogTitle: String = "确认删除此笔流水？"
    override val paymentEditorDeleteDialogBody: String = "删除后仅移除这条历史实付记录，不会改动对应订阅的下次到期日喵。"
    override val paymentEditorErrEmptyName: String = "请输入账单名称喵～"
    override val paymentEditorErrInvalidAmount: String = "请输入有效且不小于 0 的金额喵～"
    override val paymentEditorLockedRateHint: String = "编辑原币种时已锁定历史汇率"

    override val urgentPendingConfirmSubtitle: String = "已过上期扣款日并顺延；点「已扣款记账」自动记入账单，点「未扣/已取消」不会记账。"
    override val urgentCoveredDueDatePrefix: String = "上期扣款日"
    override val urgentFooterPendingConfirmOnlyTitle: String = "待核对自动续费"

    override val editorHistoryCardTitle: String = "历史实付"
    override val editorHistoryEmptyDesc: String = "暂无实付流水，可点击右上角「+ 补记」录入过往扣款。"
    override val editorHistoryCollapse: String = "收起"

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
    override val settingsImportDialogBody: String = "请选择导入方式喵：\n• 合并追加：保留现有订阅与账单，追加并去重备份记录\n• 覆盖替换：替换为备份文件内容（旧版不含流水时不清空现有实付）"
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
    override val toastMarkedRenewedRecorded: String = "已续费并记入实付账单喵！"
    override val toastMarkedCancelled: String = "已标记为取消，不再提醒喵～"
    override val toastSnoozed: String = "好的喵，稍后再提醒主人～"
    override val toastConfirmedCharge: String = "已确认本期扣款喵～"
    override val toastConfirmedChargeRecorded: String = "已核对扣款并记入实付账单喵～"
    override val toastPaymentAdded: String = "已补记实付账单喵！"
    override val toastPaymentUpdated: String = "实付流水已更新喵～"
    override val toastPaymentDeleted: String = "已删除该笔流水（订阅到期日不变）"
    override val toastTestNotifSent: String = "测试通知已发送喵！可退回桌面查看角标～"
    override val toastTestNotifBlocked: String = "通知权限未开启，请先在第 1 项授予通知权限喵！"
    override val toastImportEmpty: String = "备份文件中没有任何订阅或实付记录喵"

    override val vaultTitle: String = "私密备忘录"
    override val vaultSetupTitle: String = "开启私密账号保险箱"
    override val vaultSetupSubtitle: String = "所有标题、账号密码、eSIM 二维码与文档均在本地以 AES-256-GCM 硬件级加密保存，绝不上传云端。"
    override val vaultSetupSystemReadyDesc: String = "已检测到本机系统锁屏，日常可直接使用指纹、面容、图案或锁屏密码一秒解锁。"
    override val vaultSetupNoSystemLockDesc: String = "当前手机尚未设置系统锁屏。建议先开启系统锁屏，或使用 6 位应用内 PIN 开启保险箱。"
    override val vaultSetupEnableSystemBtn: String = "跟随手机锁屏开启保险箱"
    override val vaultSetupOpenSystemSettingsBtn: String = "前往系统设置开启锁屏"
    override val vaultSetupUseAppPinBtn: String = "使用 6 位应用内 PIN 开启"
    override val vaultPinDialogTitle: String = "设置 6 位应用内 PIN"
    override val vaultPinInputLabel: String = "输入 6 位数字 PIN"
    override val vaultPinConfirmLabel: String = "再次确认 6 位数字 PIN"
    override val vaultPinErrFormat: String = "请输入完整的 6 位纯数字 PIN"
    override val vaultPinErrMismatch: String = "两次输入的 PIN 不一致"
    override val vaultRecoveryTitle: String = "请妥善保存应急恢复码"
    override val vaultRecoveryWarning: String = "万一手机更换锁屏硬件或忘记 PIN，这串 24 位恢复码是找回加密数据的唯一凭证（仅展示一次）。"
    override val vaultRecoveryCopyBtn: String = "复制恢复码（60 秒自动清空）"
    override val vaultRecoverySavedCheckbox: String = "我已将应急恢复码抄录或保存在安全位置"
    override val vaultRecoveryFinishBtn: String = "完成并进入保险箱"

    override val vaultLockedTitle: String = "私密保险箱已锁定"
    override val vaultLockedSubtitleSystem: String = "防截屏保护已开启 · 请验证手机指纹 / 面容 / 锁屏密码"
    override val vaultLockedSubtitlePin: String = "防截屏保护已开启 · 请输入 6 位应用内 PIN 解锁"
    override val vaultUnlockSystemBtn: String = "指纹 / 面容 / 锁屏解锁"
    override val vaultUnlockPinBtn: String = "验证 PIN 解锁"
    override val vaultUseRecoveryBtn: String = "使用应急恢复码恢复"
    override val vaultRecoverySheetTitle: String = "应急恢复码验证"
    override val vaultRecoveryInputLabel: String = "24 位应急恢复码"
    override val vaultRecoveryInputPlaceholder: String = "PCAT-XXXX-XXXX-XXXX-XXXX-XXXX"
    override val vaultRecoverySubmitBtn: String = "验证恢复码并重绑解锁"
    override val vaultWipeEntryBtn: String = "忘记一切？清空并重置保险箱"
    override val vaultWipeDialogTitle: String = "清空并重置私密保险箱"
    override val vaultWipeDialogBody: String = "此操作将永久粉碎所有加密备忘录与私密附件，不可恢复！你的所有「订阅账单与提醒」数据将 100% 保留不受影响。"
    override val vaultWipeConfirmWord: String = "RESET"
    override val vaultWipeInputLabel: String = "请输入大写 RESET 确认清空"
    override val vaultWipeConfirmBtn: String = "永久清空保险箱"

    override val vaultSearchPlaceholder: String = "搜索标题、标签、正文或附件名..."
    override val vaultLockNowDesc: String = "立即锁定"
    override val vaultSecurityMenuDesc: String = "保险箱安全设置"
    override val vaultFilterAll: String = "全部"
    override val vaultFilterLinkedOnly: String = "已关联订阅"
    override val vaultSortUpdated: String = "按最近更新"
    override val vaultSortCreated: String = "按存入时间"
    override val vaultEmptyTitle: String = "保险箱还是空的喵～"
    override val vaultEmptySubtitle: String = "点右下角新建账号密码、eSIM 保号二维码或加密合同文档，全程本机加密防偷窥。"
    override val vaultEmptyAddBtn: String = "+ 新建第一条私密备忘"
    override val vaultNoMatchTitle: String = "没有找到匹配的备忘录喵～"
    override val vaultNewFabDesc: String = "新建备忘"
    override val vaultTemplateSheetTitle: String = "选择新建模板"
    override val vaultPinnedBadge: String = "置顶"
    override val vaultSecretZoneBadge: String = "🔒 本地绝密 · 永不上传 AI"
    override val vaultPublicZoneTitle: String = "笔记与整理说明"
    override val vaultSecurityDialogTitle: String = "保险箱安全与锁定策略"
    override val vaultRegenerateRecoveryBtn: String = "重新生成 24 位应急恢复码"
    override val vaultRegenerateConfirmBody: String = "重新生成后，旧的应急恢复码将立即作废。请务必保存好新生成的恢复码。"
    override val vaultSwitchToSystemLockBtn: String = "切换为跟随手机系统锁屏解锁"
    override val vaultGraceTimeoutTitle: String = "切后台自动上锁宽限时间"

    override val vaultDetailTitle: String = "备忘录详情"
    override val vaultEditBtn: String = "编辑"
    override val vaultNewTitle: String = "新建私密备忘"
    override val vaultEditTitle: String = "编辑私密备忘"
    override val vaultLinkedSubCardTitle: String = "关联订阅项目"
    override val vaultOpenSubscriptionBtn: String = "查看订阅 →"
    override val vaultUnlinkedSubLabel: String = "不绑定订阅（独立备忘）"
    override val vaultDeletedSubLabel: String = "原关联订阅已删除"
    override val vaultGroupBasicTitle: String = "一、标题、分类与订阅绑定"
    override val vaultGroupSecretsTitle: String = "二、绝密密钥与账号栏（黑区 · 永不进 AI）"
    override val vaultGroupContentFilesTitle: String = "三、自由笔记与隐私附件（支持暗室直拍）"
    override val vaultFieldTitleLabel: String = "备忘标题 *"
    override val vaultFieldTitlePlaceholder: String = "例如：Club Sim 港版保号 / 外区 Apple ID"
    override val vaultFieldCategoryLabel: String = "归档分类"
    override val vaultFieldPinTitle: String = "置顶此条备忘录"
    override val vaultFieldTagsLabel: String = "自定义标签（逗号分隔）"
    override val vaultFieldTagsPlaceholder: String = "例如：港卡, 保号, 家庭车"
    override val vaultFieldLinkSubLabel: String = "绑定关联订阅"
    override val vaultSecretAddBtn: String = "+ 添加密钥/账号栏"
    override val vaultSecretGeneratePwdBtn: String = "随机强密码"
    override val vaultSecretLabelHint: String = "字段名（如密码/PUK）"
    override val vaultSecretValueHint: String = "填入私密内容"
    override val vaultSecretMaskLabel: String = "默认星号遮挡"
    override val vaultCopySecretBtn: String = "复制"
    override val vaultShowSecretDesc: String = "显示明文"
    override val vaultHideSecretDesc: String = "隐藏明文"
    override val vaultBodyLabel: String = "正文说明 / 保号攻略"
    override val vaultBodyPlaceholder: String = "记录保号操作步骤、客服邮箱或注意事项（密码请填在上方密钥栏）"
    override val vaultAttachmentsSectionTitle: String = "加密附件与暗室照片"
    override val vaultCameraCaptureBtn: String = "隐私拍照"
    override val vaultPickImageBtn: String = "加密选图"
    override val vaultPickDocumentBtn: String = "加密文档"
    override val vaultAttachmentNotePlaceholder: String = "添加附件备注（如：2026 保号二维码）"
    override val vaultAttachmentSensitiveBadge: String = "🔒 绝密附件"
    override val vaultAttachmentNormalBadge: String = "普通附件"
    override val vaultGalleryDeleteHint: String = "图片已加密存入保险箱，建议前往系统相册删除原图并清空回收站喵～"
    override val vaultDeleteMemoDialogTitle: String = "删除此条私密备忘？"
    override val vaultDeleteMemoDialogBody: String = "删除后该备忘录及关联的加密图片/文档密文块将被立即覆写粉碎，无法恢复。"
    override val vaultDraftFallbackTitle: String = "未命名草稿"
    override val vaultErrEmptyMemo: String = "请至少填写标题、密钥栏或添加一个附件喵"
    override val vaultErrFileTooLarge: String = "单个附件不能超过 25 MB 喵"
    override val vaultViewerExternalDialogTitle: String = "使用外部应用临时查看？"
    override val vaultViewerExternalDialogBody: String = "该格式需临时解密到私有沙箱并只读授权给系统其他应用打开。当你切回守财喵或保险箱上锁时，临时文件会立即覆写粉碎。"
    override val vaultViewerExternalOpenBtn: String = "确认临时打开"
    override val vaultViewerExternalNoAppToast: String = "手机上没有可打开该格式的应用喵"

    override val editorLinkedVaultTitle: String = "四、关联私密备忘录（保险箱）"
    override val editorLinkedVaultEmptyDesc: String = "尚未绑定私密备忘录，可存入该订阅的账号密码、eSIM 二维码或账单合同。"
    override val editorLinkedVaultViewBtn: String = "查看关联备忘"
    override val editorLinkedVaultAddBtn: String = "+ 新建关联备忘"

    override val settingsVaultSectionTitle: String = "私密保险箱安全"
    override val settingsVaultGraceDesc: String = "息屏始终瞬间秒锁；切到其他应用粘贴密码时按此宽限时间自动上锁"
    override val settingsScmBackupTitle: String = "全量加密换机备份（.scm）"
    override val settingsScmBackupDesc: String = "将全部订阅、私密保险箱图文与附件打包并以独立口令进行 AES-256-GCM 流式加密，换新手机输入口令即可无损还原。"
    override val settingsScmExportBtn: String = "导出 .scm 加密包"
    override val settingsScmImportBtn: String = "导入 .scm 加密包"
    override val settingsScmFilePrefix: String = "pennycat_vault_backup"
    override val settingsScmPassphraseExportTitle: String = "设置 .scm 备份包加密口令"
    override val settingsScmPassphraseImportTitle: String = "输入 .scm 备份包解密口令"
    override val settingsScmPassphraseLabel: String = "备份口令（至少 8 位）"
    override val settingsScmPassphraseConfirmLabel: String = "再次确认备份口令"
    override val settingsScmPassphraseHint: String = "请牢记此口令，忘记口令将无法解开该 .scm 备份包。"
    override val settingsScmErrShortPass: String = "备份口令长度至少需要 8 位字符喵"
    override val settingsScmErrMismatch: String = "两次输入的备份口令不一致喵"
    override val settingsScmNeedUnlockHint: String = "请先切到「备忘录」解锁本机保险箱后，再执行 .scm 全量备份或还原喵～"
    override val settingsScmNeedInitHint: String = "请先切到「备忘录」完成新机保险箱初始化，再来导入 .scm 备份包喵～"
    override val settingsJsonBackupSubtitle: String = "仅订阅 JSON 备份（不含保险箱私密数据）"

    override val toastCopiedSensitive60s: String = "已加密复制，剪贴板将在 60 秒后自动清空喵"
    override val toastVaultLocked: String = "保险箱已上锁，内存密钥已清零"
    override val toastVaultUnlocked: String = "保险箱已解锁喵～"
    override val toastVaultResetDone: String = "保险箱已清空重置，订阅数据完好保留"
    override val toastRecoverySuccess: String = "恢复码验证成功，已重新绑定解锁方式！"
    override val toastAuthFailed: String = "解锁验证未通过喵"
    override val toastRecoveryInvalid: String = "恢复码格式有误或验证失败喵"
    override val toastScmExportSuccess: String = "全量 .scm 加密备份包导出成功喵！"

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
    override fun urgentSectionDueTitle(count: Int): String = "临近扣款 / 已逾期 ($count)"
    override fun urgentSectionPendingConfirmTitle(count: Int): String = "自动续费待核对 ($count)"
    override fun snoozedUntilBadge(timeStr: String): String = "稍后提醒：$timeStr"
    override fun urgentFooterCount(count: Int): String = "共 $count 项待处理订阅"
    override fun urgentFooterPendingConfirmCount(count: Int): String = "待核对 $count 项"
    override fun urgentHistoricalSpendLine(count: Int, totalYuan: String): String =
        "历史已付 $count 笔 · ¥$totalYuan"

    override fun statsMonthlySubtitle(activeCount: Int): String =
        "当前共 $activeCount 项生效中订阅 · 外币订阅已按汇率折算人民币"
    override fun statsPerMonthSuffix(yuan: String, percent: String): String = "¥$yuan/月 · $percent"
    override fun statsYtdStripText(year: Int, totalYuan: String, count: Int): String =
        "$year 年累计实付 ¥$totalYuan · 共 $count 笔"
    override fun statsPaymentsYearTitle(year: Int): String = "$year 年"
    override fun statsPaymentsYearHeroLabel(year: Int): String = "$year 年累计实付"
    override fun statsPaymentsCountLabel(count: Int): String = "共 $count 笔"
    override fun statsPaymentsMonthLabel(month: Int): String = "${month}月"
    override fun statsPaymentsMonthGroupTitle(year: Int, month: Int): String = "$year 年 $month 月"
    override fun statsPaymentsFilteredMonthBadge(year: Int, month: Int): String =
        "筛选：$year 年 $month 月（点击柱子清除）"
    override fun paymentSourceLabel(source: PaymentRecordSource): String = when (source) {
        PaymentRecordSource.MANUAL_RENEW -> "续费"
        PaymentRecordSource.AUTO_CONFIRM -> "核对"
        PaymentRecordSource.MANUAL_ENTRY -> "补记"
    }
    override fun paymentEditorDateBtn(dateStr: String): String = "实付日期：$dateStr（点击修改）"
    override fun editorHistorySummary(count: Int, totalYuan: String): String =
        "已累计实付 $count 笔 · 共 ¥$totalYuan"
    override fun editorHistoryShowAll(count: Int): String = "展开全部 ($count)"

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
    override fun settingsBackupDesc(subCount: Int, paymentCount: Int): String =
        "通过系统原生文件选择器导出或导入标准 JSON 文件，全程离线无云端传输（当前共 $subCount 条订阅、$paymentCount 笔实付）。"
    override fun settingsAboutTitle(versionName: String): String = "守财喵 v$versionName · 全安卓通用版"
    override fun settingsImportDialogTitle(subCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "发现 $subCount 条订阅 + $paymentCount 笔实付" else "发现 $subCount 条备份订阅"
    override fun healthProgressTitle(passed: Int, total: Int): String = "体检进度：已完成 $passed / $total 项"

    override fun toastRatesUpdated(hkd: String, usd: String): String =
        "实时汇率已更新喵！（1 HKD≈¥$hkd，1 USD≈¥$usd）"
    override fun toastSaved(name: String): String = "已保存「$name」喵～"
    override fun toastDeleted(name: String): String = "已删除「$name」"
    override fun toastReactivated(name: String): String = "已重新启用「$name」喵～"
    override fun toastReminderTimeUpdated(timeStr: String): String = "每日提醒时间已更新为 $timeStr 喵～"
    override fun toastImported(subCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "成功导入 $subCount 条订阅与 $paymentCount 笔实付喵！" else "成功导入 $subCount 条订阅数据喵！"
    override fun toastExportSuccess(subCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "成功导出 $subCount 条订阅与 $paymentCount 笔实付到 JSON 喵！" else "成功导出 $subCount 条订阅到 JSON 备份喵！"
    override fun toastExportFailed(reason: String): String = "导出失败：$reason"
    override fun toastImportFailed(reason: String): String = "备份文件解析失败：$reason"

    override fun memoCategoryLabel(category: MemoCategory): String = when (category) {
        MemoCategory.ACCOUNT -> "账号密码"
        MemoCategory.SIM -> "SIM/保号"
        MemoCategory.DOCUMENT -> "文档凭证"
        MemoCategory.FINANCE -> "财务账单"
        MemoCategory.OTHER -> "其他备忘"
    }

    override fun memoTemplateTitle(template: MemoTemplate): String = when (template) {
        MemoTemplate.BLANK -> "自由空白备忘"
        MemoTemplate.ACCOUNT -> "账号与密码模板"
        MemoTemplate.SIM -> "SIM 卡 / 保号档案"
        MemoTemplate.DOCUMENT -> "加密文档 / 凭证"
    }

    override fun memoTemplateSubtitle(template: MemoTemplate): String = when (template) {
        MemoTemplate.BLANK -> "干净空白页，按需自由添加密钥栏、暗室照片或文件"
        MemoTemplate.ACCOUNT -> "预置登录账号、密码与 2FA 备用恢复码栏位"
        MemoTemplate.SIM -> "预置手机号、PIN/PUK 与服务密码，适合拍存 eSIM 二维码"
        MemoTemplate.DOCUMENT -> "适合加密存放发票 PDF、协议合同与卡密截图"
    }

    override fun vaultGraceOptionLabel(seconds: Int): String = when (seconds) {
        0 -> "立即上锁"
        60 -> "1 分钟"
        300 -> "5 分钟"
        else -> "$seconds 秒"
    }

    override fun vaultSecretCountBadge(count: Int): String = "🔑 $count 组密钥"
    override fun vaultImageCountBadge(count: Int): String = "🖼 $count 图"
    override fun vaultDocCountBadge(count: Int): String = "📄 $count 文档"
    override fun vaultTimestampLine(createdStr: String, updatedStr: String): String =
        "存入 $createdStr · 更新于 $updatedStr"
    override fun vaultAttachmentMetaLine(sizeStr: String, addedAtStr: String): String =
        "$sizeStr · 存入 $addedAtStr"
    override fun vaultPinLockoutMessage(seconds: Int): String =
        "PIN 连续输错次数过多，请等待 $seconds 秒后再试（或使用应急恢复码）"
    override fun vaultViewerPdfPageIndicator(page: Int, total: Int): String = "第 $page / $total 页"
    override fun editorLinkedVaultCountDesc(count: Int): String =
        "🔒 已关联 $count 条加密备忘录（未解锁前标题与内容全程隐藏）"
    override fun settingsScmImportModeTitle(subCount: Int, memoCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "解析成功：$subCount 条订阅 · $paymentCount 笔实付 · $memoCount 条备忘"
        else "解析成功：$subCount 条订阅 + $memoCount 条私密备忘"
    override fun toastScmImportSuccess(subCount: Int, memoCount: Int, paymentCount: Int): String =
        if (paymentCount > 0) "成功还原 $subCount 条订阅、$paymentCount 笔实付与 $memoCount 条备忘喵！"
        else "成功还原 $subCount 条订阅与 $memoCount 条私密备忘喵！"
    override fun toastScmFailed(reason: String): String = "加密备份处理失败：$reason"
}

# 更新日志（CHANGELOG）

本文件记录「守财喵 / PennyCat」每个版本的主要变更，遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 规范。

## [0.1.5] - 2026-12-24
### 新增与升级（Added & Changed）
- **真实扣款历史流水与无打扰一键记账**：
  - 新增 `PaymentRecord` 领域模型与 `PaymentRecordFactory`：在首页、紧急报告页或通知栏点击「已续费」，或在自动续费过期顺延后点击「已扣款记账 / 已核对扣款」时，自动按当期金额与实时/缓存汇率锁定 6 位小数汇率快照并记入独立实付流水；0 元免费试用自动跳过不记脏账单，「未扣/已取消」绝不误记账。
  - `ReminderCoordinator` 内置协程 `Mutex` 串行化与按 `(subscriptionId, billingDueDate)` 幂等防重入账，彻底避免极速连点或并发广播产生重复账单；`payment_records` 采用 `subscriptionId` 软关联而不级联删除，确保订阅改名、涨价、换币种或删除后历史流水依然完整独立。
- **统计页 Style B 双视角切换与流水编辑抽屉**：
  - 底部保持 5 栏导航不变，在统计页顶部新增极简分段胶囊 `[ 预算概览 | 实付账单 ]`（`[ Forecast | Payments ]`）；预算概览新增「今年累计实付」可点击跳转条，实付账单视角由 `PaymentStatsCalculator` 聚合展示年度实付总额、本月实付（查看往年为月均实付）、总笔数、支持点击筛选单月的 **12 个月动画迷你柱状图**以及按月分组流水明细。
  - 新增 `PaymentRecordEditorSheet` 底部抽屉：支持从现有订阅一键填充或自定义条目手动补记历史旧账、11 种币种切换、跟随应用语言的本地化日期选择器、按原锁定汇率或新币种实时汇率重算人民币折算预览，以及仅删流水的二次确认删除（绝不改动订阅到期日）。
- **订阅编辑页历史实付卡片**：
  - 编辑已有订阅时底部新增「历史实付」Style B 卡片，展示累计实付笔数与人民币总额、默认最近 3 条实付明细（超过 3 条支持原地展开全部）以及 `+ 补记` 快捷入口。
- **自动续费全链路预警闭环（扣款前评估 + 扣款后持续核对）**：
  - **扣款前（`D-3 ~ D-0`）**：紧急报告卡片与状态栏展开通知自动附加该订阅的历史累计已付笔数与总额，辅助评估自动续费是否值得保留。
  - **扣款后（`pendingConfirm = true`）**：`Subscription` 新增 `pendingConfirmDueDate` 字段，由 `OverdueReconciler` 顺延时精准记录刚越过的上一期到期日（旧数据由 `BillingDateCalculator.previousDueDate` 防漂移回推兜底）；`DueWindowEvaluator` 与 `HyperOsBadgeManager` 在互斥去重、严格保障「每项待关注订阅恰好 1 条常驻通知」不变量的前提下，为顺延待核对项补齐状态栏常驻核对三键通知（「已扣款记账」「未扣/已取消」「稍后提醒」）、桌面角标计数与紧急报告页「自动续费待核对」独立分组。
- **Room `v2 -> v3` 无损升级与 `.json` v3 / `.scm` v2 向下兼容备份**：
  - `AppDatabase` 升级至 `version = 3` 并提供幂等无损 `MIGRATION_2_3`（为 `subscriptions` 新增 `pendingConfirmDueDate` 列，新建 `payment_records` 表及 `paidDate` / `subscriptionId` 索引）。
  - `BackupManager`（`.json` `schemaVersion = 3`）与 `ScmBackupManager`（`.scm` `schemaVersion = 2`，新增可选 `payments.json`）完整导出与导入实付流水并重建订阅软关联映射，同时 100% 向下兼容旧版 `.json`（`v1`/`v2`）与 `.scm`（`v1`）导入且绝不清空已有流水。
  - **覆盖恢复事务原子化与旧版备份流水自动重连**：覆盖导入（`.json` / `.scm`）的订阅与流水写入统一包裹于 `shoucaimiao.db` 事务中，导入旧版无流水备份（`.json` `v1`/`v2` 或 `.scm` `v1`）时自动通过 `PaymentRelinker` 按唯一归一化名称将保留的本地 `payment_records` 重连至新订阅 ID（重名或已删项置空，绝不误挂或导致重复入账）；订阅编辑页修改计费日期/周期/试用信息时自动清除过期的 `pendingConfirmDueDate`。
- **单元测试扩充**：新增 `PaymentRecordEntityAndMigrationTest`、`PaymentRecordAndStatsTest`、`PaymentRelinkerTest`、`ReminderCoordinatorPaymentTest`，并扩充 `BillingDateCalculatorTest`、`OverdueReconcilerTest`、`DueWindowEvaluatorTest`、`CatCopywriterTest`、`BackupManagerTest`、`VaultBlobAndScmBackupTest`、`SubscriptionEntityMapperTest` 与 `AppStringsTest`，全套测试扩充至 **21 个测试套件共 120 项 JUnit 单元测试**并全部通过。

## [0.1.4.1] - 2026-12-14
### 修复（Fixed）
- **修复点击「跟随手机锁屏开启保险箱」及系统锁屏解锁在 Android 10–15（含红米 K80 / HyperOS）闪退**：
  - 在 `AndroidManifest.xml` 补齐原生 `BiometricPrompt` 必需的 `android.permission.USE_BIOMETRIC` 权限声明。
  - 加固 `VaultAuthenticator`：新增 `ContextWrapper` 安全解包查找 `Activity`、外层异常捕获并自动降级至系统 `KeyguardManager.createConfirmDeviceCredentialIntent` 锁屏验证，并对非用户取消类的硬件/锁定错误给出明确提示。
  - 在 `MainActivity` 使用 `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` 注册息屏广播，进一步提升 Android 14/15 兼容性。
  - 新增 `VaultManifestAndAuthTest` 回归单元测试（17 个测试套件共 72 项 JUnit 单元测试全部通过）。

## [0.1.4] - 2026-12-14
### 新增与升级（Added & Changed）
- **私密备忘录保险箱（Encrypted Memo Vault）与五栏底部导航**：
  - 底部导航栏正式扩展为 5 大核心入口：`首页 | 紧急 | 备忘录 | 统计 | 设置`（`Home | Urgent | Vault | Stats | Settings`），同步新增原创水彩彩铅贴纸风「怀抱星夜宝箱猫娘」导航小图标（`ic_anime_nav_memo`）、保险箱门禁守护贴纸（`img_cat_vault_lock`）与保险箱空状态贴纸（`img_cat_vault_empty`）。
  - 支持独立创建无续费周期的账号密码/卡密/证件备忘，也支持与具体订阅（如 Club Sim、Netflix、外区 Apple ID）双向绑定并一键互跳查看。
- **双信封 `AES-256-GCM` 真加密架构与物理隔离 `vault.db`**：
  - 零重型第三方加密依赖：采用 32 字节随机主密钥 `DEK` 加密全部备忘载荷与 `.enc` 附件；`DEK` 同时由 **Android Keystore 硬件密钥（`KEK`）** 与 **24 位无歧义应急恢复码（`PCAT-XXXX-...`，`PBKDF2-HMAC-SHA256` 210,000 次迭代）** 双信封包裹，日常跟随手机系统锁屏（原生 `BiometricPrompt` 指纹 / 面容 / 图案 / 锁屏密码，无系统锁屏机型自动启用 6 位应用 PIN 兜底）毫秒级解锁，系统锁屏重置导致硬件密钥失效时凭恢复码即可 100% 无损找回并重绑；另提供输入 `"RESET"` 双重确认仅清空保险箱而 100% 保留订阅数据的逃生通道。
  - 新建物理隔离的 `vault.db`（`VaultDatabase v1`），与订阅数据库 `shoucaimiao.db` 完全分离，SQLite 与 DataStore 中**零明文标题、正文、密码或原始文件名**；同步配置 `backup_rules.xml` 与 `data_extraction_rules.xml` 将 `vault.db`、`vault_blobs/` 与 `vault_meta` 排除出系统云备份与设备传输。
- **红黑区物理隔离与 AI 零泄密防火墙（为 `v0.2.0` 预留）**：
  - 每条备忘在编译期划分为**普通记录区（`publicZone`：标题、标签、关联订阅、普通笔记、存入时间、非敏感附件元信息）**与**核心机密黑区（`secretZone`：多组密码/卡密/恢复码键值对、隐藏黑区备注，以及标记为 `isSensitive` 的二维码/证件附件）**。
  - 内置纯离线整理器 `VaultMemoOrganizer` 与双向占位符脱敏器 `LocalRedactor`：`SanitizedMemoForAi` 在类型层面物理剥离整个 `secretZone` 与机密附件，并对普通区自动掩码邮箱、境内外手机号、长卡号与密钥串。
- **私密暗房直拍相机、多格式加密附件与毫秒级存入时间戳**：
  - 支持拍照或从系统文件选择器导入图片、PDF、纯文本及 Office/通用文档（单文件上限 25 MB，采用 1 MB 分块流式 `AES-256-GCM` + 块序号防重排 AAD 加密为 `.enc`）。
  - **私密暗房相机**：通过私有 `FileProvider` 直写沙盒临时目录、自动矫正 EXIF 旋转角度后立即流式加密并对临时原图执行**零覆盖粉碎（Shred）**，全程绝不写入系统相册或 `MediaStore`。
  - **应用内原生安全预览**：内置内存级双指缩放高清图片查看器（方便直接扫描 eSIM 二维码）、基于原生 `PdfRenderer` 的应用内分页 PDF 阅读器、等宽纯文本查看器，以及带明确风险确认与返回自动粉碎的外部应用临时打开通道；列表卡片与附件行均精确展示存入时间与格式摘要徽章。
- **全方位防偷窥与 `.scm` 全量流式加密迁移备份**：
  - 保险箱解锁态与全部 `memo*` 路由全程开启 `FLAG_SECURE`（防截屏、防录屏、防最近任务缩略图窥视）；手机息屏（`ACTION_SCREEN_OFF`）自动抢救未保存草稿后立即清零内存 `DEK` 上锁；支持后台切出宽限期（立即 / 1 分钟 / 5 分钟）及顶栏一键秒锁；复制机密字段自动打标 `EXTRA_IS_SENSITIVE` 并在 **60 秒后自动清空剪贴板**。
  - 设置页新增导出/导入 **`.scm` 全量加密备份包**（`SCM1` 魔数头 + 1 MB 分块流式 `AES-256-GCM` 加密 ZIP，恒定低内存校验与原子事务回滚恢复，一次打包全部订阅、加密备忘、原尺寸附件及订阅关联关系），同时完整保留原有 `.json` 仅订阅备份兼容。
- **单元测试扩充**：新增 `VaultCryptoAndEnvelopeTest`、`AiRedactionAndOrganizerTest`、`VaultBlobAndScmBackupTest` 与 `VaultEditorSessionHolderTest`，并同步扩充 `AppStringsTest` 中英双语零中文泄漏断言，全套测试扩充至 **16 个测试套件共 70 项 JUnit 单元测试**并全部通过。

## [0.1.3] - 2026-12-11
### 新增与升级（Added & Changed）
- **原创「渐变蓝金色小铃铛猫娘（PennyCat）」全套视觉与图标重制**：
  - 基于 5 张 `2048×2048` 2K 原创母图重构全套品牌视觉：全新自适应桌面图标（`ic_launcher_foreground/background` 精准落入 Android 66dp 安全圆）与应用内圆形头像（`img_cat_avatar`）。
  - 100% 原创姿势贴纸插画：首页空账本采用「怀抱闪亮大金币守护坐姿」贴纸（`img_cat_empty_ledger`），紧急报告安全页采用「眯眼笑举发光星盾招手」贴纸（`img_cat_safe_guard`），均采用高精度距离变换统一暖奶油色模切贴纸白边，完美兼容浅色与 OLED 深色背景。
  - 新增「感叹号豆豆眼斜角探头」反应贴纸（`img_cat_urgent_peek`），在存在 3 天内待处理/逾期扣款时于首页概览卡预警条与紧急报告顶部探头提醒。
  - 底部导航栏换装 4 枚纯透明抠图渐变蓝猫娘表情小图标（微笑+金屋、豆豆眼+`!`、眯眼笑+饼图、慵懒半眯+齿轮），配合选中态主题色胶囊与轻量弹簧缩放动效；订阅卡片左侧新增 10 枚手写纯矢量极简分类线框图标（`ic_cat_*.xml`）。
- **极简高级克制风 UI 重构（Style B）与 3 套主题色一键切换**：
  - 升级中立通透浅色画布（`#F4F5F7` + 纯白 `0.75dp` 细描边卡片）与 OLED 深色画布（`#0E0F12` + `#1A1C21` 卡片），金额与倒计时全面启用等宽数字（`fontFeatureSettings = "tnum"`），并修复强制深/浅主题下 `enableEdgeToEdge` 系统状态栏与导航栏图标反色同步。
  - 设置页新增 **3 套低饱和主题色板** 实时切换（带双色圆点预览）：**极简黛蓝（Slate Indigo，默认）**、**招财暖橘（Lucky Amber）**、**薄荷青（Mint Sage）**。
  - 首页升级极简月度概览 Hero 卡与瘦身订阅卡片；统计页升级带 3° 分段间隙、入场缓动动画与中心月均总额的极简甜甜圈图；编辑页重构为三段式圆角分组卡片。
- **全链路中英双语零闪烁热切换（`守财喵` / `PennyCat`）**：
  - 确定英文品牌名 **`PennyCat`**（提供 `res/values-en/strings.xml` 桌面名称适配），设置页支持 `跟随系统 / 简体中文 / English` 0ms 无重启热切换。
  - 采用编译期强类型 `AppStrings`（`ZhStrings` / `EnStrings`）+ `LocalConfiguration` 局部 Locale 同步（驱动 Material 3 日历/时间选择器同步切换中英文表头），覆盖全部 6 大页面、Toast、11 种货币名称、汇率来源、8 大安卓厂商体检文案及后台猫猫语气常驻通知与通知渠道名称。
  - 预设分类保持数据库规范中文键无损兼容（`Room version = 2`），同时支持英文预设分类名双向自动归并，杜绝切换语言导致分类分裂。
- **单元测试扩充**：新增 `AppLanguageAndCategoryI18nTest`、`AppStringsTest`（含反射级英文零中文字符泄漏校验）及双语通知/双语多品牌体检单测，全套测试扩充至 **12 个测试套件共 57 项 JUnit 单元测试**并全部通过。

## [0.1.2] - 2026-12-10
### 新增与升级（Added & Changed）
- **全安卓主流品牌通用适配（Multi-OEM Universal Android）**：
  - 新增 `AndroidOemResolver` 与 `AndroidOemProfile`，启动时自动识别 **小米/红米 (HyperOS/MIUI)、华为 (HarmonyOS/EMUI)、荣耀 (MagicOS)、OPPO/一加/真我 (ColorOS)、vivo/iQOO (OriginOS)、三星 (One UI)、魅族 (Flyme) 及通用原生 Android** 设备，并展示当前机型与系统识别卡片。
  - 新增 `OemSettingsNavigator` 替换原单一机型跳转器，针对各品牌系统管家（应用启动管理、后台自启动、允许后台高耗电、省电无限制）提供多级候选直跳与标准应用详情安全回退。
  - 新增 `OemLauncherBadgeHelper` 多品牌桌面数字角标分发器，在保留小米通知计数同步的基础上，扩展支持华为、荣耀、vivo、OPPO、三星等桌面启动器角标接口与权限声明。
  - 移除界面与测试通知中所有硬编码的“红米 K80 专属”文案，分享给任何品牌安卓手机均可原生适配。
- **首页顶部可折叠分类抽屉面板**：
  - 将首页分类筛选栏升级为清爽的**顶部下拉可折叠分类抽屉**（避免与全面屏左边缘右滑返回手势冲突）：默认收起仅保留一行状态与「分类 ▾」开关，点击丝滑展开完整分类网格，支持状态（生效中/全部/已停用）与任意分类组合筛选、一键重置及选中自动收起。
- **单元测试扩充**：新增 `AndroidOemResolverTest` 覆盖八大厂商与子品牌机型识别，全套测试扩充至 10 个测试套件共 **46 项 JUnit 单元测试**并全部通过。

## [0.1.1] - 2026-12-10
### 新增（Added）
- **二次元 AI 小咪桌面与应用内图标焕新**：
  - 生成并集成全新二次元小咪自适应桌面启动图标（`Adaptive Icon` 前景/背景 + `mdpi`~`xxxhdpi` 全密度圆角与圆形图标），确保小米 HyperOS 桌面不裁切猫耳与金币。
  - 新增底部导航栏与各页面顶栏专属二次元小咪贴纸图标（首页账本喵、紧急报告摇铃喵、统计甜甜圈喵、设置齿轮喵），以及空账本立绘与「今天很安全喵」守财立绘。
  - 通知栏提醒与测试通知新增二次元小咪右侧大头像（`setLargeIcon`），同时保留状态栏单色猫猫剪影小图标以符合 Android 系统规范。
- **首次订阅日期自动换算下次续费日**：
  - `Subscription` 新增可选字段 `startDate`（首次订阅日期），`BillingDateCalculator` 新增 `calculateFromStartDate` 无漂移推算方法。
  - 编辑页支持照着历史付款账单填入「首次订阅日期」，并根据所选周期（每月/每季/每年/自定义天数）自动设定防漂移 `anchorDay`、自动推算距离今天最近的下一期续费日（同时保留手动微调能力）。
  - Room 数据库升级至 `version = 2` 并提供 `MIGRATION_1_2` 无损升级；JSON 备份升级至 `schemaVersion = 2` 并向下兼容 `v0.1.0` 备份文件导入。
- **订阅分类扩充与首页横向分类筛选**：
  - 预设分类扩充为 10 类：`影视娱乐`、`手机号/通信`、`AI服务`、`效率工具`、`云存储`、`游戏会员`、`网络/服务器`、`生活购物`、`阅读学习`、`其他`（旧版 `影音娱乐` 自动平滑迁移为 `影视娱乐`）。
  - 首页顶部筛选栏升级为横向滑动 `LazyRow`，在「生效中」「全部」「已取消/暂停」之外完整联动展示编辑页所有预设分类与用户自定义分类及对应数量。
- **多币种支付与实时汇率半透明人民币折算**：
  - 新增 `CurrencyCatalog`、`ExchangeRateTable` 与 `ExchangeRateService`，内置 `CNY`、`HKD`、`USD`、`JPY`、`EUR`、`GBP`、`TWD`、`SGD`、`MYR`、`KRW`、`TRY` 11 种常用币种。
  - 支持在线拉取公开实时汇率（主备多节点自动容灾 + DataStore 本地持久化缓存 + 离线内置参考汇率兜底），编辑页与设置页均可查看当前汇率并一键手动刷新。
  - 外币订阅在首页卡片、紧急报告页与编辑页输入处均以原币种为主显示，并在旁以**半透明**样式展示折算人民币（如 `HK$15` + 半透明 `≈ ¥13.95`）；顶栏月均、紧急报告总额、统计页三大指标与分类占比统一按折算人民币精确运算。
  - 单元测试套件扩充至 9 个测试类共 **42 项 JUnit 单元测试**并全部通过。

## [0.1.0] - 2026-12-09
### 新增（Added）
- **核心领域模型与防漂移计费规则**：
  - 完整实现 `Subscription` 数据模型（支持月/季/年/自定义天数、免费试用 `trialEndDate`、自动/手动续费、取消路径、`pendingConfirm` 待确认标记、预留 `currency = CNY` 与第二阶段 `source = MANUAL/AI`）。
  - 实现基于 `anchorDay` 的月底顺延防漂移算法（1 月 31 日 → 2 月 28/29 日 → 3 月 31 日；2 月 29 日年订阅平年 2 月 28 日、闰年回归 2 月 29 日）。
  - 实现 3 天待处理窗口判定、自动续费过期自动顺延并标记 `pendingConfirm`、手动续费逾期停留持续提醒逻辑。
  - 编写并通过 31 项 JUnit 单元测试覆盖核心计费、窗口、统计、猫猫文案、闹钟排期与备份序列化。
- **本地离线存储与备份**：
  - 基于 Room（SQLite）持久化订阅记录，基于 Preferences DataStore 存储每日提醒时间（默认 `09:00`）、深色模式与体检状态。
  - 第一阶段 100% 纯离线架构，未申请 `INTERNET` 权限，零密钥硬编码。
  - 支持通过系统文件选择器导出与导入 JSON 备份（支持合并追加或覆盖恢复）。
- **红米 K80（小米 HyperOS / Android 15）通知与桌面角标模块**：
  - 独立封装 `NotificationChannelHelper`、`HyperOsBadgeManager` 与 `CatCopywriter`。
  - 严格保证「每个待处理订阅恰好一条高优先级常驻（`ongoing`）通知」，调用 `setNumber(1)` 并适配 MIUI `extraNotification` 角标计数，处理后桌面角标实时递减、归零消失。
  - 区分自动续费、手动续费与免费试用三种猫猫语气文案，通知栏附带「已续费」「已取消」「稍后提醒」按钮免开 App 直接处理。
  - `AlarmManager` 精准定时（每日默认时间 + 最后一天/当天 20:00 加急 + 试用订阅 12:30 午间加急 + 稍后提醒）+ `WorkManager` 周期兜底 + `BOOT_COMPLETED` 重启重排 + 打开 App 即时核对补发。
- **全中文 Material 3 界面（支持浅色/深色模式）**：
  - **首页**：按最近到期排序，3 天内与逾期醒目高亮，支持状态筛选、待确认扣款核对与右下角悬浮新增。
  - **新增/编辑页**：完整字段编辑、锚定日可视化微调与快捷续费/取消/删除。
  - **紧急报告页**：按紧急度展示待处理项与取消路径、底部合计扣款总额、单条三键处理及「今天很安全喵」空状态。
  - **简单统计页**：展示月均支出、年度总计、未来 30 天预计扣款三大指标及分类占比环形图与条形图。
  - **通知体检页**：针对红米 K80 / HyperOS 提供 7 步权限检测、小米自启动/无限制省电直跳引导与一键发送测试通知。

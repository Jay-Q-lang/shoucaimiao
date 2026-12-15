# 🐱 守财喵 / PennyCat

**全安卓个人订阅管家 & 真加密私密备忘保险箱 | Offline-First Android Subscription Tracker & Encrypted Memo Vault**

<p align="center">
  <a href="#-简体中文">简体中文</a> · <a href="#-english">English</a>
</p>

---

<a id="-简体中文"></a>
## 🇨🇳 简体中文

「守财喵」（英文名 **PennyCat**）是一款面向**全安卓主流品牌手机**（自动识别适配小米/红米 HyperOS、华为 HarmonyOS、荣耀 MagicOS、OPPO/一加/真我 ColorOS、vivo/iQOO OriginOS、三星 One UI、魅族 Flyme 及原生 Android）的极简个人订阅续费防扣款提醒与真加密私密备忘 App。无后端、无账号体系，所有个人订阅与私密备忘数据 **100% 本地离线存储**（仅在需要多币种换算时拉取公开实时汇率并缓存本机），专注把「提前 3 天精准提醒 + 私密账号图文双信封真加密 + 桌面图标数字角标 + 多币种折算 + 中英双语极简体验」做到极致省心可靠。

### ✨ 核心特性（`v0.1.4.1`）
- **🔒 私密备忘录保险箱（双信封 `AES-256-GCM` 真加密）**：第 5 底部导航栏入口，日常直接调用手机系统锁屏（指纹 / 面容 / 图案 / 锁屏密码，无系统锁屏自动启用 6 位应用 PIN 兜底）自动唤起毫秒级解锁；底层采用物理隔离 `vault.db` 与 1 MB 分块 `.enc` 密文存储（SQLite 零明文落盘），主密钥同时由 **Android Keystore 硬件密钥**与 **24 位 `PCAT-...` 应急恢复码**双信封守护，系统锁屏重置也不怕丢数据；支持与任意订阅卡片双向绑定一键互跳。
- **🛡️ 红黑区物理隔离、暗房相机与多格式内建预览**：每条备忘物理拆分普通记录区与核心机密黑区（多组星号隐藏密码/恢复码键值对、60 秒自动清空敏感剪贴板、机密附件标记，配合 `LocalRedactor` 为未来 AI 接入提供编译期零泄密防火墙）；支持**私密暗房直拍**（不进系统相册，EXIF 自动摆正后流式加密并零覆盖粉碎临时原图）及导入图片/PDF/文本/文档（单文件 25 MB），内置双指缩放图片查看器、原生 `PdfRenderer` PDF 阅读器与等宽文本查看器；全程开启 `FLAG_SECURE` 防截屏与息屏草稿抢救秒锁。
- **📦 `.scm` 全量流式加密迁移备份 + `.json` 订阅备份**：设置页支持一键导出/导入 `.scm` 独立口令全量加密包（流式分块 `AES-256-GCM`，一次打包全部订阅、私密备忘、原图/PDF 附件及关联关系，恒定低内存校验与原子事务回滚恢复），同时完整保留 `.json` 仅订阅备份。
- **🎨 极简高级克制风 UI & 3 套主题配色**：中立通透浅色画布（`#F4F5F7`）与 OLED 深色画布（`#0E0F12`），`0.75dp` 极细边框卡片、`tnum` 等宽金额排版与带分段间隙动画的甜甜圈统计图；内置 **极简黛蓝（Slate Indigo） / 招财暖橘（Lucky Amber） / 薄荷青（Mint Sage）** 3 套主题色一键切换。
- **🌐 全链路中英双语零闪烁热切换（`守财喵` / `PennyCat`）**：设置页支持 `跟随系统 / 简体中文 / English` 毫秒级无重启切换，完整覆盖订阅与保险箱全部页面、日历选择器、10 大分类双向归并、11 种币种、8 大安卓厂商保活体检及后台通知栏猫猫提醒文案与快捷按钮。
- **🐾 原创「渐变蓝金色小铃铛猫娘」全套视觉**：原创 2K 渐变蓝异瞳铃铛猫娘自适应桌面图标、圆头像、抱金币坐姿空账本、举金星盾安全页、怀抱星夜宝箱门禁与空保险箱贴纸、「`!` 豆豆眼探头」紧急预警贴纸、底部 5 表情透明猫娘导航图标，以及 10 枚纯矢量极简分类线框小图标。
- **📱 全安卓多品牌自动识别适配 & 猫猫分级常驻提醒**：自动识别 8 大安卓品牌与系统，动态匹配自启动/省电无限制直跳引导与多厂商桌面数字角标同步；支持 11 种常用币种半透明人民币实时折算、首次订阅日无漂移推算（`anchorDay`）、提前 3 天常驻提醒与免开 App 快捷三键。

### 🛠️ 技术栈与代码分层
- **UI & 语言**：Kotlin 2.0 + Jetpack Compose + Material 3（中英双语热切换，3 套主题色 × 浅色/深色模式）
- **分层结构**：
  - `domain/`：纯 Kotlin 领域模型与核心业务规则（`BillingDateCalculator`、`DueWindowEvaluator`、`OverdueReconciler`、`StatsCalculator`、`AppLanguage`、`AndroidOemResolver`、`domain/vault/` 红黑区模型与 `LocalRedactor`、`VaultMemoOrganizer`）
  - `data/`：`shoucaimiao.db`（Room `v2`）与物理隔离 `vault.db`（Room `v1`）、`data/vault/`（双信封 `AES-256-GCM`、`AndroidKeystoreKekProvider`、`RecoveryCodeCodec`、`VaultBlobStore`、`VaultFileShredder`、`VaultSessionManager`）、Preferences DataStore、`ExchangeRateService`、`BackupManager`（`.json`）与 `ScmBackupManager`（`.scm` 流式加密包）
  - `notification/`：独立封装的多语言通知渠道、`HyperOsBadgeManager`、`OemLauncherBadgeHelper`、双语 `CatCopywriter`、`AlarmManager` 精准调度与 `WorkManager` 每日兜底
  - `ui/`：强类型双语词典 `ui/i18n/`、极简主题 `ui/theme/`、矢量分类徽章 `ui/components/`、`ui/vault/`（原生锁屏认证、敏感剪贴板、保险箱列表/编辑/详情与多格式查看器）及全部核心页面
- **单元测试**：**17 个测试套件共 72 项 JUnit 单元测试**全部通过
- **SDK 版本**：`minSdk = 26`（Android 8.0），`targetSdk = 35`（Android 15）

### 📦 本地编译 APK 指南
1. **环境要求**：JDK 17、Android SDK（含 `build-tools;35.0.0` 与 `platforms;android-36` 或 `android-35`），并在项目根目录确认存在 `local.properties`（已被 `.gitignore` 忽略）：
   ```properties
   sdk.dir=<你的Android SDK路径，例如 D\:\\Android\\Sdk>
   ```
2. **运行单元测试**：
   ```bash
   # macOS / Linux
   ./gradlew testDebugUnitTest

   # Windows (PowerShell)
   $env:JAVA_HOME = "<你的JDK17路径>"
   .\gradlew.bat testDebugUnitTest
   ```
3. **编译 Debug APK**：
   ```bash
   # macOS / Linux
   ./gradlew assembleDebug

   # Windows (PowerShell)
   $env:JAVA_HOME = "<你的JDK17路径>"
   .\gradlew.bat assembleDebug
   ```
4. **APK 输出路径**：`app/build/outputs/apk/debug/app-debug.apk`（也可直接从本仓库 **GitHub Releases** 下载预编译安装包）。
5. **通过 ADB 安装（可选）**：
   ```powershell
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```

### 🌿 Git 分支与开发规范
- 主分支为 `main`，当前最新稳定版本为 `v0.1.4.1`。
- 开发新功能（如 `v0.2.0` AI 智能管家）请从 `main` 创建功能分支（如 `git checkout -b feature/ai-assistant`），通过全部单测后合并回 `main`。
- 提交信息遵循 `feat:` / `fix:` / `docs:` / `refactor:` 规范，严禁提交 `local.properties`、`*.keystore`、`*.apk` 或任何包含 API Key 的文件。

---

<a id="-english"></a>
## 🇺🇸 English

**PennyCat** (Chinese: **守财喵**) is a minimalist, offline-first personal subscription renewal tracker and **AES-256-GCM encrypted memo vault** built for Android devices across major OEMs (auto-detecting Xiaomi/Redmi HyperOS, Huawei HarmonyOS, Honor MagicOS, OPPO/OnePlus/Realme ColorOS, vivo/iQOO OriginOS, Samsung One UI, Meizu Flyme, and stock Android). With zero backend and zero account lock-in, 100% of your subscription records and private vault data stay encrypted on your device (network is used solely to fetch public exchange rates when converting multi-currency amounts).

### ✨ Key Features (`v0.1.4.1`)
- **🔒 Encrypted Memo Vault (Dual-Envelope `AES-256-GCM`)**: Dedicated 5th bottom navigation tab with automatic native lock-screen unlock (fingerprint, face, pattern, or device PIN via platform `BiometricPrompt` + `KeyguardManager` fallback, plus a 6-digit App PIN fallback on unsecured devices). Stores records in a physically isolated `vault.db` and 1 MB chunked `.enc` blobs with **zero plaintext** in SQLite/DataStore. Your 256-bit master DEK is dual-wrapped by both **Android Keystore hardware KEK** and a **24-character unambiguous recovery code (`PCAT-XXXX-...`, PBKDF2-HMAC-SHA256 210,000 iterations)**, plus bidirectional links to any subscription card.
- **🛡️ Red/Black Zone Isolation, Private Darkroom Camera & Built-In Viewers**: Separates non-secret notes (`publicZone`) from core secrets (`secretZone`: masked key-value secrets, 60-second auto-clearing `EXTRA_IS_SENSITIVE` clipboard, sensitive attachment tags, and `LocalRedactor` zero-secret-leakage bridge reserved for future AI features). Supports **Private Darkroom Camera** (EXIF-normalized, stream-encrypted, and zero-overwritten shredded without ever touching system Gallery/MediaStore), multi-format attachment import (images, PDF, text, documents up to 25 MB), in-app pinch-to-zoom image viewer, native `PdfRenderer` PDF reader, monospace text viewer, `FLAG_SECURE` anti-screenshot protection, and instant lock with dirty-draft auto-save on screen-off.
- **📦 Streaming Encrypted `.scm` Full Backup + `.json` Subscription Backup**: One-tap export/import of passphrase-protected `.scm` full archives (chunked streaming `AES-256-GCM` over ZIP containing subscriptions, encrypted memos, full-size attachments, and links with atomic rollback restore), alongside legacy `.json` subscription backup compatibility.
- **🎨 Minimalist UI & 3 Curated Color Palettes**: Clean light (`#F4F5F7`) and OLED dark (`#0E0F12`) themes, `0.75dp` hairline cards, tabular numeral (`tnum`) pricing, animated segmented donut stats chart, and instant switching among **Slate Indigo**, **Lucky Amber**, and **Mint Sage**.
- **🌐 Instant Bilingual UI (`English` / `简体中文`)**: 0 ms hot-swappable localization (`Follow System / 简体中文 / English`) covering every screen, date/time picker, 10 bi-directionally mapped categories, 11 currencies, 8 OEM health checks, and background cat-persona notifications.
- **🐾 Original PennyCat Art & Smart 3-Day Renewal Alerts**: Custom gradient-blue bell catgirl stickers & nav icons, drift-free `anchorDay` billing date calculation from initial start date, multi-currency live/cached CNY conversion, OEM launcher icon badges, and persistent 3-day advance notifications with one-tap `Renewed / Cancelled / Snooze` actions.

### 🛠️ Tech Stack & Architecture
- **Stack**: Kotlin 2.0, Jetpack Compose, Material 3, Room (`shoucaimiao.db` v2 + isolated `vault.db` v1), Preferences DataStore, `AlarmManager` + `WorkManager`, zero heavy third-party crypto or biometric bloat (`minSdk = 26`, `targetSdk = 35`).
- **Layered Modules**: `domain/` (pure Kotlin billing, due window, stats, OEM, red/black zone & `LocalRedactor`), `data/` (Room DAOs, dual-envelope crypto, blob store, shredder, `.scm` & `.json` backup), `notification/` (bilingual channels, OEM badges, schedulers), `ui/` (typed `AppStrings`, themes, Vault screens & viewers).
- **Tests**: **17 JUnit test suites / 72 unit tests** passing.

### 📦 Build Locally
1. **Prerequisites**: JDK 17, Android SDK (`build-tools;35.0.0`, `platforms;android-36` or `android-35`), and `local.properties` (`sdk.dir=...`).
2. **Run Unit Tests & Build Debug APK**:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk` (or download prebuilt APKs from **GitHub Releases**).

---

## 📚 Documentation & License
- [PRD / 产品需求文档 (docs/PRD.md)](docs/PRD.md)
- [Changelog / 版本变更日志 (docs/CHANGELOG.md)](docs/CHANGELOG.md)
- [Roadmap / 后续演进路线图 (docs/ROADMAP.md)](docs/ROADMAP.md)
- [License / 开源协议 (LICENSE)](LICENSE) — MIT License

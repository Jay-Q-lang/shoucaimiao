# 🐱 守财喵 / PennyCat — 全安卓个人订阅管家 & 私密备忘保险箱

「守财喵」（英文名 **PennyCat**）是一款面向**全安卓主流品牌手机**（自动识别适配小米/红米 HyperOS、华为 HarmonyOS、荣耀 MagicOS、OPPO/一加/真我 ColorOS、vivo/iQOO OriginOS、三星 One UI、魅族 Flyme 及原生 Android）的极简个人订阅续费防扣款提醒与真加密私密备忘 App。无后端、无账号体系，所有个人订阅与私密备忘数据 **100% 本地离线存储**（仅在需要多币种换算时拉取公开实时汇率并缓存本机），专注把「提前 3 天精准提醒 + 私密账号图文双信封真加密 + 桌面图标数字角标 + 多币种折算 + 中英双语极简体验」做到极致省心可靠。

## ✨ 核心特性（v0.1.4）
- **🔒 私密备忘录保险箱（双信封 `AES-256-GCM` 真加密）**：第 5 底部导航栏入口，日常直接调用手机系统锁屏（指纹 / 面容 / 图案 / 锁屏密码，无系统锁屏自动启用 6 位应用 PIN 兜底）毫秒级解锁；底层采用独立物理隔离 `vault.db` 与 1 MB 分块 `.enc` 密文存储（SQLite 零明文落盘），主密钥同时由 **Android Keystore 硬件密钥**与 **24 位 `PCAT-...` 应急恢复码**双信封守护，系统锁屏重置也不怕丢数据；支持与任意订阅卡片双向绑定一键跳转。
- **🛡️ 红黑区物理隔离、暗房相机与多格式内建预览**：每条备忘物理拆分普通记录区与核心机密黑区（多组星号隐藏密码/恢复码键值对、60 秒自动清空敏感剪贴板、机密附件标记，配合 `LocalRedactor` 为未来 AI 接入提供编译期零泄密防火墙）；支持**私密暗房直拍**（不进系统相册，EXIF 自动摆正后流式加密并零覆盖粉碎临时原图）及导入图片/PDF/文本/文档（单文件 25 MB），内置双指缩放图片查看器、原生 `PdfRenderer` PDF 阅读器与等宽文本查看器；全程开启 `FLAG_SECURE` 防截屏与息屏草稿抢救秒锁。
- **📦 `.scm` 全量流式加密迁移备份 + `.json` 订阅备份**：设置页支持一键导出/导入 `.scm` 独立口令全量加密包（流式分块 `AES-256-GCM`，一次打包全部订阅、私密备忘、原图/PDF 附件及关联关系，恒定低内存校验与原子事务回滚恢复），同时完整保留 `.json` 仅订阅备份。
- **极简高级克制风 UI & 3 套主题配色**：中立通透浅色画布（`#F4F5F7`）与 OLED 深色画布（`#0E0F12`），`0.75dp` 极细边框卡片、`tnum` 等宽金额排版、三段式分组编辑页与带分段间隙动画的甜甜圈统计图；内置 **极简黛蓝（Slate Indigo） / 招财暖橘（Lucky Amber） / 薄荷青（Mint Sage）** 3 套主题色一键切换。
- **全链路中英双语零闪烁热切换（`守财喵` / `PennyCat`）**：设置页支持 `跟随系统 / 简体中文 / English` 毫秒级无重启切换，完整覆盖订阅与保险箱全部页面、日历选择器、10 大分类双向归并、11 种币种、8 大安卓厂商保活体检及后台通知栏猫猫提醒文案与快捷按钮。
- **原创「渐变蓝金色小铃铛猫娘」全套视觉**：原创 2K 渐变蓝异瞳铃铛猫娘自适应桌面图标、圆头像、抱金币坐姿空账本、举金星盾安全页、怀抱星夜宝箱门禁与空保险箱贴纸、「`!` 豆豆眼探头」紧急预警贴纸、底部 5 表情透明猫娘导航图标，以及 10 枚纯矢量极简分类线框小图标。
- **全安卓多品牌自动识别适配**：自动识别当前手机品牌与系统，动态匹配自启动/应用启动管理、后台耗电无限制直跳引导与多厂商桌面数字角标同步，发给海内外任何安卓手机的朋友都能开箱即用。
- **首页可折叠分类抽屉 & 首次订阅日无漂移推算**：内置 10 大常用分类与顶部下拉抽屉；支持填入首次开通日自动按月/季/年/自定义天数无漂移推算下次续费日与 `anchorDay`。
- **多币种与半透明实时汇率换算 & 猫猫分级常驻提醒**：支持 11 种常用币种与半透明人民币实时折算；提前 3 天进入待处理窗口，常驻通知附带「已续费 / 已取消 / 稍后提醒」免开 App 快捷三键。

## 🛠️ 技术栈与代码分层
- **UI & 语言**：Kotlin 2.0 + Jetpack Compose + Material 3（中英双语零闪烁热切换，支持 3 套主题色 × 跟随系统/浅色/深色模式）
- **分层结构**：
  - `domain/`：纯 Kotlin 领域模型与核心业务规则（`BillingDateCalculator`、`DueWindowEvaluator`、`OverdueReconciler`、`StatsCalculator`、`AppLanguage`、`AndroidOemResolver`、`domain/vault/` 红黑区模型与 `LocalRedactor`、`VaultMemoOrganizer`）及 **16 个测试套件共 70 项 JUnit 单元测试**
  - `data/`：`shoucaimiao.db`（Room `v2`）与物理隔离 `vault.db`（Room `v1`）、`data/vault/`（双信封 `AES-256-GCM`、`AndroidKeystoreKekProvider`、`RecoveryCodeCodec`、`VaultBlobStore`、`VaultFileShredder`、`VaultSessionManager`）、Preferences DataStore、`ExchangeRateService`、`BackupManager`（JSON）与 `ScmBackupManager`（`.scm` 流式加密包）
  - `notification/`：独立封装的多语言通知渠道、`HyperOsBadgeManager`、`OemLauncherBadgeHelper`、双语 `CatCopywriter`、`AlarmManager` 精准调度与 `WorkManager` 每日兜底
  - `ui/`：强类型双语词典 `ui/i18n/`、极简主题 `ui/theme/`、矢量分类徽章 `ui/components/`、`ui/vault/`（原生锁屏认证、敏感剪贴板、保险箱列表/编辑/详情与多格式查看器）及全部核心页面
- **SDK 版本**：`minSdk = 26`，`targetSdk = 35`

## 📦 本地编译 APK 指南

### 1. 环境要求
- **JDK 17**（注意：若系统默认 `java` 为 JDK 22+，请在编译前将 `JAVA_HOME` 指向本机 JDK 17，例如 `C:\Program Files\Java\jdk-17` 或 `~/jdks/jdk-17`）
- **Android SDK**（包含 `build-tools;35.0.0` 及 `platforms;android-36` 或 `android-35`）
- 确认项目根目录存在 `local.properties`（已被 `.gitignore` 忽略，不会提交至 Git）：
  ```properties
  sdk.dir=<你的Android SDK路径，例如 D\:\\Android\\Sdk>
  ```

### 2. 运行单元测试
- **macOS / Linux**：
  ```bash
  ./gradlew testDebugUnitTest
  ```
- **Windows (PowerShell)**：
  ```powershell
  $env:JAVA_HOME = "<你的JDK17路径>"
  .\gradlew.bat testDebugUnitTest
  ```

### 3. 编译 Debug APK
- **macOS / Linux**：
  ```bash
  ./gradlew assembleDebug
  ```
- **Windows (PowerShell)**：
  ```powershell
  $env:JAVA_HOME = "<你的JDK17路径>"
  .\gradlew.bat assembleDebug
  ```

### 4. APK 输出路径
编译完成后，APK 安装包位于：
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 5. 通过 ADB 安装到手机（可选）
手机开启「开发者选项 → USB 调试」与「USB 安装」并连接电脑后：
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
也可直接将 `app-debug.apk` 通过文件传输发送到手机点击安装；公开正式版本将陆续发布至本仓库的 **GitHub Releases**。

## 🌿 Git 分支与开发规范
- 主分支为 `main`，当前最新完成版本为 `v0.1.4`。
- 后续开发新功能（如加密图文备忘录或 AI 智能管家）请从 `main` 创建功能分支：
  ```bash
  git checkout -b feature/encrypted-memo
  ```
  开发测试通过后合并回 `main`。
- 提交信息遵循 `feat:` / `fix:` / `docs:` / `refactor:` 规范，严禁提交 `local.properties`、`*.keystore` 或任何包含 API Key 的文件。

## 📚 项目文档与开源协议
- [产品需求文档 (docs/PRD.md)](docs/PRD.md)
- [版本变更日志 (docs/CHANGELOG.md)](docs/CHANGELOG.md)
- [后续演进路线图 (docs/ROADMAP.md)](docs/ROADMAP.md)
- [开源协议 (LICENSE)](LICENSE) — MIT License

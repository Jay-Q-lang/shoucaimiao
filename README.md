# 🐱 守财喵（Shoucaimiao）— 全安卓个人订阅管家

「守财喵」是一款面向**全安卓主流品牌手机**（自动识别适配小米/红米 HyperOS、华为 HarmonyOS、荣耀 MagicOS、OPPO/一加/真我 ColorOS、vivo/iQOO OriginOS、三星 One UI、魅族 Flyme 及原生 Android）的个人订阅续费防扣款提醒 App。无后端、无账号体系，所有个人订阅数据 **100% 本地离线存储**（仅在需要多币种换算时拉取公开实时汇率并缓存本机），专注把「提前 3 天精准提醒 + 桌面图标数字角标 + 通知栏一键处理 + 多币种折算」做到极致省心可靠。

## ✨ 核心特性（v0.1.2）
- **全安卓多品牌自动识别适配**：自动识别当前手机品牌与系统，动态匹配自启动/应用启动管理、后台耗电无限制直跳引导与多厂商桌面数字角标同步，发给任何安卓手机的朋友都能开箱即用。
- **首页可折叠分类抽屉 & 10 大分类**：内置影视娱乐、手机号/通信（如境外卡保号）、AI服务、云存储、游戏会员、网络/服务器等丰富分类（支持自定义）；首页顶部采用下拉可折叠分类抽屉面板，不与全面屏返回手势冲突，支持状态与分类灵活组合筛选。
- **二次元 AI 小咪全套视觉**：专属二次元小咪自适应桌面图标、通知栏大头像、底部导航栏贴纸图标，以及空账本与「今天很安全喵」定制插画。
- **首次订阅日自动推算到期日**：照着历史付款账单填入首次开通日，自动按每月/每季/每年/自定义天数无漂移推算下次续费时间与 `anchorDay`（1 月 31 日 → 2 月 28/29 日 → 3 月 31 日绝不漂移），免去手动心算。
- **多币种与半透明实时汇率换算**：支持 `CNY`、`HKD`、`USD`、`JPY`、`EUR`、`GBP`、`TWD`、`SGD`、`MYR`、`KRW`、`TRY` 11 种常用币种；外币旁以半透明样式实时展示 `≈ ¥xx.xx` 人民币折算（含离线汇率缓存兜底），顶栏月均、待扣总额与统计图表统一按人民币精确汇总。
- **猫猫语气分级提醒 & 免开 App 直处**：提前 3 天进入待处理窗口，区分自动续费 / 手动续费 / 免费试用文案；最后一天与当天晚 `20:00` 加急提醒（试用期增加 `12:30` 午间提醒）；高优先级常驻通知附带「已续费」「已取消」「稍后提醒」按钮。
- **本地 JSON 导入导出**：使用系统原生文件选择器备份与恢复（兼容旧版备份格式），换机不丢数据。

## 🛠️ 技术栈与代码分层
- **UI & 语言**：Kotlin 2.0 + Jetpack Compose + Material 3（全中文界面，支持跟随系统/浅色/深色模式）
- **分层结构**：
  - `domain/`：纯 Kotlin 领域模型与核心业务规则（`BillingDateCalculator`、`DueWindowEvaluator`、`OverdueReconciler`、`StatsCalculator`）及全套单元测试
  - `data/`：Room（SQLite）本地数据库、Preferences DataStore 与 `BackupManager` JSON 序列化
  - `notification/`：独立封装的渠道、红米 K80 `HyperOsBadgeManager`、`CatCopywriter`、`AlarmManager` 精准调度、广播接收器与 `WorkManager` 每日兜底
  - `ui/`：首页、新增/编辑页、紧急报告页、统计页、设置页与红米 K80 通知体检页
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
- 主分支为 `main`，当前最新稳定标签为 `v0.1.2`。
- 后续开发新功能（如第二阶段 AI 智能录入）请从 `main` 创建功能分支：
  ```bash
  git checkout -b feature/ai-import
  ```
  开发测试通过后合并回 `main`。
- 提交信息遵循 `feat:` / `fix:` / `docs:` / `refactor:` 规范，严禁提交 `local.properties`、`*.keystore` 或任何包含 API Key 的文件。

## 📚 项目文档与开源协议
- [产品需求文档 (docs/PRD.md)](docs/PRD.md)
- [版本变更日志 (docs/CHANGELOG.md)](docs/CHANGELOG.md)
- [后续演进路线图 (docs/ROADMAP.md)](docs/ROADMAP.md)
- [开源协议 (LICENSE)](LICENSE) — MIT License

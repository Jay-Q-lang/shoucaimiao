# 🐱 守财喵（Shoucaimiao）— 个人离线订阅管家

「守财喵」是一款专为 **红米 K80（小米 HyperOS，Android 15）** 深度调优的自用订阅续费防扣款提醒 App。第一阶段（`v0.1.0`）**100% 纯离线运行**（无后端、无账号、不申请 `INTERNET` 联网权限），专注把「提前 3 天精准提醒 + 桌面图标数字角标 + 通知栏一键处理」做到极致可靠。

## ✨ 核心特性（v0.1.0）
- **月底顺延绝不漂移**：基于 `anchorDay`（锚定日）精确计算月/季/年周期（如 1 月 31 日 → 2 月 28/29 日 → 3 月 31 日；2 月 29 日年订阅闰年自动回归）。
- **猫猫语气分级提醒**：提前 3 天进入待处理窗口，区分自动续费 / 手动续费 / 免费试用文案；最后一天与当天晚 `20:00` 加急提醒，试用订阅额外增加中午 `12:30` 提醒。
- **免开 App 通知栏直处**：高优先级常驻通知附带「已续费」「已取消」「稍后提醒」操作按钮。
- **红米 K80 桌面角标同步**：独立封装 HyperOS 通知与角标模块，每个待处理订阅严格对应一条活跃通知，处理即减、归零即消。
- **紧急报告与极简统计**：一页看清近期合计待扣款与取消路径（安全时展示猫猫「今天很安全喵」）；直观统计月均支出、年度总计、未来 30 天预计扣款与分类占比环形/条形图。
- **红米 K80 专属通知体检**：设置页内含 7 步体检，按序检测并一键跳转通知权限、精准闹钟、省电无限制、小米自启动、桌面角标开关及测试通知发送。
- **离线 JSON 导入导出**：使用系统原生文件选择器备份与恢复（支持合并追加或覆盖替换），换机不丢数据。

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
- 主分支为 `main`，第一阶段稳定基线标签为 `v0.1.0`。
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

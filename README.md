# 🐱 守财喵（Shoucaimiao）— 个人离线订阅管家

「守财喵」是一款专为 **红米 K80（小米 HyperOS，Android 15）** 深度调优的自用订阅续费防扣款提醒 App。第一阶段（`v0.1.0`）**100% 纯离线运行**（无后端、无账号、不申请联网权限），专注把「提前 3 天精准提醒 + 桌面图标角标 + 通知栏一键处理」做到极致可靠。

## ✨ 核心特性
- **月底顺延绝不漂移**：基于 `anchorDay`（锚定日）精确计算月/季/年周期（如 1 月 31 日 → 2 月 28/29 日 → 3 月 31 日；2 月 29 日年订阅闰年自动回归）。
- **猫猫语气分级提醒**：提前 3 天进入待处理窗口，区分自动续费 / 手动续费 / 免费试用文案；最后一天与当天晚 20:00 加急提醒，试用订阅额外增加午间提醒。
- **免开 App 通知栏直处**：常驻高优先级通知附带「已续费」「已取消」「稍后提醒」操作按钮。
- **红米 K80 桌面角标同步**：独立封装 HyperOS 通知与角标模块，每个待处理订阅严格对应一条活跃通知，处理即减、归零即消。
- **紧急报告与极简统计**：一页看清近期合计待扣款与取消路径；直观统计月均支出、年度总计、未来 30 天预计扣款与分类占比。
- **红米 K80 专属通知体检**：7 步检测并直达 HyperOS 通知、精准闹钟、省电无限制、自启动与桌面角标设置。
- **离线 JSON 导入导出**：使用系统原生文件选择器备份恢复，换机不丢数据。

## 🛠️ 技术栈
- **UI & 架构**：Kotlin 2.0 + Jetpack Compose + Material 3（支持深色模式，全中文界面）
- **分层结构**：`data` / `domain` / `notification` / `ui`
- **本地存储**：Room (SQLite) + Preferences DataStore
- **后台可靠调度**：`AlarmManager` 精准闹钟 + `WorkManager` 每日兜底 + `BOOT_COMPLETED` 重启恢复
- **SDK 版本**：`minSdk = 26`，`targetSdk = 35`

## 📦 本地编译 APK 指南

### 1. 环境准备
- **JDK 17**（推荐设置环境变量 `JAVA_HOME` 指向 JDK 17）
- **Android SDK**（需包含 `build-tools 35.0.0` 及 `platforms;android-35` 或 `android-36`）
- 在项目根目录确认 `local.properties` 中已配置本机 SDK 路径（该文件已被 `.gitignore` 忽略，不会提交到 Git）：
  ```properties
  sdk.dir=D\:\\Android\\Sdk
  ```

### 2. 运行单元测试
- **macOS / Linux**：
  ```bash
  ./gradlew testDebugUnitTest
  ```
- **Windows (PowerShell / CMD)**：
  ```powershell
  .\gradlew.bat testDebugUnitTest
  ```

### 3. 编译 Debug APK
- **macOS / Linux**：
  ```bash
  ./gradlew assembleDebug
  ```
- **Windows (PowerShell / CMD)**：
  ```powershell
  .\gradlew.bat assembleDebug
  ```

### 4. APK 输出路径
编译成功后，安装包位于：
```text
app/build/outputs/apk/debug/app-debug.apk
```

## 📚 项目文档
- [产品需求文档 (docs/PRD.md)](docs/PRD.md)
- [版本变更日志 (docs/CHANGELOG.md)](docs/CHANGELOG.md)
- [后续演进路线图 (docs/ROADMAP.md)](docs/ROADMAP.md)

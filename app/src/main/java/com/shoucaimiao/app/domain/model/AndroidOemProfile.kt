package com.shoucaimiao.app.domain.model

import android.os.Build

enum class AndroidOemFamily {
    XIAOMI,
    HUAWEI,
    HONOR,
    OPPO,
    VIVO,
    SAMSUNG,
    MEIZU,
    GENERIC
}

data class AndroidOemProfile(
    val family: AndroidOemFamily,
    val brandDisplayName: String,
    val deviceSummary: String,
    val healthCheckSummaryHint: String,
    val batteryDescription: String,
    val batterySecondaryButtonLabel: String,
    val autostartTitle: String,
    val autostartDescription: String,
    val autostartButtonLabel: String,
    val autostartConfirmLabel: String,
    val badgeGuideDescription: String,
    val recentTaskLockTitle: String,
    val recentTaskLockGuide: String
)

object AndroidOemResolver {

    fun currentDevice(language: ResolvedLanguage = ResolvedLanguage.ZH): AndroidOemProfile = resolve(
        manufacturer = Build.MANUFACTURER ?: "",
        brand = Build.BRAND ?: "",
        model = Build.MODEL ?: "",
        androidRelease = Build.VERSION.RELEASE ?: "",
        language = language
    )

    fun resolve(
        manufacturer: String,
        brand: String,
        model: String,
        androidRelease: String,
        language: ResolvedLanguage = ResolvedLanguage.ZH
    ): AndroidOemProfile {
        val mfgLower = manufacturer.trim().lowercase()
        val brandLower = brand.trim().lowercase()
        val combined = "$mfgLower $brandLower"

        val family = when {
            listOf("xiaomi", "redmi", "poco", "blackshark").any { combined.contains(it) } ->
                AndroidOemFamily.XIAOMI
            combined.contains("hihonor") || combined.contains("honor") ->
                AndroidOemFamily.HONOR
            combined.contains("huawei") ->
                AndroidOemFamily.HUAWEI
            listOf("oppo", "oneplus", "realme", "oplus").any { combined.contains(it) } ->
                AndroidOemFamily.OPPO
            listOf("vivo", "iqoo").any { combined.contains(it) } ->
                AndroidOemFamily.VIVO
            combined.contains("samsung") ->
                AndroidOemFamily.SAMSUNG
            combined.contains("meizu") ->
                AndroidOemFamily.MEIZU
            else ->
                AndroidOemFamily.GENERIC
        }

        val isEn = language == ResolvedLanguage.EN
        val displayBrandPrefix = brand.trim().ifBlank { manufacturer.trim().ifBlank { "Android" } }
        val cleanModel = model.trim().ifBlank { if (isEn) "Smartphone" else "智能手机" }
        val modelWithBrand = if (
            cleanModel.lowercase().startsWith(displayBrandPrefix.lowercase()) ||
            (mfgLower.isNotBlank() && cleanModel.lowercase().startsWith(mfgLower))
        ) {
            cleanModel
        } else {
            "$displayBrandPrefix $cleanModel"
        }
        val osSuffix = if (androidRelease.isNotBlank()) "Android ${androidRelease.trim()}" else "Android"
        val deviceSummary = "$modelWithBrand · $osSuffix"

        if (isEn) {
            return resolveEnglishProfile(family, deviceSummary)
        }

        return when (family) {
            AndroidOemFamily.XIAOMI -> AndroidOemProfile(
                family = family,
                brandDisplayName = "小米 / 红米 (HyperOS · MIUI)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为小米 / 红米设备。澎湃 OS / MIUI 后台管控较严格，按顺序将下方 6 项打上 ✓，守财喵即可准点弹窗并显示桌面数字角标喵！",
                batteryDescription = "先点击允许忽略电池优化，再进入省电策略将「守财喵」设为「无限制」，防止息屏后被系统清理。",
                batterySecondaryButtonLabel = "第2步：打开省电策略（选「无限制」）",
                autostartTitle = "开启「后台自启动」权限",
                autostartDescription = "重启手机或清理后台后，需开启「后台自启动」才能自动恢复闹钟与常驻提醒（若未直接进入列表，请在应用信息 -> 省电与电池 / 权限管理中开启自启动）。",
                autostartButtonLabel = "点击跳转自启动管理",
                autostartConfirmLabel = "我已在系统中开启「自启动」",
                badgeGuideDescription = "进入通知设置开启「桌面图标角标」，并在系统「设置 -> 通知与状态栏 -> 桌面图标角标」中确认选择显示「数字」。",
                recentTaskLockTitle = "在最近任务里「长按/下拉锁定」本 App",
                recentTaskLockGuide = "操作方法：从屏幕底部上滑悬停进入多任务界面 -> 长按或下拉「守财喵」卡片 -> 点击「小锁图标 🔒」出现锁头标志，一键清理时就不会误杀本喵啦！"
            )

            AndroidOemFamily.HUAWEI -> AndroidOemProfile(
                family = family,
                brandDisplayName = "华为 (HarmonyOS · EMUI)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为华为设备。请重点在手机管家「应用启动管理」中改为手动管理并开启全部三项后台开关，确保到期准点提醒与桌面数字角标生效喵！",
                batteryDescription = "允许「守财喵」忽略电池优化，避免长时间息屏后延迟闹钟唤醒。",
                batterySecondaryButtonLabel = "打开电池优化白名单列表",
                autostartTitle = "应用启动管理改为「手动管理」（开启三项开关）",
                autostartDescription = "进入手机管家 -> 应用启动管理 -> 找到「守财喵」，关闭自动管理，手动开启「允许自启动」「允许关联启动」「允许后台活动」三项开关。",
                autostartButtonLabel = "点击跳转华为应用启动管理",
                autostartConfirmLabel = "我已改为「手动管理」并开启三项后台开关",
                badgeGuideDescription = "长按桌面空白处 -> 桌面设置 -> 图标角标 -> 选择「数字角标」模式，并开启「守财喵」的角标开关。",
                recentTaskLockTitle = "在多任务界面「下拉卡片加锁」",
                recentTaskLockGuide = "操作方法：上滑悬停打开多任务后台 -> 找到「守财喵」卡片向下拉动 -> 卡片顶部出现「小锁 🔒」图标即锁定成功喵！"
            )

            AndroidOemFamily.HONOR -> AndroidOemProfile(
                family = family,
                brandDisplayName = "荣耀 (MagicOS)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为荣耀 MagicOS 设备。请在应用启动管理中改为手动管理并允许自启动与后台活动，保证准时提醒与桌面数字角标同步喵！",
                batteryDescription = "允许「守财喵」忽略电池优化，防止息屏进入深度省电导致提醒延迟。",
                batterySecondaryButtonLabel = "打开电池优化设置",
                autostartTitle = "应用启动管理改为「手动管理」",
                autostartDescription = "进入系统管家 / 设置 -> 应用 -> 应用启动管理 -> 找到「守财喵」改为手动管理，开启「允许自启动」「允许后台活动」。",
                autostartButtonLabel = "点击跳转荣耀应用启动管理",
                autostartConfirmLabel = "我已改为「手动管理」并允许自启动与后台活动",
                badgeGuideDescription = "在系统「设置 -> 通知和状态栏 -> 桌面图标角标 -> 角标显示方式」中选择「数字角标」，并打开守财喵开关。",
                recentTaskLockTitle = "在多任务界面「下拉卡片加锁」",
                recentTaskLockGuide = "操作方法：底部上滑悬停进入多任务列表 -> 将「守财喵」卡片向下拉动，直到右上角显示「小锁 🔒」标志即可。"
            )

            AndroidOemFamily.OPPO -> AndroidOemProfile(
                family = family,
                brandDisplayName = "OPPO / 一加 / 真我 (ColorOS)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为 ColorOS 系设备（OPPO / 一加 / realme）。开启自启动与完全后台行为后，到期提醒与桌面角标即可稳定运行喵！",
                batteryDescription = "允许忽略电池优化，并在「耗电管理」中开启「允许完全后台行为」。",
                batterySecondaryButtonLabel = "打开电池与耗电管理",
                autostartTitle = "开启「允许自启动」与「允许完全后台行为」",
                autostartDescription = "进入应用详情 -> 耗电管理（或手机管家 -> 自启动管理），开启「允许自启动」及「允许完全后台行为」。",
                autostartButtonLabel = "点击跳转自启动 / 应用耗电设置",
                autostartConfirmLabel = "我已开启「自启动」与「完全后台行为」",
                badgeGuideDescription = "进入「设置 -> 通知与状态栏 -> 桌面角标」，将角标样式设为「数字」（或数字与圆点），并在守财喵通知设置中允许桌面角标。",
                recentTaskLockTitle = "在最近任务菜单中点击「锁定」",
                recentTaskLockGuide = "操作方法：上滑悬停进入最近任务 -> 点击「守财喵」卡片右上角的「⋮」菜单 -> 选择「锁定」出现小锁图标即可喵！"
            )

            AndroidOemFamily.VIVO -> AndroidOemProfile(
                family = family,
                brandDisplayName = "vivo / iQOO (OriginOS)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为 vivo / iQOO 设备。在 OriginOS 中开启自启动并将后台耗电设为「允许后台高耗电」，即可确保提醒从不漏发喵！",
                batteryDescription = "允许忽略系统电池优化，并在电池后台耗电管理中允许后台高耗电运行。",
                batterySecondaryButtonLabel = "打开后台耗电管理",
                autostartTitle = "开启「自启动」与「允许后台高耗电」",
                autostartDescription = "1) 在应用权限中开启「自启动」；2) 在系统「设置 -> 电池 -> 后台耗电管理」中将守财喵设为「允许后台高耗电」。",
                autostartButtonLabel = "点击跳转自启动 / 权限设置",
                autostartConfirmLabel = "我已开启「自启动」与「允许后台高耗电」",
                badgeGuideDescription = "进入「设置 -> 通知与状态栏 -> 桌面图标角标」选择「数字」，并在守财喵通知设置中打开桌面图标角标。",
                recentTaskLockTitle = "在后台多任务中「锁定」卡片",
                recentTaskLockGuide = "操作方法：上滑悬停进入后台多任务 -> 点击「守财喵」卡片顶部的名称或小箭头 -> 选择「锁定」即可防止一键加速误清理喵！"
            )

            AndroidOemFamily.SAMSUNG -> AndroidOemProfile(
                family = family,
                brandDisplayName = "三星 (One UI)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为三星 One UI 设备。将电池策略设为「不受限制」并确认未加入深度休眠应用列表，即可准时收到提醒与数字角标喵！",
                batteryDescription = "允许忽略电池优化，并在应用信息 -> 电池中选择「不受限制（Unrestricted）」。",
                batterySecondaryButtonLabel = "打开电池优化设置",
                autostartTitle = "移出「深度休眠应用」并允许后台运行",
                autostartDescription = "在系统「设置 -> 电池 -> 后台使用限制 -> 从不自动休眠应用」中添加守财喵，防止 One UI 自动冻结长期未打开的提醒服务。",
                autostartButtonLabel = "点击打开电池与设备维护 / 应用详情",
                autostartConfirmLabel = "我已将电池设为「不受限制」且未休眠",
                badgeGuideDescription = "进入「设置 -> 通知 -> 高级设置 -> 应用图标标记」，开启并选择「数字」样式。",
                recentTaskLockTitle = "在最近任务选择「保持打开」",
                recentTaskLockGuide = "操作方法：打开最近使用的应用界面 -> 点击「守财喵」卡片正上方的圆形应用图标 -> 点击「保持打开」即可锁定在后台喵！"
            )

            AndroidOemFamily.MEIZU -> AndroidOemProfile(
                family = family,
                brandDisplayName = "魅族 (Flyme)",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别为魅族 Flyme 设备。在手机管家中允许后台运行与自启动后，即可准时接收续费预警喵！",
                batteryDescription = "允许忽略电池优化，防止待机休眠清理定时服务。",
                batterySecondaryButtonLabel = "打开电池优化列表",
                autostartTitle = "开启手机管家「允许后台运行 / 自启动」",
                autostartDescription = "进入手机管家 -> 权限管理 -> 后台管理，将守财喵设为「允许后台运行」。",
                autostartButtonLabel = "点击跳转魅族后台管理",
                autostartConfirmLabel = "我已设为「允许后台运行」",
                badgeGuideDescription = "在桌面设置与守财喵通知设置中开启「桌面角标」开关。",
                recentTaskLockTitle = "在多任务界面「下拉锁定」",
                recentTaskLockGuide = "操作方法：打开多任务卡片列表 -> 下拉或长按「守财喵」卡片点击锁定图标，避免清理内存时关闭提醒服务。"
            )

            AndroidOemFamily.GENERIC -> AndroidOemProfile(
                family = family,
                brandDisplayName = "通用 Android 设备",
                deviceSummary = deviceSummary,
                healthCheckSummaryHint = "已自动识别当前 Android 设备。按顺序开启通知、精准闹钟与无限制电池权限，守财喵即可稳定守护每一笔订阅到期日喵！",
                batteryDescription = "允许忽略电池优化，并在应用信息 -> 应用电池使用量中选择「无限制」，避免 Doze 休眠延迟提醒。",
                batterySecondaryButtonLabel = "打开系统电池优化设置",
                autostartTitle = "允许后台自启动 / 关闭闲置权限自动移除",
                autostartDescription = "进入应用详情页，开启「允许后台活动 / 自启动」（若有），并关闭「暂停未使用的应用活动 / 自动移除权限」开关。",
                autostartButtonLabel = "点击打开应用详情检查",
                autostartConfirmLabel = "我已允许后台运行并关闭闲置冻结",
                badgeGuideDescription = "在桌面启动器设置与本应用通知设置中开启「通知圆点 / 桌面图标角标」。",
                recentTaskLockTitle = "避免在后台任务中强行停止本应用",
                recentTaskLockGuide = "如系统多任务界面支持卡片加锁（长按应用图标或下拉卡片出现 🔒），建议锁定「守财喵」以获得最高提醒可靠性喵！"
            )
        }
    }

    private fun resolveEnglishProfile(
        family: AndroidOemFamily,
        deviceSummary: String
    ): AndroidOemProfile = when (family) {
        AndroidOemFamily.XIAOMI -> AndroidOemProfile(
            family = family,
            brandDisplayName = "Xiaomi / Redmi (HyperOS · MIUI)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected Xiaomi / Redmi device. HyperOS / MIUI restricts background alarms strictly — complete the 6 checks below so PennyCat alerts on time with accurate launcher badges, meow!",
            batteryDescription = "First allow ignoring battery optimizations, then set PennyCat's Battery Saver policy to 'No restrictions' so reminders are never killed when the screen is off.",
            batterySecondaryButtonLabel = "Step 2: Open Battery Saver (select 'No restrictions')",
            autostartTitle = "Enable Background Autostart",
            autostartDescription = "Required to restore alarms and ongoing reminders after reboot or RAM cleanup (if not opened directly, enable Autostart under App Info -> Battery / Permissions).",
            autostartButtonLabel = "Open Autostart Manager",
            autostartConfirmLabel = "I have enabled Autostart in system settings",
            badgeGuideDescription = "Enable 'App icon badges' in notification settings, and verify 'Number' style under Settings -> Notifications & status bar -> App icon badges.",
            recentTaskLockTitle = "Lock PennyCat in Recent Apps",
            recentTaskLockGuide = "Swipe up and hold to open Recents -> long-press or pull down the PennyCat card -> tap the Lock icon 🔒 so 'Clear All' won't stop reminders!"
        )

        AndroidOemFamily.HUAWEI -> AndroidOemProfile(
            family = family,
            brandDisplayName = "Huawei (HarmonyOS · EMUI)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected Huawei device. Switch PennyCat to manual management in App Launch and enable all three background toggles for reliable alerts and numeric badges, meow!",
            batteryDescription = "Allow PennyCat to ignore battery optimizations so screen-off Doze won't delay renewal alarms.",
            batterySecondaryButtonLabel = "Open Battery Optimization Whitelist",
            autostartTitle = "Set App Launch to 'Manage manually' (all 3 toggles ON)",
            autostartDescription = "Open System Manager -> App Launch -> find PennyCat, turn off Manage automatically, and enable 'Auto-launch', 'Secondary launch', and 'Run in background'.",
            autostartButtonLabel = "Open Huawei App Launch",
            autostartConfirmLabel = "I switched to manual launch with all 3 toggles ON",
            badgeGuideDescription = "Pinch/long-press home screen -> Home settings -> App icon badges -> select 'Numbers' and enable PennyCat.",
            recentTaskLockTitle = "Pull Down Card to Lock in Recents",
            recentTaskLockGuide = "Open Recents -> pull down the PennyCat card until a small Lock icon 🔒 appears at the top!"
        )

        AndroidOemFamily.HONOR -> AndroidOemProfile(
            family = family,
            brandDisplayName = "HONOR (MagicOS)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected HONOR MagicOS device. Switch App Launch to manual management with Auto-launch & Run in background enabled for punctual alerts and numeric badges, meow!",
            batteryDescription = "Allow PennyCat to ignore battery optimizations to prevent deep sleep delays.",
            batterySecondaryButtonLabel = "Open Battery Optimization Settings",
            autostartTitle = "Set App Launch to 'Manage manually'",
            autostartDescription = "Go to System Manager / Settings -> Apps -> App Launch -> switch PennyCat to manual and enable 'Auto-launch' & 'Run in background'.",
            autostartButtonLabel = "Open HONOR App Launch",
            autostartConfirmLabel = "I enabled manual launch & background running",
            badgeGuideDescription = "Under Settings -> Notifications & status bar -> App icon badges -> Badge display mode, choose 'Numbers' and enable PennyCat.",
            recentTaskLockTitle = "Pull Down Card to Lock in Recents",
            recentTaskLockGuide = "Swipe up and hold for Recents -> pull down the PennyCat card until the Lock icon 🔒 appears."
        )

        AndroidOemFamily.OPPO -> AndroidOemProfile(
            family = family,
            brandDisplayName = "OPPO / OnePlus / realme (ColorOS)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected ColorOS-family device (OPPO / OnePlus / realme). Enable Auto-launch and Allow background activity so renewal alerts and badges stay reliable, meow!",
            batteryDescription = "Allow ignoring battery optimizations and enable 'Allow background activity' under Battery usage.",
            batterySecondaryButtonLabel = "Open Battery & Power Management",
            autostartTitle = "Enable 'Auto-launch' & 'Allow background activity'",
            autostartDescription = "Go to App Info -> Battery usage (or Phone Manager -> Auto-launch) and turn on both 'Auto-launch' and 'Allow background activity'.",
            autostartButtonLabel = "Open Auto-launch / Battery Usage",
            autostartConfirmLabel = "I enabled Auto-launch & background activity",
            badgeGuideDescription = "Go to Settings -> Notifications & status bar -> App icon badges, choose 'Number', and enable badges for PennyCat.",
            recentTaskLockTitle = "Tap 'Lock' in Recent Apps Menu",
            recentTaskLockGuide = "Open Recents -> tap the '⋮' menu at the top-right of the PennyCat card -> select 'Lock'!"
        )

        AndroidOemFamily.VIVO -> AndroidOemProfile(
            family = family,
            brandDisplayName = "vivo / iQOO (OriginOS)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected vivo / iQOO device. Enable Autostart and allow High background power usage in OriginOS so reminders never miss a beat, meow!",
            batteryDescription = "Allow ignoring battery optimizations and permit background power usage in system battery settings.",
            batterySecondaryButtonLabel = "Open Background Power Settings",
            autostartTitle = "Enable 'Autostart' & 'High background power usage'",
            autostartDescription = "1) Enable 'Autostart' in App Permissions; 2) Under Settings -> Battery -> Background power consumption, allow PennyCat to run unrestricted.",
            autostartButtonLabel = "Open Autostart / Permissions",
            autostartConfirmLabel = "I enabled Autostart & background power",
            badgeGuideDescription = "Go to Settings -> Notifications & status bar -> Home screen app icon badge, select 'Number', and enable PennyCat.",
            recentTaskLockTitle = "Lock Card in Recent Tasks",
            recentTaskLockGuide = "Open Recents -> tap the app header/arrow above PennyCat -> choose 'Lock' to protect it from RAM boost!"
        )

        AndroidOemFamily.SAMSUNG -> AndroidOemProfile(
            family = family,
            brandDisplayName = "Samsung (One UI)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected Samsung One UI device. Set Battery to 'Unrestricted' and keep PennyCat out of Deep sleeping apps for reliable alerts and numeric badges, meow!",
            batteryDescription = "Allow ignoring battery optimizations and select 'Unrestricted' under App Info -> Battery.",
            batterySecondaryButtonLabel = "Open Battery Optimization Settings",
            autostartTitle = "Exclude from 'Deep sleeping apps' & set Unrestricted",
            autostartDescription = "Under Settings -> Battery -> Background usage limits -> Never auto sleeping apps, add PennyCat so One UI never freezes scheduled reminders.",
            autostartButtonLabel = "Open Battery & Device Care / App Info",
            autostartConfirmLabel = "Battery is set to Unrestricted & Never sleeping",
            badgeGuideDescription = "Go to Settings -> Notifications -> Advanced settings -> App icon badges, enable it and choose 'Number'.",
            recentTaskLockTitle = "Select 'Keep open' in Recent Apps",
            recentTaskLockGuide = "Open Recents -> tap the round PennyCat icon above the card -> tap 'Keep open' to pin it in background!"
        )

        AndroidOemFamily.MEIZU -> AndroidOemProfile(
            family = family,
            brandDisplayName = "Meizu (Flyme)",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected Meizu Flyme device. Allow background running and autostart in Phone Manager to receive renewal alerts on time, meow!",
            batteryDescription = "Allow ignoring battery optimizations so standby sleep won't clear scheduled alarms.",
            batterySecondaryButtonLabel = "Open Battery Optimization List",
            autostartTitle = "Allow Background Running / Autostart",
            autostartDescription = "Open Phone Manager -> Permissions -> Background management and set PennyCat to 'Allow running in background'.",
            autostartButtonLabel = "Open Meizu Background Manager",
            autostartConfirmLabel = "I allowed running in background",
            badgeGuideDescription = "Enable app icon badges in both Home launcher settings and PennyCat notification settings.",
            recentTaskLockTitle = "Pull Down to Lock in Recents",
            recentTaskLockGuide = "Open Recents -> pull down or long-press the PennyCat card to lock it against memory cleanup."
        )

        AndroidOemFamily.GENERIC -> AndroidOemProfile(
            family = family,
            brandDisplayName = "Standard Android Device",
            deviceSummary = deviceSummary,
            healthCheckSummaryHint = "Detected Android device. Grant Notifications, Exact Alarms, and Unrestricted Battery in order so PennyCat guards every subscription due date, meow!",
            batteryDescription = "Allow ignoring battery optimizations and select 'Unrestricted' under App Info -> App battery usage to prevent Doze delays.",
            batterySecondaryButtonLabel = "Open System Battery Optimization",
            autostartTitle = "Allow Background Usage & Disable Unused App Hibernation",
            autostartDescription = "In App Info, enable background activity / autostart (if available) and turn off 'Pause app activity if unused'.",
            autostartButtonLabel = "Open App Info",
            autostartConfirmLabel = "I enabled background usage & disabled hibernation",
            badgeGuideDescription = "Enable Notification dots / App icon badges in both Launcher settings and PennyCat notification settings.",
            recentTaskLockTitle = "Avoid Force-Stopping PennyCat",
            recentTaskLockGuide = "If your Recents screen supports card locking (long-press app icon or pull down card for 🔒), lock PennyCat for maximum reliability!"
        )
    }
}

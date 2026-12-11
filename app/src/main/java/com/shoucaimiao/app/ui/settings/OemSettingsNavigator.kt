package com.shoucaimiao.app.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shoucaimiao.app.domain.model.AndroidOemFamily
import com.shoucaimiao.app.domain.model.AndroidOemResolver
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.notification.NotificationChannelHelper

/**
 * 全安卓品牌系统权限检测与各厂商管家（自启动 / 电池无限制 / 通知渠道）精准跳转工具。
 * 所有厂商定制页面均带多级候选 Intent 与标准应用详情页安全回退，确保在任何 Android 机型上绝不崩溃。
 */
object OemSettingsNavigator {

    fun isNotificationGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isExactAlarmGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        launchWithFallback(context, intent)
    }

    fun openUrgentChannelSettings(
        context: Context,
        language: ResolvedLanguage = AppLanguage.SYSTEM.resolveEffective()
    ) {
        NotificationChannelHelper.ensureChannelsCreated(context, language)
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(
                Settings.EXTRA_CHANNEL_ID,
                NotificationChannelHelper.CHANNEL_URGENT_SUBSCRIPTION
            )
        }
        launchWithFallback(context, intent) {
            openNotificationSettings(context)
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            launchWithFallback(context, intent)
        } else {
            openAppDetails(context)
        }
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        val directRequest = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        launchWithFallback(context, directRequest) {
            openOemBatterySaverSettings(context)
        }
    }

    fun openOemBatterySaverSettings(
        context: Context,
        language: ResolvedLanguage = AppLanguage.SYSTEM.resolveEffective()
    ) {
        val family = AndroidOemResolver.currentDevice(language).family
        val appLabel = if (language == ResolvedLanguage.EN) "PennyCat" else "守财喵"
        val candidates = when (family) {
            AndroidOemFamily.XIAOMI -> listOf(
                Intent().apply {
                    component = ComponentName(
                        "com.miui.powerkeeper",
                        "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                    )
                    putExtra("package_name", context.packageName)
                    putExtra("package_label", appLabel)
                }
            )
            AndroidOemFamily.OPPO -> listOf(
                componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerConsumptionActivity"),
                componentIntent("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity")
            )
            AndroidOemFamily.VIVO -> listOf(
                componentIntent("com.vivo.abe", "com.vivo.applicationbehaviorengine.ui.HighPowerConsumptionActivity")
            )
            AndroidOemFamily.SAMSUNG -> listOf(
                componentIntent("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                componentIntent("com.samsung.android.sm_cn", "com.samsung.android.sm.ui.battery.BatteryActivity")
            )
            else -> emptyList()
        }

        for (candidate in candidates) {
            if (tryStartActivity(context, candidate)) return
        }
        val standardList = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        launchWithFallback(context, standardList)
    }

    fun openOemAutostartSettings(context: Context) {
        val family = AndroidOemResolver.currentDevice().family
        val candidates: List<Intent> = when (family) {
            AndroidOemFamily.XIAOMI -> listOf(
                componentIntent(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                ),
                Intent("miui.intent.action.OP_AUTO_START").apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                },
                Intent().apply {
                    component = ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.permissions.PermissionsEditorActivity"
                    )
                    putExtra("extra_pkgname", context.packageName)
                }
            )

            AndroidOemFamily.HUAWEI -> listOf(
                componentIntent(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                ),
                componentIntent(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"
                ),
                componentIntent(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.optimize.process.ProtectActivity"
                )
            )

            AndroidOemFamily.HONOR -> listOf(
                componentIntent(
                    "com.hihonor.systemmanager",
                    "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                ),
                componentIntent(
                    "com.hihonor.systemmanager",
                    "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity"
                ),
                componentIntent(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                )
            )

            AndroidOemFamily.OPPO -> listOf(
                componentIntent(
                    "com.oplus.safecenter",
                    "com.oplus.safecenter.startupapp.StartupAppListActivity"
                ),
                componentIntent(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                ),
                componentIntent(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.startupapp.StartupAppListActivity"
                ),
                componentIntent(
                    "com.oneplus.security",
                    "com.oneplus.security.chainlaunch.view.ChainLaunchAppListAct"
                )
            )

            AndroidOemFamily.VIVO -> listOf(
                componentIntent(
                    "com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                ),
                componentIntent(
                    "com.iqoo.secure",
                    "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"
                ),
                componentIntent(
                    "com.iqoo.secure",
                    "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
                )
            )

            AndroidOemFamily.SAMSUNG -> listOf(
                componentIntent(
                    "com.samsung.android.lool",
                    "com.samsung.android.sm.battery.ui.BatteryActivity"
                ),
                componentIntent(
                    "com.samsung.android.sm_cn",
                    "com.samsung.android.sm.ui.battery.BatteryActivity"
                )
            )

            AndroidOemFamily.MEIZU -> listOf(
                componentIntent("com.meizu.safe", "com.meizu.safe.permission.SmartBGActivity"),
                Intent("com.meizu.safe.security.SHOW_APPSEC").apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    putExtra("packageName", context.packageName)
                }
            )

            AndroidOemFamily.GENERIC -> emptyList()
        }

        for (candidate in candidates) {
            if (tryStartActivity(context, candidate)) return
        }
        openAppDetails(context)
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        tryStartActivity(context, intent)
    }

    private fun componentIntent(pkg: String, cls: String): Intent = Intent().apply {
        component = ComponentName(pkg, cls)
    }

    private fun launchWithFallback(
        context: Context,
        primary: Intent,
        fallback: () -> Unit = { openAppDetails(context) }
    ) {
        if (!tryStartActivity(context, primary)) {
            fallback()
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

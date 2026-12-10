package com.shoucaimiao.app.notification

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.shoucaimiao.app.domain.model.AndroidOemFamily
import com.shoucaimiao.app.domain.model.AndroidOemResolver

/**
 * 全安卓品牌桌面图标数字角标分发器：
 * - 小米 / 红米 (HyperOS · MIUI)：由 [HyperOsBadgeManager] 在每条活跃通知写入 setNumber(1) + extraNotification.messageCount，系统自动汇总活跃通知条数；
 * - 华为 (HarmonyOS · EMUI)：通过 com.huawei.android.launcher ContentProvider 写入 badgenumber；
 * - 荣耀 (MagicOS)：通过 com.hihonor.android.launcher ContentProvider 写入 badgenumber（兼容回退华为接口）；
 * - vivo / iQOO (OriginOS)：发送 launcher.action.CHANGE_APPLICATION_NOTIFICATION_NUM 广播；
 * - OPPO / 一加 / 真我 (ColorOS)：通过 com.android.badge ContentProvider 写入 app_badge_count 并兼容原生通知渠道角标；
 * - 三星 (One UI) / 其他：发送标准 BADGE_COUNT_UPDATE 广播 + Android 8.0+ NotificationChannel 原生角标。
 * 所有厂商专属调用均使用 runCatching 隔离，在任何第三方桌面或权限受限机型上绝不崩溃。
 */
object OemLauncherBadgeHelper {

    private const val LAUNCHER_ACTIVITY = "com.shoucaimiao.app.MainActivity"

    fun updateBadgeCount(context: Context, count: Int) {
        val safeCount = count.coerceAtLeast(0)
        val family = AndroidOemResolver.currentDevice().family
        when (family) {
            AndroidOemFamily.HUAWEI -> applyHuaweiBadge(context, safeCount)
            AndroidOemFamily.HONOR -> {
                if (!applyHonorBadge(context, safeCount)) {
                    applyHuaweiBadge(context, safeCount)
                }
            }
            AndroidOemFamily.VIVO -> applyVivoBadge(context, safeCount)
            AndroidOemFamily.OPPO -> applyOppoBadge(context, safeCount)
            AndroidOemFamily.SAMSUNG -> applySamsungOrLegacyBroadcastBadge(context, safeCount)
            AndroidOemFamily.XIAOMI,
            AndroidOemFamily.MEIZU,
            AndroidOemFamily.GENERIC -> {
                // 小米/魅族/原生 Android 8+ 默认依赖活跃通知渠道角标与 Notification.setNumber
            }
        }
    }

    private fun applyHuaweiBadge(context: Context, count: Int): Boolean = runCatching {
        val bundle = Bundle().apply {
            putString("package", context.packageName)
            putString("class", LAUNCHER_ACTIVITY)
            putInt("badgenumber", count)
        }
        context.contentResolver.call(
            Uri.parse("content://com.huawei.android.launcher.settings/badge/"),
            "change_badge",
            null,
            bundle
        )
        true
    }.getOrDefault(false)

    private fun applyHonorBadge(context: Context, count: Int): Boolean = runCatching {
        val bundle = Bundle().apply {
            putString("package", context.packageName)
            putString("class", LAUNCHER_ACTIVITY)
            putInt("badgenumber", count)
        }
        context.contentResolver.call(
            Uri.parse("content://com.hihonor.android.launcher.settings/badge/"),
            "change_badge",
            null,
            bundle
        )
        true
    }.getOrDefault(false)

    private fun applyVivoBadge(context: Context, count: Int) {
        runCatching {
            val intent = Intent("launcher.action.CHANGE_APPLICATION_NOTIFICATION_NUM").apply {
                putExtra("packageName", context.packageName)
                putExtra("className", LAUNCHER_ACTIVITY)
                putExtra("notificationNum", count)
                addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
            }
            context.sendBroadcast(intent)
        }
    }

    private fun applyOppoBadge(context: Context, count: Int) {
        runCatching {
            val extras = Bundle().apply {
                putInt("app_badge_count", count)
            }
            context.contentResolver.call(
                Uri.parse("content://com.android.badge/badge"),
                "setAppBadgeCount",
                null,
                extras
            )
        }
    }

    private fun applySamsungOrLegacyBroadcastBadge(context: Context, count: Int) {
        runCatching {
            val intent = Intent("android.intent.action.BADGE_COUNT_UPDATE").apply {
                putExtra("badge_count", count)
                putExtra("badge_count_package_name", context.packageName)
                putExtra(
                    "badge_count_class_name",
                    ComponentName(context.packageName, LAUNCHER_ACTIVITY).className
                )
            }
            context.sendBroadcast(intent)
        }
    }
}

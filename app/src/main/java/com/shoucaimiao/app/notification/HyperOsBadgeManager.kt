package com.shoucaimiao.app.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

/**
 * 独立封装的全安卓多品牌（小米 HyperOS / 华为 HarmonyOS / 荣耀 MagicOS / OPPO ColorOS / vivo OriginOS / 三星 One UI / 原生 Android）
 * 状态栏常驻通知与桌面图标数字角标管理模块。
 */
class HyperOsBadgeManager(private val context: Context) {

    private val catAvatarBitmap: Bitmap? by lazy {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_cat_avatar)
        }.getOrNull()
    }

    companion object {
        const val SUBSCRIPTION_NOTIF_BASE_ID = 10_000
        const val SUMMARY_NOTIF_ID = 9_001
        const val TEST_NOTIF_ID = 9_999

        const val EXTRA_OPEN_URGENT_REPORT = "extra_open_urgent_report"
        const val EXTRA_SUBSCRIPTION_ID = "extra_subscription_id"

        const val ACTION_MARK_RENEWED = "com.shoucaimiao.app.action.MARK_RENEWED"
        const val ACTION_MARK_CANCELLED = "com.shoucaimiao.app.action.MARK_CANCELLED"
        const val ACTION_SNOOZE = "com.shoucaimiao.app.action.SNOOZE"
        const val ACTION_DISMISS_TEST = "com.shoucaimiao.app.action.DISMISS_TEST"

        private const val MAIN_ACTIVITY_CLASS = "com.shoucaimiao.app.MainActivity"
        private const val ACTION_RECEIVER_CLASS =
            "com.shoucaimiao.app.notification.receiver.NotificationActionReceiver"

        fun notificationIdFor(subscriptionId: Long): Int =
            SUBSCRIPTION_NOTIF_BASE_ID + (subscriptionId % 1_000_000L).toInt()
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * 同步当前所有订阅的状态栏通知与红米 K80 桌面角标。
     * @param forceAlert 是否触发声音/横幅提醒（定时闹钟到点传 true；App 内部编辑列表同步传 false 避免频繁响铃）。
     */
    fun syncPendingNotifications(
        subscriptions: List<Subscription>,
        today: LocalDate,
        now: Instant = Instant.now(),
        showDailySummary: Boolean = false,
        forceAlert: Boolean = false,
        rateTable: ExchangeRateTable = ExchangeRateTable(),
        language: ResolvedLanguage = AppLanguage.SYSTEM.resolveEffective()
    ) {
        NotificationChannelHelper.ensureChannelsCreated(context, language)
        if (!hasNotificationPermission()) return

        val systemManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notifiableSubs = subscriptions
            .filter { DueWindowEvaluator.shouldShowNotification(it, now, today) }
            .sortedBy { DueWindowEvaluator.daysUntilDue(it, today) }

        val activeTargetIds = notifiableSubs.map { notificationIdFor(it.id) }.toSet()

        // 清理已不再属于待处理（已续费、已取消、稍后提醒、改期或已删除）的历史通知，确保角标精确归位
        for (statusBarNotif in systemManager.activeNotifications) {
            val id = statusBarNotif.id
            if (id >= SUBSCRIPTION_NOTIF_BASE_ID && id !in activeTargetIds) {
                systemManager.cancel(id)
            }
        }

        // 为每个待处理订阅发送/刷新恰好 1 条独立常驻通知
        for (sub in notifiableSubs) {
            postSingleSubscriptionNotification(systemManager, sub, today, forceAlert, rateTable, language)
        }

        // 同步各品牌桌面启动器数字角标（华为/荣耀/vivo/OPPO/三星等）
        OemLauncherBadgeHelper.updateBadgeCount(context, notifiableSubs.size)

        // 每日紧急报告汇总通知（仅在用户开启且有待处理项时发送，使用关闭角标渠道）
        if (showDailySummary && notifiableSubs.isNotEmpty()) {
            postDailySummaryNotification(systemManager, notifiableSubs, forceAlert, rateTable, language)
        } else {
            systemManager.cancel(SUMMARY_NOTIF_ID)
        }
    }

    fun cancelSubscriptionNotification(subscriptionId: Long) {
        val systemManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        systemManager.cancel(notificationIdFor(subscriptionId))
    }

    fun sendTestNotification(
        language: ResolvedLanguage = AppLanguage.SYSTEM.resolveEffective()
    ): Boolean {
        NotificationChannelHelper.ensureChannelsCreated(context, language)
        if (!hasNotificationPermission()) return false
        val isEn = language == ResolvedLanguage.EN

        val systemManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openIntent = buildOpenUrgentReportPendingIntent(requestCode = TEST_NOTIF_ID)
        val dismissIntent = PendingIntent.getBroadcast(
            context,
            TEST_NOTIF_ID,
            Intent(ACTION_DISMISS_TEST).apply {
                component = ComponentName(context.packageName, ACTION_RECEIVER_CLASS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            context,
            NotificationChannelHelper.CHANNEL_URGENT_SUBSCRIPTION
        )
            .setSmallIcon(R.drawable.ic_cat_notification)
            .setLargeIcon(catAvatarBitmap)
            .setContentTitle(
                if (isEn) "🐱 PennyCat Alert Check Passed!" else "🐱 守财喵通知体检成功喵！"
            )
            .setContentText(
                if (isEn) {
                    "Heads-up banner, sound, and home screen numeric badge are ready~"
                } else {
                    "主人，横幅悬浮、提醒铃声与桌面数字角标都准备就绪啦～"
                }
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (isEn) {
                        "Meow! Seeing this notification means permissions work properly. Return to your home screen to check the numeric badge on PennyCat, then tap below to clear~"
                    } else {
                        "主人，如果你看到了这条通知，说明通知权限正常喵！现在可以退回桌面看看「守财喵」图标右上角有没有出现角标，测完点下方按钮即可清除～"
                    }
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setNumber(1)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, if (isEn) "Got it, meow (Clear)" else "收到喵（清除测试）", dismissIntent)
            .build()

        applyMiuiMessageCountIfSupported(notification, 1)
        systemManager.notify(TEST_NOTIF_ID, notification)
        val activeCount = systemManager.activeNotifications.count {
            it.id >= SUBSCRIPTION_NOTIF_BASE_ID || it.id == TEST_NOTIF_ID
        }.coerceAtLeast(1)
        OemLauncherBadgeHelper.updateBadgeCount(context, activeCount)
        return true
    }

    fun cancelTestNotification() {
        val systemManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        systemManager.cancel(TEST_NOTIF_ID)
        val remainingCount = systemManager.activeNotifications.count {
            it.id >= SUBSCRIPTION_NOTIF_BASE_ID
        }
        OemLauncherBadgeHelper.updateBadgeCount(context, remainingCount)
    }

    private fun postSingleSubscriptionNotification(
        systemManager: NotificationManager,
        subscription: Subscription,
        today: LocalDate,
        forceAlert: Boolean,
        rateTable: ExchangeRateTable,
        language: ResolvedLanguage
    ) {
        val notifId = notificationIdFor(subscription.id)
        val copy = CatCopywriter.buildCopy(subscription, today, rateTable, language)
        val isEn = language == ResolvedLanguage.EN
        val openPendingIntent = buildOpenUrgentReportPendingIntent(requestCode = notifId)

        val renewedIntent = buildActionPendingIntent(
            action = ACTION_MARK_RENEWED,
            subscriptionId = subscription.id,
            requestCode = notifId * 10 + 1
        )
        val cancelledIntent = buildActionPendingIntent(
            action = ACTION_MARK_CANCELLED,
            subscriptionId = subscription.id,
            requestCode = notifId * 10 + 2
        )
        val snoozeIntent = buildActionPendingIntent(
            action = ACTION_SNOOZE,
            subscriptionId = subscription.id,
            requestCode = notifId * 10 + 3
        )

        val notification = NotificationCompat.Builder(
            context,
            NotificationChannelHelper.CHANNEL_URGENT_SUBSCRIPTION
        )
            .setSmallIcon(R.drawable.ic_cat_notification)
            .setLargeIcon(catAvatarBitmap)
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.expandedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(!forceAlert)
            .setNumber(1)
            .setContentIntent(openPendingIntent)
            .addAction(0, if (isEn) "Renewed" else "已续费", renewedIntent)
            .addAction(0, if (isEn) "Cancelled" else "已取消", cancelledIntent)
            .addAction(0, if (isEn) "Snooze" else "稍后提醒", snoozeIntent)
            .build()

        notification.flags =
            notification.flags or Notification.FLAG_NO_CLEAR or Notification.FLAG_ONGOING_EVENT
        applyMiuiMessageCountIfSupported(notification, 1)

        systemManager.notify(notifId, notification)
    }

    private fun postDailySummaryNotification(
        systemManager: NotificationManager,
        pendingSubs: List<Subscription>,
        forceAlert: Boolean,
        rateTable: ExchangeRateTable,
        language: ResolvedLanguage
    ) {
        val isEn = language == ResolvedLanguage.EN
        val totalYuan = pendingSubs
            .fold(BigDecimal.ZERO) { acc, sub ->
                acc.add(rateTable.convertCentsToCnyExact(sub.priceCents, sub.currency))
            }
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()

        val notification = NotificationCompat.Builder(
            context,
            NotificationChannelHelper.CHANNEL_DAILY_SUMMARY
        )
            .setSmallIcon(R.drawable.ic_cat_notification)
            .setLargeIcon(catAvatarBitmap)
            .setContentTitle(
                if (isEn) {
                    "🐾 PennyCat Urgent Report: ${pendingSubs.size} due soon"
                } else {
                    "🐾 守财喵紧急报告：${pendingSubs.size} 项订阅待处理"
                }
            )
            .setContentText(
                if (isEn) {
                    "Est. total ¥$totalYuan due soon — tap to review cancel paths~"
                } else {
                    "这几天预计将扣款 ¥$totalYuan 喵，点开查看取消路径并一键处理～"
                }
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setNumber(0)
            .setAutoCancel(true)
            .setOnlyAlertOnce(!forceAlert)
            .setContentIntent(buildOpenUrgentReportPendingIntent(requestCode = SUMMARY_NOTIF_ID))
            .build()

        applyMiuiMessageCountIfSupported(notification, 0)
        systemManager.notify(SUMMARY_NOTIF_ID, notification)
    }

    private fun buildOpenUrgentReportPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent().apply {
            component = ComponentName(context.packageName, MAIN_ACTIVITY_CLASS)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_URGENT_REPORT, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionPendingIntent(
        action: String,
        subscriptionId: Long,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(action).apply {
            component = ComponentName(context.packageName, ACTION_RECEIVER_CLASS)
            putExtra(EXTRA_SUBSCRIPTION_ID, subscriptionId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * 小米 MIUI / HyperOS 兼容增强：尝试为单条通知写入 extraNotification.messageCount。
     * 在 HyperOS 上桌面启动器会将所有活跃通知的 messageCount 相加显示为角标数字。
     */
    private fun applyMiuiMessageCountIfSupported(notification: Notification, count: Int) {
        runCatching {
            val field = notification.javaClass.getDeclaredField("extraNotification")
            val extraNotification = field.get(notification) ?: return
            val method = extraNotification.javaClass.getDeclaredMethod(
                "setMessageCount",
                Int::class.javaPrimitiveType
            )
            method.isAccessible = true
            method.invoke(extraNotification, count)
        }
    }
}

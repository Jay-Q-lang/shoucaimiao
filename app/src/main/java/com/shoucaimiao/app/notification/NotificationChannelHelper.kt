package com.shoucaimiao.app.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/**
 * 独立封装的通知渠道管理模块（针对红米 K80 / 小米 HyperOS / Android 15 调优）。
 */
object NotificationChannelHelper {

    /**
     * 核心待处理订阅提醒渠道：高重要性（横幅悬浮 + 锁屏显示 + 开启桌面图标角标）。
     */
    const val CHANNEL_URGENT_SUBSCRIPTION = "shoucaimiao_urgent_subscription"

    /**
     * 每日紧急报告汇总通知渠道：关闭桌面角标（setShowBadge(false)），避免干扰待处理角标计数。
     */
    const val CHANNEL_DAILY_SUMMARY = "shoucaimiao_daily_summary"

    fun ensureChannelsCreated(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val urgentChannel = NotificationChannel(
            CHANNEL_URGENT_SUBSCRIPTION,
            "订阅到期强提醒（桌面角标）",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "进入3天窗口的待处理订阅独立提醒，支持横幅悬浮、锁屏显示与桌面图标数字角标"
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val summaryChannel = NotificationChannel(
            CHANNEL_DAILY_SUMMARY,
            "每日紧急报告汇总",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "每日汇总提醒，点击直达紧急报告页（不计入桌面数字角标）"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannels(listOf(urgentChannel, summaryChannel))
    }
}

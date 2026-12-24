package com.shoucaimiao.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shoucaimiao.app.notification.receiver.AlarmReceiver
import java.time.Instant

/**
 * AlarmManager 精准闹钟调度器：
 * 优先使用 setExactAndAllowWhileIdle 穿透 Doze 模式准点提醒；
 * 若用户在 Android 14/15 上暂未授予 SCHEDULE_EXACT_ALARM 权限，自动安全降级为 setAndAllowWhileIdle 防止崩溃。
 */
class ReminderScheduler(private val context: Context) : ReminderSchedulePort {

    companion object {
        private const val ALARM_REQUEST_CODE = 8_800
    }

    fun canScheduleExactAlarms(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun scheduleNextAlarm(triggerAt: Instant) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent()
        val triggerMillis = triggerAt.toEpochMilli()

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

package com.shoucaimiao.app.notification.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shoucaimiao.app.ShoucaimiaoApp
import com.shoucaimiao.app.notification.HyperOsBadgeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 处理通知栏上的「已续费」「已扣款记账」「已取消/未扣」「稍后提醒」及测试通知清除按钮，无需打开 App 即可后台直接处理并刷新桌面角标。
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? ShoucaimiaoApp ?: return

        if (action == HyperOsBadgeManager.ACTION_DISMISS_TEST) {
            app.container.badgeManager.cancelTestNotification()
            return
        }

        val subscriptionId = intent.getLongExtra(HyperOsBadgeManager.EXTRA_SUBSCRIPTION_ID, -1L)
        if (subscriptionId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    HyperOsBadgeManager.ACTION_MARK_RENEWED ->
                        app.container.reminderCoordinator.markRenewed(subscriptionId)

                    HyperOsBadgeManager.ACTION_CONFIRM_AUTO_RENEWED ->
                        app.container.reminderCoordinator.confirmAutoRenewalChecked(subscriptionId)

                    HyperOsBadgeManager.ACTION_MARK_CANCELLED ->
                        app.container.reminderCoordinator.markCancelled(subscriptionId)

                    HyperOsBadgeManager.ACTION_SNOOZE ->
                        app.container.reminderCoordinator.snooze(subscriptionId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

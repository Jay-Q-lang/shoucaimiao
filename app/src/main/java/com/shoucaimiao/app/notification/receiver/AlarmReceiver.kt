package com.shoucaimiao.app.notification.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shoucaimiao.app.ShoucaimiaoApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? ShoucaimiaoApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = true)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

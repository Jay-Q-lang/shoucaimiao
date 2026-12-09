package com.shoucaimiao.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shoucaimiao.app.ShoucaimiaoApp
import java.util.concurrent.TimeUnit

/**
 * WorkManager 每日兜底检查任务：防止系统省电策略或极端情况导致精准闹钟丢失。
 */
class DailyFallbackWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ShoucaimiaoApp ?: return Result.success()
        return runCatching {
            app.container.reminderCoordinator.reconcileSyncAndSchedule(forceAlert = false)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "shoucaimiao_daily_fallback_check"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyFallbackWorker>(
                12,
                TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

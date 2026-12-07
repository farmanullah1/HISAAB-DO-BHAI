package com.example.core.prayer.android

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class PrayerTopUpWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        runCatching {
            val req = OneTimeWorkRequestBuilder<PrayerRescheduleWorker>().build()
            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                PrayerAlarmReceiver.WORK_NAME_RESCHEDULE,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME_TOPUP = "prayer-topup"

        fun enqueue(context: Context) {
            runCatching {
                val req = PeriodicWorkRequestBuilder<PrayerTopUpWorker>(12, TimeUnit.HOURS).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME_TOPUP,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            }
        }
    }
}

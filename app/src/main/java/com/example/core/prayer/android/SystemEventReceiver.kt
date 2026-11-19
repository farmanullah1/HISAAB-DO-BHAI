package com.example.core.prayer.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                NotificationChannels.create(context)
                PrayerTopUpWorker.enqueue(context)

                val req = OneTimeWorkRequestBuilder<PrayerRescheduleWorker>().build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    PrayerAlarmReceiver.WORK_NAME_RESCHEDULE,
                    ExistingWorkPolicy.REPLACE,
                    req
                )
            }
        }
    }
}

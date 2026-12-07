package com.example.core.prayer.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.core.finance.android.FinanceReminderScheduler
import com.example.data.database.HisaabDatabase
import com.example.data.repository.RoomSettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                runCatching { NotificationChannels.create(context) }
                runCatching { FinanceReminderScheduler.ensureChannel(context) }
                runCatching { PrayerTopUpWorker.enqueue(context) }

                runCatching {
                    val req = OneTimeWorkRequestBuilder<PrayerRescheduleWorker>().build()
                    WorkManager.getInstance(context).enqueueUniqueWork(
                        PrayerAlarmReceiver.WORK_NAME_RESCHEDULE,
                        ExistingWorkPolicy.REPLACE,
                        req
                    )
                }

                val pending = runCatching { goAsync() }.getOrNull()
                if (pending != null) {
                    val appContext = context.applicationContext
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val db = HisaabDatabase.getInstance(appContext)
                            val store = RoomSettingsStore(db.settingDao())
                            val settings = store.getAll("finance.reminder.")
                            if (settings["finance.reminder.enabled"] == "true") {
                                val timeStr = settings["finance.reminder.time"] ?: "09:00"
                                val parts = timeStr.split(":")
                                val hour = (parts.getOrNull(0)?.toIntOrNull() ?: 9).coerceIn(0, 23)
                                val minute = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
                                FinanceReminderScheduler.scheduleNext(appContext, hour, minute)
                            }
                        } catch (_: Throwable) {
                        } finally {
                            runCatching { pending.finish() }
                        }
                    }
                }
            }
        }
    }
}

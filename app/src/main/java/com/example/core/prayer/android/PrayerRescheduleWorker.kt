package com.example.core.prayer.android

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.core.prayer.PrayerAlarmPlanner
import com.example.core.prayer.PrayerSettings
import com.example.core.prayer.ReminderSettings
import com.example.data.database.HisaabDatabase
import com.example.data.model.toInfo
import com.example.data.model.toRule
import com.example.data.repository.RoomSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId

class PrayerRescheduleWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val db = HisaabDatabase.getInstance(applicationContext)
            val settingsStore = RoomSettingsStore(db.settingDao())
            val settingsMap = settingsStore.getAll("prayer.")
            val prayerSettings = PrayerSettings.fromMap(settingsMap)

            val config = prayerSettings.toConfig()
            if (config == null || !prayerSettings.remindersEnabled) {
                PrayerAlarmScheduler(applicationContext).cancelAll()
                return@withContext Result.success()
            }

            val mosques = db.prayerDao().allMosquesOnce().map { it.toInfo() }
            val rules = db.prayerDao().rulesOnce().map { it.toRule() }

            val reminderSettings = ReminderSettings(
                enabled = prayerSettings.remindersEnabled,
                atStart = prayerSettings.remindAtStart,
                startLeadMin = prayerSettings.startLeadMinutes,
                beforeJamaat = prayerSettings.remindJamaat,
                jamaatLeadMin = prayerSettings.jamaatLeadMinutes,
                prayers = prayerSettings.remindPrayers,
                remindJumuah = prayerSettings.remindJumuah,
                jumuahLeadMin = prayerSettings.jumuahLeadMinutes
            )

            val now = LocalDateTime.now()
            val zone = ZoneId.systemDefault()
            val plan = PrayerAlarmPlanner.plan(now, zone, config, mosques, rules, reminderSettings)
            PrayerAlarmScheduler(applicationContext).apply(plan, zone, prayerSettings.exactAlarms)

            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

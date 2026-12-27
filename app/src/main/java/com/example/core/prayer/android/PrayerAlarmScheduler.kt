package com.example.core.prayer.android

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import com.example.core.prayer.PlannedAlarm
import java.time.ZoneId

class PrayerAlarmScheduler(private val context: Context) {
    private val am = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("prayer_alarm_codes", Context.MODE_PRIVATE)

    fun apply(plan: List<PlannedAlarm>, zone: ZoneId, exact: Boolean) {
        cancelAll()
        if (am == null) return
        val canExact = exact && (
            (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms()) ||
            (Build.VERSION.SDK_INT < 31)
        )
        val codes = HashSet<String>()
        for (a in plan) {
            val pi = pendingIntent(a.requestCode, a, zone)
            val at = a.triggerAt.atZone(zone).toInstant().toEpochMilli()
            val scheduled = runCatching {
                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
                true
            }.getOrElse { cause ->
                if (cause is SecurityException) {
                    runCatching {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                        true
                    }.getOrDefault(false)
                } else {
                    false
                }
            }
            if (scheduled) {
                codes += a.requestCode.toString()
            }
        }
        prefs.edit { putStringSet("codes", codes) }
    }

    fun cancelAll() {
        if (am == null) return
        val defaultZone = ZoneId.systemDefault()
        prefs.getStringSet("codes", emptySet())?.forEach { c ->
            c.toIntOrNull()?.let { code ->
                runCatching { am.cancel(pendingIntent(code, null, defaultZone)) }
            }
        }
        prefs.edit { remove("codes") }
    }

    private fun pendingIntent(code: Int, a: PlannedAlarm?, zone: ZoneId): PendingIntent {
        val i = Intent(context, PrayerAlarmReceiver::class.java).setAction(PrayerAlarmReceiver.ACTION)
        a?.let {
            i.putExtra("prayer", it.displayPrayer.key)
            i.putExtra("kind", it.kind.name)
            i.putExtra("eventAtMillis", it.eventAt.atZone(zone).toInstant().toEpochMilli())
            i.putExtra("mosque", it.mosqueName)
            i.putExtra("lead", it.leadMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            code,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

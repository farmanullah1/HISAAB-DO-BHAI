package com.example.core.prayer.android

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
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
            val pi = pendingIntent(a.requestCode, a)
            val at = a.triggerAt.atZone(zone).toInstant().toEpochMilli()
            try {
                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
            } catch (se: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
            codes += a.requestCode.toString()
        }
        prefs.edit().putStringSet("codes", codes).apply()
    }

    fun cancelAll() {
        if (am == null) return
        prefs.getStringSet("codes", emptySet())?.forEach { c ->
            c.toIntOrNull()?.let { code ->
                am.cancel(pendingIntent(code, null))
            }
        }
        prefs.edit().remove("codes").apply()
    }

    private fun pendingIntent(code: Int, a: PlannedAlarm?): PendingIntent {
        val i = Intent(context, PrayerAlarmReceiver::class.java).setAction(PrayerAlarmReceiver.ACTION)
        a?.let {
            i.putExtra("prayer", it.displayPrayer.key)
            i.putExtra("kind", it.kind.name)
            i.putExtra("eventAtMillis", it.eventAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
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

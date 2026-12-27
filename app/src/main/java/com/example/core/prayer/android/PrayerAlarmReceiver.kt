package com.example.core.prayer.android

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.core.prayer.EventKind
import com.example.core.prayer.Prayer
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return

        val prayerKey = intent.getStringExtra("prayer") ?: return
        val prayer = Prayer.fromKey(prayerKey) ?: return
        val kindStr = intent.getStringExtra("kind") ?: EventKind.START.name
        val kind = try { EventKind.valueOf(kindStr) } catch (_: Exception) { EventKind.START }
        val eventAtMillis = intent.getLongExtra("eventAtMillis", 0L)
        val mosqueName = intent.getStringExtra("mosque")
        val leadMinutes = intent.getIntExtra("lead", 0)

        val hasPostPermission = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val nm = NotificationManagerCompat.from(context)
        if (hasPostPermission && nm.areNotificationsEnabled()) {
            val eventTime = if (eventAtMillis > 0) {
                runCatching {
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(eventAtMillis), ZoneId.systemDefault())
                }.getOrElse { LocalDateTime.now() }
            } else {
                LocalDateTime.now()
            }
            val timeFmt = DateTimeFormatter.ofPattern("h:mm a")
            val formattedTime = eventTime.format(timeFmt)

            val enName = when (prayer) {
                Prayer.FAJR -> context.getString(R.string.prayer_fajr_en)
                Prayer.SUNRISE -> context.getString(R.string.prayer_sunrise_en)
                Prayer.DHUHR -> context.getString(R.string.prayer_dhuhr_en)
                Prayer.ASR -> context.getString(R.string.prayer_asr_en)
                Prayer.MAGHRIB -> context.getString(R.string.prayer_maghrib_en)
                Prayer.ISHA -> context.getString(R.string.prayer_isha_en)
                Prayer.JUMUAH -> context.getString(R.string.prayer_jumuah_en)
            }
            val title = enName
            val text = when (kind) {
                EventKind.START -> "$enName time has started — $formattedTime"
                EventKind.JAMAAT -> {
                    val mName = mosqueName ?: "Mosque"
                    if (leadMinutes > 0) {
                        "$enName jamaat at $formattedTime (in $leadMinutes min) — $mName"
                    } else {
                        "$enName jamaat at $formattedTime — $mName"
                    }
                }
            }

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = "hisaab://prayer".toUri()
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingTap = PendingIntent.getActivity(
                context,
                1001,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRAYER)
                .setSmallIcon(R.drawable.ic_mosque)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingTap)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()

            val notifId = (prayer.ordinal * 10) + (if (kind == EventKind.START) 1 else 2)
            try {
                nm.notify(notifId, notification)
            } catch (_: SecurityException) {
            }
        }

        // Enqueue reschedule worker to keep window full
        runCatching {
            val rescheduleReq = OneTimeWorkRequestBuilder<PrayerRescheduleWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME_RESCHEDULE,
                ExistingWorkPolicy.REPLACE,
                rescheduleReq
            )
        }
    }

    companion object {
        const val ACTION = "com.example.action.PRAYER_ALARM"
        const val WORK_NAME_RESCHEDULE = "prayer-reschedule"
    }
}

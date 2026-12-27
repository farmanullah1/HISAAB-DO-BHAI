package com.example.core.finance.android

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.core.finance.QuietHoursPolicy
import com.example.core.finance.QuietHoursPreset
import com.example.core.money.PkrFormatter
import com.example.data.database.HisaabDatabase
import com.example.data.repository.DueRepository
import com.example.data.repository.RoomSettingsStore
import kotlinx.coroutines.CancellationException
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object FinanceReminderScheduler {
    const val CHANNEL_ID = "finance_reminders"
    const val WORK_NAME = "finance-reminder"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.finance_reminders_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.finance_reminders_channel_desc)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }
    }

    fun scheduleNext(context: Context, hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(safeHour, safeMinute, 0))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val delayMs = Duration.between(now, target).toMillis().coerceAtLeast(1000)

        val req = OneTimeWorkRequestBuilder<FinanceReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun cancel(context: Context) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}

class FinanceReminderWorker(
    ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        return try {
            FinanceReminderScheduler.ensureChannel(context)

            val db = HisaabDatabase.getInstance(context)
            val store = RoomSettingsStore(db.settingDao())
            val settings = store.getAll("finance.reminder.")

            val enabled = settings["finance.reminder.enabled"] == "true"
            val timeStr = settings["finance.reminder.time"] ?: "09:00"
            val showDetails = settings["finance.reminder.showDetails"] == "true"

            val parts = timeStr.split(":")
            val hour = (parts.getOrNull(0)?.toIntOrNull() ?: 9).coerceIn(0, 23)
            val minute = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)

            if (enabled) {
                val todayEpochDay = LocalDate.now().toEpochDay()
                val repo = DueRepository(db.dao())
                val dues = repo.upcomingOnce(fromDay = todayEpochDay, toDay = todayEpochDay, includeOverdue = true, limit = 50)

                val quietPreset = QuietHoursPreset.fromNameOrDefault(
                    context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
                        .getString("quiet_hours_preset", null)
                )
                val inQuietHours = QuietHoursPolicy.isQuietNow(quietPreset)

                val hasPostPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                val notificationsAllowed = hasPostPermission &&
                    NotificationManagerCompat.from(context).areNotificationsEnabled()

                if (dues.isNotEmpty() && notificationsAllowed && !inQuietHours) {
                    val pendingIntent = PendingIntent.getActivity(
                        context,
                        101,
                        Intent(Intent.ACTION_VIEW, "hisaab://dues".toUri())
                            .setClass(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val count = dues.size
                    val genericTitle = context.resources.getQuantityString(R.plurals.finance_reminder_title_generic, count, count)
                    val genericBody = context.getString(R.string.finance_reminder_body_generic)

                    val publicNotif = NotificationCompat.Builder(context, FinanceReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(genericTitle)
                        .setContentText(genericBody)
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .build()

                    val privateBody = if (showDetails) {
                        dues.take(3).joinToString("; ") {
                            val amt = it.amountPaisa?.let { p -> " (${PkrFormatter.format(p)})" } ?: ""
                            "${it.title}$amt"
                        }
                    } else {
                        genericBody
                    }

                    val notif = NotificationCompat.Builder(context, FinanceReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(genericTitle)
                        .setContentText(privateBody)
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setPublicVersion(publicNotif)
                        .build()

                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    try {
                        nm?.notify(2001, notif)
                    } catch (_: SecurityException) {
                    }
                }

                // Always schedule the next day's occurrence
                FinanceReminderScheduler.scheduleNext(context, hour, minute)
            }

            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

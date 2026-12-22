package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object HisaabWidgets {

    suspend fun updateAll(context: Context) {
        runCatching { NextPrayerWidget().updateAll(context) }
        runCatching { TodayPrayersWidget().updateAll(context) }
        runCatching { NeedsWidget().updateAll(context) }
        runCatching { DuesWidget().updateAll(context) }
        runCatching { QuickAddWidget().updateAll(context) }
        runCatching { BalanceBudgetWidget().updateAll(context) }
        runCatching { SalahStreakWidget().updateAll(context) }
    }

    /** Debounced: many writes in a row cause one refresh ~3 s later. */
    fun refreshSoon(context: Context) {
        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "widget-refresh",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                    .setInitialDelay(3, TimeUnit.SECONDS)
                    .build()
            )
        }
    }

    /** Schedules the next refresh just after the next prayer event so the widget never shows a passed prayer as "next". */
    fun scheduleBoundary(context: Context, nextEventAt: LocalDateTime?) {
        runCatching {
            val delayMin = nextEventAt?.let {
                Duration.between(LocalDateTime.now(), it).toMinutes() + 1
            }?.coerceIn(1, 360) ?: 360
            WorkManager.getInstance(context).enqueueUniqueWork(
                "widget-boundary",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                    .setInitialDelay(delayMin, TimeUnit.MINUTES)
                    .build()
            )
        }
    }

    fun ensurePeriodic(context: Context) {
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "widget-periodic",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES).build()
            )
        }
    }
}

class WidgetRefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            HisaabWidgets.updateAll(applicationContext)
            // find the next prayer event (if prayer is configured) and schedule the next boundary refresh
            runCatching { WidgetData.prayer(applicationContext) }.getOrNull()?.snapshot?.next?.at?.let {
                HisaabWidgets.scheduleBoundary(applicationContext, it)
            }
            Result.success()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

package com.example.core.prayer.android

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val CHANNEL_PRAYER = "prayer_reminders"
    const val CHANNEL_FINANCE = "finance_reminders"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return

            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                "Namaz reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for namaz start times and mosque jamaat"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }

            val financeChannel = NotificationChannel(
                CHANNEL_FINANCE,
                "Bills & dues",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for upcoming bills, dues, and installments"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            }

            nm.createNotificationChannel(prayerChannel)
            nm.createNotificationChannel(financeChannel)
        }
    }
}

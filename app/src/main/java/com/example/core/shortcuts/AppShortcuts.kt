package com.example.core.shortcuts

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

object AppShortcuts {

    fun publishDynamicShortcuts(context: Context) {
        try {
            val shortcutExpense = ShortcutInfoCompat.Builder(context, "shortcut_add_expense")
                .setShortLabel("Add expense")
                .setLongLabel("Record new expense")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_chai))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse("hisaab://add/expense")
                    }
                )
                .build()

            val shortcutIncome = ShortcutInfoCompat.Builder(context, "shortcut_add_income")
                .setShortLabel("Add income")
                .setLongLabel("Record incoming money")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_chai))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse("hisaab://add/income")
                    }
                )
                .build()

            val shortcutKarz = ShortcutInfoCompat.Builder(context, "shortcut_add_karz")
                .setShortLabel("Add Karz")
                .setLongLabel("Record debt or loan")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_chai))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse("hisaab://add/karz")
                    }
                )
                .build()

            val shortcutPrayer = ShortcutInfoCompat.Builder(context, "shortcut_prayer")
                .setShortLabel("Namaz times")
                .setLongLabel("Prayer timetable & jamaat")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_mosque))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse("hisaab://prayer")
                    }
                )
                .build()

            ShortcutManagerCompat.setDynamicShortcuts(
                context,
                listOf(shortcutExpense, shortcutIncome, shortcutKarz, shortcutPrayer)
            )
        } catch (e: Exception) {
            // Graceful fallback if shortcuts cannot be published
        }
    }
}

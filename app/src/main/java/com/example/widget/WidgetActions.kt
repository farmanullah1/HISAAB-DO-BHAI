package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity

/** Explicit intent (never exported to other apps); the lock gate consumes the URI after unlock (§7.3). */
fun openApp(context: Context, uri: String): Action = actionStartActivity(
    Intent(Intent.ACTION_VIEW, uri.toUri())
        .setClass(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
)

package com.example.ui.util

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent

/**
 * Unwraps nested [ContextWrapper]s (such as Tint/Theme wrappers) to find the host [Activity].
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

@JvmName("findActivityCompat")
fun findActivity(context: Context): Activity? = context.findActivity()

/**
 * Launches [intent] safely without throwing [android.content.ActivityNotFoundException] or other
 * external-activity failures. Adds [Intent.FLAG_ACTIVITY_NEW_TASK] when called from a non-Activity context.
 */
fun Context.startActivitySafely(
    intent: Intent,
    chooserTitle: String? = null,
    onFailure: ((Throwable) -> Unit)? = null
): Boolean {
    return runCatching {
        val target = if (chooserTitle != null) {
            Intent.createChooser(intent, chooserTitle)
        } else {
            intent
        }
        val activity = findActivity()
        if (activity == null) {
            target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(target)
    }.onFailure { err ->
        onFailure?.invoke(err)
    }.isSuccess
}

fun startActivitySafelyCompat(
    context: Context,
    intent: Intent,
    chooserTitle: String? = null,
    onFailure: ((Throwable) -> Unit)? = null
): Boolean = context.startActivitySafely(intent, chooserTitle, onFailure)

fun Context.showDatePickerSafely(
    year: Int,
    monthZeroIndexed: Int,
    dayOfMonth: Int,
    onDateSet: (year: Int, monthZeroIndexed: Int, dayOfMonth: Int) -> Unit,
    onFailure: ((Throwable) -> Unit)? = null
): Boolean {
    val host = findActivity()
    if (host == null || host.isFinishing || host.isDestroyed) {
        onFailure?.invoke(IllegalStateException("Host activity unavailable"))
        return false
    }
    return runCatching {
        DatePickerDialog(
            host,
            { _, y, m, d -> onDateSet(y, m, d) },
            year,
            monthZeroIndexed,
            dayOfMonth
        ).show()
    }.onFailure { err ->
        onFailure?.invoke(err)
    }.isSuccess
}

fun Context.showTimePickerSafely(
    hourOfDay: Int,
    minute: Int,
    is24HourView: Boolean = false,
    onTimeSet: (hourOfDay: Int, minute: Int) -> Unit,
    onFailure: ((Throwable) -> Unit)? = null
): Boolean {
    val host = findActivity()
    if (host == null || host.isFinishing || host.isDestroyed) {
        onFailure?.invoke(IllegalStateException("Host activity unavailable"))
        return false
    }
    return runCatching {
        TimePickerDialog(
            host,
            { _, h, m -> onTimeSet(h, m) },
            hourOfDay,
            minute,
            is24HourView
        ).show()
    }.onFailure { err ->
        onFailure?.invoke(err)
    }.isSuccess
}

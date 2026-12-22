package com.example.core.finance

import java.time.LocalTime

enum class QuietHoursPreset(
    val label: String,
    val startHour: Int?,
    val endHour: Int?
) {
    OFF("Off", null, null),
    NIGHT("10 PM – 7 AM", 22, 7),
    LATE("11 PM – 6 AM", 23, 6),
    WORK("9 AM – 5 PM", 9, 17);

    companion object {
        fun fromNameOrDefault(raw: String?): QuietHoursPreset =
            entries.firstOrNull { it.name == raw } ?: OFF
    }
}

object QuietHoursPolicy {
    fun isQuietNow(preset: QuietHoursPreset, time: LocalTime = LocalTime.now()): Boolean {
        val start = preset.startHour ?: return false
        val end = preset.endHour ?: return false
        val minuteOfDay = time.hour * 60 + time.minute
        val startMin = start * 60
        val endMin = end * 60
        return if (startMin < endMin) {
            minuteOfDay in startMin until endMin
        } else {
            minuteOfDay >= startMin || minuteOfDay < endMin
        }
    }
}

package com.example.ui.prayer

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.prayer.Prayer
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@StringRes
fun Prayer.enRes(): Int = when (this) {
    Prayer.FAJR -> R.string.prayer_fajr_en
    Prayer.SUNRISE -> R.string.prayer_sunrise_en
    Prayer.DHUHR -> R.string.prayer_dhuhr_en
    Prayer.ASR -> R.string.prayer_asr_en
    Prayer.MAGHRIB -> R.string.prayer_maghrib_en
    Prayer.ISHA -> R.string.prayer_isha_en
    Prayer.JUMUAH -> R.string.prayer_jumuah_en
}

@Composable
fun PrayerName(prayer: Prayer, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(prayer.enRes()),
        style = MaterialTheme.typography.titleMedium,
        color = HisaabTheme.colors.ink,
        modifier = modifier
    )
}

enum class TimeFormatMode {
    SYSTEM, H12, H24;

    companion object {
        fun fromString(str: String?): TimeFormatMode = when (str?.uppercase()) {
            "H12", "12" -> H12
            "H24", "24" -> H24
            else -> SYSTEM
        }
    }
}

fun formatMinute(minuteOfDay: Int, mode: TimeFormatMode, context: Context): String {
    val mod = Math.floorMod(minuteOfDay, 1440)
    val t = LocalTime.of(mod / 60, mod % 60)
    val use24 = when (mode) {
        TimeFormatMode.H24 -> true
        TimeFormatMode.H12 -> false
        TimeFormatMode.SYSTEM -> android.text.format.DateFormat.is24HourFormat(context)
    }
    return t.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", Locale.getDefault()))
}

@Composable
fun MosqueChip(
    mosqueName: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.m))
            .background(HisaabTheme.colors.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = Space.s, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mosque),
            contentDescription = null,
            tint = HisaabTheme.colors.prayer,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = mosqueName,
            style = MaterialTheme.typography.labelMedium,
            color = HisaabTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

package com.example.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerCalculator
import com.example.core.prayer.PrayerConfig
import com.example.ui.components.HisaabSheet
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WeekSheet(
    config: PrayerConfig,
    timeFormatMode: TimeFormatMode,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }

    val days = remember(config) {
        (0L..6L).map { offset ->
            val d = today.plusDays(offset)
            val dayCalc = PrayerCalculator.compute(
                d, config.latitude, config.longitude, zone, config.method, config.madhab, config.adjustments
            )
            d to dayCalc
        }
    }

    HisaabSheet(
        title = stringResource(R.string.week_timetable_title),
        onDismiss = onDismiss
    ) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(HisaabTheme.colors.surfaceVariant.copy(alpha = 0.5f))
                    .padding(vertical = Space.s, horizontal = Space.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(90.dp)
                )
                Text(
                    text = "Fajr",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(72.dp)
                )
                Text(
                    text = "Dhuhr",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(72.dp)
                )
                Text(
                    text = "Asr",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(72.dp)
                )
                Text(
                    text = "Maghrib",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(72.dp)
                )
                Text(
                    text = "Isha",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(72.dp)
                )
            }

            // Table Rows
            days.forEach { (date, prayerDay) ->
                val isToday = date == today
                val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
                val dayFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

                val rowModifier = if (isToday) {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.m))
                        .border(1.dp, HisaabTheme.colors.primary, RoundedCornerShape(Radius.m))
                        .background(HisaabTheme.colors.primary.copy(alpha = 0.08f))
                        .padding(vertical = Space.s, horizontal = Space.s)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.m))
                        .background(HisaabTheme.colors.surface)
                        .padding(vertical = Space.s, horizontal = Space.s)
                }

                Row(
                    modifier = rowModifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.width(90.dp)) {
                        Text(
                            text = date.format(dayFormatter),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) HisaabTheme.colors.primary else HisaabTheme.colors.ink
                        )
                        if (isToday) {
                            Text(
                                text = stringResource(R.string.today_chip),
                                style = MaterialTheme.typography.labelSmall,
                                color = HisaabTheme.colors.primary
                            )
                        }
                    }

                    fun fmt(p: Prayer): String {
                        val min = prayerDay.minutes[p] ?: return "—"
                        return formatMinute(min, timeFormatMode, context)
                    }

                    Text(
                        text = fmt(Prayer.FAJR),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(72.dp)
                    )
                    Text(
                        text = if (isFriday) "Jumu'ah\n${fmt(Prayer.DHUHR)}" else fmt(Prayer.DHUHR),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(72.dp)
                    )
                    Text(
                        text = fmt(Prayer.ASR),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(72.dp)
                    )
                    Text(
                        text = fmt(Prayer.MAGHRIB),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(72.dp)
                    )
                    Text(
                        text = fmt(Prayer.ISHA),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(72.dp)
                    )
                }
            }
        }
    }
}

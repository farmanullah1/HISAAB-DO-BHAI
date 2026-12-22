package com.example.ui.prayer.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.prayer.FastingPhase
import com.example.core.prayer.FastingWindowCalculator
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerRow
import com.example.core.prayer.SalahTrackerEngine
import com.example.core.prayer.SalahTrackerSummary
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgress
import com.example.ui.prayer.PrayerScreenData
import com.example.ui.prayer.TimeFormatMode
import com.example.ui.prayer.enRes
import com.example.ui.prayer.formatMinute
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FastingWindowCard(
    rows: List<PrayerRow>,
    timeFormatMode: TimeFormatMode,
    onShareTimetable: () -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTime = LocalTime.now()
        }
    }
    val fasting = remember(rows, nowTime.hour, nowTime.minute) {
        FastingWindowCalculator.calculate(rows, nowTime)
    } ?: return

    val statusText = when (fasting.phase) {
        FastingPhase.BEFORE_SEHRI ->
            "Sehri ends in ${FastingWindowCalculator.formatDuration(fasting.remainingMinutes)}"
        FastingPhase.FASTING_ACTIVE ->
            "Iftar in ${FastingWindowCalculator.formatDuration(fasting.remainingMinutes)}"
        FastingPhase.AFTER_IFTAR ->
            "Fasting window completed today"
    }

    GlassCard(modifier = Modifier.fillMaxWidth().testTag("fasting_window_card")) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = Icons.Default.WbTwilight,
                        contentDescription = null,
                        tint = colors.prayer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Fasting Window",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                }

                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = colors.prayer.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.prayer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (fasting.phase == FastingPhase.FASTING_ACTIVE) {
                GlassProgress(
                    progress = fasting.progressFraction,
                    indicatorColor = colors.prayer,
                    height = 6.dp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                FastingTimeTile(
                    label = "Sehri Ends (Fajr)",
                    timeText = formatMinute(fasting.sehriEndsMinute, timeFormatMode, context),
                    highlighted = fasting.phase == FastingPhase.BEFORE_SEHRI,
                    modifier = Modifier.weight(1f)
                )
                FastingTimeTile(
                    label = "Iftar (Maghrib)",
                    timeText = formatMinute(fasting.iftarMinute, timeFormatMode, context),
                    highlighted = fasting.phase == FastingPhase.FASTING_ACTIVE,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onShareTimetable,
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Share Daily Timetable",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun FastingTimeTile(
    label: String,
    timeText: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.m))
            .background(if (highlighted) colors.primaryContainer.copy(alpha = 0.45f) else colors.surface)
            .border(
                width = 1.dp,
                color = if (highlighted) colors.prayer.copy(alpha = 0.45f) else colors.outline,
                shape = RoundedCornerShape(Radius.m)
            )
            .padding(horizontal = Space.m, vertical = Space.s)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )
    }
}

@Composable
fun SalahTrackerCard(
    summary: SalahTrackerSummary,
    onToggleSalah: (Prayer) -> Unit
) {
    val colors = HisaabTheme.colors
    val today = LocalDate.now()

    GlassCard(modifier = Modifier.fillMaxWidth().testTag("salah_tracker_card")) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Today's Salah",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = if (summary.todayCount == summary.totalDailyPrayers) {
                            "All 5 prayers completed today"
                        } else {
                            "Tap each prayer after offering"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.currentStreakDays > 0) {
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.accentContainer
                        ) {
                            Text(
                                text = "${summary.currentStreakDays}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                    .testTag("salah_streak_badge")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = if (summary.todayCount == summary.totalDailyPrayers) {
                            colors.income.copy(alpha = 0.16f)
                        } else {
                            colors.prayer.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = "${summary.todayCount}/${summary.totalDailyPrayers}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.todayCount == summary.totalDailyPrayers) colors.income else colors.prayer,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("salah_count_badge")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SalahTrackerEngine.DAILY_PRAYERS.forEach { prayer ->
                    val completed = prayer in summary.todayCompleted
                    val label = SalahTrackerEngine.displayLabel(prayer, today)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .background(if (completed) colors.prayer.copy(alpha = 0.14f) else colors.surface)
                            .border(
                                width = 1.dp,
                                color = if (completed) colors.prayer else colors.outline,
                                shape = RoundedCornerShape(Radius.m)
                            )
                            .clickable { onToggleSalah(prayer) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("salah_toggle_${prayer.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (completed) colors.prayer else colors.surfaceSunken),
                            contentAlignment = Alignment.Center
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "$label completed",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (completed) FontWeight.Bold else FontWeight.Medium,
                            color = if (completed) colors.prayer else colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(colors.surface)
                    .padding(horizontal = Space.m, vertical = Space.s),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last 7 days",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    summary.last7Days.forEach { day ->
                        val dayLetter = day.date.dayOfWeek.name.first().toString()
                        val dotColor = when {
                            day.isComplete -> colors.income
                            day.completedCount > 0 -> colors.prayer.copy(alpha = 0.45f)
                            else -> colors.surfaceSunken
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .then(
                                        if (day.isToday) {
                                            Modifier.border(
                                                1.5.dp,
                                                colors.primary,
                                                CircleShape
                                            )
                                        } else Modifier
                                    )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dayLetter,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (day.isToday) colors.ink else colors.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

fun shareDailyTimetable(
    context: Context,
    data: PrayerScreenData,
    rows: List<PrayerRow>,
    onFailure: (String) -> Unit
) {
    val text = FastingWindowCalculator.formatTimetableShareText(
        cityName = data.settings.cityName,
        gregorianDate = data.todayGregorian,
        hijriDate = data.todayHijri,
        rows = rows,
        prayerLabelProvider = { prayer -> context.getString(prayer.enRes()) },
        timeFormatter = { minute -> formatMinute(minute, data.timeFormatMode, context) }
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Prayer Timetable · ${data.settings.cityName.ifBlank { "Hisaab" }}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    com.example.ui.util.startActivitySafelyCompat(
        context = context,
        intent = intent,
        chooserTitle = "Share Prayer Timetable",
        onFailure = { onFailure("No sharing app found on this device.") }
    )
}

package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R
import com.example.core.prayer.HijriFormatter
import com.example.core.prayer.Prayer
import com.example.core.prayer.RowState
import com.example.ui.prayer.enRes
import com.example.ui.prayer.formatMinute
import java.time.LocalDate

class TodayPrayersWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = runCatching { WidgetData.privacy(context) }
            .getOrElse { WidgetPrivacy(false, false, true) }
        val data = runCatching { WidgetData.prayer(context) }.getOrNull()
        provideContent { TodayPrayersContent(context, data, privacy) }
    }
}

class TodayPrayersWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayPrayersWidget()
}

@Composable
private fun TodayPrayersContent(context: Context, data: PrayerWidgetData?, privacy: WidgetPrivacy) {
    val palette = WidgetColors.palette(privacy.themeStyle)
    val base = GlanceModifier.fillMaxSize()
        .background(palette.canvas)
        .cornerRadius(20.dp)
        .padding(if (privacy.compactMode) 10.dp else 12.dp)
        .clickable(openApp(context, "hisaab://prayer"))

    if (data == null) {
        Column(
            modifier = base,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.prayer_setup_cta_short),
                style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 2
            )
        }
        return
    }

    val hijriStr = if (privacy.showHijri) HijriFormatter.format(data.snapshot.date, data.hijriOffsetDays) else ""
    val headerTitle = when {
        data.cityName.isNotBlank() && hijriStr.isNotBlank() -> "${data.cityName} · $hijriStr"
        hijriStr.isNotBlank() -> hijriStr
        data.cityName.isNotBlank() -> data.cityName
        else -> "Today's Prayers"
    }

    Column(modifier = base) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = if (privacy.compactMode) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(22.dp)
                    .background(palette.rowHighlight)
                    .cornerRadius(7.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_mosque),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.onPrimaryContainer),
                    modifier = GlanceModifier.size(13.dp)
                )
            }
            Spacer(GlanceModifier.width(7.dp))
            Text(
                text = headerTitle,
                style = TextStyle(color = palette.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .size(6.dp)
                    .background(palette.accent)
                    .cornerRadius(3.dp)
            ) {}
        }

        // 5 Daily Prayers (omit SUNRISE)
        val prayerRows = data.snapshot.rows.filter { it.prayer != Prayer.SUNRISE }
        val rowVerticalPad = if (privacy.compactMode) 2.dp else 3.dp
        for (row in prayerRows) {
            val isCurrent = row.state == RowState.CURRENT
            val isNext = row.state == RowState.NEXT

            var rowModifier = GlanceModifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = rowVerticalPad)
            if (isCurrent) {
                rowModifier = rowModifier.background(palette.rowHighlight).cornerRadius(12.dp)
            }

            val pName = context.getString(row.displayPrayer.enRes())
            val prefix = if (isNext) "▶ " else ""
            val startTimeText = row.startMinute?.let { formatMinute(it, data.timeFormat, context) } ?: "--:--"

            val jamaatText = if (row.jamaats.isNotEmpty()) {
                val j = row.jamaats.first()
                val extra = if (row.jamaats.size > 1) " +${row.jamaats.size - 1}" else ""
                "${formatMinute(j.minuteOfDay, data.timeFormat, context)} · ${j.mosqueName}$extra"
            } else {
                context.getString(R.string.prayer_add_mosque_time)
            }

            Row(
                modifier = rowModifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prefix + pName,
                    style = TextStyle(
                        color = when {
                            isCurrent -> palette.onPrimaryContainer
                            isNext -> palette.primary
                            else -> palette.ink
                        },
                        fontSize = 13.sp,
                        fontWeight = if (isCurrent || isNext) FontWeight.Bold else FontWeight.Normal
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = startTimeText,
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = jamaatText,
                    style = TextStyle(
                        color = palette.prayer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

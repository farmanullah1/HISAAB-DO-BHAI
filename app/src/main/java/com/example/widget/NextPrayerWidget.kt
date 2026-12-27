package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R
import com.example.core.prayer.EventKind
import com.example.ui.prayer.enRes
import com.example.ui.prayer.formatMinute

class NextPrayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 60.dp),
            DpSize(180.dp, 110.dp),
            DpSize(250.dp, 110.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = runCatching { WidgetData.privacy(context) }
            .getOrElse { WidgetPrivacy(false, false, true) }
        val data = runCatching { WidgetData.prayer(context) }.getOrNull()
        provideContent { NextPrayerContent(context, data, privacy) }
    }
}

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextPrayerWidget()
}

@Composable
private fun NextPrayerContent(context: Context, data: PrayerWidgetData?, privacy: WidgetPrivacy) {
    val palette = WidgetColors.palette(privacy.themeStyle)
    val size = LocalSize.current
    val wide = size.width >= 250.dp
    val pad = if (privacy.compactMode) 10.dp else 12.dp
    val base = GlanceModifier.fillMaxSize()
        .background(palette.canvas)
        .cornerRadius(20.dp)
        .padding(pad)

    val next = data?.snapshot?.next
    if (data == null || next == null) {
        Column(
            base.clickable(openApp(context, "hisaab://prayer")),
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

    val label = context.getString(
        if (next.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts,
        context.getString(next.prayer.enRes())
    )
    val time = formatMinute(next.at.hour * 60 + next.at.minute, data.timeFormat, context)

    Row(
        modifier = base.clickable(openApp(context, "hisaab://prayer")),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = label,
                    style = TextStyle(color = palette.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = time,
                style = TextStyle(
                    color = palette.ink,
                    fontSize = if (privacy.compactMode) 24.sp else 28.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            // MOSQUE NAME ALWAYS SHOWN WITH A JAMAAT TIME (D-07)
            val mosque = next.mosque?.mosqueName
            Spacer(GlanceModifier.height(3.dp))
            if (mosque != null) {
                Box(
                    modifier = GlanceModifier
                        .background(palette.accentContainer)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = mosque,
                        style = TextStyle(color = palette.onAccentContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            } else if (next.kind == EventKind.START) {
                val row = data.snapshot.rows.firstOrNull { it.prayer == next.prayer }
                val j = row?.jamaats?.firstOrNull()
                Text(
                    text = if (j != null) {
                        context.getString(R.string.widget_jamaat_line, formatMinute(j.minuteOfDay, data.timeFormat, context), j.mosqueName)
                    } else {
                        context.getString(R.string.prayer_add_mosque_time)
                    },
                    style = TextStyle(color = palette.prayer, fontSize = 12.sp),
                    maxLines = 1
                )
            }
        }

        if (wide) {
            data.snapshot.following?.let { f ->
                Spacer(GlanceModifier.width(10.dp))
                Column(
                    modifier = GlanceModifier
                        .background(palette.surfaceSunken)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = context.getString(R.string.widget_then),
                        style = TextStyle(color = palette.inkSecondary, fontSize = 11.sp)
                    )
                    Text(
                        text = context.getString(
                            if (f.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts,
                            context.getString(f.prayer.enRes())
                        ),
                        style = TextStyle(color = palette.ink, fontSize = 12.sp),
                        maxLines = 1
                    )
                    Text(
                        text = formatMinute(f.at.hour * 60 + f.at.minute, data.timeFormat, context),
                        style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1
                    )
                    f.mosque?.let {
                        Text(
                            text = it.mosqueName,
                            style = TextStyle(color = palette.prayer, fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                    if (privacy.showHijri) {
                        Text(
                            text = com.example.core.prayer.HijriFormatter.format(data.snapshot.date, data.hijriOffsetDays),
                            style = TextStyle(color = palette.inkSecondary, fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

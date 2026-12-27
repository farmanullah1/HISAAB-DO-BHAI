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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R
import com.example.core.prayer.FitranaCalculator
import com.example.core.prayer.HijriFormatter
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class SalahStreakWidgetData(
    val nextPrayerLabel: String,
    val nextPrayerTime: String,
    val hijriLabel: String,
    val daysToRamadan: Int,
    val totalQadaOwed: Int
)

class SalahStreakWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = runCatching { WidgetData.privacy(context) }
            .getOrElse { WidgetPrivacy(false, false, true) }
        val prayer = runCatching { WidgetData.prayer(context) }.getOrNull()
        val totalQada = withContext(Dispatchers.IO) {
            runCatching {
                val logs = HisaabDatabase.getInstance(context).dao().getAllQadaLogsOnce()
                FitranaCalculator.aggregateQadaCounts(logs).values.sum()
            }.getOrDefault(0)
        }
        val data = SalahStreakWidgetData(
            nextPrayerLabel = prayer?.snapshot?.next?.prayer?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Salah",
            nextPrayerTime = prayer?.snapshot?.next?.at?.toLocalTime()?.toString()?.take(5) ?: "--:--",
            hijriLabel = HijriFormatter.format(LocalDate.now(), prayer?.hijriOffsetDays ?: 0),
            daysToRamadan = FitranaCalculator.daysUntilRamadan(offsetDays = prayer?.hijriOffsetDays ?: 0),
            totalQadaOwed = totalQada
        )
        provideContent { SalahStreakContent(context, data, privacy) }
    }
}

class SalahStreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SalahStreakWidget()
}

@Composable
private fun SalahStreakContent(
    context: Context,
    data: SalahStreakWidgetData,
    privacy: WidgetPrivacy
) {
    val palette = WidgetColors.palette(privacy.themeStyle)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.canvas)
            .cornerRadius(20.dp)
            .padding(14.dp)
            .clickable(openApp(context, "hisaab://ramadan")),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .background(palette.accentContainer)
                    .cornerRadius(9.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_ramadan_crescent),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.onAccentContainer),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${data.nextPrayerLabel} · ${data.nextPrayerTime}",
                    style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (privacy.showHijri && data.hijriLabel.isNotBlank()) {
                    Text(
                        text = data.hijriLabel,
                        style = TextStyle(color = palette.inkSecondary, fontSize = 11.sp),
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(palette.rowHighlight)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (data.daysToRamadan == 0) {
                        context.getString(R.string.ramadan_active_now)
                    } else {
                        context.resources.getQuantityString(R.plurals.ramadan_days_left, data.daysToRamadan, data.daysToRamadan)
                    },
                    style = TextStyle(color = palette.onPrimaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
        Spacer(GlanceModifier.height(5.dp))
        Text(
            text = context.getString(R.string.widget_qada_summary, data.totalQadaOwed),
            style = TextStyle(color = palette.inkSecondary, fontSize = 11.sp),
            maxLines = 1
        )
    }
}

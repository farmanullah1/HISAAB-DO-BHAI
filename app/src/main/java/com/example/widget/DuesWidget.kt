package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R

class DuesWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 80.dp),
            DpSize(250.dp, 110.dp),
            DpSize(320.dp, 150.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = runCatching { WidgetData.privacy(context) }
            .getOrElse { WidgetPrivacy(false, false, true) }
        val data = runCatching { WidgetData.dues(context, privacy) }
            .getOrElse { DuesWidgetData(dueCount = 0, overdueCount = 0, lines = emptyList()) }
        provideContent { DuesContent(context, data, privacy) }
    }
}

class DuesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DuesWidget()
}

@Composable
private fun DuesContent(context: Context, data: DuesWidgetData, privacy: WidgetPrivacy) {
    val palette = WidgetColors.palette(privacy.themeStyle)
    val height = LocalSize.current.height
    val maxLines = if (height >= 130.dp || privacy.compactMode) 3 else 2

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(palette.canvas)
            .cornerRadius(20.dp)
            .padding(if (privacy.compactMode) 10.dp else 12.dp)
            .clickable(openApp(context, "hisaab://dues"))
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .width(6.dp)
                    .height(6.dp)
                    .background(palette.accent)
                    .cornerRadius(3.dp)
            ) {}
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = context.getString(R.string.widget_dues_title),
                style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .background(if (data.overdueCount > 0) palette.accentContainer else palette.rowHighlight)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = data.dueCount.toString(),
                    style = TextStyle(
                        color = if (data.overdueCount > 0) palette.onAccentContainer else palette.onPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        if (data.overdueCount > 0) {
            Text(
                text = context.resources.getQuantityString(R.plurals.widget_dues_overdue, data.overdueCount, data.overdueCount),
                style = TextStyle(color = palette.warning, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }

        Spacer(GlanceModifier.height(if (privacy.compactMode) 2.dp else 4.dp))

        if (data.dueCount == 0 && data.overdueCount == 0) {
            Text(
                text = context.getString(R.string.widget_dues_empty),
                style = TextStyle(color = palette.inkSecondary, fontSize = 13.sp)
            )
        } else {
            val visibleLines = data.lines.take(maxLines)
            for (line in visibleLines) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = if (privacy.compactMode) 1.dp else 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${line.dateLabel} · ${line.title}",
                        style = TextStyle(color = palette.ink, fontSize = 12.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    line.amountText?.let { amt ->
                        Text(
                            text = amt,
                            style = TextStyle(color = palette.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

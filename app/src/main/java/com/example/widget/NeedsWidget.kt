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

class NeedsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(180.dp, 180.dp),
            DpSize(250.dp, 250.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = runCatching { WidgetData.privacy(context) }
            .getOrElse { WidgetPrivacy(false, false, true) }
        val data = runCatching { WidgetData.needs(context, privacy) }
            .getOrElse { NeedsWidgetData(totalOpen = 0, lines = emptyList()) }
        provideContent { NeedsContent(context, data, privacy) }
    }
}

class NeedsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NeedsWidget()
}

@Composable
private fun NeedsContent(context: Context, data: NeedsWidgetData, privacy: WidgetPrivacy) {
    val palette = WidgetColors.palette(privacy.themeStyle)
    val height = LocalSize.current.height
    val maxLines = when {
        height >= 240.dp -> 4
        height >= 170.dp -> 3
        else -> if (privacy.compactMode) 2 else 1
    }

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(palette.canvas)
            .cornerRadius(20.dp)
            .padding(if (privacy.compactMode) 10.dp else 12.dp)
            .clickable(openApp(context, "hisaab://needs"))
    ) {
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
                text = context.getString(R.string.widget_needs_title),
                style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .background(palette.accentContainer)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = data.totalOpen.toString(),
                    style = TextStyle(color = palette.onAccentContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(GlanceModifier.height(if (privacy.compactMode) 4.dp else 6.dp))

        if (data.totalOpen == 0) {
            Text(
                text = context.getString(R.string.widget_needs_empty),
                style = TextStyle(color = palette.inkSecondary, fontSize = 13.sp)
            )
        } else {
            val visibleLines = data.lines.take(maxLines)
            for (line in visibleLines) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = if (privacy.compactMode) 2.dp else 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "•  " + line.name,
                        style = TextStyle(color = palette.ink, fontSize = 13.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    line.priceText?.let { price ->
                        Text(
                            text = price,
                            style = TextStyle(color = palette.inkSecondary, fontSize = 12.sp),
                            maxLines = 1
                        )
                    }
                }
            }

            val more = data.totalOpen - visibleLines.size
            if (more > 0) {
                Text(
                    text = context.resources.getQuantityString(R.plurals.widget_more, more, more),
                    style = TextStyle(color = palette.primary, fontSize = 12.sp)
                )
            }
        }
    }
}

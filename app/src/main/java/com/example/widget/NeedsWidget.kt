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
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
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
        val privacy = WidgetData.privacy(context)
        val data = WidgetData.needs(context, privacy)
        provideContent { NeedsContent(context, data) }
    }
}

class NeedsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NeedsWidget()
}

@Composable
private fun NeedsContent(context: Context, data: NeedsWidgetData) {
    val height = LocalSize.current.height
    val maxLines = when {
        height >= 240.dp -> 4
        height >= 170.dp -> 3
        else -> 1
    }

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(WidgetColors.canvas)
            .cornerRadius(20.dp)
            .padding(12.dp)
            .clickable(openApp(context, "hisaab://needs"))
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.widget_needs_title),
                style = TextStyle(color = WidgetColors.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = data.totalOpen.toString(),
                style = TextStyle(color = WidgetColors.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
        }

        Spacer(GlanceModifier.height(6.dp))

        if (data.totalOpen == 0) {
            Text(
                text = context.getString(R.string.widget_needs_empty),
                style = TextStyle(color = WidgetColors.inkSecondary, fontSize = 13.sp)
            )
        } else {
            val visibleLines = data.lines.take(maxLines)
            for (line in visibleLines) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "•  " + line.name,
                        style = TextStyle(color = WidgetColors.ink, fontSize = 13.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    line.priceText?.let { price ->
                        Text(
                            text = price,
                            style = TextStyle(color = WidgetColors.inkSecondary, fontSize = 12.sp),
                            maxLines = 1
                        )
                    }
                }
            }

            val more = data.totalOpen - visibleLines.size
            if (more > 0) {
                Text(
                    text = context.getString(R.string.widget_more, more),
                    style = TextStyle(color = WidgetColors.primary, fontSize = 12.sp)
                )
            }
        }
    }
}

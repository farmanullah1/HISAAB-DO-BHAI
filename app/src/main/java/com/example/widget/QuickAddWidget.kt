package com.example.widget

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.unit.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R

class QuickAddWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { QuickAddContent(context) }
    }
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}

@Composable
private fun QuickAddContent(context: Context) {
    Row(
        modifier = GlanceModifier.fillMaxSize()
            .background(WidgetColors.canvas)
            .cornerRadius(20.dp)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QuickTile(context, R.string.action_expense, "hisaab://add/expense", WidgetColors.expense)
        Spacer(GlanceModifier.width(6.dp))
        QuickTile(context, R.string.action_income, "hisaab://add/income", WidgetColors.income)
        Spacer(GlanceModifier.width(6.dp))
        QuickTile(context, R.string.action_transfer, "hisaab://add/transfer", WidgetColors.transfer)
        Spacer(GlanceModifier.width(6.dp))
        QuickTile(context, R.string.action_karz, "hisaab://add/karz", WidgetColors.debt)
    }
}

@Composable
private fun RowScope.QuickTile(
    context: Context,
    @StringRes label: Int,
    uri: String,
    color: ColorProvider
) {
    Box(
        modifier = GlanceModifier.defaultWeight()
            .fillMaxHeight()
            .background(color)
            .cornerRadius(14.dp)
            .clickable(openApp(context, uri)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = context.getString(label),
            style = TextStyle(color = WidgetColors.onTile, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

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

class BalanceBudgetWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 110.dp),
            DpSize(250.dp, 130.dp),
            DpSize(320.dp, 160.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = runCatching { WidgetData.privacy(context) }
            .getOrElse { WidgetPrivacy(false, false, true) }
        val data = runCatching { WidgetData.financeSummary(context, privacy) }
            .getOrElse {
                BalanceBudgetWidgetData(
                    totalBalanceText = "₨ ••••",
                    remainingBalanceText = "₨ ••••",
                    monthlyIncomeText = "₨ ••••",
                    monthlyExpenseText = "₨ ••••",
                    topBudgetName = null,
                    topBudgetPercent = null,
                    topBudgetOverLimit = false
                )
            }
        provideContent { BalanceBudgetContent(context, data, privacy) }
    }
}

class BalanceBudgetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BalanceBudgetWidget()
}

@Composable
private fun BalanceBudgetContent(
    context: Context,
    data: BalanceBudgetWidgetData,
    privacy: WidgetPrivacy
) {
    val palette = WidgetColors.palette(privacy.themeStyle)
    val height = LocalSize.current.height
    val isTall = height >= 130.dp && !privacy.compactMode

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(palette.canvas)
            .cornerRadius(20.dp)
            .padding(if (privacy.compactMode) 10.dp else 12.dp)
            .clickable(openApp(context, "hisaab://home"))
    ) {
        // Header + Quick Add Expense pill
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
                text = context.getString(R.string.widget_balance_title),
                style = TextStyle(color = palette.inkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .background(palette.accentContainer)
                    .cornerRadius(12.dp)
                    .clickable(openApp(context, "hisaab://add/expense"))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "+ ${context.getString(R.string.action_expense)}",
                    style = TextStyle(color = palette.onAccentContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }

        Spacer(GlanceModifier.height(if (privacy.compactMode) 3.dp else 5.dp))

        Text(
            text = data.remainingBalanceText,
            style = TextStyle(
                color = palette.ink,
                fontSize = if (privacy.compactMode) 18.sp else 22.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )

        Spacer(GlanceModifier.height(if (privacy.compactMode) 4.dp else 6.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.surfaceSunken)
                .cornerRadius(12.dp)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "In ${data.monthlyIncomeText}",
                style = TextStyle(color = palette.income, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "Out ${data.monthlyExpenseText}",
                style = TextStyle(color = palette.expense, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }

        if (isTall) {
            Spacer(GlanceModifier.height(7.dp))
        } else {
            Spacer(GlanceModifier.height(4.dp))
        }

        val budgetName = data.topBudgetName
        val budgetPct = data.topBudgetPercent
        if (budgetName != null && budgetPct != null) {
            val paceColor = when {
                data.topBudgetOverLimit -> palette.expense
                budgetPct >= 80 -> palette.warning
                else -> palette.primary
            }
            val trackWidth = (LocalSize.current.width - if (privacy.compactMode) 20.dp else 24.dp).coerceAtLeast(1.dp)
            val fillWidth = trackWidth * (budgetPct.coerceIn(0, 100) / 100f)

            Column(modifier = GlanceModifier.fillMaxWidth()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$budgetName budget",
                        style = TextStyle(color = palette.inkSecondary, fontSize = 11.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = "$budgetPct%",
                        style = TextStyle(color = paceColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.height(3.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(palette.surfaceSunken)
                        .cornerRadius(3.dp)
                ) {
                    if (budgetPct > 0) {
                        Box(
                            modifier = GlanceModifier
                                .width(fillWidth)
                                .height(6.dp)
                                .background(paceColor)
                                .cornerRadius(3.dp)
                        ) {}
                    }
                }
            }
        } else {
            Text(
                text = context.getString(R.string.widget_balance_no_caps),
                style = TextStyle(color = palette.inkSecondary, fontSize = 11.sp),
                maxLines = 1
            )
        }
    }
}

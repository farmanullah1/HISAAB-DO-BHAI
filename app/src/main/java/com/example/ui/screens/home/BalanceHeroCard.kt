package com.example.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.clay
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

@Composable
fun BalanceHeroCard(
    totalBalancePaisa: Long,
    remainingBalancePaisa: Long,
    incomeMonthPaisa: Long,
    spentMonthPaisa: Long,
    privacyMode: Boolean,
    scopeTitle: String? = null,
    onClearScope: (() -> Unit)? = null,
    onOpenNetWorth: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val shape = RoundedCornerShape(Radius.xl)

    val gradient = Brush.verticalGradient(
        listOf(colors.heroTop, colors.heroBottom)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clay(shape = shape, elevation = Elev.raised, color = Color.Transparent)
            .clip(shape)
            .background(gradient)
            .padding(Space.xl)
    ) {
        // Decorative crescent motif at 6% alpha in the corner
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.5f)
                .height(110.dp)
        ) {
            val center = Offset(size.width * 0.85f, size.height * 0.7f)
            val outerRadius = size.minDimension * 0.85f
            val innerRadius = outerRadius * 0.78f

            drawCircle(
                color = colors.onHero.copy(alpha = 0.06f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 16.dp.toPx())
            )
            drawCircle(
                color = colors.onHero.copy(alpha = 0.04f),
                radius = innerRadius,
                center = center.copy(x = center.x - 12.dp.toPx(), y = center.y - 8.dp.toPx())
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (scopeTitle != null) "$scopeTitle Balance" else stringResource(R.string.home_current_balance),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onHeroSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (scopeTitle != null && onClearScope != null) {
                        androidx.compose.material3.Surface(
                            onClick = onClearScope,
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.onHero.copy(alpha = 0.22f),
                            modifier = Modifier.testTag("hero_clear_wallet_filter")
                        ) {
                            Text(
                                text = "All ×",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onHero,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (onOpenNetWorth != null) {
                        androidx.compose.material3.Surface(
                            onClick = onOpenNetWorth,
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.onHero.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Net Worth →",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onHero,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Space.xs))

            AnimatedAmountText(
                paisa = totalBalancePaisa,
                hidden = privacyMode,
                style = AmountStyle.hero,
                color = colors.onHero
            )

            Spacer(Modifier.height(Space.xs))

            val remainingFormatted = if (privacyMode) "₨ •••••" else PkrFormatter.format(remainingBalancePaisa)
            Text(
                text = if (scopeTitle != null) {
                    "Scoped to $scopeTitle wallet · tap All × for global totals"
                } else {
                    stringResource(R.string.home_available_after_reserved, remainingFormatted)
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onHeroSecondary
            )

            Spacer(Modifier.height(Space.l))

            // Income / Expense this month chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                // Income chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(colors.onHero.copy(alpha = 0.12f))
                        .padding(horizontal = Space.m, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "▲",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.income,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (privacyMode) "₨ ••••" else PkrFormatter.format(incomeMonthPaisa),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onHero
                    )
                }

                // Spent chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(colors.onHero.copy(alpha = 0.12f))
                        .padding(horizontal = Space.m, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "▼",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.expense,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (privacyMode) "₨ ••••" else PkrFormatter.format(spentMonthPaisa),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onHero
                    )
                }
            }
        }
    }
}

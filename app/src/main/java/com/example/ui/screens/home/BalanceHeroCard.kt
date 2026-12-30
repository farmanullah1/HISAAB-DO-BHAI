package com.example.ui.screens.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.HeroDateWindow
import com.example.core.money.PkrFormatter
import com.example.ui.charts.MiniSparkline
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.HeroGoldSheen
import com.example.ui.components.IslamicGeometricLattice
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@OptIn(ExperimentalLayoutApi::class)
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
    virtualSavingsPaisa: Long = 0L,
    netWorthPaisa: Long? = null,
    heroDateWindow: HeroDateWindow = HeroDateWindow.CALENDAR_MONTH,
    onToggleHeroDateWindow: (() -> Unit)? = null,
    onManageReserves: (() -> Unit)? = null,
    trendPoints: List<Long> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val shape = RoundedCornerShape(Radius.xl)
    val reservedPaisa = (totalBalancePaisa - remainingBalancePaisa).coerceAtLeast(0L)

    val gradient = remember(colors.heroTop, colors.heroBottom) {
        Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom))
    }
    val heroRim = remember(colors.onHero, colors.accent) {
        Brush.linearGradient(
            listOf(
                colors.onHero.copy(alpha = 0.48f),
                colors.accent.copy(alpha = 0.34f),
                colors.onHero.copy(alpha = 0.12f)
            )
        )
    }
    val heroElevation = if (colors.isDark && colors.canvas == Color.Black) 0.dp else Elev.raised

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (heroElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = heroElevation,
                        shape = shape,
                        clip = false,
                        ambientColor = glass.shadowAmbient,
                        spotColor = glass.shadowSpot
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(gradient)
            .border(1.25.dp, heroRim, shape)
            .padding(
                horizontal = Space.xl,
                vertical = if (com.example.ui.theme.isShortHeight()) Space.m else Space.xl - 4.dp
            )
    ) {
        IslamicGeometricLattice(
            modifier = Modifier.matchParentSize(),
            color = colors.onHero,
            accentColor = colors.accent,
            alpha = if (glass.isTranslucent) 0.08f else 0.04f,
            cellSize = 54.dp,
            rightWeighted = true
        )
        HeroGoldSheen(
            modifier = Modifier.matchParentSize(),
            goldColor = colors.accent,
            highlightColor = colors.onHero
        )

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
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .clickable(role = Role.Button, onClick = onClearScope)
                                .testTag("hero_clear_wallet_filter"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(colors.onHero.copy(alpha = 0.22f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "All ×",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onHero
                                )
                            }
                        }
                    }
                    if (onOpenNetWorth != null) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .clickable(role = Role.Button, onClick = onOpenNetWorth)
                                .testTag("hero_net_worth_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(colors.onHero.copy(alpha = 0.16f))
                                    .border(0.75.dp, colors.onHero.copy(alpha = 0.22f), RoundedCornerShape(Radius.pill))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val nwLabel = if (netWorthPaisa != null && !privacyMode && scopeTitle == null) {
                                    "Net Worth ${PkrFormatter.format(netWorthPaisa)}"
                                } else {
                                    "Net Worth"
                                }
                                Text(
                                    text = nwLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onHero,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.onHero,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedAmountText(
                    paisa = totalBalancePaisa,
                    hidden = privacyMode,
                    style = AmountStyle.hero,
                    color = colors.onHero,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (trendPoints.size >= 2 && !privacyMode) {
                    Spacer(Modifier.width(Space.s))
                    MiniSparkline(
                        values = trendPoints,
                        lineColor = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .width(72.dp)
                            .height(28.dp)
                    )
                }
            }

            Spacer(Modifier.height(Space.xs))

            val remainingFormatted = if (privacyMode) "₨ •••••" else PkrFormatter.format(remainingBalancePaisa)
            val reservedFormatted = if (privacyMode) "₨ •••••" else PkrFormatter.format(reservedPaisa)
            val virtualFormatted = if (privacyMode) "₨ •••••" else PkrFormatter.format(virtualSavingsPaisa)

            if (scopeTitle != null) {
                Text(
                    text = "Available $remainingFormatted · $scopeTitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onHeroSecondary
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_available_after_reserved, remainingFormatted),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onHeroSecondary
                    )
                    if (reservedPaisa > 0L) {
                        Text(
                            text = "· Reserved $reservedFormatted",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onHero,
                            modifier = Modifier.testTag("hero_reserved_badge")
                        )
                    }
                    if (virtualSavingsPaisa > 0L) {
                        Text(
                            text = "· Virtual Jars $virtualFormatted (in wallets)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onHeroSecondary,
                            modifier = Modifier.testTag("hero_virtual_jars_badge")
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space.m))

            val incomeText = if (privacyMode) "₨ ••••" else PkrFormatter.format(incomeMonthPaisa)
            val spentText = if (privacyMode) "₨ ••••" else PkrFormatter.format(spentMonthPaisa)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(colors.onHero.copy(alpha = 0.14f))
                        .border(0.75.dp, colors.onHero.copy(alpha = 0.18f), RoundedCornerShape(Radius.pill))
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Income ${heroDateWindow.accessibleLabel} $incomeText"
                        }
                        .padding(horizontal = Space.m, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = lerp(colors.income, colors.onHero, 0.55f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "In",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onHeroSecondary
                    )
                    AnimatedAmountText(
                        paisa = incomeMonthPaisa,
                        hidden = privacyMode,
                        style = AmountStyle.small.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onHero
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(colors.onHero.copy(alpha = 0.14f))
                        .border(0.75.dp, colors.onHero.copy(alpha = 0.18f), RoundedCornerShape(Radius.pill))
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Spent ${heroDateWindow.accessibleLabel} $spentText"
                        }
                        .padding(horizontal = Space.m, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = null,
                        tint = lerp(colors.expense, colors.onHero, 0.55f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Out",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onHeroSecondary
                    )
                    AnimatedAmountText(
                        paisa = spentMonthPaisa,
                        hidden = privacyMode,
                        style = AmountStyle.small.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onHero
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .then(
                            if (onToggleHeroDateWindow != null) {
                                Modifier.clickable(role = Role.Button, onClick = onToggleHeroDateWindow)
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            contentDescription = "Hero summary period: ${heroDateWindow.shortLabel}. Tap to switch between calendar month and last 30 days."
                        }
                        .testTag("hero_date_window_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(colors.onHero.copy(alpha = 0.16f))
                            .border(0.75.dp, colors.onHero.copy(alpha = 0.22f), RoundedCornerShape(Radius.pill))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = heroDateWindow.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onHero
                        )
                    }
                }

                if (onManageReserves != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.pill))
                            .clickable(role = Role.Button, onClick = onManageReserves)
                            .semantics {
                                contentDescription = if (reservedPaisa > 0L) {
                                    "Manage reserved money. Currently reserved $reservedFormatted."
                                } else {
                                    "Set aside reserved money for upcoming bills."
                                }
                            }
                            .testTag("hero_manage_reserves_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(colors.onHero.copy(alpha = 0.16f))
                                .border(0.75.dp, colors.onHero.copy(alpha = 0.22f), RoundedCornerShape(Radius.pill))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (reservedPaisa > 0L) "Reserves ($reservedFormatted)" else "Reserve",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onHero
                            )
                        }
                    }
                }
            }
        }
    }
}

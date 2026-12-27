package com.example.ui.prayer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.prayer.EventKind
import com.example.core.prayer.Prayer
import com.example.ui.components.IslamicGeometricLattice
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.hisaabGlass
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

data class NextEventUi(
    val prayer: Prayer,
    val kind: EventKind,
    val timeText: String,
    val mosqueName: String?,
    val countdown: String,
    val primaryJamaatLine: String? = null
)

@Composable
fun NextPrayerCard(
    ui: NextEventUi?,
    onSetup: () -> Unit,
    onOpen: () -> Unit,
    onAddMosqueTime: (Prayer) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = HisaabTheme.colors
    val shape = RoundedCornerShape(Radius.xl)

    val cardBrush = if (c.isDark) {
        Brush.verticalGradient(
            listOf(
                c.prayer.copy(alpha = 0.28f),
                lerp(c.prayer, Color.Black, 0.45f).copy(alpha = 0.38f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                c.prayer,
                lerp(c.prayer, Color.Black, 0.35f)
            )
        )
    }

    val cardScrim = Brush.horizontalGradient(
        listOf(
            c.heroBottom.copy(alpha = if (c.isDark) 0.86f else 0.80f),
            c.prayer.copy(alpha = if (c.isDark) 0.50f else 0.45f),
            Color.Transparent
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hisaabGlass(
                shape = shape,
                variant = GlassVariant.Card,
                elevation = Elev.card,
                overrideColor = Color.Transparent
            )
            .clip(shape)
            .background(cardBrush)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        c.onHero.copy(alpha = 0.28f),
                        c.accent.copy(alpha = 0.32f),
                        c.onHero.copy(alpha = 0.10f)
                    )
                ),
                shape
            )
            .clickable(onClick = if (ui == null) onSetup else onOpen)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_prayer_gold),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (c.isDark) 0.44f else 0.56f,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(cardScrim)
        )
        IslamicGeometricLattice(
            modifier = Modifier.matchParentSize(),
            color = c.onHero,
            accentColor = c.accent,
            alpha = 0.07f,
            cellSize = 48.dp,
            rightWeighted = true
        )
        Box(modifier = Modifier.padding(Space.l)) {
            if (ui == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_mosque),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = stringResource(R.string.prayer_setup_cta),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column {
                val label = stringResource(
                    if (ui.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts,
                    stringResource(ui.prayer.enRes())
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                    Text(
                        text = ui.countdown,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Spacer(Modifier.height(Space.xs))
                Text(
                    text = ui.timeText,
                    style = AmountStyle.hero,
                    color = Color.White,
                    maxLines = 1
                )

                Spacer(Modifier.height(Space.s))
                when {
                    ui.mosqueName != null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.xs),
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius.m))
                                .background(Color.White.copy(alpha = 0.20f))
                                .padding(horizontal = Space.s, vertical = 4.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mosque),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = ui.mosqueName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    ui.primaryJamaatLine != null -> {
                        Text(
                            text = ui.primaryJamaatLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    else -> {
                        AssistChip(
                            onClick = { onAddMosqueTime(ui.prayer) },
                            label = {
                                Text(
                                    stringResource(R.string.prayer_add_mosque_time),
                                    color = Color.White
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color.White.copy(alpha = 0.20f)
                            ),
                            border = null,
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .testTag("next_prayer_add_mosque_chip")
                        )
                    }
                }
            }
        }
        }
    }
}

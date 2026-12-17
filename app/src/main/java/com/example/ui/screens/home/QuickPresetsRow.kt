package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.money.PkrFormatter
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.ui.components.LocalHaptics
import com.example.ui.components.rememberPressScale
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

private data class StarterPreset(
    val label: String,
    val type: TransactionType,
    val amountPaisa: Long
)

@Composable
fun QuickPresetsRow(
    templates: List<TxnTemplateEntity>,
    privacyMode: Boolean,
    onUseTemplate: (TxnTemplateEntity) -> Unit,
    onStarterPresetClick: (label: String, type: TransactionType, amountPaisa: Long?) -> Unit,
    onAddNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val starterPresets = remember {
        listOf(
            StarterPreset("Chai & Snacks", TransactionType.EXPENSE, 150_00L),
            StarterPreset("Fuel", TransactionType.EXPENSE, 2000_00L),
            StarterPreset("Groceries", TransactionType.EXPENSE, 1500_00L),
            StarterPreset("Sadaqah", TransactionType.EXPENSE, 500_00L)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (templates.isNotEmpty()) "Quick Presets" else "Starter Presets",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkSecondary
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            contentPadding = PaddingValues(end = Space.s)
        ) {
            if (templates.isNotEmpty()) {
                items(templates, key = { it.id }) { tpl ->
                    val accent = when (runCatching { TransactionType.valueOf(tpl.type) }.getOrNull()) {
                        TransactionType.INCOME -> colors.income
                        TransactionType.TRANSFER -> colors.transfer
                        else -> colors.expense
                    }
                    val interaction = remember { MutableInteractionSource() }
                    val scale by rememberPressScale(interaction)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(RoundedCornerShape(Radius.pill))
                            .clickable(
                                interactionSource = interaction,
                                indication = LocalIndication.current,
                                role = Role.Button
                            ) {
                                haptics?.tick()
                                onUseTemplate(tpl)
                            }
                            .testTag("home_preset_${tpl.id}"),
                        shape = RoundedCornerShape(Radius.pill),
                        color = colors.surfaceRaised,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            Text(
                                text = tpl.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            tpl.amountPaisa?.let { amt ->
                                Text(
                                    text = if (privacyMode) "Rs. •••" else PkrFormatter.format(amt),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                    }
                }
            } else {
                items(starterPresets, key = { it.label }) { preset ->
                    val interaction = remember { MutableInteractionSource() }
                    val scale by rememberPressScale(interaction)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(RoundedCornerShape(Radius.pill))
                            .clickable(
                                interactionSource = interaction,
                                indication = LocalIndication.current,
                                role = Role.Button
                            ) {
                                haptics?.tick()
                                onStarterPresetClick(preset.label, preset.type, preset.amountPaisa)
                            }
                            .testTag("home_starter_preset_${preset.label.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(Radius.pill),
                        color = colors.surfaceRaised,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink
                            )
                            Text(
                                text = if (privacyMode) "Rs. •••" else PkrFormatter.format(preset.amountPaisa),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary
                            )
                        }
                    }
                }
            }

            item(key = "add_preset_chip") {
                val interaction = remember { MutableInteractionSource() }
                val scale by rememberPressScale(interaction)
                Surface(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(Radius.pill))
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            role = Role.Button
                        ) {
                            haptics?.tick()
                            onAddNew()
                        }
                        .testTag("home_preset_new_button"),
                    shape = RoundedCornerShape(Radius.pill),
                    color = colors.primaryContainer,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New Entry",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

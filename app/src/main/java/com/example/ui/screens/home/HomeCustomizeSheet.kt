package com.example.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.finance.HomeSectionItemConfig
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun HomeCustomizeSheet(
    sections: List<HomeSectionItemConfig>,
    dismissedAlertCount: Int = 0,
    onResetDismissedAlerts: () -> Unit = {},
    onUpdateSections: (List<HomeSectionItemConfig>) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors

    GlassBottomSheet(
        title = "Customize Home Layout",
        subtitle = "Show, hide, or reorder dashboard cards",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onResetDefault,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Icon(
                    Icons.Default.RestartAlt,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(4.dp))
                Text("Reset default", color = colors.primary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            sections.forEachIndexed { index, item ->
                GlassCard(
                    variant = GlassVariant.Subtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.key.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = item.key.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = sections.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index - 1, moved)
                                        onUpdateSections(mutable)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = "Move ${item.key.title} up",
                                    tint = if (index > 0) colors.ink else colors.inkSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < sections.lastIndex) {
                                        val mutable = sections.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index + 1, moved)
                                        onUpdateSections(mutable)
                                    }
                                },
                                enabled = index < sections.lastIndex,
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = "Move ${item.key.title} down",
                                    tint = if (index < sections.lastIndex) colors.ink else colors.inkSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Switch(
                                checked = item.visible,
                                onCheckedChange = { checked ->
                                    val mutable = sections.toMutableList()
                                    mutable[index] = item.copy(visible = checked)
                                    onUpdateSections(mutable)
                                },
                                colors = hisaabSwitchColors()
                            )
                        }
                    }
                }
            }
        }

        if (dismissedAlertCount > 0) {
            Spacer(Modifier.height(Space.xs))
            GlassButton(
                onClick = onResetDismissedAlerts,
                variant = GlassButtonVariant.Tonal,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .testTag("restore_dismissed_alerts_button")
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(Space.s))
                Text(
                    text = "Restore $dismissedAlertCount dismissed alert${if (dismissedAlertCount == 1) "" else "s"}"
                )
            }
        }
    }
}

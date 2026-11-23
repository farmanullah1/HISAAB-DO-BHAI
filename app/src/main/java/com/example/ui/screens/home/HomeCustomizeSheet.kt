package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import androidx.compose.foundation.layout.heightIn

@OptIn(ExperimentalMaterial3Api::class)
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        contentColor = colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l, vertical = Space.s)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Customize Home Layout",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "Show, hide, or reorder dashboard cards",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }

                TextButton(
                    onClick = onResetDefault,
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text("Reset", color = colors.primary)
                }
            }

            Spacer(Modifier.height(Space.m))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Space.s),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                itemsIndexed(sections, key = { _, item -> item.key.name }) { index, item ->
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.m, vertical = Space.s),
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
                                        contentDescription = "Move up",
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
                                        contentDescription = "Move down",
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
                Spacer(Modifier.height(Space.m))
                OutlinedButton(
                    onClick = onResetDismissedAlerts,
                    border = BorderStroke(1.dp, colors.primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
                    shape = RoundedCornerShape(Radius.m),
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

            Spacer(Modifier.height(Space.l))
        }
    }
}

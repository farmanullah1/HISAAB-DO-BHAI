package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.money.PkrFormatter
import com.example.data.repository.HisaabRepository
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgress
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun SavingsGoalsPreviewCard(
    goals: List<HisaabRepository.SavingsGoalProgress>,
    privacyMode: Boolean,
    onManageGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onManageGoals)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(Radius.m))
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Savings,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Savings Goals & Jars",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (goals.isEmpty()) "Set aside money for upcoming targets" else "${goals.size} active savings jars",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            TextButton(
                onClick = onManageGoals,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text(if (goals.isEmpty()) "Create" else "Manage", color = colors.primary)
            }
        }

        if (goals.isNotEmpty()) {
            Spacer(Modifier.height(Space.m))
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                goals.take(2).forEach { item ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.goal.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(Space.s))
                            val savedText = if (privacyMode) "Rs. ••••" else PkrFormatter.format(item.savedPaisa)
                            val targetText = if (privacyMode) "Rs. ••••" else PkrFormatter.format(item.goal.targetPaisa)
                            Text(
                                text = "$savedText / $targetText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.isCompleted) colors.income else colors.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        GlassProgress(
                            progress = item.progress,
                            indicatorColor = if (item.isCompleted) colors.income else colors.primary,
                            height = 6.dp
                        )
                    }
                }
            }
        }
    }
}

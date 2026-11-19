package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PendingRecurringItem
import com.example.data.model.TransactionType
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun PendingRecurringCard(
    item: PendingRecurringItem,
    onConfirm: (Long) -> Unit,
    onSkip: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val occ = item.occurrence
    val rule = item.rule

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceRaised)
            .border(1.dp, colors.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(18.dp)
            .testTag("pending_recurring_${occ.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PAYMENT DUE · CONFIRMATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = rule.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                    }
                }

                Text(
                    text = Money.formatSigned(rule.amountPaisa, rule.type),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val contextText = buildString {
                append(if (rule.type == TransactionType.EXPENSE) "From " else "To ")
                append(item.accountName ?: "Account")
                if (!item.categoryName.isNullOrBlank()) {
                    append(" · Category: ${item.categoryName}")
                }
                append(" (${rule.frequency.name.lowercase().replaceFirstChar { it.uppercase() }})")
            }

            Text(
                text = contextText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons: Confirm or Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onConfirm(occ.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("confirm_recurring_${occ.id}")
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Confirm & Record", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { onSkip(occ.id) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.inkSecondary
                    ),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("skip_recurring_${occ.id}")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Skip", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}


package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.data.model.PendingRecurringItem
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonVariant
import com.example.ui.components.ClayCard
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

data class DueItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val amountPaisa: Long,
    val dateText: String,
    val onRecord: () -> Unit
)

@Composable
fun UpcomingCard(
    pendingRecurring: List<PendingRecurringItem>,
    onConfirmRecurring: (Long) -> Unit,
    onOpenCalendar: () -> Unit,
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    ClayCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.home_upcoming_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
            }

            TextButton(onClick = onOpenCalendar) {
                Text(
                    text = stringResource(R.string.home_see_calendar),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary
                )
            }
        }

        Spacer(Modifier.height(Space.s))

        if (pendingRecurring.isEmpty()) {
            Text(
                text = stringResource(R.string.home_nothing_due),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                modifier = Modifier.padding(vertical = Space.s)
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                pendingRecurring.take(3).forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.m))
                            .background(colors.surface)
                            .padding(Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.rule.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (privacyMode) "₨ •••••" else PkrFormatter.format(item.rule.amountPaisa),
                                style = AmountStyle.row,
                                color = colors.expense
                            )
                        }

                        ClayButton(
                            onClick = { onConfirmRecurring(item.occurrence.id) },
                            variant = ClayButtonVariant.Tonal,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(stringResource(R.string.home_record))
                        }
                    }

                    if (index < 2 && index < pendingRecurring.lastIndex) {
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.3f))
                    }
                }
            }
        }
    }
}

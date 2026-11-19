package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountWithBalance
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.LocalHaptics
import com.example.ui.components.clay
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

@Composable
fun AccountsRow(
    accounts: List<AccountWithBalance>,
    selectedAccountId: Long?,
    onAccountSelected: (Long?) -> Unit,
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // "All accounts" chip
        val isAllSelected = selectedAccountId == null
        val allShape = RoundedCornerShape(Radius.m)

        Box(
            modifier = Modifier
                .clay(
                    shape = allShape,
                    elevation = if (isAllSelected) Elev.raised else Elev.card,
                    color = if (isAllSelected) colors.primaryContainer else colors.surfaceRaised
                )
                .clip(allShape)
                .clickable {
                    haptics?.tick()
                    onAccountSelected(null)
                }
                .padding(horizontal = Space.m, vertical = Space.s)
        ) {
            Text(
                text = stringResource(R.string.home_all_accounts),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isAllSelected) colors.onPrimaryContainer else colors.ink
            )
        }

        // Account chips
        accounts.forEach { accWithBal ->
            val isSelected = selectedAccountId == accWithBal.account.id
            val accShape = RoundedCornerShape(Radius.m)

            val parsedColor = try {
                Color(android.graphics.Color.parseColor(accWithBal.account.colorHex))
            } catch (_: Exception) {
                colors.primary
            }

            Row(
                modifier = Modifier
                    .clay(
                        shape = accShape,
                        elevation = if (isSelected) Elev.raised else Elev.card,
                        color = if (isSelected) colors.primaryContainer else colors.surfaceRaised
                    )
                    .clip(accShape)
                    .clickable {
                        haptics?.tick()
                        onAccountSelected(if (isSelected) null else accWithBal.account.id)
                    }
                    .padding(horizontal = Space.m, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                // Color dot
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(parsedColor)
                )

                Column {
                    Text(
                        text = accWithBal.account.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    AnimatedAmountText(
                        paisa = accWithBal.balancePaisa,
                        hidden = privacyMode,
                        style = AmountStyle.small,
                        color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary
                    )
                }
            }
        }
    }
}

package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.core.finance.WalletActivityCalculator
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass

@Composable
fun AccountsRow(
    accounts: List<AccountWithBalance>,
    selectedAccountId: Long?,
    onAccountSelected: (Long?) -> Unit,
    privacyMode: Boolean,
    pinnedWalletIds: Set<Long> = emptySet(),
    onInspectWallet: ((Long) -> Unit)? = null,
    onStaleFxClick: ((AccountEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current
    val scrollState = rememberScrollState()
    val maskedWalletIds = com.example.ui.theme.LocalMaskedWalletIds.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isAllSelected = selectedAccountId == null
        val allShape = RoundedCornerShape(Radius.m)

        Box(
            modifier = Modifier
                .heightIn(min = Sizes.minTouch)
                .hisaabGlass(
                    shape = allShape,
                    variant = GlassVariant.Card,
                    elevation = if (isAllSelected) Elev.raised else Elev.card,
                    overrideColor = if (isAllSelected) colors.primaryContainer else null
                )
                .clip(allShape)
                .clickable(role = Role.Tab) {
                    haptics?.tick()
                    onAccountSelected(null)
                }
                .padding(horizontal = Space.m, vertical = Space.s),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.home_all_accounts),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isAllSelected) colors.onPrimaryContainer else colors.ink
            )
        }

        accounts.forEach { accWithBal ->
            val isSelected = selectedAccountId == accWithBal.account.id
            val isPinned = accWithBal.account.id in pinnedWalletIds
            val isMasked = privacyMode || accWithBal.account.id in maskedWalletIds
            val isForeignCurrency = !com.example.core.money.CurrencyConverter.isBaseCurrency(accWithBal.account.currencyCode)
            val accShape = RoundedCornerShape(Radius.m)

            val parsedColor = try {
                Color(accWithBal.account.colorHex.toColorInt())
            } catch (_: Exception) {
                colors.primary
            }

            Row(
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .hisaabGlass(
                        shape = accShape,
                        variant = GlassVariant.Card,
                        elevation = if (isSelected) Elev.raised else Elev.card,
                        overrideColor = if (isSelected) colors.primaryContainer else null
                    )
                    .clip(accShape)
                    .clickable(role = Role.Tab) {
                        haptics?.tick()
                        onAccountSelected(if (isSelected) null else accWithBal.account.id)
                    }
                    .padding(horizontal = Space.m, vertical = Space.s)
                    .testTag("wallet_chip_${accWithBal.account.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(parsedColor)
                )

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned wallet",
                                tint = if (isSelected) colors.onPrimaryContainer else colors.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = accWithBal.account.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isForeignCurrency) {
                            Text(
                                text = accWithBal.account.currencyCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) colors.onPrimaryContainer else colors.primary
                            )
                            val ageDays = com.example.core.finance.FxRateHistoryCalculator.rateAgeDays(
                                accWithBal.account.rateUpdatedEpochDay
                            )
                            val isRateStale = ageDays == null ||
                                ageDays > com.example.core.finance.CurrencyExposureCalculator.STALE_THRESHOLD_DAYS
                            if (isRateStale) {
                                val badgeShape = RoundedCornerShape(Radius.pill)
                                val staleLabel = if (ageDays != null) "${ageDays}d" else "FX?"
                                Text(
                                    text = staleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.warning,
                                    modifier = Modifier
                                        .clip(badgeShape)
                                        .then(
                                            if (onStaleFxClick != null) {
                                                Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .semantics {
                                                        contentDescription = "Stale exchange rate for ${accWithBal.account.name}. Tap to update."
                                                    }
                                                    .clickable(role = Role.Button) {
                                                        haptics?.tick()
                                                        onStaleFxClick(accWithBal.account)
                                                    }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .background(colors.warning.copy(alpha = 0.16f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                        .testTag("wallet_stale_fx_badge_${accWithBal.account.id}")
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnimatedAmountText(
                            paisa = accWithBal.balancePaisa,
                            hidden = isMasked,
                            style = AmountStyle.small,
                            color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary
                        )
                        Text(
                            text = "· ${WalletActivityCalculator.accountTypeLabel(accWithBal.account.type)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.inkSecondary.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (onInspectWallet != null && accounts.isNotEmpty()) {
            val targetId = selectedAccountId ?: accounts.first().account.id
            val pillShape = RoundedCornerShape(Radius.m)
            Row(
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .clip(pillShape)
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, pillShape)
                    .clickable(role = Role.Button) {
                        haptics?.tick()
                        onInspectWallet(targetId)
                    }
                    .padding(horizontal = Space.m, vertical = Space.s)
                    .testTag("accounts_row_inspect_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = "Inspect wallet activity",
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (selectedAccountId != null) "Details" else "Summary",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary
                )
            }
        }
    }
}

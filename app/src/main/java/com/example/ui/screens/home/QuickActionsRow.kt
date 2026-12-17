package com.example.ui.screens.home

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LocalHaptics
import com.example.ui.components.rememberPressScale
import com.example.ui.theme.Elev
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass

@Composable
fun QuickActionsRow(
    onExpense: () -> Unit,
    onIncome: () -> Unit,
    onTransfer: () -> Unit,
    onKarz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        QuickActionTile(
            label = stringResource(R.string.home_action_expense),
            icon = Icons.Default.ArrowUpward,
            accentColor = colors.expense,
            testTag = "quick_action_expense",
            onClick = onExpense,
            modifier = Modifier.weight(1f)
        )

        QuickActionTile(
            label = stringResource(R.string.home_action_income),
            icon = Icons.Default.ArrowDownward,
            accentColor = colors.income,
            testTag = "quick_action_income",
            onClick = onIncome,
            modifier = Modifier.weight(1f)
        )

        QuickActionTile(
            label = stringResource(R.string.home_action_transfer),
            icon = Icons.Default.SwapHoriz,
            accentColor = colors.transfer,
            testTag = "quick_action_transfer",
            onClick = onTransfer,
            modifier = Modifier.weight(1f)
        )

        QuickActionTile(
            label = stringResource(R.string.home_action_karz),
            icon = Icons.Default.Handshake,
            accentColor = colors.debt,
            testTag = "quick_action_karz",
            onClick = onKarz,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val shape = RoundedCornerShape(Radius.m)

    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .hisaabGlass(shape = shape, variant = GlassVariant.Card, elevation = Elev.card)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                haptics?.tick()
                onClick()
            }
            .testTag(testTag)
            .padding(horizontal = 4.dp, vertical = Space.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

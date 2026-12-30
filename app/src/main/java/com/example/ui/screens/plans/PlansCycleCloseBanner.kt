package com.example.ui.screens.plans

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

/**
 * Quiet, dismissible cycle-close prompt shown when the prior month has no archived snapshot yet.
 * Extracted into `ui/screens/plans/` to keep `PlansHubScreen.kt` modular.
 */
@Composable
fun PlansCycleCloseBanner(
    visible: Boolean,
    periodLabel: String,
    onArchiveClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val reduceMotion = LocalReduceMotion.current

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.snap()) else fadeIn() + expandVertically(),
        exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.snap()) else fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(Radius.l),
            color = colors.primaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cycle_close_archive_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Space.m, top = Space.s, bottom = Space.s, end = Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Archive $periodLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                    Text(
                        text = "Save a read-only snapshot for month-over-month comparison.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.width(Space.xs))
                GlassButton(
                    onClick = {
                        haptics?.confirm()
                        onArchiveClick()
                    },
                    variant = GlassButtonVariant.Primary,
                    testTag = "cycle_close_archive_button",
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Save")
                }
                IconButton(
                    onClick = {
                        haptics?.tick()
                        onDismissClick()
                    },
                    modifier = Modifier
                        .size(Sizes.minTouch)
                        .testTag("cycle_close_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss archive reminder",
                        tint = colors.onPrimaryContainer
                    )
                }
            }
        }
    }
}

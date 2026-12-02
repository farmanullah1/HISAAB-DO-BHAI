package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.UiBannerMessage
import kotlinx.coroutines.delay

data class HisaabBannerHost(
    val banner: UiBannerMessage?,
    val onRetry: () -> Unit,
    val onDismiss: () -> Unit
)

val LocalHisaabBanner = staticCompositionLocalOf<HisaabBannerHost?> { null }

@Composable
fun GlobalErrorBanner(
    banner: UiBannerMessage?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    inline: Boolean = false
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(banner?.id) {
        if (banner != null && !banner.isError) {
            delay(3200)
            onDismiss()
        }
    }

    val duration = if (reduceMotion) 0 else Motion.FAST
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(tween(duration)) + expandVertically(tween(duration)),
        exit = fadeOut(tween(duration)) + shrinkVertically(tween(duration)),
        modifier = modifier
            .fillMaxWidth()
            .then(if (inline) Modifier else Modifier.statusBarsPadding())
            .padding(
                horizontal = Space.l,
                vertical = if (inline) Space.xs else Space.s
            )
    ) {
        if (banner != null) {
            val accent = if (banner.isError) colors.error else colors.success

            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = glass.chromeFill,
                border = BorderStroke(if (inline) 1.dp else 1.5.dp, accent.copy(alpha = 0.55f)),
                shadowElevation = if (inline) 2.dp else 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = Sizes.maxFormWidth)
                    .testTag("global_feedback_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Space.m, end = Space.xs, top = Space.xs, bottom = Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    Icon(
                        imageVector = if (banner.isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = banner.message,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (banner.isError && banner.retryAction != null) {
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("global_banner_retry")
                        ) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("global_banner_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss notification",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import kotlin.math.roundToInt

@Composable
fun GlassEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
    illustrationRes: Int? = null,
    actionTestTag: String = "glass_empty_state_action",
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val reduceMotion = LocalReduceMotion.current
    val floatOffset = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "glassEmptyFloat")
        val y by transition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glassEmptyY"
        )
        y
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        variant = GlassVariant.Card,
        contentPadding = PaddingValues(vertical = Space.xl, horizontal = Space.l)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (illustrationRes != null) {
                Box(
                    modifier = Modifier
                        .width(164.dp)
                        .height(123.dp)
                        .offset { IntOffset(0, floatOffset.roundToInt()) }
                        .clip(RoundedCornerShape(Radius.l))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(glass.borderHighlight, glass.borderEdge, glass.borderShadow)
                            ),
                            shape = RoundedCornerShape(Radius.l)
                        )
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = illustrationRes),
                        contentDescription = title,
                        modifier = Modifier
                            .width(164.dp)
                            .height(123.dp)
                            .clip(RoundedCornerShape(Radius.l)),
                        contentScale = ContentScale.Crop
                    )
                }
            } else {
                val primaryGlow = colors.primary
                val accentColor = colors.accent
                val iconTintColor = colors.onPrimaryContainer
                val shadowColor = colors.ink.copy(alpha = 0.16f)
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .offset { IntOffset(0, floatOffset.roundToInt()) }
                        .clip(CircleShape)
                        .background(colors.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.58f else 1f))
                        .border(1.dp, glass.borderHighlight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(shadowColor, Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.78f),
                                radius = size.width * 0.44f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryGlow.copy(alpha = 0.24f),
                                    accentColor.copy(alpha = 0.16f)
                                ),
                                center = Offset(size.width * 0.35f, size.height * 0.3f),
                                radius = size.width * 0.45f
                            ),
                            radius = size.width * 0.38f,
                            center = Offset(size.width * 0.5f, size.height * 0.5f)
                        )
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(Space.l))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.m)
            )

            if (actionTitle != null && onAction != null) {
                Spacer(modifier = Modifier.height(Space.l))
                GlassButton(
                    onClick = onAction,
                    variant = GlassButtonVariant.Primary,
                    testTag = actionTestTag
                ) {
                    Text(text = actionTitle)
                }
            }
        }
    }
}

@Composable
fun ClayEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
    illustrationRes: Int? = null,
    actionTestTag: String = "glass_empty_state_action",
    modifier: Modifier = Modifier
) = GlassEmptyState(
    icon = icon,
    title = title,
    description = description,
    actionTitle = actionTitle,
    onAction = onAction,
    illustrationRes = illustrationRes,
    actionTestTag = actionTestTag,
    modifier = modifier
)

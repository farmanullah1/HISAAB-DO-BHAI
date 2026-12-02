package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

@Composable
fun GlassEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
    illustrationRes: Int? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        variant = GlassVariant.Card,
        contentPadding = PaddingValues(vertical = Space.xxl, horizontal = Space.l)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (illustrationRes != null) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(24.dp))
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = illustrationRes),
                        contentDescription = title,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(RoundedCornerShape(24.dp)),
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
                        .clip(CircleShape)
                        .background(colors.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.55f else 1f))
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
                                    accentColor.copy(alpha = 0.14f)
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

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.l)
            )

            if (actionTitle != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                GlassButton(
                    onClick = onAction,
                    variant = GlassButtonVariant.Primary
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
    modifier: Modifier = Modifier
) = GlassEmptyState(
    icon = icon,
    title = title,
    description = description,
    actionTitle = actionTitle,
    onAction = onAction,
    illustrationRes = illustrationRes,
    modifier = modifier
)

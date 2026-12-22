package com.example.ui.prayer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.prayer.Qibla
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Space
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun QiblaCard(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    val bearing = Qibla.bearingDegrees(latitude, longitude)
    val cardinal = Qibla.cardinal(bearing)
    val distance = Qibla.distanceKm(latitude, longitude)

    val colors = HisaabTheme.colors

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.qibla_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink
        )

        Spacer(Modifier.height(Space.m))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.US, "%.1f° %s", bearing, cardinal),
                    style = AmountStyle.card,
                    color = colors.primary
                )
                Spacer(Modifier.height(Space.xs))
                Text(
                    text = stringResource(R.string.qibla_distance, String.format(Locale.US, "%,d", distance)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }

            // Static Compass Dial Canvas
            Canvas(
                modifier = Modifier
                    .size(96.dp)
                    .semantics {
                        contentDescription = "Qibla compass pointing $cardinal at ${String.format(Locale.US, "%.1f", bearing)} degrees"
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = (size.minDimension / 2f) - 6.dp.toPx()
                if (radius <= 0f) return@Canvas

                // Outer circle
                drawCircle(
                    color = colors.outline.copy(alpha = 0.5f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // North marker at top
                drawLine(
                    color = colors.danger,
                    start = Offset(center.x, center.y - radius),
                    end = Offset(center.x, center.y - radius + 10.dp.toPx()),
                    strokeWidth = 3.dp.toPx()
                )

                // South marker at bottom
                drawLine(
                    color = colors.inkSecondary.copy(alpha = 0.5f),
                    start = Offset(center.x, center.y + radius),
                    end = Offset(center.x, center.y + radius - 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )

                // Arrow rotated by Qibla bearing
                rotate(degrees = bearing.toFloat(), pivot = center) {
                    val arrowPath = Path().apply {
                        moveTo(center.x, center.y - radius + 12.dp.toPx()) // Tip pointing outward
                        lineTo(center.x - 7.dp.toPx(), center.y + 4.dp.toPx())
                        lineTo(center.x, center.y)
                        lineTo(center.x + 7.dp.toPx(), center.y + 4.dp.toPx())
                        close()
                    }
                    drawPath(path = arrowPath, color = colors.prayer)

                    // Pivot dot
                    drawCircle(color = colors.prayer, radius = 4.dp.toPx(), center = center)
                }
            }
        }

        Spacer(Modifier.height(Space.m))
        Text(
            text = stringResource(R.string.qibla_caption),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
    }
}

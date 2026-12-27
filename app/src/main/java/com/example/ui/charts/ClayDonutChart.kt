package com.example.ui.charts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.money.PkrFormatter
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Sizes
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

data class ChartSlice(
    val label: String,
    val valuePaisa: Long,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClayDonutChart(
    slices: List<ChartSlice>,
    totalExpensePaisa: Long,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val reduceMotion = LocalReduceMotion.current
    var selectedSliceIndex by remember { mutableIntStateOf(-1) }
    val animationProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(slices, reduceMotion) {
        if (reduceMotion) {
            animationProgress.snapTo(1f)
        } else {
            animationProgress.snapTo(0f)
            animationProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = Motion.SLOW)
            )
        }
    }

    val totalValue = remember(slices) {
        slices.sumOf { it.valuePaisa }.coerceAtLeast(1L)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("clay_donut_chart"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(230.dp)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val trackColor = colors.surfaceSunken
            val innerRingColor = colors.accent.copy(alpha = 0.24f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .pointerInput(slices, totalValue) {
                        detectTapGestures { tapOffset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = tapOffset.x - center.x
                            val dy = tapOffset.y - center.y
                            val dist = sqrt((dx * dx + dy * dy).toDouble())
                            val outerRadius = minOf(size.width, size.height) / 2f
                            val innerRadius = (outerRadius - 36.dp.toPx()).coerceAtLeast(0f)

                            if (outerRadius > 0f && dist in innerRadius..outerRadius) {
                                var angle = (atan2(dy.toDouble(), dx.toDouble()) * (180.0 / PI)).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                if (angle >= 360f) angle -= 360f

                                var currentAngle = 0f
                                slices.forEachIndexed { index, slice ->
                                    val sweep = (slice.valuePaisa.toFloat() / totalValue.toFloat()) * 360f
                                    if (angle >= currentAngle && angle <= currentAngle + sweep) {
                                        selectedSliceIndex = if (selectedSliceIndex == index) -1 else index
                                        return@detectTapGestures
                                    }
                                    currentAngle += sweep
                                }
                            } else {
                                selectedSliceIndex = -1
                            }
                        }
                    }
            ) {
                val strokeWidth = 28.dp.toPx()
                val radius = (size.minDimension - strokeWidth - 8.dp.toPx()) / 2f
                if (radius <= 0f) return@Canvas
                val topLeft = Offset((size.width - radius * 2f) / 2f, (size.height - radius * 2f) / 2f)
                val arcSize = Size(radius * 2f, radius * 2f)
                val gapDegrees = if (slices.size > 1) 3.5f else 0f

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                // Subtle antique-gold inner hairline framing the center readout
                drawCircle(
                    color = innerRingColor,
                    radius = (radius - strokeWidth * 0.68f).coerceAtLeast(4f),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )

                var startAngle = -90f
                slices.forEachIndexed { index, slice ->
                    val rawSweep = (slice.valuePaisa.toFloat() / totalValue.toFloat()) * 360f * animationProgress.value
                    val isSelected = selectedSliceIndex == index
                    val drawSweep = (rawSweep - gapDegrees).coerceAtLeast(0.5f)
                    val currentStrokeWidth = if (isSelected) strokeWidth + 7.dp.toPx() else strokeWidth

                    if (isSelected) {
                        drawArc(
                            color = slice.color.copy(alpha = 0.22f),
                            startAngle = startAngle + gapDegrees / 2f,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = currentStrokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    drawArc(
                        color = slice.color,
                        startAngle = startAngle + gapDegrees / 2f,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = currentStrokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }

            AnimatedContent(
                targetState = selectedSliceIndex,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "donutCenter"
            ) { selIdx ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                if (selIdx in slices.indices) {
                    val sel = slices[selIdx]
                    val pct = ((sel.valuePaisa.toFloat() / totalValue.toFloat()) * 100).toInt()
                    Text(
                        text = sel.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = PkrFormatter.formatPaisa(sel.valuePaisa),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "$pct% of expenses",
                        style = MaterialTheme.typography.labelSmall,
                        color = sel.color,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "Total Spending",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = PkrFormatter.formatPaisa(totalExpensePaisa),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "${slices.size} Categories",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEachIndexed { index, slice ->
                val isSelected = selectedSliceIndex == index
                val pct = ((slice.valuePaisa.toFloat() / totalValue.toFloat()) * 100).toInt()

                Row(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) colors.primaryContainer else HisaabTheme.glass.subtleFill)
                        .border(
                            1.dp,
                            if (isSelected) colors.primary else colors.outline,
                            RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            selectedSliceIndex = if (isSelected) -1 else index
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(slice.color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${slice.label} ($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}


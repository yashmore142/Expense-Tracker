package org.example.expense_tracker.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.expense_tracker.domain.model.BarEntry
import org.example.expense_tracker.domain.model.CategorySpending
import org.example.expense_tracker.presentation.theme.categoryColor
import org.example.expense_tracker.presentation.util.LocalCurrency
import org.example.expense_tracker.presentation.util.Money
import kotlin.math.roundToInt

/** Animated donut chart of category spending with the total in the middle. */
@Composable
fun DonutChart(
    data: List<CategorySpending>,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
    thickness: Dp = 22.dp,
    centerLabel: String = "Spent",
) {
    val progress = remember(data) { Animatable(0f) }
    LaunchedEffect(data) { progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val currency = LocalCurrency.current
    val total = data.sumOf { it.amount }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = thickness.toPx()
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            val gap = if (data.size > 1) 2f else 0f
            var start = -90f
            data.forEach { slice ->
                val sweep = 360f * slice.fraction * progress.value
                if (sweep > gap) {
                    drawArc(
                        color = categoryColor(slice.category.color),
                        startAngle = start + gap / 2,
                        sweepAngle = sweep - gap,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Butt),
                    )
                }
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Money.short(total, currency), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun ChartLegend(data: List<CategorySpending>, modifier: Modifier = Modifier, maxItems: Int = 5) {
    val currency = LocalCurrency.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        data.take(maxItems).forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(categoryColor(item.category.color)))
                Spacer(Modifier.width(8.dp))
                Text(
                    item.category.name,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${(item.fraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (data.size > maxItems) {
            val rest = data.drop(maxItems).sumOf { it.amount }
            Text(
                "+${data.size - maxItems} more · ${Money.short(rest, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Animated vertical bar chart. The tallest bar is highlighted. */
@Composable
fun BarChart(
    bars: List<BarEntry>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 180.dp,
) {
    val progress = remember(bars) { Animatable(0f) }
    LaunchedEffect(bars) { progress.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val currency = LocalCurrency.current
    val max = (bars.maxOfOrNull { it.amount } ?: 0L).coerceAtLeast(1L)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val muted = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val track = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val highlighted = bars.indexOfFirst { it.amount == max && it.amount > 0 }

    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(chartHeight),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            bars.forEachIndexed { index, bar ->
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (index == highlighted) {
                        Text(
                            Money.short(bar.amount, currency),
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Canvas(Modifier.fillMaxWidth(0.72f).weight(1f)) {
                        val radius = CornerRadius(size.width / 2.5f)
                        drawRoundRect(track, cornerRadius = radius)
                        val h = size.height * (bar.amount.toFloat() / max) * progress.value
                        if (h > 0f) {
                            drawRoundRect(
                                brush = if (index == highlighted) Brush.verticalGradient(listOf(secondary, primary)) else Brush.verticalGradient(listOf(muted, muted)),
                                topLeft = Offset(0f, size.height - h),
                                size = Size(size.width, h),
                                cornerRadius = radius,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            bars.forEach { bar ->
                Text(
                    bar.label,
                    modifier = Modifier.weight(1f).padding(horizontal = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

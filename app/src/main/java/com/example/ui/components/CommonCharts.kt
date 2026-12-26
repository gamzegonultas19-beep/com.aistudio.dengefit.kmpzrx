package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CyclePhase
import com.example.domain.HealthCalculators
import com.example.ui.theme.PhaseFollicular
import com.example.ui.theme.PhaseLuteal
import com.example.ui.theme.PhaseMenstrual
import com.example.ui.theme.PhaseOvulation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CalorieGaugeRing(
    remaining: Int,
    target: Int,
    consumed: Int,
    burned: Int,
    modifier: Modifier = Modifier
) {
    val effectiveTarget = (target + burned).coerceAtLeast(1)
    val rawProgress = (consumed.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1.15f)
    val progress by animateFloatAsState(
        targetValue = rawProgress.coerceAtMost(1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "calRing"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val isOver = remaining < 0

    Box(modifier = modifier.size(188.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = 16.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)

            drawArc(
                color = track,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = if (isOver) listOf(secondary, secondary.copy(alpha = 0.7f))
                    else listOf(primary, Color(0xFF4F8A76), secondary)
                ),
                startAngle = 140f,
                sweepAngle = 260f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isOver) "Aşılan" else "Kalan",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${kotlin.math.abs(remaining)}",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = if (isOver) secondary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MacroBar(
    label: String,
    currentG: Float,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val pct by animateFloatAsState(
        targetValue = (currentG / targetG.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f),
        label = label
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "${currentG.toInt()}/${targetG}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(
                color = color.copy(alpha = 0.16f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            if (pct > 0f) {
                drawRoundRect(
                    color = color,
                    size = Size(size.width * pct, size.height),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
    }
}

@Composable
fun CycleWheelChart(
    currentDay: Int,
    cycleLength: Int,
    activePhase: CyclePhase,
    modifier: Modifier = Modifier
) {
    val safeLen = cycleLength.coerceIn(21, 38)
    val dayAngle = (((currentDay - 1).toFloat() / safeLen.toFloat()) * 360f) - 90f
    val menstrualSweep = (5f / safeLen) * 360f
    val ovDay = (safeLen - 14).coerceIn(10, 24)
    val follicularSweep = (((ovDay - 6).coerceAtLeast(2)).toFloat() / safeLen) * 360f
    val ovulationSweep = (3f / safeLen) * 360f
    val lutealSweep = (360f - menstrualSweep - follicularSweep - ovulationSweep).coerceAtLeast(30f)

    Box(modifier = modifier.size(196.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val stroke = 20.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            val gap = 3.5f

            var start = -90f
            val segments = listOf(
                menstrualSweep to PhaseMenstrual,
                follicularSweep to PhaseFollicular,
                ovulationSweep to PhaseOvulation,
                lutealSweep to PhaseLuteal
            )
            segments.forEach { (sweep, col) ->
                drawArc(
                    color = col,
                    startAngle = start + gap / 2f,
                    sweepAngle = (sweep - gap).coerceAtLeast(4f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                start += sweep
            }

            // Current day marker bead
            val radius = (size.minDimension - stroke) / 2f
            val rad = dayAngle * PI / 180.0
            val bx = center.x + (radius * cos(rad)).toFloat()
            val by = center.y + (radius * sin(rad)).toFloat()
            drawCircle(color = Color.White, radius = 12.dp.toPx(), center = Offset(bx, by))
            drawCircle(
                color = phaseColor(activePhase),
                radius = 7.dp.toPx(),
                center = Offset(bx, by)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Gün $currentDay",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = activePhase.label,
                style = MaterialTheme.typography.labelLarge,
                color = phaseColor(activePhase),
                textAlign = TextAlign.Center
            )
            Text(
                text = "$safeLen günlük döngü",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyBurnBarChart(
    dailyValues: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val maxVal = (dailyValues.maxOfOrNull { it.second } ?: 0).coerceAtLeast(300)
    val barColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            dailyValues.forEachIndexed { idx, (_, value) ->
                val isToday = idx == dailyValues.lastIndex
                val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (value > 0) {
                        Text(
                            text = "$value",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) barColor else textColor
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = CornerRadius(12f, 12f),
                            size = size
                        )
                        if (frac > 0f) {
                            val bh = (size.height * frac).coerceAtLeast(10f)
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (isToday) listOf(barColor, barColor.copy(alpha = 0.78f))
                                    else listOf(Color(0xFF4F8A76), Color(0xFF2F5D50))
                                ),
                                topLeft = Offset(0f, size.height - bh),
                                size = Size(size.width, bh),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dailyValues.forEachIndexed { idx, (label, _) ->
                val isToday = idx == dailyValues.lastIndex
                Text(
                    text = if (isToday) "Bugün" else label.replaceFirstChar { it.uppercase() },
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) barColor else textColor
                )
            }
        }
    }
}

fun phaseColor(phase: CyclePhase): Color = when (phase) {
    CyclePhase.MENSTRUAL -> PhaseMenstrual
    CyclePhase.FOLLICULAR -> PhaseFollicular
    CyclePhase.OVULATION -> PhaseOvulation
    CyclePhase.LUTEAL -> PhaseLuteal
}

fun formatNumberTr(n: Int): String = "%,d".format(java.util.Locale("tr", "TR"), n)

fun buildWeeklyBurnSeries(burns: List<com.example.data.model.DailyBurnSum>): List<Pair<String, Int>> {
    val map = burns.associate { it.dateKey to it.totalBurned }
    return (6 downTo 0).map { back ->
        val key = HealthCalculators.dayKeyOffset(-back)
        HealthCalculators.shortDayLabel(-back) to (map[key] ?: 0)
    }
}

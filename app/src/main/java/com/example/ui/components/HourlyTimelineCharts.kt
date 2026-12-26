package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.MetabolismTimePoint
import com.example.domain.SimMealEvent
import kotlin.math.roundToInt

enum class HourlyChartLens(val label: String) {
    GLUCOSE_INSULIN("Şeker & İnsülin"),
    GLYCOGEN_KETONE("Glikojen & Keton"),
    CIRCADIAN_HORMONES("Hormonlar")
}

val LumGlucoseColor = Color(0xFFFF8C69)
val LumInsulinColor = Color(0xFFF0B44C)
val LumFatBurnColor = Color(0xFF2F9D7E)
val LumKetoneColor = Color(0xFF8C72D6)
val LumLiverColor = Color(0xFF39C18E)
val LumMuscleColor = Color(0xFF4B9EB0)
val LumGhrelinColor = Color(0xFFC46447)
val LumLeptinColor = Color(0xFF2F7A65)
val LumCortisolColor = Color(0xFFD08438)
val LumMelatoninColor = Color(0xFF7B5EA7)

@Composable
fun HourlyTimelineChart(
    points: List<MetabolismTimePoint>,
    baselinePoints: List<MetabolismTimePoint>,
    meals: List<SimMealEvent>,
    lens: HourlyChartLens,
    selectedStep: Int,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val textColor = android.graphics.Color.rgb(86, 92, 82)

    fun xToStep(x: Float, width: Float): Int {
        val leftPad = 36f
        val rightPad = 14f
        val chartW = (width - leftPad - rightPad).coerceAtLeast(1f)
        val frac = ((x - leftPad) / chartW).coerceIn(0f, 1f)
        return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(195.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset -> onSelectStep(xToStep(offset.x, size.width.toFloat())) }
                }
                .pointerInput(points.size) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onSelectStep(xToStep(change.position.x, size.width.toFloat()))
                    }
                }
        ) {
            if (points.size < 2) return@Canvas
            val leftPad = 36f
            val rightPad = 14f
            val topPad = 20f
            val bottomPad = 26f
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)
            val baseY = topPad + chartH

            fun pt(idx: Int, norm01: Float): Offset {
                val x = leftPad + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
                val y = topPad + chartH * (1f - norm01.coerceIn(0f, 1f))
                return Offset(x, y)
            }

            // Gridlines
            listOf(0.25f, 0.5f, 0.75f).forEach { lvl ->
                val y = topPad + chartH * (1f - lvl)
                drawLine(gridColor.copy(alpha = 0.55f), Offset(leftPad, y), Offset(size.width - rightPad, y), 1.1f)
            }

            // Meal timestamp pins at top
            meals.forEach { meal ->
                val frac = (meal.minuteOfDay / (24f * 60f)).coerceIn(0f, 1f)
                val mx = leftPad + frac * chartW
                val pinCol = if (meal.isPreMealTest) Color(0xFFD94A38) else LumGlucoseColor.copy(alpha = 0.72f)
                drawLine(pinCol, Offset(mx, topPad), Offset(mx, baseY), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 5f)))
                drawCircle(pinCol, radius = if (meal.isPreMealTest) 6.5f else 4.5f, center = Offset(mx, topPad - 6f))
            }

            fun drawCurve(values: List<Float>, color: Color, fillAlpha: Float = 0f, strokeWidth: Float = 4.2f, dashed: Boolean = false) {
                val p = Path()
                val f = Path()
                val p0 = pt(0, values[0])
                p.moveTo(p0.x, p0.y)
                f.moveTo(p0.x, baseY)
                f.lineTo(p0.x, p0.y)
                for (i in 1 until values.size) {
                    val a = pt(i - 1, values[i - 1])
                    val b = pt(i, values[i])
                    val mid = (a.x + b.x) / 2f
                    p.cubicTo(mid, a.y, mid, b.y, b.x, b.y)
                    f.cubicTo(mid, a.y, mid, b.y, b.x, b.y)
                }
                val last = pt(values.lastIndex, values.last())
                f.lineTo(last.x, baseY)
                f.close()
                if (fillAlpha > 0f) {
                    drawPath(
                        f,
                        Brush.verticalGradient(listOf(color.copy(alpha = fillAlpha), Color.Transparent), topPad, baseY)
                    )
                }
                drawPath(
                    p, color,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                    )
                )
            }

            when (lens) {
                HourlyChartLens.GLUCOSE_INSULIN -> {
                    if (baselinePoints != points) {
                        drawCurve(
                            baselinePoints.map { ((it.glucoseMgDl - 65f) / 140f).coerceIn(0f, 1f) },
                            Color.Gray.copy(alpha = 0.5f), strokeWidth = 2.4f, dashed = true
                        )
                    }
                    drawCurve(points.map { it.fatBurnPct / 100f }, LumFatBurnColor, fillAlpha = 0.16f, strokeWidth = 4.0f)
                    drawCurve(points.map { ((it.insulinUiu - 3f) / 48f).coerceIn(0f, 1f) }, LumInsulinColor, fillAlpha = 0.12f, strokeWidth = 4.0f)
                    drawCurve(points.map { ((it.glucoseMgDl - 65f) / 140f).coerceIn(0f, 1f) }, LumGlucoseColor, fillAlpha = 0.18f, strokeWidth = 4.8f)
                }
                HourlyChartLens.GLYCOGEN_KETONE -> {
                    drawCurve(points.map { it.muscleGlycogenPct / 100f }, LumMuscleColor, fillAlpha = 0.12f, strokeWidth = 4.0f)
                    drawCurve(points.map { it.liverGlycogenPct / 100f }, LumLiverColor, fillAlpha = 0.18f, strokeWidth = 4.4f)
                    drawCurve(points.map { (it.ketonesMmol / 1.4f).coerceIn(0f, 1f) }, LumKetoneColor, fillAlpha = 0.16f, strokeWidth = 4.0f, dashed = true)
                }
                HourlyChartLens.CIRCADIAN_HORMONES -> {
                    drawCurve(points.map { it.melatoninPct / 100f }, LumMelatoninColor, fillAlpha = 0.12f, strokeWidth = 3.8f)
                    drawCurve(points.map { it.cortisolPct / 100f }, LumCortisolColor, fillAlpha = 0.10f, strokeWidth = 3.8f)
                    drawCurve(points.map { it.leptinPct / 100f }, LumLeptinColor, fillAlpha = 0.12f, strokeWidth = 4.0f)
                    drawCurve(points.map { it.ghrelinPct / 100f }, LumGhrelinColor, fillAlpha = 0.14f, strokeWidth = 4.2f)
                }
            }

            // Selected time cursor
            val curX = pt(selectedStep.coerceIn(0, points.lastIndex), 0.5f).x
            drawLine(Color(0xFF2F5D50), Offset(curX, topPad - 4f), Offset(curX, baseY), 2.5f)
            drawCircle(Color(0xFF2F5D50), 5.5f, Offset(curX, baseY))

            // Hour ticks
            val pText = Paint().apply {
                color = textColor
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            listOf(0 to "00", 24 to "06", 48 to "12", 72 to "18", 95 to "24").forEach { (idx, lbl) ->
                val x = pt(idx, 0f).x
                drawContext.canvas.nativeCanvas.drawText("${lbl}:00", x, size.height - 5f, pText)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            when (lens) {
                HourlyChartLens.GLUCOSE_INSULIN -> {
                    TinyLegend("Kan Şekeri", LumGlucoseColor)
                    TinyLegend("İnsülin", LumInsulinColor)
                    TinyLegend("Yağ Yakımı", LumFatBurnColor)
                }
                HourlyChartLens.GLYCOGEN_KETONE -> {
                    TinyLegend("Karaciğer Glik.", LumLiverColor)
                    TinyLegend("Kas Glik.", LumMuscleColor)
                    TinyLegend("Keton", LumKetoneColor)
                }
                HourlyChartLens.CIRCADIAN_HORMONES -> {
                    TinyLegend("Ghrelin", LumGhrelinColor)
                    TinyLegend("Leptin", LumLeptinColor)
                    TinyLegend("Kortizol", LumCortisolColor)
                    TinyLegend("Melatonin", LumMelatoninColor)
                }
            }
        }
    }
}

@Composable
fun KrebsAtpFuelBar(point: MetabolismTimePoint, modifier: Modifier = Modifier) {
    val g = point.atpGlucosePct / 100f
    val f = point.atpFatPct / 100f
    val k = point.atpKetonePct / 100f
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Krebs Döngüsü · Hücresel ATP Yakıtı", style = MaterialTheme.typography.titleSmall)
            Text("${point.kcalPerHour} kcal/sa", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
            drawRoundRect(Color.LightGray.copy(alpha = 0.25f), cornerRadius = CornerRadius(12f, 12f))
            val gw = size.width * g
            val fw = size.width * f
            val kw = size.width * k
            drawRect(LumGlucoseColor, Offset(0f, 0f), Size(gw, size.height))
            drawRect(LumFatBurnColor, Offset(gw, 0f), Size(fw, size.height))
            drawRect(LumKetoneColor, Offset(gw + fw, 0f), Size(kw, size.height))
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TinyLegend("Glikoz %${point.atpGlucosePct}", LumGlucoseColor)
            TinyLegend("Yağ %${point.atpFatPct}", LumFatBurnColor)
            TinyLegend("Keton %${point.atpKetonePct}", LumKetoneColor)
        }
    }
}

@Composable
private fun TinyLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

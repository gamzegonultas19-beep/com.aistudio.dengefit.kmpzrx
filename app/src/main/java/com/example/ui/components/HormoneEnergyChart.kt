package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CyclePhase
import com.example.domain.HormoneDaySnapshot
import com.example.domain.HormoneEnergyModel
import com.example.ui.theme.PhaseFollicular
import com.example.ui.theme.PhaseLuteal
import com.example.ui.theme.PhaseMenstrual
import com.example.ui.theme.PhaseOvulation
import kotlin.math.roundToInt

private val EnergyAccent = Color(0xFFC46447)
private val EstrogenAccent = Color(0xFF2F7A65)
private val ProgesteroneAccent = Color(0xFF7B5EA7)
private val LhAccent = Color(0xFFD08438)

/**
 * Interactive multi-curve Hormone & Energy Cycle mechanism.
 * Supports tap & drag scrubbing across every day of the cycle with
 * live hormone level readouts, phase tint bands, and correlated energy insights.
 */
@Composable
fun HormoneEnergyMechanismCard(
    activeCycleDay: Int,
    cycleLength: Int,
    inspectedDay: Int,
    onInspectDay: (Int) -> Unit,
    onSetActiveDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val series = remember(cycleLength) { HormoneEnergyModel.buildCycleSeries(cycleLength) }
    val safeIndex = (inspectedDay - 1).coerceIn(0, series.lastIndex)
    val snapshot = series[safeIndex]
    val activePhaseColor = phaseColor(snapshot.phase)

    var showEnergy by remember { mutableStateOf(true) }
    var showEstrogen by remember { mutableStateOf(true) }
    var showProgesterone by remember { mutableStateOf(true) }
    var showLh by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth().testTag("hormone_energy_mechanism_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Hormon & Enerji Döngüsü",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        "Grafiğe dokunun veya kaydırarak gün bazlı hormon ve enerji değişimini inceleyin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = activePhaseColor.copy(alpha = 0.14f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Gün ${snapshot.day}",
                            style = MaterialTheme.typography.labelLarge,
                            color = activePhaseColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            snapshot.phase.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = activePhaseColor
                        )
                    }
                }
            }

            // Toggleable Curve Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LayerChip("Enerji", EnergyAccent, showEnergy) { showEnergy = !showEnergy }
                LayerChip("Östrojen", EstrogenAccent, showEstrogen) { showEstrogen = !showEstrogen }
                LayerChip("Progesteron", ProgesteroneAccent, showProgesterone) { showProgesterone = !showProgesterone }
                LayerChip("LH", LhAccent, showLh) { showLh = !showLh }
            }

            // Interactive Multi-Curve Canvas
            HormoneEnergyCanvas(
                series = series,
                selectedIndex = safeIndex,
                activeDayIndex = (activeCycleDay - 1).coerceIn(0, series.lastIndex),
                showEnergy = showEnergy,
                showEstrogen = showEstrogen,
                showProgesterone = showProgesterone,
                showLh = showLh,
                onSelectDay = onInspectDay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .testTag("hormone_energy_chart")
            )

            // Phase Axis Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PhaseDotLabel("Âdet", PhaseMenstrual)
                PhaseDotLabel("Foliküler", PhaseFollicular)
                PhaseDotLabel("Ovulasyon", PhaseOvulation)
                PhaseDotLabel("Luteal", PhaseLuteal)
            }

            // Live Selected-Day Hormone & Energy Bars
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HormoneBarRow(
                        label = "Enerji Seviyesi",
                        valuePct = snapshot.energyPct,
                        status = snapshot.energyLabel,
                        color = EnergyAccent
                    )
                    HormoneBarRow(
                        label = "Östrojen",
                        valuePct = snapshot.estrogenPct,
                        status = snapshot.estrogenTrend,
                        color = EstrogenAccent
                    )
                    HormoneBarRow(
                        label = "Progesteron",
                        valuePct = snapshot.progesteronePct,
                        status = snapshot.progesteroneTrend,
                        color = ProgesteroneAccent
                    )
                    HormoneBarRow(
                        label = "LH (Ovulasyon)",
                        valuePct = snapshot.lhPct,
                        status = if (snapshot.lhPct >= 65) "Zirve Dalgası" else "Temel",
                        color = LhAccent
                    )
                }
            }

            // 4-Pillar Bio-State Summary Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BioMetricMiniCard(
                        icon = Icons.Rounded.Bolt,
                        label = "Fiziksel Enerji",
                        value = "%${snapshot.energyPct} · ${snapshot.energyLabel}",
                        accent = EnergyAccent,
                        modifier = Modifier.weight(1f)
                    )
                    BioMetricMiniCard(
                        icon = Icons.Rounded.Psychology,
                        label = "Zihinsel Odak",
                        value = "%${snapshot.mentalFocusPct}",
                        accent = EstrogenAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BioMetricMiniCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "Metabolik Eğilim",
                        value = if (snapshot.metabolismDeltaKcal > 0) "+${snapshot.metabolismDeltaKcal} kcal/gün" else "Standart Bazal",
                        accent = LhAccent,
                        modifier = Modifier.weight(1f)
                    )
                    BioMetricMiniCard(
                        icon = Icons.Rounded.FitnessCenter,
                        label = "Antrenman Temposu",
                        value = snapshot.workoutIntensity,
                        accent = ProgesteroneAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Mechanism Correlation Insight
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = activePhaseColor.copy(alpha = 0.09f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        snapshot.mechanismInsight,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = activePhaseColor
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            snapshot.appetiteNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = activePhaseColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Sync inspected day as active day button
            if (snapshot.day != activeCycleDay) {
                OutlinedButton(
                    onClick = { onSetActiveDay(snapshot.day) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_cycle_day_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${snapshot.day}. Günü Bugünkü Günüm Olarak Ayarla")
                }
            }
        }
    }
}

@Composable
private fun HormoneEnergyCanvas(
    series: List<HormoneDaySnapshot>,
    selectedIndex: Int,
    activeDayIndex: Int,
    showEnergy: Boolean,
    showEstrogen: Boolean,
    showProgesterone: Boolean,
    showLh: Boolean,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelTextColor = android.graphics.Color.rgb(86, 92, 82)
    val selectedDayXFrac = if (series.size <= 1) 0f else selectedIndex.toFloat() / (series.size - 1).toFloat()

    fun xToDay(x: Float, width: Float): Int {
        val leftPad = 36f
        val rightPad = 14f
        val chartW = (width - leftPad - rightPad).coerceAtLeast(1f)
        val frac = ((x - leftPad) / chartW).coerceIn(0f, 1f)
        return (frac * (series.size - 1)).roundToInt() + 1
    }

    Canvas(
        modifier = modifier
            .pointerInput(series.size) {
                detectTapGestures { offset ->
                    onSelectDay(xToDay(offset.x, size.width.toFloat()))
                }
            }
            .pointerInput(series.size) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSelectDay(xToDay(change.position.x, size.width.toFloat()))
                }
            }
    ) {
        if (series.isEmpty()) return@Canvas
        val leftPad = 38f
        val rightPad = 14f
        val topPad = 18f
        val bottomPad = 28f
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)
        val baseY = topPad + chartH

        // Background phase tint bands
        var bandStart = 0
        while (bandStart < series.size) {
            val ph = series[bandStart].phase
            var bandEnd = bandStart
            while (bandEnd + 1 < series.size && series[bandEnd + 1].phase == ph) {
                bandEnd++
            }
            val x1 = leftPad + (bandStart.toFloat() / (series.size - 1).coerceAtLeast(1)) * chartW
            val x2 = leftPad + (bandEnd.toFloat() / (series.size - 1).coerceAtLeast(1)) * chartW
            val bandW = (x2 - x1).coerceAtLeast(chartW / series.size)
            drawRoundRect(
                color = phaseColor(ph).copy(alpha = 0.08f),
                topLeft = Offset(x1, topPad),
                size = Size((bandW).coerceAtMost(size.width - rightPad - x1), chartH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            bandStart = bandEnd + 1
        }

        // Horizontal Y-axis gridlines
        val yPaint = Paint().apply {
            color = labelTextColor
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        listOf(0.2f to "Az", 0.55f to "Orta", 0.90f to "Çok").forEach { (level, txt) ->
            val y = topPad + chartH * (1f - level)
            drawLine(
                color = gridColor.copy(alpha = 0.65f),
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            )
            drawContext.canvas.nativeCanvas.drawText(txt, leftPad - 6f, y + 7f, yPaint)
        }

        fun pointFor(idx: Int, pct: Int): Offset {
            val x = leftPad + (idx.toFloat() / (series.size - 1).coerceAtLeast(1)) * chartW
            val y = topPad + chartH * (1f - (pct / 100f).coerceIn(0f, 1f))
            return Offset(x, y)
        }

        fun drawSmoothCurve(
            values: List<Int>,
            color: Color,
            fillAlpha: Float = 0f,
            strokeWidth: Float = 4.5f,
            dashed: Boolean = false
        ) {
            if (values.size < 2) return
            val path = Path()
            val fillPath = Path()
            val first = pointFor(0, values[0])
            path.moveTo(first.x, first.y)
            fillPath.moveTo(first.x, baseY)
            fillPath.lineTo(first.x, first.y)

            for (i in 1 until values.size) {
                val p0 = pointFor(i - 1, values[i - 1])
                val p1 = pointFor(i, values[i])
                val midX = (p0.x + p1.x) / 2f
                path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                fillPath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
            val last = pointFor(values.lastIndex, values.last())
            fillPath.lineTo(last.x, baseY)
            fillPath.close()

            if (fillAlpha > 0f) {
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = fillAlpha), color.copy(alpha = 0.01f)),
                        startY = topPad,
                        endY = baseY
                    )
                )
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(9f, 7f)) else null
                )
            )
        }

        // Draw layered hormone & energy curves
        if (showLh) {
            drawSmoothCurve(series.map { it.lhPct }, LhAccent, fillAlpha = 0.14f, strokeWidth = 3.2f, dashed = true)
        }
        if (showProgesterone) {
            drawSmoothCurve(series.map { it.progesteronePct }, ProgesteroneAccent, fillAlpha = 0.12f, strokeWidth = 4.0f)
        }
        if (showEstrogen) {
            drawSmoothCurve(series.map { it.estrogenPct }, EstrogenAccent, fillAlpha = 0.14f, strokeWidth = 4.0f)
        }
        if (showEnergy) {
            drawSmoothCurve(series.map { it.energyPct }, EnergyAccent, fillAlpha = 0.24f, strokeWidth = 5.4f)
        }

        // Active user cycle day subtle marker
        val activeX = leftPad + (activeDayIndex.toFloat() / (series.size - 1).coerceAtLeast(1)) * chartW
        drawLine(
            color = Color(0xFF2F5D50).copy(alpha = 0.35f),
            start = Offset(activeX, topPad),
            end = Offset(activeX, baseY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
        )

        // Inspected day interactive scrubbing cursor
        val selX = leftPad + selectedDayXFrac * chartW
        val selItem = series[selectedIndex]
        drawLine(
            color = phaseColor(selItem.phase).copy(alpha = 0.85f),
            start = Offset(selX, topPad - 4f),
            end = Offset(selX, baseY),
            strokeWidth = 2.6f
        )

        fun drawNode(pct: Int, color: Color, r: Float = 7.5f) {
            val pt = pointFor(selectedIndex, pct)
            drawCircle(Color.White, radius = r + 3f, center = pt)
            drawCircle(color, radius = r, center = pt)
        }
        if (showLh) drawNode(selItem.lhPct, LhAccent, 6.2f)
        if (showProgesterone) drawNode(selItem.progesteronePct, ProgesteroneAccent, 7f)
        if (showEstrogen) drawNode(selItem.estrogenPct, EstrogenAccent, 7f)
        if (showEnergy) drawNode(selItem.energyPct, EnergyAccent, 8.8f)

        // X-axis day ticks
        val xPaint = Paint().apply {
            color = labelTextColor
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        val tickDays = listOf(1, 5, 10, (series.size - 14).coerceIn(10, 22), 21, series.size)
            .distinct()
            .sorted()
        tickDays.forEach { d ->
            val x = leftPad + ((d - 1).toFloat() / (series.size - 1).coerceAtLeast(1)) * chartW
            drawContext.canvas.nativeCanvas.drawText("$d", x, size.height - 6f, xPaint)
        }
    }
}

@Composable
private fun LayerChip(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(if (selected) color else color.copy(alpha = 0.35f), CircleShape)
            )
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color.copy(alpha = 0.14f),
            selectedLabelColor = color
        )
    )
}

@Composable
private fun PhaseDotLabel(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HormoneBarRow(
    label: String,
    valuePct: Int,
    status: String,
    color: Color
) {
    val animatedFrac by animateFloatAsState(
        targetValue = (valuePct / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = label
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "%$valuePct · $status",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(color = color.copy(alpha = 0.15f), cornerRadius = CornerRadius(10f, 10f))
            if (animatedFrac > 0f) {
                drawRoundRect(
                    color = color,
                    size = Size(size.width * animatedFrac, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
    }
}

@Composable
private fun BioMetricMiniCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(30.dp).background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

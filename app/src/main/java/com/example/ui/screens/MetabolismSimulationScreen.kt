package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.example.ui.components.KrebsCycleContent
import com.example.ui.components.LumoraLiveMetabolismContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.domain.ActivityLevel
import com.example.domain.EnergyBreakdown
import com.example.domain.Gender
import com.example.domain.HealthCalculators
import com.example.domain.MetabolismParams
import com.example.domain.MetabolismSimulationModel
import com.example.domain.MetabolismWeekPoint
import com.example.ui.theme.HydrationBlue
import com.example.ui.viewmodel.DengeUiState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val SimBmrColor = Color(0xFF2F5D50)
private val SimNeatColor = Color(0xFF5F8D6A)
private val SimExerciseColor = Color(0xFFC46447)
private val SimTefColor = Color(0xFFD08C3E)
private val SimBonusColor = HydrationBlue
private val SimLinearColor = Color(0xFF8C867B)

@Composable
fun MetabolismSimulationScreen(
    state: DengeUiState,
    onBack: () -> Unit,
    onApplyWaterGoalMl: (Int) -> Unit,
    initialSimMode: Int = 0,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val gender = remember(state.profile.gender) {
        runCatching { Gender.valueOf(state.profile.gender) }.getOrDefault(Gender.FEMALE)
    }
    val activity = remember(state.profile.activityLevel) {
        runCatching { ActivityLevel.valueOf(state.profile.activityLevel) }.getOrDefault(ActivityLevel.MODERATE)
    }

    var dailyIntake by remember(state.metrics.targetCalories) {
        mutableIntStateOf(state.metrics.targetCalories.coerceIn(1100, 3200))
    }
    var dailyExercise by remember {
        mutableIntStateOf(if (state.caloriesBurned > 0) state.caloriesBurned.coerceIn(0, 900) else 250)
    }
    var dailyWaterL by remember(state.metrics.dailyWaterMl) {
        mutableDoubleStateOf((state.metrics.dailyWaterMl / 1000.0).coerceIn(1.0, 4.0))
    }
    var sleepHours by remember { mutableDoubleStateOf(7.5) }
    var proteinPct by remember { mutableIntStateOf(26) }
    var includeCycle by remember { mutableStateOf(gender == Gender.FEMALE) }
    var weeks by remember { mutableIntStateOf(12) }
    var inspectedWeek by remember { mutableIntStateOf(12) }
    var simMode by remember(initialSimMode) { mutableIntStateOf(initialSimMode.coerceIn(0, 2)) } // 0=Canlı 24s, 1=Haftalık, 2=Krebs

    val params = remember(
        state.profile, gender, activity, dailyIntake, dailyExercise,
        dailyWaterL, sleepHours, proteinPct, includeCycle, weeks
    ) {
        MetabolismParams(
            startWeightKg = state.profile.weightKg,
            targetWeightKg = state.profile.targetWeightKg,
            heightCm = state.profile.heightCm,
            age = state.profile.age,
            gender = gender,
            activityLevel = activity,
            dailyIntakeKcal = dailyIntake,
            dailyExerciseKcal = dailyExercise,
            dailyWaterLiters = dailyWaterL,
            sleepHours = sleepHours,
            proteinRatioPct = proteinPct,
            includeCycleThermogenesis = includeCycle,
            durationWeeks = weeks
        )
    }

    val result = remember(params) { MetabolismSimulationModel.simulate(params) }
    val safeInspected = inspectedWeek.coerceIn(0, result.points.lastIndex)
    val point = result.points[safeInspected]

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("simulation_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri dön")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Metabolizma Simülasyonu", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            when (simMode) {
                                0 -> "Saatlik organ, insülin, glikojen & yağ yakım akışı"
                                1 -> "Adaptif enerji dengesi · TEF · uyku · su & döngü etkisi"
                                else -> "Mitokondride 8 basamaklı sitrik asit (TCA) enerji döngüsü"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Triple Mode Switcher: Live 24h vs Weekly Projection vs Krebs Cycle
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = simMode == 0,
                        onClick = { simMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        modifier = Modifier.testTag("sim_tab_live")
                    ) {
                        Text("Canlı 24s")
                    }
                    SegmentedButton(
                        selected = simMode == 1,
                        onClick = { simMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        modifier = Modifier.testTag("sim_tab_weekly")
                    ) {
                        Text("Haftalık")
                    }
                    SegmentedButton(
                        selected = simMode == 2,
                        onClick = { simMode = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        modifier = Modifier.testTag("sim_tab_krebs")
                    ) {
                        Text("Krebs")
                    }
                }
            }

            if (simMode == 0) {
                item {
                    LumoraLiveMetabolismContent(state = state)
                }
                item { Spacer(Modifier.height(16.dp)) }
            } else if (simMode == 2) {
                item {
                    KrebsCycleContent(state = state)
                }
                item { Spacer(Modifier.height(16.dp)) }
            } else {

            // Headline Projection Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${weeks} Hafta Sonu Tahmini",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${HealthCalculators.formatDecimal(result.finalWeightKg)} kg",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val sign = if (result.totalChangeKg > 0) "+" else ""
                            Text(
                                "Toplam: $sign${HealthCalculators.formatDecimal(result.totalChangeKg)} kg  (${sign}${HealthCalculators.formatDecimal(result.avgWeeklyChangeKg)} kg/hf)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Günlük Harcama", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                "${result.breakdown.total}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "kcal / gün",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Interactive Weight Curve Projection Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kilo & Adaptasyon Eğrisi", style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (point.week == 0) "Başlangıç" else "${point.week}. Hafta",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Horizon chips
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(4, 8, 12, 16, 24).forEach { w ->
                                FilterChip(
                                    selected = weeks == w,
                                    onClick = {
                                        weeks = w
                                        inspectedWeek = w
                                    },
                                    label = { Text("$w Hf") }
                                )
                            }
                        }

                        MetabolismProjectionCanvas(
                            points = result.points,
                            targetWeightKg = state.profile.targetWeightKg,
                            selectedWeek = safeInspected,
                            onSelectWeek = { inspectedWeek = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .testTag("metabolism_curve_chart")
                        )

                        // Legend
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LegendItem("Adaptif Model", SimBmrColor)
                            LegendItem("Doğrusal (7700)", SimLinearColor)
                            LegendItem("Hedef (${HealthCalculators.formatDecimal(state.profile.targetWeightKg)} kg)", SimExerciseColor)
                        }

                        // Scrubbed Week Live Metrics Strip
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                SimStatMini("Ağırlık", "${HealthCalculators.formatDecimal(point.weightKg)} kg", SimBmrColor)
                                SimStatMini("BMR", "${point.bmr} kcal", SimNeatColor)
                                SimStatMini("TDEE", "${point.tdee} kcal", SimExerciseColor)
                                val deltaPrefix = if (point.dailyDeltaKcal > 0) "+" else ""
                                SimStatMini("Denge", "$deltaPrefix${point.dailyDeltaKcal}", SimTefColor)
                            }
                        }
                    }
                }
            }

            // 24-Hour Energy Breakdown Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("24 Saatlik Enerji Dağılımı", style = MaterialTheme.typography.titleMedium)
                        EnergyBreakdownBar(result.breakdown)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BreakdownRow("BMR (Bazal Metabolizma)", result.breakdown.bmr, result.breakdown.total, SimBmrColor)
                            BreakdownRow("NEAT (Günlük Hareket)", result.breakdown.neat, result.breakdown.total, SimNeatColor)
                            BreakdownRow("Egzersiz Yakımı", result.breakdown.exercise, result.breakdown.total, SimExerciseColor)
                            BreakdownRow("TEF (Sindirim · Protein %$proteinPct)", result.breakdown.tef, result.breakdown.total, SimTefColor)
                            BreakdownRow(
                                "Su / Uyku / Döngü Etkisi",
                                result.breakdown.thermicBonus,
                                result.breakdown.total,
                                SimBonusColor
                            )
                        }
                    }
                }
            }

            // Warning banner (if unsafe deficit / low sleep)
            result.safetyWarning?.let { warn ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                warn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Verdict Insight Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.AutoGraph, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Simülasyon Özeti", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(result.insightSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Interactive What-If Sliders
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Senaryo Ayarları", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Değerleri değiştirerek metabolik yanıtı ve plato süresini canlı test edin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))

                        SimSlider(
                            label = "Günlük Kalori Alımı",
                            valueText = "$dailyIntake kcal",
                            value = dailyIntake.toFloat(),
                            range = 1000f..3200f
                        ) { dailyIntake = (it / 25f).roundToInt() * 25 }

                        SimSlider(
                            label = "Günlük Egzersiz Yakımı",
                            valueText = "$dailyExercise kcal",
                            value = dailyExercise.toFloat(),
                            range = 0f..900f
                        ) { dailyExercise = (it / 25f).roundToInt() * 25 }

                        SimSlider(
                            label = "Protein Oranı (TEF Etkisi)",
                            valueText = "%$proteinPct",
                            value = proteinPct.toFloat(),
                            range = 12f..42f
                        ) { proteinPct = it.roundToInt() }

                        SimSlider(
                            label = "Günlük Su Tüketimi",
                            valueText = "${HealthCalculators.formatDecimal(dailyWaterL)} L",
                            value = dailyWaterL.toFloat(),
                            range = 1.0f..4.0f
                        ) { dailyWaterL = (it * 4f).roundToInt() / 4.0 }

                        SimSlider(
                            label = "Günlük Uyku Süresi",
                            valueText = "${HealthCalculators.formatDecimal(sleepHours)} saat",
                            value = sleepHours.toFloat(),
                            range = 4.5f..9.5f
                        ) { sleepHours = (it * 2f).roundToInt() / 2.0 }

                        if (gender == Gender.FEMALE) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Döngü Fazı Termik Etkisi", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Luteal faz metabolik artışını (+125 kcal/gün) haftalık dalgaya ekle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = includeCycle,
                                    onCheckedChange = { includeCycle = it }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onApplyWaterGoalMl((dailyWaterL * 1000).roundToInt())
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("apply_simulation_water_button")
                        ) {
                            Icon(Icons.Rounded.Check, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Su Hedefimi ${HealthCalculators.formatDecimal(dailyWaterL)} L Olarak Güncelle")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun MetabolismProjectionCanvas(
    points: List<MetabolismWeekPoint>,
    targetWeightKg: Double,
    selectedWeek: Int,
    onSelectWeek: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelPaintColor = android.graphics.Color.rgb(86, 92, 82)

    fun xToWeek(x: Float, width: Float): Int {
        val leftPad = 56f
        val rightPad = 16f
        val w = (width - leftPad - rightPad).coerceAtLeast(1f)
        val frac = ((x - leftPad) / w).coerceIn(0f, 1f)
        return (frac * (points.size - 1)).roundToInt()
    }

    Canvas(
        modifier = modifier
            .pointerInput(points.size) {
                detectTapGestures { offset -> onSelectWeek(xToWeek(offset.x, size.width.toFloat())) }
            }
            .pointerInput(points.size) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSelectWeek(xToWeek(change.position.x, size.width.toFloat()))
                }
            }
    ) {
        if (points.size < 2) return@Canvas
        val leftPad = 58f
        val rightPad = 18f
        val topPad = 18f
        val bottomPad = 28f
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)
        val baseY = topPad + chartH

        var minW = min(targetWeightKg, points.minOf { min(it.weightKg, it.linearWeightKg) })
        var maxW = max(targetWeightKg, points.maxOf { max(it.weightKg, it.linearWeightKg) })
        val span = (maxW - minW).coerceAtLeast(2.0)
        minW -= span * 0.12
        maxW += span * 0.12
        val totalSpan = (maxW - minW).coerceAtLeast(1.0)

        fun pt(weekIdx: Int, weight: Double): Offset {
            val x = leftPad + (weekIdx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
            val y = topPad + chartH * (1f - ((weight - minW) / totalSpan).toFloat().coerceIn(0f, 1f))
            return Offset(x, y)
        }

        // Y grid lines
        val yPaint = Paint().apply {
            color = labelPaintColor
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        for (i in 0..2) {
            val wVal = minW + totalSpan * (i / 2.0)
            val y = topPad + chartH * (1f - (i / 2f))
            drawLine(gridColor.copy(alpha = 0.65f), Offset(leftPad, y), Offset(size.width - rightPad, y), 1.2f)
            drawContext.canvas.nativeCanvas.drawText("${HealthCalculators.formatDecimal(wVal)}", leftPad - 8f, y + 7f, yPaint)
        }

        // Target weight dashed line
        val targetY = pt(0, targetWeightKg).y
        drawLine(
            color = SimExerciseColor.copy(alpha = 0.8f),
            start = Offset(leftPad, targetY),
            end = Offset(size.width - rightPad, targetY),
            strokeWidth = 2.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
        )

        // Naive linear projection (dashed gray)
        val linearPath = Path().apply {
            val p0 = pt(0, points[0].linearWeightKg)
            moveTo(p0.x, p0.y)
            for (i in 1 until points.size) {
                val p = pt(i, points[i].linearWeightKg)
                lineTo(p.x, p.y)
            }
        }
        drawPath(
            linearPath,
            color = SimLinearColor.copy(alpha = 0.72f),
            style = Stroke(width = 2.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        )

        // Adaptive weight curve with gradient fill
        val curvePath = Path()
        val fillPath = Path()
        val first = pt(0, points[0].weightKg)
        curvePath.moveTo(first.x, first.y)
        fillPath.moveTo(first.x, baseY)
        fillPath.lineTo(first.x, first.y)
        for (i in 1 until points.size) {
            val p0 = pt(i - 1, points[i - 1].weightKg)
            val p1 = pt(i, points[i].weightKg)
            val midX = (p0.x + p1.x) / 2f
            curvePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            fillPath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
        val last = pt(points.lastIndex, points.last().weightKg)
        fillPath.lineTo(last.x, baseY)
        fillPath.close()

        drawPath(
            fillPath,
            brush = Brush.verticalGradient(
                listOf(SimBmrColor.copy(alpha = 0.24f), SimBmrColor.copy(alpha = 0.02f)),
                startY = topPad,
                endY = baseY
            )
        )
        drawPath(
            curvePath,
            color = SimBmrColor,
            style = Stroke(width = 5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Scrubbing cursor
        val sel = pt(selectedWeek, points[selectedWeek].weightKg)
        drawLine(SimExerciseColor.copy(alpha = 0.75f), Offset(sel.x, topPad), Offset(sel.x, baseY), 2.2f)
        drawCircle(Color.White, 11f, sel)
        drawCircle(SimBmrColor, 7.5f, sel)

        // X axis labels
        val xPaint = Paint().apply {
            color = labelPaintColor
            textSize = 21f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT
        }
        val lastIdx = points.lastIndex
        val ticks = listOf(0, lastIdx / 4, lastIdx / 2, (lastIdx * 3) / 4, lastIdx).distinct()
        ticks.forEach { wk ->
            val x = pt(wk, points[wk].weightKg).x
            drawContext.canvas.nativeCanvas.drawText("${wk}h", x, size.height - 6f, xPaint)
        }
    }
}

@Composable
private fun EnergyBreakdownBar(b: EnergyBreakdown) {
    val total = max(1, b.bmr + b.neat + b.exercise + b.tef + max(0, b.thermicBonus)).toFloat()
    val segs = listOf(
        b.bmr / total to SimBmrColor,
        b.neat / total to SimNeatColor,
        b.exercise / total to SimExerciseColor,
        b.tef / total to SimTefColor,
        max(0, b.thermicBonus) / total to SimBonusColor
    )
    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
        var curX = 0f
        drawRoundRect(Color.LightGray.copy(alpha = 0.25f), cornerRadius = CornerRadius(14f, 14f))
        segs.forEach { (frac, col) ->
            val w = size.width * frac
            if (w > 2f) {
                drawRect(
                    color = col,
                    topLeft = Offset(curX, 0f),
                    size = Size(w, size.height)
                )
                curX += w
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: Int, total: Int, color: Color) {
    val pct = ((value.toFloat() / total.coerceAtLeast(1)) * 100).roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(color, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        val prefix = if (value > 0) "" else ""
        Text(
            "$prefix$value kcal (${pct}%)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SimStatMini(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun SimSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(valueText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

/**
 * Compact preview sparkline card shown on Home dashboard linking into full simulation.
 */
@Composable
fun MetabolismPreviewSparkline(
    points: List<MetabolismWeekPoint>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val progress by animateFloatAsState(1f, spring(stiffness = Spring.StiffnessLow), label = "spark")
    Canvas(modifier = modifier.height(38.dp)) {
        if (points.size < 2) return@Canvas
        val minW = points.minOf { it.weightKg }
        val maxW = points.maxOf { it.weightKg }
        val span = (maxW - minW).coerceAtLeast(0.5)
        val path = Path()
        val firstX = 0f
        val firstY = size.height * (1f - ((points[0].weightKg - minW) / span).toFloat())
        path.moveTo(firstX, firstY)
        for (i in 1 until points.size) {
            val x = (i.toFloat() / (points.size - 1)) * size.width * progress
            val y = 4f + (size.height - 8f) * (1f - ((points[i].weightKg - minW) / span).toFloat())
            path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

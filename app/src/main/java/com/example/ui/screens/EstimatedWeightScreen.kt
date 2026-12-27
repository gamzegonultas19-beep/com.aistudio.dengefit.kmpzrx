package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.domain.ActivityLevel
import com.example.domain.BodyFrame
import com.example.domain.Gender
import com.example.domain.GoalDateProjectionPoint
import com.example.domain.HealthCalculators
import com.example.domain.WeightEstimatorModel
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.HydrationBlue
import com.example.ui.viewmodel.DengeUiState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun EstimatedWeightScreen(
    state: DengeUiState,
    onBack: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    initialMode: Int = 0,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var mode by remember(initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 2)) }

    val initialGender = remember(state.profile.gender) {
        runCatching { Gender.valueOf(state.profile.gender) }.getOrDefault(Gender.FEMALE)
    }
    val initialActivity = remember(state.profile.activityLevel) {
        runCatching { ActivityLevel.valueOf(state.profile.activityLevel) }.getOrDefault(ActivityLevel.MODERATE)
    }
    val latestSnap = remember(state.measurements) { state.measurements.firstOrNull() }

    var gender by remember(initialGender) { mutableStateOf(initialGender) }
    var heightCm by remember(state.profile.heightCm) { mutableDoubleStateOf(state.profile.heightCm.coerceIn(130.0, 220.0)) }
    var weightKg by remember(state.profile.weightKg) { mutableDoubleStateOf(state.profile.weightKg.coerceIn(35.0, 220.0)) }
    var targetWeightKg by remember(state.profile.targetWeightKg) { mutableDoubleStateOf(state.profile.targetWeightKg.coerceIn(35.0, 200.0)) }
    var frame by remember { mutableStateOf(BodyFrame.MEDIUM) }

    // Mezura ölçüleri (son kayıttan otomatik dolar)
    var chestCm by remember(latestSnap) { mutableDoubleStateOf((latestSnap?.chestCm ?: 90.0).coerceIn(60.0, 155.0)) }
    var waistCm by remember(latestSnap) { mutableDoubleStateOf((latestSnap?.waistCm ?: 72.0).coerceIn(48.0, 155.0)) }
    var hipCm by remember(latestSnap) { mutableDoubleStateOf((latestSnap?.hipCm ?: 96.0).coerceIn(68.0, 165.0)) }
    var thighCm by remember(latestSnap) { mutableDoubleStateOf((latestSnap?.thighCm ?: 54.0).coerceIn(32.0, 95.0)) }
    var armCm by remember(latestSnap) { mutableDoubleStateOf((latestSnap?.armCm ?: 28.0).coerceIn(18.0, 56.0)) }

    // Hedef tarih parametreleri
    var dailyIntake by remember(state.metrics.targetCalories) {
        mutableIntStateOf(state.metrics.targetCalories.coerceIn(1100, 3600))
    }
    var dailyExercise by remember(state.caloriesBurned) {
        mutableIntStateOf(if (state.caloriesBurned > 0) state.caloriesBurned.coerceIn(0, 1000) else 250)
    }
    var horizonWeeks by remember { mutableIntStateOf(20) }

    val ideal = remember(heightCm, gender, weightKg, frame) {
        WeightEstimatorModel.calculateIdealWeight(heightCm, gender, weightKg, frame)
    }
    val tape = remember(heightCm, chestCm, waistCm, hipCm, thighCm, armCm, gender) {
        WeightEstimatorModel.estimateWeightFromMeasurements(
            heightCm = heightCm,
            chestCm = chestCm,
            waistCm = waistCm,
            hipCm = hipCm,
            thighCm = thighCm,
            armCm = armCm,
            gender = gender
        )
    }
    val timeline = remember(weightKg, targetWeightKg, heightCm, state.profile.age, gender, initialActivity, dailyIntake, dailyExercise, horizonWeeks) {
        WeightEstimatorModel.estimateGoalTimeline(
            currentWeightKg = weightKg,
            targetWeightKg = targetWeightKg,
            heightCm = heightCm,
            age = state.profile.age,
            gender = gender,
            activityLevel = initialActivity,
            dailyIntakeKcal = dailyIntake,
            dailyExerciseKcal = dailyExercise,
            horizonWeeks = horizonWeeks
        )
    }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("weight_estimator_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri dön")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tahmini Kilo Hesaplama", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            when (mode) {
                                0 -> "Boy, cinsiyet ve vücut yapısına göre ideal kilo"
                                1 -> "Mezura ölçülerinden yaklaşık vücut ağırlığı"
                                else -> "Kalori ve egzersiz dengesiyle hedef tarih tahmini"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Triple Mode Switcher
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        modifier = Modifier.testTag("weight_mode_ideal")
                    ) { Text("İdeal Kilo") }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        modifier = Modifier.testTag("weight_mode_tape")
                    ) { Text("Ölçülerden") }
                    SegmentedButton(
                        selected = mode == 2,
                        onClick = { mode = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        modifier = Modifier.testTag("weight_mode_timeline")
                    ) { Text("Hedef Tarih") }
                }
            }

            when (mode) {
                0 -> {
                    // Hero Ideal Weight Card
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Tahmini İdeal Kilo (${frame.label})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            "${HealthCalculators.formatDecimal(ideal.adjustedAverageKg)} kg",
                                            style = MaterialTheme.typography.displayMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.testTag("ideal_weight_value")
                                        )
                                        val d = ideal.deltaFromCurrentKg
                                        val diffLabel = when {
                                            abs(d) < 0.4 -> "Mevcut kilonuz ideal ortalamayla tam uyumlu"
                                            d < 0 -> "Mevcut kilodan ${HealthCalculators.formatDecimal(abs(d))} kg daha düşük"
                                            else -> "Mevcut kilodan ${HealthCalculators.formatDecimal(d)} kg daha yüksek"
                                        }
                                        Text(
                                            diffLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = Color.White)
                                        }
                                    }
                                }

                                HealthyBmiRangeGauge(
                                    minHealthyKg = ideal.healthyBmiMinKg,
                                    maxHealthyKg = ideal.healthyBmiMaxKg,
                                    currentKg = weightKg,
                                    idealKg = ideal.adjustedAverageKg,
                                    modifier = Modifier.fillMaxWidth().height(64.dp)
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "Sağlıklı VKİ: ${HealthCalculators.formatDecimal(ideal.healthyBmiMinKg)} – ${HealthCalculators.formatDecimal(ideal.healthyBmiMaxKg)} kg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        "VKİ ${HealthCalculators.formatDecimal(ideal.currentBmi)} (${ideal.bmiCategory})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Button(
                                    onClick = {
                                        val rounded = (ideal.adjustedAverageKg * 10).roundToInt() / 10.0
                                        targetWeightKg = rounded
                                        onSaveProfile(state.profile.copy(targetWeightKg = rounded, heightCm = heightCm, gender = gender.name))
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("apply_ideal_as_target_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hedef Kilo Olarak Kaydet (${HealthCalculators.formatDecimal(ideal.adjustedAverageKg)} kg)")
                                }
                            }
                        }
                    }

                    // Inputs
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Bilgilerinizi Ayarlayın", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Gender.entries.forEach { g ->
                                        FilterChip(
                                            selected = gender == g,
                                            onClick = { gender = g },
                                            label = { Text(g.label) }
                                        )
                                    }
                                }
                                Text("Vücut Çerçevesi (Kemik Yapısı)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BodyFrame.entries.forEach { f ->
                                        FilterChip(
                                            selected = frame == f,
                                            onClick = { frame = f },
                                            label = { Text(f.label) },
                                            modifier = Modifier.testTag("frame_chip_${f.name.lowercase()}")
                                        )
                                    }
                                }
                                WeightSliderField("Boy", "cm", heightCm, 135.0..215.0) { heightCm = it }
                                WeightSliderField("Mevcut Kilo", "kg", weightKg, 38.0..180.0) { weightKg = it }
                            }
                        }
                    }

                    // 5 Scientific Formulas Breakdown
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Bilimsel Formül Karşılaştırması", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                ideal.formulas.forEach { f ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${f.name} (${f.year})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(f.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                "${HealthCalculators.formatDecimal(f.weightKg)} kg",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Hero Tape Weight Estimate Card
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Ölçülerden Tahmini Kilo",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            "${HealthCalculators.formatDecimal(tape.estimatedWeightKg)} kg",
                                            style = MaterialTheme.typography.displayMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.testTag("tape_weight_value")
                                        )
                                        Text(
                                            "Olası aralık: ${HealthCalculators.formatDecimal(tape.rangeMinKg)} – ${HealthCalculators.formatDecimal(tape.rangeMaxKg)} kg",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Straighten, contentDescription = null, tint = Color.White)
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EstimatorMiniTile("Vücut Tipi", tape.bodyShape, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                                    EstimatorMiniTile("Tah. Yağ %", "%${HealthCalculators.formatDecimal(tape.estimatedBodyFatPct)}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                    EstimatorMiniTile("Bel/Kalça", HealthCalculators.formatDecimal(tape.waistToHipRatio), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                }

                                Button(
                                    onClick = {
                                        val rounded = (tape.estimatedWeightKg * 10).roundToInt() / 10.0
                                        weightKg = rounded
                                        onSaveProfile(state.profile.copy(weightKg = rounded, heightCm = heightCm, gender = gender.name))
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("apply_tape_as_current_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mevcut Kilo Olarak Kaydet (${HealthCalculators.formatDecimal(tape.estimatedWeightKg)} kg)")
                                }
                            }
                        }
                    }

                    // Tape Measurement Sliders
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Mezura Ölçüleri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (latestSnap != null) "Son kayıtlı silüet ölçüleriniz (${latestSnap.label}) yüklendi."
                                    else "Ölçülerinizi girerek tartı olmadan yaklaşık kilonuzu hesaplayın.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Gender.entries.forEach { g ->
                                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.label) })
                                    }
                                }
                                WeightSliderField("Boy", "cm", heightCm, 135.0..215.0) { heightCm = it }
                                WeightSliderField("Göğüs Çevresi", "cm", chestCm, 65.0..145.0) { chestCm = it }
                                WeightSliderField("Bel Çevresi", "cm", waistCm, 50.0..145.0) { waistCm = it }
                                WeightSliderField("Kalça Çevresi", "cm", hipCm, 72.0..155.0) { hipCm = it }
                                WeightSliderField("Uyluk Çevresi", "cm", thighCm, 36.0..88.0) { thighCm = it }
                                WeightSliderField("Üst Kol Çevresi", "cm", armCm, 20.0..50.0) { armCm = it }
                            }
                        }
                    }
                }

                2 -> {
                    // Hero Goal Date Card
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Tahmini Hedef Tarihi",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            timeline.estimatedDateLabel,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.testTag("goal_date_value")
                                        )
                                        val wkText = when (timeline.weeksToGoal) {
                                            0 -> "Tebrikler, zaten hedef kilonuzdasınız"
                                            null -> "$horizonWeeks hafta sonu tahmini: ${HealthCalculators.formatDecimal(timeline.endWeightAtHorizonKg)} kg"
                                            else -> "Yaklaşık ${timeline.weeksToGoal}. haftada (${HealthCalculators.formatDecimal(targetWeightKg)} kg)"
                                        }
                                        Text(
                                            wkText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = HydrationBlue,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color.White)
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val sign = if (timeline.dailyDeltaKcal > 0) "+" else ""
                                    EstimatorMiniTile("Günlük Fark", "$sign${timeline.dailyDeltaKcal} kcal", if (timeline.dailyDeltaKcal < 0) MaterialTheme.colorScheme.primary else CarbsColor, Modifier.weight(1f))
                                    val wSign = if (timeline.avgWeeklyChangeKg > 0) "+" else ""
                                    EstimatorMiniTile("Haftalık Hız", "$wSign${HealthCalculators.formatDecimal(timeline.avgWeeklyChangeKg)} kg", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                    EstimatorMiniTile("$horizonWeeks. Hf Kilo", "${HealthCalculators.formatDecimal(timeline.endWeightAtHorizonKg)} kg", HydrationBlue, Modifier.weight(1f))
                                }

                                timeline.safetyWarning?.let { warn ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            Text(warn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Projection Chart Card
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Tahmini Kilo Eğrisi ($horizonWeeks Hafta)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                GoalProjectionChart(
                                    points = timeline.points,
                                    targetWeightKg = targetWeightKg,
                                    modifier = Modifier.fillMaxWidth().height(190.dp).testTag("goal_projection_chart")
                                )
                                Text(
                                    "Kilo değişimi azaldıkça bazal metabolizma da (BMR) yeniden hesaplanır; bu yüzden eğri gerçekçi adaptif yavaşlama gösterir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Controls Card
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Senaryoyu Özelleştirin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                WeightSliderField("Mevcut Kilo", "kg", weightKg, 38.0..180.0) { weightKg = it }
                                WeightSliderField("Hedef Kilo", "kg", targetWeightKg, 38.0..180.0) { targetWeightKg = it }
                                IntSliderField("Günlük Kalori Alımı", "kcal", dailyIntake, 1000..3600) { dailyIntake = it }
                                IntSliderField("Günlük Egzersiz", "kcal", dailyExercise, 0..1000) { dailyExercise = it }
                                IntSliderField("Tahmin Süresi", "hafta", horizonWeeks, 4..52) { horizonWeeks = it }

                                Button(
                                    onClick = {
                                        onSaveProfile(state.profile.copy(targetWeightKg = (targetWeightKg * 10).roundToInt() / 10.0))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hedef Kilomu Güncelle (${HealthCalculators.formatDecimal(targetWeightKg)} kg)")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Tüm tahminler bilgilendirme amaçlı matematiksel modellerdir; bireysel sağlık durumu için hekim veya diyetisyen görüşü önerilir.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun WeightSliderField(
    label: String,
    unit: String,
    value: Double,
    range: ClosedFloatingPointRange<Double>,
    onChange: (Double) -> Unit
) {
    var text by remember(value) { mutableStateOf(HealthCalculators.formatDecimal(value)) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    text = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                    text.replace(',', '.').toDoubleOrNull()?.let { v ->
                        onChange(v.coerceIn(range.start, range.endInclusive))
                    }
                },
                suffix = { Text(unit, style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(120.dp)
            )
        }
        Slider(
            value = value.toFloat().coerceIn(range.start.toFloat(), range.endInclusive.toFloat()),
            onValueChange = { onChange((it * 10.0).roundToInt() / 10.0) },
            valueRange = range.start.toFloat()..range.endInclusive.toFloat()
        )
    }
}

@Composable
private fun IntSliderField(
    label: String,
    unit: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("$value $unit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = { onChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

@Composable
private fun EstimatorMiniTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun HealthyBmiRangeGauge(
    minHealthyKg: Double,
    maxHealthyKg: Double,
    currentKg: Double,
    idealKg: Double,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    val textPaint = remember(onSurface, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 10.dp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val padX = 18.dp.toPx()
        val barY = h * 0.48f
        val barH = 12.dp.toPx()
        val trackW = (w - padX * 2f).coerceAtLeast(10f)

        val lo = min(minHealthyKg - 8.0, min(currentKg, idealKg) - 4.0)
        val hi = max(maxHealthyKg + 10.0, max(currentKg, idealKg) + 4.0)
        val span = (hi - lo).coerceAtLeast(1.0)
        fun xOf(kg: Double): Float = padX + (((kg - lo) / span).toFloat().coerceIn(0f, 1f) * trackW)

        // Full track
        drawRoundRect(
            color = surface.copy(alpha = 0.72f),
            topLeft = Offset(padX, barY - barH / 2f),
            size = Size(trackW, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )

        // Healthy green zone
        val hx1 = xOf(minHealthyKg)
        val hx2 = xOf(maxHealthyKg)
        drawRoundRect(
            color = primary.copy(alpha = 0.42f),
            topLeft = Offset(hx1, barY - barH / 2f),
            size = Size((hx2 - hx1).coerceAtLeast(4f), barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )

        // Ideal marker
        val ix = xOf(idealKg)
        drawCircle(color = primary, radius = 8.dp.toPx(), center = Offset(ix, barY))
        drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(ix, barY))
        drawContext.canvas.nativeCanvas.drawText("İdeal", ix, barY - 12.dp.toPx(), textPaint)

        // Current marker
        val cx = xOf(currentKg)
        drawCircle(color = secondary, radius = 7.dp.toPx(), center = Offset(cx, barY))
        drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(cx, barY))
        drawContext.canvas.nativeCanvas.drawText("Şu an", cx, barY + 21.dp.toPx(), textPaint)
    }
}

@Composable
private fun GoalProjectionChart(
    points: List<GoalDateProjectionPoint>,
    targetWeightKg: Double,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val axisPaint = remember(onSurfaceVariant, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceVariant.toArgb()
            textSize = with(density) { 10.dp.toPx() }
            textAlign = Paint.Align.RIGHT
        }
    }
    val xPaint = remember(onSurfaceVariant, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceVariant.toArgb()
            textSize = with(density) { 10.dp.toPx() }
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || points.size < 2) return@Canvas

        val padL = 44.dp.toPx()
        val padR = 14.dp.toPx()
        val padT = 14.dp.toPx()
        val padB = 26.dp.toPx()
        val plotW = (w - padL - padR).coerceAtLeast(10f)
        val plotH = (h - padT - padB).coerceAtLeast(10f)

        val minW = min(points.minOf { it.weightKg }, targetWeightKg) - 1.5
        val maxW = max(points.maxOf { it.weightKg }, targetWeightKg) + 1.5
        val spanW = (maxW - minW).coerceAtLeast(2.0)
        val maxWeek = points.last().week.coerceAtLeast(1)

        fun xOf(week: Int): Float = padL + (week.toFloat() / maxWeek) * plotW
        fun yOf(kg: Double): Float = padT + (1f - ((kg - minW) / spanW).toFloat().coerceIn(0f, 1f)) * plotH

        // Horizontal grid lines + labels
        for (i in 0..3) {
            val valKg = minW + (spanW * i / 3.0)
            val gy = yOf(valKg)
            drawLine(color = outline.copy(alpha = 0.5f), start = Offset(padL, gy), end = Offset(w - padR, gy), strokeWidth = 1.dp.toPx())
            drawContext.canvas.nativeCanvas.drawText(HealthCalculators.formatDecimal(valKg), padL - 6.dp.toPx(), gy + 4.dp.toPx(), axisPaint)
        }

        // Dashed target line
        val ty = yOf(targetWeightKg)
        drawLine(
            color = FatColor.copy(alpha = 0.8f),
            start = Offset(padL, ty),
            end = Offset(w - padR, ty),
            strokeWidth = 1.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )

        // Area + Curve
        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, p ->
            val px = xOf(p.week)
            val py = yOf(p.weightKg)
            if (idx == 0) {
                linePath.moveTo(px, py)
                fillPath.moveTo(px, padT + plotH)
                fillPath.lineTo(px, py)
            } else {
                linePath.lineTo(px, py)
                fillPath.lineTo(px, py)
            }
        }
        fillPath.lineTo(xOf(points.last().week), padT + plotH)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primary.copy(alpha = 0.24f), Color.Transparent),
                startY = padT,
                endY = padT + plotH
            )
        )
        drawPath(
            path = linePath,
            color = primary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Start & end markers
        val sx = xOf(points.first().week)
        val sy = yOf(points.first().weightKg)
        val ex = xOf(points.last().week)
        val ey = yOf(points.last().weightKg)
        drawCircle(color = primary, radius = 5.dp.toPx(), center = Offset(sx, sy))
        drawCircle(color = primary, radius = 6.dp.toPx(), center = Offset(ex, ey))
        drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(ex, ey))

        // X axis labels
        drawContext.canvas.nativeCanvas.drawText("Bugün", padL, h - 6.dp.toPx(), xPaint)
        drawContext.canvas.nativeCanvas.drawText("${maxWeek / 2}. hf", padL + plotW / 2f, h - 6.dp.toPx(), xPaint)
        drawContext.canvas.nativeCanvas.drawText("$maxWeek. hf", w - padR, h - 6.dp.toPx(), xPaint)
    }
}

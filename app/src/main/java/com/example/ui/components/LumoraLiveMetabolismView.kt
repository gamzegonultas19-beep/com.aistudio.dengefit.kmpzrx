package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Gender
import com.example.domain.HealthCalculators
import com.example.domain.HourlyMetabolismEngine
import com.example.domain.PreMealScenario
import com.example.ui.viewmodel.BodyDraft
import com.example.ui.viewmodel.DengeUiState
import kotlinx.coroutines.delay

/**
 * Full Lumora-inspired 24-hour live internal metabolism simulation UI:
 * - Translucent X-ray anatomy body with live animated organs
 * - Play/Pause hourly timeline scrubber (00:00 -> 23:45)
 * - Glucose/Insulin, Glycogen/Ketone & Circadian/Appetite hormone charts
 * - Krebs cycle ATP fuel mix bar
 * - Pre-Meal impact tester showing fat-burning pause minutes & smarter swap
 * - Optional blood glucose bio-reading calibration
 */
@Composable
fun LumoraLiveMetabolismContent(
    state: DengeUiState,
    modifier: Modifier = Modifier
) {
    var selectedStep by remember { mutableIntStateOf(54) } // 13:30 default (active post-lunch)
    var isPlaying by remember { mutableStateOf(false) }
    var chartLens by remember { mutableStateOf(HourlyChartLens.GLUCOSE_INSULIN) }
    var selectedPreMeal by remember { mutableStateOf<PreMealScenario?>(null) }
    var fastingCalibration by remember { mutableIntStateOf(84) } // mg/dL
    var layerMode by remember { mutableStateOf(AnatomyLayerMode.ALL) }
    var selectedOrgan by remember { mutableStateOf<AnatomyOrganId?>(null) }

    val latestMeasurements = remember(state.measurements) {
        state.measurements.firstOrNull()?.let { snap ->
            BodyDraft(
                chestCm = snap.chestCm,
                waistCm = snap.waistCm,
                hipCm = snap.hipCm,
                thighCm = snap.thighCm,
                armCm = snap.armCm,
                inseamCm = snap.inseamCm
            )
        } ?: BodyDraft()
    }
    val userGender = remember(state.profile.gender) {
        if (state.profile.gender.equals("MALE", ignoreCase = true)) Gender.MALE else Gender.FEMALE
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(180L)
            selectedStep = (selectedStep + 1) % 96
        }
    }

    val timeline = remember(
        state.metrics.bmr,
        state.todayFoodLogs,
        state.todayExerciseLogs,
        selectedPreMeal,
        fastingCalibration
    ) {
        HourlyMetabolismEngine.simulate(
            bmrDaily = state.metrics.bmr,
            foodLogs = state.todayFoodLogs,
            exerciseLogs = state.todayExerciseLogs,
            preMealTest = selectedPreMeal,
            preMealMinute = 15 * 60 + 30,
            manualGlucoseOffsetMgDl = fastingCalibration - 84
        )
    }

    val point = timeline.points[selectedStep.coerceIn(0, timeline.points.lastIndex)]

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Translucent Biotech Anatomy Body Card
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101917)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                ) {
                    AnatomyMetabolismCanvas(
                        point = point,
                        measurements = latestMeasurements,
                        heightCm = state.profile.heightCm,
                        gender = userGender,
                        layerMode = layerMode,
                        selectedOrgan = selectedOrgan,
                        onSelectOrgan = { selectedOrgan = it },
                        modifier = Modifier.testTag("anatomy_metabolism_canvas")
                    )

                    // Top floating clock & live metabolic state pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF10201E).copy(alpha = 0.88f)
                        ) {
                            Text(
                                point.timeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (point.fatBurnPct >= 62) LumFatBurnColor else LumInsulinColor).copy(alpha = 0.90f)
                        ) {
                            Text(
                                point.stateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Bottom interaction hint pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                    ) {
                        Text(
                            if (state.todayFoodLogs.isEmpty())
                                "Organa dokunup inceleyin · Örnek gün akışı"
                            else
                                "Detay için herhangi bir organa dokunun",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6ECE6),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Anatomical System Layer Selector Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnatomyLayerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = layerMode == mode,
                            onClick = { layerMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF142422),
                                labelColor = Color(0xFFB7CFC9),
                                selectedContainerColor = Color(0xFF285C4E),
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = layerMode == mode,
                                borderColor = Color(0xFF2A4742),
                                selectedBorderColor = Color(0xFF5CE0B3)
                            ),
                            modifier = Modifier.testTag("anatomy_layer_${mode.name.lowercase()}")
                        )
                    }
                }

                // Selected Organ Live Detail Panel
                AnimatedVisibility(visible = selectedOrgan != null) {
                    selectedOrgan?.let { organ ->
                        val info = buildOrganReadout(organ, point)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF162826),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            info.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = info.accent.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                info.statusBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = info.accent,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        info.metricValue,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = info.accent
                                    )
                                    Text(
                                        info.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFBFD4CE)
                                    )
                                }
                                IconButton(
                                    onClick = { selectedOrgan = null },
                                    modifier = Modifier.testTag("close_organ_detail")
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Organ bilgisini kapat",
                                        tint = Color(0xFF9FBAB3),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Time Scrubber & Play/Pause Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("lumora_play_toggle")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Duraklat" else "24 saatlik akışı oynat"
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Slider(
                            value = selectedStep.toFloat(),
                            onValueChange = {
                                isPlaying = false
                                selectedStep = it.toInt().coerceIn(0, 95)
                            },
                            valueRange = 0f..95f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("00:00", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EB5AE))
                            Text("12:00", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EB5AE))
                            Text("23:45", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EB5AE))
                        }
                    }
                }
            }
        }

        // Daily Key Biological KPIs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LumoraKpiTile("Yağ Yakımı", "${HealthCalculators.formatDecimal(timeline.fatBurnHoursTotal)} sa", LumFatBurnColor, Modifier.weight(1f))
            LumoraKpiTile("Şeker Zirvesi", "${timeline.glucosePeakMgDl}", LumGlucoseColor, Modifier.weight(1f))
            LumoraKpiTile("Açlık Süresi", "${HealthCalculators.formatDecimal(timeline.fastingWindowHours)} sa", LumKetoneColor, Modifier.weight(1f))
        }

        // Multi-Lens 24-Hour Curve Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HourlyChartLens.entries.forEach { lens ->
                        FilterChip(
                            selected = chartLens == lens,
                            onClick = { chartLens = lens },
                            label = { Text(lens.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                HourlyTimelineChart(
                    points = timeline.points,
                    baselinePoints = timeline.baselinePoints,
                    meals = timeline.activeMeals,
                    lens = chartLens,
                    selectedStep = selectedStep,
                    onSelectStep = {
                        isPlaying = false
                        selectedStep = it
                    }
                )
                KrebsAtpFuelBar(point = point)
            }
        }

        // Live Circadian & Appetite Readouts Strip
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                MiniBioValue("Glikoz", "${point.glucoseMgDl}", "mg/dL", LumGlucoseColor)
                MiniBioValue("Ghrelin", "%${point.ghrelinPct}", "Açlık", LumGhrelinColor)
                MiniBioValue("Leptin", "%${point.leptinPct}", "Tokluk", LumLeptinColor)
                MiniBioValue("Kortizol", "%${point.cortisolPct}", "Stres", LumCortisolColor)
                MiniBioValue("Melatonin", "%${point.melatoninPct}", "Uyku", LumMelatoninColor)
            }
        }

        // Pre-Meal Impact Simulator ("Öğün Öncesi Etki Simülasyonu")
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Restaurant, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Öğün Öncesi Simülasyon", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Yemeden önce test edin: yağ yakımını kaç dakika duraklatır?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPreMeal == null,
                        onClick = { selectedPreMeal = null },
                        label = { Text("Temiz (Test Yok)") }
                    )
                    HourlyMetabolismEngine.preMealScenarios.forEach { sc ->
                        FilterChip(
                            selected = selectedPreMeal?.id == sc.id,
                            onClick = {
                                selectedPreMeal = sc
                                selectedStep = 66 // jump right to 16:30 to visualize post-meal spike!
                            },
                            label = { Text(sc.name) }
                        )
                    }
                }
                selectedPreMeal?.let { pm ->
                    val hrs = timeline.preMealPauseMinutes / 60
                    val mins = timeline.preMealPauseMinutes % 60
                    val pauseLabel = if (hrs > 0) "$hrs sa ${mins} dk" else "$mins dk"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Yağ yakımı duraklaması: ~$pauseLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    "+${timeline.preMealGlucoseSpike} mg/dL",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LumGlucoseColor
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (pm.alternativeSavedMin > 0) "Daha dengeli öneri: ${pm.alternativeName} (~${pm.alternativeSavedMin} dk kazanım)"
                                    else pm.alternativeName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Optional Bio-Reading Calibration (Glucose baseline)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Biotech, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Açlık Kan Şekeri Kalibrasyonu", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "$fastingCalibration mg/dL",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Kendi ölçüm cihazınızla ölçtüğünüz değeri girerek eğrileri bedeninize uyarlayın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = fastingCalibration.toFloat(),
                    onValueChange = { fastingCalibration = it.toInt() },
                    valueRange = 70f..130f
                )
            }
        }
    }
}

@Composable
private fun LumoraKpiTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniBioValue(label: String, value: String, unit: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

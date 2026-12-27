package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.HealthCalculators
import com.example.domain.KrebsCofactor
import com.example.domain.KrebsCycleModel
import com.example.domain.KrebsFuelMix
import com.example.domain.KrebsFuelMode
import com.example.domain.KrebsStep
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.FiberColor
import com.example.ui.theme.HydrationBlue
import com.example.ui.theme.ProteinColor
import com.example.ui.viewmodel.DengeUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KrebsCycleContent(
    state: DengeUiState,
    modifier: Modifier = Modifier
) {
    val steps = KrebsCycleModel.steps
    var selectedIndex by remember { mutableIntStateOf(0) }
    var fuelMode by remember { mutableStateOf(KrebsFuelMode.LIVE_LOGS) }
    var isPlaying by remember { mutableStateOf(true) }

    val fuelMix = remember(
        fuelMode,
        state.carbsIn,
        state.fatIn,
        state.proteinIn,
        state.caloriesIn,
        state.caloriesBurned,
        state.metrics.tdee
    ) {
        KrebsCycleModel.computeFuelMix(
            fuelMode = fuelMode,
            carbsG = state.carbsIn,
            fatG = state.fatIn,
            proteinG = state.proteinIn,
            caloriesConsumed = state.caloriesIn,
            caloriesBurned = state.caloriesBurned,
            tdeeKcal = state.metrics.tdee
        )
    }

    val activeStep = steps[selectedIndex.coerceIn(0, steps.lastIndex)]
    val accentColor = when (fuelMode) {
        KrebsFuelMode.LIVE_LOGS -> MaterialTheme.colorScheme.primary
        KrebsFuelMode.GLUCOSE -> CarbsColor
        KrebsFuelMode.FAT_OXIDATION -> FatColor
        KrebsFuelMode.EXERCISE -> HydrationBlue
    }

    val transition = rememberInfiniteTransition(label = "krebs_orbit")
    val durationMs = (11000f / fuelMode.speedMultiplier.coerceAtLeast(0.4f)).toInt().coerceIn(3200, 18000)
    val rawOrbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_phase"
    )
    val orbitProgress = if (isPlaying) rawOrbit else (selectedIndex / steps.size.toFloat())

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Science,
                                contentDescription = "Krebs döngüsü",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Krebs (Sitrik Asit / TCA) Döngüsü",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Mitokondri matriksinde hücresel enerji üretimi · 8 enzimatik basamak",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                // Fuel Mode Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KrebsFuelMode.entries.forEach { mode ->
                        FilterChip(
                            selected = fuelMode == mode,
                            onClick = { fuelMode = mode },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("krebs_fuel_${mode.name.lowercase()}")
                        )
                    }
                }

                Text(
                    fuelMix.activeSourceNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        // Interactive Mitochondrial Canvas Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("İnteraktif Mitokondri Şeması", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Bir basamağa dokunarak enzim ve enerji çıktısını inceleyin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { selectedIndex = (selectedIndex - 1 + steps.size) % steps.size },
                            modifier = Modifier.testTag("krebs_prev_step_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Önceki basamak")
                        }
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.testTag("krebs_play_pause_button")
                        ) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Animasyonu duraklat" else "Animasyonu başlat",
                                tint = accentColor
                            )
                        }
                        IconButton(
                            onClick = { selectedIndex = (selectedIndex + 1) % steps.size },
                            modifier = Modifier.testTag("krebs_next_step_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Sonraki basamak")
                        }
                    }
                }

                KrebsCycleCanvas(
                    steps = steps,
                    selectedIndex = selectedIndex,
                    orbitProgress = orbitProgress,
                    accentColor = accentColor,
                    fuelMix = fuelMix,
                    onStepTap = { selectedIndex = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .testTag("krebs_cycle_canvas")
                )

                // Quick Step Selector Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEachIndexed { idx, s ->
                        FilterChip(
                            selected = selectedIndex == idx,
                            onClick = { selectedIndex = idx },
                            label = { Text("${s.number}. ${s.shortName}") },
                            modifier = Modifier.testTag("krebs_step_chip_${s.number}")
                        )
                    }
                }
            }
        }

        // Animated Selected Step Biochemistry Detail Card
        AnimatedContent(
            targetState = activeStep,
            transitionSpec = {
                fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                    fadeOut(spring(stiffness = Spring.StiffnessMedium))
            },
            label = "krebs_step_detail"
        ) { step ->
            KrebsStepDetailCard(step = step, accentColor = accentColor)
        }

        // Yield Comparison Card (1 Turn vs 1 Glucose vs Daily Estimate)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Text("ATP & Enerji Çıktısı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrebsYieldTile(
                        title = "1 Tur",
                        sub = "1 Asetil-CoA",
                        mainValue = "~10 ATP",
                        detail = "3 NADH · 1 FADH₂ · 1 GTP",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KrebsYieldTile(
                        title = "1 Glikoz",
                        sub = "2 Krebs Turu",
                        mainValue = "~20 ATP",
                        detail = "6 NADH · 2 FADH₂ · 4 CO₂",
                        color = CarbsColor,
                        modifier = Modifier.weight(1f)
                    )
                    KrebsYieldTile(
                        title = "Toplam Solunum",
                        sub = "Glikoliz + ETZ",
                        mainValue = "30–32",
                        detail = "ATP / glikoz molekülü",
                        color = HydrationBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Daily Personal Turnover Estimate
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Eğitim Amaçlı Günlük Tahmin",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "~${HealthCalculators.formatDecimal(fuelMix.estimatedDailyTurns)} mol Asetil-CoA turu · ~${HealthCalculators.formatDecimal(fuelMix.estimatedDailyCo2Mol)} mol CO₂",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "~${fuelMix.estimatedDailyAtp} mol ATP",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Macro -> Acetyl-CoA Fuel Source Breakdown Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = FatColor, modifier = Modifier.size(20.dp))
                        Text("Asetil-CoA Yakıt Kaynağı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        fuelMode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Segmented Proportional Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    if (fuelMix.carbsPct > 0) {
                        Box(modifier = Modifier.weight(fuelMix.carbsPct.toFloat()).height(14.dp).background(CarbsColor))
                    }
                    if (fuelMix.fatPct > 0) {
                        Box(modifier = Modifier.weight(fuelMix.fatPct.toFloat()).height(14.dp).background(FatColor))
                    }
                    if (fuelMix.proteinPct > 0) {
                        Box(modifier = Modifier.weight(fuelMix.proteinPct.toFloat()).height(14.dp).background(ProteinColor))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    FuelLegendPill("Glikoz (KH)", "%${fuelMix.carbsPct}", CarbsColor)
                    FuelLegendPill("Yağ (β-Oks.)", "%${fuelMix.fatPct}", FatColor)
                    FuelLegendPill("Amino Asit", "%${fuelMix.proteinPct}", ProteinColor)
                }

                Text(
                    "Besinlerden gelen karbonhidrat, yağ asidi ve amino asitler Asetil-CoA'ya dönüştürülerek Krebs döngüsüne girer. Oksijenli egzersiz ve düzenli uyku mitokondri verimini destekler.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Complete 8-Step Ordered Reference List
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("8 Basamak Özeti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                steps.forEachIndexed { idx, step ->
                    val selected = idx == selectedIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (selected) BorderStroke(1.5.dp, accentColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedIndex = idx }
                            .testTag("krebs_list_step_${step.number}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selected) accentColor else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "${step.number}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${step.moleculeName} (${step.carbonCount}C)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    step.enzyme,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                step.outputs.forEach { cf ->
                                    CofactorTag(cf)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Disclaimer / Note
        Text(
            "Bu görselleştirme eğitim amaçlı biyokimyasal model sunar; tıbbi tanı veya laboratuvar ölçümü yerine geçmez.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KrebsStepDetailCard(
    step: KrebsStep,
    accentColor: Color
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${step.number}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Column {
                        Text(
                            "${step.moleculeName} (${step.carbonCount}C)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            step.reactionType,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (step.isRateLimiting) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            "Hız Belirleyici",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${step.fromMolecule} (${step.fromCarbonCount}C)  →  ${step.moleculeName} (${step.carbonCount}C)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        "Enzim: ${step.enzyme}  ·  Kofaktör: ${step.cofactorVitamins}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Çıktılar:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                step.outputs.forEach { cf ->
                    CofactorTag(cf)
                }
            }

            Text(step.biochemicalSummary, style = MaterialTheme.typography.bodyMedium)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Metabolizma & Denge Notu: ${step.metabolicLink}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun KrebsCycleCanvas(
    steps: List<KrebsStep>,
    selectedIndex: Int,
    orbitProgress: Float,
    accentColor: Color,
    fuelMix: KrebsFuelMix,
    onStepTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    val labelPaint = remember(onSurface, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 10.5.dp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val subPaint = remember(onSurfaceVariant, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceVariant.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 9.dp.toPx() }
        }
    }
    val hubTitlePaint = remember(accentColor, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 15.dp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val hubSubPaint = remember(onSurface, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 10.dp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val badgePaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 8.5.dp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    // Store geometry deterministically using pure math for tap hit-testing
    Canvas(
        modifier = modifier.pointerInput(steps.size) {
            detectTapGestures { offset ->
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                if (w <= 0f || h <= 0f) return@detectTapGestures
                val cx = w / 2f
                val cy = h * 0.54f
                val ringR = min(w, h) * 0.31f
                val hitR = min(w, h) * 0.13f

                var closestIdx = -1
                var closestDist = Float.MAX_VALUE
                for (i in steps.indices) {
                    val angle = (-PI / 2.0) + (2.0 * PI * i / steps.size)
                    val nx = cx + (ringR * cos(angle)).toFloat()
                    val ny = cy + (ringR * sin(angle)).toFloat()
                    val dx = offset.x - nx
                    val dy = offset.y - ny
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist < hitR && dist < closestDist) {
                        closestDist = dist
                        closestIdx = i
                    }
                }
                if (closestIdx >= 0) onStepTap(closestIdx)
            }
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val cx = w / 2f
        val cy = h * 0.54f
        val minDim = min(w, h)
        val ringR = minDim * 0.31f
        val nodeR = minDim * 0.088f

        // 1. Mitochondrial matrix warm radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.13f),
                    surfaceLow.copy(alpha = 0.65f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = minDim * 0.48f
            ),
            radius = minDim * 0.48f,
            center = Offset(cx, cy)
        )

        // Subtle inner cristae border rings
        drawCircle(
            color = outlineColor.copy(alpha = 0.55f),
            radius = ringR * 1.15f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawCircle(
            color = outlineColor.copy(alpha = 0.35f),
            radius = ringR * 0.85f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        // 2. Top Acetyl-CoA (2C) feeder entry arrow into Sitrat (step 0)
        val topBridgeStartY = h * 0.065f
        val topNodeY = cy - ringR
        val pillW = minDim * 0.44f
        val pillH = minDim * 0.095f
        drawRoundRect(
            color = accentColor.copy(alpha = 0.15f),
            topLeft = Offset(cx - pillW / 2f, topBridgeStartY - pillH * 0.35f),
            size = Size(pillW, pillH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.55f),
            topLeft = Offset(cx - pillW / 2f, topBridgeStartY - pillH * 0.35f),
            size = Size(pillW, pillH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f),
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawContext.canvas.nativeCanvas.drawText(
            "Asetil-CoA (2C)",
            cx,
            topBridgeStartY + pillH * 0.12f,
            labelPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            "%${fuelMix.carbsPct} KH · %${fuelMix.fatPct} Yağ",
            cx,
            topBridgeStartY + pillH * 0.44f,
            subPaint
        )

        val arrowEndY = topNodeY - nodeR - 4.dp.toPx()
        val arrowStartY = topBridgeStartY + pillH * 0.65f
        if (arrowEndY > arrowStartY) {
            drawLine(
                color = accentColor,
                start = Offset(cx, arrowStartY),
                end = Offset(cx, arrowEndY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            val ah = 5.5.dp.toPx()
            val headPath = Path().apply {
                moveTo(cx, arrowEndY + 2.dp.toPx())
                lineTo(cx - ah, arrowEndY - ah)
                lineTo(cx + ah, arrowEndY - ah)
                close()
            }
            drawPath(headPath, color = accentColor)
        }

        // 3. Main circular cycle track
        drawCircle(
            color = outlineColor,
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )

        // Highlight active segment leading into selected step
        val stepDeg = 360f / steps.size
        val startAngleDeg = -90f + ((selectedIndex - 1) * stepDeg)
        drawArc(
            color = accentColor,
            startAngle = startAngleDeg,
            sweepAngle = stepDeg,
            useCenter = false,
            topLeft = Offset(cx - ringR, cy - ringR),
            size = Size(ringR * 2f, ringR * 2f),
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Directional small chevron markers between nodes
        for (i in steps.indices) {
            val midAngle = (-PI / 2.0) + (2.0 * PI * (i + 0.5) / steps.size)
            val mx = cx + (ringR * cos(midAngle)).toFloat()
            val my = cy + (ringR * sin(midAngle)).toFloat()
            val tangent = midAngle + (PI / 2.0)
            val arrowLen = 4.5.dp.toPx()
            val tip = Offset(mx + (arrowLen * cos(tangent)).toFloat(), my + (arrowLen * sin(tangent)).toFloat())
            val left = Offset(
                mx + (arrowLen * cos(tangent + 2.35)).toFloat(),
                my + (arrowLen * sin(tangent + 2.35)).toFloat()
            )
            val right = Offset(
                mx + (arrowLen * cos(tangent - 2.35)).toFloat(),
                my + (arrowLen * sin(tangent - 2.35)).toFloat()
            )
            val p = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(left.x, left.y)
                lineTo(right.x, right.y)
                close()
            }
            drawPath(p, color = if (i == (selectedIndex - 1 + steps.size) % steps.size) accentColor else onSurfaceVariant.copy(alpha = 0.6f))
        }

        // 4. Orbiting animated metabolite tracer particles
        for (t in 0..2) {
            val phase = (orbitProgress + t * 0.333f) % 1f
            val angle = (-PI / 2.0) + (2.0 * PI * phase)
            val px = cx + (ringR * cos(angle)).toFloat()
            val py = cy + (ringR * sin(angle)).toFloat()
            val tracerColor = when (t) {
                0 -> accentColor
                1 -> CarbsColor
                else -> HydrationBlue
            }
            drawCircle(color = tracerColor.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = Offset(px, py))
            drawCircle(color = tracerColor, radius = 4.2.dp.toPx(), center = Offset(px, py))
        }

        // 5. Center mitochondrial hub summary
        val active = steps[selectedIndex.coerceIn(0, steps.lastIndex)]
        drawCircle(
            color = surfaceColor,
            radius = ringR * 0.56f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.28f),
            radius = ringR * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawContext.canvas.nativeCanvas.drawText(
            "~10 ATP / tur",
            cx,
            cy - 10.dp.toPx(),
            hubTitlePaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            "3 NADH · 1 FADH₂",
            cx,
            cy + 6.dp.toPx(),
            hubSubPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            "1 GTP · 2 CO₂",
            cx,
            cy + 20.dp.toPx(),
            subPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            "Seçili: ${active.number}/8",
            cx,
            cy + 34.dp.toPx(),
            subPaint
        )

        // 6. Draw 8 intermediate nodes + energy output dots
        for ((i, step) in steps.withIndex()) {
            val angle = (-PI / 2.0) + (2.0 * PI * i / steps.size)
            val nx = cx + (ringR * cos(angle)).toFloat()
            val ny = cy + (ringR * sin(angle)).toFloat()
            val isSelected = i == selectedIndex

            // Energy cofactor output dot outside the ring (NADH / FADH2 / GTP / CO2)
            val mainEnergy = step.outputs.firstOrNull {
                it == KrebsCofactor.NADH || it == KrebsCofactor.FADH2 || it == KrebsCofactor.GTP
            }
            if (mainEnergy != null) {
                val outR = ringR + nodeR + 15.dp.toPx()
                val ox = cx + (outR * cos(angle)).toFloat()
                val oy = cy + (outR * sin(angle)).toFloat()
                val badgeColor = cofactorColor(mainEnergy)
                drawLine(
                    color = badgeColor.copy(alpha = 0.55f),
                    start = Offset(
                        cx + ((ringR + nodeR) * cos(angle)).toFloat(),
                        cy + ((ringR + nodeR) * sin(angle)).toFloat()
                    ),
                    end = Offset(ox, oy),
                    strokeWidth = 1.4.dp.toPx()
                )
                val pillHalfW = 20.dp.toPx()
                val pillHalfH = 8.5.dp.toPx()
                drawRoundRect(
                    color = badgeColor,
                    topLeft = Offset(ox - pillHalfW, oy - pillHalfH),
                    size = Size(pillHalfW * 2f, pillHalfH * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillHalfH, pillHalfH)
                )
                val shortBadge = when (mainEnergy) {
                    KrebsCofactor.NADH -> if (step.outputs.contains(KrebsCofactor.CO2)) "NADH·CO₂" else "NADH"
                    KrebsCofactor.FADH2 -> "FADH₂"
                    KrebsCofactor.GTP -> "GTP"
                    else -> mainEnergy.badge
                }
                badgePaint.textSize = with(density) { if (shortBadge.length > 5) 7.dp.toPx() else 8.dp.toPx() }
                drawContext.canvas.nativeCanvas.drawText(
                    shortBadge,
                    ox,
                    oy + 3.dp.toPx(),
                    badgePaint
                )
            }

            // Outer selection halo
            if (isSelected) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = nodeR + 6.dp.toPx(),
                    center = Offset(nx, ny)
                )
            }

            // Node fill & border
            drawCircle(
                color = if (isSelected) accentColor else surfaceColor,
                radius = nodeR,
                center = Offset(nx, ny)
            )
            drawCircle(
                color = if (isSelected) accentColor else if (step.isRateLimiting) FatColor else outlineColor,
                radius = nodeR,
                center = Offset(nx, ny),
                style = Stroke(width = if (isSelected || step.isRateLimiting) 2.2.dp.toPx() else 1.4.dp.toPx())
            )

            // Carbon count + short name inside node
            val nodeTextPaint = Paint(labelPaint).apply {
                color = if (isSelected) android.graphics.Color.WHITE else onSurface.toArgb()
                textSize = with(density) { if (step.shortName.length > 8) 8.4.dp.toPx() else 9.2.dp.toPx() }
            }
            val nodeSubPaint = Paint(subPaint).apply {
                color = if (isSelected) android.graphics.Color.argb(230, 255, 255, 255) else onSurfaceVariant.toArgb()
                textSize = with(density) { 8.dp.toPx() }
            }
            drawContext.canvas.nativeCanvas.drawText(
                step.shortName,
                nx,
                ny + 1.dp.toPx(),
                nodeTextPaint
            )
            drawContext.canvas.nativeCanvas.drawText(
                "${step.carbonCount}C",
                nx,
                ny + 12.dp.toPx(),
                nodeSubPaint
            )
        }
    }
}

private fun cofactorColor(cf: KrebsCofactor): Color = when (cf) {
    KrebsCofactor.NADH -> Color(0xFF2F5D50)
    KrebsCofactor.FADH2 -> Color(0xFF8C4E69)
    KrebsCofactor.GTP -> Color(0xFFD08C3E)
    KrebsCofactor.CO2 -> Color(0xFFC46447)
    KrebsCofactor.H2O -> Color(0xFF2B7A8B)
    KrebsCofactor.COA -> Color(0xFF5F8D6A)
}

@Composable
private fun CofactorTag(cofactor: KrebsCofactor) {
    val bg = cofactorColor(cofactor)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg.copy(alpha = 0.14f)
    ) {
        Text(
            cofactor.badge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = bg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun KrebsYieldTile(
    title: String,
    sub: String,
    mainValue: String,
    detail: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text(mainValue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center)
            Text(sub, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FuelLegendPill(label: String, pct: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(pct, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

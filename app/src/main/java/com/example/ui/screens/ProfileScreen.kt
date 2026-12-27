package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.domain.ActivityLevel
import com.example.domain.Gender
import com.example.domain.GoalMode
import com.example.domain.HealthCalculators
import com.example.ui.components.formatNumberTr
import com.example.ui.theme.HydrationBlue
import com.example.ui.viewmodel.DengeUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: DengeUiState,
    onBack: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onOpenTab: (Int) -> Unit,
    onOpenMetabolismSim: () -> Unit,
    onOpenKrebsCycle: () -> Unit = onOpenMetabolismSim,
    onOpenWeightEstimator: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val profile = state.profile
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var gender by remember(profile.gender) {
        mutableStateOf(if (profile.gender.equals("MALE", ignoreCase = true)) Gender.MALE else Gender.FEMALE)
    }
    var age by remember(profile.age) { mutableIntStateOf(profile.age.coerceIn(14, 95)) }
    var ageText by remember(profile.age) { mutableStateOf(profile.age.coerceIn(14, 95).toString()) }
    var heightCm by remember(profile.heightCm) { mutableDoubleStateOf(profile.heightCm.coerceIn(130.0, 220.0)) }
    var heightText by remember(profile.heightCm) { mutableStateOf(profile.heightCm.coerceIn(130.0, 220.0).roundToInt().toString()) }
    var weightKg by remember(profile.weightKg) { mutableDoubleStateOf(profile.weightKg.coerceIn(35.0, 180.0)) }
    var weightText by remember(profile.weightKg) { mutableStateOf(HealthCalculators.formatDecimal(profile.weightKg.coerceIn(35.0, 180.0))) }
    var targetWeightKg by remember(profile.targetWeightKg) { mutableDoubleStateOf(profile.targetWeightKg.coerceIn(35.0, 160.0)) }
    var targetWeightText by remember(profile.targetWeightKg) { mutableStateOf(HealthCalculators.formatDecimal(profile.targetWeightKg.coerceIn(35.0, 160.0))) }
    var waterOverrideText by remember(profile.manualWaterOverrideMl) {
        mutableStateOf(if (profile.manualWaterOverrideMl >= 1000) profile.manualWaterOverrideMl.toString() else "")
    }
    var activity by remember(profile.activityLevel) {
        mutableStateOf(runCatching { ActivityLevel.valueOf(profile.activityLevel) }.getOrDefault(ActivityLevel.MODERATE))
    }
    var goal by remember(profile.goalMode) {
        mutableStateOf(runCatching { GoalMode.valueOf(profile.goalMode) }.getOrDefault(GoalMode.LOSE))
    }

    val previewMetrics = remember(gender, age, heightCm, weightKg, activity, goal, state.activePhase) {
        HealthCalculators.calculateCalories(
            weightKg = weightKg,
            heightCm = heightCm,
            age = age,
            gender = gender,
            activityLevel = activity,
            goalMode = goal,
            cyclePhase = if (gender == Gender.FEMALE) state.activePhase else null
        )
    }
    val parsedWaterOverride = waterOverrideText.trim().toIntOrNull()?.takeIf { it >= 1000 }?.coerceIn(1000, 4500)
    val effectiveWaterMl = parsedWaterOverride ?: previewMetrics.dailyWaterMl
    val diffKg = weightKg - targetWeightKg
    val goalDeltaText = when {
        abs(diffKg) < 0.2 -> "Hedef kilonuzdasınız"
        diffKg > 0 -> "Hedefe ${HealthCalculators.formatDecimal(diffKg)} kg kaldı"
        else -> "Hedefe +${HealthCalculators.formatDecimal(abs(diffKg))} kg kaldı"
    }

    fun parseTrDouble(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Profilim") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri dön")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Identity Hero Card
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString()
                                    if (initial != null) {
                                        Text(
                                            initial,
                                            style = MaterialTheme.typography.headlineLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        name.trim().ifBlank { "Kullanıcı" },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${gender.label} · $age yaş · ${heightCm.roundToInt()} cm · ${HealthCalculators.formatDecimal(weightKg)} kg",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            goalDeltaText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Metabolic Metrics Grid
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Canlı Metabolizma & Hedef Özeti", style = MaterialTheme.typography.titleMedium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ProfileMetricTile("Günlük Hedef", "${previewMetrics.targetCalories} kcal", goal.label, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                ProfileMetricTile("Su Hedefi", "${HealthCalculators.formatDecimal(effectiveWaterMl / 1000.0)} L", if (parsedWaterOverride != null) "Özel hedef" else "Otomatik", HydrationBlue, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ProfileMetricTile("BMR / TDEE", "${previewMetrics.bmr} / ${previewMetrics.tdee}", "Bazal / Toplam", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                ProfileMetricTile("VKİ", "${previewMetrics.bmi}", previewMetrics.bmiCategory, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Full Editable Personal Information Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Kişisel Bilgilerim", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Tüm değerleri doğrudan yazarak veya kaydırıcıyla güncelleyebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 40) name = it },
                                label = { Text("Ad Soyad") },
                                placeholder = { Text("Örn. Ayşe Yılmaz") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("profile_screen_name_input")
                            )

                            Text("Cinsiyet", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Gender.entries.forEach { g ->
                                    FilterChip(
                                        selected = gender == g,
                                        onClick = { gender = g },
                                        label = { Text(g.label) }
                                    )
                                }
                            }

                            ProfileEditableMetricRow(
                                label = "Yaş",
                                unit = "yaş",
                                textValue = ageText,
                                sliderValue = age.toFloat(),
                                range = 14f..95f,
                                keyboardType = KeyboardType.Number,
                                onTextChange = { raw ->
                                    ageText = raw.filter { it.isDigit() }.take(2)
                                    ageText.toIntOrNull()?.let { age = it.coerceIn(14, 95) }
                                },
                                onSliderChange = { v ->
                                    val next = v.roundToInt().coerceIn(14, 95)
                                    age = next
                                    ageText = next.toString()
                                }
                            )
                            ProfileEditableMetricRow(
                                label = "Boy",
                                unit = "cm",
                                textValue = heightText,
                                sliderValue = heightCm.toFloat(),
                                range = 130f..220f,
                                keyboardType = KeyboardType.Decimal,
                                onTextChange = { raw ->
                                    heightText = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                                    parseTrDouble(heightText)?.let { heightCm = it.coerceIn(130.0, 220.0) }
                                },
                                onSliderChange = { v ->
                                    val next = v.roundToInt().coerceIn(130, 220)
                                    heightCm = next.toDouble()
                                    heightText = next.toString()
                                }
                            )
                            ProfileEditableMetricRow(
                                label = "Mevcut Kilo",
                                unit = "kg",
                                textValue = weightText,
                                sliderValue = weightKg.toFloat(),
                                range = 35f..180f,
                                keyboardType = KeyboardType.Decimal,
                                onTextChange = { raw ->
                                    weightText = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                                    parseTrDouble(weightText)?.let { weightKg = it.coerceIn(35.0, 180.0) }
                                },
                                onSliderChange = { v ->
                                    val next = ((v * 2).roundToInt() / 2.0).coerceIn(35.0, 180.0)
                                    weightKg = next
                                    weightText = HealthCalculators.formatDecimal(next)
                                }
                            )
                            ProfileEditableMetricRow(
                                label = "Hedef Kilo",
                                unit = "kg",
                                textValue = targetWeightText,
                                sliderValue = targetWeightKg.toFloat(),
                                range = 35f..160f,
                                keyboardType = KeyboardType.Decimal,
                                onTextChange = { raw ->
                                    targetWeightText = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                                    parseTrDouble(targetWeightText)?.let { targetWeightKg = it.coerceIn(35.0, 160.0) }
                                },
                                onSliderChange = { v ->
                                    val next = ((v * 2).roundToInt() / 2.0).coerceIn(35.0, 160.0)
                                    targetWeightKg = next
                                    targetWeightText = HealthCalculators.formatDecimal(next)
                                }
                            )

                            OutlinedTextField(
                                value = waterOverrideText,
                                onValueChange = { waterOverrideText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Günlük Su Hedefi (ml, isteğe bağlı)") },
                                placeholder = { Text("Otomatik: ${previewMetrics.dailyWaterMl} ml") },
                                trailingIcon = {
                                    if (waterOverrideText.isNotBlank()) {
                                        TextButton(onClick = { waterOverrideText = "" }) {
                                            Text("Oto")
                                        }
                                    } else {
                                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = HydrationBlue)
                                    }
                                },
                                supportingText = { Text("Boş bırakırsanız otomatik hesaplanır (1000–4500 ml).") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Hareket Düzeyi", style = MaterialTheme.typography.titleSmall)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActivityLevel.entries.forEach { level ->
                                    val selected = activity == level
                                    Surface(
                                        onClick = { activity = level },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(level.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(level.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                    }
                                }
                            }

                            Text("Kilo Hedefi", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GoalMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = goal == mode,
                                        onClick = { goal = mode },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    val safeName = name.trim().ifEmpty { profile.name.ifBlank { "Kullanıcı" } }
                                    val safeAge = (ageText.toIntOrNull() ?: age).coerceIn(14, 95)
                                    val safeHeight = (parseTrDouble(heightText) ?: heightCm).coerceIn(130.0, 220.0)
                                    val safeWeight = (parseTrDouble(weightText) ?: weightKg).coerceIn(35.0, 180.0)
                                    val safeTarget = (parseTrDouble(targetWeightText) ?: targetWeightKg).coerceIn(35.0, 160.0)
                                    val safeWater = if (waterOverrideText.isBlank()) 0 else {
                                        waterOverrideText.toIntOrNull()?.coerceIn(1000, 4500) ?: 0
                                    }
                                    onSaveProfile(
                                        profile.copy(
                                            name = safeName,
                                            gender = gender.name,
                                            age = safeAge,
                                            heightCm = safeHeight,
                                            weightKg = safeWeight,
                                            targetWeightKg = safeTarget,
                                            activityLevel = activity.name,
                                            goalMode = goal.name,
                                            manualWaterOverrideMl = safeWater
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_screen_save_button")
                            ) {
                                Text("Profili Kaydet ve Hesapla")
                            }
                        }
                    }
                }

                // Personal Data Stats & Quick Shortcuts
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Veri Özeti & Kısayollar", style = MaterialTheme.typography.titleMedium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ProfileMetricTile("Besin Havuzu", formatNumberTr(state.totalFoodCount), "Çevrimdışı", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                ProfileMetricTile("Özel Besin", "${state.customFoodCount}", "Sizin ekledikleriniz", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                ProfileMetricTile("Vücut Kaydı", "${state.measurements.size}", "Silüet geçmişi", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onOpenTab(1) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Silüet")
                                }
                                OutlinedButton(onClick = { onOpenTab(2) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Besinler")
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onOpenMetabolismSim, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Biotech, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Metabolizma Sim.")
                                }
                                OutlinedButton(
                                    onClick = onOpenKrebsCycle,
                                    modifier = Modifier.weight(1f).testTag("profile_open_krebs_button")
                                ) {
                                    Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Krebs Döngüsü")
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenWeightEstimator,
                                modifier = Modifier.fillMaxWidth().testTag("profile_open_weight_estimator_button")
                            ) {
                                Icon(Icons.Rounded.MonitorWeight, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tahmini Kilo Hesaplama (İdeal · Ölçüden · Hedef Tarih)")
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ProfileMetricTile(
    label: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileEditableMetricRow(
    label: String,
    unit: String,
    textValue: String,
    sliderValue: Float,
    range: ClosedFloatingPointRange<Float>,
    keyboardType: KeyboardType,
    onTextChange: (String) -> Unit,
    onSliderChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            OutlinedTextField(
                value = textValue,
                onValueChange = onTextChange,
                suffix = { Text(unit, style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(126.dp)
            )
        }
        Slider(
            value = sliderValue.coerceIn(range.start, range.endInclusive),
            onValueChange = onSliderChange,
            valueRange = range
        )
    }
}

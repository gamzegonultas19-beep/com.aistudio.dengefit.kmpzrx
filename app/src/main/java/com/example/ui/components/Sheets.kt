package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CycleRecipe
import com.example.data.model.ExerciseDefinition
import com.example.data.model.FoodItem
import com.example.data.model.StaticCatalogs
import com.example.data.model.UserProfile
import com.example.domain.ActivityLevel
import com.example.domain.CyclePhase
import com.example.domain.Gender
import com.example.domain.GoalMode
import com.example.domain.HealthCalculators
import com.example.domain.MealType
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.FiberColor
import com.example.ui.theme.HydrationBlue
import com.example.ui.theme.ProteinColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileCalculatorSheet(
    currentProfile: UserProfile,
    activePhase: CyclePhase,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(currentProfile.name) }
    var gender by remember { mutableStateOf(runCatching { Gender.valueOf(currentProfile.gender) }.getOrDefault(Gender.FEMALE)) }
    var age by remember { mutableIntStateOf(currentProfile.age.coerceIn(14, 95)) }
    var ageText by remember { mutableStateOf(currentProfile.age.coerceIn(14, 95).toString()) }
    var heightCm by remember { mutableDoubleStateOf(currentProfile.heightCm.coerceIn(130.0, 220.0)) }
    var heightText by remember { mutableStateOf(currentProfile.heightCm.coerceIn(130.0, 220.0).roundToInt().toString()) }
    var weightKg by remember { mutableDoubleStateOf(currentProfile.weightKg.coerceIn(35.0, 180.0)) }
    var weightText by remember { mutableStateOf(HealthCalculators.formatDecimal(currentProfile.weightKg.coerceIn(35.0, 180.0))) }
    var targetWeightKg by remember { mutableDoubleStateOf(currentProfile.targetWeightKg.coerceIn(35.0, 160.0)) }
    var targetWeightText by remember { mutableStateOf(HealthCalculators.formatDecimal(currentProfile.targetWeightKg.coerceIn(35.0, 160.0))) }
    var waterOverrideText by remember {
        mutableStateOf(
            if (currentProfile.manualWaterOverrideMl >= 1000) currentProfile.manualWaterOverrideMl.toString() else ""
        )
    }
    var activity by remember { mutableStateOf(runCatching { ActivityLevel.valueOf(currentProfile.activityLevel) }.getOrDefault(ActivityLevel.MODERATE)) }
    var goal by remember { mutableStateOf(runCatching { GoalMode.valueOf(currentProfile.goalMode) }.getOrDefault(GoalMode.LOSE)) }

    val previewMetrics = remember(gender, age, heightCm, weightKg, activity, goal, activePhase) {
        HealthCalculators.calculateCalories(
            weightKg = weightKg,
            heightCm = heightCm,
            age = age,
            gender = gender,
            activityLevel = activity,
            goalMode = goal,
            cyclePhase = if (gender == Gender.FEMALE) activePhase else null
        )
    }

    val parsedWaterOverride = waterOverrideText.trim().toIntOrNull()?.takeIf { it >= 1000 }?.coerceIn(1000, 4500)
    val effectiveWaterMl = parsedWaterOverride ?: previewMetrics.dailyWaterMl

    fun parseTrDouble(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Kişisel Bilgiler & Hedefler", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            Text(
                "Değerleri doğrudan yazabilir veya kaydırıcıyla ayarlayabilirsiniz. BMR, TDEE ve su ihtiyacınız canlı güncellenir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Günlük Hedef", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            "${previewMetrics.targetCalories} kcal",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "BMR ${previewMetrics.bmr} • TDEE ${previewMetrics.tdee} • VKİ ${previewMetrics.bmi}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WaterDrop, null, tint = HydrationBlue)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${HealthCalculators.formatDecimal(effectiveWaterMl / 1000.0)} L",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HydrationBlue
                            )
                        }
                        Text(
                            if (parsedWaterOverride != null) "Özel su hedefi" else "Önerilen su",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                label = { Text("Ad Soyad") },
                placeholder = { Text("Örn. Ayşe Yılmaz") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
            )

            Spacer(Modifier.height(14.dp))
            Text("Cinsiyet", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Gender.entries.forEach { g ->
                    FilterChip(
                        selected = gender == g,
                        onClick = { gender = g },
                        label = { Text(g.label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            EditableMetricRow(
                label = "Yaş",
                unit = "yaş",
                textValue = ageText,
                sliderValue = age.toFloat(),
                range = 14f..95f,
                keyboardType = KeyboardType.Number,
                testTag = "profile_age_input",
                onTextChange = { raw ->
                    ageText = raw.filter { it.isDigit() }.take(2)
                    ageText.toIntOrNull()?.let { parsed ->
                        age = parsed.coerceIn(14, 95)
                    }
                },
                onSliderChange = { v ->
                    val next = v.roundToInt().coerceIn(14, 95)
                    age = next
                    ageText = next.toString()
                }
            )
            EditableMetricRow(
                label = "Boy",
                unit = "cm",
                textValue = heightText,
                sliderValue = heightCm.toFloat(),
                range = 130f..220f,
                keyboardType = KeyboardType.Decimal,
                testTag = "profile_height_input",
                onTextChange = { raw ->
                    heightText = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                    parseTrDouble(heightText)?.let { parsed ->
                        heightCm = parsed.coerceIn(130.0, 220.0)
                    }
                },
                onSliderChange = { v ->
                    val next = v.roundToInt().coerceIn(130, 220)
                    heightCm = next.toDouble()
                    heightText = next.toString()
                }
            )
            EditableMetricRow(
                label = "Mevcut Kilo",
                unit = "kg",
                textValue = weightText,
                sliderValue = weightKg.toFloat(),
                range = 35f..180f,
                keyboardType = KeyboardType.Decimal,
                testTag = "profile_weight_input",
                onTextChange = { raw ->
                    weightText = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                    parseTrDouble(weightText)?.let { parsed ->
                        weightKg = parsed.coerceIn(35.0, 180.0)
                    }
                },
                onSliderChange = { v ->
                    val next = ((v * 2).roundToInt() / 2.0).coerceIn(35.0, 180.0)
                    weightKg = next
                    weightText = HealthCalculators.formatDecimal(next)
                }
            )
            EditableMetricRow(
                label = "Hedef Kilo",
                unit = "kg",
                textValue = targetWeightText,
                sliderValue = targetWeightKg.toFloat(),
                range = 35f..160f,
                keyboardType = KeyboardType.Decimal,
                testTag = "profile_target_weight_input",
                onTextChange = { raw ->
                    targetWeightText = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                    parseTrDouble(targetWeightText)?.let { parsed ->
                        targetWeightKg = parsed.coerceIn(35.0, 160.0)
                    }
                },
                onSliderChange = { v ->
                    val next = ((v * 2).roundToInt() / 2.0).coerceIn(35.0, 160.0)
                    targetWeightKg = next
                    targetWeightText = HealthCalculators.formatDecimal(next)
                }
            )

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = waterOverrideText,
                onValueChange = { waterOverrideText = it.filter { ch -> ch.isDigit() }.take(4) },
                label = { Text("Günlük Su Hedefi (ml, isteğe bağlı)") },
                placeholder = { Text("Otomatik: ${previewMetrics.dailyWaterMl} ml") },
                supportingText = {
                    Text("Boş bırakırsanız otomatik hesaplanır (1000–4500 ml arası).")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_water_goal_input")
            )

            Spacer(Modifier.height(12.dp))
            Text("Hareket Düzeyi", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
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

            Spacer(Modifier.height(14.dp))
            Text("Kilo Hedefi", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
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

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val safeName = name.trim().ifEmpty { currentProfile.name.ifBlank { "Kullanıcı" } }
                    val safeAge = (ageText.toIntOrNull() ?: age).coerceIn(14, 95)
                    val safeHeight = (parseTrDouble(heightText) ?: heightCm).coerceIn(130.0, 220.0)
                    val safeWeight = (parseTrDouble(weightText) ?: weightKg).coerceIn(35.0, 180.0)
                    val safeTargetWeight = (parseTrDouble(targetWeightText) ?: targetWeightKg).coerceIn(35.0, 160.0)
                    val safeWaterOverride = if (waterOverrideText.isBlank()) {
                        0
                    } else {
                        waterOverrideText.toIntOrNull()?.coerceIn(1000, 4500) ?: 0
                    }
                    onSave(
                        currentProfile.copy(
                            name = safeName,
                            gender = gender.name,
                            age = safeAge,
                            heightCm = safeHeight,
                            weightKg = safeWeight,
                            targetWeightKg = safeTargetWeight,
                            activityLevel = activity.name,
                            goalMode = goal.name,
                            manualWaterOverrideMl = safeWaterOverride
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_button")
            ) {
                Text("Bilgileri Kaydet ve Hesapla")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun EditableMetricRow(
    label: String,
    unit: String,
    textValue: String,
    sliderValue: Float,
    range: ClosedFloatingPointRange<Float>,
    keyboardType: KeyboardType,
    testTag: String,
    onTextChange: (String) -> Unit,
    onSliderChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = textValue,
                onValueChange = onTextChange,
                suffix = { Text(unit, style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(126.dp).testTag(testTag)
            )
        }
        Slider(
            value = sliderValue.coerceIn(range.start, range.endInclusive),
            onValueChange = onSliderChange,
            valueRange = range
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodPortionSheet(
    item: FoodItem,
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onLog: (MealType, Float) -> Unit,
    onLogCustomValues: ((MealType, String, Int, Float, Float, Float, Float, Float) -> Unit)? = null,
    onEditCustomFood: ((FoodItem) -> Unit)? = null,
    onDeleteCustomFood: ((Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMeal by remember { mutableStateOf(initialMeal) }
    var portion by remember { mutableFloatStateOf(1f) }
    var customizeValues by remember { mutableStateOf(false) }

    var customGramsText by remember { mutableStateOf(item.servingGrams.toString()) }
    var customCalText by remember { mutableStateOf(item.calories.toString()) }
    var customProteinText by remember { mutableStateOf(HealthCalculators.formatDecimal(item.protein.toDouble())) }
    var customCarbsText by remember { mutableStateOf(HealthCalculators.formatDecimal(item.carbs.toDouble())) }
    var customFatText by remember { mutableStateOf(HealthCalculators.formatDecimal(item.fat.toDouble())) }
    var customFiberText by remember { mutableStateOf(HealthCalculators.formatDecimal(item.fiber.toDouble())) }

    val presets = listOf(0.5f, 1f, 1.5f, 2f)

    val cal = if (customizeValues) {
        customCalText.trim().toIntOrNull()?.coerceAtLeast(0) ?: (item.calories * portion).roundToInt()
    } else {
        (item.calories * portion).roundToInt()
    }
    val grams = if (customizeValues) {
        customGramsText.trim().toIntOrNull()?.coerceAtLeast(1) ?: (item.servingGrams * portion).roundToInt()
    } else {
        (item.servingGrams * portion).roundToInt()
    }
    val proteinVal = if (customizeValues) parseTrFloat(customProteinText)?.coerceAtLeast(0f) ?: 0f else item.protein * portion
    val carbsVal = if (customizeValues) parseTrFloat(customCarbsText)?.coerceAtLeast(0f) ?: 0f else item.carbs * portion
    val fatVal = if (customizeValues) parseTrFloat(customFatText)?.coerceAtLeast(0f) ?: 0f else item.fat * portion
    val fiberVal = if (customizeValues) parseTrFloat(customFiberText)?.coerceAtLeast(0f) ?: 0f else item.fiber * portion
    val estimatedKcal = estimateKcalFromMacros(proteinVal, carbsVal, fatVal)
    val phase = CyclePhase.fromKey(item.cyclePhase)

    fun syncCustomFieldsFromPortion(newPortion: Float) {
        customGramsText = (item.servingGrams * newPortion).roundToInt().coerceAtLeast(1).toString()
        customCalText = (item.calories * newPortion).roundToInt().coerceAtLeast(0).toString()
        customProteinText = HealthCalculators.formatDecimal((item.protein * newPortion).toDouble())
        customCarbsText = HealthCalculators.formatDecimal((item.carbs * newPortion).toDouble())
        customFatText = HealthCalculators.formatDecimal((item.fat * newPortion).toDouble())
        customFiberText = HealthCalculators.formatDecimal((item.fiber * newPortion).toDouble())
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${item.cuisine} • ${item.category}${if (item.isCustom) " • Özel" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(item.name, style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = phaseColor(phase).copy(alpha = 0.14f)
                ) {
                    Text(
                        "Döngü Uyumu: ${phase.label}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = phaseColor(phase),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (item.isCustom && (onEditCustomFood != null || onDeleteCustomFood != null)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (onEditCustomFood != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onEditCustomFood(item)
                                },
                                modifier = Modifier.testTag("edit_custom_food_button")
                            ) {
                                Text("Düzenle")
                            }
                        }
                        if (onDeleteCustomFood != null) {
                            IconButton(
                                onClick = {
                                    onDeleteCustomFood(item.id)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("quick_delete_custom_food_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Özel besini sil", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$cal", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text("kcal ($grams g)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    MacroMiniStat("Protein", "${HealthCalculators.formatDecimal(proteinVal.toDouble())}g", ProteinColor)
                    MacroMiniStat("Karb", "${HealthCalculators.formatDecimal(carbsVal.toDouble())}g", CarbsColor)
                    MacroMiniStat("Yağ", "${HealthCalculators.formatDecimal(fatVal.toDouble())}g", FatColor)
                    MacroMiniStat("Lif", "${HealthCalculators.formatDecimal(fiberVal.toDouble())}g", FiberColor)
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Öğün Seçimi", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = selectedMeal == meal,
                        onClick = { selectedMeal = meal },
                        label = { Text(meal.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Porsiyon Miktarı", style = MaterialTheme.typography.titleSmall)
                if (onLogCustomValues != null) {
                    FilterChip(
                        selected = customizeValues,
                        onClick = {
                            if (!customizeValues) syncCustomFieldsFromPortion(portion)
                            customizeValues = !customizeValues
                        },
                        label = { Text("Değerleri Düzenle") },
                        modifier = Modifier.testTag("toggle_custom_values_chip")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    portion = (portion - 0.25f).coerceAtLeast(0.25f)
                    if (customizeValues) syncCustomFieldsFromPortion(portion)
                }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Porsiyon azalt")
                }
                presets.forEach { p ->
                    FilterChip(
                        selected = kotlin.math.abs(portion - p) < 0.05f,
                        onClick = {
                            portion = p
                            if (customizeValues) syncCustomFieldsFromPortion(p)
                        },
                        label = { Text("${HealthCalculators.formatDecimal(p.toDouble())}x") }
                    )
                }
                IconButton(onClick = {
                    portion = (portion + 0.25f).coerceAtMost(6f)
                    if (customizeValues) syncCustomFieldsFromPortion(portion)
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Porsiyon artır")
                }
            }

            if (customizeValues && onLogCustomValues != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customGramsText,
                        onValueChange = { customGramsText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Gram") },
                        suffix = { Text("g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customCalText,
                        onValueChange = { customCalText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Kalori") },
                        suffix = { Text("kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("override_food_calories_input")
                    )
                }
                Spacer(Modifier.height(8.dp))
                MacroInputCard(
                    proteinText = customProteinText,
                    onProteinChange = { customProteinText = sanitizeDecimalInput(it) },
                    carbsText = customCarbsText,
                    onCarbsChange = { customCarbsText = sanitizeDecimalInput(it) },
                    fatText = customFatText,
                    onFatChange = { customFatText = sanitizeDecimalInput(it) },
                    fiberText = customFiberText,
                    onFiberChange = { customFiberText = sanitizeDecimalInput(it) },
                    proteinVal = proteinVal,
                    carbsVal = carbsVal,
                    fatVal = fatVal,
                    estimatedKcal = estimatedKcal,
                    onApplyEstimatedKcal = {
                        if (estimatedKcal > 0) customCalText = estimatedKcal.toString()
                    }
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (customizeValues && onLogCustomValues != null) {
                        onLogCustomValues(
                            selectedMeal,
                            "Özel ($grams g)",
                            cal,
                            proteinVal,
                            carbsVal,
                            fatVal,
                            fiberVal,
                            portion
                        )
                    } else {
                        onLog(selectedMeal, portion)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_log_food_button")
            ) {
                Text("${selectedMeal.label} Öğününe Ekle • $cal kcal")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun MacroMiniStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailSheet(
    recipe: CycleRecipe,
    onDismiss: () -> Unit,
    onLogRecipe: (MealType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMeal by remember { mutableStateOf(MealType.LUNCH) }
    val pColor = phaseColor(recipe.phase)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${recipe.phase.label} • ${recipe.cuisine} Mutfağı",
                        style = MaterialTheme.typography.labelMedium,
                        color = pColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(recipe.title, style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Kapat") }
            }
            Spacer(Modifier.height(8.dp))
            Text(recipe.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))

            Surface(shape = RoundedCornerShape(16.dp), color = pColor.copy(alpha = 0.10f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    MacroMiniStat("Kalori", "${recipe.calories}", pColor)
                    MacroMiniStat("Süre", "${recipe.prepMinutes} dk", MaterialTheme.colorScheme.onSurface)
                    MacroMiniStat("Protein", "${recipe.protein.toInt()}g", ProteinColor)
                    MacroMiniStat("Karb", "${recipe.carbs.toInt()}g", CarbsColor)
                    MacroMiniStat("Yağ", "${recipe.fat.toInt()}g", FatColor)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Malzemeler", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            recipe.ingredients.forEach { ing ->
                Text("• $ing", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Hazırlanışı", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            recipe.steps.forEachIndexed { i, step ->
                Text("${i + 1}. $step", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Text("Bugünün öğününe ekle", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { m ->
                    FilterChip(selected = selectedMeal == m, onClick = { selectedMeal = m }, label = { Text(m.label) })
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onLogRecipe(selectedMeal)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = pColor),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("log_recipe_button")
            ) {
                Text("${selectedMeal.label} Öğününe Ekle • ${recipe.calories} kcal")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLogSheet(
    definition: ExerciseDefinition,
    userWeightKg: Double,
    onDismiss: () -> Unit,
    onSave: (Int, String, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var durationMin by remember { mutableIntStateOf(definition.defaultMinutes) }
    val intensities = listOf(
        Triple("Hafif", 0.85, "Rahat nefes"),
        Triple("Orta", 1.0, "Standart tempo"),
        Triple("Yoğun", 1.25, "Yüksek nabız")
    )
    var intensityIndex by remember { mutableIntStateOf(1) }
    val (label, mult, _) = intensities[intensityIndex]
    val burned = HealthCalculators.calculateExerciseBurn(definition.met * mult, userWeightKg, durationMin)
    val durationPresets = listOf(15, 20, 30, 45, 60, 90)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(definition.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text(definition.name, style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Kapat") }
            }
            Text(definition.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Tahmini Yakım", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(
                                "$burned kcal",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("MET ${HealthCalculators.formatDecimal(definition.met * mult)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text("${HealthCalculators.formatDecimal(userWeightKg)} kg ile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Süre", style = MaterialTheme.typography.titleSmall)
                }
                Text("$durationMin dakika", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Slider(value = durationMin.toFloat(), onValueChange = { durationMin = it.roundToInt() }, valueRange = 5f..150f)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                durationPresets.forEach { d ->
                    FilterChip(selected = durationMin == d, onClick = { durationMin = d }, label = { Text("$d dk") })
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Yoğunluk Seviyesi", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                intensities.forEachIndexed { idx, (lbl, _, desc) ->
                    val sel = intensityIndex == idx
                    if (sel) {
                        Button(onClick = { intensityIndex = idx }, modifier = Modifier.weight(1f)) {
                            Text(lbl)
                        }
                    } else {
                        OutlinedButton(onClick = { intensityIndex = idx }, modifier = Modifier.weight(1f)) {
                            Text(lbl)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    onSave(durationMin, label, mult)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_log_exercise_button")
            ) {
                Text("Egzersizi Kaydet • $burned kcal")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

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
    var gender by remember { mutableStateOf(runCatching { Gender.valueOf(currentProfile.gender) }.getOrDefault(Gender.FEMALE)) }
    var age by remember { mutableIntStateOf(currentProfile.age) }
    var heightCm by remember { mutableDoubleStateOf(currentProfile.heightCm) }
    var weightKg by remember { mutableDoubleStateOf(currentProfile.weightKg) }
    var targetWeightKg by remember { mutableDoubleStateOf(currentProfile.targetWeightKg) }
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
                Text("Kalori & Su Hesaplayıcı", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            Text(
                "Kilo, boy, yaş ve hareket düzeyinize göre BMR, TDEE ve günlük su ihtiyacınız canlı hesaplanır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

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
                                "${HealthCalculators.formatDecimal(previewMetrics.dailyWaterMl / 1000.0)} L",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HydrationBlue
                            )
                        }
                        Text("Önerilen su", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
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

            Spacer(Modifier.height(12.dp))
            SliderMetricRow("Yaş", "$age yaş", age.toFloat(), 16f..80f) { age = it.roundToInt() }
            SliderMetricRow("Boy", "${heightCm.roundToInt()} cm", heightCm.toFloat(), 140f..210f) { heightCm = it.roundToInt().toDouble() }
            SliderMetricRow("Mevcut Kilo", "${HealthCalculators.formatDecimal(weightKg)} kg", weightKg.toFloat(), 40f..150f) {
                weightKg = (it * 2).roundToInt() / 2.0
            }
            SliderMetricRow("Hedef Kilo", "${HealthCalculators.formatDecimal(targetWeightKg)} kg", targetWeightKg.toFloat(), 40f..140f) {
                targetWeightKg = (it * 2).roundToInt() / 2.0
            }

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
                    onSave(
                        currentProfile.copy(
                            gender = gender.name,
                            age = age,
                            heightCm = heightCm,
                            weightKg = weightKg,
                            targetWeightKg = targetWeightKg,
                            activityLevel = activity.name,
                            goalMode = goal.name,
                            manualWaterOverrideMl = 0
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_button")
            ) {
                Text("Hesapla ve Kaydet")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SliderMetricRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(valueText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodPortionSheet(
    item: FoodItem,
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onLog: (MealType, Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMeal by remember { mutableStateOf(initialMeal) }
    var portion by remember { mutableFloatStateOf(1f) }
    val presets = listOf(0.5f, 1f, 1.5f, 2f)

    val cal = (item.calories * portion).roundToInt()
    val grams = (item.servingGrams * portion).roundToInt()
    val phase = CyclePhase.fromKey(item.cyclePhase)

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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${item.cuisine} • ${item.category}",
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
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = phaseColor(phase).copy(alpha = 0.14f)
            ) {
                Text(
                    "Döngü Uyumu: ${phase.label} fazına önerilir",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = phaseColor(phase),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(16.dp))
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
                    MacroMiniStat("Protein", "${HealthCalculators.formatDecimal((item.protein * portion).toDouble())}g", ProteinColor)
                    MacroMiniStat("Karb", "${HealthCalculators.formatDecimal((item.carbs * portion).toDouble())}g", CarbsColor)
                    MacroMiniStat("Yağ", "${HealthCalculators.formatDecimal((item.fat * portion).toDouble())}g", FatColor)
                    MacroMiniStat("Lif", "${HealthCalculators.formatDecimal((item.fiber * portion).toDouble())}g", FiberColor)
                }
            }

            Spacer(Modifier.height(16.dp))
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

            Spacer(Modifier.height(14.dp))
            Text("Porsiyon Miktarı", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { portion = (portion - 0.25f).coerceAtLeast(0.25f) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Porsiyon azalt")
                }
                presets.forEach { p ->
                    FilterChip(
                        selected = kotlin.math.abs(portion - p) < 0.05f,
                        onClick = { portion = p },
                        label = { Text("${HealthCalculators.formatDecimal(p.toDouble())}x") }
                    )
                }
                IconButton(onClick = { portion = (portion + 0.25f).coerceAtMost(6f) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Porsiyon artır")
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onLog(selectedMeal, portion)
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
fun AddCustomFoodSheet(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Int, Int, Float, Float, Float, Float, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var cuisine by remember { mutableStateOf("Türk") }
    var grams by remember { mutableStateOf("180") }
    var calories by remember { mutableStateOf("260") }
    var protein by remember { mutableStateOf("14") }
    var carbs by remember { mutableStateOf("24") }
    var fat by remember { mutableStateOf("11") }
    var fiber by remember { mutableStateOf("4") }
    var phase by remember { mutableStateOf(CyclePhase.FOLLICULAR) }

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
                Text("Özel Besin Ekle", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Kapat") }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Yemek Adı") },
                placeholder = { Text("Örn. Ev Yapımı Kabak Çorbası") },
                modifier = Modifier.fillMaxWidth().testTag("custom_food_name"),
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Text("Mutfak Kültürü", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StaticCatalogs.cuisines.drop(1).forEach { c ->
                    FilterChip(
                        selected = cuisine == c.key,
                        onClick = { cuisine = c.key },
                        label = { Text("${c.flagEmoji} ${c.label}") }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = grams,
                    onValueChange = { grams = it.filter(Char::isDigit) },
                    label = { Text("Porsiyon (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit) },
                    label = { Text("Kalori (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Karb") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Yağ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
            }
            Spacer(Modifier.height(10.dp))
            Text("Uygun Döngü Fazı", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CyclePhase.entries.forEach { p ->
                    FilterChip(
                        selected = phase == p,
                        onClick = { phase = p },
                        label = { Text(p.label) }
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(
                            name, cuisine, "Özel Tarif",
                            grams.toIntOrNull() ?: 150,
                            calories.toIntOrNull() ?: 200,
                            protein.toFloatOrNull() ?: 10f,
                            carbs.toFloatOrNull() ?: 20f,
                            fat.toFloatOrNull() ?: 8f,
                            fiber.toFloatOrNull() ?: 3f,
                            phase.key
                        )
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank() && (calories.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_custom_food_button")
            ) {
                Text("Veritabanına Kaydet")
            }
            Spacer(Modifier.height(20.dp))
        }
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

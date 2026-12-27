package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FoodItem
import com.example.data.model.FoodLogEntry
import com.example.data.model.StaticCatalogs
import com.example.domain.CyclePhase
import com.example.domain.HealthCalculators
import com.example.domain.MealType
import com.example.domain.NutritionEstimate
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.FiberColor
import com.example.ui.theme.ProteinColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class CustomFoodFormData(
    val name: String,
    val cuisine: String,
    val category: String,
    val servingLabel: String,
    val grams: Int,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val cyclePhase: String,
    val logToMeal: MealType?
)

private val customFoodCategories = listOf(
    "Kahvaltılık",
    "Ana Yemek",
    "Çorba",
    "Salata & Meze",
    "Meyve",
    "Sebze",
    "Kuruyemiş",
    "Süt & Peynir",
    "Bakliyat & Tahıl",
    "Atıştırmalık",
    "Yağ & Sos",
    "Şarküteri",
    "Takviye",
    "Ekmek & Hamur",
    "Tatlı",
    "İçecek",
    "Özel Tarif"
)

private val servingUnits = listOf(
    "porsiyon",
    "adet",
    "dilim",
    "kase",
    "bardak",
    "tabak",
    "yk"
)

internal fun parseTrFloat(raw: String): Float? =
    raw.trim().replace(',', '.').toFloatOrNull()

internal fun sanitizeDecimalInput(raw: String): String =
    raw.filter { it.isDigit() || it == '.' || it == ',' }.take(6)

internal fun estimateKcalFromMacros(protein: Float, carbs: Float, fat: Float): Int =
    (protein.coerceAtLeast(0f) * 4f + carbs.coerceAtLeast(0f) * 4f + fat.coerceAtLeast(0f) * 9f).roundToInt()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFoodEditorSheet(
    existingFood: FoodItem? = null,
    initialMeal: MealType = MealType.LUNCH,
    defaultLogToToday: Boolean = true,
    onEstimateNutrition: (suspend (String) -> NutritionEstimate?)? = null,
    onDismiss: () -> Unit,
    onSave: (CustomFoodFormData) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val isEditing = existingFood != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var name by remember { mutableStateOf(existingFood?.name.orEmpty()) }
    var cuisine by remember { mutableStateOf(existingFood?.cuisine ?: "Türk") }
    var category by remember { mutableStateOf(existingFood?.category ?: "Kahvaltılık") }
    var unit by remember {
        val detected = servingUnits.firstOrNull { existingFood?.servingLabel?.contains(it, ignoreCase = true) == true }
        mutableStateOf(detected ?: "porsiyon")
    }
    var gramsText by remember { mutableStateOf((existingFood?.servingGrams ?: 150).toString()) }
    var caloriesText by remember { mutableStateOf(existingFood?.calories?.toString().orEmpty()) }
    var proteinText by remember { mutableStateOf(existingFood?.let { formatMacroInput(it.protein) }.orEmpty()) }
    var carbsText by remember { mutableStateOf(existingFood?.let { formatMacroInput(it.carbs) }.orEmpty()) }
    var fatText by remember { mutableStateOf(existingFood?.let { formatMacroInput(it.fat) }.orEmpty()) }
    var fiberText by remember { mutableStateOf(existingFood?.let { formatMacroInput(it.fiber) }.orEmpty()) }
    var phase by remember {
        mutableStateOf(existingFood?.let { CyclePhase.fromKey(it.cyclePhase) } ?: CyclePhase.FOLLICULAR)
    }
    var logToToday by remember { mutableStateOf(!isEditing && defaultLogToToday) }
    var selectedMeal by remember { mutableStateOf(initialMeal) }
    var confirmDelete by remember { mutableStateOf(false) }
    var liveEstimate by remember { mutableStateOf<NutritionEstimate?>(null) }

    LaunchedEffect(name, onEstimateNutrition) {
        if (onEstimateNutrition == null || name.trim().length < 2) {
            liveEstimate = null
            return@LaunchedEffect
        }
        delay(280)
        liveEstimate = onEstimateNutrition(name.trim())
    }

    fun applyEstimate(est: NutritionEstimate) {
        gramsText = est.grams.toString()
        caloriesText = est.calories.toString()
        proteinText = formatMacroInput(est.protein)
        carbsText = formatMacroInput(est.carbs)
        fatText = formatMacroInput(est.fat)
        fiberText = formatMacroInput(est.fiber)
        if (est.suggestedCategory in customFoodCategories) category = est.suggestedCategory
        if (est.suggestedUnit in servingUnits) unit = est.suggestedUnit
        if (StaticCatalogs.cuisines.any { it.key == est.suggestedCuisine }) cuisine = est.suggestedCuisine
        phase = CyclePhase.fromKey(est.suggestedPhase)
    }

    val proteinVal = parseTrFloat(proteinText)?.coerceAtLeast(0f) ?: 0f
    val carbsVal = parseTrFloat(carbsText)?.coerceAtLeast(0f) ?: 0f
    val fatVal = parseTrFloat(fatText)?.coerceAtLeast(0f) ?: 0f
    val fiberVal = parseTrFloat(fiberText)?.coerceAtLeast(0f) ?: 0f
    val estimatedKcal = estimateKcalFromMacros(proteinVal, carbsVal, fatVal)
    val enteredKcal = caloriesText.trim().toIntOrNull()
    val effectiveKcal = enteredKcal ?: estimatedKcal
    val canSave = name.trim().isNotEmpty() && (enteredKcal != null || estimatedKcal > 0)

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isEditing) "Özel Besini Düzenle" else "Yeni Besin & Değer Gir",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        "Yemeği yazın; besin değerlerini tahmin edelim veya kendiniz belirleyin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Yiyecek / Öğün Adı") },
                placeholder = { Text("Örn. 2 haşlanmış yumurta ve beyaz peynir") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    if (onEstimateNutrition != null && name.trim().length >= 2) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    onEstimateNutrition(name.trim())?.let { est ->
                                        liveEstimate = est
                                        applyEstimate(est)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("estimate_now_icon_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Besin değerlerini tahmin et", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("custom_food_name")
            )

            // Live offline SQLite-backed Nutrition Estimate preview card
            AnimatedVisibility(visible = liveEstimate != null) {
                liveEstimate?.let { est ->
                    Spacer(Modifier.height(10.dp))
                    NutritionEstimateCard(
                        estimate = est,
                        onApply = { applyEstimate(est) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Kategori", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                customFoodCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Mutfak Kültürü", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StaticCatalogs.cuisines.drop(1).forEach { c ->
                    FilterChip(
                        selected = cuisine == c.key,
                        onClick = { cuisine = c.key },
                        label = { Text("${c.flagEmoji} ${c.label}") }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Porsiyon & Miktar", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                servingUnits.forEach { u ->
                    FilterChip(
                        selected = unit == u,
                        onClick = { unit = u },
                        label = { Text(u.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Ağırlık (g / ml)") },
                    suffix = { Text("g") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("custom_food_grams")
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Kalori (kcal)") },
                    placeholder = {
                        if (estimatedKcal > 0) Text("Tahmini: $estimatedKcal") else Text("Örn. 260")
                    },
                    suffix = { Text("kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("custom_food_calories")
                )
            }

            Spacer(Modifier.height(12.dp))
            MacroInputCard(
                proteinText = proteinText,
                onProteinChange = { proteinText = sanitizeDecimalInput(it) },
                carbsText = carbsText,
                onCarbsChange = { carbsText = sanitizeDecimalInput(it) },
                fatText = fatText,
                onFatChange = { fatText = sanitizeDecimalInput(it) },
                fiberText = fiberText,
                onFiberChange = { fiberText = sanitizeDecimalInput(it) },
                proteinVal = proteinVal,
                carbsVal = carbsVal,
                fatVal = fatVal,
                estimatedKcal = estimatedKcal,
                onApplyEstimatedKcal = {
                    if (estimatedKcal > 0) caloriesText = estimatedKcal.toString()
                }
            )

            Spacer(Modifier.height(12.dp))
            Text("Uygun Döngü Fazı", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CyclePhase.entries.forEach { p ->
                    FilterChip(
                        selected = phase == p,
                        onClick = { phase = p },
                        label = { Text(p.label) }
                    )
                }
            }

            if (!isEditing) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Bugünün öğününe de ekle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Hem kütüphaneye kaydedilir hem bugünkü kaloriye eklenir.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = logToToday,
                                onCheckedChange = { logToToday = it },
                                modifier = Modifier.testTag("custom_food_log_toggle")
                            )
                        }
                        if (logToToday) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MealType.entries.forEach { m ->
                                    FilterChip(
                                        selected = selectedMeal == m,
                                        onClick = { selectedMeal = m },
                                        label = { Text(m.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    val safeGrams = (gramsText.toIntOrNull() ?: 100).coerceAtLeast(1)
                    val safeKcal = (enteredKcal ?: estimatedKcal).coerceAtLeast(0)
                    onSave(
                        CustomFoodFormData(
                            name = name.trim(),
                            cuisine = cuisine,
                            category = category,
                            servingLabel = "1 $unit ($safeGrams g)",
                            grams = safeGrams,
                            calories = safeKcal,
                            protein = proteinVal,
                            carbs = carbsVal,
                            fat = fatVal,
                            fiber = fiberVal,
                            cyclePhase = phase.key,
                            logToMeal = if (!isEditing && logToToday) selectedMeal else null
                        )
                    )
                    onDismiss()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_custom_food_button")
            ) {
                val buttonLabel = when {
                    isEditing -> "Değişiklikleri Kaydet • $effectiveKcal kcal"
                    logToToday -> "Kaydet ve ${selectedMeal.label}'e Ekle • $effectiveKcal kcal"
                    else -> "Veritabanına Kaydet • $effectiveKcal kcal"
                }
                Text(buttonLabel)
            }

            if (isEditing && onDelete != null && existingFood != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_custom_food_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(6.dp))
                    Text("Bu Özel Besini Sil", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmDelete && existingFood != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Özel besini sil?") },
            text = { Text("\"${existingFood.name}\" veritabanından kalıcı olarak silinecek.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(existingFood.id)
                        onDismiss()
                    }
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditFoodLogSheet(
    entry: FoodLogEntry,
    onEstimateNutrition: (suspend (String) -> NutritionEstimate?)? = null,
    onDismiss: () -> Unit,
    onSave: (FoodLogEntry) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(entry.foodName.substringBefore(" —")) }
    var meal by remember { mutableStateOf(MealType.fromKey(entry.mealType)) }
    var servingText by remember { mutableStateOf(entry.servingDescription) }
    var caloriesText by remember { mutableStateOf(entry.calories.toString()) }
    var proteinText by remember { mutableStateOf(formatMacroInput(entry.protein)) }
    var carbsText by remember { mutableStateOf(formatMacroInput(entry.carbs)) }
    var fatText by remember { mutableStateOf(formatMacroInput(entry.fat)) }
    var fiberText by remember { mutableStateOf(formatMacroInput(entry.fiber)) }
    var liveEstimate by remember { mutableStateOf<NutritionEstimate?>(null) }

    LaunchedEffect(name, onEstimateNutrition) {
        if (onEstimateNutrition == null || name.trim().length < 2) {
            liveEstimate = null
            return@LaunchedEffect
        }
        delay(320)
        liveEstimate = onEstimateNutrition(name.trim())
    }

    val proteinVal = parseTrFloat(proteinText)?.coerceAtLeast(0f) ?: 0f
    val carbsVal = parseTrFloat(carbsText)?.coerceAtLeast(0f) ?: 0f
    val fatVal = parseTrFloat(fatText)?.coerceAtLeast(0f) ?: 0f
    val fiberVal = parseTrFloat(fiberText)?.coerceAtLeast(0f) ?: 0f
    val estimatedKcal = estimateKcalFromMacros(proteinVal, carbsVal, fatVal)
    val effectiveKcal = caloriesText.trim().toIntOrNull() ?: estimatedKcal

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
                Text("Öğün Değerlerini Düzenle", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Yiyecek Adı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_log_name")
            )
            AnimatedVisibility(visible = liveEstimate != null) {
                liveEstimate?.let { est ->
                    Spacer(Modifier.height(8.dp))
                    NutritionEstimateCard(
                        estimate = est,
                        onApply = {
                            servingText = "Tahmini (${est.grams} g)"
                            caloriesText = est.calories.toString()
                            proteinText = formatMacroInput(est.protein)
                            carbsText = formatMacroInput(est.carbs)
                            fatText = formatMacroInput(est.fat)
                            fiberText = formatMacroInput(est.fiber)
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Text("Öğün", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { m ->
                    FilterChip(
                        selected = meal == m,
                        onClick = { meal = m },
                        label = { Text(m.label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = servingText,
                    onValueChange = { if (it.length <= 40) servingText = it },
                    label = { Text("Porsiyon Bilgisi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.1f)
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Kalori (kcal)") },
                    suffix = { Text("kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f).testTag("edit_log_calories")
                )
            }

            Spacer(Modifier.height(12.dp))
            MacroInputCard(
                proteinText = proteinText,
                onProteinChange = { proteinText = sanitizeDecimalInput(it) },
                carbsText = carbsText,
                onCarbsChange = { carbsText = sanitizeDecimalInput(it) },
                fatText = fatText,
                onFatChange = { fatText = sanitizeDecimalInput(it) },
                fiberText = fiberText,
                onFiberChange = { fiberText = sanitizeDecimalInput(it) },
                proteinVal = proteinVal,
                carbsVal = carbsVal,
                fatVal = fatVal,
                estimatedKcal = estimatedKcal,
                onApplyEstimatedKcal = {
                    if (estimatedKcal > 0) caloriesText = estimatedKcal.toString()
                }
            )

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(
                        entry.copy(
                            foodName = name.trim().ifBlank { entry.foodName },
                            mealType = meal.key,
                            servingDescription = servingText.trim().ifBlank { entry.servingDescription },
                            calories = effectiveKcal.coerceAtLeast(0),
                            protein = proteinVal,
                            carbs = carbsVal,
                            fat = fatVal,
                            fiber = fiberVal
                        )
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_edit_log_button")
            ) {
                Text("Güncelle • $effectiveKcal kcal")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    onDelete(entry.id)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(6.dp))
                Text("Bu Öğünü Sil", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun MacroInputCard(
    proteinText: String,
    onProteinChange: (String) -> Unit,
    carbsText: String,
    onCarbsChange: (String) -> Unit,
    fatText: String,
    onFatChange: (String) -> Unit,
    fiberText: String,
    onFiberChange: (String) -> Unit,
    proteinVal: Float,
    carbsVal: Float,
    fatVal: Float,
    estimatedKcal: Int,
    onApplyEstimatedKcal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pCal = proteinVal * 4f
    val cCal = carbsVal * 4f
    val fCal = fatVal * 9f
    val totalMacroCal = (pCal + cCal + fCal).coerceAtLeast(0.001f)
    val hasMacroData = (pCal + cCal + fCal) > 0.1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Besin Değerleri (g)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (hasMacroData) "Makrolardan tahmini: $estimatedKcal kcal" else "Protein, karbonhidrat, yağ ve lif girin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (estimatedKcal > 0) {
                    TextButton(
                        onClick = onApplyEstimatedKcal,
                        modifier = Modifier.testTag("calculate_kcal_from_macros_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hesapla")
                    }
                }
            }

            if (hasMacroData) {
                Spacer(Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    val pW = size.width * (pCal / totalMacroCal)
                    val cW = size.width * (cCal / totalMacroCal)
                    val fW = (size.width - pW - cW).coerceAtLeast(0f)
                    drawRoundRect(color = ProteinColor.copy(alpha = 0.2f), size = size, cornerRadius = corner)
                    if (pW > 0f) drawRect(color = ProteinColor, topLeft = Offset.Zero, size = Size(pW, size.height))
                    if (cW > 0f) drawRect(color = CarbsColor, topLeft = Offset(pW, 0f), size = Size(cW, size.height))
                    if (fW > 0f) drawRect(color = FatColor, topLeft = Offset(pW + cW, 0f), size = Size(fW, size.height))
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Protein %${((pCal / totalMacroCal) * 100f).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = ProteinColor)
                    Text("Karb %${((cCal / totalMacroCal) * 100f).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = CarbsColor)
                    Text("Yağ %${((fCal / totalMacroCal) * 100f).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = FatColor)
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = onProteinChange,
                    label = { Text("Protein") },
                    suffix = { Text("g", color = ProteinColor) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("custom_food_protein")
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = onCarbsChange,
                    label = { Text("Karb") },
                    suffix = { Text("g", color = CarbsColor) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("custom_food_carbs")
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fatText,
                    onValueChange = onFatChange,
                    label = { Text("Yağ") },
                    suffix = { Text("g", color = FatColor) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("custom_food_fat")
                )
                OutlinedTextField(
                    value = fiberText,
                    onValueChange = onFiberChange,
                    label = { Text("Lif") },
                    suffix = { Text("g", color = FiberColor) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("custom_food_fiber")
                )
            }
        }
    }
}

private fun formatMacroInput(value: Float): String {
    if (value <= 0f) return "0"
    val rounded = (value * 10f).roundToInt() / 10f
    return if (rounded == rounded.toInt().toFloat()) {
        rounded.toInt().toString()
    } else {
        HealthCalculators.formatDecimal(rounded.toDouble())
    }
}

@Composable
internal fun NutritionEstimateCard(
    estimate: NutritionEstimate,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = modifier.fillMaxWidth().testTag("nutrition_estimate_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            "Tahmini: ${estimate.calories} kcal (${estimate.grams} g)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            estimate.confidenceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onApply,
                    modifier = Modifier.testTag("apply_nutrition_estimate_button")
                ) {
                    Text("Uygula")
                }
            }
            Text(
                "P ${HealthCalculators.formatDecimal(estimate.protein.toDouble())}g · K ${HealthCalculators.formatDecimal(estimate.carbs.toDouble())}g · Y ${HealthCalculators.formatDecimal(estimate.fat.toDouble())}g · Lif ${HealthCalculators.formatDecimal(estimate.fiber.toDouble())}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Medium
            )
            if (estimate.matchedSources.isNotEmpty() || estimate.appliedNotes.isNotEmpty()) {
                val parts = buildList {
                    if (estimate.matchedSources.isNotEmpty()) add("Kaynak: ${estimate.matchedSources.joinToString(", ")}")
                    if (estimate.appliedNotes.isNotEmpty()) add(estimate.appliedNotes.joinToString(" • "))
                }
                Text(
                    parts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                )
            }
        }
    }
}

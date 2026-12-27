package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FoodItem
import com.example.data.model.StaticCatalogs
import com.example.data.repository.CalorieFilter
import com.example.domain.CyclePhase
import com.example.domain.HealthCalculators
import com.example.domain.MealType
import com.example.domain.NutritionEstimate
import com.example.ui.components.CustomFoodEditorSheet
import com.example.ui.components.CustomFoodFormData
import com.example.ui.components.FoodPortionSheet
import com.example.ui.components.formatNumberTr
import com.example.ui.components.phaseColor
import com.example.ui.viewmodel.FoodQueryParams

@Composable
fun FoodDatabaseScreen(
    totalFoodCount: Int,
    matchingCount: Int,
    query: FoodQueryParams,
    results: List<FoodItem>,
    onQueryChange: (String) -> Unit,
    onCuisineChange: (String) -> Unit,
    onFilterChange: (CalorieFilter) -> Unit,
    onCyclePhaseChange: (String) -> Unit,
    onOnlyCustomChange: (Boolean) -> Unit,
    onLogFood: (FoodItem, MealType, Float) -> Unit,
    onLogFoodCustomValues: (FoodItem, MealType, String, Int, Float, Float, Float, Float, Float) -> Unit,
    onAddCustomFood: (CustomFoodFormData) -> Unit,
    onUpdateCustomFood: (FoodItem) -> Unit,
    onDeleteCustomFood: (Long) -> Unit,
    onEstimateNutrition: (suspend (String) -> NutritionEstimate?)? = null,
    modifier: Modifier = Modifier
) {
    var selectedFood by remember { mutableStateOf<FoodItem?>(null) }
    var editingCustomFood by remember { mutableStateOf<FoodItem?>(null) }
    var activeMeal by remember { mutableStateOf(MealType.LUNCH) }
    var showAddCustom by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dünya Yemek Rehberi", style = MaterialTheme.typography.displaySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudOff, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${formatNumberTr(totalFoodCount)} çevrimdışı besin · ${formatNumberTr(matchingCount)} eşleşme",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { showAddCustom = true },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("add_custom_food_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Özel besin ekle", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Besin Ekle")
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Search bar
                OutlinedTextField(
                    value = query.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Yemek, içecek veya malzeme ara (örn. badem, peynir, mantı)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("food_search_input")
                )

                Spacer(Modifier.height(8.dp))

                // Active Meal selector
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealType.entries.forEach { m ->
                        FilterChip(
                            selected = activeMeal == m,
                            onClick = { activeMeal = m },
                            label = { Text(m.label) }
                        )
                    }
                }

                // Multi-cultural cuisine selector
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StaticCatalogs.cuisines.forEach { c ->
                        FilterChip(
                            selected = query.cuisine == c.key,
                            onClick = { onCuisineChange(c.key) },
                            label = { Text("${c.flagEmoji} ${c.label}") }
                        )
                    }
                }

                // Quick food-category selector (matches food category in Room SQLite)
                val quickCategories = remember {
                    listOf(
                        "Tümü" to "",
                        "Kahvaltılık" to "kahvaltı",
                        "Çorba" to "çorba",
                        "Ana Yemek" to "ana yemek",
                        "Salata" to "salata",
                        "Meyve" to "meyve",
                        "Sebze" to "sebze",
                        "Kuruyemiş" to "kuruyemiş",
                        "Süt & Peynir" to "peynir",
                        "Bakliyat" to "bakliyat",
                        "Atıştırmalık" to "atıştırmalık",
                        "Sos & Yağ" to "sos",
                        "Şarküteri" to "şarküteri",
                        "Takviye" to "takviye",
                        "Ekmek" to "ekmek",
                        "Tatlı" to "tatlı",
                        "Sokak" to "sokak",
                        "İçecek" to "içecek"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = query.onlyCustom,
                        onClick = { onOnlyCustomChange(!query.onlyCustom) },
                        label = { Text("Özel Besinlerim") },
                        modifier = Modifier.testTag("category_chip_custom")
                    )
                    quickCategories.forEach { (label, keyword) ->
                        val isSelected = !query.onlyCustom && if (keyword.isEmpty()) {
                            query.query.isBlank()
                        } else {
                            query.query.trim().equals(keyword, ignoreCase = true)
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (query.onlyCustom) onOnlyCustomChange(false)
                                onQueryChange(keyword)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("category_chip_${if (keyword.isEmpty()) "all" else keyword}")
                        )
                    }
                }

                // Calorie & Cycle phase filter row
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalorieFilter.entries.forEach { f ->
                        FilterChip(
                            selected = query.filter == f,
                            onClick = { onFilterChange(f) },
                            label = { Text(f.label) }
                        )
                    }
                    FilterChip(
                        selected = query.cyclePhase != "ALL",
                        onClick = {
                            onCyclePhaseChange(if (query.cyclePhase == "ALL") CyclePhase.MENSTRUAL.key else "ALL")
                        },
                        label = { Text(if (query.cyclePhase == "ALL") "Döngüye Göre" else "Döngü Filtreli") }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.id }) { food ->
                    FoodRowCard(food = food, onClick = { selectedFood = food })
                }
                if (results.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Sonuç bulunamadı", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Arama kelimesini değiştirin veya sağ üstteki + butonuyla kendi yemeğinizi ekleyin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }

    selectedFood?.let { item ->
        FoodPortionSheet(
            item = item,
            initialMeal = activeMeal,
            onDismiss = { selectedFood = null },
            onLog = { meal, portion -> onLogFood(item, meal, portion) },
            onLogCustomValues = { meal, desc, cal, p, c, f, fib, portion ->
                onLogFoodCustomValues(item, meal, desc, cal, p, c, f, fib, portion)
            },
            onEditCustomFood = { editingCustomFood = it },
            onDeleteCustomFood = onDeleteCustomFood
        )
    }

    if (showAddCustom) {
        CustomFoodEditorSheet(
            initialMeal = activeMeal,
            defaultLogToToday = true,
            onDismiss = { showAddCustom = false },
            onSave = onAddCustomFood,
            onEstimateNutrition = onEstimateNutrition
        )
    }

    editingCustomFood?.let { existing ->
        CustomFoodEditorSheet(
            existingFood = existing,
            initialMeal = activeMeal,
            defaultLogToToday = false,
            onDismiss = { editingCustomFood = null },
            onSave = { form ->
                val norm = HealthCalculators.normalizeTurkishSearch("${form.name} ${form.cuisine} ${form.category}")
                onUpdateCustomFood(
                    existing.copy(
                        name = form.name,
                        nameNormalized = norm,
                        cuisine = form.cuisine,
                        category = form.category,
                        servingLabel = form.servingLabel,
                        servingGrams = form.grams,
                        calories = form.calories,
                        protein = form.protein,
                        carbs = form.carbs,
                        fat = form.fat,
                        fiber = form.fiber,
                        cyclePhase = form.cyclePhase,
                        isCustom = true
                    )
                )
            },
            onDelete = onDeleteCustomFood,
            onEstimateNutrition = onEstimateNutrition
        )
    }
}

@Composable
fun FoodRowCard(
    food: FoodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = CyclePhase.fromKey(food.cyclePhase)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (food.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                "Özel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        food.cuisine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("·", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        phase.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = phaseColor(phase)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    food.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${food.servingGrams} g · P ${food.protein}g · K ${food.carbs}g · Y ${food.fat}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${food.calories}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

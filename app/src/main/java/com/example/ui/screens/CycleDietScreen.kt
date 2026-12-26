package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CycleRecipe
import com.example.data.model.FoodItem
import com.example.data.model.StaticCatalogs
import com.example.domain.CyclePhase
import com.example.domain.MealType
import com.example.ui.components.CycleWheelChart
import com.example.ui.components.FoodPortionSheet
import com.example.ui.components.HormoneEnergyMechanismCard
import com.example.ui.components.RecipeDetailSheet
import com.example.ui.components.formatNumberTr
import com.example.ui.components.phaseColor
import com.example.ui.viewmodel.CycleFoodQueryParams
import com.example.ui.viewmodel.DengeUiState

@Composable
fun CycleDietScreen(
    state: DengeUiState,
    cycleFoodQuery: CycleFoodQueryParams,
    cycleFoods: List<FoodItem>,
    cycleFoodMatchCount: Int,
    onUpdateCycleDay: (Int) -> Unit,
    onUpdateCycleLength: (Int) -> Unit,
    onCycleFoodPhaseChange: (String) -> Unit,
    onCycleFoodCuisineChange: (String) -> Unit,
    onCycleFoodSearchChange: (String) -> Unit,
    onLogRecipe: (CycleRecipe, MealType) -> Unit,
    onLogFoodItem: (FoodItem, MealType, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPhase by remember(cycleFoodQuery.phaseFilter) {
        mutableStateOf(CyclePhase.fromKey(cycleFoodQuery.phaseFilter))
    }
    var inspectedHormoneDay by remember(state.cycleSettings.currentDay, state.cycleSettings.cycleLength) {
        mutableIntStateOf(state.cycleSettings.currentDay.coerceIn(1, state.cycleSettings.cycleLength.coerceIn(21, 38)))
    }
    var contentTab by remember { mutableIntStateOf(0) } // 0 = Tarifler, 1 = Besin Seçenekleri
    var openedRecipe by remember { mutableStateOf<CycleRecipe?>(null) }
    var openedFood by remember { mutableStateOf<FoodItem?>(null) }

    val activeColor = phaseColor(selectedPhase)
    val bannerRes = when (selectedPhase) {
        CyclePhase.MENSTRUAL, CyclePhase.LUTEAL -> R.drawable.img_cycle_menstrual
        CyclePhase.FOLLICULAR, CyclePhase.OVULATION -> R.drawable.img_cycle_follicular
    }
    val bannerPreview = if (LocalInspectionMode.current) painterResource(bannerRes) else null

    val phaseRecipes = remember(selectedPhase) {
        StaticCatalogs.cycleRecipes.filter { it.phase == selectedPhase }
    }
    val totalPhaseFoodOptionCount = state.phaseFoodCounts[selectedPhase.key] ?: 0
    val totalCycleDbCount = state.phaseFoodCounts.values.sum().takeIf { it > 0 } ?: state.totalFoodCount

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Âdet Döngüsü Diyeti", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Toplam ${formatNumberTr(totalCycleDbCount)} çevrimdışı besin ve ${StaticCatalogs.cycleRecipes.size} tarif döngü fazlarına göre sınıflandırıldı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Interactive Cycle Wheel Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CycleWheelChart(
                            currentDay = state.cycleSettings.currentDay,
                            cycleLength = state.cycleSettings.cycleLength,
                            activePhase = state.activePhase
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onUpdateCycleDay(state.cycleSettings.currentDay - 1) },
                                modifier = Modifier.testTag("cycle_day_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Önceki gün")
                            }
                            Text(
                                "Döngü Günü: ${state.cycleSettings.currentDay}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { onUpdateCycleDay(state.cycleSettings.currentDay + 1) },
                                modifier = Modifier.testTag("cycle_day_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Sonraki gün")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(26, 28, 30, 32).forEach { len ->
                                FilterChip(
                                    selected = state.cycleSettings.cycleLength == len,
                                    onClick = { onUpdateCycleLength(len) },
                                    label = { Text("$len gün") }
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Hormone & Energy Cycle Mechanism Card
            item {
                HormoneEnergyMechanismCard(
                    activeCycleDay = state.cycleSettings.currentDay,
                    cycleLength = state.cycleSettings.cycleLength,
                    inspectedDay = inspectedHormoneDay,
                    onInspectDay = { d -> inspectedHormoneDay = d },
                    onSetActiveDay = { d ->
                        inspectedHormoneDay = d
                        onUpdateCycleDay(d)
                    }
                )
            }

            // Per-Phase Food Option Count Matrix (Explicitly Requested!)
            item {
                Text("Fazlara Göre Yemek Seçenek Sayısı", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyclePhaseCountTile(
                            phase = CyclePhase.MENSTRUAL,
                            foodCount = state.phaseFoodCounts[CyclePhase.MENSTRUAL.key] ?: 0,
                            recipeCount = StaticCatalogs.cycleRecipes.count { it.phase == CyclePhase.MENSTRUAL },
                            selected = selectedPhase == CyclePhase.MENSTRUAL,
                            onClick = {
                                selectedPhase = CyclePhase.MENSTRUAL
                                onCycleFoodPhaseChange(CyclePhase.MENSTRUAL.key)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CyclePhaseCountTile(
                            phase = CyclePhase.FOLLICULAR,
                            foodCount = state.phaseFoodCounts[CyclePhase.FOLLICULAR.key] ?: 0,
                            recipeCount = StaticCatalogs.cycleRecipes.count { it.phase == CyclePhase.FOLLICULAR },
                            selected = selectedPhase == CyclePhase.FOLLICULAR,
                            onClick = {
                                selectedPhase = CyclePhase.FOLLICULAR
                                onCycleFoodPhaseChange(CyclePhase.FOLLICULAR.key)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyclePhaseCountTile(
                            phase = CyclePhase.OVULATION,
                            foodCount = state.phaseFoodCounts[CyclePhase.OVULATION.key] ?: 0,
                            recipeCount = StaticCatalogs.cycleRecipes.count { it.phase == CyclePhase.OVULATION },
                            selected = selectedPhase == CyclePhase.OVULATION,
                            onClick = {
                                selectedPhase = CyclePhase.OVULATION
                                onCycleFoodPhaseChange(CyclePhase.OVULATION.key)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CyclePhaseCountTile(
                            phase = CyclePhase.LUTEAL,
                            foodCount = state.phaseFoodCounts[CyclePhase.LUTEAL.key] ?: 0,
                            recipeCount = StaticCatalogs.cycleRecipes.count { it.phase == CyclePhase.LUTEAL },
                            selected = selectedPhase == CyclePhase.LUTEAL,
                            onClick = {
                                selectedPhase = CyclePhase.LUTEAL
                                onCycleFoodPhaseChange(CyclePhase.LUTEAL.key)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Photorealistic Phase Banner & Hormone Nutrition Guidance
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 2.2f)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        ) {
                            AsyncImage(
                                model = bannerRes,
                                contentDescription = "${selectedPhase.label} beslenme görseli",
                                placeholder = bannerPreview,
                                error = bannerPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                    )
                                )
                            )
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                                Text(
                                    "${selectedPhase.label} • ${selectedPhase.dayRange}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    "${formatNumberTr(totalPhaseFoodOptionCount)} yemek seçeneği · ${phaseRecipes.size} özel tarif",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(selectedPhase.hormoneSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(selectedPhase.nutritionFocus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedPhase.keyNutrients.forEach { n ->
                                    Surface(shape = RoundedCornerShape(50), color = activeColor.copy(alpha = 0.14f)) {
                                        Text(
                                            n,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = activeColor,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "Önerilen Egzersiz: ${selectedPhase.exerciseTip}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Segmented Switch: Curated Recipes vs 2,500+ Compatible Offline Foods
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = contentTab == 0,
                        onClick = { contentTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text("Tarifler (${phaseRecipes.size})")
                    }
                    SegmentedButton(
                        selected = contentTab == 1,
                        onClick = { contentTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { Icon(Icons.Rounded.RestaurantMenu, null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text("Besinler (${formatNumberTr(totalPhaseFoodOptionCount)})")
                    }
                }
            }

            if (contentTab == 0) {
                items(phaseRecipes, key = { it.id }) { recipe ->
                    RecipeCard(recipe = recipe, onClick = { openedRecipe = recipe })
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cycleFoodQuery.query,
                            onValueChange = onCycleFoodSearchChange,
                            placeholder = { Text("${selectedPhase.label} besinlerinde ara...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            trailingIcon = {
                                if (cycleFoodQuery.query.isNotEmpty()) {
                                    IconButton(onClick = { onCycleFoodSearchChange("") }) {
                                        Icon(Icons.Rounded.Clear, "Temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StaticCatalogs.cuisines.forEach { c ->
                                FilterChip(
                                    selected = cycleFoodQuery.cuisine == c.key,
                                    onClick = { onCycleFoodCuisineChange(c.key) },
                                    label = { Text("${c.flagEmoji} ${c.label}") }
                                )
                            }
                        }
                        Text(
                            "Gösterilen eşleşme: ${formatNumberTr(cycleFoodMatchCount)} yemek seçeneği (çevrimdışı)",
                            style = MaterialTheme.typography.labelMedium,
                            color = activeColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(cycleFoods, key = { "cf_${it.id}" }) { item ->
                    FoodRowCard(food = item, onClick = { openedFood = item })
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    openedRecipe?.let { recipe ->
        RecipeDetailSheet(
            recipe = recipe,
            onDismiss = { openedRecipe = null },
            onLogRecipe = { meal -> onLogRecipe(recipe, meal) }
        )
    }

    openedFood?.let { food ->
        FoodPortionSheet(
            item = food,
            initialMeal = MealType.LUNCH,
            onDismiss = { openedFood = null },
            onLog = { meal, portion -> onLogFoodItem(food, meal, portion) }
        )
    }
}

@Composable
private fun CyclePhaseCountTile(
    phase: CyclePhase,
    foodCount: Int,
    recipeCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val col = phaseColor(phase)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) col.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) col else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(phase.label, style = MaterialTheme.typography.titleSmall, color = col, fontWeight = FontWeight.Bold)
            Text(phase.dayRange, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(
                "${formatNumberTr(foodCount)} yemek",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "$recipeCount özel tarif",
                style = MaterialTheme.typography.labelSmall,
                color = col
            )
        }
    }
}

@Composable
private fun RecipeCard(recipe: CycleRecipe, onClick: () -> Unit) {
    val col = phaseColor(recipe.phase)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(shape = RoundedCornerShape(8.dp), color = col.copy(alpha = 0.14f)) {
                    Text(
                        recipe.benefitTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = col,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text("${recipe.prepMinutes} dk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(recipe.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                recipe.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${recipe.cuisine} • ${recipe.mealTag}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    "${recipe.calories} kcal · P ${recipe.protein.toInt()}g · K ${recipe.carbs.toInt()}g · Y ${recipe.fat.toInt()}g",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

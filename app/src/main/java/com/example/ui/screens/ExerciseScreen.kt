package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ExerciseDefinition
import com.example.data.model.StaticCatalogs
import com.example.domain.HealthCalculators
import com.example.ui.components.ExerciseLogSheet
import com.example.ui.components.WeeklyBurnBarChart
import com.example.ui.components.buildWeeklyBurnSeries
import com.example.ui.viewmodel.DengeUiState

@Composable
fun ExerciseScreen(
    state: DengeUiState,
    onLogExercise: (ExerciseDefinition, Int, String, Double) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("Tümü") }
    var selectedDef by remember { mutableStateOf<ExerciseDefinition?>(null) }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "Tümü") StaticCatalogs.exercises
        else StaticCatalogs.exercises.filter { it.category == selectedCategory }
    }
    val weeklySeries = remember(state.weeklyBurns) { buildWeeklyBurnSeries(state.weeklyBurns) }
    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_fitness_banner) else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photorealistic Fitness Studio Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8.5f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_fitness_banner,
                        contentDescription = "Aydınlık evde pilates ve yoga köşesi",
                        placeholder = bannerPreview,
                        error = bannerPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Black.copy(0.08f), Color.Black.copy(0.68f)))
                        )
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                        Text("Hareket & Kalori Yakımı", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text(
                            "Bugün ${state.caloriesBurned} kcal yakıldı · ${state.activeExerciseMinutes} dk aktif süre",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }

            // 7-Day Calorie Burn Chart
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Haftalık Yakılan Kalori", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        WeeklyBurnBarChart(dailyValues = weeklySeries)
                    }
                }
            }

            // Today's Logged Workouts
            if (state.todayExerciseLogs.isNotEmpty()) {
                item {
                    Text("Bugünün Kayıtları", style = MaterialTheme.typography.headlineMedium)
                }
                items(state.todayExerciseLogs, key = { "log_${it.id}" }) { log ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.exerciseName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${log.durationMinutes} dk · ${log.intensityLabel} · MET ${HealthCalculators.formatDecimal(log.met)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "-${log.caloriesBurned} kcal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDeleteExercise(log.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Egzersizi sil")
                            }
                        }
                    }
                }
            }

            // Catalog Header & Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Egzersiz Kataloğu (${filtered.size})", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${HealthCalculators.formatDecimal(state.profile.weightKg)} kg kilonuza göre 30 dk tahmini yakım hesaplandı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StaticCatalogs.exerciseCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { ex ->
                val est30 = HealthCalculators.calculateExerciseBurn(ex.met, state.profile.weightKg, 30)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { selectedDef = ex }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                            Text(ex.name, style = MaterialTheme.typography.titleSmall)
                            Text(ex.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "$est30 kcal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text("30 dk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { selectedDef = ex }) {
                            Icon(Icons.Rounded.Add, contentDescription = "${ex.name} ekle", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    selectedDef?.let { def ->
        ExerciseLogSheet(
            definition = def,
            userWeightKg = state.profile.weightKg,
            onDismiss = { selectedDef = null },
            onSave = { min, label, mult -> onLogExercise(def, min, label, mult) }
        )
    }
}

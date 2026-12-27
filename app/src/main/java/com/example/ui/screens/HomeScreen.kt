package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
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
import com.example.data.model.FoodLogEntry
import com.example.data.model.StaticCatalogs
import com.example.data.model.UserProfile
import com.example.domain.ActivityLevel
import com.example.domain.Gender
import com.example.domain.GoalMode
import com.example.domain.HealthCalculators
import com.example.domain.HormoneEnergyModel
import com.example.domain.MealType
import com.example.domain.MetabolismParams
import com.example.domain.MetabolismSimulationModel
import com.example.domain.NutritionEstimate
import com.example.ui.components.CalorieGaugeRing
import com.example.ui.components.CustomFoodEditorSheet
import com.example.ui.components.CustomFoodFormData
import com.example.ui.components.EditFoodLogSheet
import com.example.ui.components.MacroBar
import com.example.ui.components.formatNumberTr
import com.example.ui.components.phaseColor
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.HydrationBlue
import com.example.ui.theme.HydrationContainer
import com.example.ui.theme.ProteinColor
import com.example.ui.viewmodel.DengeUiState

@Composable
fun HomeScreen(
    state: DengeUiState,
    onAddWater: (Int) -> Unit,
    onUpdateProfile: (UserProfile) -> Unit,
    onDeleteFoodLog: (Long) -> Unit,
    onDeleteExerciseLog: (Long) -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onOpenMetabolismSim: () -> Unit = {},
    onOpenKrebsCycle: () -> Unit = onOpenMetabolismSim,
    onOpenWeightEstimator: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onAddCustomFood: (CustomFoodFormData) -> Unit = {},
    onUpdateFoodLog: (FoodLogEntry) -> Unit = {},
    onEstimateNutrition: (suspend (String) -> NutritionEstimate?)? = null,
    modifier: Modifier = Modifier
) {
    var showCustomFoodSheet by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<FoodLogEntry?>(null) }

    val remaining = state.metrics.targetCalories + state.caloriesBurned - state.caloriesIn
    val activityLabel = runCatching { ActivityLevel.valueOf(state.profile.activityLevel).label }.getOrDefault("Orta Aktif")
    val goalLabel = runCatching { GoalMode.valueOf(state.profile.goalMode).label }.getOrDefault("Dengeli Kilo Ver")
    val phaseColor = phaseColor(state.activePhase)
    val activePhaseFoodCount = state.phaseFoodCounts[state.activePhase.key] ?: 0
    val activePhaseRecipeCount = StaticCatalogs.cycleRecipes.count { it.phase == state.activePhase }
    val todayHormone = remember(state.cycleSettings.currentDay, state.cycleSettings.cycleLength) {
        HormoneEnergyModel.calculateDay(state.cycleSettings.currentDay, state.cycleSettings.cycleLength)
    }
    val simPreview = remember(state.profile, state.metrics, state.caloriesBurned) {
        val g = runCatching { Gender.valueOf(state.profile.gender) }.getOrDefault(Gender.FEMALE)
        val a = runCatching { ActivityLevel.valueOf(state.profile.activityLevel) }.getOrDefault(ActivityLevel.MODERATE)
        MetabolismSimulationModel.simulate(
            MetabolismParams(
                startWeightKg = state.profile.weightKg,
                targetWeightKg = state.profile.targetWeightKg,
                heightCm = state.profile.heightCm,
                age = state.profile.age,
                gender = g,
                activityLevel = a,
                dailyIntakeKcal = state.metrics.targetCalories,
                dailyExerciseKcal = if (state.caloriesBurned > 0) state.caloriesBurned else 250,
                dailyWaterLiters = state.metrics.dailyWaterMl / 1000.0,
                sleepHours = 7.5,
                proteinRatioPct = 26,
                includeCycleThermogenesis = g == Gender.FEMALE,
                durationWeeks = 12
            )
        )
    }

    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_wellness) else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photorealistic Editorial Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8.5f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_wellness,
                        contentDescription = "Sağlıklı Akdeniz kahvaltı sofrası",
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.08f),
                                        Color.Black.copy(alpha = 0.62f)
                                    )
                                )
                            )
                    )
                    val profileName = state.profile.name.trim()
                    val showInitial = profileName.isNotEmpty() && !profileName.equals("Kullanıcı", ignoreCase = true)
                    Surface(
                        onClick = onOpenProfile,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .testTag("home_open_profile_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (showInitial) {
                                    Text(
                                        text = profileName.first().uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Profili aç",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Profil",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudOff, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (state.totalFoodCount > 0) "${formatNumberTr(state.totalFoodCount)} besin hazır" else "Çevrimdışı yükleniyor...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)
                    ) {
                        val userName = state.profile.name.trim()
                        val dateText = HealthCalculators.displayDateTurkish().replaceFirstChar { it.uppercase() }
                        Text(
                            text = if (userName.isNotEmpty() && !userName.equals("Kullanıcı", ignoreCase = true)) {
                                "Merhaba, $userName • $dateText"
                            } else {
                                dateText
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Bugünün Dengesi",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                    }
                }
            }

            // Daily Calorie Ring + Macros Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Günlük Kalori Özeti", style = MaterialTheme.typography.titleLarge)
                            FilledTonalButton(
                                onClick = onOpenProfile,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("open_calculator_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = "Kişisel bilgileri düzenle",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Bilgilerim")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CalorieGaugeRing(
                                remaining = remaining,
                                target = state.metrics.targetCalories,
                                consumed = state.caloriesIn,
                                burned = state.caloriesBurned
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f).padding(start = 8.dp)
                            ) {
                                MiniSummaryRow("Hedef", "${state.metrics.targetCalories} kcal", MaterialTheme.colorScheme.onSurface)
                                MiniSummaryRow("Alınan", "${state.caloriesIn} kcal", MaterialTheme.colorScheme.primary)
                                MiniSummaryRow("Yakılan", "+${state.caloriesBurned} kcal", MaterialTheme.colorScheme.secondary)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MacroBar("Protein", state.proteinIn, state.metrics.proteinTargetG, ProteinColor, Modifier.weight(1f))
                            MacroBar("Karb", state.carbsIn, state.metrics.carbsTargetG, CarbsColor, Modifier.weight(1f))
                            MacroBar("Yağ", state.fatIn, state.metrics.fatTargetG, FatColor, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Water Tracker Card
            item {
                val waterPct by animateFloatAsState(
                    targetValue = (state.todayWaterMl.toFloat() / state.metrics.dailyWaterMl.coerceAtLeast(1)).coerceIn(0f, 1f),
                    animationSpec = spring(dampingRatio = 0.8f),
                    label = "water"
                )
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(40.dp).background(HydrationContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = HydrationBlue)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Su Tüketimi", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${state.todayWaterMl} / ${state.metrics.dailyWaterMl} ml",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HydrationBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                "${(waterPct * 100).toInt()}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = HydrationBlue
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            drawRoundRect(color = HydrationContainer, cornerRadius = CornerRadius(14f, 14f))
                            if (waterPct > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(HydrationBlue, Color(0xFF4CA3B4))),
                                    size = Size(size.width * waterPct, size.height),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onAddWater(-250) },
                                modifier = Modifier.testTag("water_minus_button")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "250 ml çıkar")
                            }
                            FilledTonalButton(
                                onClick = { onAddWater(250) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("water_add_250")
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("250 ml")
                            }
                            FilledTonalButton(
                                onClick = { onAddWater(500) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("water_add_500")
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("500 ml")
                            }
                        }
                    }
                }
            }

            // Profile Metrics + Cycle Quick Action Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        onClick = onOpenProfile,
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Profil & Kalori", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${HealthCalculators.formatDecimal(state.profile.weightKg)} kg • ${state.profile.heightCm.toInt()} cm",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${state.profile.age} yaş • $activityLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "$goalLabel • VKİ ${state.metrics.bmi}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Card(
                        onClick = { onNavigateToTab(3) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = phaseColor.copy(alpha = 0.14f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Döngü Günü ${state.cycleSettings.currentDay}", style = MaterialTheme.typography.labelMedium, color = phaseColor)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                state.activePhase.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = phaseColor
                            )
                            Text(
                                "${formatNumberTr(activePhaseFoodCount)} yemek • $activePhaseRecipeCount tarif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Önerileri gör", style = MaterialTheme.typography.labelSmall, color = phaseColor, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(14.dp), tint = phaseColor)
                            }
                        }
                    }
                }
            }

            // Today's Hormone & Energy Quick Strip
            item {
                Card(
                    onClick = { onNavigateToTab(3) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Bugünkü Enerji & Hormon Dengesi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Enerji %${todayHormone.energyPct} · ${todayHormone.energyLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MacroBar("Enerji", todayHormone.energyPct.toFloat(), 100, Color(0xFFC46447), Modifier.weight(1f))
                            MacroBar("Östrojen", todayHormone.estrogenPct.toFloat(), 100, Color(0xFF2F7A65), Modifier.weight(1f))
                            MacroBar("Progesteron", todayHormone.progesteronePct.toFloat(), 100, Color(0xFF7B5EA7), Modifier.weight(1f))
                        }
                        Text(
                            "Öneri: ${todayHormone.workoutIntensity} · Döngü grafiğini açmak için dokunun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Metabolism Simulation Preview Card
            item {
                Card(
                    onClick = onOpenMetabolismSim,
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)),
                    modifier = Modifier.testTag("open_metabolism_sim_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "Metabolizma Simülasyonu",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "12 hf tahmin: ${HealthCalculators.formatDecimal(state.profile.weightKg)} → ${HealthCalculators.formatDecimal(simPreview.finalWeightKg)} kg",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Canlı 24s anatomi • Krebs döngüsü • Glikojen & Keton",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            MetabolismPreviewSparkline(
                                points = simPreview.points,
                                modifier = Modifier.width(86.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenKrebsCycle,
                                modifier = Modifier.weight(1f).testTag("home_open_krebs_button")
                            ) {
                                Text("Krebs Döngüsü")
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenWeightEstimator,
                                modifier = Modifier.weight(1f).testTag("home_open_weight_estimator_button")
                            ) {
                                Text("Tahmini Kilo")
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickNavPill(
                        label = "Silüet Ölçüm",
                        color = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigateToTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavPill(
                        label = "Yemek Ekle",
                        color = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigateToTab(2) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavPill(
                        label = "Egzersiz Gir",
                        color = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigateToTab(4) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Today's Logged Meals
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bugünün Öğünleri", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { showCustomFoodSheet = true },
                        modifier = Modifier.testTag("home_add_custom_food_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Özel Besin")
                    }
                    TextButton(onClick = { onNavigateToTab(2) }) {
                        Text("Liste")
                    }
                }
            }

            if (state.todayFoodLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Restaurant, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Henüz öğün eklenmedi", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (state.totalFoodCount > 0) {
                                        "${formatNumberTr(state.totalFoodCount)} çevrimdışı besin arasından seçim yapın."
                                    } else {
                                        "17.000+ çevrimdışı besin arasından seçim yapın."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(state.todayFoodLogs, key = { "food_${it.id}" }) { log ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingLog = log }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${MealType.fromKey(log.mealType).label} • ${log.cuisine}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    log.foodName.substringBefore(" —"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "${log.servingDescription} · P ${log.protein.toInt()}g · K ${log.carbs.toInt()}g · Y ${log.fat.toInt()}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${log.calories} kcal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { editingLog = log },
                                modifier = Modifier.testTag("edit_food_log_button_${log.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Öğün değerlerini düzenle", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteFoodLog(log.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Öğünü sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Today's Exercises
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bugünün Egzersizleri", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onNavigateToTab(4) }) { Text("Ekle") }
                }
            }

            if (state.todayExerciseLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FitnessCenter, null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Henüz egzersiz kaydedilmedi", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Yaktığınız kalorileri görmek için aktivite ekleyin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(state.todayExerciseLogs, key = { "ex_${it.id}" }) { ex ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.exerciseName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${ex.durationMinutes} dk · ${ex.intensityLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "-${ex.caloriesBurned} kcal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDeleteExerciseLog(ex.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Egzersizi sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCustomFoodSheet) {
        CustomFoodEditorSheet(
            initialMeal = MealType.LUNCH,
            defaultLogToToday = true,
            onDismiss = { showCustomFoodSheet = false },
            onSave = onAddCustomFood,
            onEstimateNutrition = onEstimateNutrition
        )
    }

    editingLog?.let { logEntry ->
        EditFoodLogSheet(
            entry = logEntry,
            onDismiss = { editingLog = null },
            onSave = onUpdateFoodLog,
            onDelete = onDeleteFoodLog,
            onEstimateNutrition = onEstimateNutrition
        )
    }
}

@Composable
private fun MiniSummaryRow(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun QuickNavPill(label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.SemiBold)
        }
    }
}

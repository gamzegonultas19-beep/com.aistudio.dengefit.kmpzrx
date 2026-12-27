package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.CycleDietScreen
import com.example.ui.screens.EstimatedWeightScreen
import com.example.ui.screens.ExerciseScreen
import com.example.ui.screens.FoodDatabaseScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MetabolismSimulationScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SilhouetteScreen
import com.example.ui.viewmodel.DengeViewModel

data class DengeTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val dengeTabs = listOf(
    DengeTab("Özet", Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    DengeTab("Silüet", Icons.Rounded.AccessibilityNew, Icons.Outlined.AccessibilityNew, "tab_silhouette"),
    DengeTab("Yemek", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant, "tab_food"),
    DengeTab("Döngü", Icons.Rounded.Spa, Icons.Outlined.Spa, "tab_cycle"),
    DengeTab("Egzersiz", Icons.Rounded.DirectionsRun, Icons.Outlined.DirectionsRun, "tab_exercise")
)

@Composable
fun DengeApp(viewModel: DengeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val foodQuery by viewModel.foodQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val matchingCount by viewModel.matchingFoodCount.collectAsStateWithLifecycle()
    val cycleFoodQuery by viewModel.cycleFoodQuery.collectAsStateWithLifecycle()
    val cycleFoods by viewModel.cycleFoods.collectAsStateWithLifecycle()
    val cycleFoodMatchCount by viewModel.cycleFoodMatchCount.collectAsStateWithLifecycle()
    val bodyDraft by viewModel.bodyDraft.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showMetabolismSim by rememberSaveable { mutableIntStateOf(0) } // 0=closed, 1=live/weekly, 2=krebs
    var showProfileScreen by rememberSaveable { mutableIntStateOf(0) } // 0=closed, 1=open
    var showWeightEstimator by rememberSaveable { mutableIntStateOf(0) } // 0=closed, 1=open
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && showMetabolismSim == 0 && showProfileScreen == 0 && showWeightEstimator == 0) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        dengeTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && showMetabolismSim == 0 && showProfileScreen == 0 && showWeightEstimator == 0) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(1f))
                        dengeTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (showProfileScreen == 1) {
                        ProfileScreen(
                            state = state,
                            onBack = { showProfileScreen = 0 },
                            onSaveProfile = { p -> viewModel.updateProfile(p, notify = true) },
                            onOpenTab = { tab ->
                                showProfileScreen = 0
                                selectedTab = tab
                            },
                            onOpenMetabolismSim = {
                                showProfileScreen = 0
                                showMetabolismSim = 1
                            },
                            onOpenKrebsCycle = {
                                showProfileScreen = 0
                                showMetabolismSim = 2
                            },
                            onOpenWeightEstimator = {
                                showProfileScreen = 0
                                showWeightEstimator = 1
                            }
                        )
                    } else if (showWeightEstimator == 1) {
                        EstimatedWeightScreen(
                            state = state,
                            onBack = { showWeightEstimator = 0 },
                            onSaveProfile = { p -> viewModel.updateProfile(p, notify = true) }
                        )
                    } else if (showMetabolismSim > 0) {
                        MetabolismSimulationScreen(
                            state = state,
                            onBack = { showMetabolismSim = 0 },
                            onApplyWaterGoalMl = { ml -> viewModel.updateWaterGoalOverride(ml) },
                            initialSimMode = if (showMetabolismSim == 2) 2 else 0
                        )
                    } else when (selectedTab) {
                        0 -> HomeScreen(
                            state = state,
                            onAddWater = viewModel::addWater,
                            onUpdateProfile = viewModel::updateProfile,
                            onDeleteFoodLog = viewModel::deleteFoodLog,
                            onDeleteExerciseLog = viewModel::deleteExercise,
                            onNavigateToTab = { selectedTab = it },
                            onOpenMetabolismSim = { showMetabolismSim = 1 },
                            onOpenKrebsCycle = { showMetabolismSim = 2 },
                            onOpenWeightEstimator = { showWeightEstimator = 1 },
                            onOpenProfile = { showProfileScreen = 1 },
                            onEstimateNutrition = viewModel::estimateNutrition,
                            onAddCustomFood = { form ->
                                viewModel.addCustomFood(
                                    name = form.name,
                                    cuisine = form.cuisine,
                                    category = form.category,
                                    servingLabel = form.servingLabel,
                                    grams = form.grams,
                                    calories = form.calories,
                                    protein = form.protein,
                                    carbs = form.carbs,
                                    fat = form.fat,
                                    fiber = form.fiber,
                                    cyclePhase = form.cyclePhase,
                                    logToMeal = form.logToMeal
                                )
                            },
                            onUpdateFoodLog = viewModel::updateFoodLogEntry
                        )
                        1 -> SilhouetteScreen(
                            state = state,
                            draft = bodyDraft,
                            onUpdateDraft = viewModel::updateBodyDraft,
                            onSaveSnapshot = viewModel::saveBodyMeasurementSnapshot,
                            onDeleteSnapshot = viewModel::deleteMeasurement,
                            onUpdateProfile = { p -> viewModel.updateProfile(p, notify = false) }
                        )
                        2 -> FoodDatabaseScreen(
                            totalFoodCount = state.totalFoodCount,
                            matchingCount = matchingCount,
                            query = foodQuery,
                            results = searchResults,
                            onQueryChange = viewModel::updateFoodQueryText,
                            onCuisineChange = viewModel::updateFoodCuisine,
                            onFilterChange = viewModel::updateFoodFilter,
                            onCyclePhaseChange = viewModel::updateFoodCyclePhase,
                            onOnlyCustomChange = viewModel::updateFoodOnlyCustom,
                            onLogFood = viewModel::logFoodItem,
                            onLogFoodCustomValues = viewModel::logFoodWithCustomValues,
                            onAddCustomFood = { form ->
                                viewModel.addCustomFood(
                                    name = form.name,
                                    cuisine = form.cuisine,
                                    category = form.category,
                                    servingLabel = form.servingLabel,
                                    grams = form.grams,
                                    calories = form.calories,
                                    protein = form.protein,
                                    carbs = form.carbs,
                                    fat = form.fat,
                                    fiber = form.fiber,
                                    cyclePhase = form.cyclePhase,
                                    logToMeal = form.logToMeal
                                )
                            },
                            onUpdateCustomFood = viewModel::updateCustomFood,
                            onDeleteCustomFood = viewModel::deleteCustomFood,
                            onEstimateNutrition = viewModel::estimateNutrition
                        )
                        3 -> CycleDietScreen(
                            state = state,
                            cycleFoodQuery = cycleFoodQuery,
                            cycleFoods = cycleFoods,
                            cycleFoodMatchCount = cycleFoodMatchCount,
                            onUpdateCycleDay = viewModel::updateCycleDay,
                            onUpdateCycleLength = viewModel::updateCycleLength,
                            onCycleFoodPhaseChange = viewModel::updateCycleFoodPhase,
                            onCycleFoodCuisineChange = viewModel::updateCycleFoodCuisine,
                            onCycleFoodSearchChange = viewModel::updateCycleFoodSearch,
                            onLogRecipe = viewModel::logRecipe,
                            onLogFoodItem = viewModel::logFoodItem
                        )
                        4 -> ExerciseScreen(
                            state = state,
                            onLogExercise = viewModel::logExercise,
                            onDeleteExercise = viewModel::deleteExercise
                        )
                    }
                }
            }
        }
    }
}

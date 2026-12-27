package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BodyMeasurementSnapshot
import com.example.data.model.CycleRecipe
import com.example.data.model.CycleSettings
import com.example.data.model.DailyBurnSum
import com.example.data.model.ExerciseDefinition
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodItem
import com.example.data.model.FoodLogEntry
import com.example.data.model.UserProfile
import com.example.data.repository.CalorieFilter
import com.example.data.repository.DengeRepository
import com.example.domain.ActivityLevel
import com.example.domain.BodyAnalysis
import com.example.domain.CalorieMetrics
import com.example.domain.CyclePhase
import com.example.domain.Gender
import com.example.domain.GoalMode
import com.example.domain.HealthCalculators
import com.example.domain.MealType
import com.example.domain.NutritionEstimate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BodyDraft(
    val chestCm: Double = 92.0,
    val waistCm: Double = 70.0,
    val hipCm: Double = 98.0,
    val thighCm: Double = 56.0,
    val armCm: Double = 28.5,
    val inseamCm: Double = 78.0
)

data class FoodQueryParams(
    val query: String = "",
    val cuisine: String = "Tümü",
    val cyclePhase: String = "ALL",
    val filter: CalorieFilter = CalorieFilter.ALL,
    val onlyCustom: Boolean = false
)

data class CycleFoodQueryParams(
    val query: String = "",
    val cuisine: String = "Tümü",
    val phaseFilter: String = "FOLLICULAR"
)

data class DengeUiState(
    val isDbReady: Boolean = false,
    val totalFoodCount: Int = 0,
    val customFoodCount: Int = 0,
    val profile: UserProfile = UserProfile(),
    val cycleSettings: CycleSettings = CycleSettings(),
    val activePhase: CyclePhase = CyclePhase.FOLLICULAR,
    val metrics: CalorieMetrics = HealthCalculators.calculateCalories(
        weightKg = 64.0,
        heightCm = 166.0,
        age = 28,
        gender = Gender.FEMALE,
        activityLevel = ActivityLevel.MODERATE,
        goalMode = GoalMode.LOSE,
        cyclePhase = CyclePhase.FOLLICULAR
    ),
    val todayKey: String = HealthCalculators.todayKey(),
    val todayFoodLogs: List<FoodLogEntry> = emptyList(),
    val todayWaterMl: Int = 0,
    val todayExerciseLogs: List<ExerciseLogEntry> = emptyList(),
    val weeklyBurns: List<DailyBurnSum> = emptyList(),
    val phaseFoodCounts: Map<String, Int> = emptyMap(),
    val measurements: List<BodyMeasurementSnapshot> = emptyList(),
    val caloriesIn: Int = 0,
    val caloriesBurned: Int = 0,
    val proteinIn: Float = 0f,
    val carbsIn: Float = 0f,
    val fatIn: Float = 0f,
    val fiberIn: Float = 0f,
    val activeExerciseMinutes: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class DengeViewModel(private val repository: DengeRepository) : ViewModel() {

    private val todayKey = HealthCalculators.todayKey()
    private val last7Days = (6 downTo 0).map { HealthCalculators.dayKeyOffset(-it) }

    private val _isDbReady = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Food DB search state
    private val _foodQuery = MutableStateFlow(FoodQueryParams())
    val foodQuery: StateFlow<FoodQueryParams> = _foodQuery.asStateFlow()

    val searchResults: StateFlow<List<FoodItem>> = _foodQuery
        .flatMapLatest { p ->
            repository.searchFoods(p.query, p.cuisine, p.cyclePhase, p.filter, p.onlyCustom, limit = 100)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val matchingFoodCount: StateFlow<Int> = _foodQuery
        .flatMapLatest { p ->
            repository.countMatchingFoods(p.query, p.cuisine, p.cyclePhase, p.filter, p.onlyCustom)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Cycle screen embedded food database explorer
    private val _cycleFoodQuery = MutableStateFlow(CycleFoodQueryParams())
    val cycleFoodQuery: StateFlow<CycleFoodQueryParams> = _cycleFoodQuery.asStateFlow()

    val cycleFoods: StateFlow<List<FoodItem>> = _cycleFoodQuery
        .flatMapLatest { p ->
            repository.searchFoods(p.query, p.cuisine, p.phaseFilter, CalorieFilter.ALL, limit = 60)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cycleFoodMatchCount: StateFlow<Int> = _cycleFoodQuery
        .flatMapLatest { p ->
            repository.countMatchingFoods(p.query, p.cuisine, p.phaseFilter, CalorieFilter.ALL)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Live body measurement draft for real-time realistic figure sculpting
    private val _bodyDraft = MutableStateFlow(BodyDraft())
    val bodyDraft: StateFlow<BodyDraft> = _bodyDraft.asStateFlow()
    private var draftInitializedFromDb = false

    val uiState: StateFlow<DengeUiState> = combine(
        combine(
            _isDbReady,
            repository.totalFoodCount,
            repository.customFoodCount,
            repository.profile,
            repository.cycleSettings
        ) { ready, count, customCount, profile, cycle ->
            Tuple5(ready, count, customCount, profile ?: UserProfile(), cycle ?: CycleSettings())
        },
        combine(
            repository.phaseFoodCounts,
            repository.observeFoodLogs(todayKey),
            repository.observeWater(todayKey),
            repository.observeExercises(todayKey),
            repository.observeWeeklyBurns(last7Days)
        ) { phaseCounts, logs, water, exercises, burns ->
            Tuple5(phaseCounts, logs, water?.amountMl ?: 0, exercises, burns)
        },
        repository.measurements
    ) { top, bottom, measurements ->
        val (ready, totalCount, customCount, profile, cycle) = top
        val (phaseCounts, foodLogs, waterMl, exerciseLogs, weeklyBurns) = bottom

        if (!draftInitializedFromDb && measurements.isNotEmpty()) {
            val latest = measurements.first()
            _bodyDraft.value = BodyDraft(
                chestCm = latest.chestCm,
                waistCm = latest.waistCm,
                hipCm = latest.hipCm,
                thighCm = latest.thighCm,
                armCm = latest.armCm,
                inseamCm = latest.inseamCm
            )
            draftInitializedFromDb = true
        }

        val gender = runCatching { Gender.valueOf(profile.gender) }.getOrDefault(Gender.FEMALE)
        val activity = runCatching { ActivityLevel.valueOf(profile.activityLevel) }.getOrDefault(ActivityLevel.MODERATE)
        val goal = runCatching { GoalMode.valueOf(profile.goalMode) }.getOrDefault(GoalMode.LOSE)
        val phase = HealthCalculators.resolveCyclePhase(cycle.currentDay, cycle.cycleLength)

        val metrics = HealthCalculators.calculateCalories(
            weightKg = profile.weightKg,
            heightCm = profile.heightCm,
            age = profile.age,
            gender = gender,
            activityLevel = activity,
            goalMode = goal,
            cyclePhase = if (gender == Gender.FEMALE && cycle.trackingEnabled) phase else null
        ).let { m ->
            if (profile.manualWaterOverrideMl >= 1000) {
                m.copy(dailyWaterMl = profile.manualWaterOverrideMl)
            } else m
        }

        val phaseMap = phaseCounts.associate { it.cyclePhase to it.count }

        DengeUiState(
            isDbReady = ready,
            totalFoodCount = totalCount,
            customFoodCount = customCount,
            profile = profile,
            cycleSettings = cycle,
            activePhase = phase,
            metrics = metrics,
            todayKey = todayKey,
            todayFoodLogs = foodLogs,
            todayWaterMl = waterMl,
            todayExerciseLogs = exerciseLogs,
            weeklyBurns = weeklyBurns,
            phaseFoodCounts = phaseMap,
            measurements = measurements,
            caloriesIn = foodLogs.sumOf { it.calories },
            caloriesBurned = exerciseLogs.sumOf { it.caloriesBurned },
            proteinIn = foodLogs.sumOf { it.protein.toDouble() }.toFloat(),
            carbsIn = foodLogs.sumOf { it.carbs.toDouble() }.toFloat(),
            fatIn = foodLogs.sumOf { it.fat.toDouble() }.toFloat(),
            fiberIn = foodLogs.sumOf { it.fiber.toDouble() }.toFloat(),
            activeExerciseMinutes = exerciseLogs.sumOf { it.durationMinutes }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DengeUiState())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isDbReady.value = true
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- Profile & Water ---
    fun updateProfile(profile: UserProfile, notify: Boolean = true) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            if (notify) {
                _snackbarMessage.value = "Profil ve günlük kalori hedefi güncellendi"
            }
        }
    }

    fun addWater(deltaMl: Int) {
        viewModelScope.launch {
            val next = (uiState.value.todayWaterMl + deltaMl).coerceIn(0, 8000)
            repository.setWaterMl(todayKey, next)
        }
    }

    fun updateWaterGoalOverride(waterMl: Int) {
        viewModelScope.launch {
            val safeMl = waterMl.coerceIn(1000, 4500)
            repository.saveProfile(uiState.value.profile.copy(manualWaterOverrideMl = safeMl))
            _snackbarMessage.value = "Günlük su hedefiniz ${HealthCalculators.formatDecimal(safeMl / 1000.0)} L olarak güncellendi"
        }
    }

    // --- Food DB Search & Logging ---
    fun updateFoodQueryText(query: String) {
        _foodQuery.value = _foodQuery.value.copy(query = query)
    }

    fun updateFoodCuisine(cuisine: String) {
        _foodQuery.value = _foodQuery.value.copy(cuisine = cuisine)
    }

    fun updateFoodFilter(filter: CalorieFilter) {
        _foodQuery.value = _foodQuery.value.copy(filter = filter)
    }

    fun updateFoodCyclePhase(phaseKey: String) {
        _foodQuery.value = _foodQuery.value.copy(cyclePhase = phaseKey)
    }

    fun updateFoodOnlyCustom(onlyCustom: Boolean) {
        _foodQuery.value = _foodQuery.value.copy(onlyCustom = onlyCustom)
    }

    fun logFoodItem(item: FoodItem, mealType: MealType, portionMultiplier: Float) {
        viewModelScope.launch {
            val grams = (item.servingGrams * portionMultiplier).toInt().coerceAtLeast(1)
            val entry = FoodLogEntry(
                dateKey = todayKey,
                mealType = mealType.key,
                foodName = item.name,
                cuisine = item.cuisine,
                servingDescription = "${HealthCalculators.formatDecimal(portionMultiplier.toDouble())}x (${grams} g)",
                portionMultiplier = portionMultiplier,
                calories = (item.calories * portionMultiplier).toInt().coerceAtLeast(1),
                protein = item.protein * portionMultiplier,
                carbs = item.carbs * portionMultiplier,
                fat = item.fat * portionMultiplier,
                fiber = item.fiber * portionMultiplier
            )
            repository.logFood(entry)
            _snackbarMessage.value = "${item.name.substringBefore(" —")} ${mealType.label.lowercase()} öğününe eklendi"
        }
    }

    fun logRecipe(recipe: CycleRecipe, mealType: MealType) {
        viewModelScope.launch {
            repository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealType = mealType.key,
                    foodName = recipe.title,
                    cuisine = recipe.cuisine,
                    servingDescription = "1 tarif porsiyonu",
                    portionMultiplier = 1f,
                    calories = recipe.calories,
                    protein = recipe.protein,
                    carbs = recipe.carbs,
                    fat = recipe.fat,
                    fiber = recipe.fiber
                )
            )
            _snackbarMessage.value = "${recipe.title} eklendi (${recipe.calories} kcal)"
        }
    }

    fun logFoodWithCustomValues(
        item: FoodItem,
        mealType: MealType,
        servingDescription: String,
        calories: Int,
        protein: Float,
        carbs: Float,
        fat: Float,
        fiber: Float,
        portionMultiplier: Float = 1f
    ) {
        viewModelScope.launch {
            val safeCal = calories.coerceAtLeast(0)
            repository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealType = mealType.key,
                    foodName = item.name,
                    cuisine = item.cuisine,
                    servingDescription = servingDescription.ifBlank { item.servingLabel },
                    portionMultiplier = portionMultiplier,
                    calories = safeCal,
                    protein = protein.coerceAtLeast(0f),
                    carbs = carbs.coerceAtLeast(0f),
                    fat = fat.coerceAtLeast(0f),
                    fiber = fiber.coerceAtLeast(0f)
                )
            )
            _snackbarMessage.value = "${item.name.substringBefore(" —")} ${mealType.label.lowercase()} öğününe eklendi ($safeCal kcal)"
        }
    }

    fun updateFoodLogEntry(entry: FoodLogEntry) {
        viewModelScope.launch {
            repository.logFood(
                entry.copy(
                    foodName = entry.foodName.trim().ifBlank { "Özel Besin" },
                    calories = entry.calories.coerceAtLeast(0),
                    protein = entry.protein.coerceAtLeast(0f),
                    carbs = entry.carbs.coerceAtLeast(0f),
                    fat = entry.fat.coerceAtLeast(0f),
                    fiber = entry.fiber.coerceAtLeast(0f)
                )
            )
            _snackbarMessage.value = "Öğün değerleri güncellendi (${entry.calories} kcal)"
        }
    }

    fun deleteFoodLog(id: Long) {
        viewModelScope.launch {
            repository.deleteFoodLog(id)
        }
    }

    fun addCustomFood(
        name: String,
        cuisine: String,
        category: String,
        servingLabel: String,
        grams: Int,
        calories: Int,
        protein: Float,
        carbs: Float,
        fat: Float,
        fiber: Float,
        cyclePhase: String,
        logToMeal: MealType? = null
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val safeGrams = grams.coerceAtLeast(1)
        val safeCalories = calories.coerceAtLeast(0)
        val safeServing = servingLabel.ifBlank { "1 porsiyon ($safeGrams g)" }
        viewModelScope.launch {
            val saved = repository.addCustomFood(
                name = trimmed,
                cuisine = cuisine,
                category = category,
                servingLabel = safeServing,
                servingGrams = safeGrams,
                calories = safeCalories,
                protein = protein,
                carbs = carbs,
                fat = fat,
                fiber = fiber,
                cyclePhase = cyclePhase
            )
            if (logToMeal != null) {
                repository.logFood(
                    FoodLogEntry(
                        dateKey = todayKey,
                        mealType = logToMeal.key,
                        foodName = saved.name,
                        cuisine = saved.cuisine,
                        servingDescription = saved.servingLabel,
                        portionMultiplier = 1f,
                        calories = saved.calories,
                        protein = saved.protein,
                        carbs = saved.carbs,
                        fat = saved.fat,
                        fiber = saved.fiber
                    )
                )
                _snackbarMessage.value = "\"$trimmed\" kaydedildi ve ${logToMeal.label.lowercase()} öğününe eklendi"
            } else {
                _snackbarMessage.value = "\"$trimmed\" çevrimdışı veritabanına eklendi"
            }
        }
    }

    fun updateCustomFood(item: FoodItem) {
        if (item.name.isBlank()) return
        viewModelScope.launch {
            repository.updateCustomFood(item)
            _snackbarMessage.value = "\"${item.name.trim()}\" güncellendi"
        }
    }

    fun deleteCustomFood(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomFood(id)
            _snackbarMessage.value = "Özel besin silindi"
        }
    }

    suspend fun estimateNutrition(rawText: String): NutritionEstimate? =
        repository.estimateNutrition(rawText)

    // --- Cycle Settings & Embedded Food Browser ---
    fun updateCycleDay(newDay: Int) {
        val current = uiState.value.cycleSettings
        val safeDay = ((newDay - 1).mod(current.cycleLength.coerceIn(21, 38))) + 1
        val newPhase = HealthCalculators.resolveCyclePhase(safeDay, current.cycleLength)
        _cycleFoodQuery.value = _cycleFoodQuery.value.copy(phaseFilter = newPhase.key)
        viewModelScope.launch {
            repository.saveCycleSettings(
                current.copy(currentDay = safeDay, lastUpdatedDate = todayKey)
            )
        }
    }

    fun updateCycleLength(length: Int) {
        val safeLen = length.coerceIn(21, 38)
        val current = uiState.value.cycleSettings
        val safeDay = current.currentDay.coerceIn(1, safeLen)
        viewModelScope.launch {
            repository.saveCycleSettings(current.copy(cycleLength = safeLen, currentDay = safeDay))
        }
    }

    fun updateCycleFoodPhase(phaseKey: String) {
        _cycleFoodQuery.value = _cycleFoodQuery.value.copy(phaseFilter = phaseKey)
    }

    fun updateCycleFoodCuisine(cuisine: String) {
        _cycleFoodQuery.value = _cycleFoodQuery.value.copy(cuisine = cuisine)
    }

    fun updateCycleFoodSearch(query: String) {
        _cycleFoodQuery.value = _cycleFoodQuery.value.copy(query = query)
    }

    // --- Body Measurements & Realistic Figure ---
    fun updateBodyDraft(transform: (BodyDraft) -> BodyDraft) {
        _bodyDraft.value = transform(_bodyDraft.value)
    }

    fun saveBodyMeasurementSnapshot(label: String) {
        val draft = _bodyDraft.value
        val profile = uiState.value.profile
        val gender = runCatching { Gender.valueOf(profile.gender) }.getOrDefault(Gender.FEMALE)
        val analysis: BodyAnalysis = HealthCalculators.analyzeBody(
            chestCm = draft.chestCm,
            waistCm = draft.waistCm,
            hipCm = draft.hipCm,
            heightCm = profile.heightCm,
            gender = gender
        )
        viewModelScope.launch {
            repository.saveMeasurement(
                BodyMeasurementSnapshot(
                    dateKey = todayKey,
                    label = label.ifBlank { "Ölçüm Kaydı" },
                    chestCm = draft.chestCm,
                    waistCm = draft.waistCm,
                    hipCm = draft.hipCm,
                    thighCm = draft.thighCm,
                    armCm = draft.armCm,
                    inseamCm = draft.inseamCm,
                    weightKg = profile.weightKg,
                    bodyShape = analysis.bodyShape
                )
            )
            _snackbarMessage.value = "Vücut ölçümleri kaydedildi (${analysis.bodyShape})"
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            repository.deleteMeasurement(id)
        }
    }

    // --- Exercise Tracking ---
    fun logExercise(
        definition: ExerciseDefinition,
        durationMinutes: Int,
        intensityLabel: String,
        intensityMultiplier: Double
    ) {
        val weight = uiState.value.profile.weightKg
        val effectiveMet = definition.met * intensityMultiplier
        val burned = HealthCalculators.calculateExerciseBurn(effectiveMet, weight, durationMinutes)
        viewModelScope.launch {
            repository.logExercise(
                ExerciseLogEntry(
                    dateKey = todayKey,
                    exerciseName = definition.name,
                    category = definition.category,
                    durationMinutes = durationMinutes,
                    met = effectiveMet,
                    intensityLabel = intensityLabel,
                    caloriesBurned = burned
                )
            )
            _snackbarMessage.value = "${definition.name}: $burned kcal yakıldı!"
        }
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch {
            repository.deleteExercise(id)
        }
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    class Factory(private val repository: DengeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DengeViewModel(repository) as T
        }
    }
}

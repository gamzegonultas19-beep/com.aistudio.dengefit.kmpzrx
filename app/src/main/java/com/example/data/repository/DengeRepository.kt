package com.example.data.repository

import com.example.data.db.DengeDatabase
import com.example.data.db.FoodDatabaseSeeder
import com.example.data.model.BodyMeasurementSnapshot
import com.example.data.model.CycleSettings
import com.example.data.model.DailyBurnSum
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodItem
import com.example.data.model.FoodLogEntry
import com.example.data.model.PhaseFoodCount
import com.example.data.model.UserProfile
import com.example.data.model.WaterLogEntry
import com.example.domain.HealthCalculators
import com.example.domain.NutritionEstimate
import com.example.domain.NutritionEstimator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

enum class CalorieFilter(val label: String, val minCal: Int, val maxCal: Int, val minProtein: Float) {
    ALL("Tümü", -1, -1, -1f),
    LOW("Hafif (<200)", -1, 199, -1f),
    MEDIUM("Orta (200-450)", 200, 450, -1f),
    HIGH("Yüksek (>450)", 451, -1, -1f),
    PROTEIN("Yüksek Protein", -1, -1, 18f)
}

class DengeRepository(private val database: DengeDatabase) {
    private val dao = database.dengeDao()

    val profile: Flow<UserProfile?> = dao.observeProfile()
    val cycleSettings: Flow<CycleSettings?> = dao.observeCycleSettings()
    val totalFoodCount: Flow<Int> = dao.observeFoodCount()
    val customFoodCount: Flow<Int> = dao.observeCustomFoodCount()
    val phaseFoodCounts: Flow<List<PhaseFoodCount>> = dao.observePhaseFoodCounts()
    val measurements: Flow<List<BodyMeasurementSnapshot>> = dao.observeMeasurements()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        // Seed initial 10,500+ offline food catalog inside a single fast SQLite transaction
        FoodDatabaseSeeder.seedIfEmpty(database.openHelper.writableDatabase)

        if (dao.getProfileCount() == 0) {
            dao.saveProfile(
                UserProfile(
                    id = 1,
                    name = "Kullanıcı",
                    gender = "FEMALE",
                    age = 28,
                    heightCm = 166.0,
                    weightKg = 64.0,
                    targetWeightKg = 58.0,
                    activityLevel = "MODERATE",
                    goalMode = "LOSE"
                )
            )
        }
        if (dao.getCycleSettingsCount() == 0) {
            dao.saveCycleSettings(
                CycleSettings(
                    id = 1,
                    currentDay = 9,
                    cycleLength = 28,
                    periodDuration = 5,
                    trackingEnabled = true,
                    lastUpdatedDate = HealthCalculators.todayKey()
                )
            )
        }
        if (dao.getMeasurementCount() == 0) {
            // Seed a realistic baseline measurement so the realistic figure renders immediately
            dao.insertMeasurement(
                BodyMeasurementSnapshot(
                    dateKey = HealthCalculators.dayKeyOffset(-21),
                    label = "Başlangıç Kaydı",
                    chestCm = 94.0,
                    waistCm = 74.0,
                    hipCm = 101.0,
                    thighCm = 58.0,
                    armCm = 30.0,
                    inseamCm = 78.0,
                    weightKg = 66.2,
                    bodyShape = "Kum Saati",
                    timestamp = System.currentTimeMillis() - 21 * 86_400_000L
                )
            )
            dao.insertMeasurement(
                BodyMeasurementSnapshot(
                    dateKey = HealthCalculators.todayKey(),
                    label = "Güncel Ölçüm",
                    chestCm = 92.0,
                    waistCm = 70.0,
                    hipCm = 98.0,
                    thighCm = 56.0,
                    armCm = 28.5,
                    inseamCm = 78.0,
                    weightKg = 64.0,
                    bodyShape = "Kum Saati",
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun searchFoods(
        query: String,
        cuisine: String,
        cyclePhase: String,
        filter: CalorieFilter,
        onlyCustom: Boolean = false,
        limit: Int = 80
    ): Flow<List<FoodItem>> {
        val norm = HealthCalculators.normalizeTurkishSearch(query)
        return dao.searchFoods(
            queryNorm = norm,
            cuisine = cuisine,
            cyclePhase = cyclePhase,
            minCal = filter.minCal,
            maxCal = filter.maxCal,
            minProtein = filter.minProtein,
            onlyCustom = if (onlyCustom) 1 else 0,
            limit = limit
        )
    }

    fun countMatchingFoods(
        query: String,
        cuisine: String,
        cyclePhase: String,
        filter: CalorieFilter,
        onlyCustom: Boolean = false
    ): Flow<Int> {
        val norm = HealthCalculators.normalizeTurkishSearch(query)
        return dao.countMatchingFoods(
            queryNorm = norm,
            cuisine = cuisine,
            cyclePhase = cyclePhase,
            minCal = filter.minCal,
            maxCal = filter.maxCal,
            minProtein = filter.minProtein,
            onlyCustom = if (onlyCustom) 1 else 0
        )
    }

    suspend fun addCustomFood(
        name: String,
        cuisine: String,
        category: String,
        servingLabel: String,
        servingGrams: Int,
        calories: Int,
        protein: Float,
        carbs: Float,
        fat: Float,
        fiber: Float,
        cyclePhase: String
    ): FoodItem {
        val trimmedName = name.trim()
        val norm = HealthCalculators.normalizeTurkishSearch("$trimmedName $cuisine $category")
        val item = FoodItem(
            name = trimmedName,
            nameNormalized = norm,
            cuisine = cuisine,
            category = category,
            servingLabel = servingLabel.ifBlank { "1 porsiyon ($servingGrams g)" },
            servingGrams = servingGrams.coerceAtLeast(1),
            calories = calories.coerceAtLeast(0),
            protein = protein.coerceAtLeast(0f),
            carbs = carbs.coerceAtLeast(0f),
            fat = fat.coerceAtLeast(0f),
            fiber = fiber.coerceAtLeast(0f),
            cyclePhase = cyclePhase,
            isCustom = true
        )
        val id = dao.insertFood(item)
        return item.copy(id = id)
    }

    suspend fun updateCustomFood(item: FoodItem) {
        val trimmedName = item.name.trim()
        val norm = HealthCalculators.normalizeTurkishSearch("$trimmedName ${item.cuisine} ${item.category}")
        dao.insertFood(
            item.copy(
                name = trimmedName,
                nameNormalized = norm,
                servingGrams = item.servingGrams.coerceAtLeast(1),
                calories = item.calories.coerceAtLeast(0),
                protein = item.protein.coerceAtLeast(0f),
                carbs = item.carbs.coerceAtLeast(0f),
                fat = item.fat.coerceAtLeast(0f),
                fiber = item.fiber.coerceAtLeast(0f),
                isCustom = true
            )
        )
    }

    suspend fun deleteCustomFood(id: Long) {
        dao.deleteCustomFood(id)
    }

    suspend fun estimateNutrition(rawText: String): NutritionEstimate? = withContext(Dispatchers.IO) {
        NutritionEstimator.estimate(rawText) { q, limit ->
            dao.findFoodsForEstimate(q, limit)
        }
    }

    fun observeFoodLogs(dateKey: String): Flow<List<FoodLogEntry>> =
        dao.observeFoodLogsForDate(dateKey)

    suspend fun logFood(entry: FoodLogEntry) {
        dao.insertFoodLog(entry)
    }

    suspend fun deleteFoodLog(id: Long) {
        dao.deleteFoodLog(id)
    }

    fun observeWater(dateKey: String): Flow<WaterLogEntry?> = dao.observeWaterForDate(dateKey)

    suspend fun setWaterMl(dateKey: String, amountMl: Int) {
        dao.saveWaterForDate(WaterLogEntry(dateKey = dateKey, amountMl = amountMl.coerceIn(0, 8000)))
    }

    suspend fun saveProfile(profile: UserProfile) {
        dao.saveProfile(profile)
    }

    suspend fun saveCycleSettings(settings: CycleSettings) {
        dao.saveCycleSettings(settings)
    }

    suspend fun saveMeasurement(snapshot: BodyMeasurementSnapshot) {
        dao.insertMeasurement(snapshot)
    }

    suspend fun deleteMeasurement(id: Long) {
        dao.deleteMeasurement(id)
    }

    fun observeExercises(dateKey: String): Flow<List<ExerciseLogEntry>> =
        dao.observeExercisesForDate(dateKey)

    fun observeWeeklyBurns(dateKeys: List<String>): Flow<List<DailyBurnSum>> =
        dao.observeWeeklyBurns(dateKeys)

    suspend fun logExercise(entry: ExerciseLogEntry) {
        dao.insertExerciseLog(entry)
    }

    suspend fun deleteExercise(id: Long) {
        dao.deleteExerciseLog(id)
    }
}

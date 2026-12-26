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
            limit = limit
        )
    }

    fun countMatchingFoods(
        query: String,
        cuisine: String,
        cyclePhase: String,
        filter: CalorieFilter
    ): Flow<Int> {
        val norm = HealthCalculators.normalizeTurkishSearch(query)
        return dao.countMatchingFoods(
            queryNorm = norm,
            cuisine = cuisine,
            cyclePhase = cyclePhase,
            minCal = filter.minCal,
            maxCal = filter.maxCal,
            minProtein = filter.minProtein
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
    ) {
        val norm = HealthCalculators.normalizeTurkishSearch("$name $cuisine $category")
        dao.insertFood(
            FoodItem(
                name = name.trim(),
                nameNormalized = norm,
                cuisine = cuisine,
                category = category,
                servingLabel = servingLabel.ifBlank { "1 porsiyon ($servingGrams g)" },
                servingGrams = servingGrams.coerceAtLeast(5),
                calories = calories.coerceAtLeast(1),
                protein = protein.coerceAtLeast(0f),
                carbs = carbs.coerceAtLeast(0f),
                fat = fat.coerceAtLeast(0f),
                fiber = fiber.coerceAtLeast(0f),
                cyclePhase = cyclePhase,
                isCustom = true
            )
        )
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

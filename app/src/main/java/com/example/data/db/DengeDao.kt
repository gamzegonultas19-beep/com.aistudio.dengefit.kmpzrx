package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.BodyMeasurementSnapshot
import com.example.data.model.CycleSettings
import com.example.data.model.DailyBurnSum
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodItem
import com.example.data.model.FoodLogEntry
import com.example.data.model.PhaseFoodCount
import com.example.data.model.UserProfile
import com.example.data.model.WaterLogEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface DengeDao {
    // --- User Profile ---
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: UserProfile)

    @Query("SELECT COUNT(*) FROM user_profile")
    suspend fun getProfileCount(): Int

    // --- Cycle Settings ---
    @Query("SELECT * FROM cycle_settings WHERE id = 1")
    fun observeCycleSettings(): Flow<CycleSettings?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCycleSettings(settings: CycleSettings)

    @Query("SELECT COUNT(*) FROM cycle_settings")
    suspend fun getCycleSettingsCount(): Int

    // --- Offline 10,000+ Food Catalog ---
    @Query("SELECT COUNT(*) FROM foods")
    fun observeFoodCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun getFoodCount(): Int

    @Query("SELECT cyclePhase, COUNT(*) as count FROM foods GROUP BY cyclePhase")
    fun observePhaseFoodCounts(): Flow<List<PhaseFoodCount>>

    @Query(
        """
        SELECT * FROM foods
        WHERE (:cuisine = 'Tümü' OR cuisine = :cuisine)
          AND (:cyclePhase = 'ALL' OR cyclePhase = :cyclePhase)
          AND (:minCal = -1 OR calories >= :minCal)
          AND (:maxCal = -1 OR calories <= :maxCal)
          AND (:minProtein = -1 OR protein >= :minProtein)
          AND (:onlyCustom = 0 OR isCustom = 1)
          AND (:queryNorm = '' OR nameNormalized LIKE '%' || :queryNorm || '%' OR LOWER(cuisine) LIKE '%' || :queryNorm || '%' OR LOWER(category) LIKE '%' || :queryNorm || '%')
        ORDER BY isCustom DESC,
                 CASE WHEN :queryNorm != '' AND nameNormalized LIKE :queryNorm || '%' THEN 0 ELSE 1 END,
                 name ASC
        LIMIT :limit
        """
    )
    fun searchFoods(
        queryNorm: String,
        cuisine: String,
        cyclePhase: String,
        minCal: Int,
        maxCal: Int,
        minProtein: Float,
        onlyCustom: Int = 0,
        limit: Int = 80
    ): Flow<List<FoodItem>>

    @Query(
        """
        SELECT COUNT(*) FROM foods
        WHERE (:cuisine = 'Tümü' OR cuisine = :cuisine)
          AND (:cyclePhase = 'ALL' OR cyclePhase = :cyclePhase)
          AND (:minCal = -1 OR calories >= :minCal)
          AND (:maxCal = -1 OR calories <= :maxCal)
          AND (:minProtein = -1 OR protein >= :minProtein)
          AND (:onlyCustom = 0 OR isCustom = 1)
          AND (:queryNorm = '' OR nameNormalized LIKE '%' || :queryNorm || '%' OR LOWER(cuisine) LIKE '%' || :queryNorm || '%' OR LOWER(category) LIKE '%' || :queryNorm || '%')
        """
    )
    fun countMatchingFoods(
        queryNorm: String,
        cuisine: String,
        cyclePhase: String,
        minCal: Int,
        maxCal: Int,
        minProtein: Float,
        onlyCustom: Int = 0
    ): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFood(item: FoodItem): Long

    @Query("SELECT COUNT(*) FROM foods WHERE isCustom = 1")
    fun observeCustomFoodCount(): Flow<Int>

    @Query(
        """
        SELECT * FROM foods
        WHERE nameNormalized LIKE '%' || :queryNorm || '%'
           OR LOWER(category) LIKE '%' || :queryNorm || '%'
        ORDER BY isCustom DESC,
                 CASE WHEN nameNormalized LIKE :queryNorm || '%' THEN 0 ELSE 1 END,
                 CASE
                   WHEN name LIKE '%Standart%' OR name LIKE '%Klasik%' OR name LIKE '%Orta Boy%' THEN 0
                   WHEN name LIKE '%2 Avuç%' OR name LIKE '%2 Porsiyon%' OR name LIKE '%Çift%' OR name LIKE '%100 g%' OR name LIKE '%150 g%' OR name LIKE '%200 g%' THEN 2
                   ELSE 1
                 END,
                 LENGTH(name) ASC
        LIMIT :limit
        """
    )
    suspend fun findFoodsForEstimate(queryNorm: String, limit: Int = 12): List<FoodItem>

    @Query("DELETE FROM foods WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomFood(id: Long)

    // --- Food Diary ---
    @Query("SELECT * FROM food_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeFoodLogsForDate(dateKey: String): Flow<List<FoodLogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLog(entry: FoodLogEntry): Long

    @Query("DELETE FROM food_logs WHERE id = :id")
    suspend fun deleteFoodLog(id: Long)

    // --- Water Intake ---
    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey")
    fun observeWaterForDate(dateKey: String): Flow<WaterLogEntry?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWaterForDate(entry: WaterLogEntry)

    // --- Body Measurements ---
    @Query("SELECT * FROM body_measurements ORDER BY timestamp DESC")
    fun observeMeasurements(): Flow<List<BodyMeasurementSnapshot>>

    @Query("SELECT COUNT(*) FROM body_measurements")
    suspend fun getMeasurementCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(snapshot: BodyMeasurementSnapshot): Long

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: Long)

    // --- Exercise Logs ---
    @Query("SELECT * FROM exercise_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeExercisesForDate(dateKey: String): Flow<List<ExerciseLogEntry>>

    @Query(
        """
        SELECT dateKey, SUM(caloriesBurned) as totalBurned
        FROM exercise_logs
        WHERE dateKey IN (:dateKeys)
        GROUP BY dateKey
        """
    )
    fun observeWeeklyBurns(dateKeys: List<String>): Flow<List<DailyBurnSum>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseLog(entry: ExerciseLogEntry): Long

    @Query("DELETE FROM exercise_logs WHERE id = :id")
    suspend fun deleteExerciseLog(id: Long)
}

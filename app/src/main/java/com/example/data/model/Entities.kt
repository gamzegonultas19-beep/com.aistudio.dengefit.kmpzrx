package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "Gamze",
    val gender: String = "FEMALE",
    val age: Int = 28,
    val heightCm: Double = 166.0,
    val weightKg: Double = 64.0,
    val targetWeightKg: Double = 58.0,
    val activityLevel: String = "MODERATE",
    val goalMode: String = "LOSE",
    val manualWaterOverrideMl: Int = 0
)

@Entity(
    tableName = "foods",
    indices = [
        Index(value = ["nameNormalized"]),
        Index(value = ["cuisine"]),
        Index(value = ["cyclePhase"]),
        Index(value = ["calories"]),
        Index(value = ["category"])
    ]
)
data class FoodItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameNormalized: String,
    val cuisine: String,
    val category: String,
    val servingLabel: String,
    val servingGrams: Int,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val cyclePhase: String,
    val isCustom: Boolean = false
)

@Entity(tableName = "food_logs", indices = [Index(value = ["dateKey"])])
data class FoodLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val mealType: String,
    val foodName: String,
    val cuisine: String,
    val servingDescription: String,
    val portionMultiplier: Float,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_logs", indices = [Index(value = ["dateKey"])])
data class WaterLogEntry(
    @PrimaryKey val dateKey: String,
    val amountMl: Int = 0
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val label: String,
    val chestCm: Double,
    val waistCm: Double,
    val hipCm: Double,
    val thighCm: Double,
    val armCm: Double,
    val inseamCm: Double,
    val weightKg: Double,
    val bodyShape: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "exercise_logs", indices = [Index(value = ["dateKey"])])
data class ExerciseLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val exerciseName: String,
    val category: String,
    val durationMinutes: Int,
    val met: Double,
    val intensityLabel: String,
    val caloriesBurned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cycle_settings")
data class CycleSettings(
    @PrimaryKey val id: Int = 1,
    val currentDay: Int = 9,
    val cycleLength: Int = 28,
    val periodDuration: Int = 5,
    val trackingEnabled: Boolean = true,
    val lastUpdatedDate: String = ""
)

data class PhaseFoodCount(
    val cyclePhase: String,
    val count: Int
)

data class DailyBurnSum(
    val dateKey: String,
    val totalBurned: Int
)

package com.example.domain

import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodLogEntry
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

data class SimMealEvent(
    val name: String,
    val minuteOfDay: Int,
    val carbsG: Float,
    val proteinG: Float,
    val fatG: Float,
    val fiberG: Float,
    val calories: Int,
    val isPreMealTest: Boolean = false
)

data class PreMealScenario(
    val id: String,
    val name: String,
    val cuisine: String,
    val calories: Int,
    val carbsG: Float,
    val proteinG: Float,
    val fatG: Float,
    val fiberG: Float,
    val alternativeName: String,
    val alternativeSavedMin: Int
)

data class MetabolismTimePoint(
    val minuteOfDay: Int,
    val timeLabel: String,
    val glucoseMgDl: Float,
    val insulinUiu: Float,
    val ketonesMmol: Float,
    val fatBurnPct: Int,
    val liverGlycogenPct: Int,
    val muscleGlycogenPct: Int,
    val digestionLoadPct: Int,
    val ghrelinPct: Int,
    val leptinPct: Int,
    val cortisolPct: Int,
    val melatoninPct: Int,
    val atpGlucosePct: Int,
    val atpFatPct: Int,
    val atpKetonePct: Int,
    val kcalPerHour: Int,
    val stateLabel: String
)

data class HourlyMetabolismTimeline(
    val points: List<MetabolismTimePoint>,
    val baselinePoints: List<MetabolismTimePoint>,
    val activeMeals: List<SimMealEvent>,
    val fatBurnHoursTotal: Double,
    val glucosePeakMgDl: Int,
    val preMealPauseMinutes: Int,
    val preMealGlucoseSpike: Int,
    val fastingWindowHours: Double,
    val peakKetonesMmol: Float
)

/**
 * Hour-by-hour (15-min resolution, 96 steps) dynamic internal metabolism simulator.
 * Models post-meal digestion, blood glucose & insulin excursions, liver/muscle glycogen
 * depletion & replenishment, fat-burning pause windows, ketone production, Krebs ATP
 * fuel mix, and circadian/appetite hormones (ghrelin, leptin, cortisol, melatonin).
 */
object HourlyMetabolismEngine {

    val preMealScenarios = listOf(
        PreMealScenario(
            id = "pm_simit",
            name = "Simit & Şekerli Çay",
            cuisine = "Türk",
            calories = 340, carbsG = 62f, proteinG = 9f, fatG = 5f, fiberG = 3f,
            alternativeName = "2 Haşlanmış Yumurta & Tam Tahıl Dilim",
            alternativeSavedMin = 105
        ),
        PreMealScenario(
            id = "pm_tavuk",
            name = "Izgara Tavuk & Salata",
            cuisine = "Akdeniz",
            calories = 350, carbsG = 12f, proteinG = 40f, fatG = 14f, fiberG = 6f,
            alternativeName = "Zaten çok dengeli — yağ yakımı hızlı döner!",
            alternativeSavedMin = 0
        ),
        PreMealScenario(
            id = "pm_baklava",
            name = "2 Dilim Baklava",
            cuisine = "Türk",
            calories = 390, carbsG = 46f, proteinG = 6f, fatG = 22f, fiberG = 2f,
            alternativeName = "Hurmalı Bitter Kakao & Badem Kasesi",
            alternativeSavedMin = 95
        ),
        PreMealScenario(
            id = "pm_somon",
            name = "Somon Kinoa Bowl",
            cuisine = "Akdeniz",
            calories = 465, carbsG = 36f, proteinG = 34f, fatG = 20f, fiberG = 8f,
            alternativeName = "Kinoa yerine avokado + yeşillik ile daha düşük insülin",
            alternativeSavedMin = 40
        ),
        PreMealScenario(
            id = "pm_makarna",
            name = "Spaghetti Bolonez",
            cuisine = "İtalyan",
            calories = 470, carbsG = 56f, proteinG = 24f, fatG = 16f, fiberG = 3.5f,
            alternativeName = "Kabak Spagetti & Bolonez Sos",
            alternativeSavedMin = 85
        ),
        PreMealScenario(
            id = "pm_mercimek",
            name = "Mercimek Çorbası & Yoğurt",
            cuisine = "Türk",
            calories = 285, carbsG = 30f, proteinG = 16f, fatG = 9f, fiberG = 7f,
            alternativeName = "Limon & zeytinyağı ile ideal glisemik yanıt",
            alternativeSavedMin = 15
        )
    )

    private fun gaussian(x: Double, mean: Double, sigma: Double): Double {
        val z = (x - mean) / sigma
        return exp(-0.5 * z * z)
    }

    private fun formatTime(min: Int): String {
        val h = (min / 60).coerceIn(0, 23)
        val m = (min % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }

    fun buildMealsFromLogs(
        logs: List<FoodLogEntry>,
        preMealTest: PreMealScenario? = null,
        preMealMinute: Int = 13 * 60
    ): List<SimMealEvent> {
        val events = mutableListOf<SimMealEvent>()
        if (logs.isEmpty()) {
            // Representative default day schedule when diary is empty so simulation is immediately vivid
            events.add(SimMealEvent("Örnek Kahvaltı (Yumurta & Yulaf)", 8 * 60 + 15, 34f, 20f, 13f, 6f, 340))
            events.add(SimMealEvent("Örnek Öğle (Tavuklu Kinoa)", 13 * 60, 38f, 34f, 14f, 7f, 420))
            events.add(SimMealEvent("Örnek Akşam (Izgara Balık & Sebze)", 19 * 60, 20f, 32f, 15f, 6f, 355))
        } else {
            val grouped = logs.groupBy { it.mealType }
            val mealTimes = mapOf(
                "BREAKFAST" to 8 * 60 + 15,
                "LUNCH" to 13 * 60,
                "SNACK" to 16 * 60 + 30,
                "DINNER" to 19 * 60 + 15
            )
            grouped.forEach { (type, list) ->
                events.add(
                    SimMealEvent(
                        name = MealType.fromKey(type).label,
                        minuteOfDay = mealTimes[type] ?: 13 * 60,
                        carbsG = list.sumOf { it.carbs.toDouble() }.toFloat(),
                        proteinG = list.sumOf { it.protein.toDouble() }.toFloat(),
                        fatG = list.sumOf { it.fat.toDouble() }.toFloat(),
                        fiberG = list.sumOf { it.fiber.toDouble() }.toFloat(),
                        calories = list.sumOf { it.calories }
                    )
                )
            }
        }
        if (preMealTest != null) {
            events.add(
                SimMealEvent(
                    name = preMealTest.name,
                    minuteOfDay = preMealMinute.coerceIn(60, 23 * 60),
                    carbsG = preMealTest.carbsG,
                    proteinG = preMealTest.proteinG,
                    fatG = preMealTest.fatG,
                    fiberG = preMealTest.fiberG,
                    calories = preMealTest.calories,
                    isPreMealTest = true
                )
            )
        }
        return events.sortedBy { it.minuteOfDay }
    }

    fun simulate(
        bmrDaily: Int,
        foodLogs: List<FoodLogEntry>,
        exerciseLogs: List<ExerciseLogEntry>,
        preMealTest: PreMealScenario? = null,
        preMealMinute: Int = 15 * 60 + 30,
        manualGlucoseOffsetMgDl: Int = 0
    ): HourlyMetabolismTimeline {
        val baselineMeals = buildMealsFromLogs(foodLogs, preMealTest = null)
        val activeMeals = buildMealsFromLogs(foodLogs, preMealTest = preMealTest, preMealMinute = preMealMinute)

        val exerciseMinutes = if (exerciseLogs.isEmpty()) listOf(18 * 60 to 35)
        else exerciseLogs.mapIndexed { idx, ex -> (17 * 60 + 30 + idx * 45) to ex.durationMinutes.coerceIn(15, 120) }

        val baselinePts = runTimeline(bmrDaily, baselineMeals, exerciseMinutes, manualGlucoseOffsetMgDl)
        val activePts = if (preMealTest == null) baselinePts
        else runTimeline(bmrDaily, activeMeals, exerciseMinutes, manualGlucoseOffsetMgDl)

        val fatBurnSteps = activePts.count { it.fatBurnPct >= 50 }
        val fatBurnHours = (fatBurnSteps * 15) / 60.0
        val peakGlucose = activePts.maxOf { it.glucoseMgDl }.roundToInt()

        val pauseMinutes = if (preMealTest == null) 0 else {
            val baseBurnSteps = baselinePts.count { it.fatBurnPct >= 50 }
            val activeBurnSteps = activePts.count { it.fatBurnPct >= 50 }
            ((baseBurnSteps - activeBurnSteps).coerceAtLeast(2) * 15)
        }

        val spikeDelta = if (preMealTest == null) 0 else {
            val baseAtPeak = baselinePts.maxOf { it.glucoseMgDl }
            (activePts.maxOf { it.glucoseMgDl } - baseAtPeak).roundToInt().coerceAtLeast(6)
        }

        // Longest fasting gap before first meal or overnight
        val firstMealMin = activeMeals.minOfOrNull { it.minuteOfDay } ?: (8 * 60)
        val lastMealMin = activeMeals.maxOfOrNull { it.minuteOfDay } ?: (19 * 60)
        val overnightFastHrs = ((24 * 60 - lastMealMin) + firstMealMin) / 60.0
        val peakKetones = activePts.maxOf { it.ketonesMmol }

        return HourlyMetabolismTimeline(
            points = activePts,
            baselinePoints = baselinePts,
            activeMeals = activeMeals,
            fatBurnHoursTotal = (fatBurnHours * 10).roundToInt() / 10.0,
            glucosePeakMgDl = peakGlucose,
            preMealPauseMinutes = pauseMinutes,
            preMealGlucoseSpike = spikeDelta,
            fastingWindowHours = (overnightFastHrs * 10).roundToInt() / 10.0,
            peakKetonesMmol = peakKetones
        )
    }

    private fun runTimeline(
        bmrDaily: Int,
        meals: List<SimMealEvent>,
        exercises: List<Pair<Int, Int>>,
        glucoseOffset: Int
    ): List<MetabolismTimePoint> {
        val result = mutableListOf<MetabolismTimePoint>()
        var liverGlycogen = 58.0
        var muscleGlycogen = 68.0
        val firstMealMin = meals.minOfOrNull { it.minuteOfDay } ?: (8 * 60)
        val lastMealMin = meals.maxOfOrNull { it.minuteOfDay } ?: (19 * 60)

        for (step in 0 until 96) {
            val min = step * 15
            val hour = min / 60.0

            var glucoseAdd = 0.0
            var insulinAdd = 0.0
            var digestionLoad = 0.0
            var mealCarbInflow = 0.0
            var activeSatiety = 0.0

            for (meal in meals) {
                val dtMin = (min - meal.minuteOfDay).toDouble()
                if (dtMin in 0.0..480.0) {
                    // Fiber & fat slow glycemic absorption peak (realistic mixed-meal kinetics)
                    val netCarbs = (meal.carbsG - meal.fiberG * 0.45f).coerceAtLeast(3f).toDouble()
                    val delayFactor = (meal.fatG * 0.6 + meal.fiberG * 1.8).coerceAtMost(35.0)
                    val peakTime = 50.0 + delayFactor
                    val spread = 42.0 + meal.fatG * 1.2 + meal.fiberG * 2.0

                    val gResp = netCarbs * 1.35 * exp(-((dtMin - peakTime) * (dtMin - peakTime)) / (2.0 * spread * spread))
                    glucoseAdd += gResp

                    // Insulin peaks slightly after glucose & responds moderately to protein too
                    val insLoad = netCarbs * 0.56 + meal.proteinG * 0.24
                    val iResp = insLoad * exp(-((dtMin - (peakTime + 18.0)) * (dtMin - (peakTime + 18.0))) / (2.0 * (spread * 1.28) * (spread * 1.28)))
                    insulinAdd += iResp

                    // Stomach digestion volume decays smoothly over ~3.5–4.5h
                    val digHalfLife = 105.0 + meal.fatG * 2.5 + meal.proteinG * 0.8
                    digestionLoad += (meal.calories / 5.5) * exp(-dtMin / digHalfLife)

                    // Refill glycogen gradually during post-prandial phase
                    if (dtMin in 15.0..210.0) {
                        mealCarbInflow += (netCarbs / 60.0) * 1.2
                    }

                    // Satiety pulse (leptin / CCK / GLP-1)
                    activeSatiety += (meal.proteinG * 1.2 + meal.fiberG * 2.5 + meal.calories * 0.04) *
                        exp(-((dtMin - 90.0) * (dtMin - 90.0)) / (2.0 * 145.0 * 145.0))
                }
            }

            // Exercise pulse lowers blood glucose slightly & draws down muscle glycogen
            var exerciseActive = false
            var exerciseRateBoost = 0.0
            for ((exStart, exDur) in exercises) {
                val dt = min - exStart
                if (dt in 0..exDur) {
                    exerciseActive = true
                    glucoseAdd -= 9.0
                    muscleGlycogen = (muscleGlycogen - 1.3).coerceAtLeast(24.0)
                    liverGlycogen = (liverGlycogen - 0.5).coerceAtLeast(18.0)
                    exerciseRateBoost += 220.0
                } else if (dt in (exDur + 1)..(exDur + 120)) {
                    exerciseRateBoost += 36.0 // EPOC afterburn
                }
            }

            // Update glycogen stores over 15-min step
            val nightDeplete = if (hour < 7.0 || hour > 22.0) 0.55 else 0.30
            liverGlycogen = (liverGlycogen + mealCarbInflow * 1.35 - nightDeplete).coerceIn(18.0, 96.0)
            muscleGlycogen = (muscleGlycogen + mealCarbInflow * 0.9 - if (exerciseActive) 0.0 else 0.14).coerceIn(22.0, 96.0)

            val fastingGlucoseBase = (84.0 + glucoseOffset).coerceIn(68.0, 145.0)
            val glucose = (fastingGlucoseBase + glucoseAdd).coerceIn(64.0, 215.0)
            val insulin = (4.8 + insulinAdd).coerceIn(3.5, 58.0)

            // Lipolysis (fat burning) strongly inversely proportional to insulin
            val insulinSuppress = ((insulin - 6.0) / 28.0).coerceIn(0.0, 1.0)
            val glycogenBonus = ((60.0 - liverGlycogen) / 60.0).coerceIn(-0.1, 0.25)
            val fatBurn = ((1.0 - insulinSuppress * 0.88 + glycogenBonus + if (exerciseActive) 0.14 else 0.0) * 100.0)
                .roundToInt()
                .coerceIn(8, 96)

            // Time since last meal for ketone ramp
            val minsSincePrevMeal = if (min >= firstMealMin) {
                val prev = meals.filter { it.minuteOfDay <= min }.maxOfOrNull { it.minuteOfDay } ?: firstMealMin
                min - prev
            } else {
                (24 * 60 - lastMealMin) + min
            }
            val fastHours = minsSincePrevMeal / 60.0
            val ketones = (0.08 + ((fastHours - 8.0).coerceAtLeast(0.0) * 0.09) + ((50.0 - liverGlycogen).coerceAtLeast(0.0) * 0.008))
                .coerceIn(0.06, 1.45)
                .toFloat()

            // Circadian & appetite hormones
            val cortisol = (18.0 + 74.0 * gaussian(hour, 7.6, 2.2) + 18.0 * gaussian(hour, 15.0, 3.0))
                .roundToInt().coerceIn(10, 98)
            val melatonin = (8.0 + 86.0 * (gaussian(hour, 2.2, 2.5) + gaussian(hour, 25.0, 2.2)).coerceAtMost(1.0))
                .roundToInt().coerceIn(6, 96)
            val ghrelinWave = 26.0 +
                54.0 * gaussian(hour, 8.0, 1.3) +
                48.0 * gaussian(hour, 12.6, 1.3) +
                44.0 * gaussian(hour, 18.7, 1.4)
            val ghrelin = (ghrelinWave - activeSatiety * 0.65).roundToInt().coerceIn(12, 95)
            val leptin = (36.0 + activeSatiety * 0.95 + (liverGlycogen - 45.0) * 0.28)
                .roundToInt().coerceIn(22, 95)

            // Krebs / ATP Cellular Energy Fuel Mix
            val atpKetone = ((ketones - 0.12f) * 20f).roundToInt().coerceIn(2, 24)
            val atpGlucose = ((insulinSuppress * 68.0) + 22.0).roundToInt().coerceIn(16, 86)
            val atpFat = max(6, 100 - atpGlucose - atpKetone)
            val normSum = atpGlucose + atpFat + atpKetone
            val gPct = (atpGlucose * 100) / normSum
            val kPct = (atpKetone * 100) / normSum
            val fPct = (100 - gPct - kPct).coerceAtLeast(0)

            val digPct = digestionLoad.roundToInt().coerceIn(0, 100)
            val kcalHr = ((bmrDaily / 24.0) * (if (hour in 0.0..6.5) 0.90 else 1.08) + digPct * 0.55 + exerciseRateBoost).roundToInt()

            val stateLabel = when {
                exerciseActive -> "Aktif Yakım (Egzersiz)"
                insulin >= 24.0 -> "İnsülin Zirvesi · Depolama"
                digPct >= 35 -> "Aktif Sindirim"
                ketones >= 0.45f && fatBurn >= 70 -> "Ketoz Başlangıcı"
                fatBurn >= 62 -> "Aktif Yağ Yakımı"
                hour < 6.0 || hour >= 22.5 -> "Gece Onarımı"
                else -> "Dengeli Enerji"
            }

            result.add(
                MetabolismTimePoint(
                    minuteOfDay = min,
                    timeLabel = formatTime(min),
                    glucoseMgDl = (glucose * 10).roundToInt() / 10f,
                    insulinUiu = (insulin * 10).roundToInt() / 10f,
                    ketonesMmol = (ketones * 100).roundToInt() / 100f,
                    fatBurnPct = fatBurn,
                    liverGlycogenPct = liverGlycogen.roundToInt(),
                    muscleGlycogenPct = muscleGlycogen.roundToInt(),
                    digestionLoadPct = digPct,
                    ghrelinPct = ghrelin,
                    leptinPct = leptin,
                    cortisolPct = cortisol,
                    melatoninPct = melatonin,
                    atpGlucosePct = gPct,
                    atpFatPct = fPct,
                    atpKetonePct = kPct,
                    kcalPerHour = kcalHr,
                    stateLabel = stateLabel
                )
            )
        }
        return result
    }
}

package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt

data class MetabolismParams(
    val startWeightKg: Double,
    val targetWeightKg: Double,
    val heightCm: Double,
    val age: Int,
    val gender: Gender,
    val activityLevel: ActivityLevel,
    val dailyIntakeKcal: Int,
    val dailyExerciseKcal: Int,
    val dailyWaterLiters: Double,
    val sleepHours: Double,
    val proteinRatioPct: Int,
    val includeCycleThermogenesis: Boolean,
    val durationWeeks: Int = 12
)

data class EnergyBreakdown(
    val bmr: Int,
    val neat: Int,
    val exercise: Int,
    val tef: Int,
    val thermicBonus: Int
) {
    val total: Int get() = (bmr + neat + exercise + tef + thermicBonus).coerceAtLeast(1)
}

data class MetabolismWeekPoint(
    val week: Int,
    val weightKg: Double,
    val linearWeightKg: Double,
    val bmr: Int,
    val tdee: Int,
    val dailyDeltaKcal: Int,
    val cumulativeChangeKg: Double,
    val fatLossRatioPct: Int,
    val cycleBoostKcal: Int
)

data class MetabolismSimulationResult(
    val breakdown: EnergyBreakdown,
    val points: List<MetabolismWeekPoint>,
    val finalWeightKg: Double,
    val totalChangeKg: Double,
    val avgWeeklyChangeKg: Double,
    val adaptationKcal: Int,
    val estimatedGoalWeek: Int?,
    val safetyWarning: String?,
    val insightSummary: String
)

/**
 * Adaptive energy balance simulation combining:
 * - Mifflin-St Jeor dynamic BMR updated weekly as body weight shifts
 * - Besinlerin Termik Etkisi (TEF) based on protein proportion
 * - Hydration & sleep recovery modifiers
 * - Optional menstrual cycle luteal thermogenesis oscillation
 * - Realistic metabolic adaptation (adaptive thermogenesis) vs naive 7700 kcal linear projection
 */
object MetabolismSimulationModel {

    fun simulate(params: MetabolismParams): MetabolismSimulationResult {
        val safeWeight = params.startWeightKg.coerceIn(35.0, 220.0)
        val safeHeight = params.heightCm.coerceIn(130.0, 225.0)
        val safeAge = params.age.coerceIn(14, 95)
        val safeWeeks = params.durationWeeks.coerceIn(4, 24)
        val genderConst = if (params.gender == Gender.FEMALE) -161.0 else 5.0

        fun baseBmr(w: Double): Double = (10.0 * w) + (6.25 * safeHeight) - (5.0 * safeAge) + genderConst

        // NEAT coefficient derived from non-exercise portion of activity level
        val neatFactor = when (params.activityLevel) {
            ActivityLevel.SEDENTARY -> 0.14
            ActivityLevel.LIGHT -> 0.20
            ActivityLevel.MODERATE -> 0.26
            ActivityLevel.VERY_ACTIVE -> 0.31
            ActivityLevel.ATHLETE -> 0.36
        }

        // Thermic Effect of Food (protein ~25%, carb/fat ~7-8% average -> weighted blend)
        val proteinFrac = (params.proteinRatioPct / 100.0).coerceIn(0.10, 0.45)
        val tefRate = 0.065 + (proteinFrac * 0.19)

        // Hydration & sleep micro-modifiers
        val waterBonus = ((params.dailyWaterLiters - 1.5).coerceIn(0.0, 2.5) * 28.0).roundToInt()
        val sleepFactor = when {
            params.sleepHours < 6.0 -> -75.0
            params.sleepHours < 7.0 -> -25.0
            params.sleepHours <= 8.8 -> 25.0
            else -> 0.0
        }

        // Fat loss proportion preserved better with higher protein + exercise
        val baseFatRatio = (72 + ((params.proteinRatioPct - 18) * 0.7) + (params.dailyExerciseKcal / 120.0))
            .roundToInt()
            .coerceIn(62, 92)

        val startBmr = baseBmr(safeWeight).roundToInt()
        val startNeat = (startBmr * neatFactor).roundToInt()
        val startTef = (params.dailyIntakeKcal * tefRate).roundToInt()
        val initialCycleBonus = if (params.includeCycleThermogenesis && params.gender == Gender.FEMALE) 45 else 0
        val startThermic = (waterBonus + initialCycleBonus + sleepFactor.roundToInt()).coerceAtLeast(-80)

        val breakdown = EnergyBreakdown(
            bmr = startBmr,
            neat = startNeat,
            exercise = params.dailyExerciseKcal.coerceAtLeast(0),
            tef = startTef,
            thermicBonus = startThermic
        )

        val points = mutableListOf<MetabolismWeekPoint>()
        var currentWeight = safeWeight
        var linearWeight = safeWeight
        var reachedGoalWeek: Int? = null
        val isLosingGoal = params.targetWeightKg < safeWeight

        val startDelta = params.dailyIntakeKcal - breakdown.total
        points.add(
            MetabolismWeekPoint(
                week = 0,
                weightKg = round1(safeWeight),
                linearWeightKg = round1(safeWeight),
                bmr = startBmr,
                tdee = breakdown.total,
                dailyDeltaKcal = startDelta,
                cumulativeChangeKg = 0.0,
                fatLossRatioPct = baseFatRatio,
                cycleBoostKcal = initialCycleBonus
            )
        )

        var lastAdaptation = 0
        for (wk in 1..safeWeeks) {
            val rawBmr = baseBmr(currentWeight)
            // Adaptive thermogenesis slows metabolism slightly as cumulative weight loss grows
            val lostSoFar = (safeWeight - currentWeight).coerceAtLeast(0.0)
            val adaptationPenalty = (lostSoFar * 22.0).coerceAtMost(210.0)
            lastAdaptation = adaptationPenalty.roundToInt()

            val effectiveBmr = (rawBmr - adaptationPenalty).coerceAtLeast(950.0)
            val neat = effectiveBmr * neatFactor
            val tef = params.dailyIntakeKcal * tefRate

            // 4-week hormonal wave average + luteal metabolic rise simulation
            val cycleWave = if (params.includeCycleThermogenesis && params.gender == Gender.FEMALE) {
                when ((wk - 1) % 4) {
                    0 -> 35
                    1 -> 0
                    2 -> 60
                    else -> 125
                }
            } else 0

            val weekTdee = (effectiveBmr + neat + params.dailyExerciseKcal + tef + waterBonus + sleepFactor + cycleWave)
                .roundToInt()
                .coerceAtLeast(1050)

            val dailyDelta = params.dailyIntakeKcal - weekTdee
            // Energy density of tissue change (~7700 kcal/kg fat, slightly less when lean mass shifts)
            val kcalPerKg = if (dailyDelta < 0) 7650.0 else 7900.0
            val weeklyChange = (dailyDelta * 7.0) / kcalPerKg

            currentWeight = (currentWeight + weeklyChange).coerceIn(38.0, 220.0)
            val linearWeeklyChange = (startDelta * 7.0) / 7700.0
            linearWeight = (linearWeight + linearWeeklyChange).coerceIn(38.0, 220.0)

            if (reachedGoalWeek == null) {
                if (isLosingGoal && currentWeight <= params.targetWeightKg) reachedGoalWeek = wk
                if (!isLosingGoal && currentWeight >= params.targetWeightKg) reachedGoalWeek = wk
            }

            points.add(
                MetabolismWeekPoint(
                    week = wk,
                    weightKg = round1(currentWeight),
                    linearWeightKg = round1(linearWeight),
                    bmr = effectiveBmr.roundToInt(),
                    tdee = weekTdee,
                    dailyDeltaKcal = dailyDelta,
                    cumulativeChangeKg = round1(currentWeight - safeWeight),
                    fatLossRatioPct = baseFatRatio,
                    cycleBoostKcal = cycleWave
                )
            )
        }

        val finalPoint = points.last()
        val totalChange = round1(finalPoint.weightKg - safeWeight)
        val avgWeekly = round1(totalChange / safeWeeks.toDouble())

        val minSafeCal = if (params.gender == Gender.FEMALE) 1200 else 1500
        val warning = when {
            params.dailyIntakeKcal < minSafeCal ->
                "Uyarı: Günlük ${params.dailyIntakeKcal} kcal önerilen minimumun ($minSafeCal kcal) altında; kas kaybı ve metabolik yavaşlama riskini artırır."
            params.sleepHours < 6.0 ->
                "Kısa uyku (${HealthCalculators.formatDecimal(params.sleepHours)} saat) kortizolü yükseltip yağ yakım hızını baskılayabilir."
            else -> null
        }

        val insight = when {
            totalChange < -0.4 -> {
                val goalTxt = if (reachedGoalWeek != null) "Hedef kilonuza (~${HealthCalculators.formatDecimal(params.targetWeightKg)} kg) tahmini $reachedGoalWeek. haftada ulaşabilirsiniz." else "$safeWeeks haftada yaklaşık ${HealthCalculators.formatDecimal(abs(totalChange))} kg kayıp öngörülüyor."
                "$goalTxt Metabolik uyum nedeniyle BMR zamanla yaklaşık -$lastAdaptation kcal yavaşlar; yüksek protein (%${params.proteinRatioPct}) kas kütlenizi korur."
            }
            totalChange > 0.4 ->
                "Mevcut alım günlük harcamanızın üzerinde; $safeWeeks haftada yaklaşık +${HealthCalculators.formatDecimal(totalChange)} kg artış bekleniyor."
            else ->
                "Alınan ve yakılan enerji dengede. Mevcut kilonuzu stabil biçimde koruyacağınız bir metabolik denge öngörülüyor."
        }

        return MetabolismSimulationResult(
            breakdown = breakdown,
            points = points,
            finalWeightKg = finalPoint.weightKg,
            totalChangeKg = totalChange,
            avgWeeklyChangeKg = avgWeekly,
            adaptationKcal = lastAdaptation,
            estimatedGoalWeek = reachedGoalWeek,
            safetyWarning = warning,
            insightSummary = insight
        )
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
}

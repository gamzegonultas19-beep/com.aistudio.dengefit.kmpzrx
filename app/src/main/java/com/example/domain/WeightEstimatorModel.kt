package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

enum class BodyFrame(val label: String, val multiplier: Double) {
    SMALL("İnce Yapı", 0.94),
    MEDIUM("Orta Yapı", 1.00),
    LARGE("Geniş Yapı", 1.07)
}

data class FormulaWeightResult(
    val name: String,
    val year: String,
    val weightKg: Double,
    val note: String
)

data class IdealWeightEstimate(
    val averageKg: Double,
    val adjustedAverageKg: Double,
    val healthyBmiMinKg: Double,
    val healthyBmiMaxKg: Double,
    val currentBmi: Double,
    val bmiCategory: String,
    val formulas: List<FormulaWeightResult>,
    val deltaFromCurrentKg: Double
)

data class TapeWeightEstimate(
    val estimatedWeightKg: Double,
    val rangeMinKg: Double,
    val rangeMaxKg: Double,
    val estimatedBmi: Double,
    val estimatedBodyFatPct: Double,
    val bodyShape: String,
    val waistToHipRatio: Double
)

data class GoalDateProjectionPoint(
    val week: Int,
    val weightKg: Double,
    val bmr: Int
)

data class GoalTimelineEstimate(
    val targetWeightKg: Double,
    val currentWeightKg: Double,
    val dailyIntakeKcal: Int,
    val dailyExpenditureKcal: Int,
    val dailyDeltaKcal: Int,
    val avgWeeklyChangeKg: Double,
    val weeksToGoal: Int?,
    val estimatedDateLabel: String,
    val endWeightAtHorizonKg: Double,
    val horizonWeeks: Int,
    val points: List<GoalDateProjectionPoint>,
    val safetyWarning: String?
)

/**
 * Üç tamamlayıcı yöntemle bilimsel tabanlı tahmini kilo hesaplayıcı:
 * 1. İdeal / Sağlıklı Kilo (Devine, Robinson, Miller, Hamwi, Broca & VKİ 18.5–24.9 aralığı)
 * 2. Vücut Ölçülerinden (mezura çevresi & boy) tahmini kilo
 * 3. Kalori/egzersiz dengesiyle adaptif hedef kilo tarihi & süre tahmini
 */
object WeightEstimatorModel {

    private val TR_LOCALE = Locale("tr", "TR")

    fun calculateIdealWeight(
        heightCm: Double,
        gender: Gender,
        currentWeightKg: Double,
        frame: BodyFrame = BodyFrame.MEDIUM
    ): IdealWeightEstimate {
        val h = heightCm.coerceIn(130.0, 225.0)
        val w = currentWeightKg.coerceIn(30.0, 250.0)
        val inches = h / 2.54
        val inchesOver5Ft = (inches - 60.0).coerceAtLeast(-8.0)

        val devine = if (gender == Gender.FEMALE) 45.5 + 2.3 * inchesOver5Ft else 50.0 + 2.3 * inchesOver5Ft
        val robinson = if (gender == Gender.FEMALE) 49.0 + 1.7 * inchesOver5Ft else 52.0 + 1.9 * inchesOver5Ft
        val miller = if (gender == Gender.FEMALE) 53.1 + 1.36 * inchesOver5Ft else 56.2 + 1.41 * inchesOver5Ft
        val hamwi = if (gender == Gender.FEMALE) 45.5 + 2.2 * inchesOver5Ft else 48.0 + 2.7 * inchesOver5Ft
        val brocaBase = h - 100.0
        val broca = if (gender == Gender.FEMALE) brocaBase * 0.85 else brocaBase * 0.90

        val rawList = listOf(
            FormulaWeightResult("Devine", "1974", devine.coerceAtLeast(35.0), "Klinik ilaç/doz referansı"),
            FormulaWeightResult("Robinson", "1983", robinson.coerceAtLeast(35.0), "Revize edilmiş standart"),
            FormulaWeightResult("Miller", "1983", miller.coerceAtLeast(35.0), "Daha dengeli üst sınır"),
            FormulaWeightResult("Hamwi", "1964", hamwi.coerceAtLeast(35.0), "Klasik beslenme rehberi"),
            FormulaWeightResult("Broca", "1871", broca.coerceAtLeast(35.0), "Avrupa pratik formülü")
        )

        val avg = rawList.map { it.weightKg }.average()
        val heightM = h / 100.0
        val bmiMin = 18.5 * heightM * heightM
        val bmiMax = 24.9 * heightM * heightM
        val currentBmi = w / (heightM * heightM)
        val bmiCat = when {
            currentBmi < 18.5 -> "Zayıf"
            currentBmi < 25.0 -> "Sağlıklı"
            currentBmi < 30.0 -> "Hafif Kilolu"
            else -> "Yüksek VKİ"
        }

        val adjusted = (avg * frame.multiplier).coerceIn(bmiMin * 0.92, bmiMax * 1.18)

        return IdealWeightEstimate(
            averageKg = avg,
            adjustedAverageKg = adjusted,
            healthyBmiMinKg = bmiMin,
            healthyBmiMaxKg = bmiMax,
            currentBmi = currentBmi,
            bmiCategory = bmiCat,
            formulas = rawList,
            deltaFromCurrentKg = adjusted - w
        )
    }

    /**
     * Boy ve çevre ölçülerinden yaklaşık vücut ağırlığı tahmini (eğitim amaçlı antropometrik model).
     * Kadın ve erkek vücut yoğunluğu + silindirik segment hacimleri dengelenerek hesaplanır.
     */
    fun estimateWeightFromMeasurements(
        heightCm: Double,
        chestCm: Double,
        waistCm: Double,
        hipCm: Double,
        thighCm: Double,
        armCm: Double,
        gender: Gender
    ): TapeWeightEstimate {
        val h = heightCm.coerceIn(130.0, 225.0)
        val c = chestCm.coerceIn(60.0, 160.0)
        val wa = waistCm.coerceIn(48.0, 160.0)
        val hi = hipCm.coerceIn(68.0, 170.0)
        val th = thighCm.coerceIn(32.0, 100.0)
        val ar = armCm.coerceIn(18.0, 60.0)

        // Segment kesit alanları (cm²) -> silindir hacmi yaklaşımı (L)
        fun area(circ: Double): Double = (circ * circ) / (4.0 * PI)
        val trunkH = h * 0.30
        val hipH = h * 0.14
        val legH = h * 0.43 * 2.0
        val armH = h * 0.34 * 2.0

        val trunkVolL = (((area(c) + area(wa)) * 0.5) * trunkH) / 1000.0
        val pelvisVolL = (area(hi) * hipH) / 1000.0
        // Ortalama bacak/kol kesiti üst çevreden konik katsayı ile daraltılır
        val legVolL = (area(th * 0.72) * legH) / 1000.0
        val armVolL = (area(ar * 0.80) * armH) / 1000.0
        val headNeckVolL = if (gender == Gender.MALE) 5.2 else 4.4

        val rawVolumeL = trunkVolL + pelvisVolL + legVolL + armVolL + headNeckVolL
        val density = if (gender == Gender.FEMALE) 1.035 else 1.055
        val volumetricKg = rawVolumeL * density

        // Antropometrik regresyon kontrolü (boy + bel + kalça ağırlıklı)
        val regKg = if (gender == Gender.FEMALE) {
            (0.42 * h) + (0.40 * wa) + (0.50 * hi) + (0.18 * c) - 96.5
        } else {
            (0.50 * h) + (0.52 * wa) + (0.30 * hi) + (0.28 * c) - 108.0
        }

        val blended = ((volumetricKg * 0.52) + (regKg.coerceIn(35.0, 200.0) * 0.48))
            .coerceIn(35.0, 210.0)

        val analysis = HealthCalculators.analyzeBody(
            chestCm = c,
            waistCm = wa,
            hipCm = hi,
            heightCm = h,
            gender = gender
        )
        val heightM = h / 100.0
        val bmi = blended / (heightM * heightM)

        return TapeWeightEstimate(
            estimatedWeightKg = blended,
            rangeMinKg = (blended - 2.3).coerceAtLeast(35.0),
            rangeMaxKg = (blended + 2.3).coerceAtMost(215.0),
            estimatedBmi = bmi,
            estimatedBodyFatPct = analysis.estimatedBodyFatPct,
            bodyShape = analysis.bodyShape,
            waistToHipRatio = analysis.waistToHipRatio
        )
    }

    /**
     * Adaptif termogenez ve güncel Mifflin-St Jeor BMR güncellemesiyle
     * hedef kiloya ulaşılacak tahmini haftayı ve tarihi hesaplar (en fazla 52 hafta).
     */
    fun estimateGoalTimeline(
        currentWeightKg: Double,
        targetWeightKg: Double,
        heightCm: Double,
        age: Int,
        gender: Gender,
        activityLevel: ActivityLevel,
        dailyIntakeKcal: Int,
        dailyExerciseKcal: Int,
        horizonWeeks: Int = 24
    ): GoalTimelineEstimate {
        val safeStart = currentWeightKg.coerceIn(35.0, 220.0)
        val safeTarget = targetWeightKg.coerceIn(35.0, 200.0)
        val safeH = heightCm.coerceIn(130.0, 225.0)
        val safeAge = age.coerceIn(14, 95)
        val safeIntake = dailyIntakeKcal.coerceIn(900, 4500)
        val safeEx = dailyExerciseKcal.coerceIn(0, 1500)
        val safeHorizon = horizonWeeks.coerceIn(4, 52)
        val genderConst = if (gender == Gender.FEMALE) -161.0 else 5.0

        val neatFactor = when (activityLevel) {
            ActivityLevel.SEDENTARY -> 0.14
            ActivityLevel.LIGHT -> 0.20
            ActivityLevel.MODERATE -> 0.26
            ActivityLevel.VERY_ACTIVE -> 0.31
            ActivityLevel.ATHLETE -> 0.36
        }

        fun bmrOf(w: Double): Double = (10.0 * w) + (6.25 * safeH) - (5.0 * safeAge) + genderConst
        val startBmr = bmrOf(safeStart)
        val startTdee = (startBmr * (1.0 + neatFactor) + safeEx + safeIntake * 0.10).roundToInt()
        val initialDelta = safeIntake - startTdee

        val isLosing = safeTarget < safeStart
        val maxSimWeeks = 52
        val points = mutableListOf<GoalDateProjectionPoint>()
        var w = safeStart
        var reachedWeek: Int? = if (abs(safeTarget - safeStart) < 0.2) 0 else null

        points.add(GoalDateProjectionPoint(0, safeStart, startBmr.roundToInt()))

        for (week in 1..maxSimWeeks) {
            val bmr = bmrOf(w)
            val cumulativeLoss = (safeStart - w).coerceAtLeast(0.0)
            val adaptation = (cumulativeLoss * 14.0).coerceAtMost(210.0)
            val tdee = (bmr * (1.0 + neatFactor) + safeEx + safeIntake * 0.10 - adaptation)
            val weeklyDeltaKcal = (safeIntake - tdee) * 7.0
            val weeklyKgChange = (weeklyDeltaKcal / 7700.0).coerceIn(-1.25, 1.0)
            w = (w + weeklyKgChange).coerceIn(35.0, 220.0)

            if (reachedWeek == null) {
                if ((isLosing && w <= safeTarget) || (!isLosing && w >= safeTarget)) {
                    reachedWeek = week
                }
            }
            if (week <= safeHorizon) {
                points.add(GoalDateProjectionPoint(week, w, bmr.roundToInt()))
            }
        }

        val endAtHorizon = points.lastOrNull()?.weightKg ?: safeStart
        val avgWeekly = (endAtHorizon - safeStart) / safeHorizon.toDouble()
        val dateFormat = SimpleDateFormat("d MMMM yyyy", TR_LOCALE)
        val dateLabel = when {
            reachedWeek == 0 -> "Hedef kilonuzdasınız"
            reachedWeek != null -> {
                val ms = System.currentTimeMillis() + (reachedWeek * 7L * 86_400_000L)
                dateFormat.format(Date(ms))
            }
            else -> "52 haftadan uzun sürüyor"
        }

        val warning = when {
            safeIntake < (if (gender == Gender.FEMALE) 1200 else 1500) ->
                "Günlük kalori alımı güvenli alt sınırın altında. Sağlıklı sürdürülebilirlik için uzman görüşü önerilir."
            initialDelta < -900 ->
                "Günlük kalori açığı çok yüksek (${initialDelta} kcal). Kas kaybını önlemek için açığı yumuşatın."
            isLosing && initialDelta >= 0 ->
                "Mevcut kalori alımı harcamaya eşit veya üzerinde; kilo vermek için alımı azaltın veya egzersizi artırın."
            !isLosing && initialDelta <= 0 ->
                "Kilo/hacim artışı için günlük alım harcamanın üzerinde olmalıdır."
            else -> null
        }

        return GoalTimelineEstimate(
            targetWeightKg = safeTarget,
            currentWeightKg = safeStart,
            dailyIntakeKcal = safeIntake,
            dailyExpenditureKcal = startTdee,
            dailyDeltaKcal = initialDelta,
            avgWeeklyChangeKg = avgWeekly,
            weeksToGoal = reachedWeek,
            estimatedDateLabel = dateLabel,
            endWeightAtHorizonKg = endAtHorizon,
            horizonWeeks = safeHorizon,
            points = points,
            safetyWarning = warning
        )
    }
}

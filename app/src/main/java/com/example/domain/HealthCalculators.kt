package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

enum class Gender(val label: String) {
    FEMALE("Kadın"),
    MALE("Erkek")
}

enum class ActivityLevel(
    val label: String,
    val description: String,
    val multiplier: Double,
    val extraWaterMl: Int
) {
    SEDENTARY("Hareketsiz", "Masa başı iş, çok az egzersiz", 1.2, 0),
    LIGHT("Hafif Aktif", "Haftada 1–3 gün hafif egzersiz", 1.375, 250),
    MODERATE("Orta Aktif", "Haftada 3–5 gün düzenli egzersiz", 1.55, 500),
    VERY_ACTIVE("Çok Aktif", "Haftada 6–7 gün yoğun spor", 1.725, 750),
    ATHLETE("Atletik", "Günde 2 antrenman / ağır fiziksel iş", 1.9, 1000)
}

enum class GoalMode(val label: String, val calorieDelta: Int, val subtitle: String) {
    LOSE_FAST("Hızlı Kilo Ver", -550, "Haftada ~0.5 kg"),
    LOSE("Dengeli Kilo Ver", -350, "Haftada ~0.35 kg"),
    MAINTAIN("Kilomu Koru", 0, "Mevcut denge"),
    GAIN("Kas / Hacim", 250, "Kontrollü artış")
}

enum class CyclePhase(
    val key: String,
    val label: String,
    val dayRange: String,
    val shortTip: String,
    val hormoneSummary: String,
    val nutritionFocus: String,
    val calorieAdjust: Int,
    val waterBonusMl: Int,
    val keyNutrients: List<String>,
    val exerciseTip: String
) {
    MENSTRUAL(
        key = "MENSTRUAL",
        label = "Âdet Dönemi",
        dayRange = "1–5. Gün",
        shortTip = "Sıcak, demir ve magnezyum zengini besinler",
        hormoneSummary = "Östrojen ve progesteron en düşük seviyede; dinlenme ve yenilenme zamanı.",
        nutritionFocus = "Demir kaybını desteklemek için kırmızı mercimek, ıspanak, pekmez veya kırmızı et; krampları hafifletmek için zencefil, papatya, magnezyum ve omega-3 ekleyin.",
        calorieAdjust = 80,
        waterBonusMl = 250,
        keyNutrients = listOf("Demir", "Magnezyum", "Omega-3", "C Vitamini", "Çinko"),
        exerciseTip = "Yumuşak esneme, yürüyüş ve restoratif yoga."
    ),
    FOLLICULAR(
        key = "FOLLICULAR",
        label = "Foliküler",
        dayRange = "6–13. Gün",
        shortTip = "Taze, fermente ve enerji veren hafif öğünler",
        hormoneSummary = "Östrojen yükseliyor; zihin berraklığı ve metabolik esneklik artıyor.",
        nutritionFocus = "Karaciğer östrojen dengesi için brokoli, filizler, yoğurt, kefir ve kimchi gibi fermente besinlerle renkli sebzeleri ve kaliteli proteinleri tercih edin.",
        calorieAdjust = 0,
        waterBonusMl = 0,
        keyNutrients = listOf("Probiyotik", "B12", "E Vitamini", "Lif", "Kolin"),
        exerciseTip = "Kardiyo, dans, tempolu yürüyüş ve kuvvet artışı."
    ),
    OVULATION(
        key = "OVULATION",
        label = "Ovulasyon",
        dayRange = "14–16. Gün",
        shortTip = "Antioksidan, hafif karbonhidrat ve yüksek lif",
        hormoneSummary = "Östrojen ve LH zirvede; enerji, sosyallik ve dayanıklılık en yüksek noktada.",
        nutritionFocus = "Şişkinliği azaltmak ve hormonu dengelemek için çiğ sebze salataları, orman meyveleri, somon, kinoa ve çinko zengini kabak çekirdeği tüketin.",
        calorieAdjust = -50,
        waterBonusMl = 300,
        keyNutrients = listOf("Antioksidan", "Çinko", "Glutatyon", "Selenyum", "Lif"),
        exerciseTip = "HIIT, koşu, direnç antrenmanı ve yüksek tempo sporlar."
    ),
    LUTEAL(
        key = "LUTEAL",
        label = "Luteal",
        dayRange = "17–28. Gün",
        shortTip = "Kompleks karbonhidrat, B6 ve tatlı isteği dengesi",
        hormoneSummary = "Progesteron baskın; bazal metabolizma hafif hızlanır ve tatlı isteği artabilir.",
        nutritionFocus = "Kan şekerini sabit tutmak için yulaf, tatlı patates, kinoa, nohut, bitter çikolata ve B6 vitamini zengini muz ile ceviz tercih edin.",
        calorieAdjust = 120,
        waterBonusMl = 350,
        keyNutrients = listOf("B6 Vitamini", "Magnezyum", "Kalsiyum", "Triptofan", "Potasyum"),
        exerciseTip = "Pilates, orta ağırlık çalışma, doğa yürüyüşü."
    );

    companion object {
        fun fromKey(key: String): CyclePhase = entries.firstOrNull { it.key == key } ?: FOLLICULAR
    }
}

enum class MealType(val key: String, val label: String) {
    BREAKFAST("BREAKFAST", "Kahvaltı"),
    LUNCH("LUNCH", "Öğle"),
    DINNER("DINNER", "Akşam"),
    SNACK("SNACK", "Ara Öğün");

    companion object {
        fun fromKey(key: String): MealType = entries.firstOrNull { it.key == key } ?: LUNCH
    }
}

data class CalorieMetrics(
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val dailyWaterMl: Int,
    val proteinTargetG: Int,
    val carbsTargetG: Int,
    val fatTargetG: Int,
    val bmi: Double,
    val bmiCategory: String
)

data class BodyAnalysis(
    val bodyShape: String,
    val shapeDescription: String,
    val waistToHipRatio: Double,
    val whrStatus: String,
    val waistToHeightRatio: Double,
    val estimatedBodyFatPct: Double,
    val idealWaistHint: String
)

object HealthCalculators {
    private val TR_LOCALE = Locale("tr", "TR")

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun displayDateTurkish(): String =
        SimpleDateFormat("d MMMM EEEE", TR_LOCALE).format(Date())

    fun dayKeyOffset(daysOffset: Int): String {
        val ms = System.currentTimeMillis() + daysOffset * 86_400_000L
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
    }

    fun shortDayLabel(daysOffset: Int): String {
        val ms = System.currentTimeMillis() + daysOffset * 86_400_000L
        return SimpleDateFormat("EEE", TR_LOCALE).format(Date(ms)).replace(".", "")
    }

    fun normalizeTurkishSearch(text: String): String {
        return text.trim()
            .lowercase(TR_LOCALE)
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace('â', 'a')
            .replace('î', 'i')
            .replace('û', 'u')
    }

    fun calculateCalories(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: Gender,
        activityLevel: ActivityLevel,
        goalMode: GoalMode,
        cyclePhase: CyclePhase? = null
    ): CalorieMetrics {
        val safeWeight = weightKg.coerceIn(35.0, 220.0)
        val safeHeight = heightCm.coerceIn(130.0, 225.0)
        val safeAge = age.coerceIn(14, 95)

        val genderConstant = if (gender == Gender.FEMALE) -161.0 else 5.0
        val bmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + genderConstant
        val tdee = bmr * activityLevel.multiplier
        val phaseAdj = if (gender == Gender.FEMALE && cyclePhase != null) cyclePhase.calorieAdjust else 0
        val target = (tdee + goalMode.calorieDelta + phaseAdj).roundToInt().coerceAtLeast(
            if (gender == Gender.FEMALE) 1200 else 1500
        )

        val phaseWater = if (gender == Gender.FEMALE && cyclePhase != null) cyclePhase.waterBonusMl else 0
        val waterMl = ((safeWeight * 34.0) + activityLevel.extraWaterMl + phaseWater)
            .roundToInt()
            .coerceIn(1600, 4500)

        val proteinG = (safeWeight * if (goalMode == GoalMode.LOSE || goalMode == GoalMode.LOSE_FAST) 1.7 else 1.5)
            .roundToInt()
        val fatG = ((target * 0.28) / 9.0).roundToInt()
        val remainingCal = (target - (proteinG * 4) - (fatG * 9)).coerceAtLeast(240)
        val carbsG = (remainingCal / 4.0).roundToInt()

        val heightM = safeHeight / 100.0
        val bmi = safeWeight / (heightM * heightM)
        val bmiCat = when {
            bmi < 18.5 -> "Zayıf"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Hafif Kilolu"
            else -> "Yüksek VKİ"
        }

        return CalorieMetrics(
            bmr = bmr.roundToInt(),
            tdee = tdee.roundToInt(),
            targetCalories = target,
            dailyWaterMl = (waterMl / 50) * 50,
            proteinTargetG = proteinG,
            carbsTargetG = carbsG,
            fatTargetG = fatG,
            bmi = (bmi * 10).roundToInt() / 10.0,
            bmiCategory = bmiCat
        )
    }

    fun calculateExerciseBurn(met: Double, weightKg: Double, durationMinutes: Int): Int {
        val hours = durationMinutes.coerceAtLeast(1) / 60.0
        return (met * weightKg.coerceIn(35.0, 220.0) * hours).roundToInt().coerceAtLeast(5)
    }

    fun resolveCyclePhase(cycleDay: Int, cycleLength: Int = 28): CyclePhase {
        val safeLen = cycleLength.coerceIn(21, 38)
        val day = ((cycleDay - 1).mod(safeLen)) + 1
        val ovulationDay = (safeLen - 14).coerceIn(10, 24)
        return when {
            day <= 5 -> CyclePhase.MENSTRUAL
            day < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            day <= ovulationDay + 1 -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
    }

    fun analyzeBody(
        chestCm: Double,
        waistCm: Double,
        hipCm: Double,
        heightCm: Double,
        gender: Gender
    ): BodyAnalysis {
        val whr = (waistCm / hipCm.coerceAtLeast(60.0))
        val whtr = (waistCm / heightCm.coerceAtLeast(130.0))

        val whrRounded = (whr * 100).roundToInt() / 100.0
        val whtrRounded = (whtr * 100).roundToInt() / 100.0

        val whrStatus = when {
            gender == Gender.FEMALE && whr < 0.80 -> "Dengeli / Düşük Risk"
            gender == Gender.FEMALE && whr < 0.85 -> "Orta Seviye"
            gender == Gender.MALE && whr < 0.90 -> "Dengeli / Düşük Risk"
            gender == Gender.MALE && whr < 0.95 -> "Orta Seviye"
            else -> "Bel Çevresi Yüksek"
        }

        val bustHipDiff = abs(chestCm - hipCm)
        val bustWaistRatio = chestCm - waistCm
        val hipWaistRatio = hipCm - waistCm

        val (shape, desc) = when {
            bustHipDiff <= 5.5 && bustWaistRatio >= 18 && hipWaistRatio >= 20 ->
                "Kum Saati" to "Omuz ve kalça ölçüleri dengeli, bel belirgin şekilde ince."
            hipCm - chestCm >= 6.0 ->
                "Armut" to "Kalça bölgesi üst gövdeye kıyasla daha dolgun ve kıvrımlı."
            chestCm - hipCm >= 6.5 ->
                "Ters Üçgen" to "Göğüs ve omuz hattı kalça hattına göre daha geniş."
            waistCm / hipCm >= 0.86 || (chestCm - waistCm < 12 && hipCm - waistCm < 13) ->
                "Elma" to "Ağırlık dağılımı orta gövdede yoğunlaşıyor; kardiyo ve lif odaklı beslenme faydalıdır."
            else ->
                "Dikdörtgen" to "Göğüs, bel ve kalça ölçüleri birbirine yakın, atletik düz hat."
        }

        // US Navy approximation (neck estimated proportionally from height/chest for simplicity)
        val estimatedNeck = (heightCm * 0.20).coerceIn(30.0, 44.0)
        val bf = if (gender == Gender.FEMALE) {
            val sum = (waistCm + hipCm - estimatedNeck).coerceAtLeast(80.0)
            (163.205 * log10(sum / 2.54) - 97.684 * log10(heightCm / 2.54) - 78.387)
        } else {
            val diff = (waistCm - estimatedNeck).coerceAtLeast(25.0)
            (86.010 * log10(diff / 2.54) - 70.041 * log10(heightCm / 2.54) + 36.76)
        }.coerceIn(10.0, 52.0)

        val idealMaxWaist = (heightCm * 0.5).roundToInt()

        return BodyAnalysis(
            bodyShape = shape,
            shapeDescription = desc,
            waistToHipRatio = whrRounded,
            whrStatus = whrStatus,
            waistToHeightRatio = whtrRounded,
            estimatedBodyFatPct = (bf * 10).roundToInt() / 10.0,
            idealWaistHint = "Boy/2 önerisi: ≤ $idealMaxWaist cm"
        )
    }

    fun formatDecimal(value: Double): String {
        val rounded = (value * 10).roundToInt() / 10.0
        return if (rounded == rounded.toInt().toDouble()) "${rounded.toInt()}" else "$rounded"
    }
}

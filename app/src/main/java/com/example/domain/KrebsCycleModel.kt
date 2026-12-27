package com.example.domain

import kotlin.math.roundToInt

enum class KrebsFuelMode(val label: String, val subtitle: String, val speedMultiplier: Float) {
    LIVE_LOGS(
        label = "Öğünlerim",
        subtitle = "Bugünkü karbonhidrat, yağ ve protein kayıtlarınıza göre",
        speedMultiplier = 1.0f
    ),
    GLUCOSE(
        label = "Glikoz (KH)",
        subtitle = "Hızlı glikoliz → piruvat → Asetil-CoA akışı",
        speedMultiplier = 1.25f
    ),
    FAT_OXIDATION(
        label = "Yağ Yakımı",
        subtitle = "Yağ asidi β-oksidasyonu → yoğun Asetil-CoA girişi",
        speedMultiplier = 0.82f
    ),
    EXERCISE(
        label = "Egzersiz",
        subtitle = "Yüksek oksijen ve ATP talebinde hızlanmış TCA döngüsü",
        speedMultiplier = 1.95f
    )
}

enum class KrebsCofactor(val badge: String) {
    NADH("NADH"),
    FADH2("FADH₂"),
    GTP("GTP/ATP"),
    CO2("CO₂"),
    H2O("H₂O"),
    COA("CoA-SH")
}

data class KrebsStep(
    val number: Int, // 1..8
    val shortName: String,
    val moleculeName: String,
    val carbonCount: Int,
    val fromMolecule: String,
    val fromCarbonCount: Int,
    val enzyme: String,
    val reactionType: String,
    val outputs: List<KrebsCofactor>,
    val isRateLimiting: Boolean = false,
    val cofactorVitamins: String,
    val biochemicalSummary: String,
    val metabolicLink: String
)

data class KrebsFuelMix(
    val carbsPct: Int,
    val fatPct: Int,
    val proteinPct: Int,
    val carbsG: Float,
    val fatG: Float,
    val proteinG: Float,
    val caloriesBurned: Int,
    val usingFallbackDefaults: Boolean,
    val activeSourceNote: String,
    val estimatedDailyTurns: Double,
    val estimatedDailyAtp: Int,
    val estimatedDailyCo2Mol: Double,
    val atpPerTurn: Double = 10.0,
    val atpPerGlucose: Int = 20,
    val nadhPerTurn: Int = 3,
    val fadh2PerTurn: Int = 1,
    val gtpPerTurn: Int = 1,
    val co2PerTurn: Int = 2
)

/**
 * Bilimsel olarak doğrulanmış 8 basamaklı Krebs (Sitrik Asit / TCA) Döngüsü modeli.
 * Mitokondri matriksinde her 1 Asetil-CoA (2C) turu için:
 *   3 NADH + 1 FADH₂ + 1 GTP (≈ ATP) + 2 CO₂  ≈  10 ATP (modern oksidatif fosforilasyon hesabı).
 */
object KrebsCycleModel {

    val steps: List<KrebsStep> = listOf(
        KrebsStep(
            number = 1,
            shortName = "Sitrat",
            moleculeName = "Sitrat",
            carbonCount = 6,
            fromMolecule = "Oksaloasetat + Asetil-CoA",
            fromCarbonCount = 4,
            enzyme = "Sitrat sentaz",
            reactionType = "Kondenzasyon (Geri Dönüşsüz)",
            outputs = listOf(KrebsCofactor.COA),
            isRateLimiting = true,
            cofactorVitamins = "Pantotenik asit (B5)",
            biochemicalSummary = "2 karbonlu Asetil-CoA ile 4 karbonlu oksaloasetat su (H₂O) katılımıyla birleşerek 6 karbonlu sitratı oluşturur ve döngüyü başlatır.",
            metabolicLink = "Hücrede ATP/NADH yükseldiğinde bu basamak yavaşlar; karbonhidrat, yağ ve protein yıkımının ortak giriş kapısıdır."
        ),
        KrebsStep(
            number = 2,
            shortName = "İzositrat",
            moleculeName = "İzositrat",
            carbonCount = 6,
            fromMolecule = "Sitrat",
            fromCarbonCount = 6,
            enzyme = "Akonitaz",
            reactionType = "İzomerizasyon",
            outputs = listOf(KrebsCofactor.H2O),
            isRateLimiting = false,
            cofactorVitamins = "Demir (Fe-S kümesi)",
            biochemicalSummary = "Sitrat önce cis-akonitat ara ürününe dönüşüp ardından izositrat olarak yeniden düzenlenir; molekül sonraki oksidasyona hazırlanır.",
            metabolicLink = "Demir eksikliği akonitaz enzim aktivitesini düşürerek enerji üretiminde ve egzersiz dayanıklılığında yorgunluğa zemin hazırlayabilir."
        ),
        KrebsStep(
            number = 3,
            shortName = "α-Keto.",
            moleculeName = "α-Ketoglutarat",
            carbonCount = 5,
            fromMolecule = "İzositrat",
            fromCarbonCount = 6,
            enzyme = "İzositrat dehidrogenaz",
            reactionType = "Oksidatif Dekarboksilasyon",
            outputs = listOf(KrebsCofactor.NADH, KrebsCofactor.CO2),
            isRateLimiting = true,
            cofactorVitamins = "Niasin (B3), Magnezyum (Mg²⁺)",
            biochemicalSummary = "Döngünün ilk CO₂ molekülü ve ilk NADH taşıyıcısı üretilir; molekül 6 karbondan 5 karbona iner. Ana hız belirleyici basamaktır.",
            metabolicLink = "Egzersizde ADP arttığında hızlanır; hızlı yürüyüş ve kardiyoda verdiğiniz nefesteki CO₂'nin bir kısmı burada oluşur."
        ),
        KrebsStep(
            number = 4,
            shortName = "Süks.-CoA",
            moleculeName = "Süksinil-CoA",
            carbonCount = 4,
            fromMolecule = "α-Ketoglutarat",
            fromCarbonCount = 5,
            enzyme = "α-Ketoglutarat dehidrogenaz",
            reactionType = "Oksidatif Dekarboksilasyon",
            outputs = listOf(KrebsCofactor.NADH, KrebsCofactor.CO2),
            isRateLimiting = true,
            cofactorVitamins = "B1 (Tiamin), B2, B3, B5, Lipoik asit",
            biochemicalSummary = "İkinci CO₂ çıkışı gerçekleşir ve ikinci NADH üretilir. 4 karbonlu yüksek enerjili Süksinil-CoA tiyoester bağı kurulur.",
            metabolicLink = "B vitamini kompleksi eksiklikleri karbonhidrat ve yağların mitokondride verimli yakılmasını doğrudan yavaşlatır."
        ),
        KrebsStep(
            number = 5,
            shortName = "Süksinat",
            moleculeName = "Süksinat",
            carbonCount = 4,
            fromMolecule = "Süksinil-CoA",
            fromCarbonCount = 4,
            enzyme = "Süksinil-CoA sentetaz",
            reactionType = "Substrat Düzeyinde Fosforilasyon",
            outputs = listOf(KrebsCofactor.GTP),
            isRateLimiting = false,
            cofactorVitamins = "Magnezyum (Mg²⁺), Fosfat",
            biochemicalSummary = "Süksinil-CoA'daki yüksek enerjili bağ kırılırken doğrudan 1 GTP (enerji değeri ≈ 1 ATP) sentezlenir. Döngünün tek doğrudan ATP basamağıdır.",
            metabolicLink = "Elektron taşıma zincirini beklemeden anında kullanılabilir hücre enerjisi (ATP eşdeğeri) üretir."
        ),
        KrebsStep(
            number = 6,
            shortName = "Fumarat",
            moleculeName = "Fumarat",
            carbonCount = 4,
            fromMolecule = "Süksinat",
            fromCarbonCount = 4,
            enzyme = "Süksinat dehidrogenaz",
            reactionType = "Oksidasyon (Kompleks II)",
            outputs = listOf(KrebsCofactor.FADH2),
            isRateLimiting = false,
            cofactorVitamins = "Riboflavin (B2 / FAD), Demir",
            biochemicalSummary = "Süksinat okside edilirken FADH₂ oluşur. Bu enzim iç mitokondri zarında bulunur ve doğrudan elektron taşıma zincirinin Kompleks II üyesidir.",
            metabolicLink = "Krebs döngüsü ile solunum zinciri arasındaki fiziksel köprüdür; yağ yakımından gelen FADH₂ akışı burada enerjiye katkı verir."
        ),
        KrebsStep(
            number = 7,
            shortName = "Malat",
            moleculeName = "Malat",
            carbonCount = 4,
            fromMolecule = "Fumarat",
            fromCarbonCount = 4,
            enzyme = "Fumaraz",
            reactionType = "Hidrasyon",
            outputs = listOf(KrebsCofactor.H2O),
            isRateLimiting = false,
            cofactorVitamins = "Yeterli hidrasyon (H₂O)",
            biochemicalSummary = "Fumarat çift bağına bir su (H₂O) molekülü eklenerek L-malat oluşturulur.",
            metabolicLink = "Günlük su tüketimi hücresel hacim ve enzimatik reaksiyon ortamının sürdürülebilirliği için temel destektir."
        ),
        KrebsStep(
            number = 8,
            shortName = "Oksaloas.",
            moleculeName = "Oksaloasetat",
            carbonCount = 4,
            fromMolecule = "Malat",
            fromCarbonCount = 4,
            enzyme = "Malat dehidrogenaz",
            reactionType = "Son Oksidasyon",
            outputs = listOf(KrebsCofactor.NADH),
            isRateLimiting = false,
            cofactorVitamins = "Niasin (B3 / NAD⁺)",
            biochemicalSummary = "Döngünün üçüncü ve son NADH molekülü üretilir. Yenilenen 4 karbonlu oksaloasetat yeni bir Asetil-CoA karşılamak üzere hazır olur.",
            metabolicLink = "Döngü kesintisiz döner: yeterli oksaloasetat yoksa yağ yıkımından gelen Asetil-CoA keton cisimlerine yönlendirilir."
        )
    )

    /**
     * Kullanıcının günlük beslenme ve egzersiz verilerine göre yaklaşık Asetil-CoA yakıt dağılımını
     * ve eğitim amaçlı günlük Krebs ATP/CO₂ tahminini hesaplar.
     */
    fun computeFuelMix(
        fuelMode: KrebsFuelMode,
        carbsG: Float,
        fatG: Float,
        proteinG: Float,
        caloriesConsumed: Int,
        caloriesBurned: Int,
        tdeeKcal: Int
    ): KrebsFuelMix {
        val hasLogs = (carbsG + fatG + proteinG) >= 5f
        val baseKcalExpenditure = (tdeeKcal.coerceAtLeast(1200) + caloriesBurned.coerceAtLeast(0))

        val (rawC, rawF, rawP, note, usingFallback) = when (fuelMode) {
            KrebsFuelMode.GLUCOSE -> Quintuple(72f, 18f, 10f, "Karbonhidrat ağırlıklı glikoliz simülasyonu", false)
            KrebsFuelMode.FAT_OXIDATION -> Quintuple(16f, 72f, 12f, "Düşük glikoz / β-oksidasyon simülasyonu", false)
            KrebsFuelMode.EXERCISE -> {
                val exC = if (hasLogs) (carbsG * 4f * 1.15f) else 54f
                val exF = if (hasLogs) (fatG * 9f * 0.95f) else 34f
                val exP = if (hasLogs) (proteinG * 4f * 0.65f) else 12f
                Quintuple(exC, exF, exP, "Artan oksijen ve ATP talebi simülasyonu", !hasLogs)
            }
            KrebsFuelMode.LIVE_LOGS -> {
                if (hasLogs) {
                    // Enerji katkıları (kcal eşdeğeri): KH 4, Yağ 9, Protein okside payı ~%60 * 4
                    Quintuple(
                        (carbsG * 4f).coerceAtLeast(0f),
                        (fatG * 9f).coerceAtLeast(0f),
                        (proteinG * 4f * 0.65f).coerceAtLeast(0f),
                        "Bugünkü öğün kayıtlarınızdan (${caloriesConsumed} kcal) canlı hesap",
                        false
                    )
                } else {
                    Quintuple(45f, 35f, 20f, "Henüz öğün kaydı yok — dengeli varsayılan oran gösteriliyor", true)
                }
            }
        }

        val total = (rawC + rawF + rawP).coerceAtLeast(1f)
        val cPct = ((rawC / total) * 100f).roundToInt().coerceIn(0, 100)
        val fPct = ((rawF / total) * 100f).roundToInt().coerceIn(0, 100)
        val pPct = (100 - cPct - fPct).coerceIn(0, 100)

        // Eğitim amaçlı makro-ölçek tahmin: ~1 mol ATP hidrolizi ≈ ~12 kcal biyolojik verim karşılığı
        // (1 Asetil-CoA Krebs turu = ~10 mol ATP eşdeğeri)
        val effectiveKcal = when (fuelMode) {
            KrebsFuelMode.EXERCISE -> baseKcalExpenditure + 380
            KrebsFuelMode.FAT_OXIDATION -> (baseKcalExpenditure * 0.94).roundToInt()
            else -> baseKcalExpenditure
        }
        val estimatedDailyAtpMol = (effectiveKcal / 12.0).roundToInt()
        val estimatedTurns = (estimatedDailyAtpMol / 10.0)
        val estimatedCo2Mol = estimatedTurns * 2.0

        return KrebsFuelMix(
            carbsPct = cPct,
            fatPct = fPct,
            proteinPct = pPct,
            carbsG = carbsG,
            fatG = fatG,
            proteinG = proteinG,
            caloriesBurned = caloriesBurned,
            usingFallbackDefaults = usingFallback,
            activeSourceNote = note,
            estimatedDailyTurns = estimatedTurns,
            estimatedDailyAtp = estimatedDailyAtpMol,
            estimatedDailyCo2Mol = estimatedCo2Mol
        )
    }

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}

package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.domain.Gender
import com.example.domain.MetabolismTimePoint

enum class AnatomyLayerMode(val label: String) {
    ALL("Tüm Sistem"),
    DIGESTIVE("Sindirim"),
    CIRCULATORY("Dolaşım"),
    MUSCLE_ENERGY("Kas & Enerji"),
    HORMONE("Hormon")
}

enum class AnatomyOrganId(
    val title: String,
    val systemLabel: String,
    val accent: Color
) {
    BRAIN("Beyin & Epifiz", "Hormon & Sirkadiyen", Color(0xFFA792E8)),
    THYROID("Tiroid Bezi", "Metabolik Termostat", Color(0xFF5FC4E8)),
    LUNGS("Akciğerler", "Oksijen & CO₂", Color(0xFF7EC5D8)),
    HEART("Kalp & Aort", "Dolaşım & ATP", Color(0xFFFF7A6B)),
    LIVER("Karaciğer & Safra", "Glikojen Deposu", Color(0xFF4BE0A8)),
    STOMACH("Mide", "Sindirim Odası", Color(0xFFFFB26B)),
    PANCREAS("Pankreas", "İnsülin Merkezi", Color(0xFFF0B44C)),
    INTESTINES("Bağırsak Sistemi", "Emilim & Mikrobiyota", Color(0xFFE07D5C)),
    KIDNEYS("Böbrek & Adrenal", "Kortizol & Filtrasyon", Color(0xFFDF9263)),
    MUSCLES("İskelet Kasları", "Kas Glikojeni", Color(0xFF5DD3AA))
}

data class AnatomyBodyScale(
    val headR: Float,
    val headTopY: Float,
    val chinY: Float,
    val neckW: Float,
    val shoulderY: Float,
    val shoulderHalfW: Float,
    val chestY: Float,
    val chestHalfW: Float,
    val underBustY: Float,
    val waistY: Float,
    val waistHalfW: Float,
    val hipY: Float,
    val hipHalfW: Float,
    val crotchY: Float,
    val kneeY: Float,
    val ankleY: Float,
    val floorY: Float,
    val thighHalfW: Float,
    val armHalfW: Float,
    val isMale: Boolean
)

/**
 * Computes realistic, proportionally scaled anatomical landmarks from the user's
 * actual tape measurements, height, and gender so the metabolism simulation figure
 * genuinely mirrors their body shape.
 */
fun computeAnatomyBodyScale(
    w: Float,
    h: Float,
    chestCm: Float,
    waistCm: Float,
    hipCm: Float,
    thighCm: Float,
    armCm: Float,
    inseamCm: Float,
    heightCm: Float,
    gender: Gender
): AnatomyBodyScale {
    val isMale = gender == Gender.MALE
    val floorY = h * 0.925f
    val headTopY = h * 0.048f
    val totalH = floorY - headTopY
    val s = (totalH / 760f).coerceIn(0.45f, 1.8f)

    // Keep head realistic (~7.6-7.8 heads tall human canon)
    val headR = (totalH / 15.8f).coerceIn(18f, (w * 0.088f).coerceAtLeast(18f))
    val chinY = headTopY + headR * 2.12f

    val safeHeight = heightCm.coerceIn(142.0f, 202.0f)
    val inseamRatio = (inseamCm / safeHeight).coerceIn(0.41f, 0.50f)

    val shoulderY = chinY + headR * 0.72f
    val crotchY = floorY - totalH * (inseamRatio * 0.985f)
    val torsoSpan = crotchY - shoulderY

    val chestY = shoulderY + torsoSpan * 0.27f
    val underBustY = shoulderY + torsoSpan * 0.37f
    val waistY = shoulderY + torsoSpan * (if (isMale) 0.62f else 0.58f)
    val hipY = shoulderY + torsoSpan * 0.84f
    val kneeY = crotchY + (floorY - crotchY) * 0.51f
    val ankleY = floorY - totalH * 0.036f

    // Scale widths smoothly from real cm measurements, capped to leave space for side callouts
    val maxWidthUnit = (w * 0.23f).coerceAtLeast(62f * s)
    val chestRef = if (isMale) 98f else 90f
    val waistRef = if (isMale) 84f else 70f
    val hipRef = if (isMale) 96f else 97f
    val thighRef = if (isMale) 57f else 55f
    val armRef = if (isMale) 33f else 28f

    val chestNorm = (chestCm / chestRef).coerceIn(0.76f, 1.32f)
    val waistNorm = (waistCm / waistRef).coerceIn(0.72f, 1.38f)
    val hipNorm = (hipCm / hipRef).coerceIn(0.76f, 1.34f)
    val thighNorm = (thighCm / thighRef).coerceIn(0.76f, 1.32f)
    val armNorm = (armCm / armRef).coerceIn(0.76f, 1.36f)

    val shoulderHalfW = ((if (isMale) 74f else 63f) * s * (0.65f + chestNorm * 0.35f))
        .coerceIn(maxWidthUnit * 0.62f, maxWidthUnit * 0.98f)
    val chestHalfW = ((if (isMale) 60f else 52f) * s * chestNorm)
        .coerceIn(maxWidthUnit * 0.52f, maxWidthUnit * 0.86f)
    val waistHalfW = ((if (isMale) 49f else 39.5f) * s * waistNorm)
        .coerceIn(maxWidthUnit * 0.38f, maxWidthUnit * 0.80f)
    val hipHalfW = ((if (isMale) 54f else 59f) * s * hipNorm)
        .coerceIn(maxWidthUnit * 0.50f, maxWidthUnit * 0.92f)
    val thighHalfW = (24.5f * s * thighNorm).coerceIn(13f * s, hipHalfW * 0.485f)
    val armHalfW = (13.2f * s * armNorm).coerceIn(8.5f * s, 21f * s)
    val neckW = (headR * (if (isMale) 0.56f else 0.46f))

    return AnatomyBodyScale(
        headR = headR,
        headTopY = headTopY,
        chinY = chinY,
        neckW = neckW,
        shoulderY = shoulderY,
        shoulderHalfW = shoulderHalfW,
        chestY = chestY,
        chestHalfW = chestHalfW,
        underBustY = underBustY,
        waistY = waistY,
        waistHalfW = waistHalfW,
        hipY = hipY,
        hipHalfW = hipHalfW,
        crotchY = crotchY,
        kneeY = kneeY,
        ankleY = ankleY,
        floorY = floorY,
        thighHalfW = thighHalfW,
        armHalfW = armHalfW,
        isMale = isMale
    )
}

data class OrganDetailReadout(
    val title: String,
    val metricValue: String,
    val statusBadge: String,
    val summary: String,
    val accent: Color
)

fun buildOrganReadout(organ: AnatomyOrganId, p: MetabolismTimePoint): OrganDetailReadout {
    return when (organ) {
        AnatomyOrganId.BRAIN -> OrganDetailReadout(
            title = organ.title,
            metricValue = "M %${p.melatoninPct} · K %${p.cortisolPct}",
            statusBadge = if (p.melatoninPct > p.cortisolPct) "Gece Onarımı" else "Uyanık Odak",
            summary = if (p.melatoninPct > p.cortisolPct) {
                "Melatonin baskın; beyin hücre onarımını ve derin uyku metabolizmasını yönetiyor."
            } else {
                "Kortizol ve ghrelin sinyalleri enerji kullanımını ve açlık-tokluk dengesini ayarlıyor."
            },
            accent = organ.accent
        )
        AnatomyOrganId.THYROID -> OrganDetailReadout(
            title = organ.title,
            metricValue = "${p.kcalPerHour} kcal/sa",
            statusBadge = if (p.kcalPerHour >= 115) "Hızlı Termogenez" else "Bazal Ritim",
            summary = "Bazal metabolizma hızını ve mitokondriyal ısı üretimini düzenleyen ana endokrin termostat.",
            accent = organ.accent
        )
        AnatomyOrganId.LUNGS -> OrganDetailReadout(
            title = organ.title,
            metricValue = "O₂ · ATP %${p.atpFatPct} yağ",
            statusBadge = if (p.fatBurnPct >= 60) "Yüksek Yağ Oksidasyonu" else "Dengeli Solunum",
            summary = "Yağ asitlerinin yakımı (beta-oksidasyon) yüksek oksijen ister; solunum temposu buna paralel değişir.",
            accent = organ.accent
        )
        AnatomyOrganId.HEART -> OrganDetailReadout(
            title = organ.title,
            metricValue = "${p.glucoseMgDl} mg/dL",
            statusBadge = p.stateLabel,
            summary = "Glikoz, serbest yağ asitleri ve keton cisimciklerini tüm organlara taşıyan dolaşım motoru.",
            accent = organ.accent
        )
        AnatomyOrganId.LIVER -> OrganDetailReadout(
            title = organ.title,
            metricValue = "%${p.liverGlycogenPct} Glikojen",
            statusBadge = if (p.ketonesMmol >= 0.4f) "Keton Üretimi" else if (p.liverGlycogenPct >= 75) "Dolu Rezerv" else "Aktif Dengede",
            summary = "Açlıkta kan şekerini korur; rezervler azaldığında yağ asitlerini ketonlara dönüştürerek beyne yakıt sağlar.",
            accent = organ.accent
        )
        AnatomyOrganId.STOMACH -> OrganDetailReadout(
            title = organ.title,
            metricValue = "%${p.digestionLoadPct} Yük",
            statusBadge = if (p.digestionLoadPct >= 40) "Aktif Sindirim" else "Dinlenmede",
            summary = "Besinleri mekanik ve enzimatik olarak parçalayıp ince bağırsağa kontrollü biçimde aktarır.",
            accent = organ.accent
        )
        AnatomyOrganId.PANCREAS -> OrganDetailReadout(
            title = organ.title,
            metricValue = "${p.insulinUiu} µIU/mL",
            statusBadge = if (p.insulinUiu >= 22f) "Depolama Sinyali" else if (p.insulinUiu <= 9f) "Yağ Yakım İzni" else "Dengeli Salım",
            summary = "Yüksek insülin şekeri hücreye alır ama yağ yakımını frenler; düşük seviye lipolizin kilidini açar.",
            accent = organ.accent
        )
        AnatomyOrganId.INTESTINES -> OrganDetailReadout(
            title = organ.title,
            metricValue = "Tokluk %${p.leptinPct}",
            statusBadge = if (p.digestionLoadPct >= 30) "Aktif Emilim" else "Temizlik (MMC)",
            summary = "Emilen glikoz ve amino asitleri portal toplardamar üzerinden doğrudan karaciğere taşır.",
            accent = organ.accent
        )
        AnatomyOrganId.KIDNEYS -> OrganDetailReadout(
            title = organ.title,
            metricValue = "Kortizol %${p.cortisolPct}",
            statusBadge = if (p.cortisolPct >= 60) "Yüksek Uyarım" else "Sakin Filtrasyon",
            summary = "Adrenal bezler stres ve uyanma yanıtını yönetir; böbrekler sıvı, elektrolit ve üre dengesini korur.",
            accent = organ.accent
        )
        AnatomyOrganId.MUSCLES -> OrganDetailReadout(
            title = organ.title,
            metricValue = "%${p.muscleGlycogenPct} Glikojen",
            statusBadge = if (p.fatBurnPct >= 62) "Yağ & ATP Modu" else "Glikoz Kullanımı",
            summary = "Vücudun en büyük enerji deposu; egzersiz sonrası insülin duyarlılığını artırarak şekeri hızla tüketir.",
            accent = organ.accent
        )
    }
}

fun findHitOrgan(
    tap: Offset,
    cx: Float,
    b: AnatomyBodyScale
): AnatomyOrganId? {
    val torsoSpan = b.crotchY - b.shoulderY
    val candidates = listOf(
        AnatomyOrganId.BRAIN to (Offset(cx, b.headTopY + b.headR * 0.85f) to b.headR * 1.15f),
        AnatomyOrganId.THYROID to (Offset(cx, b.chinY + (b.shoulderY - b.chinY) * 0.55f) to b.neckW * 1.25f),
        AnatomyOrganId.HEART to (Offset(cx + b.chestHalfW * 0.16f, b.chestY - torsoSpan * 0.02f) to b.chestHalfW * 0.42f),
        AnatomyOrganId.LIVER to (Offset(cx - b.chestHalfW * 0.34f, b.underBustY + torsoSpan * 0.08f) to b.chestHalfW * 0.46f),
        AnatomyOrganId.STOMACH to (Offset(cx + b.chestHalfW * 0.34f, b.underBustY + torsoSpan * 0.11f) to b.chestHalfW * 0.44f),
        AnatomyOrganId.LUNGS to (Offset(cx, b.chestY - torsoSpan * 0.06f) to b.chestHalfW * 0.88f),
        AnatomyOrganId.PANCREAS to (Offset(cx + b.waistHalfW * 0.06f, b.waistY - torsoSpan * 0.03f) to b.waistHalfW * 0.58f),
        AnatomyOrganId.INTESTINES to (Offset(cx, b.waistY + torsoSpan * 0.14f) to b.hipHalfW * 0.68f),
        AnatomyOrganId.KIDNEYS to (Offset(cx - b.waistHalfW * 0.52f, b.waistY + torsoSpan * 0.02f) to b.waistHalfW * 0.44f),
        AnatomyOrganId.MUSCLES to (Offset(cx - b.thighHalfW * 1.25f, b.crotchY + (b.kneeY - b.crotchY) * 0.48f) to b.thighHalfW * 1.6f),
        AnatomyOrganId.MUSCLES to (Offset(cx + b.thighHalfW * 1.25f, b.crotchY + (b.kneeY - b.crotchY) * 0.48f) to b.thighHalfW * 1.6f)
    )
    // Prefer closest smaller organ center first
    return candidates
        .filter { (_, pair) -> (tap - pair.first).getDistance() <= pair.second }
        .minByOrNull { (_, pair) -> (tap - pair.first).getDistance() }
        ?.first
}

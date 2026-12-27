package com.example.domain

import com.example.data.model.FoodItem
import kotlin.math.roundToInt

data class NutritionEstimate(
    val grams: Int,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val suggestedCategory: String,
    val suggestedUnit: String,
    val suggestedCuisine: String,
    val suggestedPhase: String,
    val confidenceLabel: String,
    val matchedSources: List<String>,
    val appliedNotes: List<String>
)

/**
 * Offline Turkish-aware nutrition estimator backed directly by the real
 * 17,000+ row Room SQLite food catalog. Parses quantities, units, cooking
 * methods, and multi-item meals (e.g. "2 haşlanmış yumurta ve beyaz peynir").
 */
object NutritionEstimator {

    private data class ParsedPart(
        val raw: String,
        val searchCore: String,
        val quantity: Float,
        val explicitGrams: Int?,
        val unit: String?,
        val notes: List<String>,
        val kcalMult: Float,
        val pMult: Float,
        val cMult: Float,
        val fMult: Float,
        val fiberAdd: Float
    )

    private val modifierStopwords = setOf(
        "ev", "yapimi", "anne", "usulu", "taze", "sicak", "soguk", "klasik", "sade",
        "adet", "tane", "dilim", "kase", "bardak", "kupa", "fincan", "tabak", "porsiyon",
        "avuc", "olcek", "kasik", "kasigi", "yemek", "tatli", "cay", "yk", "tk", "durum", "parca",
        "bir", "iki", "uc", "dort", "bes", "alti", "yarim", "ceyrek", "bucuk",
        "g", "gr", "gram", "ml", "lt", "litre", "kg", "ile", "ve", "yaninda", "az", "bol"
    )

    suspend fun estimate(
        rawInput: String,
        lookupFoods: suspend (queryNorm: String, limit: Int) -> List<FoodItem>
    ): NutritionEstimate? {
        val cleaned = rawInput.trim()
        if (cleaned.length < 2) return null

        val parts = cleaned
            .split(Regex("""\s*(?:\+|,|&|\bve\b|\bile\b|\byanında\b|\byaninda\b)\s*""", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .take(4)

        if (parts.isEmpty()) return null

        var totalGrams = 0f
        var totalCal = 0f
        var totalP = 0f
        var totalC = 0f
        var totalF = 0f
        var totalFib = 0f

        val matchedSources = mutableListOf<String>()
        val appliedNotes = mutableSetOf<String>()
        var exactMatches = 0
        var tokenMatches = 0

        var primaryCategory: String? = null
        var primaryCuisine: String? = null
        var primaryUnit: String? = null
        var primaryPhase: String? = null

        for (partRaw in parts) {
            val parsed = parsePart(partRaw)
            appliedNotes.addAll(parsed.notes)
            if (primaryUnit == null && parsed.unit != null) primaryUnit = parsed.unit

            val matches = findBestMatches(parsed.searchCore, lookupFoods)
            if (matches.isNotEmpty()) {
                val isStrong = matches.first().nameNormalized.contains(HealthCalculators.normalizeTurkishSearch(parsed.searchCore))
                if (isStrong) exactMatches++ else tokenMatches++

                // Weighted average of top 3 matching rows for stable realistic nutrition
                val top = matches.take(3)
                val baseGrams = top.map { it.servingGrams }.average().toFloat().coerceAtLeast(10f)
                val baseCal = top.map { it.calories }.average().toFloat()
                val baseP = top.map { it.protein.toDouble() }.average().toFloat()
                val baseC = top.map { it.carbs.toDouble() }.average().toFloat()
                val baseF = top.map { it.fat.toDouble() }.average().toFloat()
                val baseFib = top.map { it.fiber.toDouble() }.average().toFloat()

                val firstItem = top.first()
                if (primaryCategory == null) primaryCategory = firstItem.category
                if (primaryCuisine == null) primaryCuisine = firstItem.cuisine
                if (primaryPhase == null) primaryPhase = firstItem.cyclePhase
                matchedSources.add(firstItem.name.substringBefore(" —"))

                val portionMult = computePortionMultiplier(parsed, baseGrams)
                totalGrams += (parsed.explicitGrams?.toFloat() ?: (baseGrams * portionMult))
                totalCal += baseCal * portionMult * parsed.kcalMult
                totalP += baseP * portionMult * parsed.pMult
                totalC += baseC * portionMult * parsed.cMult
                totalF += baseF * portionMult * parsed.fMult
                totalFib += (baseFib * portionMult + parsed.fiberAdd).coerceAtLeast(0f)
            } else {
                // Fallback to category heuristic only if nothing in the 12,384-row DB matched
                val fb = fallbackProfile(parsed.searchCore)
                val portionMult = computePortionMultiplier(parsed, fb.grams.toFloat())
                totalGrams += (parsed.explicitGrams?.toFloat() ?: (fb.grams * portionMult))
                totalCal += fb.cal * portionMult * parsed.kcalMult
                totalP += fb.p * portionMult * parsed.pMult
                totalC += fb.c * portionMult * parsed.cMult
                totalF += fb.f * portionMult * parsed.fMult
                totalFib += (fb.fib * portionMult + parsed.fiberAdd).coerceAtLeast(0f)
                if (primaryCategory == null) primaryCategory = fb.category
            }
        }

        val confidence = when {
            exactMatches == parts.size -> "Yüksek eşleşme"
            exactMatches > 0 || tokenMatches > 0 -> "Orta eşleşme"
            else -> "Genel kategori tahmini"
        }

        val safeCal = totalCal.roundToInt().coerceAtLeast(0)
        return NutritionEstimate(
            grams = totalGrams.roundToInt().coerceAtLeast(5),
            calories = safeCal,
            protein = (totalP * 10f).roundToInt() / 10f,
            carbs = (totalC * 10f).roundToInt() / 10f,
            fat = (totalF * 10f).roundToInt() / 10f,
            fiber = (totalFib * 10f).roundToInt() / 10f,
            suggestedCategory = mapToEditorCategory(primaryCategory),
            suggestedUnit = primaryUnit ?: inferUnit(primaryCategory),
            suggestedCuisine = primaryCuisine ?: "Türk",
            suggestedPhase = primaryPhase ?: CyclePhase.FOLLICULAR.key,
            confidenceLabel = confidence,
            matchedSources = matchedSources.distinct().take(3),
            appliedNotes = appliedNotes.take(4)
        )
    }

    private suspend fun findBestMatches(
        searchCore: String,
        lookupFoods: suspend (String, Int) -> List<FoodItem>
    ): List<FoodItem> {
        val norm = HealthCalculators.normalizeTurkishSearch(searchCore)
        if (norm.length < 2) return emptyList()

        val direct = lookupFoods(norm, 12)
        if (direct.isNotEmpty()) return direct

        // Try longest meaningful words separately (handles phrases like "ev yapımı patatesli börek")
        val tokens = norm.split(Regex("""\s+"""))
            .filter { it.length >= 3 && it !in modifierStopwords }
            .sortedByDescending { it.length }

        for (i in 0 until tokens.size.coerceAtMost(3)) {
            val hits = lookupFoods(tokens[i], 12)
            if (hits.isNotEmpty()) {
                // Re-rank hits by how many query tokens they contain, preferring standard single portions
                return hits.sortedWith(
                    compareByDescending<FoodItem> { item ->
                        tokens.count { tok -> item.nameNormalized.contains(tok) }
                    }.thenBy { item ->
                        if (item.name.contains("Standart") || item.name.contains("Klasik") || item.name.contains("Orta Boy")) 0 else 1
                    }
                )
            }
        }
        return emptyList()
    }

    private fun parsePart(raw: String): ParsedPart {
        val lower = raw.lowercase()
        val norm = HealthCalculators.normalizeTurkishSearch(raw)
        val notes = mutableListOf<String>()

        var explicitGrams: Int? = null
        val gramRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(g|gr|gram|ml)\b""", RegexOption.IGNORE_CASE)
        gramRegex.find(lower)?.let { m ->
            val v = m.groupValues[1].replace(',', '.').toFloatOrNull()
            if (v != null && v > 0f) {
                explicitGrams = v.roundToInt()
                notes.add("${explicitGrams} g baz alındı")
            }
        }

        // Parse quantity
        var quantity = 1f
        when {
            norm.contains("yarim") -> {
                quantity = 0.5f
                notes.add("Yarım porsiyon")
            }
            norm.contains("ceyrek") -> {
                quantity = 0.25f
                notes.add("Çeyrek porsiyon")
            }
            norm.contains("bucuk") -> {
                val baseNum = Regex("""(\d+)""").find(norm)?.groupValues?.get(1)?.toFloatOrNull() ?: 1f
                quantity = baseNum + 0.5f
                notes.add("${HealthCalculators.formatDecimal(quantity.toDouble())}× porsiyon")
            }
            explicitGrams == null -> {
                val numMatch = Regex("""^\s*(\d+(?:[.,]\d+)?)""").find(lower)
                val parsedNum = numMatch?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull()
                when {
                    parsedNum != null && parsedNum in 0.25f..12f -> {
                        quantity = parsedNum
                        if (quantity != 1f) notes.add("${HealthCalculators.formatDecimal(quantity.toDouble())}× miktar")
                    }
                    Regex("""\biki\b""").containsMatchIn(norm) -> { quantity = 2f; notes.add("2× miktar") }
                    Regex("""\buc\b""").containsMatchIn(norm) -> { quantity = 3f; notes.add("3× miktar") }
                    Regex("""\bdort\b""").containsMatchIn(norm) -> { quantity = 4f; notes.add("4× miktar") }
                }
            }
        }

        val unit = when {
            norm.contains("dilim") -> "dilim"
            norm.contains("kase") -> "kase"
            norm.contains("bardak") || norm.contains("kupa") || norm.contains("fincan") -> "bardak"
            norm.contains("tabak") -> "tabak"
            norm.contains("yemek kas") || norm.contains(" yk") || norm.contains("tatli kas") || norm.contains(" tk") -> "yk"
            norm.contains("adet") || norm.contains("tane") -> "adet"
            norm.contains("porsiyon") -> "porsiyon"
            else -> null
        }

        var kcalMult = 1f
        var pMult = 1f
        var cMult = 1f
        var fMult = 1f
        var fiberAdd = 0f

        if (norm.contains("kizartma") || norm.contains("kizarmis")) {
            kcalMult *= 1.26f; fMult *= 1.60f; notes.add("Kızartma (+yağ)")
        }
        if (norm.contains("tereyag") || norm.contains("kremali") || norm.contains("kaymakli")) {
            kcalMult *= 1.18f; fMult *= 1.42f; notes.add("Krema/Tereyağı")
        }
        if (norm.contains("az yagli") || norm.contains("yagsiz") || norm.contains("diyet") || norm.contains("light") || norm.contains("fit")) {
            kcalMult *= 0.80f; fMult *= 0.58f; pMult *= 1.08f; notes.add("Hafif / az yağlı")
        }
        if (norm.contains("sekersiz")) {
            kcalMult *= 0.78f; cMult *= 0.52f; notes.add("Şekersiz")
        }
        if (norm.contains("bol protein") || norm.contains("proteinli")) {
            pMult *= 1.45f; kcalMult *= 1.10f; notes.add("Bol proteinli")
        }
        if (norm.contains("haslanmis") || norm.contains("buharda") || norm.contains("izgara")) {
            kcalMult *= 0.94f; fMult *= 0.84f; notes.add("Hafif pişirme")
        }
        if (norm.contains("tam bugday") || norm.contains("tam tahil") || norm.contains("kepekli") || norm.contains("yulaf")) {
            fiberAdd += 2.2f; notes.add("Yüksek lif")
        }
        if (norm.contains("buyuk")) {
            quantity *= 1.32f; notes.add("Büyük porsiyon")
        } else if (norm.contains("kucuk")) {
            quantity *= 0.72f; notes.add("Küçük porsiyon")
        }

        val coreTokens = norm
            .replace(Regex("""\d+(?:[.,]\d+)?\s*(g|gr|gram|ml)?"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.length >= 2 && it !in modifierStopwords }
        val core = coreTokens.joinToString(" ").ifBlank { norm }

        return ParsedPart(
            raw = raw,
            searchCore = core,
            quantity = quantity.coerceIn(0.25f, 12f),
            explicitGrams = explicitGrams,
            unit = unit,
            notes = notes,
            kcalMult = kcalMult,
            pMult = pMult,
            cMult = cMult,
            fMult = fMult,
            fiberAdd = fiberAdd
        )
    }

    private fun computePortionMultiplier(parsed: ParsedPart, baseGrams: Float): Float {
        if (parsed.explicitGrams != null) {
            return (parsed.explicitGrams / baseGrams.coerceAtLeast(10f)).coerceIn(0.1f, 8f)
        }
        return when (parsed.unit) {
            "yk" -> if (baseGrams <= 22f) parsed.quantity else ((15f * parsed.quantity) / baseGrams.coerceAtLeast(10f)).coerceIn(0.1f, 4f)
            else -> parsed.quantity
        }
    }

    private data class FallbackMacro(val category: String, val grams: Int, val cal: Float, val p: Float, val c: Float, val f: Float, val fib: Float)

    private fun fallbackProfile(coreNorm: String): FallbackMacro = when {
        coreNorm.contains("corba") -> FallbackMacro("Çorba", 240, 145f, 6f, 20f, 4.5f, 3f)
        coreNorm.contains("salata") -> FallbackMacro("Salata & Meze", 190, 125f, 4f, 12f, 7f, 4f)
        coreNorm.contains("tatli") || coreNorm.contains("kek") || coreNorm.contains("kurabiye") || coreNorm.contains("pasta") ->
            FallbackMacro("Tatlı", 100, 340f, 5f, 46f, 15f, 2f)
        coreNorm.contains("cay") || coreNorm.contains("kahve") || coreNorm.contains("suyu") || coreNorm.contains("smoothie") ||
            coreNorm.contains("ayran") || coreNorm.contains("soda") || coreNorm.contains("kola") || coreNorm.contains("kefir") ->
            FallbackMacro("İçecek", 250, 75f, 3f, 12f, 1.5f, 0.5f)
        coreNorm.contains("badem") || coreNorm.contains("ceviz") || coreNorm.contains("findik") || coreNorm.contains("fistik") ||
            coreNorm.contains("kaju") || coreNorm.contains("cekirdek") || coreNorm.contains("kuruyemis") || coreNorm.contains("leblebi") ->
            FallbackMacro("Kuruyemiş", 28, 168f, 5.5f, 5.5f, 14.5f, 2.5f)
        coreNorm.contains("zeytinyagi") || coreNorm.contains("tereyagi") || coreNorm.contains("yagi") || coreNorm.contains("mayonez") ->
            FallbackMacro("Yağ & Sos", 14, 118f, 0.1f, 0.2f, 13.2f, 0f)
        coreNorm.contains("ketcap") || coreNorm.contains("sos") || coreNorm.contains("hardal") || coreNorm.contains("sirke") ||
            coreNorm.contains("recel") || coreNorm.contains("bal") || coreNorm.contains("pekmez") ->
            FallbackMacro("Yağ & Sos", 18, 42f, 0.4f, 9.5f, 0.5f, 0.2f)
        coreNorm.contains("cikolata") || coreNorm.contains("cips") || coreNorm.contains("biskuvi") || coreNorm.contains("kraker") ||
            coreNorm.contains("gofret") || coreNorm.contains("dondurma") || coreNorm.contains("lokum") || coreNorm.contains("patlak") ->
            FallbackMacro("Atıştırmalık", 30, 146f, 2.2f, 16f, 8f, 1.2f)
        coreNorm.contains("whey") || coreNorm.contains("protein toz") || coreNorm.contains("protein bar") || coreNorm.contains("kolajen") ->
            FallbackMacro("Takviye", 30, 120f, 23f, 2.5f, 1.5f, 0.5f)
        coreNorm.contains("sebze") || coreNorm.contains("domates") || coreNorm.contains("salatalik") || coreNorm.contains("havuc") ||
            coreNorm.contains("marul") || coreNorm.contains("brokoli") || coreNorm.contains("ispanak") || coreNorm.contains("biber") ->
            FallbackMacro("Sebze", 120, 32f, 1.8f, 6f, 0.3f, 2.4f)
        coreNorm.contains("meyve") || coreNorm.contains("elma") || coreNorm.contains("armut") || coreNorm.contains("muz") ||
            coreNorm.contains("cilek") || coreNorm.contains("portakal") || coreNorm.contains("erik") || coreNorm.contains("uzum") ->
            FallbackMacro("Meyve", 150, 78f, 1f, 19f, 0.3f, 3f)
        coreNorm.contains("sut") || coreNorm.contains("yogurt") || coreNorm.contains("peynir") || coreNorm.contains("labne") ->
            FallbackMacro("Süt & Peynir", 100, 115f, 7.5f, 4.5f, 7.2f, 0f)
        coreNorm.contains("salam") || coreNorm.contains("sucuk") || coreNorm.contains("sosis") || coreNorm.contains("pastirma") ||
            coreNorm.contains("fume") || coreNorm.contains("tursu") || coreNorm.contains("zeytin") ->
            FallbackMacro("Şarküteri", 45, 112f, 8.2f, 1.2f, 8.4f, 0f)
        coreNorm.contains("ekmek") || coreNorm.contains("borek") || coreNorm.contains("pogaca") || coreNorm.contains("tost") ->
            FallbackMacro("Ekmek & Hamur", 90, 265f, 8f, 38f, 9f, 2.5f)
        coreNorm.contains("kahvalti") || coreNorm.contains("yumurta") || coreNorm.contains("omlet") ->
            FallbackMacro("Kahvaltılık", 140, 240f, 14f, 10f, 16f, 1.5f)
        else -> FallbackMacro("Ana Yemek", 200, 295f, 16f, 28f, 13f, 3.5f)
    }

    private fun inferUnit(category: String?): String = when {
        category == null -> "porsiyon"
        category.contains("Çorba") -> "kase"
        category.contains("İçecek") -> "bardak"
        category.contains("Salata") -> "tabak"
        category.contains("Ekmek") -> "dilim"
        category.contains("Yağ") || category.contains("Sos") || category.contains("Baharat") -> "yk"
        category.contains("Kuruyemiş") || category.contains("Tohum") || category.contains("Atıştırmalık") -> "porsiyon"
        category.contains("Takviye") -> "porsiyon"
        else -> "porsiyon"
    }

    private fun mapToEditorCategory(category: String?): String = when {
        category == null -> "Özel Tarif"
        category.contains("Kahvaltı") -> "Kahvaltılık"
        category.contains("Çorba") -> "Çorba"
        category.contains("Salata") || category.contains("Meze") -> "Salata & Meze"
        category.contains("Tatlı") -> "Tatlı"
        category.contains("Meyve") -> "Meyve"
        category.contains("Sebze") -> "Sebze"
        category.contains("Kuruyemiş") || category.contains("Tohum") -> "Kuruyemiş"
        category.contains("Süt") || category.contains("Peynir") -> "Süt & Peynir"
        category.contains("Bakliyat") || category.contains("Tahıl") -> "Bakliyat & Tahıl"
        category.contains("Atıştırmalık") || category.contains("Bisküvi") -> "Atıştırmalık"
        category.contains("Yağ") || category.contains("Sos") || category.contains("Baharat") -> "Yağ & Sos"
        category.contains("Şarküteri") || category.contains("Konserve") -> "Şarküteri"
        category.contains("Takviye") -> "Takviye"
        category.contains("Ekmek") -> "Ekmek & Hamur"
        category.contains("İçecek") -> "İçecek"
        category.contains("Ana") -> "Ana Yemek"
        else -> "Özel Tarif"
    }
}

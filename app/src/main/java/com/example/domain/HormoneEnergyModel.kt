package com.example.domain

import kotlin.math.exp
import kotlin.math.roundToInt

data class HormoneDaySnapshot(
    val day: Int,
    val phase: CyclePhase,
    /** Normalized 0..100 values for smooth charting and readable UI bars */
    val estrogenPct: Int,
    val progesteronePct: Int,
    val lhPct: Int,
    val energyPct: Int,
    val mentalFocusPct: Int,
    val metabolismDeltaKcal: Int,
    val estrogenTrend: String,
    val progesteroneTrend: String,
    val energyLabel: String,
    val appetiteNote: String,
    val workoutIntensity: String,
    val mechanismInsight: String
)

/**
 * Physiological mathematical model mapping menstrual cycle day and length
 * to normalized hormone trajectories (Estrogen, Progesterone, LH) and
 * corresponding daily energy, focus, and metabolic trends.
 */
object HormoneEnergyModel {

    private fun gaussian(x: Double, mean: Double, sigma: Double): Double {
        val z = (x - mean) / sigma
        return exp(-0.5 * z * z)
    }

    fun calculateDay(day: Int, cycleLength: Int = 28): HormoneDaySnapshot {
        val safeLen = cycleLength.coerceIn(21, 38)
        val clampedDay = ((day - 1).mod(safeLen)) + 1
        val ovDay = (safeLen - 14).coerceIn(10, 24).toDouble()
        val d = clampedDay.toDouble()
        val lutealMid = ovDay + (safeLen - ovDay) * 0.50

        // Estrogen: follicular rise -> pre-ovulatory peak -> brief dip -> secondary luteal wave
        val estRaw = 0.14 +
            0.84 * gaussian(d, ovDay - 1.0, 2.7) +
            0.44 * gaussian(d, lutealMid, 3.8) +
            0.10 * gaussian(d, 7.5, 2.5)
        val estrogen = (estRaw.coerceIn(0.08, 1.0) * 100.0).roundToInt()

        // Progesterone: very low pre-ovulation -> dominant luteal dome -> drop before menstruation
        val progRaw = if (d < ovDay) {
            0.08 + 0.04 * gaussian(d, ovDay - 0.5, 1.8)
        } else {
            0.10 + 0.88 * gaussian(d, lutealMid + 0.3, 4.1)
        }
        val progesterone = (progRaw.coerceIn(0.06, 1.0) * 100.0).roundToInt()

        // LH: sharp surge immediately preceding ovulation
        val lhRaw = 0.10 + 0.88 * gaussian(d, ovDay - 0.4, 0.95)
        val lh = (lhRaw.coerceIn(0.08, 1.0) * 100.0).roundToInt()

        // Energy: driven by rising estrogen + LH vitality, moderated by sedative/calming progesterone
        val energyRaw = (
            0.40 +
                0.48 * estRaw -
                0.15 * progRaw +
                0.14 * gaussian(d, ovDay, 2.2) -
                0.18 * gaussian(d, 2.0, 1.9) -
                0.16 * gaussian(d, safeLen.toDouble() - 0.8, 2.0)
            ).coerceIn(0.24, 0.97)
        val energy = (energyRaw * 100.0).roundToInt()

        // Mental focus tracks estrogen clarity and stabilizes post-ovulation
        val focusRaw = (
            0.42 +
                0.44 * estRaw -
                0.08 * progRaw -
                0.14 * gaussian(d, 1.8, 1.8) -
                0.12 * gaussian(d, safeLen.toDouble() - 1.0, 1.9)
            ).coerceIn(0.30, 0.96)
        val focus = (focusRaw * 100.0).roundToInt()

        // Trend compared to previous day
        val prevDay = if (clampedDay == 1) safeLen else clampedDay - 1
        val prevD = prevDay.toDouble()
        val prevEst = (0.14 +
            0.84 * gaussian(prevD, ovDay - 1.0, 2.7) +
            0.44 * gaussian(prevD, lutealMid, 3.8) +
            0.10 * gaussian(prevD, 7.5, 2.5)).coerceIn(0.08, 1.0) * 100.0
        val prevProg = (if (prevD < ovDay) {
            0.08 + 0.04 * gaussian(prevD, ovDay - 0.5, 1.8)
        } else {
            0.10 + 0.88 * gaussian(prevD, lutealMid + 0.3, 4.1)
        }).coerceIn(0.06, 1.0) * 100.0

        val estTrend = trendLabel(estrogen.toDouble(), prevEst)
        val progTrend = trendLabel(progesterone.toDouble(), prevProg)

        val phase = HealthCalculators.resolveCyclePhase(clampedDay, safeLen)

        val metabolismDelta = when (phase) {
            CyclePhase.MENSTRUAL -> 60
            CyclePhase.FOLLICULAR -> 0
            CyclePhase.OVULATION -> 20
            CyclePhase.LUTEAL -> ((progesterone / 100.0) * 160.0).roundToInt().coerceIn(80, 160)
        }

        val energyLabel = when {
            energy >= 82 -> "Zirvede"
            energy >= 66 -> "Yüksek"
            energy >= 48 -> "Dengeli"
            else -> "Dinlenme Odaklı"
        }

        val appetiteNote = when (phase) {
            CyclePhase.MENSTRUAL -> "Sıcak, demir ve magnezyum zengini öğünlere yönelim artabilir."
            CyclePhase.FOLLICULAR -> "İştah daha dengeli; hafif, taze ve protein odaklı beslenme kolaylaşır."
            CyclePhase.OVULATION -> "İştah doğal olarak hafif azalır; bol lif ve hidrasyon en verimli dönem."
            CyclePhase.LUTEAL -> "Bazal hız hafif arttığı için tatlı ve kompleks karbonhidrat isteği doğaldır."
        }

        val workoutIntensity = when (phase) {
            CyclePhase.MENSTRUAL -> "Hafif · Yürüyüş & Yoga"
            CyclePhase.FOLLICULAR -> "Orta–Yüksek · Kardiyo & Güç"
            CyclePhase.OVULATION -> "Yüksek · HIIT & Performans"
            CyclePhase.LUTEAL -> "Orta · Pilates & Direnç"
        }

        val insight = when {
            phase == CyclePhase.MENSTRUAL ->
                "Östrojen ve progesteron taban seviyesinde olduğu için vücudunuz enerjisini yenilenmeye ayırır. Sıcak çorbalar, demir ve nazik hareket enerjiyi korur."
            phase == CyclePhase.FOLLICULAR ->
                "Yükselen östrojen mitokondri aktivitesini ve insülin duyarlılığını destekler. Hem zihinsel odak hem antrenman verimi gün geçtikçe artar."
            phase == CyclePhase.OVULATION ->
                "Östrojen ve LH dalgası zirveye ulaştığında fiziksel güç, dayanıklılık ve sosyal enerji en yüksek noktasındadır. Zorlayıcı egzersizler için ideal gündesiniz."
            clampedDay >= safeLen - 3 ->
                "Progesteron ve östrojen birlikte düşüşe geçtiği için enerji yavaşlar. Kaliteli uyku, kompleks karbonhidrat, magnezyum ve sakin tempo iyi gelecektir."
            else ->
                "Baskın progesteron sakinleştirici bir denge ve hafif metabolik artış sağlar. Kan şekerini sabit tutmak gün boyu enerji dalgalanmalarını önler."
        }

        return HormoneDaySnapshot(
            day = clampedDay,
            phase = phase,
            estrogenPct = estrogen,
            progesteronePct = progesterone,
            lhPct = lh,
            energyPct = energy,
            mentalFocusPct = focus,
            metabolismDeltaKcal = metabolismDelta,
            estrogenTrend = estTrend,
            progesteroneTrend = progTrend,
            energyLabel = energyLabel,
            appetiteNote = appetiteNote,
            workoutIntensity = workoutIntensity,
            mechanismInsight = insight
        )
    }

    fun buildCycleSeries(cycleLength: Int = 28): List<HormoneDaySnapshot> {
        val safeLen = cycleLength.coerceIn(21, 38)
        return (1..safeLen).map { calculateDay(it, safeLen) }
    }

    private fun trendLabel(current: Double, previous: Double): String {
        val diff = current - previous
        return when {
            current >= 82 -> "Zirvede"
            current <= 20 && diff <= 2.0 -> "Düşük"
            diff >= 3.5 -> "Yükseliyor"
            diff <= -3.5 -> "Düşüşte"
            else -> "Dengede"
        }
    }
}

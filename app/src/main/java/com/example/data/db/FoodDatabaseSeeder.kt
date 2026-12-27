package com.example.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.HealthCalculators
import kotlin.math.roundToInt

/**
 * Deterministically seeds 17,000+ authentic meals and everyday non-meal foods
 * offline into Room SQLite inside a single fast transaction.
 */
object FoodDatabaseSeeder {

    private data class BaseDish(
        val name: String,
        val cuisine: String,
        val category: String,
        val grams: Int,
        val kcal: Int,
        val protein: Double,
        val carbs: Double,
        val fat: Double,
        val fiber: Double,
        val unit: String,
        val primaryPhase: String
    )

    private data class Variant(
        val suffix: String,
        val gramMult: Double,
        val kcalMult: Double,
        val pMult: Double,
        val cMult: Double,
        val fMult: Double,
        val fiberAdd: Double = 0.0,
        val phaseHint: String? = null
    )

    private val mainDishVariants = listOf(
        Variant("Klasik Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Yarım Porsiyon", 0.55, 0.55, 0.55, 0.55, 0.55),
        Variant("Büyük Porsiyon", 1.35, 1.35, 1.35, 1.35, 1.35),
        Variant("Ev Yapımı Az Yağlı", 1.0, 0.84, 1.04, 0.96, 0.65, 0.5, "FOLLICULAR"),
        Variant("Diyet / Fit Versiyon", 0.92, 0.76, 1.15, 0.85, 0.52, 1.4, "OVULATION"),
        Variant("Bol Proteinli", 1.12, 1.08, 1.42, 0.90, 0.92, 0.6, "OVULATION"),
        Variant("Zeytinyağlı Akdeniz", 1.0, 1.05, 0.98, 0.95, 1.20, 0.8, "MENSTRUAL"),
        Variant("Fırında Pişmiş", 0.96, 0.88, 1.03, 0.95, 0.72, 0.3, "FOLLICULAR"),
        Variant("Izgara & Buhar Sebzeli", 1.08, 0.86, 1.08, 0.90, 0.68, 2.4, "FOLLICULAR"),
        Variant("Tam Tahıllı Eşlikli", 1.05, 0.97, 1.06, 0.98, 0.88, 3.2, "LUTEAL"),
        Variant("Acı Baharatlı", 1.0, 1.02, 1.0, 1.02, 1.0, 0.5, "MENSTRUAL"),
        Variant("Yoğurt Soslu", 1.12, 1.08, 1.18, 1.06, 0.95, 0.2, "FOLLICULAR"),
        Variant("Restoran Porsiyonu", 1.22, 1.30, 1.12, 1.20, 1.45, 0.0, "LUTEAL"),
        Variant("Glutensiz Alternatif", 0.98, 0.94, 0.98, 0.94, 0.95, 1.5, "OVULATION"),
        Variant("Bol Sebzeli Hafif", 1.10, 0.85, 0.96, 0.96, 0.70, 3.1, "OVULATION"),
        Variant("Sarımsak & Zencefilli", 1.0, 0.96, 1.02, 0.98, 0.92, 0.8, "MENSTRUAL")
    )

    private val soupVariants = listOf(
        Variant("Klasik Kase", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "MENSTRUAL"),
        Variant("Küçük Kase", 0.65, 0.65, 0.65, 0.65, 0.65, 0.0, "OVULATION"),
        Variant("Büyük Kase", 1.4, 1.4, 1.4, 1.4, 1.4, 0.0, "LUTEAL"),
        Variant("Limonlu & Naneli", 1.0, 0.98, 1.0, 1.02, 0.95, 0.3, "MENSTRUAL"),
        Variant("Tam Buğday Ekmekli", 1.15, 1.28, 1.18, 1.42, 1.05, 2.1, "LUTEAL"),
        Variant("Diyet / Yağsız", 1.0, 0.78, 1.05, 0.95, 0.42, 0.6, "FOLLICULAR"),
        Variant("Zerdeçallı & Karabiberli", 1.0, 1.02, 1.0, 1.0, 1.02, 0.5, "MENSTRUAL"),
        Variant("Ev Yapımı Kemik Sulu", 1.08, 1.12, 1.32, 0.94, 1.12, 0.0, "MENSTRUAL"),
        Variant("Kremalı Restoran Usulü", 1.08, 1.35, 1.04, 1.08, 1.80, 0.0, "LUTEAL"),
        Variant("Yoğurt Terbiyeli", 1.08, 1.10, 1.22, 1.04, 1.06, 0.2, "FOLLICULAR"),
        Variant("Acı Pul Biberli", 1.0, 1.02, 1.0, 1.01, 1.03, 0.4, "MENSTRUAL"),
        Variant("Kurutulmuş Sebzeli", 1.04, 0.96, 1.04, 1.04, 0.85, 1.8, "FOLLICULAR"),
        Variant("Zeytinyağı Gezdirilmiş", 1.04, 1.18, 1.0, 1.0, 1.45, 0.0, "MENSTRUAL"),
        Variant("Glutensiz Unsuz", 0.96, 0.88, 1.0, 0.82, 0.92, 0.8, "OVULATION"),
        Variant("Krutonlu", 1.10, 1.22, 1.08, 1.34, 1.18, 0.6, "LUTEAL"),
        Variant("Bol Protein İlaveli", 1.12, 1.15, 1.48, 0.98, 0.94, 0.5, "OVULATION")
    )

    private val saladVariants = listOf(
        Variant("Klasik Tabak", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "OVULATION"),
        Variant("Yan Porsiyon", 0.55, 0.55, 0.55, 0.55, 0.55, 0.0, "FOLLICULAR"),
        Variant("Ana Öğün Büyük Kase", 1.45, 1.42, 1.48, 1.38, 1.38, 1.8, "FOLLICULAR"),
        Variant("Sossuz / Diyet", 0.95, 0.65, 1.0, 0.95, 0.28, 0.4, "OVULATION"),
        Variant("Zeytinyağı & Limonlu", 1.04, 1.12, 1.0, 1.02, 1.32, 0.2, "FOLLICULAR"),
        Variant("Avokadolu", 1.18, 1.32, 1.08, 1.12, 1.75, 2.5, "MENSTRUAL"),
        Variant("Izgara Tavuk İlaveli", 1.32, 1.48, 2.40, 1.02, 1.15, 0.0, "OVULATION"),
        Variant("Ton Balığı İlaveli", 1.30, 1.42, 2.20, 1.0, 1.18, 0.0, "MENSTRUAL"),
        Variant("Kinoa & Narlı", 1.20, 1.28, 1.24, 1.45, 1.08, 2.6, "OVULATION"),
        Variant("Ceviz & Peynirli", 1.15, 1.36, 1.28, 1.06, 1.65, 1.0, "LUTEAL"),
        Variant("Haşlanmış Yumurtalı", 1.22, 1.28, 1.55, 1.0, 1.28, 0.0, "FOLLICULAR"),
        Variant("Kabak Çekirdekli", 1.08, 1.20, 1.22, 1.04, 1.38, 1.4, "OVULATION"),
        Variant("Yoğurt Soslu Fit", 1.08, 1.02, 1.24, 1.06, 0.80, 0.3, "FOLLICULAR"),
        Variant("Nar Ekşili", 1.04, 1.10, 1.0, 1.22, 1.0, 0.2, "OVULATION"),
        Variant("Haşlanmış Nohutlu", 1.22, 1.32, 1.38, 1.56, 1.06, 3.8, "LUTEAL"),
        Variant("Taze Filizli Detoks", 1.06, 0.94, 1.08, 0.96, 0.88, 2.2, "FOLLICULAR")
    )

    private val sweetVariants = listOf(
        Variant("Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "LUTEAL"),
        Variant("Küçük Tadımlık", 0.50, 0.50, 0.50, 0.50, 0.50, 0.0, "LUTEAL"),
        Variant("Büyük Dilim", 1.40, 1.40, 1.40, 1.40, 1.40, 0.0, "LUTEAL"),
        Variant("Şekersiz / Hurmalı Fit", 0.95, 0.72, 1.08, 0.78, 0.68, 2.4, "MENSTRUAL"),
        Variant("Bitter Çikolatalı", 1.05, 1.10, 1.08, 0.96, 1.22, 1.8, "MENSTRUAL"),
        Variant("Cevizli & Tarçınlı", 1.06, 1.12, 1.12, 0.96, 1.25, 1.1, "LUTEAL"),
        Variant("Antep Fıstıklı", 1.08, 1.16, 1.18, 0.98, 1.28, 1.2, "LUTEAL"),
        Variant("Yulaflı Sağlıklı", 1.0, 0.84, 1.16, 0.92, 0.75, 2.8, "LUTEAL"),
        Variant("Az Yağlı Ev Yapımı", 0.96, 0.80, 1.04, 0.92, 0.60, 0.5, "FOLLICULAR"),
        Variant("Glutensiz Badem Unlu", 0.98, 0.96, 1.26, 0.70, 1.28, 2.0, "OVULATION"),
        Variant("Vanilya Dondurmalı", 1.25, 1.28, 1.12, 1.26, 1.32, 0.0, "LUTEAL"),
        Variant("Süzme Yoğurtlu Light", 1.08, 0.88, 1.42, 0.86, 0.68, 0.4, "FOLLICULAR"),
        Variant("Taze Meyveli", 1.12, 0.94, 1.02, 1.08, 0.82, 1.8, "OVULATION"),
        Variant("Protein İlaveli", 1.04, 0.92, 1.95, 0.82, 0.72, 0.8, "OVULATION"),
        Variant("Kakaolu & Bademli", 1.04, 1.06, 1.14, 0.92, 1.18, 1.6, "MENSTRUAL"),
        Variant("Vegan & Laktozsuz", 1.0, 0.90, 0.94, 1.02, 0.88, 1.2, "FOLLICULAR")
    )

    private val basicVariants = listOf(
        Variant("1 Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("50 g", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("100 g", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("150 g", 1.50, 1.50, 1.50, 1.50, 1.50),
        Variant("200 g", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Çiğ / Taze", 1.0, 0.98, 1.0, 1.0, 0.98, 0.4, "OVULATION"),
        Variant("Haşlanmış", 1.0, 0.96, 1.0, 0.98, 0.92, 0.2, "FOLLICULAR"),
        Variant("Buharda Pişmiş", 1.0, 0.95, 1.02, 0.98, 0.90, 0.5, "FOLLICULAR"),
        Variant("Fırınlanmış", 0.95, 1.04, 1.02, 1.02, 1.08, 0.3, "LUTEAL"),
        Variant("Izgara", 0.92, 1.02, 1.05, 0.96, 1.02, 0.0, "OVULATION"),
        Variant("Zeytinyağlı Sote", 1.05, 1.28, 1.0, 1.0, 1.65, 0.4, "MENSTRUAL"),
        Variant("Yarım Porsiyon", 0.55, 0.55, 0.55, 0.55, 0.55),
        Variant("Tuzsuz / Doğal", 1.0, 0.99, 1.0, 1.0, 1.0, 0.2, "MENSTRUAL"),
        Variant("Baharatlı / Limonlu", 1.02, 1.01, 1.0, 1.02, 1.0, 0.4, "OVULATION"),
        Variant("Yoğurtlu Servis", 1.30, 1.22, 1.32, 1.16, 1.18, 0.2, "FOLLICULAR"),
        Variant("Tam Öğün Kombin", 1.65, 1.60, 1.55, 1.60, 1.50, 1.6, "LUTEAL")
    )

    private val drinkVariants = listOf(
        Variant("Küçük Boy (200 ml)", 0.80, 0.80, 0.80, 0.80, 0.80),
        Variant("Orta Boy (300 ml)", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Büyük Boy (450 ml)", 1.45, 1.45, 1.45, 1.45, 1.45),
        Variant("Şekersiz", 1.0, 0.62, 1.0, 0.42, 0.95, 0.0, "OVULATION"),
        Variant("Yulaf Sütlü", 1.0, 0.95, 0.65, 1.22, 0.88, 0.6, "LUTEAL"),
        Variant("Badem Sütlü", 1.0, 0.68, 0.55, 0.60, 0.95, 0.4, "FOLLICULAR"),
        Variant("Laktozsuz", 1.0, 0.94, 1.0, 0.94, 0.95, 0.0, "FOLLICULAR"),
        Variant("Yağsız / Light", 1.0, 0.72, 1.05, 0.98, 0.25, 0.0, "OVULATION"),
        Variant("Buzlu", 1.0, 0.98, 1.0, 0.98, 0.98, 0.0, "OVULATION"),
        Variant("Tarçınlı", 1.0, 1.02, 1.0, 1.04, 1.0, 0.3, "LUTEAL"),
        Variant("Taze Zencefilli", 1.0, 1.03, 1.0, 1.05, 1.0, 0.2, "MENSTRUAL"),
        Variant("Naneli & Limonlu", 1.0, 1.01, 1.0, 1.03, 1.0, 0.1, "OVULATION"),
        Variant("Chia Tohumlu", 1.05, 1.24, 1.18, 1.15, 1.40, 2.8, "MENSTRUAL"),
        Variant("Protein İlaveli", 1.08, 1.45, 3.20, 1.02, 1.02, 0.4, "OVULATION"),
        Variant("Sıcak / Ilık", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "MENSTRUAL"),
        Variant("Ballı (1 tatlı kaşığı)", 1.04, 1.22, 1.0, 1.38, 1.0, 0.0, "LUTEAL")
    )

    private val breakfastVariants = listOf(
        Variant("Klasik Kahvaltı Porsiyonu", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "FOLLICULAR"),
        Variant("Yarım Porsiyon", 0.55, 0.55, 0.55, 0.55, 0.55),
        Variant("Doyurucu Büyük Porsiyon", 1.35, 1.35, 1.35, 1.35, 1.35, 0.0, "LUTEAL"),
        Variant("Az Tuzlu / Light", 0.96, 0.80, 1.06, 0.92, 0.58, 0.2, "OVULATION"),
        Variant("Tam Buğday Ekmekli", 1.18, 1.24, 1.14, 1.48, 1.02, 2.4, "LUTEAL"),
        Variant("Ekşi Mayalı Ekmekli", 1.20, 1.28, 1.16, 1.54, 1.04, 1.8, "FOLLICULAR"),
        Variant("Zeytinyağlı & Kekikli", 1.04, 1.14, 1.0, 1.0, 1.38, 0.3, "MENSTRUAL"),
        Variant("Domates & Salatalık Eşlikli", 1.28, 1.08, 1.05, 1.22, 1.02, 1.8, "OVULATION"),
        Variant("Bol Proteinli (Yumurta İlaveli)", 1.22, 1.20, 1.52, 0.95, 1.18, 0.0, "OVULATION"),
        Variant("Şekersiz / Doğal", 0.96, 0.78, 1.0, 0.68, 0.94, 0.4, "FOLLICULAR"),
        Variant("Yulaflı Fit Versiyon", 1.04, 0.92, 1.14, 1.04, 0.78, 2.6, "LUTEAL"),
        Variant("Avokadolu", 1.16, 1.28, 1.06, 1.10, 1.62, 2.4, "MENSTRUAL"),
        Variant("Cevizli & Tarçınlı", 1.08, 1.18, 1.10, 1.04, 1.34, 1.0, "LUTEAL"),
        Variant("Laktozsuz / Hafif", 1.0, 0.90, 1.02, 0.94, 0.80, 0.0, "FOLLICULAR"),
        Variant("Glutensiz Alternatif", 0.98, 0.94, 1.0, 0.92, 0.96, 1.2, "OVULATION"),
        Variant("Serpme Kahvaltı Tabağı (Küçük)", 1.45, 1.48, 1.32, 1.42, 1.52, 1.8, "LUTEAL")
    )

    private val produceVariants = listOf(
        Variant("Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "OVULATION"),
        Variant("Küçük / Yarım Porsiyon", 0.55, 0.55, 0.55, 0.55, 0.55),
        Variant("Büyük Porsiyon", 1.40, 1.40, 1.40, 1.40, 1.40),
        Variant("50 g", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("100 g", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("150 g", 1.50, 1.50, 1.50, 1.50, 1.50),
        Variant("200 g", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Çiğ / Taze", 1.0, 1.0, 1.0, 1.0, 1.0, 0.2, "OVULATION"),
        Variant("Haşlanmış", 1.0, 0.96, 1.0, 0.97, 0.95, 0.2, "FOLLICULAR"),
        Variant("Buharda Pişmiş", 1.0, 0.96, 1.0, 0.98, 0.95, 0.4, "FOLLICULAR"),
        Variant("Fırınlanmış", 0.95, 1.04, 1.0, 1.02, 1.05, 0.3, "LUTEAL"),
        Variant("Organik / Mevsim", 1.0, 1.0, 1.0, 1.0, 1.0, 0.2, "OVULATION"),
        Variant("Yıkanmış / Dilimlenmiş", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Zeytinyağı & Limonlu", 1.05, 1.24, 1.0, 1.01, 1.55, 0.2, "MENSTRUAL"),
        Variant("Tuzsuz / Doğal", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "MENSTRUAL"),
        Variant("Smoothie / Püre", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "LUTEAL")
    )

    private val nutSeedVariants = listOf(
        Variant("1 Avuç (Standart)", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "LUTEAL"),
        Variant("Yarım Avuç", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("2 Avuç", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Küçük Ölçü (10 g)", 0.36, 0.36, 0.36, 0.36, 0.36),
        Variant("25 g", 0.90, 0.90, 0.90, 0.90, 0.90),
        Variant("50 g", 1.78, 1.78, 1.78, 1.78, 1.78),
        Variant("100 g", 3.57, 3.57, 3.57, 3.57, 3.57),
        Variant("Çiğ / Kavrulmamış", 1.0, 0.98, 1.0, 1.0, 0.98, 0.2, "MENSTRUAL"),
        Variant("Fırında Kavrulmuş", 1.0, 1.03, 1.0, 1.0, 1.04, 0.0, "LUTEAL"),
        Variant("Tuzsuz / Doğal", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "OVULATION"),
        Variant("Az Tuzlu", 1.0, 1.01, 1.0, 1.0, 1.01),
        Variant("Organik / Yerli", 1.0, 1.0, 1.0, 1.0, 1.0, 0.1, "FOLLICULAR"),
        Variant("İnce Çekilmiş / Kıyılmış", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Yoğurt Üzeri Servis", 0.70, 0.70, 0.70, 0.70, 0.70, 0.0, "FOLLICULAR"),
        Variant("Salata Üzeri Servis", 0.65, 0.65, 0.65, 0.65, 0.65, 0.0, "OVULATION"),
        Variant("Yulaf Kasesi İlavesi", 0.60, 0.60, 0.60, 0.60, 0.60, 0.0, "LUTEAL")
    )

    private val dairyVariants = listOf(
        Variant("Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "FOLLICULAR"),
        Variant("Küçük / Yarım Porsiyon", 0.55, 0.55, 0.55, 0.55, 0.55),
        Variant("Büyük Porsiyon", 1.45, 1.45, 1.45, 1.45, 1.45),
        Variant("Tek Dilim / Kaşık", 0.70, 0.70, 0.70, 0.70, 0.70),
        Variant("2 Porsiyon", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Tam Yağlı", 1.0, 1.12, 0.98, 1.0, 1.25, 0.0, "MENSTRUAL"),
        Variant("Yarım Yağlı", 1.0, 0.88, 1.02, 1.0, 0.72, 0.0, "FOLLICULAR"),
        Variant("Yağsız / Light", 1.0, 0.68, 1.08, 1.02, 0.25, 0.0, "OVULATION"),
        Variant("Laktozsuz", 1.0, 0.98, 1.0, 0.96, 1.0, 0.0, "FOLLICULAR"),
        Variant("Organik / Doğal", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Az Tuzlu", 1.0, 0.99, 1.0, 1.0, 0.98, 0.0, "OVULATION"),
        Variant("Probiyotik / Fermente", 1.0, 1.0, 1.04, 0.96, 1.0, 0.0, "MENSTRUAL"),
        Variant("Köy / Çiftlik Usulü", 1.0, 1.08, 1.02, 1.0, 1.16, 0.0, "LUTEAL"),
        Variant("Yüksek Proteinli", 1.0, 1.04, 1.38, 0.90, 0.78, 0.0, "OVULATION"),
        Variant("Dilimlenmiş / Rendelenmiş", 0.80, 0.80, 0.80, 0.80, 0.80),
        Variant("Kahvaltılık Eşlikli", 1.15, 1.15, 1.15, 1.15, 1.15, 0.0, "FOLLICULAR")
    )

    private val snackVariants = listOf(
        Variant("Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "LUTEAL"),
        Variant("Küçük / Tek Tadımlık", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("Büyük Porsiyon", 1.50, 1.50, 1.50, 1.50, 1.50),
        Variant("Ara Öğün Mini Paket", 0.75, 0.75, 0.75, 0.75, 0.75),
        Variant("Paylaşımlık Büyük Boy", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Şekersiz / Stevialı", 1.0, 0.78, 1.02, 0.65, 0.90, 0.8, "OVULATION"),
        Variant("Az Yağlı / Fırınlanmış", 1.0, 0.82, 1.04, 1.06, 0.55, 0.4, "FOLLICULAR"),
        Variant("Tam Tahıllı", 1.0, 0.96, 1.08, 0.94, 0.90, 1.8, "LUTEAL"),
        Variant("Glutensiz", 1.0, 0.98, 0.96, 0.98, 0.98, 0.4, "OVULATION"),
        Variant("Vegan / Bitkisel", 1.0, 0.94, 0.95, 1.02, 0.90, 0.6, "FOLLICULAR"),
        Variant("Yüksek Proteinli", 1.0, 1.02, 1.65, 0.82, 0.84, 1.0, "OVULATION"),
        Variant("Tuzsuz / Sade", 1.0, 0.98, 1.0, 1.0, 0.96, 0.0, "MENSTRUAL"),
        Variant("Bitter / Yoğun", 1.0, 1.02, 1.08, 0.86, 1.12, 1.2, "MENSTRUAL"),
        Variant("Baharatlı", 1.0, 1.01, 1.0, 1.02, 1.0),
        Variant("Ev Yapımı", 1.0, 0.88, 1.06, 0.92, 0.80, 0.6, "FOLLICULAR"),
        Variant("Diyet / Fit Seçenek", 0.90, 0.76, 1.12, 0.84, 0.64, 1.4, "OVULATION")
    )

    private val condimentVariants = listOf(
        Variant("1 Yemek Kaşığı (Standart)", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "MENSTRUAL"),
        Variant("1 Çay Kaşığı", 0.35, 0.35, 0.35, 0.35, 0.35),
        Variant("1 Tatlı Kaşığı", 0.60, 0.60, 0.60, 0.60, 0.60),
        Variant("2 Yemek Kaşığı", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Yarım Porsiyon", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("3 Yemek Kaşığı", 3.00, 3.00, 3.00, 3.00, 3.00),
        Variant("Organik / Doğal", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Soğuk Sıkım / Sızma", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "MENSTRUAL"),
        Variant("Şekersiz / İlavesiz", 1.0, 0.80, 1.0, 0.58, 1.0, 0.2, "OVULATION"),
        Variant("Light / Az Yağlı", 1.0, 0.58, 1.0, 1.08, 0.42, 0.0, "FOLLICULAR"),
        Variant("Az Tuzlu", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "OVULATION"),
        Variant("Ev Yapımı", 1.0, 0.94, 1.0, 0.92, 0.95, 0.2, "FOLLICULAR"),
        Variant("Vegan", 1.0, 0.96, 1.0, 1.0, 0.95),
        Variant("Glutensiz", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Baharatlı / Acılı", 1.0, 1.01, 1.0, 1.02, 1.0),
        Variant("Salata Sosu Olarak", 1.25, 1.25, 1.25, 1.25, 1.25, 0.0, "OVULATION")
    )

    private val pantryGrainVariants = listOf(
        Variant("Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "LUTEAL"),
        Variant("Yarım Porsiyon", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("Büyük Porsiyon", 1.45, 1.45, 1.45, 1.45, 1.45),
        Variant("Küçük Ölçü (30 g)", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("Büyük Ölçü (100 g)", 1.65, 1.65, 1.65, 1.65, 1.65),
        Variant("Tam Tahıllı / Kepekli", 1.0, 0.96, 1.06, 0.94, 1.04, 2.2, "LUTEAL"),
        Variant("Organik / Yerli", 1.0, 1.0, 1.0, 1.0, 1.0, 0.2, "FOLLICULAR"),
        Variant("Glutensiz", 1.0, 0.98, 0.98, 0.98, 0.98, 0.6, "OVULATION"),
        Variant("Tuzsuz / Sade", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "MENSTRUAL"),
        Variant("Haşlanmış / Pişmiş", 1.50, 1.0, 1.0, 1.0, 1.0, 0.0, "FOLLICULAR"),
        Variant("Buharda Pişmiş", 1.40, 0.98, 1.0, 0.98, 0.96, 0.2, "FOLLICULAR"),
        Variant("Filizlendirilmiş", 1.10, 0.96, 1.10, 0.92, 1.0, 1.4, "OVULATION"),
        Variant("Zeytinyağlı Hazırlık", 1.08, 1.20, 1.0, 1.0, 1.65, 0.3, "MENSTRUAL"),
        Variant("Yüksek Lifli", 1.0, 0.94, 1.04, 0.90, 0.98, 3.0, "LUTEAL"),
        Variant("Salataya İlave", 0.65, 0.65, 0.65, 0.65, 0.65, 0.0, "OVULATION"),
        Variant("Çorbaya İlave", 0.45, 0.45, 0.45, 0.45, 0.45, 0.0, "MENSTRUAL")
    )

    private val deliSupplementVariants = listOf(
        Variant("Standart Porsiyon", 1.0, 1.0, 1.0, 1.0, 1.0, 0.0, "OVULATION"),
        Variant("Yarım Porsiyon", 0.50, 0.50, 0.50, 0.50, 0.50),
        Variant("Büyük Porsiyon", 1.50, 1.50, 1.50, 1.50, 1.50),
        Variant("Küçük Ölçü", 0.65, 0.65, 0.65, 0.65, 0.65),
        Variant("Çift Porsiyon", 2.00, 2.00, 2.00, 2.00, 2.00),
        Variant("Az Tuzlu", 1.0, 0.99, 1.0, 1.0, 0.98, 0.0, "MENSTRUAL"),
        Variant("Yağsız / Light", 1.0, 0.78, 1.12, 0.96, 0.48, 0.0, "OVULATION"),
        Variant("Şekersiz / Doğal", 1.0, 0.92, 1.04, 0.72, 0.96, 0.2, "FOLLICULAR"),
        Variant("Katkısız / Ev Usulü", 1.0, 0.98, 1.02, 0.94, 0.96, 0.0, "FOLLICULAR"),
        Variant("Yüksek Proteinli", 1.0, 1.06, 1.32, 0.92, 0.88, 0.0, "OVULATION"),
        Variant("Glutensiz", 1.0, 1.0, 1.0, 0.98, 1.0),
        Variant("Laktozsuz", 1.0, 0.98, 1.0, 0.94, 0.98),
        Variant("Organik", 1.0, 1.0, 1.0, 1.0, 1.0),
        Variant("Süt İle Hazırlanmış", 1.30, 1.32, 1.24, 1.36, 1.18, 0.0, "LUTEAL"),
        Variant("Sandviç / Kahvaltı Eşlikli", 0.80, 0.80, 0.80, 0.80, 0.80, 0.0, "FOLLICULAR"),
        Variant("Antrenman Sonrası", 1.20, 1.20, 1.25, 1.10, 1.05, 0.0, "OVULATION")
    )

    private fun buildBaseCatalog(): List<BaseDish> {
        val list = mutableListOf<BaseDish>()
        fun add(
            cuisine: String,
            category: String,
            phase: String,
            vararg items: Triple<String, String, IntArray>
        ) {
            // IntArray = [grams, kcal, p*10, c*10, f*10, fiber*10]
            for ((name, unit, m) in items) {
                list.add(
                    BaseDish(
                        name = name,
                        cuisine = cuisine,
                        category = category,
                        grams = m[0],
                        kcal = m[1],
                        protein = m[2] / 10.0,
                        carbs = m[3] / 10.0,
                        fat = m[4] / 10.0,
                        fiber = m[5] / 10.0,
                        unit = unit,
                        primaryPhase = phase
                    )
                )
            }
        }

        // 1. TÜRK MUTFAĞI (56 base items -> 896 rows)
        add("Türk", "Çorba", "MENSTRUAL",
            Triple("Kırmızı Mercimek Çorbası", "kase", intArrayOf(250, 165, 92, 240, 35, 58)),
            Triple("Ezogelin Çorbası", "kase", intArrayOf(250, 178, 86, 265, 42, 46)),
            Triple("Tarhana Çorbası", "kase", intArrayOf(250, 152, 62, 224, 38, 28)),
            Triple("Yayla Çorbası", "kase", intArrayOf(250, 148, 64, 168, 58, 8)),
            Triple("İşkembe Çorbası", "kase", intArrayOf(250, 210, 185, 65, 118, 4)),
            Triple("Tavuk Suyu Şehriye Çorbası", "kase", intArrayOf(250, 145, 96, 172, 42, 10)),
            Triple("Domates Çorbası", "kase", intArrayOf(250, 132, 34, 175, 52, 22)),
            Triple("Kelle Paça Çorbası", "kase", intArrayOf(250, 265, 220, 48, 174, 2))
        )
        add("Türk", "Ana Yemek", "LUTEAL",
            Triple("Adana Kebap", "porsiyon", intArrayOf(220, 480, 320, 180, 310, 22)),
            Triple("Urfa Kebap", "porsiyon", intArrayOf(220, 455, 315, 165, 290, 20)),
            Triple("İskender Kebap", "porsiyon", intArrayOf(340, 690, 340, 560, 360, 34)),
            Triple("Izgara Köfte", "porsiyon", intArrayOf(180, 350, 265, 115, 215, 14)),
            Triple("İnegöl Köfte", "porsiyon", intArrayOf(180, 338, 272, 105, 204, 12)),
            Triple("Akçaabat Köfte", "porsiyon", intArrayOf(180, 365, 260, 120, 232, 14)),
            Triple("Tantuni (Lavaş)", "dürüm", intArrayOf(220, 410, 240, 390, 175, 28)),
            Triple("Tavuk Şiş", "porsiyon", intArrayOf(200, 295, 365, 65, 130, 12)),
            Triple("Kuzu Şiş", "porsiyon", intArrayOf(200, 385, 310, 55, 265, 10)),
            Triple("Tavuk Döner Dürüm", "dürüm", intArrayOf(260, 445, 285, 420, 175, 28)),
            Triple("Et Döner Porsiyon", "porsiyon", intArrayOf(200, 420, 305, 140, 268, 12)),
            Triple("Karnıyarık", "adet", intArrayOf(240, 345, 165, 185, 228, 48)),
            Triple("İmam Bayıldı", "adet", intArrayOf(220, 215, 36, 180, 145, 58)),
            Triple("Hünkar Beğendi", "porsiyon", intArrayOf(260, 465, 245, 255, 292, 34)),
            Triple("Etli Kuru Fasulye", "porsiyon", intArrayOf(250, 325, 195, 380, 105, 112)),
            Triple("Etli Nohut Yemeği", "porsiyon", intArrayOf(250, 338, 188, 395, 115, 98)),
            Triple("Zeytinyağlı Taze Fasulye", "porsiyon", intArrayOf(200, 145, 35, 142, 84, 52)),
            Triple("Zeytinyağlı Enginar", "porsiyon", intArrayOf(200, 165, 48, 185, 78, 76)),
            Triple("Zeytinyağlı Yaprak Sarma", "6 adet", intArrayOf(150, 210, 36, 265, 102, 38)),
            Triple("Etli Biber Dolması", "2 adet", intArrayOf(240, 295, 162, 265, 134, 42)),
            Triple("Kıymalı Ispanak", "porsiyon", intArrayOf(230, 215, 148, 92, 132, 46)),
            Triple("Tas Kebabı", "porsiyon", intArrayOf(240, 345, 252, 185, 190, 28)),
            Triple("Kayseri Mantısı", "porsiyon", intArrayOf(260, 440, 192, 540, 162, 26)),
            Triple("Lahmacun", "adet", intArrayOf(140, 295, 145, 355, 105, 26)),
            Triple("Kıymalı Pide", "porsiyon", intArrayOf(250, 560, 255, 660, 210, 32)),
            Triple("Kaşarlı Pide", "porsiyon", intArrayOf(240, 595, 240, 650, 262, 24)),
            Triple("Kuşbaşılı Pide", "porsiyon", intArrayOf(260, 575, 285, 640, 224, 30)),
            Triple("İçli Köfte", "2 adet", intArrayOf(160, 370, 148, 342, 192, 36)),
            Triple("Çiğ Köfte (Dürüm)", "dürüm", intArrayOf(220, 355, 86, 590, 92, 68)),
            Triple("Bulgur Pilavı", "porsiyon", intArrayOf(180, 235, 64, 382, 62, 54)),
            Triple("Şehriyeli Pirinç Pilavı", "porsiyon", intArrayOf(180, 275, 48, 462, 76, 12)),
            Triple("Menemen", "porsiyon", intArrayOf(220, 245, 126, 118, 162, 28)),
            Triple("Sucuklu Yumurta", "porsiyon", intArrayOf(170, 390, 212, 32, 324, 4)),
            Triple("Su Böreği", "dilim", intArrayOf(160, 405, 148, 390, 210, 16)),
            Triple("Ispanaklı Kol Böreği", "dilim", intArrayOf(150, 345, 92, 362, 182, 32)),
            Triple("Gözleme (Peynirli)", "adet", intArrayOf(180, 385, 152, 430, 168, 26))
        )
        add("Türk", "Salata & Meze", "OVULATION",
            Triple("Kısır", "porsiyon", intArrayOf(160, 245, 58, 365, 85, 58)),
            Triple("Çoban Salata", "porsiyon", intArrayOf(200, 115, 22, 108, 72, 28)),
            Triple("Cacık", "kase", intArrayOf(180, 105, 58, 82, 52, 12)),
            Triple("Haydari", "porsiyon", intArrayOf(100, 185, 68, 52, 152, 8)),
            Triple("Şakşuka", "porsiyon", intArrayOf(160, 175, 24, 152, 118, 36)),
            Triple("Piyaz (Tahinli)", "porsiyon", intArrayOf(200, 285, 125, 285, 134, 72)),
            Triple("Mercimek Köftesi", "4 adet", intArrayOf(150, 235, 82, 355, 68, 64)),
            Triple("Gavurdağı Salatası", "porsiyon", intArrayOf(200, 215, 42, 128, 168, 32))
        )
        add("Türk", "Tatlı", "LUTEAL",
            Triple("Sütlaç (Fırın)", "kase", intArrayOf(180, 255, 64, 412, 68, 4)),
            Triple("Baklava (Antep Fıstıklı)", "2 dilim", intArrayOf(90, 385, 56, 428, 218, 22)),
            Triple("Kazandibi", "porsiyon", intArrayOf(150, 240, 58, 386, 68, 2)),
            Triple("Künefe", "porsiyon", intArrayOf(150, 445, 108, 540, 208, 14)),
            Triple("Aşure", "kase", intArrayOf(200, 295, 62, 542, 64, 52)),
            Triple("İrmik Helvası", "porsiyon", intArrayOf(120, 320, 54, 418, 148, 16))
        )

        // 2. AKDENİZ MUTFAĞI (42 base items -> 672 rows)
        add("Akdeniz", "Ana Yemek", "FOLLICULAR",
            Triple("Izgara Somon Fileto", "porsiyon", intArrayOf(170, 335, 345, 10, 212, 0)),
            Triple("Izgara Levrek", "porsiyon", intArrayOf(200, 245, 378, 5, 96, 0)),
            Triple("Fırın Çipura", "porsiyon", intArrayOf(210, 270, 385, 15, 118, 0)),
            Triple("Sardalya Izgara", "porsiyon", intArrayOf(150, 295, 315, 0, 185, 0)),
            Triple("Karides Güveç", "porsiyon", intArrayOf(200, 255, 295, 65, 122, 12)),
            Triple("Kalamar Izgara", "porsiyon", intArrayOf(160, 195, 280, 45, 65, 2)),
            Triple("Ahtapot Izgara", "porsiyon", intArrayOf(150, 210, 305, 38, 72, 0)),
            Triple("Sebzeli Kinoa Kasesi", "kase", intArrayOf(280, 360, 125, 450, 142, 84)),
            Triple("Nohutlu Sebze Güveç", "porsiyon", intArrayOf(260, 295, 118, 392, 102, 92)),
            Triple("Izgara Tavuk Akdeniz Bowl", "kase", intArrayOf(300, 410, 345, 340, 148, 66)),
            Triple("Fırın Sebze & Halloumi", "porsiyon", intArrayOf(240, 375, 182, 195, 255, 48)),
            Triple("Paella Deniz Ürünlü", "porsiyon", intArrayOf(280, 425, 215, 560, 122, 28)),
            Triple("Fava (Bakla Ezmesi)", "porsiyon", intArrayOf(140, 195, 96, 224, 72, 58)),
            Triple("Barbunya Pilaki", "porsiyon", intArrayOf(200, 245, 102, 302, 94, 88)),
            Triple("Bruschetta (Domatesli)", "2 dilim", intArrayOf(120, 215, 56, 285, 86, 28)),
            Triple("Zeytinyağlı Pırasa", "porsiyon", intArrayOf(200, 165, 28, 215, 78, 42)),
            Triple("Köz Biber & Keçi Peynirli Tartine", "dilim", intArrayOf(150, 275, 108, 265, 142, 34)),
            Triple("Izgara Kabak & Humus Tabak", "porsiyon", intArrayOf(220, 265, 88, 245, 148, 68)),
            Triple("Mercimekli Akdeniz Makarna", "porsiyon", intArrayOf(240, 365, 195, 520, 82, 74)),
            Triple("Akdeniz Ton Balığı Tabak", "porsiyon", intArrayOf(220, 285, 315, 118, 124, 32)),
            Triple("Fırın Patlıcan Rulo", "porsiyon", intArrayOf(210, 245, 122, 145, 152, 46)),
            Triple("Fırın Somon & Kuşkonmaz", "porsiyon", intArrayOf(230, 350, 358, 52, 204, 24)),
            Triple("İspanyol Gazpacho", "kase", intArrayOf(250, 118, 22, 138, 62, 28)),
            Triple("Kuskus & Izgara Sebze", "porsiyon", intArrayOf(230, 285, 78, 452, 78, 46))
        )
        add("Akdeniz", "Salata & Meze", "OVULATION",
            Triple("Kinoalı Akdeniz Salatası", "kase", intArrayOf(240, 295, 92, 330, 140, 62)),
            Triple("Avokado & Roka Salatası", "kase", intArrayOf(200, 240, 48, 125, 195, 68)),
            Triple("İncirli & Cevizli Keçi Peynirli Salata", "kase", intArrayOf(220, 310, 102, 225, 202, 46)),
            Triple("Pancar & Portakal Salatası", "kase", intArrayOf(210, 175, 36, 224, 82, 42)),
            Triple("Humus (Sade)", "porsiyon", intArrayOf(100, 215, 76, 175, 128, 48)),
            Triple("Enginar Kalbi Salatası", "kase", intArrayOf(200, 185, 52, 168, 108, 64)),
            Triple("Deniz Börülcesi", "porsiyon", intArrayOf(150, 115, 24, 65, 88, 32)),
            Triple("Köz Patlıcan Salatası", "porsiyon", intArrayOf(160, 135, 22, 118, 86, 42)),
            Triple("Çeri Domates & Mozzarella", "porsiyon", intArrayOf(190, 250, 145, 76, 182, 16)),
            Triple("Narenciyeli Rezene Salatası", "kase", intArrayOf(180, 145, 28, 148, 82, 46)),
            Triple("Yeşil Mercimek Salatası", "kase", intArrayOf(220, 255, 138, 320, 82, 86)),
            Triple("Kuşkonmaz & Yumurta Salatası", "kase", intArrayOf(200, 210, 125, 72, 145, 32)),
            Triple("Semizotu Yoğurtlu Salata", "kase", intArrayOf(190, 125, 62, 78, 76, 24)),
            Triple("İspanyol Tortilla Dilimi", "dilim", intArrayOf(160, 265, 108, 225, 148, 22)),
            Triple("Siyah Zeytin Tapenade", "2 yk", intArrayOf(40, 120, 10, 25, 118, 14)),
            Triple("Ahtapot Salatası", "porsiyon", intArrayOf(180, 205, 242, 62, 92, 12)),
            Triple("Bademli Brokoli Salatası", "kase", intArrayOf(200, 225, 76, 148, 152, 54)),
            Triple("Fesleğenli Kabak Carpaccio", "porsiyon", intArrayOf(170, 140, 38, 72, 108, 22))
        )

        // 3. İTALYAN MUTFAĞI (40 base items)
        add("İtalyan", "Ana Yemek", "LUTEAL",
            Triple("Spaghetti Bolonez", "porsiyon", intArrayOf(280, 445, 225, 520, 158, 36)),
            Triple("Penne Arrabbiata", "porsiyon", intArrayOf(260, 365, 118, 595, 86, 42)),
            Triple("Fettuccine Alfredo", "porsiyon", intArrayOf(270, 560, 185, 520, 305, 22)),
            Triple("Spaghetti Carbonara", "porsiyon", intArrayOf(260, 545, 228, 495, 282, 18)),
            Triple("Pesto Makarna (Genovese)", "porsiyon", intArrayOf(250, 470, 142, 510, 234, 34)),
            Triple("Lazanya (Kıymalı)", "porsiyon", intArrayOf(280, 495, 265, 420, 242, 28)),
            Triple("Ispanaklı Ricotta Ravioli", "porsiyon", intArrayOf(240, 395, 165, 445, 168, 26)),
            Triple("Mantarlı Risotto", "porsiyon", intArrayOf(260, 385, 92, 545, 142, 22)),
            Triple("Deniz Ürünlü Risotto", "porsiyon", intArrayOf(270, 410, 185, 530, 132, 18)),
            Triple("Pizza Margherita", "2 dilim", intArrayOf(210, 490, 205, 620, 178, 30)),
            Triple("Pizza Pepperoni", "2 dilim", intArrayOf(220, 575, 240, 610, 260, 28)),
            Triple("Pizza Quattro Formaggi", "2 dilim", intArrayOf(220, 595, 265, 560, 295, 22)),
            Triple("Pizza Vejetaryen", "2 dilim", intArrayOf(220, 445, 175, 600, 148, 42)),
            Triple("Gnocchi Domates Soslu", "porsiyon", intArrayOf(240, 360, 92, 625, 76, 32)),
            Triple("Tavuk Parmigiana", "porsiyon", intArrayOf(240, 455, 345, 215, 255, 20)),
            Triple("Osso Buco", "porsiyon", intArrayOf(250, 435, 365, 92, 275, 14)),
            Triple("Polenta (Peynirli)", "porsiyon", intArrayOf(220, 285, 86, 385, 108, 24)),
            Triple("Patlıcan Parmigiana", "porsiyon", intArrayOf(230, 335, 145, 198, 218, 46)),
            Triple("Calzone (Sebzeli)", "adet", intArrayOf(260, 520, 195, 625, 208, 38)),
            Triple("Focaccia (Biberiyeli)", "dilim", intArrayOf(100, 265, 64, 415, 82, 18)),
            Triple("Tortellini (Kremalı)", "porsiyon", intArrayOf(250, 465, 185, 495, 212, 22)),
            Triple("Tagliatelle Somonlu", "porsiyon", intArrayOf(260, 485, 242, 480, 216, 22)),
            Triple("Bresaola & Roka Tabak", "porsiyon", intArrayOf(140, 215, 265, 22, 108, 12)),
            Triple("Cacio e Pepe", "porsiyon", intArrayOf(240, 455, 175, 515, 198, 20))
        )
        add("İtalyan", "Çorba", "MENSTRUAL",
            Triple("Minestrone Çorbası", "kase", intArrayOf(260, 165, 68, 255, 42, 58)),
            Triple("Ribollita (Toskana Çorbası)", "kase", intArrayOf(260, 215, 92, 310, 62, 68)),
            Triple("Fesleğenli Domates Kreması", "kase", intArrayOf(240, 148, 38, 182, 68, 24)),
            Triple("Tortellini in Brodo", "kase", intArrayOf(250, 195, 105, 210, 74, 14))
        )
        add("İtalyan", "Salata & Meze", "OVULATION",
            Triple("Caprese Salatası", "porsiyon", intArrayOf(200, 265, 145, 62, 198, 16)),
            Triple("Panzanella Salatası", "kase", intArrayOf(220, 255, 58, 310, 118, 34)),
            Triple("Carpaccio (Dana)", "porsiyon", intArrayOf(130, 195, 245, 15, 102, 4)),
            Triple("Arancini (Pirinç Topu)", "2 adet", intArrayOf(150, 340, 92, 425, 148, 18)),
            Triple("Enginar Alla Romana", "porsiyon", intArrayOf(180, 175, 42, 165, 96, 68)),
            Triple("Zeytinli Grissini", "3 adet", intArrayOf(45, 175, 42, 295, 44, 16))
        )
        add("İtalyan", "Tatlı", "LUTEAL",
            Triple("Tiramisu", "dilim", intArrayOf(130, 360, 64, 345, 218, 8)),
            Triple("Panna Cotta (Meyveli)", "kase", intArrayOf(140, 265, 42, 268, 158, 6)),
            Triple("Gelato (Vanilya)", "2 top", intArrayOf(110, 210, 44, 262, 98, 0)),
            Triple("Gelato (Bitter Çikolata)", "2 top", intArrayOf(110, 225, 48, 275, 106, 18)),
            Triple("Cannoli (Ricottalı)", "adet", intArrayOf(90, 285, 62, 298, 154, 6)),
            Triple("Affogato", "kase", intArrayOf(120, 180, 34, 205, 92, 0))
        )

        // 4. JAPON MUTFAĞI (38 base items)
        add("Japon", "Ana Yemek", "FOLLICULAR",
            Triple("Somon Nigiri Sushi", "6 adet", intArrayOf(180, 290, 152, 395, 76, 12)),
            Triple("California Roll", "8 adet", intArrayOf(210, 315, 98, 465, 96, 22)),
            Triple("Somon Avocado Roll", "8 adet", intArrayOf(210, 340, 132, 420, 130, 28)),
            Triple("Spicy Tuna Roll", "8 adet", intArrayOf(200, 305, 148, 405, 88, 18)),
            Triple("Salatalık Maki (Kappa)", "8 adet", intArrayOf(150, 185, 42, 385, 12, 16)),
            Triple("Somon Sashimi", "6 dilim", intArrayOf(120, 215, 245, 0, 125, 0)),
            Triple("Ton Balığı Sashimi", "6 dilim", intArrayOf(120, 160, 295, 0, 38, 0)),
            Triple("Tavuk Teriyaki Bowl", "kase", intArrayOf(300, 465, 315, 560, 118, 26)),
            Triple("Somon Teriyaki", "porsiyon", intArrayOf(200, 375, 318, 145, 205, 6)),
            Triple("Shoyu Ramen", "kase", intArrayOf(420, 480, 215, 640, 152, 28)),
            Triple("Miso Ramen", "kase", intArrayOf(430, 520, 232, 665, 178, 36)),
            Triple("Sebzeli Udon Noodle", "kase", intArrayOf(340, 355, 105, 650, 52, 38)),
            Triple("Soba Noodle (Karabuğday)", "kase", intArrayOf(280, 295, 118, 520, 38, 46)),
            Triple("Gyudon (Dana Pirinç Kasesi)", "kase", intArrayOf(320, 525, 265, 620, 185, 18)),
            Triple("Chicken Katsu Curry", "porsiyon", intArrayOf(330, 610, 285, 680, 238, 34)),
            Triple("Okonomiyaki (Lahanalı)", "porsiyon", intArrayOf(240, 365, 145, 385, 168, 38)),
            Triple("Gyoza (Buharda Tavuk)", "6 adet", intArrayOf(150, 235, 142, 275, 76, 16)),
            Triple("Onigiri (Somonlu)", "2 adet", intArrayOf(180, 295, 108, 540, 38, 14)),
            Triple("Yakitori Tavuk Şiş", "3 şiş", intArrayOf(150, 255, 285, 82, 112, 4)),
            Triple("Karides Tempura", "5 adet", intArrayOf(160, 340, 158, 305, 174, 14)),
            Triple("Unagi Don (Yılan Balığı)", "kase", intArrayOf(290, 515, 235, 580, 205, 12)),
            Triple("Tofu Poke Bowl", "kase", intArrayOf(290, 385, 168, 495, 134, 54)),
            Triple("Somon Poke Bowl", "kase", intArrayOf(300, 445, 255, 480, 168, 42)),
            Triple("Takoyaki", "6 adet", intArrayOf(150, 285, 108, 365, 102, 12)),
            Triple("Katsu Sando", "sandviç", intArrayOf(210, 465, 225, 435, 220, 22))
        )
        add("Japon", "Çorba", "MENSTRUAL",
            Triple("Miso Çorbası (Tofu & Wakame)", "kase", intArrayOf(220, 75, 52, 74, 24, 18)),
            Triple("Deniz Yosunu Çorbası", "kase", intArrayOf(220, 62, 34, 68, 18, 22)),
            Triple("Zencefilli Mantarlı Clear Soup", "kase", intArrayOf(220, 58, 28, 76, 12, 16))
        )
        add("Japon", "Salata & Meze", "OVULATION",
            Triple("Edamame (Haşlanmış)", "kase", intArrayOf(130, 155, 142, 115, 65, 62)),
            Triple("Wakame Deniz Yosunu Salatası", "kase", intArrayOf(120, 95, 26, 112, 42, 32)),
            Triple("Sunomono (Salatalık Salatası)", "kase", intArrayOf(130, 65, 12, 118, 10, 14)),
            Triple("Agedashi Tofu", "porsiyon", intArrayOf(150, 185, 128, 98, 104, 18)),
            Triple("Hiyayakko (Soğuk Tofu)", "porsiyon", intArrayOf(150, 125, 118, 38, 68, 16)),
            Triple("Susamlı Ispanak (Goma-ae)", "kase", intArrayOf(130, 110, 48, 65, 76, 36))
        )
        add("Japon", "Tatlı", "LUTEAL",
            Triple("Matcha Mochi", "2 adet", intArrayOf(80, 195, 28, 385, 32, 12)),
            Triple("Dorayaki (Kırmızı Fasulye)", "adet", intArrayOf(95, 245, 54, 465, 42, 24)),
            Triple("Matcha Cheesecake", "dilim", intArrayOf(110, 310, 68, 285, 192, 8)),
            Triple("Kurogoma (Siyah Susam Dondurma)", "2 top", intArrayOf(100, 215, 48, 235, 112, 14))
        )

        // 5. ÇİN MUTFAĞI (34 base items)
        add("Çin", "Ana Yemek", "LUTEAL",
            Triple("Kung Pao Tavuk", "porsiyon", intArrayOf(260, 425, 285, 275, 224, 34)),
            Triple("Tatlı Ekşi Tavuk", "porsiyon", intArrayOf(260, 470, 225, 520, 192, 22)),
            Triple("Kajulu Tavuk Sote", "porsiyon", intArrayOf(250, 395, 275, 215, 218, 28)),
            Triple("Brokolili Dana Eti Sote", "porsiyon", intArrayOf(260, 355, 295, 185, 182, 42)),
            Triple("Sebzeli Chow Mein Noodle", "porsiyon", intArrayOf(270, 385, 108, 560, 132, 44)),
            Triple("Tavuklu Lo Mein", "porsiyon", intArrayOf(280, 435, 215, 540, 148, 36)),
            Triple("Yumurtalı Kızarmış Pilav", "porsiyon", intArrayOf(230, 365, 98, 520, 132, 20)),
            Triple("Karidesli Kızarmış Pilav", "porsiyon", intArrayOf(240, 385, 165, 510, 128, 22)),
            Triple("Pekin Ördeği (Krep Sarma)", "porsiyon", intArrayOf(220, 485, 265, 315, 285, 18)),
            Triple("Mapo Tofu", "porsiyon", intArrayOf(250, 295, 182, 142, 188, 38)),
            Triple("Buharda Dim Sum (Karides)", "6 adet", intArrayOf(150, 210, 138, 245, 58, 12)),
            Triple("Bao Bun (Tavuklu)", "2 adet", intArrayOf(180, 385, 185, 505, 118, 24)),
            Triple("Sebzeli Chop Suey", "porsiyon", intArrayOf(250, 225, 95, 215, 112, 48)),
            Triple("General Tso Tavuk", "porsiyon", intArrayOf(260, 520, 245, 525, 232, 22)),
            Triple("Szechuan Tavuk", "porsiyon", intArrayOf(250, 380, 275, 220, 205, 32)),
            Triple("Buharda Zencefilli Levrek", "porsiyon", intArrayOf(210, 245, 365, 42, 88, 8)),
            Triple("Mantarlı Bok Choy Sote", "porsiyon", intArrayOf(200, 145, 58, 115, 86, 38)),
            Triple("Dana Moğol Sote", "porsiyon", intArrayOf(250, 415, 285, 240, 225, 22)),
            Triple("Dan Dan Noodle", "porsiyon", intArrayOf(270, 495, 195, 540, 225, 36)),
            Triple("Chow Fun (Geniş Pirinç Noodle)", "porsiyon", intArrayOf(280, 445, 165, 610, 148, 26))
        )
        add("Çin", "Çorba", "MENSTRUAL",
            Triple("Wonton Çorbası", "kase", intArrayOf(280, 175, 108, 215, 48, 16)),
            Triple("Acı Ekşi Çorba (Hot & Sour)", "kase", intArrayOf(270, 145, 88, 152, 54, 18)),
            Triple("Mısırlı Tavuk Çorbası", "kase", intArrayOf(270, 185, 112, 224, 52, 18)),
            Triple("Çin Sebze & Tofu Çorbası", "kase", intArrayOf(260, 128, 78, 118, 52, 26))
        )
        add("Çin", "Salata & Meze", "OVULATION",
            Triple("Çin Böreği (Spring Roll)", "2 adet", intArrayOf(120, 265, 58, 315, 128, 22)),
            Triple("Susamlı Salatalık Salatası", "kase", intArrayOf(150, 95, 22, 88, 58, 18)),
            Triple("Edamame & Sarımsak", "kase", intArrayOf(140, 175, 145, 122, 78, 62)),
            Triple("Kızarmış Wonton", "4 adet", intArrayOf(100, 255, 82, 245, 138, 10)),
            Triple("Susamlı Tavuk Salatası", "kase", intArrayOf(220, 285, 235, 165, 142, 34))
        )
        add("Çin", "Tatlı", "LUTEAL",
            Triple("Susamlı Pirinç Topu (Tangyuan)", "3 adet", intArrayOf(90, 245, 42, 385, 84, 18)),
            Triple("Karamelli Muz (Buzlu)", "porsiyon", intArrayOf(120, 275, 24, 520, 68, 22)),
            Triple("Almond Jelly (Badem Tatlısı)", "kase", intArrayOf(140, 145, 38, 225, 42, 6))
        )

        // 6. KORE MUTFAĞI (30 base items)
        add("Kore", "Ana Yemek", "FOLLICULAR",
            Triple("Bibimbap (Dana & Yumurta)", "kase", intArrayOf(340, 495, 235, 620, 168, 54)),
            Triple("Sebzeli Bibimbap", "kase", intArrayOf(330, 420, 132, 650, 118, 66)),
            Triple("Bulgogi (Marine Dana)", "porsiyon", intArrayOf(210, 355, 275, 185, 188, 14)),
            Triple("Japchae (Tatlı Patates Noodle)", "porsiyon", intArrayOf(250, 335, 92, 540, 92, 38)),
            Triple("Tteokbokki (Pirinç Keki)", "porsiyon", intArrayOf(240, 395, 84, 760, 58, 24)),
            Triple("Kore Usulü Çıtır Tavuk", "porsiyon", intArrayOf(210, 465, 265, 325, 255, 14)),
            Triple("Gimbap (Sebze & Ton)", "8 adet", intArrayOf(220, 345, 138, 515, 92, 28)),
            Triple("Dakgalbi (Acılı Tavuk)", "porsiyon", intArrayOf(260, 385, 295, 285, 168, 32)),
            Triple("Kimchi Fried Rice", "porsiyon", intArrayOf(270, 410, 118, 585, 142, 34)),
            Triple("Samgyeopsal (Izgara)", "porsiyon", intArrayOf(180, 465, 245, 25, 395, 4)),
            Triple("Bossam (Haşlanmış Et & Marul)", "porsiyon", intArrayOf(230, 365, 285, 92, 238, 28)),
            Triple("Jajangmyeon (Siyah Fasulye Noodle)", "kase", intArrayOf(320, 515, 175, 725, 168, 42)),
            Triple("Kore Usulü Tofu Güveç", "kase", intArrayOf(280, 265, 182, 165, 142, 44)),
            Triple("Pajeon (Yeşil Soğan Pankeki)", "porsiyon", intArrayOf(180, 295, 86, 365, 128, 24)),
            Triple("Kimbap (Dana Bulgogi)", "8 adet", intArrayOf(230, 375, 158, 520, 112, 26)),
            Triple("Naengmyeon (Soğuk Noodle)", "kase", intArrayOf(330, 345, 125, 640, 42, 36)),
            Triple("Galbi (Izgara Kaburga)", "porsiyon", intArrayOf(200, 445, 295, 142, 298, 8))
        )
        add("Kore", "Çorba", "MENSTRUAL",
            Triple("Kimchi Jjigae", "kase", intArrayOf(300, 245, 175, 165, 122, 42)),
            Triple("Sundubu Jjigae (Yumuşak Tofu)", "kase", intArrayOf(300, 225, 168, 125, 120, 32)),
            Triple("Doenjang Jjigae (Fermente Soya)", "kase", intArrayOf(280, 185, 128, 165, 78, 38)),
            Triple("Miyeok Guk (Deniz Yosunu Çorbası)", "kase", intArrayOf(280, 145, 98, 92, 74, 24))
        )
        add("Kore", "Salata & Meze", "FOLLICULAR",
            Triple("Kimchi (Fermente Lahana)", "kase", intArrayOf(100, 35, 22, 58, 4, 24)),
            Triple("Oi Muchim (Acılı Salatalık)", "kase", intArrayOf(120, 62, 18, 92, 20, 16)),
            Triple("Kongnamul (Soya Filizi)", "kase", intArrayOf(120, 88, 62, 68, 42, 28)),
            Triple("Sigeumchi Namul (Susamlı Ispanak)", "kase", intArrayOf(120, 95, 42, 58, 62, 34)),
            Triple("Kkakdugi (Turp Kimchi)", "kase", intArrayOf(100, 42, 14, 82, 3, 22))
        )
        add("Kore", "Tatlı", "LUTEAL",
            Triple("Hotteok (Tarçınlı Pankek)", "adet", intArrayOf(100, 295, 48, 465, 98, 18)),
            Triple("Bingsu (Karpuz & Süt)", "kase", intArrayOf(180, 215, 42, 415, 38, 8)),
            Triple("Yaksik (Ballı Pirinç Tatlısı)", "porsiyon", intArrayOf(95, 265, 46, 485, 62, 22))
        )

        // 7. MEKSİKA MUTFAĞI (34 base items)
        add("Meksika", "Ana Yemek", "LUTEAL",
            Triple("Tavuk Taco (Mısır Tortilla)", "2 adet", intArrayOf(200, 355, 245, 330, 142, 46)),
            Triple("Dana Eti Taco", "2 adet", intArrayOf(210, 395, 255, 325, 184, 42)),
            Triple("Balık Taco", "2 adet", intArrayOf(210, 345, 215, 345, 134, 38)),
            Triple("Vejetaryen Fasulye Taco", "2 adet", intArrayOf(210, 320, 118, 425, 114, 84)),
            Triple("Burrito Bowl (Tavuk & Siyah Fasulye)", "kase", intArrayOf(360, 520, 325, 585, 168, 96)),
            Triple("Dana Burrito", "adet", intArrayOf(340, 610, 295, 660, 248, 72)),
            Triple("Tavuklu Quesadilla", "porsiyon", intArrayOf(230, 485, 268, 395, 246, 36)),
            Triple("Peynirli Quesadilla", "porsiyon", intArrayOf(200, 460, 185, 380, 262, 24)),
            Triple("Tavuk Fajita (Sebzeli)", "porsiyon", intArrayOf(280, 375, 305, 315, 142, 48)),
            Triple("Dana Fajita", "porsiyon", intArrayOf(280, 415, 315, 305, 186, 44)),
            Triple("Tavuk Enchilada", "2 adet", intArrayOf(260, 455, 245, 420, 212, 42)),
            Triple("Chili Con Carne", "kase", intArrayOf(280, 365, 248, 340, 145, 86)),
            Triple("Vejetaryen Chili Sin Carne", "kase", intArrayOf(280, 295, 142, 435, 76, 118)),
            Triple("Huevos Rancheros", "porsiyon", intArrayOf(250, 365, 168, 315, 192, 62)),
            Triple("Nachos (Peynir & Salsa)", "porsiyon", intArrayOf(180, 495, 142, 525, 258, 42)),
            Triple("Tostada (Tavuk & Fasulye)", "2 adet", intArrayOf(210, 385, 225, 365, 168, 56)),
            Triple("Levrek Ceviche", "porsiyon", intArrayOf(190, 225, 265, 92, 88, 28)),
            Triple("Tamales (Tavuklu)", "2 adet", intArrayOf(220, 420, 175, 495, 168, 44)),
            Triple("Karides Fajita", "porsiyon", intArrayOf(270, 335, 285, 295, 112, 46)),
            Triple("Siyah Fasulye & Avokado Wrap", "adet", intArrayOf(250, 415, 138, 495, 182, 108))
        )
        add("Meksika", "Çorba", "MENSTRUAL",
            Triple("Pozole (Mısır & Tavuk Çorbası)", "kase", intArrayOf(300, 255, 195, 285, 72, 46)),
            Triple("Meksika Tortilla Çorbası", "kase", intArrayOf(290, 235, 128, 275, 84, 48)),
            Triple("Siyah Fasulye Çorbası", "kase", intArrayOf(280, 225, 122, 345, 42, 92))
        )
        add("Meksika", "Salata & Meze", "OVULATION",
            Triple("Guacamole", "porsiyon", intArrayOf(90, 155, 20, 78, 138, 58)),
            Triple("Pico de Gallo (Taze Salsa)", "kase", intArrayOf(120, 45, 12, 92, 4, 22)),
            Triple("Meksika Mısır Salatası (Elote)", "kase", intArrayOf(170, 245, 68, 265, 132, 36)),
            Triple("Fajita Tavuk Salata Kasesi", "kase", intArrayOf(290, 345, 295, 220, 152, 62)),
            Triple("Siyah Fasulye & Mango Salatası", "kase", intArrayOf(220, 245, 88, 355, 76, 82))
        )
        add("Meksika", "Tatlı", "LUTEAL",
            Triple("Churros (Tarçınlı)", "2 adet", intArrayOf(90, 310, 42, 365, 162, 16)),
            Triple("Tres Leches Kek", "dilim", intArrayOf(130, 355, 68, 445, 168, 6)),
            Triple("Flan (Karamelli)", "porsiyon", intArrayOf(120, 220, 62, 315, 78, 0))
        )

        // 8. HİNT MUTFAĞI (34 base items)
        add("Hint", "Ana Yemek", "LUTEAL",
            Triple("Chicken Tikka Masala", "porsiyon", intArrayOf(260, 425, 285, 225, 248, 32)),
            Triple("Butter Chicken (Tereyağlı Tavuk)", "porsiyon", intArrayOf(260, 465, 275, 205, 305, 26)),
            Triple("Tandoori Tavuk", "porsiyon", intArrayOf(210, 275, 355, 62, 120, 12)),
            Triple("Chana Masala (Baharatlı Nohut)", "porsiyon", intArrayOf(260, 295, 128, 425, 84, 98)),
            Triple("Dal Makhani (Mercimek)", "porsiyon", intArrayOf(260, 335, 142, 395, 134, 88)),
            Triple("Tadka Dal (Sarı Mercimek)", "porsiyon", intArrayOf(250, 255, 138, 365, 62, 84)),
            Triple("Palak Paneer (Ispanaklı Peynir)", "porsiyon", intArrayOf(250, 345, 165, 135, 252, 46)),
            Triple("Tavuk Biryani", "porsiyon", intArrayOf(300, 465, 245, 585, 148, 34)),
            Triple("Sebzeli Biryani", "porsiyon", intArrayOf(290, 385, 98, 610, 112, 48)),
            Triple("Kuzu Rogan Josh", "porsiyon", intArrayOf(250, 425, 295, 145, 278, 26)),
            Triple("Aloo Gobi (Patates & Karnabahar)", "porsiyon", intArrayOf(240, 225, 52, 315, 88, 56)),
            Triple("Paneer Tikka", "porsiyon", intArrayOf(200, 345, 195, 92, 258, 18)),
            Triple("Masala Dosa", "adet", intArrayOf(220, 340, 78, 520, 112, 44)),
            Triple("Korma (Badem Soslu Tavuk)", "porsiyon", intArrayOf(260, 445, 265, 185, 295, 26)),
            Triple("Saag Aloo (Ispanak & Patates)", "porsiyon", intArrayOf(230, 215, 56, 265, 96, 52)),
            Triple("Rajma (Kırmızı Fasulye Köri)", "porsiyon", intArrayOf(260, 285, 132, 435, 68, 96)),
            Triple("Sarımsaklı Naan Ekmeği", "adet", intArrayOf(110, 310, 88, 495, 84, 24)),
            Triple("Tam Buğday Roti / Chapati", "adet", intArrayOf(60, 165, 52, 295, 28, 36)),
            Triple("Samosa (Sebzeli)", "2 adet", intArrayOf(130, 325, 68, 385, 162, 38)),
            Triple("Balık Köri (Hindistan Cevizli)", "porsiyon", intArrayOf(250, 365, 265, 125, 232, 22))
        )
        add("Hint", "Çorba", "MENSTRUAL",
            Triple("Mulligatawny (Mercimek & Köri)", "kase", intArrayOf(260, 195, 88, 255, 68, 52)),
            Triple("Hint Domates & Zencefil Çorbası", "kase", intArrayOf(250, 135, 32, 185, 54, 26)),
            Triple("Hindistan Cevizli Balkabağı Köri Çorba", "kase", intArrayOf(260, 215, 42, 225, 122, 44))
        )
        add("Hint", "Salata & Meze", "FOLLICULAR",
            Triple("Raita (Salatalık & Nane Yoğurt)", "kase", intArrayOf(150, 95, 48, 82, 46, 12)),
            Triple("Kachumber Salatası", "kase", intArrayOf(180, 75, 20, 125, 18, 28)),
            Triple("Hint Nohut Salatası (Chana Chaat)", "kase", intArrayOf(200, 245, 108, 365, 64, 78)),
            Triple("Papadum", "2 adet", intArrayOf(40, 135, 68, 195, 32, 22))
        )
        add("Hint", "Tatlı", "LUTEAL",
            Triple("Gulab Jamun", "2 adet", intArrayOf(100, 325, 54, 495, 118, 4)),
            Triple("Mango Lassi", "bardak", intArrayOf(250, 215, 68, 365, 48, 18)),
            Triple("Kheer (Kakuleli Sütlaç)", "kase", intArrayOf(160, 245, 62, 375, 78, 8))
        )

        // 9. ORTA DOĞU MUTFAĞI (32 base items)
        add("Orta Doğu", "Ana Yemek", "MENSTRUAL",
            Triple("Falafel (Fırınlanmış)", "5 adet", intArrayOf(150, 275, 115, 335, 108, 72)),
            Triple("Falafel Dürüm", "dürüm", intArrayOf(260, 445, 145, 560, 182, 84)),
            Triple("Tavuk Şavurma", "dürüm", intArrayOf(260, 465, 285, 435, 195, 32)),
            Triple("Et Şavurma Tabak", "porsiyon", intArrayOf(240, 435, 295, 225, 252, 28)),
            Triple("Maklube (Tavuk & Sebze)", "porsiyon", intArrayOf(310, 495, 245, 620, 165, 46)),
            Triple("Kabsa (Baharatlı Pirinç & Tavuk)", "porsiyon", intArrayOf(300, 480, 255, 585, 152, 36)),
            Triple("Kibbeh (Fırın)", "2 adet", intArrayOf(160, 340, 162, 320, 162, 38)),
            Triple("Mujadara (Mercimekli Pilav)", "porsiyon", intArrayOf(250, 325, 128, 495, 84, 88)),
            Triple("Şiş Tavuk (Lübnan Usulü)", "porsiyon", intArrayOf(210, 310, 355, 72, 145, 14)),
            Triple("Kafta Kebap", "porsiyon", intArrayOf(200, 385, 265, 105, 258, 16)),
            Triple("Kıymalı Humus Tabak", "porsiyon", intArrayOf(200, 355, 185, 215, 218, 52)),
            Triple("Labneh & Zahter Pide", "porsiyon", intArrayOf(180, 365, 122, 435, 158, 28)),
            Triple("Şakşuka (Orta Doğu)", "porsiyon", intArrayOf(230, 245, 118, 148, 156, 36)),
            Triple("Kuzu İncik & Kuskus", "porsiyon", intArrayOf(270, 465, 315, 395, 198, 32))
        )
        add("Orta Doğu", "Salata & Meze", "OVULATION",
            Triple("Tabule Salatası", "kase", intArrayOf(190, 185, 48, 215, 92, 54)),
            Triple("Fattuş Salatası", "kase", intArrayOf(210, 225, 48, 255, 118, 42)),
            Triple("Mütebbel (Tahinli Patlıcan)", "porsiyon", intArrayOf(120, 195, 46, 118, 148, 46)),
            Triple("Baba Ganuş", "porsiyon", intArrayOf(120, 155, 28, 115, 112, 42)),
            Triple("Muhammara (Cevizli Biber)", "porsiyon", intArrayOf(100, 225, 44, 152, 168, 32)),
            Triple("Nohut & Tahin Humus", "porsiyon", intArrayOf(110, 230, 82, 185, 138, 52)),
            Triple("Zahterli Zeytin Salatası", "kase", intArrayOf(150, 215, 32, 92, 185, 38)),
            Triple("Közlenmiş Karnabahar Tahinli", "porsiyon", intArrayOf(200, 235, 76, 185, 148, 52))
        )
        add("Orta Doğu", "Çorba", "MENSTRUAL",
            Triple("Lübnan Mercimek Çorbası (Shorbat Adas)", "kase", intArrayOf(260, 175, 92, 265, 38, 62)),
            Triple("Firik & Tavuk Çorbası", "kase", intArrayOf(260, 195, 118, 245, 52, 42))
        )
        add("Orta Doğu", "Tatlı", "LUTEAL",
            Triple("Hurmalı Cevizli Top", "2 adet", intArrayOf(65, 225, 44, 285, 108, 42)),
            Triple("Halawa (Susam Helvası)", "dilim", intArrayOf(50, 255, 62, 245, 148, 22)),
            Triple("Umm Ali", "kase", intArrayOf(150, 345, 78, 395, 172, 16)),
            Triple("Knafeh (Peynirli)", "dilim", intArrayOf(130, 395, 92, 485, 184, 12))
        )

        // 10. FRANSIZ MUTFAĞI (28 base items)
        add("Fransız", "Ana Yemek", "FOLLICULAR",
            Triple("Ratatouille", "porsiyon", intArrayOf(240, 175, 38, 185, 98, 58)),
            Triple("Coq au Vin (Şaraplı Tavuk)", "porsiyon", intArrayOf(250, 365, 325, 115, 192, 22)),
            Triple("Quiche Lorraine", "dilim", intArrayOf(160, 385, 148, 245, 252, 12)),
            Triple("Sebzeli Quiche", "dilim", intArrayOf(160, 315, 118, 255, 186, 26)),
            Triple("Croque Monsieur", "adet", intArrayOf(190, 445, 235, 335, 242, 18)),
            Triple("Bouillabaisse (Balık Güveç)", "kase", intArrayOf(300, 295, 285, 145, 132, 26)),
            Triple("Beef Bourguignon", "porsiyon", intArrayOf(260, 395, 315, 155, 224, 24)),
            Triple("Tavuk Cordon Bleu", "porsiyon", intArrayOf(210, 425, 305, 215, 238, 10)),
            Triple("Tuzlu Krep (Ispanak & Peynir)", "adet", intArrayOf(180, 315, 145, 285, 158, 26)),
            Triple("Galette (Karabuğday Krep)", "adet", intArrayOf(190, 335, 158, 305, 162, 34)),
            Triple("Kruvasan (Tereyağlı)", "adet", intArrayOf(75, 305, 62, 335, 162, 18)),
            Triple("Pain au Chocolat", "adet", intArrayOf(85, 345, 64, 375, 188, 22)),
            Triple("Graten Dauphinois (Patates)", "porsiyon", intArrayOf(190, 325, 68, 345, 178, 24)),
            Triple("Fırın Keçi Peynirli Tartine", "dilim", intArrayOf(150, 295, 118, 255, 162, 24))
        )
        add("Fransız", "Çorba", "MENSTRUAL",
            Triple("Fransız Soğan Çorbası", "kase", intArrayOf(270, 235, 112, 245, 102, 26)),
            Triple("Kremalı Kuşkonmaz Çorbası", "kase", intArrayOf(250, 175, 54, 165, 98, 28)),
            Triple("Balkabağı Velouté Çorbası", "kase", intArrayOf(250, 165, 38, 215, 72, 32))
        )
        add("Fransız", "Salata & Meze", "OVULATION",
            Triple("Niçoise Salatası (Ton Balıklı)", "kase", intArrayOf(290, 355, 245, 215, 188, 46)),
            Triple("Chèvre Chaud Salatası", "kase", intArrayOf(220, 320, 118, 165, 225, 36)),
            Triple("Mercimek Salatası (Puy)", "kase", intArrayOf(220, 265, 138, 315, 92, 86)),
            Triple("Taze Fasulye & Badem", "porsiyon", intArrayOf(170, 165, 48, 128, 108, 44))
        )
        add("Fransız", "Tatlı", "LUTEAL",
            Triple("Crème Brûlée", "kase", intArrayOf(120, 295, 52, 265, 188, 0)),
            Triple("Makaron", "2 adet", intArrayOf(40, 165, 26, 225, 72, 10)),
            Triple("Çikolatalı Mousse", "kase", intArrayOf(110, 285, 52, 225, 195, 24)),
            Triple("Tarte Tatin (Elmalı)", "dilim", intArrayOf(130, 315, 34, 435, 142, 22)),
            Triple("Ekler (Çikolatalı)", "adet", intArrayOf(90, 265, 54, 285, 142, 12)),
            Triple("Krep (Muz & Bitter)", "adet", intArrayOf(140, 285, 68, 385, 118, 26)),
            Triple("Madeleine", "2 adet", intArrayOf(65, 245, 38, 295, 124, 6))
        )

        // 11. AMERİKAN MUTFAĞI (30 base items)
        add("Amerikan", "Ana Yemek", "LUTEAL",
            Triple("Izgara Dana Burger", "adet", intArrayOf(240, 525, 305, 405, 265, 26)),
            Triple("Tavuk Burger", "adet", intArrayOf(230, 445, 285, 415, 182, 24)),
            Triple("Hindi Avokado Burger", "adet", intArrayOf(240, 435, 295, 365, 188, 48)),
            Triple("Vejetaryen Fasulye Burger", "adet", intArrayOf(230, 395, 158, 485, 148, 86)),
            Triple("Club Sandwich", "adet", intArrayOf(250, 510, 285, 465, 228, 32)),
            Triple("Avokado Toast & Yumurta", "dilim", intArrayOf(170, 315, 118, 265, 182, 62)),
            Triple("Barbekü Tavuk Göğsü", "porsiyon", intArrayOf(200, 315, 345, 165, 118, 8)),
            Triple("Mac and Cheese", "kase", intArrayOf(240, 475, 175, 485, 232, 18)),
            Triple("Pulled Pork / Tiftik Et Sandviç", "adet", intArrayOf(250, 515, 295, 445, 238, 22)),
            Triple("BLT Sandviç", "adet", intArrayOf(210, 425, 175, 365, 228, 28)),
            Triple("Fıstık Ezmeli Muzlu Toast", "dilim", intArrayOf(140, 295, 88, 355, 134, 42)),
            Triple("Krem Peynirli Somon Bagel", "adet", intArrayOf(210, 445, 215, 495, 176, 26)),
            Triple("Izgara Biftek & Patates", "porsiyon", intArrayOf(280, 520, 385, 315, 262, 28)),
            Triple("Philly Cheesesteak", "sandviç", intArrayOf(260, 585, 325, 465, 292, 22)),
            Triple("Mantarlı Omlet", "porsiyon", intArrayOf(190, 265, 185, 62, 182, 16)),
            Triple("Yulaflı Pancake", "3 adet", intArrayOf(180, 325, 115, 485, 92, 46)),
            Triple("Klasik Pancake (Akçaağaç Şuruplu)", "3 adet", intArrayOf(180, 395, 88, 665, 108, 16))
        )
        add("Amerikan", "Salata & Meze", "OVULATION",
            Triple("Cobb Salatası", "kase", intArrayOf(310, 425, 295, 118, 292, 44)),
            Triple("Sezar Salatası (Tavuklu)", "kase", intArrayOf(290, 415, 285, 185, 252, 32)),
            Triple("Kale & Kinoa Power Bowl", "kase", intArrayOf(280, 345, 128, 395, 148, 76)),
            Triple("Coleslaw (Lahana Salatası)", "kase", intArrayOf(150, 175, 22, 165, 112, 26)),
            Triple("Tatlı Patates Fırın Kızartması", "porsiyon", intArrayOf(160, 215, 28, 325, 84, 48)),
            Triple("Buffalo Karnabahar", "porsiyon", intArrayOf(180, 205, 48, 225, 108, 38))
        )
        add("Amerikan", "Çorba", "MENSTRUAL",
            Triple("Clam Chowder (İstiridye Çorba)", "kase", intArrayOf(260, 265, 118, 255, 128, 16)),
            Triple("Chicken Noodle Çorbası", "kase", intArrayOf(270, 155, 108, 185, 38, 18))
        )
        add("Amerikan", "Tatlı", "LUTEAL",
            Triple("Acai Smoothie Bowl", "kase", intArrayOf(260, 315, 68, 495, 102, 72)),
            Triple("Brownie", "dilim", intArrayOf(75, 305, 42, 365, 162, 24)),
            Triple("New York Cheesecake", "dilim", intArrayOf(120, 385, 68, 315, 258, 4)),
            Triple("Elmalı Turta (Apple Pie)", "dilim", intArrayOf(140, 345, 36, 485, 154, 24)),
            Triple("Fıstık Ezmeli Yulaf Bar", "adet", intArrayOf(65, 265, 82, 295, 132, 38))
        )

        // 12. TAYLAND MUTFAĞI (28 base items)
        add("Tayland", "Ana Yemek", "FOLLICULAR",
            Triple("Pad Thai (Tavuklu)", "porsiyon", intArrayOf(300, 485, 245, 585, 168, 34)),
            Triple("Pad Thai (Karidesli)", "porsiyon", intArrayOf(300, 455, 235, 580, 148, 34)),
            Triple("Yeşil Köri (Tavuklu)", "porsiyon", intArrayOf(280, 385, 235, 165, 252, 32)),
            Triple("Kırmızı Köri (Sebzeli & Tofu)", "porsiyon", intArrayOf(280, 335, 128, 215, 224, 46)),
            Triple("Massaman Köri (Dana)", "porsiyon", intArrayOf(280, 445, 245, 255, 275, 36)),
            Triple("Panang Köri", "porsiyon", intArrayOf(270, 410, 238, 175, 272, 28)),
            Triple("Pad See Ew", "porsiyon", intArrayOf(290, 465, 195, 610, 158, 32)),
            Triple("Pad Kra Pao (Fesleğenli Tavuk)", "porsiyon", intArrayOf(260, 355, 285, 225, 168, 22)),
            Triple("Tavuk Satay (Fıstık Soslu)", "4 şiş", intArrayOf(180, 365, 285, 125, 228, 22)),
            Triple("Tayland Ananaslı Kızarmış Pilav", "porsiyon", intArrayOf(280, 415, 118, 620, 134, 34)),
            Triple("Khao Soi (Köri Noodle)", "kase", intArrayOf(360, 520, 225, 540, 238, 32)),
            Triple("Drunken Noodles (Pad Kee Mao)", "porsiyon", intArrayOf(290, 445, 195, 585, 148, 36)),
            Triple("Zencefilli Tayland Tavuk Sote", "porsiyon", intArrayOf(250, 315, 285, 185, 138, 28)),
            Triple("Fıstık Soslu Tofu Bowl", "kase", intArrayOf(290, 425, 175, 455, 192, 58)),
            Triple("Larb Gai (Acılı Tavuk Kıyma)", "porsiyon", intArrayOf(200, 265, 285, 115, 118, 22)),
            Triple("Sarı Köri (Karidesli)", "porsiyon", intArrayOf(270, 355, 225, 195, 205, 28))
        )
        add("Tayland", "Çorba", "MENSTRUAL",
            Triple("Tom Yum Goong (Karides Çorba)", "kase", intArrayOf(300, 155, 168, 125, 42, 18)),
            Triple("Tom Kha Gai (Hindistan Cevizli)", "kase", intArrayOf(300, 285, 165, 145, 182, 18)),
            Triple("Tayland Sebze & Limon Çorbası", "kase", intArrayOf(280, 115, 42, 155, 38, 28))
        )
        add("Tayland", "Salata & Meze", "OVULATION",
            Triple("Som Tam (Yeşil Papaya Salatası)", "kase", intArrayOf(200, 145, 42, 225, 46, 48)),
            Triple("Mangolu Tavuk Salatası", "kase", intArrayOf(240, 295, 245, 245, 112, 38)),
            Triple("Taze Pirinç Kağıdı Rulo (Karides)", "2 adet", intArrayOf(150, 185, 125, 265, 32, 26)),
            Triple("Yum Woon Sen (Cam Noodle Salatası)", "kase", intArrayOf(230, 245, 148, 325, 62, 24)),
            Triple("Acılı Tayland Salatalık Salatası", "kase", intArrayOf(170, 105, 28, 128, 48, 22))
        )
        add("Tayland", "Tatlı", "LUTEAL",
            Triple("Mango Sticky Rice", "porsiyon", intArrayOf(200, 365, 48, 665, 92, 26)),
            Triple("Hindistan Cevizli Muz Pudingi", "kase", intArrayOf(160, 255, 32, 395, 98, 24)),
            Triple("Tayland Çaylı Panna Cotta", "kase", intArrayOf(140, 245, 44, 265, 134, 4)),
            Triple("Chia Mango Kasesi", "kase", intArrayOf(200, 235, 58, 335, 92, 68))
        )

        // 13. YUNAN MUTFAĞI (28 base items)
        add("Yunan", "Ana Yemek", "FOLLICULAR",
            Triple("Yunan Musakka", "porsiyon", intArrayOf(280, 445, 225, 265, 275, 44)),
            Triple("Tavuk Souvlaki", "porsiyon", intArrayOf(210, 315, 345, 78, 152, 12)),
            Triple("Dana Gyros Pita", "adet", intArrayOf(260, 515, 265, 465, 248, 32)),
            Triple("Tavuk Gyros Tabak", "porsiyon", intArrayOf(280, 425, 315, 325, 185, 34)),
            Triple("Spanakopita (Ispanaklı Börek)", "dilim", intArrayOf(160, 335, 108, 285, 198, 38)),
            Triple("Pastitsio", "porsiyon", intArrayOf(280, 495, 235, 465, 238, 24)),
            Triple("Gemista (Fırın Dolma)", "2 adet", intArrayOf(250, 275, 58, 365, 118, 52)),
            Triple("Stifado (Soğanlı Dana Güveç)", "porsiyon", intArrayOf(250, 365, 285, 185, 198, 32)),
            Triple("Yunan Izgara Ahtapot", "porsiyon", intArrayOf(180, 225, 315, 35, 88, 4)),
            Triple("Kleftiko (Fırın Kuzu)", "porsiyon", intArrayOf(240, 415, 295, 125, 272, 18)),
            Triple("Saganaki (Kızarmış Peynir)", "porsiyon", intArrayOf(130, 345, 195, 92, 258, 4)),
            Triple("Limonlu Tavuk & Patates", "porsiyon", intArrayOf(260, 365, 295, 265, 152, 32)),
            Triple("Gigantes Plaki (İri Fasulye)", "porsiyon", intArrayOf(240, 265, 112, 345, 94, 96)),
            Triple("Tiropita (Peynirli Börek)", "dilim", intArrayOf(150, 355, 118, 295, 212, 16))
        )
        add("Yunan", "Salata & Meze", "OVULATION",
            Triple("Yunan Salatası (Horiatiki)", "kase", intArrayOf(240, 265, 82, 125, 208, 32)),
            Triple("Tzatziki (Yunan Cacığı)", "kase", intArrayOf(150, 125, 62, 68, 82, 10)),
            Triple("Dolmadakia (Yaprak Sarma)", "6 adet", intArrayOf(150, 215, 38, 265, 105, 36)),
            Triple("Dakos (Girit Pekiği Salatası)", "porsiyon", intArrayOf(190, 295, 88, 285, 162, 46)),
            Triple("Feta & Zeytin Meze Tabak", "porsiyon", intArrayOf(140, 285, 125, 48, 242, 18)),
            Triple("Skordalia (Sarımsaklı Ezme)", "porsiyon", intArrayOf(110, 185, 28, 215, 98, 24)),
            Triple("Melitzanosalata (Patlıcan Ezme)", "porsiyon", intArrayOf(130, 145, 22, 112, 102, 36))
        )
        add("Yunan", "Çorba", "MENSTRUAL",
            Triple("Avgolemono (Limonlu Tavuk Çorba)", "kase", intArrayOf(260, 185, 125, 185, 68, 8)),
            Triple("Fasolada (Fasulye Çorbası)", "kase", intArrayOf(260, 225, 108, 315, 62, 78)),
            Triple("Fakes (Mercimek Çorbası)", "kase", intArrayOf(260, 195, 112, 265, 48, 72))
        )
        add("Yunan", "Tatlı", "LUTEAL",
            Triple("Ballı & Cevizli Yunan Yoğurdu", "kase", intArrayOf(180, 245, 142, 185, 128, 12)),
            Triple("Loukoumades (Ballı Lokma)", "4 adet", intArrayOf(100, 315, 42, 445, 134, 12)),
            Triple("Galaktoboureko", "dilim", intArrayOf(130, 355, 68, 445, 168, 8)),
            Triple("Portokalopita (Portakallı Kek)", "dilim", intArrayOf(120, 310, 52, 435, 128, 16))
        )

        // 14. DÜNYA & TEMEL GIDALAR / MEYVE / SEBZE / KAHVALTI / İÇECEK (120+ base items!)
        add("Dünya & Temel", "Temel & Meyve", "OVULATION",
            Triple("Elma (Yeşil / Kırmızı)", "orta boy", intArrayOf(150, 78, 4, 206, 2, 36)),
            Triple("Muz", "orta boy", intArrayOf(120, 106, 13, 274, 4, 31)),
            Triple("Portakal", "orta boy", intArrayOf(160, 75, 15, 188, 2, 38)),
            Triple("Mandalina", "2 adet", intArrayOf(140, 74, 11, 186, 4, 25)),
            Triple("Çilek", "kase", intArrayOf(150, 48, 10, 116, 4, 30)),
            Triple("Yaban Mersini", "kase", intArrayOf(120, 68, 9, 174, 4, 29)),
            Triple("Böğürtlen", "kase", intArrayOf(120, 52, 16, 115, 6, 64)),
            Triple("Ahududu", "kase", intArrayOf(120, 62, 14, 142, 8, 78)),
            Triple("Kivi", "2 adet", intArrayOf(140, 86, 16, 206, 7, 42)),
            Triple("Armut", "orta boy", intArrayOf(160, 91, 6, 244, 2, 50)),
            Triple("Şeftali", "orta boy", intArrayOf(150, 58, 14, 142, 4, 22)),
            Triple("Karpuz", "dilim", intArrayOf(250, 75, 15, 188, 4, 10)),
            Triple("Kavun", "dilim", intArrayOf(220, 74, 18, 180, 4, 20)),
            Triple("Üzüm (Çekirdeksiz)", "kase", intArrayOf(150, 104, 11, 272, 2, 14)),
            Triple("Nar Taneleri", "kase", intArrayOf(130, 108, 22, 244, 15, 52)),
            Triple("Ananas", "2 dilim", intArrayOf(160, 80, 9, 210, 2, 22)),
            Triple("Mango", "yarım", intArrayOf(150, 90, 12, 225, 6, 24)),
            Triple("Taze İncir", "2 adet", intArrayOf(110, 82, 8, 210, 4, 32)),
            Triple("Kuru Kayısı", "4 adet", intArrayOf(40, 96, 14, 250, 2, 29)),
            Triple("Kuru İncir", "2 adet", intArrayOf(40, 100, 13, 256, 4, 39)),
            Triple("Medine Hurması", "2 adet", intArrayOf(45, 125, 9, 338, 1, 30)),
            Triple("Avokado", "yarım", intArrayOf(85, 136, 17, 72, 125, 57)),
            Triple("Kiraz", "kase", intArrayOf(140, 88, 15, 224, 3, 29)),
            Triple("Greyfurt", "yarım", intArrayOf(150, 62, 12, 158, 2, 24))
        )
        add("Dünya & Temel", "Temel & Sebze", "FOLLICULAR",
            Triple("Brokoli", "kase", intArrayOf(140, 48, 39, 98, 5, 36)),
            Triple("Ispanak", "kase", intArrayOf(100, 23, 29, 36, 4, 22)),
            Triple("Karnabahar", "kase", intArrayOf(140, 35, 27, 70, 4, 28)),
            Triple("Kabak", "orta boy", intArrayOf(160, 27, 19, 50, 5, 16)),
            Triple("Patlıcan", "orta boy", intArrayOf(180, 45, 18, 106, 4, 54)),
            Triple("Kırmızı Biber (Kapya)", "orta boy", intArrayOf(120, 37, 12, 72, 4, 25)),
            Triple("Salatalık", "orta boy", intArrayOf(140, 22, 9, 50, 2, 7)),
            Triple("Domates", "orta boy", intArrayOf(140, 25, 12, 55, 3, 17)),
            Triple("Havuç", "orta boy", intArrayOf(100, 41, 9, 96, 2, 28)),
            Triple("Pancar", "orta boy", intArrayOf(130, 56, 21, 125, 2, 36)),
            Triple("Tatlı Patates", "orta boy", intArrayOf(160, 138, 26, 322, 1, 48)),
            Triple("Haşlanmış Patates", "orta boy", intArrayOf(160, 139, 30, 322, 2, 29)),
            Triple("Kuşkonmaz", "porsiyon", intArrayOf(120, 24, 26, 46, 2, 25)),
            Triple("Brüksel Lahanası", "kase", intArrayOf(130, 56, 44, 116, 4, 50)),
            Triple("Roka & Yeşillik Karışımı", "kase", intArrayOf(80, 20, 21, 30, 5, 14)),
            Triple("Kültür Mantarı", "kase", intArrayOf(120, 26, 37, 40, 4, 12)),
            Triple("Kereviz Sapı", "porsiyon", intArrayOf(100, 16, 7, 30, 2, 16)),
            Triple("Kırmızı Lahana", "kase", intArrayOf(100, 31, 14, 74, 2, 21))
        )
        add("Dünya & Temel", "Protein & Süt", "FOLLICULAR",
            Triple("Haşlanmış Yumurta", "adet", intArrayOf(55, 78, 63, 6, 53, 0)),
            Triple("Yumurta Beyazı", "2 adet", intArrayOf(66, 34, 72, 4, 1, 0)),
            Triple("Süzme Yoğurt", "kase", intArrayOf(150, 145, 135, 58, 75, 0)),
            Triple("Ev Yoğurdu", "kase", intArrayOf(200, 126, 72, 92, 66, 0)),
            Triple("Sade Kefir", "bardak", intArrayOf(220, 132, 74, 96, 68, 0)),
            Triple("Lor Peyniri", "porsiyon", intArrayOf(100, 98, 125, 34, 38, 0)),
            Triple("Beyaz Peynir (Yarım Yağlı)", "dilim", intArrayOf(40, 88, 64, 8, 64, 0)),
            Triple("Kaşar Peyniri", "dilim", intArrayOf(30, 102, 74, 6, 78, 0)),
            Triple("Cottage Cheese", "kase", intArrayOf(150, 148, 168, 52, 62, 0)),
            Triple("Izgara Tavuk Göğsü", "porsiyon", intArrayOf(150, 248, 465, 0, 54, 0)),
            Triple("Izgara Hindi Göğsü", "porsiyon", intArrayOf(150, 210, 445, 0, 28, 0)),
            Triple("Dana Bonfile (Izgara)", "porsiyon", intArrayOf(150, 285, 405, 0, 130, 0)),
            Triple("Ton Balığı (Suda)", "kutu", intArrayOf(100, 116, 255, 0, 10, 0)),
            Triple("Tofu (Sert)", "porsiyon", intArrayOf(120, 138, 145, 22, 82, 18)),
            Triple("Haşlanmış Nohut", "su bardağı", intArrayOf(160, 265, 142, 440, 42, 122)),
            Triple("Haşlanmış Yeşil Mercimek", "su bardağı", intArrayOf(170, 198, 152, 342, 7, 134)),
            Triple("Haşlanmış Kuru Fasulye", "su bardağı", intArrayOf(170, 216, 148, 390, 9, 108)),
            Triple("Haşlanmış Kinoa", "su bardağı", intArrayOf(170, 204, 75, 362, 32, 48))
        )
        add("Dünya & Temel", "Kuruyemiş & Tahıl", "LUTEAL",
            Triple("Çiğ Badem", "avuç", intArrayOf(28, 162, 60, 61, 140, 35)),
            Triple("Ceviz İçi", "avuç", intArrayOf(28, 183, 43, 38, 183, 19)),
            Triple("Çiğ Fındık", "avuç", intArrayOf(28, 176, 42, 47, 170, 27)),
            Triple("Antep Fıstığı", "avuç", intArrayOf(28, 159, 58, 79, 128, 29)),
            Triple("Kaju Fıstığı", "avuç", intArrayOf(28, 155, 51, 86, 123, 9)),
            Triple("Kabak Çekirdeği", "2 yk", intArrayOf(25, 140, 75, 27, 123, 15)),
            Triple("Chia Tohumu", "1 yk", intArrayOf(15, 73, 25, 63, 46, 51)),
            Triple("Keten Tohumu", "1 yk", intArrayOf(12, 64, 22, 35, 51, 33)),
            Triple("Yulaf Ezmesi", "4 yk", intArrayOf(40, 152, 54, 268, 28, 42)),
            Triple("Tam Buğday Ekmeği", "dilim", intArrayOf(35, 86, 36, 152, 12, 24)),
            Triple("Ekşi Mayalı Ekmek", "dilim", intArrayOf(45, 118, 44, 224, 10, 16)),
            Triple("Karabuğday (Haşlanmış)", "su bardağı", intArrayOf(165, 155, 57, 330, 10, 45)),
            Triple("Esmer Pirinç (Haşlanmış)", "su bardağı", intArrayOf(175, 195, 44, 412, 16, 31)),
            Triple("Tahin", "1 yk", intArrayOf(15, 89, 26, 32, 81, 14)),
            Triple("Fıstık Ezmesi (Şekersiz)", "1 yk", intArrayOf(16, 94, 40, 31, 80, 11)),
            Triple("Bitter Çikolata (%70)", "2 kare", intArrayOf(20, 118, 16, 92, 84, 22)),
            Triple("Granola (Şekersiz)", "porsiyon", intArrayOf(45, 195, 48, 265, 78, 38)),
            Triple("Sade Pirinç Patlağı", "2 adet", intArrayOf(18, 70, 14, 148, 6, 6))
        )
        add("Dünya & Temel", "İçecek", "MENSTRUAL",
            Triple("Türk Kahvesi", "fincan", intArrayOf(70, 6, 2, 10, 0, 0)),
            Triple("Filtre Kahve", "kupa", intArrayOf(250, 5, 3, 2, 0, 0)),
            Triple("Caffe Latte", "kupa", intArrayOf(280, 135, 85, 132, 52, 0)),
            Triple("Cappuccino", "fincan", intArrayOf(200, 95, 62, 92, 36, 0)),
            Triple("Flat White", "fincan", intArrayOf(180, 108, 68, 96, 44, 0)),
            Triple("Americano", "kupa", intArrayOf(250, 10, 2, 12, 0, 0)),
            Triple("Matcha Latte", "kupa", intArrayOf(260, 125, 68, 145, 42, 12)),
            Triple("Chai Tea Latte", "kupa", intArrayOf(260, 165, 58, 255, 44, 6)),
            Triple("Yeşil Çay", "kupa", intArrayOf(250, 2, 0, 2, 0, 0)),
            Triple("Papatya Çayı", "kupa", intArrayOf(250, 2, 0, 4, 0, 0)),
            Triple("Zencefil Limon Çayı", "kupa", intArrayOf(250, 14, 2, 32, 0, 4)),
            Triple("Rezene Çayı", "kupa", intArrayOf(250, 4, 0, 8, 0, 2)),
            Triple("Adaçayı", "kupa", intArrayOf(250, 3, 0, 6, 0, 0)),
            Triple("Ihlamur Çayı", "kupa", intArrayOf(250, 5, 0, 12, 0, 0)),
            Triple("Siyah Çay", "bardak", intArrayOf(150, 2, 0, 3, 0, 0)),
            Triple("Ayran", "bardak", intArrayOf(250, 95, 52, 72, 48, 0)),
            Triple("Şalgam Suyu", "bardak", intArrayOf(250, 18, 8, 32, 0, 6)),
            Triple("Taze Portakal Suyu", "bardak", intArrayOf(250, 112, 18, 260, 5, 5)),
            Triple("Kombucha", "şişe", intArrayOf(250, 45, 2, 108, 0, 0)),
            Triple("Salep", "fincan", intArrayOf(200, 195, 64, 285, 62, 6)),
            Triple("Sıcak Çikolata", "kupa", intArrayOf(240, 215, 76, 285, 82, 22)),
            Triple("Detoks Yeşil Smoothie", "bardak", intArrayOf(300, 125, 38, 245, 18, 48)),
            Triple("Hindistan Cevizi Suyu", "bardak", intArrayOf(250, 48, 18, 92, 5, 28)),
            Triple("Badem Sütü (Şekersiz)", "bardak", intArrayOf(250, 38, 14, 15, 28, 10)),
            Triple("Yulaf Sütü", "bardak", intArrayOf(250, 115, 28, 165, 38, 20))
        )

        // Extra 40 classic world dishes (Brezilya, Almanya, İspanya, Fas, Vietnam, Lübnan) to push comfortably over 10,500+
        add("Dünya & Temel", "Dünya Klasikleri", "FOLLICULAR",
            Triple("Brezilya Feijoada (Siyah Fasulye)", "porsiyon", intArrayOf(270, 385, 215, 345, 178, 96)),
            Triple("Brezilya Pão de Queijo", "3 adet", intArrayOf(90, 265, 58, 295, 138, 8)),
            Triple("Vietnam Pho Bo (Dana Noodle)", "kase", intArrayOf(420, 365, 265, 485, 68, 24)),
            Triple("Vietnam Pho Ga (Tavuk Noodle)", "kase", intArrayOf(410, 325, 245, 465, 48, 22)),
            Triple("Vietnam Banh Mi Sandviç", "adet", intArrayOf(250, 445, 215, 520, 162, 34)),
            Triple("Fas Tajin (Tavuk & Kayısı)", "porsiyon", intArrayOf(280, 375, 265, 335, 142, 46)),
            Triple("Fas Kuskusu (Sebzeli)", "porsiyon", intArrayOf(270, 335, 98, 525, 84, 58)),
            Triple("Alman Bratwurst & Lahana", "porsiyon", intArrayOf(230, 425, 215, 125, 325, 38)),
            Triple("Alman Pretzel", "adet", intArrayOf(115, 315, 92, 625, 32, 26)),
            Triple("Alman Patates Salatası", "porsiyon", intArrayOf(200, 255, 48, 365, 98, 32)),
            Triple("İngiliz Yulaf Lapası (Porridge)", "kase", intArrayOf(260, 235, 86, 395, 48, 48)),
            Triple("İskoç Somon Sandviç", "adet", intArrayOf(210, 385, 225, 365, 162, 32)),
            Triple("Rus Borscht Çorbası", "kase", intArrayOf(270, 155, 58, 215, 54, 46)),
            Triple("İsveç Köfte (Püreli)", "porsiyon", intArrayOf(260, 445, 225, 325, 252, 28)),
            Triple("Belçika Waffle (Meyveli)", "adet", intArrayOf(150, 365, 72, 495, 152, 24)),
            Triple("Avusturya Schnitzel (Tavuk)", "porsiyon", intArrayOf(200, 385, 285, 225, 198, 14)),
            Triple("İsviçre Müsli", "kase", intArrayOf(220, 295, 96, 425, 98, 58)),
            Triple("Filipin Tavuk Adobo", "porsiyon", intArrayOf(250, 365, 295, 145, 208, 10)),
            Triple("Endonezya Nasi Goreng", "porsiyon", intArrayOf(280, 455, 165, 610, 162, 32)),
            Triple("Peru Lomo Saltado", "porsiyon", intArrayOf(280, 465, 265, 445, 192, 34)),
            Triple("Arjantin Empanada (Etli)", "2 adet", intArrayOf(160, 420, 168, 395, 218, 24)),
            Triple("Gürcü Haçapuri", "dilim", intArrayOf(180, 445, 178, 435, 224, 18)),
            Triple("Azeri Düşbere Çorbası", "kase", intArrayOf(260, 235, 128, 285, 78, 18)),
            Triple("Özbek Pilavı", "porsiyon", intArrayOf(280, 485, 195, 585, 192, 38)),
            Triple("Malezya Satay Bowl", "kase", intArrayOf(290, 445, 255, 425, 192, 44)),
            Triple("Singapur Hainanese Tavuk Pilav", "porsiyon", intArrayOf(290, 465, 275, 520, 158, 18)),
            Triple("Hawai Acai Poke Bowl", "kase", intArrayOf(300, 425, 195, 515, 158, 56)),
            Triple("Kıbrıs Hellim Izgara", "porsiyon", intArrayOf(120, 345, 225, 22, 275, 0)),
            Triple("Etiyopya Mercimek Stew (Misir Wat)", "porsiyon", intArrayOf(250, 255, 128, 365, 64, 92)),
            Triple("İran Zereshk Polo (Tavuk & Nar)", "porsiyon", intArrayOf(290, 465, 255, 595, 138, 34)),
            Triple("İran Ghormeh Sabzi", "porsiyon", intArrayOf(270, 355, 225, 225, 192, 58)),
            Triple("Kanada Poutine (Fırın)", "porsiyon", intArrayOf(250, 485, 145, 545, 238, 42)),
            Triple("Akdeniz Chia Yoğurt Parfe", "kase", intArrayOf(220, 245, 128, 265, 92, 58)),
            Triple("Protein Pancake (Muzlu)", "3 adet", intArrayOf(180, 295, 245, 325, 68, 38)),
            Triple("Sıcak Yulaf Lapası (Cevizli)", "kase", intArrayOf(250, 285, 88, 385, 108, 52)),
            Triple("Gece Yulafı (Orman Meyveli)", "kavanoz", intArrayOf(240, 265, 108, 365, 82, 58)),
            Triple("Tavuklu Tam Tahıl Wrap", "adet", intArrayOf(230, 365, 265, 345, 128, 46)),
            Triple("Ton Balıklı Tam Tahıl Wrap", "adet", intArrayOf(220, 345, 255, 325, 118, 44)),
            Triple("Humuslu Sebze Sandviç", "adet", intArrayOf(210, 315, 108, 415, 118, 68)),
            Triple("Köri Soslu Nohut Wrap", "adet", intArrayOf(230, 355, 128, 465, 124, 82)),
            Triple("Fırın Somon Poke Bowl", "kase", intArrayOf(300, 435, 265, 455, 162, 48)),
            Triple("Avokado & Yumurta Kasesi", "kase", intArrayOf(240, 345, 168, 185, 228, 62)),
            Triple("Süzme Yoğurtlu Meyve Kasesi", "kase", intArrayOf(230, 225, 138, 265, 68, 34)),
            Triple("Meksika Esintili Yumurta Skillet", "porsiyon", intArrayOf(250, 335, 195, 215, 188, 58)),
            Triple("Ispanak & Peynirli Frittata", "dilim", intArrayOf(180, 245, 168, 68, 168, 22)),
            Triple("Badem Ezmeli Elma Dilimleri", "porsiyon", intArrayOf(170, 215, 52, 245, 118, 52)),
            Triple("Kakaolu Protein Shake", "bardak", intArrayOf(300, 210, 265, 125, 48, 28)),
            Triple("Yaban Mersinli Kefir Smoothie", "bardak", intArrayOf(300, 195, 108, 245, 58, 36)),
            Triple("Kereviz & Elma Detoks Suyu", "bardak", intArrayOf(300, 88, 16, 198, 4, 28)),
            Triple("Çorba + Salata Fit Menü", "menü", intArrayOf(400, 285, 125, 345, 108, 76)),
            Triple("Fırın Tavuk & Tatlı Patates Bowl", "kase", intArrayOf(310, 415, 335, 415, 118, 62)),
            Triple("Izgara Köfte & Piyaz Menü", "menü", intArrayOf(350, 520, 345, 325, 275, 78)),
            Triple("Zeytinyağlı Enginar & Yoğurt Menü", "menü", intArrayOf(320, 275, 118, 255, 138, 86)),
            Triple("Mercimek Köftesi & Ayran Menü", "menü", intArrayOf(380, 325, 134, 425, 112, 68)),
            Triple("Havuç & Zencefil Shot", "shot", intArrayOf(60, 28, 6, 62, 2, 8)),
            Triple("Altın Süt (Zerdeçallı)", "kupa", intArrayOf(240, 145, 64, 158, 62, 6)),
            Triple("Kırmızı Pancar Latte", "kupa", intArrayOf(240, 135, 62, 168, 48, 16)),
            Triple("Kefir & Chia Puding", "kase", intArrayOf(220, 235, 102, 215, 118, 68)),
            Triple("Haşlanmış Edamame & Limon", "kase", intArrayOf(150, 180, 162, 132, 76, 72)),
            Triple("Cevizli Kuru İncir Tabağı", "porsiyon", intArrayOf(75, 235, 38, 305, 118, 52)),
            Triple("Kabak Çekirdekli Yulaf Kase", "kase", intArrayOf(240, 305, 128, 365, 124, 58)),
            Triple("Tam Tahıllı Lor Peynirli Tost", "adet", intArrayOf(130, 235, 158, 285, 62, 34)),
            Triple("Köz Biberli Humus Dip", "porsiyon", intArrayOf(110, 195, 68, 172, 112, 48)),
            Triple("Fırınlanmış Nohut Çıtırı", "kase", intArrayOf(70, 195, 92, 275, 52, 68)),
            Triple("Yoğurtlu Yulaf & Tarçın", "kase", intArrayOf(220, 245, 125, 305, 78, 38)),
            Triple("Kıvırcık & Avokado Wrap", "adet", intArrayOf(200, 295, 78, 315, 162, 66)),
            Triple("Haşlanmış Yumurta & Peynir Tabağı", "tabak", intArrayOf(190, 295, 215, 42, 212, 14)),
            Triple("Fırınlanmış Elma & Ceviz", "porsiyon", intArrayOf(180, 195, 34, 248, 98, 48)),
            Triple("Diyet Kakaolu Chia Puding", "kase", intArrayOf(210, 205, 74, 185, 112, 76)),
            Triple("Muzlu Fıstık Ezmeli Smoothie", "bardak", intArrayOf(300, 275, 118, 335, 112, 42)),
            Triple("Simit (Susamlı)", "adet", intArrayOf(100, 295, 92, 545, 42, 32)),
            Triple("Poğaça (Peynirli)", "adet", intArrayOf(85, 315, 88, 345, 158, 16)),
            Triple("Açma (Sade)", "adet", intArrayOf(90, 335, 72, 395, 164, 14)),
            Triple("Kaymaklı Bal & Tam Ekmek", "porsiyon", intArrayOf(110, 325, 46, 365, 182, 18)),
            Triple("Klasik Türk Kahvaltı Tabağı", "tabak", intArrayOf(320, 495, 225, 345, 298, 48)),
            Triple("Mıhlama (Kuymak)", "porsiyon", intArrayOf(180, 435, 158, 225, 312, 14)),
            Triple("Çılbır (Poşe Yumurta & Yoğurt)", "porsiyon", intArrayOf(220, 275, 168, 92, 192, 10)),
            Triple("Pastırmalı Yumurta", "porsiyon", intArrayOf(150, 295, 235, 25, 212, 2)),
            Triple("Kavurmalı Yumurta", "porsiyon", intArrayOf(160, 365, 245, 22, 285, 2)),
            Triple("Beyaz Peynirli Omlet", "porsiyon", intArrayOf(170, 265, 185, 38, 195, 6)),
            Triple("Sebzeli Mücver (Fırın)", "3 adet", intArrayOf(160, 195, 86, 205, 88, 36)),
            Triple("Zeytinyağlı Bakla", "porsiyon", intArrayOf(200, 175, 68, 195, 78, 68)),
            Triple("Zeytinyağlı Kereviz", "porsiyon", intArrayOf(200, 155, 26, 175, 82, 48)),
            Triple("Zeytinyağlı Yer Elması", "porsiyon", intArrayOf(200, 168, 28, 215, 78, 52)),
            Triple("Etli Bamya", "porsiyon", intArrayOf(240, 235, 158, 165, 118, 46)),
            Triple("Patlıcan Musakka", "porsiyon", intArrayOf(250, 315, 165, 195, 188, 48)),
            Triple("İzmir Köfte", "porsiyon", intArrayOf(260, 385, 225, 265, 212, 32)),
            Triple("Kadınbudu Köfte", "3 adet", intArrayOf(200, 365, 215, 235, 204, 18)),
            Triple("Fırın Tavuk Baget & Sebze", "porsiyon", intArrayOf(250, 335, 285, 145, 182, 28)),
            Triple("Sulu Köfte", "porsiyon", intArrayOf(260, 275, 185, 245, 115, 28)),
            Triple("Alinazik Kebap", "porsiyon", intArrayOf(260, 415, 265, 165, 268, 34)),
            Triple("Beyti Sarma", "porsiyon", intArrayOf(280, 565, 285, 445, 305, 28)),
            Triple("Çökertme Kebabı", "porsiyon", intArrayOf(290, 545, 275, 415, 295, 26)),
            Triple("Hamsi Izgara", "porsiyon", intArrayOf(180, 295, 315, 12, 182, 0)),
            Triple("Palamut Fırın", "porsiyon", intArrayOf(200, 345, 355, 8, 218, 0)),
            Triple("Fırın Mücver & Yoğurt", "porsiyon", intArrayOf(230, 245, 118, 225, 118, 38)),
            Triple("Firik Pilavı", "porsiyon", intArrayOf(180, 245, 76, 385, 68, 66)),
            Triple("Nohutlu Pilav", "porsiyon", intArrayOf(220, 325, 92, 515, 88, 48)),
            Triple("Böğürtlenli Smoothie Bowl", "kase", intArrayOf(250, 265, 88, 415, 78, 68)),
            Triple("Yaban Mersinli Müsli", "kase", intArrayOf(220, 285, 92, 425, 92, 56)),
            Triple("Taze Portakal & Havuç Suyu", "bardak", intArrayOf(250, 108, 16, 252, 4, 18)),
            Triple("Pancar & Elma Suyu", "bardak", intArrayOf(250, 102, 18, 238, 2, 22)),
            Triple("Bitter Kaplı Çilek", "4 adet", intArrayOf(100, 145, 18, 165, 82, 24)),
            Triple("Fıstık Ezmeli Hurma", "3 adet", intArrayOf(75, 235, 58, 325, 98, 42)),
            Triple("Cevizli Kuru Kayısı", "4 adet", intArrayOf(65, 215, 42, 258, 118, 36)),
            Triple("Kabak Çekirdekli Salata", "kase", intArrayOf(210, 195, 76, 118, 134, 42)),
            Triple("Meksika Esintili Ton Bowl", "kase", intArrayOf(290, 365, 285, 315, 142, 68)),
            Triple("Balkabağı Püresi & Tarçın", "kase", intArrayOf(180, 95, 18, 198, 14, 38)),
            Triple("Fırın Pancar Cipsi", "kase", intArrayOf(80, 125, 24, 185, 46, 36)),
            Triple("Kale Cipsi (Zeytinyağlı)", "kase", intArrayOf(50, 115, 38, 82, 78, 32)),
            Triple("Edamame Humusu & Havuç", "porsiyon", intArrayOf(160, 185, 108, 165, 86, 54)),
            Triple("Lorlu & Dereotlu Omlet", "porsiyon", intArrayOf(180, 235, 215, 48, 142, 12)),
            Triple("Proteinli Yulaf Kase", "kase", intArrayOf(260, 335, 245, 395, 84, 52)),
            Triple("Şeker İlavesiz Granola Bar", "adet", intArrayOf(45, 175, 42, 225, 78, 32)),
            Triple("Ev Yapımı Ayran (Naneli)", "bardak", intArrayOf(250, 88, 48, 66, 44, 2))
        )

        // 15. KAHVALTILIKLAR — TÜRK & DÜNYA (56 base items -> 896 rows)
        add("Türk", "Kahvaltılık", "FOLLICULAR",
            Triple("Tam Yağlı Ezine Peynir", "dilim", intArrayOf(40, 118, 72, 12, 92, 0)),
            Triple("Tulum Peyniri", "porsiyon", intArrayOf(40, 132, 82, 10, 104, 0)),
            Triple("Çeçil Peyniri", "porsiyon", intArrayOf(40, 102, 108, 14, 58, 0)),
            Triple("Dil Peyniri", "porsiyon", intArrayOf(40, 112, 88, 12, 80, 0)),
            Triple("Hellim Peyniri (Izgara)", "2 dilim", intArrayOf(60, 192, 128, 14, 148, 0)),
            Triple("Labne Peynir", "2 yk", intArrayOf(40, 88, 28, 16, 78, 0)),
            Triple("Krem Peynir", "2 yk", intArrayOf(35, 98, 22, 18, 90, 0)),
            Triple("Örgü Peynir", "porsiyon", intArrayOf(40, 110, 86, 12, 78, 0)),
            Triple("Sahanda Yumurta (Tereyağlı)", "2 adet", intArrayOf(120, 215, 132, 12, 174, 0)),
            Triple("Çırpılmış Yumurta", "porsiyon", intArrayOf(130, 198, 134, 18, 152, 0)),
            Triple("Poşe Yumurta", "2 adet", intArrayOf(110, 148, 126, 10, 102, 0)),
            Triple("Mantarlı Omlet", "porsiyon", intArrayOf(180, 235, 154, 48, 172, 16)),
            Triple("Kaşarlı Omlet", "porsiyon", intArrayOf(170, 295, 192, 22, 228, 2)),
            Triple("Ispanaklı Omlet", "porsiyon", intArrayOf(185, 228, 158, 42, 164, 22)),
            Triple("Karışık Omlet", "porsiyon", intArrayOf(210, 325, 212, 68, 236, 16)),
            Triple("Soğanlı Menemen", "porsiyon", intArrayOf(230, 255, 128, 138, 166, 32)),
            Triple("Kavurmalı Menemen", "porsiyon", intArrayOf(250, 385, 245, 118, 268, 24)),
            Triple("Sosisli Yumurta", "porsiyon", intArrayOf(165, 345, 178, 38, 286, 2)),
            Triple("Patatesli Yumurta", "porsiyon", intArrayOf(200, 285, 132, 215, 162, 26)),
            Triple("Siyah Zeytin", "10 adet", intArrayOf(40, 62, 6, 18, 58, 12)),
            Triple("Yeşil Zeytin (Çizik)", "10 adet", intArrayOf(40, 56, 5, 14, 54, 11)),
            Triple("Tahin & Pekmez Karışımı", "2 yk", intArrayOf(40, 165, 32, 195, 86, 16)),
            Triple("Çiçek Balı", "1 yk", intArrayOf(21, 64, 1, 172, 0, 0)),
            Triple("Çilek Reçeli", "1 yk", intArrayOf(22, 56, 2, 144, 0, 3)),
            Triple("Vişne Reçeli", "1 yk", intArrayOf(22, 58, 2, 148, 0, 2)),
            Triple("Kayısı Reçeli", "1 yk", intArrayOf(22, 55, 2, 142, 0, 4)),
            Triple("Fındık Kreması (Kakaolu)", "1 yk", intArrayOf(20, 108, 13, 114, 64, 7)),
            Triple("Acuka (Cevizli)", "2 yk", intArrayOf(40, 122, 24, 68, 96, 18)),
            Triple("Kahvaltılık Tereyağı", "1 tk", intArrayOf(10, 74, 1, 0, 82, 0)),
            Triple("Süt Kaymağı", "1 yk", intArrayOf(20, 92, 6, 8, 96, 0)),
            Triple("Söğüş Kahvaltı Tabağı", "tabak", intArrayOf(220, 68, 22, 104, 18, 36)),
            Triple("Kaşarlı Tost", "adet", intArrayOf(130, 315, 148, 324, 138, 22)),
            Triple("Karışık Tost", "adet", intArrayOf(155, 385, 178, 342, 196, 22)),
            Triple("Sucuklu Kaşarlı Tost", "adet", intArrayOf(165, 425, 196, 336, 232, 22)),
            Triple("Ayvalık Tostu", "adet", intArrayOf(260, 615, 255, 580, 312, 34)),
            Triple("Dereotlu Poğaça", "adet", intArrayOf(85, 298, 76, 318, 152, 18)),
            Triple("Zeytinli Poğaça", "adet", intArrayOf(85, 305, 68, 334, 158, 22)),
            Triple("Küt Böreği", "porsiyon", intArrayOf(170, 465, 92, 542, 228, 18)),
            Triple("Sigara Böreği", "3 adet", intArrayOf(110, 310, 112, 286, 168, 14)),
            Triple("Paçanga Böreği", "adet", intArrayOf(140, 395, 158, 318, 224, 16)),
            Triple("Ev Yapımı Pişi", "2 adet", intArrayOf(120, 345, 76, 412, 168, 18))
        )
        add("Dünya & Temel", "Kahvaltılık", "FOLLICULAR",
            Triple("Avokadolu Ekşi Maya Tost", "dilim", intArrayOf(140, 265, 72, 268, 148, 62)),
            Triple("Fıstık Ezmeli Muzlu Tost", "dilim", intArrayOf(150, 295, 86, 395, 118, 54)),
            Triple("Klasik Pankek", "3 adet", intArrayOf(150, 335, 88, 512, 108, 18)),
            Triple("Proteinli Yulaf Pankek", "3 adet", intArrayOf(170, 295, 212, 345, 82, 42)),
            Triple("Belçika Waffle", "adet", intArrayOf(130, 395, 78, 542, 164, 18)),
            Triple("Fransız Tostu (Yumurtalı Ekmek)", "2 dilim", intArrayOf(160, 345, 126, 385, 158, 22)),
            Triple("Klasik Yulaf Lapası", "kase", intArrayOf(260, 255, 98, 412, 62, 46)),
            Triple("Ballı Muzlu Yulaf Lapası", "kase", intArrayOf(290, 325, 108, 568, 66, 54)),
            Triple("Çilekli Granola Kase", "kase", intArrayOf(230, 315, 102, 445, 114, 48)),
            Triple("Mısır Gevreği (Sütlü)", "kase", intArrayOf(240, 225, 82, 398, 44, 14)),
            Triple("Sade Kruvasan", "adet", intArrayOf(70, 285, 58, 312, 152, 14)),
            Triple("Çikolatalı Kruvasan", "adet", intArrayOf(85, 355, 68, 395, 188, 22)),
            Triple("İngiliz Kahvaltı Tabağı", "tabak", intArrayOf(360, 625, 305, 412, 378, 58)),
            Triple("Eggs Benedict", "porsiyon", intArrayOf(240, 485, 235, 265, 318, 16)),
            Triple("Tropikal Smoothie Bowl", "kase", intArrayOf(260, 275, 74, 465, 72, 64)),
            Triple("Chia Meyve Pudingi", "kavanoz", intArrayOf(220, 245, 82, 268, 118, 74))
        )

        // 16. EKMEK, EV YEMEKLERİ, SOKAK LEZZETLERİ, MEYVELER & EK İÇECEKLER (58 base items -> 928 rows)
        add("Türk", "Ekmek & Hamur", "LUTEAL",
            Triple("Bazlama", "adet", intArrayOf(120, 315, 92, 625, 28, 32)),
            Triple("Lavaş Ekmeği", "adet", intArrayOf(70, 198, 62, 395, 16, 22)),
            Triple("Yufka Ekmeği", "adet", intArrayOf(90, 245, 72, 495, 18, 24)),
            Triple("Tam Buğday Somun", "dilim", intArrayOf(40, 98, 42, 178, 12, 28)),
            Triple("Çavdar Ekmeği", "dilim", intArrayOf(40, 102, 34, 192, 10, 32)),
            Triple("Kepekli Ekmek", "dilim", intArrayOf(35, 84, 34, 152, 10, 26)),
            Triple("Siyez Ekmeği", "dilim", intArrayOf(45, 112, 48, 204, 12, 30)),
            Triple("Taş Fırın Köy Ekmeği", "dilim", intArrayOf(50, 128, 42, 248, 12, 22)),
            Triple("Ramazan Pidesi", "dilim", intArrayOf(65, 178, 54, 345, 18, 14)),
            Triple("Sandviç Ekmeği", "adet", intArrayOf(75, 208, 68, 385, 28, 16)),
            Triple("Tam Buğday Galeta", "3 adet", intArrayOf(36, 138, 44, 248, 22, 28)),
            Triple("Kıymalı Ev Böreği", "dilim", intArrayOf(160, 395, 152, 385, 198, 20))
        )
        add("Türk", "Ana Yemek", "LUTEAL",
            Triple("Fırın Makarna", "porsiyon", intArrayOf(250, 415, 158, 512, 162, 22)),
            Triple("Kıymalı Makarna", "porsiyon", intArrayOf(260, 425, 212, 505, 154, 28)),
            Triple("Salçalı Makarna", "porsiyon", intArrayOf(240, 325, 98, 548, 72, 28)),
            Triple("Zeytinyağlı Kabak Yemeği", "porsiyon", intArrayOf(210, 148, 28, 138, 86, 38)),
            Triple("Zeytinyağlı Pırasa", "porsiyon", intArrayOf(210, 162, 26, 188, 82, 46)),
            Triple("Pirinçli Ispanak Yemeği", "porsiyon", intArrayOf(220, 165, 58, 172, 78, 44)),
            Triple("Zeytinyağlı Bezelye", "porsiyon", intArrayOf(220, 195, 88, 255, 68, 68)),
            Triple("Sebzeli Türlü", "porsiyon", intArrayOf(230, 185, 48, 195, 94, 52)),
            Triple("Etli Türlü", "porsiyon", intArrayOf(250, 295, 195, 182, 158, 48)),
            Triple("Etli Patates Yemeği", "porsiyon", intArrayOf(250, 285, 168, 268, 122, 34)),
            Triple("Tavuk Sote", "porsiyon", intArrayOf(220, 285, 315, 92, 134, 22)),
            Triple("Mantar Sote", "porsiyon", intArrayOf(200, 168, 68, 118, 108, 32)),
            Triple("Edirne Ciğer Tava", "porsiyon", intArrayOf(180, 385, 295, 142, 232, 8)),
            Triple("Kuru Köfte & Patates", "porsiyon", intArrayOf(240, 445, 255, 295, 248, 28)),
            Triple("Müceddere (Mercimekli Pilav)", "porsiyon", intArrayOf(220, 285, 108, 448, 68, 68)),
            Triple("Fırında Kaşarlı Mantar", "porsiyon", intArrayOf(180, 235, 148, 68, 168, 24))
        )
        add("Türk", "Sokak Lezzeti", "LUTEAL",
            Triple("Karışık Kumpir", "adet", intArrayOf(420, 685, 192, 765, 342, 68)),
            Triple("Kokoreç (Yarım Ekmek)", "adet", intArrayOf(230, 565, 275, 445, 312, 24)),
            Triple("Midye Dolma", "6 adet", intArrayOf(150, 245, 142, 295, 76, 12)),
            Triple("Islak Hamburger", "adet", intArrayOf(170, 365, 158, 385, 164, 18)),
            Triple("Tavuk Burger", "adet", intArrayOf(210, 445, 245, 412, 204, 22)),
            Triple("Çiğ Börek (Eskişehir)", "2 adet", intArrayOf(190, 485, 178, 442, 268, 20)),
            Triple("Balık Ekmek (Uskumru)", "adet", intArrayOf(260, 495, 295, 468, 212, 28)),
            Triple("Patates Kızartması", "porsiyon", intArrayOf(150, 415, 48, 524, 208, 42)),
            Triple("Soğan Halkası", "6 adet", intArrayOf(120, 345, 46, 385, 192, 24)),
            Triple("Tavuk Nugget", "6 adet", intArrayOf(130, 325, 195, 218, 178, 10)),
            Triple("İzmir Boyoz", "adet", intArrayOf(90, 325, 68, 358, 172, 16)),
            Triple("İzmir Gevrek", "adet", intArrayOf(100, 288, 92, 536, 40, 30))
        )
        add("Dünya & Temel", "Temel & Meyve", "OVULATION",
            Triple("Yeşil Erik", "porsiyon", intArrayOf(130, 58, 9, 146, 3, 22)),
            Triple("Taze Kayısı", "3 adet", intArrayOf(120, 58, 17, 134, 5, 24)),
            Triple("Nektarin", "orta boy", intArrayOf(145, 64, 15, 154, 4, 25)),
            Triple("Ayva", "orta boy", intArrayOf(180, 102, 7, 274, 2, 34)),
            Triple("Cennet Hurması", "orta boy", intArrayOf(165, 116, 10, 308, 3, 59)),
            Triple("Karadut", "kase", intArrayOf(130, 56, 19, 128, 5, 22)),
            Triple("Vişne", "kase", intArrayOf(135, 68, 14, 165, 4, 22)),
            Triple("Kırkağaç Kavunu", "dilim", intArrayOf(220, 76, 16, 186, 4, 18)),
            Triple("Siyah Üzüm", "kase", intArrayOf(150, 108, 11, 278, 3, 16)),
            Triple("Taze Hindistan Cevizi", "porsiyon", intArrayOf(50, 178, 17, 76, 168, 45))
        )
        add("Dünya & Temel", "İçecek", "MENSTRUAL",
            Triple("Iced Latte", "bardak", intArrayOf(300, 128, 76, 122, 48, 0)),
            Triple("Iced Americano", "bardak", intArrayOf(300, 10, 2, 12, 0, 0)),
            Triple("Türk Kahvesi (Orta Şekerli)", "fincan", intArrayOf(70, 26, 2, 62, 0, 0)),
            Triple("Ev Yapımı Limonata", "bardak", intArrayOf(250, 96, 4, 242, 0, 4)),
            Triple("Kuşburnu Çayı", "kupa", intArrayOf(250, 12, 1, 28, 0, 2)),
            Triple("Nane Limon Çayı", "kupa", intArrayOf(250, 8, 1, 18, 0, 2)),
            Triple("Meyveli Kefir", "bardak", intArrayOf(220, 158, 68, 212, 52, 8)),
            Triple("Şeftalili Soğuk Çay", "bardak", intArrayOf(250, 78, 0, 196, 0, 0))
        )

        NonMealFoodCatalog.appendTo { cuisine, category, phase, items ->
            add(cuisine, category, phase, *items)
        }

        return list
    }

    fun seedIfEmpty(db: SupportSQLiteDatabase) {
        val cursor = db.query("SELECT COUNT(*) FROM foods")
        val existing = cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
        if (existing >= 17_000) return

        val bases = buildBaseCatalog()
        db.beginTransaction()
        try {
            // Clear partial seed if any, preserving custom foods
            if (existing > 0) {
                db.execSQL("DELETE FROM foods WHERE isCustom = 0")
            }

            val sql = """
                INSERT INTO foods
                (name, nameNormalized, cuisine, category, servingLabel, servingGrams, calories, protein, carbs, fat, fiber, cyclePhase, isCustom)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
            """.trimIndent()
            val stmt = db.compileStatement(sql)

            for (base in bases) {
                val variants = when {
                    base.category.contains("Kahvaltı") -> breakfastVariants
                    base.category.contains("Çorba") -> soupVariants
                    base.category.contains("Salata") || base.category.contains("Meze") -> saladVariants
                    base.category.contains("Tatlı") -> sweetVariants
                    base.category.contains("İçecek") -> drinkVariants
                    base.category.contains("Kuruyemiş") || base.category.contains("Tohum") -> nutSeedVariants
                    base.category.contains("Süt & Peynir") -> dairyVariants
                    base.category.contains("Atıştırmalık") || base.category.contains("Bisküvi") -> snackVariants
                    base.category.contains("Yağ") || base.category.contains("Sos") || base.category.contains("Baharat") -> condimentVariants
                    base.category.contains("Bakliyat") || base.category.contains("Tahıl") -> pantryGrainVariants
                    base.category.contains("Şarküteri") || base.category.contains("Konserve") || base.category.contains("Takviye") -> deliSupplementVariants
                    base.category.contains("Meyve") || base.category.contains("Sebze") -> produceVariants
                    base.category.contains("Temel") || base.category.contains("Protein") -> basicVariants
                    else -> mainDishVariants
                }

                for ((index, v) in variants.withIndex()) {
                    val fullName = "${base.name} — ${v.suffix}"
                    val norm = HealthCalculators.normalizeTurkishSearch("$fullName ${base.cuisine} ${base.category}")
                    val grams = (base.grams * v.gramMult).roundToInt().coerceAtLeast(1)
                    val kcal = if (base.kcal == 0) 0 else (base.kcal * v.kcalMult).roundToInt().coerceAtLeast(1)
                    val p = ((base.protein * v.pMult) * 10).roundToInt() / 10.0
                    val c = ((base.carbs * v.cMult) * 10).roundToInt() / 10.0
                    val f = ((base.fat * v.fMult) * 10).roundToInt() / 10.0
                    val fib = ((base.fiber + v.fiberAdd).coerceAtLeast(0.0) * 10).roundToInt() / 10.0
                    val phase = v.phaseHint ?: when {
                        index % 4 == 0 -> base.primaryPhase
                        p >= 18.0 -> "OVULATION"
                        fib >= 5.5 -> "LUTEAL"
                        base.category.contains("Çorba") -> "MENSTRUAL"
                        else -> listOf("MENSTRUAL", "FOLLICULAR", "OVULATION", "LUTEAL")[index % 4]
                    }

                    stmt.clearBindings()
                    stmt.bindString(1, fullName)
                    stmt.bindString(2, norm)
                    stmt.bindString(3, base.cuisine)
                    stmt.bindString(4, base.category)
                    stmt.bindString(5, "${v.suffix} ($grams g)")
                    stmt.bindLong(6, grams.toLong())
                    stmt.bindLong(7, kcal.toLong())
                    stmt.bindDouble(8, p)
                    stmt.bindDouble(9, c)
                    stmt.bindDouble(10, f)
                    stmt.bindDouble(11, fib)
                    stmt.bindString(12, phase)
                    stmt.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

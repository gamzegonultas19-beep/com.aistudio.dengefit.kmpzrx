package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DengeDatabase
import com.example.data.db.FoodDatabaseSeeder
import com.example.data.model.FoodItem
import com.example.domain.HealthCalculators
import com.example.domain.NutritionEstimator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NonMealCatalogTest {

    private lateinit var db: DengeDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            DengeDatabase::class.java
        ).allowMainThreadQueries().build()
        FoodDatabaseSeeder.seedIfEmpty(db.openHelper.writableDatabase)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedsExpandedNonMealCatalogAndPreservesCustomFoods() = runBlocking {
        val dao = db.dengeDao()
        val total = dao.getFoodCount()
        assertTrue("Beklenen toplam >= 17000, bulunan: $total", total >= 17_000)

        // Tüm yeni yemek dışı kategori anahtar kelimeleri sonuç döndürmeli
        val keywords = listOf(
            "meyve", "sebze", "kuruyemiş", "peynir",
            "bakliyat", "atıştırmalık", "sos", "şarküteri",
            "takviye", "içecek"
        )
        for (kw in keywords) {
            val norm = HealthCalculators.normalizeTurkishSearch(kw)
            val hits = dao.searchFoods(
                queryNorm = norm,
                cuisine = "Tümü",
                cyclePhase = "ALL",
                minCal = -1,
                maxCal = -1,
                minProtein = -1f,
                onlyCustom = 0,
                limit = 20
            ).first()
            assertTrue("'$kw' araması boş döndü", hits.isNotEmpty())
        }

        // Sıfır kalorili su sıfır kalori olarak kalmalı
        val waterHits = dao.searchFoods(
            queryNorm = HealthCalculators.normalizeTurkishSearch("İçme Suyu"),
            cuisine = "Tümü",
            cyclePhase = "ALL",
            minCal = -1,
            maxCal = -1,
            minProtein = -1f,
            onlyCustom = 0,
            limit = 5
        ).first()
        assertTrue("İçme Suyu bulunamadı", waterHits.isNotEmpty())
        assertTrue("İçme Suyu 0 kcal olmalı", waterHits.any { it.calories == 0 })

        // Özel besin ekle ve reseed sırasında korunduğunu doğrula
        dao.insertFood(
            FoodItem(
                name = "Ev Yapımı Keten Ekmeği",
                nameNormalized = HealthCalculators.normalizeTurkishSearch("Ev Yapımı Keten Ekmeği"),
                cuisine = "Dünya & Temel",
                category = "Ekmek & Hamur",
                servingLabel = "1 dilim (40 g)",
                servingGrams = 40,
                calories = 115,
                protein = 5.0f,
                carbs = 8.0f,
                fat = 6.5f,
                fiber = 4.0f,
                cyclePhase = "LUTEAL",
                isCustom = true
            )
        )
        val afterCustom = dao.getFoodCount()
        assertEquals(total + 1, afterCustom)

        // Zaten >= 17.000 olduğundan reseed atlanmalı, özel besin korunmalı
        FoodDatabaseSeeder.seedIfEmpty(db.openHelper.writableDatabase)
        assertEquals(afterCustom, dao.getFoodCount())

        // Daha düşük sayıdaki kısmi tabloda reseed çalışırken özel besin korunmalı
        db.openHelper.writableDatabase.execSQL("DELETE FROM foods WHERE isCustom = 0 AND id % 2 = 0")
        FoodDatabaseSeeder.seedIfEmpty(db.openHelper.writableDatabase)
        assertEquals(total + 1, dao.getFoodCount())
        val customRemaining = dao.searchFoods(
            queryNorm = "keten ekmegi",
            cuisine = "Tümü",
            cyclePhase = "ALL",
            minCal = -1,
            maxCal = -1,
            minProtein = -1f,
            onlyCustom = 1,
            limit = 5
        ).first()
        assertEquals(1, customRemaining.size)
    }

    @Test
    fun nutritionEstimatorMatchesNonMealFoods() = runBlocking {
        val dao = db.dengeDao()

        val almonds = NutritionEstimator.estimate("1 avuç çiğ badem") { q, l ->
            dao.findFoodsForEstimate(q, l)
        }
        assertNotNull(almonds)
        assertTrue("Badem kalorisi makul aralıkta olmalı: ${almonds!!.calories}", almonds.calories in 110..230)
        assertEquals("Kuruyemiş", almonds.suggestedCategory)

        val oliveOil = NutritionEstimator.estimate("1 yemek kaşığı sızma zeytinyağı") { q, l ->
            dao.findFoodsForEstimate(q, l)
        }
        assertNotNull(oliveOil)
        assertTrue("Zeytinyağı kalorisi makul aralıkta olmalı: ${oliveOil!!.calories}", oliveOil.calories in 80..180)
        assertEquals("Yağ & Sos", oliveOil.suggestedCategory)

        val whey = NutritionEstimator.estimate("1 ölçek whey protein tozu") { q, l ->
            dao.findFoodsForEstimate(q, l)
        }
        assertNotNull(whey)
        assertTrue("Whey protein yüksek olmalı: ${whey!!.protein}", whey.protein >= 18f)
        assertEquals("Takviye", whey.suggestedCategory)
    }
}

package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.KrebsCofactor
import com.example.domain.KrebsCycleModel
import com.example.domain.KrebsFuelMode
import com.example.ui.screens.MetabolismSimulationScreen
import com.example.ui.theme.DengeTheme
import com.example.ui.viewmodel.DengeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KrebsCycleTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun krebsModelHasScientificallyAccurateEightStepsAndYields() {
        val steps = KrebsCycleModel.steps
        assertEquals(8, steps.size)
        assertEquals("Sitrat", steps.first().moleculeName)
        assertEquals(6, steps.first().carbonCount)
        assertEquals("Oksaloasetat", steps.last().moleculeName)
        assertEquals(4, steps.last().carbonCount)

        // 1 Asetil-CoA turu: tam 3 NADH, 1 FADH2, 1 GTP, 2 CO2 üretmeli
        val allOutputs = steps.flatMap { it.outputs }
        assertEquals(3, allOutputs.count { it == KrebsCofactor.NADH })
        assertEquals(1, allOutputs.count { it == KrebsCofactor.FADH2 })
        assertEquals(1, allOutputs.count { it == KrebsCofactor.GTP })
        assertEquals(2, allOutputs.count { it == KrebsCofactor.CO2 })

        // Canlı makro hesaplama yüzdeleri 100'e toplamalı
        val liveMix = KrebsCycleModel.computeFuelMix(
            fuelMode = KrebsFuelMode.LIVE_LOGS,
            carbsG = 140f,
            fatG = 55f,
            proteinG = 95f,
            caloriesConsumed = 1435,
            caloriesBurned = 300,
            tdeeKcal = 1950
        )
        assertEquals(100, liveMix.carbsPct + liveMix.fatPct + liveMix.proteinPct)
        assertTrue(liveMix.estimatedDailyAtp > 120)
        assertEquals(false, liveMix.usingFallbackDefaults)

        // Yağ yakımı modu karbonhidrat modundan daha yüksek yağ yüzdesine sahip olmalı
        val fatMode = KrebsCycleModel.computeFuelMix(KrebsFuelMode.FAT_OXIDATION, 0f, 0f, 0f, 0, 0, 1800)
        val glucoseMode = KrebsCycleModel.computeFuelMix(KrebsFuelMode.GLUCOSE, 0f, 0f, 0f, 0, 0, 1800)
        assertTrue(fatMode.fatPct > glucoseMode.fatPct)
        assertTrue(glucoseMode.carbsPct > fatMode.carbsPct)
    }

    @Test
    fun krebsCycleScreenRendersNativeCanvasAndHandlesStepInteractions() {
        composeRule.mainClock.autoAdvance = false
        var rootView: View? = null
        val state = DengeUiState(
            caloriesIn = 1520,
            carbsIn = 165f,
            fatIn = 52f,
            proteinIn = 98f,
            caloriesBurned = 320
        )

        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                MetabolismSimulationScreen(
                    state = state,
                    onBack = {},
                    onApplyWaterGoalMl = {},
                    initialSimMode = 2
                )
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        // Gerçek native Canvas çiziminin hatasız tamamlandığını doğrula
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        composeRule.runOnIdle {
            rootView?.draw(Canvas(bitmap))
        }

        // Adım ve yakıt modu kontrolleri çökmeden çalışmalı
        composeRule.onNodeWithTag("krebs_next_step_button").performClick()
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.onNodeWithTag("krebs_fuel_fat_oxidation").performClick()
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.onNodeWithTag("krebs_play_pause_button").performClick()
        composeRule.mainClock.advanceTimeBy(250)

        composeRule.runOnIdle {
            rootView?.draw(Canvas(bitmap))
        }
        bitmap.recycle()
    }
}

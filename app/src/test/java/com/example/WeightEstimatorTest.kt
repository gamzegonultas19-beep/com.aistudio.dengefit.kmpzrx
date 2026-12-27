package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.ActivityLevel
import com.example.domain.BodyFrame
import com.example.domain.Gender
import com.example.domain.WeightEstimatorModel
import com.example.ui.screens.EstimatedWeightScreen
import com.example.ui.theme.DengeTheme
import com.example.ui.viewmodel.DengeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class WeightEstimatorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun idealWeightFormulasReturnRealisticValues() {
        val female = WeightEstimatorModel.calculateIdealWeight(
            heightCm = 166.0,
            gender = Gender.FEMALE,
            currentWeightKg = 64.0,
            frame = BodyFrame.MEDIUM
        )
        assertEquals(5, female.formulas.size)
        assertTrue("Kadın ideal kilo makul aralıkta olmalı: ${female.adjustedAverageKg}", female.adjustedAverageKg in 53.0..63.0)
        assertTrue(female.healthyBmiMinKg < female.healthyBmiMaxKg)

        val largeFrame = WeightEstimatorModel.calculateIdealWeight(
            heightCm = 166.0,
            gender = Gender.FEMALE,
            currentWeightKg = 64.0,
            frame = BodyFrame.LARGE
        )
        assertTrue(largeFrame.adjustedAverageKg > female.adjustedAverageKg)
    }

    @Test
    fun tapeWeightAndGoalTimelineReturnRealisticEstimates() {
        val tape = WeightEstimatorModel.estimateWeightFromMeasurements(
            heightCm = 166.0,
            chestCm = 90.0,
            waistCm = 72.0,
            hipCm = 96.0,
            thighCm = 54.0,
            armCm = 28.0,
            gender = Gender.FEMALE
        )
        assertTrue("Ölçülerden tahmini kilo makul olmalı: ${tape.estimatedWeightKg}", tape.estimatedWeightKg in 50.0..75.0)
        assertTrue(tape.rangeMinKg < tape.estimatedWeightKg && tape.estimatedWeightKg < tape.rangeMaxKg)

        val timeline = WeightEstimatorModel.estimateGoalTimeline(
            currentWeightKg = 66.0,
            targetWeightKg = 60.0,
            heightCm = 166.0,
            age = 28,
            gender = Gender.FEMALE,
            activityLevel = ActivityLevel.MODERATE,
            dailyIntakeKcal = 1450,
            dailyExerciseKcal = 250,
            horizonWeeks = 24
        )
        assertNotNull(timeline.weeksToGoal)
        assertTrue("Hedef hafta makul olmalı: ${timeline.weeksToGoal}", timeline.weeksToGoal!! in 6..24)
        assertTrue(timeline.points.size >= 10)
    }

    @Test
    fun estimatedWeightScreenRendersAllThreeModesWithoutCrash() {
        composeRule.mainClock.autoAdvance = false
        var rootView: View? = null

        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                EstimatedWeightScreen(
                    state = DengeUiState(),
                    onBack = {},
                    onSaveProfile = {},
                    initialMode = 0
                )
            }
        }

        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.runOnIdle { rootView?.draw(Canvas(bitmap)) }

        composeRule.onNodeWithTag("weight_mode_tape").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.waitForIdle()
        composeRule.runOnIdle { rootView?.draw(Canvas(bitmap)) }

        composeRule.onNodeWithTag("weight_mode_timeline").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.waitForIdle()
        composeRule.runOnIdle { rootView?.draw(Canvas(bitmap)) }

        bitmap.recycle()
    }
}

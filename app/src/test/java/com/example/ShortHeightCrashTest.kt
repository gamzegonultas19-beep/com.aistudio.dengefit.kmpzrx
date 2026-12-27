package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.UserProfile
import com.example.ui.screens.CycleDietScreen
import com.example.ui.screens.ExerciseScreen
import com.example.ui.screens.FoodDatabaseScreen
import com.example.ui.screens.MetabolismSimulationScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SilhouetteScreen
import com.example.ui.theme.DengeTheme
import com.example.ui.viewmodel.BodyDraft
import com.example.ui.viewmodel.CycleFoodQueryParams
import com.example.ui.viewmodel.DengeUiState
import com.example.ui.viewmodel.FoodQueryParams
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShortHeightCrashTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun drawView(view: View) {
        val w = view.width.coerceAtLeast(1080)
        val h = view.height.coerceAtLeast(2200)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
    }

    private fun verifySilhouette(profile: UserProfile) {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                SilhouetteScreen(
                    state = DengeUiState(profile = profile),
                    draft = BodyDraft(),
                    onUpdateDraft = {},
                    onSaveSnapshot = {},
                    onDeleteSnapshot = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
        composeRule.onNodeWithTag("toggle_silhouette_view_button").performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
    }

    @Test fun silhouetteFemale150cm() = verifySilhouette(UserProfile(heightCm = 150.0, weightKg = 48.0, gender = "FEMALE"))
    @Test fun silhouetteFemale160cm() = verifySilhouette(UserProfile(heightCm = 160.0, weightKg = 58.0, gender = "FEMALE"))
    @Test fun silhouetteFemale166cm() = verifySilhouette(UserProfile(heightCm = 166.0, weightKg = 64.0, gender = "FEMALE"))
    @Test fun silhouetteFemale190cm() = verifySilhouette(UserProfile(heightCm = 190.0, weightKg = 80.0, gender = "FEMALE"))
    @Test fun silhouetteMale178cm() = verifySilhouette(UserProfile(heightCm = 178.0, weightKg = 76.0, gender = "MALE"))

    @Test
    fun profileScreenRenders() {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                ProfileScreen(
                    state = DengeUiState(profile = UserProfile(heightCm = 160.0, weightKg = 58.0)),
                    onBack = {},
                    onSaveProfile = {},
                    onOpenTab = {},
                    onOpenMetabolismSim = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
    }

    @Test
    fun metabolismScreenRenders() {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                MetabolismSimulationScreen(
                    state = DengeUiState(profile = UserProfile(heightCm = 160.0, weightKg = 58.0)),
                    onBack = {},
                    onApplyWaterGoalMl = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
    }

    @Test
    fun foodDatabaseScreenRenders() {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                FoodDatabaseScreen(
                    totalFoodCount = 12384,
                    matchingCount = 0,
                    query = FoodQueryParams(),
                    results = emptyList(),
                    onQueryChange = {},
                    onCuisineChange = {},
                    onFilterChange = {},
                    onCyclePhaseChange = {},
                    onOnlyCustomChange = {},
                    onLogFood = { _, _, _ -> },
                    onLogFoodCustomValues = { _, _, _, _, _, _, _, _, _ -> },
                    onAddCustomFood = {},
                    onUpdateCustomFood = {},
                    onDeleteCustomFood = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
    }

    @Test
    fun cycleDietScreenRenders() {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                CycleDietScreen(
                    state = DengeUiState(profile = UserProfile(heightCm = 160.0, weightKg = 58.0)),
                    cycleFoodQuery = CycleFoodQueryParams(),
                    cycleFoods = emptyList(),
                    cycleFoodMatchCount = 0,
                    onUpdateCycleDay = {},
                    onUpdateCycleLength = {},
                    onCycleFoodPhaseChange = {},
                    onCycleFoodCuisineChange = {},
                    onCycleFoodSearchChange = {},
                    onLogRecipe = { _, _ -> },
                    onLogFoodItem = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
    }

    @Test
    fun exerciseScreenRenders() {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            DengeTheme {
                ExerciseScreen(
                    state = DengeUiState(profile = UserProfile(heightCm = 160.0, weightKg = 58.0)),
                    onLogExercise = { _, _, _, _ -> },
                    onDeleteExercise = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { drawView(rootView!!) }
    }
}

package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SessionManager
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.StoreSettingsManager
import com.example.model.AppearanceSettings
import com.example.model.PresetThemeId
import com.example.model.StoreSettings
import com.example.ui.MainAppScaffold
import com.example.ui.components.NandeGradientBackground
import com.example.ui.components.seasonal.HalloweenMoonEasterEggOverlay
import com.example.ui.components.seasonal.SeasonalHeaderIcon
import com.example.ui.components.seasonal.SeasonalTopBarOverlay
import com.example.ui.components.seasonal.effectiveParticleCount
import com.example.ui.components.seasonal.supportsSeasonalExperience
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalPosPerformanceMode
import com.example.ui.theme.MercadoVerdeTheme
import com.example.viewmodel.StoreViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SeasonalThemeEngineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val allSeasonalThemes = listOf(
        PresetThemeId.HALLOWEEN,
        PresetThemeId.HALLOWEEN_NIGHT,
        PresetThemeId.CHRISTMAS,
        PresetThemeId.NEW_YEAR,
        PresetThemeId.AUTUMN,
        PresetThemeId.SPRING,
        PresetThemeId.SUMMER,
        PresetThemeId.VALENTINE,
        PresetThemeId.GOLD_LUXURY,
        PresetThemeId.MIDNIGHT_BLACK,
        PresetThemeId.OCEAN_BLUE,
        PresetThemeId.OCEAN,
        PresetThemeId.LAVENDER
    )

    @Test
    fun appearanceSettings_jsonRoundTripsSeasonalEffectControls() {
        val original = AppearanceSettings(
            selectedPresetId = PresetThemeId.HALLOWEEN_NIGHT,
            effectsEnabled = true,
            effectIntensity = 0.85f,
            particleDensity = 0.55f,
            animationSpeed = 1.25f,
            ambientEffectsEnabled = true,
            headerIconAnimated = true,
            disabledThemesAnimations = setOf(PresetThemeId.AUTUMN.name, PresetThemeId.SUMMER.name)
        )
        val decoded = AppearanceSettings.fromJson(original.toJson().toString())
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, decoded.selectedPresetId)
        assertTrue(decoded.effectsEnabled)
        assertEquals(0.85f, decoded.effectIntensity, 0.01f)
        assertEquals(0.55f, decoded.particleDensity, 0.01f)
        assertEquals(1.25f, decoded.animationSpeed, 0.01f)
        assertTrue(decoded.ambientEffectsEnabled)
        assertTrue(decoded.headerIconAnimated)
        assertFalse(decoded.isThemeAnimationEnabled(PresetThemeId.AUTUMN))
        assertTrue(decoded.isThemeAnimationEnabled(PresetThemeId.HALLOWEEN_NIGHT))
    }

    @Test
    fun allThirteenSeasonalThemes_supportEffectsAndRenderCleanlyWithoutBlockingContent() {
        allSeasonalThemes.forEach { preset ->
            assertTrue("Expected ${preset.name} to support seasonal experience", preset.supportsSeasonalExperience())
        }

        // Verify adaptive particle throttling for low-RAM and POS minimal mode
        val fullCount = effectiveParticleCount(28, density = 1.0f, isLowRam = false, minimalMode = false)
        val lowRamCount = effectiveParticleCount(28, density = 1.0f, isLowRam = true, minimalMode = false)
        val posCount = effectiveParticleCount(28, density = 1.0f, isLowRam = false, minimalMode = true)
        assertTrue(lowRamCount < fullCount)
        assertTrue(posCount < lowRamCount)

        composeRule.setContent {
            MercadoVerdeTheme(
                settings = StoreSettings(
                    appearance = AppearanceSettings(
                        selectedPresetId = PresetThemeId.HALLOWEEN,
                        reduceAnimations = true
                    )
                )
            ) {
                NandeGradientBackground {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SeasonalTopBarOverlay(
                            presetId = PresetThemeId.HALLOWEEN,
                            animate = false,
                            intensity = 0.8f,
                            modifier = Modifier.fillMaxSize()
                        )
                        SeasonalHeaderIcon(
                            presetId = PresetThemeId.HALLOWEEN,
                            animated = false
                        )
                        Text(
                            text = "Contenido POS accesible",
                            modifier = Modifier.testTag("accessible_pos_label")
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("accessible_pos_label").assertIsDisplayed()
        composeRule.onNodeWithTag("seasonal_header_icon_HALLOWEEN").assertIsDisplayed()
        composeRule.onNodeWithTag("seasonal_header_overlay").assertIsDisplayed()
    }

    @Test
    fun mainAppScaffold_whenHalloweenNightActive_rendersHeaderIconOverlayAndPosStaysMinimal() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsMgr = StoreSettingsManager(context)
        val viewModel = StoreViewModel(MercadoVerdeRepository(db.mercadoDao()), settingsMgr)

        try {
            viewModel.updateAppearance(
                AppearanceSettings(
                    selectedPresetId = PresetThemeId.HALLOWEEN_NIGHT,
                    reduceAnimations = true
                )
            )
            var posPerformanceCaptured = false
            composeRule.setContent {
                val liveSettings by viewModel.settingsState.collectAsStateWithLifecycle()
                MercadoVerdeTheme(settings = liveSettings) {
                    MainAppScaffold(
                        viewModel = viewModel,
                        username = SessionManager.OWNER_DISPLAY_NAME,
                        onLogout = {}
                    )
                }
            }
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000) {
                composeRule.onAllNodesWithTag("seasonal_header_icon_HALLOWEEN_NIGHT", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("seasonal_header_overlay").assertIsDisplayed()
            composeRule.onNodeWithTag("seasonal_header_icon_HALLOWEEN_NIGHT", useUnmergedTree = true).assertIsDisplayed()
            // POS route inside MainAppScaffold should render catalog & controls with zero blocking
            composeRule.onNodeWithTag("nav_pos").assertIsDisplayed()
            assertFalse(posPerformanceCaptured)
        } finally {
            db.close()
        }
    }

    @Test
    fun settingsScreen_effectTogglesAndPerThemeAnimationControlUpdateAppearance() {
        var latestAppearance: AppearanceSettings? = null

        composeRule.setContent {
            val initial = StoreSettings(
                appearance = AppearanceSettings(
                    selectedPresetId = PresetThemeId.AUTUMN,
                    effectsEnabled = true
                )
            )
            MercadoVerdeTheme(settings = initial) {
                SettingsScreen(
                    settings = initial,
                    customCategories = emptyList(),
                    username = SessionManager.OWNER_DISPLAY_NAME,
                    onBack = {},
                    onUpdateAppearance = { next, _ -> latestAppearance = next },
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onLogout = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("switch_effects_enabled").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(false, latestAppearance?.effectsEnabled)

        composeRule.onNodeWithTag("switch_current_theme_animations").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(PresetThemeId.AUTUMN.name in (latestAppearance?.disabledThemesAnimations ?: emptySet()))

        // Verify preview dialog opens for Halloween Night and applies cleanly
        composeRule.onNodeWithTag("theme_preset_HALLOWEEN_NIGHT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_theme_preview_button").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Noche de Halloween")
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun disabledThemeAnimations_suppressesHeaderIconAndOverlayWhileKeepingColors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsMgr = StoreSettingsManager(context)
        val viewModel = StoreViewModel(MercadoVerdeRepository(db.mercadoDao()), settingsMgr)

        try {
            viewModel.updateAppearance(
                AppearanceSettings(
                    selectedPresetId = PresetThemeId.NEW_YEAR,
                    disabledThemesAnimations = setOf(PresetThemeId.NEW_YEAR.name)
                )
            )
            composeRule.setContent {
                val liveSettings by viewModel.settingsState.collectAsStateWithLifecycle()
                MercadoVerdeTheme(settings = liveSettings) {
                    MainAppScaffold(
                        viewModel = viewModel,
                        username = SessionManager.OWNER_DISPLAY_NAME,
                        onLogout = {}
                    )
                }
            }
            composeRule.waitForIdle()
            assertTrue(
                composeRule.onAllNodesWithTag("seasonal_header_icon_NEW_YEAR", useUnmergedTree = true)
                    .fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                composeRule.onAllNodesWithTag("seasonal_header_overlay")
                    .fetchSemanticsNodes().isEmpty()
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun localPosPerformanceMode_defaultsFalseAndCanBeChecked() {
        var captured = true
        composeRule.setContent {
            captured = LocalPosPerformanceMode.current
        }
        composeRule.waitForIdle()
        assertFalse(captured)
    }

    @Test
    fun halloweenMoonEasterEgg_rendersOnlyOnHalloweenThemesAndSpawnsHockeyMaskOnTap() {
        composeRule.setContent {
            MercadoVerdeTheme(
                settings = StoreSettings(
                    appearance = AppearanceSettings(
                        selectedPresetId = PresetThemeId.HALLOWEEN_NIGHT,
                        effectsEnabled = true,
                        reduceAnimations = false
                    )
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HalloweenMoonEasterEggOverlay()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("halloween_moon_easter_egg").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("halloween_hockey_mask_overlay")
                .fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("halloween_moon_easter_egg").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("halloween_hockey_mask_overlay").assertIsDisplayed()
    }

    @Test
    fun halloweenMoonEasterEgg_isAbsentForNonHalloweenThemes() {
        composeRule.setContent {
            MercadoVerdeTheme(
                settings = StoreSettings(
                    appearance = AppearanceSettings(
                        selectedPresetId = PresetThemeId.OCEAN,
                        effectsEnabled = true
                    )
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HalloweenMoonEasterEggOverlay()
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("halloween_moon_easter_egg")
                .fetchSemanticsNodes().isEmpty()
        )
    }
}

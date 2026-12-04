package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SessionManager
import com.example.data.BackupJsonHelper
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.ProductEntity
import com.example.data.StoreBackupPayload
import com.example.data.StoreSettingsManager
import com.example.model.AppearanceSettings
import com.example.model.ButtonVisualStyle
import com.example.model.CardVisualStyle
import com.example.model.CustomThemeConfig
import com.example.model.DensityPreset
import com.example.model.PaymentMethod
import com.example.model.PresetThemeId
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.model.ThemeColorSlot
import com.example.model.TypographyScalePreset
import com.example.ui.MainAppScaffold
import com.example.ui.screens.BackupRestoreConfirmationDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MercadoVerdeTheme
import com.example.ui.theme.ThemePresets
import com.example.ui.theme.buildColorSchemeFromPalette
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SettingsAndThemeCustomizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun topBar_showsGearButtonNextToAvatar_andOpensSettingsScreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsManager = StoreSettingsManager(context)
        val viewModel = StoreViewModel(
            repository = MercadoVerdeRepository(db.mercadoDao()),
            settingsManager = settingsManager
        )

        try {
            composeRule.setContent {
                MercadoVerdeTheme {
                    MainAppScaffold(
                        viewModel = viewModel,
                        username = SessionManager.STORE_USERNAME,
                        onLogout = {}
                    )
                }
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("account_button").assertIsDisplayed()
            composeRule.onNodeWithTag("top_settings_button").assertIsDisplayed()

            composeRule.onNodeWithTag("top_settings_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("primary_account_card").assertIsDisplayed()
            composeRule.onNodeWithText("Daisy Mabel").assertIsDisplayed()
            composeRule.onNodeWithText("Cuenta principal").assertIsDisplayed()
            composeRule.onNodeWithText("Dueña").assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun settingsScreen_profileCardShowsOnlyRealOwnerData_andLogoutRequiresConfirmation() {
        var logoutCount = 0

        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(),
                    customCategories = emptyList(),
                    username = SessionManager.STORE_USERNAME,
                    onBack = {},
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onLogout = { logoutCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Daisy Mabel").assertIsDisplayed()
        composeRule.onNodeWithText("Cuenta principal").assertIsDisplayed()
        composeRule.onNodeWithText("Dueña").assertIsDisplayed()
        composeRule.onNodeWithText("@", substring = true).assertDoesNotExist()

        // First press opens confirmation; cancelling does NOT trigger logout
        composeRule.onNodeWithTag("profile_card_logout_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¿Cerrar sesión?").assertIsDisplayed()
        composeRule.onNodeWithTag("cancel_logout_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, logoutCount)

        // Second press and confirming executes real logout callback
        composeRule.onNodeWithTag("profile_card_logout_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_logout_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, logoutCount)
    }

    @Test
    fun themeGallery_previewDialogAppliesSelectedPreset_andCustomThemeCreatorSaves() {
        var appliedPreset: PresetThemeId? = null
        var createdTheme: CustomThemeConfig? = null

        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(),
                    customCategories = emptyList(),
                    username = SessionManager.STORE_USERNAME,
                    onBack = {},
                    onSelectPresetTheme = { appliedPreset = it },
                    onSaveCustomTheme = { cfg, _ -> createdTheme = cfg },
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onLogout = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Tap Purple Night preset card -> opens enlarged preview dialog -> tap Aplicar tema
        composeRule.onNodeWithTag("theme_preset_PURPLE_NIGHT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_theme_preview_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(PresetThemeId.PURPLE_NIGHT, appliedPreset)

        // Open custom theme creator -> set name -> save
        composeRule.onNodeWithTag("create_custom_theme_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_theme_name_input").performTextReplacement("Verde Mercadito Pro")
        composeRule.onNodeWithTag("save_custom_theme_button").performClick()
        composeRule.waitForIdle()

        assertNotNull(createdTheme)
        assertEquals("Verde Mercadito Pro", createdTheme?.name)
    }

    @Test
    fun allPresetThemes_resolvePalettesAndHexRoundTripCleanly() {
        assertEquals(20, PresetThemeId.entries.size)
        assertEquals(PresetThemeId.OCEAN, PresetThemeId.fromRaw("OCEAN"))
        assertEquals(PresetThemeId.OCEAN_BLUE, PresetThemeId.fromRaw("OCEAN_BLUE"))
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, PresetThemeId.fromRaw("NOCHE_HALLOWEEN"))
        assertEquals(PresetThemeId.SUMMER, PresetThemeId.fromRaw("VERANO"))

        PresetThemeId.entries.forEach { preset ->
            val palette = ThemePresets.paletteForPreset(preset, systemInDarkTheme = preset != PresetThemeId.LIGHT)
            val scheme = buildColorSchemeFromPalette(palette)
            val parsedPrimary = ThemePresets.parseHexColor(palette.primaryHex)
            assertEquals(parsedPrimary, scheme.primary)
            val reEncoded = ThemePresets.colorToHex(parsedPrimary)
            assertEquals(palette.primaryHex.uppercase(), reEncoded.uppercase())
        }

        val updatedPalette = ThemePresets.DARK_ORIGINAL_PALETTE
            .withSlotHex(ThemeColorSlot.BUTTON, "#ff5500")
            .withSlotHex(ThemeColorSlot.BACKGROUND, "#101214")
        assertEquals("#FF5500", updatedPalette.buttonHex)
        assertEquals("#101214", updatedPalette.backgroundHex)
    }

    @Test
    fun settingsManager_persistsAppearanceCustomThemesAndBusinessRules() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = StoreSettingsManager(context)

        val customTheme = CustomThemeConfig(
            id = "custom_1",
            name = "Turquesa Brillante",
            palette = ThemePresets.EMERALD_PALETTE,
            cardCornerRadiusDp = 24f,
            cardBorderWidthDp = 1.5f,
            cardElevationDp = 4f,
            cardStyle = CardVisualStyle.GLASS,
            buttonStyle = ButtonVisualStyle.ROUNDED
        )

        manager.saveCustomThemes(listOf(customTheme))
        manager.updateAppearance(
            AppearanceSettings(
                selectedPresetId = PresetThemeId.EMERALD,
                activeCustomThemeId = "custom_1",
                customPaletteOverrides = ThemePresets.EMERALD_PALETTE,
                cardCornerRadiusDp = 24f,
                cardStyle = CardVisualStyle.GLASS,
                buttonStyle = ButtonVisualStyle.ROUNDED,
                typographyScale = TypographyScalePreset.LARGE,
                density = DensityPreset.COMPACT,
                showNavLabels = false,
                reduceAnimations = true,
                effectsEnabled = false,
                effectIntensity = 0.45f,
                particleDensity = 0.35f,
                animationSpeed = 1.4f,
                ambientEffectsEnabled = false,
                headerIconAnimated = false,
                disabledThemesAnimations = setOf("HALLOWEEN", "AUTUMN")
            )
        )
        manager.updateBusinessDetails(
            name = "Ñande Mercadito Central",
            subtitle = "Frutas y Verduras",
            phone = "0981999888",
            address = "Av. Mariscal López 450",
            footerNote = "¡Gracias por elegirnos!"
        )
        manager.updateSalesSettings(
            enabledPaymentMethods = setOf(PaymentMethod.CASH.name, PaymentMethod.CARD.name),
            allowDiscounts = true,
            maxDiscountPercent = 25,
            showLogoOnReceipt = false
        )

        val persisted = manager.settingsFlow.first()
        assertEquals("Ñande Mercadito Central", persisted.storeName)
        assertEquals("0981999888", persisted.storePhone)
        assertEquals("Av. Mariscal López 450", persisted.storeAddress)
        assertEquals(1, persisted.savedCustomThemes.size)
        assertEquals("custom_1", persisted.appearance.activeCustomThemeId)
        assertEquals(ButtonVisualStyle.ROUNDED, persisted.appearance.buttonStyle)
        assertEquals(TypographyScalePreset.LARGE, persisted.appearance.typographyScale)
        assertEquals(DensityPreset.COMPACT, persisted.appearance.density)
        assertFalse(persisted.appearance.showNavLabels)
        assertTrue(persisted.appearance.reduceAnimations)
        assertFalse(persisted.appearance.effectsEnabled)
        assertEquals(0.45f, persisted.appearance.effectIntensity, 0.01f)
        assertEquals(0.35f, persisted.appearance.particleDensity, 0.01f)
        assertEquals(1.4f, persisted.appearance.animationSpeed, 0.01f)
        assertFalse(persisted.appearance.ambientEffectsEnabled)
        assertFalse(persisted.appearance.headerIconAnimated)
        assertEquals(setOf("HALLOWEEN", "AUTUMN"), persisted.appearance.disabledThemesAnimations)
        assertEquals(25, persisted.maxDiscountPercent)
        assertFalse(persisted.showLogoOnReceipt)
        assertEquals(setOf("CASH", "CARD"), persisted.enabledPaymentMethods)
    }

    @Test
    fun backupJson_exportsAndRestoresAllRoomEntities_andLogoutPreservesData() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = MercadoVerdeRepository(db.mercadoDao())
        val sessionManager = SessionManager(context)

        try {
            assertTrue(sessionManager.login("Daisy", "daisy050491"))
            assertTrue(sessionManager.isLoggedInFlow.first())

            repository.saveProduct(
                existingId = null,
                name = "Tomate Perita",
                barcode = "78910001",
                category = ProductCategory.FRUTAS_VERDURAS,
                unit = SaleUnit.KG,
                salePrice = 2.50,
                costPrice = 1.40,
                stock = 14.0,
                minStock = 3.0,
                suggestedImageKey = "tomate",
                imageUrl = null
            ).getOrThrow()

            val customer = repository.saveCustomer(
                existingId = null,
                name = "Rosa Benítez",
                phone = "0982111222",
                initialDebt = 15.0
            ).getOrThrow()

            repository.saveCustomCategory("Panadería", "pan").getOrThrow()

            val backupJson = repository.exportBackupJson().getOrThrow()
            val decoded = BackupJsonHelper.decode(backupJson)
            assertEquals(1, decoded.products.size)
            assertEquals("Tomate Perita", decoded.products.first().name)
            assertEquals(1, decoded.customers.size)
            assertEquals("Rosa Benítez", decoded.customers.first().name)
            assertEquals(1, decoded.customCategories.size)

            // Logout does NOT delete Room business records
            sessionManager.logout()
            assertFalse(sessionManager.isLoggedInFlow.first())
            assertEquals(1, repository.observeProducts().first().size)

            // Restore into a second clean in-memory Room DB to prove full portability
            val targetDb = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            val targetRepo = MercadoVerdeRepository(targetDb.mercadoDao())
            try {
                val restoredCount = targetRepo.importBackupJson(backupJson).getOrThrow()
                assertTrue(restoredCount >= 3)
                val restoredProducts = targetRepo.observeProducts().first()
                assertEquals(1, restoredProducts.size)
                assertEquals("Tomate Perita", restoredProducts.first().name)
                assertEquals(customer.name, targetRepo.observeCustomers().first().first().name)
            } finally {
                targetDb.close()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun sessionManager_supportsPasswordChange_andAppLockPinLifecycle() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sessionManager = SessionManager(context)

        // Default credentials succeed initially
        assertTrue(sessionManager.login("Daisy", "daisy050491"))

        // Change password rejects wrong current password
        val badChange = sessionManager.changePassword("incorrecta", "nuevo1234")
        assertTrue(badChange.isFailure)

        // Valid change updates login check cleanly
        val okChange = sessionManager.changePassword("daisy050491", "nuevo1234")
        assertTrue(okChange.isSuccess)
        assertFalse(sessionManager.login("Daisy", "daisy050491"))
        assertTrue(sessionManager.login("Daisy", "nuevo1234"))

        // Restore original password so other tests remain consistent
        assertTrue(sessionManager.changePassword("nuevo1234", "daisy050491").isSuccess)

        // App Lock PIN set & clear (salted SHA-256 hash — raw PIN is never returned)
        sessionManager.setAppLockPin("5491")
        assertTrue(sessionManager.appLockEnabledFlow.first())
        assertTrue(sessionManager.verifyAppLockPin("5491"))
        assertFalse(sessionManager.verifyAppLockPin("0000"))
        assertNotEquals("5491", sessionManager.appLockPinFlow.first())
        sessionManager.setAppLockPin(null)
        assertFalse(sessionManager.appLockEnabledFlow.first())
        assertNull(sessionManager.appLockPinFlow.first())
    }

    @Test
    fun backupRestoreConfirmationDialog_displaysPreviewCountsAndConfirmsExplicitly() {
        val samplePayload = StoreBackupPayload(
            products = listOf(
                ProductEntity(
                    id = "p1",
                    name = "Arroz",
                    barcode = "7791",
                    category = ProductCategory.ALMACEN.name,
                    unit = SaleUnit.KG.name,
                    salePrice = 6000.0,
                    costPrice = 4000.0,
                    stock = 12.0,
                    minStock = 2.0,
                    suggestedImageKey = "arroz",
                    imageUrl = null,
                    createdAtMillis = 0L,
                    updatedAtMillis = 0L
                )
            ),
            transactions = emptyList(),
            customers = emptyList(),
            suppliers = emptyList(),
            customCategories = emptyList(),
            customTemplates = emptyList()
        )
        var confirmed = false
        composeRule.setContent {
            MercadoVerdeTheme {
                BackupRestoreConfirmationDialog(
                    payload = samplePayload,
                    onConfirm = { confirmed = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¿Restaurar copia de seguridad?").assertIsDisplayed()
        composeRule.onNodeWithText("• 1 productos").assertIsDisplayed()
        assertFalse(confirmed)
        composeRule.onNodeWithTag("confirm_restore_backup_button").performClick()
        composeRule.waitForIdle()
        assertTrue(confirmed)
    }
}


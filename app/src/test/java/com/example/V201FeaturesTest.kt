package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SessionManager
import com.example.data.AppUpdateDownloadState
import com.example.data.AppUpdateInfo
import com.example.data.AppUpdateManager
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.OpenFoodFactsProduct
import com.example.data.ProductCatalogMapper
import com.example.data.ReceiptPrinterHelper
import com.example.data.StoreSettingsManager
import com.example.model.AppearanceSettings
import com.example.model.PaymentMethod
import com.example.model.PresetThemeId
import com.example.model.ProductCategory
import com.example.model.SaleLineItem
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.model.StoreTransaction
import com.example.model.TicketPaperWidth
import com.example.model.TransactionType
import com.example.ui.MainAppScaffold
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.ThermalReceiptDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MercadoVerdeTheme
import com.example.ui.theme.ThemePresets
import com.example.ui.theme.buildColorSchemeFromPalette
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class V201FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildConfig_versionIs201AndCode301() {
        assertEquals("2.0.1", BuildConfig.VERSION_NAME)
        assertEquals(301, BuildConfig.VERSION_CODE)
    }

    @Test
    fun ticketPaperWidth_parsesPcAndAndroidValues() {
        assertEquals(TicketPaperWidth.MM_58, TicketPaperWidth.fromRaw("58mm"))
        assertEquals(TicketPaperWidth.MM_80, TicketPaperWidth.fromRaw("80mm"))
        assertEquals(TicketPaperWidth.MM_58, TicketPaperWidth.fromRaw("MM_58"))
        assertEquals(TicketPaperWidth.MM_80, TicketPaperWidth.fromRaw("MM_80"))
        assertEquals("58mm", TicketPaperWidth.MM_58.shortChipLabel)
        assertEquals("80mm", TicketPaperWidth.MM_80.shortChipLabel)
    }

    @Test
    fun christmasTheme_presetColorsAndAppearanceSyncMatchSpec() {
        val parsedFromId = AppearanceSettings.fromJson("""{"preset":"CHRISTMAS"}""")
        assertEquals(PresetThemeId.CHRISTMAS, parsedFromId.selectedPresetId)

        val parsedFromTitle = AppearanceSettings.fromJson("""{"selectedPresetId":"Navidad"}""")
        assertEquals(PresetThemeId.CHRISTMAS, parsedFromTitle.selectedPresetId)

        val palette = ThemePresets.paletteForPreset(PresetThemeId.CHRISTMAS)
        assertEquals("#060C09", palette.backgroundHex)
        assertEquals("#0B1A13", palette.surfaceHex)
        assertEquals("#10241B", palette.surfaceElevatedHex)
        assertEquals("#163024", palette.surfaceVariantHex)
        assertEquals("#254D3B", palette.borderHex)
        assertEquals("#2B1519", palette.selectedHex)
        assertEquals("#F5C451", palette.primaryHex)
        assertEquals("#241700", palette.onPrimaryHex)
        assertEquals("#E5484D", palette.secondaryHex)
        assertEquals("#FFFFFF", palette.onSecondaryHex)
        assertEquals("#F7F5EF", palette.highlightTextHex)
        assertEquals("#B2BEB7", palette.secondaryTextHex)
        assertEquals("#4ADE80", palette.gainHex)
        assertEquals("#F87171", palette.dangerHex)
        assertEquals("#F59E0B", palette.warningHex)

        val scheme = buildColorSchemeFromPalette(palette)
        assertEquals(Color(0xFFF5C451), scheme.primary)
        assertEquals(Color(0xFF241700), scheme.onPrimary)
        assertEquals(Color(0xFFE5484D), scheme.secondary)
        assertEquals(Color(0xFFFFFFFF), scheme.onSecondary)
        assertEquals(Color(0xFF060C09), scheme.background)
        assertEquals(Color(0xFF0B1A13), scheme.surface)
        assertEquals(Color(0xFFF7F5EF), scheme.onBackground)
    }

    @Test
    fun thermalReceiptDialog_rendersPcLayoutTogglesWidthAndVoidsCleanly() {
        val items = listOf(
            SaleLineItem(
                productId = "p1",
                productName = "Yerba Mate Kurupí",
                unit = SaleUnit.UNID.name,
                quantity = 2.0,
                unitSalePrice = 15000.0,
                unitCostPrice = 10000.0,
                presentationId = "pres1",
                presentationName = "Caja 500g"
            )
        )
        val activeTx = StoreTransaction(
            id = "ab12cd34ef56",
            type = TransactionType.SALE.name,
            totalAmount = 27000.0,
            discountAmount = 3000.0,
            costTotal = 20000.0,
            paymentMethod = PaymentMethod.CASH.name,
            description = "2x Yerba Mate Kurupí",
            itemsJson = SaleLineItem.encodeList(items),
            itemCount = 1,
            customerName = "Carlos Gómez",
            createdAtMillis = 1733050800000L,
            isReturned = false,
            cashReceived = 50000.0
        )
        val settings = StoreSettings(
            storeName = "Ñande Mercadito",
            storeSubtitle = "Almacén de barrio",
            storeRuc = "80012345-6",
            storeAddress = "Av. Mariscal López 123",
            storePhone = "0981555444",
            ticketPaperWidth = TicketPaperWidth.MM_58,
            receiptFooterNote = "¡Gracias por su compra!"
        )

        var voidTriggered = false
        composeRule.setContent {
            MercadoVerdeTheme(
                settings = settings.copy(
                    appearance = AppearanceSettings(selectedPresetId = PresetThemeId.CHRISTMAS)
                )
            ) {
                ThermalReceiptDialog(
                    transaction = activeTx,
                    settings = settings,
                    onSavePrinter = { _, _ -> },
                    onReturnSale = { voidTriggered = true },
                    onShowMessage = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("thermal_receipt_paper").assertIsDisplayed()
        composeRule.onNodeWithText("ÑANDE MERCADITO").assertIsDisplayed()
        composeRule.onNodeWithText("RUC: 80012345-6").assertIsDisplayed()
        composeRule.onNodeWithText("Tel: 0981555444").assertIsDisplayed()
        composeRule.onNodeWithText("Ticket: #AB12CD34").assertIsDisplayed()
        composeRule.onNodeWithText("Pago: Efectivo").assertIsDisplayed()
        composeRule.onNodeWithText("Cliente: Carlos Gómez").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Yerba Mate Kurupí — Caja 500g").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Descuento (10%):").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Recibido:").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Vuelto:").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("¡Gracias por su compra!").performScrollTo().assertIsDisplayed()

        // Default width is 58mm -> toggle to 80mm updates print button label
        composeRule.onNodeWithText("Imprimir Ticket (58mm)").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_width_80mm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Imprimir Ticket (80mm)").assertIsDisplayed()

        // Void flow requires confirmation then calls onReturnSale
        composeRule.onNodeWithTag("receipt_void_sale_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("receipt_confirm_void_button").performClick()
        composeRule.waitForIdle()
        assertTrue(voidTriggered)
    }

    @Test
    fun thermalReceiptDialog_whenReturned_showsRedVoidBannerAndHidesVoidButton() {
        val voidedTx = StoreTransaction(
            id = "void998877",
            type = TransactionType.SALE.name,
            totalAmount = 15000.0,
            discountAmount = 0.0,
            costTotal = 10000.0,
            paymentMethod = PaymentMethod.TRANSFER.name,
            description = "1x Producto prueba",
            itemsJson = "[]",
            itemCount = 1,
            createdAtMillis = 1733050800000L,
            isReturned = true
        )
        composeRule.setContent {
            MercadoVerdeTheme {
                ThermalReceiptDialog(
                    transaction = voidedTx,
                    settings = StoreSettings(),
                    onSavePrinter = { _, _ -> },
                    onReturnSale = {},
                    onShowMessage = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("receipt_void_banner").assertIsDisplayed()
        composeRule.onNodeWithText("VENTA ANULADA").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_void_sale_button").assertDoesNotExist()
    }

    @Test
    fun mainAppScaffold_whenChristmasThemeSelected_rendersHeaderSnowAndFlakeIcon() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsMgr = StoreSettingsManager(context)
        val viewModel = StoreViewModel(MercadoVerdeRepository(db.mercadoDao()), settingsMgr)

        try {
            viewModel.updateAppearance(
                AppearanceSettings(
                    selectedPresetId = PresetThemeId.CHRISTMAS,
                    reduceAnimations = true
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
            composeRule.waitUntil(timeoutMillis = 5000) {
                composeRule.onAllNodesWithTag("christmas_header_snow_canvas").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("christmas_header_snow_canvas").assertIsDisplayed()
            composeRule.onNodeWithTag("christmas_header_flake_icon", useUnmergedTree = true).assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun settingsScreen_showsUnlinkedDeviceNoticeAndRucInput() {
        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(storeRuc = "80099999-1"),
                    customCategories = emptyList(),
                    username = SessionManager.OWNER_DISPLAY_NAME,
                    isCloudLinked = true,
                    isDeviceUnlinked = true,
                    onBack = {},
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onLogout = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_ACCOUNT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("device_unlinked_notice").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_tab_BUSINESS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("business_ruc_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("80099999-1").assertIsDisplayed()
    }

    @Test
    fun roomMigration4To5_preservesExistingTransactionsAndAddsCashReceived() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_4_5_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val openHelper = factory.create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS transactions (
                                id TEXT NOT NULL PRIMARY KEY,
                                type TEXT NOT NULL,
                                totalAmount REAL NOT NULL,
                                discountAmount REAL NOT NULL DEFAULT 0.0,
                                costTotal REAL NOT NULL,
                                paymentMethod TEXT NOT NULL,
                                description TEXT NOT NULL,
                                itemsJson TEXT NOT NULL,
                                itemCount INTEGER NOT NULL,
                                customerId TEXT,
                                customerName TEXT,
                                isReturned INTEGER NOT NULL DEFAULT 0,
                                createdAtMillis INTEGER NOT NULL,
                                updatedAtMillis INTEGER NOT NULL,
                                operationId TEXT NOT NULL DEFAULT ''
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val v4Db = openHelper.writableDatabase
            v4Db.execSQL(
                """
                INSERT INTO transactions (id, type, totalAmount, discountAmount, costTotal, paymentMethod, description, itemsJson, itemCount, isReturned, createdAtMillis, updatedAtMillis, operationId)
                VALUES ('tx_legacy', 'SALE', 25000.0, 0.0, 18000.0, 'CASH', '1x Queso Paraguay', '[]', 1, 0, 1730000000000, 1730000000000, 'op_legacy')
                """.trimIndent()
            )

            MercadoDatabase.MIGRATION_4_5.migrate(v4Db)

            v4Db.query("SELECT id, totalAmount, cashReceived FROM transactions WHERE id = 'tx_legacy'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("tx_legacy", cursor.getString(0))
                assertEquals(25000.0, cursor.getDouble(1), 0.01)
                assertEquals(0.0, cursor.getDouble(2), 0.01)
            }
        } finally {
            openHelper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun escPosAndTabularReceipt_normalizeGuaraniAndIncludeColumns() {
        val items = listOf(
            SaleLineItem(
                productId = "p1",
                productName = "Yerba Ñande",
                unit = SaleUnit.UNID.name,
                quantity = 2.0,
                unitSalePrice = 12000.0,
                unitCostPrice = 9000.0
            )
        )
        val createdAt = 1733050800000L
        val text58 = MercadoVerdeRepository.buildReceiptText(
            settings = StoreSettings(),
            transactionId = "tx12345678",
            createdAtMillis = createdAt,
            lineItems = items,
            rawSubtotal = 24000.0,
            discountAmount = 0.0,
            totalAmount = 24000.0,
            paymentMethod = PaymentMethod.CASH,
            customerName = null,
            isReturned = false,
            cashReceived = 0.0,
            paperWidth = TicketPaperWidth.MM_58
        )
        val text80 = MercadoVerdeRepository.buildReceiptText(
            settings = StoreSettings(),
            transactionId = "tx12345678",
            createdAtMillis = createdAt,
            lineItems = items,
            rawSubtotal = 24000.0,
            discountAmount = 0.0,
            totalAmount = 24000.0,
            paymentMethod = PaymentMethod.CASH,
            customerName = null,
            isReturned = false,
            cashReceived = 0.0,
            paperWidth = TicketPaperWidth.MM_80
        )
        assertTrue(text58.contains("PRODUCTO"))
        assertTrue(text58.contains("CANT x PRECIO"))
        assertTrue(text80.contains("TOTAL"))

        val escPosBytes = ReceiptPrinterHelper.buildEscPosBytes(text58)
        assertTrue(escPosBytes.isNotEmpty())
        assertEquals(0x1B.toByte(), escPosBytes[0])
        assertEquals(0x40.toByte(), escPosBytes[1])
        val decoded = String(escPosBytes, Charsets.ISO_8859_1)
        assertTrue(decoded.contains("Gs."))
        assertTrue(decoded.contains("Nande"))
    }

    @Test
    fun appUpdateManager_validatesHttpsUrlsAndSha256() {
        assertTrue(AppUpdateManager.isValidHttpsDownloadUrl("https://github.com/user/repo/releases/download/v2.0.2/app.apk"))
        assertFalse(AppUpdateManager.isValidHttpsDownloadUrl("http://insecure.example.com/app.apk"))
        assertFalse(AppUpdateManager.isValidHttpsDownloadUrl("not-a-url"))

        val tempFile = File.createTempFile("apk_check_", ".bin")
        try {
            tempFile.writeText("NandeMercaditoAPKPayload")
            val digest = AppUpdateManager.computeSha256(tempFile)
            assertEquals(64, digest.length)
            assertTrue(AppUpdateManager.verifySha256(tempFile, digest))
            assertFalse(AppUpdateManager.verifySha256(tempFile, "0".repeat(64)))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun productCatalogMapper_prioritizesSpanishTitleAndHttpsImageOnly() {
        val httpsProduct = OpenFoodFactsProduct(
            code = "7891000100103",
            productNameEs = "Leche Entera",
            productName = "Whole Milk",
            brands = "Lactolanda, Cooperativa",
            categoriesTags = listOf("en:dairy"),
            imageFrontUrl = "https://images.openfoodfacts.org/milk.jpg"
        )
        val mapped = ProductCatalogMapper.mapToCandidate(
            product = httpsProduct,
            sourceLabel = "Open Food Facts"
        )
        assertNotNull(mapped)
        assertEquals("Leche Entera (Lactolanda)", mapped?.name)
        assertEquals(ProductCategory.ALMACEN, mapped?.category)
        assertEquals("https://images.openfoodfacts.org/milk.jpg", mapped?.imageUrl)

        val httpOnlyProduct = OpenFoodFactsProduct(
            code = "7891000100104",
            productName = "Café Clásico",
            imageUrl = "http://insecure.example.com/coffee.jpg"
        )
        val mappedNoHttps = ProductCatalogMapper.mapToCandidate(
            product = httpOnlyProduct,
            sourceLabel = "Open Food Facts"
        )
        assertNotNull(mappedNoHttps)
        assertNull(mappedNoHttps?.imageUrl)
    }

    @Test
    fun storeSettingsManager_togglesFavoriteProductsCleanly() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = StoreSettingsManager(context)
        manager.toggleFavoriteProduct("prod_fav_1")
        assertTrue("prod_fav_1" in manager.settingsFlow.first().favoriteProductIds)
        manager.toggleFavoriteProduct("prod_fav_1")
        assertFalse("prod_fav_1" in manager.settingsFlow.first().favoriteProductIds)
    }

    @Test
    fun appUpdatePromptDialog_displaysVersionDiffAndHandlesHttpsAndMandatory() {
        val optionalUpdate = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 302,
            latestVersionName = "2.0.2",
            releaseNotes = "Incluye mejoras de impresión y catálogo online.",
            downloadUrl = "https://example.com/nande-v2.0.2.apk",
            mandatoryUpdate = false
        )
        var openedUrl: String? = null
        var dismissed = false
        composeRule.setContent {
            MercadoVerdeTheme {
                AppUpdatePromptDialog(
                    updateInfo = optionalUpdate,
                    onOpenBrowserFallback = { openedUrl = it },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hay una nueva versión: v2.0.2").assertIsDisplayed()
        composeRule.onNodeWithText("Incluye mejoras de impresión y catálogo online.").assertIsDisplayed()
        composeRule.onNodeWithTag("update_now_button").performClick()
        composeRule.waitForIdle()
        assertEquals("https://example.com/nande-v2.0.2.apk", openedUrl)

        composeRule.onNodeWithTag("update_later_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun appUpdatePromptDialog_mandatoryHidesLaterAndIgnoresNonHttpsUrl() {
        val mandatoryHttpUpdate = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 302,
            latestVersionName = "2.0.2",
            releaseNotes = "Actualización obligatoria",
            downloadUrl = "http://insecure.example.com/app.apk",
            mandatoryUpdate = true
        )
        var openedUrl: String? = null
        composeRule.setContent {
            MercadoVerdeTheme {
                AppUpdatePromptDialog(
                    updateInfo = mandatoryHttpUpdate,
                    onOpenBrowserFallback = { openedUrl = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hay una nueva versión: v2.0.2").assertIsDisplayed()
        composeRule.onNodeWithTag("update_later_button").assertDoesNotExist()
        composeRule.onNodeWithTag("update_now_button").performClick()
        composeRule.waitForIdle()
        assertNull(openedUrl)
    }
}


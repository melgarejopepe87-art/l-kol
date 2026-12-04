package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthScreen
import com.example.auth.SessionManager
import com.example.data.AppUpdateInfo
import com.example.data.ConnectedDevice
import com.example.data.CustomerEntity
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.ProductEntity
import com.example.data.SyncStatus
import com.example.data.TransactionEntity
import com.example.model.PaymentMethod
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.model.TransactionType
import com.example.model.detectLegacyCurrencyCandidates
import com.example.model.formatGuaranies
import com.example.model.parseGuaraniesInput
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MercadoVerdeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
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
class Stage5SyncAndGuaraniTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formatAndParseGuaranies_matchesParaguayanIntegerRules() {
        assertEquals("₲ 0", formatGuaranies(0.0))
        assertEquals("₲ 10.000", formatGuaranies(10000.0))
        assertEquals("₲ 25.000", formatGuaranies(25000.0))
        assertEquals("₲ 150.000", formatGuaranies(150000.0))
        assertEquals("₲ 1.000.000", formatGuaranies(1000000.0))
        assertEquals("-₲ 5.000", formatGuaranies(-5000.0))

        assertEquals(10000.0, parseGuaraniesInput("10000"), 0.001)
        assertEquals(10000.0, parseGuaraniesInput("10.000"), 0.001)
        assertEquals(1000000.0, parseGuaraniesInput("₲ 1.000.000"), 0.001)
        assertEquals(25000.0, parseGuaraniesInput("Gs 25.000"), 0.001)
    }

    @Test
    fun legacyCurrencyDetectionAndExplicitConversion_neverSilentlyModifiesRecords() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.mercadoDao()
        val repo = MercadoVerdeRepository(dao)

        try {
            val now = System.currentTimeMillis()
            dao.upsertProduct(
                ProductEntity(
                    id = "legacy_prod_1",
                    name = "Gaseosa 2L",
                    barcode = "779001",
                    category = ProductCategory.COSAS_FRIAS.name,
                    unit = SaleUnit.UNID.name,
                    salePrice = 2.0,
                    costPrice = 1.5,
                    stock = 10.0,
                    minStock = 2.0,
                    suggestedImageKey = "bebida_fria",
                    imageUrl = null,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )

            val savedCust = repo.saveCustomer(
                existingId = null,
                name = "Juan Pérez",
                phone = "0981222333",
                initialDebt = 4.0
            ).getOrThrow()

            val products = repo.observeProducts().first()
            val savedProd = products.first { it.id == "legacy_prod_1" }
            val customers = repo.observeCustomers().first()
            // Values must remain untouched until user explicitly chooses a conversion factor
            assertEquals(2.0, savedProd.salePrice, 0.001)
            assertEquals(1.5, savedProd.costPrice, 0.001)
            assertEquals(4.0, customers.first { it.id == savedCust.id }.totalDebt, 0.001)

            val candidates = detectLegacyCurrencyCandidates(
                products = products,
                customers = customers,
                suppliers = emptyList(),
                transactions = emptyList()
            )
            assertEquals(2, candidates.size)

            val updatedCount = repo.applyExplicitCurrencyFactor(7500.0).getOrThrow()
            assertTrue(updatedCount >= 2)

            val convertedProd = repo.observeProducts().first().first { it.id == savedProd.id }
            val convertedCust = repo.observeCustomers().first().first { it.id == savedCust.id }
            assertEquals(15000.0, convertedProd.salePrice, 0.001)
            assertEquals(11250.0, convertedProd.costPrice, 0.001)
            assertEquals(30000.0, convertedCust.totalDebt, 0.001)
        } finally {
            db.close()
        }
    }

    @Test
    fun clearAllUserData_isolatesDifferentAccountsCleanly() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.mercadoDao()
        val now = System.currentTimeMillis()

        try {
            dao.upsertProduct(
                ProductEntity(
                    id = "p_account_a",
                    name = "Producto Cuenta A",
                    barcode = "",
                    category = ProductCategory.ALMACEN.name,
                    unit = SaleUnit.UNID.name,
                    salePrice = 12000.0,
                    costPrice = 8000.0,
                    stock = 5.0,
                    minStock = 2.0,
                    suggestedImageKey = "almacen",
                    imageUrl = null,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            dao.upsertCustomer(
                CustomerEntity(
                    id = "c_a",
                    name = "Cliente A",
                    phone = "0981000000",
                    totalDebt = 25000.0,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            dao.insertTransaction(
                TransactionEntity(
                    id = "tx_a",
                    type = TransactionType.SALE.name,
                    totalAmount = 12000.0,
                    paymentMethod = PaymentMethod.CASH.name,
                    description = "Venta prueba",
                    itemCount = 1L,
                    customerId = null,
                    customerName = null,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )

            assertEquals(1, dao.getAllProducts().size)
            dao.clearAllUserData()

            assertTrue(dao.getAllProducts().isEmpty())
            assertTrue(dao.getAllCustomers().isEmpty())
            assertTrue(dao.getAllTransactions().isEmpty())
            assertTrue(dao.getAllSuppliers().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun syncAndUpdateModels_reportAccurateStatusAndVersionParity() {
        assertEquals("Sincronizado", SyncStatus.SYNCED.label)
        assertEquals("Sincronizando", SyncStatus.SYNCING.label)
        assertEquals("Sin conexión", SyncStatus.OFFLINE.label)

        val upToDate = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 301,
            latestVersionName = "2.0.1"
        )
        assertFalse(upToDate.hasUpdate)

        val sameCodeDifferentName = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 301,
            latestVersionName = "2.0.2"
        )
        assertFalse(sameCodeDifferentName.hasUpdate)

        val updateAvailable = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 302,
            latestVersionName = "2.0.2",
            releaseNotes = "Mejoras de velocidad"
        )
        assertTrue(updateAvailable.hasUpdate)
    }

    @Test
    fun settingsScreen_showsConnectedDevicesUpdateAndGuaraniInfoWithoutAtSymbol() {
        var checkUpdatesTriggered = false
        var forceSyncTriggered = false
        val devices = listOf(
            ConnectedDevice(
                id = "dev_1",
                deviceName = "Caja Principal Samsung",
                userName = "Daisy Mabel",
                appVersionName = "2.0.1",
                appVersionCode = 301,
                isOnline = true,
                syncStatus = SyncStatus.SYNCED,
                lastSeenAtMillis = System.currentTimeMillis(),
                isCurrentDevice = true
            ),
            ConnectedDevice(
                id = "dev_2",
                deviceName = "Celular Depósito Motorola",
                userName = "Daisy Mabel",
                appVersionName = "2.0.1",
                appVersionCode = 301,
                isOnline = true,
                syncStatus = SyncStatus.SYNCED,
                lastSeenAtMillis = System.currentTimeMillis(),
                isCurrentDevice = false
            )
        )

        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(),
                    customCategories = emptyList(),
                    username = SessionManager.OWNER_DISPLAY_NAME,
                    syncStatus = SyncStatus.SYNCED,
                    isCloudLinked = true,
                    connectedDevices = devices,
                    appUpdateInfo = AppUpdateInfo(
                        localVersionCode = 301,
                        localVersionName = "2.0.1",
                        latestVersionCode = 302,
                        latestVersionName = "2.0.2",
                        releaseNotes = "Nueva versión disponible para todos los celulares"
                    ),
                    onBack = {},
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onForceSync = { forceSyncTriggered = true },
                    onCheckUpdates = { checkUpdatesTriggered = true },
                    onLogout = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Privacy rule: SettingsScreen must never display raw '@' email characters
        composeRule.onNodeWithText("@", substring = true).assertDoesNotExist()

        // Filter to Cuenta tab to inspect connected devices card
        composeRule.onNodeWithTag("settings_tab_ACCOUNT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("connected_devices_card").assertIsDisplayed()
        composeRule.onNodeWithText("Caja Principal Samsung").assertIsDisplayed()
        composeRule.onNodeWithText("Celular Depósito Motorola").assertIsDisplayed()
        composeRule.onNodeWithTag("force_sync_button").performScrollTo().performClick()
        assertTrue(forceSyncTriggered)

        // Filter to Datos tab for Guaraní review button
        composeRule.onNodeWithTag("settings_tab_DATA").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_currency_review_button").performScrollTo().assertIsDisplayed()

        // Filter to Acerca de tab for check updates button
        composeRule.onNodeWithTag("settings_tab_ABOUT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("check_updates_button").performScrollTo().performClick()
        assertTrue(checkUpdatesTriggered)
    }

    @Test
    fun settingsScreen_whenLocalMode_showsConnectGoogleSyncButtonAndCallsCallback() {
        var connectTriggered = false

        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(),
                    customCategories = emptyList(),
                    username = SessionManager.OWNER_DISPLAY_NAME,
                    syncStatus = SyncStatus.OFFLINE,
                    isCloudLinked = false,
                    connectedDevices = emptyList(),
                    appUpdateInfo = AppUpdateInfo(),
                    onBack = {},
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onConnectCloudAccount = { connectTriggered = true },
                    onLogout = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_tab_ACCOUNT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Modo local").assertIsDisplayed()
        composeRule.onNodeWithTag("connect_google_sync_button").performScrollTo().performClick()
        assertTrue(connectTriggered)
    }

    @Test
    fun authScreen_authenticatesWithDaisyAndPassword_andRejectsInvalidCredentials() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sessionManager = SessionManager(context)
        runBlocking { sessionManager.logout() }

        var signedIn = false
        composeRule.setContent {
            MercadoVerdeTheme {
                AuthScreen(
                    sessionManager = sessionManager,
                    onSignedIn = { signedIn = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Attempt invalid password
        composeRule.onNodeWithTag("login_username_input").performTextInput("Daisy")
        composeRule.onNodeWithTag("login_password_input").performTextInput("wrongpass")
        composeRule.onNodeWithTag("login_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Usuario o contraseña incorrectos.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertFalse(signedIn)

        // Enter valid Daisy credentials
        composeRule.onNodeWithTag("login_password_input").performTextReplacement("daisy050491")
        composeRule.onNodeWithTag("login_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) { signedIn }
        assertTrue(signedIn)
        assertTrue(runBlocking { sessionManager.isLoggedInFlow.first() })

        runBlocking { sessionManager.logout() }
    }
}

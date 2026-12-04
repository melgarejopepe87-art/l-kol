package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SessionManager
import com.example.data.AppUpdateInfo
import com.example.data.AppVersionComparator
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.ProductEntity
import com.example.data.SyncStatus
import com.example.model.BarcodeLookupResult
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.ui.components.BarcodeScannerFilter
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MercadoVerdeTheme
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class V2UpgradeAndScannerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appVersion_isLockedToV201AndCode301() {
        assertEquals("2.0.1", BuildConfig.VERSION_NAME)
        assertEquals(301, BuildConfig.VERSION_CODE)
    }

    @Test
    fun barcodeScannerFilter_acceptsOnly1DFormatsAndRejectsQrAndUrls() {
        val allowed = listOf(
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E,
            Barcode.FORMAT_CODE_128,
            Barcode.FORMAT_CODE_39,
            Barcode.FORMAT_CODE_93,
            Barcode.FORMAT_ITF,
            Barcode.FORMAT_CODABAR
        )
        allowed.forEach { format ->
            assertTrue("Expected 1D format $format to be allowed", BarcodeScannerFilter.isAllowed1DFormat(format))
            assertEquals("784000123456", BarcodeScannerFilter.filterValid1DBarcode(format, "784000123456"))
        }

        val rejectedFormats = listOf(
            Barcode.FORMAT_QR_CODE,
            Barcode.FORMAT_DATA_MATRIX,
            Barcode.FORMAT_AZTEC,
            Barcode.FORMAT_PDF417
        )
        rejectedFormats.forEach { format ->
            assertFalse("Expected 2D format $format to be rejected", BarcodeScannerFilter.isAllowed1DFormat(format))
            assertNull(BarcodeScannerFilter.filterValid1DBarcode(format, "784000123456"))
        }

        // Reject HTTP/HTTPS URLs and ?pair= tokens regardless of symbology
        assertNull(BarcodeScannerFilter.filterValid1DBarcode(Barcode.FORMAT_CODE_128, "https://nande.app/?pair=123"))
        assertNull(BarcodeScannerFilter.filterValid1DBarcode(Barcode.FORMAT_CODE_128, "http://192.168.1.50:3000"))
        assertNull(BarcodeScannerFilter.filterValid1DBarcode(Barcode.FORMAT_CODE_128, "nande://sync?pair=xyz987"))
        assertNull(BarcodeScannerFilter.filterValid1DBarcode(Barcode.FORMAT_EAN_13, "   "))
    }

    @Test
    fun lookupBarcode_prioritizesPresentationBarcodeBeforeProductBarcode() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.mercadoDao()
        val repo = MercadoVerdeRepository(dao)

        try {
            val now = System.currentTimeMillis()
            val presentations = listOf(
                ProductPresentation(
                    id = "pres_cubeta_30",
                    name = "Una cubeta (30 unidades)",
                    unitsEquivalent = 30.0,
                    salePrice = 36000.0,
                    barcode = "78499900030",
                    isDefault = true
                ),
                ProductPresentation(
                    id = "pres_docena_12",
                    name = "Una docena (12 unidades)",
                    unitsEquivalent = 12.0,
                    salePrice = 16000.0,
                    barcode = "78499900012",
                    isDefault = false
                )
            )
            dao.upsertProduct(
                ProductEntity(
                    id = "prod_huevos",
                    name = "Huevo",
                    barcode = "78499900001",
                    category = ProductCategory.ALMACEN.name,
                    unit = SaleUnit.UNID.name,
                    salePrice = 1500.0,
                    costPrice = 900.0,
                    stock = 300.0,
                    minStock = 30.0,
                    suggestedImageKey = "huevo",
                    imageUrl = null,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    presentationsJson = ProductPresentation.encodeList(presentations)
                )
            )

            // Presentation barcode match returns matchedPresentationId
            val presResult = repo.lookupBarcode("78499900012", emptyList()) as BarcodeLookupResult.ExistingProduct
            assertEquals("prod_huevos", presResult.product.id)
            assertEquals("pres_docena_12", presResult.matchedPresentationId)

            // Product base barcode fallback returns matchedPresentationId == null
            val baseResult = repo.lookupBarcode("78499900001", emptyList()) as BarcodeLookupResult.ExistingProduct
            assertEquals("prod_huevos", baseResult.product.id)
            assertNull(baseResult.matchedPresentationId)
        } finally {
            db.close()
        }
    }

    @Test
    fun appVersionComparator_comparesSemverAndVersionCodeAccurately() {
        assertTrue(AppVersionComparator.compareSemver("3.0.0", "2.0.0") > 0)
        assertTrue(AppVersionComparator.compareSemver("2.0.1", "2.0.0") > 0)
        assertTrue(AppVersionComparator.compareSemver("v2.1.0", "2.0.0") > 0)
        assertEquals(0, AppVersionComparator.compareSemver("2.0.0", "2.0"))
        assertTrue(AppVersionComparator.compareSemver("1.9.5", "2.0.0") < 0)

        assertFalse(
            AppVersionComparator.isNewerVersion(
                remoteCode = 200,
                remoteName = "2.0.0",
                localCode = 200,
                localName = "2.0.0"
            )
        )
        assertTrue(
            AppVersionComparator.isNewerVersion(
                remoteCode = 200,
                remoteName = "2.0.1",
                localCode = 200,
                localName = "2.0.0"
            )
        )
        assertTrue(
            AppVersionComparator.isNewerVersion(
                remoteCode = 205,
                remoteName = "2.0.0",
                localCode = 200,
                localName = "2.0.0"
            )
        )
        assertTrue(
            AppVersionComparator.isHigherCandidate(
                candidateCode = 300,
                candidateName = "3.0.0",
                currentCode = 205,
                currentName = "2.1.0"
            )
        )
    }

    @Test
    fun settingsScreen_updateBanner_showsUpToDateAndActualizarButtonCorrectly() {
        val upToDateInfo = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 301,
            latestVersionName = "2.0.1"
        )

        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(),
                    customCategories = emptyList(),
                    username = SessionManager.OWNER_DISPLAY_NAME,
                    syncStatus = SyncStatus.SYNCED,
                    isCloudLinked = true,
                    connectedDevices = emptyList(),
                    appUpdateInfo = upToDateInfo,
                    onBack = {},
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onLogout = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_ABOUT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ñande Mercadito para Android · v2.0.1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Estás al día (v2.0.1)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("update_app_button").assertDoesNotExist()
    }

    @Test
    fun settingsScreen_whenRemoteNewerWithValidUrl_showsBannerAndActualizarButton() {
        val newReleaseInfo = AppUpdateInfo(
            localVersionCode = 301,
            localVersionName = "2.0.1",
            latestVersionCode = 302,
            latestVersionName = "2.0.2",
            releaseNotes = "Sincronización instantánea con PC v2.0.2",
            downloadUrl = "https://example.com/downloads/nande-mercadito-2.0.2.apk"
        )

        composeRule.setContent {
            MercadoVerdeTheme {
                SettingsScreen(
                    settings = StoreSettings(),
                    customCategories = emptyList(),
                    username = SessionManager.OWNER_DISPLAY_NAME,
                    syncStatus = SyncStatus.SYNCED,
                    isCloudLinked = true,
                    connectedDevices = emptyList(),
                    appUpdateInfo = newReleaseInfo,
                    onBack = {},
                    onCreateCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onLogout = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_ABOUT").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¡Hay una nueva versión disponible! (v2.0.2)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sincronización instantánea con PC v2.0.2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("update_app_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ACTUALIZAR").assertIsDisplayed()
    }
}

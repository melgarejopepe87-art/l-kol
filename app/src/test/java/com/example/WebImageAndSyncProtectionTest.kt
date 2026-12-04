package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.ProductImageStorage
import com.example.data.StoreSettingsManager
import com.example.data.WebProductImageSearchService
import com.example.model.AppearanceSettings
import com.example.model.PaymentMethod
import com.example.model.PresetThemeId
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import com.example.model.SeasonalThemeAdvisor
import com.example.model.StoreTransaction
import com.example.model.TransactionType
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class WebImageAndSyncProtectionTest {

    @Test
    fun storeSettingsManager_blocksStaleSunsetRollbackAndCacheSnapshots() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = StoreSettingsManager(context)

        // 1. Seed initial remote theme as SUNSET (Atardecer)
        val sunsetJson = AppearanceSettings(selectedPresetId = PresetThemeId.SUNSET).toJson().toString()
        val t0 = System.currentTimeMillis()
        mgr.applyRemoteStoreConfig(
            data = mapOf("appearanceJson" to sunsetJson, "storeName" to "Ñande Mercadito"),
            isFromCache = false,
            remoteUpdatedAtMillis = t0 - 60_000L,
            nowMillis = t0 - 60_000L
        )
        assertEquals(PresetThemeId.SUNSET, mgr.settingsFlow.first().appearance.selectedPresetId)

        // 2. User switches locally to HALLOWEEN_NIGHT -> returned StoreSettings matches immediately
        val updated = mgr.updateAppearanceTransform { current ->
            current.copy(
                selectedPresetId = PresetThemeId.HALLOWEEN_NIGHT,
                activeCustomThemeId = null,
                customPaletteOverrides = null
            )
        }
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, updated.appearance.selectedPresetId)

        // 3. Stale SUNSET snapshot arrives from Firestore cache -> must NOT revert
        mgr.applyRemoteStoreConfig(
            data = mapOf("appearanceJson" to sunsetJson),
            isFromCache = true,
            remoteUpdatedAtMillis = System.currentTimeMillis() + 10_000L
        )
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, mgr.settingsFlow.first().appearance.selectedPresetId)

        // 4. Stale SUNSET snapshot arrives from server (same old remote value / older timestamp) -> must NOT revert
        mgr.applyRemoteStoreConfig(
            data = mapOf("appearanceJson" to sunsetJson),
            isFromCache = false,
            remoteUpdatedAtMillis = System.currentTimeMillis() - 500L
        )
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, mgr.settingsFlow.first().appearance.selectedPresetId)

        // 5. Even if server timestamp advances slightly within grace window with an old echo value, must NOT revert
        mgr.applyRemoteStoreConfig(
            data = mapOf("appearanceJson" to sunsetJson),
            isFromCache = false,
            remoteUpdatedAtMillis = System.currentTimeMillis() + 10_000L
        )
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, mgr.settingsFlow.first().appearance.selectedPresetId)

        // 6. A genuinely different remote theme (e.g. CHRISTMAS from PC) with strictly newer timestamp DOES apply
        val christmasJson = AppearanceSettings(selectedPresetId = PresetThemeId.CHRISTMAS).toJson().toString()
        mgr.applyRemoteStoreConfig(
            data = mapOf("appearanceJson" to christmasJson),
            isFromCache = false,
            remoteUpdatedAtMillis = System.currentTimeMillis() + 5_000L
        )
        assertEquals(PresetThemeId.CHRISTMAS, mgr.settingsFlow.first().appearance.selectedPresetId)
    }

    @Test
    fun productImageStorage_persistsJpegToInternalDirectoryAndResolvesFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()

        val savedUri = ProductImageStorage.persistEncodedBytes(context, out.toByteArray())
        assertNotNull(savedUri)
        assertTrue(ProductImageStorage.isLocalAppImageUri(savedUri))

        val file = ProductImageStorage.localFileFromUri(savedUri)
        assertNotNull(file)
        assertTrue(file!!.exists())
        assertTrue(file.length() > 0L)
        assertTrue(file.name.endsWith(".jpg"))

        file.delete()
    }

    @Test
    fun webProductImageSearchService_parsesGoogleBingDdgMercadoLibreWikipediaAndUpc() {
        // URL sanitization
        assertEquals(
            "https://example.com/foto.jpg?w=400&h=400",
            WebProductImageSearchService.sanitizeHttpsImageUrl("http://example.com/foto.jpg?w=400\\u0026h=400")
        )
        assertNull(WebProductImageSearchService.sanitizeHttpsImageUrl("https://example.com/favicon.ico"))
        assertNull(WebProductImageSearchService.sanitizeHttpsImageUrl("https://example.com/icon.svg"))
        assertNull(WebProductImageSearchService.sanitizeHttpsImageUrl("data:image/png;base64,abc"))
        assertNull(
            WebProductImageSearchService.sanitizeHttpsImageUrl("https://example.com/" + "a".repeat(1010) + ".jpg")
        )

        // UPCitemdb JSON
        val upcJson = """
            {
              "code": "OK",
              "items": [
                {
                  "ean": "7790895000997",
                  "title": "Coca-Cola Sabor Original 2L",
                  "brand": "Coca-Cola",
                  "images": ["http://cdn.example.com/coca2l.jpg"]
                }
              ]
            }
        """.trimIndent()
        val upc = WebProductImageSearchService.parseUpcItemDbJson(upcJson, "7790895000997")
        assertNotNull(upc)
        assertEquals("Coca-Cola Sabor Original 2L", upc!!.name)
        assertEquals("https://cdn.example.com/coca2l.jpg", upc.imageUrl)

        // MercadoLibre JSON
        val mlJson = """
            {
              "results": [
                {
                  "title": "Yerba Mate Kurupi Clasica 500g",
                  "thumbnail": "http://http2.mlstatic.com/D_NQ_NP_123456-MLA-I.jpg"
                }
              ]
            }
        """.trimIndent()
        val ml = WebProductImageSearchService.parseMercadoLibreJson(mlJson)
        assertEquals(1, ml.size)
        assertEquals("https://http2.mlstatic.com/D_NQ_NP_123456-MLA-O.jpg", ml.first().imageUrl)

        // Google Images HTML
        val googleHtml = """
            <html><body>
            ["https://cdn.shop.com/productos/tomate_saladette.jpg",400,400]
            <img src="https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTestThumb123&amp;s" />
            </body></html>
        """.trimIndent()
        val google = WebProductImageSearchService.parseGoogleImagesHtml(googleHtml, "Tomate Saladette")
        assertTrue(google.any { it.imageUrl == "https://cdn.shop.com/productos/tomate_saladette.jpg" })
        assertTrue(google.any { it.imageUrl!!.contains("encrypted-tbn0.gstatic.com") })

        // Bing Images HTML
        val bingHtml = """
            <a class="iusc" m="{&quot;murl&quot;:&quot;https://store.example/banana.jpg&quot;,&quot;turl&quot;:&quot;https://tse1.mm.bing.net/th?id=OIP.123&quot;}"></a>
        """.trimIndent()
        val bing = WebProductImageSearchService.parseBingImagesHtml(bingHtml, "Banana")
        assertEquals(2, bing.size)
        assertTrue(bing.all { it.sourceLabel == "Bing Imágenes" })

        // DuckDuckGo vqd + JSON
        val vqd = WebProductImageSearchService.extractDdgVqd("vqd='4-1234567890abcdef'")
        assertEquals("4-1234567890abcdef", vqd)
        val ddgJson = """
            {"results":[{"title":"Leche Lactolanda 1L","thumbnail":"https://img.ddg.test/leche.jpg","image":"https://orig.test/leche.jpg"}]}
        """.trimIndent()
        val ddg = WebProductImageSearchService.parseDuckDuckGoImagesJson(ddgJson, "Leche")
        assertEquals(1, ddg.size)
        assertEquals("https://img.ddg.test/leche.jpg", ddg.first().imageUrl)

        // Wikipedia JSON
        val wikiJson = """
            {"query":{"pages":{"42":{"title":"Chipá guasu","thumbnail":{"source":"https://upload.wikimedia.org/chipa.jpg"}}}}}
        """.trimIndent()
        val wiki = WebProductImageSearchService.parseWikipediaImagesJson(wikiJson)
        assertEquals(1, wiki.size)
        assertFalse(wiki.first().imageUrl.isNullOrBlank())
    }

    @Test
    fun appearanceSettings_syncedJsonMatchesPcContractAndExcludesLocalAnimationKeys() {
        val appearance = AppearanceSettings(
            selectedPresetId = PresetThemeId.OCEAN,
            compactTables = true,
            effectsEnabled = false,
            ambientEffectsEnabled = false,
            headerIconAnimated = false,
            effectIntensity = 0.45f,
            particleDensity = 0.35f,
            animationSpeed = 1.45f,
            seasonalSuggestionsEnabled = false
        )
        val synced = appearance.toSyncedAppearanceJson()
        assertEquals("OCEAN", synced.getString("preset"))
        assertTrue(synced.getBoolean("compactTables"))
        assertFalse(synced.has("effectsEnabled"))
        assertFalse(synced.has("ambientEffectsEnabled"))
        assertFalse(synced.has("headerIconAnimated"))
        assertFalse(synced.has("particleDensity"))
        assertFalse(synced.has("animationSpeed"))
        assertFalse(synced.has("seasonalSuggestionsEnabled"))
    }

    @Test
    fun storeSettingsManager_unknownRemotePresetFallsBackSafelyWithoutClearingLocalAnimationPrefs() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = StoreSettingsManager(context)

        // User configures local animation preferences first
        mgr.updateLocalAnimationSettingsTransform { current ->
            current.copy(
                effectsEnabled = false,
                ambientEffectsEnabled = false,
                particleDensity = 0.35f,
                animationSpeed = 1.45f,
                seasonalSuggestionsEnabled = false
            )
        }

        // Future PC preset arrives via Firestore
        val futureJson = JSONObject().apply {
            put("preset", "FUTURE_PC_NEON_2030")
            put("compactTables", true)
        }.toString()

        val futureTimestamp = System.currentTimeMillis() + 60_000L
        mgr.applyRemoteStoreConfig(
            data = mapOf("appearanceJson" to futureJson),
            isFromCache = false,
            remoteUpdatedAtMillis = futureTimestamp,
            nowMillis = futureTimestamp
        )

        val current = mgr.settingsFlow.first().appearance
        assertEquals(PresetThemeId.DARK_ORIGINAL, current.selectedPresetId)
        assertEquals("FUTURE_PC_NEON_2030", current.unknownRemotePresetRaw)
        assertTrue(current.compactTables)

        // Local animation preferences must remain untouched after remote sync
        assertFalse(current.effectsEnabled)
        assertFalse(current.ambientEffectsEnabled)
        assertEquals(0.35f, current.particleDensity, 0.01f)
        assertEquals(1.45f, current.animationSpeed, 0.01f)
        assertFalse(current.seasonalSuggestionsEnabled)

        // Subsequent local animation update must preserve unknownRemotePresetRaw (not clear it)
        mgr.updateLocalAnimationSettingsTransform { app -> app.copy(effectsEnabled = true) }
        val afterLocalToggle = mgr.settingsFlow.first().appearance
        assertTrue(afterLocalToggle.effectsEnabled)
        assertEquals("FUTURE_PC_NEON_2030", afterLocalToggle.unknownRemotePresetRaw)
    }

    @Test
    fun seasonalThemeAdvisor_returnsExpectedSeasonalSuggestionsByDate() {
        assertEquals(PresetThemeId.CHRISTMAS, SeasonalThemeAdvisor.suggestForDate(12, 20)?.presetId)
        assertEquals(PresetThemeId.NEW_YEAR, SeasonalThemeAdvisor.suggestForDate(1, 2)?.presetId)
        assertEquals(PresetThemeId.HALLOWEEN, SeasonalThemeAdvisor.suggestForDate(10, 15)?.presetId)
        assertEquals(PresetThemeId.HALLOWEEN_NIGHT, SeasonalThemeAdvisor.suggestForDate(10, 28)?.presetId)
        assertEquals(PresetThemeId.VALENTINE, SeasonalThemeAdvisor.suggestForDate(2, 14)?.presetId)
        assertEquals(PresetThemeId.SPRING, SeasonalThemeAdvisor.suggestForDate(11, 10)?.presetId)
    }

    @Test
    fun storeViewModel_returnSaleGuardPreventsDuplicateReturnsOnRapidDoubleTap() = runBlocking(Dispatchers.Main) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.mercadoDao()
        val repo = MercadoVerdeRepository(dao)
        val viewModel = StoreViewModel(repo, StoreSettingsManager(context))

        try {
            repo.saveProduct(
                existingId = null,
                name = "Yerba Kurupí",
                barcode = "784001",
                category = ProductCategory.ALMACEN,
                unit = SaleUnit.UNID,
                salePrice = 10000.0,
                costPrice = 7000.0,
                stock = 10.0,
                minStock = 2.0,
                suggestedImageKey = "yerba",
                imageUrl = null
            ).getOrThrow()
            val product = repo.observeProducts().first().first { it.name == "Yerba Kurupí" }

            viewModel.addOrUpdateCartItem(product, 2.0)
            var checkoutDone = false
            viewModel.checkoutCart(PaymentMethod.CASH, null, onSuccess = { checkoutDone = true })
            val deadline = System.currentTimeMillis() + 3_000L
            while (!checkoutDone && System.currentTimeMillis() < deadline) {
                delay(25L)
            }
            assertTrue(checkoutDone)

            val txEntity = dao.getAllTransactions().first { it.type == TransactionType.SALE.name }
            val tx = StoreTransaction(
                id = txEntity.id,
                type = txEntity.type,
                totalAmount = txEntity.totalAmount,
                paymentMethod = txEntity.paymentMethod,
                description = txEntity.description,
                itemCount = txEntity.itemCount,
                customerId = txEntity.customerId,
                customerName = txEntity.customerName,
                createdAtMillis = txEntity.createdAtMillis,
                updatedAtMillis = txEntity.updatedAtMillis,
                discountAmount = txEntity.discountAmount,
                costTotal = txEntity.costTotal,
                itemsJson = txEntity.itemsJson,
                isReturned = txEntity.isReturned,
                cashReceived = txEntity.cashReceived
            )

            // Invoke returnSale twice in immediate succession (double-tap)
            viewModel.returnSale(tx)
            viewModel.returnSale(tx)

            val returnDeadline = System.currentTimeMillis() + 3_000L
            while (dao.getAllTransactions().none { it.type == TransactionType.RETURN.name } &&
                System.currentTimeMillis() < returnDeadline
            ) {
                delay(25L)
            }
            delay(150L)

            val returnTxs = dao.getAllTransactions().filter { it.type == TransactionType.RETURN.name }
            assertEquals(1, returnTxs.size)
            val restocked = dao.getProductById(product.id)!!
            assertEquals(10.0, restocked.stock, 0.001)
        } finally {
            db.close()
        }
    }
}

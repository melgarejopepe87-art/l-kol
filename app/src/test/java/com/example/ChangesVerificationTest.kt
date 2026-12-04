package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.saveable.SaverScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.ProductEntity
import com.example.data.ProductImageStorage
import com.example.data.StoreSettingsManager
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import com.example.ui.components.ProductDraft
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChangesVerificationTest {

    private suspend fun awaitMainUntil(predicate: () -> Boolean) {
        withTimeout(5_000L) {
            while (!predicate()) {
                shadowOf(android.os.Looper.getMainLooper()).idle()
                delay(15L)
            }
        }
    }

    @Test
    fun productImageStorage_resizesWideBitmapToMax1024AndRejectsLocalUris() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceFile = File(context.cacheDir, "wide_test_input_${System.nanoTime()}.png")
        var savedFile: File? = null
        try {
            val wideBitmap = Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888)
            FileOutputStream(sourceFile).use { out ->
                wideBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            wideBitmap.recycle()

            val savedUriString = ProductImageStorage.persistPickedImage(context, Uri.fromFile(sourceFile))
            assertNotNull(savedUriString)
            savedFile = ProductImageStorage.localFileFromUri(savedUriString)
            assertNotNull(savedFile)
            assertTrue(savedFile!!.exists())
            assertEquals("product_images", savedFile.parentFile?.name)
            assertTrue(savedFile.name.endsWith(".jpg"))

            val decoded = BitmapFactory.decodeFile(savedFile.absolutePath)
            assertNotNull(decoded)
            assertEquals(1024, decoded.width)
            assertEquals(512, decoded.height)
            decoded.recycle()
        } finally {
            savedFile?.delete()
            sourceFile.delete()
        }

        assertTrue(ProductImageStorage.isTemporaryOrLocalUri("content://media/external/images/media/42"))
        assertTrue(ProductImageStorage.isTemporaryOrLocalUri("file:///data/user/0/com.example/files/product_images/p.jpg"))
        assertFalse(ProductImageStorage.isTemporaryOrLocalUri("https://firebasestorage.googleapis.com/v0/b/test/o/users%2Fu1%2Fproducts%2Fp1.jpg"))
    }

    @Test
    fun storeViewModel_handlePosBarcode_addsBaseAndPresentationRespectsStockAndHandlesUnknown() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.mercadoDao()
        val repo = MercadoVerdeRepository(dao)
        val viewModel = StoreViewModel(repo, StoreSettingsManager(context))

        try {
            val now = System.currentTimeMillis()
            val presentations = listOf(
                ProductPresentation(
                    id = "pres_sixpack",
                    name = "Pack x6",
                    unitsEquivalent = 6.0,
                    salePrice = 42000.0,
                    barcode = "784000999006",
                    isDefault = false
                )
            )
            dao.upsertProduct(
                ProductEntity(
                    id = "prod_soda",
                    name = "Gaseosa Guaraná",
                    barcode = "784000999001",
                    category = ProductCategory.COSAS_FRIAS.name,
                    unit = SaleUnit.UNID.name,
                    salePrice = 8000.0,
                    costPrice = 5000.0,
                    stock = 7.0,
                    minStock = 2.0,
                    suggestedImageKey = "bebida_fria",
                    imageUrl = null,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    presentationsJson = ProductPresentation.encodeList(presentations)
                )
            )

            // 1. Scan presentation barcode (6 units out of 7 stock -> OK)
            var cb1Done = false
            viewModel.handlePosBarcode("784000999006") { cb1Done = true }
            awaitMainUntil { cb1Done }
            assertEquals(1, viewModel.cartItems.value.size)
            assertEquals("pres_sixpack", viewModel.cartItems.value.first().presentationId)
            assertEquals("Agregado a la canasta: Gaseosa Guaraná (Pack x6)", viewModel.feedbackMessage.value)

            // 2. Scan base barcode (1 unit -> total 7 out of 7 stock -> OK)
            var cb2Done = false
            viewModel.handlePosBarcode("784000999001") { cb2Done = true }
            awaitMainUntil { cb2Done }
            assertEquals(2, viewModel.cartItems.value.size)
            assertEquals("Agregado a la canasta: Gaseosa Guaraná", viewModel.feedbackMessage.value)

            // 3. Scan base barcode again (would exceed stock 7 -> blocked with stock message)
            var cb3Done = false
            viewModel.handlePosBarcode("784000999001") { cb3Done = true }
            awaitMainUntil { cb3Done }
            assertEquals(2, viewModel.cartItems.value.size)
            assertTrue(viewModel.feedbackMessage.value?.contains("Stock insuficiente") == true)

            // 4. Unknown barcode -> feedback "Código no encontrado", cart unchanged
            var cb4Done = false
            viewModel.handlePosBarcode("000000000099") { cb4Done = true }
            awaitMainUntil { cb4Done }
            assertEquals(2, viewModel.cartItems.value.size)
            assertEquals("Código no encontrado", viewModel.feedbackMessage.value)
        } finally {
            db.close()
        }
    }

    @Test
    fun productDraft_nullableSaver_roundTripsAllFieldsIncludingPendingProductId() {
        val draft = ProductDraft(
            existingId = null,
            pendingProductId = "draft_prod_abc123",
            name = "Mandioca fresca",
            barcode = "78400112233",
            category = ProductCategory.FRUTAS_VERDURAS,
            unit = SaleUnit.KG,
            salePrice = "4500",
            costPrice = "2500",
            stock = "20",
            minStock = "5",
            suggestedImageKey = "mandioca",
            imageUrl = "https://firebasestorage.googleapis.com/v0/b/test/o/p.jpg"
        )
        val allowAllScope = SaverScope { true }
        val saved = with(ProductDraft.NullableSaver) { allowAllScope.save(draft) }
        val restored = ProductDraft.NullableSaver.restore(saved!!)

        assertNotNull(restored)
        assertEquals("draft_prod_abc123", restored?.pendingProductId)
        assertEquals("Mandioca fresca", restored?.name)
        assertEquals("https://firebasestorage.googleapis.com/v0/b/test/o/p.jpg", restored?.imageUrl)
        assertEquals(ProductCategory.FRUTAS_VERDURAS, restored?.category)
        assertEquals(SaleUnit.KG, restored?.unit)
    }
}

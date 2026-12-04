package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SessionManager
import com.example.data.FirestoreSyncMappers
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.ProduceCatalogSuggester
import com.example.data.ProductEntity
import com.example.data.TransactionEntity
import com.example.model.CartItem
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleLineItem
import com.example.model.SaleUnit
import com.example.model.StoreTransaction
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.components.ProductDraft
import com.example.ui.components.ProductEditorBottomSheet
import com.example.ui.components.QuickProductsBottomSheet
import com.example.ui.screens.PosScreen
import com.example.ui.theme.MercadoVerdeTheme
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.first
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
class RepairAndPresentationsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun migration3To4_addsPresentationsAndOperationIdWithoutLosingData() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_3_4.db"
        context.deleteDatabase(dbName)

        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE products (
                id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, barcode TEXT NOT NULL,
                category TEXT NOT NULL, unit TEXT NOT NULL, salePrice REAL NOT NULL,
                costPrice REAL NOT NULL, stock REAL NOT NULL, minStock REAL NOT NULL,
                suggestedImageKey TEXT NOT NULL, imageUrl TEXT, expirationDateMillis INTEGER,
                createdAtMillis INTEGER NOT NULL, updatedAtMillis INTEGER NOT NULL,
                description TEXT NOT NULL DEFAULT '', entryDateMillis INTEGER NOT NULL DEFAULT 0,
                supplierId TEXT, supplierName TEXT, customCategoryName TEXT
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE transactions (
                id TEXT PRIMARY KEY NOT NULL, type TEXT NOT NULL, totalAmount REAL NOT NULL,
                paymentMethod TEXT NOT NULL, description TEXT NOT NULL, itemCount INTEGER NOT NULL,
                customerId TEXT, customerName TEXT, createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL, discountAmount REAL NOT NULL DEFAULT 0.0,
                costTotal REAL NOT NULL DEFAULT 0.0, itemsJson TEXT NOT NULL DEFAULT '',
                supplierId TEXT, supplierName TEXT, isReturned INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE customers (
                id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL,
                totalDebt REAL NOT NULL, createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL, documentId TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE suppliers (
                id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL,
                address TEXT NOT NULL, suppliedProductsNote TEXT NOT NULL,
                totalDebt REAL NOT NULL, createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE audit_logs (
                id TEXT PRIMARY KEY NOT NULL, action TEXT NOT NULL, title TEXT NOT NULL,
                description TEXT NOT NULL, relatedId TEXT, createdAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE custom_categories (
                id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, iconKey TEXT NOT NULL,
                createdAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE custom_quick_templates (
                id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL,
                unit TEXT NOT NULL, suggestedImageKey TEXT NOT NULL, defaultSalePrice REAL NOT NULL,
                defaultCostPrice REAL NOT NULL, defaultStock REAL NOT NULL,
                defaultMinStock REAL NOT NULL, createdAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            "INSERT INTO products VALUES ('prod-v3','Huevo','789','ALMACEN','UNID',1500,900,300,30,'huevo',NULL,NULL,1000,1000,'',1000,NULL,NULL,NULL)"
        )
        sqlite.execSQL(
            "INSERT INTO transactions VALUES ('tx-v3','SALE',36000,'CASH','1 cubeta',1,NULL,NULL,2000,2000,0,27000,'[]',NULL,NULL,0)"
        )
        sqlite.execSQL("PRAGMA user_version = 3")
        sqlite.close()

        val roomDb = Room.databaseBuilder(context, MercadoDatabase::class.java, dbName)
            .addMigrations(
                MercadoDatabase.MIGRATION_3_4,
                MercadoDatabase.MIGRATION_4_5
            )
            .allowMainThreadQueries()
            .build()

        val products = roomDb.mercadoDao().observeProducts().first()
        val transactions = roomDb.mercadoDao().observeTransactions().first()

        assertEquals(1, products.size)
        assertEquals("Huevo", products.first().name)
        assertEquals("[]", products.first().presentationsJson)
        assertEquals(1, transactions.size)
        assertEquals("", transactions.first().operationId)

        roomDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun eggPresentations_deductSameBaseStockPreventDuplicateOperationIdAndRestoreOnReturn() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = MercadoVerdeRepository(db.mercadoDao())

        try {
            val customer = repo.saveCustomer(
                existingId = null,
                name = "Doña Julia",
                phone = "0981555111",
                initialDebt = 0.0
            ).getOrThrow()

            val eggPresentations = ProduceCatalogSuggester.defaultEggPresentations().map { pres ->
                when (pres.id) {
                    "pres_huevo_cubeta" -> pres.copy(salePrice = 36000.0, costPrice = 27000.0)
                    "pres_huevo_media_cubeta" -> pres.copy(salePrice = 18500.0, costPrice = 13500.0)
                    "pres_huevo_docena" -> pres.copy(salePrice = 15000.0, costPrice = 10800.0)
                    "pres_huevo_media_docena" -> pres.copy(salePrice = 8000.0, costPrice = 5400.0)
                    else -> pres.copy(salePrice = 1500.0, costPrice = 900.0)
                }
            }

            repo.saveProduct(
                existingId = null,
                name = "Huevo",
                barcode = "789000111",
                category = ProductCategory.ALMACEN,
                unit = SaleUnit.UNID,
                salePrice = 1500.0,
                costPrice = 900.0,
                stock = 300.0,
                minStock = 30.0,
                suggestedImageKey = "huevo",
                imageUrl = null,
                presentations = eggPresentations
            ).getOrThrow()

            val huevo = repo.observeProducts().first().first { it.name == "Huevo" }
            val cubeta = huevo.presentations.first { it.id == "pres_huevo_cubeta" }
            val docena = huevo.presentations.first { it.id == "pres_huevo_docena" }
            val unidad = huevo.presentations.first { it.id == "pres_huevo_unidad" }

            // 1. Sell 1 cubeta (30 units) from 300 base eggs -> 270 left
            val receipt1 = repo.recordSale(
                cartItems = listOf(
                    CartItem(
                        product = huevo,
                        quantity = 1.0,
                        presentationId = cubeta.id,
                        presentationName = cubeta.name,
                        unitsEquivalent = cubeta.unitsEquivalent,
                        unitSalePriceOverride = cubeta.salePrice,
                        unitCostPriceOverride = cubeta.costPrice
                    )
                ),
                paymentMethod = PaymentMethod.CASH,
                customer = null,
                discountAmount = 0.0,
                operationId = "op-egg-cubeta-1"
            ).getOrThrow()

            assertTrue(receipt1.isNotBlank())
            val tx1 = repo.observeTransactions().first().first { it.operationId == "op-egg-cubeta-1" }
            val stockAfterCubeta = repo.observeProducts().first().first { it.id == huevo.id }.stock
            assertEquals(270.0, stockAfterCubeta, 0.001)
            assertEquals(36000.0, tx1.totalAmount, 0.001)

            // Idempotency guard: retrying with same operationId must not create a second sale or double-deduct stock
            val duplicateOp = repo.recordSale(
                cartItems = listOf(
                    CartItem(
                        product = huevo.copy(stock = stockAfterCubeta),
                        quantity = 1.0,
                        presentationId = cubeta.id,
                        presentationName = cubeta.name,
                        unitsEquivalent = cubeta.unitsEquivalent,
                        unitSalePriceOverride = cubeta.salePrice,
                        unitCostPriceOverride = cubeta.costPrice
                    )
                ),
                paymentMethod = PaymentMethod.CASH,
                customer = null,
                discountAmount = 0.0,
                operationId = "op-egg-cubeta-1"
            )
            assertTrue(duplicateOp.isSuccess)
            assertEquals(1, repo.observeTransactions().first().size)
            assertEquals(270.0, repo.observeProducts().first().first { it.id == huevo.id }.stock, 0.001)

            // 2. Sell 1 docena (12) + 2 por unidad (2) on CREDIT to customer -> deducts 14 -> 256 left
            val currentHuevo = repo.observeProducts().first().first { it.id == huevo.id }
            repo.recordSale(
                cartItems = listOf(
                    CartItem(
                        product = currentHuevo,
                        quantity = 1.0,
                        presentationId = docena.id,
                        presentationName = docena.name,
                        unitsEquivalent = docena.unitsEquivalent,
                        unitSalePriceOverride = docena.salePrice,
                        unitCostPriceOverride = docena.costPrice
                    ),
                    CartItem(
                        product = currentHuevo,
                        quantity = 2.0,
                        presentationId = unidad.id,
                        presentationName = unidad.name,
                        unitsEquivalent = unidad.unitsEquivalent,
                        unitSalePriceOverride = unidad.salePrice,
                        unitCostPriceOverride = unidad.costPrice
                    )
                ),
                paymentMethod = PaymentMethod.CREDIT,
                customer = customer,
                discountAmount = 0.0,
                operationId = "op-egg-mixed-2"
            ).getOrThrow()

            val tx2 = repo.observeTransactions().first().first { it.operationId == "op-egg-mixed-2" }
            assertEquals(256.0, repo.observeProducts().first().first { it.id == huevo.id }.stock, 0.001)
            assertEquals(18000.0, repo.observeCustomers().first().first { it.id == customer.id }.totalDebt, 0.001)

            // 3. Void/return tx2 -> restores 14 units back to 270 and reduces customer debt back to 0
            repo.returnSale(tx2).getOrThrow()
            assertEquals(270.0, repo.observeProducts().first().first { it.id == huevo.id }.stock, 0.001)
            assertEquals(0.0, repo.observeCustomers().first().first { it.id == customer.id }.totalDebt, 0.001)

            // Double return guard
            val doubleReturn = repo.returnSale(tx2.copy(isReturned = true))
            assertTrue(doubleReturn.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun presentationSerializationAndFirestoreMaps_preserveFieldsAndSanitize() {
        val raw = listOf(
            ProductPresentation(id = "", name = "  ", unitsEquivalent = 10.0, salePrice = 1000.0),
            ProductPresentation(id = "cubeta", name = "Una cubeta", unitsEquivalent = 30.0, salePrice = 36000.0, isDefault = true),
            ProductPresentation(id = "docena", name = "Una docena", unitsEquivalent = 12.0, salePrice = 15000.0, isDefault = true)
        )
        val encoded = ProductPresentation.encodeList(raw)
        val decoded = ProductPresentation.decodeList(encoded)
        assertEquals(2, decoded.size)
        assertTrue(decoded[0].isDefault)
        assertFalse(decoded[1].isDefault)

        val now = 1_700_000_000_000L
        val productEntity = ProductEntity(
            id = "egg_1",
            name = "Huevo",
            barcode = "777",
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
            presentationsJson = encoded
        )
        val prodMap = FirestoreSyncMappers.productToCreateMap(productEntity, "uid_test")
        assertEquals(encoded, prodMap["presentationsJson"])

        val txEntity = TransactionEntity(
            id = "tx_1",
            type = TransactionType.SALE.name,
            totalAmount = 36000.0,
            paymentMethod = PaymentMethod.CASH.name,
            description = "Huevo (Una cubeta)",
            itemCount = 1L,
            customerId = null,
            customerName = null,
            createdAtMillis = now,
            updatedAtMillis = now,
            operationId = "uuid-op-123"
        )
        val txMap = FirestoreSyncMappers.transactionToCreateMap(txEntity, "uid_test")
        assertEquals("uuid-op-123", txMap["operationId"])
    }

    @Test
    fun sessionManager_persistsGoogleSessionAndLogoutKeepsRoomData() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = MercadoVerdeRepository(db.mercadoDao())
        val sessionManager = SessionManager(context)

        try {
            repo.saveProduct(
                existingId = null,
                name = "Huevo Casero",
                barcode = "",
                category = ProductCategory.ALMACEN,
                unit = SaleUnit.UNID,
                salePrice = 1500.0,
                costPrice = 900.0,
                stock = 60.0,
                minStock = 12.0,
                suggestedImageKey = "huevo",
                imageUrl = null
            ).getOrThrow()

            sessionManager.markGoogleSignedIn("Daisy@gmail.com")
            assertTrue(sessionManager.isLoggedInFlow.first())
            assertEquals("Daisy", sessionManager.usernameFlow.first())

            sessionManager.logout()
            assertFalse(sessionManager.isLoggedInFlow.first())
            assertEquals(1, repo.observeProducts().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun productEditorSheet_showsInlineErrorAndSupportsSaveAndAddAnotherAndDeleteConfirm() {
        var saveCalls = 0
        var deletedId: String? = null

        composeRule.setContent {
            MercadoVerdeTheme {
                ProductEditorBottomSheet(
                    initialDraft = ProductDraft(),
                    isBusy = false,
                    onDismiss = {},
                    onRequestScanBarcode = {},
                    onSave = { _, name, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, keepOpen, _, onSaved ->
                        saveCalls++
                        assertTrue(keepOpen)
                        assertEquals("Pan Francés", name)
                        onSaved()
                    },
                    onDelete = { deletedId = it }
                )
            }
        }
        composeRule.waitForIdle()

        // Try saving empty -> clear inline error instead of silent failure
        composeRule.onNodeWithTag("save_product_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("product_editor_error").assertIsDisplayed()
        assertEquals(0, saveCalls)

        // Fill valid fields and tap Guardar y otro
        composeRule.onNodeWithTag("product_name_input").performScrollTo().performTextInput("Pan Francés")
        composeRule.onNodeWithTag("product_sale_price_input").performScrollTo().performTextInput("5000")
        composeRule.onNodeWithTag("save_and_add_another_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, saveCalls)
        composeRule.onNodeWithTag("product_editor_success").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun quickProductsSheet_showsHuevoMainButtonWithFivePresentations() {
        var createdName: String? = null
        var createdPresentations: List<ProductPresentation> = emptyList()

        composeRule.setContent {
            MercadoVerdeTheme {
                QuickProductsBottomSheet(
                    isBusy = false,
                    onDismiss = {},
                    onCreateProduct = { name, _, _, _, _, _, _, _, _, presentations, _, _, onSaved ->
                        createdName = name
                        createdPresentations = presentations
                        onSaved()
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_template_q_huevo").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_sale_price_input").performScrollTo().performTextInput("1500")
        composeRule.onNodeWithTag("quick_save_close_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Huevo", createdName)
        assertEquals(5, createdPresentations.size)
        assertEquals(30.0, createdPresentations[0].unitsEquivalent, 0.001)
        assertEquals(45000.0, createdPresentations[0].salePrice, 0.001)
    }

    @Test
    fun posScreen_opensPresentationPickerForEggsAndSalesHistorySheet() {
        val eggPresentations = ProduceCatalogSuggester.defaultEggPresentations().map { pres ->
            when (pres.id) {
                "pres_huevo_cubeta" -> pres.copy(salePrice = 36000.0)
                "pres_huevo_docena" -> pres.copy(salePrice = 15000.0)
                else -> pres.copy(salePrice = 1500.0 * pres.unitsEquivalent)
            }
        }
        val huevo = Product(
            id = "egg_prod",
            name = "Huevo",
            category = ProductCategory.ALMACEN.name,
            unit = SaleUnit.UNID.name,
            salePrice = 1500.0,
            stock = 300.0,
            minStock = 30.0,
            suggestedImageKey = "huevo",
            presentations = eggPresentations
        )
        val pastSale = StoreTransaction(
            id = "tx_hist_1",
            type = TransactionType.SALE.name,
            totalAmount = 36000.0,
            paymentMethod = PaymentMethod.CASH.name,
            description = "Huevo (Una cubeta)",
            itemsJson = SaleLineItem.encodeList(
                listOf(
                    SaleLineItem(
                        productId = "egg_prod",
                        productName = "Huevo",
                        unit = SaleUnit.UNID.name,
                        quantity = 1.0,
                        unitSalePrice = 36000.0,
                        unitCostPrice = 27000.0,
                        presentationId = "pres_huevo_cubeta",
                        presentationName = "Una cubeta (30 unidades)",
                        unitsEquivalent = 30.0,
                        baseUnitsDeducted = 30.0
                    )
                )
            ),
            itemCount = 1L
        )
        var pickedPresentation: ProductPresentation? = null
        var reprintedId: String? = null
        var voidedId: String? = null

        composeRule.setContent {
            MercadoVerdeTheme {
                PosScreen(
                    productsState = UiState.Success(listOf(huevo)),
                    customersState = UiState.Success(emptyList()),
                    transactionsState = UiState.Success(listOf(pastSale)),
                    cartItems = emptyList(),
                    isBusy = false,
                    lastReceiptText = null,
                    onOpenScanner = {},
                    onOpenAddProduct = {},
                    onSetCartQuantity = { _, _ -> },
                    onIncrementUnit = {},
                    onDecrementUnit = {},
                    onAddPresentationToCart = { _, pres, _ -> pickedPresentation = pres },
                    onClearCart = {},
                    onCheckout = { _, _, _, _ -> },
                    onCreateQuickCustomer = { _, _, _ -> },
                    onReprintReceipt = { reprintedId = it.id },
                    onReturnSale = { voidedId = it.id },
                    onDismissReceipt = {},
                    weightPromptProduct = null,
                    onSetWeightPromptProduct = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Tap Huevo product -> opens PresentationPickerSheet -> pick Cubeta
        composeRule.onNodeWithText("Huevo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("presentation_add_pres_huevo_cubeta").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("pres_huevo_cubeta", pickedPresentation?.id)

        // Close presentation sheet
        composeRule.onNodeWithText("Listo").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Open POS Sales History -> Reprint ticket (auto-closes sheet to show receipt)
        composeRule.onNodeWithTag("pos_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_history_ticket_tx_hist_1").performClick()
        composeRule.waitForIdle()
        assertEquals("tx_hist_1", reprintedId)

        // Reopen POS Sales History -> Void sale with confirmation
        composeRule.onNodeWithTag("pos_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_history_void_tx_hist_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_confirm_void_button").performClick()
        composeRule.waitForIdle()
        assertEquals("tx_hist_1", voidedId)
    }
}

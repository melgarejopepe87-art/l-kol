package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.model.CartItem
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage1DatabaseAndLogicTest {

    @Test
    fun migration2To3_preservesExistingProductsTransactionsAndCustomers() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_2_3.db"
        context.deleteDatabase(dbName)

        // Create a real v2 SQLite DB with legacy rows
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE products (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                barcode TEXT NOT NULL,
                category TEXT NOT NULL,
                unit TEXT NOT NULL,
                salePrice REAL NOT NULL,
                costPrice REAL NOT NULL,
                stock REAL NOT NULL,
                minStock REAL NOT NULL,
                suggestedImageKey TEXT NOT NULL,
                imageUrl TEXT,
                expirationDateMillis INTEGER,
                createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE transactions (
                id TEXT PRIMARY KEY NOT NULL,
                type TEXT NOT NULL,
                totalAmount REAL NOT NULL,
                paymentMethod TEXT NOT NULL,
                description TEXT NOT NULL,
                itemCount INTEGER NOT NULL,
                customerId TEXT,
                customerName TEXT,
                createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE customers (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                phone TEXT NOT NULL,
                totalDebt REAL NOT NULL,
                createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            "INSERT INTO products VALUES ('prod-1','Tomate','4087','FRUTAS_VERDURAS','KG',5.0,3.0,10.0,2.0,'tomate',NULL,NULL,1000,1000)"
        )
        sqlite.execSQL(
            "INSERT INTO transactions VALUES ('tx-1','SALE',25.0,'CASH','5.00 kg Tomate',1,NULL,NULL,2000,2000)"
        )
        sqlite.execSQL(
            "INSERT INTO customers VALUES ('cust-1','Carlos','098111111',15.0,3000,3000)"
        )
        sqlite.execSQL("PRAGMA user_version = 2")
        sqlite.close()

        val roomDb = Room.databaseBuilder(context, MercadoDatabase::class.java, dbName)
            .addMigrations(
                MercadoDatabase.MIGRATION_1_2,
                MercadoDatabase.MIGRATION_2_3,
                MercadoDatabase.MIGRATION_3_4,
                MercadoDatabase.MIGRATION_4_5
            )
            .allowMainThreadQueries()
            .build()

        val dao = roomDb.mercadoDao()
        val products = dao.observeProducts().first()
        val transactions = dao.observeTransactions().first()
        val customers = dao.observeCustomers().first()

        assertEquals(1, products.size)
        assertEquals("Tomate", products.first().name)
        assertEquals(1000L, products.first().toDomain().entryDateMillis)

        assertEquals(1, transactions.size)
        assertEquals(25.0, transactions.first().totalAmount, 0.001)

        assertEquals(1, customers.size)
        assertEquals("Carlos", customers.first().name)
        assertEquals("", customers.first().documentId)

        roomDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun repository_preventsDuplicateBarcodeAndComputesRealProfitAndReturns() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roomDb = Room.inMemoryDatabaseBuilder(context, MercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = MercadoVerdeRepository(roomDb.mercadoDao())

        val firstSave = repo.saveProduct(
            existingId = null,
            name = "Coca-Cola 2L",
            barcode = "7501055300075",
            category = ProductCategory.COSAS_FRIAS,
            unit = SaleUnit.UNID,
            salePrice = 12.0,
            costPrice = 8.0,
            stock = 10.0,
            minStock = 2.0,
            suggestedImageKey = "bebida_fria",
            imageUrl = null
        )
        assertTrue(firstSave.isSuccess)

        val duplicateBarcodeSave = repo.saveProduct(
            existingId = null,
            name = "Otra Bebida",
            barcode = "7501055300075",
            category = ProductCategory.COSAS_FRIAS,
            unit = SaleUnit.UNID,
            salePrice = 10.0,
            costPrice = 6.0,
            stock = 5.0,
            minStock = 1.0,
            suggestedImageKey = "bebida_fria",
            imageUrl = null
        )
        assertTrue(duplicateBarcodeSave.isFailure)

        val product = repo.observeProducts().first().first()
        val saleRes = repo.recordSale(
            cartItems = listOf(CartItem(product = product, quantity = 3.0)),
            paymentMethod = PaymentMethod.CARD,
            customer = null,
            discountAmount = 2.0
        )
        assertTrue(saleRes.isSuccess)

        val txs = repo.observeTransactions().first()
        val summary = StoreViewModel.computeBalanceSummary(txs)
        // 3 * 12 = 36, minus 2 discount = 34 revenue; COGS = 3 * 8 = 24; gross profit = 10
        assertEquals(34.0, summary.totalSales, 0.001)
        assertEquals(24.0, summary.totalCogs, 0.001)
        assertEquals(10.0, summary.grossProfit, 0.001)

        // Stock decremented from 10 to 7
        val afterSaleProduct = repo.observeProducts().first().first()
        assertEquals(7.0, afterSaleProduct.stock, 0.001)

        // Return the sale -> restores stock to 10 and zeros revenue/COGS
        val saleTx = txs.first()
        val returnRes = repo.returnSale(saleTx)
        assertTrue(returnRes.isSuccess)

        val afterReturnProduct = repo.observeProducts().first().first()
        assertEquals(10.0, afterReturnProduct.stock, 0.001)

        val summaryAfterReturn = StoreViewModel.computeBalanceSummary(repo.observeTransactions().first())
        assertEquals(0.0, summaryAfterReturn.totalSales, 0.001)
        assertEquals(0.0, summaryAfterReturn.grossProfit, 0.001)
        assertFalse(repo.observeAuditLogs().first().isEmpty())

        roomDb.close()
    }

    @Test
    fun smartAlerts_detectOutOfStockLowStockExpiredAndExpiringSoon() {
        val now = System.currentTimeMillis()
        val day = Product.DAY_MILLIS
        val products = listOf(
            Product(id = "1", name = "Pan", stock = 0.0, minStock = 5.0),
            Product(id = "2", name = "Leche", stock = 2.0, minStock = 4.0, expirationDateMillis = now + 2 * day),
            Product(id = "3", name = "Yogurt", stock = 10.0, minStock = 2.0, expirationDateMillis = now - 2 * day)
        )
        val alerts = StoreViewModel.buildSmartAlerts(products, expiryAlertDays = 7)
        assertTrue(alerts.any { it.productId == "1" && it.type.name == "OUT_OF_STOCK" })
        assertTrue(alerts.any { it.productId == "2" && it.type.name == "LOW_STOCK" })
        assertTrue(alerts.any { it.productId == "2" && it.type.name == "EXPIRING_SOON" })
        assertTrue(alerts.any { it.productId == "3" && it.type.name == "EXPIRED" })
    }
}

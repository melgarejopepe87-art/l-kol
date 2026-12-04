package com.example.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.AuditLogEntry
import com.example.model.CustomCategory
import com.example.model.CustomQuickTemplate
import com.example.model.Customer
import com.example.model.Product
import com.example.model.ProductPresentation
import com.example.model.StoreTransaction
import com.example.model.Supplier
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val barcode: String,
    val category: String,
    val unit: String,
    val salePrice: Double,
    val costPrice: Double,
    val stock: Double,
    val minStock: Double,
    val suggestedImageKey: String,
    val imageUrl: String?,
    val expirationDateMillis: Long? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    @ColumnInfo(defaultValue = "") val description: String = "",
    @ColumnInfo(defaultValue = "0") val entryDateMillis: Long = 0L,
    val supplierId: String? = null,
    val supplierName: String? = null,
    val customCategoryName: String? = null,
    @ColumnInfo(defaultValue = "[]") val presentationsJson: String = "[]"
) {
    fun toDomain(): Product = Product(
        id = id,
        name = name,
        barcode = barcode,
        category = category,
        customCategoryName = customCategoryName,
        description = description,
        unit = unit,
        salePrice = salePrice,
        costPrice = costPrice,
        stock = stock,
        minStock = minStock,
        suggestedImageKey = suggestedImageKey,
        imageUrl = imageUrl,
        entryDateMillis = if (entryDateMillis > 0L) entryDateMillis else createdAtMillis,
        expirationDateMillis = expirationDateMillis,
        supplierId = supplierId,
        supplierName = supplierName,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        presentations = ProductPresentation.decodeList(presentationsJson)
    )
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val totalAmount: Double,
    val paymentMethod: String,
    val description: String,
    val itemCount: Long,
    val customerId: String?,
    val customerName: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    @ColumnInfo(defaultValue = "0.0") val discountAmount: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0") val costTotal: Double = 0.0,
    @ColumnInfo(defaultValue = "") val itemsJson: String = "",
    val supplierId: String? = null,
    val supplierName: String? = null,
    @ColumnInfo(defaultValue = "0") val isReturned: Boolean = false,
    @ColumnInfo(defaultValue = "") val operationId: String = "",
    @ColumnInfo(defaultValue = "0.0") val cashReceived: Double = 0.0
) {
    fun toDomain(): StoreTransaction = StoreTransaction(
        id = id,
        type = type,
        totalAmount = totalAmount,
        discountAmount = discountAmount,
        costTotal = costTotal,
        paymentMethod = paymentMethod,
        description = description,
        itemsJson = itemsJson,
        itemCount = itemCount,
        customerId = customerId,
        customerName = customerName,
        supplierId = supplierId,
        supplierName = supplierName,
        isReturned = isReturned,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        operationId = operationId,
        cashReceived = cashReceived
    )
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val totalDebt: Double,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    @ColumnInfo(defaultValue = "") val documentId: String = ""
) {
    fun toDomain(): Customer = Customer(
        id = id,
        name = name,
        phone = phone,
        documentId = documentId,
        totalDebt = totalDebt,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val suppliedProductsNote: String,
    val totalDebt: Double,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Supplier = Supplier(
        id = id,
        name = name,
        phone = phone,
        address = address,
        suppliedProductsNote = suppliedProductsNote,
        totalDebt = totalDebt,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val title: String,
    val description: String,
    val relatedId: String?,
    val createdAtMillis: Long
) {
    fun toDomain(): AuditLogEntry = AuditLogEntry(
        id = id,
        action = action,
        title = title,
        description = description,
        relatedId = relatedId,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val createdAtMillis: Long
) {
    fun toDomain(): CustomCategory = CustomCategory(
        id = id,
        name = name,
        iconKey = iconKey,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "custom_quick_templates")
data class CustomQuickTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val unit: String,
    val suggestedImageKey: String,
    val defaultSalePrice: Double,
    val defaultCostPrice: Double,
    val defaultStock: Double,
    val defaultMinStock: Double,
    val createdAtMillis: Long,
    @ColumnInfo(defaultValue = "[]") val presentationsJson: String = "[]"
) {
    fun toDomain(): CustomQuickTemplate = CustomQuickTemplate(
        id = id,
        name = name,
        category = category,
        unit = unit,
        suggestedImageKey = suggestedImageKey,
        defaultSalePrice = defaultSalePrice,
        defaultCostPrice = defaultCostPrice,
        defaultStock = defaultStock,
        defaultMinStock = defaultMinStock,
        createdAtMillis = createdAtMillis,
        presentations = ProductPresentation.decodeList(presentationsJson)
    )
}

@Dao
interface MercadoDao {
    // Products
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE LOWER(TRIM(barcode)) = LOWER(TRIM(:barcode)) AND barcode != '' LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("UPDATE products SET stock = :newStock, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateProductStock(id: String, newStock: Double, updatedAt: Long)

    @Query("UPDATE products SET stock = :newStock, costPrice = :newCost, entryDateMillis = :entryDateMillis, supplierId = :supplierId, supplierName = :supplierName, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateProductAfterPurchase(
        id: String,
        newStock: Double,
        newCost: Double,
        entryDateMillis: Long,
        supplierId: String?,
        supplierName: String?,
        updatedAt: Long
    )

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY createdAtMillis DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE operationId = :operationId AND operationId != '' LIMIT 1")
    suspend fun getTransactionByOperationId(operationId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET isReturned = 1, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun markTransactionReturned(id: String, updatedAt: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    // Customers
    @Query("SELECT * FROM customers ORDER BY totalDebt DESC, name COLLATE NOCASE ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Query("UPDATE customers SET totalDebt = :newDebt, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateCustomerDebt(id: String, newDebt: Double, updatedAt: Long)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: String)

    // Suppliers
    @Query("SELECT * FROM suppliers ORDER BY name COLLATE NOCASE ASC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: String): SupplierEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplier(supplier: SupplierEntity)

    @Query("UPDATE suppliers SET totalDebt = :newDebt, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSupplierDebt(id: String, newDebt: Double, updatedAt: Long)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplierById(id: String)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC LIMIT 300")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    // Custom Categories & Quick Templates
    @Query("SELECT * FROM custom_categories ORDER BY name COLLATE NOCASE ASC")
    fun observeCustomCategories(): Flow<List<CustomCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomCategory(category: CustomCategoryEntity)

    @Query("DELETE FROM custom_categories WHERE id = :id")
    suspend fun deleteCustomCategoryById(id: String)

    @Query("SELECT * FROM custom_quick_templates ORDER BY createdAtMillis DESC")
    fun observeCustomQuickTemplates(): Flow<List<CustomQuickTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomQuickTemplate(template: CustomQuickTemplateEntity)

    @Query("DELETE FROM custom_quick_templates WHERE id = :id")
    suspend fun deleteCustomQuickTemplateById(id: String)

    // Backup & Sync snapshot queries (one-shot reads, schema unchanged)
    @Query("SELECT * FROM products")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomers(): List<CustomerEntity>

    @Query("SELECT * FROM suppliers")
    suspend fun getAllSuppliers(): List<SupplierEntity>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogs(): List<AuditLogEntity>

    @Query("SELECT * FROM custom_categories")
    suspend fun getAllCustomCategories(): List<CustomCategoryEntity>

    @Query("SELECT * FROM custom_quick_templates")
    suspend fun getAllCustomQuickTemplates(): List<CustomQuickTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSuppliers(suppliers: List<SupplierEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomCategories(categories: List<CustomCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomQuickTemplates(templates: List<CustomQuickTemplateEntity>)

    @Query("DELETE FROM products")
    suspend fun clearAllProducts()

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()

    @Query("DELETE FROM suppliers")
    suspend fun clearAllSuppliers()

    @Query("DELETE FROM custom_categories")
    suspend fun clearAllCustomCategories()

    @Query("DELETE FROM custom_quick_templates")
    suspend fun clearAllCustomQuickTemplates()

    @Transaction
    suspend fun clearAllUserData() {
        clearAllProducts()
        clearAllTransactions()
        clearAllCustomers()
        clearAllSuppliers()
        clearAuditLogs()
        clearAllCustomCategories()
        clearAllCustomQuickTemplates()
    }

    @Transaction
    suspend fun applyExplicitCurrencyMultiplierAtomic(
        products: List<ProductEntity>,
        transactions: List<TransactionEntity>,
        customers: List<CustomerEntity>,
        suppliers: List<SupplierEntity>,
        customTemplates: List<CustomQuickTemplateEntity>,
        auditLog: AuditLogEntity
    ) {
        if (products.isNotEmpty()) upsertProducts(products)
        if (transactions.isNotEmpty()) insertTransactions(transactions)
        if (customers.isNotEmpty()) upsertCustomers(customers)
        if (suppliers.isNotEmpty()) upsertSuppliers(suppliers)
        if (customTemplates.isNotEmpty()) upsertCustomQuickTemplates(customTemplates)
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun restoreBackupAtomic(
        products: List<ProductEntity>,
        transactions: List<TransactionEntity>,
        customers: List<CustomerEntity>,
        suppliers: List<SupplierEntity>,
        customCategories: List<CustomCategoryEntity>,
        customTemplates: List<CustomQuickTemplateEntity>
    ) {
        products.forEach { upsertProduct(it) }
        transactions.forEach { insertTransaction(it) }
        customers.forEach { upsertCustomer(it) }
        suppliers.forEach { upsertSupplier(it) }
        customCategories.forEach { upsertCustomCategory(it) }
        customTemplates.forEach { upsertCustomQuickTemplate(it) }
    }

    // Atomic multi-table operations
    @Transaction
    suspend fun recordSaleAtomic(
        transaction: TransactionEntity,
        stockUpdates: List<Pair<String, Double>>,
        customerDebtUpdate: Pair<String, Double>?,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        insertTransaction(transaction)
        for ((productId, newStock) in stockUpdates) {
            updateProductStock(productId, newStock, nowMillis)
        }
        if (customerDebtUpdate != null) {
            updateCustomerDebt(customerDebtUpdate.first, customerDebtUpdate.second, nowMillis)
        }
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun recordReturnAtomic(
        originalSaleId: String,
        returnTransaction: TransactionEntity,
        stockRestores: List<Pair<String, Double>>,
        customerDebtReduction: Pair<String, Double>?,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        markTransactionReturned(originalSaleId, nowMillis)
        insertTransaction(returnTransaction)
        for ((productId, restoredStock) in stockRestores) {
            updateProductStock(productId, restoredStock, nowMillis)
        }
        if (customerDebtReduction != null) {
            updateCustomerDebt(customerDebtReduction.first, customerDebtReduction.second, nowMillis)
        }
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun recordDebtPaymentAtomic(
        transaction: TransactionEntity,
        customerId: String,
        remainingDebt: Double,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        insertTransaction(transaction)
        updateCustomerDebt(customerId, remainingDebt, nowMillis)
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun recordPurchaseStockEntryAtomic(
        purchaseTransaction: TransactionEntity,
        productId: String,
        newStock: Double,
        newCostPrice: Double,
        entryDateMillis: Long,
        supplierId: String?,
        supplierName: String?,
        supplierNewDebt: Double?,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        insertTransaction(purchaseTransaction)
        updateProductAfterPurchase(
            id = productId,
            newStock = newStock,
            newCost = newCostPrice,
            entryDateMillis = entryDateMillis,
            supplierId = supplierId,
            supplierName = supplierName,
            updatedAt = nowMillis
        )
        if (supplierId != null && supplierNewDebt != null) {
            updateSupplierDebt(supplierId, supplierNewDebt, nowMillis)
        }
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun recordSupplierPaymentAtomic(
        transaction: TransactionEntity,
        supplierId: String,
        remainingDebt: Double,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        insertTransaction(transaction)
        updateSupplierDebt(supplierId, remainingDebt, nowMillis)
        insertAuditLog(auditLog)
    }
}

@Database(
    entities = [
        ProductEntity::class,
        TransactionEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        AuditLogEntity::class,
        CustomCategoryEntity::class,
        CustomQuickTemplateEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class MercadoDatabase : RoomDatabase() {
    abstract fun mercadoDao(): MercadoDao

    companion object {
        @Volatile
        private var instance: MercadoDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN expirationDateMillis INTEGER")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve existing products and extend schema safely
                db.execSQL("ALTER TABLE products ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN entryDateMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE products SET entryDateMillis = createdAtMillis WHERE entryDateMillis = 0")
                db.execSQL("ALTER TABLE products ADD COLUMN supplierId TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN supplierName TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN customCategoryName TEXT")

                // Extend transactions
                db.execSQL("ALTER TABLE transactions ADD COLUMN discountAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN costTotal REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN itemsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN supplierId TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN supplierName TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN isReturned INTEGER NOT NULL DEFAULT 0")

                // Extend customers
                db.execSQL("ALTER TABLE customers ADD COLUMN documentId TEXT NOT NULL DEFAULT ''")

                // New tables
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `suppliers` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `suppliedProductsNote` TEXT NOT NULL,
                        `totalDebt` REAL NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `relatedId` TEXT,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_quick_templates` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `unit` TEXT NOT NULL,
                        `suggestedImageKey` TEXT NOT NULL,
                        `defaultSalePrice` REAL NOT NULL,
                        `defaultCostPrice` REAL NOT NULL,
                        `defaultStock` REAL NOT NULL,
                        `defaultMinStock` REAL NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN presentationsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN operationId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_quick_templates ADD COLUMN presentationsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN cashReceived REAL NOT NULL DEFAULT 0.0")
            }
        }

        fun getInstance(context: Context): MercadoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MercadoDatabase::class.java,
                    "nande_mercadito.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

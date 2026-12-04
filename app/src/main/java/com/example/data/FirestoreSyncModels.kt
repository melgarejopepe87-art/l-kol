package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.auth.SessionManager
import com.example.model.CustomThemeConfig
import com.example.model.PaymentMethod
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.model.TransactionType
import com.example.model.roundGuaranies
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import org.json.JSONArray
import org.json.JSONObject

enum class SyncStatus(
    val label: String,
    val wireValue: String
) {
    SYNCED("Sincronizado", "SYNCED"),
    SYNCING("Sincronizando", "SYNCING"),
    OFFLINE("Sin conexión", "OFFLINE");

    companion object {
        fun fromRaw(raw: String?): SyncStatus =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: OFFLINE
    }
}

data class ConnectedDevice(
    val id: String,
    val deviceName: String,
    val userName: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val isOnline: Boolean,
    val syncStatus: SyncStatus,
    val lastSeenAtMillis: Long,
    val isCurrentDevice: Boolean = false,
    val platform: String = "ANDROID"
)

object AppVersionComparator {
    fun parseSemver(raw: String?): List<Int> {
        val cleaned = raw.orEmpty()
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isBlank()) return emptyList()
        val parts = cleaned.split('.')
            .mapNotNull { segment ->
                val digits = segment.trim().takeWhile { it.isDigit() }
                digits.toIntOrNull()
            }
        return parts
    }

    fun compareSemver(a: String?, b: String?): Int {
        val pa = parseSemver(a)
        val pb = parseSemver(b)
        if (pa.isEmpty() && pb.isEmpty()) return 0
        if (pa.isEmpty()) return -1
        if (pb.isEmpty()) return 1
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun isNewerVersion(
        remoteCode: Int,
        remoteName: String?,
        localCode: Int,
        localName: String?
    ): Boolean {
        if (remoteCode > localCode) return true
        val remoteSemver = parseSemver(remoteName)
        if (remoteSemver.isNotEmpty() && compareSemver(remoteName, localName) > 0) {
            return true
        }
        return false
    }

    fun isHigherCandidate(
        candidateCode: Int,
        candidateName: String?,
        currentCode: Int,
        currentName: String?
    ): Boolean {
        val candSemver = parseSemver(candidateName)
        val currSemver = parseSemver(currentName)
        if (candSemver.isNotEmpty() && currSemver.isNotEmpty()) {
            val cmp = compareSemver(candidateName, currentName)
            if (cmp != 0) return cmp > 0
        }
        return candidateCode > currentCode
    }
}

data class AppUpdateInfo(
    val localVersionCode: Int = BuildConfig.VERSION_CODE,
    val localVersionName: String = BuildConfig.VERSION_NAME,
    val latestVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val sha256: String = "",
    val fileSizeBytes: Long = 0L,
    val mandatoryUpdate: Boolean = false,
    val sourceLabel: String = "Versión oficial",
    val peerOutdatedCount: Int = 0,
    val peerNewerVersionName: String? = null,
    val checkedAtMillis: Long = System.currentTimeMillis()
) {
    val hasUpdate: Boolean
        get() = latestVersionCode > localVersionCode
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val currentUser = auth?.currentUser
    val providerInfo = JSONArray().apply {
        currentUser?.providerData?.forEach { profile ->
            put(
                JSONObject().apply {
                    put("providerId", profile.providerId)
                    put("displayName", profile.displayName?.replace("@", " ") ?: "")
                }
            )
        }
    }
    val payload = JSONObject().apply {
        put("error", exception.localizedMessage ?: exception.toString())
        put("operationType", operationType.value)
        put("path", path ?: JSONObject.NULL)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", currentUser?.uid ?: JSONObject.NULL)
                put("providerInfo", providerInfo)
            }
        )
    }
    val jsonLog = payload.toString()
    Log.e("FirestoreSyncError", jsonLog, exception)
    return exception.localizedMessage ?: "Error al sincronizar con la nube"
}

object FirestoreSyncMappers {

    private const val MAX_MONEY = 1_000_000_000.0
    private const val MAX_STOCK = 1_000_000.0

    fun sanitizeDisplayName(raw: String?): String {
        val candidate = raw?.substringBefore("@")?.trim().orEmpty()
        return candidate.ifBlank { SessionManager.OWNER_DISPLAY_NAME }.take(120)
    }

    private fun extractMillis(
        snapshot: DocumentSnapshot,
        key: String,
        fallback: Long
    ): Long {
        val directNum = (snapshot.get(key) as? Number)?.toLong()
        if (directNum != null && directNum >= 0L) return directNum
        val ts = snapshot.getTimestamp(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return ts?.toDate()?.time ?: fallback
    }

    fun snapshotToProductEntity(snapshot: DocumentSnapshot): ProductEntity? {
        val data = snapshot.data ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = (snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            ?.toDate()?.time ?: (data["entryDateMillis"] as? Number)?.toLong() ?: now
        val updatedAt = (data["clientUpdatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "updatedAt", now)
        val entryDate = (data["entryDateMillis"] as? Number)?.toLong() ?: createdAt
        val expirationDate = (data["expirationDateMillis"] as? Number)?.toLong()

        return ProductEntity(
            id = snapshot.id,
            name = name.take(100),
            barcode = (data["barcode"] as? String).orEmpty().take(64),
            category = (data["category"] as? String)?.takeIf { it.isNotBlank() }?.take(80) ?: "ALMACEN",
            unit = SaleUnit.fromRaw(data["unit"] as? String).name,
            salePrice = roundGuaranies(((data["salePrice"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            costPrice = roundGuaranies(((data["costPrice"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            stock = ((data["stock"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_STOCK),
            minStock = ((data["minStock"] as? Number)?.toDouble() ?: 2.0).coerceIn(0.0, MAX_STOCK),
            suggestedImageKey = (data["suggestedImageKey"] as? String)?.takeIf { it.isNotBlank() }?.take(60) ?: "cat_almacen",
            imageUrl = (data["imageUrl"] as? String)?.takeIf { it.isNotBlank() }?.take(1000),
            expirationDateMillis = expirationDate,
            createdAtMillis = createdAt,
            updatedAtMillis = updatedAt,
            description = (data["description"] as? String).orEmpty().take(500),
            entryDateMillis = entryDate,
            supplierId = (data["supplierId"] as? String)?.takeIf { it.isNotBlank() }?.take(128),
            supplierName = (data["supplierName"] as? String)?.takeIf { it.isNotBlank() }?.take(100),
            customCategoryName = (data["customCategoryName"] as? String)?.takeIf { it.isNotBlank() }?.take(80),
            presentationsJson = (data["presentationsJson"] as? String)?.takeIf { it.isNotBlank() }?.take(30_000) ?: "[]"
        )
    }

    fun productToCreateMap(entity: ProductEntity, uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "name" to entity.name.trim().ifBlank { "Producto" }.take(100),
            "barcode" to entity.barcode.trim().take(64),
            "category" to entity.category.ifBlank { "ALMACEN" }.take(80),
            "description" to entity.description.trim().take(500),
            "unit" to SaleUnit.fromRaw(entity.unit).name,
            "salePrice" to roundGuaranies(entity.salePrice.coerceIn(0.0, MAX_MONEY)),
            "costPrice" to roundGuaranies(entity.costPrice.coerceIn(0.0, MAX_MONEY)),
            "stock" to entity.stock.coerceIn(0.0, MAX_STOCK),
            "minStock" to entity.minStock.coerceIn(0.0, MAX_STOCK),
            "suggestedImageKey" to entity.suggestedImageKey.ifBlank { "cat_almacen" }.take(60),
            "presentationsJson" to entity.presentationsJson.ifBlank { "[]" }.take(30_000),
            "entryDateMillis" to entity.entryDateMillis.coerceAtLeast(0L),
            "clientUpdatedAtMillis" to entity.updatedAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        entity.customCategoryName?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["customCategoryName"] = it.take(80)
        }
        entity.imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["imageUrl"] = it.take(1000)
        }
        entity.expirationDateMillis?.takeIf { it >= 0L }?.let {
            map["expirationDateMillis"] = it
        }
        entity.supplierId?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["supplierId"] = it.take(128)
        }
        entity.supplierName?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["supplierName"] = it.take(100)
        }
        return map
    }

    fun productToUpdateMap(entity: ProductEntity): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "name" to entity.name.trim().ifBlank { "Producto" }.take(100),
            "barcode" to entity.barcode.trim().take(64),
            "category" to entity.category.ifBlank { "ALMACEN" }.take(80),
            "description" to entity.description.trim().take(500),
            "unit" to SaleUnit.fromRaw(entity.unit).name,
            "salePrice" to roundGuaranies(entity.salePrice.coerceIn(0.0, MAX_MONEY)),
            "costPrice" to roundGuaranies(entity.costPrice.coerceIn(0.0, MAX_MONEY)),
            "stock" to entity.stock.coerceIn(0.0, MAX_STOCK),
            "minStock" to entity.minStock.coerceIn(0.0, MAX_STOCK),
            "suggestedImageKey" to entity.suggestedImageKey.ifBlank { "cat_almacen" }.take(60),
            "presentationsJson" to entity.presentationsJson.ifBlank { "[]" }.take(30_000),
            "entryDateMillis" to entity.entryDateMillis.coerceAtLeast(0L),
            "clientUpdatedAtMillis" to entity.updatedAtMillis.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        map["customCategoryName"] = entity.customCategoryName?.trim()?.takeIf { it.isNotBlank() }?.take(80)
            ?: FieldValue.delete()
        map["imageUrl"] = entity.imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
            ?: FieldValue.delete()
        map["expirationDateMillis"] = entity.expirationDateMillis?.takeIf { it >= 0L }
            ?: FieldValue.delete()
        map["supplierId"] = entity.supplierId?.trim()?.takeIf { it.isNotBlank() }?.take(128)
            ?: FieldValue.delete()
        map["supplierName"] = entity.supplierName?.trim()?.takeIf { it.isNotBlank() }?.take(100)
            ?: FieldValue.delete()
        return map
    }

    fun snapshotToTransactionEntity(snapshot: DocumentSnapshot): TransactionEntity? {
        val data = snapshot.data ?: return null
        val description = (data["description"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = (data["clientCreatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "createdAt", now)
        val updatedAt = extractMillis(snapshot, "updatedAt", createdAt)

        return TransactionEntity(
            id = snapshot.id,
            type = TransactionType.fromRaw(data["type"] as? String).name,
            totalAmount = roundGuaranies(((data["totalAmount"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            paymentMethod = PaymentMethod.fromRaw(data["paymentMethod"] as? String).name,
            description = description.take(300),
            itemCount = ((data["itemCount"] as? Number)?.toLong() ?: 0L).coerceIn(0L, 10_000L),
            customerId = (data["customerId"] as? String)?.takeIf { it.isNotBlank() }?.take(128),
            customerName = (data["customerName"] as? String)?.takeIf { it.isNotBlank() }?.take(100),
            createdAtMillis = createdAt,
            updatedAtMillis = updatedAt,
            discountAmount = roundGuaranies(((data["discountAmount"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            costTotal = roundGuaranies(((data["costTotal"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            itemsJson = (data["itemsJson"] as? String).orEmpty().take(20_000),
            supplierId = (data["supplierId"] as? String)?.takeIf { it.isNotBlank() }?.take(128),
            supplierName = (data["supplierName"] as? String)?.takeIf { it.isNotBlank() }?.take(100),
            isReturned = (data["isReturned"] as? Boolean) ?: false,
            operationId = (data["operationId"] as? String).orEmpty().take(128),
            cashReceived = roundGuaranies(((data["cashReceived"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY))
        )
    }

    fun transactionToCreateMap(entity: TransactionEntity, uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "type" to TransactionType.fromRaw(entity.type).name,
            "totalAmount" to roundGuaranies(entity.totalAmount.coerceIn(0.0, MAX_MONEY)),
            "discountAmount" to roundGuaranies(entity.discountAmount.coerceIn(0.0, MAX_MONEY)),
            "costTotal" to roundGuaranies(entity.costTotal.coerceIn(0.0, MAX_MONEY)),
            "paymentMethod" to PaymentMethod.fromRaw(entity.paymentMethod).name,
            "description" to entity.description.trim().ifBlank { "Movimiento" }.take(300),
            "itemsJson" to entity.itemsJson.take(20_000),
            "itemCount" to entity.itemCount.coerceIn(0L, 10_000L),
            "isReturned" to entity.isReturned,
            "clientCreatedAtMillis" to entity.createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        entity.customerId?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["customerId"] = it.take(128)
        }
        entity.customerName?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["customerName"] = it.take(100)
        }
        entity.supplierId?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["supplierId"] = it.take(128)
        }
        entity.supplierName?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["supplierName"] = it.take(100)
        }
        entity.operationId.trim().takeIf { it.isNotBlank() }?.let {
            map["operationId"] = it.take(128)
        }
        if (entity.cashReceived > 0.0) {
            map["cashReceived"] = roundGuaranies(entity.cashReceived.coerceIn(0.0, MAX_MONEY))
        }
        return map
    }

    fun snapshotToCustomerEntity(snapshot: DocumentSnapshot): CustomerEntity? {
        val data = snapshot.data ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = extractMillis(snapshot, "createdAt", now)
        val updatedAt = (data["clientUpdatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "updatedAt", now)

        return CustomerEntity(
            id = snapshot.id,
            name = name.take(100),
            phone = (data["phone"] as? String).orEmpty().take(40),
            totalDebt = roundGuaranies(((data["totalDebt"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            createdAtMillis = createdAt,
            updatedAtMillis = updatedAt,
            documentId = (data["documentId"] as? String).orEmpty().take(40)
        )
    }

    fun customerToCreateMap(entity: CustomerEntity, uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to entity.name.trim().ifBlank { "Cliente" }.take(100),
        "phone" to entity.phone.trim().take(40),
        "documentId" to entity.documentId.trim().take(40),
        "totalDebt" to roundGuaranies(entity.totalDebt.coerceIn(0.0, MAX_MONEY)),
        "clientUpdatedAtMillis" to entity.updatedAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun customerToUpdateMap(entity: CustomerEntity): Map<String, Any> = mapOf(
        "name" to entity.name.trim().ifBlank { "Cliente" }.take(100),
        "phone" to entity.phone.trim().take(40),
        "documentId" to entity.documentId.trim().take(40),
        "totalDebt" to roundGuaranies(entity.totalDebt.coerceIn(0.0, MAX_MONEY)),
        "clientUpdatedAtMillis" to entity.updatedAtMillis.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun snapshotToSupplierEntity(snapshot: DocumentSnapshot): SupplierEntity? {
        val data = snapshot.data ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = extractMillis(snapshot, "createdAt", now)
        val updatedAt = (data["clientUpdatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "updatedAt", now)

        return SupplierEntity(
            id = snapshot.id,
            name = name.take(100),
            phone = (data["phone"] as? String).orEmpty().take(40),
            address = (data["address"] as? String).orEmpty().take(200),
            suppliedProductsNote = (data["suppliedProductsNote"] as? String).orEmpty().take(300),
            totalDebt = roundGuaranies(((data["totalDebt"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            createdAtMillis = createdAt,
            updatedAtMillis = updatedAt
        )
    }

    fun supplierToCreateMap(entity: SupplierEntity, uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to entity.name.trim().ifBlank { "Proveedor" }.take(100),
        "phone" to entity.phone.trim().take(40),
        "address" to entity.address.trim().take(200),
        "suppliedProductsNote" to entity.suppliedProductsNote.trim().take(300),
        "totalDebt" to roundGuaranies(entity.totalDebt.coerceIn(0.0, MAX_MONEY)),
        "clientUpdatedAtMillis" to entity.updatedAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun supplierToUpdateMap(entity: SupplierEntity): Map<String, Any> = mapOf(
        "name" to entity.name.trim().ifBlank { "Proveedor" }.take(100),
        "phone" to entity.phone.trim().take(40),
        "address" to entity.address.trim().take(200),
        "suppliedProductsNote" to entity.suppliedProductsNote.trim().take(300),
        "totalDebt" to roundGuaranies(entity.totalDebt.coerceIn(0.0, MAX_MONEY)),
        "clientUpdatedAtMillis" to entity.updatedAtMillis.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun snapshotToAuditLogEntity(snapshot: DocumentSnapshot): AuditLogEntity? {
        val data = snapshot.data ?: return null
        val title = (data["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = (data["clientCreatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "createdAt", now)

        return AuditLogEntity(
            id = snapshot.id,
            action = (data["action"] as? String)?.takeIf { it.isNotBlank() }?.take(60) ?: "PRODUCT_UPDATED",
            title = title.take(150),
            description = (data["description"] as? String).orEmpty().take(300),
            relatedId = (data["relatedId"] as? String)?.takeIf { it.isNotBlank() }?.take(128),
            createdAtMillis = createdAt
        )
    }

    fun auditLogToCreateMap(entity: AuditLogEntity, uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "action" to entity.action.ifBlank { "PRODUCT_UPDATED" }.take(60),
            "title" to entity.title.trim().ifBlank { "Registro" }.take(150),
            "description" to entity.description.trim().take(300),
            "clientCreatedAtMillis" to entity.createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        entity.relatedId?.trim()?.takeIf { it.isNotBlank() }?.let {
            map["relatedId"] = it.take(128)
        }
        return map
    }

    fun snapshotToCustomCategoryEntity(snapshot: DocumentSnapshot): CustomCategoryEntity? {
        val data = snapshot.data ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = (data["clientCreatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "createdAt", now)
        return CustomCategoryEntity(
            id = snapshot.id,
            name = name.take(80),
            iconKey = (data["iconKey"] as? String)?.takeIf { it.isNotBlank() }?.take(40) ?: "otros",
            createdAtMillis = createdAt
        )
    }

    fun customCategoryToCreateMap(entity: CustomCategoryEntity, uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to entity.name.trim().ifBlank { "Categoría" }.take(80),
        "iconKey" to entity.iconKey.ifBlank { "otros" }.take(40),
        "clientCreatedAtMillis" to entity.createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun snapshotToCustomQuickTemplateEntity(snapshot: DocumentSnapshot): CustomQuickTemplateEntity? {
        val data = snapshot.data ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val now = System.currentTimeMillis()
        val createdAt = (data["clientCreatedAtMillis"] as? Number)?.toLong()
            ?: extractMillis(snapshot, "createdAt", now)
        return CustomQuickTemplateEntity(
            id = snapshot.id,
            name = name.take(100),
            category = (data["category"] as? String)?.takeIf { it.isNotBlank() }?.take(80) ?: "ALMACEN",
            unit = SaleUnit.fromRaw(data["unit"] as? String).name,
            suggestedImageKey = (data["suggestedImageKey"] as? String)?.takeIf { it.isNotBlank() }?.take(60) ?: "cat_almacen",
            defaultSalePrice = roundGuaranies(((data["defaultSalePrice"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            defaultCostPrice = roundGuaranies(((data["defaultCostPrice"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, MAX_MONEY)),
            defaultStock = ((data["defaultStock"] as? Number)?.toDouble() ?: 10.0).coerceIn(0.0, MAX_STOCK),
            defaultMinStock = ((data["defaultMinStock"] as? Number)?.toDouble() ?: 2.0).coerceIn(0.0, MAX_STOCK),
            createdAtMillis = createdAt,
            presentationsJson = (data["presentationsJson"] as? String)?.takeIf { it.isNotBlank() }?.take(30_000) ?: "[]"
        )
    }

    fun customTemplateToCreateMap(entity: CustomQuickTemplateEntity, uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to entity.name.trim().ifBlank { "Plantilla" }.take(100),
        "category" to entity.category.ifBlank { "ALMACEN" }.take(80),
        "unit" to SaleUnit.fromRaw(entity.unit).name,
        "suggestedImageKey" to entity.suggestedImageKey.ifBlank { "cat_almacen" }.take(60),
        "defaultSalePrice" to roundGuaranies(entity.defaultSalePrice.coerceIn(0.0, MAX_MONEY)),
        "defaultCostPrice" to roundGuaranies(entity.defaultCostPrice.coerceIn(0.0, MAX_MONEY)),
        "defaultStock" to entity.defaultStock.coerceIn(0.0, MAX_STOCK),
        "defaultMinStock" to entity.defaultMinStock.coerceIn(0.0, MAX_STOCK),
        "presentationsJson" to entity.presentationsJson.ifBlank { "[]" }.take(30_000),
        "clientCreatedAtMillis" to entity.createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun storeSettingsToFieldsMap(settings: StoreSettings): Map<String, Any> = mapOf(
        "storeName" to settings.storeName.trim().ifBlank { "Ñande Mercadito" }.take(100),
        "storeSubtitle" to settings.storeSubtitle.trim().take(160),
        "receiptFooterNote" to settings.receiptFooterNote.trim().take(240),
        "defaultMinStock" to settings.defaultMinStock.coerceIn(0.0, MAX_STOCK),
        "expiryAlertDays" to settings.expiryAlertDays.coerceIn(0, 365),
        "useDarkTheme" to settings.useDarkTheme,
        "storePhone" to settings.storePhone.trim().take(40),
        "storeAddress" to settings.storeAddress.trim().take(200),
        "storeRuc" to settings.storeRuc.trim().take(40),
        "enabledPaymentMethodsJson" to settings.enabledPaymentMethods.joinToString(",").take(500),
        "allowDiscounts" to settings.allowDiscounts,
        "maxDiscountPercent" to settings.maxDiscountPercent.coerceIn(0, 100),
        "showLogoOnReceipt" to settings.showLogoOnReceipt,
        "ticketPaperWidth" to settings.ticketPaperWidth.name,
        "lowStockAlertsEnabled" to settings.lowStockAlertsEnabled,
        "expiryAlertsEnabled" to settings.expiryAlertsEnabled,
        "appearanceJson" to settings.appearance.toSyncedAppearanceJson().toString().take(12_000),
        "savedCustomThemesJson" to CustomThemeConfig.encodeList(settings.savedCustomThemes).take(50_000),
        "currencyCode" to "PYG",
        "currencyMigrationReviewed" to settings.currencyMigrationReviewed
    )

    fun snapshotToConnectedDevice(
        snapshot: DocumentSnapshot,
        currentDeviceId: String
    ): ConnectedDevice? {
        val data = snapshot.data ?: return null
        val deviceName = (data["deviceName"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return ConnectedDevice(
            id = snapshot.id,
            deviceName = deviceName,
            userName = sanitizeDisplayName(data["userName"] as? String),
            appVersionName = (data["appVersionName"] as? String).orEmpty().ifBlank { BuildConfig.VERSION_NAME },
            appVersionCode = ((data["appVersionCode"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            isOnline = (data["isOnline"] as? Boolean) ?: false,
            syncStatus = SyncStatus.fromRaw(data["syncStatus"] as? String),
            lastSeenAtMillis = (data["lastSeenAtMillis"] as? Number)?.toLong() ?: 0L,
            isCurrentDevice = snapshot.id == currentDeviceId,
            platform = (data["platform"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: "ANDROID"
        )
    }

    fun buildDeviceDisplayName(): String {
        val manufacturer = android.os.Build.MANUFACTURER.orEmpty().trim()
        val model = android.os.Build.MODEL.orEmpty().trim()
        val combined = when {
            model.isBlank() -> "Dispositivo Android"
            manufacturer.isNotBlank() && model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isNotBlank() -> "$manufacturer $model"
            else -> model
        }
        return combined.take(120)
    }
}

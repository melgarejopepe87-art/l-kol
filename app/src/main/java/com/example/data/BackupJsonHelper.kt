package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class StoreBackupPayload(
    val products: List<ProductEntity>,
    val transactions: List<TransactionEntity>,
    val customers: List<CustomerEntity>,
    val suppliers: List<SupplierEntity>,
    val customCategories: List<CustomCategoryEntity>,
    val customTemplates: List<CustomQuickTemplateEntity>
) {
    val totalRecords: Int
        get() = products.size + transactions.size + customers.size +
            suppliers.size + customCategories.size + customTemplates.size
}

object BackupJsonHelper {

    private const val BACKUP_FORMAT_VERSION = 1

    fun encode(payload: StoreBackupPayload): String {
        val root = JSONObject().apply {
            put("app", "NandeMercadito")
            put("backupVersion", BACKUP_FORMAT_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())

            put("products", JSONArray().apply {
                payload.products.forEach { p ->
                    put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("barcode", p.barcode)
                            put("category", p.category)
                            put("unit", p.unit)
                            put("salePrice", p.salePrice)
                            put("costPrice", p.costPrice)
                            put("stock", p.stock)
                            put("minStock", p.minStock)
                            put("suggestedImageKey", p.suggestedImageKey)
                            if (p.imageUrl != null) put("imageUrl", p.imageUrl)
                            if (p.expirationDateMillis != null) put("expirationDateMillis", p.expirationDateMillis)
                            put("createdAtMillis", p.createdAtMillis)
                            put("updatedAtMillis", p.updatedAtMillis)
                            put("description", p.description)
                            put("entryDateMillis", p.entryDateMillis)
                            if (p.supplierId != null) put("supplierId", p.supplierId)
                            if (p.supplierName != null) put("supplierName", p.supplierName)
                            if (p.customCategoryName != null) put("customCategoryName", p.customCategoryName)
                            put("presentationsJson", p.presentationsJson)
                        }
                    )
                }
            })

            put("transactions", JSONArray().apply {
                payload.transactions.forEach { tx ->
                    put(
                        JSONObject().apply {
                            put("id", tx.id)
                            put("type", tx.type)
                            put("totalAmount", tx.totalAmount)
                            put("paymentMethod", tx.paymentMethod)
                            put("description", tx.description)
                            put("itemCount", tx.itemCount)
                            if (tx.customerId != null) put("customerId", tx.customerId)
                            if (tx.customerName != null) put("customerName", tx.customerName)
                            put("createdAtMillis", tx.createdAtMillis)
                            put("updatedAtMillis", tx.updatedAtMillis)
                            put("discountAmount", tx.discountAmount)
                            put("costTotal", tx.costTotal)
                            put("itemsJson", tx.itemsJson)
                            if (tx.supplierId != null) put("supplierId", tx.supplierId)
                            if (tx.supplierName != null) put("supplierName", tx.supplierName)
                            put("isReturned", tx.isReturned)
                            if (tx.operationId.isNotBlank()) put("operationId", tx.operationId)
                        }
                    )
                }
            })

            put("customers", JSONArray().apply {
                payload.customers.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("phone", c.phone)
                            put("totalDebt", c.totalDebt)
                            put("createdAtMillis", c.createdAtMillis)
                            put("updatedAtMillis", c.updatedAtMillis)
                            put("documentId", c.documentId)
                        }
                    )
                }
            })

            put("suppliers", JSONArray().apply {
                payload.suppliers.forEach { s ->
                    put(
                        JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("phone", s.phone)
                            put("address", s.address)
                            put("suppliedProductsNote", s.suppliedProductsNote)
                            put("totalDebt", s.totalDebt)
                            put("createdAtMillis", s.createdAtMillis)
                            put("updatedAtMillis", s.updatedAtMillis)
                        }
                    )
                }
            })

            put("customCategories", JSONArray().apply {
                payload.customCategories.forEach { cat ->
                    put(
                        JSONObject().apply {
                            put("id", cat.id)
                            put("name", cat.name)
                            put("iconKey", cat.iconKey)
                            put("createdAtMillis", cat.createdAtMillis)
                        }
                    )
                }
            })

            put("customTemplates", JSONArray().apply {
                payload.customTemplates.forEach { tpl ->
                    put(
                        JSONObject().apply {
                            put("id", tpl.id)
                            put("name", tpl.name)
                            put("category", tpl.category)
                            put("unit", tpl.unit)
                            put("suggestedImageKey", tpl.suggestedImageKey)
                            put("defaultSalePrice", tpl.defaultSalePrice)
                            put("defaultCostPrice", tpl.defaultCostPrice)
                            put("defaultStock", tpl.defaultStock)
                            put("defaultMinStock", tpl.defaultMinStock)
                            put("createdAtMillis", tpl.createdAtMillis)
                            put("presentationsJson", tpl.presentationsJson)
                        }
                    )
                }
            })
        }
        return root.toString(2)
    }

    fun decode(jsonString: String): StoreBackupPayload {
        val root = JSONObject(jsonString)
        val appMarker = root.optString("app")
        require(appMarker == "NandeMercadito" || root.has("products") || root.has("transactions")) {
            "El archivo no corresponde a una copia de seguridad de Ñande Mercadito."
        }

        val productsArr = root.optJSONArray("products") ?: JSONArray()
        val products = buildList {
            for (i in 0 until productsArr.length()) {
                val obj = productsArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    ProductEntity(
                        id = id,
                        name = name,
                        barcode = obj.optString("barcode", ""),
                        category = obj.optString("category", "ALMACEN"),
                        unit = obj.optString("unit", "UNID"),
                        salePrice = obj.optDouble("salePrice", 0.0),
                        costPrice = obj.optDouble("costPrice", 0.0),
                        stock = obj.optDouble("stock", 0.0),
                        minStock = obj.optDouble("minStock", 2.0),
                        suggestedImageKey = obj.optString("suggestedImageKey", "cat_almacen"),
                        imageUrl = obj.optString("imageUrl").takeIf { it.isNotBlank() },
                        expirationDateMillis = if (obj.has("expirationDateMillis") && !obj.isNull("expirationDateMillis")) {
                            obj.optLong("expirationDateMillis")
                        } else null,
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                        description = obj.optString("description", ""),
                        entryDateMillis = obj.optLong("entryDateMillis", 0L),
                        supplierId = obj.optString("supplierId").takeIf { it.isNotBlank() },
                        supplierName = obj.optString("supplierName").takeIf { it.isNotBlank() },
                        customCategoryName = obj.optString("customCategoryName").takeIf { it.isNotBlank() },
                        presentationsJson = obj.optString("presentationsJson", "[]").ifBlank { "[]" }
                    )
                )
            }
        }

        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val transactions = buildList {
            for (i in 0 until txArr.length()) {
                val obj = txArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isBlank()) continue
                add(
                    TransactionEntity(
                        id = id,
                        type = obj.optString("type", "SALE"),
                        totalAmount = obj.optDouble("totalAmount", 0.0),
                        paymentMethod = obj.optString("paymentMethod", "CASH"),
                        description = obj.optString("description", ""),
                        itemCount = obj.optLong("itemCount", 0L),
                        customerId = obj.optString("customerId").takeIf { it.isNotBlank() },
                        customerName = obj.optString("customerName").takeIf { it.isNotBlank() },
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                        discountAmount = obj.optDouble("discountAmount", 0.0),
                        costTotal = obj.optDouble("costTotal", 0.0),
                        itemsJson = obj.optString("itemsJson", ""),
                        supplierId = obj.optString("supplierId").takeIf { it.isNotBlank() },
                        supplierName = obj.optString("supplierName").takeIf { it.isNotBlank() },
                        isReturned = obj.optBoolean("isReturned", false),
                        operationId = obj.optString("operationId", "")
                    )
                )
            }
        }

        val custArr = root.optJSONArray("customers") ?: JSONArray()
        val customers = buildList {
            for (i in 0 until custArr.length()) {
                val obj = custArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    CustomerEntity(
                        id = id,
                        name = name,
                        phone = obj.optString("phone", ""),
                        totalDebt = obj.optDouble("totalDebt", 0.0),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                        documentId = obj.optString("documentId", "")
                    )
                )
            }
        }

        val supArr = root.optJSONArray("suppliers") ?: JSONArray()
        val suppliers = buildList {
            for (i in 0 until supArr.length()) {
                val obj = supArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    SupplierEntity(
                        id = id,
                        name = name,
                        phone = obj.optString("phone", ""),
                        address = obj.optString("address", ""),
                        suppliedProductsNote = obj.optString("suppliedProductsNote", ""),
                        totalDebt = obj.optDouble("totalDebt", 0.0),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val catArr = root.optJSONArray("customCategories") ?: JSONArray()
        val customCategories = buildList {
            for (i in 0 until catArr.length()) {
                val obj = catArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    CustomCategoryEntity(
                        id = id,
                        name = name,
                        iconKey = obj.optString("iconKey", "otros"),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val tplArr = root.optJSONArray("customTemplates") ?: JSONArray()
        val customTemplates = buildList {
            for (i in 0 until tplArr.length()) {
                val obj = tplArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    CustomQuickTemplateEntity(
                        id = id,
                        name = name,
                        category = obj.optString("category", "ALMACEN"),
                        unit = obj.optString("unit", "UNID"),
                        suggestedImageKey = obj.optString("suggestedImageKey", "cat_almacen"),
                        defaultSalePrice = obj.optDouble("defaultSalePrice", 0.0),
                        defaultCostPrice = obj.optDouble("defaultCostPrice", 0.0),
                        defaultStock = obj.optDouble("defaultStock", 10.0),
                        defaultMinStock = obj.optDouble("defaultMinStock", 2.0),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        presentationsJson = obj.optString("presentationsJson", "[]").ifBlank { "[]" }
                    )
                )
            }
        }

        return StoreBackupPayload(
            products = products,
            transactions = transactions,
            customers = customers,
            suppliers = suppliers,
            customCategories = customCategories,
            customTemplates = customTemplates
        )
    }
}

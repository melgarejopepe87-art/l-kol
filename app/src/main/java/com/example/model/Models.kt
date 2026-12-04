package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ProductCategory(val label: String) {
    FRUTAS_VERDURAS("Frutas y Verduras"),
    ALMACEN("Almacén"),
    COCINA("Productos de Cocina"),
    LIMPIEZA("Productos de Limpieza"),
    COSAS_FRIAS("Cosas Frías");

    companion object {
        fun fromRaw(raw: String?): ProductCategory = when (raw) {
            "FRUTAS", "VERDURAS", "HIERBAS", "FRUTAS_VERDURAS" -> FRUTAS_VERDURAS
            "ABARROTES", "ALMACEN" -> ALMACEN
            "COCINA" -> COCINA
            "LIMPIEZA" -> LIMPIEZA
            "COSAS_FRIAS" -> COSAS_FRIAS
            else -> ALMACEN
        }

        fun isBuiltIn(raw: String?): Boolean =
            entries.any { it.name == raw } || raw in setOf("FRUTAS", "VERDURAS", "HIERBAS", "ABARROTES")
    }
}

enum class SaleUnit(
    val shortLabel: String,
    val fullLabel: String,
    val defaultStep: Double,
    val isDecimalPreferred: Boolean
) {
    KG("kg", "Kilogramos (kg)", 0.5, true),
    GRAM("g", "Gramos (g)", 100.0, true),
    LITER("L", "Litros (L)", 0.5, true),
    ML("ml", "Mililitros (ml)", 250.0, false),
    UNID("unid", "Unidades", 1.0, false),
    PACK("paq", "Paquetes", 1.0, false),
    BOX("caja", "Cajas", 1.0, false),
    DOCENA("doc", "Docenas", 1.0, false),
    MEDIA_DOCENA("½ doc", "Medias docenas", 1.0, false);

    companion object {
        fun fromRaw(raw: String?): SaleUnit =
            entries.firstOrNull { it.name == raw } ?: KG
    }
}

enum class TransactionType(val label: String) {
    SALE("Venta"),
    EXPENSE("Gasto"),
    DEBT_PAYMENT("Abono fiado"),
    PURCHASE("Compra mercadería"),
    RETURN("Devolución"),
    SUPPLIER_PAYMENT("Pago proveedor");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Efectivo"),
    TRANSFER("Transferencia"),
    CARD("Tarjeta"),
    CREDIT("Fiado");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class BalancePeriod(val label: String) {
    TODAY("Hoy"),
    WEEK("7 días"),
    MONTH("Mes"),
    ALL("Todo")
}

enum class AuditAction(val label: String) {
    PRODUCT_CREATED("Producto creado"),
    PRODUCT_UPDATED("Producto editado"),
    PRODUCT_DUPLICATED("Producto duplicado"),
    PRODUCT_DELETED("Producto eliminado"),
    PRICE_CHANGED("Cambio de precio"),
    STOCK_ENTRY("Entrada mercadería"),
    STOCK_ADJUSTED("Ajuste de stock"),
    SALE_COMPLETED("Venta registrada"),
    SALE_RETURNED("Devolución"),
    DEBT_PAYMENT("Abono fiado"),
    SUPPLIER_PAYMENT("Pago a proveedor"),
    EXPENSE_RECORDED("Gasto registrado");

    companion object {
        fun fromRaw(raw: String?): AuditAction =
            entries.firstOrNull { it.name == raw } ?: PRODUCT_UPDATED
    }
}

data class ProductPresentation(
    val id: String = "",
    val name: String = "",
    val unitsEquivalent: Double = 1.0,
    val salePrice: Double = 0.0,
    val costPrice: Double? = null,
    val barcode: String = "",
    val isDefault: Boolean = false
) {
    companion object {
        fun sanitize(list: List<ProductPresentation>): List<ProductPresentation> {
            val cleaned = list.mapIndexedNotNull { idx, raw ->
                val cleanName = raw.name.trim().take(60)
                if (cleanName.isEmpty() || raw.unitsEquivalent <= 0.0 || raw.unitsEquivalent.isNaN()) {
                    null
                } else {
                    raw.copy(
                        id = raw.id.trim().ifBlank { "pres_${idx + 1}" }.take(64),
                        name = cleanName,
                        unitsEquivalent = raw.unitsEquivalent.coerceIn(0.01, 100_000.0),
                        salePrice = roundGuaranies(raw.salePrice.coerceIn(0.0, 1_000_000_000.0)),
                        costPrice = raw.costPrice?.takeIf { it >= 0.0 }?.let { roundGuaranies(it.coerceAtMost(1_000_000_000.0)) },
                        barcode = raw.barcode.trim().take(64)
                    )
                }
            }
            if (cleaned.isEmpty()) return emptyList()
            val firstDefaultIdx = cleaned.indexOfFirst { it.isDefault }
            return cleaned.mapIndexed { idx, item ->
                item.copy(isDefault = if (firstDefaultIdx >= 0) idx == firstDefaultIdx else idx == 0)
            }
        }

        fun encodeList(items: List<ProductPresentation>): String {
            val array = JSONArray()
            sanitize(items).forEach { p ->
                array.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("unitsEquivalent", p.unitsEquivalent)
                        put("salePrice", p.salePrice)
                        if (p.costPrice != null) put("costPrice", p.costPrice)
                        put("barcode", p.barcode)
                        put("isDefault", p.isDefault)
                    }
                )
            }
            return array.toString()
        }

        fun decodeList(json: String?): List<ProductPresentation> {
            if (json.isNullOrBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                val parsed = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val name = obj.optString("name", "").trim()
                        val unitsEq = obj.optDouble("unitsEquivalent", 1.0)
                        if (name.isEmpty() || unitsEq <= 0.0 || unitsEq.isNaN()) continue
                        val costVal = if (obj.has("costPrice") && !obj.isNull("costPrice")) {
                            obj.optDouble("costPrice", 0.0)
                        } else null
                        add(
                            ProductPresentation(
                                id = obj.optString("id", "pres_${i + 1}"),
                                name = name,
                                unitsEquivalent = unitsEq,
                                salePrice = obj.optDouble("salePrice", 0.0),
                                costPrice = costVal,
                                barcode = obj.optString("barcode", ""),
                                isDefault = obj.optBoolean("isDefault", false)
                            )
                        )
                    }
                }
                sanitize(parsed)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class Product(
    val id: String = "",
    val name: String = "",
    val barcode: String = "",
    val category: String = ProductCategory.FRUTAS_VERDURAS.name,
    val customCategoryName: String? = null,
    val description: String = "",
    val unit: String = SaleUnit.KG.name,
    val salePrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val stock: Double = 0.0,
    val minStock: Double = 2.0,
    val suggestedImageKey: String = "cat_frutas",
    val imageUrl: String? = null,
    val entryDateMillis: Long = System.currentTimeMillis(),
    val expirationDateMillis: Long? = null,
    val supplierId: String? = null,
    val supplierName: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val presentations: List<ProductPresentation> = emptyList()
) {
    fun effectivePresentationPrice(presentation: ProductPresentation): Double =
        if (presentation.salePrice > 0.0) roundGuaranies(presentation.salePrice)
        else roundGuaranies(salePrice * presentation.unitsEquivalent)

    fun effectivePresentationCost(presentation: ProductPresentation): Double =
        presentation.costPrice?.takeIf { it >= 0.0 }?.let { roundGuaranies(it) }
            ?: roundGuaranies(costPrice * presentation.unitsEquivalent)
    val categoryEnum: ProductCategory get() = ProductCategory.fromRaw(category)
    val unitEnum: SaleUnit get() = SaleUnit.fromRaw(unit)
    val isOutOfStock: Boolean get() = stock <= 0.0
    val lowStock: Boolean get() = stock <= minStock

    fun displayCategoryLabel(customCategories: List<CustomCategory> = emptyList()): String {
        val customMatch = customCategoryName?.takeIf { it.isNotBlank() }
            ?: customCategories.firstOrNull { it.id == category || it.name.equals(category, ignoreCase = true) }?.name
        return customMatch ?: categoryEnum.label
    }

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val exp = expirationDateMillis ?: return false
        return exp < todayUtcMidnightMillis(nowMillis)
    }

    fun isExpiringSoon(nowMillis: Long = System.currentTimeMillis(), alertDays: Int = 7): Boolean {
        val exp = expirationDateMillis ?: return false
        val today = todayUtcMidnightMillis(nowMillis)
        val windowLater = today + alertDays.toLong() * DAY_MILLIS
        return exp in today..windowLater
    }

    fun daysUntilExpiration(nowMillis: Long = System.currentTimeMillis()): Long? {
        val exp = expirationDateMillis ?: return null
        val today = todayUtcMidnightMillis(nowMillis)
        return (exp - today) / DAY_MILLIS
    }

    companion object {
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}

fun todayUtcMidnightMillis(nowMillis: Long = System.currentTimeMillis()): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
    }.timeInMillis
}

fun formatExpirationDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(millis))
}

fun formatLocalDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

data class SaleLineItem(
    val productId: String,
    val productName: String,
    val unit: String,
    val quantity: Double,
    val unitSalePrice: Double,
    val unitCostPrice: Double,
    val presentationId: String? = null,
    val presentationName: String? = null,
    val unitsEquivalent: Double = 1.0,
    val baseUnitsDeducted: Double = quantity * unitsEquivalent
) {
    val subtotal: Double get() = unitSalePrice * quantity
    val costSubtotal: Double get() = unitCostPrice * quantity

    companion object {
        fun encodeList(items: List<SaleLineItem>): String {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("productId", item.productId)
                        put("productName", item.productName)
                        put("unit", item.unit)
                        put("quantity", item.quantity)
                        put("unitSalePrice", item.unitSalePrice)
                        put("unitCostPrice", item.unitCostPrice)
                        if (!item.presentationId.isNullOrBlank()) put("presentationId", item.presentationId)
                        if (!item.presentationName.isNullOrBlank()) put("presentationName", item.presentationName)
                        put("unitsEquivalent", item.unitsEquivalent)
                        put("baseUnitsDeducted", item.baseUnitsDeducted)
                    }
                )
            }
            return array.toString()
        }

        fun decodeList(json: String): List<SaleLineItem> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val qty = obj.optDouble("quantity", 0.0)
                        val unitsEq = obj.optDouble("unitsEquivalent", 1.0).takeIf { !it.isNaN() && it > 0.0 } ?: 1.0
                        val baseDeducted = obj.optDouble("baseUnitsDeducted", qty * unitsEq)
                            .takeIf { !it.isNaN() && it > 0.0 } ?: (qty * unitsEq)
                        add(
                            SaleLineItem(
                                productId = obj.optString("productId"),
                                productName = obj.optString("productName"),
                                unit = obj.optString("unit", SaleUnit.UNID.name),
                                quantity = qty,
                                unitSalePrice = obj.optDouble("unitSalePrice", 0.0),
                                unitCostPrice = obj.optDouble("unitCostPrice", 0.0),
                                presentationId = obj.optString("presentationId").takeIf { it.isNotBlank() },
                                presentationName = obj.optString("presentationName").takeIf { it.isNotBlank() },
                                unitsEquivalent = unitsEq,
                                baseUnitsDeducted = baseDeducted
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class StoreTransaction(
    val id: String = "",
    val type: String = TransactionType.SALE.name,
    val totalAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val costTotal: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val description: String = "",
    val itemsJson: String = "",
    val itemCount: Long = 0L,
    val customerId: String? = null,
    val customerName: String? = null,
    val supplierId: String? = null,
    val supplierName: String? = null,
    val isReturned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val operationId: String = "",
    val cashReceived: Double = 0.0
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(type)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val grossProfit: Double
        get() = if (typeEnum == TransactionType.SALE && !isReturned) {
            totalAmount - costTotal
        } else {
            0.0
        }

    fun parsedItems(): List<SaleLineItem> = SaleLineItem.decodeList(itemsJson)
}

data class Customer(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val documentId: String = "",
    val totalDebt: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Supplier(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val suppliedProductsNote: String = "",
    val totalDebt: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AuditLogEntry(
    val id: String = "",
    val action: String = AuditAction.PRODUCT_UPDATED.name,
    val title: String = "",
    val description: String = "",
    val relatedId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val actionEnum: AuditAction get() = AuditAction.fromRaw(action)
}

data class CustomCategory(
    val id: String = "",
    val name: String = "",
    val iconKey: String = "otros",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CustomQuickTemplate(
    val id: String = "",
    val name: String = "",
    val category: String = ProductCategory.ALMACEN.name,
    val unit: String = SaleUnit.UNID.name,
    val suggestedImageKey: String = "cat_almacen",
    val defaultSalePrice: Double = 0.0,
    val defaultCostPrice: Double = 0.0,
    val defaultStock: Double = 10.0,
    val defaultMinStock: Double = 2.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val presentations: List<ProductPresentation> = emptyList()
)

enum class SmartAlertType(val label: String) {
    OUT_OF_STOCK("Agotado"),
    EXPIRED("Vencido"),
    EXPIRING_SOON("Próximo a vencer"),
    LOW_STOCK("Stock bajo"),
    NEEDS_RESTOCK("Necesita reposición")
}

data class SmartAlert(
    val id: String,
    val type: SmartAlertType,
    val title: String,
    val subtitle: String,
    val productId: String,
    val priority: Int
)

enum class TicketPaperWidth(
    val label: String,
    val shortChipLabel: String,
    val lineWidthChars: Int
) {
    MM_58("58 mm (Estándar)", "58mm", 32),
    MM_80("80 mm (Ancho)", "80mm", 44);

    companion object {
        fun fromRaw(raw: String?): TicketPaperWidth {
            val normalized = raw?.trim()?.uppercase(Locale.US).orEmpty()
            return when {
                normalized == "MM_80" || normalized.contains("80") -> MM_80
                else -> MM_58
            }
        }
    }
}

data class StoreSettings(
    val storeName: String = "Ñande Mercadito",
    val storeSubtitle: String = "Frutas · Verduras · Almacén",
    val receiptFooterNote: String = "¡Gracias por tu compra! Te esperamos pronto.",
    val defaultMinStock: Double = 2.0,
    val expiryAlertDays: Int = 7,
    val useDarkTheme: Boolean = true,
    val savedPrinterAddress: String? = null,
    val savedPrinterName: String? = null,
    val storePhone: String = "",
    val storeAddress: String = "",
    val storeRuc: String = "",
    val storeLogoUri: String? = null,
    val enabledPaymentMethods: Set<String> = PaymentMethod.entries.map { it.name }.toSet(),
    val allowDiscounts: Boolean = true,
    val maxDiscountPercent: Int = 50,
    val showLogoOnReceipt: Boolean = true,
    val ticketPaperWidth: TicketPaperWidth = TicketPaperWidth.MM_58,
    val lowStockAlertsEnabled: Boolean = true,
    val expiryAlertsEnabled: Boolean = true,
    val appearance: AppearanceSettings = AppearanceSettings(),
    val savedCustomThemes: List<CustomThemeConfig> = emptyList(),
    val currencyCode: String = "PYG",
    val currencyMigrationReviewed: Boolean = false,
    val favoriteProductIds: Set<String> = emptySet()
) {
    fun isPaymentMethodEnabled(method: PaymentMethod): Boolean =
        enabledPaymentMethods.isEmpty() || method.name in enabledPaymentMethods
}

data class CartItem(
    val product: Product,
    val quantity: Double,
    val presentationId: String? = null,
    val presentationName: String? = null,
    val unitsEquivalent: Double = 1.0,
    val unitSalePriceOverride: Double? = null,
    val unitCostPriceOverride: Double? = null
) {
    val cartKey: String get() = "${product.id}::${presentationId.orEmpty()}"
    val effectiveUnitSalePrice: Double get() = unitSalePriceOverride ?: product.salePrice
    val effectiveUnitCostPrice: Double get() = unitCostPriceOverride ?: product.costPrice
    val baseUnitsToDeduct: Double get() = quantity * unitsEquivalent.coerceAtLeast(0.0001)
    val subtotal: Double get() = effectiveUnitSalePrice * quantity
    val costSubtotal: Double get() = effectiveUnitCostPrice * quantity
}

sealed interface BarcodeLookupResult {
    data class ExistingProduct(
        val product: Product,
        val matchedPresentationId: String? = null
    ) : BarcodeLookupResult
    data class SuggestedNewProduct(
        val barcode: String,
        val suggestedName: String,
        val category: ProductCategory,
        val unit: SaleUnit,
        val suggestedImageKey: String,
        val imageUrl: String?,
        val sourceLabel: String
    ) : BarcodeLookupResult
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

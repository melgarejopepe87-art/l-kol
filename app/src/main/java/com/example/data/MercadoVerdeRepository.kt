package com.example.data

import android.content.Context
import com.example.model.AuditAction
import com.example.model.AuditLogEntry
import com.example.model.BarcodeLookupResult
import com.example.model.CartItem
import com.example.model.CustomCategory
import com.example.model.CustomQuickTemplate
import com.example.model.Customer
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleLineItem
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.model.StoreTransaction
import com.example.model.Supplier
import com.example.model.TicketPaperWidth
import com.example.model.TransactionType
import com.example.model.formatGuaranies
import com.example.model.formatLocalDate
import com.example.model.roundGuaranies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class MercadoVerdeRepository(
    private val dao: MercadoDao,
    private val openFoodFactsApi: OpenFoodFactsApi = OpenFoodFactsApi.create(),
    private val cloudSync: CloudSyncManager? = null,
    private val openProductsFactsApi: OpenFoodFactsApi = OpenFoodFactsApi.createOpenProductsFacts(),
    private val webImageSearchService: WebProductImageSearchService = WebProductImageSearchService()
) {
    constructor(context: Context, cloudSync: CloudSyncManager? = null) : this(
        dao = MercadoDatabase.getInstance(context).mercadoDao(),
        cloudSync = cloudSync
    )

    fun observeProducts(): Flow<List<Product>> =
        dao.observeProducts().map { list -> list.map { it.toDomain() } }

    fun observeTransactions(): Flow<List<StoreTransaction>> =
        dao.observeTransactions().map { list -> list.map { it.toDomain() } }

    fun observeCustomers(): Flow<List<Customer>> =
        dao.observeCustomers().map { list -> list.map { it.toDomain() } }

    fun observeSuppliers(): Flow<List<Supplier>> =
        dao.observeSuppliers().map { list -> list.map { it.toDomain() } }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        dao.observeAuditLogs().map { list -> list.map { it.toDomain() } }

    fun observeCustomCategories(): Flow<List<CustomCategory>> =
        dao.observeCustomCategories().map { list -> list.map { it.toDomain() } }

    fun observeCustomQuickTemplates(): Flow<List<CustomQuickTemplate>> =
        dao.observeCustomQuickTemplates().map { list -> list.map { it.toDomain() } }

    suspend fun lookupLocalBarcode(
        barcode: String,
        currentProducts: List<Product>
    ): BarcodeLookupResult.ExistingProduct? {
        val cleaned = barcode.trim()
        if (cleaned.isEmpty()) return null

        // 1. Check presentation barcodes FIRST across active inventory
        for (prod in currentProducts) {
            val pres = prod.presentations.firstOrNull {
                it.barcode.trim().equals(cleaned, ignoreCase = true)
            }
            if (pres != null) {
                return BarcodeLookupResult.ExistingProduct(prod, matchedPresentationId = pres.id)
            }
        }
        dao.getAllProducts().asSequence()
            .map { it.toDomain() }
            .forEach { prod ->
                val pres = prod.presentations.firstOrNull {
                    it.barcode.trim().equals(cleaned, ignoreCase = true)
                }
                if (pres != null) {
                    return BarcodeLookupResult.ExistingProduct(prod, matchedPresentationId = pres.id)
                }
            }

        // 2. Fallback to product primary barcode exact match
        currentProducts.firstOrNull {
            it.barcode.trim().equals(cleaned, ignoreCase = true)
        }?.let {
            return BarcodeLookupResult.ExistingProduct(it, matchedPresentationId = null)
        }
        dao.getProductByBarcode(cleaned)?.let {
            return BarcodeLookupResult.ExistingProduct(it.toDomain(), matchedPresentationId = null)
        }
        return null
    }

    suspend fun lookupBarcode(
        barcode: String,
        currentProducts: List<Product>
    ): BarcodeLookupResult {
        val cleaned = barcode.trim()
        lookupLocalBarcode(cleaned, currentProducts)?.let { return it }

        // 3. Check standard IFPS PLU & Open Food Facts / Open Products Facts external catalogs
        lookupExternalCatalogByBarcode(cleaned).getOrNull()?.let { candidate ->
            return BarcodeLookupResult.SuggestedNewProduct(
                barcode = cleaned,
                suggestedName = candidate.name,
                category = candidate.category,
                unit = candidate.unit,
                suggestedImageKey = candidate.suggestedImageKey,
                imageUrl = candidate.imageUrl,
                sourceLabel = candidate.sourceLabel
            )
        }

        // 4. Unknown barcode fallback ready for quick creation with auto-image matching
        return BarcodeLookupResult.SuggestedNewProduct(
            barcode = cleaned,
            suggestedName = "",
            category = ProductCategory.FRUTAS_VERDURAS,
            unit = SaleUnit.KG,
            suggestedImageKey = "cat_frutas",
            imageUrl = null,
            sourceLabel = "Código escaneado: $cleaned"
        )
    }

    suspend fun lookupExternalCatalogByBarcode(barcode: String): Result<ProductCatalogCandidate?> = coroutineScope {
        val cleaned = barcode.trim()
        if (cleaned.isEmpty()) return@coroutineScope Result.success(null)

        ProduceCatalogSuggester.findPluPreset(cleaned)?.let { preset ->
            val webImg = runCatching {
                webImageSearchService.searchImagesByQuery(preset.name).getOrNull()
                    ?.firstOrNull { !it.imageUrl.isNullOrBlank() }
                    ?.imageUrl
            }.getOrNull()
            return@coroutineScope Result.success(
                ProductCatalogCandidate(
                    name = preset.name,
                    barcode = cleaned,
                    category = preset.category,
                    unit = preset.unit,
                    suggestedImageKey = preset.imageKey,
                    imageUrl = webImg,
                    sourceLabel = "Catálogo PLU Verdulería"
                )
            )
        }

        val offDeferred = async {
            runCatching {
                val response = openFoodFactsApi.getProductByBarcode(cleaned)
                if (response.status == 1 && response.product != null) {
                    ProductCatalogMapper.mapToCandidate(
                        product = response.product,
                        fallbackBarcode = cleaned,
                        sourceLabel = "Detectado vía Open Food Facts"
                    )
                } else null
            }
        }
        val opfDeferred = async {
            runCatching {
                val response = openProductsFactsApi.getProductByBarcode(cleaned)
                if (response.status == 1 && response.product != null) {
                    ProductCatalogMapper.mapToCandidate(
                        product = response.product,
                        fallbackBarcode = cleaned,
                        sourceLabel = "Detectado vía Open Products Facts"
                    )
                } else null
            }
        }
        val webDeferred = async { webImageSearchService.lookupBarcodeMultiSource(cleaned) }

        val offRes = offDeferred.await()
        val opfRes = opfDeferred.await()
        val webRes = webDeferred.await()

        offRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        opfRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        webRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }

        val offCand = offRes.getOrNull()
        val opfCand = opfRes.getOrNull()
        val webCand = webRes.getOrNull()

        val bestCandidate = listOfNotNull(offCand, opfCand, webCand)
            .sortedByDescending { !it.imageUrl.isNullOrBlank() }
            .firstOrNull()

        if (bestCandidate != null) {
            if (bestCandidate.imageUrl.isNullOrBlank()) {
                val enrichedImg = webCand?.imageUrl?.takeIf { it.isNotBlank() }
                    ?: runCatching {
                        webImageSearchService.searchImagesByQuery(bestCandidate.name).getOrNull()
                            ?.firstOrNull { !it.imageUrl.isNullOrBlank() }
                            ?.imageUrl
                    }.getOrNull()
                return@coroutineScope Result.success(bestCandidate.copy(imageUrl = enrichedImg))
            }
            return@coroutineScope Result.success(bestCandidate)
        }

        if (offRes.isFailure && opfRes.isFailure && webRes.isFailure) {
            Result.failure(
                offRes.exceptionOrNull()
                    ?: opfRes.exceptionOrNull()
                    ?: webRes.exceptionOrNull()
                    ?: IllegalStateException("Error de conexión")
            )
        } else {
            Result.success(null)
        }
    }

    suspend fun searchCatalogByQuery(query: String): Result<List<ProductCatalogCandidate>> = coroutineScope {
        val cleaned = query.trim()
        if (cleaned.length < 2) return@coroutineScope Result.success(emptyList())

        val offDeferred = async {
            runCatching {
                openFoodFactsApi.searchProductsByQuery(cleaned).products.orEmpty().mapNotNull { item ->
                    ProductCatalogMapper.mapToCandidate(item, sourceLabel = "Open Food Facts")
                }
            }
        }
        val opfDeferred = async {
            runCatching {
                openProductsFactsApi.searchProductsByQuery(cleaned).products.orEmpty().mapNotNull { item ->
                    ProductCatalogMapper.mapToCandidate(item, sourceLabel = "Open Products Facts")
                }
            }
        }
        val webDeferred = async { webImageSearchService.searchImagesByQuery(cleaned) }

        val offRes = offDeferred.await()
        val opfRes = opfDeferred.await()
        val webRes = webDeferred.await()

        offRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        opfRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        webRes.exceptionOrNull()?.let { if (it is CancellationException) throw it }

        if (offRes.isFailure && opfRes.isFailure && webRes.isFailure) {
            return@coroutineScope Result.failure(
                offRes.exceptionOrNull()
                    ?: opfRes.exceptionOrNull()
                    ?: webRes.exceptionOrNull()
                    ?: IllegalStateException("Error de conexión")
            )
        }

        val combined = offRes.getOrDefault(emptyList()) +
            opfRes.getOrDefault(emptyList()) +
            webRes.getOrDefault(emptyList())

        val deduped = linkedMapOf<String, ProductCatalogCandidate>()
        combined.forEach { candidate ->
            val key = when {
                !candidate.imageUrl.isNullOrBlank() -> "img:${candidate.imageUrl}"
                candidate.barcode.isNotBlank() -> "bc:${candidate.barcode}"
                else -> "name:${candidate.name.lowercase(Locale.US)}"
            }
            val existing = deduped[key]
            if (existing == null || (existing.imageUrl.isNullOrBlank() && !candidate.imageUrl.isNullOrBlank())) {
                deduped[key] = candidate
            }
        }
        val sorted = deduped.values
            .sortedWith(
                compareByDescending<ProductCatalogCandidate> { !it.imageUrl.isNullOrBlank() }
                    .thenBy { candidate ->
                        when {
                            candidate.sourceLabel.contains("Google", ignoreCase = true) -> 0
                            candidate.sourceLabel.contains("Open Food", ignoreCase = true) -> 1
                            candidate.sourceLabel.contains("MercadoLibre", ignoreCase = true) -> 2
                            candidate.sourceLabel.contains("Bing", ignoreCase = true) -> 3
                            else -> 4
                        }
                    }
                    .thenBy { it.name.lowercase(Locale.US) }
            )
            .take(12)
        Result.success(sorted)
    }

    suspend fun saveProduct(
        existingId: String?,
        name: String,
        barcode: String,
        category: ProductCategory,
        customCategoryName: String? = null,
        description: String = "",
        unit: SaleUnit,
        salePrice: Double,
        costPrice: Double,
        stock: Double,
        minStock: Double,
        suggestedImageKey: String,
        imageUrl: String?,
        entryDateMillis: Long? = null,
        expirationDateMillis: Long? = null,
        supplierId: String? = null,
        supplierName: String? = null,
        presentations: List<ProductPresentation> = emptyList(),
        preferredId: String? = null
    ): Result<Unit> = try {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "El nombre del producto es obligatorio." }
        require(!salePrice.isNaN() && !salePrice.isInfinite() && salePrice >= 0.0) {
            "El precio de venta no puede ser negativo ni inválido."
        }
        require(!costPrice.isNaN() && !costPrice.isInfinite() && costPrice >= 0.0) {
            "El costo no puede ser negativo ni inválido."
        }
        require(!stock.isNaN() && !stock.isInfinite() && stock >= 0.0) {
            "El stock inicial no puede ser negativo ni inválido."
        }
        require(!minStock.isNaN() && !minStock.isInfinite() && minStock >= 0.0) {
            "El stock mínimo no puede ser negativo ni inválido."
        }

        val cleanBarcode = barcode.trim().take(64)
        val sanitizedPresentations = ProductPresentation.sanitize(presentations)
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: preferredId?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString()

        // Duplicate barcode validation across primary barcode & presentation barcodes
        val seenLocalCodes = mutableSetOf<String>()
        if (cleanBarcode.isNotEmpty()) {
            seenLocalCodes += cleanBarcode.lowercase(Locale.US)
        }
        sanitizedPresentations.forEach { pres ->
            val code = pres.barcode.trim()
            if (code.isNotEmpty()) {
                val key = code.lowercase(Locale.US)
                if (!seenLocalCodes.add(key)) {
                    throw IllegalArgumentException(
                        "El código de barras $code está repetido en las presentaciones de \"$cleanName\"."
                    )
                }
            }
        }
        if (seenLocalCodes.isNotEmpty()) {
            val allExisting = dao.getAllProducts()
            for (other in allExisting) {
                if (other.id == id) continue
                val otherPrimary = other.barcode.trim().lowercase(Locale.US)
                if (otherPrimary.isNotEmpty() && otherPrimary in seenLocalCodes) {
                    throw IllegalArgumentException(
                        "El código de barras ${other.barcode} ya está asignado a \"${other.name}\"."
                    )
                }
                val otherPres = ProductPresentation.decodeList(other.presentationsJson)
                val matchingPres = otherPres.firstOrNull {
                    it.barcode.isNotBlank() && it.barcode.trim().lowercase(Locale.US) in seenLocalCodes
                }
                if (matchingPres != null) {
                    throw IllegalArgumentException(
                        "El código de barras ${matchingPres.barcode} ya está asignado a \"${other.name}\" (${matchingPres.name})."
                    )
                }
            }
        }

        val previous = if (!existingId.isNullOrBlank()) dao.getProductById(existingId) else null
        val existingCreatedAt = previous?.createdAtMillis ?: now
        val resolvedEntryDate = entryDateMillis ?: previous?.entryDateMillis?.takeIf { it > 0L } ?: now
        val cleanImageKey = suggestedImageKey.ifBlank {
            ProduceCatalogSuggester.suggestImageKey(cleanName, category)
        }.take(40)

        val safeSalePrice = roundGuaranies(salePrice.coerceIn(0.0, 1_000_000_000.0))
        val safeCostPrice = roundGuaranies(costPrice.coerceIn(0.0, 1_000_000_000.0))
        val safeStock = stock.coerceIn(0.0, 1_000_000.0)
        val safeMinStock = minStock.coerceIn(0.0, 1_000_000.0)
        val presentationsJson = ProductPresentation.encodeList(sanitizedPresentations)

        val productEntity = ProductEntity(
            id = id,
            name = cleanName,
            barcode = cleanBarcode,
            category = category.name,
            unit = unit.name,
            salePrice = safeSalePrice,
            costPrice = safeCostPrice,
            stock = safeStock,
            minStock = safeMinStock,
            suggestedImageKey = cleanImageKey,
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
            expirationDateMillis = expirationDateMillis?.takeIf { it >= 0L },
            createdAtMillis = existingCreatedAt,
            updatedAtMillis = now,
            description = description.trim().take(240),
            entryDateMillis = resolvedEntryDate,
            supplierId = supplierId?.takeIf { it.isNotBlank() },
            supplierName = supplierName?.trim()?.takeIf { it.isNotBlank() }?.take(80),
            customCategoryName = customCategoryName?.trim()?.takeIf { it.isNotBlank() }?.take(40),
            presentationsJson = presentationsJson
        )
        dao.upsertProduct(productEntity)

        val auditAction = when {
            previous == null -> AuditAction.PRODUCT_CREATED
            previous.salePrice != safeSalePrice || previous.costPrice != safeCostPrice -> AuditAction.PRICE_CHANGED
            previous.stock != safeStock -> AuditAction.STOCK_ADJUSTED
            else -> AuditAction.PRODUCT_UPDATED
        }
        val auditDescription = when (auditAction) {
            AuditAction.PRODUCT_CREATED ->
                "Alta de \"$cleanName\" · Stock inicial: $safeStock ${unit.shortLabel} · Precio: ${formatMoneyPlain(safeSalePrice)}" +
                    if (sanitizedPresentations.isNotEmpty()) " · ${sanitizedPresentations.size} pres." else ""
            AuditAction.PRICE_CHANGED ->
                "\"$cleanName\" cambió precio (${formatMoneyPlain(previous!!.salePrice)} -> ${formatMoneyPlain(safeSalePrice)}) / costo (${formatMoneyPlain(previous.costPrice)} -> ${formatMoneyPlain(safeCostPrice)})"
            AuditAction.STOCK_ADJUSTED ->
                "\"$cleanName\" stock: ${previous!!.stock} -> $safeStock ${unit.shortLabel}"
            else -> "Actualización de datos de \"$cleanName\""
        }

        val auditEntity = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = auditAction.name,
            title = "${auditAction.label}: $cleanName".take(100),
            description = auditDescription.take(240),
            relatedId = id,
            createdAtMillis = now
        )
        dao.insertAuditLog(auditEntity)
        cloudSync?.pushProductSave(productEntity, isNew = previous == null, auditLog = auditEntity)

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun duplicateProduct(product: Product): Result<Unit> = try {
        val now = System.currentTimeMillis()
        val copyId = UUID.randomUUID().toString()
        val copyName = "${product.name} (Copia)".take(80)
        val copiedPresentationsJson = ProductPresentation.encodeList(
            product.presentations.map { it.copy(barcode = "") }
        )
        val copyEntity = ProductEntity(
            id = copyId,
            name = copyName,
            barcode = "", // Blank so it never collides with unique barcode rule
            category = product.category,
            unit = product.unit,
            salePrice = roundGuaranies(product.salePrice),
            costPrice = roundGuaranies(product.costPrice),
            stock = product.stock,
            minStock = product.minStock,
            suggestedImageKey = product.suggestedImageKey,
            imageUrl = product.imageUrl,
            expirationDateMillis = product.expirationDateMillis,
            createdAtMillis = now,
            updatedAtMillis = now,
            description = product.description,
            entryDateMillis = now,
            supplierId = product.supplierId,
            supplierName = product.supplierName,
            customCategoryName = product.customCategoryName,
            presentationsJson = copiedPresentationsJson
        )
        dao.upsertProduct(copyEntity)
        val auditEntity = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.PRODUCT_DUPLICATED.name,
            title = "Producto duplicado: $copyName".take(100),
            description = "Duplicado desde \"${product.name}\"".take(240),
            relatedId = copyId,
            createdAtMillis = now
        )
        dao.insertAuditLog(auditEntity)
        cloudSync?.pushProductSave(copyEntity, isNew = true, auditLog = auditEntity)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = try {
        require(productId.isNotBlank()) { "ID de producto inválido." }
        val existing = dao.getProductById(productId)
        dao.deleteProductById(productId)
        val now = System.currentTimeMillis()
        val auditEntity = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.PRODUCT_DELETED.name,
            title = "Producto eliminado: ${existing?.name ?: productId}".take(100),
            description = "Se eliminó del inventario.".take(240),
            relatedId = productId,
            createdAtMillis = now
        )
        dao.insertAuditLog(auditEntity)
        cloudSync?.pushProductDelete(productId, auditEntity)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getTransactionByOperationId(operationId: String): StoreTransaction? {
        val clean = operationId.trim().take(128)
        if (clean.isEmpty()) return null
        return dao.getTransactionByOperationId(clean)?.toDomain()
    }

    suspend fun recordSale(
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        customer: Customer?,
        discountAmount: Double = 0.0,
        settings: StoreSettings = StoreSettings(),
        operationId: String = UUID.randomUUID().toString(),
        cashReceived: Double = 0.0
    ): Result<String> {
        return try {
        require(cartItems.isNotEmpty()) { "El carrito está vacío." }
        val cleanOpId = operationId.trim().take(128)
        if (cleanOpId.isNotEmpty()) {
            val existingTx = dao.getTransactionByOperationId(cleanOpId)
            if (existingTx != null) {
                val existingDomain = existingTx.toDomain()
                val existingItems = existingDomain.parsedItems()
                val rawSub = roundGuaranies(existingItems.sumOf { it.subtotal }.coerceAtLeast(existingTx.totalAmount + existingTx.discountAmount))
                return Result.success(
                    buildReceiptText(
                        settings = settings,
                        transactionId = existingTx.id,
                        createdAtMillis = existingTx.createdAtMillis,
                        lineItems = existingItems,
                        rawSubtotal = rawSub,
                        discountAmount = existingTx.discountAmount,
                        totalAmount = existingTx.totalAmount,
                        paymentMethod = existingDomain.paymentMethodEnum,
                        customerName = existingTx.customerName,
                        isReturned = existingTx.isReturned,
                        cashReceived = existingTx.cashReceived
                    )
                )
            }
        }

        val rawSubtotal = roundGuaranies(cartItems.sumOf { it.subtotal }.coerceAtMost(1_000_000_000.0))
        val safeDiscount = roundGuaranies(discountAmount).coerceIn(0.0, max(0.0, rawSubtotal - 1.0))
        val totalAmount = roundGuaranies((rawSubtotal - safeDiscount).coerceAtLeast(0.0))
        val totalCost = roundGuaranies(cartItems.sumOf { it.costSubtotal }.coerceAtLeast(0.0))
        require(totalAmount > 0.0) { "El total debe ser mayor a cero." }
        if (paymentMethod == PaymentMethod.CREDIT) {
            require(customer != null) { "Selecciona un cliente para registrar el fiado." }
        }

        // Aggregate required base stock per product across all presentations in cart
        val baseUnitsByProduct = mutableMapOf<String, Double>()
        cartItems.forEach { item ->
            if (item.product.id.isNotBlank()) {
                baseUnitsByProduct[item.product.id] =
                    (baseUnitsByProduct[item.product.id] ?: 0.0) + item.baseUnitsToDeduct
            }
        }

        val stockDeltas = mutableListOf<Pair<String, Double>>()
        val stockUpdates = mutableListOf<Pair<String, Double>>()
        for ((productId, totalDeduct) in baseUnitsByProduct) {
            val fresh = dao.getProductById(productId)
            val currentStock = fresh?.stock ?: cartItems.first { it.product.id == productId }.product.stock
            val prodName = fresh?.name ?: cartItems.first { it.product.id == productId }.product.name
            if (currentStock + 0.0001 < totalDeduct) {
                throw IllegalArgumentException(
                    "Stock insuficiente para $prodName: disponible $currentStock, solicitado $totalDeduct."
                )
            }
            val nextStock = max(0.0, kotlin.math.round((currentStock - totalDeduct) * 100.0) / 100.0)
            stockDeltas.add(productId to totalDeduct)
            stockUpdates.add(productId to nextStock)
        }

        val now = System.currentTimeMillis()
        val lineItems = cartItems.map { item ->
            SaleLineItem(
                productId = item.product.id,
                productName = item.product.name,
                unit = item.product.unit,
                quantity = item.quantity,
                unitSalePrice = item.effectiveUnitSalePrice,
                unitCostPrice = item.effectiveUnitCostPrice,
                presentationId = item.presentationId,
                presentationName = item.presentationName,
                unitsEquivalent = item.unitsEquivalent,
                baseUnitsDeducted = item.baseUnitsToDeduct
            )
        }
        val itemsJson = SaleLineItem.encodeList(lineItems)

        val summaryItems = cartItems.joinToString(", ") { item ->
            val qtyStr = if (item.presentationName == null && item.product.unitEnum.isDecimalPreferred) {
                String.format(Locale.US, "%.2f %s", item.quantity, item.product.unitEnum.shortLabel)
            } else {
                "${item.quantity.toInt()}x"
            }
            val presLabel = item.presentationName?.let { " ($it)" } ?: ""
            "$qtyStr ${item.product.name}$presLabel"
        }.take(200)

        val safeCashReceived = if (paymentMethod == PaymentMethod.CASH) {
            roundGuaranies(cashReceived.coerceAtLeast(0.0))
        } else 0.0

        val txId = UUID.randomUUID().toString()
        val txEntity = TransactionEntity(
            id = txId,
            type = TransactionType.SALE.name,
            totalAmount = totalAmount,
            discountAmount = safeDiscount,
            costTotal = totalCost,
            paymentMethod = paymentMethod.name,
            description = summaryItems,
            itemsJson = itemsJson,
            itemCount = cartItems.size.toLong(),
            customerId = customer?.id?.takeIf { it.isNotBlank() },
            customerName = customer?.name?.takeIf { it.isNotBlank() },
            createdAtMillis = now,
            updatedAtMillis = now,
            operationId = cleanOpId,
            cashReceived = safeCashReceived
        )

        val debtUpdate = if (paymentMethod == PaymentMethod.CREDIT && customer != null && customer.id.isNotBlank()) {
            val freshCustDebt = dao.getCustomerById(customer.id)?.totalDebt ?: customer.totalDebt
            customer.id to roundGuaranies(freshCustDebt + totalAmount)
        } else {
            null
        }

        val profit = totalAmount - totalCost
        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.SALE_COMPLETED.name,
            title = "Venta ${paymentMethod.label}: ${formatMoneyPlain(totalAmount)}",
            description = "$summaryItems · Ganancia bruta est.: ${formatMoneyPlain(profit)}".take(240),
            relatedId = txId,
            createdAtMillis = now
        )

        dao.recordSaleAtomic(
            transaction = txEntity,
            stockUpdates = stockUpdates,
            customerDebtUpdate = debtUpdate,
            auditLog = auditLog,
            nowMillis = now
        )

        cloudSync?.pushSaleAtomic(
            transaction = txEntity,
            stockDeltas = stockDeltas,
            creditCustomerId = if (paymentMethod == PaymentMethod.CREDIT) customer?.id else null,
            creditDelta = if (paymentMethod == PaymentMethod.CREDIT) totalAmount else 0.0,
            auditLog = auditLog,
            nowMillis = now
        )

        val receiptText = buildReceiptText(
            settings = settings,
            transactionId = txId,
            createdAtMillis = now,
            lineItems = lineItems,
            rawSubtotal = rawSubtotal,
            discountAmount = safeDiscount,
            totalAmount = totalAmount,
            paymentMethod = paymentMethod,
            customerName = customer?.name,
            isReturned = false,
            cashReceived = safeCashReceived
        )
        Result.success(receiptText)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
    }

    suspend fun returnSale(transaction: StoreTransaction): Result<Unit> = try {
        val freshTx = dao.getTransactionById(transaction.id)?.toDomain() ?: transaction
        require(freshTx.typeEnum == TransactionType.SALE) { "Solo se pueden devolver ventas." }
        require(!freshTx.isReturned) { "Esta venta ya fue anulada/devuelta." }

        val now = System.currentTimeMillis()
        val items = freshTx.parsedItems()
        val restoreByProduct = mutableMapOf<String, Double>()
        for (item in items) {
            if (item.productId.isNotBlank()) {
                val baseToRestore = item.baseUnitsDeducted.takeIf { it > 0.0 }
                    ?: (item.quantity * item.unitsEquivalent.coerceAtLeast(1.0))
                restoreByProduct[item.productId] = (restoreByProduct[item.productId] ?: 0.0) + baseToRestore
            }
        }
        val stockRestores = mutableListOf<Pair<String, Double>>()
        val stockRestoreDeltas = mutableListOf<Pair<String, Double>>()
        for ((productId, qtyToRestore) in restoreByProduct) {
            val product = dao.getProductById(productId)
            if (product != null) {
                val restored = kotlin.math.round((product.stock + qtyToRestore) * 100.0) / 100.0
                stockRestores.add(product.id to restored)
                stockRestoreDeltas.add(product.id to qtyToRestore)
            }
        }

        val customerDebtReduction = if (
            freshTx.paymentMethodEnum == PaymentMethod.CREDIT &&
            !freshTx.customerId.isNullOrBlank()
        ) {
            val cust = dao.getCustomerById(freshTx.customerId)
            if (cust != null) {
                cust.id to max(0.0, roundGuaranies(cust.totalDebt - freshTx.totalAmount))
            } else {
                null
            }
        } else {
            null
        }

        val returnTxId = UUID.randomUUID().toString()
        val returnTx = TransactionEntity(
            id = returnTxId,
            type = TransactionType.RETURN.name,
            totalAmount = roundGuaranies(freshTx.totalAmount),
            discountAmount = roundGuaranies(freshTx.discountAmount),
            costTotal = roundGuaranies(freshTx.costTotal),
            paymentMethod = freshTx.paymentMethod,
            description = "Anulación/Devolución: ${freshTx.description}".take(200),
            itemsJson = freshTx.itemsJson,
            itemCount = freshTx.itemCount,
            customerId = freshTx.customerId,
            customerName = freshTx.customerName,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.SALE_RETURNED.name,
            title = "Venta anulada/devuelta: ${formatMoneyPlain(freshTx.totalAmount)}",
            description = "Stock reintegrado · ${freshTx.description}".take(240),
            relatedId = freshTx.id,
            createdAtMillis = now
        )

        dao.recordReturnAtomic(
            originalSaleId = freshTx.id,
            returnTransaction = returnTx,
            stockRestores = stockRestores,
            customerDebtReduction = customerDebtReduction,
            auditLog = auditLog,
            nowMillis = now
        )
        cloudSync?.pushReturnAtomic(
            originalSaleId = freshTx.id,
            returnTransaction = returnTx,
            stockRestores = stockRestoreDeltas,
            creditCustomerId = if (customerDebtReduction != null) freshTx.customerId else null,
            creditReduction = if (customerDebtReduction != null) freshTx.totalAmount else 0.0,
            auditLog = auditLog,
            nowMillis = now
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recordExpense(
        amount: Double,
        description: String,
        paymentMethod: PaymentMethod
    ): Result<Unit> = try {
        val cleanDesc = description.trim().take(200)
        require(cleanDesc.isNotEmpty()) { "Describe el gasto." }
        val now = System.currentTimeMillis()
        val safeAmount = roundGuaranies(amount).coerceIn(1.0, 1_000_000_000.0)
        val txId = UUID.randomUUID().toString()
        val txEntity = TransactionEntity(
            id = txId,
            type = TransactionType.EXPENSE.name,
            totalAmount = safeAmount,
            paymentMethod = paymentMethod.name,
            description = cleanDesc,
            itemCount = 0L,
            customerId = null,
            customerName = null,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.insertTransaction(txEntity)
        val auditEntity = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.EXPENSE_RECORDED.name,
            title = "Gasto: ${formatMoneyPlain(safeAmount)}",
            description = "$cleanDesc (${paymentMethod.label})".take(240),
            relatedId = txId,
            createdAtMillis = now
        )
        dao.insertAuditLog(auditEntity)
        cloudSync?.pushExpense(txEntity, auditEntity)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> = try {
        require(transactionId.isNotBlank()) { "ID de movimiento inválido." }
        dao.deleteTransactionById(transactionId)
        cloudSync?.pushTransactionDelete(transactionId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveCustomer(
        existingId: String?,
        name: String,
        phone: String,
        documentId: String = "",
        initialDebt: Double = 0.0
    ): Result<Customer> = try {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "El nombre del cliente es obligatorio." }
        val cleanPhone = phone.trim().take(30)
        val cleanDoc = documentId.trim().take(30)
        val safeDebt = roundGuaranies(initialDebt.coerceIn(0.0, 1_000_000_000.0))
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val existingRow = if (!existingId.isNullOrBlank()) dao.getCustomerById(existingId) else null
        val existingCreatedAt = existingRow?.createdAtMillis ?: now

        val entity = CustomerEntity(
            id = id,
            name = cleanName,
            phone = cleanPhone,
            documentId = cleanDoc,
            totalDebt = safeDebt,
            createdAtMillis = existingCreatedAt,
            updatedAtMillis = now
        )
        dao.upsertCustomer(entity)
        cloudSync?.pushCustomerSave(entity, isNew = existingRow == null)
        Result.success(entity.toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recordDebtPayment(
        customer: Customer,
        paymentAmount: Double,
        paymentMethod: PaymentMethod
    ): Result<Unit> = try {
        require(customer.id.isNotBlank()) { "Cliente inválido." }
        val safePay = roundGuaranies(paymentAmount).coerceIn(1.0, max(1.0, roundGuaranies(customer.totalDebt)))
        val remaining = max(0.0, roundGuaranies(customer.totalDebt - safePay))
        val now = System.currentTimeMillis()

        val txId = UUID.randomUUID().toString()
        val txEntity = TransactionEntity(
            id = txId,
            type = TransactionType.DEBT_PAYMENT.name,
            totalAmount = safePay,
            paymentMethod = paymentMethod.name,
            description = "Abono fiado de ${customer.name}".take(200),
            itemCount = 0L,
            customerId = customer.id,
            customerName = customer.name,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.DEBT_PAYMENT.name,
            title = "Abono de ${customer.name}: ${formatMoneyPlain(safePay)}",
            description = "Saldo restante: ${formatMoneyPlain(remaining)}".take(240),
            relatedId = customer.id,
            createdAtMillis = now
        )

        dao.recordDebtPaymentAtomic(
            transaction = txEntity,
            customerId = customer.id,
            remainingDebt = remaining,
            auditLog = auditLog,
            nowMillis = now
        )
        cloudSync?.pushDebtPaymentAtomic(
            transaction = txEntity,
            customerId = customer.id,
            paidAmount = safePay,
            auditLog = auditLog,
            nowMillis = now
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> = try {
        require(customerId.isNotBlank()) { "Cliente inválido." }
        dao.deleteCustomerById(customerId)
        cloudSync?.pushCustomerDelete(customerId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Suppliers & Stock Purchases
    suspend fun saveSupplier(
        existingId: String?,
        name: String,
        phone: String,
        address: String,
        suppliedProductsNote: String,
        initialDebt: Double = 0.0
    ): Result<Supplier> = try {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "El nombre del proveedor es obligatorio." }
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val prev = if (!existingId.isNullOrBlank()) dao.getSupplierById(existingId) else null
        val entity = SupplierEntity(
            id = id,
            name = cleanName,
            phone = phone.trim().take(30),
            address = address.trim().take(120),
            suppliedProductsNote = suppliedProductsNote.trim().take(160),
            totalDebt = roundGuaranies(if (prev != null) prev.totalDebt else initialDebt).coerceIn(0.0, 1_000_000_000.0),
            createdAtMillis = prev?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        dao.upsertSupplier(entity)
        cloudSync?.pushSupplierSave(entity, isNew = prev == null)
        Result.success(entity.toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recordStockPurchase(
        product: Product,
        addedQuantity: Double,
        unitCost: Double,
        supplier: Supplier?,
        onCredit: Boolean,
        paymentMethod: PaymentMethod
    ): Result<Unit> = try {
        require(addedQuantity > 0.0) { "La cantidad ingresada debe ser mayor a cero." }
        require(unitCost >= 0.0) { "El costo unitario no puede ser negativo." }
        val now = System.currentTimeMillis()
        val safeUnitCost = roundGuaranies(unitCost)
        val totalCost = roundGuaranies(addedQuantity * safeUnitCost).coerceAtMost(1_000_000_000.0)
        val newStock = product.stock + addedQuantity
        val newCost = if (safeUnitCost > 0.0) safeUnitCost else roundGuaranies(product.costPrice)
        val resolvedMethod = if (onCredit) PaymentMethod.CREDIT else paymentMethod
        val supplierNewDebt = if (onCredit && supplier != null) {
            roundGuaranies(supplier.totalDebt + totalCost)
        } else {
            null
        }

        val txId = UUID.randomUUID().toString()
        val purchaseTx = TransactionEntity(
            id = txId,
            type = TransactionType.PURCHASE.name,
            totalAmount = totalCost,
            costTotal = totalCost,
            paymentMethod = resolvedMethod.name,
            description = "Ingreso +$addedQuantity ${product.unitEnum.shortLabel} de ${product.name}" +
                (supplier?.let { " (${it.name})" } ?: ""),
            itemCount = 1L,
            customerId = null,
            customerName = null,
            supplierId = supplier?.id,
            supplierName = supplier?.name,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.STOCK_ENTRY.name,
            title = "Entrada mercadería: ${product.name}",
            description = "+$addedQuantity ${product.unitEnum.shortLabel} · Costo: ${formatMoneyPlain(safeUnitCost)} · Stock total: $newStock".take(240),
            relatedId = product.id,
            createdAtMillis = now
        )

        dao.recordPurchaseStockEntryAtomic(
            purchaseTransaction = purchaseTx,
            productId = product.id,
            newStock = newStock,
            newCostPrice = newCost,
            entryDateMillis = now,
            supplierId = supplier?.id ?: product.supplierId,
            supplierName = supplier?.name ?: product.supplierName,
            supplierNewDebt = supplierNewDebt,
            auditLog = auditLog,
            nowMillis = now
        )
        cloudSync?.pushPurchaseStockEntryAtomic(
            purchaseTransaction = purchaseTx,
            productId = product.id,
            addedQuantity = addedQuantity,
            newCostPrice = newCost,
            entryDateMillis = now,
            supplierId = supplier?.id ?: product.supplierId,
            supplierName = supplier?.name ?: product.supplierName,
            supplierDebtDelta = if (onCredit && supplier != null) totalCost else null,
            auditLog = auditLog,
            nowMillis = now
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recordSupplierPayment(
        supplier: Supplier,
        amount: Double,
        paymentMethod: PaymentMethod
    ): Result<Unit> = try {
        require(supplier.id.isNotBlank()) { "Proveedor inválido." }
        val safePay = roundGuaranies(amount).coerceIn(1.0, max(1.0, roundGuaranies(supplier.totalDebt)))
        val remaining = max(0.0, roundGuaranies(supplier.totalDebt - safePay))
        val now = System.currentTimeMillis()
        val txId = UUID.randomUUID().toString()
        val txEntity = TransactionEntity(
            id = txId,
            type = TransactionType.SUPPLIER_PAYMENT.name,
            totalAmount = safePay,
            paymentMethod = paymentMethod.name,
            description = "Pago a proveedor: ${supplier.name}".take(200),
            itemCount = 0L,
            customerId = null,
            customerName = null,
            supplierId = supplier.id,
            supplierName = supplier.name,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.SUPPLIER_PAYMENT.name,
            title = "Pago a ${supplier.name}: ${formatMoneyPlain(safePay)}",
            description = "Saldo proveedor restante: ${formatMoneyPlain(remaining)}".take(240),
            relatedId = supplier.id,
            createdAtMillis = now
        )
        dao.recordSupplierPaymentAtomic(
            transaction = txEntity,
            supplierId = supplier.id,
            remainingDebt = remaining,
            auditLog = auditLog,
            nowMillis = now
        )
        cloudSync?.pushSupplierPaymentAtomic(
            transaction = txEntity,
            supplierId = supplier.id,
            paidAmount = safePay,
            auditLog = auditLog,
            nowMillis = now
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteSupplier(supplierId: String): Result<Unit> = try {
        dao.deleteSupplierById(supplierId)
        cloudSync?.pushSupplierDelete(supplierId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Custom Categories & Custom Quick Templates
    suspend fun saveCustomCategory(name: String, iconKey: String): Result<CustomCategory> = try {
        val cleanName = name.trim().take(40)
        require(cleanName.isNotEmpty()) { "El nombre de la categoría es obligatorio." }
        val now = System.currentTimeMillis()
        val entity = CustomCategoryEntity(
            id = "cat_${UUID.randomUUID()}",
            name = cleanName,
            iconKey = iconKey.ifBlank { "otros" },
            createdAtMillis = now
        )
        dao.upsertCustomCategory(entity)
        cloudSync?.pushCustomCategory(entity)
        Result.success(entity.toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCustomCategory(categoryId: String): Result<Unit> = try {
        dao.deleteCustomCategoryById(categoryId)
        cloudSync?.pushCustomCategoryDelete(categoryId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveCustomQuickTemplate(
        name: String,
        category: ProductCategory,
        unit: SaleUnit,
        suggestedImageKey: String,
        defaultSalePrice: Double,
        defaultCostPrice: Double,
        defaultStock: Double,
        defaultMinStock: Double,
        presentations: List<ProductPresentation> = emptyList()
    ): Result<CustomQuickTemplate> = try {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "El nombre de la plantilla es obligatorio." }
        val now = System.currentTimeMillis()
        val entity = CustomQuickTemplateEntity(
            id = "tpl_${UUID.randomUUID()}",
            name = cleanName,
            category = category.name,
            unit = unit.name,
            suggestedImageKey = suggestedImageKey.ifBlank { ProduceCatalogSuggester.defaultKeyForCategory(category) },
            defaultSalePrice = roundGuaranies(defaultSalePrice.coerceAtLeast(0.0)),
            defaultCostPrice = roundGuaranies(defaultCostPrice.coerceAtLeast(0.0)),
            defaultStock = defaultStock.coerceAtLeast(0.0),
            defaultMinStock = defaultMinStock.coerceAtLeast(0.0),
            createdAtMillis = now,
            presentationsJson = ProductPresentation.encodeList(presentations)
        )
        dao.upsertCustomQuickTemplate(entity)
        cloudSync?.pushCustomTemplate(entity)
        Result.success(entity.toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCustomQuickTemplate(templateId: String): Result<Unit> = try {
        dao.deleteCustomQuickTemplateById(templateId)
        cloudSync?.pushCustomTemplateDelete(templateId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun applyExplicitCurrencyFactor(factor: Double): Result<Int> = try {
        require(factor > 0.0) { "El factor de conversión debe ser mayor a cero." }
        val now = System.currentTimeMillis()

        fun needsConversion(v: Double): Boolean {
            if (v <= 0.0) return false
            val hasFraction = abs(v - kotlin.math.round(v)) > 0.001
            return hasFraction || v < 100.0
        }

        val updatedProducts = dao.getAllProducts().mapNotNull { p ->
            val convSale = if (needsConversion(p.salePrice)) roundGuaranies(p.salePrice * factor) else p.salePrice
            val convCost = if (needsConversion(p.costPrice)) roundGuaranies(p.costPrice * factor) else p.costPrice
            if (convSale != p.salePrice || convCost != p.costPrice) {
                p.copy(salePrice = convSale, costPrice = convCost, updatedAtMillis = now)
            } else null
        }

        val updatedCustomers = dao.getAllCustomers().mapNotNull { c ->
            if (needsConversion(c.totalDebt)) {
                c.copy(totalDebt = roundGuaranies(c.totalDebt * factor), updatedAtMillis = now)
            } else null
        }

        val updatedSuppliers = dao.getAllSuppliers().mapNotNull { s ->
            if (needsConversion(s.totalDebt)) {
                s.copy(totalDebt = roundGuaranies(s.totalDebt * factor), updatedAtMillis = now)
            } else null
        }

        val updatedTransactions = dao.getAllTransactions().mapNotNull { tx ->
            if (needsConversion(tx.totalAmount) || needsConversion(tx.costTotal) || needsConversion(tx.discountAmount)) {
                tx.copy(
                    totalAmount = roundGuaranies(tx.totalAmount * factor),
                    costTotal = roundGuaranies(tx.costTotal * factor),
                    discountAmount = roundGuaranies(tx.discountAmount * factor),
                    updatedAtMillis = now
                )
            } else null
        }

        val updatedTemplates = dao.getAllCustomQuickTemplates().mapNotNull { tpl ->
            val s = if (needsConversion(tpl.defaultSalePrice)) roundGuaranies(tpl.defaultSalePrice * factor) else tpl.defaultSalePrice
            val c = if (needsConversion(tpl.defaultCostPrice)) roundGuaranies(tpl.defaultCostPrice * factor) else tpl.defaultCostPrice
            if (s != tpl.defaultSalePrice || c != tpl.defaultCostPrice) {
                tpl.copy(defaultSalePrice = s, defaultCostPrice = c)
            } else null
        }

        val auditLog = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = AuditAction.PRICE_CHANGED.name,
            title = "Revisión explícita a Guaraníes (×${factor.toLong()})",
            description = "Actualizados ${updatedProducts.size} prod., ${updatedCustomers.size} clientes, ${updatedSuppliers.size} prov.",
            relatedId = null,
            createdAtMillis = now
        )

        dao.applyExplicitCurrencyMultiplierAtomic(
            products = updatedProducts,
            transactions = updatedTransactions,
            customers = updatedCustomers,
            suppliers = updatedSuppliers,
            customTemplates = updatedTemplates,
            auditLog = auditLog
        )

        cloudSync?.pushFullEntitiesBatch(
            products = updatedProducts,
            transactions = emptyList(),
            customers = updatedCustomers,
            suppliers = updatedSuppliers,
            customCategories = emptyList(),
            customTemplates = emptyList(),
            auditLogs = listOf(auditLog)
        )

        val totalAffected = updatedProducts.size + updatedCustomers.size + updatedSuppliers.size +
            updatedTransactions.size + updatedTemplates.size
        Result.success(totalAffected)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun exportBackupJson(): Result<String> = try {
        val payload = StoreBackupPayload(
            products = dao.getAllProducts(),
            transactions = dao.getAllTransactions(),
            customers = dao.getAllCustomers(),
            suppliers = dao.getAllSuppliers(),
            customCategories = dao.getAllCustomCategories(),
            customTemplates = dao.getAllCustomQuickTemplates()
        )
        Result.success(BackupJsonHelper.encode(payload))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun importBackupJson(jsonString: String): Result<Int> = try {
        val payload = BackupJsonHelper.decode(jsonString)
        dao.restoreBackupAtomic(
            products = payload.products,
            transactions = payload.transactions,
            customers = payload.customers,
            suppliers = payload.suppliers,
            customCategories = payload.customCategories,
            customTemplates = payload.customTemplates
        )
        cloudSync?.pushFullEntitiesBatch(
            products = payload.products,
            transactions = payload.transactions,
            customers = payload.customers,
            suppliers = payload.suppliers,
            customCategories = payload.customCategories,
            customTemplates = payload.customTemplates
        )
        Result.success(payload.totalRecords)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        fun buildReceiptText(
            settings: StoreSettings,
            transactionId: String,
            createdAtMillis: Long,
            lineItems: List<SaleLineItem>,
            rawSubtotal: Double,
            discountAmount: Double,
            totalAmount: Double,
            paymentMethod: PaymentMethod,
            customerName: String?,
            isReturned: Boolean = false,
            cashReceived: Double = 0.0,
            paperWidth: TicketPaperWidth = settings.ticketPaperWidth
        ): String = buildString {
            val lineLen = paperWidth.lineWidthChars
            val eqSep = "=".repeat(lineLen)
            val dashSep = "-".repeat(lineLen)

            fun centerLine(text: String): String {
                val trimmed = text.trim()
                if (trimmed.length >= lineLen) return trimmed
                val pad = (lineLen - trimmed.length) / 2
                return " ".repeat(pad) + trimmed
            }

            fun keyValueLine(left: String, right: String): String {
                val spaces = (lineLen - left.length - right.length).coerceAtLeast(1)
                return left + " ".repeat(spaces) + right
            }

            appendLine(eqSep)
            appendLine(centerLine(settings.storeName.uppercase(Locale.getDefault())))
            if (settings.storeSubtitle.isNotBlank()) {
                appendLine(centerLine(settings.storeSubtitle))
            }
            if (settings.storeRuc.isNotBlank()) {
                appendLine(centerLine("RUC: ${settings.storeRuc}"))
            }
            if (settings.storeAddress.isNotBlank()) {
                appendLine(centerLine(settings.storeAddress))
            }
            if (settings.storePhone.isNotBlank()) {
                appendLine(centerLine("Tel: ${settings.storePhone}"))
            }
            if (isReturned) {
                appendLine(dashSep)
                appendLine(centerLine("*** VENTA ANULADA ***"))
            }
            appendLine(dashSep)
            appendLine("Ticket: #${transactionId.take(8).uppercase(Locale.US)}")
            appendLine("Fecha: ${formatLocalDate(createdAtMillis)} ${java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(createdAtMillis))}")
            appendLine("Pago: ${paymentMethod.label}")
            if (!customerName.isNullOrBlank()) {
                appendLine("Cliente: $customerName")
            }
            appendLine(dashSep)
            val headerRow = if (paperWidth == TicketPaperWidth.MM_80) {
                keyValueLine("PRODUCTO / CANT x PRECIO", "TOTAL")
            } else {
                keyValueLine("PRODUCTO  CANT x PRECIO", "TOTAL")
            }
            appendLine(headerRow)
            appendLine(dashSep)
            lineItems.forEach { item ->
                val unitEnum = SaleUnit.fromRaw(item.unit)
                val qtyStr = if (item.presentationName == null && unitEnum.isDecimalPreferred) {
                    String.format(Locale.US, "%.2f %s", item.quantity, unitEnum.shortLabel)
                } else {
                    "${item.quantity.toInt()}"
                }
                val presSuffix = item.presentationName?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                appendLine("${item.productName}$presSuffix")
                appendLine(keyValueLine("$qtyStr x ${formatMoneyPlain(item.unitSalePrice)}", formatMoneyPlain(item.subtotal)))
            }
            appendLine(dashSep)
            appendLine(keyValueLine("Subtotal:", formatMoneyPlain(rawSubtotal)))
            if (discountAmount > 0.0) {
                val pct = if (rawSubtotal > 0.0) ((discountAmount / rawSubtotal) * 100.0).roundToInt() else 0
                val discLabel = if (pct > 0) "Descuento ($pct%):" else "Descuento:"
                appendLine(keyValueLine(discLabel, "-${formatMoneyPlain(discountAmount)}"))
            }
            appendLine(dashSep)
            appendLine(keyValueLine("TOTAL:", formatMoneyPlain(totalAmount)))
            if (cashReceived > 0.0) {
                val change = roundGuaranies((cashReceived - totalAmount).coerceAtLeast(0.0))
                appendLine(keyValueLine("Recibido:", formatMoneyPlain(cashReceived)))
                appendLine(keyValueLine("Vuelto:", formatMoneyPlain(change)))
            }
            appendLine(dashSep)
            val footer = settings.receiptFooterNote.ifBlank { "¡Gracias por su preferencia!" }
            appendLine(centerLine(footer))
            appendLine(centerLine("COMPROBANTE INTERNO DE VENTA"))
            appendLine(eqSep)
        }

        private fun formatMoneyPlain(amount: Double): String =
            formatGuaranies(amount)
    }
}

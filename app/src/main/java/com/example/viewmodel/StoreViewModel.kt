package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppUpdateInfo
import com.example.data.CloudSyncManager
import com.example.data.ConnectedDevice
import com.example.data.MercadoVerdeRepository
import com.example.data.ProductCatalogCandidate
import com.example.data.StoreSettingsManager
import com.example.data.SyncStatus
import com.example.model.AppearanceSettings
import com.example.model.AuditLogEntry
import com.example.model.BalancePeriod
import com.example.model.BarcodeLookupResult
import com.example.model.CartItem
import com.example.model.CustomCategory
import com.example.model.CustomQuickTemplate
import com.example.model.CustomThemeConfig
import com.example.model.Customer
import com.example.model.LegacyCurrencyCandidate
import com.example.model.PaymentMethod
import com.example.model.PresetThemeId
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import com.example.model.SmartAlert
import com.example.model.SmartAlertType
import com.example.model.StoreSettings
import com.example.model.StoreTransaction
import com.example.model.Supplier
import com.example.model.TicketPaperWidth
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.detectLegacyCurrencyCandidates
import com.example.model.formatExpirationDate
import com.example.model.roundGuaranies
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

data class BalanceSummary(
    val totalSales: Double = 0.0,
    val totalCogs: Double = 0.0,
    val totalDiscounts: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalDebtPayments: Double = 0.0,
    val totalSupplierPayments: Double = 0.0,
    val totalReturns: Double = 0.0
) {
    val grossProfit: Double get() = totalSales - totalCogs
    val netProfit: Double get() = grossProfit - totalExpenses
}

data class ChartBucket(
    val label: String,
    val revenue: Double,
    val profit: Double,
    val expenses: Double
)

data class DashboardMetrics(
    val todaySales: Double = 0.0,
    val todayProfit: Double = 0.0,
    val monthSales: Double = 0.0,
    val monthProfit: Double = 0.0,
    val totalProducts: Int = 0,
    val outOfStockCount: Int = 0,
    val lowStockCount: Int = 0,
    val expiredCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val pendingCustomerDebt: Double = 0.0,
    val pendingSupplierDebt: Double = 0.0,
    val recentSales: List<StoreTransaction> = emptyList(),
    val last7DaysChart: List<ChartBucket> = emptyList()
)

class StoreViewModel(
    private val repository: MercadoVerdeRepository,
    private val settingsManager: StoreSettingsManager? = null,
    private val cloudSync: CloudSyncManager? = null
) : ViewModel() {

    val settingsState: StateFlow<StoreSettings> = (settingsManager?.settingsFlow ?: MutableStateFlow(StoreSettings()))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StoreSettings()
        )

    val syncStatus: StateFlow<SyncStatus> =
        cloudSync?.syncStatus ?: MutableStateFlow(SyncStatus.OFFLINE).asStateFlow()

    val connectedDevices: StateFlow<List<ConnectedDevice>> =
        cloudSync?.connectedDevices ?: MutableStateFlow<List<ConnectedDevice>>(emptyList()).asStateFlow()

    val isDeviceUnlinked: StateFlow<Boolean> =
        cloudSync?.isDeviceUnlinked ?: MutableStateFlow(false).asStateFlow()

    val appUpdateInfo: StateFlow<AppUpdateInfo?> =
        cloudSync?.appUpdateInfo ?: MutableStateFlow<AppUpdateInfo?>(null).asStateFlow()

    val lastUpdateCheckMillis: StateFlow<Long> =
        (settingsManager?.lastUpdateCheckMillisFlow ?: MutableStateFlow(0L))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = 0L
            )

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts()
        .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing products", error)
            emit(UiState.Error(error.localizedMessage ?: "Error al cargar inventario"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<StoreTransaction>>> =
        repository.observeTransactions()
            .map<List<StoreTransaction>, UiState<List<StoreTransaction>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing transactions", error)
                emit(UiState.Error(error.localizedMessage ?: "Error al cargar movimientos"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val customersState: StateFlow<UiState<List<Customer>>> = repository.observeCustomers()
        .map<List<Customer>, UiState<List<Customer>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing customers", error)
            emit(UiState.Error(error.localizedMessage ?: "Error al cargar clientes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val suppliersState: StateFlow<UiState<List<Supplier>>> = repository.observeSuppliers()
        .map<List<Supplier>, UiState<List<Supplier>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing suppliers", error)
            emit(UiState.Error(error.localizedMessage ?: "Error al cargar proveedores"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> = repository.observeAuditLogs()
        .map<List<AuditLogEntry>, UiState<List<AuditLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Error al cargar historial"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val customCategoriesState: StateFlow<List<CustomCategory>> = repository.observeCustomCategories()
        .catch { if (it is CancellationException) throw it else emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val customQuickTemplatesState: StateFlow<List<CustomQuickTemplate>> = repository.observeCustomQuickTemplates()
        .catch { if (it is CancellationException) throw it else emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(BalancePeriod.TODAY)
    val selectedPeriod: StateFlow<BalancePeriod> = _selectedPeriod.asStateFlow()

    private val _customDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customDateRange: StateFlow<Pair<Long, Long>?> = _customDateRange.asStateFlow()

    val filteredTransactionsState: StateFlow<UiState<List<StoreTransaction>>> =
        combine(transactionsState, _selectedPeriod, _customDateRange) { txState, period, range ->
            when (txState) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> txState
                is UiState.Success -> {
                    val filtered = if (range != null) {
                        val endInclusive = endOfDayMillis(range.second)
                        txState.data.filter { it.createdAtMillis in range.first..endInclusive }
                    } else {
                        val thresholdMillis = startMillisForPeriod(period)
                        if (thresholdMillis == 0L) {
                            txState.data
                        } else {
                            txState.data.filter { it.createdAtMillis >= thresholdMillis }
                        }
                    }
                    UiState.Success(filtered)
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val balanceSummary: StateFlow<BalanceSummary> = filteredTransactionsState
        .map { state ->
            if (state is UiState.Success) {
                computeBalanceSummary(state.data)
            } else {
                BalanceSummary()
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = BalanceSummary()
        )

    val smartAlertsState: StateFlow<List<SmartAlert>> = combine(productsState, settingsState) { pState, settings ->
        if (pState !is UiState.Success) return@combine emptyList()
        buildSmartAlerts(
            products = pState.data,
            expiryAlertDays = settings.expiryAlertDays,
            includeLowStock = settings.lowStockAlertsEnabled,
            includeExpiry = settings.expiryAlertsEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        productsState,
        transactionsState,
        customersState,
        suppliersState,
        settingsState
    ) { pState, tState, cState, sState, settings ->
        val products = (pState as? UiState.Success)?.data ?: emptyList()
        val transactions = (tState as? UiState.Success)?.data ?: emptyList()
        val customers = (cState as? UiState.Success)?.data ?: emptyList()
        val suppliers = (sState as? UiState.Success)?.data ?: emptyList()

        val todayStart = startMillisForPeriod(BalancePeriod.TODAY)
        val monthStart = startMillisForPeriod(BalancePeriod.MONTH)

        val todaySummary = computeBalanceSummary(transactions.filter { it.createdAtMillis >= todayStart })
        val monthSummary = computeBalanceSummary(transactions.filter { it.createdAtMillis >= monthStart })

        DashboardMetrics(
            todaySales = todaySummary.totalSales,
            todayProfit = todaySummary.netProfit,
            monthSales = monthSummary.totalSales,
            monthProfit = monthSummary.netProfit,
            totalProducts = products.size,
            outOfStockCount = products.count { it.isOutOfStock },
            lowStockCount = products.count { !it.isOutOfStock && it.lowStock },
            expiredCount = products.count { it.isExpired() },
            expiringSoonCount = products.count { !it.isExpired() && it.isExpiringSoon(alertDays = settings.expiryAlertDays) },
            pendingCustomerDebt = customers.sumOf { it.totalDebt },
            pendingSupplierDebt = suppliers.sumOf { it.totalDebt },
            recentSales = transactions.filter { it.typeEnum == TransactionType.SALE }.take(6),
            last7DaysChart = buildLast7DaysChart(transactions)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardMetrics()
    )

    val legacyCurrencyCandidates: StateFlow<List<LegacyCurrencyCandidate>> = combine(
        productsState,
        customersState,
        suppliersState,
        transactionsState
    ) { pState, cState, sState, tState ->
        detectLegacyCurrencyCandidates(
            products = (pState as? UiState.Success)?.data ?: emptyList(),
            customers = (cState as? UiState.Success)?.data ?: emptyList(),
            suppliers = (sState as? UiState.Success)?.data ?: emptyList(),
            transactions = (tState as? UiState.Success)?.data ?: emptyList()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private val _isLookingUpBarcode = MutableStateFlow(false)
    val isLookingUpBarcode: StateFlow<Boolean> = _isLookingUpBarcode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val inFlightReturnIds = mutableSetOf<String>()

    private fun normalizeQty(value: Double): Double =
        if (!value.isFinite() || value <= 0.0) 0.0 else round(value * 1000.0) / 1000.0

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    data class ReceiptPreviewData(
        val transaction: StoreTransaction,
        val cashReceived: Double = transaction.cashReceived
    )

    private val _lastReceiptText = MutableStateFlow<String?>(null)
    val lastReceiptText: StateFlow<String?> = _lastReceiptText.asStateFlow()

    private val _activeReceipt = MutableStateFlow<ReceiptPreviewData?>(null)
    val activeReceipt: StateFlow<ReceiptPreviewData?> = _activeReceipt.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(message: String) {
        _feedbackMessage.value = message
    }

    fun clearReceipt() {
        _lastReceiptText.value = null
        _activeReceipt.value = null
    }

    fun showReceiptText(receiptText: String) {
        _lastReceiptText.value = receiptText
    }

    fun setBalancePeriod(period: BalancePeriod) {
        _customDateRange.value = null
        _selectedPeriod.value = period
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _customDateRange.value = minOf(startMillis, endMillis) to maxOf(startMillis, endMillis)
    }

    fun addOrUpdateCartItem(product: Product, quantity: Double) {
        val cleanQty = normalizeQty(quantity)
        if (cleanQty <= 0.0) {
            removeFromCartKey("${product.id}::")
            return
        }
        val current = _cartItems.value.toMutableList()
        val targetKey = "${product.id}::"
        val index = current.indexOfFirst { it.cartKey == targetKey }
        if (index >= 0) {
            current[index] = current[index].copy(product = product, quantity = cleanQty)
        } else {
            current.add(CartItem(product = product, quantity = cleanQty))
        }
        _cartItems.value = current
    }

    fun addPresentationToCart(
        product: Product,
        presentation: ProductPresentation,
        quantityDelta: Double = 1.0
    ): Boolean {
        val cleanDelta = normalizeQty(quantityDelta)
        if (cleanDelta <= 0.0) return false
        val current = _cartItems.value.toMutableList()
        val targetKey = "${product.id}::${presentation.id}"
        val otherBaseUsed = current
            .filter { it.product.id == product.id }
            .sumOf { it.baseUnitsToDeduct }
        val neededBase = cleanDelta * presentation.unitsEquivalent
        if (otherBaseUsed + neededBase > product.stock + 0.0001) {
            _feedbackMessage.value = "Stock insuficiente de ${product.name} (disponible: ${product.stock} ${product.unitEnum.shortLabel})"
            return false
        }
        val index = current.indexOfFirst { it.cartKey == targetKey }
        val effectivePrice = product.effectivePresentationPrice(presentation)
        val effectiveCost = product.effectivePresentationCost(presentation)
        if (index >= 0) {
            val prev = current[index]
            current[index] = prev.copy(
                product = product,
                quantity = normalizeQty(prev.quantity + cleanDelta),
                presentationName = presentation.name,
                unitsEquivalent = presentation.unitsEquivalent,
                unitSalePriceOverride = effectivePrice,
                unitCostPriceOverride = effectiveCost
            )
        } else {
            current.add(
                CartItem(
                    product = product,
                    quantity = cleanDelta,
                    presentationId = presentation.id,
                    presentationName = presentation.name,
                    unitsEquivalent = presentation.unitsEquivalent,
                    unitSalePriceOverride = effectivePrice,
                    unitCostPriceOverride = effectiveCost
                )
            )
        }
        _cartItems.value = current
        return true
    }

    fun setCartQuantityByKey(cartKey: String, quantity: Double) {
        val cleanQty = normalizeQty(quantity)
        if (cleanQty <= 0.0) {
            removeFromCartKey(cartKey)
            return
        }
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.cartKey == cartKey }
        if (index < 0) return
        val item = current[index]
        val otherBaseUsed = current
            .filterIndexed { idx, ci -> idx != index && ci.product.id == item.product.id }
            .sumOf { it.baseUnitsToDeduct }
        val nextBaseNeeded = cleanQty * item.unitsEquivalent
        if (otherBaseUsed + nextBaseNeeded > item.product.stock + 0.0001 && item.product.stock >= 0.0) {
            _feedbackMessage.value = "Stock insuficiente de ${item.product.name} (disponible: ${item.product.stock})"
            return
        }
        current[index] = item.copy(quantity = cleanQty)
        _cartItems.value = current
    }

    fun incrementCartKey(cartKey: String) {
        val existing = _cartItems.value.firstOrNull { it.cartKey == cartKey } ?: return
        val step = if (existing.presentationId != null) 1.0 else existing.product.unitEnum.defaultStep
        setCartQuantityByKey(cartKey, existing.quantity + step)
    }

    fun decrementCartKey(cartKey: String) {
        val existing = _cartItems.value.firstOrNull { it.cartKey == cartKey } ?: return
        val step = if (existing.presentationId != null) 1.0 else existing.product.unitEnum.defaultStep
        setCartQuantityByKey(cartKey, existing.quantity - step)
    }

    fun removeFromCartKey(cartKey: String) {
        _cartItems.value = _cartItems.value.filterNot { it.cartKey == cartKey }
    }

    fun incrementUnitInCart(product: Product) {
        val existing = _cartItems.value.firstOrNull { it.product.id == product.id && it.presentationId == null }
        val step = product.unitEnum.defaultStep
        val nextQty = (existing?.quantity ?: 0.0) + step
        val otherBaseUsed = _cartItems.value
            .filter { it.product.id == product.id && it.presentationId != null }
            .sumOf { it.baseUnitsToDeduct }
        if (otherBaseUsed + nextQty > product.stock + 0.0001) {
            _feedbackMessage.value = "Stock insuficiente de ${product.name} (disponible: ${product.stock})"
            return
        }
        addOrUpdateCartItem(product, nextQty)
    }

    fun decrementUnitInCart(product: Product) {
        val existing = _cartItems.value.firstOrNull { it.product.id == product.id && it.presentationId == null }
            ?: _cartItems.value.lastOrNull { it.product.id == product.id }
            ?: return
        val step = if (existing.presentationId != null) 1.0 else product.unitEnum.defaultStep
        setCartQuantityByKey(existing.cartKey, existing.quantity - step)
    }

    fun removeFromCart(productId: String) {
        _cartItems.value = _cartItems.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun lookupBarcode(
        barcode: String,
        onResult: (BarcodeLookupResult) -> Unit
    ) {
        val cleaned = barcode.trim()
        if (cleaned.isEmpty()) return
        val currentProducts = (productsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isLookingUpBarcode.value = true
            try {
                val result = repository.lookupBarcode(cleaned, currentProducts)
                onResult(result)
            } finally {
                _isLookingUpBarcode.value = false
            }
        }
    }

    fun handlePosBarcode(
        barcode: String,
        onCompleted: (Boolean) -> Unit = {}
    ) {
        val cleaned = barcode.trim()
        if (cleaned.isEmpty()) return
        val currentProducts = (productsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isLookingUpBarcode.value = true
            try {
                val match = repository.lookupLocalBarcode(cleaned, currentProducts)
                if (match == null) {
                    _feedbackMessage.value = "Código no encontrado"
                    onCompleted(false)
                    return@launch
                }
                val product = match.product
                val matchedPres = match.matchedPresentationId?.let { presId ->
                    product.presentations.firstOrNull { it.id == presId }
                } ?: product.presentations.firstOrNull {
                    it.barcode.trim().equals(cleaned, ignoreCase = true)
                }

                if (matchedPres != null) {
                    val added = addPresentationToCart(product, matchedPres, 1.0)
                    if (added) {
                        _feedbackMessage.value = "Agregado a la canasta: ${product.name} (${matchedPres.name})"
                    }
                    onCompleted(added)
                } else {
                    val current = _cartItems.value
                    val existing = current.firstOrNull { it.product.id == product.id && it.presentationId == null }
                    val nextQty = normalizeQty((existing?.quantity ?: 0.0) + 1.0)
                    val otherBaseUsed = current
                        .filter { it.product.id == product.id && it.presentationId != null }
                        .sumOf { it.baseUnitsToDeduct }
                    if (otherBaseUsed + nextQty > product.stock + 0.0001) {
                        _feedbackMessage.value = "Stock insuficiente de ${product.name} (disponible: ${product.stock})"
                        onCompleted(false)
                    } else {
                        addOrUpdateCartItem(product, nextQty)
                        _feedbackMessage.value = "Agregado a la canasta: ${product.name}"
                        onCompleted(true)
                    }
                }
            } finally {
                _isLookingUpBarcode.value = false
            }
        }
    }

    fun lookupExternalCatalogByBarcode(
        barcode: String,
        onResult: (Result<ProductCatalogCandidate?>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.lookupExternalCatalogByBarcode(barcode)
            onResult(res)
        }
    }

    fun searchCatalogByQuery(
        query: String,
        onResult: (Result<List<ProductCatalogCandidate>>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.searchCatalogByQuery(query)
            onResult(res)
        }
    }

    fun toggleFavoriteProduct(productId: String) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val nowFav = mgr.toggleFavoriteProduct(productId)
            _feedbackMessage.value = if (nowFav) {
                "Producto agregado a Favoritos"
            } else {
                "Producto quitado de Favoritos"
            }
        }
    }

    fun saveProduct(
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
        preferredId: String? = null,
        onError: (String) -> Unit = {},
        onSaved: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveProduct(
                existingId = existingId,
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
                entryDateMillis = entryDateMillis,
                expirationDateMillis = expirationDateMillis,
                supplierId = supplierId,
                supplierName = supplierName,
                presentations = presentations,
                preferredId = preferredId
            )
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (existingId.isNullOrBlank()) {
                    "Producto agregado al inventario"
                } else {
                    "Producto actualizado"
                }
                onSaved()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "No se pudo guardar el producto"
                _feedbackMessage.value = msg
                onError(msg)
            }
        }
    }

    fun duplicateProduct(product: Product) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.duplicateProduct(product)
                res.onSuccess {
                    _feedbackMessage.value = "Producto duplicado"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo duplicar"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteProduct(productId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.deleteProduct(productId)
                res.onSuccess {
                    removeFromCart(productId)
                    _feedbackMessage.value = "Producto eliminado"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo eliminar el producto"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun adjustProductStock(product: Product, delta: Double) {
        val nextStock = max(0.0, round((product.stock + delta) * 100.0) / 100.0)
        if (nextStock == product.stock) return
        viewModelScope.launch {
            val res = repository.saveProduct(
                existingId = product.id,
                name = product.name,
                barcode = product.barcode,
                category = product.categoryEnum,
                customCategoryName = product.customCategoryName,
                description = product.description,
                unit = product.unitEnum,
                salePrice = product.salePrice,
                costPrice = product.costPrice,
                stock = nextStock,
                minStock = product.minStock,
                suggestedImageKey = product.suggestedImageKey,
                imageUrl = product.imageUrl,
                entryDateMillis = product.entryDateMillis,
                expirationDateMillis = product.expirationDateMillis,
                supplierId = product.supplierId,
                supplierName = product.supplierName,
                presentations = product.presentations
            )
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo actualizar el stock"
            }
        }
    }

    fun checkoutCart(
        paymentMethod: PaymentMethod,
        customer: Customer?,
        discountAmount: Double = 0.0,
        cashReceived: Double = 0.0,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        val items = _cartItems.value
        if (items.isEmpty() || _isBusy.value) return
        val opId = UUID.randomUUID().toString()
        val effectiveCash = if (paymentMethod == PaymentMethod.CASH) {
            roundGuaranies(cashReceived.coerceAtLeast(0.0))
        } else 0.0
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordSale(
                cartItems = items,
                paymentMethod = paymentMethod,
                customer = customer,
                discountAmount = discountAmount,
                settings = settingsState.value,
                operationId = opId,
                cashReceived = effectiveCash
            )
            val savedTx = if (res.isSuccess) {
                repository.getTransactionByOperationId(opId)
            } else null
            _isBusy.value = false
            res.onSuccess { receipt ->
                _cartItems.value = emptyList()
                _lastReceiptText.value = receipt
                if (savedTx != null) {
                    _activeReceipt.value = ReceiptPreviewData(
                        transaction = savedTx,
                        cashReceived = if (effectiveCash > 0.0) effectiveCash else savedTx.cashReceived
                    )
                }
                _feedbackMessage.value = "Venta registrada con éxito"
                onSuccess()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "No se pudo registrar la venta"
                _feedbackMessage.value = msg
                onError(msg)
            }
        }
    }

    fun openReceiptForTransaction(transaction: StoreTransaction) {
        val items = transaction.parsedItems()
        val rawSub = roundGuaranies(
            items.sumOf { it.subtotal }.coerceAtLeast(transaction.totalAmount + transaction.discountAmount)
        )
        val receipt = MercadoVerdeRepository.buildReceiptText(
            settings = settingsState.value,
            transactionId = transaction.id,
            createdAtMillis = transaction.createdAtMillis,
            lineItems = items,
            rawSubtotal = rawSub,
            discountAmount = transaction.discountAmount,
            totalAmount = transaction.totalAmount,
            paymentMethod = transaction.paymentMethodEnum,
            customerName = transaction.customerName,
            isReturned = transaction.isReturned,
            cashReceived = transaction.cashReceived
        )
        _lastReceiptText.value = receipt
        _activeReceipt.value = ReceiptPreviewData(
            transaction = transaction,
            cashReceived = transaction.cashReceived
        )
    }

    fun returnSale(transaction: StoreTransaction) {
        if (transaction.isReturned || !inFlightReturnIds.add(transaction.id)) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.returnSale(transaction)
                res.onSuccess {
                    val active = _activeReceipt.value
                    if (active != null && active.transaction.id == transaction.id) {
                        val updatedTx = active.transaction.copy(isReturned = true)
                        _activeReceipt.value = active.copy(transaction = updatedTx)
                    }
                    _feedbackMessage.value = "Devolución realizada y stock reintegrado"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo devolver la venta"
                }
            } finally {
                inFlightReturnIds.remove(transaction.id)
                _isBusy.value = false
            }
        }
    }

    fun recordExpense(
        amount: Double,
        description: String,
        paymentMethod: PaymentMethod,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value || !amount.isFinite() || amount <= 0.0) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.recordExpense(
                    amount = amount,
                    description = description,
                    paymentMethod = paymentMethod
                )
                res.onSuccess {
                    _feedbackMessage.value = "Gasto registrado"
                    onSuccess()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo registrar el gasto"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteTransaction(transactionId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.deleteTransaction(transactionId)
                res.onSuccess {
                    _feedbackMessage.value = "Movimiento eliminado"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo eliminar"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveCustomer(
        existingId: String?,
        name: String,
        phone: String,
        initialDebt: Double = 0.0,
        documentId: String = "",
        onSaved: (Customer) -> Unit = {}
    ) {
        if (_isBusy.value) return
        val safeDebt = if (initialDebt.isFinite()) initialDebt.coerceAtLeast(0.0) else 0.0
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.saveCustomer(
                    existingId = existingId,
                    name = name,
                    phone = phone,
                    documentId = documentId,
                    initialDebt = safeDebt
                )
                res.onSuccess { customer ->
                    _feedbackMessage.value = if (existingId.isNullOrBlank()) "Cliente agregado" else "Cliente actualizado"
                    onSaved(customer)
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo guardar el cliente"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun recordDebtPayment(
        customer: Customer,
        paymentAmount: Double,
        paymentMethod: PaymentMethod,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value || !paymentAmount.isFinite() || paymentAmount <= 0.0) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.recordDebtPayment(
                    customer = customer,
                    paymentAmount = paymentAmount,
                    paymentMethod = paymentMethod
                )
                res.onSuccess {
                    _feedbackMessage.value = "Abono registrado para ${customer.name}"
                    onSuccess()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo registrar el abono"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteCustomer(customerId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.deleteCustomer(customerId)
                res.onSuccess {
                    _feedbackMessage.value = "Cliente eliminado"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo eliminar el cliente"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // Suppliers & Stock Purchases
    fun saveSupplier(
        existingId: String?,
        name: String,
        phone: String,
        address: String,
        suppliedProductsNote: String,
        initialDebt: Double = 0.0,
        onSaved: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val safeDebt = if (initialDebt.isFinite()) initialDebt.coerceAtLeast(0.0) else 0.0
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.saveSupplier(
                    existingId = existingId,
                    name = name,
                    phone = phone,
                    address = address,
                    suppliedProductsNote = suppliedProductsNote,
                    initialDebt = safeDebt
                )
                res.onSuccess {
                    _feedbackMessage.value = if (existingId.isNullOrBlank()) "Proveedor registrado" else "Proveedor actualizado"
                    onSaved()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo guardar el proveedor"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun recordStockPurchase(
        product: Product,
        addedQuantity: Double,
        unitCost: Double,
        supplier: Supplier?,
        onCredit: Boolean,
        paymentMethod: PaymentMethod,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value || !addedQuantity.isFinite() || addedQuantity <= 0.0 || !unitCost.isFinite() || unitCost < 0.0) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.recordStockPurchase(
                    product = product,
                    addedQuantity = addedQuantity,
                    unitCost = unitCost,
                    supplier = supplier,
                    onCredit = onCredit,
                    paymentMethod = paymentMethod
                )
                res.onSuccess {
                    _feedbackMessage.value = "Entrada de mercadería registrada"
                    onSuccess()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo registrar la entrada"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun recordSupplierPayment(
        supplier: Supplier,
        amount: Double,
        paymentMethod: PaymentMethod,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value || !amount.isFinite() || amount <= 0.0) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.recordSupplierPayment(supplier, amount, paymentMethod)
                res.onSuccess {
                    _feedbackMessage.value = "Pago registrado a ${supplier.name}"
                    onSuccess()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo registrar el pago"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteSupplier(supplierId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.deleteSupplier(supplierId)
                res.onSuccess {
                    _feedbackMessage.value = "Proveedor eliminado"
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo eliminar"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // Custom Categories & Templates
    fun saveCustomCategory(name: String, iconKey: String, onSaved: (CustomCategory) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveCustomCategory(name, iconKey)
            res.onSuccess {
                _feedbackMessage.value = "Categoría \"${it.name}\" creada"
                onSaved(it)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo crear la categoría"
            }
        }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryId)
            _feedbackMessage.value = "Categoría eliminada"
        }
    }

    fun saveCustomQuickTemplate(
        name: String,
        category: ProductCategory,
        unit: SaleUnit,
        suggestedImageKey: String,
        defaultSalePrice: Double,
        defaultCostPrice: Double,
        defaultStock: Double,
        defaultMinStock: Double,
        presentations: List<ProductPresentation> = emptyList(),
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.saveCustomQuickTemplate(
                name = name,
                category = category,
                unit = unit,
                suggestedImageKey = suggestedImageKey,
                defaultSalePrice = defaultSalePrice,
                defaultCostPrice = defaultCostPrice,
                defaultStock = defaultStock,
                defaultMinStock = defaultMinStock,
                presentations = presentations
            )
            res.onSuccess {
                _feedbackMessage.value = "Plantilla rápida guardada"
                onSaved()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo guardar la plantilla"
            }
        }
    }

    fun deleteCustomQuickTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteCustomQuickTemplate(templateId)
            _feedbackMessage.value = "Plantilla eliminada"
        }
    }

    // Settings updates (partial Firestore updates preserve untouched PC fields)
    fun updateStoreIdentity(name: String, subtitle: String, footerNote: String) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateStoreIdentity(name, subtitle, footerNote)
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "storeName" to updated.storeName,
                    "storeSubtitle" to updated.storeSubtitle,
                    "receiptFooterNote" to updated.receiptFooterNote
                )
            )
            _feedbackMessage.value = "Datos del negocio guardados"
        }
    }

    fun updateBusinessDetails(
        name: String,
        subtitle: String,
        phone: String,
        address: String,
        footerNote: String,
        ruc: String = settingsState.value.storeRuc
    ) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateBusinessDetails(name, subtitle, phone, address, footerNote, ruc)
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "storeName" to updated.storeName,
                    "storeSubtitle" to updated.storeSubtitle,
                    "storePhone" to updated.storePhone,
                    "storeAddress" to updated.storeAddress,
                    "storeRuc" to updated.storeRuc,
                    "receiptFooterNote" to updated.receiptFooterNote
                )
            )
            _feedbackMessage.value = "Información del negocio actualizada"
        }
    }

    fun updateStoreLogoUri(uri: String?) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            mgr.updateStoreLogoUri(uri)
            _feedbackMessage.value = if (uri == null) {
                "Logo original restaurado"
            } else {
                "Logo del comercio actualizado"
            }
        }
    }

    fun updateAlertThresholds(
        defaultMinStock: Double,
        expiryAlertDays: Int,
        lowStockAlertsEnabled: Boolean = settingsState.value.lowStockAlertsEnabled,
        expiryAlertsEnabled: Boolean = settingsState.value.expiryAlertsEnabled
    ) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateAlertThresholds(defaultMinStock, expiryAlertDays, lowStockAlertsEnabled, expiryAlertsEnabled)
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "defaultMinStock" to updated.defaultMinStock,
                    "expiryAlertDays" to updated.expiryAlertDays,
                    "lowStockAlertsEnabled" to updated.lowStockAlertsEnabled,
                    "expiryAlertsEnabled" to updated.expiryAlertsEnabled
                )
            )
            _feedbackMessage.value = "Configuración de inventario guardada"
        }
    }

    fun updateSalesSettings(
        enabledPaymentMethods: Set<String>,
        allowDiscounts: Boolean,
        maxDiscountPercent: Int,
        showLogoOnReceipt: Boolean
    ) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateSalesSettings(enabledPaymentMethods, allowDiscounts, maxDiscountPercent, showLogoOnReceipt)
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "enabledPaymentMethodsJson" to updated.enabledPaymentMethods.joinToString(","),
                    "allowDiscounts" to updated.allowDiscounts,
                    "maxDiscountPercent" to updated.maxDiscountPercent,
                    "showLogoOnReceipt" to updated.showLogoOnReceipt
                )
            )
            _feedbackMessage.value = "Preferencias de ventas guardadas"
        }
    }

    fun updateTicketPaperWidth(width: TicketPaperWidth) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateTicketPaperWidth(width)
            cloudSync?.pushStoreConfigFields(
                mapOf("ticketPaperWidth" to updated.ticketPaperWidth.name)
            )
            _feedbackMessage.value = "Formato de ticket: ${width.label}"
        }
    }

    fun setUseDarkTheme(useDark: Boolean) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.setUseDarkTheme(useDark)
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "useDarkTheme" to updated.useDarkTheme,
                    "appearanceJson" to updated.appearance.toSyncedAppearanceJson().toString()
                )
            )
        }
    }

    fun selectPresetTheme(presetId: PresetThemeId, feedback: String? = "Tema aplicado: ${presetId.title}") {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateAppearanceTransform { current ->
                current.copy(
                    selectedPresetId = presetId,
                    activeCustomThemeId = null,
                    customPaletteOverrides = null
                )
            }
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "useDarkTheme" to updated.useDarkTheme,
                    "appearanceJson" to updated.appearance.toSyncedAppearanceJson().toString()
                )
            )
            if (feedback != null) _feedbackMessage.value = feedback
        }
    }

    fun updateAppearance(appearance: AppearanceSettings, feedback: String? = null) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val prev = settingsState.value.appearance
            val syncedFieldsChanged = prev.selectedPresetId != appearance.selectedPresetId ||
                prev.compactTables != appearance.compactTables ||
                prev.activeCustomThemeId != appearance.activeCustomThemeId ||
                prev.customPaletteOverrides != appearance.customPaletteOverrides

            if (syncedFieldsChanged) {
                val updated = mgr.updateAppearance(appearance)
                cloudSync?.pushStoreConfigFields(
                    mapOf(
                        "useDarkTheme" to updated.useDarkTheme,
                        "appearanceJson" to updated.appearance.toSyncedAppearanceJson().toString()
                    )
                )
            } else {
                // Local-only animation engine and visual preferences: stay purely on device
                mgr.updateLocalAnimationSettingsTransform { appearance }
            }
            if (!feedback.isNullOrBlank()) _feedbackMessage.value = feedback
        }
    }

    fun applyCustomTheme(theme: CustomThemeConfig) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateAppearanceTransform { current ->
                current.copy(
                    activeCustomThemeId = theme.id,
                    customPaletteOverrides = theme.palette,
                    cardCornerRadiusDp = theme.cardCornerRadiusDp,
                    cardBorderWidthDp = theme.cardBorderWidthDp,
                    cardElevationDp = theme.cardElevationDp,
                    cardStyle = theme.cardStyle,
                    buttonStyle = theme.buttonStyle,
                    navBackgroundHex = theme.navBackgroundHex,
                    navSelectionHex = theme.navSelectionHex
                )
            }
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "useDarkTheme" to updated.useDarkTheme,
                    "appearanceJson" to updated.appearance.toSyncedAppearanceJson().toString()
                )
            )
            _feedbackMessage.value = "Tema personalizado aplicado: ${theme.name}"
        }
    }

    fun saveOrUpdateCustomTheme(config: CustomThemeConfig, applyImmediately: Boolean = true) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val cleanId = config.id.ifBlank { "theme_${UUID.randomUUID()}" }
            val savedConfig = config.copy(
                id = cleanId,
                name = config.name.trim().ifBlank { "Mi tema" }.take(40)
            )
            val updated = mgr.updateCustomThemesAndAppearance(
                themesTransform = { currentList ->
                    val mutable = currentList.toMutableList()
                    val existingIdx = mutable.indexOfFirst { it.id == cleanId }
                    if (existingIdx >= 0) {
                        mutable[existingIdx] = savedConfig
                    } else {
                        mutable.add(0, savedConfig)
                    }
                    mutable
                },
                appearanceTransform = { currentAppearance ->
                    if (applyImmediately) {
                        currentAppearance.copy(
                            activeCustomThemeId = savedConfig.id,
                            customPaletteOverrides = savedConfig.palette,
                            cardCornerRadiusDp = savedConfig.cardCornerRadiusDp,
                            cardBorderWidthDp = savedConfig.cardBorderWidthDp,
                            cardElevationDp = savedConfig.cardElevationDp,
                            cardStyle = savedConfig.cardStyle,
                            buttonStyle = savedConfig.buttonStyle,
                            navBackgroundHex = savedConfig.navBackgroundHex,
                            navSelectionHex = savedConfig.navSelectionHex
                        )
                    } else {
                        currentAppearance
                    }
                }
            )
            val fields = mutableMapOf<String, Any>(
                "savedCustomThemesJson" to CustomThemeConfig.encodeList(updated.savedCustomThemes)
            )
            if (applyImmediately) {
                fields["appearanceJson"] = updated.appearance.toSyncedAppearanceJson().toString()
            }
            cloudSync?.pushStoreConfigFields(fields)
            _feedbackMessage.value = "Tema \"${savedConfig.name}\" guardado"
        }
    }

    fun duplicateCustomTheme(source: CustomThemeConfig) {
        val copy = source.copy(
            id = "theme_${UUID.randomUUID()}",
            name = "${source.name} (Copia)".take(40),
            createdAtMillis = System.currentTimeMillis()
        )
        saveOrUpdateCustomTheme(copy, applyImmediately = false)
    }

    fun deleteCustomTheme(themeId: String) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateCustomThemesAndAppearance(
                themesTransform = { list -> list.filterNot { it.id == themeId } },
                appearanceTransform = { appearance ->
                    if (appearance.activeCustomThemeId == themeId) {
                        appearance.copy(
                            activeCustomThemeId = null,
                            customPaletteOverrides = null
                        )
                    } else {
                        appearance
                    }
                }
            )
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "savedCustomThemesJson" to CustomThemeConfig.encodeList(updated.savedCustomThemes),
                    "appearanceJson" to updated.appearance.toSyncedAppearanceJson().toString()
                )
            )
            _feedbackMessage.value = "Tema personalizado eliminado"
        }
    }

    fun resetAppearanceToDefault() {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            val updated = mgr.updateAppearance(AppearanceSettings())
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "useDarkTheme" to updated.useDarkTheme,
                    "appearanceJson" to updated.appearance.toSyncedAppearanceJson().toString()
                )
            )
            _feedbackMessage.value = "Apariencia original restaurada"
        }
    }

    fun forceSyncNow() {
        val sync = cloudSync ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = sync.forceSyncNow()
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Todos los dispositivos sincronizados"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo sincronizar"
            }
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        val sync = cloudSync ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val info = sync.checkForUpdates(manual = manual)
            _isBusy.value = false
            if (manual) {
                _feedbackMessage.value = if (info.hasUpdate) {
                    "¡Hay una nueva versión disponible! (v${info.latestVersionName})"
                } else {
                    "Estás al día (v${info.localVersionName})"
                }
            }
        }
    }

    fun markCurrencyMigrationReviewed() {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            mgr.setCurrencyMigrationReviewed(true)
            cloudSync?.pushStoreConfigFields(
                mapOf(
                    "currencyCode" to "PYG",
                    "currencyMigrationReviewed" to true
                )
            )
            _feedbackMessage.value = "Revisión de moneda ₲ confirmada"
        }
    }

    fun applyExplicitCurrencyFactor(factor: Double, onDone: () -> Unit = {}) {
        if (_isBusy.value || !factor.isFinite() || factor <= 0.0) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.applyExplicitCurrencyFactor(factor)
                if (res.isSuccess) {
                    settingsManager?.setCurrencyMigrationReviewed(true)
                    cloudSync?.pushStoreConfigFields(
                        mapOf(
                            "currencyCode" to "PYG",
                            "currencyMigrationReviewed" to true
                        )
                    )
                }
                res.onSuccess { count ->
                    _feedbackMessage.value = "Montos actualizados a Guaraníes ($count registros)"
                    onDone()
                }.onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo aplicar la conversión"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun savePrinter(address: String?, name: String?) {
        val mgr = settingsManager ?: return
        viewModelScope.launch {
            mgr.savePrinter(address, name)
            _feedbackMessage.value = if (address != null) {
                "Impresora vinculada: ${name ?: address}"
            } else {
                "Impresora desvinculada"
            }
        }
    }

    fun exportBackupJson(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.exportBackupJson()
            _isBusy.value = false
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al exportar copia de seguridad"
            }
            onResult(res)
        }
    }

    fun importBackupJson(jsonString: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.importBackupJson(jsonString)
            _isBusy.value = false
            res.onSuccess { count ->
                _feedbackMessage.value = "Respaldo restaurado ($count registros)"
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Archivo de respaldo inválido"
            }
        }
    }

    private fun startMillisForPeriod(period: BalancePeriod): Long {
        if (period == BalancePeriod.ALL) return 0L
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        when (period) {
            BalancePeriod.TODAY -> Unit
            BalancePeriod.WEEK -> cal.add(Calendar.DAY_OF_YEAR, -6)
            BalancePeriod.MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
            BalancePeriod.ALL -> return 0L
        }
        return cal.timeInMillis
    }

    private fun endOfDayMillis(dayMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dayMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    private fun buildLast7DaysChart(transactions: List<StoreTransaction>): List<ChartBucket> {
        val dayFormatter = SimpleDateFormat("dd/MM", Locale.US)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        return (0 until 7).map {
            val dayStart = cal.timeInMillis
            val dayEnd = endOfDayMillis(dayStart)
            val dayTx = transactions.filter { it.createdAtMillis in dayStart..dayEnd }
            val summary = computeBalanceSummary(dayTx)
            val label = dayFormatter.format(Date(dayStart))
            cal.add(Calendar.DAY_OF_YEAR, 1)
            ChartBucket(
                label = label,
                revenue = summary.totalSales,
                profit = summary.netProfit,
                expenses = summary.totalExpenses
            )
        }
    }

    companion object {
        private const val TAG = "StoreVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun computeBalanceSummary(transactions: List<StoreTransaction>): BalanceSummary {
            val validSales = transactions.filter { it.typeEnum == TransactionType.SALE && !it.isReturned }
            val sales = roundGuaranies(validSales.sumOf { it.totalAmount })
            val cogs = roundGuaranies(validSales.sumOf { it.costTotal })
            val discounts = roundGuaranies(validSales.sumOf { it.discountAmount })
            val expenses = roundGuaranies(transactions.filter { it.typeEnum == TransactionType.EXPENSE }.sumOf { it.totalAmount })
            val purchases = roundGuaranies(transactions.filter { it.typeEnum == TransactionType.PURCHASE }.sumOf { it.totalAmount })
            val payments = roundGuaranies(transactions.filter { it.typeEnum == TransactionType.DEBT_PAYMENT }.sumOf { it.totalAmount })
            val supplierPayments = roundGuaranies(transactions.filter { it.typeEnum == TransactionType.SUPPLIER_PAYMENT }.sumOf { it.totalAmount })
            val returns = roundGuaranies(transactions.filter { it.typeEnum == TransactionType.RETURN }.sumOf { it.totalAmount })

            return BalanceSummary(
                totalSales = sales,
                totalCogs = cogs,
                totalDiscounts = discounts,
                totalExpenses = expenses,
                totalPurchases = purchases,
                totalDebtPayments = payments,
                totalSupplierPayments = supplierPayments,
                totalReturns = returns
            )
        }

        fun buildSmartAlerts(
            products: List<Product>,
            expiryAlertDays: Int = 7,
            includeLowStock: Boolean = true,
            includeExpiry: Boolean = true
        ): List<SmartAlert> {
            val now = System.currentTimeMillis()
            val alerts = mutableListOf<SmartAlert>()
            for (product in products) {
                if (includeExpiry) {
                    if (product.isExpired(now)) {
                        val expDate = product.expirationDateMillis?.let { formatExpirationDate(it) } ?: ""
                        alerts.add(
                            SmartAlert(
                                id = "exp_${product.id}",
                                type = SmartAlertType.EXPIRED,
                                title = "${product.name} vencido",
                                subtitle = "Caducó el $expDate · Retirar o actualizar lote",
                                productId = product.id,
                                priority = 1
                            )
                        )
                    } else if (product.isExpiringSoon(now, expiryAlertDays)) {
                        val days = product.daysUntilExpiration(now) ?: 0L
                        val expDate = product.expirationDateMillis?.let { formatExpirationDate(it) } ?: ""
                        alerts.add(
                            SmartAlert(
                                id = "soon_${product.id}",
                                type = SmartAlertType.EXPIRING_SOON,
                                title = "${product.name} vence pronto",
                                subtitle = if (days == 0L) "Vence HOY ($expDate)" else "Faltan $days día(s) ($expDate)",
                                productId = product.id,
                                priority = 2
                            )
                        )
                    }
                }

                if (includeLowStock) {
                    if (product.isOutOfStock) {
                        alerts.add(
                            SmartAlert(
                                id = "out_${product.id}",
                                type = SmartAlertType.OUT_OF_STOCK,
                                title = "${product.name} agotado",
                                subtitle = "Stock en 0 ${product.unitEnum.shortLabel} · Necesita reposición urgente",
                                productId = product.id,
                                priority = 1
                            )
                        )
                    } else if (product.lowStock) {
                        alerts.add(
                            SmartAlert(
                                id = "low_${product.id}",
                                type = SmartAlertType.LOW_STOCK,
                                title = "${product.name} con stock bajo",
                                subtitle = "Disponible: ${product.stock} ${product.unitEnum.shortLabel} (Mín: ${product.minStock})",
                                productId = product.id,
                                priority = 3
                            )
                        )
                    } else if (product.stock <= product.minStock * 1.25 && product.minStock > 0.0) {
                        alerts.add(
                            SmartAlert(
                                id = "restock_${product.id}",
                                type = SmartAlertType.NEEDS_RESTOCK,
                                title = "Reponer ${product.name} pronto",
                                subtitle = "Stock (${product.stock}) cerca del límite (${product.minStock})",
                                productId = product.id,
                                priority = 4
                            )
                        )
                    }
                }
            }
            return alerts.sortedWith(compareBy<SmartAlert> { it.priority }.thenBy { it.title })
        }
    }
}

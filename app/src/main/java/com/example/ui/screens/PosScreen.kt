package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import com.example.ui.components.NandeBarcodeIcon
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PairedPrinterInfo
import com.example.data.ReceiptPrinterHelper
import com.example.model.CartItem
import com.example.model.CustomCategory
import com.example.model.Customer
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import com.example.model.StoreTransaction
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.components.ProduceProductImage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalPosPerformanceMode
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

private enum class PosQuickFilter(val label: String) {
    ALL("Todos"),
    FAVORITES("Favoritos"),
    MOST_SOLD("Más vendidos"),
    RECENT("Recientes")
}

@Composable
fun PosScreen(
    productsState: UiState<List<Product>>,
    customersState: UiState<List<Customer>>,
    customCategories: List<CustomCategory> = emptyList(),
    transactionsState: UiState<List<StoreTransaction>> = UiState.Success(emptyList()),
    favoriteProductIds: Set<String> = emptySet(),
    cartItems: List<CartItem>,
    isBusy: Boolean,
    lastReceiptText: String?,
    savedPrinterAddress: String? = null,
    savedPrinterName: String? = null,
    enabledPaymentMethods: Set<String> = PaymentMethod.entries.map { it.name }.toSet(),
    allowDiscounts: Boolean = true,
    maxDiscountPercent: Int = 50,
    onToggleFavoriteProduct: (String) -> Unit = {},
    onSavePrinter: (String?, String?) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onOpenScanner: () -> Unit,
    onOpenAddProduct: () -> Unit,
    onSetCartQuantity: (Product, Double) -> Unit,
    onIncrementUnit: (Product) -> Unit,
    onDecrementUnit: (Product) -> Unit,
    onSetCartQuantityByKey: ((String, Double) -> Unit)? = null,
    onIncrementCartKey: ((String) -> Unit)? = null,
    onDecrementCartKey: ((String) -> Unit)? = null,
    onRemoveFromCartKey: ((String) -> Unit)? = null,
    onAddPresentationToCart: (Product, ProductPresentation, Double) -> Unit = { _, _, _ -> },
    onReturnSale: (StoreTransaction) -> Unit = {},
    onReprintReceipt: (StoreTransaction) -> Unit = {},
    onClearCart: () -> Unit,
    onCheckout: (PaymentMethod, Customer?, Double, () -> Unit) -> Unit,
    onCheckoutWithCash: ((PaymentMethod, Customer?, Double, Double, () -> Unit) -> Unit)? = null,
    onCreateQuickCustomer: (String, String, (Customer) -> Unit) -> Unit,
    onDismissReceipt: () -> Unit,
    weightPromptProduct: Product?,
    onSetWeightPromptProduct: (Product?) -> Unit,
    onSubmitBarcodeQuery: (String, () -> Unit) -> Unit = { _, _ -> }
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var selectedCustomCategoryName by remember { mutableStateOf<String?>(null) }
    var quickFilter by remember { mutableStateOf(PosQuickFilter.ALL) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var presentationPromptProduct by remember { mutableStateOf<Product?>(null) }
    var showSalesHistorySheet by remember { mutableStateOf(false) }

    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val (soldQtyByProductId, lastSoldMillisByProductId) = remember(allTransactions) {
        val qtyMap = mutableMapOf<String, Double>()
        val lastSoldMap = mutableMapOf<String, Long>()
        allTransactions.asSequence()
            .filter { it.typeEnum == TransactionType.SALE && !it.isReturned }
            .forEach { tx ->
                tx.parsedItems().forEach { line ->
                    val deducted = line.quantity * line.unitsEquivalent.coerceAtLeast(1.0)
                    qtyMap[line.productId] = (qtyMap[line.productId] ?: 0.0) + deducted
                    val prev = lastSoldMap[line.productId] ?: 0L
                    if (tx.createdAtMillis > prev) {
                        lastSoldMap[line.productId] = tx.createdAtMillis
                    }
                }
            }
        qtyMap.toMap() to lastSoldMap.toMap()
    }

    fun incrementCartItem(item: CartItem) {
        if (onIncrementCartKey != null) {
            onIncrementCartKey(item.cartKey)
        } else if (item.product.unitEnum.isDecimalPreferred) {
            onSetWeightPromptProduct(item.product)
        } else {
            onIncrementUnit(item.product)
        }
    }

    fun decrementCartItem(item: CartItem) {
        if (onDecrementCartKey != null) {
            onDecrementCartKey(item.cartKey)
        } else {
            onDecrementUnit(item.product)
        }
    }

    fun removeCartItem(item: CartItem) {
        if (onRemoveFromCartKey != null) {
            onRemoveFromCartKey(item.cartKey)
        } else {
            onSetCartQuantity(item.product, 0.0)
        }
    }

    CompositionLocalProvider(LocalPosPerformanceMode provides true) {
    NandeGradientBackground(minimalEffects = true) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = maxWidth >= 820.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Left / Main Catalog Pane
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Search + Scan + Sales History Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { incoming ->
                                    if (incoming.contains('\n') || incoming.contains('\r')) {
                                        val clean = incoming.replace("\r", "").replace("\n", "").trim()
                                        if (clean.isNotEmpty()) {
                                            onSubmitBarcodeQuery(clean) {
                                                searchQuery = ""
                                            }
                                        } else {
                                            searchQuery = ""
                                        }
                                    } else {
                                        searchQuery = incoming
                                    }
                                },
                                placeholder = { Text("Buscar producto o código...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val clean = searchQuery.trim()
                                        if (clean.isNotEmpty()) {
                                            onSubmitBarcodeQuery(clean) {
                                                searchQuery = ""
                                            }
                                        }
                                    },
                                    onDone = {
                                        val clean = searchQuery.trim()
                                        if (clean.isNotEmpty()) {
                                            onSubmitBarcodeQuery(clean) {
                                                searchQuery = ""
                                            }
                                        }
                                    }
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pos_search_input")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { showSalesHistorySheet = true },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("pos_history_button")
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = "Historial de ventas")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onOpenScanner,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("pos_scan_button")
                            ) {
                                Icon(NandeBarcodeIcon, contentDescription = "Escanear código de barras")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Escanear")
                            }
                        }

                        // Category Filter Row
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null &&
                                        selectedCustomCategoryName == null &&
                                        quickFilter == PosQuickFilter.ALL,
                                    onClick = {
                                        selectedCategory = null
                                        selectedCustomCategoryName = null
                                        quickFilter = PosQuickFilter.ALL
                                    },
                                    label = { Text("Todos") },
                                    modifier = Modifier.testTag("pos_filter_ALL")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = quickFilter == PosQuickFilter.FAVORITES,
                                    onClick = {
                                        quickFilter = if (quickFilter == PosQuickFilter.FAVORITES) {
                                            PosQuickFilter.ALL
                                        } else {
                                            PosQuickFilter.FAVORITES
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(PosQuickFilter.FAVORITES.label) },
                                    modifier = Modifier.testTag("pos_filter_FAVORITES")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = quickFilter == PosQuickFilter.MOST_SOLD,
                                    onClick = {
                                        quickFilter = if (quickFilter == PosQuickFilter.MOST_SOLD) {
                                            PosQuickFilter.ALL
                                        } else {
                                            PosQuickFilter.MOST_SOLD
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.TrendingUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(PosQuickFilter.MOST_SOLD.label) },
                                    modifier = Modifier.testTag("pos_filter_MOST_SOLD")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = quickFilter == PosQuickFilter.RECENT,
                                    onClick = {
                                        quickFilter = if (quickFilter == PosQuickFilter.RECENT) {
                                            PosQuickFilter.ALL
                                        } else {
                                            PosQuickFilter.RECENT
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(PosQuickFilter.RECENT.label) },
                                    modifier = Modifier.testTag("pos_filter_RECENT")
                                )
                            }
                            items(ProductCategory.entries, key = { it.name }) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat && selectedCustomCategoryName == null,
                                    onClick = {
                                        selectedCustomCategoryName = null
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CategoryIconHelper.iconForBuiltIn(cat),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(cat.label) }
                                )
                            }
                            items(customCategories, key = { it.id }) { customCat ->
                                val selected = selectedCustomCategoryName.equals(customCat.name, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategory = null
                                        selectedCustomCategoryName = if (selected) null else customCat.name
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CategoryIconHelper.iconForCustomCategory(customCat),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(customCat.name) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        when (productsState) {
                            is UiState.Loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            is UiState.Error -> {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = productsState.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                            is UiState.Success -> {
                                val filtered = remember(
                                    productsState.data,
                                    searchQuery,
                                    selectedCategory,
                                    selectedCustomCategoryName,
                                    quickFilter,
                                    favoriteProductIds,
                                    soldQtyByProductId,
                                    lastSoldMillisByProductId
                                ) {
                                    val baseFiltered = productsState.data.filter { product ->
                                        val matchesCategory = when {
                                            selectedCustomCategoryName != null ->
                                                product.customCategoryName.equals(selectedCustomCategoryName, ignoreCase = true)
                                            selectedCategory != null ->
                                                product.customCategoryName.isNullOrBlank() && product.categoryEnum == selectedCategory
                                            else -> true
                                        }
                                        val q = searchQuery.trim()
                                        val matchesQuery = q.isEmpty() ||
                                            product.name.contains(q, ignoreCase = true) ||
                                            product.barcode.contains(q, ignoreCase = true) ||
                                            product.presentations.any {
                                                it.barcode.contains(q, ignoreCase = true) ||
                                                    it.name.contains(q, ignoreCase = true)
                                            }
                                        val matchesQuick = when (quickFilter) {
                                            PosQuickFilter.ALL, PosQuickFilter.RECENT -> true
                                            PosQuickFilter.FAVORITES -> product.id in favoriteProductIds
                                            PosQuickFilter.MOST_SOLD -> (soldQtyByProductId[product.id] ?: 0.0) > 0.0
                                        }
                                        matchesCategory && matchesQuery && matchesQuick
                                    }
                                    when (quickFilter) {
                                        PosQuickFilter.ALL, PosQuickFilter.FAVORITES -> baseFiltered
                                        PosQuickFilter.MOST_SOLD -> baseFiltered.sortedByDescending {
                                            soldQtyByProductId[it.id] ?: 0.0
                                        }
                                        PosQuickFilter.RECENT -> baseFiltered.sortedByDescending {
                                            maxOf(lastSoldMillisByProductId[it.id] ?: 0L, it.createdAtMillis)
                                        }
                                    }
                                }

                                if (productsState.data.isEmpty()) {
                                    PosEmptyState(
                                        onOpenScanner = onOpenScanner,
                                        onOpenAddProduct = onOpenAddProduct
                                    )
                                } else if (filtered.isEmpty()) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val emptyText = when {
                                            searchQuery.isNotBlank() -> "No se encontraron productos con \"$searchQuery\"."
                                            quickFilter == PosQuickFilter.FAVORITES -> "Todavía no marcaste productos favoritos con la estrella."
                                            quickFilter == PosQuickFilter.MOST_SOLD -> "Aún no hay ventas registradas para mostrar los más vendidos."
                                            else -> "No hay productos en este filtro."
                                        }
                                        Text(
                                            text = emptyText,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 156.dp),
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 6.dp,
                                            bottom = if (!isWideLayout && cartItems.isNotEmpty()) 96.dp else 20.dp
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(filtered, key = { it.id }) { product ->
                                            val cartQty = cartItems
                                                .filter { it.product.id == product.id }
                                                .sumOf { it.baseUnitsToDeduct }
                                            PosProductCard(
                                                product = product,
                                                cartQuantity = cartQty,
                                                isFavorite = product.id in favoriteProductIds,
                                                onToggleFavorite = { onToggleFavoriteProduct(product.id) },
                                                onTap = {
                                                    if (product.presentations.isNotEmpty()) {
                                                        presentationPromptProduct = product
                                                    } else if (product.unitEnum.isDecimalPreferred) {
                                                        onSetWeightPromptProduct(product)
                                                    } else {
                                                        onIncrementUnit(product)
                                                    }
                                                },
                                                onDecrement = { onDecrementUnit(product) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Cart Bar on compact/medium screens
                    if (!isWideLayout) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = cartItems.isNotEmpty(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            val total = cartItems.sumOf { it.subtotal }
                            val count = cartItems.size
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCheckoutSheet = true }
                                    .testTag("pos_floating_cart_bar")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Cobrar venta",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "$count producto(s) en canasta",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatMoney(total),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Side-by-Side Live Cart Pane on Wide Screens (tablets / foldables)
                if (isWideLayout) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                    ) {
                        WidePosCartPane(
                            cartItems = cartItems,
                            onClearCart = onClearCart,
                            onAdjustItem = { item ->
                                if (item.presentationId != null) {
                                    presentationPromptProduct = item.product
                                } else if (item.product.unitEnum.isDecimalPreferred) {
                                    onSetWeightPromptProduct(item.product)
                                } else {
                                    incrementCartItem(item)
                                }
                            },
                            onDecrementItem = { item -> decrementCartItem(item) },
                            onCheckoutClick = { showCheckoutSheet = true }
                        )
                    }
                }
            }
        }
    }
    }

    if (weightPromptProduct != null) {
        val currentQty = cartItems.firstOrNull {
            it.product.id == weightPromptProduct.id && it.presentationId == null
        }?.quantity
        WeightQuantityDialog(
            product = weightPromptProduct,
            initialWeight = currentQty,
            onDismiss = { onSetWeightPromptProduct(null) },
            onConfirm = { qty ->
                onSetCartQuantity(weightPromptProduct, qty)
                onSetWeightPromptProduct(null)
            }
        )
    }

    if (presentationPromptProduct != null) {
        val targetProduct = presentationPromptProduct!!
        PresentationPickerSheet(
            product = targetProduct,
            cartItems = cartItems,
            onDismiss = { presentationPromptProduct = null },
            onAddPresentation = { pres ->
                onAddPresentationToCart(targetProduct, pres, 1.0)
            },
            onDecrementPresentation = { pres ->
                val key = "${targetProduct.id}::${pres.id}"
                if (onDecrementCartKey != null) {
                    onDecrementCartKey(key)
                } else {
                    onDecrementUnit(targetProduct)
                }
            }
        )
    }

    if (showSalesHistorySheet) {
        val allTxs = (transactionsState as? UiState.Success)?.data ?: emptyList()
        PosSalesHistorySheet(
            sales = remember(allTxs) {
                allTxs.filter { it.typeEnum == TransactionType.SALE }.take(40)
            },
            onDismiss = { showSalesHistorySheet = false },
            onReprintReceipt = { tx ->
                showSalesHistorySheet = false
                onReprintReceipt(tx)
            },
            onReturnSale = { tx -> onReturnSale(tx) }
        )
    }

    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        CheckoutBottomSheet(
            cartItems = cartItems,
            customers = customers,
            enabledPaymentMethods = enabledPaymentMethods,
            allowDiscounts = allowDiscounts,
            maxDiscountPercent = maxDiscountPercent,
            isBusy = isBusy,
            onDismiss = { showCheckoutSheet = false },
            onIncrementItem = { item ->
                if (item.presentationId == null && item.product.unitEnum.isDecimalPreferred) {
                    onSetWeightPromptProduct(item.product)
                } else {
                    incrementCartItem(item)
                }
            },
            onDecrementItem = { item -> decrementCartItem(item) },
            onRemoveItem = { item -> removeCartItem(item) },
            onClearCart = {
                onClearCart()
                showCheckoutSheet = false
            },
            onCreateQuickCustomer = onCreateQuickCustomer,
            onConfirmSale = { method, customer, discount, cashReceived ->
                val handler = onCheckoutWithCash
                if (handler != null) {
                    handler(method, customer, discount, cashReceived) {
                        showCheckoutSheet = false
                    }
                } else {
                    onCheckout(method, customer, discount) {
                        showCheckoutSheet = false
                    }
                }
            }
        )
    }

    if (lastReceiptText != null) {
        ReceiptDialog(
            receiptText = lastReceiptText,
            savedPrinterAddress = savedPrinterAddress,
            savedPrinterName = savedPrinterName,
            onSavePrinter = onSavePrinter,
            onShowMessage = onShowMessage,
            onDismiss = onDismissReceipt
        )
    }
}

@Composable
private fun PosEmptyState(
    onOpenScanner: () -> Unit,
    onOpenAddProduct: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ShoppingBasket,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Tu vitrina está lista",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Escanea un código de barras o agrega productos para empezar a cobrar.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenScanner,
                modifier = Modifier.testTag("empty_scan_button")
            ) {
                Icon(NandeBarcodeIcon, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Escanear")
            }
            OutlinedButton(
                onClick = onOpenAddProduct,
                modifier = Modifier.testTag("empty_add_product_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar manual")
            }
        }
    }
}

@Composable
private fun PosProductCard(
    product: Product,
    cartQuantity: Double,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onTap: () -> Unit,
    onDecrement: () -> Unit
) {
    val inCart = cartQuantity > 0.0
    NandeCard(
        borderColor = if (inCart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        onClick = onTap,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ProduceProductImage(
                    suggestedImageKey = product.suggestedImageKey,
                    imageUrl = product.imageUrl,
                    contentDescription = product.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    cornerRadius = 14.dp
                )

                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("pos_favorite_${product.id}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (isFavorite) "Quitar de favoritos" else "Marcar como favorito",
                            tint = if (isFavorite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (inCart) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        val qtyText = if (product.unitEnum.isDecimalPreferred) {
                            formatQty(cartQuantity, product.unitEnum)
                        } else {
                            "${cartQuantity.toInt()}"
                        }
                        Text(qtyText, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                } else if (product.isOutOfStock) {
                    Surface(
                        color = ExpenseRed.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Agotado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (product.lowStock) {
                    Surface(
                        color = WarningAmber.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Stock bajo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatMoney(product.salePrice)} / ${product.unitEnum.shortLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (product.presentations.isNotEmpty()) {
                            "${product.presentations.size} pres. · Disp: ${formatQty(product.stock, product.unitEnum)}"
                        } else {
                            "Disp: ${formatQty(product.stock, product.unitEnum)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.presentations.isNotEmpty()) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (inCart) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Quitar uno",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidePosCartPane(
    cartItems: List<CartItem>,
    onClearCart: () -> Unit,
    onAdjustItem: (CartItem) -> Unit,
    onDecrementItem: (CartItem) -> Unit,
    onCheckoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Canasta actual", style = MaterialTheme.typography.titleLarge)
            if (cartItems.isNotEmpty()) {
                IconButton(onClick = onClearCart) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Vaciar canasta")
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        if (cartItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = "Toca o escanea productos para agregar a la venta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cartItems, key = { it.cartKey }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable { onAdjustItem(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                if (!item.presentationName.isNullOrBlank()) {
                                    Text(
                                        text = "${item.presentationName} (${item.quantity.toInt()} × ${item.unitsEquivalent.toInt()} = ${item.baseUnitsToDeduct.toInt()} ${item.product.unitEnum.shortLabel})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${if (item.presentationId != null) "${item.quantity.toInt()} pres." else formatQty(item.quantity, item.product.unitEnum)} · ${formatMoney(item.subtotal)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDecrementItem(item) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Reducir")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            val total = cartItems.sumOf { it.subtotal }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = formatMoney(total),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onCheckoutClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.PointOfSale, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cobrar")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightQuantityDialog(
    product: Product,
    initialWeight: Double?,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val unit = product.unitEnum
    val defaultValue = when {
        initialWeight != null && initialWeight > 0.0 -> String.format(Locale.US, "%.2f", initialWeight)
        unit == SaleUnit.GRAM -> "250"
        else -> "1.00"
    }
    var weightText by remember(product.id) { mutableStateOf(defaultValue) }
    val parsedWeight = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val estimatedSubtotal = parsedWeight * product.salePrice

    val presets = when (unit) {
        SaleUnit.GRAM -> listOf("100", "250", "500", "750", "1000")
        else -> listOf("0.25", "0.50", "1.00", "1.50", "2.00")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Scale, contentDescription = null) },
        title = { Text("Cantidad para ${product.name}") },
        text = {
            Column {
                Text(
                    text = "Precio: ${formatMoney(product.salePrice)} / ${unit.shortLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Cantidad en ${unit.fullLabel}") },
                    suffix = { Text(unit.shortLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = { weightText = preset },
                            label = { Text("$preset ${unit.shortLabel}") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = ProfitGreenContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal", color = ProfitGreen, fontWeight = FontWeight.Medium)
                        Text(
                            text = formatMoney(estimatedSubtotal),
                            color = ProfitGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsedWeight) },
                enabled = parsedWeight > 0.0
            ) {
                Text("Agregar")
            }
        },
        dismissButton = {
            if (initialWeight != null && initialWeight > 0.0) {
                TextButton(onClick = { onConfirm(0.0) }) {
                    Text("Quitar", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CheckoutBottomSheet(
    cartItems: List<CartItem>,
    customers: List<Customer>,
    enabledPaymentMethods: Set<String> = PaymentMethod.entries.map { it.name }.toSet(),
    allowDiscounts: Boolean = true,
    maxDiscountPercent: Int = 50,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onIncrementItem: (CartItem) -> Unit,
    onDecrementItem: (CartItem) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onClearCart: () -> Unit,
    onCreateQuickCustomer: (String, String, (Customer) -> Unit) -> Unit,
    onConfirmSale: (PaymentMethod, Customer?, Double, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rawSubtotal = cartItems.sumOf { it.subtotal }
    val maxDiscountAllowed = if (allowDiscounts) {
        (rawSubtotal * (maxDiscountPercent.coerceIn(0, 100) / 100.0)).coerceAtMost(rawSubtotal)
    } else {
        0.0
    }

    var discountText by remember { mutableStateOf("") }
    val parsedDiscount = if (allowDiscounts) {
        com.example.model.parseGuaraniesInput(discountText).coerceIn(0.0, maxDiscountAllowed)
    } else {
        0.0
    }
    val finalTotal = com.example.model.roundGuaranies((rawSubtotal - parsedDiscount).coerceAtLeast(0.0))

    val availableMethods = remember(enabledPaymentMethods) {
        PaymentMethod.entries.filter { enabledPaymentMethods.isEmpty() || it.name in enabledPaymentMethods }
            .ifEmpty { listOf(PaymentMethod.CASH) }
    }
    var paymentMethod by remember(availableMethods) { mutableStateOf(availableMethods.first()) }
    var cashReceivedText by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var showQuickAddCustomer by remember { mutableStateOf(false) }

    val cashReceived = com.example.model.parseGuaraniesInput(cashReceivedText)
    val changeDue = com.example.model.roundGuaranies((cashReceived - finalTotal).coerceAtLeast(0.0))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Resumen de cobro", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClearCart) {
                    Text("Vaciar", color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cartItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProduceProductImage(
                            suggestedImageKey = item.product.suggestedImageKey,
                            imageUrl = item.product.imageUrl,
                            contentDescription = item.product.name,
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 10.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!item.presentationName.isNullOrBlank()) {
                                Text(
                                    text = "${item.presentationName} (${item.baseUnitsToDeduct.toInt()} ${item.product.unitEnum.shortLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val qtyDisplay = if (item.presentationId != null) {
                                "${item.quantity.toInt()} u"
                            } else {
                                formatQty(item.quantity, item.product.unitEnum)
                            }
                            Text(
                                text = "$qtyDisplay × ${formatMoney(item.effectiveUnitSalePrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDecrementItem(item) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Disminuir ${item.product.name}", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { onIncrementItem(item) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Aumentar ${item.product.name}", modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatMoney(item.subtotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { onRemoveItem(item) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Eliminar del carrito", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (allowDiscounts) {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Descuento opcional (₲ · máx ${maxDiscountPercent}%)") },
                    prefix = { Text("₲ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_discount_input")
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            if (parsedDiscount > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(rawSubtotal), style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Descuento", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    Text("-${formatMoney(parsedDiscount)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TOTAL A COBRAR", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = formatMoney(finalTotal),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Método de pago", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableMethods.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) },
                        modifier = Modifier.testTag("payment_method_${method.name}")
                    )
                }
            }

            if (paymentMethod == PaymentMethod.CASH) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = cashReceivedText,
                        onValueChange = { cashReceivedText = it },
                        label = { Text("Paga con") },
                        prefix = { Text("₲ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = ProfitGreenContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text("Vuelto / Cambio", style = MaterialTheme.typography.labelSmall, color = ProfitGreen)
                            Text(
                                text = formatMoney(changeDue),
                                style = MaterialTheme.typography.titleLarge,
                                color = ProfitGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (paymentMethod == PaymentMethod.CREDIT) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Selecciona cliente para fiar:", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { showQuickAddCustomer = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Nuevo")
                    }
                }
                if (customers.isEmpty()) {
                    FilledTonalButton(
                        onClick = { showQuickAddCustomer = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Agregar cliente para registrar fiado")
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customers, key = { it.id }) { cust ->
                            FilterChip(
                                selected = selectedCustomer?.id == cust.id,
                                onClick = { selectedCustomer = cust },
                                label = { Text(cust.name) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val canConfirm = !isBusy && (paymentMethod != PaymentMethod.CREDIT || selectedCustomer != null)
            Button(
                onClick = {
                    onConfirmSale(
                        paymentMethod,
                        if (paymentMethod == PaymentMethod.CREDIT) selectedCustomer else null,
                        parsedDiscount,
                        if (paymentMethod == PaymentMethod.CASH) cashReceived else 0.0
                    )
                },
                enabled = canConfirm,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_sale_button")
            ) {
                Text(
                    text = if (isBusy) "Registrando..." else "Confirmar venta (${formatMoney(finalTotal)})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showQuickAddCustomer) {
        QuickCustomerDialog(
            onDismiss = { showQuickAddCustomer = false },
            onSave = { name, phone ->
                onCreateQuickCustomer(name, phone) { created ->
                    selectedCustomer = created
                    showQuickAddCustomer = false
                }
            }
        )
    }
}

@Composable
private fun QuickCustomerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo cliente fiado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name.trim(), phone.trim()) }, enabled = name.isNotBlank()) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ReceiptDialog(
    receiptText: String,
    savedPrinterAddress: String?,
    savedPrinterName: String?,
    onSavePrinter: (String?, String?) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isPrinting by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinterInfo>?>(null) }
    var pendingForcePicker by remember { mutableStateOf(false) }

    fun loadPrintersAndPrintOrPick(forcePicker: Boolean = false) {
        if (!forcePicker && !savedPrinterAddress.isNullOrBlank()) {
            coroutineScope.launch {
                isPrinting = true
                val res = ReceiptPrinterHelper.printEscPosReceipt(
                    context = context,
                    printerAddress = savedPrinterAddress,
                    receiptText = receiptText
                )
                isPrinting = false
                res.onSuccess {
                    onShowMessage("Ticket enviado a ${savedPrinterName ?: savedPrinterAddress}")
                }.onFailure { err ->
                    onShowMessage(err.localizedMessage ?: "Error de impresión")
                }
            }
            return
        }

        ReceiptPrinterHelper.getPairedPrinters(context)
            .onSuccess { list ->
                if (list.isEmpty()) {
                    onShowMessage("No hay impresoras Bluetooth emparejadas en Ajustes del teléfono.")
                } else {
                    pairedPrinters = list
                }
            }
            .onFailure { err ->
                onShowMessage(err.localizedMessage ?: "No se pudo consultar Bluetooth")
            }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val force = pendingForcePicker
        pendingForcePicker = false
        if (granted) {
            loadPrintersAndPrintOrPick(forcePicker = force)
        } else {
            onShowMessage("Permiso de Bluetooth necesario para imprimir en impresora térmica.")
        }
    }

    fun triggerBluetoothPrint(forcePicker: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !ReceiptPrinterHelper.hasBluetoothConnectPermission(context)
        ) {
            pendingForcePicker = forcePicker
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            loadPrintersAndPrintOrPick(forcePicker = forcePicker)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.img_nande_mercadito_logo),
                    contentDescription = "Ñande Mercadito",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width = 72.dp, height = 46.dp)
                )
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Comprobante de venta")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Comprobante interno — No válido como factura fiscal",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = receiptText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (!savedPrinterAddress.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Impresora: ${savedPrinterName ?: savedPrinterAddress}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = { triggerBluetoothPrint(forcePicker = true) }) {
                            Text("Cambiar", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { triggerBluetoothPrint(forcePicker = false) },
                    enabled = !isPrinting,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPrinting) "Impr..." else "Imprimir")
                }
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, receiptText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Compartir comprobante"))
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Compartir")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )

    if (pairedPrinters != null) {
        AlertDialog(
            onDismissRequest = { pairedPrinters = null },
            icon = { Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Elegir impresora térmica") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    pairedPrinters!!.forEach { printer ->
                        Surface(
                            onClick = {
                                pairedPrinters = null
                                onSavePrinter(printer.address, printer.name)
                                coroutineScope.launch {
                                    isPrinting = true
                                    val res = ReceiptPrinterHelper.printEscPosReceipt(
                                        context = context,
                                        printerAddress = printer.address,
                                        receiptText = receiptText
                                    )
                                    isPrinting = false
                                    res.onSuccess {
                                        onShowMessage("Ticket impreso en ${printer.name}")
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "Error al imprimir")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(printer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(printer.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pairedPrinters = null }) { Text("Cancelar") }
            }
        )
    }
}

fun formatMoney(amount: Double): String = com.example.model.formatGuaranies(amount)

fun formatQty(qty: Double, unit: SaleUnit): String = when (unit) {
    SaleUnit.KG -> String.format(Locale.US, "%.2f kg", qty)
    SaleUnit.UNID -> "${qty.toInt()} unid"
    else -> if (unit.isDecimalPreferred) {
        String.format(Locale.US, "%.2f %s", qty, unit.shortLabel)
    } else if (qty % 1.0 == 0.0) {
        "${qty.toInt()} ${unit.shortLabel}"
    } else {
        String.format(Locale.US, "%.2f %s", qty, unit.shortLabel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresentationPickerSheet(
    product: Product,
    cartItems: List<CartItem>,
    onDismiss: () -> Unit,
    onAddPresentation: (ProductPresentation) -> Unit,
    onDecrementPresentation: (ProductPresentation) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val usedBaseInCart = cartItems
        .filter { it.product.id == product.id }
        .sumOf { it.baseUnitsToDeduct }
    val remainingBaseStock = (product.stock - usedBaseInCart).coerceAtLeast(0.0)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProduceProductImage(
                    suggestedImageKey = product.suggestedImageKey,
                    imageUrl = product.imageUrl,
                    contentDescription = product.name,
                    modifier = Modifier.size(52.dp),
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Stock base restante: ${formatQty(remainingBaseStock, product.unitEnum)} (total ${formatQty(product.stock, product.unitEnum)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Elige la presentación a vender:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            product.presentations.forEach { pres ->
                val inCartQty = cartItems
                    .firstOrNull { it.cartKey == "${product.id}::${pres.id}" }
                    ?.quantity ?: 0.0
                val effectivePrice = product.effectivePresentationPrice(pres)
                val packsRemaining = floor(remainingBaseStock / pres.unitsEquivalent).toInt()
                val canAddOne = remainingBaseStock + 0.0001 >= pres.unitsEquivalent

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (inCartQty > 0.0) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (inCartQty > 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("presentation_option_${pres.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pres.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Descuenta ${if (pres.unitsEquivalent % 1.0 == 0.0) pres.unitsEquivalent.toInt() else pres.unitsEquivalent} ${product.unitEnum.shortLabel} · Disp: $packsRemaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatMoney(effectivePrice),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (inCartQty > 0.0) {
                                    IconButton(
                                        onClick = { onDecrementPresentation(pres) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Quitar ${pres.name}")
                                    }
                                    Text(
                                        text = "${inCartQty.toInt()}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onAddPresentation(pres) },
                                    enabled = canAddOne,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("presentation_add_${pres.id}")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Agregar")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Listo")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosSalesHistorySheet(
    sales: List<StoreTransaction>,
    onDismiss: () -> Unit,
    onReprintReceipt: (StoreTransaction) -> Unit,
    onReturnSale: (StoreTransaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    var pendingVoidTx by remember { mutableStateOf<StoreTransaction?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Historial de ventas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Consulta tickets anteriores o anula una venta con reintegro de stock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            if (sales.isEmpty()) {
                Text(
                    text = "Aún no hay ventas registradas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sales.forEach { tx ->
                    val itemsSummary = tx.parsedItems().joinToString(", ") { li ->
                        val pres = li.presentationName?.let { " ($it)" } ?: ""
                        "${li.quantity.toInt()}× ${li.productName}$pres"
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pos_history_sale_${tx.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = dateFmt.format(Date(tx.createdAtMillis)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatMoney(tx.totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.isReturned) WarningAmber else ProfitGreen
                                )
                            }
                            Text(
                                text = itemsSummary.ifBlank { tx.description },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = buildString {
                                        append(tx.paymentMethodEnum.label)
                                        if (!tx.customerName.isNullOrBlank()) append(" · ${tx.customerName}")
                                        if (tx.isReturned) append(" · ANULADA")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tx.isReturned) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { onReprintReceipt(tx) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("pos_history_ticket_${tx.id}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Ticket")
                                    }
                                    if (!tx.isReturned) {
                                        OutlinedButton(
                                            onClick = { pendingVoidTx = tx },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("pos_history_void_${tx.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Anular", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingVoidTx != null) {
        val target = pendingVoidTx!!
        AlertDialog(
            onDismissRequest = { pendingVoidTx = null },
            title = { Text("¿Anular esta venta?") },
            text = {
                Text("Se reintegrará automáticamente el stock al inventario y se ajustará la deuda del cliente si fue fiado (${formatMoney(target.totalAmount)}).")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReturnSale(target)
                        pendingVoidTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("pos_confirm_void_button")
                ) {
                    Text("Anular venta")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVoidTx = null }) { Text("Cancelar") }
            }
        )
    }
}

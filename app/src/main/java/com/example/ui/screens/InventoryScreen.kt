package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Remove
import com.example.ui.components.NandeBarcodeIcon
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import com.example.model.AuditLogEntry
import com.example.model.CustomCategory
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.SaleUnit
import com.example.model.StoreTransaction
import com.example.model.UiState
import com.example.model.formatExpirationDate
import com.example.model.formatLocalDate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.components.ProduceProductImage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedContainer
import com.example.ui.theme.LocalNandeAppearance
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

private enum class InventorySortOrder(val label: String) {
    NAME_ASC("A–Z"),
    LOWEST_STOCK("Menor stock"),
    HIGHEST_STOCK("Mayor stock"),
    HIGHEST_PRICE("Mayor precio"),
    LOWEST_PRICE("Menor precio"),
    EXPIRING_FIRST("Próx. a vencer")
}

private enum class ExpirationFilter {
    EXPIRING_SOON,
    EXPIRED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryScreen(
    productsState: UiState<List<Product>>,
    customCategories: List<CustomCategory> = emptyList(),
    expiryAlertDays: Int = 7,
    transactionsState: UiState<List<StoreTransaction>> = UiState.Success(emptyList()),
    auditLogsState: UiState<List<AuditLogEntry>> = UiState.Success(emptyList()),
    favoriteProductIds: Set<String> = emptySet(),
    onToggleFavoriteProduct: (String) -> Unit = {},
    onOpenScanner: () -> Unit,
    onOpenAddProduct: () -> Unit,
    onOpenQuickCreate: () -> Unit = {},
    onEditProduct: (Product) -> Unit,
    onDuplicateProduct: (Product) -> Unit = {},
    onAdjustStock: (Product, Double) -> Unit = { _, _ -> },
    onDeleteProduct: ((String) -> Unit)? = null,
    onCreateCustomCategory: ((String, String) -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var selectedCustomCategoryName by remember { mutableStateOf<String?>(null) }
    var onlyLowStock by remember { mutableStateOf(false) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var expirationFilter by remember { mutableStateOf<ExpirationFilter?>(null) }
    var sortOrder by remember { mutableStateOf(InventorySortOrder.NAME_ASC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var historyProduct by remember { mutableStateOf<Product?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<Product?>(null) }

    NandeGradientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (productsState is UiState.Success && productsState.data.isNotEmpty()) {
                    val allProducts = productsState.data
                    val totalStockValue = remember(allProducts) {
                        allProducts.sumOf { (it.salePrice * it.stock).coerceAtLeast(0.0) }
                    }
                    val lowStockCount = remember(allProducts) {
                        allProducts.count { it.lowStock }
                    }
                    val expAlertCount = remember(allProducts, expiryAlertDays) {
                        allProducts.count { it.isExpired() || it.isExpiringSoon(alertDays = expiryAlertDays) }
                    }
                    InventorySummaryCard(
                        totalProducts = allProducts.size,
                        totalValue = totalStockValue,
                        lowStockCount = lowStockCount,
                        expAlertCount = expAlertCount,
                        lowStockFilterActive = onlyLowStock,
                        onToggleLowStockFilter = { onlyLowStock = !onlyLowStock }
                    )
                }

                // Quick Products + Search Bar + Sort Trigger
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenQuickCreate,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inventory_quick_create_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Crear productos rápidos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("inventory_sort_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Ordenar inventario",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sortOrder.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            InventorySortOrder.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        sortOrder = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por nombre, descripción o código...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("inventory_search_input")
                )

                // Category Filters: Todos, Stock Bajo, Built-in categories (NO Abarrotes) + Custom Categories
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null &&
                            selectedCustomCategoryName == null &&
                            !onlyLowStock &&
                            !onlyFavorites &&
                            expirationFilter == null,
                        onClick = {
                            selectedCategory = null
                            selectedCustomCategoryName = null
                            onlyLowStock = false
                            onlyFavorites = false
                            expirationFilter = null
                        },
                        label = { Text("Todos") },
                        modifier = Modifier.testTag("inventory_filter_all")
                    )
                    FilterChip(
                        selected = onlyLowStock,
                        onClick = { onlyLowStock = !onlyLowStock },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Stock Bajo") },
                        modifier = Modifier.testTag("inventory_filter_low_stock")
                    )
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = { onlyFavorites = !onlyFavorites },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Favoritos") },
                        modifier = Modifier.testTag("inventory_filter_favorites")
                    )
                    ProductCategory.entries.forEach { cat ->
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
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("inventory_filter_${cat.name}")
                        )
                    }
                    customCategories.forEach { customCat ->
                        val isSelected = selectedCustomCategoryName.equals(customCat.name, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategory = null
                                selectedCustomCategoryName = if (isSelected) null else customCat.name
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIconHelper.iconForCustomCategory(customCat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(customCat.name) },
                            modifier = Modifier.testTag("inventory_filter_custom_${customCat.id}")
                        )
                    }
                    if (onCreateCustomCategory != null) {
                        AssistChip(
                            onClick = { showAddCategoryDialog = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Categoría") }
                        )
                    }
                }

                // Expiration Quick Filters Row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = expirationFilter == ExpirationFilter.EXPIRING_SOON,
                            onClick = {
                                expirationFilter = if (expirationFilter == ExpirationFilter.EXPIRING_SOON) {
                                    null
                                } else {
                                    ExpirationFilter.EXPIRING_SOON
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (expirationFilter == ExpirationFilter.EXPIRING_SOON) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        WarningAmber
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Por vencer ($expiryAlertDays d)") },
                            modifier = Modifier.testTag("inventory_filter_expiring_soon")
                        )
                    }
                    item {
                        FilterChip(
                            selected = expirationFilter == ExpirationFilter.EXPIRED,
                            onClick = {
                                expirationFilter = if (expirationFilter == ExpirationFilter.EXPIRED) {
                                    null
                                } else {
                                    ExpirationFilter.EXPIRED
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.EventBusy,
                                    contentDescription = null,
                                    tint = if (expirationFilter == ExpirationFilter.EXPIRED) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        ExpenseRed
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Vencidos") },
                            modifier = Modifier.testTag("inventory_filter_expired")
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
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(productsState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    is UiState.Success -> {
                        val filtered = remember(
                            productsState.data,
                            searchQuery,
                            selectedCategory,
                            selectedCustomCategoryName,
                            onlyLowStock,
                            onlyFavorites,
                            favoriteProductIds,
                            expirationFilter,
                            expiryAlertDays,
                            sortOrder
                        ) {
                            val base = productsState.data.filter { product ->
                                val matchesCat = when {
                                    selectedCustomCategoryName != null ->
                                        product.customCategoryName.equals(selectedCustomCategoryName, ignoreCase = true)
                                    selectedCategory != null ->
                                        product.customCategoryName.isNullOrBlank() && product.categoryEnum == selectedCategory
                                    else -> true
                                }
                                val matchesLow = !onlyLowStock || product.lowStock
                                val matchesFav = !onlyFavorites || product.id in favoriteProductIds
                                val matchesExp = when (expirationFilter) {
                                    null -> true
                                    ExpirationFilter.EXPIRING_SOON ->
                                        !product.isExpired() && product.isExpiringSoon(alertDays = expiryAlertDays)
                                    ExpirationFilter.EXPIRED -> product.isExpired()
                                }
                                val q = searchQuery.trim()
                                val matchesQ = q.isEmpty() ||
                                    product.name.contains(q, ignoreCase = true) ||
                                    product.barcode.contains(q, ignoreCase = true) ||
                                    product.description.contains(q, ignoreCase = true) ||
                                    product.presentations.any {
                                        it.barcode.contains(q, ignoreCase = true) ||
                                            it.name.contains(q, ignoreCase = true)
                                    }
                                matchesCat && matchesLow && matchesFav && matchesExp && matchesQ
                            }
                            when (sortOrder) {
                                InventorySortOrder.NAME_ASC -> base.sortedBy { it.name.lowercase() }
                                InventorySortOrder.LOWEST_STOCK -> base.sortedBy { it.stock }
                                InventorySortOrder.HIGHEST_STOCK -> base.sortedByDescending { it.stock }
                                InventorySortOrder.HIGHEST_PRICE -> base.sortedByDescending { it.salePrice }
                                InventorySortOrder.LOWEST_PRICE -> base.sortedBy { it.salePrice }
                                InventorySortOrder.EXPIRING_FIRST -> base.sortedWith(
                                    compareBy<Product> { it.expirationDateMillis == null }
                                        .thenBy { it.expirationDateMillis ?: Long.MAX_VALUE }
                                )
                            }
                        }

                        if (productsState.data.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Inventario vacío", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Escanea un código, crea productos rápidos como cubeta de huevo o Coca-Cola, o agrégalos manualmente.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(onClick = onOpenQuickCreate) {
                                        Icon(Icons.Rounded.Bolt, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rápidos")
                                    }
                                    Button(onClick = onOpenScanner) {
                                        Icon(NandeBarcodeIcon, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Escanear")
                                    }
                                    OutlinedButton(onClick = onOpenAddProduct) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Crear manual")
                                    }
                                }
                            }
                        } else if (filtered.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Sin productos que coincidan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Prueba limpiando la búsqueda o cambiando los filtros activos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategory = null
                                        selectedCustomCategoryName = null
                                        onlyLowStock = false
                                        onlyFavorites = false
                                        expirationFilter = null
                                    }
                                ) {
                                    Text("Limpiar filtros")
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 104.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("inventory_product_list")
                            ) {
                                items(filtered, key = { it.id }) { product ->
                                    InventoryProductRow(
                                        product = product,
                                        customCategories = customCategories,
                                        expiryAlertDays = expiryAlertDays,
                                        isFavorite = product.id in favoriteProductIds,
                                        onToggleFavorite = { onToggleFavoriteProduct(product.id) },
                                        onClick = { onEditProduct(product) },
                                        onDuplicate = { onDuplicateProduct(product) },
                                        onAdjustStock = { delta -> onAdjustStock(product, delta) },
                                        onShowHistory = { historyProduct = product },
                                        onRequestDelete = if (onDeleteProduct != null) {
                                            { pendingDeleteProduct = product }
                                        } else null
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dual FAB: Scan Barcode + Add Manual Product
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                FloatingActionButton(
                    onClick = onOpenScanner,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("inventory_scan_fab")
                ) {
                    Icon(NandeBarcodeIcon, contentDescription = "Escanear código de barras")
                }
                ExtendedFloatingActionButton(
                    onClick = onOpenAddProduct,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Producto") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("inventory_add_fab")
                )
            }
        }
    }

    if (showAddCategoryDialog && onCreateCustomCategory != null) {
        AddCustomCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onSave = { name, iconKey ->
                onCreateCustomCategory(name, iconKey)
                showAddCategoryDialog = false
            }
        )
    }

    if (historyProduct != null) {
        val target = historyProduct!!
        val allTx = (transactionsState as? UiState.Success)?.data ?: emptyList()
        val allAudits = (auditLogsState as? UiState.Success)?.data ?: emptyList()
        ProductMovementHistoryDialog(
            product = target,
            transactions = allTx,
            auditLogs = allAudits,
            onDismiss = { historyProduct = null }
        )
    }

    if (pendingDeleteProduct != null && onDeleteProduct != null) {
        val target = pendingDeleteProduct!!
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            title = { Text("¿Eliminar producto?") },
            text = {
                Text("Se eliminará \"${target.name}\" del inventario de este dispositivo y la nube.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target.id)
                        pendingDeleteProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("inventory_confirm_delete_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun InventorySummaryCard(
    totalProducts: Int,
    totalValue: Double,
    lowStockCount: Int,
    expAlertCount: Int,
    lowStockFilterActive: Boolean,
    onToggleLowStockFilter: () -> Unit
) {
    NandeCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("inventory_summary_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(0.85f)) {
                Text(
                    text = "Productos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$totalProducts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (expAlertCount > 0) {
                    Text(
                        text = "$expAlertCount por vencer",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningAmber
                    )
                }
            }
            Column(modifier = Modifier.weight(1.25f)) {
                Text(
                    text = "Valor en stock",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatMoney(totalValue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Surface(
                onClick = onToggleLowStockFilter,
                shape = RoundedCornerShape(12.dp),
                color = when {
                    lowStockFilterActive -> MaterialTheme.colorScheme.error
                    lowStockCount > 0 -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("inventory_summary_low_stock_chip")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Stock Bajo",
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            lowStockFilterActive -> MaterialTheme.colorScheme.onError
                            lowStockCount > 0 -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    Text(
                        text = "$lowStockCount",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            lowStockFilterActive -> MaterialTheme.colorScheme.onError
                            lowStockCount > 0 -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryProductRow(
    product: Product,
    customCategories: List<CustomCategory>,
    expiryAlertDays: Int,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onAdjustStock: (Double) -> Unit,
    onShowHistory: () -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    val isOutOfStock = product.isOutOfStock
    val isLowStock = product.lowStock
    val isExpired = product.isExpired()
    val isExpiringSoon = !isExpired && product.isExpiringSoon(alertDays = expiryAlertDays)
    val step = product.unitEnum.defaultStep

    val badgeContainer = if (isLowStock) {
        ExpenseRedContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
    }
    val badgeContent = if (isLowStock) {
        ExpenseRed
    } else {
        MaterialTheme.colorScheme.primary
    }
    val stockStatusLabel = when {
        isOutOfStock -> "Agotado: ${formatQty(0.0, product.unitEnum)}"
        isLowStock -> "Stock bajo: ${formatQty(product.stock, product.unitEnum)}"
        else -> "Cantidad: ${formatQty(product.stock, product.unitEnum)}"
    }

    val borderHighlight = when {
        isExpired || isLowStock -> ExpenseRed.copy(alpha = 0.7f)
        isExpiringSoon -> WarningAmber.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    val compact = LocalNandeAppearance.current.compactTables
    NandeCard(
        borderColor = borderHighlight,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(if (compact) 8.dp else 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProduceProductImage(
                    suggestedImageKey = product.suggestedImageKey,
                    imageUrl = product.imageUrl,
                    contentDescription = product.name,
                    modifier = Modifier.size(64.dp),
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = product.displayCategoryLabel(customCategories),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (product.barcode.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = NandeBarcodeIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = product.barcode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (product.description.isNotBlank()) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (product.costPrice > 0.0) {
                            Text(
                                text = "Costo: ${formatMoney(product.costPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Ing: ${formatLocalDate(product.entryDateMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (product.presentations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${product.presentations.size} pres. · " +
                                    product.presentations.joinToString(", ") { it.name },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!product.supplierName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = product.supplierName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val expMillis = product.expirationDateMillis
                    if (expMillis != null) {
                        val daysLeft = product.daysUntilExpiration() ?: 0L
                        val expText = when {
                            isExpired -> "Vencido: ${formatExpirationDate(expMillis)}"
                            isExpiringSoon && daysLeft == 0L -> "Vence HOY: ${formatExpirationDate(expMillis)}"
                            isExpiringSoon -> "Vence en $daysLeft d: ${formatExpirationDate(expMillis)}"
                            else -> "Caduca: ${formatExpirationDate(expMillis)}"
                        }
                        val expColor = when {
                            isExpired -> ExpenseRed
                            isExpiringSoon -> WarningAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val expBg = when {
                            isExpired -> ExpenseRedContainer
                            isExpiringSoon -> WarningAmberContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = expBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("inventory_expiration_${product.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = expColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = expText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isExpired || isExpiringSoon) FontWeight.Bold else FontWeight.Normal,
                                    color = expColor
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatMoney(product.salePrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "/ ${product.unitEnum.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inventory_favorite_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = if (isFavorite) "Quitar de favoritos" else "Marcar favorito",
                                tint = if (isFavorite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = badgeContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("inventory_stock_badge_${product.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            if (isLowStock) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Alerta de stock bajo",
                                    tint = ExpenseRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = stockStatusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isLowStock) FontWeight.Bold else FontWeight.Medium,
                                color = if (isLowStock) badgeContent else ProfitGreen
                            )
                        }
                    }
                    if (isLowStock) {
                        Text(
                            text = "Mínimo recomendado: ${formatQty(product.minStock, product.unitEnum)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseRed,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.testTag("inventory_threshold_text_${product.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onShowHistory,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inventory_history_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Movimientos de ${product.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (onRequestDelete != null) {
                        Surface(
                            onClick = onRequestDelete,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("inventory_delete_${product.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar ${product.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onDuplicate,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inventory_duplicate_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicar ${product.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { onAdjustStock(-step) },
                        enabled = product.stock > 0.0,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inventory_decrement_${product.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Disminuir cantidad de ${product.name}",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { onAdjustStock(step) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inventory_increment_${product.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Aumentar cantidad de ${product.name}",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductMovementHistoryDialog(
    product: Product,
    transactions: List<StoreTransaction>,
    auditLogs: List<AuditLogEntry>,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val matchingAudits = remember(product.id, auditLogs) {
        auditLogs.filter { it.relatedId == product.id }.take(25)
    }
    val matchingTxs = remember(product.id, transactions) {
        transactions.filter { tx ->
            tx.parsedItems().any { it.productId == product.id }
        }.take(25)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Movimientos · ${product.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Stock actual: ${formatQty(product.stock, product.unitEnum)} · Precio: ${formatMoney(product.salePrice)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider()
                if (matchingAudits.isEmpty() && matchingTxs.isEmpty()) {
                    Text(
                        text = "No hay movimientos registrados todavía para este producto.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    matchingTxs.forEach { tx ->
                        val itemsForProd = tx.parsedItems().filter { it.productId == product.id }
                        val qtyText = itemsForProd.joinToString(", ") { li ->
                            val presLabel = li.presentationName?.let { " ($it)" } ?: ""
                            val unitShort = SaleUnit.fromRaw(li.unit).shortLabel
                            "${li.quantity} × $unitShort$presLabel"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${tx.typeEnum.label}${if (tx.isReturned) " (DEVUELTA)" else ""} · $qtyText",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${dateFmt.format(Date(tx.createdAtMillis))} · Total ${formatMoney(tx.totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    matchingAudits.forEach { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = entry.actionEnum.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${entry.title}${if (entry.description.isNotBlank()) " · ${entry.description}" else ""}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = dateFmt.format(Date(entry.createdAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.Supplier
import com.example.model.StoreTransaction
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalNandeAppearance
import com.example.ui.theme.ProfitGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SuppliersScreen(
    suppliersState: UiState<List<Supplier>>,
    productsState: UiState<List<Product>>,
    transactionsState: UiState<List<StoreTransaction>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveSupplier: (
        existingId: String?,
        name: String,
        phone: String,
        address: String,
        suppliedProductsNote: String,
        initialDebt: Double,
        onDone: () -> Unit
    ) -> Unit,
    onRecordStockPurchase: (
        product: Product,
        addedQuantity: Double,
        unitCost: Double,
        supplier: Supplier?,
        onCredit: Boolean,
        paymentMethod: PaymentMethod,
        onDone: () -> Unit
    ) -> Unit,
    onRecordSupplierPayment: (Supplier, Double, PaymentMethod, () -> Unit) -> Unit,
    onDeleteSupplier: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showSupplierDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showPurchaseSheet by remember { mutableStateOf(false) }
    var purchasePreselectedSupplier by remember { mutableStateOf<Supplier?>(null) }
    var payingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var historySupplier by remember { mutableStateOf<Supplier?>(null) }
    var pendingDeleteSupplier by remember { mutableStateOf<Supplier?>(null) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    NandeGradientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            when (suppliersState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(suppliersState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val totalDebt = suppliers.sumOf { it.totalDebt }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("suppliers_screen")
                    ) {
                        NandeCard(
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = "Deuda con proveedores",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatMoney(totalDebt),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (totalDebt > 0.0) ExpenseRed else ProfitGreen
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "${suppliers.size} proveedores",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        purchasePreselectedSupplier = null
                                        showPurchaseSheet = true
                                    },
                                    enabled = products.isNotEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_stock_purchase_button")
                                ) {
                                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (products.isEmpty()) "Primero registra productos en Inventario" else "Registrar entrada de mercadería"
                                    )
                                }
                            }
                        }

                        if (suppliers.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Sin proveedores aún", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Registra tus distribuidores, compras al contado o crédito y lleva control de pagos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(suppliers, key = { it.id }) { supplier ->
                                    SupplierCard(
                                        supplier = supplier,
                                        hasProducts = products.isNotEmpty(),
                                        onPurchase = {
                                            purchasePreselectedSupplier = supplier
                                            showPurchaseSheet = true
                                        },
                                        onPay = { payingSupplier = supplier },
                                        onHistory = { historySupplier = supplier },
                                        onEdit = {
                                            editingSupplier = supplier
                                            showSupplierDialog = true
                                        },
                                        onDelete = { pendingDeleteSupplier = supplier }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = {
                    editingSupplier = null
                    showSupplierDialog = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Proveedor") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_supplier_fab")
            )
        }
    }

    if (showSupplierDialog) {
        SupplierEditorDialog(
            initial = editingSupplier,
            isBusy = isBusy,
            onDismiss = { showSupplierDialog = false },
            onSave = { name, phone, address, note, debt ->
                onSaveSupplier(editingSupplier?.id, name, phone, address, note, debt) {
                    showSupplierDialog = false
                }
            }
        )
    }

    if (showPurchaseSheet && products.isNotEmpty()) {
        StockPurchaseBottomSheet(
            products = products,
            suppliers = suppliers,
            initialSupplier = purchasePreselectedSupplier,
            isBusy = isBusy,
            onDismiss = { showPurchaseSheet = false },
            onConfirm = { product, qty, unitCost, supplier, onCredit, method ->
                onRecordStockPurchase(product, qty, unitCost, supplier, onCredit, method) {
                    showPurchaseSheet = false
                }
            }
        )
    }

    if (payingSupplier != null) {
        val sup = payingSupplier!!
        SupplierPaymentDialog(
            supplier = sup,
            isBusy = isBusy,
            onDismiss = { payingSupplier = null },
            onConfirm = { amount, method ->
                onRecordSupplierPayment(sup, amount, method) {
                    payingSupplier = null
                }
            }
        )
    }

    if (historySupplier != null) {
        val sup = historySupplier!!
        val supTx = remember(transactions, sup.id) {
            transactions.filter { it.supplierId == sup.id }
        }
        SupplierHistoryDialog(
            supplier = sup,
            transactions = supTx,
            onDismiss = { historySupplier = null }
        )
    }

    if (pendingDeleteSupplier != null) {
        val target = pendingDeleteSupplier!!
        AlertDialog(
            onDismissRequest = { pendingDeleteSupplier = null },
            title = { Text("¿Eliminar proveedor?") },
            text = { Text("Se eliminará a \"${target.name}\" de la lista de proveedores.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSupplier(target.id)
                        pendingDeleteSupplier = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSupplier = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupplierCard(
    supplier: Supplier,
    hasProducts: Boolean,
    onPurchase: () -> Unit,
    onPay: () -> Unit,
    onHistory: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val hasDebt = supplier.totalDebt > 0.0
    val compact = LocalNandeAppearance.current.compactTables
    NandeCard(
        borderColor = if (hasDebt) ExpenseRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(if (compact) 10.dp else 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = supplier.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (supplier.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(supplier.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (supplier.address.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(supplier.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (supplier.suppliedProductsNote.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = supplier.suppliedProductsNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatMoney(supplier.totalDebt),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (hasDebt) ExpenseRed else ProfitGreen
                    )
                    Text(
                        text = if (hasDebt) "Por pagar" else "Sin deuda",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar ${supplier.name}", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar ${supplier.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(
                    onClick = onHistory,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Historial")
                }
                if (hasProducts) {
                    OutlinedButton(
                        onClick = onPurchase,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Entrada")
                    }
                }
                if (hasDebt) {
                    Button(
                        onClick = onPay,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pagar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierEditorDialog(
    initial: Supplier?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var address by remember(initial) { mutableStateOf(initial?.address ?: "") }
    var note by remember(initial) { mutableStateOf(initial?.suppliedProductsNote ?: "") }
    var initialDebt by remember(initial) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nuevo proveedor" else "Editar proveedor") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre / Distribuidora *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supplier_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Productos que suministra") },
                    placeholder = { Text("Ej. Bebidas, lácteos, verduras...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial == null) {
                    OutlinedTextField(
                        value = initialDebt,
                        onValueChange = { initialDebt = it },
                        label = { Text("Saldo inicial por pagar (opcional)") },
                        prefix = { Text("₲ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val debt = com.example.model.parseGuaraniesInput(initialDebt)
                    onSave(name.trim(), phone.trim(), address.trim(), note.trim(), debt)
                },
                enabled = name.isNotBlank() && !isBusy,
                modifier = Modifier.testTag("save_supplier_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockPurchaseBottomSheet(
    products: List<Product>,
    suppliers: List<Supplier>,
    initialSupplier: Supplier?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Product, Double, Double, Supplier?, Boolean, PaymentMethod) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedProduct by remember { mutableStateOf(products.first()) }
    var selectedSupplier by remember { mutableStateOf(initialSupplier) }
    var qtyText by remember { mutableStateOf("10") }
    var unitCostText by remember(selectedProduct.id) {
        mutableStateOf(
            com.example.model.formatGuaraniesInput(selectedProduct.costPrice)
        )
    }
    var onCredit by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    val parsedQty = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val parsedUnitCost = com.example.model.parseGuaraniesInput(unitCostText)
    val totalPurchase = com.example.model.roundGuaranies(parsedQty * parsedUnitCost)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Entrada de mercadería", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            Text("Producto a reponer *", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(products, key = { it.id }) { prod ->
                    FilterChip(
                        selected = selectedProduct.id == prod.id,
                        onClick = {
                            selectedProduct = prod
                            if (prod.costPrice > 0.0) {
                                unitCostText = com.example.model.formatGuaraniesInput(prod.costPrice)
                            }
                        },
                        label = { Text("${prod.name} (${formatQty(prod.stock, prod.unitEnum)})") }
                    )
                }
            }

            if (suppliers.isNotEmpty()) {
                Text("Proveedor", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "no_supplier") {
                        FilterChip(
                            selected = selectedSupplier == null,
                            onClick = {
                                selectedSupplier = null
                                onCredit = false
                            },
                            label = { Text("Sin proveedor") }
                        )
                    }
                    items(suppliers, key = { it.id }) { sup ->
                        FilterChip(
                            selected = selectedSupplier?.id == sup.id,
                            onClick = { selectedSupplier = sup },
                            label = { Text(sup.name) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Cantidad (${selectedProduct.unitEnum.shortLabel}) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("purchase_qty_input")
                )
                OutlinedTextField(
                    value = unitCostText,
                    onValueChange = { unitCostText = it },
                    label = { Text("Costo unitario *") },
                    prefix = { Text("₲ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("purchase_cost_input")
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text("Total compra:", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = formatMoney(totalPurchase),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (selectedSupplier != null) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Compra a crédito", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Sumar este monto a la deuda con ${selectedSupplier!!.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = onCredit, onCheckedChange = { onCredit = it })
                }
            }

            if (!onCredit) {
                Text("Método de pago", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.TRANSFER, PaymentMethod.CARD).forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onConfirm(
                        selectedProduct,
                        parsedQty,
                        parsedUnitCost,
                        selectedSupplier,
                        onCredit,
                        if (onCredit) PaymentMethod.CREDIT else paymentMethod
                    )
                },
                enabled = parsedQty > 0.0 && parsedUnitCost >= 0.0 && !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_stock_purchase_button")
            ) {
                Text(if (isBusy) "Registrando..." else "Confirmar entrada (+${formatQty(parsedQty, selectedProduct.unitEnum)})")
            }
        }
    }
}

@Composable
private fun SupplierPaymentDialog(
    supplier: Supplier,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod) -> Unit
) {
    var amountText by remember(supplier.id) {
        mutableStateOf(com.example.model.formatGuaraniesInput(supplier.totalDebt))
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    val parsed = com.example.model.parseGuaraniesInput(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pago a ${supplier.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saldo por pagar: ${formatMoney(supplier.totalDebt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExpenseRed,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monto a pagar") },
                    prefix = { Text("₲ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.TRANSFER, PaymentMethod.CARD).forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsed, method) },
                enabled = parsed > 0.0 && !isBusy
            ) {
                Text("Registrar pago")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun SupplierHistoryDialog(
    supplier: Supplier,
    transactions: List<StoreTransaction>,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Historial · ${supplier.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Deuda pendiente: ${formatMoney(supplier.totalDebt)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (supplier.totalDebt > 0.0) ExpenseRed else ProfitGreen
                )
                HorizontalDivider()
                if (transactions.isEmpty()) {
                    Text(
                        text = "Sin compras ni pagos registrados para este proveedor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    transactions.forEach { tx ->
                        val isPay = tx.typeEnum == TransactionType.SUPPLIER_PAYMENT
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.description, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${tx.typeEnum.label} · ${tx.paymentMethodEnum.label} · ${dateFmt.format(Date(tx.createdAtMillis))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatMoney(tx.totalAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPay) ProfitGreen else ExpenseRed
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

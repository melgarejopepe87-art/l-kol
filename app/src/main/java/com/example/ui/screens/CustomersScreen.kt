package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Customer
import com.example.model.PaymentMethod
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
fun CustomersScreen(
    customersState: UiState<List<Customer>>,
    transactionsState: UiState<List<StoreTransaction>> = UiState.Success(emptyList()),
    isBusy: Boolean,
    onSaveCustomer: (existingId: String?, name: String, phone: String, documentId: String, initialDebt: Double, onDone: () -> Unit) -> Unit,
    onRecordPayment: (Customer, Double, PaymentMethod, () -> Unit) -> Unit,
    onDeleteCustomer: (String) -> Unit
) {
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var paymentCustomer by remember { mutableStateOf<Customer?>(null) }
    var historyCustomer by remember { mutableStateOf<Customer?>(null) }
    var pendingDeleteCustomer by remember { mutableStateOf<Customer?>(null) }

    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    NandeGradientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            when (customersState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(customersState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val customers = customersState.data
                    val totalReceivable = customers.sumOf { it.totalDebt }

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Total Fiados Header Card
                        NandeCard(
                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Total por cobrar (Fiados)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = formatMoney(totalReceivable),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "${customers.count { it.totalDebt > 0.0 }} deudores",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (customers.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Sin clientes registrados", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Lleva el control de fiados, documentos y abonos de tus vecinos y clientes frecuentes.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(customers, key = { it.id }) { customer ->
                                    CustomerDebtCard(
                                        customer = customer,
                                        onEditClick = {
                                            editingCustomer = customer
                                            showEditorDialog = true
                                        },
                                        onHistoryClick = { historyCustomer = customer },
                                        onPayClick = { paymentCustomer = customer },
                                        onDeleteClick = { pendingDeleteCustomer = customer }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showEditorDialog = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Cliente") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_customer_fab")
            )
        }
    }

    if (showEditorDialog) {
        CustomerEditorDialog(
            initial = editingCustomer,
            isBusy = isBusy,
            onDismiss = { showEditorDialog = false },
            onSave = { name, phone, documentId, initialDebt ->
                onSaveCustomer(editingCustomer?.id, name, phone, documentId, initialDebt) {
                    showEditorDialog = false
                }
            }
        )
    }

    if (paymentCustomer != null) {
        DebtPaymentDialog(
            customer = paymentCustomer!!,
            isBusy = isBusy,
            onDismiss = { paymentCustomer = null },
            onConfirm = { amount, method ->
                onRecordPayment(paymentCustomer!!, amount, method) {
                    paymentCustomer = null
                }
            }
        )
    }

    if (historyCustomer != null) {
        val target = historyCustomer!!
        val customerTx = remember(allTransactions, target.id) {
            allTransactions.filter { it.customerId == target.id }
        }
        CustomerHistoryDialog(
            customer = target,
            transactions = customerTx,
            onDismiss = { historyCustomer = null }
        )
    }

    if (pendingDeleteCustomer != null) {
        val target = pendingDeleteCustomer!!
        AlertDialog(
            onDismissRequest = { pendingDeleteCustomer = null },
            title = { Text("¿Eliminar cliente?") },
            text = { Text("Se eliminará a \"${target.name}\" de la lista de clientes.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer(target.id)
                        pendingDeleteCustomer = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCustomer = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerDebtCard(
    customer: Customer,
    onEditClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPayClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val hasDebt = customer.totalDebt > 0.0
    val compact = LocalNandeAppearance.current.compactTables

    NandeCard(
        borderColor = if (hasDebt) ExpenseRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(if (compact) 10.dp else 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = customer.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (customer.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = customer.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (customer.documentId.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Doc: ${customer.documentId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatMoney(customer.totalDebt),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (hasDebt) ExpenseRed else ProfitGreen
                    )
                    Text(
                        text = if (hasDebt) "Saldo pendiente" else "Al día",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar ${customer.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar cliente",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onHistoryClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("customer_history_${customer.id}")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Historial")
                }
                if (hasDebt) {
                    OutlinedButton(
                        onClick = {
                            val reminder = "Hola ${customer.name}, te saludamos de Ñande Mercadito. Tu saldo pendiente es de ${formatMoney(customer.totalDebt)}. ¡Gracias por tu preferencia!"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, reminder)
                            }
                            context.startActivity(Intent.createChooser(intent, "Enviar recordatorio"))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cobrar")
                    }
                    Button(
                        onClick = onPayClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("customer_pay_${customer.id}")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Abonar")
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerEditorDialog(
    initial: Customer?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var documentId by remember(initial) { mutableStateOf(initial?.documentId ?: "") }
    var initialDebt by remember(initial) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nuevo cliente" else "Editar cliente") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre completo *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono / WhatsApp") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = documentId,
                    onValueChange = { documentId = it },
                    label = { Text("Documento / CI / DNI (opcional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_doc_input")
                )
                if (initial == null) {
                    OutlinedTextField(
                        value = initialDebt,
                        onValueChange = { initialDebt = it },
                        label = { Text("Saldo inicial (opcional)") },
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
                    onSave(name.trim(), phone.trim(), documentId.trim(), debt)
                },
                enabled = name.isNotBlank() && !isBusy,
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebtPaymentDialog(
    customer: Customer,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod) -> Unit
) {
    var amountText by remember(customer.id) {
        mutableStateOf(com.example.model.formatGuaraniesInput(customer.totalDebt))
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    val parsed = com.example.model.parseGuaraniesInput(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Abono de ${customer.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Deuda actual: ${formatMoney(customer.totalDebt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ExpenseRed
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monto a abonar") },
                    prefix = { Text("₲ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { amountText = com.example.model.formatGuaraniesInput(customer.totalDebt / 2.0) },
                        label = { Text("50%") }
                    )
                    AssistChip(
                        onClick = { amountText = com.example.model.formatGuaraniesInput(customer.totalDebt) },
                        label = { Text("Saldar total") }
                    )
                }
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
                Text("Registrar abono")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CustomerHistoryDialog(
    customer: Customer,
    transactions: List<StoreTransaction>,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Historial · ${customer.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Saldo pendiente actual: ${formatMoney(customer.totalDebt)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (customer.totalDebt > 0.0) ExpenseRed else ProfitGreen
                )
                HorizontalDivider()
                if (transactions.isEmpty()) {
                    Text(
                        text = "No hay movimientos registrados todavía para este cliente.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    transactions.forEach { tx ->
                        val isPay = tx.typeEnum == TransactionType.DEBT_PAYMENT || tx.typeEnum == TransactionType.RETURN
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
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${tx.typeEnum.label} · ${dateFmt.format(Date(tx.createdAtMillis))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = (if (isPay) "-" else "+") + formatMoney(tx.totalAmount),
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

package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BalancePeriod
import com.example.model.PaymentMethod
import com.example.model.StoreTransaction
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.formatExpirationDate
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.components.NandeRevenueProfitBarChart
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedContainer
import com.example.ui.theme.LocalNandeAppearance
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.viewmodel.BalanceSummary
import com.example.viewmodel.ChartBucket
import com.example.viewmodel.StoreViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class BalanceChartGranularity(val label: String) {
    DAILY("Diario"),
    WEEKLY("Semanal"),
    MONTHLY("Mensual")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceScreen(
    transactionsState: UiState<List<StoreTransaction>>,
    allTransactionsState: UiState<List<StoreTransaction>> = transactionsState,
    summary: BalanceSummary,
    selectedPeriod: BalancePeriod,
    customDateRange: Pair<Long, Long>? = null,
    isBusy: Boolean,
    onSelectPeriod: (BalancePeriod) -> Unit,
    onSelectCustomDateRange: (Long, Long) -> Unit = { _, _ -> },
    onRecordExpense: (Double, String, PaymentMethod, () -> Unit) -> Unit,
    onReturnSale: (StoreTransaction) -> Unit = {},
    onInspectReceipt: (StoreTransaction) -> Unit = {},
    onDeleteTransaction: (String) -> Unit
) {
    var showExpenseSheet by remember { mutableStateOf(false) }
    var chartMode by remember { mutableStateOf(BalanceChartGranularity.DAILY) }
    var pendingReturnTx by remember { mutableStateOf<StoreTransaction?>(null) }
    var pendingDeleteTxId by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var tempStartMillis by remember { mutableStateOf<Long?>(null) }

    val allTransactions = (allTransactionsState as? UiState.Success)?.data ?: emptyList()
    val chartBuckets = remember(allTransactions, chartMode) {
        buildChartBuckets(allTransactions, chartMode)
    }

    val periodLabel = if (customDateRange != null) {
        "${formatExpirationDate(customDateRange.first)} – ${formatExpirationDate(customDateRange.second)}"
    } else {
        selectedPeriod.label
    }

    NandeGradientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("balance_screen")
            ) {
                // Period + Custom Range Selector
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        BalancePeriod.entries.forEach { period ->
                            FilterChip(
                                selected = customDateRange == null && selectedPeriod == period,
                                onClick = { onSelectPeriod(period) },
                                label = { Text(period.label) },
                                modifier = Modifier.testTag("balance_period_${period.name}")
                            )
                        }
                        FilterChip(
                            selected = customDateRange != null,
                            onClick = { showStartDatePicker = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    if (customDateRange != null) {
                                        "${formatExpirationDate(customDateRange.first)} - ${formatExpirationDate(customDateRange.second)}"
                                    } else {
                                        "Rango fechas"
                                    }
                                )
                            },
                            modifier = Modifier.testTag("balance_custom_range_chip")
                        )
                    }
                }

                // Hero Net Profit Card + Clear Financial Separation (Ingresos vs Costos vs Ganancias)
                item {
                    val appearance = LocalNandeAppearance.current
                    val profitColor = appearance.profitColor
                    val expenseColor = appearance.expenseColor
                    NandeCard(
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("balance_hero_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Ganancias netas ($periodLabel)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatMoney(summary.netProfit),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.netProfit >= 0.0) profitColor else expenseColor,
                                    modifier = Modifier.testTag("balance_net_profit_text")
                                )
                                Text(
                                    text = "Ingresos − Costos vendidos − Gastos del negocio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BalanceMetricPill(
                                        label = "Ingresos",
                                        amount = formatMoney(summary.totalSales),
                                        accent = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BalanceMetricPill(
                                        label = "Costos prod.",
                                        amount = formatMoney(summary.totalCogs),
                                        accent = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BalanceMetricPill(
                                        label = "Ganancia bruta",
                                        amount = formatMoney(summary.grossProfit),
                                        accent = profitColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BalanceMetricPill(
                                        label = "Gastos",
                                        amount = formatMoney(summary.totalExpenses),
                                        accent = expenseColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (summary.totalDiscounts > 0.0 || summary.totalPurchases > 0.0 || summary.totalDebtPayments > 0.0 || summary.totalReturns > 0.0) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = buildString {
                                            append("Abonos: ${formatMoney(summary.totalDebtPayments)}")
                                            append(" · Compras: ${formatMoney(summary.totalPurchases)}")
                                            if (summary.totalDiscounts > 0.0) append(" · Desc: ${formatMoney(summary.totalDiscounts)}")
                                            if (summary.totalReturns > 0.0) append(" · Devol: ${formatMoney(summary.totalReturns)}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Chart Section with Daily / Weekly / Monthly Switch
                item {
                    NandeCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Ingresos vs Ganancia neta",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BalanceChartGranularity.entries.forEach { mode ->
                                    FilterChip(
                                        selected = chartMode == mode,
                                        onClick = { chartMode = mode },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("balance_chart_${mode.name}")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            NandeRevenueProfitBarChart(buckets = chartBuckets)
                        }
                    }
                }

                item {
                    Text(
                        text = "Movimientos ($periodLabel)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                when (transactionsState) {
                    is UiState.Loading -> {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(transactionsState.message, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    is UiState.Success -> {
                        if (transactionsState.data.isEmpty()) {
                            item {
                                NandeCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Receipt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Sin movimientos en este período",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Tus ventas, gastos, compras y abonos aparecerán aquí.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(transactionsState.data, key = { it.id }) { tx ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    TransactionRow(
                                        transaction = tx,
                                        onInspectReceipt = { onInspectReceipt(tx) },
                                        onRequestReturn = { pendingReturnTx = tx },
                                        onDelete = { pendingDeleteTxId = tx.id }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = { showExpenseSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Registrar Gasto") },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_expense_fab")
            )
        }
    }

    if (showExpenseSheet) {
        ExpenseBottomSheet(
            isBusy = isBusy,
            onDismiss = { showExpenseSheet = false },
            onSave = { amount, description, method ->
                onRecordExpense(amount, description, method) {
                    showExpenseSheet = false
                }
            }
        )
    }

    if (pendingReturnTx != null) {
        val target = pendingReturnTx!!
        AlertDialog(
            onDismissRequest = { pendingReturnTx = null },
            icon = { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
            title = { Text("Registrar devolución") },
            text = {
                Text("¿Confirmas devolver esta venta de ${formatMoney(target.totalAmount)}? Se reintegrará automáticamente el stock al inventario y se ajustará la deuda si fue fiado.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReturnSale(target)
                        pendingReturnTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirmar devolución")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReturnTx = null }) { Text("Cancelar") }
            }
        )
    }

    if (pendingDeleteTxId != null) {
        val targetId = pendingDeleteTxId!!
        AlertDialog(
            onDismissRequest = { pendingDeleteTxId = null },
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("Se eliminará este registro del historial del balance. Esta acción no reintegra stock automáticamente (usa Devolver para anular una venta).") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(targetId)
                        pendingDeleteTxId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTxId = null }) { Text("Cancelar") }
            }
        )
    }

    if (showStartDatePicker) {
        val startState = rememberDatePickerState(
            initialSelectedDateMillis = customDateRange?.first ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        tempStartMillis = startState.selectedDateMillis ?: System.currentTimeMillis()
                        showStartDatePicker = false
                        showEndDatePicker = true
                    }
                ) { Text("Siguiente (Hasta)") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = startState)
        }
    }

    if (showEndDatePicker) {
        val endState = rememberDatePickerState(
            initialSelectedDateMillis = customDateRange?.second ?: (tempStartMillis ?: System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = tempStartMillis ?: System.currentTimeMillis()
                        val e = endState.selectedDateMillis ?: s
                        onSelectCustomDateRange(s, e)
                        showEndDatePicker = false
                    }
                ) { Text("Aplicar rango") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = endState)
        }
    }
}

@Composable
private fun BalanceMetricPill(
    label: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TransactionRow(
    transaction: StoreTransaction,
    onInspectReceipt: () -> Unit,
    onRequestReturn: () -> Unit,
    onDelete: () -> Unit
) {
    val type = transaction.typeEnum
    val isOutflow = type in setOf(
        TransactionType.EXPENSE,
        TransactionType.PURCHASE,
        TransactionType.RETURN,
        TransactionType.SUPPLIER_PAYMENT
    )
    val badgeBg = when {
        transaction.isReturned || type == TransactionType.RETURN -> WarningAmberContainer
        isOutflow -> ExpenseRedContainer
        else -> ProfitGreenContainer
    }
    val badgeTint = when {
        transaction.isReturned || type == TransactionType.RETURN -> WarningAmber
        isOutflow -> ExpenseRed
        else -> ProfitGreen
    }
    val icon = when (type) {
        TransactionType.SALE -> Icons.Rounded.ArrowUpward
        TransactionType.DEBT_PAYMENT -> Icons.Rounded.Payments
        TransactionType.PURCHASE, TransactionType.SUPPLIER_PAYMENT -> Icons.Rounded.LocalShipping
        TransactionType.RETURN -> Icons.AutoMirrored.Rounded.Undo
        TransactionType.EXPENSE -> Icons.Rounded.ArrowDownward
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    val compact = LocalNandeAppearance.current.compactTables

    NandeCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.description,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${type.label} · ${transaction.paymentMethodEnum.label} · ${dateFormatter.format(Date(transaction.createdAtMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (type == TransactionType.SALE && !transaction.isReturned) {
                    Text(
                        text = "Ganancia bruta: ${formatMoney(transaction.grossProfit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (transaction.isReturned) {
                    Text(
                        text = "VENTA DEVUELTA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = WarningAmber
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isOutflow) "-" else "+") + formatMoney(transaction.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeTint
                )
                Row {
                    if (type == TransactionType.SALE) {
                        IconButton(
                            onClick = onInspectReceipt,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("balance_receipt_${transaction.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = "Ver comprobante",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (type == TransactionType.SALE && !transaction.isReturned) {
                        IconButton(
                            onClick = onRequestReturn,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("return_sale_${transaction.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Devolver venta",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar movimiento",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun buildChartBuckets(
    transactions: List<StoreTransaction>,
    mode: BalanceChartGranularity
): List<ChartBucket> {
    val dayFmt = SimpleDateFormat("dd/MM", Locale.US)
    val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())

    return when (mode) {
        BalanceChartGranularity.DAILY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -6)
            }
            (0 until 7).map {
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 1)
                val end = cal.timeInMillis - 1L
                val slice = transactions.filter { it.createdAtMillis in start..end }
                val s = StoreViewModel.computeBalanceSummary(slice)
                ChartBucket(dayFmt.format(Date(start)), s.totalSales, s.netProfit, s.totalExpenses)
            }
        }
        BalanceChartGranularity.WEEKLY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -27)
            }
            (0 until 4).map { idx ->
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 7)
                val end = cal.timeInMillis - 1L
                val slice = transactions.filter { it.createdAtMillis in start..end }
                val s = StoreViewModel.computeBalanceSummary(slice)
                ChartBucket("Sem ${idx + 1}", s.totalSales, s.netProfit, s.totalExpenses)
            }
        }
        BalanceChartGranularity.MONTHLY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, -5)
            }
            (0 until 6).map {
                val start = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                val end = cal.timeInMillis - 1L
                val slice = transactions.filter { it.createdAtMillis in start..end }
                val s = StoreViewModel.computeBalanceSummary(slice)
                ChartBucket(monthFmt.format(Date(start)).take(3), s.totalSales, s.netProfit, s.totalExpenses)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpenseBottomSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double, String, PaymentMethod) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    val parsedAmount = com.example.model.parseGuaraniesInput(amountText)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Registrar gasto del negocio", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Monto *") },
                prefix = { Text("₲ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Concepto *") },
                placeholder = { Text("Ej. Electricidad, bolsas, flete, alquiler...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_description_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text("Conceptos rápidos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bolsas / Empaques", "Flete / Transporte", "Luz / Agua", "Limpieza local", "Varios").forEach { tag ->
                    FilterChip(
                        selected = description == tag,
                        onClick = { description = tag },
                        label = { Text(tag) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Pagado con", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PaymentMethod.CASH, PaymentMethod.TRANSFER, PaymentMethod.CARD).forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = { onSave(parsedAmount, description.trim(), paymentMethod) },
                enabled = parsedAmount > 0.0 && description.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_expense_button")
            ) {
                Text(if (isBusy) "Guardando..." else "Guardar gasto")
            }
        }
    }
}

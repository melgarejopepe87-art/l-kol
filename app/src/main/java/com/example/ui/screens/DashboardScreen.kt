package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.ui.components.NandeBarcodeIcon
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SmartAlert
import com.example.model.StoreSettings
import com.example.model.StoreTransaction
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.components.NandeKpiTile
import com.example.ui.components.NandeRevenueProfitBarChart
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.DashboardMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    alerts: List<SmartAlert>,
    settings: StoreSettings,
    username: String,
    onNavigateToPos: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onOpenQuickCreate: () -> Unit,
    onOpenScanner: () -> Unit,
    onNavigateToBalance: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToSuppliers: (() -> Unit)? = null,
    onNavigateToAlerts: () -> Unit,
    onNavigateToAudit: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onInspectSale: (StoreTransaction) -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    NandeGradientBackground {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_screen")
        ) {
            item {
                Column {
                    Text(
                        text = "Panel Principal · ${settings.storeName}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Hola $username, aquí tienes el resumen en tiempo real de tu negocio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Primary Sales & Net Profit Metrics (Today + Month)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NandeKpiTile(
                            title = "Ventas de hoy",
                            value = formatMoney(metrics.todaySales),
                            subtitle = "Ingresos del día",
                            icon = Icons.Rounded.PointOfSale,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToBalance
                        )
                        NandeKpiTile(
                            title = "Ganancias de hoy",
                            value = formatMoney(metrics.todayProfit),
                            subtitle = "Ganancia neta hoy",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = if (metrics.todayProfit >= 0.0) ProfitGreen else ExpenseRed,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToBalance
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NandeKpiTile(
                            title = "Ventas del mes",
                            value = formatMoney(metrics.monthSales),
                            subtitle = "Ingresos mensuales",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToBalance
                        )
                        NandeKpiTile(
                            title = "Ganancias del mes",
                            value = formatMoney(metrics.monthProfit),
                            subtitle = "Ganancia neta mes",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = if (metrics.monthProfit >= 0.0) ProfitGreen else ExpenseRed,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToBalance
                        )
                    }
                }
            }

            // Inventory & Debt Counters
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NandeKpiTile(
                        title = "Productos",
                        value = "${metrics.totalProducts}",
                        subtitle = if (metrics.outOfStockCount > 0) "${metrics.outOfStockCount} agotado(s)" else "Registrados",
                        icon = Icons.Rounded.Inventory2,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToInventory
                    )
                    NandeKpiTile(
                        title = "Stock bajo",
                        value = "${metrics.lowStockCount + metrics.outOfStockCount}",
                        subtitle = "Por reponer",
                        icon = Icons.Rounded.WarningAmber,
                        accentColor = if (metrics.lowStockCount + metrics.outOfStockCount > 0) ExpenseRed else ProfitGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAlerts
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NandeKpiTile(
                        title = "Por vencer / Venc.",
                        value = "${metrics.expiringSoonCount + metrics.expiredCount}",
                        subtitle = if (metrics.expiredCount > 0) "${metrics.expiredCount} vencido(s)" else "Próx. ${settings.expiryAlertDays} días",
                        icon = Icons.Rounded.CalendarMonth,
                        accentColor = if (metrics.expiredCount > 0) ExpenseRed else WarningAmber,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAlerts
                    )
                    NandeKpiTile(
                        title = "Deudas pendientes",
                        value = formatMoney(metrics.pendingCustomerDebt),
                        subtitle = "Clientes (Fiados)",
                        icon = Icons.Rounded.Groups,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToCustomers
                    )
                }
            }

            // Priority Smart Alert Banner
            if (alerts.isNotEmpty()) {
                item {
                    NandeCard(
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                        onClick = onNavigateToAlerts
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${alerts.size} alerta(s) inteligente(s) activa(s)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = alerts.first().title + " · " + alerts.first().subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = onNavigateToAlerts) {
                                Text("Ver")
                            }
                        }
                    }
                }
            }

            // 7-Day Revenue & Profit Chart
            item {
                NandeCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Rendimiento últimos 7 días",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onNavigateToBalance) {
                                Text("Ver balance")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        NandeRevenueProfitBarChart(buckets = metrics.last7DaysChart)
                    }
                }
            }

            // Quick Actions
            item {
                NandeCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Accesos rápidos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickShortcutChip("Nueva venta", Icons.Rounded.PointOfSale, MaterialTheme.colorScheme.primary, onNavigateToPos)
                            QuickShortcutChip("Escanear", NandeBarcodeIcon, MaterialTheme.colorScheme.primary, onOpenScanner)
                            QuickShortcutChip("Productos rápidos", Icons.Rounded.Bolt, MaterialTheme.colorScheme.secondary, onOpenQuickCreate)
                            QuickShortcutChip("Inventario", Icons.Rounded.Inventory2, MaterialTheme.colorScheme.primary, onNavigateToInventory)
                            if (onNavigateToSuppliers != null) {
                                QuickShortcutChip("Proveedores", Icons.Rounded.LocalShipping, MaterialTheme.colorScheme.secondary, onNavigateToSuppliers)
                            }
                            QuickShortcutChip("Alertas (${alerts.size})", Icons.Rounded.NotificationsActive, WarningAmber, onNavigateToAlerts)
                            QuickShortcutChip("Auditoría", Icons.Rounded.History, MaterialTheme.colorScheme.primary, onNavigateToAudit)
                            QuickShortcutChip("Configuración", Icons.Rounded.Settings, MaterialTheme.colorScheme.onSurfaceVariant, onNavigateToSettings)
                        }
                    }
                }
            }

            // Latest Sales
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Últimas ventas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onNavigateToBalance) {
                        Text("Historial")
                    }
                }
            }

            if (metrics.recentSales.isEmpty()) {
                item {
                    NandeCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Receipt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Aún no hay ventas registradas. ¡Empieza desde Vender!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(metrics.recentSales, key = { it.id }) { sale ->
                    NandeCard(onClick = { onInspectSale(sale) }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = sale.description.ifBlank { "Venta" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatMoney(sale.totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sale.isReturned) ExpenseRed else ProfitGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${sale.paymentMethodEnum.label}${if (sale.isReturned) " · DEVUELTA" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dateFormatter.format(Date(sale.createdAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        },
        label = { Text(label) },
        border = AssistChipDefaults.assistChipBorder(
            enabled = true,
            borderColor = tint.copy(alpha = 0.35f)
        )
    )
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AuditAction
import com.example.model.AuditLogEntry
import com.example.model.SmartAlert
import com.example.model.SmartAlertType
import com.example.model.UiState
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalNandeAppearance
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmartAlertsScreen(
    alerts: List<SmartAlert>,
    onBack: () -> Unit,
    onSelectProductAlert: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedFilter by remember { mutableStateOf<SmartAlertType?>(null) }
    val filtered = remember(alerts, selectedFilter) {
        if (selectedFilter == null) alerts else alerts.filter { it.type == selectedFilter }
    }

    NandeGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("smart_alerts_screen")
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all_alerts") {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("Todas (${alerts.size})") }
                    )
                }
                items(SmartAlertType.entries, key = { it.name }) { type ->
                    val count = alerts.count { it.type == type }
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = if (selectedFilter == type) null else type },
                        label = { Text("${type.label} ($count)") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = ProfitGreen,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Todo en orden",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "No hay productos con alertas en este filtro.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { alert ->
                        val accent = when (alert.type) {
                            SmartAlertType.EXPIRED, SmartAlertType.OUT_OF_STOCK -> ExpenseRed
                            SmartAlertType.EXPIRING_SOON, SmartAlertType.LOW_STOCK -> WarningAmber
                            SmartAlertType.NEEDS_RESTOCK -> MaterialTheme.colorScheme.primary
                        }
                        val icon = when (alert.type) {
                            SmartAlertType.EXPIRED, SmartAlertType.EXPIRING_SOON -> Icons.Rounded.CalendarMonth
                            SmartAlertType.OUT_OF_STOCK -> Icons.Rounded.ErrorOutline
                            SmartAlertType.LOW_STOCK -> Icons.Rounded.WarningAmber
                            SmartAlertType.NEEDS_RESTOCK -> Icons.Rounded.Inventory2
                        }
                        val compact = LocalNandeAppearance.current.compactTables
                        NandeCard(
                            borderColor = accent.copy(alpha = 0.55f),
                            onClick = { onSelectProductAlert(alert.productId) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(if (compact) 10.dp else 14.dp)
                            ) {
                                Surface(
                                    color = accent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = alert.type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = alert.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = alert.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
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
}

@Composable
fun AuditLogScreen(
    auditState: UiState<List<AuditLogEntry>>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedAction by remember { mutableStateOf<AuditAction?>(null) }
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()) }

    NandeGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("audit_log_screen")
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all_audit_actions") {
                    FilterChip(
                        selected = selectedAction == null,
                        onClick = { selectedAction = null },
                        label = { Text("Todo") }
                    )
                }
                items(AuditAction.entries, key = { it.name }) { action ->
                    FilterChip(
                        selected = selectedAction == action,
                        onClick = { selectedAction = if (selectedAction == action) null else action },
                        label = { Text(action.label) }
                    )
                }
            }

            when (auditState) {
                is UiState.Loading -> Unit
                is UiState.Error -> {
                    Text(
                        text = auditState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
                is UiState.Success -> {
                    val itemsList = remember(auditState.data, selectedAction) {
                        if (selectedAction == null) auditState.data else auditState.data.filter { it.actionEnum == selectedAction }
                    }
                    if (itemsList.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Sin registros aún", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Cada alta, edición, venta, devolución o entrada de stock se registrará automáticamente aquí.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(itemsList, key = { it.id }) { entry ->
                                val compact = LocalNandeAppearance.current.compactTables
                                NandeCard {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(if (compact) 10.dp else 14.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(8.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = entry.actionEnum.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = formatter.format(Date(entry.createdAtMillis)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (entry.description.isNotBlank()) {
                                                Text(
                                                    text = entry.description,
                                                    style = MaterialTheme.typography.bodySmall,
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
            }
        }
    }
}

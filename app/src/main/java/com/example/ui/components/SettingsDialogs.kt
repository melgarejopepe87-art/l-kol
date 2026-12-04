package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.AppUpdateDownloadState
import com.example.data.AppUpdateInfo
import com.example.data.AppUpdateManager
import com.example.data.ConnectedDevice
import com.example.data.PairedPrinterInfo
import com.example.data.ReceiptPrinterHelper
import com.example.data.SyncStatus
import com.example.model.CurrencyMigrationFactorOption
import com.example.model.LegacyCurrencyCandidate
import com.example.model.SaleUnit
import com.example.model.formatGuaranies
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun LogoutConfirmationDialog(
    ownerName: String = "Daisy Mabel",
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("¿Cerrar sesión?") },
        text = {
            Text(
                text = "¿Seguro que deseas cerrar la sesión de $ownerName? Tus productos, ventas, clientes y configuraciones del negocio permanecerán guardados sin perderse.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_logout_button")
            ) {
                Text("Confirmar cierre")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_logout_button")
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    onSubmitChange: suspend (currentPass: String, newPass: String) -> Result<Unit>,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Cambiar contraseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cuenta principal: Daisy Mabel (usuario: Daisy)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it; errorMsg = null },
                    label = { Text("Contraseña actual *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("current_password_input")
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; errorMsg = null },
                    label = { Text("Nueva contraseña (mín. 4) *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_password_input")
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; errorMsg = null },
                    label = { Text("Repetir nueva contraseña *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_password_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPass.trim() != confirmPass.trim()) {
                        errorMsg = "Las nuevas contraseñas no coinciden."
                        return@Button
                    }
                    isSaving = true
                    scope.launch {
                        val res = onSubmitChange(currentPass, newPass)
                        isSaving = false
                        res.onSuccess { onSuccess() }
                            .onFailure { errorMsg = it.localizedMessage ?: "No se pudo actualizar" }
                    }
                },
                enabled = !isSaving && currentPass.isNotBlank() && newPass.isNotBlank(),
                modifier = Modifier.testTag("save_password_button")
            ) {
                Text(if (isSaving) "Guardando..." else "Actualizar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun AppLockPinDialog(
    currentlyEnabled: Boolean,
    onSavePin: suspend (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pinText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Bloqueo rápido con PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Protege la apertura de Ñande Mercadito con un PIN numérico de 4 a 6 dígitos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinText,
                    onValueChange = { raw ->
                        pinText = raw.filter { it.isDigit() }.take(6)
                        errorMsg = null
                    },
                    label = { Text("Nuevo PIN (4-6 dígitos)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_lock_pin_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (currentlyEnabled) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                onSavePin(null)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Desactivar bloqueo por PIN", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinText.length < 4) {
                        errorMsg = "Ingresa al menos 4 dígitos."
                    } else {
                        scope.launch {
                            onSavePin(pinText)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_app_lock_pin_button")
            ) {
                Text("Activar PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun BluetoothPrinterPickerDialog(
    savedAddress: String?,
    onSelectPrinter: (address: String, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var printers by remember { mutableStateOf<List<PairedPrinterInfo>>(emptyList()) }
    var statusError by remember { mutableStateOf<String?>(null) }

    fun scanPrinters() {
        ReceiptPrinterHelper.getPairedPrinters(context)
            .onSuccess {
                printers = it
                statusError = null
            }
            .onFailure { err ->
                statusError = err.localizedMessage ?: "No se pudo consultar Bluetooth"
            }
    }

    val btLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scanPrinters() else statusError = "Permiso Bluetooth denegado."
    }

    LaunchedEffect(Unit) {
        if (ReceiptPrinterHelper.hasBluetoothConnectPermission(context)) {
            scanPrinters()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Impresoras Bluetooth vinculadas") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (statusError != null) {
                    Text(
                        text = statusError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (!ReceiptPrinterHelper.hasBluetoothConnectPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(onClick = { btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }) {
                            Text("Conceder permiso Bluetooth")
                        }
                    }
                } else if (printers.isEmpty()) {
                    Text(
                        text = "No se encontraron impresoras emparejadas en los ajustes Bluetooth del teléfono. Empareja tu impresora térmica primero y vuelve a intentar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    printers.forEach { printer ->
                        val isSaved = printer.address == savedAddress
                        Surface(
                            onClick = { onSelectPrinter(printer.address, printer.name) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSaved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (isSaved) 1.5.dp else 1.dp,
                                color = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(printer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(printer.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSaved) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Seleccionada", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { scanPrinters() }) {
                Text("Actualizar lista")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
fun UnitsOfMeasureDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Unidades de medida disponibles") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SaleUnit.entries.forEach { unit ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(unit.fullLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (unit.isDecimalPreferred) "Admite decimales (peso/volumen)" else "Conteo por cantidad",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = unit.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Entendido") }
        }
    )
}

@Composable
fun CurrencyMigrationReviewDialog(
    candidates: List<LegacyCurrencyCandidate>,
    isBusy: Boolean,
    onKeepExactNumbers: () -> Unit,
    onApplyExplicitFactor: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFactor by remember { mutableStateOf<CurrencyMigrationFactorOption?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CurrencyExchange,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Revisión de moneda: Guaraní (₲)") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Ñande Mercadito utiliza oficialmente el Guaraní Paraguayo (₲) sin decimales. Para proteger tus datos, nunca convertimos montos automáticamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (candidates.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No se detectaron montos con decimales o importes pequeños de versiones anteriores. Todos tus registros ya están listos en ₲.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Detectamos ${candidates.size} registro(s) con formato anterior (decimales o montos < 100):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    candidates.take(6).forEach { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.entityType}: ${item.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(item.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selectedFactor != null) {
                                    Text(
                                        text = formatGuaranies(item.currentAmount * selectedFactor!!.factor),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = "Si esos valores estaban en otra moneda, elige manualmente un factor de conversión (opcional):",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CurrencyMigrationFactorOption.entries.forEach { option ->
                            val isSelected = selectedFactor == option
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFactor = if (isSelected) null else option },
                                label = { Text(option.label) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedFactor != null && candidates.isNotEmpty()) {
                Button(
                    onClick = { onApplyExplicitFactor(selectedFactor!!.factor) },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("apply_currency_factor_button")
                ) {
                    Text(if (isBusy) "Aplicando..." else "Convertir (${selectedFactor!!.label})")
                }
            } else {
                Button(
                    onClick = onKeepExactNumbers,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("confirm_keep_guarani_button")
                ) {
                    Text("Mantener valores actuales")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
fun SyncAndUpdateStatusDialog(
    syncStatus: SyncStatus,
    connectedDevices: List<ConnectedDevice>,
    updateInfo: AppUpdateInfo?,
    isBusy: Boolean,
    isCloudLinked: Boolean = true,
    onConnectCloudAccount: () -> Unit = {},
    onForceSync: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenDownloadUrl: (String) -> Unit,
    onTriggerInAppUpdate: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = when (syncStatus) {
                    SyncStatus.SYNCED -> Icons.Rounded.CloudDone
                    SyncStatus.SYNCING -> Icons.Rounded.CloudSync
                    SyncStatus.OFFLINE -> Icons.Rounded.CloudOff
                },
                contentDescription = null,
                tint = when (syncStatus) {
                    SyncStatus.SYNCED -> MaterialTheme.colorScheme.primary
                    SyncStatus.SYNCING -> MaterialTheme.colorScheme.tertiary
                    SyncStatus.OFFLINE -> MaterialTheme.colorScheme.error
                }
            )
        },
        title = {
            Text(
                if (!isCloudLinked) "Modo local (sin nube)" else "Estado: ${syncStatus.label}"
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (!isCloudLinked) {
                        "Iniciaste sesión con Daisy en este celular. Conecta tu cuenta Google si deseas sincronizar productos, precios y fiados en tiempo real entre varios dispositivos."
                    } else {
                        when (syncStatus) {
                            SyncStatus.SYNCED -> "Todos tus productos, precios en ₲, ventas, balances, fiados y configuraciones están sincronizados en tiempo real."
                            SyncStatus.SYNCING -> "Actualizando cambios en la nube para mantener todos tus celulares con la misma información."
                            SyncStatus.OFFLINE -> "Sin conexión a internet. Puedes seguir trabajando normalmente; los cambios se sincronizarán automáticamente al reconectarte."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dispositivos vinculados: ${connectedDevices.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ñande Mercadito para Android · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (updateInfo?.hasUpdate == true) {
                    val safeUrl = updateInfo.downloadUrl.trim()
                    val hasValidUrl = safeUrl.startsWith("https://", ignoreCase = true)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "¡Hay una nueva versión disponible! (v${updateInfo.latestVersionName})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            if (updateInfo.releaseNotes.isNotBlank()) {
                                Text(
                                    text = updateInfo.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            if (hasValidUrl) {
                                Button(
                                    onClick = {
                                        val inApp = onTriggerInAppUpdate
                                        if (inApp != null) {
                                            onDismiss()
                                            inApp()
                                        } else {
                                            onOpenDownloadUrl(safeUrl)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("dialog_update_app_button")
                                ) {
                                    Text("ACTUALIZAR", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Estás al día (v${BuildConfig.VERSION_NAME})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!isCloudLinked) {
                    Button(
                        onClick = {
                            onDismiss()
                            onConnectCloudAccount()
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_connect_google_button")
                    ) {
                        Text("Conectar Google para sincronizar")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onForceSync,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Sincronizar")
                        }
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Buscar versión")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                onOpenSettings()
            }) {
                Text("Ver dispositivos")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
fun AppUpdatePromptDialog(
    updateInfo: AppUpdateInfo,
    downloadState: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
    onStartDownload: () -> Unit = {},
    onOpenInstallPermission: () -> Unit = {},
    onInstallApk: (File) -> Unit = {},
    onOpenBrowserFallback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cleanUrl = updateInfo.downloadUrl.trim()
    val hasValidHttps = cleanUrl.startsWith("https://", ignoreCase = true)

    AlertDialog(
        onDismissRequest = {
            if (!updateInfo.mandatoryUpdate) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !updateInfo.mandatoryUpdate,
            dismissOnClickOutside = !updateInfo.mandatoryUpdate
        ),
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Hay una nueva versión: v${updateInfo.latestVersionName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Actual: v${updateInfo.localVersionName} → Nueva: v${updateInfo.latestVersionName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (updateInfo.releaseNotes.isNotBlank()) {
                    Text(
                        text = updateInfo.releaseNotes,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasValidHttps) {
                        onOpenBrowserFallback(cleanUrl)
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_now_button")
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Actualizar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (!updateInfo.mandatoryUpdate) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("update_later_button")
                ) {
                    Text("Más tarde")
                }
            }
        }
    )
}



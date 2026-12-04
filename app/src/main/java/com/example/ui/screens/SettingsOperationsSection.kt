package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.auth.SessionManager
import com.example.data.AppUpdateInfo
import com.example.data.BackupJsonHelper
import com.example.data.StoreBackupPayload
import com.example.model.CustomCategory
import com.example.model.PaymentMethod
import com.example.model.StoreSettings
import com.example.model.TicketPaperWidth
import com.example.model.formatLocalDate
import com.example.ui.components.AppLockPinDialog
import com.example.ui.components.BluetoothPrinterPickerDialog
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.ChangePasswordDialog
import com.example.ui.components.NandeCard
import com.example.ui.components.UnitsOfMeasureDialog
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsBusinessSection(
    settings: StoreSettings,
    onSaveBusinessDetails: (name: String, subtitle: String, phone: String, address: String, ruc: String, footer: String) -> Unit,
    onUpdateLogoUri: (String?) -> Unit
) {
    val context = LocalContext.current
    var storeName by remember(settings.storeName) { mutableStateOf(settings.storeName) }
    var storeSubtitle by remember(settings.storeSubtitle) { mutableStateOf(settings.storeSubtitle) }
    var storeRuc by remember(settings.storeRuc) { mutableStateOf(settings.storeRuc) }
    var storePhone by remember(settings.storePhone) { mutableStateOf(settings.storePhone) }
    var storeAddress by remember(settings.storeAddress) { mutableStateOf(settings.storeAddress) }
    var receiptFooter by remember(settings.receiptFooterNote) { mutableStateOf(settings.receiptFooterNote) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI still works while granted
            }
            onUpdateLogoUri(uri.toString())
        }
    }

    NandeCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Datos del Negocio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            // Logo Preview + Photo Picker
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!settings.storeLogoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = settings.storeLogoUri,
                        contentDescription = "Logo del comercio",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(width = 76.dp, height = 56.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_nande_mercadito_logo),
                        contentDescription = "Logo original de Ñande Mercadito",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(width = 76.dp, height = 56.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = {
                            logoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cambiar logo")
                    }
                    if (!settings.storeLogoUri.isNullOrBlank()) {
                        TextButton(
                            onClick = { onUpdateLogoUri(null) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restaurar logo original")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it },
                label = { Text("Nombre del negocio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("business_name_input")
            )
            OutlinedTextField(
                value = storeSubtitle,
                onValueChange = { storeSubtitle = it },
                label = { Text("Información comercial / Rubro") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = storeRuc,
                onValueChange = { storeRuc = it },
                label = { Text("RUC") },
                placeholder = { Text("Ej. 80012345-6") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("business_ruc_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = storePhone,
                    onValueChange = { storePhone = it },
                    label = { Text("Teléfono comercial") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f).testTag("business_phone_input")
                )
                OutlinedTextField(
                    value = storeAddress,
                    onValueChange = { storeAddress = it },
                    label = { Text("Dirección") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f).testTag("business_address_input")
                )
            }
            OutlinedTextField(
                value = receiptFooter,
                onValueChange = { receiptFooter = it },
                label = { Text("Mensaje final en comprobantes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSaveBusinessDetails(storeName, storeSubtitle, storePhone, storeAddress, storeRuc, receiptFooter) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("save_business_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Guardar datos del negocio")
            }
        }
    }
}

@Composable
fun SettingsInventorySection(
    settings: StoreSettings,
    customCategories: List<CustomCategory>,
    onSaveAlertThresholds: (Double, Int, Boolean, Boolean) -> Unit,
    onCreateCustomCategory: (String, String) -> Unit,
    onDeleteCustomCategory: (String) -> Unit
) {
    var defaultMinStock by remember(settings.defaultMinStock) { mutableStateOf(settings.defaultMinStock.toString()) }
    var expiryDays by remember(settings.expiryAlertDays) { mutableStateOf(settings.expiryAlertDays.toString()) }
    var lowStockEnabled by remember(settings.lowStockAlertsEnabled) { mutableStateOf(settings.lowStockAlertsEnabled) }
    var expiryEnabled by remember(settings.expiryAlertsEnabled) { mutableStateOf(settings.expiryAlertsEnabled) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showUnitsDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NandeCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Stock mínimo y vencimientos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = defaultMinStock,
                        onValueChange = { defaultMinStock = it },
                        label = { Text("Stock mínimo base") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expiryDays,
                        onValueChange = { expiryDays = it },
                        label = { Text("Días aviso vencimiento") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Alertas de stock bajo y agotados", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = lowStockEnabled, onCheckedChange = { lowStockEnabled = it })
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Alertas de productos por vencer", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = expiryEnabled, onCheckedChange = { expiryEnabled = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val minS = defaultMinStock.replace(",", ".").toDoubleOrNull() ?: 2.0
                            val days = expiryDays.toIntOrNull() ?: 7
                            onSaveAlertThresholds(minS, days, lowStockEnabled, expiryEnabled)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar alertas")
                    }
                    OutlinedButton(
                        onClick = { showUnitsDialog = true },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Unidades")
                    }
                }
            }
        }

        NandeCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Categorías personalizadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Además de Frutas y Verduras, Almacén, Cocina, Limpieza y Cosas Frías.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddCategoryDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_custom_category_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nueva")
                    }
                }
                if (customCategories.isEmpty()) {
                    Text(
                        text = "Aún no creaste categorías propias.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customCategories.forEach { cat ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryIconHelper.iconForCustomCategory(cat),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(cat.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteCustomCategory(cat.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar ${cat.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AddCustomCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onSave = { name, iconKey ->
                onCreateCustomCategory(name, iconKey)
                showAddCategoryDialog = false
            }
        )
    }

    if (showUnitsDialog) {
        UnitsOfMeasureDialog(onDismiss = { showUnitsDialog = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSalesAndPrintingSection(
    settings: StoreSettings,
    includeSales: Boolean,
    includePrinting: Boolean,
    onUpdateSalesSettings: (enabledMethods: Set<String>, allowDiscounts: Boolean, maxDiscountPct: Int, showLogo: Boolean) -> Unit,
    onSavePrinter: (String?, String?) -> Unit,
    onUpdateTicketPaperWidth: (TicketPaperWidth) -> Unit
) {
    var enabledMethods by remember(settings.enabledPaymentMethods) { mutableStateOf(settings.enabledPaymentMethods) }
    var allowDiscounts by remember(settings.allowDiscounts) { mutableStateOf(settings.allowDiscounts) }
    var maxDiscountPct by remember(settings.maxDiscountPercent) { mutableFloatStateOf(settings.maxDiscountPercent.toFloat()) }
    var showLogoOnReceipt by remember(settings.showLogoOnReceipt) { mutableStateOf(settings.showLogoOnReceipt) }
    var showPrinterPicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (includeSales) {
            NandeCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PointOfSale, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Métodos de pago, descuentos y comprobantes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Métodos de pago habilitados en caja", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            val selected = method.name in enabledMethods
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val next = enabledMethods.toMutableSet()
                                    if (selected && next.size > 1) {
                                        next.remove(method.name)
                                    } else {
                                        next.add(method.name)
                                    }
                                    enabledMethods = next
                                },
                                label = { Text(method.label) },
                                modifier = Modifier.testTag("settings_payment_method_${method.name}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Permitir descuentos en venta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Habilita el campo de descuento al cobrar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = allowDiscounts, onCheckedChange = { allowDiscounts = it })
                    }

                    if (allowDiscounts) {
                        Text("Tope máximo de descuento: ${maxDiscountPct.roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = maxDiscountPct,
                            onValueChange = { maxDiscountPct = it },
                            valueRange = 5f..100f
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Incluir encabezado completo en comprobantes", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = showLogoOnReceipt, onCheckedChange = { showLogoOnReceipt = it })
                    }

                    Button(
                        onClick = {
                            onUpdateSalesSettings(
                                enabledMethods,
                                allowDiscounts,
                                maxDiscountPct.roundToInt(),
                                showLogoOnReceipt
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("save_sales_settings_button")
                    ) {
                        Text("Guardar reglas de ventas")
                    }
                }
            }
        }

        if (includePrinting) {
            NandeCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Impresora Bluetooth y formato de ticket", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.savedPrinterName ?: "Sin impresora vinculada",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = settings.savedPrinterAddress ?: "Toca \"Buscar impresora\" para elegir una térmica ESC/POS",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (settings.savedPrinterAddress != null) {
                                TextButton(onClick = { onSavePrinter(null, null) }) {
                                    Text("Desvincular")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showPrinterPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buscar impresora vinculada")
                    }

                    Text("Ancho del papel térmico", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TicketPaperWidth.entries.forEach { width ->
                            FilterChip(
                                selected = settings.ticketPaperWidth == width,
                                onClick = { onUpdateTicketPaperWidth(width) },
                                label = { Text(width.label) },
                                modifier = Modifier.testTag("ticket_width_${width.name}")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPrinterPicker) {
        BluetoothPrinterPickerDialog(
            savedAddress = settings.savedPrinterAddress,
            onSelectPrinter = { addr, name ->
                onSavePrinter(addr, name)
                showPrinterPicker = false
            },
            onDismiss = { showPrinterPicker = false }
        )
    }
}

@Composable
fun SettingsSecurityDataAboutSection(
    includeSecurity: Boolean,
    includeData: Boolean,
    includeAbout: Boolean,
    appLockEnabled: Boolean,
    isBusy: Boolean,
    appUpdateInfo: AppUpdateInfo? = null,
    lastUpdateCheckMillis: Long = 0L,
    legacyCurrencyCandidatesCount: Int = 0,
    onCheckUpdates: () -> Unit = {},
    onTriggerInAppUpdate: (() -> Unit)? = null,
    onOpenCurrencyReview: () -> Unit = {},
    onChangePassword: suspend (String, String) -> Result<Unit>,
    onPasswordChangedSuccess: () -> Unit,
    onSetAppLockPin: suspend (String?) -> Unit,
    onExportBackup: (onJsonReady: (Result<String>) -> Unit) -> Unit,
    onImportBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showChangePassword by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingRestorePreview by remember { mutableStateOf<Pair<String, StoreBackupPayload>?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        pendingBackupJson = null
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Copia de seguridad guardada con éxito")
            } catch (e: Exception) {
                onShowMessage("No se pudo guardar el archivo: ${e.localizedMessage}")
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                if (!content.isNullOrBlank()) {
                    val decoded = runCatching { BackupJsonHelper.decode(content) }.getOrNull()
                    if (decoded != null) {
                        pendingRestorePreview = content to decoded
                    } else {
                        onShowMessage("El archivo JSON no es un respaldo válido de Ñande Mercadito.")
                    }
                } else {
                    onShowMessage("El archivo seleccionado está vacío")
                }
            } catch (e: Exception) {
                onShowMessage("Error al leer el respaldo: ${e.localizedMessage}")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (includeSecurity) {
            NandeCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Seguridad y Permisos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("${SessionManager.OWNER_DISPLAY_NAME} · ${SessionManager.OWNER_ROLE_LABEL}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Permisos completos: Inventario, Caja, Balance, Fiados, Respaldos y Apariencia.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showChangePassword = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("open_change_password_button")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Contraseña")
                        }
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("open_app_lock_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (appLockEnabled) "PIN activo" else "Bloqueo PIN")
                        }
                    }
                }
            }
        }

        if (includeData) {
            NandeCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Copias de seguridad y Datos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Exporta e importa productos, ventas, clientes, proveedores y categorías en JSON.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onExportBackup { res ->
                                    res.onSuccess { json ->
                                        pendingBackupJson = json
                                        createBackupLauncher.launch("nande_mercadito_respaldo.json")
                                    }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar")
                        }
                        OutlinedButton(
                            onClick = {
                                openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("import_backup_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onExportBackup { res ->
                                res.onSuccess { json ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Respaldo Ñande Mercadito")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Compartir respaldo"))
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir copia de seguridad")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Official Guarani Currency Status & Review
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Moneda oficial: Guaraní Paraguayo (₲ · PYG)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (legacyCurrencyCandidatesCount > 0) {
                                            "Se detectaron $legacyCurrencyCandidatesCount registro(s) con montos pequeños o decimales para revisar."
                                        } else {
                                            "Todos los precios, ventas, fiados y reportes operan en Guaraníes enteros (₲)."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenCurrencyReview,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_currency_review_button")
                            ) {
                                Text("Revisar montos / Migración ₲")
                            }
                        }
                    }
                }
            }
        }

        if (includeAbout) {
            NandeCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Acerca de Ñande Mercadito y Actualizaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_nande_mercadito_logo),
                            contentDescription = "Logo Ñande Mercadito",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(width = 88.dp, height = 56.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ñande Mercadito", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Ñande Mercadito para Android · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Sistema profesional multi-dispositivo en Guaraníes (₲) para supermercados y almacenes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Version parity & updates banner
                    val updateAvailable = appUpdateInfo?.hasUpdate == true
                    Surface(
                        color = if (updateAvailable) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (updateAvailable) Icons.Rounded.SystemUpdate else Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = if (updateAvailable) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (updateAvailable) {
                                        "¡Hay una nueva versión disponible! (v${appUpdateInfo!!.latestVersionName})"
                                    } else {
                                        "Estás al día (v${BuildConfig.VERSION_NAME})"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (updateAvailable && appUpdateInfo!!.releaseNotes.isNotBlank()) {
                                Text(
                                    text = appUpdateInfo.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if ((appUpdateInfo?.peerOutdatedCount ?: 0) > 0) {
                                Text(
                                    text = "Atención: ${appUpdateInfo!!.peerOutdatedCount} dispositivo(s) conectado(s) aún usan una versión anterior.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (lastUpdateCheckMillis > 0L) {
                                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastUpdateCheckMillis))
                                Text(
                                    text = "Última verificación: ${formatLocalDate(lastUpdateCheckMillis)} a las $timeStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onCheckUpdates,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_updates_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buscar actualizaciones")
                    }

                    val safeDownloadUrl = appUpdateInfo?.downloadUrl?.trim().orEmpty()
                    val hasValidUrl = safeDownloadUrl.startsWith("https://", ignoreCase = true)
                    if (appUpdateInfo?.hasUpdate == true && hasValidUrl) {
                        Button(
                            onClick = {
                                val inApp = onTriggerInAppUpdate
                                if (inApp != null) {
                                    inApp()
                                } else if (hasValidUrl) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(safeDownloadUrl))
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("update_app_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ACTUALIZAR", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showChangePassword) {
        ChangePasswordDialog(
            onSubmitChange = onChangePassword,
            onSuccess = {
                showChangePassword = false
                onPasswordChangedSuccess()
            },
            onDismiss = { showChangePassword = false }
        )
    }

    if (showPinDialog) {
        AppLockPinDialog(
            currentlyEnabled = appLockEnabled,
            onSavePin = onSetAppLockPin,
            onDismiss = { showPinDialog = false }
        )
    }

    pendingRestorePreview?.let { (rawJson, previewPayload) ->
        BackupRestoreConfirmationDialog(
            payload = previewPayload,
            onConfirm = {
                pendingRestorePreview = null
                onImportBackupJson(rawJson)
            },
            onDismiss = { pendingRestorePreview = null }
        )
    }
}

@Composable
fun BackupRestoreConfirmationDialog(
    payload: StoreBackupPayload,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = "¿Restaurar copia de seguridad?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Esta acción reemplazará todos los datos locales actuales con el contenido del archivo seleccionado:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text("• ${payload.products.size} productos", style = MaterialTheme.typography.labelLarge)
                        Text("• ${payload.transactions.size} movimientos de caja", style = MaterialTheme.typography.labelLarge)
                        Text("• ${payload.customers.size} clientes / fiados", style = MaterialTheme.typography.labelLarge)
                        Text("• ${payload.suppliers.size} proveedores", style = MaterialTheme.typography.labelLarge)
                        Text("• ${payload.customCategories.size} categorías · ${payload.customTemplates.size} plantillas", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_restore_backup_button")
            ) {
                Text("Sí, restaurar datos", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}


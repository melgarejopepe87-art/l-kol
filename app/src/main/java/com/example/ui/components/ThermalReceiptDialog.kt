package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MercadoVerdeRepository
import com.example.data.PairedPrinterInfo
import com.example.data.ReceiptPrinterHelper
import com.example.model.SaleLineItem
import com.example.model.SaleUnit
import com.example.model.StoreSettings
import com.example.model.StoreTransaction
import com.example.model.TicketPaperWidth
import com.example.model.TransactionType
import com.example.model.formatGuaranies
import com.example.model.formatLocalDate
import com.example.model.roundGuaranies
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val ThermalPaperWhite = Color(0xFFFFFFFF)
private val ThermalInkBlack = Color(0xFF000000)
private val ThermalInkMuted = Color(0xFF374151)
private val ThermalVoidRed = Color(0xFFDC2626)
private val ThermalVoidBg = Color(0xFFFEF2F2)
private val ThermalDividerColor = Color(0xFF9CA3AF)

@Composable
fun ThermalReceiptDialog(
    transaction: StoreTransaction,
    settings: StoreSettings,
    cashReceivedOverride: Double = transaction.cashReceived,
    onSavePrinter: (String?, String?) -> Unit,
    onReturnSale: (StoreTransaction) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedWidth by remember(transaction.id, settings.ticketPaperWidth) {
        mutableStateOf(settings.ticketPaperWidth)
    }
    var isPrinting by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinterInfo>?>(null) }
    var showVoidConfirmation by remember { mutableStateOf(false) }
    var pendingForcePicker by remember { mutableStateOf(false) }

    // Always load light-theme logo for white thermal paper so text stays sharp and dark
    val lightPaperLogo: ImageBitmap? = remember(context) {
        runCatching {
            val dayConfig = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            }
            val dayResources = context.createConfigurationContext(dayConfig).resources
            BitmapFactory.decodeResource(dayResources, R.drawable.img_nande_mercadito_logo)?.asImageBitmap()
        }.getOrNull()
    }

    val lineItems = remember(transaction.id, transaction.itemsJson, transaction.description, transaction.totalAmount) {
        val parsed = transaction.parsedItems()
        if (parsed.isNotEmpty()) {
            parsed
        } else {
            listOf(
                SaleLineItem(
                    productId = "",
                    productName = transaction.description.ifBlank { "Venta registrada" },
                    unit = SaleUnit.UNID.name,
                    quantity = transaction.itemCount.coerceAtLeast(1L).toDouble(),
                    unitSalePrice = transaction.totalAmount / transaction.itemCount.coerceAtLeast(1L).toDouble(),
                    unitCostPrice = 0.0
                )
            )
        }
    }

    val rawSubtotal = remember(lineItems, transaction.totalAmount, transaction.discountAmount) {
        roundGuaranies(
            lineItems.sumOf { it.subtotal }.coerceAtLeast(transaction.totalAmount + transaction.discountAmount)
        )
    }
    val effectiveCashReceived = if (cashReceivedOverride > 0.0) cashReceivedOverride else transaction.cashReceived
    val discountPercent = remember(rawSubtotal, transaction.discountAmount) {
        if (rawSubtotal > 0.0 && transaction.discountAmount > 0.0) {
            ((transaction.discountAmount / rawSubtotal) * 100.0).roundToInt()
        } else 0
    }
    val changeDue = remember(effectiveCashReceived, transaction.totalAmount) {
        if (effectiveCashReceived > 0.0) {
            roundGuaranies((effectiveCashReceived - transaction.totalAmount).coerceAtLeast(0.0))
        } else 0.0
    }

    val cleanTimeText = remember(transaction.createdAtMillis) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(transaction.createdAtMillis))
        "${formatLocalDate(transaction.createdAtMillis)} $timeFmt"
    }

    val printableReceiptText = remember(
        transaction,
        settings,
        selectedWidth,
        effectiveCashReceived,
        lineItems,
        rawSubtotal
    ) {
        MercadoVerdeRepository.buildReceiptText(
            settings = settings,
            transactionId = transaction.id,
            createdAtMillis = transaction.createdAtMillis,
            lineItems = lineItems,
            rawSubtotal = rawSubtotal,
            discountAmount = transaction.discountAmount,
            totalAmount = transaction.totalAmount,
            paymentMethod = transaction.paymentMethodEnum,
            customerName = transaction.customerName,
            isReturned = transaction.isReturned,
            cashReceived = effectiveCashReceived,
            paperWidth = selectedWidth
        )
    }

    fun loadPrintersAndPrintOrPick(forcePicker: Boolean = false) {
        val printerAddr = settings.savedPrinterAddress
        if (!forcePicker && !printerAddr.isNullOrBlank()) {
            coroutineScope.launch {
                isPrinting = true
                val res = ReceiptPrinterHelper.printEscPosReceipt(
                    context = context,
                    printerAddress = printerAddr,
                    receiptText = printableReceiptText
                )
                isPrinting = false
                res.onSuccess {
                    onShowMessage("Ticket enviado a ${settings.savedPrinterName ?: printerAddr}")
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

    val baseMonoStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum",
        color = ThermalInkBlack
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .imePadding()
                .navigationBarsPadding()
                .testTag("thermal_receipt_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header: Title + 58mm / 80mm Segmented Toggle + Close Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Comprobante de Venta",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PaperWidthSegmentedToggle(
                            selectedWidth = selectedWidth,
                            onSelectWidth = { selectedWidth = it }
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("receipt_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar comprobante"
                            )
                        }
                    }
                }

                // White Thermal Paper Preview Card
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(vertical = 12.dp, horizontal = 8.dp)
                ) {
                    val paperMaxWidth = if (selectedWidth == TicketPaperWidth.MM_58) 310.dp else 390.dp
                    val baseFontValue = if (selectedWidth == TicketPaperWidth.MM_58) 12f else 13f
                    val baseFontSize = baseFontValue.sp
                    val smallFontSize = (baseFontValue - 1f).sp
                    val xsFontSize = (baseFontValue - 2f).sp
                    val headerFontSize = (baseFontValue + 2f).sp
                    val voidFontSize = (baseFontValue + 1f).sp
                    val totalFontSize = (baseFontValue + 3f).sp

                    Surface(
                        color = ThermalPaperWhite,
                        contentColor = ThermalInkBlack,
                        shape = RoundedCornerShape(6.dp),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = paperMaxWidth)
                            .testTag("thermal_receipt_paper")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 16.dp)
                        ) {
                            // Store Logo (light version) + Header
                            if (settings.showLogoOnReceipt) {
                                if (!settings.storeLogoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = settings.storeLogoUri,
                                        contentDescription = settings.storeName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(width = 112.dp, height = 56.dp)
                                    )
                                } else if (lightPaperLogo != null) {
                                    Image(
                                        bitmap = lightPaperLogo,
                                        contentDescription = settings.storeName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(width = 128.dp, height = 60.dp)
                                    )
                                }
                            }

                            Text(
                                text = settings.storeName.uppercase(Locale.getDefault()),
                                style = baseMonoStyle.copy(
                                    fontSize = headerFontSize,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                            if (settings.storeSubtitle.isNotBlank()) {
                                Text(
                                    text = settings.storeSubtitle,
                                    style = baseMonoStyle.copy(
                                        fontSize = smallFontSize,
                                        color = ThermalInkMuted
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (settings.storeRuc.isNotBlank()) {
                                Text(
                                    text = "RUC: ${settings.storeRuc}",
                                    style = baseMonoStyle.copy(fontSize = smallFontSize),
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (settings.storeAddress.isNotBlank()) {
                                Text(
                                    text = settings.storeAddress,
                                    style = baseMonoStyle.copy(
                                        fontSize = smallFontSize,
                                        color = ThermalInkMuted
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (settings.storePhone.isNotBlank()) {
                                Text(
                                    text = "Tel: ${settings.storePhone}",
                                    style = baseMonoStyle.copy(fontSize = smallFontSize),
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Void banner if returned
                            if (transaction.isReturned) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ThermalVoidBg, RoundedCornerShape(4.dp))
                                        .border(1.5.dp, ThermalVoidRed, RoundedCornerShape(4.dp))
                                        .padding(vertical = 6.dp, horizontal = 8.dp)
                                        .testTag("receipt_void_banner")
                                ) {
                                    Text(
                                        text = "VENTA ANULADA",
                                        style = baseMonoStyle.copy(
                                            fontSize = voidFontSize,
                                            fontWeight = FontWeight.Bold,
                                            color = ThermalVoidRed
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            ThermalDashedDivider()

                            // Ticket Metadata Block
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Ticket: #${transaction.id.take(8).uppercase(Locale.US)}",
                                    style = baseMonoStyle.copy(fontSize = baseFontSize, fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Fecha: $cleanTimeText",
                                    style = baseMonoStyle.copy(fontSize = baseFontSize)
                                )
                                Text(
                                    text = "Pago: ${transaction.paymentMethodEnum.label}",
                                    style = baseMonoStyle.copy(fontSize = baseFontSize)
                                )
                                if (!transaction.customerName.isNullOrBlank()) {
                                    Text(
                                        text = "Cliente: ${transaction.customerName}",
                                        style = baseMonoStyle.copy(fontSize = baseFontSize)
                                    )
                                }
                            }

                            ThermalDashedDivider()

                            // Line Items List
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "PRODUCTO / CANT x PRECIO",
                                        style = baseMonoStyle.copy(
                                            fontSize = xsFontSize,
                                            fontWeight = FontWeight.Bold,
                                            color = ThermalInkMuted
                                        )
                                    )
                                    Text(
                                        text = "TOTAL",
                                        style = baseMonoStyle.copy(
                                            fontSize = xsFontSize,
                                            fontWeight = FontWeight.Bold,
                                            color = ThermalInkMuted
                                        )
                                    )
                                }
                                lineItems.forEach { item ->
                                    val unitEnum = SaleUnit.fromRaw(item.unit)
                                    val qtyDisplay = if (item.presentationName == null && unitEnum.isDecimalPreferred) {
                                        String.format(Locale.US, "%.2f %s", item.quantity, unitEnum.shortLabel)
                                    } else {
                                        "${item.quantity.toInt()}"
                                    }
                                    val itemTitle = buildString {
                                        append(item.productName)
                                        if (!item.presentationName.isNullOrBlank()) {
                                            append(" — ${item.presentationName}")
                                        }
                                    }

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = itemTitle,
                                            style = baseMonoStyle.copy(
                                                fontSize = baseFontSize,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "$qtyDisplay x ${formatGuaranies(item.unitSalePrice)}",
                                                style = baseMonoStyle.copy(
                                                    fontSize = smallFontSize,
                                                    color = ThermalInkMuted
                                                )
                                            )
                                            Text(
                                                text = formatGuaranies(item.subtotal),
                                                style = baseMonoStyle.copy(
                                                    fontSize = baseFontSize,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            ThermalDashedDivider()

                            // Totals Block
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ThermalKeyValueRow(
                                    label = "Subtotal:",
                                    value = formatGuaranies(rawSubtotal),
                                    style = baseMonoStyle.copy(fontSize = baseFontSize)
                                )
                                if (transaction.discountAmount > 0.0) {
                                    val discLabel = if (discountPercent > 0) {
                                        "Descuento ($discountPercent%):"
                                    } else {
                                        "Descuento:"
                                    }
                                    ThermalKeyValueRow(
                                        label = discLabel,
                                        value = "-${formatGuaranies(transaction.discountAmount)}",
                                        style = baseMonoStyle.copy(fontSize = baseFontSize)
                                    )
                                }

                                ThermalDashedDivider(modifier = Modifier.padding(vertical = 2.dp))

                                ThermalKeyValueRow(
                                    label = "TOTAL:",
                                    value = formatGuaranies(transaction.totalAmount),
                                    style = baseMonoStyle.copy(
                                        fontSize = totalFontSize,
                                        fontWeight = FontWeight.Bold
                                    )
                                )

                                if (effectiveCashReceived > 0.0) {
                                    ThermalKeyValueRow(
                                        label = "Recibido:",
                                        value = formatGuaranies(effectiveCashReceived),
                                        style = baseMonoStyle.copy(fontSize = baseFontSize)
                                    )
                                    ThermalKeyValueRow(
                                        label = "Vuelto:",
                                        value = formatGuaranies(changeDue),
                                        style = baseMonoStyle.copy(
                                            fontSize = baseFontSize,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }

                            ThermalDashedDivider()

                            // Footer Message
                            Text(
                                text = settings.receiptFooterNote.ifBlank { "¡Gracias por su preferencia!" },
                                style = baseMonoStyle.copy(
                                    fontSize = smallFontSize,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Comprobante interno — No válido como factura fiscal",
                                style = baseMonoStyle.copy(
                                    fontSize = xsFontSize,
                                    color = ThermalInkMuted
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Saved Bluetooth Printer Line
                if (!settings.savedPrinterAddress.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Impresora: ${settings.savedPrinterName ?: settings.savedPrinterAddress}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { triggerBluetoothPrint(forcePicker = true) }) {
                            Text("Cambiar", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Action Buttons: Void Sale (if eligible), Share, Primary Print
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { triggerBluetoothPrint(forcePicker = false) },
                            enabled = !isPrinting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("receipt_print_button")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPrinting) {
                                    "Imprimiendo..."
                                } else {
                                    "Imprimir Ticket (${selectedWidth.shortChipLabel})"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, printableReceiptText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Compartir comprobante"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("receipt_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Compartir", maxLines = 1)
                        }
                    }

                    if (transaction.typeEnum == TransactionType.SALE && !transaction.isReturned) {
                        OutlinedButton(
                            onClick = { showVoidConfirmation = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("receipt_void_sale_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Anular Venta", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showVoidConfirmation) {
        AlertDialog(
            onDismissRequest = { showVoidConfirmation = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("¿Anular esta venta?") },
            text = {
                Text(
                    "Se reintegrará el stock al inventario y se ajustará la deuda del cliente si fue fiado (${formatGuaranies(transaction.totalAmount)})."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVoidConfirmation = false
                        onReturnSale(transaction)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("receipt_confirm_void_button")
                ) {
                    Text("Confirmar anulación")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidConfirmation = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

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
                                        receiptText = printableReceiptText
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

@Composable
private fun PaperWidthSegmentedToggle(
    selectedWidth: TicketPaperWidth,
    onSelectWidth: (TicketPaperWidth) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(modifier = Modifier.padding(2.dp)) {
            TicketPaperWidth.entries.forEach { width ->
                val isSelected = selectedWidth == width
                Surface(
                    onClick = { onSelectWidth(width) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier.testTag("receipt_width_${width.shortChipLabel}")
                ) {
                    Text(
                        text = width.shortChipLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThermalDashedDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = ThermalDividerColor,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}

@Composable
private fun ThermalKeyValueRow(
    label: String,
    value: String,
    style: TextStyle
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, style = style)
        Text(text = value, style = style, textAlign = TextAlign.End)
    }
}

private fun timeStrSafe(raw: String): String = raw

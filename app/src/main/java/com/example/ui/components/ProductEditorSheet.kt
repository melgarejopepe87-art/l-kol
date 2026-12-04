package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.CatalogLookupUiState
import com.example.data.ProduceCatalogSuggester
import com.example.data.ProductCatalogCandidate
import com.example.data.ProductImageStorage
import com.example.model.BarcodeLookupResult
import com.example.model.CustomCategory
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import com.example.model.Supplier
import com.example.model.formatExpirationDate
import com.example.model.formatGuaranies
import com.example.model.formatGuaraniesInput
import com.example.model.formatLocalDate
import com.example.model.parseGuaraniesInput
import com.example.model.roundGuaranies
import com.example.model.todayUtcMidnightMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

enum class ProductImageOrigin {
    NONE,
    AUTO_WEB,
    MANUAL_WEB,
    GALLERY,
    CAMERA,
    MANUAL_ICON,
    SAVED
}

data class ProductDraft(
    val existingId: String? = null,
    val name: String = "",
    val barcode: String = "",
    val category: ProductCategory = ProductCategory.FRUTAS_VERDURAS,
    val customCategoryName: String? = null,
    val description: String = "",
    val unit: SaleUnit = SaleUnit.KG,
    val salePrice: String = "",
    val costPrice: String = "",
    val stock: String = "10",
    val minStock: String = "2",
    val suggestedImageKey: String = "cat_frutas",
    val imageUrl: String? = null,
    val entryDateMillis: Long = System.currentTimeMillis(),
    val expirationDateMillis: Long? = null,
    val supplierId: String? = null,
    val supplierName: String? = null,
    val detectionNote: String? = null,
    val presentations: List<ProductPresentation> = emptyList(),
    val imageOrigin: ProductImageOrigin = if (existingId != null && !imageUrl.isNullOrBlank()) {
        ProductImageOrigin.SAVED
    } else if (!imageUrl.isNullOrBlank()) {
        ProductImageOrigin.AUTO_WEB
    } else {
        ProductImageOrigin.NONE
    },
    val pendingProductId: String = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
) {
    fun toJsonString(): String = JSONObject().apply {
        put("existingId", existingId ?: JSONObject.NULL)
        put("pendingProductId", pendingProductId)
        put("name", name)
        put("barcode", barcode)
        put("category", category.name)
        put("customCategoryName", customCategoryName ?: JSONObject.NULL)
        put("description", description)
        put("unit", unit.name)
        put("salePrice", salePrice)
        put("costPrice", costPrice)
        put("stock", stock)
        put("minStock", minStock)
        put("suggestedImageKey", suggestedImageKey)
        put("imageUrl", imageUrl ?: JSONObject.NULL)
        put("entryDateMillis", entryDateMillis)
        put("expirationDateMillis", expirationDateMillis ?: JSONObject.NULL)
        put("supplierId", supplierId ?: JSONObject.NULL)
        put("supplierName", supplierName ?: JSONObject.NULL)
        put("detectionNote", detectionNote ?: JSONObject.NULL)
        put("presentationsJson", ProductPresentation.encodeList(presentations))
        put("imageOrigin", imageOrigin.name)
    }.toString()

    companion object {
        val NullableSaver: Saver<ProductDraft?, String> = Saver(
            save = { it?.toJsonString() ?: "" },
            restore = { raw -> if (raw.isBlank()) null else fromJsonString(raw) }
        )

        fun fromJsonString(raw: String): ProductDraft? = runCatching {
            val obj = JSONObject(raw)
            val existingId = obj.optString("existingId", "").takeIf { it.isNotBlank() && it != "null" }
            val pendingId = obj.optString("pendingProductId", "").takeIf { it.isNotBlank() && it != "null" }
                ?: existingId ?: UUID.randomUUID().toString()
            val cat = runCatching { ProductCategory.valueOf(obj.optString("category")) }
                .getOrDefault(ProductCategory.FRUTAS_VERDURAS)
            val unit = SaleUnit.fromRaw(obj.optString("unit"))
            val origin = runCatching { ProductImageOrigin.valueOf(obj.optString("imageOrigin")) }
                .getOrDefault(ProductImageOrigin.NONE)
            val exp = if (obj.isNull("expirationDateMillis")) null else obj.optLong("expirationDateMillis")
            ProductDraft(
                existingId = existingId,
                name = obj.optString("name", ""),
                barcode = obj.optString("barcode", ""),
                category = cat,
                customCategoryName = obj.optString("customCategoryName", "").takeIf { it.isNotBlank() && it != "null" },
                description = obj.optString("description", ""),
                unit = unit,
                salePrice = obj.optString("salePrice", ""),
                costPrice = obj.optString("costPrice", ""),
                stock = obj.optString("stock", "10"),
                minStock = obj.optString("minStock", "2"),
                suggestedImageKey = obj.optString("suggestedImageKey", "cat_frutas"),
                imageUrl = obj.optString("imageUrl", "").takeIf { it.isNotBlank() && it != "null" },
                entryDateMillis = obj.optLong("entryDateMillis", System.currentTimeMillis()),
                expirationDateMillis = exp,
                supplierId = obj.optString("supplierId", "").takeIf { it.isNotBlank() && it != "null" },
                supplierName = obj.optString("supplierName", "").takeIf { it.isNotBlank() && it != "null" },
                detectionNote = obj.optString("detectionNote", "").takeIf { it.isNotBlank() && it != "null" },
                presentations = ProductPresentation.decodeList(obj.optString("presentationsJson", "[]")),
                imageOrigin = origin,
                pendingProductId = pendingId
            )
        }.getOrNull()

        fun fromProduct(p: Product) = ProductDraft(
            existingId = p.id,
            name = p.name,
            barcode = p.barcode,
            category = p.categoryEnum,
            customCategoryName = p.customCategoryName,
            description = p.description,
            unit = p.unitEnum,
            salePrice = formatGuaraniesInput(p.salePrice),
            costPrice = formatGuaraniesInput(p.costPrice),
            stock = if (p.stock % 1.0 == 0.0) p.stock.toInt().toString() else p.stock.toString(),
            minStock = if (p.minStock % 1.0 == 0.0) p.minStock.toInt().toString() else p.minStock.toString(),
            suggestedImageKey = p.suggestedImageKey,
            imageUrl = p.imageUrl,
            entryDateMillis = p.entryDateMillis,
            expirationDateMillis = p.expirationDateMillis,
            supplierId = p.supplierId,
            supplierName = p.supplierName,
            presentations = p.presentations,
            imageOrigin = if (!p.imageUrl.isNullOrBlank()) ProductImageOrigin.SAVED else ProductImageOrigin.NONE,
            pendingProductId = p.id
        )

        fun fromSuggestion(s: BarcodeLookupResult.SuggestedNewProduct) = ProductDraft(
            existingId = null,
            name = s.suggestedName,
            barcode = s.barcode,
            category = s.category,
            unit = s.unit,
            suggestedImageKey = s.suggestedImageKey,
            imageUrl = s.imageUrl,
            detectionNote = s.sourceLabel,
            imageOrigin = if (!s.imageUrl.isNullOrBlank()) ProductImageOrigin.AUTO_WEB else ProductImageOrigin.NONE
        )
    }
}

private data class PresentationDraftRow(
    val id: String,
    val name: String,
    val unitsEquivalentText: String,
    val salePriceText: String,
    val barcode: String,
    val isDefault: Boolean
) {
    companion object {
        val ListSaver: Saver<List<PresentationDraftRow>, String> = Saver(
            save = { rows ->
                JSONArray().apply {
                    rows.forEach { r ->
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("name", r.name)
                                put("unitsEquivalentText", r.unitsEquivalentText)
                                put("salePriceText", r.salePriceText)
                                put("barcode", r.barcode)
                                put("isDefault", r.isDefault)
                            }
                        )
                    }
                }.toString()
            },
            restore = { raw ->
                runCatching {
                    val arr = JSONArray(raw)
                    (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        PresentationDraftRow(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            unitsEquivalentText = o.optString("unitsEquivalentText", "1"),
                            salePriceText = o.optString("salePriceText"),
                            barcode = o.optString("barcode"),
                            isDefault = o.optBoolean("isDefault", false)
                        )
                    }
                }.getOrDefault(emptyList())
            }
        )

        fun fromDomain(p: ProductPresentation) = PresentationDraftRow(
            id = p.id,
            name = p.name,
            unitsEquivalentText = if (p.unitsEquivalent % 1.0 == 0.0) {
                p.unitsEquivalent.toInt().toString()
            } else {
                p.unitsEquivalent.toString()
            },
            salePriceText = if (p.salePrice > 0.0) formatGuaraniesInput(p.salePrice) else "",
            barcode = p.barcode,
            isDefault = p.isDefault
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductEditorBottomSheet(
    initialDraft: ProductDraft,
    existingProducts: List<Product> = emptyList(),
    customCategories: List<CustomCategory> = emptyList(),
    suppliers: List<Supplier> = emptyList(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRequestScanBarcode: (ProductDraft) -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        barcode: String,
        category: ProductCategory,
        customCategoryName: String?,
        description: String,
        unit: SaleUnit,
        salePrice: Double,
        costPrice: Double,
        stock: Double,
        minStock: Double,
        suggestedImageKey: String,
        imageUrl: String?,
        entryDateMillis: Long,
        expirationDateMillis: Long?,
        supplierId: String?,
        supplierName: String?,
        presentations: List<ProductPresentation>,
        keepOpenForMore: Boolean,
        onError: (String) -> Unit,
        onSaved: () -> Unit
    ) -> Unit,
    onDuplicate: (() -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null,
    onSearchCatalogByBarcode: (String, (Result<ProductCatalogCandidate?>) -> Unit) -> Unit = { _, cb -> cb(Result.success(null)) },
    onSearchCatalogByQuery: (String, (Result<List<ProductCatalogCandidate>>) -> Unit) -> Unit = { _, cb -> cb(Result.success(emptyList())) },
    onPreferredProductIdChanged: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val draftKey = initialDraft.pendingProductId

    var pendingProductId by rememberSaveable(draftKey) { mutableStateOf(initialDraft.pendingProductId) }
    LaunchedEffect(pendingProductId) {
        onPreferredProductIdChanged(pendingProductId)
    }

    var name by rememberSaveable(draftKey) { mutableStateOf(initialDraft.name) }
    var barcode by rememberSaveable(draftKey) { mutableStateOf(initialDraft.barcode) }
    var categoryName by rememberSaveable(draftKey) { mutableStateOf(initialDraft.category.name) }
    val category = runCatching { ProductCategory.valueOf(categoryName) }.getOrDefault(ProductCategory.ALMACEN)
    var customCategoryName by rememberSaveable(draftKey) { mutableStateOf(initialDraft.customCategoryName) }
    var description by rememberSaveable(draftKey) { mutableStateOf(initialDraft.description) }
    var unitName by rememberSaveable(draftKey) { mutableStateOf(initialDraft.unit.name) }
    val unit = SaleUnit.fromRaw(unitName)
    var salePrice by rememberSaveable(draftKey) { mutableStateOf(initialDraft.salePrice) }
    var costPrice by rememberSaveable(draftKey) { mutableStateOf(initialDraft.costPrice) }
    var stock by rememberSaveable(draftKey) { mutableStateOf(initialDraft.stock) }
    var minStock by rememberSaveable(draftKey) { mutableStateOf(initialDraft.minStock) }
    var suggestedImageKey by rememberSaveable(draftKey) { mutableStateOf(initialDraft.suggestedImageKey) }
    var imageUrl by rememberSaveable(draftKey) { mutableStateOf(initialDraft.imageUrl) }
    var uploadingLocalImageUri by rememberSaveable(draftKey) { mutableStateOf<String?>(null) }
    var entryDateMillis by rememberSaveable(draftKey) { mutableStateOf(initialDraft.entryDateMillis) }
    var expirationDateMillis by rememberSaveable(draftKey) { mutableStateOf(initialDraft.expirationDateMillis) }
    var supplierId by rememberSaveable(draftKey) { mutableStateOf(initialDraft.supplierId) }
    var supplierName by rememberSaveable(draftKey) { mutableStateOf(initialDraft.supplierName) }
    var presentationRows by rememberSaveable(draftKey, stateSaver = PresentationDraftRow.ListSaver) {
        mutableStateOf(initialDraft.presentations.map { PresentationDraftRow.fromDomain(it) })
    }

    val coroutineScope = rememberCoroutineScope()
    var showExpDatePicker by remember { mutableStateOf(false) }
    var showEntryDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var manuallyPickedIcon by rememberSaveable(draftKey) {
        mutableStateOf(initialDraft.imageOrigin == ProductImageOrigin.MANUAL_ICON)
    }
    var imageOriginName by rememberSaveable(draftKey) { mutableStateOf(initialDraft.imageOrigin.name) }
    val imageOrigin = runCatching { ProductImageOrigin.valueOf(imageOriginName) }.getOrDefault(ProductImageOrigin.NONE)
    var isPersistingImage by remember { mutableStateOf(false) }
    var isAutoSearchingImage by remember { mutableStateOf(false) }
    var autoImageStatus by rememberSaveable(draftKey) { mutableStateOf<String?>(null) }
    var lastAutoQueryKey by rememberSaveable(draftKey) { mutableStateOf("") }
    var validationError by rememberSaveable(draftKey) { mutableStateOf<String?>(null) }
    var inlineSuccessMessage by rememberSaveable(draftKey) { mutableStateOf<String?>(null) }
    var catalogLookupState by remember(draftKey) { mutableStateOf<CatalogLookupUiState>(CatalogLookupUiState.Idle) }
    var pendingOverwriteCandidate by remember { mutableStateOf<ProductCatalogCandidate?>(null) }
    var pendingCameraFilePath by rememberSaveable(draftKey) { mutableStateOf<String?>(null) }

    val duplicateBarcodeProduct = remember(barcode, existingProducts, initialDraft.existingId) {
        val clean = barcode.trim()
        if (clean.isEmpty()) null
        else existingProducts.firstOrNull { p ->
            p.id != initialDraft.existingId && (
                p.barcode.equals(clean, ignoreCase = true) ||
                    p.presentations.any { it.barcode.equals(clean, ignoreCase = true) }
                )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetProductId = pendingProductId
            isPersistingImage = true
            validationError = null
            inlineSuccessMessage = null
            coroutineScope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    ProductImageStorage.persistPickedImage(context, uri)
                }
                if (savedUri == null) {
                    isPersistingImage = false
                    validationError = "No se pudo leer o procesar la imagen seleccionada de la galería."
                    return@launch
                }
                uploadingLocalImageUri = savedUri
                autoImageStatus = "Subiendo imagen a la nube..."
                val uploadRes = ProductImageStorage.uploadProductImage(savedUri, targetProductId)
                uploadingLocalImageUri = null
                isPersistingImage = false
                uploadRes.onSuccess { downloadUrl ->
                    imageUrl = downloadUrl
                    imageOriginName = ProductImageOrigin.GALLERY.name
                    manuallyPickedIcon = false
                    autoImageStatus = "Imagen subida desde galería"
                    inlineSuccessMessage = "Imagen de galería subida y guardada en el producto."
                }.onFailure { err ->
                    autoImageStatus = null
                    validationError = err.localizedMessage
                        ?: "No se pudo subir la imagen a Firebase Storage. No se guardó ninguna URL."
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedPath = pendingCameraFilePath
        pendingCameraFilePath = null
        if (success && capturedPath != null) {
            val targetProductId = pendingProductId
            isPersistingImage = true
            validationError = null
            inlineSuccessMessage = null
            coroutineScope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    ProductImageStorage.persistCameraFile(context, File(capturedPath))
                }
                if (savedUri == null) {
                    isPersistingImage = false
                    validationError = "No se pudo procesar la fotografía tomada."
                    return@launch
                }
                uploadingLocalImageUri = savedUri
                autoImageStatus = "Subiendo fotografía a la nube..."
                val uploadRes = ProductImageStorage.uploadProductImage(savedUri, targetProductId)
                uploadingLocalImageUri = null
                isPersistingImage = false
                uploadRes.onSuccess { downloadUrl ->
                    imageUrl = downloadUrl
                    imageOriginName = ProductImageOrigin.CAMERA.name
                    manuallyPickedIcon = false
                    autoImageStatus = "Foto subida desde cámara"
                    inlineSuccessMessage = "Foto tomada, subida y guardada en el producto."
                }.onFailure { err ->
                    autoImageStatus = null
                    validationError = err.localizedMessage
                        ?: "No se pudo subir la fotografía a Firebase Storage. No se guardó ninguna URL."
                }
            }
        } else if (capturedPath != null) {
            runCatching { File(capturedPath).delete() }
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
            val photoFile = File(cameraDir, "prod_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCameraFilePath = photoFile.absolutePath
            takePictureLauncher.launch(uri)
        }.onFailure {
            validationError = "No se pudo abrir la cámara en este dispositivo."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            validationError = "Se necesita permiso de cámara para tomar la fotografía del producto."
        }
    }

    // Automatic web image & metadata lookup when typing product name or barcode
    LaunchedEffect(name, barcode, imageOrigin) {
        val allowsAutoImage = imageOrigin == ProductImageOrigin.NONE ||
            imageOrigin == ProductImageOrigin.AUTO_WEB
        if (!allowsAutoImage) {
            isAutoSearchingImage = false
            return@LaunchedEffect
        }

        val cleanCode = barcode.trim()
        val cleanName = name.trim()

        if (cleanCode.length >= 6) {
            val queryKey = "bc:$cleanCode"
            if (queryKey == lastAutoQueryKey && !imageUrl.isNullOrBlank()) return@LaunchedEffect
            delay(650L)
            if (imageOrigin != ProductImageOrigin.NONE && imageOrigin != ProductImageOrigin.AUTO_WEB) {
                return@LaunchedEffect
            }
            lastAutoQueryKey = queryKey
            isAutoSearchingImage = true
            val result = suspendCancellableCoroutine<Result<ProductCatalogCandidate?>> { cont ->
                onSearchCatalogByBarcode(cleanCode) { res ->
                    if (cont.isActive) cont.resume(res)
                }
            }
            isAutoSearchingImage = false
            val candidate = result.getOrNull()
            if (candidate != null && (imageOrigin == ProductImageOrigin.NONE || imageOrigin == ProductImageOrigin.AUTO_WEB)) {
                if (name.isBlank() && candidate.name.isNotBlank()) {
                    name = candidate.name
                    if (!manuallyPickedIcon) {
                        categoryName = candidate.category.name
                        customCategoryName = null
                        unitName = candidate.unit.name
                        suggestedImageKey = candidate.suggestedImageKey
                    }
                }
                if (!candidate.imageUrl.isNullOrBlank()) {
                    imageUrl = candidate.imageUrl
                    imageOriginName = ProductImageOrigin.AUTO_WEB.name
                    autoImageStatus = "Imagen automática (${candidate.sourceLabel})"
                }
            }
        } else if (cleanName.length >= 3) {
            val queryKey = "name:${cleanName.lowercase()}"
            if (queryKey == lastAutoQueryKey && !imageUrl.isNullOrBlank()) return@LaunchedEffect
            delay(800L)
            if (imageOrigin != ProductImageOrigin.NONE && imageOrigin != ProductImageOrigin.AUTO_WEB) {
                return@LaunchedEffect
            }
            lastAutoQueryKey = queryKey
            isAutoSearchingImage = true
            val result = suspendCancellableCoroutine<Result<List<ProductCatalogCandidate>>> { cont ->
                onSearchCatalogByQuery(cleanName) { res ->
                    if (cont.isActive) cont.resume(res)
                }
            }
            isAutoSearchingImage = false
            val best = result.getOrNull()?.firstOrNull { !it.imageUrl.isNullOrBlank() }
            if (best != null && (imageOrigin == ProductImageOrigin.NONE || imageOrigin == ProductImageOrigin.AUTO_WEB)) {
                imageUrl = best.imageUrl
                imageOriginName = ProductImageOrigin.AUTO_WEB.name
                autoImageStatus = "Imagen automática (${best.sourceLabel})"
            }
        } else {
            isAutoSearchingImage = false
        }
    }

    fun applyCandidate(candidate: ProductCatalogCandidate) {
        name = candidate.name
        if (candidate.barcode.isNotBlank()) {
            barcode = candidate.barcode
        }
        categoryName = candidate.category.name
        customCategoryName = null
        unitName = candidate.unit.name
        suggestedImageKey = candidate.suggestedImageKey
        if (!candidate.imageUrl.isNullOrBlank()) {
            imageUrl = candidate.imageUrl
            imageOriginName = ProductImageOrigin.MANUAL_WEB.name
        }
        autoImageStatus = "Imagen (${candidate.sourceLabel})"
        manuallyPickedIcon = false
        catalogLookupState = CatalogLookupUiState.Idle
        inlineSuccessMessage = "Datos aplicados desde ${candidate.sourceLabel}"
    }

    fun requestApplyCandidate(candidate: ProductCatalogCandidate) {
        val hasDifferentName = name.isNotBlank() && !name.trim().equals(candidate.name, ignoreCase = true)
        val hasDifferentImage = !imageUrl.isNullOrBlank() && !candidate.imageUrl.isNullOrBlank() &&
            imageUrl != candidate.imageUrl
        if (hasDifferentName || hasDifferentImage) {
            pendingOverwriteCandidate = candidate
        } else {
            applyCandidate(candidate)
        }
    }

    fun triggerBarcodeCatalogLookup() {
        val cleanCode = barcode.trim()
        if (cleanCode.length < 4) {
            validationError = "Ingresa al menos 4 dígitos en el código de barras para buscar."
            return
        }
        validationError = null
        catalogLookupState = CatalogLookupUiState.Searching("Buscando código $cleanCode...")
        onSearchCatalogByBarcode(cleanCode) { res ->
            res.onSuccess { candidate ->
                catalogLookupState = if (candidate != null) {
                    CatalogLookupUiState.ResultsReady(
                        statusMessage = if (candidate.imageUrl != null) {
                            "Producto e imagen encontrados (${candidate.sourceLabel})"
                        } else {
                            "Producto encontrado (${candidate.sourceLabel})"
                        },
                        candidates = listOf(candidate)
                    )
                } else {
                    CatalogLookupUiState.NotFound("No encontramos el código $cleanCode en Open Food/Products Facts.")
                }
            }.onFailure {
                catalogLookupState = CatalogLookupUiState.ConnectionError(
                    "Error de conexión al consultar el catálogo online. Verifica internet e intenta de nuevo."
                )
            }
        }
    }

    fun triggerNameCatalogSearch() {
        val cleanQuery = name.trim()
        if (cleanQuery.length < 2) {
            if (barcode.trim().length >= 4) {
                triggerBarcodeCatalogLookup()
            } else {
                validationError = "Escribe el nombre o marca del producto (mín. 2 letras) para buscar online."
            }
            return
        }
        validationError = null
        catalogLookupState = CatalogLookupUiState.Searching("Buscando \"$cleanQuery\"...")
        onSearchCatalogByQuery(cleanQuery) { res ->
            res.onSuccess { list ->
                catalogLookupState = if (list.isEmpty()) {
                    CatalogLookupUiState.NotFound("No encontramos coincidencias para \"$cleanQuery\".")
                } else {
                    val withImgCount = list.count { !it.imageUrl.isNullOrBlank() }
                    CatalogLookupUiState.ResultsReady(
                        statusMessage = if (withImgCount > 0) {
                            "${list.size} coincidencia(s) ($withImgCount con imagen)"
                        } else {
                            "${list.size} coincidencia(s) encontradas"
                        },
                        candidates = list
                    )
                }
            }.onFailure {
                catalogLookupState = CatalogLookupUiState.ConnectionError(
                    "Error de conexión al buscar por nombre. Puedes cargar imagen desde Cámara o Galería."
                )
            }
        }
    }

    fun buildPresentationModels(): Pair<List<ProductPresentation>, String?> {
        val result = mutableListOf<ProductPresentation>()
        for ((index, row) in presentationRows.withIndex()) {
            val cleanRowName = row.name.trim()
            if (cleanRowName.isEmpty()) {
                return emptyList<ProductPresentation>() to "La presentación #${index + 1} necesita un nombre."
            }
            val equiv = row.unitsEquivalentText.replace(",", ".").toDoubleOrNull()
            if (equiv == null || !equiv.isFinite() || equiv <= 0.0) {
                return emptyList<ProductPresentation>() to "La equivalencia de \"$cleanRowName\" debe ser mayor a 0."
            }
            val presPrice = parseGuaraniesInput(row.salePriceText)
            val cleanPresBarcode = row.barcode.trim()
            if (cleanPresBarcode.isNotEmpty()) {
                if (cleanPresBarcode.equals(barcode.trim(), ignoreCase = true)) {
                    return emptyList<ProductPresentation>() to "El código de \"$cleanRowName\" no puede ser igual al del producto base."
                }
                val conflict = existingProducts.firstOrNull { p ->
                    p.id != initialDraft.existingId && (
                        p.barcode.equals(cleanPresBarcode, ignoreCase = true) ||
                            p.presentations.any { it.barcode.equals(cleanPresBarcode, ignoreCase = true) }
                        )
                }
                if (conflict != null) {
                    return emptyList<ProductPresentation>() to "El código de \"$cleanRowName\" ya pertenece a \"${conflict.name}\"."
                }
            }
            result.add(
                ProductPresentation(
                    id = row.id.ifBlank { "pres_${index + 1}" },
                    name = cleanRowName,
                    unitsEquivalent = equiv,
                    salePrice = presPrice,
                    barcode = cleanPresBarcode,
                    isDefault = row.isDefault
                )
            )
        }
        return ProductPresentation.sanitize(result) to null
    }

    fun resetForAnotherProduct() {
        val savedName = name.trim()
        pendingProductId = UUID.randomUUID().toString()
        name = ""
        barcode = ""
        description = ""
        salePrice = ""
        costPrice = ""
        stock = "10"
        imageUrl = null
        uploadingLocalImageUri = null
        imageOriginName = ProductImageOrigin.NONE.name
        autoImageStatus = null
        lastAutoQueryKey = ""
        expirationDateMillis = null
        presentationRows = emptyList()
        manuallyPickedIcon = false
        suggestedImageKey = ProduceCatalogSuggester.defaultKeyForCategory(category)
        validationError = null
        inlineSuccessMessage = "\"$savedName\" guardado. Puedes cargar el siguiente."
    }

    fun submitProduct(keepOpenForMore: Boolean) {
        validationError = null
        inlineSuccessMessage = null

        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            validationError = "Ingresa el nombre del producto antes de guardar."
            return
        }
        if (duplicateBarcodeProduct != null) {
            validationError = "El código de barras ya pertenece a \"${duplicateBarcodeProduct.name}\"."
            return
        }
        val parsedStock = stock.replace(",", ".").toDoubleOrNull()
        if (parsedStock == null || !parsedStock.isFinite() || parsedStock < 0.0) {
            validationError = "La cantidad en stock debe ser un número válido (0 o mayor)."
            return
        }
        val parsedMin = if (minStock.isBlank()) 2.0 else minStock.replace(",", ".").toDoubleOrNull()
        if (parsedMin == null || !parsedMin.isFinite() || parsedMin < 0.0) {
            validationError = "El stock mínimo debe ser un número válido (0 o mayor)."
            return
        }

        val (builtPresentations, presError) = buildPresentationModels()
        if (presError != null) {
            validationError = presError
            return
        }

        var parsedSale = parseGuaraniesInput(salePrice)
        val parsedCost = parseGuaraniesInput(costPrice)
        if (parsedSale <= 0.0) {
            val pricedPres = builtPresentations.firstOrNull { it.isDefault && it.salePrice > 0.0 }
                ?: builtPresentations.firstOrNull { it.salePrice > 0.0 }
            if (pricedPres != null) {
                parsedSale = roundGuaranies(pricedPres.salePrice / pricedPres.unitsEquivalent)
            } else {
                validationError = "Ingresa un precio de venta mayor a ₲ 0."
                return
            }
        }

        val safeImageUrl = imageUrl?.takeUnless { ProductImageStorage.isTemporaryOrLocalUri(it) }
        onPreferredProductIdChanged(pendingProductId)

        onSave(
            initialDraft.existingId,
            cleanName,
            barcode.trim(),
            category,
            customCategoryName,
            description.trim(),
            unit,
            parsedSale,
            parsedCost,
            parsedStock,
            parsedMin,
            suggestedImageKey,
            safeImageUrl,
            entryDateMillis,
            expirationDateMillis,
            supplierId,
            supplierName?.trim(),
            builtPresentations,
            keepOpenForMore,
            { err -> validationError = err },
            {
                if (keepOpenForMore) {
                    resetForAnotherProduct()
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialDraft.existingId == null) "Nuevo Producto" else "Editar Producto",
                    style = MaterialTheme.typography.headlineSmall
                )
                Row {
                    if (initialDraft.existingId != null && onDuplicate != null) {
                        IconButton(onClick = onDuplicate) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicar producto",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (initialDraft.existingId != null && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("editor_delete_product_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar producto",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (!inlineSuccessMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_editor_success")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = inlineSuccessMessage!!,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (!initialDraft.detectionNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = initialDraft.detectionNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Auto-suggested product image preview card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProduceProductImage(
                        suggestedImageKey = suggestedImageKey,
                        imageUrl = uploadingLocalImageUri ?: imageUrl,
                        contentDescription = "Vista previa de imagen del producto",
                        modifier = Modifier.size(82.dp),
                        cornerRadius = 16.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isPersistingImage -> "Subiendo imagen a la nube..."
                                isAutoSearchingImage -> "Buscando imagen en Google..."
                                !imageUrl.isNullOrBlank() -> "Fotografía del producto"
                                else -> "Imagen sugerida automáticamente"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = autoImageStatus
                                ?: "Se busca automáticamente al escribir nombre o código, o elige Galería.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isPersistingImage,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("product_gallery_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Galería", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    val hasCam = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCam) {
                                        launchCameraCapture()
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                enabled = !isPersistingImage,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("product_camera_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cámara", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { triggerNameCatalogSearch() },
                                enabled = !isPersistingImage,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("product_search_online_button")
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Buscar online", style = MaterialTheme.typography.labelMedium)
                            }
                            if (!imageUrl.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        imageUrl = null
                                        uploadingLocalImageUri = null
                                        imageOriginName = ProductImageOrigin.MANUAL_ICON.name
                                        autoImageStatus = null
                                    },
                                    enabled = !isPersistingImage,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Usar sugerida", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            when (val lookup = catalogLookupState) {
                is CatalogLookupUiState.Idle -> Unit
                is CatalogLookupUiState.Searching -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_lookup_searching")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = lookup.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                is CatalogLookupUiState.NotFound,
                is CatalogLookupUiState.ConnectionError -> {
                    val isError = lookup is CatalogLookupUiState.ConnectionError
                    val msg = if (lookup is CatalogLookupUiState.NotFound) {
                        lookup.message
                    } else {
                        (lookup as CatalogLookupUiState.ConnectionError).message
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = if (isError) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_lookup_status")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { catalogLookupState = CatalogLookupUiState.Idle },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar aviso", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                is CatalogLookupUiState.ResultsReady -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_lookup_results")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lookup.statusMessage,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { catalogLookupState = CatalogLookupUiState.Idle },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar resultados", modifier = Modifier.size(16.dp))
                                }
                            }
                            lookup.candidates.take(5).forEachIndexed { idx, candidate ->
                                Surface(
                                    onClick = { requestApplyCandidate(candidate) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("catalog_candidate_$idx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        ProduceProductImage(
                                            suggestedImageKey = candidate.suggestedImageKey,
                                            imageUrl = candidate.imageUrl,
                                            contentDescription = candidate.name,
                                            modifier = Modifier.size(48.dp),
                                            cornerRadius = 10.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = candidate.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(candidate.sourceLabel)
                                                    if (candidate.barcode.isNotBlank()) append(" · ${candidate.barcode}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        TextButton(
                                            onClick = { requestApplyCandidate(candidate) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Aplicar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick visual icon overrides
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProduceCatalogSuggester.allImageOptions) { option ->
                    val selected = suggestedImageKey == option.key && imageUrl.isNullOrBlank()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.clickable {
                            imageUrl = null
                            uploadingLocalImageUri = null
                            suggestedImageKey = option.key
                            manuallyPickedIcon = true
                            imageOriginName = ProductImageOrigin.MANUAL_ICON.name
                            autoImageStatus = null
                        }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(6.dp)
                        ) {
                            SuggestedProduceVisual(
                                imageKey = option.key,
                                contentDescription = option.label,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { updated ->
                    name = updated
                    validationError = null
                    if (!manuallyPickedIcon) {
                        val autoCat = ProduceCatalogSuggester.suggestCategory(updated)
                        if (updated.isNotBlank() && autoCat != ProductCategory.ALMACEN && customCategoryName == null) {
                            categoryName = autoCat.name
                        }
                        suggestedImageKey = ProduceCatalogSuggester.suggestImageKey(updated, category)
                    }
                },
                label = { Text("Nombre del producto *") },
                placeholder = { Text("Ej. Huevo, Tomate Saladette, Coca-Cola 2L...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción (opcional)") },
                placeholder = { Text("Ej. Primera calidad, envase retornable...") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = {
                        barcode = it
                        validationError = null
                    },
                    label = { Text("Código de barras / PLU") },
                    isError = duplicateBarcodeProduct != null,
                    supportingText = duplicateBarcodeProduct?.let {
                        { Text("Ya pertenece a \"${it.name}\"") }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_barcode_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { triggerBarcodeCatalogLookup() },
                    enabled = barcode.trim().length >= 4 && catalogLookupState !is CatalogLookupUiState.Searching,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("product_lookup_barcode_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Buscar código online")
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = {
                        onRequestScanBarcode(
                            ProductDraft(
                                existingId = initialDraft.existingId,
                                name = name,
                                barcode = barcode,
                                category = category,
                                customCategoryName = customCategoryName,
                                description = description,
                                unit = unit,
                                salePrice = salePrice,
                                costPrice = costPrice,
                                stock = stock,
                                minStock = minStock,
                                suggestedImageKey = suggestedImageKey,
                                imageUrl = imageUrl,
                                entryDateMillis = entryDateMillis,
                                expirationDateMillis = expirationDateMillis,
                                supplierId = supplierId,
                                supplierName = supplierName,
                                presentations = buildPresentationModels().first,
                                imageOrigin = imageOrigin,
                                pendingProductId = pendingProductId
                            )
                        )
                    },
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(NandeBarcodeIcon, contentDescription = "Escanear código de barras")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Categoría", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = customCategoryName == null && category == cat,
                        onClick = {
                            categoryName = cat.name
                            customCategoryName = null
                            if (!manuallyPickedIcon) {
                                suggestedImageKey = ProduceCatalogSuggester.suggestImageKey(name, cat)
                            }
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
                customCategories.forEach { customCat ->
                    FilterChip(
                        selected = customCategoryName.equals(customCat.name, ignoreCase = true),
                        onClick = {
                            customCategoryName = customCat.name
                            categoryName = ProductCategory.ALMACEN.name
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

            Spacer(modifier = Modifier.height(10.dp))

            Text("Unidad de medida base", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SaleUnit.entries.forEach { saleUnit ->
                    FilterChip(
                        selected = unit == saleUnit,
                        onClick = { unitName = saleUnit.name },
                        label = { Text(saleUnit.fullLabel) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = costPrice,
                    onValueChange = { costPrice = it },
                    label = { Text("Precio de compra") },
                    prefix = { Text("₲ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = salePrice,
                    onValueChange = {
                        salePrice = it
                        validationError = null
                    },
                    label = { Text("Precio de venta base *") },
                    prefix = { Text("₲ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_sale_price_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stock,
                    onValueChange = {
                        stock = it
                        validationError = null
                    },
                    label = { Text("Cantidad (${unit.shortLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_stock_input")
                )
                OutlinedTextField(
                    value = minStock,
                    onValueChange = {
                        minStock = it
                        validationError = null
                    },
                    label = { Text("Stock mínimo alerta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Presentations section (shared base stock)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_presentations_section")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Presentaciones de venta (opcional)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Todas descuentan del mismo stock base (ej. cubeta de 30, docena, unidad).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val nextIndex = presentationRows.size + 1
                                presentationRows = presentationRows + PresentationDraftRow(
                                    id = "pres_${System.currentTimeMillis()}_$nextIndex",
                                    name = "",
                                    unitsEquivalentText = "1",
                                    salePriceText = "",
                                    barcode = "",
                                    isDefault = presentationRows.isEmpty()
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_presentation_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Agregar presentación", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = {
                                presentationRows = ProduceCatalogSuggester.defaultEggPresentations()
                                    .map { PresentationDraftRow.fromDomain(it) }
                                if (unit != SaleUnit.UNID) unitName = SaleUnit.UNID.name
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("load_egg_presentations_button")
                        ) {
                            Text("Pack Huevo (30/15/12/6/1)", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val baseUnitSalePrice = parseGuaraniesInput(salePrice)
                    presentationRows.forEachIndexed { idx, row ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (row.isDefault) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = row.isDefault,
                                        onClick = {
                                            presentationRows = presentationRows.mapIndexed { i, item ->
                                                item.copy(isDefault = i == idx)
                                            }
                                        },
                                        label = { Text(if (row.isDefault) "Principal" else "Hacer principal") }
                                    )
                                    IconButton(
                                        onClick = {
                                            presentationRows = presentationRows.filterIndexed { i, _ -> i != idx }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Quitar presentación",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = row.name,
                                    onValueChange = { updated ->
                                        presentationRows = presentationRows.toMutableList().apply {
                                            this[idx] = row.copy(name = updated)
                                        }
                                        validationError = null
                                    },
                                    label = { Text("Nombre (ej. Una cubeta, Media docena)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("presentation_name_$idx")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = row.unitsEquivalentText,
                                        onValueChange = { updated ->
                                            presentationRows = presentationRows.toMutableList().apply {
                                                this[idx] = row.copy(unitsEquivalentText = updated)
                                            }
                                        },
                                        label = { Text("Equiv. (${unit.shortLabel})") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("presentation_units_$idx")
                                    )
                                    val eq = row.unitsEquivalentText.replace(",", ".").toDoubleOrNull() ?: 1.0
                                    val autoPriceHint = if (baseUnitSalePrice > 0.0) {
                                        "Auto: ${formatGuaranies(baseUnitSalePrice * eq)}"
                                    } else {
                                        "Precio venta"
                                    }
                                    OutlinedTextField(
                                        value = row.salePriceText,
                                        onValueChange = { updated ->
                                            presentationRows = presentationRows.toMutableList().apply {
                                                this[idx] = row.copy(salePriceText = updated)
                                            }
                                        },
                                        label = { Text("Precio ₲") },
                                        placeholder = { Text(autoPriceHint) },
                                        prefix = { Text("₲ ") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .testTag("presentation_price_$idx")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Entry date field
            Text("Fecha de ingreso", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                onClick = { showEntryDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Ingreso: ${formatLocalDate(entryDateMillis)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ExpirationDateField(
                expirationDateMillis = expirationDateMillis,
                onSelectMillis = { expirationDateMillis = it },
                onOpenDatePicker = { showExpDatePicker = true }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Supplier selection
            Text("Proveedor (opcional)", style = MaterialTheme.typography.labelLarge)
            if (suppliers.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    item {
                        FilterChip(
                            selected = supplierId == null && supplierName.isNullOrBlank(),
                            onClick = {
                                supplierId = null
                                supplierName = null
                            },
                            label = { Text("Ninguno") }
                        )
                    }
                    items(suppliers, key = { it.id }) { sup ->
                        FilterChip(
                            selected = supplierId == sup.id,
                            onClick = {
                                supplierId = sup.id
                                supplierName = sup.name
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(sup.name) }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = supplierName.orEmpty(),
                onValueChange = {
                    supplierName = it.takeIf { s -> s.isNotBlank() }
                    if (suppliers.none { s -> s.name == it }) {
                        supplierId = null
                    }
                },
                label = { Text("Nombre del proveedor") },
                placeholder = { Text("Ej. Distribuidora Central...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!validationError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_editor_error")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (initialDraft.existingId == null) {
                    OutlinedButton(
                        onClick = { submitProduct(keepOpenForMore = true) },
                        enabled = !isBusy && !isPersistingImage,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("save_and_add_another_button")
                    ) {
                        Text("Guardar y otro", maxLines = 1)
                    }
                }
                Button(
                    onClick = { submitProduct(keepOpenForMore = false) },
                    enabled = !isBusy && !isPersistingImage,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(54.dp)
                        .testTag("save_product_button")
                ) {
                    Text(
                        text = if (isBusy) "Guardando..." else "Guardar",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && initialDraft.existingId != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar producto?") },
            text = {
                Text("Se eliminará \"${name.ifBlank { initialDraft.name }}\" del inventario de este dispositivo y de la nube.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialDraft.existingId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_product_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showExpDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = expirationDateMillis ?: todayUtcMidnightMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showExpDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        expirationDateMillis = pickerState.selectedDateMillis
                        showExpDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showExpDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEntryDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = entryDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showEntryDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showEntryDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showEntryDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pendingOverwriteCandidate != null) {
        val candidate = pendingOverwriteCandidate!!
        AlertDialog(
            onDismissRequest = { pendingOverwriteCandidate = null },
            title = { Text("¿Reemplazar datos actuales?") },
            text = {
                Text(
                    "Se aplicarán el nombre \"${candidate.name}\", la categoría sugerida y la imagen encontrada (${candidate.sourceLabel}). ¿Deseas reemplazar los valores actuales?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingOverwriteCandidate = null
                        applyCandidate(candidate)
                    },
                    modifier = Modifier.testTag("confirm_apply_catalog_candidate")
                ) {
                    Text("Reemplazar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOverwriteCandidate = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpirationDateField(
    expirationDateMillis: Long?,
    onSelectMillis: (Long?) -> Unit,
    onOpenDatePicker: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Fecha de vencimiento (opcional)", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            onClick = onOpenDatePicker,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expiration_date_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (expirationDateMillis != null) {
                            "Vence: ${formatExpirationDate(expirationDateMillis)}"
                        } else {
                            "Sin vencimiento · Toca para elegir"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (expirationDateMillis != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (expirationDateMillis != null) {
                    IconButton(
                        onClick = { onSelectMillis(null) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Quitar fecha de caducidad",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val today = remember { todayUtcMidnightMillis() }
        val dayMs = 24L * 60L * 60L * 1000L
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "+7 días" to (today + 7L * dayMs),
                "+15 días" to (today + 15L * dayMs),
                "+1 mes" to (today + 30L * dayMs),
                "+3 meses" to (today + 90L * dayMs)
            ).forEach { (label, target) ->
                FilterChip(
                    selected = expirationDateMillis == target,
                    onClick = { onSelectMillis(target) },
                    label = { Text(label) }
                )
            }
        }
    }
}

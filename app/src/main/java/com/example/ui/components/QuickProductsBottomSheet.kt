package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.ProduceCatalogSuggester
import com.example.data.QuickProductTemplate
import com.example.model.CustomQuickTemplate
import com.example.model.ProductCategory
import com.example.model.ProductPresentation
import com.example.model.SaleUnit
import com.example.model.formatGuaranies
import com.example.model.formatGuaraniesInput
import com.example.model.parseGuaraniesInput
import com.example.model.roundGuaranies
import com.example.model.todayUtcMidnightMillis

private data class QuickPresentationRowState(
    val id: String,
    val name: String,
    val unitsEquivalentText: String,
    val salePriceText: String,
    val isDefault: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickProductsBottomSheet(
    customTemplates: List<CustomQuickTemplate> = emptyList(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreateProduct: (
        name: String,
        category: ProductCategory,
        unit: SaleUnit,
        salePrice: Double,
        costPrice: Double,
        stock: Double,
        minStock: Double,
        suggestedImageKey: String,
        expirationDateMillis: Long?,
        presentations: List<ProductPresentation>,
        keepOpenForMore: Boolean,
        onError: (String) -> Unit,
        onSaved: () -> Unit
    ) -> Unit,
    onSaveCustomTemplate: (
        name: String,
        category: ProductCategory,
        unit: SaleUnit,
        suggestedImageKey: String,
        defaultSalePrice: Double,
        defaultCostPrice: Double,
        defaultStock: Double,
        defaultMinStock: Double,
        presentations: List<ProductPresentation>
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteCustomTemplate: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategoryFilter by remember { mutableStateOf<ProductCategory?>(null) }
    var activeTemplate by remember { mutableStateOf<QuickProductTemplate?>(null) }

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ProductCategory.ALMACEN) }
    var unit by remember { mutableStateOf(SaleUnit.UNID) }
    var salePrice by remember { mutableStateOf("") }
    var costPrice by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("10") }
    var minStock by remember { mutableStateOf("2") }
    var imageKey by remember { mutableStateOf("huevo") }
    var expirationDateMillis by remember { mutableStateOf<Long?>(null) }
    var saveAsCustomTemplate by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var presentationRows by remember { mutableStateOf<List<QuickPresentationRowState>>(emptyList()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var inlineSuccessMessage by remember { mutableStateOf<String?>(null) }
    var pendingDeleteTemplate by remember { mutableStateOf<QuickProductTemplate?>(null) }

    val mergedTemplates = remember(customTemplates) {
        val mappedCustom = customTemplates.map { ct ->
            QuickProductTemplate(
                id = ct.id,
                name = ct.name,
                category = ProductCategory.fromRaw(ct.category),
                unit = SaleUnit.fromRaw(ct.unit),
                suggestedImageKey = ct.suggestedImageKey,
                defaultStock = ct.defaultStock,
                defaultMinStock = ct.defaultMinStock,
                defaultSalePrice = ct.defaultSalePrice,
                defaultCostPrice = ct.defaultCostPrice,
                isCustom = true,
                defaultPresentations = ct.presentations
            )
        }
        mappedCustom + ProduceCatalogSuggester.quickProductTemplates
    }

    fun mapToRowState(list: List<ProductPresentation>): List<QuickPresentationRowState> =
        list.mapIndexed { idx, p ->
            QuickPresentationRowState(
                id = p.id.ifBlank { "pres_${idx + 1}" },
                name = p.name,
                unitsEquivalentText = if (p.unitsEquivalent % 1.0 == 0.0) {
                    p.unitsEquivalent.toInt().toString()
                } else {
                    p.unitsEquivalent.toString()
                },
                salePriceText = if (p.salePrice > 0.0) formatGuaraniesInput(p.salePrice) else "",
                isDefault = p.isDefault
            )
        }

    fun selectTemplate(template: QuickProductTemplate) {
        activeTemplate = template
        name = template.name
        category = template.category
        unit = template.unit
        salePrice = formatGuaraniesInput(template.defaultSalePrice)
        costPrice = formatGuaraniesInput(template.defaultCostPrice)
        stock = if (template.defaultStock % 1.0 == 0.0) {
            template.defaultStock.toInt().toString()
        } else {
            template.defaultStock.toString()
        }
        minStock = if (template.defaultMinStock % 1.0 == 0.0) {
            template.defaultMinStock.toInt().toString()
        } else {
            template.defaultMinStock.toString()
        }
        imageKey = template.suggestedImageKey
        expirationDateMillis = null
        saveAsCustomTemplate = false
        presentationRows = mapToRowState(template.defaultPresentations)
        validationError = null
        inlineSuccessMessage = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (activeTemplate != null) {
                    IconButton(onClick = {
                        activeTemplate = null
                        validationError = null
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver a plantillas rápidas"
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeTemplate == null) "Botones rápidos" else "Completar datos del producto",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (activeTemplate == null) {
                            "Huevo con 5 presentaciones compartidas, bebidas, almacén, frutas/verduras y plantillas propias."
                        } else {
                            "Define precio, stock base y presentaciones de venta."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!inlineSuccessMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .testTag("quick_success_banner")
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

            if (!validationError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .testTag("quick_error_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (activeTemplate == null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { selectedCategoryFilter = null },
                            label = { Text("Todos") }
                        )
                    }
                    items(ProductCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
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
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        selectTemplate(
                            QuickProductTemplate(
                                id = "q_custom",
                                name = "",
                                category = selectedCategoryFilter ?: ProductCategory.ALMACEN,
                                unit = SaleUnit.UNID,
                                suggestedImageKey = ProduceCatalogSuggester.defaultKeyForCategory(
                                    selectedCategoryFilter ?: ProductCategory.ALMACEN
                                ),
                                defaultStock = 10.0,
                                defaultMinStock = 2.0
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_custom_template_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Crear plantilla o producto rápido personalizado")
                }

                Spacer(modifier = Modifier.height(12.dp))

                val templates = remember(selectedCategoryFilter, mergedTemplates) {
                    if (selectedCategoryFilter == null) {
                        mergedTemplates
                    } else {
                        mergedTemplates.filter { it.category == selectedCategoryFilter }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { template ->
                        val isHuevoMain = template.id == "q_huevo"
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isHuevoMain) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (isHuevoMain) 1.5.dp else 1.dp,
                                color = when {
                                    isHuevoMain -> MaterialTheme.colorScheme.primary
                                    template.isCustom -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectTemplate(template) }
                                .testTag("quick_template_${template.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                ProduceProductImage(
                                    suggestedImageKey = template.suggestedImageKey,
                                    imageUrl = null,
                                    contentDescription = template.name,
                                    modifier = Modifier.size(48.dp),
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isHuevoMain) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = template.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${template.category.label} · ${template.unit.shortLabel}" +
                                            if (template.isCustom) " · Personalizada" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (template.defaultPresentations.isNotEmpty()) {
                                        Text(
                                            text = "${template.defaultPresentations.size} presentaciones · Cubeta (30), 1/2 (15), Docena (12), 1/2 doc (6), Unid",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (template.isCustom) {
                                    IconButton(onClick = { pendingDeleteTemplate = template }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar plantilla ${template.name}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isHuevoMain) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isHuevoMain) "Principal" else "Elegir",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isHuevoMain) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ProduceProductImage(
                        suggestedImageKey = imageKey,
                        imageUrl = null,
                        contentDescription = name,
                        modifier = Modifier.size(58.dp),
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { updated ->
                            name = updated
                            validationError = null
                            imageKey = ProduceCatalogSuggester.suggestImageKey(updated, category)
                        },
                        label = { Text("Nombre del producto *") },
                        placeholder = { Text("Ej. Huevo, Coca-Cola...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_name_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Categoría", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                imageKey = ProduceCatalogSuggester.suggestImageKey(name, cat)
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text("Unidad de medida base", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SaleUnit.entries.forEach { saleUnit ->
                        FilterChip(
                            selected = unit == saleUnit,
                            onClick = { unit = saleUnit },
                            label = { Text(saleUnit.fullLabel) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = costPrice,
                        onValueChange = { costPrice = it },
                        label = { Text("Costo por ${unit.shortLabel}") },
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
                        label = { Text("Precio por ${unit.shortLabel} *") },
                        prefix = { Text("₲ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_sale_price_input")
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
                        label = { Text("Stock inicial (${unit.shortLabel})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_stock_input")
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it },
                        label = { Text("Mínimo alerta") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("12", "30", "60", "150", "300").forEach { qty ->
                        FilterChip(
                            selected = stock == qty,
                            onClick = { stock = qty },
                            label = { Text("$qty ${unit.shortLabel}") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Presentaciones de venta (todas descuentan del mismo stock base)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_presentations_section")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Presentaciones (mismo stock base)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = {
                                    presentationRows = presentationRows + QuickPresentationRowState(
                                        id = "pres_${presentationRows.size + 1}",
                                        name = "",
                                        unitsEquivalentText = "1",
                                        salePriceText = "",
                                        isDefault = presentationRows.isEmpty()
                                    )
                                },
                                modifier = Modifier.testTag("quick_add_presentation_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Agregar")
                            }
                        }

                        val parsedUnitSale = parseGuaraniesInput(salePrice)
                        if (presentationRows.isEmpty()) {
                            Text(
                                text = "Opcional: agrega paquetes, docenas o cubetas que descuentan del stock en ${unit.shortLabel}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            presentationRows.forEachIndexed { idx, row ->
                                val eq = row.unitsEquivalentText.replace(",", ".").toDoubleOrNull() ?: 1.0
                                val autoPrice = roundGuaranies(parsedUnitSale * eq)
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = row.name,
                                                onValueChange = { updated ->
                                                    presentationRows = presentationRows.mapIndexed { i, item ->
                                                        if (i == idx) item.copy(name = updated) else item
                                                    }
                                                },
                                                label = { Text("Presentación") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .testTag("quick_pres_name_$idx")
                                            )
                                            OutlinedTextField(
                                                value = row.unitsEquivalentText,
                                                onValueChange = { updated ->
                                                    presentationRows = presentationRows.mapIndexed { i, item ->
                                                        if (i == idx) item.copy(unitsEquivalentText = updated) else item
                                                    }
                                                },
                                                label = { Text("Equiv.") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .weight(0.7f)
                                                    .testTag("quick_pres_equiv_$idx")
                                            )
                                            IconButton(
                                                onClick = {
                                                    presentationRows = presentationRows.filterIndexed { i, _ -> i != idx }
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Quitar presentación",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = row.salePriceText,
                                            onValueChange = { updated ->
                                                presentationRows = presentationRows.mapIndexed { i, item ->
                                                    if (i == idx) item.copy(salePriceText = updated) else item
                                                }
                                            },
                                            label = { Text("Precio presentación") },
                                            placeholder = {
                                                if (autoPrice > 0.0) {
                                                    Text("Auto: ${formatGuaranies(autoPrice)}")
                                                } else {
                                                    Text("Ej. 36.000")
                                                }
                                            },
                                            prefix = { Text("₲ ") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("quick_pres_price_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ExpirationDateField(
                    expirationDateMillis = expirationDateMillis,
                    onSelectMillis = { expirationDateMillis = it },
                    onOpenDatePicker = { showDatePicker = true }
                )

                if (activeTemplate?.isCustom != true) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsCustomTemplate = !saveAsCustomTemplate }
                    ) {
                        Checkbox(
                            checked = saveAsCustomTemplate,
                            onCheckedChange = { saveAsCustomTemplate = it }
                        )
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Guardar también como plantilla rápida personalizada",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                fun submitQuick(keepOpenForMore: Boolean) {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = "Ingresa el nombre del producto."
                        return
                    }
                    val parsedStock = stock.trim().replace(",", ".").toDoubleOrNull()
                    if (parsedStock == null || parsedStock < 0.0 || !parsedStock.isFinite()) {
                        validationError = "Ingresa un stock inicial válido (0 o mayor)."
                        return
                    }
                    val parsedMin = (minStock.trim().replace(",", ".").toDoubleOrNull() ?: 2.0)
                        .coerceAtLeast(0.0)
                    val parsedCost = parseGuaraniesInput(costPrice)

                    // Si solo cargó precio en cubeta/presentación y dejó el unitario en 0, calcular el unitario automáticamente
                    var parsedSale = parseGuaraniesInput(salePrice)
                    val draftPres = presentationRows.mapNotNull { row ->
                        val pName = row.name.trim()
                        val eq = row.unitsEquivalentText.replace(",", ".").toDoubleOrNull()
                        if (pName.isEmpty() || eq == null || eq <= 0.0) {
                            null
                        } else {
                            ProductPresentation(
                                id = row.id,
                                name = pName,
                                unitsEquivalent = eq,
                                salePrice = parseGuaraniesInput(row.salePriceText),
                                isDefault = row.isDefault
                            )
                        }
                    }
                    if (parsedSale <= 0.0) {
                        val pricedPres = draftPres.firstOrNull { it.salePrice > 0.0 && it.unitsEquivalent > 0.0 }
                        if (pricedPres != null) {
                            parsedSale = roundGuaranies(pricedPres.salePrice / pricedPres.unitsEquivalent)
                        }
                    }
                    if (parsedSale <= 0.0 || !parsedSale.isFinite()) {
                        validationError = "Ingresa un precio de venta mayor a 0 ₲ (en unidad base o en alguna presentación)."
                        return
                    }

                    val finalPresentations = ProductPresentation.sanitize(
                        draftPres.map { pres ->
                            if (pres.salePrice > 0.0) {
                                pres
                            } else {
                                pres.copy(salePrice = roundGuaranies(parsedSale * pres.unitsEquivalent))
                            }
                        }
                    )

                    validationError = null
                    inlineSuccessMessage = null

                    if (saveAsCustomTemplate) {
                        onSaveCustomTemplate(
                            trimmedName,
                            category,
                            unit,
                            imageKey,
                            parsedSale,
                            parsedCost,
                            parsedStock,
                            parsedMin,
                            finalPresentations
                        )
                    }
                    onCreateProduct(
                        trimmedName,
                        category,
                        unit,
                        parsedSale,
                        parsedCost,
                        parsedStock,
                        parsedMin,
                        imageKey,
                        expirationDateMillis,
                        finalPresentations,
                        keepOpenForMore,
                        { errMsg ->
                            validationError = errMsg
                        },
                        {
                            if (keepOpenForMore) {
                                inlineSuccessMessage = "\"$trimmedName\" guardado correctamente. Elige otro botón rápido."
                                activeTemplate = null
                            }
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { submitQuick(true) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_save_more_button")
                    ) {
                        Text("Guardar y otro", maxLines = 1)
                    }
                    Button(
                        onClick = { submitQuick(false) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("quick_save_close_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBusy) "Guardando..." else "Guardar", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_cancel_button")
                ) {
                    Text("Cancelar")
                }
            }
        }
    }

    if (pendingDeleteTemplate != null) {
        val target = pendingDeleteTemplate!!
        AlertDialog(
            onDismissRequest = { pendingDeleteTemplate = null },
            title = { Text("¿Eliminar plantilla rápida?") },
            text = { Text("Se eliminará la plantilla \"${target.name}\".") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomTemplate(target.id)
                        pendingDeleteTemplate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTemplate = null }) { Text("Cancelar") }
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = expirationDateMillis ?: todayUtcMidnightMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        expirationDateMillis = pickerState.selectedDateMillis
                        showDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

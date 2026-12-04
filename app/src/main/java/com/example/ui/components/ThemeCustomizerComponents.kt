package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import com.example.model.ButtonVisualStyle
import com.example.model.CardVisualStyle
import com.example.model.CustomThemeConfig
import com.example.model.PresetThemeId
import com.example.model.ThemeColorPalette
import com.example.model.ThemeColorSlot
import com.example.ui.components.seasonal.SeasonalBackground
import com.example.ui.components.seasonal.SeasonalHeaderIcon
import com.example.ui.components.seasonal.SeasonalMiniPreviewOverlay
import com.example.ui.components.seasonal.representativeIconForPreset
import com.example.ui.components.seasonal.supportsSeasonalExperience
import com.example.ui.theme.ThemePresets
import kotlin.math.roundToInt

@Composable
fun ThemeMiniPreviewCard(
    title: String,
    subtitle: String,
    palette: ThemeColorPalette,
    isSelected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    presetId: PresetThemeId? = null,
    onApplyDirect: (() -> Unit)? = null
) {
    val bgColor = ThemePresets.parseHexColor(palette.backgroundHex)
    val surfaceColor = ThemePresets.parseHexColor(palette.surfaceHex)
    val primaryColor = ThemePresets.parseHexColor(palette.primaryHex)
    val secondaryColor = ThemePresets.parseHexColor(palette.secondaryHex)
    val btnColor = ThemePresets.parseHexColor(palette.buttonHex, primaryColor)
    val btnTextColor = ThemePresets.contrastForegroundFor(btnColor)
    val iconColor = ThemePresets.parseHexColor(palette.iconHex, primaryColor)
    val borderColor = ThemePresets.parseHexColor(palette.borderHex)
    val textColor = ThemePresets.parseHexColor(palette.highlightTextHex)
    val subTextColor = ThemePresets.parseHexColor(palette.secondaryTextHex)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .width(160.dp)
            .nandePressScale()
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Miniature Real UI Mockup rendered directly in the theme's palette + live seasonal demo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            ) {
                if (presetId != null && presetId.supportsSeasonalExperience()) {
                    SeasonalMiniPreviewOverlay(
                        presetId = presetId,
                        modifier = Modifier.matchParentSize()
                    )
                }

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    // Mini top row
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(textColor)
                            )
                        }
                        if (presetId != null && presetId.supportsSeasonalExperience()) {
                            Icon(
                                imageVector = representativeIconForPreset(presetId),
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            val isChristmasCard = title == PresetThemeId.CHRISTMAS.title
                            Icon(
                                imageVector = if (isChristmasCard) Icons.Rounded.AcUnit else Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (isChristmasCard) Color(0xFFF5C451) else iconColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    // Mini Card + Button inside preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(surfaceColor.copy(alpha = 0.92f))
                            .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
                            .padding(6.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(textColor.copy(alpha = 0.88f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(subTextColor.copy(alpha = 0.7f))
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(btnColor)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .height(3.5.dp)
                                            .background(btnTextColor, RoundedCornerShape(2.dp))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(secondaryColor)
                                )
                            }
                        }
                    }

                    // Mini Bottom Nav Bar
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(surfaceColor.copy(alpha = 0.94f))
                            .padding(horizontal = 6.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(primaryColor))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(subTextColor.copy(alpha = 0.5f)))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(subTextColor.copy(alpha = 0.5f)))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(subTextColor.copy(alpha = 0.5f)))
                    }
                }

                if (isSelected) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Tema activo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(bgColor).border(0.6.dp, borderColor, CircleShape))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(secondaryColor))
                }
                if (onApplyDirect != null) {
                    Surface(
                        onClick = onApplyDirect,
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else btnColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isSelected) "Activo" else "Aplicar",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EnlargedThemePreviewDialog(
    title: String,
    subtitle: String,
    palette: ThemeColorPalette,
    instantApply: Boolean,
    onToggleInstantApply: (Boolean) -> Unit,
    onApplyTheme: () -> Unit,
    onCustomizeColors: () -> Unit,
    onDismiss: () -> Unit,
    presetId: PresetThemeId? = null,
    isThemeAnimationsEnabled: Boolean = true,
    onToggleThemeAnimations: ((Boolean) -> Unit)? = null
) {
    val bgColor = ThemePresets.parseHexColor(palette.backgroundHex)
    val surfaceColor = ThemePresets.parseHexColor(palette.surfaceHex)
    val primaryColor = ThemePresets.parseHexColor(palette.primaryHex)
    val secondaryColor = ThemePresets.parseHexColor(palette.secondaryHex)
    val btnColor = ThemePresets.parseHexColor(palette.buttonHex, primaryColor)
    val btnFg = ThemePresets.contrastForegroundFor(btnColor)
    val borderColor = ThemePresets.parseHexColor(palette.borderHex)
    val selectedColor = ThemePresets.parseHexColor(palette.selectedHex)
    val textColor = ThemePresets.parseHexColor(palette.highlightTextHex)
    val subTextColor = ThemePresets.parseHexColor(palette.secondaryTextHex)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = presetId?.let { representativeIconForPreset(it) } ?: Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Full interactive miniature screen preview WITH real live seasonal background
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (presetId != null && presetId.supportsSeasonalExperience() && isThemeAnimationsEnabled) {
                            SeasonalBackground(
                                minimalMode = false,
                                presetOverride = presetId,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Ñande Mercadito",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    if (presetId != null && presetId.supportsSeasonalExperience() && isThemeAnimationsEnabled) {
                                        SeasonalHeaderIcon(
                                            presetId = presetId,
                                            animated = true,
                                            sizeDp = 16.dp
                                        )
                                    }
                                }
                                Surface(color = selectedColor, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "Hoy",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ThemePresets.contrastForegroundFor(selectedColor),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Surface(
                                color = surfaceColor.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Surface(
                                        color = primaryColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ShoppingBasket,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Tomate Fresco", color = textColor, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("Stock: 18 kg · ₲ 12.000", color = subTextColor, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(color = secondaryColor.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                                        Text("Activo", color = secondaryColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(btnColor)
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text("Cobrar ₲ 18.000", color = btnFg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("Ver", color = textColor, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (presetId != null && presetId.supportsSeasonalExperience() && onToggleThemeAnimations != null) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Animaciones de este tema", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isThemeAnimationsEnabled, onCheckedChange = onToggleThemeAnimations)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Vista previa instantánea al tocar", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = instantApply, onCheckedChange = onToggleInstantApply)
                }

                OutlinedButton(
                    onClick = onCustomizeColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Personalizar colores de este tema")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApplyTheme,
                modifier = Modifier.testTag("apply_theme_preview_button")
            ) {
                Text("Aplicar tema")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualColorSelectorDialog(
    initialPalette: ThemeColorPalette,
    initialSlot: ThemeColorSlot = ThemeColorSlot.PRIMARY,
    onApplyPalette: (ThemeColorPalette) -> Unit,
    onDismiss: () -> Unit
) {
    var workingPalette by remember { mutableStateOf(initialPalette) }
    var activeSlot by remember { mutableStateOf(initialSlot) }

    fun loadSlotHsv(slot: ThemeColorSlot, pal: ThemeColorPalette): FloatArray =
        ThemePresets.colorToHsv(ThemePresets.parseHexColor(pal.hexForSlot(slot)))

    var hsv by remember { mutableStateOf(loadSlotHsv(activeSlot, workingPalette)) }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1]) }
    var brightness by remember { mutableFloatStateOf(hsv[2]) }
    var hexInput by remember { mutableStateOf(workingPalette.hexForSlot(activeSlot)) }

    fun syncSlotFromHsv() {
        val color = ThemePresets.hsvToColor(hue, saturation, brightness)
        val hex = ThemePresets.colorToHex(color)
        hexInput = hex
        workingPalette = workingPalette.withSlotHex(activeSlot, hex)
    }

    fun selectSlot(slot: ThemeColorSlot) {
        activeSlot = slot
        val currentHex = workingPalette.hexForSlot(slot)
        hexInput = currentHex
        val newHsv = ThemePresets.colorToHsv(ThemePresets.parseHexColor(currentHex))
        hue = newHsv[0]
        saturation = newHsv[1]
        brightness = newHsv[2]
    }

    val currentColor = ThemePresets.hsvToColor(hue, saturation, brightness)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .imePadding()
                .navigationBarsPadding()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Selector visual de colores",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("1. Elemento a personalizar", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ThemeColorSlot.entries.forEach { slot ->
                        val slotColor = ThemePresets.parseHexColor(workingPalette.hexForSlot(slot))
                        FilterChip(
                            selected = activeSlot == slot,
                            onClick = { selectSlot(slot) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(slotColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                )
                            },
                            label = { Text(slot.label) },
                            modifier = Modifier.testTag("color_slot_${slot.name}")
                        )
                    }
                }

                // Live Preview Swatch + HEX Input
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(currentColor)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            val parsed = ThemePresets.parseHexColorOrNull(raw)
                            if (parsed != null) {
                                val nextHsv = ThemePresets.colorToHsv(parsed)
                                hue = nextHsv[0]
                                saturation = nextHsv[1]
                                brightness = nextHsv[2]
                                workingPalette = workingPalette.withSlotHex(activeSlot, ThemePresets.colorToHex(parsed))
                            }
                        },
                        label = { Text("Código HEX") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_hex_input")
                    )
                }

                // Visual 2D Saturation & Brightness Square
                val pureHueColor = remember(hue) { ThemePresets.hsvToColor(hue, 1f, 1f) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .pointerInput(activeSlot, hue) {
                            detectTapGestures { offset ->
                                saturation = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                brightness = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                syncSlotFromHsv()
                            }
                        }
                        .pointerInput(activeSlot, hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                saturation = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                brightness = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                syncSlotFromHsv()
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor))
                        )
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                        )
                        val cx = saturation * size.width
                        val cy = (1f - brightness) * size.height
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        drawCircle(
                            color = Color.Black,
                            radius = 10.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                Text("Tonalidad (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red, Color.Yellow, Color.Green,
                                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                )
                            )
                        )
                )
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        syncSlotFromHsv()
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = pureHueColor, activeTrackColor = pureHueColor)
                )

                Text("Colores sugeridos", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemePresets.presetColorSwatches.forEach { swatch ->
                        val swatchColor = ThemePresets.parseHexColor(swatch.hex)
                        val selectedSwatch = hexInput.equals(swatch.hex, ignoreCase = true)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selectedSwatch) 2.5.dp else 1.dp,
                                    color = if (selectedSwatch) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    hexInput = swatch.hex
                                    val newHsv = ThemePresets.colorToHsv(swatchColor)
                                    hue = newHsv[0]
                                    saturation = newHsv[1]
                                    brightness = newHsv[2]
                                    workingPalette = workingPalette.withSlotHex(activeSlot, swatch.hex)
                                }
                        ) {
                            if (selectedSwatch) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = swatch.name,
                                    tint = ThemePresets.contrastForegroundFor(swatchColor),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onApplyPalette(workingPalette) },
                        modifier = Modifier.testTag("save_color_palette_button")
                    ) {
                        Text("Aplicar colores")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomThemeEditorDialog(
    initialConfig: CustomThemeConfig?,
    currentPalette: ThemeColorPalette,
    onSave: (CustomThemeConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialConfig?.name ?: "Mi tema personalizado") }
    var palette by remember { mutableStateOf(initialConfig?.palette ?: currentPalette) }
    var cardStyle by remember { mutableStateOf(initialConfig?.cardStyle ?: CardVisualStyle.ELEVATED) }
    var buttonStyle by remember { mutableStateOf(initialConfig?.buttonStyle ?: ButtonVisualStyle.SOLID) }
    var cornerRadius by remember { mutableFloatStateOf(initialConfig?.cardCornerRadiusDp ?: 20f) }
    var showColorPicker by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .imePadding()
                .navigationBarsPadding()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = if (initialConfig == null) "Crear tema personalizado" else "Editar tema personalizado",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del tema *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_theme_name_input")
                )

                Text("Base inicial", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        PresetThemeId.DARK_ORIGINAL,
                        PresetThemeId.LIGHT,
                        PresetThemeId.CHRISTMAS,
                        PresetThemeId.HALLOWEEN,
                        PresetThemeId.NEW_YEAR,
                        PresetThemeId.SPRING,
                        PresetThemeId.SUMMER,
                        PresetThemeId.AUTUMN,
                        PresetThemeId.VALENTINE,
                        PresetThemeId.GOLD_LUXURY,
                        PresetThemeId.PURPLE_NIGHT,
                        PresetThemeId.OCEAN_BLUE,
                        PresetThemeId.OCEAN,
                        PresetThemeId.MIDNIGHT_BLACK,
                        PresetThemeId.LAVENDER
                    ).forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { palette = ThemePresets.paletteForPreset(preset) },
                            label = { Text(preset.title) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showColorPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Elegir colores (Fondo, Botones, Textos...)")
                }

                // Swatches summary row
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        palette.backgroundHex,
                        palette.surfaceHex,
                        palette.primaryHex,
                        palette.secondaryHex,
                        palette.buttonHex
                    ).forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(ThemePresets.parseHexColor(hex))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                }

                Text("Estilo de tarjetas", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CardVisualStyle.entries.forEach { st ->
                        FilterChip(
                            selected = cardStyle == st,
                            onClick = { cardStyle = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                Text("Redondez tarjetas: ${cornerRadius.roundToInt()} dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = cornerRadius,
                    onValueChange = { cornerRadius = it },
                    valueRange = 8f..30f
                )

                Text("Estilo de botones", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ButtonVisualStyle.entries.forEach { bs ->
                        FilterChip(
                            selected = buttonStyle == bs,
                            onClick = { buttonStyle = bs },
                            label = { Text(bs.label) }
                        )
                    }
                }
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                CustomThemeConfig(
                                    id = initialConfig?.id ?: "",
                                    name = name.trim().ifBlank { "Mi tema" },
                                    palette = palette,
                                    cardCornerRadiusDp = cornerRadius,
                                    cardBorderWidthDp = initialConfig?.cardBorderWidthDp ?: 1f,
                                    cardElevationDp = initialConfig?.cardElevationDp ?: 2f,
                                    cardStyle = cardStyle,
                                    buttonStyle = buttonStyle,
                                    navBackgroundHex = initialConfig?.navBackgroundHex,
                                    navSelectionHex = initialConfig?.navSelectionHex,
                                    createdAtMillis = initialConfig?.createdAtMillis ?: System.currentTimeMillis()
                                )
                            )
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.testTag("save_custom_theme_button")
                    ) {
                        Text("Guardar tema")
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        VisualColorSelectorDialog(
            initialPalette = palette,
            onApplyPalette = { updated ->
                palette = updated
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

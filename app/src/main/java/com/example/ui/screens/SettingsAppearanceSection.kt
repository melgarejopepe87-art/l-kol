package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnimationIntensityLevel
import com.example.model.AnimationSpeedLevel
import com.example.model.AppearanceSettings
import com.example.model.ButtonVisualStyle
import com.example.model.CardVisualStyle
import com.example.model.CustomThemeConfig
import com.example.model.DensityPreset
import com.example.model.IconSizePreset
import com.example.model.IconVisualStyle
import com.example.model.ParticleDensityLevel
import com.example.model.PresetThemeId
import com.example.model.SeasonalThemeAdvisor
import com.example.model.StoreSettings
import com.example.model.ThemeColorPalette
import com.example.model.ThemeColorSlot
import com.example.model.TypographyScalePreset
import com.example.ui.components.CustomThemeEditorDialog
import com.example.ui.components.EnlargedThemePreviewDialog
import com.example.ui.components.NandeCard
import com.example.ui.components.ThemeMiniPreviewCard
import com.example.ui.components.VisualColorSelectorDialog
import com.example.ui.components.seasonal.representativeIconForPreset
import com.example.ui.components.seasonal.supportsSeasonalExperience
import com.example.ui.theme.ThemePresets
import java.util.Locale
import kotlin.math.roundToInt

private data class PreviewCandidate(
    val title: String,
    val subtitle: String,
    val presetId: PresetThemeId?,
    val customTheme: CustomThemeConfig?,
    val palette: ThemeColorPalette
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceSection(
    settings: StoreSettings,
    onSelectPresetTheme: (PresetThemeId) -> Unit,
    onUpdateAppearance: (AppearanceSettings, String?) -> Unit,
    onSaveCustomTheme: (CustomThemeConfig, Boolean) -> Unit,
    onDuplicateCustomTheme: (CustomThemeConfig) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onApplyCustomTheme: (CustomThemeConfig) -> Unit,
    onResetAppearance: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val appearance = settings.appearance
    val activePalette = ThemePresets.resolveActivePalette(appearance, settings.savedCustomThemes, systemDark)

    var previewCandidate by remember { mutableStateOf<PreviewCandidate?>(null) }
    var showColorSelector by remember { mutableStateOf(false) }
    var initialColorSlot by remember { mutableStateOf(ThemeColorSlot.PRIMARY) }
    var customThemeToEdit by remember { mutableStateOf<CustomThemeConfig?>(null) }
    var showCreateCustomTheme by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Themes Gallery + Live Miniature Cards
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Galería de Temas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Toca un tema para ver la vista previa y aplicarlo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    PresetThemeId.entries.forEach { preset ->
                        val pal = ThemePresets.paletteForPreset(preset, systemDark)
                        val isActive = appearance.activeCustomThemeId == null &&
                            appearance.customPaletteOverrides == null &&
                            appearance.selectedPresetId == preset

                        ThemeMiniPreviewCard(
                            title = preset.title,
                            subtitle = preset.subtitle,
                            palette = pal,
                            isSelected = isActive,
                            tag = "theme_preset_${preset.name}",
                            presetId = preset,
                            onApplyDirect = { onSelectPresetTheme(preset) },
                            onClick = {
                                if (appearance.instantApplyPreview) {
                                    onSelectPresetTheme(preset)
                                }
                                previewCandidate = PreviewCandidate(
                                    title = preset.title,
                                    subtitle = preset.subtitle,
                                    presetId = preset,
                                    customTheme = null,
                                    palette = pal
                                )
                            }
                        )
                    }
                }

                if (!appearance.unknownRemotePresetRaw.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unknown_remote_preset_notice")
                    ) {
                        Text(
                            text = "Tu PC usa el tema \"${appearance.unknownRemotePresetRaw}\" (versión más nueva). Se mantiene en la nube sin sobrescribirse hasta que elijas otro tema aquí.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (appearance.seasonalSuggestionsEnabled) {
                    val suggestion = remember { SeasonalThemeAdvisor.currentSuggestion() }
                    if (suggestion != null && suggestion.presetId != appearance.selectedPresetId) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seasonal_suggestion_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = representativeIconForPreset(suggestion.presetId),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sugerencia de temporada: ${suggestion.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = suggestion.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { onSelectPresetTheme(suggestion.presetId) },
                                    modifier = Modifier.testTag("apply_seasonal_suggestion_button")
                                ) {
                                    Text("Aplicar")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aplicar al instante al tocar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Prueba colores en tiempo real mientras navegas la galería",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = appearance.instantApplyPreview,
                        onCheckedChange = {
                            onUpdateAppearance(appearance.copy(instantApplyPreview = it), null)
                        }
                    )
                }
            }
        }

        // 1.5. Seasonal Visual Effects & Animation Engine Controls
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Efectos Estacionales y Animaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Controla partículas, decoraciones ambientales e iconos temáticos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activar efectos de tema", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Muestra motivos animados del tema seleccionado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = appearance.effectsEnabled,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(effectsEnabled = it), null) },
                        modifier = Modifier.testTag("switch_effects_enabled")
                    )
                }

                if (appearance.selectedPresetId.supportsSeasonalExperience()) {
                    val currentThemeAnimEnabled = appearance.isThemeAnimationEnabled(appearance.selectedPresetId)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Animaciones para ${appearance.selectedPresetId.title}", style = MaterialTheme.typography.bodyMedium)
                            Text("Activa o pausa efectos únicamente en este tema", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = currentThemeAnimEnabled,
                            onCheckedChange = {
                                onUpdateAppearance(appearance.withThemeAnimationEnabled(appearance.selectedPresetId, it), null)
                            },
                            modifier = Modifier.testTag("switch_current_theme_animations")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Efectos ambientales de fondo", style = MaterialTheme.typography.bodyMedium)
                        Text("Luna, telarañas, ramas, olas, flores y luces sutiles", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = appearance.ambientEffectsEnabled,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(ambientEffectsEnabled = it), null) },
                        modifier = Modifier.testTag("switch_ambient_effects")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Icono animado en cabecera", style = MaterialTheme.typography.bodyMedium)
                        Text("Muestra el emblema temático junto al nombre del negocio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = appearance.headerIconAnimated,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(headerIconAnimated = it), null) },
                        modifier = Modifier.testTag("switch_header_icon")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sugerencias según el calendario", style = MaterialTheme.typography.bodyMedium)
                        Text("Sugiere temas de temporada sin cambiar tu tema automáticamente", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = appearance.seasonalSuggestionsEnabled,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(seasonalSuggestionsEnabled = it), null) },
                        modifier = Modifier.testTag("switch_seasonal_suggestions")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                val currentIntensityLevel = AnimationIntensityLevel.fromFloat(appearance.effectIntensity)
                Text("Intensidad visual: ${(appearance.effectIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimationIntensityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = currentIntensityLevel == level,
                            onClick = { onUpdateAppearance(appearance.copy(effectIntensity = level.value), null) },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("chip_intensity_${level.name}")
                        )
                    }
                }
                Slider(
                    value = appearance.effectIntensity,
                    onValueChange = { onUpdateAppearance(appearance.copy(effectIntensity = it), null) },
                    valueRange = 0.2f..1.0f,
                    modifier = Modifier.testTag("slider_effect_intensity")
                )

                val currentDensityLevel = ParticleDensityLevel.fromFloat(appearance.particleDensity)
                Text("Densidad de partículas: ${(appearance.particleDensity * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ParticleDensityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = currentDensityLevel == level,
                            onClick = { onUpdateAppearance(appearance.copy(particleDensity = level.value), null) },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("chip_density_${level.name}")
                        )
                    }
                }
                Slider(
                    value = appearance.particleDensity,
                    onValueChange = { onUpdateAppearance(appearance.copy(particleDensity = it), null) },
                    valueRange = 0.2f..1.0f,
                    modifier = Modifier.testTag("slider_particle_density")
                )

                val currentSpeedLevel = AnimationSpeedLevel.fromFloat(appearance.animationSpeed)
                Text("Velocidad de animaciones: ${String.format(Locale.US, "%.1fx", appearance.animationSpeed)}", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimationSpeedLevel.entries.forEach { level ->
                        FilterChip(
                            selected = currentSpeedLevel == level,
                            onClick = { onUpdateAppearance(appearance.copy(animationSpeed = level.value), null) },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("chip_speed_${level.name}")
                        )
                    }
                }
                Slider(
                    value = appearance.animationSpeed,
                    onValueChange = { onUpdateAppearance(appearance.copy(animationSpeed = it), null) },
                    valueRange = 0.5f..1.6f,
                    modifier = Modifier.testTag("slider_animation_speed")
                )
            }
        }

        // 2. Custom Themes Manager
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Temas personalizados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Crea, edita, duplica o guarda tus propias combinaciones",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            customThemeToEdit = null
                            showCreateCustomTheme = true
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("create_custom_theme_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Crear")
                    }
                }

                if (settings.savedCustomThemes.isEmpty()) {
                    Text(
                        text = "Todavía no guardaste temas personalizados. Los temas predeterminados no se eliminan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    settings.savedCustomThemes.forEach { custom ->
                        val isActive = appearance.activeCustomThemeId == custom.id
                        Surface(
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                // Color dots preview
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(custom.palette.backgroundHex, custom.palette.primaryHex, custom.palette.secondaryHex).forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(ThemePresets.parseHexColor(hex))
                                                .border(0.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = custom.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${custom.cardStyle.label} · ${custom.buttonStyle.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isActive) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                } else {
                                    TextButton(onClick = { onApplyCustomTheme(custom) }) {
                                        Text("Aplicar")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        customThemeToEdit = custom
                                        showCreateCustomTheme = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar ${custom.name}", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDuplicateCustomTheme(custom) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar ${custom.name}", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteCustomTheme(custom.id) },
                                    modifier = Modifier.size(34.dp).testTag("delete_custom_theme_${custom.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar ${custom.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Direct Visual Color Selector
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Colores personalizados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Toca cualquier elemento para cambiar su color con paleta visual o HEX",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeColorSlot.entries.forEach { slot ->
                        val hex = activePalette.hexForSlot(slot)
                        val slotColor = ThemePresets.parseHexColor(hex)
                        Surface(
                            onClick = {
                                initialColorSlot = slot
                                showColorSelector = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("open_color_slot_${slot.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(slotColor)
                                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(slot.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        initialColorSlot = ThemeColorSlot.PRIMARY
                        showColorSelector = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_visual_color_picker_button")
                ) {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir selector visual completo y HEX")
                }
            }
        }

        // 4. Advanced Visual Customization (Cards, Buttons, Typography, Density, Icons, Nav Bar, Animations)
        NandeCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Style, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Personalización avanzada", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onResetAppearance) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restaurar")
                    }
                }

                // Cards Style
                Text("Tarjetas y contenedores", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardVisualStyle.entries.forEach { st ->
                        FilterChip(
                            selected = appearance.cardStyle == st,
                            onClick = { onUpdateAppearance(appearance.copy(cardStyle = st), null) },
                            label = { Text(st.label) }
                        )
                    }
                }
                Text("Esquinas redondeadas: ${appearance.cardCornerRadiusDp.roundToInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = appearance.cardCornerRadiusDp,
                    onValueChange = { onUpdateAppearance(appearance.copy(cardCornerRadiusDp = it), null) },
                    valueRange = 8f..30f
                )
                Text("Grosor de borde: ${String.format(java.util.Locale.US, "%.1f", appearance.cardBorderWidthDp)} dp · Sombra: ${appearance.cardElevationDp.roundToInt()} dp", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Slider(
                        value = appearance.cardBorderWidthDp,
                        onValueChange = { onUpdateAppearance(appearance.copy(cardBorderWidthDp = it), null) },
                        valueRange = 0f..3f,
                        modifier = Modifier.weight(1f)
                    )
                    Slider(
                        value = appearance.cardElevationDp,
                        onValueChange = { onUpdateAppearance(appearance.copy(cardElevationDp = it), null) },
                        valueRange = 0f..10f,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Buttons Style
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SmartButton, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Estilo de botones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ButtonVisualStyle.entries.forEach { bs ->
                        FilterChip(
                            selected = appearance.buttonStyle == bs,
                            onClick = { onUpdateAppearance(appearance.copy(buttonStyle = bs), null) },
                            label = { Text(bs.label) },
                            modifier = Modifier.testTag("button_style_${bs.name}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Typography Scale
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tamaño de letra (Tipografía)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TypographyScalePreset.entries.forEach { ts ->
                        FilterChip(
                            selected = appearance.typographyScale == ts,
                            onClick = { onUpdateAppearance(appearance.copy(typographyScale = ts), null) },
                            label = { Text(ts.label) },
                            modifier = Modifier.testTag("typography_scale_${ts.name}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Density & Icons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SpaceBar, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Densidad visual", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DensityPreset.entries.forEach { d ->
                        FilterChip(
                            selected = appearance.density == d,
                            onClick = { onUpdateAppearance(appearance.copy(density = d), null) },
                            label = { Text(d.label) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tablas y filas compactas", style = MaterialTheme.typography.bodyMedium)
                        Text("Sincronizado con PC v3.0.0 para ver más filas por pantalla", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = appearance.compactTables,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(compactTables = it), null) },
                        modifier = Modifier.testTag("switch_compact_tables")
                    )
                }

                Text("Estilo y tamaño de iconos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconVisualStyle.entries.forEach { ist ->
                        FilterChip(
                            selected = appearance.iconStyle == ist,
                            onClick = { onUpdateAppearance(appearance.copy(iconStyle = ist), null) },
                            label = { Text(ist.label) }
                        )
                    }
                    IconSizePreset.entries.forEach { isz ->
                        FilterChip(
                            selected = appearance.iconSize == isz,
                            onClick = { onUpdateAppearance(appearance.copy(iconSize = isz), null) },
                            label = { Text(isz.label) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Navigation Bar & Animations
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ViewAgenda, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Barra de navegación y animaciones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mostrar nombres en la barra inferior", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = appearance.showNavLabels,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(showNavLabels = it), null) }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Animation, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Reducir animaciones", style = MaterialTheme.typography.bodyMedium)
                            Text("Transiciones instantáneas para máxima velocidad", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = appearance.reduceAnimations,
                        onCheckedChange = { onUpdateAppearance(appearance.copy(reduceAnimations = it), null) }
                    )
                }
            }
        }
    }

    if (previewCandidate != null) {
        val cand = previewCandidate!!
        val candPreset = cand.presetId
        EnlargedThemePreviewDialog(
            title = cand.title,
            subtitle = cand.subtitle,
            palette = cand.palette,
            instantApply = appearance.instantApplyPreview,
            onToggleInstantApply = {
                onUpdateAppearance(appearance.copy(instantApplyPreview = it), null)
            },
            onApplyTheme = {
                if (cand.customTheme != null) {
                    onApplyCustomTheme(cand.customTheme)
                } else if (candPreset != null) {
                    onSelectPresetTheme(candPreset)
                }
                previewCandidate = null
            },
            onCustomizeColors = {
                previewCandidate = null
                initialColorSlot = ThemeColorSlot.PRIMARY
                showColorSelector = true
            },
            onDismiss = { previewCandidate = null },
            presetId = candPreset,
            isThemeAnimationsEnabled = candPreset?.let { appearance.isThemeAnimationEnabled(it) } ?: true,
            onToggleThemeAnimations = candPreset?.let { preset ->
                { enabled ->
                    onUpdateAppearance(appearance.withThemeAnimationEnabled(preset, enabled), null)
                }
            }
        )
    }

    if (showColorSelector) {
        VisualColorSelectorDialog(
            initialPalette = activePalette,
            initialSlot = initialColorSlot,
            onApplyPalette = { updatedPalette ->
                onUpdateAppearance(
                    appearance.copy(
                        customPaletteOverrides = updatedPalette,
                        activeCustomThemeId = null
                    ),
                    "Colores personalizados aplicados"
                )
                showColorSelector = false
            },
            onDismiss = { showColorSelector = false }
        )
    }

    if (showCreateCustomTheme) {
        CustomThemeEditorDialog(
            initialConfig = customThemeToEdit,
            currentPalette = activePalette,
            onSave = { config ->
                onSaveCustomTheme(config, true)
                showCreateCustomTheme = false
            },
            onDismiss = { showCreateCustomTheme = false }
        )
    }
}

package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs

enum class PresetThemeId(
    val title: String,
    val subtitle: String,
    val isDark: Boolean = true
) {
    DARK_ORIGINAL("Oscuro Original", "Alto contraste y tonos vibrantes", isDark = true),
    LIGHT("Claro", "Luminoso y limpio para el día", isDark = false),
    PURPLE_NIGHT("Morado Nocturno", "Elegante tono violeta nocturno", isDark = true),
    EMERALD("Esmeralda", "Frescura verde de mercado", isDark = true),
    OCEAN_BLUE("Azul Océano", "Azul marino sereno y legible", isDark = true),
    ROSE("Rosa", "Acentos rosados cálidos y suaves", isDark = true),
    SUNSET("Atardecer", "Naranja dorado y ámbar cálido", isDark = true),
    CHRISTMAS("Navidad", "Verde pino, oro y carmesí festivo", isDark = true),
    NEW_YEAR("Año Nuevo", "Elegancia nocturna dorada, plata y azul cielo", isDark = true),
    HALLOWEEN("Halloween", "Negro profundo, calabaza, morado y verde", isDark = true),
    HALLOWEEN_NIGHT("Noche de Halloween", "Azul medianoche, luna dorada y niebla violeta", isDark = true),
    VALENTINE("San Valentín", "Vino oscuro, rosa coral y champagne", isDark = true),
    SPRING("Primavera", "Claro floral en rosa, menta y lavanda", isDark = false),
    SUMMER("Verano", "Claro costero azul cielo y naranja sol", isDark = false),
    AUTUMN("Otoño", "Chocolate cálido, naranja quemado y mostaza", isDark = true),
    GOLD_LUXURY("Oro Lujo", "Negro absoluto y dorado champagne", isDark = true),
    MIDNIGHT_BLACK("Negro Medianoche", "Negro profundo, grafito y destello violeta", isDark = true),
    OCEAN("Océano", "Azul marino profundo, turquesa y celeste", isDark = true),
    LAVENDER("Lavanda", "Claro suave con violeta y lila", isDark = false),
    AUTO("Automático", "Sigue el modo claro u oscuro de Android", isDark = true);

    companion object {
        fun tryFromRaw(raw: String?): PresetThemeId? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().uppercase()
                .replace("Á", "A")
                .replace("É", "E")
                .replace("Í", "I")
                .replace("Ó", "O")
                .replace("Ú", "U")
                .replace("Ñ", "N")
            return when (normalized) {
                "DARK_ORIGINAL", "DARK", "OSCURO", "OSCURO ORIGINAL" -> DARK_ORIGINAL
                "LIGHT", "CLARO" -> LIGHT
                "PURPLE_NIGHT", "PURPLE", "MORADO NOCTURNO" -> PURPLE_NIGHT
                "EMERALD", "ESMERALDA" -> EMERALD
                "OCEAN_BLUE", "AZUL OCEANO" -> OCEAN_BLUE
                "OCEAN", "OCEANO", "OCÉANO" -> OCEAN
                "ROSE", "ROSA" -> ROSE
                "SUNSET", "ATARDECER" -> SUNSET
                "CHRISTMAS", "NAVIDAD", "XMAS" -> CHRISTMAS
                "NEW_YEAR", "ANO_NUEVO", "AÑO_NUEVO", "ANO NUEVO", "NEWYEAR" -> NEW_YEAR
                "HALLOWEEN" -> HALLOWEEN
                "HALLOWEEN_NIGHT", "NOCHE_HALLOWEEN", "NOCHE DE HALLOWEEN", "HALLOWEEN_NOCHE" -> HALLOWEEN_NIGHT
                "VALENTINE", "SAN_VALENTIN", "SAN VALENTIN" -> VALENTINE
                "SPRING", "PRIMAVERA" -> SPRING
                "SUMMER", "VERANO" -> SUMMER
                "AUTUMN", "OTONO", "OTOÑO" -> AUTUMN
                "GOLD_LUXURY", "ORO_LUJO", "ORO DE LUJO", "ORO LUJO", "GOLD" -> GOLD_LUXURY
                "MIDNIGHT_BLACK", "NEGRO_MEDIANOCHE", "NEGRO MEDIANOCHE", "MIDNIGHT" -> MIDNIGHT_BLACK
                "LAVENDER", "LAVANDA" -> LAVENDER
                "AUTO", "AUTOMATICO" -> AUTO
                else -> entries.firstOrNull {
                    it.name.equals(normalized, ignoreCase = true) ||
                        it.title.equals(raw.trim(), ignoreCase = true)
                }
            }
        }

        fun fromRaw(raw: String?): PresetThemeId = tryFromRaw(raw) ?: DARK_ORIGINAL
    }
}

enum class AnimationIntensityLevel(val label: String, val value: Float) {
    LOW("Baja", 0.45f),
    MEDIUM("Media", 0.75f),
    HIGH("Alta", 1.0f);

    companion object {
        fun fromFloat(v: Float): AnimationIntensityLevel =
            entries.minByOrNull { abs(it.value - v) } ?: MEDIUM
    }
}

enum class AnimationSpeedLevel(val label: String, val value: Float) {
    SLOW("Lenta", 0.65f),
    NORMAL("Normal", 1.0f),
    FAST("Rápida", 1.45f);

    companion object {
        fun fromFloat(v: Float): AnimationSpeedLevel =
            entries.minByOrNull { abs(it.value - v) } ?: NORMAL
    }
}

enum class ParticleDensityLevel(val label: String, val value: Float) {
    LOW("Baja", 0.35f),
    MEDIUM("Media", 0.70f),
    HIGH("Alta", 1.0f);

    companion object {
        fun fromFloat(v: Float): ParticleDensityLevel =
            entries.minByOrNull { abs(it.value - v) } ?: MEDIUM
    }
}

enum class ThemeColorSlot(val label: String) {
    PRIMARY("Primario"),
    SECONDARY("Secundario"),
    BACKGROUND("Fondo"),
    SURFACE("Superficie / Tarjetas"),
    TEXT("Texto principal"),
    BORDER("Borde"),
    BUTTON("Botones"),
    ICON("Iconos"),
    SELECTED("Selección")
}

data class ThemeColorPalette(
    val backgroundHex: String = "#050706",
    val surfaceHex: String = "#071B17",
    val surfaceVariantHex: String = "#122E27",
    val primaryHex: String = "#82E5D2",
    val secondaryHex: String = "#E87943",
    val buttonHex: String = "#82E5D2",
    val iconHex: String = "#82E5D2",
    val borderHex: String = "#1E443B",
    val selectedHex: String = "#103B33",
    val highlightTextHex: String = "#F3F3EF",
    val secondaryTextHex: String = "#AAA9A1",
    val isDark: Boolean = true,
    val surfaceElevatedHex: String? = null,
    val onPrimaryHex: String? = null,
    val onSecondaryHex: String? = null,
    val gainHex: String? = null,
    val dangerHex: String? = null,
    val warningHex: String? = null
) {
    fun hexForSlot(slot: ThemeColorSlot): String = when (slot) {
        ThemeColorSlot.PRIMARY -> primaryHex
        ThemeColorSlot.SECONDARY -> secondaryHex
        ThemeColorSlot.BACKGROUND -> backgroundHex
        ThemeColorSlot.SURFACE -> surfaceHex
        ThemeColorSlot.TEXT -> highlightTextHex
        ThemeColorSlot.BORDER -> borderHex
        ThemeColorSlot.BUTTON -> buttonHex
        ThemeColorSlot.ICON -> iconHex
        ThemeColorSlot.SELECTED -> selectedHex
    }

    fun withSlotHex(slot: ThemeColorSlot, hex: String): ThemeColorPalette = when (slot) {
        ThemeColorSlot.PRIMARY -> copy(primaryHex = hex)
        ThemeColorSlot.SECONDARY -> copy(secondaryHex = hex)
        ThemeColorSlot.BACKGROUND -> copy(backgroundHex = hex)
        ThemeColorSlot.SURFACE -> copy(surfaceHex = hex, surfaceElevatedHex = hex)
        ThemeColorSlot.TEXT -> copy(highlightTextHex = hex)
        ThemeColorSlot.BORDER -> copy(borderHex = hex)
        ThemeColorSlot.BUTTON -> copy(buttonHex = hex)
        ThemeColorSlot.ICON -> copy(iconHex = hex)
        ThemeColorSlot.SELECTED -> copy(selectedHex = hex)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("backgroundHex", backgroundHex)
        put("surfaceHex", surfaceHex)
        put("surfaceVariantHex", surfaceVariantHex)
        put("primaryHex", primaryHex)
        put("secondaryHex", secondaryHex)
        put("buttonHex", buttonHex)
        put("iconHex", iconHex)
        put("borderHex", borderHex)
        put("selectedHex", selectedHex)
        put("highlightTextHex", highlightTextHex)
        put("secondaryTextHex", secondaryTextHex)
        put("isDark", isDark)
        if (surfaceElevatedHex != null) put("surfaceElevatedHex", surfaceElevatedHex)
        if (onPrimaryHex != null) put("onPrimaryHex", onPrimaryHex)
        if (onSecondaryHex != null) put("onSecondaryHex", onSecondaryHex)
        if (gainHex != null) put("gainHex", gainHex)
        if (dangerHex != null) put("dangerHex", dangerHex)
        if (warningHex != null) put("warningHex", warningHex)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallback: ThemeColorPalette = ThemeColorPalette()): ThemeColorPalette = ThemeColorPalette(
            backgroundHex = obj.optString("backgroundHex", fallback.backgroundHex).ifBlank { fallback.backgroundHex },
            surfaceHex = obj.optString("surfaceHex", fallback.surfaceHex).ifBlank { fallback.surfaceHex },
            surfaceVariantHex = obj.optString("surfaceVariantHex", fallback.surfaceVariantHex).ifBlank { fallback.surfaceVariantHex },
            primaryHex = obj.optString("primaryHex", fallback.primaryHex).ifBlank { fallback.primaryHex },
            secondaryHex = obj.optString("secondaryHex", fallback.secondaryHex).ifBlank { fallback.secondaryHex },
            buttonHex = obj.optString("buttonHex", fallback.buttonHex).ifBlank { fallback.buttonHex },
            iconHex = obj.optString("iconHex", fallback.iconHex).ifBlank { fallback.iconHex },
            borderHex = obj.optString("borderHex", fallback.borderHex).ifBlank { fallback.borderHex },
            selectedHex = obj.optString("selectedHex", fallback.selectedHex).ifBlank { fallback.selectedHex },
            highlightTextHex = obj.optString("highlightTextHex", fallback.highlightTextHex).ifBlank { fallback.highlightTextHex },
            secondaryTextHex = obj.optString("secondaryTextHex", fallback.secondaryTextHex).ifBlank { fallback.secondaryTextHex },
            isDark = if (obj.has("isDark")) obj.optBoolean("isDark", fallback.isDark) else fallback.isDark,
            surfaceElevatedHex = obj.optString("surfaceElevatedHex", "").takeIf { it.isNotBlank() } ?: fallback.surfaceElevatedHex,
            onPrimaryHex = obj.optString("onPrimaryHex", "").takeIf { it.isNotBlank() } ?: fallback.onPrimaryHex,
            onSecondaryHex = obj.optString("onSecondaryHex", "").takeIf { it.isNotBlank() } ?: fallback.onSecondaryHex,
            gainHex = obj.optString("gainHex", "").takeIf { it.isNotBlank() } ?: fallback.gainHex,
            dangerHex = obj.optString("dangerHex", "").takeIf { it.isNotBlank() } ?: fallback.dangerHex,
            warningHex = obj.optString("warningHex", "").takeIf { it.isNotBlank() } ?: fallback.warningHex
        )

        fun fromJson(raw: String?, fallback: ThemeColorPalette = ThemeColorPalette()): ThemeColorPalette? {
            if (raw.isNullOrBlank()) return null
            return runCatching { fromJson(JSONObject(raw), fallback) }.getOrNull()
        }
    }
}

enum class CardVisualStyle(val label: String) {
    ELEVATED("Elevado"),
    OUTLINED("Contorno"),
    GLASS("Cristal")
}

enum class ButtonVisualStyle(val label: String) {
    SOLID("Sólido"),
    ROUNDED("Cápsula"),
    OUTLINED("Contorno"),
    MINIMAL("Minimalista")
}

enum class TypographyScalePreset(val label: String, val multiplier: Float) {
    SMALL("Compacta", 0.92f),
    NORMAL("Normal", 1.0f),
    LARGE("Grande", 1.12f)
}

enum class DensityPreset(val label: String, val multiplier: Float) {
    COMPACT("Compacta", 0.84f),
    NORMAL("Normal", 1.0f),
    COMFORTABLE("Cómoda", 1.12f)
}

enum class IconVisualStyle(val label: String) {
    ROUNDED("Redondeado"),
    OUTLINED("Contorno"),
    FILLED("Relleno")
}

enum class IconSizePreset(val label: String, val multiplier: Float) {
    SMALL("Pequeño", 0.85f),
    NORMAL("Normal", 1.0f),
    LARGE("Grande", 1.18f)
}

data class CustomThemeConfig(
    val id: String,
    val name: String,
    val palette: ThemeColorPalette,
    val cardCornerRadiusDp: Float = 20f,
    val cardBorderWidthDp: Float = 1f,
    val cardElevationDp: Float = 2f,
    val cardStyle: CardVisualStyle = CardVisualStyle.ELEVATED,
    val buttonStyle: ButtonVisualStyle = ButtonVisualStyle.SOLID,
    val navBackgroundHex: String? = null,
    val navSelectionHex: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("palette", palette.toJson())
        put("cardCornerRadiusDp", cardCornerRadiusDp.toDouble())
        put("cardBorderWidthDp", cardBorderWidthDp.toDouble())
        put("cardElevationDp", cardElevationDp.toDouble())
        put("cardStyle", cardStyle.name)
        put("buttonStyle", buttonStyle.name)
        if (navBackgroundHex != null) put("navBackgroundHex", navBackgroundHex)
        if (navSelectionHex != null) put("navSelectionHex", navSelectionHex)
        put("createdAtMillis", createdAtMillis)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackPalette: ThemeColorPalette = ThemeColorPalette()): CustomThemeConfig? {
            val id = obj.optString("id", "").trim()
            val name = obj.optString("name", "").trim()
            if (id.isBlank() || name.isBlank()) return null
            val paletteObj = obj.optJSONObject("palette")
            val palette = if (paletteObj != null) ThemeColorPalette.fromJson(paletteObj, fallbackPalette) else fallbackPalette
            val cardStyle = CardVisualStyle.entries.firstOrNull { it.name == obj.optString("cardStyle") }
                ?: CardVisualStyle.ELEVATED
            val buttonStyle = ButtonVisualStyle.entries.firstOrNull { it.name == obj.optString("buttonStyle") }
                ?: ButtonVisualStyle.SOLID
            return CustomThemeConfig(
                id = id,
                name = name,
                palette = palette,
                cardCornerRadiusDp = obj.optDouble("cardCornerRadiusDp", 20.0).toFloat().coerceIn(4f, 32f),
                cardBorderWidthDp = obj.optDouble("cardBorderWidthDp", 1.0).toFloat().coerceIn(0f, 4f),
                cardElevationDp = obj.optDouble("cardElevationDp", 2.0).toFloat().coerceIn(0f, 12f),
                cardStyle = cardStyle,
                buttonStyle = buttonStyle,
                navBackgroundHex = obj.optString("navBackgroundHex", "").takeIf { it.isNotBlank() },
                navSelectionHex = obj.optString("navSelectionHex", "").takeIf { it.isNotBlank() },
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
            )
        }

        fun decodeList(json: String?, fallbackPalette: ThemeColorPalette = ThemeColorPalette()): List<CustomThemeConfig> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { idx ->
                    arr.optJSONObject(idx)?.let { fromJson(it, fallbackPalette) }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeList(list: List<CustomThemeConfig>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}

data class AppearanceSettings(
    val selectedPresetId: PresetThemeId = PresetThemeId.DARK_ORIGINAL,
    val activeCustomThemeId: String? = null,
    val customPaletteOverrides: ThemeColorPalette? = null,
    val cardCornerRadiusDp: Float = 20f,
    val cardBorderWidthDp: Float = 1f,
    val cardElevationDp: Float = 2f,
    val cardStyle: CardVisualStyle = CardVisualStyle.ELEVATED,
    val buttonStyle: ButtonVisualStyle = ButtonVisualStyle.SOLID,
    val typographyScale: TypographyScalePreset = TypographyScalePreset.NORMAL,
    val density: DensityPreset = DensityPreset.NORMAL,
    val compactTables: Boolean = false,
    val iconStyle: IconVisualStyle = IconVisualStyle.ROUNDED,
    val iconSize: IconSizePreset = IconSizePreset.NORMAL,
    val navBackgroundHex: String? = null,
    val navSelectionHex: String? = null,
    val showNavLabels: Boolean = true,
    val instantApplyPreview: Boolean = false,
    val reduceAnimations: Boolean = false,
    val effectsEnabled: Boolean = true,
    val effectIntensity: Float = 0.75f,
    val particleDensity: Float = 0.70f,
    val animationSpeed: Float = 1.0f,
    val ambientEffectsEnabled: Boolean = true,
    val headerIconAnimated: Boolean = true,
    val seasonalSuggestionsEnabled: Boolean = true,
    val disabledThemesAnimations: Set<String> = emptySet(),
    val unknownRemotePresetRaw: String? = null
) {
    fun isThemeAnimationEnabled(presetId: PresetThemeId): Boolean =
        presetId.name !in disabledThemesAnimations

    fun withThemeAnimationEnabled(presetId: PresetThemeId, enabled: Boolean): AppearanceSettings {
        val next = disabledThemesAnimations.toMutableSet()
        if (enabled) next.remove(presetId.name) else next.add(presetId.name)
        return copy(disabledThemesAnimations = next)
    }

    fun effectiveHeaderIconAnimated(presetId: PresetThemeId): Boolean =
        effectsEnabled && headerIconAnimated && !reduceAnimations && isThemeAnimationEnabled(presetId)

    fun effectiveEffectsEnabled(presetId: PresetThemeId): Boolean =
        effectsEnabled && !reduceAnimations && isThemeAnimationEnabled(presetId)

    fun effectiveAmbientEffectsEnabled(presetId: PresetThemeId): Boolean =
        effectsEnabled && ambientEffectsEnabled && !reduceAnimations && isThemeAnimationEnabled(presetId)

    /**
     * Compact JSON synced with PC v3.0.0 via Firestore `store_config/main.appearanceJson`:
     * `{ "preset": "<THEME_ID>", "compactTables": <boolean> }`.
     * Local animation engine settings are stored locally and never pushed to Firestore.
     */
    fun toSyncedAppearanceJson(): JSONObject = JSONObject().apply {
        put("preset", selectedPresetId.name)
        put("compactTables", compactTables)
        if (!activeCustomThemeId.isNullOrBlank()) {
            put("activeCustomThemeId", activeCustomThemeId)
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("preset", selectedPresetId.name)
        put("selectedPresetId", selectedPresetId.name)
        put("compactTables", compactTables)
        put("seasonalSuggestionsEnabled", seasonalSuggestionsEnabled)
        if (activeCustomThemeId != null) put("activeCustomThemeId", activeCustomThemeId)
        if (customPaletteOverrides != null) put("customPaletteOverrides", customPaletteOverrides.toJson())
        put("cardCornerRadiusDp", cardCornerRadiusDp.toDouble())
        put("cardBorderWidthDp", cardBorderWidthDp.toDouble())
        put("cardElevationDp", cardElevationDp.toDouble())
        put("cardStyle", cardStyle.name)
        put("buttonStyle", buttonStyle.name)
        put("typographyScale", typographyScale.name)
        put("density", density.name)
        put("iconStyle", iconStyle.name)
        put("iconSize", iconSize.name)
        if (navBackgroundHex != null) put("navBackgroundHex", navBackgroundHex)
        if (navSelectionHex != null) put("navSelectionHex", navSelectionHex)
        put("showNavLabels", showNavLabels)
        put("instantApplyPreview", instantApplyPreview)
        put("reduceAnimations", reduceAnimations)
        put("effectsEnabled", effectsEnabled)
        put("effectIntensity", effectIntensity.toDouble())
        put("particleDensity", particleDensity.toDouble())
        put("animationSpeed", animationSpeed.toDouble())
        put("ambientEffectsEnabled", ambientEffectsEnabled)
        put("headerIconAnimated", headerIconAnimated)
        if (disabledThemesAnimations.isNotEmpty()) {
            put("disabledThemesAnimations", JSONArray(disabledThemesAnimations.sorted()))
        }
    }

    companion object {
        fun extractRawPreset(json: String?): String? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(json)
                obj.optString("preset").takeIf { it.isNotBlank() }
                    ?: obj.optString("selectedPresetId").takeIf { it.isNotBlank() }
                    ?: obj.optString("theme").takeIf { it.isNotBlank() }
                    ?: obj.optString("presetId").takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        fun fromJson(json: String?, fallbackPalette: ThemeColorPalette = ThemeColorPalette()): AppearanceSettings {
            if (json.isNullOrBlank()) return AppearanceSettings()
            return runCatching {
                val obj = JSONObject(json)
                val rawPreset = extractRawPreset(json)
                val parsedKnown = PresetThemeId.tryFromRaw(rawPreset)
                val preset = parsedKnown ?: PresetThemeId.DARK_ORIGINAL
                val unknownRaw = if (rawPreset != null && parsedKnown == null) rawPreset else null
                val customId = obj.optString("activeCustomThemeId", "").takeIf { it.isNotBlank() }
                val overrideObj = obj.optJSONObject("customPaletteOverrides")
                val overrides = if (overrideObj != null) {
                    ThemeColorPalette.fromJson(overrideObj, fallbackPalette)
                } else {
                    null
                }
                val cardStyle = CardVisualStyle.entries.firstOrNull { it.name == obj.optString("cardStyle") }
                    ?: CardVisualStyle.ELEVATED
                val buttonStyle = ButtonVisualStyle.entries.firstOrNull { it.name == obj.optString("buttonStyle") }
                    ?: ButtonVisualStyle.SOLID
                val typeScale = TypographyScalePreset.entries.firstOrNull { it.name == obj.optString("typographyScale") }
                    ?: TypographyScalePreset.NORMAL
                val density = DensityPreset.entries.firstOrNull { it.name == obj.optString("density") }
                    ?: DensityPreset.NORMAL
                val iconStyle = IconVisualStyle.entries.firstOrNull { it.name == obj.optString("iconStyle") }
                    ?: IconVisualStyle.ROUNDED
                val iconSize = IconSizePreset.entries.firstOrNull { it.name == obj.optString("iconSize") }
                    ?: IconSizePreset.NORMAL
                val disabledArr = obj.optJSONArray("disabledThemesAnimations")
                val disabledSet = if (disabledArr != null) {
                    (0 until disabledArr.length())
                        .mapNotNull { disabledArr.optString(it).takeIf { s -> s.isNotBlank() } }
                        .toSet()
                } else {
                    emptySet()
                }
                val compact = obj.optBoolean("compactTables", density == DensityPreset.COMPACT)
                AppearanceSettings(
                    selectedPresetId = preset,
                    activeCustomThemeId = customId,
                    customPaletteOverrides = overrides,
                    cardCornerRadiusDp = obj.optDouble("cardCornerRadiusDp", 20.0).toFloat().coerceIn(4f, 32f),
                    cardBorderWidthDp = obj.optDouble("cardBorderWidthDp", 1.0).toFloat().coerceIn(0f, 4f),
                    cardElevationDp = obj.optDouble("cardElevationDp", 2.0).toFloat().coerceIn(0f, 12f),
                    cardStyle = cardStyle,
                    buttonStyle = buttonStyle,
                    typographyScale = typeScale,
                    density = density,
                    compactTables = compact,
                    iconStyle = iconStyle,
                    iconSize = iconSize,
                    navBackgroundHex = obj.optString("navBackgroundHex", "").takeIf { it.isNotBlank() },
                    navSelectionHex = obj.optString("navSelectionHex", "").takeIf { it.isNotBlank() },
                    showNavLabels = obj.optBoolean("showNavLabels", true),
                    instantApplyPreview = obj.optBoolean("instantApplyPreview", false),
                    reduceAnimations = obj.optBoolean("reduceAnimations", false),
                    effectsEnabled = obj.optBoolean("effectsEnabled", true),
                    effectIntensity = obj.optDouble("effectIntensity", 0.75).toFloat().coerceIn(0.2f, 1.0f),
                    particleDensity = obj.optDouble("particleDensity", 0.70).toFloat().coerceIn(0.2f, 1.0f),
                    animationSpeed = obj.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.5f, 1.6f),
                    ambientEffectsEnabled = obj.optBoolean("ambientEffectsEnabled", true),
                    headerIconAnimated = obj.optBoolean("headerIconAnimated", true),
                    seasonalSuggestionsEnabled = obj.optBoolean("seasonalSuggestionsEnabled", true),
                    disabledThemesAnimations = disabledSet,
                    unknownRemotePresetRaw = unknownRaw
                )
            }.getOrDefault(AppearanceSettings())
        }
    }
}

data class SeasonalSuggestion(
    val presetId: PresetThemeId,
    val title: String,
    val reason: String
)

object SeasonalThemeAdvisor {
    fun currentSuggestion(calendar: Calendar = Calendar.getInstance()): SeasonalSuggestion? {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return suggestForDate(month = month, dayOfMonth = day)
    }

    fun suggestForDate(month: Int, dayOfMonth: Int): SeasonalSuggestion? {
        return when {
            (month == 12 && dayOfMonth >= 27) || (month == 1 && dayOfMonth <= 6) -> SeasonalSuggestion(
                presetId = PresetThemeId.NEW_YEAR,
                title = "Año Nuevo",
                reason = "Celebración de fin y comienzo de año: fuegos artificiales y confeti."
            )
            month == 12 && dayOfMonth in 1..26 -> SeasonalSuggestion(
                presetId = PresetThemeId.CHRISTMAS,
                title = "Navidad",
                reason = "Espíritu navideño: nieve cristalina, pino y guirnalda de 4 colores."
            )
            month == 2 && dayOfMonth in 1..18 -> SeasonalSuggestion(
                presetId = PresetThemeId.VALENTINE,
                title = "San Valentín",
                reason = "Temporada de San Valentín: corazones flotantes y vino con champagne."
            )
            month == 10 && dayOfMonth >= 25 -> SeasonalSuggestion(
                presetId = PresetThemeId.HALLOWEEN_NIGHT,
                title = "Noche de Halloween",
                reason = "Semana de Halloween: cielo medianoche, luna dorada y secreto al tocarla."
            )
            month == 10 -> SeasonalSuggestion(
                presetId = PresetThemeId.HALLOWEEN,
                title = "Halloween",
                reason = "Mes de Halloween: calabaza, murciélagos y niebla nocturna."
            )
            (month == 9 && dayOfMonth >= 21) || month == 11 -> SeasonalSuggestion(
                presetId = PresetThemeId.SPRING,
                title = "Primavera",
                reason = "Estación floral con flores en crecimiento y mariposas animadas."
            )
            (month == 1 && dayOfMonth >= 7) || month == 2 || (month == 3 && dayOfMonth <= 20) -> SeasonalSuggestion(
                presetId = PresetThemeId.SUMMER,
                title = "Verano",
                reason = "Verano luminoso: olas suaves, burbujas y peces marinos."
            )
            (month == 3 && dayOfMonth >= 21) || month in 4..5 || (month == 6 && dayOfMonth <= 20) -> SeasonalSuggestion(
                presetId = PresetThemeId.AUTUMN,
                title = "Otoño",
                reason = "Otoño cálido con hojas de roble y arce cayendo suavemente."
            )
            else -> SeasonalSuggestion(
                presetId = PresetThemeId.OCEAN,
                title = "Océano",
                reason = "Estilo profundo en azul marino, turquesa y calma invernal."
            )
        }
    }
}

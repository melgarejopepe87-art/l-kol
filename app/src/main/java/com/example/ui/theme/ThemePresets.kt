package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.example.model.AppearanceSettings
import com.example.model.CustomThemeConfig
import com.example.model.PresetThemeId
import com.example.model.ThemeColorPalette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ColorPresetSwatch(
    val name: String,
    val hex: String
)

object ThemePresets {

    val DARK_ORIGINAL_PALETTE = ThemeColorPalette(
        backgroundHex = "#050706",
        surfaceHex = "#071B17",
        surfaceVariantHex = "#122E27",
        primaryHex = "#82E5D2",
        secondaryHex = "#E87943",
        buttonHex = "#82E5D2",
        iconHex = "#82E5D2",
        borderHex = "#1E443B",
        selectedHex = "#103B33",
        highlightTextHex = "#F3F3EF",
        secondaryTextHex = "#AAA9A1",
        isDark = true
    )

    val LIGHT_PALETTE = ThemeColorPalette(
        backgroundHex = "#F8F9F7",
        surfaceHex = "#FFFFFF",
        surfaceVariantHex = "#E7ECE9",
        primaryHex = "#0E8A76",
        secondaryHex = "#E87943",
        buttonHex = "#0E8A76",
        iconHex = "#0E8A76",
        borderHex = "#CFD7D2",
        selectedHex = "#D2F2EB",
        highlightTextHex = "#101815",
        secondaryTextHex = "#55615C",
        isDark = false
    )

    val PURPLE_NIGHT_PALETTE = ThemeColorPalette(
        backgroundHex = "#09070F",
        surfaceHex = "#171026",
        surfaceVariantHex = "#24193B",
        primaryHex = "#B68CFF",
        secondaryHex = "#F48FB1",
        buttonHex = "#B68CFF",
        iconHex = "#C9A8FF",
        borderHex = "#3A285C",
        selectedHex = "#2F1D52",
        highlightTextHex = "#F5F2FA",
        secondaryTextHex = "#B3A7C7",
        isDark = true
    )

    val EMERALD_PALETTE = ThemeColorPalette(
        backgroundHex = "#04120D",
        surfaceHex = "#062319",
        surfaceVariantHex = "#0E3528",
        primaryHex = "#3FE0C5",
        secondaryHex = "#F59E0B",
        buttonHex = "#3FE0C5",
        iconHex = "#5EEAD4",
        borderHex = "#1A5240",
        selectedHex = "#114636",
        highlightTextHex = "#EFFAF6",
        secondaryTextHex = "#99BEB2",
        isDark = true
    )

    val OCEAN_BLUE_PALETTE = ThemeColorPalette(
        backgroundHex = "#050D1A",
        surfaceHex = "#0A1B33",
        surfaceVariantHex = "#122B4D",
        primaryHex = "#58C4FF",
        secondaryHex = "#38E2C7",
        buttonHex = "#58C4FF",
        iconHex = "#7AD1FF",
        borderHex = "#1E4273",
        selectedHex = "#133663",
        highlightTextHex = "#EEF5FC",
        secondaryTextHex = "#9CB2CE",
        isDark = true
    )

    val ROSE_PALETTE = ThemeColorPalette(
        backgroundHex = "#11080E",
        surfaceHex = "#20101A",
        surfaceVariantHex = "#301827",
        primaryHex = "#F472B6",
        secondaryHex = "#C084FC",
        buttonHex = "#F472B6",
        iconHex = "#F9A8D4",
        borderHex = "#4C243D",
        selectedHex = "#401C32",
        highlightTextHex = "#FDF2F8",
        secondaryTextHex = "#C4A3B6",
        isDark = true
    )

    val SUNSET_PALETTE = ThemeColorPalette(
        backgroundHex = "#120A06",
        surfaceHex = "#22140D",
        surfaceVariantHex = "#331F14",
        primaryHex = "#FF8A47",
        secondaryHex = "#FBBF24",
        buttonHex = "#FF8A47",
        iconHex = "#FFA773",
        borderHex = "#4D2F1E",
        selectedHex = "#422415",
        highlightTextHex = "#FBF5F0",
        secondaryTextHex = "#C6AEA1",
        isDark = true
    )

    val CHRISTMAS_PALETTE = ThemeColorPalette(
        backgroundHex = "#060C09",
        surfaceHex = "#0B1A13",
        surfaceVariantHex = "#163024",
        primaryHex = "#F5C451",
        secondaryHex = "#E5484D",
        buttonHex = "#F5C451",
        iconHex = "#F5C451",
        borderHex = "#254D3B",
        selectedHex = "#2B1519",
        highlightTextHex = "#F7F5EF",
        secondaryTextHex = "#B2BEB7",
        isDark = true,
        surfaceElevatedHex = "#10241B",
        onPrimaryHex = "#241700",
        onSecondaryHex = "#FFFFFF",
        gainHex = "#4ADE80",
        dangerHex = "#F87171",
        warningHex = "#F59E0B"
    )

    val NEW_YEAR_PALETTE = ThemeColorPalette(
        backgroundHex = "#05070E",
        surfaceHex = "#0D1221",
        surfaceVariantHex = "#182038",
        primaryHex = "#F5C451",
        secondaryHex = "#CBD5E1",
        buttonHex = "#F5C451",
        iconHex = "#60A5FA",
        borderHex = "#2E3A59",
        selectedHex = "#1E293B",
        highlightTextHex = "#F8FAFC",
        secondaryTextHex = "#94A3B8",
        isDark = true,
        surfaceElevatedHex = "#12192D",
        onPrimaryHex = "#1F1600",
        onSecondaryHex = "#0F172A",
        gainHex = "#4ADE80",
        dangerHex = "#F87171",
        warningHex = "#FBBF24"
    )

    val HALLOWEEN_PALETTE = ThemeColorPalette(
        backgroundHex = "#07050A",
        surfaceHex = "#140E1C",
        surfaceVariantHex = "#241835",
        primaryHex = "#FF7518",
        secondaryHex = "#A855F7",
        buttonHex = "#FF7518",
        iconHex = "#FF9442",
        borderHex = "#4A2C63",
        selectedHex = "#341B47",
        highlightTextHex = "#FAF5FF",
        secondaryTextHex = "#C2B2CE",
        isDark = true,
        surfaceElevatedHex = "#1B1226",
        onPrimaryHex = "#240C00",
        onSecondaryHex = "#FFFFFF",
        gainHex = "#4ADE80",
        dangerHex = "#FB7185",
        warningHex = "#FF8C1A"
    )

    val HALLOWEEN_NIGHT_PALETTE = ThemeColorPalette(
        backgroundHex = "#070614",
        surfaceHex = "#100E24",
        surfaceVariantHex = "#1B173B",
        primaryHex = "#FDE68A",
        secondaryHex = "#8B5CF6",
        buttonHex = "#FDE68A",
        iconHex = "#FDE68A",
        borderHex = "#3A3168",
        selectedHex = "#281E52",
        highlightTextHex = "#F8FAFC",
        secondaryTextHex = "#B8B2DC",
        isDark = true,
        surfaceElevatedHex = "#15122F",
        onPrimaryHex = "#241900",
        onSecondaryHex = "#FFFFFF",
        gainHex = "#4ADE80",
        dangerHex = "#FB7185",
        warningHex = "#F59E0B"
    )

    val VALENTINE_PALETTE = ThemeColorPalette(
        backgroundHex = "#110408",
        surfaceHex = "#220A12",
        surfaceVariantHex = "#36111E",
        primaryHex = "#FB7185",
        secondaryHex = "#F3D08A",
        buttonHex = "#FB7185",
        iconHex = "#FB7185",
        borderHex = "#5A2134",
        selectedHex = "#471728",
        highlightTextHex = "#FFF1F5",
        secondaryTextHex = "#D7B2BE",
        isDark = true,
        surfaceElevatedHex = "#2B0D17",
        onPrimaryHex = "#2C0511",
        onSecondaryHex = "#261A00",
        gainHex = "#4ADE80",
        dangerHex = "#FDA4AF",
        warningHex = "#F3D08A"
    )

    val SPRING_PALETTE = ThemeColorPalette(
        backgroundHex = "#FDF6F9",
        surfaceHex = "#FFFFFF",
        surfaceVariantHex = "#F3E8FF",
        primaryHex = "#DB2777",
        secondaryHex = "#0D9488",
        buttonHex = "#DB2777",
        iconHex = "#0D9488",
        borderHex = "#EBC9DC",
        selectedHex = "#FCE7F3",
        highlightTextHex = "#27101E",
        secondaryTextHex = "#6E4A5F",
        isDark = false,
        surfaceElevatedHex = "#FAF0F5",
        onPrimaryHex = "#FFFFFF",
        onSecondaryHex = "#FFFFFF",
        gainHex = "#0D9488",
        dangerHex = "#DC2626",
        warningHex = "#D97706"
    )

    val SUMMER_PALETTE = ThemeColorPalette(
        backgroundHex = "#EEF8FF",
        surfaceHex = "#FFFFFF",
        surfaceVariantHex = "#DCF2FA",
        primaryHex = "#0284C7",
        secondaryHex = "#EA580C",
        buttonHex = "#0284C7",
        iconHex = "#EA580C",
        borderHex = "#B6E2F5",
        selectedHex = "#D6F0FC",
        highlightTextHex = "#0B2239",
        secondaryTextHex = "#3D6580",
        isDark = false,
        surfaceElevatedHex = "#F5FBFF",
        onPrimaryHex = "#FFFFFF",
        onSecondaryHex = "#FFFFFF",
        gainHex = "#0D9488",
        dangerHex = "#DC2626",
        warningHex = "#EA580C"
    )

    val AUTUMN_PALETTE = ThemeColorPalette(
        backgroundHex = "#100905",
        surfaceHex = "#1E120B",
        surfaceVariantHex = "#2E1C11",
        primaryHex = "#EA7B2D",
        secondaryHex = "#EAB308",
        buttonHex = "#EA7B2D",
        iconHex = "#EAB308",
        borderHex = "#52321E",
        selectedHex = "#3E2414",
        highlightTextHex = "#FBF3EB",
        secondaryTextHex = "#CBB29F",
        isDark = true,
        surfaceElevatedHex = "#26170E",
        onPrimaryHex = "#260F00",
        onSecondaryHex = "#221800",
        gainHex = "#4ADE80",
        dangerHex = "#F87171",
        warningHex = "#EAB308"
    )

    val GOLD_LUXURY_PALETTE = ThemeColorPalette(
        backgroundHex = "#030303",
        surfaceHex = "#11100C",
        surfaceVariantHex = "#1F1C14",
        primaryHex = "#E5BE53",
        secondaryHex = "#F3E5AB",
        buttonHex = "#E5BE53",
        iconHex = "#F3E5AB",
        borderHex = "#453A1E",
        selectedHex = "#302814",
        highlightTextHex = "#FBF7EA",
        secondaryTextHex = "#C4B99B",
        isDark = true,
        surfaceElevatedHex = "#181610",
        onPrimaryHex = "#221900",
        onSecondaryHex = "#1F1800",
        gainHex = "#4ADE80",
        dangerHex = "#F87171",
        warningHex = "#E5BE53"
    )

    val MIDNIGHT_BLACK_PALETTE = ThemeColorPalette(
        backgroundHex = "#020306",
        surfaceHex = "#090C14",
        surfaceVariantHex = "#141827",
        primaryHex = "#8B5CF6",
        secondaryHex = "#CBD5E1",
        buttonHex = "#8B5CF6",
        iconHex = "#A78BFA",
        borderHex = "#272C42",
        selectedHex = "#1F1A3B",
        highlightTextHex = "#F8FAFC",
        secondaryTextHex = "#94A3B8",
        isDark = true,
        surfaceElevatedHex = "#0E121E",
        onPrimaryHex = "#FFFFFF",
        onSecondaryHex = "#0F172A",
        gainHex = "#4ADE80",
        dangerHex = "#F87171",
        warningHex = "#FBBF24"
    )

    val OCEAN_PALETTE = ThemeColorPalette(
        backgroundHex = "#030B14",
        surfaceHex = "#081726",
        surfaceVariantHex = "#10283E",
        primaryHex = "#2DD4BF",
        secondaryHex = "#38BDF8",
        buttonHex = "#2DD4BF",
        iconHex = "#38BDF8",
        borderHex = "#1B3F5E",
        selectedHex = "#0F3147",
        highlightTextHex = "#ECFEFF",
        secondaryTextHex = "#94B8CF",
        isDark = true,
        surfaceElevatedHex = "#0B1E30",
        onPrimaryHex = "#022622",
        onSecondaryHex = "#041E2E",
        gainHex = "#4ADE80",
        dangerHex = "#FB7185",
        warningHex = "#FBBF24"
    )

    val LAVENDER_PALETTE = ThemeColorPalette(
        backgroundHex = "#F5F2FB",
        surfaceHex = "#FFFFFF",
        surfaceVariantHex = "#EAE3F8",
        primaryHex = "#7C3AED",
        secondaryHex = "#A855F7",
        buttonHex = "#7C3AED",
        iconHex = "#A855F7",
        borderHex = "#D4C6EE",
        selectedHex = "#E4D9FA",
        highlightTextHex = "#1B1330",
        secondaryTextHex = "#5E547A",
        isDark = false,
        surfaceElevatedHex = "#EFEAF9",
        onPrimaryHex = "#FFFFFF",
        onSecondaryHex = "#FFFFFF",
        gainHex = "#15803D",
        dangerHex = "#DC2626",
        warningHex = "#D97706"
    )

    fun paletteForPreset(id: PresetThemeId, systemInDarkTheme: Boolean = true): ThemeColorPalette =
        when (id) {
            PresetThemeId.DARK_ORIGINAL -> DARK_ORIGINAL_PALETTE
            PresetThemeId.LIGHT -> LIGHT_PALETTE
            PresetThemeId.PURPLE_NIGHT -> PURPLE_NIGHT_PALETTE
            PresetThemeId.EMERALD -> EMERALD_PALETTE
            PresetThemeId.OCEAN_BLUE -> OCEAN_BLUE_PALETTE
            PresetThemeId.OCEAN -> OCEAN_PALETTE
            PresetThemeId.ROSE -> ROSE_PALETTE
            PresetThemeId.SUNSET -> SUNSET_PALETTE
            PresetThemeId.CHRISTMAS -> CHRISTMAS_PALETTE
            PresetThemeId.NEW_YEAR -> NEW_YEAR_PALETTE
            PresetThemeId.HALLOWEEN -> HALLOWEEN_PALETTE
            PresetThemeId.HALLOWEEN_NIGHT -> HALLOWEEN_NIGHT_PALETTE
            PresetThemeId.VALENTINE -> VALENTINE_PALETTE
            PresetThemeId.SPRING -> SPRING_PALETTE
            PresetThemeId.SUMMER -> SUMMER_PALETTE
            PresetThemeId.AUTUMN -> AUTUMN_PALETTE
            PresetThemeId.GOLD_LUXURY -> GOLD_LUXURY_PALETTE
            PresetThemeId.MIDNIGHT_BLACK -> MIDNIGHT_BLACK_PALETTE
            PresetThemeId.LAVENDER -> LAVENDER_PALETTE
            PresetThemeId.AUTO -> if (systemInDarkTheme) DARK_ORIGINAL_PALETTE else LIGHT_PALETTE
        }

    fun resolveActivePalette(
        appearance: AppearanceSettings,
        customThemes: List<CustomThemeConfig>,
        systemInDarkTheme: Boolean
    ): ThemeColorPalette {
        val customTheme = appearance.activeCustomThemeId?.let { id ->
            customThemes.firstOrNull { it.id == id }
        }
        return appearance.customPaletteOverrides
            ?: customTheme?.palette
            ?: paletteForPreset(appearance.selectedPresetId, systemInDarkTheme)
    }

    val presetColorSwatches: List<ColorPresetSwatch> = listOf(
        ColorPresetSwatch("Turquesa", "#82E5D2"),
        ColorPresetSwatch("Naranja", "#E87943"),
        ColorPresetSwatch("Esmeralda", "#3FE0C5"),
        ColorPresetSwatch("Celeste", "#58C4FF"),
        ColorPresetSwatch("Violeta", "#B68CFF"),
        ColorPresetSwatch("Rosa", "#F472B6"),
        ColorPresetSwatch("Dorado", "#FBBF24"),
        ColorPresetSwatch("Rubí", "#F87171"),
        ColorPresetSwatch("Verde Oscuro", "#071B17"),
        ColorPresetSwatch("Negro Profundo", "#050706"),
        ColorPresetSwatch("Blanco Suave", "#F3F3EF"),
        ColorPresetSwatch("Azul Marino", "#0A1B33")
    )

    fun parseHexColorOrNull(hex: String?): Color? {
        if (hex.isNullOrBlank()) return null
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length != 6 && cleaned.length != 8) return null
        return try {
            val value = cleaned.toLong(16)
            if (cleaned.length == 6) {
                Color(value or 0xFF000000L)
            } else {
                Color(value)
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun parseHexColor(hex: String, fallback: Color = Color(0xFF82E5D2)): Color =
        parseHexColorOrNull(hex) ?: fallback

    fun colorToHex(color: Color): String {
        val argb = color.toArgb()
        val rgb = argb and 0xFFFFFF
        return String.format("#%06X", rgb)
    }

    fun contrastForegroundFor(background: Color): Color =
        if (background.luminance() > 0.44f) Color(0xFF0A1412) else Color(0xFFF8FAF9)

    fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f)
        )
    }

    fun colorToHsv(color: Color): FloatArray {
        val r = color.red
        val g = color.green
        val b = color.blue
        val maxVal = max(r, max(g, b))
        val minVal = min(r, min(g, b))
        val delta = maxVal - minVal

        val hue = when {
            delta < 1e-5f -> 0f
            maxVal == r -> 60f * (((g - b) / delta) % 6f)
            maxVal == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxVal <= 1e-5f) 0f else delta / maxVal
        return floatArrayOf(hue.roundToInt().toFloat(), sat, maxVal)
    }
}

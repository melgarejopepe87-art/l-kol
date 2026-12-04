package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppearanceSettings
import com.example.model.ButtonVisualStyle
import com.example.model.CardVisualStyle
import com.example.model.CustomThemeConfig
import com.example.model.DensityPreset
import com.example.model.IconSizePreset
import com.example.model.IconVisualStyle
import com.example.model.PresetThemeId
import com.example.model.StoreSettings
import com.example.model.ThemeColorPalette

@Immutable
data class ResolvedAppearance(
    val isDark: Boolean = true,
    val cardCornerRadius: Dp = 20.dp,
    val cardBorderWidth: Dp = 1.dp,
    val cardElevation: Dp = 2.dp,
    val cardStyle: CardVisualStyle = CardVisualStyle.ELEVATED,
    val buttonStyle: ButtonVisualStyle = ButtonVisualStyle.SOLID,
    val densityMultiplier: Float = DensityPreset.NORMAL.multiplier,
    val iconStyle: IconVisualStyle = IconVisualStyle.ROUNDED,
    val iconSizeMultiplier: Float = IconSizePreset.NORMAL.multiplier,
    val buttonColor: Color = NandeTurquoise,
    val onButtonColor: Color = NandeOnTurquoise,
    val iconTintColor: Color = NandeTurquoise,
    val borderColor: Color = NandeOutlineDark,
    val selectedColor: Color = NandeTurquoiseContainer,
    val highlightTextColor: Color = NandeSoftWhite,
    val navBackgroundColor: Color = NandeDarkGreen,
    val navSelectionColor: Color = NandeTurquoiseContainer,
    val showNavLabels: Boolean = true,
    val reduceAnimations: Boolean = false,
    val profitColor: Color = ProfitGreen,
    val profitContainerColor: Color = ProfitGreenContainer,
    val expenseColor: Color = ExpenseRed,
    val expenseContainerColor: Color = ExpenseRedContainer,
    val warningColor: Color = WarningAmber,
    val warningContainerColor: Color = WarningAmberContainer,
    val activePresetId: PresetThemeId = PresetThemeId.DARK_ORIGINAL,
    val hasCustomPaletteOrTheme: Boolean = false,
    val effectsEnabled: Boolean = true,
    val effectIntensity: Float = 0.75f,
    val particleDensity: Float = 0.70f,
    val animationSpeed: Float = 1.0f,
    val ambientEffectsEnabled: Boolean = true,
    val headerIconAnimated: Boolean = true,
    val compactTables: Boolean = false,
    val disabledThemesAnimations: Set<String> = emptySet()
) {
    fun scaledDp(baseDp: Dp): Dp = baseDp * densityMultiplier
    fun iconDp(baseDp: Dp = 24.dp): Dp = baseDp * iconSizeMultiplier

    val isPresetSeasonalEligible: Boolean
        get() = !hasCustomPaletteOrTheme && activePresetId != PresetThemeId.AUTO

    val areSeasonalEffectsEnabledForTheme: Boolean
        get() = isPresetSeasonalEligible &&
            effectsEnabled &&
            activePresetId.name !in disabledThemesAnimations

    val shouldAnimateSeasonalMotion: Boolean
        get() = areSeasonalEffectsEnabledForTheme && !reduceAnimations

    val shouldShowHeaderIcon: Boolean
        get() = isPresetSeasonalEligible &&
            effectsEnabled &&
            headerIconAnimated &&
            activePresetId.name !in disabledThemesAnimations
}

val LocalNandeAppearance = staticCompositionLocalOf { ResolvedAppearance() }
val LocalPosPerformanceMode = staticCompositionLocalOf { false }

val MercadoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun buildColorSchemeFromPalette(palette: ThemeColorPalette): ColorScheme {
    val background = ThemePresets.parseHexColor(palette.backgroundHex, NandeDeepBlack)
    val surface = ThemePresets.parseHexColor(palette.surfaceHex, NandeDarkGreen)
    val surfaceElevated = ThemePresets.parseHexColorOrNull(palette.surfaceElevatedHex) ?: surface
    val surfaceVariant = ThemePresets.parseHexColor(palette.surfaceVariantHex, NandeSurfaceVariantDark)
    val primary = ThemePresets.parseHexColor(palette.primaryHex, NandeTurquoise)
    val secondary = ThemePresets.parseHexColor(palette.secondaryHex, NandeOrange)
    val border = ThemePresets.parseHexColor(palette.borderHex, NandeOutlineDark)
    val selected = ThemePresets.parseHexColor(palette.selectedHex, NandeTurquoiseContainer)
    val onSurface = ThemePresets.parseHexColor(palette.highlightTextHex, NandeSoftWhite)
    val onSurfaceVariant = ThemePresets.parseHexColor(palette.secondaryTextHex, NandeWarmGray)
    val danger = ThemePresets.parseHexColorOrNull(palette.dangerHex) ?: ExpenseRed

    val effectiveIsDark = palette.isDark && background.luminance() < 0.45f
    val onPrimary = ThemePresets.parseHexColorOrNull(palette.onPrimaryHex)
        ?: ThemePresets.contrastForegroundFor(primary)
    val onSecondary = ThemePresets.parseHexColorOrNull(palette.onSecondaryHex)
        ?: ThemePresets.contrastForegroundFor(secondary)
    val onSelected = ThemePresets.contrastForegroundFor(selected)
    val secondaryContainer = if (effectiveIsDark) {
        secondary.copy(alpha = 0.22f)
    } else {
        secondary.copy(alpha = 0.16f)
    }

    return if (effectiveIsDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = selected,
            onPrimaryContainer = onSelected,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSurface,
            tertiary = secondary,
            onTertiary = onSecondary,
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = onSurface,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = background,
            surfaceContainerLow = surface,
            surfaceContainer = surfaceElevated,
            surfaceContainerHigh = surfaceVariant,
            surfaceContainerHighest = selected,
            outline = border,
            outlineVariant = border.copy(alpha = 0.6f),
            error = danger,
            onError = Color(0xFF3E0808),
            errorContainer = ExpenseRedContainer,
            onErrorContainer = Color(0xFFFECACA)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = selected,
            onPrimaryContainer = onSelected,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSurface,
            tertiary = secondary,
            onTertiary = onSecondary,
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = onSurface,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = background,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceVariant,
            surfaceContainerHighest = selected,
            outline = border,
            outlineVariant = border.copy(alpha = 0.65f),
            error = Color(0xFFDC2626),
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D)
        )
    }
}

private fun scaleTypography(base: Typography, scale: Float): Typography {
    if (scale == 1.0f) return base
    fun TextStyle.scaled(): TextStyle = copy(
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale
    )
    return Typography(
        displayLarge = base.displayLarge.scaled(),
        displayMedium = base.displayMedium.scaled(),
        displaySmall = base.displaySmall.scaled(),
        headlineLarge = base.headlineLarge.scaled(),
        headlineMedium = base.headlineMedium.scaled(),
        headlineSmall = base.headlineSmall.scaled(),
        titleLarge = base.titleLarge.scaled(),
        titleMedium = base.titleMedium.scaled(),
        titleSmall = base.titleSmall.scaled(),
        bodyLarge = base.bodyLarge.scaled(),
        bodyMedium = base.bodyMedium.scaled(),
        bodySmall = base.bodySmall.scaled(),
        labelLarge = base.labelLarge.scaled(),
        labelMedium = base.labelMedium.scaled(),
        labelSmall = base.labelSmall.scaled()
    )
}

@Composable
fun MercadoVerdeTheme(
    darkTheme: Boolean = true,
    settings: StoreSettings? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveAppearance: AppearanceSettings = settings?.appearance ?: AppearanceSettings(
        selectedPresetId = if (darkTheme) PresetThemeId.DARK_ORIGINAL else PresetThemeId.LIGHT
    )
    val customThemes: List<CustomThemeConfig> = settings?.savedCustomThemes ?: emptyList()

    val palette = ThemePresets.resolveActivePalette(
        appearance = effectiveAppearance,
        customThemes = customThemes,
        systemInDarkTheme = systemDark
    )
    val rawScheme = buildColorSchemeFromPalette(palette)
    val animSpec = if (effectiveAppearance.reduceAnimations) snap<Color>() else tween<Color>(480)

    val animatedBackground by animateColorAsState(rawScheme.background, animSpec, label = "bg")
    val animatedSurface by animateColorAsState(rawScheme.surface, animSpec, label = "surface")
    val animatedSurfaceVar by animateColorAsState(rawScheme.surfaceVariant, animSpec, label = "surfaceVar")
    val animatedPrimary by animateColorAsState(rawScheme.primary, animSpec, label = "primary")
    val animatedSecondary by animateColorAsState(rawScheme.secondary, animSpec, label = "secondary")
    val animatedPrimaryContainer by animateColorAsState(rawScheme.primaryContainer, animSpec, label = "primaryCont")
    val animatedOutline by animateColorAsState(rawScheme.outline, animSpec, label = "outline")

    val colorScheme = rawScheme.copy(
        background = animatedBackground,
        surface = animatedSurface,
        surfaceVariant = animatedSurfaceVar,
        primary = animatedPrimary,
        secondary = animatedSecondary,
        primaryContainer = animatedPrimaryContainer,
        outline = animatedOutline
    )

    val buttonColorTarget = ThemePresets.parseHexColor(palette.buttonHex, rawScheme.primary)
    val iconColorTarget = ThemePresets.parseHexColor(palette.iconHex, rawScheme.primary)
    val selectedColorTarget = ThemePresets.parseHexColor(palette.selectedHex, rawScheme.primaryContainer)
    val navBgTarget = ThemePresets.parseHexColorOrNull(effectiveAppearance.navBackgroundHex) ?: rawScheme.surface
    val navSelTarget = ThemePresets.parseHexColorOrNull(effectiveAppearance.navSelectionHex) ?: selectedColorTarget

    val animButtonColor by animateColorAsState(buttonColorTarget, animSpec, label = "btn")
    val animIconColor by animateColorAsState(iconColorTarget, animSpec, label = "icon")
    val animNavBg by animateColorAsState(navBgTarget, animSpec, label = "navBg")
    val animNavSel by animateColorAsState(navSelTarget, animSpec, label = "navSel")

    val isEffectiveDark = palette.isDark && rawScheme.background.luminance() < 0.45f

    val profitResolved = ThemePresets.parseHexColorOrNull(palette.gainHex)
        ?: if (isEffectiveDark) ProfitGreen else Color(0xFF15803D)
    val dangerResolved = ThemePresets.parseHexColorOrNull(palette.dangerHex)
        ?: if (isEffectiveDark) ExpenseRed else Color(0xFFDC2626)
    val warningResolved = ThemePresets.parseHexColorOrNull(palette.warningHex)
        ?: if (isEffectiveDark) WarningAmber else Color(0xFFC2410C)

    val resolvedAppearance = ResolvedAppearance(
        isDark = isEffectiveDark,
        cardCornerRadius = effectiveAppearance.cardCornerRadiusDp.dp,
        cardBorderWidth = effectiveAppearance.cardBorderWidthDp.dp,
        cardElevation = effectiveAppearance.cardElevationDp.dp,
        cardStyle = effectiveAppearance.cardStyle,
        buttonStyle = effectiveAppearance.buttonStyle,
        densityMultiplier = effectiveAppearance.density.multiplier,
        iconStyle = effectiveAppearance.iconStyle,
        iconSizeMultiplier = effectiveAppearance.iconSize.multiplier,
        buttonColor = animButtonColor,
        onButtonColor = ThemePresets.parseHexColorOrNull(palette.onPrimaryHex)
            ?: ThemePresets.contrastForegroundFor(animButtonColor),
        iconTintColor = animIconColor,
        borderColor = animatedOutline,
        selectedColor = animatedPrimaryContainer,
        highlightTextColor = rawScheme.onBackground,
        navBackgroundColor = animNavBg,
        navSelectionColor = animNavSel,
        showNavLabels = effectiveAppearance.showNavLabels,
        reduceAnimations = effectiveAppearance.reduceAnimations,
        profitColor = profitResolved,
        profitContainerColor = if (isEffectiveDark) ProfitGreenContainer else Color(0xFFDCFCE7),
        expenseColor = dangerResolved,
        expenseContainerColor = if (isEffectiveDark) ExpenseRedContainer else Color(0xFFFEE2E2),
        warningColor = warningResolved,
        warningContainerColor = if (isEffectiveDark) WarningAmberContainer else Color(0xFFFFEDD5),
        activePresetId = effectiveAppearance.selectedPresetId,
        hasCustomPaletteOrTheme = effectiveAppearance.activeCustomThemeId != null ||
            effectiveAppearance.customPaletteOverrides != null,
        effectsEnabled = effectiveAppearance.effectsEnabled,
        effectIntensity = effectiveAppearance.effectIntensity,
        particleDensity = effectiveAppearance.particleDensity,
        animationSpeed = effectiveAppearance.animationSpeed,
        ambientEffectsEnabled = effectiveAppearance.ambientEffectsEnabled,
        headerIconAnimated = effectiveAppearance.headerIconAnimated,
        compactTables = effectiveAppearance.compactTables,
        disabledThemesAnimations = effectiveAppearance.disabledThemesAnimations
    )

    val scaledShapes = Shapes(
        small = RoundedCornerShape((effectiveAppearance.cardCornerRadiusDp * 0.6f).coerceAtLeast(6f).dp),
        medium = RoundedCornerShape(effectiveAppearance.cardCornerRadiusDp.dp),
        large = RoundedCornerShape((effectiveAppearance.cardCornerRadiusDp + 4f).dp),
        extraLarge = RoundedCornerShape((effectiveAppearance.cardCornerRadiusDp + 10f).dp)
    )

    val scaledTypography = scaleTypography(AppTypography, effectiveAppearance.typographyScale.multiplier)

    CompositionLocalProvider(LocalNandeAppearance provides resolvedAppearance) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            shapes = scaledShapes,
            content = content
        )
    }
}

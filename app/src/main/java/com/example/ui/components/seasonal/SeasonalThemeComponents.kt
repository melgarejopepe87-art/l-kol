package com.example.ui.components.seasonal

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness3
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PresetThemeId
import com.example.ui.components.ChristmasHeaderSnowOverlay
import com.example.ui.theme.LocalNandeAppearance
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun representativeIconForPreset(presetId: PresetThemeId): ImageVector = when (presetId) {
    PresetThemeId.CHRISTMAS -> Icons.Rounded.AcUnit
    PresetThemeId.NEW_YEAR -> Icons.Rounded.AutoAwesome
    PresetThemeId.HALLOWEEN -> Icons.Rounded.NightsStay
    PresetThemeId.HALLOWEEN_NIGHT -> Icons.Rounded.Brightness3
    PresetThemeId.AUTUMN -> Icons.Rounded.Eco
    PresetThemeId.SPRING -> Icons.Rounded.LocalFlorist
    PresetThemeId.SUMMER -> Icons.Rounded.WbSunny
    PresetThemeId.VALENTINE -> Icons.Rounded.Favorite
    PresetThemeId.GOLD_LUXURY -> Icons.Rounded.WorkspacePremium
    PresetThemeId.MIDNIGHT_BLACK -> Icons.Rounded.Star
    PresetThemeId.OCEAN_BLUE, PresetThemeId.OCEAN -> Icons.Rounded.WaterDrop
    PresetThemeId.LAVENDER -> Icons.Rounded.Spa
    else -> Icons.Rounded.Star
}

@Composable
fun SeasonalBackground(
    modifier: Modifier = Modifier,
    minimalMode: Boolean = false,
    presetOverride: PresetThemeId? = null,
    includeParticles: Boolean = true
) {
    val appearance = LocalNandeAppearance.current
    val activePreset = presetOverride ?: appearance.activePresetId
    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val showEffects = if (presetOverride != null) {
        presetOverride.supportsSeasonalExperience() && appearance.effectsEnabled
    } else {
        appearance.areSeasonalEffectsEnabledForTheme && activePreset.supportsSeasonalExperience()
    }
    val animate = if (presetOverride != null) {
        appearance.effectsEnabled && !appearance.reduceAnimations
    } else {
        appearance.shouldAnimateSeasonalMotion
    }

    val auraColors = when (activePreset) {
        PresetThemeId.HALLOWEEN -> listOf(Color(0xFF07050A), Color(0xFF1A0E26), Color(0xFF07050A))
        PresetThemeId.HALLOWEEN_NIGHT -> listOf(Color(0xFF070614), Color(0xFF161036), Color(0xFF070614))
        PresetThemeId.CHRISTMAS -> listOf(Color(0xFF060C09), Color(0xFF0D2419), Color(0xFF060C09))
        PresetThemeId.NEW_YEAR -> listOf(Color(0xFF05070E), Color(0xFF12182D), Color(0xFF05070E))
        PresetThemeId.AUTUMN -> listOf(Color(0xFF100905), Color(0xFF211209), Color(0xFF100905))
        PresetThemeId.SPRING -> listOf(bg, Color(0xFFFCE7F3).copy(alpha = 0.72f), bg)
        PresetThemeId.SUMMER -> listOf(bg, Color(0xFFD6F1FF).copy(alpha = 0.7f), bg)
        PresetThemeId.VALENTINE -> listOf(Color(0xFF110408), Color(0xFF280B16), Color(0xFF110408))
        PresetThemeId.GOLD_LUXURY -> listOf(Color(0xFF030303), Color(0xFF161207), Color(0xFF030303))
        PresetThemeId.MIDNIGHT_BLACK -> listOf(Color(0xFF020306), Color(0xFF0D0B1B), Color(0xFF020306))
        PresetThemeId.OCEAN_BLUE -> listOf(Color(0xFF050D1A), Color(0xFF0B2242), Color(0xFF050D1A))
        PresetThemeId.OCEAN -> listOf(Color(0xFF030B14), Color(0xFF072336), Color(0xFF030B14))
        else -> listOf(bg, surface.copy(alpha = 0.90f), bg)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = auraColors))
    ) {
        if (showEffects && appearance.ambientEffectsEnabled && !minimalMode) {
            SeasonalDecoration(
                presetId = activePreset,
                intensity = appearance.effectIntensity,
                primary = primary,
                secondary = secondary,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (showEffects && includeParticles) {
            Crossfade(
                targetState = activePreset,
                animationSpec = tween(if (appearance.reduceAnimations) 0 else 280),
                label = "seasonal_bg_particles_crossfade"
            ) { currentPreset ->
                SeasonalParticles(
                    presetId = currentPreset,
                    animate = animate,
                    intensity = appearance.effectIntensity,
                    density = appearance.particleDensity,
                    speed = appearance.animationSpeed,
                    ambientEnabled = appearance.ambientEffectsEnabled,
                    minimalMode = minimalMode,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Non-interactive foreground particle overlay scoped strictly to the lower half of screens
 * via a vertical DstIn alpha mask (0%..46% fully transparent so top bars, search inputs,
 * and upper headers remain crystal clear; fading in 46%..58% and animating 58%..100%).
 * Clears prior particle state immediately on preset transitions with Crossfade.
 */
@Composable
fun SeasonalForegroundParticlesOverlay(
    minimalMode: Boolean,
    modifier: Modifier = Modifier
) {
    val appearance = LocalNandeAppearance.current
    val activePreset = appearance.activePresetId
    val showEffects = appearance.areSeasonalEffectsEnabledForTheme && activePreset.supportsSeasonalExperience()
    if (!showEffects) return

    val animate = appearance.shouldAnimateSeasonalMotion
    val layerAlpha = if (minimalMode) 0.68f else 0.90f
    val effectiveIntensity = if (minimalMode) {
        (appearance.effectIntensity * 0.70f).coerceIn(0.2f, 1.0f)
    } else {
        appearance.effectIntensity
    }

    Crossfade(
        targetState = activePreset,
        animationSpec = tween(if (appearance.reduceAnimations) 0 else 300),
        modifier = modifier.fillMaxSize(),
        label = "seasonal_foreground_crossfade"
    ) { targetPreset ->
        if (!targetPreset.supportsSeasonalExperience()) return@Crossfade
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    alpha = layerAlpha
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.46f to Color.Transparent,
                            0.58f to Color.Black,
                            1.00f to Color.Black
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            SeasonalParticles(
                presetId = targetPreset,
                animate = animate,
                intensity = effectiveIntensity,
                density = appearance.particleDensity,
                speed = appearance.animationSpeed,
                ambientEnabled = appearance.ambientEffectsEnabled,
                minimalMode = minimalMode,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private data class FallingHockeyMask(
    val id: Long,
    val startXFraction: Float,
    val durationSec: Float,
    val swayAmplitudeDp: Float,
    val phaseRad: Float,
    val sizeDp: Float,
    val progress: Float = 0f
)

/**
 * Interactive Moon Easter egg exclusively active on HALLOWEEN and HALLOWEEN_NIGHT themes.
 * Tapping the moon triggers a reddish-gold pulse and drops a swaying, rotating Jason hockey mask
 * that fades cleanly at the bottom edge.
 */
@Composable
fun BoxScope.HalloweenMoonEasterEggOverlay(
    minimalMode: Boolean = false
) {
    val appearance = LocalNandeAppearance.current
    val activePreset = appearance.activePresetId
    val isHalloween = activePreset == PresetThemeId.HALLOWEEN || activePreset == PresetThemeId.HALLOWEEN_NIGHT
    if (!isHalloween || !appearance.areSeasonalEffectsEnabledForTheme) return

    key(activePreset) {
        var activeMasks by remember { mutableStateOf<List<FallingHockeyMask>>(emptyList()) }
        var spawnCounter by remember { mutableStateOf(0) }
        val moonPulse = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val interactionSource = remember { MutableInteractionSource() }

        LaunchedEffect(activeMasks.isNotEmpty()) {
            if (activeMasks.isEmpty()) return@LaunchedEffect
            var lastFrameNs = 0L
            while (activeMasks.isNotEmpty()) {
                withFrameNanos { frameNs ->
                    val dtSec = if (lastFrameNs == 0L) 0.016f else {
                        ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    }
                    lastFrameNs = frameNs
                    activeMasks = activeMasks.mapNotNull { mask ->
                        val nextProgress = mask.progress + (dtSec / mask.durationSec)
                        if (nextProgress >= 1.0f) null else mask.copy(progress = nextProgress)
                    }
                }
            }
        }

        if (activeMasks.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .testTag("halloween_hockey_mask_overlay")
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                activeMasks.forEach { mask ->
                    val y = size.height * 0.08f + mask.progress * (size.height * 0.94f)
                    val swayPx = sin(mask.progress * 7.5f + mask.phaseRad) * mask.swayAmplitudeDp.dp.toPx()
                    val x = (mask.startXFraction * size.width + swayPx)
                        .coerceIn(24.dp.toPx(), size.width - 24.dp.toPx())
                    val tilt = sin(mask.progress * 7.5f + mask.phaseRad) * 18f
                    val fade = ((1f - mask.progress) / 0.16f).coerceIn(0f, 1f)
                    drawHockeyMask(
                        center = Offset(x, y),
                        sizePx = mask.sizeDp.dp.toPx(),
                        tiltDeg = tilt,
                        alpha = fade
                    )
                }
            }
        }

        // Unobstructed 48dp minimum interactive moon hitbox in upper-right corner
        val isNight = activePreset == PresetThemeId.HALLOWEEN_NIGHT
        val baseMoonColor = if (isNight) Color(0xFFFDE68A) else Color(0xFFFED7AA)
        val pulseRedGold = Color(0xFFEF4444)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 10.dp)
                .size(48.dp)
                .semantics { contentDescription = "Luna de Halloween: toca para sorpresa" }
                .testTag("halloween_moon_easter_egg")
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    val idx = spawnCounter++
                    val laneFractions = listOf(0.84f, 0.24f, 0.66f, 0.42f, 0.76f, 0.34f, 0.56f)
                    val mask = FallingHockeyMask(
                        id = System.nanoTime() + idx,
                        startXFraction = laneFractions[idx % laneFractions.size],
                        durationSec = if (minimalMode) 3.2f else 3.6f,
                        swayAmplitudeDp = 22f + (idx % 3) * 8f,
                        phaseRad = idx * 1.35f,
                        sizeDp = 34f + (idx % 3) * 4f
                    )
                    activeMasks = (activeMasks + mask).takeLast(14)
                    scope.launch {
                        moonPulse.snapTo(1f)
                        moonPulse.animateTo(0f, tween(durationMillis = 520))
                    }
                }
        ) {
            Canvas(modifier = Modifier.size(38.dp)) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val baseRadius = if (isNight) 13.dp.toPx() else 11.dp.toPx()
                val glowT = moonPulse.value
                val moonTint = lerp(baseMoonColor, pulseRedGold, glowT * 0.65f)
                val moonScale = 1f + glowT * 0.22f
                val r = baseRadius * moonScale

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            moonTint.copy(alpha = (0.34f + glowT * 0.42f).coerceIn(0f, 0.85f)),
                            Color.Transparent
                        ),
                        center = c,
                        radius = r * 1.9f
                    ),
                    radius = r * 1.9f,
                    center = c
                )
                drawCircle(
                    color = moonTint.copy(alpha = (0.55f + glowT * 0.40f).coerceIn(0f, 1f)),
                    radius = r,
                    center = c
                )
                if (!isNight) {
                    val cutoutCenter = Offset(c.x - r * 0.36f, c.y - r * 0.14f)
                    drawCircle(
                        color = Color(0xFF07050A).copy(alpha = 0.90f),
                        radius = r * 0.82f,
                        center = cutoutCenter
                    )
                }
            }
        }
    }
}

@Composable
fun SeasonalDecoration(
    presetId: PresetThemeId,
    intensity: Float,
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        when (presetId) {
            PresetThemeId.HALLOWEEN, PresetThemeId.HALLOWEEN_NIGHT -> {
                val webColor = Color(0xFFD8B4FE).copy(alpha = 0.16f * intensity)
                val webSize = 54.dp.toPx()
                drawCobwebCorner(Offset(0f, 0f), webSize, fromLeft = true, fromTop = true, color = webColor)
                drawCobwebCorner(Offset(size.width, 0f), webSize * 0.85f, fromLeft = false, fromTop = true, color = webColor)
                if (presetId == PresetThemeId.HALLOWEEN_NIGHT) {
                    val treeColor = Color(0xFF020105).copy(alpha = 0.52f)
                    drawLine(treeColor, Offset(18.dp.toPx(), size.height), Offset(22.dp.toPx(), size.height - 54.dp.toPx()), strokeWidth = 5.dp.toPx())
                    drawLine(treeColor, Offset(21.dp.toPx(), size.height - 34.dp.toPx()), Offset(42.dp.toPx(), size.height - 50.dp.toPx()), strokeWidth = 2.5.dp.toPx())
                }
            }
            PresetThemeId.CHRISTMAS -> {
                val pineColor = Color(0xFF22C55E).copy(alpha = 0.24f * intensity)
                drawPineBranch(Offset(0f, 0f), 46.dp.toPx(), fromRight = false, color = pineColor)
                drawPineBranch(Offset(size.width, 0f), 46.dp.toPx(), fromRight = true, color = pineColor)
                drawMiniGiftBox(
                    topLeft = Offset(size.width - 28.dp.toPx(), size.height - 24.dp.toPx()),
                    sizePx = 16.dp.toPx(),
                    boxColor = Color(0xFFE5484D).copy(alpha = 0.30f * intensity),
                    ribbonColor = Color(0xFFF5C451).copy(alpha = 0.48f * intensity)
                )
            }
            PresetThemeId.NEW_YEAR -> {
                val clockCenter = Offset(size.width - 28.dp.toPx(), size.height - 28.dp.toPx())
                val r = 14.dp.toPx()
                val gold = Color(0xFFF5C451).copy(alpha = 0.24f * intensity)
                drawCircle(color = gold, radius = r, center = clockCenter, style = Stroke(1.5.dp.toPx()))
                drawLine(gold, clockCenter, Offset(clockCenter.x, clockCenter.y - r * 0.65f), strokeWidth = 1.4.dp.toPx())
                drawLine(gold, clockCenter, Offset(clockCenter.x + r * 0.42f, clockCenter.y - r * 0.2f), strokeWidth = 1.2.dp.toPx())
            }
            PresetThemeId.AUTUMN -> {
                val branchColor = Color(0xFF9A3412).copy(alpha = 0.24f * intensity)
                drawPineBranch(Offset(0f, size.height), 40.dp.toPx(), fromRight = false, color = branchColor)
            }
            PresetThemeId.SUMMER -> {
                val palmColor = Color(0xFF0369A1).copy(alpha = 0.16f * intensity)
                drawPineBranch(Offset(0f, size.height), 48.dp.toPx(), fromRight = false, color = palmColor)
            }
            PresetThemeId.GOLD_LUXURY -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFE5BE53).copy(alpha = 0.08f * intensity), Color.Transparent, Color(0xFFE5BE53).copy(alpha = 0.05f * intensity))
                    ),
                    size = size
                )
            }
            else -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.06f * intensity), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.15f),
                        radius = size.minDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.minDimension * 0.45f
                )
            }
        }
    }
}

@Composable
fun SeasonalHeaderIcon(
    presetId: PresetThemeId,
    animated: Boolean,
    sizeDp: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    if (presetId == PresetThemeId.CHRISTMAS) {
        val rot = rememberSeasonalCycleProgress(animated, 14000, 1.0f, "header_flake_rot")
        val pulse = rememberSeasonalPulse(animated, 2200, 1.0f, 0.92f, 1.08f, "header_flake_pulse")
        Icon(
            imageVector = Icons.Rounded.AcUnit,
            contentDescription = null,
            tint = Color(0xFFF5C451),
            modifier = modifier
                .size(sizeDp)
                .graphicsLayer {
                    rotationZ = if (animated) rot * 360f else 0f
                    scaleX = if (animated) pulse else 1f
                    scaleY = if (animated) pulse else 1f
                }
                .testTag("christmas_header_flake_icon")
        )
        return
    }

    if (!presetId.supportsSeasonalExperience()) return

    val pulse = rememberSeasonalPulse(animated, 1900, 1.0f, 0.86f, 1.12f, "header_icon_${presetId.name}")
    val cycle = rememberSeasonalCycleProgress(animated, 9000, 1.0f, "header_rot_${presetId.name}")

    Canvas(
        modifier = modifier
            .size(sizeDp)
            .testTag("seasonal_header_icon_${presetId.name}")
    ) {
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        val r = size.minDimension * 0.46f
        when (presetId) {
            PresetThemeId.HALLOWEEN, PresetThemeId.HALLOWEEN_NIGHT -> {
                drawPumpkinMotif(
                    center = c,
                    radiusPx = r,
                    breathScale = if (animated) pulse else 1f,
                    eyeGlowAlpha = if (animated) pulse.coerceIn(0.6f, 1f) else 0.9f,
                    pumpkinColor = Color(0xFFFF7518),
                    ridgeColor = Color(0xFF7C2D12),
                    glowColor = if (presetId == PresetThemeId.HALLOWEEN_NIGHT) Color(0xFFFDE68A) else Color(0xFF4ADE80),
                    stemColor = Color(0xFFA855F7)
                )
            }
            PresetThemeId.NEW_YEAR -> {
                val glow = Color(0xFFF5C451)
                val rayLen = r * (if (animated) pulse else 1f)
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0) + (if (animated) cycle * PI else 0.0)
                    val end = Offset(c.x + (cos(a) * rayLen).toFloat(), c.y + (sin(a) * rayLen).toFloat())
                    drawLine(glow, c, end, strokeWidth = if (i % 2 == 0) 2.2f else 1.3f)
                }
                drawCircle(Color(0xFFCBD5E1), radius = r * 0.28f, center = c)
            }
            PresetThemeId.AUTUMN -> {
                drawOakLeaf(c, r * 1.9f, if (animated) sin(cycle * 6.283f) * 18f else 0f, Color(0xFFEA7B2D))
            }
            PresetThemeId.SPRING -> {
                drawFlowerBlossom(c, r * (if (animated) pulse else 1f), 5, if (animated) cycle * 60f else 0f, Color(0xFFDB2777), Color(0xFFFACC15))
            }
            PresetThemeId.SUMMER -> {
                val sun = Color(0xFFEA580C)
                drawCircle(sun.copy(alpha = 0.25f), radius = r * (if (animated) pulse * 1.15f else 1f), center = c)
                drawCircle(Color(0xFFFACC15), radius = r * 0.62f, center = c)
            }
            PresetThemeId.VALENTINE -> {
                drawHeartShape(c, r * 1.85f * (if (animated) pulse else 1f), 0f, Color(0xFFFB7185))
            }
            PresetThemeId.OCEAN_BLUE, PresetThemeId.OCEAN -> {
                val offsetY = if (animated) sin(cycle * 6.283f) * 1.5.dp.toPx() else 0f
                val bubbleColor = if (presetId == PresetThemeId.OCEAN) Color(0xFF2DD4BF) else Color(0xFF58C4FF)
                drawCircle(bubbleColor.copy(alpha = 0.28f), radius = r * 0.85f, center = Offset(c.x, c.y + offsetY))
                drawCircle(Color(0xFF38BDF8), radius = r * 0.85f, center = Offset(c.x, c.y + offsetY), style = Stroke(1.8f))
            }
            PresetThemeId.GOLD_LUXURY -> {
                drawGoldCrown(c, r * 1.9f * (if (animated) (0.96f + (pulse - 0.86f) * 0.3f) else 1f), Color(0xFFE5BE53))
            }
            PresetThemeId.MIDNIGHT_BLACK -> {
                val starAlpha = if (animated) pulse.coerceIn(0.6f, 1f) else 0.9f
                drawCircle(Color(0xFF8B5CF6).copy(alpha = starAlpha), radius = r * 0.45f, center = c)
                drawLine(Color(0xFFC4B5FD).copy(alpha = starAlpha), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 1.6f)
                drawLine(Color(0xFFC4B5FD).copy(alpha = starAlpha), Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 1.6f)
            }
            PresetThemeId.LAVENDER -> {
                val sway = if (animated) sin(cycle * 6.283f) * 2.5f else 0f
                drawLavenderSprig(Offset(c.x, c.y + r * 0.9f), r * 1.8f, sway, Color(0xFF16A34A), Color(0xFF7C3AED))
            }
            else -> Unit
        }
    }
}

@Composable
fun SeasonalTopBarOverlay(
    presetId: PresetThemeId,
    animate: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    if (presetId == PresetThemeId.CHRISTMAS) {
        ChristmasHeaderSnowOverlay(
            reduceAnimations = !animate,
            modifier = modifier
        )
        return
    }
    if (!presetId.supportsSeasonalExperience()) return

    val progress = rememberSeasonalCycleProgress(animate, 12000, 1.0f, "topbar_${presetId.name}")
    Canvas(
        modifier = modifier
            .clipToBounds()
            .testTag("seasonal_header_overlay")
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        when (presetId) {
            PresetThemeId.HALLOWEEN, PresetThemeId.HALLOWEEN_NIGHT -> {
                val batX1 = ((progress * 1.15f) % 1.2f - 0.1f) * size.width
                val batX2 = (((progress * 0.95f) + 0.5f) % 1.2f - 0.1f) * size.width
                val batColor = Color(0xFF000000).copy(alpha = 0.55f * intensity)
                drawBatSilhouette(Offset(batX1, size.height * 0.34f), 14.dp.toPx(), sin(progress * 37.7f), batColor)
                drawBatSilhouette(Offset(batX2, size.height * 0.62f), 11.dp.toPx(), cos(progress * 37.7f), batColor)
                val moonColor = if (presetId == PresetThemeId.HALLOWEEN_NIGHT) Color(0xFFFDE68A) else Color(0xFFFED7AA)
                drawCircle(moonColor.copy(alpha = 0.16f * intensity), radius = 14.dp.toPx(), center = Offset(size.width * 0.92f, size.height * 0.42f))
            }
            PresetThemeId.NEW_YEAR -> {
                val gold = Color(0xFFF5C451)
                for (i in 0..7) {
                    val x = ((i * 0.137f + progress * 0.25f) % 1f) * size.width
                    val y = ((i * 0.31f + progress * 1.1f) % 1f) * size.height
                    drawCircle(gold.copy(alpha = 0.32f * intensity), radius = 1.8.dp.toPx(), center = Offset(x, y))
                }
            }
            PresetThemeId.GOLD_LUXURY -> {
                val sweepX = ((progress * 1.4f) % 1.4f - 0.2f) * size.width
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFE5BE53).copy(alpha = 0.14f * intensity), Color.Transparent),
                        startX = sweepX - 60.dp.toPx(),
                        endX = sweepX + 60.dp.toPx()
                    ),
                    size = size
                )
            }
            PresetThemeId.SUMMER -> {
                val cx = ((progress * 0.6f) % 1.2f - 0.1f) * size.width
                drawCircle(Color.White.copy(alpha = 0.24f * intensity), radius = 12.dp.toPx(), center = Offset(cx, size.height * 0.36f))
                drawCircle(Color.White.copy(alpha = 0.24f * intensity), radius = 9.dp.toPx(), center = Offset(cx + 10.dp.toPx(), size.height * 0.40f))
            }
            PresetThemeId.AUTUMN -> {
                for (i in 0..4) {
                    val x = ((i * 0.21f + progress * 0.3f) % 1f) * size.width
                    val y = ((i * 0.3f + progress) % 1f) * size.height
                    drawMapleLeaf(Offset(x, y), 7.dp.toPx(), progress * 160f + i * 40f, Color(0xFFEA7B2D).copy(alpha = 0.35f * intensity))
                }
            }
            PresetThemeId.SPRING -> {
                for (i in 0..4) {
                    val x = ((i * 0.22f + progress * 0.2f) % 1f) * size.width
                    val y = ((i * 0.28f + progress) % 1f) * size.height
                    drawCircle(Color(0xFFDB2777).copy(alpha = 0.28f * intensity), radius = 2.6.dp.toPx(), center = Offset(x, y))
                }
            }
            PresetThemeId.VALENTINE -> {
                for (i in 0..3) {
                    val x = (0.15f + i * 0.22f) * size.width
                    val y = (1f - ((i * 0.3f + progress) % 1f)) * size.height
                    drawHeartShape(Offset(x, y), 7.dp.toPx(), 0f, Color(0xFFFB7185).copy(alpha = 0.26f * intensity))
                }
            }
            PresetThemeId.OCEAN_BLUE, PresetThemeId.OCEAN -> {
                val bubbleTint = if (presetId == PresetThemeId.OCEAN) Color(0xFF2DD4BF) else Color(0xFF58C4FF)
                for (i in 0..5) {
                    val x = (0.1f + i * 0.16f) * size.width
                    val y = (1f - ((i * 0.22f + progress) % 1f)) * size.height
                    drawCircle(bubbleTint.copy(alpha = 0.32f * intensity), radius = 2.4.dp.toPx(), center = Offset(x, y), style = Stroke(1.2f))
                }
            }
            PresetThemeId.MIDNIGHT_BLACK -> {
                for (i in 0..5) {
                    val alpha = (0.15f + 0.3f * ((sin(progress * 12.56f + i) + 1f) * 0.5f)) * intensity
                    drawCircle(Color(0xFF8B5CF6).copy(alpha = alpha), radius = 1.6.dp.toPx(), center = Offset((0.12f + i * 0.15f) * size.width, size.height * (0.25f + (i % 2) * 0.4f)))
                }
            }
            PresetThemeId.LAVENDER -> {
                for (i in 0..4) {
                    val x = (0.14f + i * 0.18f) * size.width + sin(progress * 6.28f + i) * 5.dp.toPx()
                    val y = size.height * (0.25f + (i % 3) * 0.24f)
                    drawCircle(Color(0xFFA855F7).copy(alpha = 0.25f * intensity), radius = 2.2.dp.toPx(), center = Offset(x, y))
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun SeasonalMiniPreviewOverlay(
    presetId: PresetThemeId,
    modifier: Modifier = Modifier
) {
    if (!presetId.supportsSeasonalExperience()) return
    val appearance = LocalNandeAppearance.current
    val animate = !appearance.reduceAnimations && appearance.effectsEnabled
    SeasonalParticles(
        presetId = presetId,
        animate = animate,
        intensity = 0.85f,
        density = 0.45f,
        speed = 1.0f,
        ambientEnabled = true,
        minimalMode = true,
        modifier = modifier
    )
}

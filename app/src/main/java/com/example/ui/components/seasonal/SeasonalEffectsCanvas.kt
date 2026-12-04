package com.example.ui.components.seasonal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.PresetThemeId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

@Composable
fun SeasonalParticles(
    presetId: PresetThemeId,
    animate: Boolean,
    intensity: Float,
    density: Float,
    speed: Float,
    ambientEnabled: Boolean,
    minimalMode: Boolean,
    modifier: Modifier = Modifier
) {
    when (presetId) {
        PresetThemeId.CHRISTMAS -> SnowfallEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.NEW_YEAR -> FireworksEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.HALLOWEEN, PresetThemeId.HALLOWEEN_NIGHT -> PumpkinAnimation(
            isNightVariant = presetId == PresetThemeId.HALLOWEEN_NIGHT,
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.AUTUMN -> FallingLeavesEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.SPRING -> FlowerPetalsEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.SUMMER -> SummerSunSkyEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.VALENTINE -> FloatingHeartsEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.OCEAN_BLUE, PresetThemeId.OCEAN -> OceanWavesEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.GOLD_LUXURY, PresetThemeId.MIDNIGHT_BLACK -> LuxuryAndMidnightEffects(
            isGoldLuxury = presetId == PresetThemeId.GOLD_LUXURY,
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        PresetThemeId.LAVENDER -> LavenderBreezeEffect(
            animate = animate,
            intensity = intensity,
            density = density,
            speed = speed,
            ambientEnabled = ambientEnabled,
            minimalMode = minimalMode,
            modifier = modifier
        )
        else -> Unit
    }
}

@Composable
fun SnowfallEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(28, density, isLowRam, minimalMode)
    }
    val flakes = remember(count) {
        buildSeasonalParticles(count, seed = 101, minSizeDp = 1.6f, maxSizeDp = 3.8f, minAlpha = 0.22f, maxAlpha = 0.52f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 14000, speed, "christmas_snow")
    val lightsPulse = rememberSeasonalPulse(animate, 2600, speed, 0.35f, 1.0f, "christmas_lights")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val cream = Color(0xFFF7F5EF)
        val gold = Color(0xFFF5C451)
        val red = Color(0xFFE5484D)
        val green = Color(0xFF4ADE80)
        val sky = Color(0xFF38BDF8)

        if (ambientEnabled && !minimalMode) {
            // Subtle twinkling gold stars near top
            val stars = 6
            for (s in 0 until stars) {
                val sx = size.width * (0.1f + s * 0.16f)
                val sy = size.height * (0.06f + (s % 3) * 0.045f)
                val twinkle = (0.3f + 0.7f * ((sin(progress * TWO_PI * 2f + s * 1.4f) + 1f) * 0.5f)) * intensity
                drawCircle(color = gold.copy(alpha = twinkle * 0.42f), radius = 2.dp.toPx(), center = Offset(sx, sy))
            }
            // Gently pulsing 4-color fairy garland lights along upper border
            val lightCount = 10
            for (i in 0 until lightCount) {
                val lx = size.width * ((i + 0.5f) / lightCount)
                val ly = 5.dp.toPx() + sin(i * 0.9f) * 3.dp.toPx()
                val bulbColor = when (i % 4) {
                    0 -> gold
                    1 -> red
                    2 -> green
                    else -> sky
                }
                val glowAlpha = (0.20f + 0.32f * ((lightsPulse + (i % 2) * 0.3f) % 1f)) * intensity
                drawCircle(color = bulbColor.copy(alpha = glowAlpha), radius = 3.2.dp.toPx(), center = Offset(lx, ly))
            }
        }

        flakes.forEach { flake ->
            val cycle = (flake.yOffsetFraction + progress * flake.speedMultiplier) % 1f
            val y = -10.dp.toPx() + cycle * (size.height + 20.dp.toPx())
            val sway = sin(progress * TWO_PI * flake.swayCycles + flake.phaseRad) * flake.swayAmplitudeDp.dp.toPx()
            val x = (flake.xFraction * size.width + sway).coerceIn(0f, size.width)
            val tint = (if (flake.variantIndex == 0) gold else cream).copy(alpha = flake.baseAlpha * intensity)
            drawSnowflakeCrystal(
                center = Offset(x, y),
                radiusPx = flake.sizeDp.dp.toPx(),
                color = tint,
                drawArms = flake.variantIndex % 2 == 0
            )
        }
    }
}

@Composable
fun FireworksEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val confettiCount = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(24, density, isLowRam, minimalMode)
    }
    val confetti = remember(confettiCount) {
        buildSeasonalParticles(confettiCount, seed = 202, minSizeDp = 2.5f, maxSizeDp = 5.5f, minAlpha = 0.25f, maxAlpha = 0.55f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 11000, speed, "new_year_cycle")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val gold = Color(0xFFF6D365)
        val silver = Color(0xFFE2E8F0)
        val champagne = Color(0xFFFCE588)

        // Subtle celebratory firework bursts near top
        if (ambientEnabled && !minimalMode) {
            val bursts = listOf(Offset(size.width * 0.2f, size.height * 0.14f), Offset(size.width * 0.8f, size.height * 0.18f))
            bursts.forEachIndexed { idx, center ->
                val phase = (progress * 1.5f + idx * 0.45f) % 1f
                val burstAlpha = ((1f - phase) * 0.45f * intensity).coerceIn(0f, 0.5f)
                val radius = (10f + phase * 38f).dp.toPx()
                val rayCount = 10
                for (r in 0 until rayCount) {
                    val angle = (r.toFloat() / rayCount) * TWO_PI
                    val startR = radius * 0.35f
                    val pStart = Offset(center.x + cos(angle) * startR, center.y + sin(angle) * startR)
                    val pEnd = Offset(center.x + cos(angle) * radius, center.y + sin(angle) * radius)
                    val c = if (idx == 0) gold else silver
                    drawLine(color = c.copy(alpha = burstAlpha), start = pStart, end = pEnd, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }

        // Slow falling golden/silver confetti
        confetti.forEach { piece ->
            val cycle = (piece.yOffsetFraction + progress * piece.speedMultiplier) % 1f
            val y = cycle * size.height
            val x = (piece.xFraction * size.width + sin(progress * TWO_PI + piece.phaseRad) * piece.swayAmplitudeDp.dp.toPx()).coerceIn(0f, size.width)
            val tint = when (piece.variantIndex % 3) {
                0 -> gold
                1 -> silver
                else -> champagne
            }.copy(alpha = piece.baseAlpha * intensity)
            val sz = piece.sizeDp.dp.toPx()
            rotate(degrees = progress * 360f * piece.rotationSpeed, pivot = Offset(x, y)) {
                drawRect(color = tint, topLeft = Offset(x - sz * 0.5f, y - sz * 0.25f), size = Size(sz, sz * 0.5f))
            }
        }
    }
}

@Composable
fun PumpkinAnimation(
    isNightVariant: Boolean,
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val smokeCount = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(16, density, isLowRam, minimalMode)
    }
    val particles = remember(smokeCount) {
        buildSeasonalParticles(smokeCount, seed = 303, minSizeDp = 4f, maxSizeDp = 12f, minAlpha = 0.08f, maxAlpha = 0.24f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 16000, speed, "halloween_cycle")
    val breathPulse = rememberSeasonalPulse(animate, 2800, speed, 0.94f, 1.06f, "pumpkin_breath")
    val flickerPulse = rememberSeasonalPulse(animate, 1800, speed, 0.55f, 1.0f, "pumpkin_eye_glow")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val pumpkinOrange = Color(0xFFFF7518)
        val darkPurple = Color(0xFF9333EA)
        val poisonGreen = Color(0xFF39FF14)
        val mistColor = if (isNightVariant) Color(0xFF7E22CE) else Color(0xFF6B7280)

        // Moon & flying bats in upper zone
        if (ambientEnabled) {
            val moonCenter = Offset(size.width * 0.87f, size.height * 0.11f)
            val moonRadius = if (isNightVariant) 24.dp.toPx() else 18.dp.toPx()
            val moonColor = if (isNightVariant) Color(0xFFE9D5FF) else Color(0xFFFED7AA)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(moonColor.copy(alpha = 0.28f * intensity), Color.Transparent),
                    center = moonCenter,
                    radius = moonRadius * 2.2f
                ),
                radius = moonRadius * 2.2f,
                center = moonCenter
            )
            drawCircle(
                color = moonColor.copy(alpha = (if (isNightVariant) 0.28f else 0.20f) * intensity),
                radius = moonRadius,
                center = moonCenter
            )
            if (!isNightVariant) {
                drawCircle(
                    color = Color(0xFF07050A).copy(alpha = 0.92f),
                    radius = moonRadius * 0.85f,
                    center = Offset(moonCenter.x - moonRadius * 0.35f, moonCenter.y - moonRadius * 0.12f)
                )
            }
        }

        // Flying bats moving smoothly left to right across upper screen
        val batCount = if (minimalMode) 1 else if (isNightVariant) 4 else 3
        for (b in 0 until batCount) {
            val bx = (((progress * (1.1f + b * 0.2f) + b * 0.33f) % 1.2f) - 0.1f) * size.width
            val by = size.height * (0.09f + b * 0.055f) + sin(progress * TWO_PI * 2f + b) * 6.dp.toPx()
            val wingFlap = sin(progress * TWO_PI * 6f + b * 1.7f)
            drawBatSilhouette(
                center = Offset(bx, by),
                widthPx = (16f + (b % 2) * 5f).dp.toPx(),
                wingFlap = wingFlap,
                color = Color(0xFF020104).copy(alpha = (0.65f * intensity).coerceIn(0.25f, 0.85f))
            )
        }

        // Slowly rising / fading smoke & spooky mist particles
        particles.forEach { p ->
            val rise = (p.yOffsetFraction - progress * 0.65f * p.speedMultiplier).let { if (it < 0f) it + 1f else it }
            val py = rise * size.height
            val px = (p.xFraction * size.width + sin(progress * TWO_PI + p.phaseRad) * 14.dp.toPx()).coerceIn(0f, size.width)
            val fade = sin(rise * PI).toFloat().coerceIn(0f, 1f)
            val isSparkle = p.variantIndex == 0
            if (isSparkle) {
                val sparkColor = if (p.id % 2 == 0) poisonGreen else pumpkinOrange
                drawCircle(
                    color = sparkColor.copy(alpha = 0.35f * fade * intensity),
                    radius = 1.8.dp.toPx(),
                    center = Offset(px, py)
                )
            } else {
                drawCircle(
                    color = mistColor.copy(alpha = p.baseAlpha * fade * intensity),
                    radius = p.sizeDp.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // Breathing pumpkins with glowing eyes in lower corners (suppressed in minimal POS mode)
        if (ambientEnabled && !minimalMode) {
            val pSize = 18.dp.toPx()
            drawPumpkinMotif(
                center = Offset(size.width * 0.10f, size.height - 26.dp.toPx()),
                radiusPx = pSize,
                breathScale = breathPulse,
                eyeGlowAlpha = flickerPulse * 0.82f * intensity,
                pumpkinColor = pumpkinOrange.copy(alpha = 0.34f * intensity),
                ridgeColor = Color(0xFF431407).copy(alpha = 0.5f),
                glowColor = Color(0xFFFDE047),
                stemColor = darkPurple.copy(alpha = 0.45f)
            )
            if (isNightVariant) {
                drawPumpkinMotif(
                    center = Offset(size.width * 0.90f, size.height - 24.dp.toPx()),
                    radiusPx = pSize * 0.85f,
                    breathScale = 2f - breathPulse,
                    eyeGlowAlpha = flickerPulse * 0.88f * intensity,
                    pumpkinColor = pumpkinOrange.copy(alpha = 0.32f * intensity),
                    ridgeColor = Color(0xFF431407).copy(alpha = 0.5f),
                    glowColor = poisonGreen,
                    stemColor = darkPurple.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
fun FallingLeavesEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(20, density, isLowRam, minimalMode)
    }
    val leaves = remember(count) {
        buildSeasonalParticles(count, seed = 404, minSizeDp = 7f, maxSizeDp = 13f, minAlpha = 0.25f, maxAlpha = 0.52f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 15000, speed, "autumn_leaves")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val colors = listOf(Color(0xFFEA7B2D), Color(0xFFEAB308), Color(0xFFC2410C), Color(0xFFD97706), Color(0xFF9A3412))

        leaves.forEach { leaf ->
            val fall = (leaf.yOffsetFraction + progress * leaf.speedMultiplier) % 1f
            val y = fall * size.height
            val horizontalDrift = ((leaf.xFraction + progress * 0.22f) % 1f) * size.width
            val sway = sin(progress * TWO_PI * leaf.swayCycles + leaf.phaseRad) * 14.dp.toPx()
            val x = (horizontalDrift + sway).coerceIn(0f, size.width)
            val bottomFade = ((1f - fall) * 3.5f).coerceIn(0f, 1f)
            val color = colors[leaf.variantIndex % colors.size].copy(alpha = leaf.baseAlpha * bottomFade * intensity)
            val rotation = progress * 180f * leaf.rotationSpeed + leaf.id * 35f
            if (leaf.variantIndex % 2 == 0) {
                drawMapleLeaf(
                    center = Offset(x, y),
                    sizePx = leaf.sizeDp.dp.toPx(),
                    rotationDeg = rotation,
                    color = color
                )
            } else {
                drawOakLeaf(
                    center = Offset(x, y),
                    sizePx = leaf.sizeDp.dp.toPx(),
                    rotationDeg = rotation,
                    color = color
                )
            }
        }

        if (ambientEnabled && !minimalMode) {
            for (i in 0..4) {
                val gx = size.width * (0.15f + i * 0.18f)
                val gy = size.height * (0.62f + (i % 2) * 0.24f)
                drawCircle(color = Color(0xFFEAB308).copy(alpha = 0.14f * intensity), radius = 3.dp.toPx(), center = Offset(gx, gy))
            }
        }
    }
}

@Composable
fun FlowerPetalsEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(20, density, isLowRam, minimalMode)
    }
    val petals = remember(count) {
        buildSeasonalParticles(count, seed = 505, minSizeDp = 4f, maxSizeDp = 8f, minAlpha = 0.24f, maxAlpha = 0.48f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 14000, speed, "spring_petals")
    val bloomScale = rememberSeasonalPulse(animate, 3400, speed, 0.88f, 1.08f, "spring_bloom")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val petalPalette = listOf(Color(0xFFF472B6), Color(0xFFF9A8D4), Color(0xFFC084FC), Color(0xFFFDE047))
        val mintGreen = Color(0xFF4ADE80)

        petals.forEach { petal ->
            val fall = (petal.yOffsetFraction + progress * petal.speedMultiplier) % 1f
            val y = fall * size.height
            val x = (petal.xFraction * size.width + sin(progress * TWO_PI + petal.phaseRad) * 16.dp.toPx()).coerceIn(0f, size.width)
            val c = petalPalette[petal.variantIndex % petalPalette.size].copy(alpha = petal.baseAlpha * intensity)
            rotate(degrees = progress * 240f * petal.rotationSpeed, pivot = Offset(x, y)) {
                drawOval(color = c, topLeft = Offset(x - petal.sizeDp.dp.toPx() * 0.5f, y - petal.sizeDp.dp.toPx() * 0.3f), size = Size(petal.sizeDp.dp.toPx(), petal.sizeDp.dp.toPx() * 0.62f))
            }
        }

        if (ambientEnabled && !minimalMode) {
            // Two fluttering pastel butterflies
            for (b in 0..1) {
                val bx = ((progress * 0.7f + b * 0.5f) % 1f) * size.width
                val by = size.height * (0.18f + b * 0.58f) + sin(progress * TWO_PI * 3f + b) * 14.dp.toPx()
                val flap = (sin(progress * TWO_PI * 8f + b) + 1f) * 0.5f
                drawButterfly(Offset(bx, by), 14.dp.toPx(), flap, Color(0xFFEC4899).copy(alpha = 0.32f * intensity))
            }
            // Blooming corner flower
            drawFlowerBlossom(
                center = Offset(size.width * 0.91f, size.height - 24.dp.toPx()),
                radiusPx = 15.dp.toPx() * bloomScale,
                petalCount = 5,
                rotationDeg = progress * 25f,
                petalColor = Color(0xFFF472B6).copy(alpha = 0.28f * intensity),
                centerColor = Color(0xFFFACC15).copy(alpha = 0.42f * intensity)
            )
            drawOval(
                color = mintGreen.copy(alpha = 0.22f * intensity),
                topLeft = Offset(size.width * 0.84f, size.height - 22.dp.toPx()),
                size = Size(12.dp.toPx(), 6.dp.toPx())
            )
        }
    }
}

@Composable
fun SummerSunSkyEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val progress = rememberSeasonalCycleProgress(animate, 20000, speed, "summer_cycle")
    val sunPulse = rememberSeasonalPulse(animate, 3600, speed, 0.92f, 1.08f, "summer_sun")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val sunColor = Color(0xFFFACC15)
        val orangeColor = Color(0xFFFB923C)
        val cloudWhite = Color.White
        val seaTurquoise = Color(0xFF06B6D4)

        if (ambientEnabled) {
            val sunCenter = Offset(size.width * 0.88f, size.height * 0.11f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(sunColor.copy(alpha = 0.34f * intensity), orangeColor.copy(alpha = 0.12f * intensity), Color.Transparent),
                    center = sunCenter,
                    radius = 58.dp.toPx() * sunPulse
                ),
                radius = 58.dp.toPx() * sunPulse,
                center = sunCenter
            )
            drawCircle(color = sunColor.copy(alpha = 0.28f * intensity), radius = 16.dp.toPx() * sunPulse, center = sunCenter)
        }

        // Drifting clouds
        val cloudCount = if (minimalMode) 1 else (2 + (density * 2).toInt())
        for (c in 0 until cloudCount) {
            val cx = (((progress * (0.45f + c * 0.15f) + c * 0.35f) % 1.25f) - 0.15f) * size.width
            val cy = size.height * (0.09f + c * 0.065f)
            val cloudAlpha = 0.26f * intensity
            drawCircle(color = cloudWhite.copy(alpha = cloudAlpha), radius = 13.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = cloudWhite.copy(alpha = cloudAlpha), radius = 10.dp.toPx(), center = Offset(cx - 11.dp.toPx(), cy + 2.dp.toPx()))
            drawCircle(color = cloudWhite.copy(alpha = cloudAlpha), radius = 11.dp.toPx(), center = Offset(cx + 12.dp.toPx(), cy + 2.dp.toPx()))
        }

        // Subtle turquoise beach wave at bottom when not minimal
        if (ambientEnabled && !minimalMode) {
            val wavePath = Path().apply {
                val baseY = size.height - 14.dp.toPx()
                moveTo(0f, size.height)
                lineTo(0f, baseY)
                val segments = 8
                for (i in 0..segments) {
                    val wx = (i.toFloat() / segments) * size.width
                    val wy = baseY + sin(i * 1.1f + progress * TWO_PI) * 5.dp.toPx()
                    lineTo(wx, wy)
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(wavePath, color = seaTurquoise.copy(alpha = 0.16f * intensity))
        }
    }
}

@Composable
fun FloatingHeartsEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(16, density, isLowRam, minimalMode)
    }
    val hearts = remember(count) {
        buildSeasonalParticles(count, seed = 606, minSizeDp = 7f, maxSizeDp = 13f, minAlpha = 0.16f, maxAlpha = 0.38f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 15000, speed, "valentine_hearts")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val colors = listOf(Color(0xFFFF5C8D), Color(0xFFFDA4AF), Color(0xFFE11D48), Color(0xFFFDE68A))
        hearts.forEach { item ->
            val rise = (item.yOffsetFraction - progress * item.speedMultiplier).let { if (it < 0f) it + 1f else it }
            val y = rise * size.height
            val x = (item.xFraction * size.width + sin(progress * TWO_PI + item.phaseRad) * 12.dp.toPx()).coerceIn(0f, size.width)
            val fade = sin(rise * PI).toFloat().coerceIn(0f, 1f)
            val c = colors[item.variantIndex % colors.size].copy(alpha = item.baseAlpha * fade * intensity)
            if (item.variantIndex == 3 && ambientEnabled) {
                drawCircle(color = c, radius = 2.dp.toPx(), center = Offset(x, y))
            } else {
                drawHeartShape(Offset(x, y), item.sizeDp.dp.toPx(), sin(progress * TWO_PI + item.phaseRad) * 14f, c)
            }
        }
    }
}

@Composable
fun OceanWavesEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(20, density, isLowRam, minimalMode)
    }
    val bubbles = remember(count) {
        buildSeasonalParticles(count, seed = 707, minSizeDp = 2.2f, maxSizeDp = 6.2f, minAlpha = 0.18f, maxAlpha = 0.42f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 15000, speed, "ocean_cycle")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val cyan = Color(0xFF58C4FF)
        val foam = Color(0xFFE0F2FE)

        if (ambientEnabled && !minimalMode) {
            val fishX = ((progress * 0.8f) % 1.2f - 0.1f) * size.width
            val fishY = size.height * 0.78f + sin(progress * TWO_PI) * 8.dp.toPx()
            drawFishSilhouette(Offset(fishX, fishY), 16.dp.toPx(), true, cyan.copy(alpha = 0.22f * intensity))

            val wave = Path().apply {
                val baseY = size.height - 16.dp.toPx()
                moveTo(0f, size.height)
                lineTo(0f, baseY)
                for (i in 0..10) {
                    val x = (i / 10f) * size.width
                    val y = baseY + sin(i * 0.9f + progress * TWO_PI) * 5.dp.toPx()
                    lineTo(x, y)
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(wave, color = cyan.copy(alpha = 0.14f * intensity))
        }

        bubbles.forEach { b ->
            val rise = (b.yOffsetFraction - progress * b.speedMultiplier).let { if (it < 0f) it + 1f else it }
            val y = rise * size.height
            val x = (b.xFraction * size.width + sin(progress * TWO_PI * 2f + b.phaseRad) * 8.dp.toPx()).coerceIn(0f, size.width)
            drawCircle(
                color = foam.copy(alpha = b.baseAlpha * intensity),
                radius = b.sizeDp.dp.toPx(),
                center = Offset(x, y),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

@Composable
fun LavenderBreezeEffect(
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(16, density, isLowRam, minimalMode)
    }
    val particles = remember(count) {
        buildSeasonalParticles(count, seed = 808, minSizeDp = 2f, maxSizeDp = 5f, minAlpha = 0.18f, maxAlpha = 0.4f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 16000, speed, "lavender_cycle")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val lilac = Color(0xFFA78BFA)
        val stem = Color(0xFF4ADE80)

        if (ambientEnabled && !minimalMode) {
            val sway = sin(progress * TWO_PI) * 7.dp.toPx()
            drawLavenderSprig(Offset(size.width * 0.06f, size.height), 48.dp.toPx(), sway, stem.copy(alpha = 0.28f * intensity), lilac.copy(alpha = 0.38f * intensity))
            drawLavenderSprig(Offset(size.width * 0.94f, size.height), 42.dp.toPx(), -sway, stem.copy(alpha = 0.28f * intensity), lilac.copy(alpha = 0.38f * intensity))
        }

        particles.forEach { p ->
            val drift = (p.yOffsetFraction + progress * 0.6f * p.speedMultiplier) % 1f
            val y = drift * size.height
            val x = (p.xFraction * size.width + sin(progress * TWO_PI + p.phaseRad) * 10.dp.toPx()).coerceIn(0f, size.width)
            drawCircle(color = lilac.copy(alpha = p.baseAlpha * intensity), radius = p.sizeDp.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun LuxuryAndMidnightEffects(
    isGoldLuxury: Boolean,
    animate: Boolean,
    intensity: Float = 0.75f,
    density: Float = 0.7f,
    speed: Float = 1.0f,
    ambientEnabled: Boolean = true,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLowRam = rememberIsLowRamDevice()
    val count = remember(density, isLowRam, minimalMode) {
        effectiveParticleCount(14, density, isLowRam, minimalMode)
    }
    val stars = remember(count) {
        buildSeasonalParticles(count, seed = 909, minSizeDp = 1.4f, maxSizeDp = 2.8f, minAlpha = 0.22f, maxAlpha = 0.52f)
    }
    val progress = rememberSeasonalCycleProgress(animate, 14000, speed, "luxury_midnight")

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val primaryTint = if (isGoldLuxury) Color(0xFFE5B84B) else Color(0xFF93C5FD)
        val secondaryTint = if (isGoldLuxury) Color(0xFFF3E5AB) else Color(0xFFC4B5FD)

        if (ambientEnabled && !minimalMode && isGoldLuxury) {
            // Crisp Art Deco geometric corner lines
            val cornerLen = 28.dp.toPx()
            val inset = 10.dp.toPx()
            val lineColor = primaryTint.copy(alpha = 0.26f * intensity)
            drawLine(lineColor, Offset(inset, inset), Offset(inset + cornerLen, inset), strokeWidth = 1.4.dp.toPx())
            drawLine(lineColor, Offset(inset, inset), Offset(inset, inset + cornerLen), strokeWidth = 1.4.dp.toPx())
            drawLine(lineColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - cornerLen, size.height - inset), strokeWidth = 1.4.dp.toPx())
            drawLine(lineColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - cornerLen), strokeWidth = 1.4.dp.toPx())
        }

        stars.forEach { star ->
            val twinkle = 0.35f + 0.65f * ((sin(progress * TWO_PI * 2f + star.phaseRad) + 1f) * 0.5f)
            val tint = if (star.variantIndex % 2 == 0) primaryTint else secondaryTint
            drawCircle(
                color = tint.copy(alpha = star.baseAlpha * twinkle * intensity),
                radius = star.sizeDp.dp.toPx(),
                center = Offset(star.xFraction * size.width, star.yOffsetFraction * size.height)
            )
        }
    }
}

package com.example.ui.components.seasonal

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.PresetThemeId
import kotlin.math.roundToInt

/**
 * Immutable seed describing a single particle in a seasonal Canvas layer.
 * Stored in `remember` so zero allocations occur during draw frames.
 */
data class SeasonalParticle(
    val id: Int,
    val xFraction: Float,
    val yOffsetFraction: Float,
    val sizeDp: Float,
    val speedMultiplier: Float,
    val swayAmplitudeDp: Float,
    val swayCycles: Float,
    val phaseRad: Float,
    val baseAlpha: Float,
    val rotationSpeed: Float,
    val variantIndex: Int
)

fun buildSeasonalParticles(
    count: Int,
    seed: Int,
    minSizeDp: Float = 2.5f,
    maxSizeDp: Float = 7.5f,
    minAlpha: Float = 0.28f,
    maxAlpha: Float = 0.65f,
    minSwayDp: Float = 6f,
    maxSwayDp: Float = 18f
): List<SeasonalParticle> {
    if (count <= 0) return emptyList()
    // Deterministic Halton/golden-ratio style distribution prevents clumping and avoids Random allocations
    val phi = 0.61803398875f
    val psi = 0.75487766625f
    return List(count) { i ->
        val f1 = ((i * phi + seed * 0.137f) % 1f).let { if (it < 0f) it + 1f else it }
        val f2 = ((i * psi + seed * 0.293f) % 1f).let { if (it < 0f) it + 1f else it }
        val f3 = (((i + 1) * 0.41421356f + seed * 0.071f) % 1f).let { if (it < 0f) it + 1f else it }
        SeasonalParticle(
            id = i,
            xFraction = 0.04f + f1 * 0.92f,
            yOffsetFraction = f2,
            sizeDp = minSizeDp + (maxSizeDp - minSizeDp) * f3,
            speedMultiplier = if (i % 4 == 0) 1.35f else if (i % 3 == 0) 0.8f else 1.0f,
            swayAmplitudeDp = minSwayDp + (maxSwayDp - minSwayDp) * f2,
            swayCycles = if (i % 2 == 0) 1f else 2f,
            phaseRad = f1 * 6.2831855f,
            baseAlpha = minAlpha + (maxAlpha - minAlpha) * ((f2 + f3) * 0.5f),
            rotationSpeed = if (i % 2 == 0) 1f else -1f,
            variantIndex = i % 5
        )
    }
}

fun effectiveParticleCount(
    baseCount: Int,
    density: Float,
    isLowRam: Boolean,
    minimalMode: Boolean
): Int {
    val clampedDensity = density.coerceIn(0.2f, 1.0f)
    val hardwareFactor = if (isLowRam) 0.42f else 1.0f
    val posFactor = if (minimalMode) 0.24f else 1.0f
    val computed = (baseCount * clampedDensity * hardwareFactor * posFactor).roundToInt()
    val minFloor = if (minimalMode) 3 else 5
    return computed.coerceAtLeast(minFloor)
}

fun PresetThemeId.supportsSeasonalExperience(): Boolean = when (this) {
    PresetThemeId.HALLOWEEN,
    PresetThemeId.HALLOWEEN_NIGHT,
    PresetThemeId.CHRISTMAS,
    PresetThemeId.NEW_YEAR,
    PresetThemeId.AUTUMN,
    PresetThemeId.SPRING,
    PresetThemeId.SUMMER,
    PresetThemeId.VALENTINE,
    PresetThemeId.GOLD_LUXURY,
    PresetThemeId.MIDNIGHT_BLACK,
    PresetThemeId.OCEAN_BLUE,
    PresetThemeId.OCEAN,
    PresetThemeId.LAVENDER -> true
    else -> false
}

@Composable
fun rememberIsLowRamDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.isLowRamDevice == true
        }.getOrDefault(false)
    }
}

@Composable
fun rememberIsLifecycleActive(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isActive by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isActive = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isActive
}

@Composable
fun rememberSeasonalCycleProgress(
    enabled: Boolean,
    cycleDurationMs: Int,
    speedMultiplier: Float = 1.0f,
    label: String = "seasonalCycle"
): Float {
    val isLifecycleActive = rememberIsLifecycleActive()
    if (!enabled || !isLifecycleActive) {
        return 0.25f
    }
    val effectiveDuration = (cycleDurationMs / speedMultiplier.coerceIn(0.5f, 1.6f))
        .roundToInt()
        .coerceIn(1800, 45000)

    val transition = rememberInfiniteTransition(label = label)
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = effectiveDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "${label}_value"
    )
    return progress
}

@Composable
fun rememberSeasonalPulse(
    enabled: Boolean,
    durationMs: Int,
    speedMultiplier: Float = 1.0f,
    minValue: Float = 0.85f,
    maxValue: Float = 1.0f,
    label: String = "seasonalPulse"
): Float {
    val isLifecycleActive = rememberIsLifecycleActive()
    if (!enabled || !isLifecycleActive) {
        return (minValue + maxValue) * 0.5f
    }
    val effectiveDuration = (durationMs / speedMultiplier.coerceIn(0.5f, 1.6f))
        .roundToInt()
        .coerceIn(700, 14000)

    val transition = rememberInfiniteTransition(label = label)
    val pulse by transition.animateFloat(
        initialValue = minValue,
        targetValue = maxValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = effectiveDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${label}_pulse"
    )
    return pulse
}

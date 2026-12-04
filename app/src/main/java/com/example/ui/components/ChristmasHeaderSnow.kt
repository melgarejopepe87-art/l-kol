package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class HeaderSnowflake(
    val xFraction: Float,
    val yOffsetFraction: Float,
    val radiusDp: Float,
    val speedMultiplier: Float,
    val swayAmplitudeDp: Float,
    val swayCycles: Float,
    val phaseRad: Float,
    val alpha: Float,
    val isGold: Boolean,
    val drawStarArms: Boolean
)

/**
 * Decorative falling snowflake particle overlay scoped strictly to TopAppBar when
 * the "Navidad" (CHRISTMAS) theme is active. Non-interactive and bounded cleanly.
 */
@Composable
fun ChristmasHeaderSnowOverlay(
    reduceAnimations: Boolean,
    modifier: Modifier = Modifier
) {
    val flakes = remember {
        listOf(
            HeaderSnowflake(0.06f, 0.12f, 2.2f, 1.0f, 5f, 1f, 0.4f, 0.42f, isGold = false, drawStarArms = true),
            HeaderSnowflake(0.14f, 0.65f, 1.7f, 1.0f, 4f, 2f, 1.8f, 0.36f, isGold = true, drawStarArms = false),
            HeaderSnowflake(0.23f, 0.35f, 2.5f, 2.0f, 6f, 1f, 2.5f, 0.48f, isGold = false, drawStarArms = true),
            HeaderSnowflake(0.32f, 0.82f, 1.6f, 1.0f, 3.5f, 2f, 0.9f, 0.38f, isGold = false, drawStarArms = false),
            HeaderSnowflake(0.41f, 0.20f, 2.1f, 1.0f, 5f, 1f, 3.7f, 0.46f, isGold = true, drawStarArms = true),
            HeaderSnowflake(0.50f, 0.55f, 1.8f, 2.0f, 4.5f, 1f, 5.1f, 0.37f, isGold = false, drawStarArms = false),
            HeaderSnowflake(0.60f, 0.08f, 2.4f, 1.0f, 5.5f, 2f, 1.2f, 0.45f, isGold = false, drawStarArms = true),
            HeaderSnowflake(0.69f, 0.72f, 1.9f, 1.0f, 4f, 1f, 4.2f, 0.42f, isGold = true, drawStarArms = false),
            HeaderSnowflake(0.78f, 0.44f, 2.3f, 2.0f, 6f, 1f, 2.1f, 0.49f, isGold = false, drawStarArms = true),
            HeaderSnowflake(0.87f, 0.25f, 1.6f, 1.0f, 3.5f, 2f, 5.6f, 0.36f, isGold = true, drawStarArms = false),
            HeaderSnowflake(0.94f, 0.78f, 2.2f, 1.0f, 4.5f, 1f, 3.1f, 0.44f, isGold = false, drawStarArms = true),
            HeaderSnowflake(0.46f, 0.90f, 1.5f, 1.0f, 3f, 1f, 0.2f, 0.35f, isGold = false, drawStarArms = false)
        )
    }

    val progress = if (reduceAnimations) {
        0.25f
    } else {
        val transition = rememberInfiniteTransition(label = "christmas_header_snow")
        val animatedProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "snow_cycle"
        )
        animatedProgress
    }

    val creamColor = Color(0xFFF7F5EF)
    val goldColor = Color(0xFFF5C451)

    Canvas(
        modifier = modifier
            .clipToBounds()
            .testTag("christmas_header_snow_canvas")
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val twoPi = (2.0 * PI).toFloat()
        val marginPx = 6.dp.toPx()
        val travelHeight = size.height + marginPx * 2f

        flakes.forEach { flake ->
            val cyclePos = (flake.yOffsetFraction + progress * flake.speedMultiplier) % 1f
            val y = -marginPx + cyclePos * travelHeight
            val swayPx = sin(progress * twoPi * flake.swayCycles + flake.phaseRad) *
                flake.swayAmplitudeDp.dp.toPx()
            val x = (flake.xFraction * size.width + swayPx).coerceIn(0f, size.width)
            val tint = (if (flake.isGold) goldColor else creamColor).copy(alpha = flake.alpha)
            val radiusPx = flake.radiusDp.dp.toPx()

            drawCircle(
                color = tint,
                radius = radiusPx,
                center = Offset(x, y)
            )

            if (flake.drawStarArms) {
                val armLen = radiusPx * 2.0f
                val stroke = (radiusPx * 0.45f).coerceAtLeast(1f)
                for (i in 0 until 3) {
                    val angle = i * (PI / 3.0)
                    val dx = (cos(angle) * armLen).toFloat()
                    val dy = (sin(angle) * armLen).toFloat()
                    drawLine(
                        color = tint.copy(alpha = flake.alpha * 0.78f),
                        start = Offset(x - dx, y - dy),
                        end = Offset(x + dx, y + dy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

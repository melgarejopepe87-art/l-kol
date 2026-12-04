package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ButtonVisualStyle
import com.example.model.CardVisualStyle
import com.example.model.PresetThemeId
import com.example.ui.components.seasonal.HalloweenMoonEasterEggOverlay
import com.example.ui.components.seasonal.SeasonalBackground
import com.example.ui.components.seasonal.SeasonalForegroundParticlesOverlay
import com.example.ui.theme.LocalNandeAppearance
import com.example.ui.theme.LocalPosPerformanceMode
import com.example.viewmodel.ChartBucket
import kotlin.math.max

fun Modifier.nandePressScale(enabled: Boolean = true): Modifier = composed {
    val appearance = LocalNandeAppearance.current
    if (!enabled || appearance.reduceAnimations) {
        this
    } else {
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.96f else 1f,
            animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
            label = "pressScale"
        )
        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    }
                )
            }
    }
}

@Composable
fun NandeGradientBackground(
    modifier: Modifier = Modifier,
    minimalEffects: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isMinimal = minimalEffects || LocalPosPerformanceMode.current
    Box(modifier = modifier.fillMaxSize()) {
        SeasonalBackground(
            minimalMode = isMinimal,
            includeParticles = false,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            content = content
        )
        SeasonalForegroundParticlesOverlay(
            minimalMode = isMinimal,
            modifier = Modifier.matchParentSize()
        )
        HalloweenMoonEasterEggOverlay(
            minimalMode = isMinimal
        )
    }
}

@Composable
fun NandeCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val appearance = LocalNandeAppearance.current
    val resolvedBg = containerColor ?: when (appearance.cardStyle) {
        CardVisualStyle.GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
        CardVisualStyle.OUTLINED -> MaterialTheme.colorScheme.surface
        CardVisualStyle.ELEVATED -> MaterialTheme.colorScheme.surface
    }
    val isMetallicHighlight = appearance.areSeasonalEffectsEnabledForTheme &&
        (appearance.activePresetId == PresetThemeId.GOLD_LUXURY || appearance.activePresetId == PresetThemeId.NEW_YEAR)
    val resolvedBorder = borderColor ?: appearance.borderColor.copy(
        alpha = when {
            isMetallicHighlight -> 0.80f
            appearance.cardStyle == CardVisualStyle.OUTLINED -> 0.85f
            appearance.cardStyle == CardVisualStyle.GLASS -> 0.45f
            else -> 0.55f
        }
    )
    val resolvedElevation = when (appearance.cardStyle) {
        CardVisualStyle.ELEVATED -> appearance.cardElevation
        CardVisualStyle.OUTLINED -> 0.dp
        CardVisualStyle.GLASS -> (appearance.cardElevation * 0.5f)
    }
    val borderStroke = if (appearance.cardBorderWidth > 0.dp) {
        if (isMetallicHighlight && borderColor == null) {
            BorderStroke(
                width = appearance.cardBorderWidth,
                brush = Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    )
                )
            )
        } else {
            BorderStroke(appearance.cardBorderWidth, resolvedBorder)
        }
    } else null

    val shape = RoundedCornerShape(appearance.cardCornerRadius)

    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = resolvedBg),
            border = borderStroke,
            elevation = CardDefaults.cardElevation(defaultElevation = resolvedElevation),
            modifier = modifier.nandePressScale()
        ) {
            Column(content = content)
        }
    } else {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = resolvedBg),
            border = borderStroke,
            elevation = CardDefaults.cardElevation(defaultElevation = resolvedElevation),
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun NandeStyledButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val appearance = LocalNandeAppearance.current
    val resolvedBg = containerColor ?: appearance.buttonColor
    val resolvedFg = contentColor ?: appearance.onButtonColor
    val shape = when (appearance.buttonStyle) {
        ButtonVisualStyle.ROUNDED -> RoundedCornerShape(50)
        ButtonVisualStyle.MINIMAL -> RoundedCornerShape(10.dp)
        ButtonVisualStyle.OUTLINED -> RoundedCornerShape(14.dp)
        ButtonVisualStyle.SOLID -> RoundedCornerShape(14.dp)
    }

    when (appearance.buttonStyle) {
        ButtonVisualStyle.OUTLINED -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                border = BorderStroke(1.5.dp, resolvedBg),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = resolvedBg),
                contentPadding = contentPadding,
                modifier = modifier.nandePressScale(enabled),
                content = content
            )
        }
        ButtonVisualStyle.MINIMAL -> {
            TextButton(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = resolvedBg.copy(alpha = 0.14f),
                    contentColor = resolvedBg
                ),
                contentPadding = contentPadding,
                modifier = modifier.nandePressScale(enabled),
                content = content
            )
        }
        ButtonVisualStyle.SOLID, ButtonVisualStyle.ROUNDED -> {
            val isGoldenHighlight = appearance.areSeasonalEffectsEnabledForTheme &&
                (appearance.activePresetId == PresetThemeId.GOLD_LUXURY || appearance.activePresetId == PresetThemeId.NEW_YEAR)
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                border = if (isGoldenHighlight && enabled) {
                    BorderStroke(1.dp, Color(0xFFFCE588).copy(alpha = 0.7f))
                } else null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = resolvedBg,
                    contentColor = resolvedFg
                ),
                contentPadding = contentPadding,
                modifier = modifier.nandePressScale(enabled),
                content = content
            )
        }
    }
}

@Composable
fun NandeKpiTile(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val appearance = LocalNandeAppearance.current
    val innerPad = appearance.scaledDp(14.dp)
    val iconSize = appearance.iconDp(16.dp)
    NandeCard(
        modifier = modifier,
        borderColor = accentColor.copy(alpha = 0.28f),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(innerPad)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(iconSize)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NandeRevenueProfitBarChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier
) {
    val revenueColor = MaterialTheme.colorScheme.primary
    val profitColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            LegendDot(color = revenueColor, label = "Ingresos")
            LegendDot(color = profitColor, label = "Ganancia neta")
        }

        val maxValue = max(
            1.0,
            buckets.maxOfOrNull { max(it.revenue, max(it.profit, 0.0)) } ?: 1.0
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val w = size.width
            val h = size.height
            val baselineY = h - 8.dp.toPx()
            val chartHeight = baselineY - 8.dp.toPx()

            for (i in 0..2) {
                val y = baselineY - (chartHeight * (i / 2f))
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (buckets.isEmpty()) return@Canvas

            val groupWidth = w / buckets.size.toFloat()
            val barWidth = (groupWidth * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
            val gap = 3.dp.toPx()

            buckets.forEachIndexed { idx, bucket ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val revHeight = ((bucket.revenue / maxValue).toFloat().coerceIn(0f, 1f)) * chartHeight
                val profHeight = ((bucket.profit.coerceAtLeast(0.0) / maxValue).toFloat().coerceIn(0f, 1f)) * chartHeight

                if (revHeight > 0f) {
                    drawRoundRect(
                        color = revenueColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, baselineY - revHeight),
                        size = Size(barWidth, revHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                } else {
                    drawRoundRect(
                        color = revenueColor.copy(alpha = 0.22f),
                        topLeft = Offset(centerX - barWidth - gap / 2f, baselineY - 4.dp.toPx()),
                        size = Size(barWidth, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }

                if (profHeight > 0f) {
                    drawRoundRect(
                        color = profitColor,
                        topLeft = Offset(centerX + gap / 2f, baselineY - profHeight),
                        size = Size(barWidth, profHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                } else {
                    drawRoundRect(
                        color = profitColor.copy(alpha = 0.22f),
                        topLeft = Offset(centerX + gap / 2f, baselineY - 4.dp.toPx()),
                        size = Size(barWidth, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }

        if (buckets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                buckets.forEach { bucket ->
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

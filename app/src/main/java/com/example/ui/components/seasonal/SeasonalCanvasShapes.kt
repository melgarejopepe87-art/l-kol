package com.example.ui.components.seasonal

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawBatSilhouette(
    center: Offset,
    widthPx: Float,
    wingFlap: Float,
    color: Color
) {
    val halfW = widthPx * 0.5f
    val wingTipY = center.y - halfW * 0.42f * wingFlap
    val path = Path().apply {
        moveTo(center.x, center.y + halfW * 0.18f)
        quadraticTo(center.x - halfW * 0.25f, center.y - halfW * 0.22f, center.x - halfW * 0.55f, center.y - halfW * 0.1f)
        quadraticTo(center.x - halfW * 0.78f, wingTipY - halfW * 0.35f, center.x - halfW, wingTipY)
        quadraticTo(center.x - halfW * 0.65f, center.y + halfW * 0.24f, center.x - halfW * 0.22f, center.y + halfW * 0.12f)
        lineTo(center.x, center.y + halfW * 0.26f)
        lineTo(center.x + halfW * 0.22f, center.y + halfW * 0.12f)
        quadraticTo(center.x + halfW * 0.65f, center.y + halfW * 0.24f, center.x + halfW, wingTipY)
        quadraticTo(center.x + halfW * 0.78f, wingTipY - halfW * 0.35f, center.x + halfW * 0.55f, center.y - halfW * 0.1f)
        quadraticTo(center.x + halfW * 0.25f, center.y - halfW * 0.22f, center.x, center.y + halfW * 0.18f)
        close()
    }
    drawPath(path = path, color = color)
    // Ears + body center
    drawCircle(color = color, radius = halfW * 0.16f, center = center)
}

fun DrawScope.drawPumpkinMotif(
    center: Offset,
    radiusPx: Float,
    breathScale: Float,
    eyeGlowAlpha: Float,
    pumpkinColor: Color,
    ridgeColor: Color,
    glowColor: Color,
    stemColor: Color
) {
    val rx = radiusPx * breathScale
    val ry = radiusPx * 0.84f * breathScale

    // Subtle stem
    val stemPath = Path().apply {
        moveTo(center.x - rx * 0.14f, center.y - ry * 0.82f)
        quadraticTo(center.x, center.y - ry * 1.24f, center.x + rx * 0.20f, center.y - ry * 1.18f)
        lineTo(center.x + rx * 0.12f, center.y - ry * 0.78f)
        close()
    }
    drawPath(stemPath, color = stemColor)

    // Side & center ribs for realistic silhouette
    drawOval(
        color = pumpkinColor.copy(alpha = pumpkinColor.alpha * 0.85f),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = ridgeColor,
        topLeft = Offset(center.x - rx * 0.58f, center.y - ry * 1.02f),
        size = Size(rx * 1.16f, ry * 2.04f),
        style = Stroke(width = (radiusPx * 0.08f).coerceAtLeast(1f))
    )

    // Glowing triangular eyes
    val eyeGlow = glowColor.copy(alpha = eyeGlowAlpha.coerceIn(0f, 1f))
    val leftEye = Path().apply {
        moveTo(center.x - rx * 0.44f, center.y - ry * 0.04f)
        lineTo(center.x - rx * 0.24f, center.y - ry * 0.34f)
        lineTo(center.x - rx * 0.12f, center.y - ry * 0.02f)
        close()
    }
    val rightEye = Path().apply {
        moveTo(center.x + rx * 0.12f, center.y - ry * 0.02f)
        lineTo(center.x + rx * 0.24f, center.y - ry * 0.34f)
        lineTo(center.x + rx * 0.44f, center.y - ry * 0.04f)
        close()
    }
    drawPath(leftEye, color = eyeGlow)
    drawPath(rightEye, color = eyeGlow)

    // Carved mouth glow
    val mouth = Path().apply {
        moveTo(center.x - rx * 0.44f, center.y + ry * 0.22f)
        quadraticTo(center.x, center.y + ry * 0.58f, center.x + rx * 0.44f, center.y + ry * 0.22f)
        quadraticTo(center.x, center.y + ry * 0.38f, center.x - rx * 0.44f, center.y + ry * 0.22f)
        close()
    }
    drawPath(mouth, color = eyeGlow.copy(alpha = (eyeGlowAlpha * 0.85f).coerceIn(0f, 1f)))
}

fun DrawScope.drawCobwebCorner(
    corner: Offset,
    radiusPx: Float,
    fromLeft: Boolean,
    fromTop: Boolean,
    color: Color
) {
    val xDir = if (fromLeft) 1f else -1f
    val yDir = if (fromTop) 1f else -1f
    val spokes = 5
    for (i in 0..spokes) {
        val angle = (i.toFloat() / spokes) * (PI / 2.0)
        val endX = corner.x + xDir * (cos(angle) * radiusPx).toFloat()
        val endY = corner.y + yDir * (sin(angle) * radiusPx).toFloat()
        drawLine(
            color = color,
            start = corner,
            end = Offset(endX, endY),
            strokeWidth = 1f
        )
    }
    val rings = 3
    for (r in 1..rings) {
        val ringRadius = radiusPx * (r / (rings + 0.3f))
        for (i in 0 until spokes) {
            val a1 = (i.toFloat() / spokes) * (PI / 2.0)
            val a2 = ((i + 1).toFloat() / spokes) * (PI / 2.0)
            val p1 = Offset(corner.x + xDir * (cos(a1) * ringRadius).toFloat(), corner.y + yDir * (sin(a1) * ringRadius).toFloat())
            val p2 = Offset(corner.x + xDir * (cos(a2) * ringRadius).toFloat(), corner.y + yDir * (sin(a2) * ringRadius).toFloat())
            drawLine(color = color.copy(alpha = color.alpha * 0.78f), start = p1, end = p2, strokeWidth = 0.9f)
        }
    }
}

fun DrawScope.drawSnowflakeCrystal(
    center: Offset,
    radiusPx: Float,
    color: Color,
    drawArms: Boolean
) {
    drawCircle(color = color, radius = radiusPx, center = center)
    if (drawArms) {
        val armLen = radiusPx * 2.1f
        val stroke = (radiusPx * 0.42f).coerceAtLeast(1f)
        for (i in 0 until 3) {
            val angle = i * (PI / 3.0)
            val dx = (cos(angle) * armLen).toFloat()
            val dy = (sin(angle) * armLen).toFloat()
            drawLine(
                color = color.copy(alpha = color.alpha * 0.8f),
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

fun DrawScope.drawMapleLeaf(
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    color: Color
) {
    val s = sizePx * 0.5f
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - s)
            lineTo(center.x + s * 0.24f, center.y - s * 0.4f)
            lineTo(center.x + s * 0.85f, center.y - s * 0.5f)
            lineTo(center.x + s * 0.48f, center.y)
            lineTo(center.x + s * 0.9f, center.y + s * 0.28f)
            lineTo(center.x + s * 0.25f, center.y + s * 0.45f)
            lineTo(center.x + s * 0.08f, center.y + s * 0.95f)
            lineTo(center.x - s * 0.08f, center.y + s * 0.95f)
            lineTo(center.x - s * 0.25f, center.y + s * 0.45f)
            lineTo(center.x - s * 0.9f, center.y + s * 0.28f)
            lineTo(center.x - s * 0.48f, center.y)
            lineTo(center.x - s * 0.85f, center.y - s * 0.5f)
            lineTo(center.x - s * 0.24f, center.y - s * 0.4f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

fun DrawScope.drawHeartShape(
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    color: Color
) {
    val r = sizePx * 0.5f
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y + r * 0.85f)
            cubicTo(
                center.x - r * 1.15f, center.y + r * 0.15f,
                center.x - r * 0.95f, center.y - r * 0.85f,
                center.x, center.y - r * 0.25f
            )
            cubicTo(
                center.x + r * 0.95f, center.y - r * 0.85f,
                center.x + r * 1.15f, center.y + r * 0.15f,
                center.x, center.y + r * 0.85f
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}

fun DrawScope.drawFlowerBlossom(
    center: Offset,
    radiusPx: Float,
    petalCount: Int,
    rotationDeg: Float,
    petalColor: Color,
    centerColor: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        for (i in 0 until petalCount) {
            val angle = (i.toFloat() / petalCount) * 2.0 * PI
            val px = center.x + (cos(angle) * radiusPx * 0.52f).toFloat()
            val py = center.y + (sin(angle) * radiusPx * 0.52f).toFloat()
            drawCircle(
                color = petalColor,
                radius = radiusPx * 0.44f,
                center = Offset(px, py)
            )
        }
        drawCircle(
            color = centerColor,
            radius = radiusPx * 0.28f,
            center = center
        )
    }
}

fun DrawScope.drawButterfly(
    center: Offset,
    sizePx: Float,
    wingSpread: Float,
    color: Color
) {
    val w = sizePx * 0.55f * wingSpread.coerceIn(0.45f, 1.0f)
    val h = sizePx * 0.48f
    drawOval(color = color, topLeft = Offset(center.x - w, center.y - h), size = Size(w * 0.95f, h * 0.95f))
    drawOval(color = color, topLeft = Offset(center.x + w * 0.05f, center.y - h), size = Size(w * 0.95f, h * 0.95f))
    drawOval(color = color.copy(alpha = color.alpha * 0.8f), topLeft = Offset(center.x - w * 0.72f, center.y), size = Size(w * 0.7f, h * 0.75f))
    drawOval(color = color.copy(alpha = color.alpha * 0.8f), topLeft = Offset(center.x + w * 0.02f, center.y), size = Size(w * 0.7f, h * 0.75f))
}

fun DrawScope.drawPineBranch(
    corner: Offset,
    lengthPx: Float,
    fromRight: Boolean,
    color: Color
) {
    val dir = if (fromRight) -1f else 1f
    val tip = Offset(corner.x + dir * lengthPx, corner.y + lengthPx * 0.48f)
    drawLine(color = color, start = corner, end = tip, strokeWidth = 2.4f, cap = StrokeCap.Round)
    val needles = 6
    for (i in 1..needles) {
        val t = i / (needles + 0.5f)
        val bx = corner.x + dir * lengthPx * t
        val by = corner.y + lengthPx * 0.48f * t
        val needleLen = lengthPx * (0.28f - t * 0.12f)
        drawLine(color = color, start = Offset(bx, by), end = Offset(bx + dir * needleLen * 0.35f, by - needleLen), strokeWidth = 1.6f, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(bx, by), end = Offset(bx - dir * needleLen * 0.25f, by + needleLen * 0.85f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }
}

fun DrawScope.drawMiniGiftBox(
    topLeft: Offset,
    sizePx: Float,
    boxColor: Color,
    ribbonColor: Color
) {
    drawRoundRect(
        color = boxColor,
        topLeft = topLeft,
        size = Size(sizePx, sizePx * 0.88f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawLine(
        color = ribbonColor,
        start = Offset(topLeft.x + sizePx * 0.5f, topLeft.y),
        end = Offset(topLeft.x + sizePx * 0.5f, topLeft.y + sizePx * 0.88f),
        strokeWidth = (sizePx * 0.14f).coerceAtLeast(1.5f)
    )
    drawLine(
        color = ribbonColor,
        start = Offset(topLeft.x, topLeft.y + sizePx * 0.36f),
        end = Offset(topLeft.x + sizePx, topLeft.y + sizePx * 0.36f),
        strokeWidth = (sizePx * 0.14f).coerceAtLeast(1.5f)
    )
}

fun DrawScope.drawFishSilhouette(
    center: Offset,
    sizePx: Float,
    swimRight: Boolean,
    color: Color
) {
    val dir = if (swimRight) 1f else -1f
    val rx = sizePx * 0.55f
    val ry = sizePx * 0.28f
    drawOval(
        color = color,
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    val tail = Path().apply {
        moveTo(center.x - dir * rx * 0.85f, center.y)
        lineTo(center.x - dir * (rx * 1.45f), center.y - ry * 0.9f)
        lineTo(center.x - dir * (rx * 1.45f), center.y + ry * 0.9f)
        close()
    }
    drawPath(tail, color = color)
}

fun DrawScope.drawLavenderSprig(
    baseOffset: Offset,
    heightPx: Float,
    swayPx: Float,
    stemColor: Color,
    bloomColor: Color
) {
    val tip = Offset(baseOffset.x + swayPx, baseOffset.y - heightPx)
    drawLine(
        color = stemColor,
        start = baseOffset,
        end = tip,
        strokeWidth = 2f,
        cap = StrokeCap.Round
    )
    for (i in 0..4) {
        val t = 0.45f + i * 0.12f
        val bx = baseOffset.x + swayPx * t
        val by = baseOffset.y - heightPx * t
        val budR = (heightPx * 0.065f).coerceAtLeast(2.2f)
        drawCircle(color = bloomColor, radius = budR, center = Offset(bx - budR * 0.7f, by))
        drawCircle(color = bloomColor, radius = budR, center = Offset(bx + budR * 0.7f, by - budR * 0.4f))
    }
}

fun DrawScope.drawGoldCrown(
    center: Offset,
    sizePx: Float,
    color: Color
) {
    val halfW = sizePx * 0.5f
    val halfH = sizePx * 0.38f
    val path = Path().apply {
        moveTo(center.x - halfW, center.y + halfH)
        lineTo(center.x - halfW, center.y - halfH * 0.4f)
        lineTo(center.x - halfW * 0.45f, center.y + halfH * 0.15f)
        lineTo(center.x, center.y - halfH)
        lineTo(center.x + halfW * 0.45f, center.y + halfH * 0.15f)
        lineTo(center.x + halfW, center.y - halfH * 0.4f)
        lineTo(center.x + halfW, center.y + halfH)
        close()
    }
    drawPath(path = path, color = color)
}

fun DrawScope.drawOakLeaf(
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    color: Color
) {
    val r = sizePx * 0.52f
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - r)
            cubicTo(center.x + r * 0.38f, center.y - r * 0.85f, center.x + r * 0.42f, center.y - r * 0.42f, center.x + r * 0.25f, center.y - r * 0.36f)
            cubicTo(center.x + r * 0.72f, center.y - r * 0.42f, center.x + r * 0.78f, center.y - r * 0.02f, center.x + r * 0.38f, center.y + r * 0.08f)
            cubicTo(center.x + r * 0.70f, center.y + r * 0.22f, center.x + r * 0.58f, center.y + r * 0.58f, center.x + r * 0.16f, center.y + r * 0.54f)
            lineTo(center.x + r * 0.07f, center.y + r * 0.96f)
            lineTo(center.x - r * 0.07f, center.y + r * 0.96f)
            lineTo(center.x - r * 0.16f, center.y + r * 0.54f)
            cubicTo(center.x - r * 0.58f, center.y + r * 0.58f, center.x - r * 0.70f, center.y + r * 0.22f, center.x - r * 0.38f, center.y + r * 0.08f)
            cubicTo(center.x - r * 0.78f, center.y - r * 0.02f, center.x - r * 0.72f, center.y - r * 0.42f, center.x - r * 0.25f, center.y - r * 0.36f)
            cubicTo(center.x - r * 0.42f, center.y - r * 0.42f, center.x - r * 0.38f, center.y - r * 0.85f, center.x, center.y - r)
            close()
        }
        drawPath(path = path, color = color)
        drawLine(
            color = color.copy(alpha = (color.alpha * 0.65f).coerceIn(0f, 1f)),
            start = Offset(center.x, center.y - r * 0.65f),
            end = Offset(center.x, center.y + r * 0.92f),
            strokeWidth = (sizePx * 0.07f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Draws the iconic Jason Voorhees hockey mask cleanly with vector shapes.
 */
fun DrawScope.drawHockeyMask(
    center: Offset,
    sizePx: Float,
    tiltDeg: Float = 0f,
    alpha: Float = 1f
) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f) return
    val w = sizePx * 0.86f
    val h = sizePx * 1.12f
    val shell = Color(0xFFF3F4F6).copy(alpha = a)
    val rim = Color(0xFF475569).copy(alpha = 0.85f * a)
    val hollow = Color(0xFF090D16).copy(alpha = a)
    val chevronRed = Color(0xFFDC2626).copy(alpha = 0.94f * a)

    rotate(degrees = tiltDeg, pivot = center) {
        // Mask shell oval
        drawOval(
            color = shell,
            topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
            size = Size(w, h)
        )
        drawOval(
            color = rim,
            topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
            size = Size(w, h),
            style = Stroke(width = (sizePx * 0.055f).coerceAtLeast(1.2f))
        )

        // Forehead inverted crimson chevron
        val foreheadChevron = Path().apply {
            moveTo(center.x - w * 0.19f, center.y - h * 0.34f)
            lineTo(center.x, center.y - h * 0.18f)
            lineTo(center.x + w * 0.19f, center.y - h * 0.34f)
            lineTo(center.x + w * 0.11f, center.y - h * 0.34f)
            lineTo(center.x, center.y - h * 0.25f)
            lineTo(center.x - w * 0.11f, center.y - h * 0.34f)
            close()
        }
        drawPath(foreheadChevron, color = chevronRed)

        // Side cheek red chevrons
        val leftCheek = Path().apply {
            moveTo(center.x - w * 0.38f, center.y - h * 0.02f)
            lineTo(center.x - w * 0.18f, center.y + h * 0.09f)
            lineTo(center.x - w * 0.36f, center.y + h * 0.12f)
            close()
        }
        val rightCheek = Path().apply {
            moveTo(center.x + w * 0.38f, center.y - h * 0.02f)
            lineTo(center.x + w * 0.18f, center.y + h * 0.09f)
            lineTo(center.x + w * 0.36f, center.y + h * 0.12f)
            close()
        }
        drawPath(leftCheek, color = chevronRed)
        drawPath(rightCheek, color = chevronRed)

        // Hollow dark eyes
        val eyeRx = w * 0.145f
        val eyeRy = h * 0.095f
        val eyeY = center.y - h * 0.09f
        drawOval(
            color = hollow,
            topLeft = Offset(center.x - w * 0.21f - eyeRx, eyeY - eyeRy),
            size = Size(eyeRx * 2f, eyeRy * 2f)
        )
        drawOval(
            color = hollow,
            topLeft = Offset(center.x + w * 0.21f - eyeRx, eyeY - eyeRy),
            size = Size(eyeRx * 2f, eyeRy * 2f)
        )

        // Inverted nose triangle
        val nose = Path().apply {
            moveTo(center.x, center.y - h * 0.02f)
            lineTo(center.x - w * 0.055f, center.y + h * 0.08f)
            lineTo(center.x + w * 0.055f, center.y + h * 0.08f)
            close()
        }
        drawPath(nose, color = hollow)

        // Breathing / ventilation holes (forehead + lower cheek/mouth clusters)
        val dotR = (sizePx * 0.032f).coerceAtLeast(1.1f)
        val holes = listOf(
            Offset(center.x - w * 0.23f, center.y - h * 0.24f),
            Offset(center.x + w * 0.23f, center.y - h * 0.24f),
            Offset(center.x - w * 0.13f, center.y + h * 0.18f),
            Offset(center.x, center.y + h * 0.17f),
            Offset(center.x + w * 0.13f, center.y + h * 0.18f),
            Offset(center.x - w * 0.18f, center.y + h * 0.28f),
            Offset(center.x - w * 0.06f, center.y + h * 0.29f),
            Offset(center.x + w * 0.06f, center.y + h * 0.29f),
            Offset(center.x + w * 0.18f, center.y + h * 0.28f),
            Offset(center.x - w * 0.08f, center.y + h * 0.37f),
            Offset(center.x + w * 0.08f, center.y + h * 0.37f)
        )
        holes.forEach { pos ->
            drawCircle(color = hollow, radius = dotR, center = pos)
        }
    }
}


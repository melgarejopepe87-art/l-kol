package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R

import com.example.data.ProductImageStorage

@Composable
fun ProduceProductImage(
    suggestedImageKey: String,
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
    val localFile = remember(cleanUrl) {
        ProductImageStorage.localFileFromUri(cleanUrl)
    }
    val localFileExists = localFile != null && localFile.exists() && localFile.length() > 0L
    val isMissingFileUri = cleanUrl != null &&
        cleanUrl.startsWith("file://", ignoreCase = true) &&
        !localFileExists

    var remoteFailed by remember(cleanUrl) { mutableStateOf(false) }
    val coilModelData: Any? = when {
        cleanUrl == null || isMissingFileUri -> null
        localFileExists -> localFile
        else -> cleanUrl
    }
    val shouldRenderImage = coilModelData != null && !remoteFailed

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundTintForKey(suggestedImageKey)),
        contentAlignment = Alignment.Center
    ) {
        if (shouldRenderImage) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(coilModelData)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { remoteFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SuggestedProduceVisual(
                imageKey = suggestedImageKey,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SuggestedProduceVisual(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    when (imageKey) {
        "cat_frutas" -> {
            Image(
                painter = painterResource(id = R.drawable.img_cat_fruits),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        "cat_verduras" -> {
            Image(
                painter = painterResource(id = R.drawable.img_cat_vegetables),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        "cat_abarrotes", "cat_almacen" -> {
            Image(
                painter = painterResource(id = R.drawable.img_cat_pantry),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        else -> {
            Canvas(
                modifier = modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                drawProduceVector(imageKey)
            }
        }
    }
}

private fun backgroundTintForKey(key: String): Color = when (key) {
    "manzana", "tomate", "fresa", "sandia", "chile" -> Color(0xFFFEEAE8)
    "platano", "limon", "pina", "maiz", "mango" -> Color(0xFFFEF7DE)
    "naranja", "zanahoria", "papaya", "calabaza", "melon" -> Color(0xFFFFEFE0)
    "aguacate", "lechuga", "pepino", "brocoli", "cilantro", "kiwi", "pera" -> Color(0xFFE7F6EC)
    "uva", "cebolla" -> Color(0xFFF3EBFA)
    "papa", "ajo", "huevo" -> Color(0xFFF5EFE6)
    "pimiento" -> Color(0xFFFFEDE6)
    "bebida_fria", "lacteo" -> Color(0xFFE3F2FD)
    "cocina" -> Color(0xFFFFF3E0)
    "limpieza" -> Color(0xFFE0F7FA)
    else -> Color(0xFFFAF7F2)
}

private fun DrawScope.drawProduceVector(key: String) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) * 0.38f

    when (key) {
        "manzana" -> {
            // Apple body
            drawCircle(color = Color(0xFFDC2626), radius = r * 0.92f, center = Offset(cx - r * 0.14f, cy + r * 0.12f))
            drawCircle(color = Color(0xFFDC2626), radius = r * 0.92f, center = Offset(cx + r * 0.14f, cy + r * 0.12f))
            // Highlight
            drawCircle(color = Color(0x66FFFFFF), radius = r * 0.22f, center = Offset(cx - r * 0.36f, cy - r * 0.18f))
            // Stem
            drawLine(Color(0xFF78350F), Offset(cx, cy - r * 0.5f), Offset(cx + r * 0.08f, cy - r * 1.05f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
            // Leaf
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx + r * 0.08f, cy - r * 1.05f), size = Size(r * 0.65f, r * 0.35f))
        }
        "platano" -> {
            val banana = Path().apply {
                moveTo(cx - r * 0.85f, cy + r * 0.45f)
                quadraticTo(cx, cy + r * 1.15f, cx + r * 0.85f, cy - r * 0.65f)
                quadraticTo(cx + r * 0.25f, cy + r * 0.55f, cx - r * 0.85f, cy + r * 0.45f)
                close()
            }
            drawPath(banana, Color(0xFFFACC15))
            drawPath(banana, Color(0xFFEAB308), style = Stroke(width = r * 0.08f))
            drawCircle(Color(0xFF78350F), radius = r * 0.1f, center = Offset(cx + r * 0.85f, cy - r * 0.65f))
        }
        "naranja" -> {
            drawCircle(color = Color(0xFFF97316), radius = r, center = Offset(cx, cy + r * 0.08f))
            drawCircle(color = Color(0x55FFFFFF), radius = r * 0.2f, center = Offset(cx - r * 0.32f, cy - r * 0.28f))
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx, cy - r * 1.05f), size = Size(r * 0.65f, r * 0.32f))
        }
        "limon" -> {
            drawOval(Color(0xFF65A30D), topLeft = Offset(cx - r * 0.95f, cy - r * 0.7f), size = Size(r * 1.9f, r * 1.45f))
            drawOval(Color(0xFFECFCCB), topLeft = Offset(cx - r * 0.7f, cy - r * 0.48f), size = Size(r * 1.4f, r * 1.0f))
            drawCircle(Color(0xFF84CC16), radius = r * 0.45f, center = Offset(cx, cy))
        }
        "fresa" -> {
            val berry = Path().apply {
                moveTo(cx, cy + r * 0.95f)
                cubicTo(cx - r * 1.05f, cy + r * 0.3f, cx - r * 0.85f, cy - r * 0.7f, cx, cy - r * 0.55f)
                cubicTo(cx + r * 0.85f, cy - r * 0.7f, cx + r * 1.05f, cy + r * 0.3f, cx, cy + r * 0.95f)
                close()
            }
            drawPath(berry, Color(0xFFE11D48))
            // Seeds
            val seedPositions = listOf(
                Offset(cx - r * 0.3f, cy - r * 0.1f), Offset(cx + r * 0.3f, cy - r * 0.1f),
                Offset(cx, cy + r * 0.2f), Offset(cx - r * 0.2f, cy + r * 0.45f), Offset(cx + r * 0.2f, cy + r * 0.45f)
            )
            seedPositions.forEach { drawCircle(Color(0xFFFDE047), radius = r * 0.06f, center = it) }
            // Calyx leaves
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx - r * 0.55f, cy - r * 0.85f), size = Size(r * 1.1f, r * 0.38f))
        }
        "uva" -> {
            val grapeColor = Color(0xFF7E22CE)
            val positions = listOf(
                Offset(cx - r * 0.4f, cy - r * 0.3f), Offset(cx, cy - r * 0.3f), Offset(cx + r * 0.4f, cy - r * 0.3f),
                Offset(cx - r * 0.25f, cy + r * 0.12f), Offset(cx + r * 0.25f, cy + r * 0.12f),
                Offset(cx, cy + r * 0.52f)
            )
            positions.forEach { drawCircle(grapeColor, radius = r * 0.3f, center = it) }
            drawLine(Color(0xFF15803D), Offset(cx, cy - r * 0.55f), Offset(cx + r * 0.15f, cy - r * 0.95f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
        }
        "sandia" -> {
            drawArc(Color(0xFF15803D), startAngle = 0f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - r, cy - r * 0.6f), size = Size(r * 2f, r * 1.7f))
            drawArc(Color(0xFFEF4444), startAngle = 0f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - r * 0.82f, cy - r * 0.45f), size = Size(r * 1.64f, r * 1.38f))
            drawCircle(Color(0xFF1F2937), radius = r * 0.06f, center = Offset(cx - r * 0.3f, cy + r * 0.38f))
            drawCircle(Color(0xFF1F2937), radius = r * 0.06f, center = Offset(cx, cy + r * 0.5f))
            drawCircle(Color(0xFF1F2937), radius = r * 0.06f, center = Offset(cx + r * 0.3f, cy + r * 0.38f))
        }
        "pina" -> {
            // Crown leaves
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx - r * 0.35f, cy - r * 1.15f), size = Size(r * 0.7f, r * 0.7f))
            // Body
            drawOval(Color(0xFFF59E0B), topLeft = Offset(cx - r * 0.72f, cy - r * 0.55f), size = Size(r * 1.44f, r * 1.55f))
            drawLine(Color(0xFFB45309), Offset(cx - r * 0.45f, cy - r * 0.15f), Offset(cx + r * 0.45f, cy + r * 0.65f), strokeWidth = r * 0.07f)
            drawLine(Color(0xFFB45309), Offset(cx + r * 0.45f, cy - r * 0.15f), Offset(cx - r * 0.45f, cy + r * 0.65f), strokeWidth = r * 0.07f)
        }
        "mango", "papaya", "melon" -> {
            val fillColor = when (key) {
                "papaya" -> Color(0xFFEA580C)
                "melon" -> Color(0xFFFBBF24)
                else -> Color(0xFFF59E0B)
            }
            drawOval(fillColor, topLeft = Offset(cx - r * 0.82f, cy - r * 0.9f), size = Size(r * 1.64f, r * 1.8f))
            drawOval(Color(0x66EF4444), topLeft = Offset(cx - r * 0.45f, cy - r * 0.55f), size = Size(r * 0.9f, r * 0.95f))
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx, cy - r * 1.1f), size = Size(r * 0.5f, r * 0.3f))
        }
        "pera" -> {
            drawCircle(Color(0xFF84CC16), radius = r * 0.72f, center = Offset(cx, cy + r * 0.32f))
            drawCircle(Color(0xFF84CC16), radius = r * 0.48f, center = Offset(cx, cy - r * 0.35f))
            drawLine(Color(0xFF78350F), Offset(cx, cy - r * 0.75f), Offset(cx + r * 0.08f, cy - r * 1.1f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
        }
        "kiwi" -> {
            drawCircle(Color(0xFF92400E), radius = r * 0.95f, center = Offset(cx, cy))
            drawCircle(Color(0xFF84CC16), radius = r * 0.76f, center = Offset(cx, cy))
            drawCircle(Color(0xFFECFCCB), radius = r * 0.28f, center = Offset(cx, cy))
        }
        "tomate" -> {
            drawCircle(Color(0xFFEF4444), radius = r * 0.95f, center = Offset(cx, cy + r * 0.1f))
            drawCircle(Color(0x55FFFFFF), radius = r * 0.22f, center = Offset(cx - r * 0.34f, cy - r * 0.2f))
            // Green calyx star
            drawLine(Color(0xFF15803D), Offset(cx - r * 0.45f, cy - r * 0.68f), Offset(cx + r * 0.45f, cy - r * 0.68f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
            drawLine(Color(0xFF15803D), Offset(cx, cy - r * 0.95f), Offset(cx, cy - r * 0.48f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        }
        "aguacate" -> {
            // Outer skin
            drawOval(Color(0xFF14532D), topLeft = Offset(cx - r * 0.75f, cy - r), size = Size(r * 1.5f, r * 2f))
            // Flesh
            drawOval(Color(0xFFA3E635), topLeft = Offset(cx - r * 0.58f, cy - r * 0.8f), size = Size(r * 1.16f, r * 1.6f))
            // Pit
            drawCircle(Color(0xFF78350F), radius = r * 0.38f, center = Offset(cx, cy + r * 0.25f))
            drawCircle(Color(0x55FFFFFF), radius = r * 0.1f, center = Offset(cx - r * 0.12f, cy + r * 0.12f))
        }
        "zanahoria" -> {
            val carrot = Path().apply {
                moveTo(cx - r * 0.45f, cy - r * 0.45f)
                lineTo(cx + r * 0.45f, cy - r * 0.45f)
                lineTo(cx, cy + r * 1.05f)
                close()
            }
            drawPath(carrot, Color(0xFFF97316))
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx - r * 0.45f, cy - r * 1.05f), size = Size(r * 0.42f, r * 0.65f))
            drawOval(Color(0xFF15803D), topLeft = Offset(cx + r * 0.03f, cy - r * 1.05f), size = Size(r * 0.42f, r * 0.65f))
        }
        "papa" -> {
            drawOval(Color(0xFFD97706), topLeft = Offset(cx - r * 0.95f, cy - r * 0.68f), size = Size(r * 1.9f, r * 1.36f))
            drawOval(Color(0xFFF59E0B), topLeft = Offset(cx - r * 0.65f, cy - r * 0.42f), size = Size(r * 0.5f, r * 0.28f))
            drawCircle(Color(0xFF92400E), radius = r * 0.06f, center = Offset(cx + r * 0.35f, cy + r * 0.1f))
            drawCircle(Color(0xFF92400E), radius = r * 0.06f, center = Offset(cx - r * 0.2f, cy + r * 0.25f))
        }
        "cebolla" -> {
            drawCircle(Color(0xFF9333EA), radius = r * 0.88f, center = Offset(cx, cy + r * 0.15f))
            drawCircle(Color(0xFFC084FC), radius = r * 0.56f, center = Offset(cx, cy + r * 0.15f))
            drawLine(Color(0xFF16A34A), Offset(cx, cy - r * 0.65f), Offset(cx, cy - r * 1.05f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        }
        "lechuga", "brocoli", "cilantro" -> {
            val baseColor = if (key == "brocoli") Color(0xFF15803D) else Color(0xFF22C55E)
            drawCircle(Color(0xFF16A34A), radius = r * 0.6f, center = Offset(cx - r * 0.35f, cy - r * 0.15f))
            drawCircle(Color(0xFF15803D), radius = r * 0.6f, center = Offset(cx + r * 0.35f, cy - r * 0.15f))
            drawCircle(baseColor, radius = r * 0.68f, center = Offset(cx, cy - r * 0.32f))
            drawRoundRect(Color(0xFF86EFAC), topLeft = Offset(cx - r * 0.22f, cy + r * 0.2f), size = Size(r * 0.44f, r * 0.72f), cornerRadius = CornerRadius(r * 0.18f))
        }
        "pimiento", "chile" -> {
            val fill = if (key == "chile") Color(0xFFDC2626) else Color(0xFFEA580C)
            drawRoundRect(fill, topLeft = Offset(cx - r * 0.75f, cy - r * 0.55f), size = Size(r * 1.5f, r * 1.4f), cornerRadius = CornerRadius(r * 0.45f))
            drawLine(Color(0xFF16A34A), Offset(cx, cy - r * 0.55f), Offset(cx + r * 0.12f, cy - r * 0.98f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        }
        "pepino", "calabaza" -> {
            drawRoundRect(Color(0xFF15803D), topLeft = Offset(cx - r * 0.45f, cy - r * 0.92f), size = Size(r * 0.9f, r * 1.84f), cornerRadius = CornerRadius(r * 0.45f))
            drawRoundRect(Color(0xFF86EFAC), topLeft = Offset(cx - r * 0.25f, cy - r * 0.65f), size = Size(r * 0.25f, r * 1.25f), cornerRadius = CornerRadius(r * 0.12f))
        }
        "ajo" -> {
            drawCircle(Color(0xFFE7E5E4), radius = r * 0.55f, center = Offset(cx - r * 0.35f, cy + r * 0.18f))
            drawCircle(Color(0xFFE7E5E4), radius = r * 0.55f, center = Offset(cx + r * 0.35f, cy + r * 0.18f))
            drawCircle(Color(0xFFF5F5F4), radius = r * 0.65f, center = Offset(cx, cy + r * 0.12f))
            drawLine(Color(0xFFD6D3D1), Offset(cx, cy - r * 0.45f), Offset(cx, cy - r * 0.95f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        }
        "maiz" -> {
            drawOval(Color(0xFFFACC15), topLeft = Offset(cx - r * 0.45f, cy - r * 0.92f), size = Size(r * 0.9f, r * 1.68f))
            drawOval(Color(0xFF16A34A), topLeft = Offset(cx - r * 0.65f, cy + r * 0.05f), size = Size(r * 0.62f, r * 0.9f))
            drawOval(Color(0xFF15803D), topLeft = Offset(cx + r * 0.03f, cy + r * 0.05f), size = Size(r * 0.62f, r * 0.9f))
        }
        "huevo" -> {
            drawOval(Color(0xFFD6B98C), topLeft = Offset(cx - r * 0.72f, cy - r * 0.62f), size = Size(r * 0.92f, r * 1.24f))
            drawOval(Color(0xFFFAF3E6), topLeft = Offset(cx - r * 0.12f, cy - r * 0.52f), size = Size(r * 0.92f, r * 1.24f))
            drawOval(Color(0xFFD6B98C), topLeft = Offset(cx - r * 0.12f, cy - r * 0.52f), size = Size(r * 0.92f, r * 1.24f), style = Stroke(width = r * 0.08f))
        }
        "bebida_fria" -> {
            // Bottle/Can silhouette with cold highlight
            drawRoundRect(Color(0xFFDC2626), topLeft = Offset(cx - r * 0.52f, cy - r * 0.65f), size = Size(r * 1.04f, r * 1.6f), cornerRadius = CornerRadius(r * 0.25f))
            drawRoundRect(Color(0xFF991B1B), topLeft = Offset(cx - r * 0.3f, cy - r * 0.98f), size = Size(r * 0.6f, r * 0.36f), cornerRadius = CornerRadius(r * 0.12f))
            drawRoundRect(Color(0xFFE5E7EB), topLeft = Offset(cx - r * 0.52f, cy - r * 0.1f), size = Size(r * 1.04f, r * 0.42f))
            drawCircle(Color(0xFF38BDF8), radius = r * 0.16f, center = Offset(cx + r * 0.65f, cy - r * 0.65f))
        }
        "cocina" -> {
            // Oil / pantry bottle & spoon
            drawRoundRect(Color(0xFFF59E0B), topLeft = Offset(cx - r * 0.46f, cy - r * 0.52f), size = Size(r * 0.92f, r * 1.48f), cornerRadius = CornerRadius(r * 0.28f))
            drawRoundRect(Color(0xFFD97706), topLeft = Offset(cx - r * 0.22f, cy - r * 0.95f), size = Size(r * 0.44f, r * 0.45f), cornerRadius = CornerRadius(r * 0.12f))
            drawRoundRect(Color(0xFFFFFFFF), topLeft = Offset(cx - r * 0.34f, cy), size = Size(r * 0.68f, r * 0.42f), cornerRadius = CornerRadius(r * 0.1f))
        }
        "limpieza" -> {
            // Spray / detergent bottle
            drawRoundRect(Color(0xFF06B6D4), topLeft = Offset(cx - r * 0.5f, cy - r * 0.42f), size = Size(r, r * 1.38f), cornerRadius = CornerRadius(r * 0.25f))
            drawRoundRect(Color(0xFF0284C7), topLeft = Offset(cx - r * 0.25f, cy - r * 0.9f), size = Size(r * 0.55f, r * 0.45f), cornerRadius = CornerRadius(r * 0.12f))
            drawCircle(Color(0xFFFFFFFF), radius = r * 0.22f, center = Offset(cx, cy + r * 0.25f))
        }
        "lacteo" -> {
            drawRoundRect(Color(0xFF2563EB), topLeft = Offset(cx - r * 0.48f, cy - r * 0.72f), size = Size(r * 0.96f, r * 1.68f), cornerRadius = CornerRadius(r * 0.16f))
            drawRoundRect(Color(0xFFFFFFFF), topLeft = Offset(cx - r * 0.48f, cy - r * 0.15f), size = Size(r * 0.96f, r * 0.65f))
        }
        else -> {
            drawCircle(Color(0xFF16A34A), radius = r * 0.85f, center = Offset(cx, cy))
        }
    }
}

package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ProduceCatalogSuggester
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Custom 1D linear barcode icon (vertical bars, zero QR geometry).
 */
val NandeBarcodeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "NandeBarcode1D",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            // Left thick bar
            moveTo(2f, 5f); lineTo(4.5f, 5f); lineTo(4.5f, 19f); lineTo(2f, 19f); close()
            // Thin bar
            moveTo(6f, 5f); lineTo(7.3f, 5f); lineTo(7.3f, 17f); lineTo(6f, 17f); close()
            // Medium bar
            moveTo(8.8f, 5f); lineTo(11f, 5f); lineTo(11f, 17f); lineTo(8.8f, 17f); close()
            // Thin bar
            moveTo(12.5f, 5f); lineTo(13.8f, 5f); lineTo(13.8f, 17f); lineTo(12.5f, 17f); close()
            // Thick bar
            moveTo(15.3f, 5f); lineTo(17.8f, 5f); lineTo(17.8f, 17f); lineTo(15.3f, 17f); close()
            // Right thick bar
            moveTo(19.5f, 5f); lineTo(22f, 5f); lineTo(22f, 19f); lineTo(19.5f, 19f); close()
            // Bottom numeric hint dots
            moveTo(6.2f, 18f); lineTo(8.2f, 18f); lineTo(8.2f, 19.5f); lineTo(6.2f, 19.5f); close()
            moveTo(10.8f, 18f); lineTo(13.2f, 18f); lineTo(13.2f, 19.5f); lineTo(10.8f, 19.5f); close()
            moveTo(15.6f, 18f); lineTo(17.8f, 18f); lineTo(17.8f, 19.5f); lineTo(15.6f, 19.5f); close()
        }
    }.build()
}

/**
 * Pure 1D linear barcode filter rejecting QR codes, 2D symbologies, and web/pairing URLs.
 */
object BarcodeScannerFilter {

    val ALLOWED_1D_FORMATS: Set<Int> = setOf(
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E,
        Barcode.FORMAT_CODE_128,
        Barcode.FORMAT_CODE_39,
        Barcode.FORMAT_CODE_93,
        Barcode.FORMAT_ITF,
        Barcode.FORMAT_CODABAR
    )

    val EXCLUDED_2D_FORMATS: Set<Int> = setOf(
        Barcode.FORMAT_QR_CODE,
        Barcode.FORMAT_DATA_MATRIX,
        Barcode.FORMAT_AZTEC,
        Barcode.FORMAT_PDF417
    )

    fun isAllowed1DFormat(format: Int): Boolean =
        format in ALLOWED_1D_FORMATS && format !in EXCLUDED_2D_FORMATS

    fun isRejectedQrOrPairPayload(rawValue: String?): Boolean {
        val trimmed = rawValue?.trim() ?: return true
        if (trimmed.isEmpty()) return true
        val lower = trimmed.lowercase(Locale.US)
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.contains("?pair=")
    }

    fun filterValid1DBarcode(format: Int, rawValue: String?): String? {
        if (!isAllowed1DFormat(format)) return null
        if (isRejectedQrOrPairPayload(rawValue)) return null
        return rawValue?.trim()
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarcodeScannerDialog(
    isLookingUp: Boolean,
    onDismiss: () -> Unit,
    onBarcodeDetected: (String) -> Unit,
    feedbackMessage: String? = null,
    onClearFeedback: () -> Unit = {}
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75) }.getOrNull()
    }
    DisposableEffect(toneGenerator) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            onClearFeedback()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var manualCode by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var lastScanned by remember { mutableStateOf<String?>(null) }
    var lastScanAtMillis by remember { mutableLongStateOf(0L) }

    fun submitManualCode() {
        val trimmed = manualCode.trim()
        if (trimmed.isEmpty() || isLookingUp) return
        if (BarcodeScannerFilter.isRejectedQrOrPairPayload(trimmed)) {
            manualError = "Solo se permiten códigos de barras 1D de productos."
            return
        }
        manualError = null
        manualCode = ""
        onBarcodeDetected(trimmed)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = NandeBarcodeIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Escanear código de barras",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Solo códigos de barras 1D o PLU",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_scanner_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar escáner")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // CameraX Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission) {
                        CameraBarcodePreview(
                            torchEnabled = torchEnabled,
                            isPaused = isLookingUp,
                            onBarcodeFound = { code ->
                                val now = System.currentTimeMillis()
                                if (isLookingUp) return@CameraBarcodePreview
                                if (now - lastScanAtMillis < 1200L) return@CameraBarcodePreview
                                if (code == lastScanned && now - lastScanAtMillis < 2500L) {
                                    return@CameraBarcodePreview
                                }
                                lastScanAtMillis = now
                                lastScanned = code
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                runCatching {
                                    toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
                                }
                                onBarcodeDetected(code)
                            }
                        )

                        // Scanning Reticle Overlay (wide 1D barcode frame with horizontal center laser guide)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 250.dp, height = 130.dp)
                                .border(
                                    BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary),
                                    RoundedCornerShape(18.dp)
                                )
                                .testTag("scanner_1d_reticle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .height(2.dp)
                                    .background(
                                        color = Color(0xCCEF4444),
                                        shape = RoundedCornerShape(1.dp)
                                    )
                            )
                        }

                        // Torch toggle
                        FilledIconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color(0x88000000),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = "Linterna"
                            )
                        }

                        Surface(
                            color = Color(0xAA000000),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (isLookingUp) "Identificando producto..." else "Apunta al código de barras 1D",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (permissionDeniedOnce) {
                                    "Permiso de cámara denegado. Puedes escribir el código o PLU abajo."
                                } else {
                                    "Necesitamos permiso de cámara para leer códigos de barras."
                                },
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                Text("Activar cámara")
                            }
                        }
                    }

                    if (isLookingUp) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x88000000)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "O ingresa código de barras / PLU",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = {
                            manualCode = it
                            manualError = null
                        },
                        label = { Text("Ej. 4011 o 7501055300075") },
                        isError = manualError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = { submitManualCode() }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_barcode_input")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { submitManualCode() },
                        enabled = manualCode.isNotBlank() && !isLookingUp,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("lookup_barcode_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Buscar código de barras")
                    }
                }

                if (manualError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = manualError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Códigos PLU frecuentes de verdulería",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProduceCatalogSuggester.quickSamplePluCodes.forEach { preset ->
                        AssistChip(
                            onClick = {
                                if (!isLookingUp) onBarcodeDetected(preset.code)
                            },
                            label = { Text("${preset.code} · ${preset.name}") }
                        )
                    }
                }
            }
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    torchEnabled: Boolean,
    isPaused: Boolean,
    onBarcodeFound: (String) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }
    var isDisposed by remember { mutableStateOf(false) }

    val latestIsPaused by rememberUpdatedState(isPaused)
    val latestOnBarcodeFound by rememberUpdatedState(onBarcodeFound)

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(torchEnabled)
    }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed = true
            runCatching { boundAnalysis?.clearAnalyzer() }
            runCatching { boundProvider?.unbindAll() }
            boundAnalysis = null
            boundProvider = null
            boundCamera = null
            runCatching { barcodeScanner.close() }
            runCatching { cameraExecutor.shutdown() }
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    if (isDisposed || cameraExecutor.isShutdown) {
                        runCatching { cameraProvider.unbindAll() }
                        return@addListener
                    }
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        if (isDisposed || latestIsPaused) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            barcodeScanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    if (isDisposed) return@addOnSuccessListener
                                    val code = barcodes.firstNotNullOfOrNull { barcode ->
                                        BarcodeScannerFilter.filterValid1DBarcode(
                                            format = barcode.format,
                                            rawValue = barcode.rawValue
                                        )
                                    }
                                    if (!code.isNullOrBlank()) {
                                        latestOnBarcodeFound(code)
                                    }
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    if (isDisposed) {
                        runCatching {
                            imageAnalysis.clearAnalyzer()
                            cameraProvider.unbindAll()
                        }
                    } else {
                        boundProvider = cameraProvider
                        boundAnalysis = imageAnalysis
                        boundCamera = camera
                    }
                } catch (e: Exception) {
                    Log.w("BarcodeScanner", "Camera binding failed: ${e.message}")
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

package com.example.parkwiseai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.Validation
import com.example.parkwiseai.viewmodel.SecurityViewModel
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors

/**
 * Screen 48: QR & Number Plate Scanner — Live CameraX preview with real ML Kit Barcode (QR)
 * and ML Kit Text Recognition (ANPR), animated scan laser, flashlight control & manual fallback.
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun ScanPermitScreen(
    securityViewModel: SecurityViewModel,
    onVerified: () -> Unit,
    onManualReviewAlert: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by securityViewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    var permitInput by remember { mutableStateOf(state.scannedQrPayload) }
    var plateInput by remember { mutableStateOf(state.detectedPlate) }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    DisposableEffect(Unit) {
        onDispose {
            analyzerExecutor.shutdown()
            barcodeScanner.close()
            textRecognizer.close()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(state.scannedQrPayload) {
        if (state.scannedQrPayload.isNotBlank()) permitInput = state.scannedQrPayload
    }
    LaunchedEffect(state.detectedPlate) {
        if (state.detectedPlate.isNotBlank()) plateInput = state.detectedPlate
    }

    val reducedMotion = rememberReducedMotion()
    val laserPos = if (hasCameraPermission && !reducedMotion) {
        val laserTransition = rememberInfiniteTransition(label = "qr_laser")
        laserTransition.animateFloat(
            initialValue = 0.15f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "laser_y"
        ).value
    } else 0.50f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 14.dp)
    ) {
        ParkWiseTopBar(
            title = "Gate Scanner",
            subtitle = "Live ML Kit QR + Indian Number Plate OCR",
            onBackClick = onBack,
            trailing = {
                IconButton(onClick = {
                    torchEnabled = !torchEnabled
                    cameraRef?.cameraControl?.enableTorch(torchEnabled)
                }) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = "Flashlight",
                        tint = if (torchEnabled) colors.accentLimeOnSurface else colors.primaryText
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // CameraX + ML Kit Live Viewfinder with Animated Laser Overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF070C18)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            try {
                                val provider = future.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                var frameCounter = 0
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage == null) {
                                        imageProxy.close()
                                        return@setAnalyzer
                                    }
                                    frameCounter++
                                    if (frameCounter % 4 != 0) {
                                        imageProxy.close()
                                        return@setAnalyzer
                                    }
                                    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                    barcodeScanner.process(inputImage)
                                        .addOnSuccessListener { barcodes ->
                                            val raw = barcodes.firstOrNull()?.rawValue
                                            if (!raw.isNullOrBlank()) {
                                                securityViewModel.onLiveQrDetected(raw)
                                            }
                                        }
                                        .addOnCompleteListener {
                                            textRecognizer.process(inputImage)
                                                .addOnSuccessListener { visionText ->
                                                    val candidate = extractIndianPlateFromText(visionText.text)
                                                    if (candidate != null) {
                                                        securityViewModel.onLivePlateDetected(candidate)
                                                    }
                                                }
                                                .addOnCompleteListener { imageProxy.close() }
                                        }
                                }
                                provider.unbindAll()
                                cameraRef = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )

                // Animated laser & reticle corners
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height * laserPos
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, colors.accentLime, colors.primaryBlue, colors.accentLime, Color.Transparent)
                        ),
                        start = Offset(24.dp.toPx(), y),
                        end = Offset(size.width - 24.dp.toPx(), y),
                        strokeWidth = 3.5.dp.toPx()
                    )
                }

                StatusChip(
                    label = "ML KIT QR + OCR ACTIVE",
                    color = colors.accentLimeOnSurface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = colors.accentLime, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Camera access required for live QR & plate scanning", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentLime, contentColor = Color(0xFF0B1120))
                    ) {
                        Text("Grant Camera Permission", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Manual Entry & Dual Verification Card
        ParkWiseCard {
            Text("Scanned / Manual Permit Verification", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            ParkWiseTextField(
                value = permitInput,
                onValueChange = { permitInput = it; securityViewModel.clearMessages() },
                label = "Permit Code or QR Payload",
                placeholder = "e.g. PERM-DEMO-2026-01 or PERM-2026-0001"
            )
            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = plateInput,
                onValueChange = { plateInput = it.uppercase(); securityViewModel.clearMessages() },
                label = "Detected / Manual Number Plate",
                placeholder = "e.g. TN01AB1234"
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {
                        permitInput = "PERM-DEMO-2026-01"
                        plateInput = "TN01AB1234"
                    },
                    label = { Text("Fill Valid Sample") }
                )
                AssistChip(
                    onClick = {
                        permitInput = "PERM-DEMO-2026-01"
                        plateInput = "TN01AB1284"
                    },
                    label = { Text("Fill Mismatch Sample") }
                )
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(14.dp))

            SecondaryButton(
                text = "Run Backend OCR Lookup",
                leadingIcon = Icons.Rounded.DocumentScanner,
                onClick = { securityViewModel.recognizePlate(manualPlate = plateInput.ifBlank { "TN01AB1234" }) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            ParkWiseButton(
                text = "Verify Permit & Plate",
                isLoading = state.isLoading,
                useLimeAccent = true,
                leadingIcon = Icons.Rounded.VerifiedUser,
                onClick = {
                    securityViewModel.verifyPermit(
                        permitCodeOrQr = permitInput,
                        plateNumber = plateInput,
                        ocrConfidence = if (state.ocrConfidence > 0) state.ocrConfidence else 0.94,
                        onVerified = onVerified,
                        onAlert = onManualReviewAlert
                    )
                }
            )
        }
    }
}

private fun extractIndianPlateFromText(rawText: String): String? {
    val tokens = rawText.uppercase().split("\n", " ", ",", ";")
    val joinedWindow = rawText.uppercase().replace(Regex("[^A-Z0-9]"), "")
    for (token in tokens) {
        val clean = Validation.normalizePlate(token)
        if (Validation.isValidIndianPlate(clean)) return clean
    }
    val regex = Regex("([A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}|[0-9]{2}BH[0-9]{4}[A-Z]{1,2})")
    return regex.find(joinedWindow)?.value
}

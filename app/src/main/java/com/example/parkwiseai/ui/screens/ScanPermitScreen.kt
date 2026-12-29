package com.example.parkwiseai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.SecurityViewModel

@Composable
fun ScanPermitScreen(
    securityViewModel: SecurityViewModel,
    onVerified: () -> Unit,
    onManualReviewAlert: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by securityViewModel.uiState.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    var permitInput by remember { mutableStateOf(state.scannedQrPayload) }
    var plateInput by remember { mutableStateOf(state.detectedPlate) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(state.detectedPlate) {
        if (state.detectedPlate.isNotBlank()) plateInput = state.detectedPlate
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Scan Permit & Plate",
            subtitle = "Dual QR + ANPR verification with manual fallback",
            onBackClick = onBack,
            trailing = {
                IconButton(onClick = {
                    torchEnabled = !torchEnabled
                    cameraRef?.cameraControl?.enableTorch(torchEnabled)
                }) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flashlight",
                        tint = PrimaryNavy
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // CameraX Preview Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(PrimaryNavy),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                cameraProvider.unbindAll()
                                cameraRef = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview
                                )
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Camera permission needed for live QR/ANPR scan", color = PureWhite, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = LimeGreen, contentColor = PrimaryNavy)
                    ) {
                        Text("Grant Camera Permission")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                CustomTextField(
                    value = permitInput,
                    onValueChange = { permitInput = it; securityViewModel.clearMessages() },
                    label = "Permit Code or Scanned QR Payload",
                    placeholder = "e.g. PERM-2026-0001"
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomTextField(
                    value = plateInput,
                    onValueChange = { plateInput = it.uppercase(); securityViewModel.clearMessages() },
                    label = "Detected / Manual Vehicle Plate",
                    placeholder = "e.g. TN01AB1234"
                )

                if (state.ocrConfidence > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ANPR OCR Confidence: ${(state.ocrConfidence * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                SecondaryButton(
                    text = "Run AI Plate Recognition (OCR Fallback)",
                    onClick = {
                        securityViewModel.recognizePlate(manualPlate = plateInput.ifBlank { "TN01AB1234" })
                    }
                )

                if (state.error != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ErrorMessage(message = state.error!!)
                }

                Spacer(modifier = Modifier.height(12.dp))

                PrimaryButton(
                    text = "Verify permit",
                    isLoading = state.isLoading,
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
}

package com.example.parkwiseai.ui.vehicle

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.components.StatusChip
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.PredictiveBackDismissWrapper
import com.example.parkwiseai.ui.motion.SwipeDownDismissContainer
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Sections 9 & 10: Full-Screen Interactive Vehicle Studio Preview Modal.
 * Features:
 * - Pinch-to-zoom & pan inspection stage
 * - 5 viewing angles (Front, Front 3/4, Side, Rear 3/4, Rear)
 * - Live body paint colour preview & one-tap save
 * - Custom local vehicle photo (Android Photo Picker / Camera / Restore Default)
 * - Toggleable Digital Vehicle Registration Card view
 * - Contextual vehicle-specific quick actions (Parking, EV Charging, Fuel, QR Permit, History)
 */
@Composable
fun InteractiveVehiclePreviewDialog(
    vehicle: Vehicle,
    activeBookingStatus: String? = null,
    onDismiss: () -> Unit,
    onEditVehicle: () -> Unit,
    onSaveColor: (colorName: String, customHex: String?) -> Unit,
    onSaveCustomPhoto: (localPath: String?) -> Unit,
    onSetAsDefault: () -> Unit,
    onFindParking: () -> Unit,
    onFindEvCharging: () -> Unit,
    onFindFuelStations: () -> Unit,
    onOpenQrPermit: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val resolved = remember(vehicle, context) { VehicleAssetResolver.resolve(vehicle, context) }

    var selectedAngle by remember { mutableStateOf(VehicleAngle.FRONT_3Q) }
    var showRegistrationCard by remember { mutableStateOf(false) }
    var useCustomPhoto by remember(vehicle.customPhotoPath) { mutableStateOf(!resolved.customPhotoPath.isNullOrBlank()) }
    var previewColorName by remember(vehicle.id, vehicle.color) { mutableStateOf(vehicle.color.ifBlank { "Metallic Silver" }) }
    var previewCustomHex by remember(vehicle.id, vehicle.customColorHex) { mutableStateOf(vehicle.customColorHex) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var photoStatusMsg by remember { mutableStateOf<String?>(null) }

    val previewPaint = remember(previewColorName, previewCustomHex) {
        VehiclePaintCatalog.resolveColor(previewColorName, previewCustomHex)
    }
    val previewMatte = remember(previewColorName) {
        VehiclePaintCatalog.isMatteFinish(previewColorName)
    }
    val colorChanged = previewColorName != vehicle.color || previewCustomHex != vehicle.customColorHex

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = VehiclePhotoStorage.saveFromUri(context, uri, vehicle.registrationNumber.ifBlank { "v_${vehicle.id}" })
            if (saved != null) {
                onSaveCustomPhoto(saved)
                useCustomPhoto = true
                photoStatusMsg = "Saved locally to your device garage."
            } else {
                photoStatusMsg = "Could not process selected photo."
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val saved = VehiclePhotoStorage.saveBitmap(context, bitmap, vehicle.registrationNumber.ifBlank { "v_${vehicle.id}" })
            if (saved != null) {
                onSaveCustomPhoto(saved)
                useCustomPhoto = true
                photoStatusMsg = "Captured & stored locally on device."
            }
        }
    }

    val animatedZoom by animateFloatAsState(
        targetValue = zoomScale,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "preview_zoom"
    )

    // Smooth entry reveal for full-screen vehicle studio preview
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = com.example.parkwiseai.ui.motion.ParkWiseMotion.vehicleSnapSpring(
            com.example.parkwiseai.ui.motion.rememberReducedMotion()
        ),
        label = "preview_enter_scale"
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = com.example.parkwiseai.ui.motion.ParkWiseMotion.cardSelectTween(
            com.example.parkwiseai.ui.motion.rememberReducedMotion()
        ),
        label = "preview_enter_alpha"
    )

    val reducedMotion = rememberReducedMotion()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PredictiveBackDismissWrapper(onDismiss = onDismiss) {
            SwipeDownDismissContainer(onDismiss = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .graphicsLayer {
                    scaleX = dialogScale
                    scaleY = dialogScale
                    alpha = dialogAlpha
                },
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Subtle drag handle indicating swipe-down dismissal
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.border)
                    )
                }
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = colors.primaryText)
                        }
                        Column {
                            Text(
                                text = vehicle.vehicleName.ifBlank { "${vehicle.brand} ${vehicle.model}".trim() },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${resolved.designId.displayName} — ${IndianPlateFormatter.formatForDisplay(vehicle.registrationNumber)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = {
                            onDismiss()
                            onEditVehicle()
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = colors.elevatedCard,
                            contentColor = colors.accentLimeOnSurface
                        )
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit vehicle")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode Switch: Studio Preview vs Digital Registration Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreviewModePill(
                        label = "Interactive Studio",
                        icon = Icons.Rounded.DirectionsCar,
                        selected = !showRegistrationCard,
                        onClick = { showRegistrationCard = false },
                        modifier = Modifier.weight(1f)
                    )
                    PreviewModePill(
                        label = "Digital RC Card",
                        icon = Icons.Rounded.Badge,
                        selected = showRegistrationCard,
                        onClick = { showRegistrationCard = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedContent(targetState = showRegistrationCard, label = "preview_mode") { showCard ->
                    if (showCard) {
                        DigitalVehicleRegistrationCard(
                            vehicle = vehicle.copy(color = previewColorName, customColorHex = previewCustomHex),
                            overridePaintColor = previewPaint,
                            overrideIsMatte = previewMatte
                        )
                    } else {
                        Column {
                            // Interactive Zoomable & Pannable Studio Stage
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colors.secondaryBackground)
                                        .pointerInput(Unit) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val newZoom = (zoomScale * zoom).coerceIn(1f, 3.0f)
                                                zoomScale = newZoom
                                                if (newZoom > 1.02f) {
                                                    val maxPan = (newZoom - 1f) * 160f
                                                    panX = (panX + pan.x).coerceIn(-maxPan, maxPan)
                                                    panY = (panY + pan.y).coerceIn(-maxPan * 0.65f, maxPan * 0.65f)
                                                } else {
                                                    panX = 0f
                                                    panY = 0f
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    VehicleStudioVisual(
                                        vehicle = vehicle,
                                        angle = selectedAngle,
                                        overridePaintColor = previewPaint,
                                        overrideIsMatte = previewMatte,
                                        preferCustomPhoto = useCustomPhoto && !resolved.customPhotoPath.isNullOrBlank(),
                                        useThumbnail = false,
                                        useIllustrativeAngle = selectedAngle != VehicleAngle.FRONT_3Q,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (useCustomPhoto && !resolved.customPhotoPath.isNullOrBlank()) 0.dp else 10.dp)
                                            .graphicsLayer {
                                                scaleX = animatedZoom
                                                scaleY = animatedZoom
                                                translationX = panX
                                                translationY = panY
                                            }
                                    )

                                    // Top-left honest mode label
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusChip(
                                            label = when {
                                                useCustomPhoto && !resolved.customPhotoPath.isNullOrBlank() -> "MY PHOTO"
                                                selectedAngle == VehicleAngle.FRONT_3Q -> "STUDIO 3/4"
                                                else -> "${selectedAngle.label.uppercase()} DIAGRAM"
                                            },
                                            color = colors.accentLimeOnSurface
                                        )
                                        if (activeBookingStatus != null) {
                                            StatusChip(label = activeBookingStatus, color = colors.success)
                                        }
                                    }

                                    // Reset view button when zoomed in
                                    if (zoomScale > 1.08f) {
                                        FilledTonalButton(
                                            onClick = { zoomScale = 1f; panX = 0f; panY = 0f },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Reset View", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    // Honest representation caption
                                    Text(
                                        text = when {
                                            useCustomPhoto && !resolved.customPhotoPath.isNullOrBlank() -> "Personal local photo — Pinch to inspect"
                                            selectedAngle == VehicleAngle.FRONT_3Q -> "${resolved.representationNote} — Pinch to zoom"
                                            else -> "Illustrative ${selectedAngle.label} diagram (static, not 360° spin)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 8.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Clear angle selector distinguishing Studio Render vs Illustrative Diagrams
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(VehicleAngle.entries) { angle ->
                                    val chosen = !useCustomPhoto && selectedAngle == angle
                                    val chipLabel = if (angle == VehicleAngle.FRONT_3Q) "Studio 3/4" else "${angle.label} Diagram"
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            MicroHaptics.slotSelect(haptic)
                                            useCustomPhoto = false
                                            selectedAngle = angle
                                        },
                                        label = { Text(chipLabel, maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.accentLime,
                                            selectedLabelColor = Color(0xFF0B1120)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Body Paint Customisation Strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(ParkWiseMotion.cardSelectTween(reducedMotion))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Body Paint Preview", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Text(previewColorName, style = MaterialTheme.typography.labelSmall, color = colors.accentLimeOnSurface)
                            }
                            if (colorChanged) {
                                Button(
                                    onClick = {
                                        MicroHaptics.confirm(haptic)
                                        onSaveColor(previewColorName, previewCustomHex)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentLime,
                                        contentColor = Color(0xFF0B1120)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Apply Colour", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(VehiclePaintCatalog.swatches) { swatch ->
                                val isSelected = previewColorName.equals(swatch.name, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatch.color)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) colors.accentLime else colors.border,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            MicroHaptics.slotSelect(haptic)
                                            useCustomPhoto = false
                                            previewColorName = swatch.name
                                            previewCustomHex = swatch.hex
                                        }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom Vehicle Photo Controls (Local-Only Private Storage)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(ParkWiseMotion.cardSelectTween(reducedMotion))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Custom Vehicle Photo", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text(
                            text = "Stored privately on this device only — never uploaded externally.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { cameraLauncher.launch(null) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera", maxLines = 1, softWrap = false)
                            }
                        }
                        if (!resolved.customPhotoPath.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = useCustomPhoto,
                                    onClick = { useCustomPhoto = !useCustomPhoto },
                                    label = { Text(if (useCustomPhoto) "Showing Photo" else "Show Photo") }
                                )
                                TextButton(
                                    onClick = {
                                        VehiclePhotoStorage.deletePhoto(resolved.customPhotoPath)
                                        onSaveCustomPhoto(null)
                                        useCustomPhoto = false
                                        photoStatusMsg = "Restored studio illustration."
                                    }
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove Photo", color = colors.error)
                                }
                            }
                        }
                        photoStatusMsg?.let { msg ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = colors.accentLimeOnSurface)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Vehicle-Specific Quick Actions (Section 13)
                Text("Quick Actions for ${vehicle.vehicleName.ifBlank { "Vehicle" }}", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PreviewActionPill("Find Parking", Icons.Rounded.LocalParking, colors.accentLime) {
                            onDismiss(); onFindParking()
                        }
                    }
                    if (resolved.isElectric) {
                        item {
                            PreviewActionPill("EV Charging", Icons.Rounded.EvStation, Color(0xFFA78BFA)) {
                                onDismiss(); onFindEvCharging()
                            }
                        }
                    } else {
                        item {
                            PreviewActionPill("Fuel Stations", Icons.Rounded.LocalGasStation, Color(0xFFFB923C)) {
                                onDismiss(); onFindFuelStations()
                            }
                        }
                    }
                    item {
                        PreviewActionPill("QR Permit", Icons.Rounded.QrCode2, colors.primaryBlue) {
                            onDismiss(); onOpenQrPermit()
                        }
                    }
                    item {
                        PreviewActionPill("History", Icons.Rounded.History, colors.secondaryText) {
                            onDismiss(); onOpenHistory()
                        }
                    }
                    if (!vehicle.isDefault) {
                        item {
                            PreviewActionPill("Set Default", Icons.Rounded.Star, colors.success) {
                                MicroHaptics.confirm(haptic)
                                onSetAsDefault()
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
            }
        }
    }
}

@Composable
private fun PreviewModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Surface(
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryBlue.copy(alpha = 0.22f) else colors.cardBackground,
        border = BorderStroke(1.dp, if (selected) colors.primaryBlue else colors.border),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.primaryText else colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.primaryText else colors.secondaryText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PreviewActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        onClick = onClick,
        modifier = Modifier.heightIn(min = 46.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primaryText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

package com.example.parkwiseai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.ActionButtonState
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.motion.ProgressActionButton
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.vehicle.*
import com.example.parkwiseai.utils.Validation
import com.example.parkwiseai.viewmodel.VehicleViewModel

/**
 * Screen 12: Guided 4-Step Add / Edit Vehicle Setup Wizard.
 * - Step 1: Vehicle Category (6 illustrated groups) & Body Type (all 35 studio designs)
 * - Step 2: Searchable Indian Manufacturer, Model & Variant selector + "Other" custom entry
 * - Step 3: Exterior Paint (19 realistic finishes + Custom HSL Picker), separate Fuel Type,
 *           optional EV details, Nickname & private local Custom Vehicle Photo
 * - Step 4: Live Digital Vehicle Registration Card preview, Indian plate validation, duplicate
 *           protection, Default toggle & animated ProgressActionButton save
 */
@Composable
fun AddVehicleScreen(
    vehicleViewModel: VehicleViewModel,
    onVehicleSaved: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val state by vehicleViewModel.uiState.collectAsStateWithLifecycle()
    val editing = state.editingVehicle

    val initialResolved = remember(editing, context) {
        editing?.let { VehicleAssetResolver.resolve(it, context) }
    }

    var currentStep by remember(editing) { mutableIntStateOf(0) }
    var selectedCategory by remember(editing) {
        mutableStateOf(initialResolved?.designId?.categoryGroup ?: VehicleCategoryGroup.CAR)
    }
    var selectedDesignId by remember(editing) {
        mutableStateOf(initialResolved?.designId ?: VehicleDesignId.COMPACT_SUV)
    }
    var brand by remember(editing) { mutableStateOf(editing?.brand ?: "") }
    var model by remember(editing) { mutableStateOf(editing?.model ?: "") }
    var variant by remember(editing) { mutableStateOf(editing?.variant ?: "") }
    var isCustomManufacturer by remember(editing) { mutableStateOf(false) }
    var catalogQuery by remember { mutableStateOf("") }

    var selectedColorName by remember(editing) {
        mutableStateOf(editing?.color?.ifBlank { "Metallic Silver" } ?: "Metallic Silver")
    }
    var customColorHex by remember(editing) { mutableStateOf(editing?.customColorHex) }
    var showCustomColorDialog by remember { mutableStateOf(false) }

    var fuelType by remember(editing) {
        mutableStateOf(
            editing?.fuelType?.ifBlank {
                if (initialResolved?.isElectric == true) "ELECTRIC" else "PETROL"
            } ?: "PETROL"
        )
    }
    var connectorType by remember(editing) { mutableStateOf(editing?.connectorType?.ifBlank { "CCS2" } ?: "CCS2") }
    var batteryCapacityInput by remember(editing) { mutableStateOf(editing?.batteryCapacityKwh?.toString() ?: "") }
    var chargingSpeed by remember(editing) { mutableStateOf(editing?.preferredChargingSpeed ?: "") }
    var chargingNetwork by remember(editing) { mutableStateOf(editing?.preferredChargingNetwork ?: "") }

    var nickname by remember(editing) { mutableStateOf(editing?.nickname ?: "") }
    var customPhotoPath by remember(editing) { mutableStateOf(editing?.customPhotoPath) }
    var regNumber by remember(editing) { mutableStateOf(editing?.registrationNumber ?: "") }
    var isDefault by remember(editing) { mutableStateOf(editing?.isDefault ?: state.vehicles.isEmpty()) }

    var saveButtonState by remember { mutableStateOf(ActionButtonState.IDLE) }
    var errorShakeKey by remember { mutableIntStateOf(0) }
    var showDiscardHomeDialog by remember { mutableStateOf(false) }
    val navigateHome = LocalNavigateHome.current

    val manufacturers = remember(selectedCategory, context) {
        VehicleAssetResolver.manufacturersForCategory(context, selectedCategory)
    }

    val isElectric = fuelType.equals("ELECTRIC", ignoreCase = true) || selectedDesignId.isEvNative
    val activePaint = remember(selectedColorName, customColorHex) {
        VehiclePaintCatalog.resolveColor(selectedColorName, customColorHex)
    }
    val activeIsMatte = remember(selectedColorName) { VehiclePaintCatalog.isMatteFinish(selectedColorName) }

    val normalizedPlate = Validation.normalizePlate(regNumber)
    val plateFormatValid = normalizedPlate.isNotEmpty() && Validation.isValidIndianPlate(normalizedPlate)
    val isDuplicate = remember(normalizedPlate, state.vehicles, editing) {
        vehicleViewModel.isDuplicatePlate(normalizedPlate, ignoreVehicleId = editing?.id)
    }

    val hasUnsavedChanges = regNumber != (editing?.registrationNumber ?: "") ||
        brand != (editing?.brand ?: "") ||
        model != (editing?.model ?: "") ||
        nickname != (editing?.nickname ?: "")

    val previewVehicleModel = remember(
        editing, selectedCategory, selectedDesignId, brand, model, variant,
        selectedColorName, customColorHex, fuelType, connectorType,
        batteryCapacityInput, chargingSpeed, chargingNetwork, nickname, customPhotoPath, normalizedPlate, isDefault
    ) {
        val backendType = if (isElectric && selectedCategory == VehicleCategoryGroup.CAR) "EV" else selectedCategory.backendType
        Vehicle(
            id = editing?.id ?: 0,
            vehicleType = backendType,
            bodyType = selectedDesignId.name,
            registrationNumber = normalizedPlate,
            vehicleName = listOf(brand.trim(), model.trim()).filter { it.isNotBlank() }.joinToString(" ").ifBlank { selectedDesignId.displayName },
            isDefault = isDefault,
            brand = brand.trim(),
            model = model.trim(),
            variant = variant.trim(),
            color = selectedColorName,
            customColorHex = customColorHex,
            nickname = nickname.trim(),
            fuelType = fuelType,
            connectorType = connectorType,
            batteryCapacityKwh = batteryCapacityInput.toDoubleOrNull(),
            preferredChargingSpeed = chargingSpeed.trim(),
            preferredChargingNetwork = chargingNetwork.trim(),
            customPhotoPath = customPhotoPath
        )
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val saved = VehiclePhotoStorage.saveFromUri(context, uri, normalizedPlate.ifBlank { "draft_${System.currentTimeMillis()}" })
            if (saved != null) customPhotoPath = saved
        }
    }
    val cameraCapture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            val saved = VehiclePhotoStorage.saveBitmap(context, bmp, normalizedPlate.ifBlank { "draft_${System.currentTimeMillis()}" })
            if (saved != null) customPhotoPath = saved
        }
    }

    LaunchedEffect(state.error) {
        if (state.error != null && saveButtonState == ActionButtonState.LOADING) {
            saveButtonState = ActionButtonState.ERROR
            errorShakeKey++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 14.dp)
    ) {
        ParkWiseTopBar(
            title = if (editing != null) "Edit Vehicle" else "Add Vehicle",
            subtitle = "Step ${currentStep + 1} of 4 — ${stepTitle(currentStep)}",
            onBackClick = {
                if (currentStep > 0) {
                    currentStep--
                } else {
                    vehicleViewModel.startEditing(null)
                    onBack()
                }
            },
            onHomeClick = navigateHome?.let { goHome ->
                {
                    if (hasUnsavedChanges) {
                        showDiscardHomeDialog = true
                    } else {
                        vehicleViewModel.startEditing(null)
                        goHome()
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 4-Step Guided Progress Indicator
        WizardStepperBar(
            currentStep = currentStep,
            onSelectStep = { target ->
                if (target <= currentStep) currentStep = target
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Step Body (scrollable, preserves all state when moving forward/backward)
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(240)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(180)))
                },
                label = "add_vehicle_wizard_step"
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (step) {
                        // ==============================================================
                        // STEP 1: VEHICLE CATEGORY & BODY TYPE (35 DESIGNS)
                        // ==============================================================
                        0 -> {
                            // Live Preview Header
                            ParkWiseCard(elevated = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusChip(label = selectedCategory.label.uppercase(), color = colors.primaryBlue)
                                    StatusChip(label = selectedDesignId.displayName, color = colors.accentLimeOnSurface)
                                }
                                PhotorealisticDesignVisual(
                                    designId = selectedDesignId,
                                    paintColor = activePaint,
                                    isMatte = activeIsMatte,
                                    useThumbnail = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Choose Vehicle Category", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(10.dp))

                            val categories = VehicleCategoryGroup.entries
                            categories.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { group ->
                                        val isChosen = selectedCategory == group
                                        val repDesign = representativeDesignFor(group)
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(bottom = 10.dp),
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (isChosen) colors.primaryBlue.copy(alpha = 0.18f) else colors.cardBackground,
                                            border = BorderStroke(
                                                if (isChosen) 1.6.dp else 1.dp,
                                                if (isChosen) colors.accentLime else colors.border
                                            ),
                                            onClick = {
                                                MicroHaptics.slotSelect(haptic)
                                                selectedCategory = group
                                                val groupDesigns = VehicleDesignId.designsForCategory(group)
                                                if (selectedDesignId !in groupDesigns) {
                                                    selectedDesignId = groupDesigns.first()
                                                }
                                                if (selectedDesignId.isEvNative) fuelType = "ELECTRIC"
                                            }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                PhotorealisticDesignVisual(
                                                    designId = repDesign,
                                                    paintColor = if (isChosen) activePaint else null,
                                                    useThumbnail = true,
                                                    modifier = Modifier
                                                        .width(116.dp)
                                                        .height(64.dp)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = group.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isChosen) colors.accentLimeOnSurface else colors.primaryText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Body Style (${VehicleDesignId.designsForCategory(selectedCategory).size} designs)",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(VehicleDesignId.designsForCategory(selectedCategory)) { design ->
                                    val chosen = selectedDesignId == design
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            MicroHaptics.slotSelect(haptic)
                                            selectedDesignId = design
                                            if (design.isEvNative) fuelType = "ELECTRIC"
                                        },
                                        label = { Text(design.displayName, maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.accentLime,
                                            selectedLabelColor = Color(0xFF0B1120)
                                        )
                                    )
                                }
                            }
                        }

                        // ==============================================================
                        // STEP 2: MANUFACTURER, MODEL & VARIANT (INDIAN CATALOG + OTHER)
                        // ==============================================================
                        1 -> {
                            ParkWiseCard(elevated = true) {
                                StudioVehicleIllustration(
                                    designId = selectedDesignId,
                                    paintColor = activePaint,
                                    angle = VehicleAngle.FRONT_3Q,
                                    isElectric = isElectric,
                                    isMatte = activeIsMatte,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp)
                                )
                                Text(
                                    text = "Representative ${selectedDesignId.displayName} illustration",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            ParkWiseTextField(
                                value = catalogQuery,
                                onValueChange = { catalogQuery = it },
                                label = "Search Manufacturer or Model",
                                placeholder = "e.g. Hyundai Ioniq 5, Tata Nexon, Ather 450X, Royal Enfield"
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Manufacturer (${selectedCategory.label})", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(8.dp))

                            val q = catalogQuery.trim().lowercase()
                            val filteredMfrs = remember(manufacturers, q) {
                                if (q.isBlank()) manufacturers
                                else manufacturers.filter { m ->
                                    m.name.lowercase().contains(q) || m.models.any { it.name.lowercase().contains(q) }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(filteredMfrs) { mfr ->
                                    val chosen = !isCustomManufacturer && brand.equals(mfr.name, ignoreCase = true)
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            MicroHaptics.slotSelect(haptic)
                                            isCustomManufacturer = false
                                            brand = mfr.name
                                            if (mfr.models.none { it.name.equals(model, true) }) {
                                                model = ""
                                                variant = ""
                                            }
                                        },
                                        label = { Text(mfr.name, maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.accentLime,
                                            selectedLabelColor = Color(0xFF0B1120)
                                        )
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = isCustomManufacturer,
                                        onClick = {
                                            isCustomManufacturer = true
                                        },
                                        label = { Text("Other (Custom)", maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.primaryBlue,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            val matchedMfr = manufacturers.firstOrNull { it.name.equals(brand, ignoreCase = true) }
                            if (!isCustomManufacturer && matchedMfr != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Select Model", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Spacer(modifier = Modifier.height(8.dp))
                                val filteredModels = matchedMfr.models.filter {
                                    q.isBlank() || it.name.lowercase().contains(q) || matchedMfr.name.lowercase().contains(q)
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(filteredModels) { entry ->
                                        val chosen = model.equals(entry.name, ignoreCase = true)
                                        FilterChip(
                                            selected = chosen,
                                            onClick = {
                                                MicroHaptics.slotSelect(haptic)
                                                model = entry.name
                                                VehicleDesignId.fromKey(entry.designId)?.let { mapped ->
                                                    selectedDesignId = mapped
                                                }
                                                entry.fuels.firstOrNull()?.let { f -> fuelType = f.uppercase() }
                                                variant = entry.variants.firstOrNull().orEmpty()
                                            },
                                            label = { Text(entry.name, maxLines = 1, softWrap = false) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.accentLime,
                                                selectedLabelColor = Color(0xFF0B1120)
                                            )
                                        )
                                    }
                                }

                                val matchedModel = matchedMfr.models.firstOrNull { it.name.equals(model, ignoreCase = true) }
                                if (matchedModel != null && matchedModel.variants.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Variant (Optional)", style = MaterialTheme.typography.titleSmall, color = colors.secondaryText)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(matchedModel.variants) { vName ->
                                            FilterChip(
                                                selected = variant.equals(vName, ignoreCase = true),
                                                onClick = { variant = vName },
                                                label = { Text(vName, maxLines = 1, softWrap = false) }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            ParkWiseCard {
                                Text("Confirm or Customise Details", style = MaterialTheme.typography.titleSmall, color = colors.secondaryText)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    ParkWiseTextField(
                                        value = brand,
                                        onValueChange = { brand = it },
                                        label = "Manufacturer",
                                        placeholder = "Hyundai / Tata / Ather",
                                        modifier = Modifier.weight(1f)
                                    )
                                    ParkWiseTextField(
                                        value = model,
                                        onValueChange = { model = it },
                                        label = "Model",
                                        placeholder = "Ioniq 5 / 450X",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                ParkWiseTextField(
                                    value = variant,
                                    onValueChange = { variant = it },
                                    label = "Variant / Trim (Optional)",
                                    placeholder = "e.g. RWD Long Range / Empowered+ / Pro"
                                )
                            }
                        }

                        // ==============================================================
                        // STEP 3: COLOUR, FUEL TYPE, OPTIONAL EV DETAILS, NICKNAME & PHOTO
                        // ==============================================================
                        2 -> {
                            ParkWiseCard(elevated = true) {
                                VehicleStudioVisual(
                                    vehicle = previewVehicleModel,
                                    angle = VehicleAngle.FRONT_3Q,
                                    overridePaintColor = activePaint,
                                    overrideIsMatte = activeIsMatte,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Paint: $selectedColorName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentLimeOnSurface
                                    )
                                    Text(
                                        text = fuelType.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.secondaryText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 19 Named Finishes + Custom Colour Picker
                            ParkWiseCard {
                                Text("Exterior Body Colour (20 options)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(VehiclePaintCatalog.swatches) { swatch ->
                                        val chosen = selectedColorName.equals(swatch.name, ignoreCase = true)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(58.dp)
                                                .clickable {
                                                    MicroHaptics.slotSelect(haptic)
                                                    selectedColorName = swatch.name
                                                    customColorHex = swatch.hex
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch.color)
                                                    .border(
                                                        width = if (chosen) 2.5.dp else 1.dp,
                                                        color = if (chosen) colors.accentLime else colors.border,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (chosen) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = if (swatch.name.contains("White") || swatch.name.contains("Silver") || swatch.name.contains("Yellow") || swatch.name.contains("Lime")) Color(0xFF0B1120) else Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = swatch.name.substringBefore(" "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (chosen) colors.accentLimeOnSurface else colors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    item {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(58.dp)
                                                .clickable { showCustomColorDialog = true }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.elevatedCard)
                                                    .border(1.5.dp, colors.accentLime, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Colorize, contentDescription = "Custom colour", tint = colors.accentLimeOnSurface, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Custom", style = MaterialTheme.typography.labelSmall, color = colors.accentLimeOnSurface)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Fuel / Powertrain Type", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("PETROL", "DIESEL", "ELECTRIC", "CNG", "HYBRID", "OTHER")) { fuel ->
                                        FilterChip(
                                            selected = fuelType.equals(fuel, ignoreCase = true),
                                            onClick = {
                                                MicroHaptics.slotSelect(haptic)
                                                fuelType = fuel
                                            },
                                            label = { Text(fuel.lowercase().replaceFirstChar { it.uppercase() }) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.accentLime,
                                                selectedLabelColor = Color(0xFF0B1120)
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                ParkWiseTextField(
                                    value = nickname,
                                    onValueChange = { nickname = it },
                                    label = "Vehicle Nickname (Optional)",
                                    placeholder = "e.g. Daily Cruiser, Office EV, Weekend Ride"
                                )
                            }

                            // Section 12: Optional EV Details (only shown for Electric fuel — never fabricated)
                            if (fuelType.equals("ELECTRIC", ignoreCase = true)) {
                                Spacer(modifier = Modifier.height(12.dp))
                                ParkWiseCard {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.accentLimeOnSurface, modifier = Modifier.size(18.dp))
                                        Text("Optional EV Preferences", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                    }
                                    Text(
                                        text = "Used to highlight compatible EV charging hubs on the map.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Connector Type", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("CCS2", "Type 2", "Ather Grid", "CHAdeMO", "15A Socket")) { conn ->
                                            FilterChip(
                                                selected = connectorType.equals(conn, ignoreCase = true),
                                                onClick = { connectorType = conn },
                                                label = { Text(conn) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        ParkWiseTextField(
                                            value = batteryCapacityInput,
                                            onValueChange = { v -> batteryCapacityInput = v.filter { it.isDigit() || it == '.' } },
                                            label = "Battery (kWh)",
                                            placeholder = "Optional",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ParkWiseTextField(
                                            value = chargingSpeed,
                                            onValueChange = { chargingSpeed = it },
                                            label = "Preferred Speed",
                                            placeholder = "DC Fast / AC",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ParkWiseTextField(
                                        value = chargingNetwork,
                                        onValueChange = { chargingNetwork = it },
                                        label = "Preferred Charging Network (Optional)",
                                        placeholder = "e.g. Tata Power EZ, Statiq, Ather Grid"
                                    )
                                }
                            }

                            // Section 10: Custom Vehicle Photo (Private Local Storage)
                            Spacer(modifier = Modifier.height(12.dp))
                            ParkWiseCard {
                                Text("Custom Vehicle Photo (Optional)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Text(
                                    text = "Stored privately on this device. Uses studio illustration by default.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Gallery", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { cameraCapture.launch(null) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Camera", maxLines = 1)
                                    }
                                }
                                if (!customPhotoPath.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = {
                                            VehiclePhotoStorage.deletePhoto(customPhotoPath)
                                            customPhotoPath = null
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.error)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Remove Photo & Use Studio Illustration", color = colors.error)
                                    }
                                }
                            }
                        }

                        // ==============================================================
                        // STEP 4: REGISTRATION NUMBER, LIVE DIGITAL RC CARD & SAVE
                        // ==============================================================
                        else -> {
                            DigitalVehicleRegistrationCard(
                                vehicle = previewVehicleModel,
                                overridePaintColor = activePaint,
                                overrideIsMatte = activeIsMatte
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            ParkWiseCard {
                                ParkWiseTextField(
                                    value = regNumber,
                                    onValueChange = {
                                        regNumber = it.uppercase()
                                        saveButtonState = ActionButtonState.IDLE
                                        vehicleViewModel.clearMessages()
                                    },
                                    label = "Registration Number (Indian Format)",
                                    placeholder = "TN 01 AB 1234",
                                    isError = (normalizedPlate.isNotEmpty() && !plateFormatValid) || isDuplicate,
                                    supportingText = when {
                                        isDuplicate -> "This registration number is already saved in your garage."
                                        normalizedPlate.isNotEmpty() && !plateFormatValid -> "Use State (TN01AB1234) or BH-series (22BH1234AA) format."
                                        else -> "Displayed as ${IndianPlateFormatter.formatForDisplay(normalizedPlate.ifBlank { "TN01AB1234" })} — Stored normalized for ANPR."
                                    }
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Set as Default Vehicle", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                        Text(
                                            text = "Pre-selected for quick bay reservations & permits",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                    SquashToggleSwitch(
                                        checked = isDefault,
                                        onCheckedChange = { isDefault = it }
                                    )
                                }

                                if (state.error != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ErrorMessage(message = state.error!!)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Wizard Footer Navigation Bar
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStep > 0) {
                OutlinedButton(
                    onClick = { currentStep-- },
                    shape = ParkWiseDimens.ButtonShape,
                    modifier = Modifier.height(ParkWiseDimens.PrimaryButtonHeight)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back")
                }
            }
            if (currentStep < 3) {
                val canAdvance = when (currentStep) {
                    1 -> brand.isNotBlank() || model.isNotBlank()
                    else -> true
                }
                ParkWiseButton(
                    text = "Continue",
                    enabled = canAdvance,
                    useLimeAccent = true,
                    onClick = {
                        MicroHaptics.slotSelect(haptic)
                        currentStep++
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                ProgressActionButton(
                    text = if (editing != null) "Save Changes" else "Save to My Garage",
                    state = if (state.isLoading) ActionButtonState.LOADING else saveButtonState,
                    enabled = plateFormatValid && !isDuplicate && (brand.isNotBlank() || model.isNotBlank()),
                    useLimeAccent = true,
                    successText = "Saved!",
                    errorTriggerKey = errorShakeKey,
                    onClick = {
                        saveButtonState = ActionButtonState.LOADING
                        val combinedName = listOf(brand.trim(), model.trim()).filter { it.isNotEmpty() }.joinToString(" ")
                        val backendType = if (isElectric && selectedCategory == VehicleCategoryGroup.CAR) "EV" else selectedCategory.backendType
                        vehicleViewModel.addVehicle(
                            vehicleType = backendType,
                            registrationNumber = regNumber,
                            vehicleName = combinedName,
                            isDefault = isDefault,
                            brand = brand.trim(),
                            model = model.trim(),
                            color = selectedColorName,
                            nickname = nickname.trim(),
                            bodyType = selectedDesignId.name,
                            variant = variant.trim(),
                            fuelType = fuelType,
                            connectorType = if (isElectric) connectorType else "ANY",
                            batteryCapacityKwh = if (isElectric) batteryCapacityInput.toDoubleOrNull() else null,
                            preferredChargingSpeed = if (isElectric) chargingSpeed.trim() else "",
                            preferredChargingNetwork = if (isElectric) chargingNetwork.trim() else "",
                            customColorHex = customColorHex ?: VehiclePaintCatalog.colorToHex(activePaint),
                            customPhotoPath = customPhotoPath,
                            onSuccess = {
                                saveButtonState = ActionButtonState.SUCCESS
                                onVehicleSaved()
                            }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Custom HSL Colour Picker Dialog (Section 4)
    if (showCustomColorDialog) {
        CustomPaintPickerDialog(
            initialColor = activePaint,
            onDismiss = { showCustomColorDialog = false },
            onApply = { pickedColor ->
                val hex = VehiclePaintCatalog.colorToHex(pickedColor)
                selectedColorName = "Custom ($hex)"
                customColorHex = hex
                showCustomColorDialog = false
            }
        )
    }

    if (showDiscardHomeDialog) {
        ConfirmationDialog(
            title = "Discard Unsaved Vehicle?",
            message = "You have unsaved vehicle details. Returning to Home will discard these entries. Your existing bookings stay intact.",
            confirmText = "Return Home",
            dismissText = "Keep Editing",
            onConfirm = {
                showDiscardHomeDialog = false
                vehicleViewModel.startEditing(null)
                navigateHome?.invoke()
            },
            onDismiss = { showDiscardHomeDialog = false }
        )
    }
}

private fun stepTitle(step: Int): String = when (step) {
    0 -> "Vehicle Type"
    1 -> "Select Model"
    2 -> "Customise"
    else -> "Registration"
}

private fun representativeDesignFor(group: VehicleCategoryGroup): VehicleDesignId = when (group) {
    VehicleCategoryGroup.CAR -> VehicleDesignId.ELECTRIC_CROSSOVER
    VehicleCategoryGroup.MOTORCYCLE -> VehicleDesignId.SPORTS_MOTORCYCLE
    VehicleCategoryGroup.SCOOTER -> VehicleDesignId.ELECTRIC_SCOOTER
    VehicleCategoryGroup.AUTO_RICKSHAW -> VehicleDesignId.AUTO_RICKSHAW
    VehicleCategoryGroup.COMMERCIAL -> VehicleDesignId.DELIVERY_TRUCK
    VehicleCategoryGroup.BICYCLE -> VehicleDesignId.ELECTRIC_BICYCLE
}

@Composable
private fun WizardStepperBar(
    currentStep: Int,
    onSelectStep: (Int) -> Unit
) {
    val colors = ParkWiseTheme.colors
    val labels = listOf("Type", "Vehicle", "Style", "Plate")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { idx, label ->
            val done = idx < currentStep
            val active = idx == currentStep
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                shape = RoundedCornerShape(10.dp),
                color = when {
                    active -> colors.accentLime
                    done -> colors.primaryBlue.copy(alpha = 0.22f)
                    else -> colors.cardBackground
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        active -> colors.accentLime
                        done -> colors.primaryBlue
                        else -> colors.border
                    }
                ),
                onClick = { onSelectStep(idx) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (done) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.accentLimeOnSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = "${idx + 1}. $label",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color(0xFF0B1120) else colors.primaryText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomPaintPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit
) {
    val colors = ParkWiseTheme.colors
    var red by remember { mutableFloatStateOf(initialColor.red) }
    var green by remember { mutableFloatStateOf(initialColor.green) }
    var blue by remember { mutableFloatStateOf(initialColor.blue) }
    val preview = Color(red, green, blue, 1f)
    val hex = VehiclePaintCatalog.colorToHex(preview)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = { Text("Custom Exterior Paint", color = colors.primaryText) },
        text = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(preview)
                            .border(2.dp, colors.accentLime, CircleShape)
                    )
                    Column {
                        Text(hex, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                        Text("Applies only to painted body panels", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Red (${(red * 255).toInt()})", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                Slider(value = red, onValueChange = { red = it })
                Text("Green (${(green * 255).toInt()})", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                Slider(value = green, onValueChange = { green = it })
                Text("Blue (${(blue * 255).toInt()})", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                Slider(value = blue, onValueChange = { blue = it })
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(preview) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentLime, contentColor = Color(0xFF0B1120))
            ) {
                Text("Apply Paint", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.secondaryText) }
        }
    )
}

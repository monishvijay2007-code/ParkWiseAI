package com.example.parkwiseai.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.ParkWiseFormatters
import com.example.parkwiseai.utils.QRCodeGenerator

@Composable
fun ParkWiseCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ParkWiseTheme.colors
    val cardModifier = modifier
        .fillMaxWidth()
        .coloredShadow(colors.border.copy(alpha = 0.28f), 2.dp, ParkWiseDimens.CardShape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Surface(
        modifier = cardModifier,
        shape = ParkWiseDimens.CardShape,
        color = if (elevated) colors.elevatedCard else colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun AvailabilityBadge(
    available: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val ratio = if (total > 0) available.toFloat() / total else 0f
    val accent = when {
        available <= 0 -> colors.error
        ratio < 0.25f -> colors.warning
        else -> colors.success
    }
    val text = if (available <= 0) "FULL" else "$available / $total OPEN"
    Row(
        modifier = modifier
            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(50))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (available <= 0) Icons.Rounded.Block else Icons.Rounded.LocalParking,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            color = accent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.32f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PriceCard(
    title: String,
    amountInr: Double,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val colors = ParkWiseTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) colors.primaryBlue.copy(alpha = 0.16f) else colors.secondaryBackground,
        border = BorderStroke(1.dp, if (highlight) colors.primaryBlue else colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
            }
            Text(
                text = ParkWiseFormatters.formatInr(amountInr),
                style = ParkWiseTypography.tabularPrice.copy(fontSize = 20.sp),
                color = if (highlight) colors.accentLimeOnSurface else colors.primaryText
            )
        }
    }
}

@Composable
fun ParkWiseSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = ParkWiseTheme.strings.searchPlaceholder,
    modifier: Modifier = Modifier,
    onFilterClick: (() -> Unit)? = null,
    filterCount: Int = 0,
    readOnlyClick: (() -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    if (readOnlyClick != null) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = readOnlyClick),
            shape = RoundedCornerShape(16.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primaryBlue)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.secondaryText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Rounded.Tune, contentDescription = "Filter", tint = colors.secondaryText)
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(placeholder, color = colors.secondaryText, style = MaterialTheme.typography.bodyLarge)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primaryBlue)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.secondaryText)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardBackground,
                    unfocusedContainerColor = colors.cardBackground,
                    focusedBorderColor = colors.primaryBlue,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.accentLime
                )
            )
            if (onFilterClick != null) {
                BadgedBox(
                    badge = {
                        if (filterCount > 0) {
                            Badge(containerColor = colors.accentLime, contentColor = Color(0xFF0B1120)) {
                                Text("$filterCount", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                ) {
                    IconButton(
                        onClick = onFilterClick,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.cardBackground)
                            .border(1.dp, if (filterCount > 0) colors.primaryBlue else colors.border, RoundedCornerShape(16.dp))
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Filters", tint = colors.primaryText)
                    }
                }
            }
        }
    }
}

@Composable
fun LoadingSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 112.dp,
    count: Int = 3
) {
    val colors = ParkWiseTheme.colors
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alpha"
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(ParkWiseDimens.CardShape)
                    .background(colors.elevatedCard.copy(alpha = alpha))
            )
        }
    }
}

@Composable
fun OfflineBanner(
    message: String = ParkWiseTheme.strings.offlineNotice,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.warning.copy(alpha = 0.16f))
            .border(1.dp, colors.warning.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = message, style = MaterialTheme.typography.labelSmall, color = colors.warning)
    }
}

@Composable
fun DemoModeBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.primaryBlue.copy(alpha = 0.14f))
            .border(1.dp, colors.primaryBlue.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Science, contentDescription = null, tint = colors.accentLimeOnSurface, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Demo Mode — Simulated Chennai parking, pricing and checkout data",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primaryText
        )
    }
}

@Composable
fun CountdownTimer(
    formattedTime: String,
    progress: Float,
    label: String = "Remaining",
    isLowWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val ringColor = if (isLowWarning) colors.warning else colors.accentLime
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "timer_sweep"
    )

    Box(modifier = modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = colors.elevatedCard,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(colors.primaryBlue, ringColor, colors.primaryBlue)),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formattedTime,
                style = ParkWiseTypography.tabularTimer,
                color = if (isLowWarning) colors.warning else colors.primaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isLowWarning) "Expiring Soon" else "Session Live",
                style = MaterialTheme.typography.labelSmall,
                color = ringColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun QRCodeCard(
    payload: String,
    permitCode: String,
    vehiclePlate: String,
    slotCode: String,
    gateNumber: String,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val bitmap = remember(payload) { QRCodeGenerator.generateQrBitmap(payload, sizePx = 680) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mandatory pure white quiet zone for high-reliability optical QR scanners
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Scannable QR Permit $permitCode",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("QR unavailable", color = Color.Black)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(permitCode, style = MaterialTheme.typography.titleLarge, color = colors.primaryText, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("$vehiclePlate, Slot $slotCode, $gateNumber", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun RatingComponent(
    rating: Int,
    onRatingChange: ((Int) -> Unit)? = null,
    starSize: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            val filled = i <= rating
            Icon(
                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = "$i Stars",
                tint = if (filled) colors.warning else colors.secondaryText.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(starSize)
                    .then(
                        if (onRatingChange != null) Modifier.clickable { onRatingChange(i) } else Modifier
                    )
            )
        }
    }
}

@Composable
fun ThemeSelector(
    selectedMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ThemeMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val icon = when (mode) {
                ThemeMode.DARK -> Icons.Rounded.DarkMode
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(mode) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) colors.primaryBlue.copy(alpha = 0.18f) else colors.secondaryBackground,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primaryBlue else colors.border)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(icon, contentDescription = mode.label, tint = if (selected) colors.primaryBlue else colors.secondaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.primaryText else colors.secondaryText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationCard(
    notification: AppNotification,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val icon = when (notification.category.uppercase()) {
        "PERMIT" -> Icons.Rounded.QrCode2
        "PAYMENT" -> Icons.AutoMirrored.Rounded.ReceiptLong
        "QUEUE" -> Icons.Rounded.Schedule
        "AI" -> Icons.Rounded.Insights
        "SECURITY" -> Icons.Rounded.Shield
        else -> Icons.Rounded.LocalParking
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(ParkWiseDimens.CardShape)
            .clickable(onClick = onClick),
        shape = ParkWiseDimens.CardShape,
        color = if (!notification.isRead) colors.elevatedCard else colors.cardBackground,
        border = BorderStroke(1.dp, if (!notification.isRead) colors.primaryBlue.copy(alpha = 0.4f) else colors.border)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!notification.isRead) colors.accentLimeOnSurface else colors.mutedText,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    if (!notification.isRead) {
                        Text(
                            text = "Unread",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentLimeOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText
                )
                if (notification.createdAt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = notification.createdAt.replace("T", " ").take(16),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

@Composable
fun AIRecommendationCard(
    slot: RecommendedSlot,
    badgeLabel: String,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    ParkWiseCard(modifier = modifier, elevated = true, onClick = onSelect) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusChip(label = badgeLabel, color = colors.accentLimeOnSurface, icon = Icons.Rounded.LocalParking)
            Text(
                text = ParkWiseFormatters.formatInrPerHour(slot.hourlyRate),
                style = ParkWiseTypography.tabularPrice.copy(fontSize = 16.sp),
                color = colors.primaryText
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(slot.locationName, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Slot ${slot.slotCode} (${slot.floorName}), ${slot.walkingDistanceMeters} m walk, ${ParkWiseFormatters.formatCount(slot.availableSpaces, "open bay")}",
            style = ParkWiseTypography.technicalCode.copy(fontSize = 12.5.sp),
            color = colors.secondaryText
        )
        if (slot.reason.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            HangingQuoteText(
                text = slot.reason,
                style = MaterialTheme.typography.bodySmall,
                color = colors.primaryBlue,
                quoteColor = colors.accentLimeOnSurface
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    icon: ImageVector = Icons.Rounded.LocalParking,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    ParkWiseCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.primaryText, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                ParkWiseButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) = ErrorMessage(message = message, modifier = modifier, onRetry = onRetry)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    currentFilters: ParkingFilters,
    onApply: (ParkingFilters) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    var draft by remember(currentFilters) { mutableStateOf(currentFilters) }

    ParkWiseBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Quick Filters", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
            TextButton(onClick = {
                draft = ParkingFilters()
                onReset()
            }) {
                Text("Reset", color = colors.error, maxLines = 1, softWrap = false)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Max Price: ${ParkWiseFormatters.formatInrPerHour(draft.maxPrice.toDouble())}",
            style = ParkWiseTypography.tabularPrice.copy(fontSize = 16.sp),
            color = colors.primaryText
        )
        Slider(
            value = draft.maxPrice,
            onValueChange = { draft = draft.copy(maxPrice = it) },
            valueRange = 20f..150f
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = draft.availableOnly,
                onClick = { draft = draft.copy(availableOnly = !draft.availableOnly) },
                label = { Text("Open Now", maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = draft.evChargingOnly,
                onClick = { draft = draft.copy(evChargingOnly = !draft.evChargingOnly) },
                label = { Text("EV Charging", maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = draft.coveredOnly,
                onClick = { draft = draft.copy(coveredOnly = !draft.coveredOnly) },
                label = { Text("Covered", maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = draft.open24HoursOnly,
                onClick = { draft = draft.copy(open24HoursOnly = !draft.open24HoursOnly) },
                label = { Text("Open 24h", maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = draft.accessibleOnly,
                onClick = { draft = draft.copy(accessibleOnly = !draft.accessibleOnly) },
                label = { Text("Accessible", maxLines = 1, softWrap = false) }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        ParkWiseButton(
            text = "Apply Quick Filters",
            useLimeAccent = true,
            onClick = {
                onApply(draft)
                onDismiss()
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

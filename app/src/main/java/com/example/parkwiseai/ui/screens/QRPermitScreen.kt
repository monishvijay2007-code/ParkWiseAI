package com.example.parkwiseai.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.PermitViewModel

/**
 * Screen 33: QR Entry Pass — High-contrast ZXing QR with white quiet zone, backend-issued payload,
 * hardware screen brightness boost toggle, offline cached display & expiry status.
 */
@Composable
fun QRPermitScreen(
    permitViewModel: PermitViewModel,
    onViewSession: () -> Unit,
    onPermitDetails: () -> Unit,
    onOpenWallet: () -> Unit = {},
    onFindParking: () -> Unit = {},
    onBack: () -> Unit,
    bottomNavClearance: Dp = 120.dp
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val state by permitViewModel.uiState.collectAsStateWithLifecycle()
    // Prioritize an active (non-cancelled, non-expired) permit when opened from the centre QR Pass button
    val permit = state.selectedPermit?.takeIf { it.status.equals("ACTIVE", ignoreCase = true) }
        ?: state.permits.firstOrNull { it.status.equals("ACTIVE", ignoreCase = true) }
        ?: state.selectedPermit
        ?: state.permits.firstOrNull()
    var maxBrightness by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        permitViewModel.loadPermits()
    }

    // Boost screen brightness cleanly while QR pass is visible; restore original brightness on exit
    DisposableEffect(maxBrightness) {
        val window = (context as? Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null && maxBrightness) {
            val lp = window.attributes
            lp.screenBrightness = 1.0f
            window.attributes = lp
        }
        onDispose {
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = prevBrightness
                window.attributes = lp
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = bottomNavClearance)
    ) {
        ParkWiseTopBar(
            title = "QR Entry Pass",
            subtitle = "Present at entrance barrier or officer handheld scanner",
            onBackClick = onBack,
            trailing = {
                IconButton(onClick = { maxBrightness = !maxBrightness }) {
                    Icon(
                        Icons.Rounded.BrightnessHigh,
                        contentDescription = "Brightness boost",
                        tint = if (maxBrightness) colors.accentLimeOnSurface else colors.secondaryText
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (state.isOfflineCache) {
            OfflineBanner("Offline cached permit — cryptographically signed on ${permit?.syncedAt?.take(16) ?: "last sync"}")
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (permit == null) {
            EmptyState(
                title = "No Active QR Permit",
                description = "Book a parking bay or issue a digital permit from your Permit Wallet to generate a scannable entry pass.",
                actionLabel = "Explore Parking",
                onAction = onFindParking
            )
            Spacer(modifier = Modifier.height(12.dp))
            SecondaryButton(
                text = "Open Permit Wallet",
                leadingIcon = Icons.Rounded.Badge,
                onClick = onOpenWallet
            )
        } else {
            if (permit.status.equals("CANCELLED", ignoreCase = true) || permit.status.equals("REVOKED", ignoreCase = true)) {
                OfflineBanner("This permit has been invalidated because the reservation was cancelled.")
                Spacer(modifier = Modifier.height(12.dp))
            }

            val payload = permit.qrPayload.ifBlank {
                "PARKWISE|${permit.permitCode}|${permit.vehicleRegistration}|${permit.slotCode}|${permit.validUntil}"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(status = permit.status)
                Text(
                    text = if (maxBrightness) "Brightness Boost ON" else "Auto Brightness",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            QRCodeCard(
                payload = payload,
                permitCode = permit.permitCode,
                vehiclePlate = permit.vehicleRegistration,
                slotCode = permit.slotCode,
                gateNumber = permit.gateNumber
            )

            Spacer(modifier = Modifier.height(14.dp))

            ParkWiseCard {
                Text(permit.locationName, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Floor: ${permit.floorName}, Type: ${permit.permitType}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Valid until: ${permit.validUntil.replace("T", " ").take(16)}", style = MaterialTheme.typography.bodySmall, color = colors.accentLimeOnSurface)
            }

            Spacer(modifier = Modifier.height(18.dp))

            ParkWiseButton(
                text = "Open Active Parking Session",
                useLimeAccent = true,
                leadingIcon = Icons.Rounded.Timer,
                onClick = onViewSession
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SecondaryButton(
                    text = "Permit Details",
                    leadingIcon = Icons.Rounded.Info,
                    onClick = onPermitDetails,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "All Permits",
                    leadingIcon = Icons.Rounded.Badge,
                    onClick = onOpenWallet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

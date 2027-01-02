package com.example.parkwiseai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Screen 11: Location Permission — Explains GPS benefits, requests runtime permission, and offers manual area picker.
 */
@Composable
fun LocationPermissionScreen(
    selectedCity: String,
    onCitySelected: (String) -> Unit,
    onPermissionResult: (Boolean) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var deniedNotice by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        granted = ok
        deniedNotice = !ok
        onPermissionResult(ok)
        if (ok) onContinue()
    }

    val areas = listOf(
        "Velachery, Chennai",
        "Anna Nagar, Chennai",
        "T. Nagar, Chennai",
        "Marina Beach, Chennai",
        "Chennai Central",
        "Saveetha University"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 20.dp)
    ) {
        AppLogo(badgeText = "LOCATION")
        Spacer(modifier = Modifier.height(24.dp))

        ParkWiseCard(elevated = true) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(colors.primaryBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = colors.accentLimeOnSurface,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Enable Live Location", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "GPS helps ParkWise AI find the nearest open bays, estimate walking and driving times, and guide you straight to the parking entrance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText
                )

                if (deniedNotice) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OfflineBanner(message = "Location permission was denied. Select your preferred area manually below — all parking features remain available.")
                }

                Spacer(modifier = Modifier.height(20.dp))
                ParkWiseButton(
                    text = if (granted) "Location Active — Continue" else "Enable GPS Location",
                    useLimeAccent = true,
                    leadingIcon = Icons.Rounded.LocationOn,
                    onClick = {
                        if (granted) onContinue()
                        else launcher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Or choose your Chennai area manually", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
        Spacer(modifier = Modifier.height(10.dp))

        areas.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { area ->
                    val isSelected = selectedCity.equals(area, ignoreCase = true)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = ParkWiseDimens.ChipShape,
                        color = if (isSelected) colors.primaryBlue.copy(alpha = 0.18f) else colors.cardBackground,
                        border = BorderStroke(1.dp, if (isSelected) colors.primaryBlue else colors.border),
                        onClick = { onCitySelected(area) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Place,
                                contentDescription = null,
                                tint = if (isSelected) colors.accentLimeOnSurface else colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(area, style = MaterialTheme.typography.labelSmall, color = colors.primaryText, maxLines = 1)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        SecondaryButton(text = "Continue with Manual Location", onClick = onContinue)
    }
}

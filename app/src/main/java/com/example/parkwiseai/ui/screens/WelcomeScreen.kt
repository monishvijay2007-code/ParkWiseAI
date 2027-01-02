package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Screen 05: Welcome Screen — Clean vehicle presentation, Sign In, Create Account,
 * Officer Login & Demo Mode toggle.
 */
@Composable
fun WelcomeScreen(
    onSignIn: () -> Unit,
    onCreateAccount: () -> Unit,
    onOfficerSignIn: () -> Unit,
    demoModeEnabled: Boolean = false,
    onToggleDemoMode: (Boolean) -> Unit = {}
) {
    val colors = ParkWiseTheme.colors
    val strings = ParkWiseTheme.strings

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 20.dp)
        ) {
            AppLogo()

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Manage parking and digital permits",
                style = MaterialTheme.typography.displaySmall,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryText
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clean vehicle preview surface (no nested badges, sparkles, or glowing gradient wash)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ParkWiseDimens.CardShape,
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    HeroVehicleIllustration(
                        vehicleType = "EV",
                        bodyColor = colors.primaryBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Chennai parking locations and digital gate access",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Optional Demo Mode disclosure toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.secondaryBackground,
                border = BorderStroke(1.dp, if (demoModeEnabled) colors.accentLime else colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, tint = colors.accentLimeOnSurface)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Presentation Demo Mode", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text(
                                text = "Use simulated Chennai locations without the backend server",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                    SquashToggleSwitch(
                        checked = demoModeEnabled,
                        onCheckedChange = onToggleDemoMode
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            ParkWiseButton(
                text = strings.signIn,
                onClick = onSignIn,
                useLimeAccent = true,
                leadingIcon = Icons.AutoMirrored.Rounded.Login
            )

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryButton(
                text = strings.createAccount,
                onClick = onCreateAccount,
                leadingIcon = Icons.Rounded.PersonAdd
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Separate Officer Portal navigation row
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border),
                onClick = onOfficerSignIn
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.primaryBlue)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.officerSignIn, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text("Authorized gate and permit verification staff", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.secondaryText)
                }
            }
        }
    }
}

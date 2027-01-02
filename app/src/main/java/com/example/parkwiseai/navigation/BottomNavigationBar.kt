package com.example.parkwiseai.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.parkwiseai.ui.components.ParkWiseFloatingNavigationBar
import com.example.parkwiseai.ui.components.ParkWiseNavItem
import com.example.parkwiseai.ui.theme.ParkWiseTheme

data class BottomNavItem(
    val label: String,
    val route: String,
    val icon: ImageVector,
    val isCenterProminent: Boolean = false
)

@Composable
fun DriverBottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onHomeReselected: () -> Unit = {}
) {
    val strings = ParkWiseTheme.strings

    val items = listOf(
        ParkWiseNavItem(Screen.Home.route, strings.navHome, Icons.Rounded.Home),
        ParkWiseNavItem(Screen.FindParking.route, strings.navExplore, Icons.Rounded.Explore),
        ParkWiseNavItem(Screen.QRPermit.route, strings.navQrPass, Icons.Rounded.QrCode2),
        ParkWiseNavItem(Screen.MyBookings.route, strings.navBookings, Icons.Rounded.CalendarMonth),
        ParkWiseNavItem(Screen.Profile.route, strings.navProfile, Icons.Rounded.Person)
    )

    val selectedIndex = when (currentRoute) {
        Screen.Home.route -> 0
        Screen.FindParking.route -> 1
        Screen.QRPermit.route, Screen.MyPermits.route -> 2
        Screen.MyBookings.route -> 3
        Screen.Profile.route -> 4
        else -> 0
    }

    ParkWiseFloatingNavigationBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = { item -> onNavigate(item.id) },
        onReselect = { item ->
            if (item.id == Screen.Home.route) {
                onHomeReselected()
            }
        }
    )
}

@Composable
fun SecurityBottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onExitOfficer: () -> Unit = {}
) {
    val strings = ParkWiseTheme.strings

    val items = listOf(
        ParkWiseNavItem(Screen.GateDashboard.route, strings.navDashboard, Icons.Rounded.Dashboard),
        ParkWiseNavItem(Screen.ScanPermit.route, strings.navScanner, Icons.Rounded.QrCodeScanner, subtleLimeAccent = true),
        ParkWiseNavItem(Screen.ReviewAlert.route, strings.navAlerts, Icons.Rounded.WarningAmber),
        ParkWiseNavItem(Screen.OfficerAccount.route, strings.navAccount, Icons.Rounded.Badge)
    )

    val selectedIndex = when (currentRoute) {
        Screen.GateDashboard.route -> 0
        Screen.ScanPermit.route -> 1
        Screen.ReviewAlert.route -> 2
        Screen.OfficerAccount.route -> 3
        else -> 0
    }

    ParkWiseFloatingNavigationBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = { item -> onNavigate(item.id) }
    )
}

@Composable
fun ParkWiseBottomBar(
    isOfficer: Boolean,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onHomeReselected: () -> Unit = {},
    onExitOfficer: () -> Unit = {}
) {
    if (isOfficer) {
        SecurityBottomNavigationBar(currentRoute, onNavigate, onExitOfficer)
    } else {
        DriverBottomNavigationBar(currentRoute, onNavigate, onHomeReselected)
    }
}

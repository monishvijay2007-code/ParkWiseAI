package com.example.parkwiseai.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.*

data class BottomNavItem(
    val label: String,
    val route: String,
    val icon: ImageVector
)

val driverBottomNavItems = listOf(
    BottomNavItem("Home", Screen.Home.route, Icons.Default.Home),
    BottomNavItem("Find", Screen.FindParking.route, Icons.Default.Search),
    BottomNavItem("Permits", Screen.MyPermits.route, Icons.Default.QrCode2),
    BottomNavItem("Bookings", Screen.MyBookings.route, Icons.Default.CalendarMonth),
    BottomNavItem("Profile", Screen.Profile.route, Icons.Default.Person)
)

val securityBottomNavItems = listOf(
    BottomNavItem("Desk", Screen.GateDashboard.route, Icons.Default.Dashboard),
    BottomNavItem("Scan", Screen.ScanPermit.route, Icons.Default.QrCodeScanner),
    BottomNavItem("Review", Screen.ReviewAlert.route, Icons.Default.WarningAmber),
    BottomNavItem("Exit", "officer_logout", Icons.Default.Logout)
)

@Composable
fun DriverBottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = PureWhite,
        tonalElevation = 6.dp
    ) {
        driverBottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryBlue,
                    selectedTextColor = PrimaryBlue,
                    indicatorColor = LightPurple,
                    unselectedIconColor = SecondaryText,
                    unselectedTextColor = SecondaryText
                )
            )
        }
    }
}

@Composable
fun SecurityBottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onExitOfficer: () -> Unit
) {
    NavigationBar(
        containerColor = PrimaryNavy,
        tonalElevation = 6.dp
    ) {
        securityBottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (item.route == "officer_logout") onExitOfficer()
                    else onNavigate(item.route)
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryNavy,
                    selectedTextColor = LimeGreen,
                    indicatorColor = LimeGreen,
                    unselectedIconColor = SubtitleLight,
                    unselectedTextColor = SubtitleLight
                )
            )
        }
    }
}

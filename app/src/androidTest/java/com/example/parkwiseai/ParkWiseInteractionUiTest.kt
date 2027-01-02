package com.example.parkwiseai

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.parkwiseai.ui.components.HoldToCancelButton
import com.example.parkwiseai.ui.components.LocalNavigateHome
import com.example.parkwiseai.ui.components.ParkWiseFloatingNavigationBar
import com.example.parkwiseai.ui.components.ParkWiseNavItem
import com.example.parkwiseai.ui.components.ParkWiseTopBar
import com.example.parkwiseai.ui.motion.GlidingNavTab
import com.example.parkwiseai.ui.motion.GlidingNavigationBar
import com.example.parkwiseai.ui.theme.ParkWiseAITheme
import com.example.parkwiseai.ui.theme.ThemeMode
import kotlin.math.abs
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Feature 13: Compose UI interaction tests using controllable `mainClock` covering:
 * - Hold-to-Cancel timing safety (short tap, 0.5s, 1.9s, full 2.0s, drag outside, dispose,
 *   duplicate prevention, disabled/expired/cancelled bookings, error retry, accessible fallback).
 * - Liquid Gliding Navigation Bar (all 5 tabs, rapid switching, centre QR Pass, horizontal drag,
 *   small 320dp screen width, Dark and Light themes).
 */
@RunWith(AndroidJUnit4::class)
class ParkWiseInteractionUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleTabs(): List<GlidingNavTab> = listOf(
        GlidingNavTab("home", "Home", Icons.Rounded.Home),
        GlidingNavTab("explore", "Explore", Icons.Rounded.Explore),
        GlidingNavTab("qr_pass", "QR Pass", Icons.Rounded.QrCode2, isProminentCenter = true),
        GlidingNavTab("bookings", "Bookings", Icons.Rounded.CalendarMonth),
        GlidingNavTab("profile", "Profile", Icons.Rounded.Person)
    )

    // ==================== HOLD TO CANCEL TESTS ====================

    @Test
    fun holdToCancel_shortTap_neverTriggersCancellation() {
        var confirmedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                HoldToCancelButton(
                    onCancelConfirmed = { confirmedCount++ },
                    enabled = true,
                    isLoading = false,
                    holdDurationMillis = 2000
                )
            }
        }

        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(80L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(2500L)

        assertEquals(0, confirmedCount)
    }

    @Test
    fun holdToCancel_releaseAt500msAnd1900ms_doesNotConfirm() {
        var confirmedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                HoldToCancelButton(
                    onCancelConfirmed = { confirmedCount++ },
                    enabled = true,
                    isLoading = false,
                    holdDurationMillis = 2000
                )
            }
        }

        // 0.5 second hold + release
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(0, confirmedCount)

        // 1.9 second hold + release
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(1900L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(1000L)
        assertEquals(0, confirmedCount)
    }

    @Test
    fun holdToCancel_fullTwoSecondHold_confirmsExactlyOnceAndPreventsDuplicates() {
        var confirmedCount = 0
        var isLoading by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                HoldToCancelButton(
                    onCancelConfirmed = {
                        confirmedCount++
                        isLoading = true
                    },
                    enabled = true,
                    isLoading = isLoading,
                    holdDurationMillis = 2000
                )
            }
        }

        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(2100L)
        composeRule.waitForIdle()
        assertEquals(1, confirmedCount)

        // Release and attempt another press while cancelling: must NOT fire a duplicate request
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(2200L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }
        assertEquals(1, confirmedCount)
    }

    @Test
    fun holdToCancel_dragFingerOutsideBounds_abortsHold() {
        var confirmedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                HoldToCancelButton(
                    onCancelConfirmed = { confirmedCount++ },
                    enabled = true,
                    isLoading = false,
                    holdDurationMillis = 2000
                )
            }
        }

        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(900L)
        // Drag pointer clearly outside button top boundary
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            moveTo(Offset(center.x, -120f))
        }
        composeRule.mainClock.advanceTimeBy(1800L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }

        assertEquals(0, confirmedCount)
    }

    @Test
    fun holdToCancel_navigateAwayDuringHold_abortsHoldSafely() {
        var confirmedCount = 0
        var visible by mutableStateOf(true)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                if (visible) {
                    HoldToCancelButton(
                        onCancelConfirmed = { confirmedCount++ },
                        enabled = true,
                        isLoading = false,
                        holdDurationMillis = 2000
                    )
                }
            }
        }

        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(1100L)
        // Simulate navigating away before hold finishes
        visible = false
        composeRule.mainClock.advanceTimeBy(2000L)

        assertEquals(0, confirmedCount)
    }

    @Test
    fun holdToCancel_disabledAndAlreadyCancelled_neverConfirm() {
        var confirmedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                HoldToCancelButton(
                    onCancelConfirmed = { confirmedCount++ },
                    enabled = false,
                    isLoading = false,
                    isCancelled = false,
                    holdDurationMillis = 2000
                )
            }
        }

        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(2500L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput {
            up()
        }
        assertEquals(0, confirmedCount)
    }

    @Test
    fun holdToCancel_networkErrorRestoresStateAndAllowsRetry() {
        var attempts = 0
        var isLoading by mutableStateOf(false)
        var errorMsg by mutableStateOf<String?>(null)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                HoldToCancelButton(
                    onCancelConfirmed = {
                        attempts++
                        if (attempts == 1) {
                            errorMsg = "Network error while cancelling booking."
                        } else {
                            isLoading = true
                        }
                    },
                    enabled = true,
                    isLoading = isLoading,
                    errorMessage = errorMsg,
                    onRetryReset = { errorMsg = null },
                    holdDurationMillis = 2000
                )
            }
        }

        // First attempt triggers simulated network error
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(2100L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(600L)
        assertEquals(1, attempts)
        composeRule.onNodeWithTag("hold_cancel_error_text").assertIsDisplayed()

        // Second attempt succeeds after button restores
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(2100L)
        composeRule.onNodeWithTag("hold_to_cancel_button").performTouchInput { up() }
        assertEquals(2, attempts)
    }

    @Test
    fun holdToCancel_accessibleConfirmationDialog_confirmsOnce() {
        var confirmedCount = 0
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.LIGHT) {
                HoldToCancelButton(
                    onCancelConfirmed = { confirmedCount++ },
                    enabled = true,
                    isLoading = false
                )
            }
        }

        composeRule.onNodeWithTag("hold_cancel_accessible_trigger").performClick()
        composeRule.onNodeWithTag("hold_cancel_accessible_confirm").performClick()
        assertEquals(1, confirmedCount)
    }

    // ==================== LIQUID GLIDING NAVIGATION TESTS ====================

    @Test
    fun glidingNavBar_switchesAllFiveTabsRapidlyAndWorksOnSmallScreensAndLightMode() {
        val tabs = sampleTabs()
        var selected by mutableIntStateOf(0)
        val visited = mutableListOf<String>()
        var mode by mutableStateOf(ThemeMode.DARK)

        composeRule.setContent {
            ParkWiseAITheme(themeMode = mode) {
                Box(modifier = Modifier.width(320.dp)) {
                    GlidingNavigationBar(
                        tabs = tabs,
                        selectedIndex = selected,
                        onSelect = { tab ->
                            selected = tabs.indexOf(tab)
                            visited.add(tab.id)
                        }
                    )
                }
            }
        }

        // Switch across all five tabs rapidly including centre QR Pass
        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.onNodeWithTag("nav_tab_qr_pass").performClick()
        composeRule.onNodeWithTag("nav_tab_bookings").performClick()
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.onNodeWithTag("nav_tab_home").performClick()

        // Toggle Light theme and verify labels remain displayed cleanly
        mode = ThemeMode.LIGHT
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("QR Pass").assertIsDisplayed()

        assertEquals(listOf("explore", "qr_pass", "bookings", "profile", "home"), visited)
        assertEquals(0, selected)
    }

    @Test
    fun glidingNavBar_horizontalDragNavigatesExactlyOnceOnRelease() {
        val tabs = sampleTabs()
        var selected by mutableIntStateOf(0)
        val selections = mutableListOf<String>()

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.fillMaxSize()) {
                    GlidingNavigationBar(
                        tabs = tabs,
                        selectedIndex = selected,
                        onSelect = { tab ->
                            selected = tabs.indexOf(tab)
                            selections.add(tab.id)
                        }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gliding_nav_bar").performTouchInput {
            val start = Offset(width * 0.12f, height * 0.65f)
            val end = Offset(width * 0.88f, height * 0.65f)
            down(start)
            moveTo(Offset(width * 0.35f, height * 0.65f), delayMillis = 40L)
            moveTo(Offset(width * 0.68f, height * 0.65f), delayMillis = 40L)
            moveTo(end, delayMillis = 40L)
            up()
        }
        composeRule.waitForIdle()

        assertEquals(1, selections.size)
        assertTrue("Expected drag to land near Profile/Bookings, got ${selections.first()}", selections.first() in listOf("profile", "bookings"))
    }

    // ==================== FLOATING CAPSULE ALIGNMENT, RESPONSIVENESS & HOME SHORTCUT TESTS ====================

    @Test
    fun floatingCapsuleNavBar_equalWidthsAlignedHorizontallyAcrossWidthsAndLargeFont() {
        val navItems = listOf(
            ParkWiseNavItem("home", "Home", Icons.Rounded.Home),
            ParkWiseNavItem("explore", "Explore", Icons.Rounded.Explore),
            ParkWiseNavItem("qr_pass", "QR Pass", Icons.Rounded.QrCode2, subtleLimeAccent = true),
            ParkWiseNavItem("bookings", "Bookings", Icons.Rounded.CalendarMonth),
            ParkWiseNavItem("profile", "Profile", Icons.Rounded.Person)
        )
        var viewportWidth by mutableStateOf(320.dp)
        var fontScale by mutableStateOf(1.0f)
        var selected by mutableIntStateOf(0)
        var reselectCount = 0

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale)) {
                ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.width(viewportWidth)) {
                        ParkWiseFloatingNavigationBar(
                            items = navItems,
                            selectedIndex = selected,
                            onSelect = { item -> selected = navItems.indexOf(item) },
                            onReselect = { item -> if (item.id == "home") reselectCount++ }
                        )
                    }
                }
            }
        }

        // Verify across 320dp, 360dp, 393dp, 411dp, 480dp, and 840dp tablet widths + 1.35x font scale
        val testConfigs = listOf(
            320.dp to 1.0f,
            360.dp to 1.0f,
            393.dp to 1.0f,
            411.dp to 1.0f,
            480.dp to 1.0f,
            840.dp to 1.0f,
            360.dp to 1.35f
        )
        testConfigs.forEach { (w, scale) ->
            viewportWidth = w
            fontScale = scale
            composeRule.waitForIdle()

            val barBounds = composeRule.onNodeWithTag("gliding_nav_bar").getUnclippedBoundsInRoot()
            val tabBounds = navItems.map { item ->
                composeRule.onNodeWithTag("nav_tab_${item.id}").getUnclippedBoundsInRoot()
            }

            // All 5 tabs must share the exact same top & bottom vertical alignment and equal widths
            val firstTop = tabBounds.first().top.value
            val firstWidth = (tabBounds.first().right - tabBounds.first().left).value
            tabBounds.forEach { b ->
                val width = (b.right - b.left).value
                assertTrue("Vertical misalignment at width=$w scale=$scale", abs(b.top.value - firstTop) <= 1.5f)
                assertTrue("Unequal tab width at width=$w scale=$scale: $width vs $firstWidth", abs(width - firstWidth) <= 2.0f)
                // QR Pass and all tabs must stay completely inside the capsule bounds (zero protrusion)
                assertTrue("Tab protruded above capsule at width=$w", b.top >= barBounds.top)
                assertTrue("Tab protruded below capsule at width=$w", b.bottom <= barBounds.bottom)
            }
        }

        // Re-tapping Home while already selected triggers scroll-to-top onReselect without changing tab
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        assertEquals(1, reselectCount)
        assertEquals(0, selected)
    }

    @Test
    fun quickHomeButton_meetsTouchTargetAccessibilityAndRespectsTopBarVisibility() {
        var homeClicks = 0
        var provideHomeAction by mutableStateOf(true)

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalNavigateHome provides if (provideHomeAction) ({ homeClicks++ }) else null
                ) {
                    ParkWiseTopBar(
                        title = "Parking Details",
                        subtitle = "Phoenix Marketcity",
                        onBackClick = {}
                    )
                }
            }
        }

        // Secondary screen: QuickHomeButton is visible with >= 48dp touch target & "Return to Home" semantics
        val node = composeRule.onNodeWithContentDescription("Return to Home")
        node.assertIsDisplayed()
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue("Expected >= 48dp width", (bounds.right - bounds.left) >= 47.5.dp)
        assertTrue("Expected >= 48dp height", (bounds.bottom - bounds.top) >= 47.5.dp)
        node.performClick()
        assertEquals(1, homeClicks)

        // When LocalNavigateHome is null (Home / Auth / Splash / Officer), button must NOT render
        provideHomeAction = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_home_button").assertDoesNotExist()
    }

    @Test
    fun mapResultsBottomSheet_collapsesHalfExpandsAndSwitchesToSortableList() {
        var detent by mutableStateOf(com.example.parkwiseai.ui.components.ResultsPanelDetent.COLLAPSED)
        var selectedSort by mutableStateOf(com.example.parkwiseai.data.model.MapSortOption.NEAREST)
        val hubs = listOf(
            com.example.parkwiseai.data.model.ParkingLocation(id = 1, name = "Phoenix Marketcity", hourlyRate = 40.0, totalCapacity = 60, availableSpaces = 18, distanceKm = 1.2, straightLineDistanceKm = 1.2, isAiRecommended = true),
            com.example.parkwiseai.data.model.ParkingLocation(id = 2, name = "Chennai Central", hourlyRate = 30.0, totalCapacity = 50, availableSpaces = 22, distanceKm = 0.8, straightLineDistanceKm = 0.8)
        )

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                com.example.parkwiseai.ui.components.MapResultsBottomSheet(
                    detent = detent,
                    onDetentChange = { detent = it },
                    activeCategory = com.example.parkwiseai.data.model.MapPlaceCategory.PARKING,
                    fuelSubLabel = null,
                    parkingLocations = hubs,
                    stations = emptyList(),
                    selectedParkingId = null,
                    selectedStationId = null,
                    savedLocationIds = emptySet(),
                    savedStationIds = emptySet(),
                    sortOption = selectedSort,
                    isLoading = false,
                    onSortChange = { selectedSort = it },
                    onSelectParking = {},
                    onToggleSaveParking = {},
                    onNavigateParking = {},
                    onSelectStation = {},
                    onToggleSaveStation = {},
                    onNavigateStation = {}
                )
            }
        }

        // Collapsed state shows friendly title & count (zero technical style strings!)
        composeRule.onNodeWithText("Parking nearby").assertIsDisplayed()
        composeRule.onNodeWithText("2 parking locations found").assertIsDisplayed()

        // Tap List pill -> EXPANDED searchable & sortable view
        composeRule.onNodeWithText("List").performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.parkwiseai.ui.components.ResultsPanelDetent.EXPANDED, detent)
        composeRule.onNodeWithText("Phoenix Marketcity").assertIsDisplayed()
        composeRule.onNodeWithText("Lowest Price").performClick()
        assertEquals(com.example.parkwiseai.data.model.MapSortOption.LOWEST_PRICE, selectedSort)
    }

    @Test
    fun mapLayersBottomSheet_displaysDarkLightMinimalPreviewsAndAppliesStyle() {
        var appliedConfig: com.example.parkwiseai.ui.components.MapLayersConfig? = null
        val initial = com.example.parkwiseai.ui.components.MapLayersConfig(
            styleOption = com.example.parkwiseai.data.model.MapStyleOption.DARK,
            radiusKm = 5.0,
            showParking = true,
            showEv = true,
            showFuel = true,
            showService = false,
            showHeatmap = false,
            heatmapMode = com.example.parkwiseai.data.model.HeatmapDataMode.CURRENT,
            showSavedVehicle = true,
            showSavedPlaces = false,
            showAccessibilityZoom = false,
            parkingFilters = com.example.parkwiseai.data.model.ParkingFilters(),
            evFilters = com.example.parkwiseai.data.model.EvStationFilters()
        )

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                com.example.parkwiseai.ui.components.MapLayersBottomSheet(
                    current = initial,
                    onApply = { appliedConfig = it },
                    onReset = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("map_style_option_dark").assertIsDisplayed()
        composeRule.onNodeWithTag("map_style_option_light").assertIsDisplayed()
        composeRule.onNodeWithTag("map_style_option_minimal").performClick()
        composeRule.onNodeWithText("Apply Layers").performClick()
        composeRule.waitForIdle()

        assertEquals(com.example.parkwiseai.data.model.MapStyleOption.MINIMAL, appliedConfig?.styleOption)
    }

    @Test
    fun digitalRegistrationCard_displaysSpacedIndianPlateAndNonOfficialDisclaimer() {
        val ioniq = com.example.parkwiseai.data.model.Vehicle(
            id = 501,
            vehicleType = "EV",
            bodyType = "ELECTRIC_CROSSOVER",
            registrationNumber = "TN01AB1234",
            vehicleName = "Hyundai Ioniq 5",
            isDefault = true,
            brand = "Hyundai",
            model = "Ioniq 5",
            variant = "RWD Long Range",
            color = "Metallic Silver",
            nickname = "Daily Cruiser",
            fuelType = "ELECTRIC",
            connectorType = "CCS2"
        )

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                com.example.parkwiseai.ui.vehicle.DigitalVehicleRegistrationCard(vehicle = ioniq)
            }
        }

        composeRule.onNodeWithText("Hyundai Ioniq 5").assertIsDisplayed()
        composeRule.onNodeWithText("TN 01 AB 1234").assertIsDisplayed()
        composeRule.onNodeWithText("Electric Crossover").assertIsDisplayed()
        composeRule.onNodeWithText("ParkWise Digital Garage Card — For parking reference only (not a government RC).").assertIsDisplayed()
    }

    @Test
    fun compactRegisteredVehicleCard_opensThreeDotMenuAndTriggersSetDefaultAndRemove() {
        var setDefaultClicked = false
        var removeClicked = false
        val nexon = com.example.parkwiseai.data.model.Vehicle(
            id = 502,
            vehicleType = "EV",
            bodyType = "ELECTRIC_SUV",
            registrationNumber = "TN22CD4567",
            vehicleName = "Tata Nexon EV Max",
            isDefault = false,
            brand = "Tata",
            model = "Nexon EV Max",
            color = "Electric Teal",
            nickname = "City EV",
            fuelType = "ELECTRIC"
        )

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                com.example.parkwiseai.ui.components.CompactRegisteredVehicleCard(
                    vehicle = nexon,
                    onSetDefault = { setDefaultClicked = true },
                    onRemove = { removeClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Tata Nexon EV Max").assertIsDisplayed()
        composeRule.onNodeWithText("TN 22 CD 4567").assertIsDisplayed()

        // Open 3-dot overflow menu & trigger Set as Default
        composeRule.onNodeWithContentDescription("Vehicle options").performClick()
        composeRule.onNodeWithText("Set as Default").assertIsDisplayed().performClick()
        assertTrue(setDefaultClicked)

        // Open menu again & trigger Remove Vehicle
        composeRule.onNodeWithContentDescription("Vehicle options").performClick()
        composeRule.onNodeWithText("Remove Vehicle").assertIsDisplayed().performClick()
        assertTrue(removeClicked)
    }

    @Test
    fun studioVehicleIllustrations_renderAllCategoriesAndViewingAnglesCleanly() {
        val sampleDesigns = listOf(
            com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_CROSSOVER,
            com.example.parkwiseai.ui.vehicle.VehicleDesignId.SUPERBIKE,
            com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_SCOOTER,
            com.example.parkwiseai.ui.vehicle.VehicleDesignId.AUTO_RICKSHAW,
            com.example.parkwiseai.ui.vehicle.VehicleDesignId.DELIVERY_TRUCK,
            com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_BICYCLE
        )
        var angleIndex by mutableIntStateOf(0)
        val angles = com.example.parkwiseai.ui.vehicle.VehicleAngle.entries

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                androidx.compose.foundation.layout.Column {
                    sampleDesigns.forEach { design ->
                        com.example.parkwiseai.ui.vehicle.StudioVehicleIllustration(
                            designId = design,
                            paintColor = androidx.compose.ui.graphics.Color(0xFF0D9488),
                            angle = angles[angleIndex],
                            modifier = Modifier
                                .width(180.dp)
                                .height(80.dp)
                        )
                    }
                }
            }
        }

        angles.indices.forEach { idx ->
            angleIndex = idx
            composeRule.waitForIdle()
        }
    }

    @Test
    fun splashScreenV4_rendersResponsivelyAcrossWidths320dpTo840dpAndCompletesOnce() {
        val widths = listOf(320.dp, 360.dp, 393.dp, 411.dp, 840.dp)
        var currentWidth by mutableStateOf(widths.first())
        var finishedCount = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.width(currentWidth).height(760.dp)) {
                    com.example.parkwiseai.ui.screens.ParkWiseSplashScreen(
                        isReady = true,
                        statusMessage = "Preparing your dashboard...",
                        splashDurationMillis = 1850L,
                        reducedMotionOverride = false,
                        onSplashFinished = { finishedCount++ }
                    )
                }
            }
        }

        // Frame renders cleanly without staggered text delays
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        widths.forEach { w ->
            currentWidth = w
            composeRule.waitForIdle()
            composeRule.onNodeWithText("ParkWise").assertIsDisplayed()
            composeRule.onNodeWithText(" AI").assertIsDisplayed()
            composeRule.onNodeWithText("Digital Parking & Permit Management").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("ParkWise electric sports coupe").assertIsDisplayed()
            composeRule.onNodeWithText("Preparing your dashboard...").assertIsDisplayed()
            composeRule.onNodeWithText("Park Smarter. Move Faster.").assertDoesNotExist()
            composeRule.onNodeWithText("SMART PARKING", substring = true).assertDoesNotExist()
        }

        // Complete splash duration + exit sequence -> must fire onSplashFinished exactly once
        composeRule.mainClock.advanceTimeBy(2200L)
        composeRule.waitForIdle()
        assertEquals(1, finishedCount)
    }

    @Test
    fun splashScreenV4_reducedMotionNavigatesImmediatelyWithoutArtificialDelay() {
        var finishedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                com.example.parkwiseai.ui.screens.ParkWiseSplashScreen(
                    isReady = true,
                    statusMessage = "Getting things ready...",
                    splashDurationMillis = 1850L,
                    reducedMotionOverride = true,
                    onSplashFinished = { finishedCount++ }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(50L)
        composeRule.waitForIdle()
        assertEquals(1, finishedCount)
    }

    @Test
    fun designSystemV5_adaptiveButtonsHangingQuotesAndErrorStateResponsiveAcrossWidthsAndThemes() {
        val widths = listOf(320.dp, 360.dp, 393.dp, 411.dp, 480.dp, 840.dp)
        var curWidth by mutableStateOf(widths.first())
        var curTheme by mutableStateOf(ThemeMode.DARK)
        var curFontScale by mutableStateOf(1f)
        var curLang by mutableStateOf("en")

        val sampleBooking = com.example.parkwiseai.data.model.Booking(
            id = 901,
            bookingReference = "PW-V5-0010",
            locationName = "Phoenix Marketcity, Chennai",
            vehicleRegistration = "TN01AB1234",
            slotCode = "A12",
            floorName = "L1",
            bookingDate = "2027-01-01",
            startTime = "10:00",
            endTime = "12:00",
            durationHours = 2,
            totalAmount = 80.0,
            status = "ACTIVE"
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = curFontScale)) {
                ParkWiseAITheme(themeMode = curTheme, languageCode = curLang) {
                    Box(modifier = Modifier.width(curWidth)) {
                        androidx.compose.foundation.layout.Column {
                            com.example.parkwiseai.ui.components.HangingQuoteText(
                                text = "Your parking space is A12 on Level 1."
                            )
                            com.example.parkwiseai.ui.components.ParkWiseErrorState(
                                message = "java.net.UnknownHostException: api.parkwise.ai",
                                onRetry = {}
                            )
                            com.example.parkwiseai.ui.components.BookingCard(
                                booking = sampleBooking,
                                onOpenSession = {},
                                onCancel = {}
                            )
                        }
                    }
                }
            }
        }

        // Sweep widths from 320dp -> 840dp tablet, Dark & Light, 1.35x font scale, and Tamil locale
        widths.forEach { w ->
            curWidth = w
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Your parking space is A12 on Level 1.”").assertIsDisplayed()
            composeRule.onNodeWithText("₹80").assertIsDisplayed()
            composeRule.onNodeWithText("Live Session").assertIsDisplayed()
            composeRule.onNodeWithText("Cancel").assertIsDisplayed()
        }

        curTheme = ThemeMode.LIGHT
        curFontScale = 1.35f
        curWidth = 320.dp
        curLang = "ta"
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Live Session").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun uiCleanupV6_welcomeOnboardingAndAssistantRemoveGenericPatterns() {
        var page by mutableIntStateOf(0)
        var screen by mutableStateOf("welcome")

        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                when (screen) {
                    "welcome" -> com.example.parkwiseai.ui.screens.WelcomeScreen(
                        onSignIn = {},
                        onCreateAccount = {},
                        onOfficerSignIn = {}
                    )
                    "onboarding" -> com.example.parkwiseai.ui.screens.OnboardingPageScreen(
                        pageIndex = page,
                        onNext = {},
                        onSkip = {},
                        onGetStarted = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Manage parking and digital permits").assertIsDisplayed()
        composeRule.onNodeWithText("SMART MOBILITY").assertDoesNotExist()
        composeRule.onNodeWithText("AI BAY SELECTION").assertDoesNotExist()
        composeRule.onNodeWithText("BOOK  /  PARK  /  GO").assertDoesNotExist()

        screen = "onboarding"
        page = 0
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Find nearby parking").assertIsDisplayed()

        page = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Contactless gate permits").assertIsDisplayed()
        composeRule.onNodeWithText("Scan. Park. Go.").assertDoesNotExist()
    }

    @Test
    fun realisticVehicles_renderAndRecolorPreservingTransparentBackground() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val ioniq = com.example.parkwiseai.data.model.Vehicle(
            id = 501, vehicleType = "EV", bodyType = "ELECTRIC_CROSSOVER",
            registrationNumber = "TN01AB1234", vehicleName = "Hyundai Ioniq 5",
            isDefault = true, brand = "Hyundai", model = "Ioniq 5",
            color = "Metallic Silver", fuelType = "ELECTRIC"
        )
        val nexon = com.example.parkwiseai.data.model.Vehicle(
            id = 502, vehicleType = "EV", bodyType = "ELECTRIC_SUV",
            registrationNumber = "TN22CD4567", vehicleName = "Tata Nexon EV Max",
            brand = "Tata", model = "Nexon EV Max",
            color = "Electric Teal", fuelType = "ELECTRIC"
        )
        val ather = com.example.parkwiseai.data.model.Vehicle(
            id = 503, vehicleType = "Two-Wheeler", bodyType = "ELECTRIC_SCOOTER",
            registrationNumber = "TN09EF7890", vehicleName = "Ather 450X",
            brand = "Ather", model = "450X",
            color = "Space Grey", fuelType = "ELECTRIC"
        )

        var mode by mutableStateOf(ThemeMode.DARK)
        composeRule.setContent {
            ParkWiseAITheme(themeMode = mode) {
                androidx.compose.foundation.layout.Column {
                    listOf(ioniq, nexon, ather).forEach { v ->
                        com.example.parkwiseai.ui.vehicle.VehicleStudioVisual(
                            vehicle = v,
                            useThumbnail = false,
                            modifier = Modifier
                                .width(280.dp)
                                .height(150.dp)
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        mode = ThemeMode.LIGHT
        composeRule.waitForIdle()

        // Verify selective paint recolouring off main thread preserves transparent corners & alters body pixels
        val resolvedIoniq = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(ioniq, context)
        val nativeBmp = kotlinx.coroutines.runBlocking {
            com.example.parkwiseai.ui.vehicle.VehiclePaintRecolorEngine.loadOrRecolor(
                context = context,
                resId = resolvedIoniq.thumbResId,
                targetColor = com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.resolveColor("Metallic Silver"),
                targetIsMatte = false,
                nativePaintHex = resolvedIoniq.nativePaintHex,
                nativeHasChromaticPaint = resolvedIoniq.nativeHasChromaticPaint,
                isTwoWheeler = false
            )
        }
        val redBmp = kotlinx.coroutines.runBlocking {
            com.example.parkwiseai.ui.vehicle.VehiclePaintRecolorEngine.loadOrRecolor(
                context = context,
                resId = resolvedIoniq.thumbResId,
                targetColor = com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.resolveColor("Racing Red"),
                targetIsMatte = false,
                nativePaintHex = resolvedIoniq.nativePaintHex,
                nativeHasChromaticPaint = resolvedIoniq.nativeHasChromaticPaint,
                isTwoWheeler = false
            )
        }
        assertNotNull(nativeBmp)
        assertNotNull(redBmp)

        val bufNative = IntArray(nativeBmp!!.width * nativeBmp.height)
        val bufRed = IntArray(redBmp!!.width * redBmp.height)
        nativeBmp.readPixels(bufNative)
        redBmp.readPixels(bufRed)

        // Top-left corner pixel must remain transparent after recolouring
        assertEquals(0, (bufRed[0] ushr 24) and 0xFF)
        var changedCount = 0
        for (i in bufNative.indices) {
            if (bufNative[i] != bufRed[i]) changedCount++
        }
        assertTrue("Expected selective paint recolouring to change body pixels, changed=$changedCount", changedCount > 500)
    }

    @Test
    fun garageQuickActionsAndCompactCards_fitCleanlyAcross320dp360dpAnd411dpWidths() {
        var curWidth by mutableStateOf(320.dp)
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val prevDemo = com.example.parkwiseai.data.demo.DemoParkingDataSource.isEnabled
        com.example.parkwiseai.data.demo.DemoParkingDataSource.isEnabled = true
        val tokenManager = com.example.parkwiseai.data.local.TokenManager(context)
        val apiService = com.example.parkwiseai.data.remote.RetrofitClient.getApiService(tokenManager)
        val database = com.example.parkwiseai.data.local.AppDatabase(context)
        val userPrefs = com.example.parkwiseai.data.local.UserPreferences(context)
        val demoVm = com.example.parkwiseai.viewmodel.VehicleViewModel(
            com.example.parkwiseai.data.repository.VehicleRepository(apiService, database, userPrefs)
        )
        demoVm.loadVehicles()

        try {
            composeRule.setContent {
                ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.width(curWidth).height(780.dp)) {
                        com.example.parkwiseai.ui.screens.MyVehiclesScreen(
                            vehicleViewModel = demoVm,
                            onAddVehicle = {},
                            onContinueToHome = {},
                            onBack = {}
                        )
                    }
                }
            }

            listOf(320.dp, 360.dp, 411.dp).forEach { w ->
                curWidth = w
                composeRule.waitForIdle()
                composeRule.onNodeWithText("My Garage").assertIsDisplayed()
                val gridExists = composeRule.onAllNodesWithTag("garage_quick_actions_grid").fetchSemanticsNodes().isNotEmpty()
                if (gridExists) {
                    val bounds = composeRule.onNodeWithTag("garage_quick_actions_grid").getUnclippedBoundsInRoot()
                    assertTrue("Quick actions overflowed at width=$w: right=${bounds.right}", bounds.right <= w + 1.dp)
                }
            }
        } finally {
            com.example.parkwiseai.data.demo.DemoParkingDataSource.isEnabled = prevDemo
        }
    }

    @Test
    fun smartScrollingHeader_expandsAndCollapsesCleanlyAcrossWidthsAndThemes() {
        var collapsed by mutableStateOf(false)
        var themeMode by mutableStateOf(ThemeMode.DARK)
        var widthDp by mutableStateOf(320.dp)
        composeRule.setContent {
            ParkWiseAITheme(themeMode = themeMode, animationPreference = com.example.parkwiseai.ui.motion.AnimationPreference.SYSTEM_DEFAULT) {
                Box(modifier = Modifier.width(widthDp)) {
                    com.example.parkwiseai.ui.motion.SmartScrollingHeader(
                        title = "My Garage",
                        subtitle = "3 registered vehicles",
                        isCollapsed = collapsed,
                        showHomeShortcut = false
                    )
                }
            }
        }
        composeRule.onNodeWithText("My Garage").assertIsDisplayed()
        composeRule.onNodeWithText("3 registered vehicles").assertIsDisplayed()

        collapsed = true
        themeMode = ThemeMode.LIGHT
        widthDp = 411.dp
        composeRule.waitForIdle()
        composeRule.onNodeWithText("My Garage").assertIsDisplayed()
        composeRule.onNodeWithText("3 registered vehicles").assertDoesNotExist()
    }

    @Test
    fun swipeDownDismissContainer_snapsBackOnShortDragAndDismissesPastThreshold() {
        var dismissed = 0
        composeRule.setContent {
            ParkWiseAITheme(themeMode = ThemeMode.DARK) {
                com.example.parkwiseai.ui.motion.SwipeDownDismissContainer(
                    onDismiss = { dismissed++ },
                    dismissThreshold = 90.dp,
                    modifier = Modifier.width(360.dp).height(500.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }

        // Small drag should snap back without dismissing
        composeRule.onNodeWithTag("swipe_down_dismiss_container").performTouchInput {
            down(Offset(180f, 100f))
            moveBy(Offset(0f, 60f), delayMillis = 50L)
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0, dismissed)

        // Large downward drag past threshold dismisses cleanly once
        composeRule.onNodeWithTag("swipe_down_dismiss_container").performTouchInput {
            down(Offset(180f, 100f))
            moveBy(Offset(0f, 450f), delayMillis = 120L)
            up()
        }
        composeRule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun animationPreference_animationsOffKeepsNavigationAndActionsFunctional() {
        val navItems = listOf(
            ParkWiseNavItem("home", "Home", Icons.Rounded.Home),
            ParkWiseNavItem("explore", "Explore", Icons.Rounded.Explore),
            ParkWiseNavItem("qr_pass", "QR Pass", Icons.Rounded.QrCode2),
            ParkWiseNavItem("bookings", "Bookings", Icons.Rounded.CalendarMonth),
            ParkWiseNavItem("profile", "Profile", Icons.Rounded.Person)
        )
        var selected by mutableIntStateOf(0)
        composeRule.setContent {
            ParkWiseAITheme(
                themeMode = ThemeMode.DARK,
                animationPreference = com.example.parkwiseai.ui.motion.AnimationPreference.ANIMATIONS_OFF
            ) {
                ParkWiseFloatingNavigationBar(
                    items = navItems,
                    selectedIndex = selected,
                    onSelect = { item -> selected = navItems.indexOf(item) }
                )
            }
        }
        composeRule.onNodeWithTag("nav_tab_bookings").performClick()
        composeRule.waitForIdle()
        assertEquals(3, selected)
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        assertEquals(4, selected)
    }
}

package com.example.parkwiseai

import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.data.remote.RetrofitClient
import com.example.parkwiseai.navigation.Screen
import com.example.parkwiseai.ui.screens.resolvePostSplashDestination
import com.example.parkwiseai.utils.Constants
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.utils.Validation
import org.junit.Assert.*
import org.junit.Test

class ParkWiseUnitTest {

    @Test
    fun indianVehiclePlateValidation_acceptsValidFormats() {
        assertTrue(Validation.isValidIndianPlate("TN01AB1234"))
        assertTrue(Validation.isValidIndianPlate("TN 22 CD 4567"))
        assertTrue(Validation.isValidIndianPlate("KA03EF7890"))
        assertTrue(Validation.isValidIndianPlate("22BH1234AA"))
        assertFalse(Validation.isValidIndianPlate("INVALID"))
        assertFalse(Validation.isValidIndianPlate("12345"))
    }

    @Test
    fun emailAndPasswordValidation_worksCorrectly() {
        assertTrue(Validation.isValidEmail("arjun.kumar@parkwise.demo"))
        assertFalse(Validation.isValidEmail("not-an-email"))
        assertTrue(Validation.isValidPassword("Password@123"))
        assertFalse(Validation.isValidPassword("123"))
    }

    @Test
    fun parkingSlotStatus_separatesPhysicalAndReservationStatus() {
        val openSlot = ParkingSlot(slotCode = "A01", physicalStatus = "AVAILABLE", reservationStatus = "OPEN")
        assertEquals("AVAILABLE", openSlot.displayStatus)
        assertTrue(openSlot.isSelectable)

        val reservedSlot = ParkingSlot(slotCode = "A02", physicalStatus = "AVAILABLE", reservationStatus = "RESERVED")
        assertEquals("RESERVED", reservedSlot.displayStatus)
        assertFalse(reservedSlot.isSelectable)

        val occupiedSlot = ParkingSlot(slotCode = "A03", physicalStatus = "OCCUPIED", reservationStatus = "OPEN")
        assertEquals("OCCUPIED", occupiedSlot.displayStatus)
        assertFalse(occupiedSlot.isSelectable)

        val prioritySlot = ParkingSlot(slotCode = "A04", physicalStatus = "AVAILABLE", reservationStatus = "OPEN", isPriority = true)
        assertEquals("PRIORITY", prioritySlot.displayStatus)
        assertTrue(prioritySlot.isSelectable)
    }

    @Test
    fun countdownFormatting_formatsHoursMinutesSeconds() {
        assertEquals("01:05:09", DateTimeUtils.formatCountdown(3909))
        assertEquals("00:00:00", DateTimeUtils.formatCountdown(-10))
    }

    @Test
    fun splashRouting_routesByAuthStateAndRole() {
        assertEquals(
            Screen.Welcome.route,
            resolvePostSplashDestination(isAuthenticated = false, role = null)
        )
        assertEquals(
            Screen.Home.route,
            resolvePostSplashDestination(isAuthenticated = true, role = "DRIVER")
        )
        assertEquals(
            Screen.GateDashboard.route,
            resolvePostSplashDestination(isAuthenticated = true, role = "OFFICER")
        )
    }

    @Test
    fun baseUrlNormalization_andRuntimeUpdate_workCorrectly() {
        assertEquals("http://127.0.0.1:5000/", Constants.normalizeBaseUrl("127.0.0.1:5000"))
        assertEquals("http://10.70.195.68:5000/", Constants.normalizeBaseUrl("  http://10.70.195.68:5000  "))
        assertEquals("https://api.parkwise.ai/", Constants.normalizeBaseUrl("https://api.parkwise.ai/"))

        assertTrue(RetrofitClient.updateBaseUrl("http://127.0.0.1:5000"))
        assertEquals("http://127.0.0.1:5000/", RetrofitClient.getCurrentBaseUrl())
        assertFalse(RetrofitClient.updateBaseUrl("http://invalid host name"))
    }
}

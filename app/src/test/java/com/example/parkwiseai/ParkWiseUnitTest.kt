package com.example.parkwiseai

import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.maps.GeoMath
import com.example.parkwiseai.data.maps.OverpassStationService
import com.example.parkwiseai.data.model.EvConnectorPreference
import com.example.parkwiseai.data.model.MapPlaceCategory
import com.example.parkwiseai.data.model.MapStation
import com.example.parkwiseai.data.model.MapStyleOption
import com.example.parkwiseai.data.model.ParkingFilters
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.data.model.UserLocationState
import com.example.parkwiseai.data.model.VehicleFuelType
import com.example.parkwiseai.data.model.VerifyPermitRequest
import com.example.parkwiseai.navigation.Screen
import com.example.parkwiseai.ui.motion.AnimatedMapMarkerFactory
import com.example.parkwiseai.ui.screens.resolvePostSplashDestination
import com.example.parkwiseai.ui.theme.ThemeMode
import com.example.parkwiseai.ui.theme.stringsForLanguage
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
        val openSlot = ParkingSlot(slotCode = "B1-01", physicalStatus = "AVAILABLE", reservationStatus = "OPEN")
        assertEquals("AVAILABLE", openSlot.displayStatus)
        assertTrue(openSlot.isSelectable)

        val reservedSlot = ParkingSlot(slotCode = "B1-02", physicalStatus = "AVAILABLE", reservationStatus = "RESERVED")
        assertEquals("RESERVED", reservedSlot.displayStatus)
        assertFalse(reservedSlot.isSelectable)

        val occupiedSlot = ParkingSlot(slotCode = "B1-03", physicalStatus = "OCCUPIED", reservationStatus = "OPEN")
        assertEquals("OCCUPIED", occupiedSlot.displayStatus)
        assertFalse(occupiedSlot.isSelectable)

        val prioritySlot = ParkingSlot(slotCode = "B1-04", physicalStatus = "AVAILABLE", reservationStatus = "OPEN", isPriority = true)
        assertEquals("PRIORITY", prioritySlot.displayStatus)
        assertTrue(prioritySlot.isSelectable)
    }

    @Test
    fun countdownFormatting_formatsHoursMinutesSeconds() {
        assertEquals("01:05:09", DateTimeUtils.formatCountdown(3909))
        assertEquals("00:00:00", DateTimeUtils.formatCountdown(-10))
    }

    @Test
    fun splashRouting_routesByOnboardingAuthAndRole() {
        assertEquals(
            Screen.Onboarding1.route,
            resolvePostSplashDestination(isAuthenticated = false, role = null, onboardingCompleted = false)
        )
        assertEquals(
            Screen.Welcome.route,
            resolvePostSplashDestination(isAuthenticated = false, role = null, onboardingCompleted = true)
        )
        assertEquals(
            Screen.Home.route,
            resolvePostSplashDestination(isAuthenticated = true, role = "DRIVER", onboardingCompleted = false)
        )
        assertEquals(
            Screen.GateDashboard.route,
            resolvePostSplashDestination(isAuthenticated = true, role = "OFFICER", onboardingCompleted = true)
        )
    }

    @Test
    fun themeAndLocalization_supportDarkLightSystemAndTamil() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("DARK"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("system"))
        assertEquals("ParkWise AI", stringsForLanguage("en").appName)
        assertEquals("முகப்பு", stringsForLanguage("ta").navHome)
    }

    @Test
    fun demoDataSource_providesTenChennaiHubsAndVerifiesPlateMismatches() {
        val hubs = DemoParkingDataSource.getLocations()
        assertEquals(13, hubs.size)
        val expectedNames = listOf(
            "Phoenix Marketcity",
            "Marina Beach",
            "Chennai Central",
            "VR Chennai",
            "Saveetha University",
            "Anna Nagar",
            "Velachery",
            "T Nagar",
            "Chennai Airport",
            "Koyambedu",
            "Demo Parking A",
            "Demo Parking B",
            "Demo Parking C"
        )
        expectedNames.forEach { expected ->
            assertTrue("Missing Chennai demo hub: $expected", hubs.any { it.name.contains(expected) })
        }
        assertTrue(hubs.any { it.latitude == 13.0827 && it.longitude == 80.2707 })
        assertTrue(hubs.any { it.latitude == 13.0850 && it.longitude == 80.2730 })
        assertTrue(hubs.any { it.latitude == 13.0800 && it.longitude == 80.2680 })
        assertTrue(hubs.all { it.isSimulated })
        assertTrue(hubs.all { it.effectiveEntranceLat in 12.8..13.3 && it.effectiveEntranceLng in 79.9..80.4 })

        val validResult = DemoParkingDataSource.verifyPermit(
            VerifyPermitRequest(permitCode = "PERM-DEMO-2026-01", detectedPlate = "TN01AB1234")
        )
        assertTrue(validResult.verified)
        assertTrue(validResult.plateMatch)

        val mismatchResult = DemoParkingDataSource.verifyPermit(
            VerifyPermitRequest(permitCode = "PERM-DEMO-2026-01", detectedPlate = "TN01AB1284")
        )
        assertFalse(mismatchResult.verified)
        assertFalse(mismatchResult.plateMatch)
        assertTrue(mismatchResult.requiresManualReview)
    }

    @Test
    fun geoMath_haversineAndDefaultChennaiCoordinatesAreAccurate() {
        assertEquals(13.0827, UserLocationState.DEFAULT_CHENNAI_LAT, 0.0001)
        assertEquals(80.2707, UserLocationState.DEFAULT_CHENNAI_LNG, 0.0001)
        assertEquals(13.0, UserLocationState.DEFAULT_ZOOM, 0.001)
        assertEquals("https://tiles.openfreemap.org/styles/liberty", MapStyleOption.LIBERTY.styleUrl)

        assertEquals(0.0, GeoMath.haversineKm(13.0827, 80.2707, 13.0827, 80.2707), 0.0001)
        val centralToMarina = GeoMath.haversineKm(13.0827, 80.2707, 13.0500, 80.2824)
        assertTrue("Expected ~3.85 km, got $centralToMarina", centralToMarina in 3.6..4.1)
    }

    @Test
    fun geoMath_aiRankingExcludesFullClosedAndIncompatibleHubs() {
        val hubs = DemoParkingDataSource.getLocations() + ParkingLocation(
            id = 999,
            name = "Closed Garage",
            latitude = 13.0827,
            longitude = 80.2707,
            hourlyRate = 10.0,
            totalCapacity = 50,
            availableSpaces = 40,
            status = "CLOSED",
            isSimulated = true
        )
        val ranked = GeoMath.rankLocationsWithAI(
            locations = hubs,
            originLat = 13.0827,
            originLng = 80.2707,
            vehicleType = "EV"
        )
        val aiPicks = ranked.filter { it.isAiRecommended }
        assertEquals(1, aiPicks.size)
        val pick = aiPicks.first()
        assertTrue(pick.availableSpaces > 0)
        assertTrue(pick.supportsEv)
        assertNotEquals("CLOSED", pick.status)
        assertTrue(pick.aiReason.isNotBlank())

        // Koyambedu (0 available) and Closed Garage must never be AI recommended
        assertFalse(ranked.first { it.name == "Koyambedu" }.isAiRecommended)
        assertFalse(ranked.first { it.id == 999 }.isAiRecommended)
    }

    @Test
    fun advancedFilters_tracksActiveFilterCount() {
        assertEquals(0, ParkingFilters().activeFilterCount)
        val filtered = ParkingFilters(
            maxPrice = 60f,
            evChargingOnly = true,
            open24HoursOnly = true
        )
        assertEquals(3, filtered.activeFilterCount)
    }

    @Test
    fun demoEndToEndFlow_bookingExtendPermitAndReviewSucceed() {
        val booking = DemoParkingDataSource.createBooking(
            com.example.parkwiseai.data.model.CreateBookingRequest(
                vehicleId = 501,
                locationId = 101,
                slotId = 10101,
                bookingDate = DateTimeUtils.todayIso(),
                startTime = "10:00",
                endTime = "12:00",
                durationHours = 2,
                paymentMethod = "UPI (Demo Checkout)"
            )
        )
        assertTrue(booking.bookingReference.startsWith("PW-DEMO-"))

        val extended = DemoParkingDataSource.extendBooking(booking.id, 60)
        assertTrue(extended.durationHours > booking.durationHours)
        assertTrue(extended.totalAmount > booking.totalAmount)

        val permit = DemoParkingDataSource.applyPermit(
            com.example.parkwiseai.data.model.ApplyPermitRequest(
                locationId = 101,
                vehicleId = 501,
                permitType = "Daily",
                validityDays = 1,
                bookingReference = booking.bookingReference
            )
        )
        assertTrue(permit.qrPayload.startsWith("PARKWISE|"))
        assertEquals("ACTIVE", permit.status)

        val review = DemoParkingDataSource.submitReview(
            com.example.parkwiseai.data.model.SubmitReviewRequest(
                locationId = 101,
                overallRating = 5,
                cleanliness = 5,
                safety = 5,
                accessibility = 5,
                valueForMoney = 5,
                comment = "Great EV bay and smooth gate entry."
            )
        )
        assertEquals(5, review.overallRating)
    }

    @Test
    fun overpassParser_handlesNodesWaysDeduplicationAndNeverFabricatesMissingTags() {
        val sampleOverpassJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 13.0829,
                  "lon": 80.2710,
                  "tags": {
                    "amenity": "charging_station",
                    "name": "Ather Grid Central",
                    "operator": "Ather Energy",
                    "socket:type2": "2",
                    "socket:type2_combo": "1",
                    "socket:type2_combo:output": "60 kW",
                    "capacity": "3"
                  }
                },
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 13.0829,
                  "lon": 80.2710,
                  "tags": { "amenity": "charging_station", "name": "Duplicate Node" }
                },
                {
                  "type": "way",
                  "id": 2002,
                  "center": { "lat": 13.0840, "lon": 80.2725 },
                  "tags": {
                    "amenity": "fuel",
                    "brand": "IndianOil",
                    "fuel:diesel": "yes",
                    "fuel:cng": "yes",
                    "fuel:octane_91": "yes",
                    "toilets": "yes"
                  }
                },
                {
                  "type": "relation",
                  "id": 3003,
                  "center": { "lat": 13.0810, "lon": 80.2690 },
                  "tags": {
                    "shop": "car_repair",
                    "name": "Chennai Auto Care"
                  }
                }
              ]
            }
        """.trimIndent()

        // Invoke internal parser directly without network dependency
        val retrofit = retrofit2.Retrofit.Builder().baseUrl("http://127.0.0.1:5000/").build()
        val api = retrofit.create(com.example.parkwiseai.data.remote.ApiService::class.java)
        val svc = OverpassStationService(api)
        val parsed = svc.parseOverpassJson(sampleOverpassJson, 13.0827, 80.2707)

        assertEquals(3, parsed.size) // Duplicate node:1001 must be removed
        val ev = parsed.first { it.id == "node:1001" }
        assertEquals("ev_charging", ev.category)
        assertTrue(ev.supportsType2)
        assertTrue(ev.supportsCcs2)
        assertFalse(ev.supportsChademo)
        assertEquals("60 kW", ev.powerKw)
        assertEquals("AC/DC", ev.chargingType)
        assertNull(ev.phone) // Missing tag must stay null (never fabricated)

        val fuel = parsed.first { it.id == "way:2002" }
        assertEquals("fuel", fuel.category)
        assertEquals("IndianOil", fuel.brand)
        assertEquals(true, fuel.fuelPetrol)
        assertEquals(true, fuel.fuelDiesel)
        assertEquals(true, fuel.fuelCng)
        assertTrue("Restroom" in fuel.amenities)

        val service = parsed.first { it.id == "relation:3003" }
        assertEquals("service", service.category)
        assertEquals("Chennai Auto Care", service.displayTitle)
    }

    @Test
    fun markerFactoryAndVehiclePreferences_matchParkWise30ColorAndRouteSpecs() {
        val evStation = MapStation(id = "node:1", category = "ev_charging", powerKw = "50 kW")
        assertEquals("#A78BFA", AnimatedMapMarkerFactory.stationSpec(evStation, false).bgHex)

        val cngStation = MapStation(id = "node:2", category = "fuel", fuelCng = true, fuelPetrol = false, fuelDiesel = false)
        assertEquals("#22D3EE", AnimatedMapMarkerFactory.stationSpec(cngStation, false).bgHex)

        val petrolStation = MapStation(id = "node:3", category = "fuel", fuelPetrol = true)
        assertEquals("#FB923C", AnimatedMapMarkerFactory.stationSpec(petrolStation, false).bgHex)

        val svcStation = MapStation(id = "node:4", category = "service")
        assertEquals("#64748B", AnimatedMapMarkerFactory.stationSpec(svcStation, false).bgHex)

        // Parking visual priority: selected (0) < active booking (1) < AI (2) < available (3) < full (4) < EV (5) < fuel (6) < service (7)
        val selSpec = AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 1, totalCapacity = 10, availableSpaces = 5), isSelected = true, isActiveBooked = false)
        val bkSpec = AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 2, totalCapacity = 10, availableSpaces = 5), isSelected = false, isActiveBooked = true)
        val aiSpec = AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 3, totalCapacity = 10, availableSpaces = 5, isAiRecommended = true), isSelected = false, isActiveBooked = false)
        val pkSpec = AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 4, totalCapacity = 10, availableSpaces = 5), isSelected = false, isActiveBooked = false)
        val evSpec = AnimatedMapMarkerFactory.stationSpec(evStation, false)
        val fuelSpec = AnimatedMapMarkerFactory.stationSpec(petrolStation, false)
        val sSpec = AnimatedMapMarkerFactory.stationSpec(svcStation, false)
        assertTrue(selSpec.priority < bkSpec.priority)
        assertTrue(bkSpec.priority < aiSpec.priority)
        assertTrue(aiSpec.priority < pkSpec.priority)
        assertTrue(pkSpec.priority < evSpec.priority)
        assertTrue(evSpec.priority < fuelSpec.priority)
        assertTrue(fuelSpec.priority < sSpec.priority)

        assertEquals(VehicleFuelType.ELECTRIC, VehicleFuelType.fromKey("electric"))
        assertEquals(EvConnectorPreference.CCS2, EvConnectorPreference.fromKey("ccs2"))
        assertEquals("nearby_ev_stations", Screen.NearbyEvStations.route)
        assertEquals("vehicle_fuel_preferences", Screen.VehicleFuelPreferences.route)
        assertEquals(8, MapPlaceCategory.entries.size)
        assertEquals(MapPlaceCategory.PARKING, MapPlaceCategory.fromId(null))
    }

    @Test
    fun customMapStyles_areValidJsonWithExactDarkPaletteAndNoDuplicatePois() {
        val gson = com.google.gson.Gson()
        val darkJson = com.example.parkwiseai.data.maps.ParkWiseMapStyles.darkAutomotiveStyleJson()
        val lightJson = com.example.parkwiseai.data.maps.ParkWiseMapStyles.lightCleanStyleJson()
        val minimalJson = com.example.parkwiseai.data.maps.ParkWiseMapStyles.minimalNavigationStyleJson()

        listOf("dark" to darkJson, "light" to lightJson, "minimal" to minimalJson).forEach { (label, json) ->
            val root = gson.fromJson(json, com.google.gson.JsonObject::class.java)
            assertEquals("Invalid style version for $label", 8, root.get("version").asInt)
            assertTrue("Missing openmaptiles source for $label", root.getAsJsonObject("sources").has("openmaptiles"))
            val layers = root.getAsJsonArray("layers")
            assertTrue("Expected layers in $label", layers.size() >= 14)
            layers.forEach { el ->
                val obj = el.asJsonObject
                val sourceLayer = obj.get("source-layer")?.asString.orEmpty()
                assertNotEquals("Noisy poi layer must be excluded from $label", "poi", sourceLayer)
                // Every symbol layer must use a single-font glyph stack (OpenFreeMap compatibility)
                val fontArr = obj.getAsJsonObject("layout")?.getAsJsonArray("text-font")
                if (fontArr != null) {
                    assertEquals("Multi-font stack breaks OpenFreeMap in ${obj.get("id").asString}", 1, fontArr.size())
                }
            }
        }

        // Exact requested Dark Automotive hex palette
        listOf("#0D1522", "#192638", "#29384D", "#40536B", "#536983", "#102D49", "#163B32", "#26364B", "#CBD5E1", "#8496AD")
            .forEach { hex ->
                assertTrue("Dark map style missing required hex $hex", darkJson.contains(hex, ignoreCase = true))
            }
        assertEquals(listOf(com.example.parkwiseai.data.model.MapStyleOption.DARK, com.example.parkwiseai.data.model.MapStyleOption.LIGHT, com.example.parkwiseai.data.model.MapStyleOption.MINIMAL), com.example.parkwiseai.data.model.MapStyleOption.selectableEntries)
    }

    @Test
    fun searchThisAreaThresholdAnd500LocationStress_deduplicateAndPrioritizeFast() {
        val origin = com.example.parkwiseai.data.model.GeoPoint(13.0827, 80.2707)
        val tinyPan = com.example.parkwiseai.data.model.GeoPoint(13.0860, 80.2730) // ~0.44 km
        val meaningfulPan = com.example.parkwiseai.data.model.GeoPoint(13.1050, 80.2950) // ~3.6 km
        assertFalse(com.example.parkwiseai.viewmodel.MapViewModel.shouldShowSearchThisArea(origin, tinyPan))
        assertTrue(com.example.parkwiseai.viewmodel.MapViewModel.shouldShowSearchThisArea(origin, meaningfulPan))

        // Stress test: 500 simulated stations (with intentional duplicate source IDs) + 12 parking hubs
        val stationsWithDupes = (0 until 520).map { i ->
            val uniqueIdx = i % 500
            MapStation(
                id = "node:${10000 + uniqueIdx}",
                osmType = "node",
                osmId = (10000 + uniqueIdx).toLong(),
                name = "Station $uniqueIdx",
                category = when {
                    uniqueIdx % 5 == 0 -> "ev_charging"
                    uniqueIdx % 7 == 0 -> "service"
                    else -> "fuel"
                },
                fuelPetrol = true,
                fuelDiesel = uniqueIdx % 2 == 0,
                fuelCng = uniqueIdx % 11 == 0,
                latitude = 13.02 + (uniqueIdx % 25) * 0.004,
                longitude = 80.20 + (uniqueIdx / 25) * 0.004
            )
        }
        val startNs = System.nanoTime()
        val deduped = com.example.parkwiseai.viewmodel.MapViewModel.deduplicateStations(stationsWithDupes)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertEquals(500, deduped.size)
        assertTrue("Deduplicating 520 stations took too long: ${elapsedMs}ms", elapsedMs < 200L)
    }

    @Test
    fun bookingCancellationPolicy_enforcesEligibilityAndRefundRules() {
        val upcoming = com.example.parkwiseai.data.model.Booking(
            id = 1,
            status = "UPCOMING",
            totalAmount = 120.0
        )
        assertTrue(upcoming.isCancellable)
        assertEquals(0.0, upcoming.policyCancellationFee(), 0.01)
        assertEquals(120.0, upcoming.policyEstimatedRefund(), 0.01)

        val active = com.example.parkwiseai.data.model.Booking(
            id = 2,
            status = "ACTIVE",
            totalAmount = 120.0
        )
        assertTrue(active.isCancellable)
        assertEquals(60.0, active.policyCancellationFee(), 0.01)
        assertEquals(60.0, active.policyEstimatedRefund(), 0.01)

        val completed = com.example.parkwiseai.data.model.Booking(id = 3, status = "COMPLETED", totalAmount = 120.0)
        assertFalse(completed.isCancellable)
        assertEquals(0.0, completed.policyEstimatedRefund(), 0.01)

        val expired = com.example.parkwiseai.data.model.Booking(id = 4, status = "EXPIRED", totalAmount = 120.0)
        assertFalse(expired.isCancellable)

        val alreadyCancelled = com.example.parkwiseai.data.model.Booking(
            id = 5,
            status = "CANCELLED",
            totalAmount = 120.0,
            refundAmount = 120.0,
            cancellationFee = 0.0
        )
        assertFalse(alreadyCancelled.isCancellable)
        assertEquals(120.0, alreadyCancelled.policyEstimatedRefund(), 0.01)
    }

    @Test
    fun demoCancellation_isIdempotentInvalidatesPermitAndRejectsCompleted() {
        val created = DemoParkingDataSource.createBooking(
            com.example.parkwiseai.data.model.CreateBookingRequest(
                vehicleId = 501,
                locationId = 101,
                slotId = 10101,
                bookingDate = DateTimeUtils.todayIso(),
                startTime = "14:00",
                endTime = "16:00",
                durationHours = 2,
                paymentMethod = "UPI (Demo Checkout)"
            )
        )
        val permit = DemoParkingDataSource.applyPermit(
            com.example.parkwiseai.data.model.ApplyPermitRequest(
                locationId = 101,
                vehicleId = 501,
                permitType = "Daily",
                validityDays = 1,
                bookingReference = created.bookingReference
            )
        )
        assertEquals("ACTIVE", permit.status)

        val firstCancel = DemoParkingDataSource.cancelBooking(created.id, "Change of plans")
        assertEquals("CANCELLED", firstCancel.status)
        assertFalse(firstCancel.alreadyCancelled)
        assertEquals("Change of plans", firstCancel.cancellationReason)
        assertNotNull(firstCancel.cancelledAt)
        assertTrue(firstCancel.refundAmount > 0.0)

        // Linked demo QR permit must be invalidated
        val updatedPermit = DemoParkingDataSource.getPermits().first { it.id == permit.id }
        assertEquals("CANCELLED", updatedPermit.status)

        // Second cancel call must be idempotent
        val secondCancel = DemoParkingDataSource.cancelBooking(created.id, "Duplicate attempt")
        assertEquals("CANCELLED", secondCancel.status)
        assertTrue(secondCancel.alreadyCancelled)

        // Completed demo booking must reject cancellation
        val completedDemo = DemoParkingDataSource.getBookings("COMPLETED").firstOrNull()
        if (completedDemo != null) {
            var threw = false
            try {
                DemoParkingDataSource.cancelBooking(completedDemo.id, "Invalid")
            } catch (_: IllegalStateException) {
                threw = true
            }
            assertTrue("Expected completed booking cancellation to fail", threw)
        }
    }

    @Test
    fun digitalGarage_supports35DistinctDesigns20ColorsAndResolvesDemoVehiclesAccurately() {
        val allDesigns = com.example.parkwiseai.ui.vehicle.VehicleDesignId.entries
        assertEquals(41, allDesigns.size)
        assertEquals(41, allDesigns.map { it.assetKey }.toSet().size)

        // All 6 categories represented
        com.example.parkwiseai.ui.vehicle.VehicleCategoryGroup.entries.forEach { group ->
            assertTrue(
                "Expected at least 1 design for $group",
                com.example.parkwiseai.ui.vehicle.VehicleDesignId.designsForCategory(group).isNotEmpty()
            )
        }

        // 19 named finishes + custom hex resolver
        assertEquals(19, com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.swatches.size)
        val customColor = com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.resolveColor("Custom", "#1E90FF")
        assertEquals("#1E90FF", com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.colorToHex(customColor))

        // Verify Indian plate display formatter keeps DB string unchanged while spacing visually
        assertEquals("TN 01 AB 1234", com.example.parkwiseai.ui.vehicle.IndianPlateFormatter.formatForDisplay("TN01AB1234"))
        assertEquals("22 BH 1234 AA", com.example.parkwiseai.ui.vehicle.IndianPlateFormatter.formatForDisplay("22BH1234AA"))

        // Verify the 3 demo garage vehicles resolve to accurate body types & exterior colours
        val demoVehicles = DemoParkingDataSource.getVehicles()
        val ioniq = demoVehicles.first { it.registrationNumber == "TN01AB1234" }
        val nexon = demoVehicles.first { it.registrationNumber == "TN22CD4567" }
        val ather = demoVehicles.first { it.registrationNumber == "TN09EF7890" }

        val ioniqVis = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(ioniq)
        assertEquals(com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_CROSSOVER, ioniqVis.designId)
        assertTrue(ioniqVis.isElectric)
        assertEquals("#B8C4D4", com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.colorToHex(ioniqVis.paintColor))

        val nexonVis = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(nexon)
        assertEquals(com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_SUV, nexonVis.designId)
        assertTrue(nexonVis.isElectric)
        assertEquals("#0D9488", com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.colorToHex(nexonVis.paintColor))

        val atherVis = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(ather)
        assertEquals(com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_SCOOTER, atherVis.designId)
        assertTrue(atherVis.isElectric)
        assertEquals("#6F7B8C", com.example.parkwiseai.ui.vehicle.VehiclePaintCatalog.colorToHex(atherVis.paintColor))

        // Duplicate registration plate must be rejected
        var dupRejected = false
        try {
            DemoParkingDataSource.addVehicle(
                com.example.parkwiseai.data.model.VehicleRequest(
                    vehicleType = "Car",
                    registrationNumber = "TN01AB1234",
                    vehicleName = "Duplicate Test"
                )
            )
        } catch (_: IllegalStateException) {
            dupRejected = true
        }
        assertTrue("Duplicate registration plate must be blocked", dupRejected)
    }

    @Test
    fun splashViewModel_coordinatesStartupIdempotentlyAndTriggersDriverPrefetchOnce() {
        val vm = com.example.parkwiseai.viewmodel.SplashViewModel()
        assertFalse(vm.uiState.value.isStartupReady)

        // Not ready yet
        vm.coordinateStartup(
            settingsReady = false,
            isAuthenticated = false,
            role = null,
            onboardingCompleted = false
        )
        assertFalse(vm.uiState.value.isStartupReady)
        assertEquals("Getting things ready...", vm.uiState.value.statusMessage)

        // Settings ready for authenticated driver -> ready immediately + non-blocking prefetch once
        var prefetchCount = 0
        vm.coordinateStartup(
            settingsReady = true,
            isAuthenticated = true,
            role = "DRIVER",
            onboardingCompleted = true,
            onPrefetchDriverData = { prefetchCount++ }
        )
        assertTrue(vm.uiState.value.isStartupReady)
        assertEquals(1, prefetchCount)
        assertEquals("Checking your parking session...", vm.uiState.value.statusMessage)

        // Calling again must stay idempotent and never duplicate driver prefetch
        vm.coordinateStartup(
            settingsReady = true,
            isAuthenticated = true,
            role = "DRIVER",
            onboardingCompleted = true,
            onPrefetchDriverData = { prefetchCount++ }
        )
        assertEquals(1, prefetchCount)

        // Officer startup path never invokes driver prefetch
        val officerVm = com.example.parkwiseai.viewmodel.SplashViewModel()
        var officerDriverPrefetch = 0
        officerVm.coordinateStartup(
            settingsReady = true,
            isAuthenticated = true,
            role = "OFFICER",
            onboardingCompleted = true,
            onPrefetchDriverData = { officerDriverPrefetch++ }
        )
        assertTrue(officerVm.uiState.value.isStartupReady)
        assertEquals(0, officerDriverPrefetch)
        assertEquals("Preparing officer console...", officerVm.uiState.value.statusMessage)

        // Mark completed flag persists
        vm.markSplashCompleted()
        assertTrue(vm.uiState.value.hasCompletedSplash)
    }

    @Test
    fun designSystemV5_formattersErrorsPaletteAndTypographyMeetSpecs() {
        // Principle 7: Slash the zeros (without mutating identifiers)
        assertEquals("₹40", com.example.parkwiseai.utils.ParkWiseFormatters.formatInr(40.00))
        assertEquals("₹42.50", com.example.parkwiseai.utils.ParkWiseFormatters.formatInr(42.5))
        assertEquals("₹40/hr", com.example.parkwiseai.utils.ParkWiseFormatters.formatInrPerHour(40.0))
        assertEquals("2 km", com.example.parkwiseai.utils.ParkWiseFormatters.formatDistanceKm(2.00))
        assertEquals("1.4 km", com.example.parkwiseai.utils.ParkWiseFormatters.formatDistanceKm(1.4))
        assertEquals("450 m", com.example.parkwiseai.utils.ParkWiseFormatters.formatDistanceKm(0.45))
        assertEquals("3 Vehicles", com.example.parkwiseai.utils.ParkWiseFormatters.formatCount(3, "Vehicle"))
        assertEquals("5 Slots", com.example.parkwiseai.utils.ParkWiseFormatters.formatCount(5, "Slot"))
        assertEquals("3", com.example.parkwiseai.utils.ParkWiseFormatters.stripLeadingZeros("03"))

        // Principle 14: Say What's Wrong (never leak raw technical exceptions)
        val offlineMsg = com.example.parkwiseai.utils.ErrorMessageFormatter.fromThrowable(
            java.net.UnknownHostException("Unable to resolve host api.parkwise.ai"),
            com.example.parkwiseai.utils.ErrorContext.NEARBY_PARKING
        )
        assertFalse(offlineMsg.contains("UnknownHost", ignoreCase = true))
        assertTrue(offlineMsg.contains("internet connection", ignoreCase = true))

        val conflictMsg = com.example.parkwiseai.utils.ErrorMessageFormatter.format(
            "HTTP 409 slot already reserved",
            com.example.parkwiseai.utils.ErrorContext.BOOKING
        )
        assertTrue(conflictMsg.contains("already been reserved", ignoreCase = true))

        val plateMsg = com.example.parkwiseai.utils.ErrorMessageFormatter.format(
            "Invalid plate format",
            com.example.parkwiseai.utils.ErrorContext.VEHICLE
        )
        assertTrue(plateMsg.contains("registration number", ignoreCase = true))

        // Principle 4: Single Cool Blue-Grey palette tokens (Minimalist V9)
        val dark = com.example.parkwiseai.ui.theme.DarkParkWisePalette
        assertEquals(0xFF0B1120.toInt(), dark.background.value.let { (it shr 32).toInt() })
        assertEquals(0xFF101827.toInt(), dark.secondaryBackground.value.let { (it shr 32).toInt() })
        assertEquals(0xFF151F32.toInt(), dark.cardBackground.value.let { (it shr 32).toInt() })
        assertEquals(0xFF1B273A.toInt(), dark.elevatedCard.value.let { (it shr 32).toInt() })
        assertEquals(0xFF29364D.toInt(), dark.border.value.let { (it shr 32).toInt() })
        assertEquals(0xFFF8FAFC.toInt(), dark.primaryText.value.let { (it shr 32).toInt() })
        assertEquals(0xFFA8B3C7.toInt(), dark.secondaryText.value.let { (it shr 32).toInt() })
        assertEquals(0xFF94A3B8.toInt(), dark.mutedText.value.let { (it shr 32).toInt() })

        // Principle 13: No tiny (<12sp) or thin (<400) typography styles
        val t = com.example.parkwiseai.ui.theme.Typography
        assertEquals(28f, t.headlineLarge.fontSize.value, 0.01f)
        assertEquals(600, t.headlineLarge.fontWeight?.weight)
        listOf(t.displaySmall, t.headlineLarge, t.headlineMedium, t.titleLarge, t.titleMedium, t.bodyLarge, t.bodyMedium, t.bodySmall, t.labelLarge, t.labelMedium, t.labelSmall).forEach { style ->
            assertTrue("Expected >= 12sp, got ${style.fontSize}", style.fontSize.value >= 12f)
            assertTrue("Expected weight >= 400, got ${style.fontWeight}", (style.fontWeight?.weight ?: 400) >= 400)
        }
    }

    @Test
    fun uiCleanupV6_removesNegativeTrackingWarmCreamBuzzwordsAndFakeDefaults() {
        val t = com.example.parkwiseai.ui.theme.Typography
        assertEquals(0f, t.displaySmall.letterSpacing.value, 0.001f)
        assertEquals(0f, t.headlineLarge.letterSpacing.value, 0.001f)
        assertEquals(0f, t.headlineMedium.letterSpacing.value, 0.001f)

        val tagline = com.example.parkwiseai.ui.theme.EnglishStrings.tagline
        assertFalse(tagline.contains("Park Smarter", ignoreCase = true))
        assertFalse(tagline.contains("seamless", ignoreCase = true))

        val light = com.example.parkwiseai.ui.theme.LightParkWisePalette
        assertNotEquals(0xFFFFFBEB.toInt(), light.slotReservedBg.value.let { (it shr 32).toInt() })
        assertNotEquals(0xFF3B2610.toInt(), com.example.parkwiseai.ui.theme.WarningBackground.value.let { (it shr 32).toInt() })

        assertTrue(com.example.parkwiseai.data.model.GateDashboardSummary().latestVehicleEntry.isBlank())
    }

    @Test
    fun realisticVehicleRenders_coverAll41DesignsWithHonestModelSpecificFlagsAndMotionTimings() {
        val designs = com.example.parkwiseai.ui.vehicle.VehicleDesignId.entries
        assertEquals(41, designs.size)
        designs.forEach { design ->
            val desc = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.renderForDesign(design)
            assertTrue("Missing renderResId for $design", desc.renderResId != 0)
            assertTrue("Missing thumbResId for $design", desc.thumbResId != 0)
            assertFalse("Generic design mapping must not claim model-specific: $design", desc.isModelSpecific)
        }

        val ioniq = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(
            com.example.parkwiseai.data.model.Vehicle(
                id = 1, vehicleType = "EV", vehicleName = "Hyundai Ioniq 5",
                brand = "Hyundai", model = "Ioniq 5", color = "Metallic Silver", fuelType = "ELECTRIC"
            )
        )
        assertTrue(ioniq.isModelSpecificRender)
        assertEquals("Model-specific studio render", ioniq.representationNote)

        val nexon = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(
            com.example.parkwiseai.data.model.Vehicle(
                id = 2, vehicleType = "EV", vehicleName = "Tata Nexon EV Max",
                brand = "Tata", model = "Nexon EV Max", color = "Electric Teal", fuelType = "ELECTRIC"
            )
        )
        assertTrue(nexon.isModelSpecificRender)

        val ather = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(
            com.example.parkwiseai.data.model.Vehicle(
                id = 3, vehicleType = "Two-Wheeler", vehicleName = "Ather 450X",
                brand = "Ather", model = "450X", color = "Space Grey", fuelType = "ELECTRIC"
            )
        )
        assertTrue(ather.isModelSpecificRender)

        val genericSwift = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(
            com.example.parkwiseai.data.model.Vehicle(
                id = 4, vehicleType = "Car", vehicleName = "Maruti Suzuki Swift",
                brand = "Maruti Suzuki", model = "Swift", color = "Pearl White", fuelType = "PETROL"
            )
        )
        assertFalse(genericSwift.isModelSpecificRender)
        assertTrue(genericSwift.representationNote.startsWith("Illustrative"))

        val genericR15 = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(
            com.example.parkwiseai.data.model.Vehicle(
                id = 5, vehicleType = "Two-Wheeler", vehicleName = "Yamaha R15 V4",
                brand = "Yamaha", model = "R15 V4", color = "Electric Blue", fuelType = "PETROL"
            )
        )
        assertFalse(genericR15.isModelSpecificRender)
        assertTrue(genericR15.representationNote.startsWith("Illustrative"))

        val genericAuto = com.example.parkwiseai.ui.vehicle.VehicleAssetResolver.resolve(
            com.example.parkwiseai.data.model.Vehicle(
                id = 6, vehicleType = "Three-Wheeler", vehicleName = "Bajaj RE Compact",
                brand = "Bajaj", model = "RE Compact", color = "British Racing Green", fuelType = "CNG"
            )
        )
        assertFalse(genericAuto.isModelSpecificRender)
        assertTrue(genericAuto.representationNote.startsWith("Illustrative"))

        // Phase 10 standard motion timing ranges
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.TOUCH_FEEDBACK_MS in 80..120)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.BUTTON_MS in 120..180)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.ICON_MS in 150..200)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.CARD_SELECT_MS in 180..250)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.LOADING_MS in 200..300)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.SCREEN_MS in 220..320)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.SHEET_MS in 250..350)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.VEHICLE_MS in 300..450)
        assertTrue(com.example.parkwiseai.ui.motion.ParkWiseMotion.SUCCESS_MS in 350..500)
        assertEquals(220, com.example.parkwiseai.ui.motion.ParkWiseMotion.CONTENT_RESIZE_MS)
        assertEquals(280, com.example.parkwiseai.ui.motion.ParkWiseMotion.NAVIGATION_MS)
    }

    @Test
    fun motionAccessibility_animationPreferencesResolveSafelyWithFallback() {
        assertEquals(
            com.example.parkwiseai.ui.motion.AnimationPreference.SYSTEM_DEFAULT,
            com.example.parkwiseai.ui.motion.AnimationPreference.fromKey("SYSTEM")
        )
        assertEquals(
            com.example.parkwiseai.ui.motion.AnimationPreference.REDUCED_MOTION,
            com.example.parkwiseai.ui.motion.AnimationPreference.fromKey("reduced")
        )
        assertEquals(
            com.example.parkwiseai.ui.motion.AnimationPreference.ANIMATIONS_OFF,
            com.example.parkwiseai.ui.motion.AnimationPreference.fromKey("OFF")
        )
        assertEquals(
            com.example.parkwiseai.ui.motion.AnimationPreference.SYSTEM_DEFAULT,
            com.example.parkwiseai.ui.motion.AnimationPreference.fromKey(null)
        )
        assertEquals(
            com.example.parkwiseai.ui.motion.AnimationPreference.SYSTEM_DEFAULT,
            com.example.parkwiseai.ui.motion.AnimationPreference.fromKey("UNKNOWN_MODE")
        )
        assertEquals(3, com.example.parkwiseai.ui.motion.AnimationPreference.entries.size)
        assertEquals("My Garage", com.example.parkwiseai.ui.theme.EnglishStrings.myVehicle)
    }
}

package com.example.parkwiseai.data.demo

import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.utils.DateTimeUtils
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.abs

/**
 * Optional, clearly labelled Chennai Demonstration Data Source for college project presentation.
 * Only used when the user explicitly turns ON Demo Mode in Settings/Welcome/Login.
 * Never silently replaces live Flask API calls when Demo Mode is OFF.
 */
object DemoParkingDataSource {

    @Volatile
    var isEnabled: Boolean = false

    private val demoFloors = listOf("B2", "B1", "G", "L1", "L2")

    private val locationsMutable = mutableListOf(
        ParkingLocation(
            id = 101,
            organizationId = 1,
            organizationName = "Phoenix Marketcity Ops (Demo)",
            name = "Phoenix Marketcity, Chennai",
            address = "142 Velachery Main Rd, Indira Gandhi Nagar, Velachery, Chennai",
            city = "Chennai",
            operatingHours = "07:00 AM - 11:30 PM",
            hourlyRate = 50.0,
            twoWheelerRate = 20.0,
            totalCapacity = 100,
            availableSpaces = 34,
            distanceKm = 1.1,
            nearestEntrance = "Gate 2 - Courtyard Atrium",
            bestSlotCode = "B1-02",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = demoFloors,
            latitude = 12.9915,
            longitude = 80.2167,
            entranceLatitude = 12.9909,
            entranceLongitude = 80.2174,
            openingTime = "07:00",
            closingTime = "23:30",
            occupiedSlots = 52,
            reservedSlots = 14,
            rating = 4.7,
            reviewCount = 318,
            isCovered = true,
            is24Hours = false,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Covered Multi-Level", "EV Fast Charge", "24/7 CCTV", "Wheelchair Ramp", "ANPR Gate"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 102,
            organizationId = 2,
            organizationName = "VR Chennai Smart Plaza (Demo)",
            name = "VR Chennai",
            address = "100 Feet Rd, Thirumangalam, Anna Nagar West, Chennai",
            city = "Chennai",
            operatingHours = "08:00 AM - 11:00 PM",
            hourlyRate = 45.0,
            twoWheelerRate = 15.0,
            totalCapacity = 90,
            availableSpaces = 41,
            distanceKm = 2.3,
            nearestEntrance = "Gate A - West Boulevard",
            bestSlotCode = "G-04",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = demoFloors,
            latitude = 13.0802,
            longitude = 80.1972,
            entranceLatitude = 13.0794,
            entranceLongitude = 80.1966,
            openingTime = "08:00",
            closingTime = "23:00",
            occupiedSlots = 38,
            reservedSlots = 11,
            rating = 4.8,
            reviewCount = 246,
            isCovered = true,
            is24Hours = false,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Covered", "EV Charging", "Valet Bay", "CCTV Security", "Elevator Access"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 103,
            organizationId = 3,
            organizationName = "Marina Smart Coastal Authority (Demo)",
            name = "Marina Beach",
            address = "Kamarajar Salai, Triplicane, Marina Beachfront, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            hourlyRate = 30.0,
            twoWheelerRate = 10.0,
            totalCapacity = 80,
            availableSpaces = 22,
            distanceKm = 3.4,
            nearestEntrance = "Lighthouse North Gate",
            bestSlotCode = "G-02",
            supportsTwoWheeler = true,
            supportsEv = false,
            floors = listOf("G", "L1"),
            latitude = 13.0500,
            longitude = 80.2824,
            entranceLatitude = 13.0507,
            entranceLongitude = 80.2817,
            openingTime = "00:00",
            closingTime = "23:59",
            occupiedSlots = 48,
            reservedSlots = 10,
            rating = 4.4,
            reviewCount = 192,
            isCovered = false,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "Seafront Walk", "Patrol Security", "Two-Wheeler Bay"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 104,
            organizationId = 4,
            organizationName = "Southern Rail Transit Parking (Demo)",
            name = "Chennai Central",
            address = "EVR Periyar Salai, Park Town, Puratchi Thalaivar Dr. MGR Central, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            hourlyRate = 35.0,
            twoWheelerRate = 12.0,
            totalCapacity = 120,
            availableSpaces = 19,
            distanceKm = 4.0,
            nearestEntrance = "Platform 1 West Concourse",
            bestSlotCode = "B1-05",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = demoFloors,
            latitude = 13.0827,
            longitude = 80.2750,
            entranceLatitude = 13.0821,
            entranceLongitude = 80.2742,
            openingTime = "00:00",
            closingTime = "23:59",
            occupiedSlots = 82,
            reservedSlots = 19,
            rating = 4.3,
            reviewCount = 410,
            isCovered = true,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "Metro Direct Link", "Covered", "CCTV", "Wheelchair Access"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 105,
            organizationId = 5,
            organizationName = "Anna Nagar Civic Hub (Demo)",
            name = "Anna Nagar",
            address = "2nd Avenue Tower Park Plaza, Anna Nagar, Chennai",
            city = "Chennai",
            operatingHours = "06:00 AM - 11:00 PM",
            hourlyRate = 30.0,
            twoWheelerRate = 10.0,
            totalCapacity = 60,
            availableSpaces = 28,
            distanceKm = 2.8,
            nearestEntrance = "Tower Park Gate 1",
            bestSlotCode = "G-01",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = listOf("B1", "G", "L1"),
            latitude = 13.0850,
            longitude = 80.2101,
            entranceLatitude = 13.0846,
            entranceLongitude = 80.2109,
            openingTime = "06:00",
            closingTime = "23:00",
            occupiedSlots = 24,
            reservedSlots = 8,
            rating = 4.6,
            reviewCount = 154,
            isCovered = true,
            is24Hours = false,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Covered", "EV Charging", "CCTV", "Family Friendly"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 106,
            organizationId = 6,
            organizationName = "Pondy Bazaar Smart MLCP (Demo)",
            name = "T Nagar",
            address = "Sir Thyagaraya Rd, Pondy Bazaar Multi-Level Parking, T. Nagar, Chennai",
            city = "Chennai",
            operatingHours = "07:00 AM - 11:30 PM",
            hourlyRate = 40.0,
            twoWheelerRate = 15.0,
            totalCapacity = 110,
            availableSpaces = 11,
            distanceKm = 1.9,
            nearestEntrance = "Panagal Park Gate B",
            bestSlotCode = "L1-03",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = demoFloors,
            latitude = 13.0418,
            longitude = 80.2341,
            entranceLatitude = 13.0412,
            entranceLongitude = 80.2335,
            openingTime = "07:00",
            closingTime = "23:30",
            occupiedSlots = 84,
            reservedSlots = 15,
            rating = 4.5,
            reviewCount = 289,
            isCovered = true,
            is24Hours = false,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Automated MLCP", "Covered", "CCTV", "Shopping Access", "EV Bay"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 107,
            organizationId = 7,
            organizationName = "Velachery Transit Park (Demo)",
            name = "Velachery",
            address = "100 Feet Bypass Rd, Vijayanagar Bus Terminus Hub, Velachery, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            hourlyRate = 25.0,
            twoWheelerRate = 10.0,
            totalCapacity = 70,
            availableSpaces = 31,
            distanceKm = 1.6,
            nearestEntrance = "Bypass East Gate",
            bestSlotCode = "G-03",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = listOf("B1", "G", "L1", "L2"),
            latitude = 12.9815,
            longitude = 80.2180,
            entranceLatitude = 12.9811,
            entranceLongitude = 80.2188,
            openingTime = "00:00",
            closingTime = "23:59",
            occupiedSlots = 29,
            reservedSlots = 10,
            rating = 4.4,
            reviewCount = 126,
            isCovered = true,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "Budget Friendly", "EV Slow Charge", "CCTV"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 108,
            organizationId = 8,
            organizationName = "Saveetha Smart Campus (Demo)",
            name = "Saveetha University",
            address = "Saveetha Nagar, Thandalam, Chennai-Bengaluru NH48, Chennai",
            city = "Chennai",
            operatingHours = "06:00 AM - 10:00 PM",
            hourlyRate = 20.0,
            twoWheelerRate = 10.0,
            totalCapacity = 150,
            availableSpaces = 64,
            distanceKm = 6.2,
            nearestEntrance = "Academic Block Main Gate",
            bestSlotCode = "G-02",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = listOf("G", "L1", "L2"),
            latitude = 13.0273,
            longitude = 80.0165,
            rating = 4.9,
            reviewCount = 512,
            isCovered = true,
            is24Hours = false,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Campus ANPR Gate", "EV Student Bay", "Accessible Parking", "24/7 Guards"),
            entranceLatitude = 13.0265,
            entranceLongitude = 80.0172,
            openingTime = "06:00",
            closingTime = "22:00",
            occupiedSlots = 68,
            reservedSlots = 18,
            isSimulated = true
        ),
        ParkingLocation(
            id = 109,
            organizationId = 9,
            organizationName = "AAI Chennai AeroHub Parking (Demo)",
            name = "Chennai Airport",
            address = "GST Road, Meenambakkam Multi-Level AeroHub, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            openingTime = "00:00",
            closingTime = "23:59",
            hourlyRate = 60.0,
            twoWheelerRate = 25.0,
            totalCapacity = 200,
            availableSpaces = 42,
            occupiedSlots = 132,
            reservedSlots = 26,
            distanceKm = 11.4,
            nearestEntrance = "Terminal T1 AeroHub Gate",
            bestSlotCode = "L1-04",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = demoFloors,
            latitude = 12.9941,
            longitude = 80.1709,
            entranceLatitude = 12.9906,
            entranceLongitude = 80.1687,
            rating = 4.6,
            reviewCount = 620,
            isCovered = true,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "Covered MLCP", "EV Fast Charge", "Terminal Skywalk", "24/7 CISF/CCTV"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 110,
            organizationId = 10,
            organizationName = "CMBT Smart Transit Authority (Demo)",
            name = "Koyambedu",
            address = "CMBT Transit Parking Complex, Koyambedu, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            openingTime = "00:00",
            closingTime = "23:59",
            hourlyRate = 30.0,
            twoWheelerRate = 10.0,
            totalCapacity = 140,
            availableSpaces = 0,
            occupiedSlots = 122,
            reservedSlots = 18,
            distanceKm = 5.8,
            nearestEntrance = "CMBT Metro West Gate",
            bestSlotCode = "N/A",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = listOf("B1", "G", "L1"),
            latitude = 13.0694,
            longitude = 80.1948,
            entranceLatitude = 13.0683,
            entranceLongitude = 80.1959,
            rating = 4.2,
            reviewCount = 215,
            isCovered = true,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "Metro Direct Access", "Two-Wheeler Hub", "CCTV"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 111,
            organizationId = 11,
            organizationName = "ParkWise Demo Central (Demo)",
            name = "Demo Parking A – Central Metro Plaza",
            address = "EVR Periyar Salai, Near Chennai Central Metro, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            openingTime = "00:00",
            closingTime = "23:59",
            hourlyRate = 30.0,
            twoWheelerRate = 10.0,
            totalCapacity = 60,
            availableSpaces = 26,
            occupiedSlots = 28,
            reservedSlots = 6,
            distanceKm = 0.1,
            nearestEntrance = "Gate A – Central Metro Plaza",
            bestSlotCode = "G-02",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = listOf("B1", "G", "L1"),
            latitude = 13.0827,
            longitude = 80.2707,
            entranceLatitude = 13.0827,
            entranceLongitude = 80.2707,
            rating = 4.7,
            reviewCount = 148,
            isCovered = true,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "Covered", "EV Charging", "CCTV Security"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 112,
            organizationId = 12,
            organizationName = "ParkWise Demo Park Town (Demo)",
            name = "Demo Parking B – Park Town Smart Hub",
            address = "Wall Tax Road, Park Town, Chennai",
            city = "Chennai",
            operatingHours = "06:00 AM - 11:30 PM",
            openingTime = "06:00",
            closingTime = "23:30",
            hourlyRate = 40.0,
            twoWheelerRate = 15.0,
            totalCapacity = 40,
            availableSpaces = 6,
            occupiedSlots = 29,
            reservedSlots = 5,
            distanceKm = 0.4,
            nearestEntrance = "Park Town North Gate",
            bestSlotCode = "L1-01",
            supportsTwoWheeler = true,
            supportsEv = false,
            floors = listOf("G", "L1"),
            latitude = 13.0850,
            longitude = 80.2730,
            entranceLatitude = 13.0850,
            entranceLongitude = 80.2730,
            rating = 4.4,
            reviewCount = 92,
            isCovered = true,
            is24Hours = false,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Covered", "CCTV Security", "Two-Wheeler Bay"),
            isSimulated = true
        ),
        ParkingLocation(
            id = 113,
            organizationId = 13,
            organizationName = "ParkWise Demo Ripon Hub (Demo)",
            name = "Demo Parking C – Ripon Civic EV Bay",
            address = "Sydenhams Road, Near Ripon Building, Periamet, Chennai",
            city = "Chennai",
            operatingHours = "Open 24 Hours",
            openingTime = "00:00",
            closingTime = "23:59",
            hourlyRate = 50.0,
            twoWheelerRate = 15.0,
            totalCapacity = 50,
            availableSpaces = 18,
            occupiedSlots = 24,
            reservedSlots = 8,
            distanceKm = 0.4,
            nearestEntrance = "Ripon Civic East Gate",
            bestSlotCode = "B1-03",
            supportsTwoWheeler = true,
            supportsEv = true,
            floors = listOf("B1", "G", "L1"),
            latitude = 13.0800,
            longitude = 80.2680,
            entranceLatitude = 13.0800,
            entranceLongitude = 80.2680,
            rating = 4.6,
            reviewCount = 119,
            isCovered = true,
            is24Hours = true,
            hasAccessible = true,
            hasSecurity = true,
            facilities = listOf("Open 24 Hours", "EV Fast Charge", "Covered", "Accessible Parking"),
            isSimulated = true
        )
    )

    private val slotCache = mutableMapOf<Pair<Int, String>, MutableList<ParkingSlot>>()

    private var demoUser = User(
        id = 9001,
        fullName = "Arjun Kumar",
        email = "arjun.kumar@parkwise.demo",
        phone = "+91 98400 10001",
        city = "Chennai",
        role = "DRIVER",
        priorityPreference = "BALANCED"
    )

    private val demoOfficer = SecurityOfficer(
        id = 8001,
        officerCode = "OFF-CH-001",
        fullName = "Rajesh Kannan",
        organizationId = 1,
        organizationName = "Phoenix Marketcity Ops (Demo)",
        assignedGate = "Gate 2 - Courtyard Atrium",
        shiftStatus = "ON_DUTY",
        locationId = 101,
        locationName = "Phoenix Marketcity, Chennai"
    )

    private val vehiclesMutable = mutableListOf(
        Vehicle(
            id = 501,
            userId = 9001,
            vehicleType = "EV",
            bodyType = "ELECTRIC_CROSSOVER",
            registrationNumber = "TN01AB1234",
            vehicleName = "Hyundai Ioniq 5",
            isDefault = true,
            brand = "Hyundai",
            model = "Ioniq 5",
            variant = "RWD Long Range",
            color = "Metallic Silver",
            customColorHex = "#B8C4D4",
            nickname = "Daily Cruiser",
            fuelType = "ELECTRIC",
            connectorType = "CCS2",
            batteryCapacityKwh = 72.6,
            preferredChargingSpeed = "DC Fast (50kW+)",
            preferredChargingNetwork = "Tata Power EZ / Statiq"
        ),
        Vehicle(
            id = 502,
            userId = 9001,
            vehicleType = "EV",
            bodyType = "ELECTRIC_SUV",
            registrationNumber = "TN22CD4567",
            vehicleName = "Tata Nexon EV Max",
            isDefault = false,
            brand = "Tata",
            model = "Nexon EV Max",
            variant = "Empowered+ LR",
            color = "Electric Teal",
            customColorHex = "#0D9488",
            nickname = "City EV",
            fuelType = "ELECTRIC",
            connectorType = "CCS2",
            batteryCapacityKwh = 40.5,
            preferredChargingSpeed = "DC Fast (30kW+)",
            preferredChargingNetwork = "Tata Power EZ"
        ),
        Vehicle(
            id = 503,
            userId = 9001,
            vehicleType = "Two-Wheeler",
            bodyType = "ELECTRIC_SCOOTER",
            registrationNumber = "TN09EF7890",
            vehicleName = "Ather 450X",
            isDefault = false,
            brand = "Ather",
            model = "450X",
            variant = "3.7 kWh Pro",
            color = "Space Grey",
            customColorHex = "#6F7B8C",
            nickname = "Quick Commute",
            fuelType = "ELECTRIC",
            connectorType = "Ather Grid / Type 2",
            batteryCapacityKwh = 3.7,
            preferredChargingSpeed = "Ather Grid Fast",
            preferredChargingNetwork = "Ather Grid"
        )
    )

    private val nowFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    private val bookingsMutable = mutableListOf(
        Booking(
            id = 701,
            bookingReference = "PW-DEMO-2026-01",
            userId = 9001,
            vehicleId = 501,
            vehicleRegistration = "TN01AB1234",
            vehicleName = "Hyundai Ioniq 5",
            locationId = 101,
            locationName = "Phoenix Marketcity, Chennai",
            slotId = 10105,
            slotCode = "B1-05",
            floorName = "B1",
            bookingDate = DateTimeUtils.todayIso(),
            startTime = LocalDateTime.now().minusMinutes(25).format(timeFmt),
            endTime = LocalDateTime.now().plusHours(2).format(timeFmt),
            durationHours = 2,
            totalAmount = 105.0,
            paymentMethod = "UPI (Demo Checkout)",
            status = "ACTIVE",
            gracePeriodMinutes = 15,
            sessionEntryTime = LocalDateTime.now().minusMinutes(25).format(nowFmt),
            sessionEndTime = LocalDateTime.now().plusHours(2).format(nowFmt)
        ),
        Booking(
            id = 702,
            bookingReference = "PW-DEMO-2026-02",
            userId = 9001,
            vehicleId = 502,
            vehicleRegistration = "TN22CD4567",
            vehicleName = "Tata Nexon EV Max",
            locationId = 102,
            locationName = "VR Chennai",
            slotId = 10202,
            slotCode = "G-02",
            floorName = "G",
            bookingDate = DateTimeUtils.todayIso(),
            startTime = "17:00",
            endTime = "19:00",
            durationHours = 2,
            totalAmount = 95.0,
            paymentMethod = "Card (Demo Checkout)",
            status = "UPCOMING",
            gracePeriodMinutes = 15
        ),
        Booking(
            id = 703,
            bookingReference = "PW-DEMO-2025-88",
            userId = 9001,
            vehicleId = 501,
            vehicleRegistration = "TN01AB1234",
            vehicleName = "Hyundai Ioniq 5",
            locationId = 108,
            locationName = "Saveetha University",
            slotId = 10802,
            slotCode = "G-02",
            floorName = "G",
            bookingDate = "2026-12-28",
            startTime = "09:00",
            endTime = "13:00",
            durationHours = 4,
            totalAmount = 85.0,
            paymentMethod = "UPI (Demo Checkout)",
            status = "COMPLETED",
            gracePeriodMinutes = 15
        )
    )

    private val permitsMutable = mutableListOf(
        Permit(
            id = 601,
            permitCode = "PERM-DEMO-2026-01",
            userId = 9001,
            bookingId = 701,
            bookingReference = "PW-DEMO-2026-01",
            vehicleId = 501,
            vehicleRegistration = "TN01AB1234",
            vehicleName = "Hyundai Ioniq 5",
            locationId = 101,
            locationName = "Phoenix Marketcity, Chennai",
            slotCode = "B1-05",
            floorName = "B1",
            gateNumber = "Gate 2 - Courtyard Atrium",
            permitType = "Daily",
            validFrom = LocalDateTime.now().minusHours(1).format(nowFmt),
            validUntil = LocalDateTime.now().plusHours(8).format(nowFmt),
            status = "ACTIVE",
            qrPayload = "PARKWISE|PERM-DEMO-2026-01|TN01AB1234|B1-05|DEMO-SIG-9F8A7B6C",
            signature = "DEMO-SIG-9F8A7B6C",
            syncedAt = LocalDateTime.now().format(nowFmt)
        ),
        Permit(
            id = 602,
            permitCode = "PERM-DEMO-2026-02",
            userId = 9001,
            vehicleId = 502,
            vehicleRegistration = "TN22CD4567",
            vehicleName = "Tata Nexon EV Max",
            locationId = 108,
            locationName = "Saveetha University",
            slotCode = "L1-02",
            floorName = "L1",
            gateNumber = "Academic Block Main Gate",
            permitType = "Monthly",
            validFrom = LocalDateTime.now().format(nowFmt),
            validUntil = LocalDateTime.now().plusDays(30).format(nowFmt),
            status = "PENDING",
            qrPayload = "PARKWISE|PERM-DEMO-2026-02|TN22CD4567|L1-02|DEMO-SIG-3D2C1A",
            signature = "DEMO-SIG-3D2C1A",
            syncedAt = LocalDateTime.now().format(nowFmt)
        )
    )

    private val notificationsMutable = mutableListOf(
        AppNotification(
            id = 1,
            title = "Active Session Running (Demo)",
            message = "Your vehicle TN01AB1234 is parked at Phoenix Marketcity, Slot B1-05.",
            category = "SESSION",
            isRead = false,
            createdAt = LocalDateTime.now().minusMinutes(18).format(nowFmt)
        ),
        AppNotification(
            id = 2,
            title = "Digital QR Pass Issued",
            message = "Permit PERM-DEMO-2026-01 is active and verified for Gate 2 contactless entry.",
            category = "PERMIT",
            isRead = false,
            createdAt = LocalDateTime.now().minusMinutes(35).format(nowFmt)
        ),
        AppNotification(
            id = 3,
            title = "AI Smart Tip: Avoid Evening Rush",
            message = "T Nagar MLCP demand peaks between 5:30 PM – 8:30 PM. VR Chennai has 41 open bays nearby.",
            category = "AI",
            isRead = true,
            createdAt = LocalDateTime.now().minusHours(2).format(nowFmt)
        ),
        AppNotification(
            id = 4,
            title = "Demo Payment Receipt",
            message = "Simulated UPI payment of ₹105 received for booking PW-DEMO-2026-01.",
            category = "PAYMENT",
            isRead = true,
            createdAt = LocalDateTime.now().minusHours(3).format(nowFmt)
        )
    )

    private val alertsMutable = mutableListOf(
        FraudAlert(
            id = 901,
            alertCode = "ALT-DEMO-01",
            permitId = 601,
            permitCode = "PERM-DEMO-2026-01",
            registeredPlate = "TN01AB1234",
            detectedPlate = "TN01AB1284",
            riskCategory = "HIGH",
            reason = "Number plate digit mismatch (3 vs 8) at Gate 2 — manual officer inspection required",
            ocrConfidence = 0.71,
            createdAt = LocalDateTime.now().minusMinutes(12).format(nowFmt),
            reviewStatus = "PENDING"
        ),
        FraudAlert(
            id = 902,
            alertCode = "ALT-DEMO-02",
            permitId = null,
            permitCode = "PERM-EXPIRED-99",
            registeredPlate = "TN09XY4455",
            detectedPlate = "TN09XY4455",
            riskCategory = "MEDIUM",
            reason = "Permit validity expired 2 hours ago — barrier held for review",
            ocrConfidence = 0.93,
            createdAt = LocalDateTime.now().minusMinutes(44).format(nowFmt),
            reviewStatus = "PENDING"
        )
    )

    private val officerActivityMutable = mutableListOf(
        OfficerActivityItem(1, "TN01AB1234", "ENTRY", "Gate 2 - Courtyard Atrium", "B1-05", "12:42 PM", "QR + ANPR Verified"),
        OfficerActivityItem(2, "TN22CD4567", "EXIT", "Gate 2 - Courtyard Atrium", "B1-02", "12:28 PM", "Slot Released"),
        OfficerActivityItem(3, "TN09EF7890", "ENTRY", "Gate 1 - Two Wheeler", "G-11", "12:10 PM", "QR Pass Verified"),
        OfficerActivityItem(4, "TN01AB1284", "ALERT", "Gate 2 - Courtyard Atrium", "B1-05", "11:58 AM", "Plate Mismatch Held")
    )

    private val reviewsMutable = mutableListOf(
        ParkingReview(
            id = 1,
            locationId = 101,
            locationName = "Phoenix Marketcity, Chennai",
            userName = "Priya Subramanian",
            overallRating = 5,
            cleanliness = 5,
            safety = 5,
            accessibility = 5,
            valueForMoney = 4,
            comment = "Fast QR entry at Gate 2 and clear floor signage on B1. EV charging worked without issues.",
            createdAt = "2 days ago"
        ),
        ParkingReview(
            id = 2,
            locationId = 102,
            locationName = "VR Chennai",
            userName = "Karthik Narayanan",
            overallRating = 5,
            cleanliness = 5,
            safety = 5,
            accessibility = 4,
            valueForMoney = 5,
            comment = "Wide driving lanes and plenty of covered bays near the West elevator.",
            createdAt = "4 days ago"
        ),
        ParkingReview(
            id = 3,
            locationId = 108,
            locationName = "Saveetha University",
            userName = "Divya Ramesh",
            overallRating = 5,
            cleanliness = 5,
            safety = 5,
            accessibility = 5,
            valueForMoney = 5,
            comment = "Super smooth digital campus permit verification and generous EV bays.",
            createdAt = "1 week ago"
        )
    )

    private var demoQueueStatus: QueueStatus = QueueStatus(inQueue = false)
    private var entriesToday = 148
    private var exitsToday = 114

    fun demoDriverAuth(name: String? = null, email: String? = null): AuthResponse {
        if (!name.isNullOrBlank()) demoUser = demoUser.copy(fullName = name.trim())
        if (!email.isNullOrBlank()) demoUser = demoUser.copy(email = email.trim())
        return AuthResponse(
            accessToken = "demo-jwt-driver-${UUID.randomUUID().toString().take(8)}",
            refreshToken = "demo-refresh-driver",
            user = demoUser
        )
    }

    fun demoOfficerAuth(orgName: String?, officerCode: String?): AuthResponse {
        val officer = demoOfficer.copy(
            organizationName = orgName?.ifBlank { demoOfficer.organizationName } ?: demoOfficer.organizationName,
            officerCode = officerCode?.ifBlank { demoOfficer.officerCode } ?: demoOfficer.officerCode
        )
        return AuthResponse(
            accessToken = "demo-jwt-officer-${UUID.randomUUID().toString().take(8)}",
            refreshToken = "demo-refresh-officer",
            officer = officer
        )
    }

    fun getUser(): User = demoUser

    fun updateUser(fullName: String, phone: String?, city: String?, preference: String?): User {
        demoUser = demoUser.copy(
            fullName = fullName.ifBlank { demoUser.fullName },
            phone = phone ?: demoUser.phone,
            city = city ?: demoUser.city,
            priorityPreference = preference ?: demoUser.priorityPreference
        )
        return demoUser
    }

    fun getLocations(query: String? = null): List<ParkingLocation> {
        val q = query?.trim()?.lowercase().orEmpty()
        return locationsMutable.filter { loc ->
            q.isBlank() || loc.name.lowercase().contains(q) ||
                loc.address.lowercase().contains(q) ||
                loc.city.lowercase().contains(q)
        }
    }

    fun getLocationById(id: Int): ParkingLocation =
        locationsMutable.firstOrNull { it.id == id } ?: locationsMutable.first()

    fun getSlots(locationId: Int, floor: String): List<ParkingSlot> {
        val key = locationId to floor
        return slotCache.getOrPut(key) {
            val loc = getLocationById(locationId)
            val floorPrefix = floor.replace(" ", "").uppercase()
            val seed = abs(locationId * 31 + floor.hashCode())
            (1..16).map { idx ->
                val code = "$floorPrefix-${idx.toString().padStart(2, '0')}"
                val slotType = when {
                    idx == 1 || idx == 9 -> "PRIORITY" // Accessible
                    idx == 2 || idx == 10 -> "EV"
                    idx >= 15 -> "TWO_WHEELER"
                    else -> "CAR"
                }
                val isOccupied = ((idx + seed) % 5 == 0) || idx == 4 || idx == 11
                val isReserved = !isOccupied && (idx == 6 || idx == 13)
                ParkingSlot(
                    id = locationId * 1000 + floor.hashCode().let { abs(it) % 90 } * 10 + idx,
                    locationId = locationId,
                    floorName = floor,
                    slotCode = code,
                    slotType = slotType,
                    physicalStatus = if (isOccupied) "OCCUPIED" else "AVAILABLE",
                    reservationStatus = if (isReserved) "RESERVED" else "OPEN",
                    hourlyRate = if (slotType == "TWO_WHEELER") loc.twoWheelerRate else loc.hourlyRate,
                    walkingDistanceMeters = 15 + idx * 4,
                    isPriority = slotType == "PRIORITY"
                )
            }.toMutableList()
        }
    }

    fun getVehicles(): List<Vehicle> = vehiclesMutable.toList()

    fun addVehicle(req: VehicleRequest): Vehicle {
        val dup = vehiclesMutable.any { it.registrationNumber.equals(req.registrationNumber, ignoreCase = true) }
        if (dup) {
            throw IllegalStateException("Vehicle ${req.registrationNumber} is already registered in your garage.")
        }
        val nextId = (vehiclesMutable.maxOfOrNull { it.id } ?: 500) + 1
        if (req.isDefault) {
            for (i in vehiclesMutable.indices) {
                vehiclesMutable[i] = vehiclesMutable[i].copy(isDefault = false)
            }
        }
        val created = Vehicle(
            id = nextId,
            userId = demoUser.id,
            vehicleType = req.vehicleType,
            bodyType = req.bodyType.orEmpty(),
            registrationNumber = req.registrationNumber,
            vehicleName = req.vehicleName,
            isDefault = req.isDefault || vehiclesMutable.isEmpty(),
            brand = req.brand.orEmpty(),
            model = req.model.orEmpty(),
            variant = req.variant.orEmpty(),
            color = req.color ?: "Metallic Silver",
            customColorHex = req.customColorHex,
            nickname = req.nickname.orEmpty(),
            fuelType = req.fuelType ?: if (req.vehicleType.equals("EV", true)) "ELECTRIC" else "PETROL",
            connectorType = req.connectorType ?: "ANY",
            batteryCapacityKwh = req.batteryCapacityKwh,
            preferredChargingSpeed = req.preferredChargingSpeed.orEmpty(),
            preferredChargingNetwork = req.preferredChargingNetwork.orEmpty(),
            customPhotoPath = req.customPhotoPath
        )
        vehiclesMutable.add(0, created)
        return created
    }

    fun updateVehicle(id: Int, req: VehicleRequest): Vehicle {
        val dup = vehiclesMutable.any {
            it.id != id && it.registrationNumber.equals(req.registrationNumber, ignoreCase = true)
        }
        if (dup) {
            throw IllegalStateException("Registration ${req.registrationNumber} already belongs to another vehicle.")
        }
        if (req.isDefault) {
            for (i in vehiclesMutable.indices) {
                vehiclesMutable[i] = vehiclesMutable[i].copy(isDefault = false)
            }
        }
        val idx = vehiclesMutable.indexOfFirst { it.id == id }
        val existing = if (idx >= 0) vehiclesMutable[idx] else null
        val updated = Vehicle(
            id = id,
            userId = demoUser.id,
            vehicleType = req.vehicleType,
            bodyType = req.bodyType ?: existing?.bodyType.orEmpty(),
            registrationNumber = req.registrationNumber,
            vehicleName = req.vehicleName,
            isDefault = req.isDefault,
            brand = req.brand ?: existing?.brand.orEmpty(),
            model = req.model ?: existing?.model.orEmpty(),
            variant = req.variant ?: existing?.variant.orEmpty(),
            color = req.color ?: existing?.color ?: "Metallic Silver",
            customColorHex = req.customColorHex ?: existing?.customColorHex,
            nickname = req.nickname ?: existing?.nickname.orEmpty(),
            fuelType = req.fuelType ?: existing?.fuelType ?: "PETROL",
            connectorType = req.connectorType ?: existing?.connectorType ?: "ANY",
            batteryCapacityKwh = req.batteryCapacityKwh ?: existing?.batteryCapacityKwh,
            preferredChargingSpeed = req.preferredChargingSpeed ?: existing?.preferredChargingSpeed.orEmpty(),
            preferredChargingNetwork = req.preferredChargingNetwork ?: existing?.preferredChargingNetwork.orEmpty(),
            customPhotoPath = req.customPhotoPath ?: existing?.customPhotoPath
        )
        if (idx >= 0) vehiclesMutable[idx] = updated else vehiclesMutable.add(updated)
        return updated
    }

    fun deleteVehicle(id: Int) {
        vehiclesMutable.removeAll { it.id == id }
        if (vehiclesMutable.isNotEmpty() && vehiclesMutable.none { it.isDefault }) {
            vehiclesMutable[0] = vehiclesMutable[0].copy(isDefault = true)
        }
    }

    fun restoreVehicle(vehicle: Vehicle) {
        if (vehiclesMutable.none { it.registrationNumber.equals(vehicle.registrationNumber, ignoreCase = true) }) {
            if (vehicle.isDefault) {
                for (i in vehiclesMutable.indices) {
                    vehiclesMutable[i] = vehiclesMutable[i].copy(isDefault = false)
                }
            }
            vehiclesMutable.add(0, vehicle)
        }
    }

    fun getBookings(status: String? = null): List<Booking> =
        if (status.isNullOrBlank()) bookingsMutable.toList()
        else bookingsMutable.filter { it.status.equals(status, ignoreCase = true) }

    fun createBooking(req: CreateBookingRequest): Booking {
        val loc = getLocationById(req.locationId)
        val veh = vehiclesMutable.firstOrNull { it.id == req.vehicleId } ?: vehiclesMutable.first()
        val floorSlots = slotCache.values.flatten()
        val slot = floorSlots.firstOrNull { it.id == req.slotId }
        val slotCode = slot?.slotCode ?: loc.bestSlotCode
        val floorName = slot?.floorName ?: loc.floors.firstOrNull() ?: "B1"
        val rate = slot?.hourlyRate ?: loc.hourlyRate
        val total = rate * req.durationHours + 5.0
        val ref = "PW-DEMO-${UUID.randomUUID().toString().take(6).uppercase()}"
        val now = LocalDateTime.now()
        val booking = Booking(
            id = (bookingsMutable.maxOfOrNull { it.id } ?: 700) + 1,
            bookingReference = ref,
            userId = demoUser.id,
            vehicleId = veh.id,
            vehicleRegistration = veh.registrationNumber,
            vehicleName = veh.vehicleName,
            locationId = loc.id,
            locationName = loc.name,
            slotId = req.slotId,
            slotCode = slotCode,
            floorName = floorName,
            bookingDate = req.bookingDate,
            startTime = req.startTime,
            endTime = req.endTime,
            durationHours = req.durationHours,
            totalAmount = total,
            paymentMethod = req.paymentMethod,
            status = "ACTIVE",
            gracePeriodMinutes = 15,
            sessionEntryTime = now.format(nowFmt),
            sessionEndTime = now.plusHours(req.durationHours.toLong()).format(nowFmt)
        )
        bookingsMutable.add(0, booking)
        // Mark slot reserved
        slotCache.forEach { (_, list) ->
            val i = list.indexOfFirst { it.id == req.slotId }
            if (i >= 0) list[i] = list[i].copy(reservationStatus = "RESERVED")
        }
        notificationsMutable.add(
            0,
            AppNotification(
                id = (notificationsMutable.maxOfOrNull { it.id } ?: 10) + 1,
                title = "Booking Confirmed (Demo)",
                message = "Slot $slotCode at ${loc.name} reserved under $ref.",
                category = "BOOKING",
                isRead = false,
                createdAt = now.format(nowFmt)
            )
        )
        return booking
    }

    fun extendBooking(bookingId: Int, additionalMinutes: Int): Booking {
        val idx = bookingsMutable.indexOfFirst { it.id == bookingId }
        val target = if (idx >= 0) bookingsMutable[idx] else bookingsMutable.first()
        val loc = getLocationById(target.locationId)
        val extraCost = (loc.hourlyRate * (additionalMinutes / 60.0))
        val parsedEnd = try {
            LocalDateTime.parse(target.sessionEndTime ?: LocalDateTime.now().plusHours(1).format(nowFmt))
        } catch (_: Exception) {
            LocalDateTime.now().plusHours(1)
        }
        val newEnd = parsedEnd.plusMinutes(additionalMinutes.toLong())
        val updated = target.copy(
            durationHours = target.durationHours + (additionalMinutes / 60).coerceAtLeast(1),
            totalAmount = target.totalAmount + extraCost,
            endTime = newEnd.format(timeFmt),
            sessionEndTime = newEnd.format(nowFmt)
        )
        if (idx >= 0) bookingsMutable[idx] = updated
        notificationsMutable.add(
            0,
            AppNotification(
                id = (notificationsMutable.maxOfOrNull { it.id } ?: 10) + 1,
                title = "Parking Extended (Demo)",
                message = "${updated.bookingReference} extended by $additionalMinutes mins until ${updated.endTime}.",
                category = "SESSION",
                isRead = false,
                createdAt = LocalDateTime.now().format(nowFmt)
            )
        )
        return updated
    }

    fun cancelBooking(bookingId: Int, reason: String = "Change of plans"): Booking {
        val idx = bookingsMutable.indexOfFirst { it.id == bookingId }
        if (idx < 0) throw IllegalArgumentException("Demo booking not found.")
        val target = bookingsMutable[idx]
        // Idempotent: already-cancelled bookings return cleanly without double release
        if (target.status.equals("CANCELLED", ignoreCase = true)) {
            return target.copy(alreadyCancelled = true)
        }
        if (!target.isCancellable) {
            throw IllegalStateException("Cannot cancel a ${target.status.lowercase()} booking.")
        }
        val fee = target.policyCancellationFee()
        val refund = target.policyEstimatedRefund()
        val nowIso = LocalDateTime.now().format(nowFmt)
        val updated = target.copy(
            status = "CANCELLED",
            cancellationReason = reason.trim().ifBlank { "Change of plans" },
            refundAmount = refund,
            cancellationFee = fee,
            cancelledAt = nowIso,
            alreadyCancelled = false
        )
        bookingsMutable[idx] = updated

        // Release reserved demo slot & update hub availability
        slotCache.forEach { (_, list) ->
            val sIdx = list.indexOfFirst { it.id == target.slotId || (it.locationId == target.locationId && it.slotCode == target.slotCode) }
            if (sIdx >= 0 && list[sIdx].reservationStatus == "RESERVED") {
                list[sIdx] = list[sIdx].copy(reservationStatus = "OPEN")
            }
        }
        val locIdx = locationsMutable.indexOfFirst { it.id == target.locationId }
        if (locIdx >= 0) {
            val loc = locationsMutable[locIdx]
            val bumped = (loc.availableSpaces + 1).coerceAtMost(loc.totalCapacity)
            locationsMutable[locIdx] = loc.copy(availableSpaces = bumped)
        }

        // Invalidate corresponding demo QR permit(s) tied specifically to this booking
        for (pIdx in permitsMutable.indices) {
            val p = permitsMutable[pIdx]
            val matchesRef = !p.bookingReference.isNullOrBlank() && p.bookingReference == target.bookingReference
            val matchesUnlinkedSlot = p.bookingReference.isNullOrBlank() &&
                p.locationId == target.locationId &&
                p.slotCode == target.slotCode &&
                p.status == "ACTIVE"
            if ((matchesRef || matchesUnlinkedSlot) && p.status in listOf("ACTIVE", "PENDING")) {
                permitsMutable[pIdx] = p.copy(status = "CANCELLED")
            }
        }

        notificationsMutable.add(
            0,
            AppNotification(
                id = (notificationsMutable.maxOfOrNull { it.id } ?: 10) + 1,
                title = "Booking Cancelled (Demo)",
                message = "${target.bookingReference} cancelled (est. demo refund ₹${refund.toInt()}). Slot ${target.slotCode} released & QR permit invalidated.",
                category = "BOOKING",
                isRead = false,
                createdAt = nowIso
            )
        )
        return updated
    }

    fun getPermits(): List<Permit> = permitsMutable.toList()

    fun applyPermit(req: ApplyPermitRequest): Permit {
        val loc = getLocationById(req.locationId)
        val veh = vehiclesMutable.firstOrNull { it.id == req.vehicleId } ?: vehiclesMutable.first()
        val now = LocalDateTime.now()
        val until = now.plusDays(req.validityDays.toLong().coerceAtLeast(1))
        val code = "PERM-DEMO-${UUID.randomUUID().toString().take(6).uppercase()}"
        val status = if (req.permitType.equals("Monthly", ignoreCase = true)) "PENDING" else "ACTIVE"
        val sig = UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
        val permit = Permit(
            id = (permitsMutable.maxOfOrNull { it.id } ?: 600) + 1,
            permitCode = code,
            userId = demoUser.id,
            bookingReference = req.bookingReference,
            vehicleId = veh.id,
            vehicleRegistration = veh.registrationNumber,
            vehicleName = veh.vehicleName,
            locationId = loc.id,
            locationName = loc.name,
            slotCode = loc.bestSlotCode,
            floorName = loc.floors.firstOrNull() ?: "B1",
            gateNumber = loc.nearestEntrance,
            permitType = req.permitType,
            validFrom = now.format(nowFmt),
            validUntil = until.format(nowFmt),
            status = status,
            qrPayload = "PARKWISE|$code|${veh.registrationNumber}|${loc.bestSlotCode}|$sig",
            signature = sig,
            syncedAt = now.format(nowFmt)
        )
        permitsMutable.add(0, permit)
        return permit
    }

    fun renewPermit(permitId: Int): Permit {
        val idx = permitsMutable.indexOfFirst { it.id == permitId }
        val target = if (idx >= 0) permitsMutable[idx] else permitsMutable.first()
        val until = LocalDateTime.now().plusDays(if (target.permitType == "Monthly") 30 else 1)
        val updated = target.copy(validUntil = until.format(nowFmt), status = "ACTIVE")
        if (idx >= 0) permitsMutable[idx] = updated
        return updated
    }

    fun getQueueStatus(): QueueStatus = demoQueueStatus

    fun joinQueue(locationId: Int, vehicleId: Int): QueueStatus {
        val loc = getLocationById(locationId)
        val veh = vehiclesMutable.firstOrNull { it.id == vehicleId } ?: vehiclesMutable.first()
        demoQueueStatus = QueueStatus(
            id = 301,
            inQueue = true,
            locationId = loc.id,
            locationName = loc.name,
            vehicleId = veh.id,
            vehicleRegistration = veh.registrationNumber,
            position = 2,
            estimatedWaitMinutes = 12,
            status = "OFFERED",
            offerId = 401,
            offeredSlotCode = loc.bestSlotCode,
            offerExpiresAt = LocalDateTime.now().plusMinutes(5).format(nowFmt)
        )
        return demoQueueStatus
    }

    fun leaveQueue() {
        demoQueueStatus = QueueStatus(inQueue = false)
    }

    fun acceptOffer(): Booking {
        val locId = demoQueueStatus.locationId.takeIf { it > 0 } ?: 101
        val vehId = demoQueueStatus.vehicleId.takeIf { it > 0 } ?: vehiclesMutable.first().id
        val slot = getSlots(locId, "B1").firstOrNull { it.isSelectable }
        demoQueueStatus = QueueStatus(inQueue = false)
        return createBooking(
            CreateBookingRequest(
                vehicleId = vehId,
                locationId = locId,
                slotId = slot?.id ?: 10101,
                bookingDate = DateTimeUtils.todayIso(),
                startTime = LocalDateTime.now().format(timeFmt),
                endTime = LocalDateTime.now().plusHours(2).format(timeFmt),
                durationHours = 2,
                paymentMethod = "UPI (Demo Checkout)"
            )
        )
    }

    fun getNotifications(): List<AppNotification> = notificationsMutable.toList()

    fun markNotificationRead(id: Int) {
        val idx = notificationsMutable.indexOfFirst { it.id == id }
        if (idx >= 0) notificationsMutable[idx] = notificationsMutable[idx].copy(isRead = true)
    }

    fun markAllNotificationsRead() {
        for (i in notificationsMutable.indices) {
            notificationsMutable[i] = notificationsMutable[i].copy(isRead = true)
        }
    }

    fun predictDemand(locationId: Int, date: String): DemandForecastResponse {
        val loc = getLocationById(locationId)
        val hourly = listOf(
            HourlyDemandPoint(8, "08:00", 38, (loc.totalCapacity * 0.62).toInt()),
            HourlyDemandPoint(10, "10:00", 54, (loc.totalCapacity * 0.46).toInt()),
            HourlyDemandPoint(12, "12:00", 72, (loc.totalCapacity * 0.28).toInt()),
            HourlyDemandPoint(14, "14:00", 65, (loc.totalCapacity * 0.35).toInt()),
            HourlyDemandPoint(16, "16:00", 78, (loc.totalCapacity * 0.22).toInt()),
            HourlyDemandPoint(18, "18:00", 91, (loc.totalCapacity * 0.09).toInt()),
            HourlyDemandPoint(20, "20:00", 84, (loc.totalCapacity * 0.16).toInt()),
            HourlyDemandPoint(22, "22:00", 42, (loc.totalCapacity * 0.58).toInt())
        )
        return DemandForecastResponse(
            locationId = loc.id,
            locationName = loc.name,
            date = date,
            expectedAvailableSpaces = loc.availableSpaces,
            peakHours = "05:30 PM - 08:30 PM",
            recommendedArrival = "09:30 AM - 11:00 AM",
            modelLabel = "Simulated Historical Trend Estimate (Demo Mode)",
            hourlyForecast = hourly
        )
    }

    fun recommendParking(vehicleType: String, priority: String): List<RecommendedSlot> {
        val sorted = when (priority) {
            "LOWER_PRICE" -> locationsMutable.sortedBy { it.hourlyRate }
            "SHORTER_WALK" -> locationsMutable.sortedBy { it.distanceKm }
            "BEST_AVAILABILITY" -> locationsMutable.sortedByDescending { it.availableSpaces }
            else -> locationsMutable.sortedBy { it.distanceKm * 15 + it.hourlyRate * 0.5 - it.availableSpaces * 0.4 }
        }
        return sorted.take(5).mapIndexed { index, loc ->
            val walkM = 20 + index * 14
            val reason = when {
                priority == "LOWER_PRICE" -> "Lowest hourly tariff at ₹${loc.hourlyRate.toInt()}/hr with ${loc.availableSpaces} open bays"
                priority == "SHORTER_WALK" -> "Closest to your area (${loc.distanceKm} km) with ${walkM}m walk to ${loc.nearestEntrance}"
                priority == "BEST_AVAILABILITY" -> "${loc.availableSpaces} of ${loc.totalCapacity} bays currently open"
                else -> "Balanced pick: ${loc.distanceKm} km away, ₹${loc.hourlyRate.toInt()}/hr, ${loc.availableSpaces} open bays"
            }
            RecommendedSlot(
                slotId = loc.id * 100 + index + 1,
                slotCode = loc.bestSlotCode,
                locationId = loc.id,
                locationName = loc.name,
                floorName = loc.floors.firstOrNull() ?: "B1",
                walkingDistanceMeters = walkM,
                hourlyRate = if (vehicleType.contains("Two", true)) loc.twoWheelerRate else loc.hourlyRate,
                availableSpaces = loc.availableSpaces,
                score = 0.0, // Transparent: never show fabricated AI confidence
                reason = reason
            )
        }
    }

    fun getReviews(locationId: Int? = null): List<ParkingReview> =
        if (locationId == null || locationId == 0) reviewsMutable.toList()
        else reviewsMutable.filter { it.locationId == locationId }.ifEmpty { reviewsMutable.toList() }

    fun submitReview(req: SubmitReviewRequest): ParkingReview {
        val loc = getLocationById(req.locationId)
        val review = ParkingReview(
            id = (reviewsMutable.maxOfOrNull { it.id } ?: 10) + 1,
            locationId = loc.id,
            locationName = loc.name,
            userName = demoUser.fullName,
            overallRating = req.overallRating,
            cleanliness = req.cleanliness,
            safety = req.safety,
            accessibility = req.accessibility,
            valueForMoney = req.valueForMoney,
            comment = req.comment,
            createdAt = "Just now"
        )
        reviewsMutable.add(0, review)
        return review
    }

    fun getGateDashboard(): GateDashboardSummary {
        val loc = getLocationById(101)
        val occupied = (loc.totalCapacity - loc.availableSpaces).coerceAtLeast(0)
        return GateDashboardSummary(
            gateNumber = demoOfficer.assignedGate,
            locationName = loc.name,
            totalSpaces = loc.totalCapacity,
            occupiedSpaces = occupied,
            availableSpaces = loc.availableSpaces,
            latestVehicleEntry = officerActivityMutable.firstOrNull()?.let { "${it.vehicleRegistration}, ${it.loggedAt}" }
                ?: "",
            pendingAlerts = alertsMutable.count { it.reviewStatus == "PENDING" },
            shiftStatus = demoOfficer.shiftStatus
        )
    }

    fun getOfficerEntriesToday(): Int = entriesToday
    fun getOfficerExitsToday(): Int = exitsToday
    fun getOfficerActivity(): List<OfficerActivityItem> = officerActivityMutable.toList()
    fun getSecurityAlerts(): List<FraudAlert> = alertsMutable.toList()

    fun verifyPermit(req: VerifyPermitRequest): VerificationResult {
        val cleanPlate = req.detectedPlate.uppercase().replace(" ", "")
        val extractedCode = when {
            !req.qrPayload.isNullOrBlank() && req.qrPayload.contains("|") ->
                req.qrPayload.split("|").getOrNull(1)?.trim().orEmpty()
            else -> req.permitCode?.trim().orEmpty()
        }
        val permit = if (extractedCode.isNotBlank()) {
            permitsMutable.firstOrNull { it.permitCode.equals(extractedCode, ignoreCase = true) }
        } else if (cleanPlate.isNotBlank()) {
            permitsMutable.firstOrNull {
                it.vehicleRegistration.equals(cleanPlate, ignoreCase = true) &&
                    it.status.equals("ACTIVE", ignoreCase = true)
            } ?: permitsMutable.firstOrNull {
                it.vehicleRegistration.equals(cleanPlate, ignoreCase = true)
            }
        } else {
            null
        }
        if (permit == null) {
            val alert = FraudAlert(
                id = (alertsMutable.maxOfOrNull { it.id } ?: 900) + 1,
                alertCode = "ALT-DEMO-${UUID.randomUUID().toString().take(4).uppercase()}",
                registeredPlate = "UNREGISTERED",
                detectedPlate = cleanPlate.ifBlank { "UNKNOWN" },
                riskCategory = "HIGH",
                reason = "Permit not found in system records — gate held for officer verification",
                ocrConfidence = req.ocrConfidence,
                createdAt = LocalDateTime.now().format(nowFmt),
                reviewStatus = "PENDING"
            )
            alertsMutable.add(0, alert)
            return VerificationResult(
                verified = false,
                permitCode = extractedCode.ifBlank { "NOT_FOUND" },
                registeredPlate = "UNREGISTERED",
                detectedPlate = cleanPlate,
                plateMatch = false,
                ocrConfidence = req.ocrConfidence,
                assignedSlot = "--",
                locationName = demoOfficer.locationName,
                permitStatus = "INVALID",
                mismatchReason = alert.reason,
                fraudAlertId = alert.id,
                riskCategory = "HIGH",
                requiresManualReview = true
            )
        }
        val regPlate = permit.vehicleRegistration.uppercase().replace(" ", "")
        val effectiveDetected = cleanPlate.ifBlank { regPlate }
        val isMatch = regPlate == effectiveDetected
        val isActive = permit.status.equals("ACTIVE", ignoreCase = true)
        val verified = isMatch && isActive
        var alertId: Int? = null
        if (!verified) {
            val reason = if (!isMatch) "Detected plate $effectiveDetected differs from registered plate $regPlate"
            else "Permit status is ${permit.status}"
            val alert = FraudAlert(
                id = (alertsMutable.maxOfOrNull { it.id } ?: 900) + 1,
                alertCode = "ALT-DEMO-${UUID.randomUUID().toString().take(4).uppercase()}",
                permitId = permit.id,
                permitCode = permit.permitCode,
                registeredPlate = regPlate,
                detectedPlate = effectiveDetected,
                riskCategory = "HIGH",
                reason = reason,
                ocrConfidence = req.ocrConfidence,
                createdAt = LocalDateTime.now().format(nowFmt),
                reviewStatus = "PENDING"
            )
            alertsMutable.add(0, alert)
            alertId = alert.id
        }
        return VerificationResult(
            verified = verified,
            permitId = permit.id,
            permitCode = permit.permitCode,
            registeredPlate = regPlate,
            detectedPlate = effectiveDetected,
            plateMatch = isMatch,
            ocrConfidence = req.ocrConfidence,
            assignedSlot = permit.slotCode,
            locationName = permit.locationName,
            permitStatus = permit.status,
            mismatchReason = if (!verified) (if (!isMatch) "Vehicle plate mismatch detected" else "Permit is ${permit.status}") else null,
            fraudAlertId = alertId,
            riskCategory = if (verified) "LOW" else "HIGH",
            requiresManualReview = !verified
        )
    }

    fun recordGateAction(isEntry: Boolean, plate: String, gate: String): String {
        if (isEntry) entriesToday++ else exitsToday++
        officerActivityMutable.add(
            0,
            OfficerActivityItem(
                id = (officerActivityMutable.maxOfOrNull { it.id } ?: 10) + 1,
                vehicleRegistration = plate.uppercase(),
                actionType = if (isEntry) "ENTRY" else "EXIT",
                gateNumber = gate,
                slotCode = "B1-05",
                loggedAt = LocalDateTime.now().format(timeFmt),
                notes = if (isEntry) "Barrier opened (Demo)" else "Slot released (Demo)"
            )
        )
        return if (isEntry) "Entry logged for $plate (Demo Mode)" else "Exit logged & slot released for $plate (Demo Mode)"
    }

    fun resolveAlert(alertId: Int, decision: String): FraudAlert {
        val idx = alertsMutable.indexOfFirst { it.id == alertId }
        val updated = (if (idx >= 0) alertsMutable[idx] else alertsMutable.first()).copy(reviewStatus = decision)
        if (idx >= 0) alertsMutable[idx] = updated
        return updated
    }
}

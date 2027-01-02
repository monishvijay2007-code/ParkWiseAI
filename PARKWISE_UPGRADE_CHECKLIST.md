# ParkWise AI — Production Upgrade Checklist (50 Screens)

**Project:** ParkWise AI — Digital Parking Permit Management System  
**Package:** `com.example.parkwiseai`  
**Tagline:** *"Park Smarter. Move Faster."*  
**Git Baseline Checkpoint:** `1a64a00` (branch `main`)

---

## Architecture & Phase Progress

- [x] **Phase 1:** Full project audit (Android Kotlin/Compose, Flask backend, MySQL schema, AI modules), Git checkpoint created (`1a64a00`), checklist established.
- [x] **Phase 2:** Dependencies (`core-splashscreen`, ML Kit Barcode & Text Recognition, MapLibre 11.8.0, Lottie Compose, Play Services Location), Dark/Light/System Design System, Typography scale, Branding, Adaptive Icon, Automotive Vector Canvas Illustrations, Localization (EN/TA), Reusable Components, Floating Bottom Navigation, 50-Screen Route Graph.
- [x] **Phase 3:** Module 1 (Splash, Onboarding 1–3, Welcome), Module 2 (Login, Register, Forgot Password, OTP Verification, Reset Password, Location Permission), Module 3 (Add Vehicle, My Vehicles).
- [x] **Phase 4:** Module 4 (Home Dashboard, Find Parking, Live Parking Map, Advanced Filters, Parking Location Details, Saved Parking) & Module 5 (AI Demand Forecast, AI Smart Recommendations, AI Parking Assistant).
- [x] **Phase 5:** Module 6 (Plan Your Visit, Interactive Top-View Canvas Slot Selection, Booking Review, Payment Methods, Payment Success, Payment Failed, Booking Confirmed, Cancel Booking) & Module 7 (Apply Permit, Digital Permit Wallet, QR Entry Pass, Permit Details).
- [x] **Phase 6:** Module 8 (My Bookings, Parking Navigation, Active Parking Session, Find My Vehicle, Extend Parking, Smart Waiting List).
- [x] **Phase 7:** Module 9 (Notifications, Report an Issue, Ratings & Reviews, User Profile, App Settings).
- [x] **Phase 8:** Module 10 (Officer Login, Officer Dashboard, CameraX + ML Kit QR & Number Plate Scanner, Permit Verified, Permit Mismatch Alert + Officer Account tab).
- [x] **Phase 9:** Backend REST API expansion (`auth_routes.py`, `vehicle_routes.py`, `parking_routes.py`, `booking_routes.py`, `notification_routes.py`, `security_routes.py`, `models.py`, `seed_db.py`), non-destructive MySQL v2 migration (`database/migrations/001_upgrade_v2.sql`), and optional Chennai Demo Mode (`DemoParkingDataSource.kt`).
- [x] **Phase 10:** Full Gradle build (`assembleDebug`), unit tests (`testDebugUnitTest`), debug APK generated (`app/build/outputs/apk/debug/app-debug.apk`), README & checklist finalized.

---

## 50-Screen Implementation Matrix

### Module 1: Splash and Onboarding
- [x] **01 — Splash Screen** (`SplashScreen.kt`) — Native SplashScreen API + animated logo + car-entering-bay animation + DataStore onboarding/session auto-routing
- [x] **02 — Onboarding 1: Find Parking Easily** (`OnboardingScreen.kt` page 0) — Interactive map illustration, markers, Skip/Next, animated indicators
- [x] **03 — Onboarding 2: Let AI Guide You** (`OnboardingScreen.kt` page 1) — AI forecast/ranking illustration, price/distance comparison
- [x] **04 — Onboarding 3: Scan. Park. Go.** (`OnboardingScreen.kt` page 2) — Animated QR laser illustration, Get Started, persists completion in DataStore
- [x] **05 — Welcome Screen** (`WelcomeScreen.kt`) — Automotive vehicle hero, ParkWise AI logo, Sign In, Create Account, Officer Login, Presentation Demo Mode switch

### Module 2: Authentication
- [x] **06 — Login** (`LoginScreen.kt`) — Email or mobile, password toggle, remember session, forgot password, validation, Server URL & Demo Mode controls
- [x] **07 — Register** (`RegisterScreen.kt`) — Full name, email, mobile, password + 4-bar strength meter, confirm password, terms checkbox
- [x] **08 — Forgot Password** (`ForgotPasswordScreen.kt`) — Email or mobile recovery, requests server-side 6-digit OTP
- [x] **09 — OTP Verification** (`OtpVerificationScreen.kt`) — 6-digit auto-focus boxes, clipboard paste support, 45s resend countdown, server validation
- [x] **10 — Reset Password** (`ResetPasswordScreen.kt`) — New/confirm password, live requirement checklist, animated success confirmation
- [x] **11 — Location Permission** (`LocationPermissionScreen.kt`) — GPS rationale, runtime permission request, manual Chennai area selector, graceful denial

### Module 3: Vehicle Management
- [x] **12 — Add Vehicle** (`AddVehicleScreen.kt`) — Car/Motorcycle/EV cards + live automotive preview, Indian plate validation, brand/model/colour/nickname, default toggle
- [x] **13 — My Vehicles** (`MyVehiclesScreen.kt`) — Swipeable HorizontalPager digital vehicle cards, edit/delete confirmation dialog, default badge

### Module 4: Home and Discovery
- [x] **14 — Home Dashboard** (`HomeScreen.kt`) — Time greeting, avatar initials, city, unread notification badge, search bar, live countdown active session + quick QR, interactive map preview, 4 quick actions, AI shortcuts, nearby/favourites/recent
- [x] **15 — Find Parking** (`FindParkingScreen.kt`) — Destination search, recent searches, map/list toggle, INR hourly pricing, availability, ratings, favourite toggle, sorting, filter badge
- [x] **16 — Live Parking Map** (`LiveParkingMapScreen.kt`) — MapLibre (OpenFreeMap OSM tiles) + offline-safe OSM Canvas mode, price markers, demand heatmap toggle, recenter, search this area, bottom details sheet, directions
- [x] **17 — Advanced Filters** (`AdvancedFiltersScreen.kt`) — Price range slider, max distance, vehicle type, available only, covered, EV charging, accessible, security, open 24h, Reset & Apply
- [x] **18 — Parking Location Details** (`ParkingLocationScreen.kt`) — 3-slide visual carousel, address, distance/ETA, INR rates, hours, facilities, occupancy progress bar, AI forecast, reviews, directions, Select Time
- [x] **19 — Saved Parking** (`SavedParkingScreen.kt`) — Favourite hubs, remove favourite, live availability, quick book, empty state

### Module 5: AI Features
- [x] **20 — AI Demand Forecast** (`DemandForecastScreen.kt`) — Interactive hourly bar chart, live vs. predicted distinction, date chips, peak hours, best arrival, Morning/Afternoon/Evening comparison
- [x] **21 — AI Smart Recommendations** (`BestMatchesScreen.kt`) — Best value / Nearest / Cheapest / Most Open tags, transparent explanations (no fabricated AI confidence scores), editable preferences, side-by-side compare
- [x] **22 — AI Parking Assistant** (`ParkingAssistantScreen.kt`) — Conversational chat, voice input intent, chips, typing indicator, contextual shortcuts, transparent rule-based fallback label when offline

### Module 6: Parking Booking
- [x] **23 — Plan Your Visit** (`ScheduleScreen.kt`) — Date chips, arrival time, duration selector, vehicle selector, live INR estimate, availability check
- [x] **24 — Interactive Parking Slot Selection** (`ParkingLayoutScreen.kt`) — Signature top-view Canvas floor map (B2, B1, G, L1, L2), pinch-to-zoom & pan, driving lane with arrows, entry/exit/lift/stairs, top-view cars & bikes, EV/Accessible/AI-starred/Occupied/Reserved states, legend, fixed bottom summary bar
- [x] **25 — Booking Review** (`ReviewBookingScreen.kt`) — Location, bay, floor/gate, vehicle, times, INR breakdown, continue to payment
- [x] **26 — Payment Methods** (`PaymentMethodsScreen.kt`) — UPI, Card, Pay at Parking, clearly labelled Academic Demo Checkout, processing state, optional failure test switch
- [x] **27 — Payment Success** (`PaymentSuccessScreen.kt`) — Animated green checkmark, INR paid, txn ref, receipt dialog, continue to confirmation
- [x] **28 — Payment Failed** (`PaymentFailedScreen.kt`) — Error screen, explanation, retry payment, change method, return to review
- [x] **29 — Booking Confirmed** (`BookingConfirmedScreen.kt`) — Animated confirmation, booking ref, bay/vehicle/time, get digital permit, start navigation, view bookings
- [x] **30 — Cancel Booking** (`CancelBookingScreen.kt`) — Summary, cancellation reasons, refund policy estimate, confirmation dialog, cancellation confirmation

### Module 7: Digital Permits
- [x] **31 — Apply for Permit** (`ApplyPermitScreen.kt`) — Visitor/Daily/Monthly type, hub, vehicle, step progress bar, submit
- [x] **32 — Digital Permit Wallet** (`MyPermitsScreen.kt`) — Swipeable HorizontalPager permit cards, Active/Pending/Expired tabs, quick QR, one-tap renew
- [x] **33 — QR Entry Pass** (`QRPermitScreen.kt`) — Large scannable ZXing QR on white quiet zone, backend payload, hardware screen brightness boost toggle, offline cached display, expiry badge
- [x] **34 — Permit Details** (`PermitDetailsScreen.kt`) — Complete permit details, HMAC signature info, validity timeline, open QR, report issue

### Module 8: Active Parking
- [x] **35 — My Bookings** (`MyBookingsScreen.kt`) — Active/Upcoming/Completed/Cancelled tabs, search, rebook, receipt modal, rate hub, cancel flow
- [x] **36 — Parking Navigation** (`ParkingNavigationScreen.kt`) — Route map to entrance, ETA, distance, step-by-step guidance, external Maps `geo:` URI launch
- [x] **37 — Active Parking Session** (`ParkingSessionScreen.kt`) — Large animated circular countdown ring, session details, Extend, Find My Vehicle, Exit QR, Report Issue, Rate Hub, 15-min reminder toggle
- [x] **38 — Find My Vehicle** (`FindMyVehicleScreen.kt`) — Saved floor/bay/gate pin, pillar note & photo memo persisted in DataStore, honest indoor GPS disclosure, navigation link
- [x] **39 — Extend Parking** (`ExtendParkingScreen.kt`) — Current & new expiry time, +30m/+1h/+2h/+3h options, extra INR charges, availability confirmation, confirm extension
- [x] **40 — Smart Waiting List** (`WaitingQueueScreen.kt`) — Separate Not Joined, Waiting Position, and 5-Min Offer Countdown states with Accept/Decline & Leave Queue

### Module 9: User Management
- [x] **41 — Notifications** (`NotificationsScreen.kt`) — Category filter chips (Booking, Permit, Payment, Session, Queue, AI), unread dots, Mark all as read
- [x] **42 — Report an Issue** (`ReportIssueScreen.kt`) — Issue categories, slot input, description, gallery photo picker, ticket submission & status badge
- [x] **43 — Ratings and Reviews** (`RatingsReviewsScreen.kt`) — 5-star overall + Cleanliness, Safety, Accessibility, Value ratings, comment submit & review feed
- [x] **44 — User Profile** (`ProfileScreen.kt`) — Avatar, inline Edit Profile modal, links to Vehicles, Permits, Bookings, Saved Parking, Notifications, AI Help, Settings, Officer Portal, Logout confirmation
- [x] **45 — App Settings** (`AppSettingsScreen.kt`) — Dark/Light/System ThemeSelector, English & Tamil runtime switcher, Demo Mode toggle, Server URL dialog, notification/location/privacy toggles, Change Password, About + version, Delete Account confirmation

### Module 10: Officer Application
- [x] **46 — Officer Login** (`OfficerLoginScreen.kt`) — Separate staff login, organization chips, Officer ID, password, Server URL & Demo Mode controls
- [x] **47 — Officer Dashboard** (`GateDashboardScreen.kt`) — Total/Occupied/Available stats, occupancy ring chart, Today's Entries & Exits, recent vehicle activity feed, pending alerts counter, Scan Permit CTA, shift status
- [x] **48 — QR and Number Plate Scanner** (`ScanPermitScreen.kt`) — Live CameraX preview + real ML Kit Barcode (QR) & Text Recognition (Indian plate regex), animated laser overlay, flashlight torch, permission UI, manual entry & backend OCR fallback
- [x] **49 — Permit Verified** (`VerifiedScreen.kt`) — Animated green check, registered vs detected plate confirmation, bay details, Record Entry / Record Exit, Scan Next
- [x] **50 — Permit Mismatch Alert** (`ReviewAlertScreen.kt`) — Red/amber warning, character-level differing plate highlighting, officer notes required before manual review (never auto-approves), Rescan, Reject/Approve, Record Security Incident
- [x] **Officer Account Tab** (`OfficerAccountScreen.kt`) — 4th officer bottom nav tab (shift details, theme switcher, settings, driver portal switch, sign out confirmation)

---

## Verification Summary

| Check | Command | Result |
|---|---|---|
| **Android Debug APK Build** | `.\gradlew.bat assembleDebug --offline` | **PASSED** — 0 compilation errors, 0 Kotlin deprecation warnings (`app/build/outputs/apk/debug/app-debug.apk`, 179.9 MiB / 188.6 MB) |
| **Android Unit Tests** | `.\gradlew.bat testDebugUnitTest --offline` | **PASSED** — 11/11 tests passed in `ParkWiseUnitTest` (`failures=0`, `errors=0`, `skipped=0`), including `GeoMath` Haversine, 30/25/25/10/10 AI ranking exclusion rules, and 10 Chennai hubs |
| **Python Backend Tests** | `pytest backend/tests/test_api.py` | **NOT RUN** — Python interpreter is not installed on this Windows workstation; expanded v2 + geospatial tests (`test_map_geospatial_endpoints_nearby_availability_recommendations_and_favourites`) are ready to run in Python 3.10+ |

### Real-World Interactive Map System Upgrade (MapLibre + OpenFreeMap + GPS + Nominatim + OSRM)
- [x] **MapLibre Native Android SDK (`11.8.0`) + OpenFreeMap Styles:** `ParkWiseMapLibreView.kt` with Dark (`styles/dark`), Light (`styles/liberty`), and Bright (`styles/bright`) styles, required `© OpenFreeMap • © OpenStreetMap contributors` attribution, full `LifecycleEventObserver`, pinch/pan/rotate gestures, compass north reset, and zoom controls.
- [x] **Foreground GPS & Permission Flow (`LocationTracker.kt`):** FusedLocationProviderClient + `LocationManager` fallback, blue user location dot + accuracy radius circle, approximate/precise support, runtime permission banner, GPS-disabled Settings shortcut, manual Chennai fallback (`13.0827, 80.2707`, zoom `13`). Foreground-only (no background location).
- [x] **Markers, Native Clustering & Demand Heatmap:** High-DPI bitmap markers with icons & prices for all 7 states (Green Available, Orange Limited, Red `FULL`, Blue Selected, Lime Green + Star AI Pick, Purple `EV`, Grey Unknown + `BOOKED` + `MY CAR`), native GeoJSON clustering (`withCluster(true)`), and Green→Yellow→Orange→Red `HeatmapLayer` toggling Current Occupancy vs Predicted Demand.
- [x] **Nominatim Search & OSRM Routing (`MapServices.kt`):** Policy-compliant explicit submit geocoding & reverse geocoding (identifying `User-Agent`, ≥1.1s throttle, 30-min cache, local instant landmark hints, recent/favourite destinations, clear & no-results states), OSRM blue driving/walking polylines with `fitBounds`, honest unavailable fallback, and entrance-targeted Google Maps intents (`google.navigation:q=LAT,LNG&mode=d|w` + universal web fallback).
- [x] **Nearby Parking, AI Ranking & Live 30s Polling (`GeoMath.kt`, `MapViewModel.kt`):** Haversine distance, radius filters (`500m, 1 km, 2 km, 5 km, 10 km, Custom`), sorting, normalized AI weights (Distance 30%, Price 25%, Availability 25%, Predicted Demand 10%, User Preferences 10%) excluding closed/full/incompatible sites, lifecycle-aware 30s foreground availability refresh, and pre-booking server availability revalidation.
- [x] **Upgraded Map Screens & 10-Hub Chennai Demo Mode:** `HomeScreen`, `FindParkingScreen`, `LiveParkingMapScreen`, `ParkingNavigationScreen`, and `FindMyVehicleScreen` all powered by `ParkWiseMapLibreView`; legacy `ParkingMapCanvas.kt` replaced with thin MapLibre delegation; all 10 Chennai hubs (added `Chennai Airport` & `Koyambedu`) with entrance coordinates clearly labelled as simulated.
- [x] **Backend & Non-Destructive MySQL Geospatial Upgrade:** `database/migrations/002_maps_geospatial.sql`, `backend/routes/maps_routes.py` (`/api/parking/nearby`, `/api/parking/{id}`, `/api/parking/{id}/availability`, `/api/parking/search`, `/api/parking/recommendations`, `/api/parking/{id}/slots`, `/api/parking/favourites`, `/api/bookings/active`, `/api/maps/route`, `/api/maps/geocode`, `/api/maps/reverse-geocode`), updated `models.py`, `app.py`, `seed_db.py`, and `tests/test_api.py`.

---

## ParkWise AI 3.0 — Premium UI Motion & Smart Mobility Map Upgrade (58 Screens)

- [x] **Phase 1 — Project Inspection:** Audited all 50 screens, navigation routes, DataStore preferences, MapLibre view, and Flask blueprints.
- [x] **Phase 2 — Global Motion Design System (`ui/motion/`):** Created all 10 reusable animation files respecting Android reduced-motion settings: `ParkWiseMotion.kt`, `ParkWiseAnimations.kt`, `AnimatedButtons.kt`, `AnimatedToggle.kt`, `AnimatedSearchBar.kt`, `GlidingNavigationBar.kt`, `SkeletonLoader.kt`, `ElasticRefresh.kt`, `AnimatedParkingCard.kt`, `AnimatedMapMarker.kt`.
- [x] **Phase 3 — Screen Motion Integration:** Upgraded Driver & Officer bottom nav to measured `GlidingNavigationBar`, replaced switches in Settings, Filters & Heatmap with `SquashToggleSwitch` (`#C1FF57` / `#334155`), upgraded `ParkWiseButton` with `ProgressActionButton` states, added Magnetic Slot Selection in `ParkingSlotItem`, `GlidingSegmentedTabs` in Bookings/Permits/Notifications/Map, `ElasticPullToRefresh`, `SkeletonHandoff` (`#182235`/`#27354B`), `AnimatedCounterText`, and Swipe-to-dismiss with Undo in Notifications, Saved Parking & Bookings.
- [x] **Phase 4 — Overpass EV, Fuel & Service Station APIs:** Added `backend/routes/overpass_routes.py` (`/api/map/nearby`, `/api/map/ev-charging`, `/api/map/fuel-stations`, `/api/map/service-centres`, `/api/map/place-details`) with POST Overpass QL, node/way/relation center support, 20-minute spatial cache, backoff retry, rate limiting & stale-cache fallback, plus Android `OverpassStationService.kt`, `MapStationModels.kt`, `ApiService.kt`, and `MapViewModel.kt`.
- [x] **Phase 5 — Smart Map Upgrade:** Upgraded `ParkWiseMapLibreView` (`11.11.0`, `TextureView` mode, single-font `Noto Sans Bold` stack) and `LiveParkingMapScreen` with `UnrollingSearchBar`, 8-category `GlidingSegmentedTabs` (`All | Parking | EV Charging | Petrol | Diesel | CNG | Service | Saved`), 9-color vector map markers + selected pulse ring, 6-action `MorphingFabMenu`, and 3-detent `LiquidBottomSheetSurface` for Parking, EV Charging, and Fuel/Service details.
- [x] **Phase 6 — Screens 51–58 Added & Wired:**
  - [x] **51 — Nearby EV Charging Stations** (`EvAndFuelScreens.kt`) — Type 2, CCS2, CHAdeMO, AC, DC Fast, Public Access & distance filters
  - [x] **52 — EV Charging Station Details** (`EvAndFuelScreens.kt`) — Authentic OSM metadata, honest "Live availability unavailable", Directions, Save, Call, Nearby Parking
  - [x] **53 — Nearby Fuel Stations** (`EvAndFuelScreens.kt`) — All/Petrol/Diesel/CNG gliding tabs + dynamic Indian brand chips from live OSM tags
  - [x] **54 — Fuel Station Details** (`EvAndFuelScreens.kt`) — Brand, Petrol/Diesel/CNG tags, hours, contact, amenities & navigation
  - [x] **55 — Vehicle Service Centres** (`EvAndFuelScreens.kt`) — OSM `shop=car_repair` listings
  - [x] **56 — Saved Map Locations** (`MapPreferencesScreens.kt`) — Unified Saved Parking, EV & Fuel/Service with swipe-to-remove + Undo
  - [x] **57 — Advanced Map Preferences** (`MapPreferencesScreens.kt`) — Default OpenFreeMap style, radius, default EV/Fuel/Service layers, auto-refresh squash toggles
  - [x] **58 — Vehicle Fuel & Connector Preferences** (`MapPreferencesScreens.kt`) — Petrol/Diesel/Electric/CNG/Hybrid + EV connector preference + manual override
- [x] **Phase 7 — AI Assistant Upgrade (`ParkingAssistantScreen.kt`, `AIViewModel.kt`):** Added live Overpass/Parking mobility query handling (EV charging, petrol, diesel, CNG, EV parking, charging near booked parking, vehicle service, nearest available parking), interactive location result cards with **View on Map** & **Directions**, and 6 horizontally scrollable quick actions (`Find Parking | My QR Pass | Bookings | EV Charging | Fuel Stations | Find Vehicle`) with zero vertical wrapping.
- [x] **Phase 8 — Build, Unit Tests & Device Verification:** Built Debug APK (0 errors, 0 warnings), verified 13/13 JUnit tests passing (including Overpass JSON parser, deduplication, non-fabrication & marker specs), installed & verified live on connected Android device (`3be1dbb8`).

### Post-Audit Polish Completed
- [x] Smooth `animateColorAsState` Dark ↔ Light theme transitions (`Theme.kt`)
- [x] Locally bundled Lottie success animation (`res/raw/lottie_success_check.json`) wired into `AnimatedSuccessBadge`
- [x] Real `WorkManager` 15-minute pre-expiry notification worker (`ParkingExpiryWorker.kt`) wired into `ParkingSessionScreen`
- [x] Live `ConnectivityManager` network observer (`NetworkUtils.observeOnlineStatus`) + global offline banner & HTTP 401 `SessionEvents.sessionExpired` recovery dialog (`AuthInterceptor.kt`, `AppNavigation.kt`)
- [x] Material 3 `PullToRefreshBox` added to `HomeScreen`, `FindParkingScreen`, `MyBookingsScreen`, `MyPermitsScreen`, and `GateDashboardScreen`
- [x] Reusable `FilterBottomSheet` (`ModalBottomSheet`) + spatial marker clustering + expandable details bottom sheet + GPS recenter in `LiveParkingMapScreen` / `ParkingMapCanvas`
- [x] Animated height + clickable hourly bar inspection in `DemandForecastScreen` (`AIChart`)
- [x] Animated 3-dot `TypingDotsIndicator` chat bubble in `ParkingAssistantScreen`
- [x] Real photo gallery picker + Coil `AsyncImage` thumbnail preview in `FindMyVehicleScreen`
- [x] All 15 `Icons.Rounded.*` deprecation warnings migrated to `Icons.AutoMirrored.Rounded.*` (0 compiler warnings)
- [x] Expanded backend pytest suite (`backend/tests/test_api.py`) covering OTP reset, favorites, reviews, extend/cancel with refund, mark-all-read, officer daily stats/incidents, RBAC, and soft account deletion

## Phase 5 — Premium Liquid Gliding Navigation & Hold-to-Cancel Upgrade
- [x] Upgraded `GlidingNavigationBar.kt` with floating `76dp` dark navy (`#111C2E` / Light `#FFFFFF`) 32dp-radius container, dual-edge (`leftEdgePx`/`rightEdgePx`) liquid stretch `#C1FF57` indicator measured via `onGloballyPositioned`, elevated `56dp` centre QR Pass button with cutout collar & press/release spring physics, icon lift (`-3dp`) & scale (`1.10f`) via `graphicsLayer`, and horizontal finger-drag preview across tabs
- [x] Connected `DriverBottomNavigationBar` & `AppNavigation.kt` with subtle directional tab transitions, centre QR Pass routing (`Screen.QRPermit`), state preservation (`saveState`/`restoreState`/`launchSingleTop`), and cancellation refresh hooks
- [x] Created reusable `HoldToCancelButton.kt` (`58dp`, `18dp` corners, `#2A1720`/`#EF4444`/`#FF7070`, 2-second linear `#DC2626` fill, press compression, boundary-exit/background/dispose abort safety, single-fire duplicate guard, checkmark success morph, error shake retry, and TalkBack/keyboard accessible confirmation dialog)
- [x] Created spring-animated `CancellationBottomSheet.kt` with verified booking summary, real policy fee/refund breakdown, 6 required cancellation reasons, safe `"Keep Booking"` default, `HoldToCancelButton`, and post-cancellation confirmation actions (`Find Another Parking`, `View Booking History`, `Return Home`)
- [x] Upgraded `MyBookingsScreen.kt`, `CancelBookingScreen.kt`, `ParkingSessionScreen.kt`, `BookingConfirmedScreen.kt`, and `BookingCard.kt` to use the Hold-to-Cancel flow strictly for eligible bookings
- [x] Hardened backend `POST /api/bookings/{id}/cancel` (`backend/routes/booking_routes.py`, `backend/models.py`, `database/migrations/003_cancellation_audit.sql`) with row locking, transactional slot release, QR permit invalidation, real fee/refund audit timestamps, and idempotency; added timeout reconciliation in `BookingRepository.kt` and duplicate-request guard in `BookingViewModel.kt`
- [x] Verified with 16/16 JVM unit tests (`testDebugUnitTest`), 10/10 on-device Compose UI tests (`ParkWiseInteractionUiTest` on physical device `3be1dbb8` using `mainClock`), and live APK visual verification

## Phase 6 — Symmetrical Floating Capsule Navigation & Quick Home Shortcut
- [x] Created `ParkWiseFloatingNavigationBar.kt` (`72dp` min height, `36dp` radius, `#111C2E` bg, `#29364D` 1dp border, `16dp` outer horizontal margin, `12dp` bottom margin via `navigationBarsPadding()`, equal `weight(1f)` items, aligned `24dp` icons & `11sp` labels, compact `32dp × 56dp` icon-only `#C1FF57` gliding capsule with max 15% stretch and `spring(0.82f, 450f)`)
- [x] Integrated `QR Pass` cleanly inside the symmetrical capsule with subtle unselected lime accent and unified gliding pill selection
- [x] Created `QuickHomeButton.kt` (`44dp` circle in `48dp` target, `#172338`/`#C1FF57`/`#344158`, keyboard hide + press spring) and `navigateToHome(navController)` scoped via `LocalNavigateHome` to secondary driver screens only (excluded on Home, Splash, Onboarding, Auth, Officer) with unsaved form/checkout confirmations
- [x] Added Home tab re-tap smooth scroll-to-top (`scrollState.animateScrollTo(0)` without reload/API calls)
- [x] Fixed `HomeScreen.kt` Active Parking equal `52dp` buttons (`Quick QR` / `Manage`), equal-size 4 Quick Action cards with full non-truncated `"Find Parking"`, and clean `Scaffold` bottom content padding so Live Parking Map never overlaps the navigation capsule
- [x] Verified with 16/16 JVM unit tests + 12/12 on-device Compose UI tests (widths `320dp`–`840dp` & `1.35x` font scale) and live visual screenshot inspection on `3be1dbb8`

## Phase 7 — Premium Dark Map Redesign & Marker Decluttering Upgrade
- [x] Created `ParkWiseMapStyles.kt` with custom MapLibre v8 vector styles (**Dark** default, **Light**, **Minimal**) backed by OpenFreeMap `https://tiles.openfreemap.org/planet`, zero noisy POI layers, single-font glyph stacks (`Noto Sans Regular`/`Bold`), exact Dark Automotive hex palette (`#0D1522` land, `#192638` buildings, `#29384D` small roads, `#40536B` main roads, `#536983` highways, `#102D49` water, `#163B32` parks, `#26364B` borders, `#CBD5E1`/`#8496AD` labels), DataStore persistence, and Liberty fallback
- [x] Upgraded `AnimatedMapMarker.kt` to crisp minimal circular vector markers (`#C1FF57` Parking + AI star badge, `#A78BFA` EV bolt, `#FB923C` Fuel pump, `#22D3EE` CNG pump, `#64748B` Service wrench, `#3B82F6` GPS dot w/ live pulse) replacing bulky rectangular pills
- [x] Upgraded `ParkWiseMapLibreView.kt` to unified mixed-category GeoJSON clustering (`clusterRadius = 60`, `clusterMaxZoom = 15`, parking-priority `#C1FF57` border accumulator, `34–46dp` dark navy circles, native `getClusterExpansionZoom`), zoom-based visibility (`< 11` clusters, `11–13` icons, `13.5+` collision-aware price capsules, `15.2+` names), dedicated unclustered selected marker layer with dimming of unrelated markers, and `symbolSortKey` priority ordering
- [x] Redesigned `LiveParkingMapScreen.kt`: unified `54dp` search capsule, single 5-category row (`Parking` default, `EV Charging`, `Fuel` w/ expandable Petrol/Diesel/CNG sub-filter, `Service`, `All`), dynamic `"Search this area"` pill (`>= 1.5 km` pan threshold), 3 permanent right-side controls (`Home`, `Layers`, `Current Location`; compass only when rotated; optional accessibility zoom), and compact `52dp` morphing FAB
- [x] Created `MapLayersBottomSheet.kt` (style previews, `SquashToggleSwitch` layer toggles, radius selector, heatmap mode, quick/EV filters, pinned Reset & Apply) and `MapResultsBottomSheet.kt` (Collapsed/Half/Expanded 3-detent panel with horizontal cards, sortable list, friendly counts, and Map/List toggle)
- [x] Verified with 18/18 JVM unit tests (incl. style JSON palette checks & 500-station deduplication stress test), 14/14 on-device Compose UI tests on `3be1dbb8`, and live Dark Map visual screenshot + logcat (`fallback=false, layers=24`)

## Phase 8 — Premium Digital Garage & 35-Vehicle Studio Artwork Upgrade
- [x] Created `StudioVehicleArtwork.kt` (`ui/vehicle/`): 35 genuinely distinct multi-layer automotive studio vector illustrations across 6 categories (14 Four-Wheelers, 4 Electric Vehicles, 9 Motorcycles & Scooters, 6 Commercial & Three-Wheelers, 2 Bicycles) rendered across 5 true perspective viewing angles (`Front`, `Front 3/4`, `Side`, `Rear 3/4`, `Rear`) with painted-panel mask isolation, tinted glass reflections, LED headlamps/taillights, machined rotating alloy spokes, studio spotlight, and ambient ground shadows
- [x] Created `VehicleDesignCatalog.kt`, `VehicleAssetResolver.kt` (4-tier priority: Local User Photo → Catalog Model Match → Body-Type Design → Category Fallback), `VehiclePhotoStorage.kt` (private local-only compressed 16:10 WebP storage in `filesDir/vehicle_photos/`), and bundled `assets/vehicles/indian_vehicle_catalog.json` (20 Car brands, 14 Motorcycle brands, 6 EV 2W brands, Auto/Commercial/Bicycle brands + custom `Other`)
- [x] Implemented 20-colour exterior customisation (`19` realistic automotive finishes + interactive Custom RGB/Hex paint picker) animating only painted chassis panels; fixed demo vehicle visuals (`Hyundai Ioniq 5` Metallic Silver Electric Crossover, `Tata Nexon EV Max` Electric Teal Electric SUV, `Ather 450X` Space Grey Electric Scooter)
- [x] Created `DigitalRegistrationCard.kt` (`IndianRegistrationPlate` with white ICE / emerald green EV HSRP styling, blue `IND` strip, and spaced display formatting `TN 01 AB 1234` while preserving normalized DB plate `TN01AB1234`, plus honest non-official ParkWise disclaimer) and `InteractiveVehiclePreviewSheet.kt` (pinch-to-zoom & pan, 5 angles, live colour swatch save, private Gallery/Camera photo controls, Digital RC toggle, contextual quick actions)
- [x] Redesigned `MyVehiclesScreen.kt` ("My Garage") with studio `HorizontalPager` carousel (parallax, `1.0f`/`0.92f` scale, wheel roll entry, swipe-preview-only without silently changing default, active parking status badge), vehicle-specific contextual quick actions, compact `CompactRegisteredVehicleCard` list with 3-dot overflow menu & undoable removal, and context-aware bottom CTA
- [x] Redesigned `AddVehicleScreen.kt` into a guided 4-step wizard (`1. Type` → `2. Vehicle` → `3. Style` → `4. Plate`) with state preservation, separate Fuel Type selector, optional non-fabricated EV preferences, duplicate registration protection, `SquashToggleSwitch`, and `ProgressActionButton`
- [x] Added vehicle-to-hub compatibility warnings & studio vehicle thumbnails in `ScheduleScreen.kt`; upgraded `Vehicle.kt`, `VehicleRepository.kt`, `VehicleViewModel.kt`, `UserPreferences.kt`, `backend/models.py`, `backend/routes/vehicle_routes.py`, and created non-destructive migration `database/migrations/004_vehicle_garage_fields.sql`
- [x] Verified with 18/18 JVM unit tests (`testDebugUnitTest`), 17/17 instrumented Compose UI tests (`ParkWiseInteractionUiTest` on `emulator-5554`), debug APK build (`0` errors, `0` warnings), APK installed to both `3be1dbb8` and `emulator-5554`, and live visual screenshot verification

## Phase 9 — Cinematic Automotive Splash Screen V4.0
- [x] Generated original photorealistic 3D metallic silver electric sports coupe via `image-generator` (front three-quarter facing left, black panoramic glass roof, dark multi-spoke alloy wheels with drilled brake discs, subtle lime-green splitter/side-skirt accents, zero logos/text/watermarks)
- [x] Post-processed into optimized locally bundled transparent ARGB PNG (`res/drawable-nodpi/splash_electric_sports_coupe.png`, `1123 × 494`, `750 KB`, feathered edges & intact dark tyres/shadows) and measured exact pixel LED headlight centroids (`left: 0.0516, 0.4992`, `right: 0.3748, 0.5167`)
- [x] Created modular cinematic splash suite (`ui/splash/`): `VehicleStudioBackground.kt` (midnight navy `#070D18`→`#111D35`→`#050A12`, electric-blue spotlight, lime floor rim, perspective parking rails behind car, vignette), `AnimatedParkWiseLogo.kt` (refined single-border lime `P` emblem, `ParkWise AI` with diagonal highlight sheen, tagline), `HeadlightAnimation.kt` (aspect-locked DRL blades, white LED cores, cool-blue optical bloom, subtle ground light pool), `CinematicVehicleReveal.kt` (88% width capped at `560dp`, contact shadow, feathered floor reflection, uniform `0.92f → 1.0f` camera push-in), `AutomotiveLoadingIndicator.kt` (`4dp` lime track with real startup status messages, no fake percentages)
- [x] Created `SplashViewModel.kt` coordinating non-blocking cold startup (instant ready when DataStore loads, idempotent async driver prefetch for vehicles & bookings); removed eager `refreshNearbyParking()` call from `MapViewModel.init` (moved lazy load into `FindParkingScreen`/`HomeScreen`/`LiveParkingMapScreen`)
- [x] Aligned Android SplashScreen API theme (`colors.xml`, `themes.xml`, `ic_splash_logo.xml` single-border mark on `#FF070D18`), wired `SplashScreen.kt` & `AppNavigation.kt` (6-phase timeline, reduced-motion immediate exit, `popUpTo` clearing Splash from back stack, zero white flash)
- [x] Verified with 19/19 JVM unit tests (`ParkWiseUnitTest`), 19/19 instrumented Compose UI tests (`ParkWiseInteractionUiTest` on `emulator-5554` across `320dp`–`840dp` & reduced motion), cold launch timing (`am start -W`: `TotalTime: 1130ms`), live screenshots & `splash_v4.mp4` recording, and APK installed cleanly to both `3be1dbb8` and `emulator-5554`

## Phase 10 — Complete Application UI/UX Polish V5.0 (All 17 Principles)
- [x] Centralized cool blue-grey palette (`#0B1120`, `#111C2E`, `#151F32`, `#1E293B`, `#2D3B50`, `#F8FAFC`, `#A8B3C7`, `#94A3B8`) + semantic accents (`#A78BFA` EV, `#FB923C` Fuel, `#5085FF` Location) in `Color.kt`, `Theme.kt`, and `ParkWiseDesignSystem.kt` (`ParkWiseColors`, `ParkWiseSpacing`, `ParkWiseShapes`, `ParkWiseElevation`, `ParkWiseGradients`, native coloured shadows)
- [x] Upgraded `Type.kt` with V5.0 readable scale (`>= 12sp`, weights `>= 400`) + `ParkWiseTypography.technicalCode` (`zero, tnum`), `tabularPrice`, and `tabularTimer`
- [x] Created `ParkWiseFormatters.kt` (slashes trailing `.00` & leading zeros cleanly without mutating stored IDs) and `ErrorMessageFormatter.kt` (wired into all 6 repositories so zero raw Java/OkHttp/JSON exceptions leak to UI)
- [x] Created `ParkWiseDesignComponents.kt` (`AdaptiveButtonRow`, `HangingQuoteText`, `ParkWiseBottomSheet`, standardized `ParkWise*` component aliases)
- [x] Upgraded shared components (`PrimaryButton`, `CustomTextField`, `StatusBadge` w/ semantic icons, `LoadingScreen`/`AIChart`/`ErrorMessage`/`ConfirmationDialog`, `ParkingCard`, `BookingCard`, `PermitCard`, `ParkWiseComponents`, `AppLogo`, `QuickHomeButton`, `ParkWiseFloatingNavigationBar`, `AnimatedToggle`)
- [x] Polished screens across modules (`Welcome`, `Login`, `OfficerLogin`, `Home`, `AdvancedFilters`, `MyBookings` preview strip, `BestMatches`, `ParkingAssistant`, `RatingsReviews` hanging quotes, `PaymentMethods`, `ParkingSession`, `ParkingLayout`, `LiveParkingMap`, `SplashScreen` footer)
- [x] Created [UI_AUDIT.md](UI_AUDIT.md) checklist covering all 17 principles & screen-by-screen audit matrix; added V5.0 unit & multi-width/theme/font-scale/language Compose UI tests

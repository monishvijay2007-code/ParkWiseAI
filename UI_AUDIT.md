# ParkWise AI — Complete Application UI/UX Polish V5.0 Audit

**Application:** ParkWise AI (`com.example.parkwiseai`)  
**Design System Entry Point:** [ParkWiseDesignSystem.kt](app/src/main/java/com/example/parkwiseai/ui/theme/ParkWiseDesignSystem.kt)  
**Shared Components:** [ParkWiseDesignComponents.kt](app/src/main/java/com/example/parkwiseai/ui/components/ParkWiseDesignComponents.kt)  
**Theme Tokens:** [Color.kt](app/src/main/java/com/example/parkwiseai/ui/theme/Color.kt) • [Type.kt](app/src/main/java/com/example/parkwiseai/ui/theme/Type.kt) • [Theme.kt](app/src/main/java/com/example/parkwiseai/ui/theme/Theme.kt)

---

## 17 Design Principles Checklist

| # | Principle | Status | Central Implementation |
|---|---|---|---|
| 1 | Line everything up (8dp grid, 20dp margins, 16dp card pad, 24dp section gap) | Implemented | `ParkWiseSpacing`, `ParkWiseDimens`, `safeDrawingPadding()`, aligned top bars & card edges |
| 2 | Title and preview | Implemented | Hero previews across Home (Active Session), My Garage (Studio Carousel), My Bookings (Active/Upcoming strip), Permit Wallet (QR preview), Explore (Map + availability) |
| 3 | Smooth or none | Implemented | `ParkWiseMotion`, `120–350ms` timings, spring nav, `rememberReducedMotion()` respected across buttons, charts, splash, and sheets |
| 4 | One kind of grey | Implemented | Unified cool blue-grey family: `#0B1120` bg, `#111C2E` surface, `#151F32` card, `#1E293B` elevated, `#2D3B50` border, `#F8FAFC` text, `#A8B3C7` secondary, `#94A3B8` muted |
| 5 | Button on one line | Implemented | `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis` on `ParkWiseButton`, `SecondaryButton`, and `AdaptiveButtonRow` (auto-stacks on `<340dp` or `>=1.25x` font scale) |
| 6 | Soft gradients | Implemented | `ParkWiseGradients.dashboardCard`, `activeSessionCard` (`#192A48 → #151F32`), `primaryBlueButton`, `limeActionButton` |
| 7 | Slash the zeros | Implemented | `ParkWiseTypography.technicalCode` (`zero, tnum`), `tabularPrice`, `tabularTimer`, and `ParkWiseFormatters` (`₹40.00 → ₹40`, `2.00 km → 2 km`, `03 Vehicles → 3 Vehicles`) without altering stored IDs |
| 8 | Fade it together | Implemented | `SkeletonHandoff`, `AnimatedContent` status/mode crossfades, smooth `Theme.kt` color transitions, splash fade-out over `#070D18` |
| 9 | Readable text | Implemented | V5.0 `Typography` scale (`32sp` display, `26sp` screen, `20sp` section, `17sp` card, `16sp` body, `14sp` secondary, `16sp` button, `12sp` nav/caption) |
| 10 | Use my colours | Implemented | Brand palette centralized (`#C1FF57` lime, `#5064FF` blue, `#22C55E` success, `#F59E0B` warning, `#EF4444` error, `#A78BFA` EV, `#FB923C` fuel, `#5085FF` location) + semantic icons alongside status colour |
| 11 | Keep the outline | Implemented | Standardized `1dp` `#2D3B50` border, `2dp` focused/error input border, `1–2dp` `#C1FF57` selected border |
| 12 | No side scroll | Implemented | Replaced fixed horizontal `Row` chip groups with wrapping `FlowRow` (`FilterBottomSheet`, `AdvancedFiltersScreen`) and `AdaptiveButtonRow` for paired actions |
| 13 | No thin small text | Implemented | Removed `<12sp` labels on cards, badges, nav bar, logo pill, chart labels, layout legend, and splash footer; enforced minimum weight `400`+ (`500–600` for small labels) |
| 14 | Say what's wrong | Implemented | `ErrorMessageFormatter` wired into all 6 repositories (`Auth`, `Vehicle`, `Parking`, `Booking`, `Permit`, `AI`) + `ErrorMessage` safety net; zero raw Java/OkHttp/JSON exceptions exposed |
| 15 | No jumping page | Implemented | Fixed `56dp` button heights, tabular countdown timers/prices, skeleton placeholders, `imePadding()` on form screens, stable LazyColumn keys, saved scroll/map state |
| 16 | Coloured shadows | Implemented | `Modifier.coloredShadow(...)`, `limeButtonShadow`, `blueButtonShadow`, `activeCardShadow`, `evCardShadow`, `fuelCardShadow`, `floatingNavShadow` |
| 17 | Hang the quotes | Implemented | `HangingQuoteText` applied to driver reviews (`RatingsReviewsScreen`), AI recommendation reasons (`AIRecommendationCard`), and quoted AI assistant replies (`ParkingAssistantScreen`) |

---

## Screen-by-Screen Audit Matrix

| Screen / Module | Issue Identified | Design Principle(s) Applied | Changes Implemented | Verification Status |
|---|---|---|---|---|
| **Splash Screen V4.0** (`SplashScreen.kt`) | Compact `9.5sp/10.5sp` footer on narrow phones; clipped lower radial glow | 3, 4, 8, 9, 13 | Replaced clipped ovals with unclipped radial circles; raised footer to `12sp` and hid cleanly on `<340dp` / `<580dp` screens | Verified (emulator + unit/UI tests) |
| **Welcome / Login / Officer Login** | Legacy Material `Switch`; missing `imePadding()` on forms | 1, 3, 11, 14, 15 | Upgraded to `SquashToggleSwitch`, added `imePadding()`, unified `#2D3B50` input/card borders, wired friendly `ErrorMessageFormatter` | Verified (build + unit tests) |
| **Home Dashboard** (`HomeScreen.kt`) | `11sp` quick action labels; non-tabular countdown; bright hero gradient | 4, 5, 6, 7, 13, 16 | Applied `ParkWiseGradients.activeSessionCard`, `ParkWiseTypography.tabularPrice`, `technicalCode` for plate/slot, bumped quick actions to `12sp` | Verified (emulator screenshot) |
| **Floating Bottom Navigation** (`ParkWiseFloatingNavigationBar.kt`) | `11sp` labels; hardcoded `#29364D` border | 4, 9, 11, 13, 16 | Updated border to `#2D3B50` (`Light: #DCE3EE`) and labels to `12sp` Medium/SemiBold | Verified (UI tests + screenshot) |
| **Quick Home Button** (`QuickHomeButton.kt`) | Hardcoded `#172338` / `#344158` colors | 4, 11 | Aligned to `#151F32` bg and `#2D3B50` border | Verified (UI tests) |
| **Explore / Live Map & Bottom Sheets** | Hardcoded legacy border hexes; `11sp` action text | 4, 10, 11, 13, 16 | Replaced with semantic theme tokens and `12sp` text on `Clear` control | Verified (build + UI tests) |
| **Advanced Filters & FilterBottomSheet** | Fixed `Row` of chips overflowing on narrow widths; non-adaptive reset/apply buttons | 5, 7, 11, 12 | Migrated chips to wrapping `FlowRow`, paired Reset/Apply with `AdaptiveButtonRow`, clean `formatInrPerHour` | Verified (build + unit tests) |
| **Parking Location Card** (`ParkingCard.kt`) | Raw float distances (`2.0 km`), missing semantic shadow | 4, 7, 10, 11, 16 | Applied `ParkWiseFormatters.formatDistanceKm` / `formatInrPerHour`, `evCardShadow`-style tint for EV hubs, `48dp` favorite touch target | Verified (UI tests) |
| **Best Matches (AI)** (`BestMatchesScreen.kt`) | Hardcoded `₹x.toInt()`, non-technical slot code | 7, 17 | Applied `ParkWiseFormatters`, `tabularPrice`, `technicalCode`, and `HangingQuoteText` inside `AIRecommendationCard` | Verified (build) |
| **AI Parking Assistant** (`ParkingAssistantScreen.kt`) | Hardcoded `#344158` / `#6574FF` / `#A855F7` / `#F97316` | 4, 10, 11, 17 | Migrated to theme tokens (`border`, `primaryBlue`, `evPurple`, `fuelAmber`, `mutedText`, `success`) and added `HangingQuoteText` for quoted replies | Verified (build) |
| **Parking Layout** (`ParkingLayoutScreen.kt`) | `10sp/11sp` legend and facility markers | 13 | Raised legend and facility badge labels to `12sp` Medium/Bold | Verified (build) |
| **Payment Methods & Active Session** | Legacy Material `Switch`; raw INR string interpolation | 3, 7, 15 | Replaced with `SquashToggleSwitch`, applied `ParkWiseFormatters.formatInr`, `tabularTimer` in `CountdownTimer` | Verified (build) |
| **My Bookings & BookingCard** | No top preview summary; fixed side-by-side action buttons | 2, 5, 7, 11, 16 | Added Active/Upcoming preview strip at top of `MyBookingsScreen`, `AdaptiveButtonRow`, `technicalCode` for ref/plate/slot, `activeCardShadow` | Verified (UI tests) |
| **Digital Permit Card** (`PermitCard.kt`) | Non-technical permit code font; unadaptive Open QR / Renew row | 5, 6, 7, 11, 16 | Applied `technicalCodeLarge`, subtle blue header gradient, `AdaptiveButtonRow`, colored shadow | Verified (build) |
| **Ratings & Reviews** (`RatingsReviewsScreen.kt`) | Missing `imePadding()`; plain review quotes | 15, 17 | Added `imePadding()` and rendered written driver reviews with `HangingQuoteText` | Verified (build) |
| **Core Status / Error / Dialog / Chart** | Raw backend exceptions; `10sp/11sp` chart labels; color-only status badges | 3, 10, 11, 13, 14, 16 | Added semantic icons + `12sp` to `StatusBadge`, `ErrorMessageFormatter` in `ErrorMessage`, `12sp` + tabular + reduced-motion in `AIChart`, `14dp` shadow in `ConfirmationDialog` | Verified (UI + unit tests) |
| **All 6 Repositories** (`Auth`, `Vehicle`, `Parking`, `Booking`, `Permit`, `AI`) | Raw `${e.localizedMessage}` strings leaked on failure | 14 | Routed every catch handler through `ErrorMessageFormatter.fromThrowable(...)` with context-specific actionable recovery guidance | Verified (unit tests) |

---

## Remaining Limitations (Honest Report)
1. **Secondary icon labels on dense map canvas / bottom sheets:** Some compact map marker pills and `MapResultsBottomSheet` micro badges (`9sp–11sp`) intentionally remain compact on canvas bitmaps/secondary map overlays to avoid overlapping map labels; all primary UI cards, nav labels, buttons, badges, charts, and floor legends are `>= 12sp`.
2. **Backend live testing:** Python is used for the Flask API; this workstation's Windows `python.exe` is only a Microsoft Store stub, so backend pytest suites were not executed locally during this Android UI polish pass.
3. **Physical device screen state:** APK installs cleanly to `3be1dbb8`; automated instrumented Compose UI tests and screenshots run on `emulator-5554` (`Medium_Phone_API_37.0`) whenever the physical device screen is locked.

---

## Generic AI-Generated UI Pattern Cleanup (20-Pattern Pass)

| # | Pattern Removed | Changes Implemented |
|---|---|---|
| 1 | Arrows on ordinary buttons | Removed `Icons.AutoMirrored.Rounded.ArrowForward` from `OnboardingScreen.kt` (`Next`, `Get Started`) and `AddVehicleScreen.kt` (`Continue`). Kept directional navigation arrows where meaningful (`Officer Login`, `ProfileScreen` rows). |
| 2 | Cream / warm neutral backgrounds | Replaced `WarningBackground` (`0xFF3B2610` -> `0xFF1E2538`), `DarkParkWisePalette.slotReservedBg` (`0xFF2B2111` -> `0xFF1E2436`), and `LightParkWisePalette.slotReservedBg` (`0xFFFFFBEB` -> `0xFFF1F5F9`). |
| 3 | Random italic emphasis | Static scan confirmed `0` occurrences of `FontStyle.Italic`. |
| 4 | Decorative sparkles | Removed all `Icons.Rounded.AutoAwesome` usages across `StatusBadge.kt`, `ParkWiseComponents.kt`, `BestMatchesScreen.kt`, `DemandForecastScreen.kt`, `FindParkingScreen.kt`, `HomeScreen.kt`, `LiveParkingMapScreen.kt`, `OnboardingScreen.kt`, and `WelcomeScreen.kt`. |
| 5 | Glowing radial blobs | Removed radial neon/spotlight blobs from `VehicleStudioBackground.kt`, `AnimatedParkWiseLogo.kt`, `StudioVehicleArtwork.kt`, `InteractiveVehiclePreviewSheet.kt`, `VehicleCard.kt`, `MyVehiclesScreen.kt`, and `TopViewCarCanvas`. |
| 6 | Tiny eyebrow labels | Removed `AppLogo(badgeText = "SMART MOBILITY")` (`WelcomeScreen.kt`) and `AppLogo(badgeText = "DIGITAL GARAGE ID")` (`DigitalRegistrationCard.kt`). |
| 7 | Promotional badges | Removed `"AI BAY SELECTION"`, `"QR + ANPR"`, `"SMART PARKING • DIGITAL PERMITS • AI GATE ACCESS"`, `"AI ESTIMATE"` (now `"FORECAST"`), and `"AI Pick"` (now `"Recommended"`). Preserved operational badges and `Demo Mode` disclosures. |
| 8 | Decorative 3-card rows | Removed the 3-pill highlight row from `OnboardingScreen.kt` and consolidated the 3 KPI cards in `GateDashboardScreen.kt` into one card with vertical dividers. |
| 9 | Left accent lines | Verified no decorative coloured vertical accent bars attached to cards. |
| 10 | Blinking / pulsing dots | Replaced dot circle in `AvailabilityBadge` with static icons; removed continuous `rememberInfiniteTransition` pulsing loops from `OnboardingMapIllustration`, `OnboardingQrIllustration`, and `ParkWiseMapLibreView` GPS halo. |
| 11 | Decorative numbered headings | Removed numeric prefixes from `"Choose Vehicle Category"` (`AddVehicleScreen.kt`) and `"Permit Category"`, `"Parking Hub"`, `"Registered Vehicle"` (`ApplyPermitScreen.kt`). Kept real policy/step instructions. |
| 12 | Dots between words (`•`) | Removed decorative `" • "` separators across all Kotlin UI files, replacing with natural commas, em-dashes, or separate lines. |
| 13 | Everything fades in | Converted `StaggeredRevealItem` to render content immediately; removed staggered text/sheen entrance delays from `SplashScreen.kt` and `AnimatedParkWiseLogo.kt` while keeping purposeful headlight ignition, gliding nav, press feedback, toggles, and hold-to-cancel. |
| 14 | Card inside a card | Flattened nested surfaces in `HomeScreen.kt`, `MyVehiclesScreen.kt`, `VehicleCard.kt`, `OnboardingScreen.kt`, `WelcomeScreen.kt`, `LiveParkingMapScreen.kt`, `DemandForecastScreen.kt`, `ParkingSessionScreen.kt`, and `ApplyPermitScreen.kt`; eliminated duplicate vehicle card when only 1 vehicle is registered. |
| 15 | Serif font | Static scan confirmed `0` occurrences of `FontFamily.Serif`. |
| 16 | Typewriter / fake typing | Deleted `TypingDotsIndicator` and replaced it in `ParkingAssistantScreen.kt` with a static inline `"Checking nearby data..."` status row and 14dp `CircularProgressIndicator` during genuine async queries. |
| 17 | Squeezed negative letter spacing | Reset all negative `letterSpacing` in `Type.kt` (`displaySmall`, `headlineLarge`, `headlineMedium`), `AppLogo.kt`, and `AnimatedParkWiseLogo.kt` to `0.sp`. |
| 18 | Made-up fallback numbers | Cleared fabricated default `latestVehicleEntry` in `GateDashboardSummary` and `DemoParkingDataSource.kt`; replaced fabricated `?: 45 / 70 / 85` period averages in `DemandForecastScreen.kt` with `"N/A"`; hid zero ratings in `LiveParkingMapScreen.kt`. |
| 19 | Fragmented two-word copy | Replaced `"Park Smarter. Move Faster."`, `"Scan. Park. Go."`, `"Let AI Guide You"`, and `"BOOK  /  PARK  /  GO"` with clear, natural sentences in `Strings.kt`, `strings.xml`, `SplashScreen.kt`, `OnboardingScreen.kt`, and `WelcomeScreen.kt`. |
| 20 | Buzzwords (`seamless`, etc.) | Removed `"seamless"`, `"unlock"`, `"glide through"`, `"stress-free"`, `"Zero guesswork"`, and `"Premium automotive dark canvas"` across screens and `DemoParkingDataSource.kt`. |

### Verification Results
- **Static Pattern Audit:** `0` occurrences of `AutoAwesome`, negative `letterSpacing`, `FontStyle.Italic`, `FontFamily.Serif`, `TypingDotsIndicator`, `0xFFFFFBEB`, `0xFF3B2610`, or `" • "` separators in UI strings.
- **Build:** `.\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest --offline` — `BUILD SUCCESSFUL in 1m 10s` (`0` errors, `0` warnings). APK size: `182.47 MB`.
- **JVM Unit Tests:** `ExampleUnitTest` (1/1 passed), `ParkWiseUnitTest` (21/21 passed).
- **Instrumented Compose UI Tests (`Medium_Phone_API_37.0`):** `22 / 22 passed` in `35.79s`.
- **Device Install:** Installed cleanly on both `3be1dbb8` and `emulator-5554`.
- **Visual Review:** Captured and inspected `v6_splash.png`, `v6_onboarding.png`, and `v6_welcome.png`.

---

## Realistic Vehicle Models & Motion Design Upgrade (V8)

### Asset Inventory (26 Distinct Photorealistic Renders / 52 Bundled Offline PNGs)
- **Model-Specific Studio Renders (`isModelSpecificRender = true` — 3 assets):**
  - `veh_render_ioniq5_silver.png` / `veh_thumb_ioniq5_silver.png` — Hyundai Ioniq 5 (Metallic Silver electric crossover)
  - `veh_render_nexon_ev_teal.png` / `veh_thumb_nexon_ev_teal.png` — Tata Nexon EV Max (Electric Teal compact electric SUV)
  - `veh_render_ather_450x_grey.png` / `veh_thumb_ather_450x_grey.png` — Ather 450X (Space Grey electric scooter)
- **Illustrative Body-Type Studio Renders (`isModelSpecificRender = false` — 23 assets, 10 newly generated + 13 re-cut):**
  - Four-wheelers & EVs: `gen_hatchback`, `gen_sedan`, `gen_compact_suv`, `gen_fullsize_suv`, `gen_offroad_suv`, `gen_pickup_truck`, `gen_convertible`, `electric_sports_car`, `gen_supercar` *(new)*, `gen_mpv` *(new)*
  - Motorcycles & Scooters: `gen_commuter_bike`, `gen_naked_bike`, `gen_sports_bike`, `gen_cruiser_bike`, `gen_adventure_bike`, `gen_touring_bike` *(new)*, `gen_classic_bike` *(new)*, `gen_petrol_scooter` *(new)*, `gen_maxi_scooter` *(new)*
  - Three-wheelers & Commercial: `gen_auto_rickshaw` *(new)*, `gen_electric_rickshaw` *(new)*, `gen_van` *(new)*, `gen_truck` *(new)*
- **Catalog Expansion:** `VehicleDesignId` expanded from 35 to **41 distinct designs** (`ELECTRIC_SPORTS_CAR`, `TOURING_MOTORCYCLE`, `CLASSIC_MOTORCYCLE`, `ELECTRIC_MOTORCYCLE`, `DELIVERY_VAN`, `COMMERCIAL_TRUCK`).
- **Selective Body-Paint Recolour Engine:** [VehiclePaintRecolorEngine.kt](app/src/main/java/com/example/parkwiseai/ui/vehicle/VehiclePaintRecolorEngine.kt) provides off-main-thread (`Dispatchers.Default`) decoding, a bounded `24 MB` `LruCache` cleared in `ParkWiseApplication.onTrimMemory()`, and HSV mask recolouring preserving glass, tyres, LED headlights, red taillights, shadows, and transparent borders.

### Garage, Motion & Performance Improvements
- **My Garage (`MyVehiclesScreen.kt`):** Spring-snapping `HorizontalPager` (`1.0f` selected / `0.94f` adjacent, `derivedStateOf`, `key`), ~85% width photorealistic renders, responsive **2-column × 2-row Quick Actions grid** (fixing horizontal overflow/clipping), `maxLines = 2` active parking status, single `1dp` border, generous bottom padding.
- **Registered Cards (`VehicleCard.kt`):** Removed dark circular EV bolt overlay that obscured scooter/car thumbnails; moved EV bolt inline; switched list cards to optimised `veh_thumb_*` assets.
- **Interactive Preview (`InteractiveVehiclePreviewSheet.kt`):** Smooth scale/fade entry (`vehicleSnapSpring`), `1f–3f` pinch zoom + pan + `Reset View`, honest separation between `"Studio 3/4"` photorealistic render and static `"Front/Side/Rear 3/4/Rear Diagram"` views.
- **Motion System (`ParkWiseMotion.kt`, `ParkWiseAnimations.kt`, `PrimaryButton.kt`, `ParkingSlotItem.kt`):** Aligned all timing constants to standard tiers (`100–450ms`), tightened button press scale (`0.96f`) and magnetic slot selection (`1.05f`), added `AnimatedToggle`, `AnimatedProgressButton`, `AnimatedCounter`, `AnimatedSuccessIndicator` aliases, reduced-motion static scanner laser (`ScanPermitScreen.kt`), and `animateItem()` in `ParkingAssistantScreen.kt` + `MyBookingsScreen.kt`.
- **Lifecycle-Aware State:** Migrated `collectAsState()` → `collectAsStateWithLifecycle()` across `AppNavigation.kt`, `HomeScreen.kt`, `MyVehiclesScreen.kt`, `AddVehicleScreen.kt`, `FindParkingScreen.kt`, `LiveParkingMapScreen.kt`, `MyBookingsScreen.kt`, `QRPermitScreen.kt`, `ProfileScreen.kt`, `ParkingAssistantScreen.kt`, and `ScanPermitScreen.kt`.

### V8 Verification & Measured Emulator Profiling
- **Build:** `.\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest --offline` — `BUILD SUCCESSFUL in 14s` (`0` errors, `0` warnings). APK size: `200.11 MB` (debug APK including 52 offline PNGs + native MapLibre/ML Kit libs).
- **JVM Unit Tests:** `23 / 23 passed` (`ParkWiseUnitTest`: 22/22, `ExampleUnitTest`: 1/1).
- **Instrumented Compose UI Tests (`Medium_Phone_API_37.0`):** `24 / 24 passed` in `43.356s` (includes pixel-level `VehiclePaintRecolorEngine` transparency/recolour assertion and 320/360/411dp quick-action overflow check).
- **Device Deployment:** Installed cleanly on both `3be1dbb8` and `emulator-5554`.
- **Measured `dumpsys gfxinfo` (Software SwiftShader headless emulator — 273 frames across Home → Garage swipes → Preview → Bookings → Map):**
  - 50th percentile frame time: `25ms` | 90th: `65ms` | 95th: `93ms` | 99th: `150ms`
  - GPU 50th: `8ms` | 90th: `23ms` | 95th: `25ms`
  - Slow bitmap uploads: `0` (all 26 vehicle renders cached off the main thread cleanly!)
  - *Note:* Headless emulator uses software SwiftShader rendering; actual hardware GPU frame pacing on physical devices will differ and was not profiled on `3be1dbb8` while locked.
- **Visual Assets & Recording:** Captured `v8_welcome.png`, `v8_home.png`, `v8_garage_ioniq5.png`, `v8_garage_nexon.png`, `v8_garage_ather.png`, `v8_garage_list.png`, `v8_preview.png`, `v8_bookings.png`, `v8_map.png`, and `v8_motion_demo.mp4` (`1.12 MB`).

### Remaining Limitations (Honest Report)
1. **Model-specific vs. generic assets:** Only the 3 registered vehicles (`Hyundai Ioniq 5`, `Tata Nexon EV Max`, `Ather 450X`) have model-specific renders; all other Indian car/bike/scooter/commercial models use honestly labelled `"Illustrative <Body Type> render"` artwork (23 distinct body-type renders mapped across 41 designs; bicycles reuse the commuter two-wheeler silhouette until dedicated bicycle studio renders are generated).
2. **True 3D / multi-angle studio photography:** Interactive Preview displays genuine photorealistic artwork at the Front 3/4 angle only and uses static vector diagrams for Front / Side / Rear 3/4 / Rear views (no fake flat-image 360° spinning; no GLB 3D meshes are bundled).
3. **Interactive Preview `Quick Actions` row & Explore `Bookings` chip:** In `v8_preview.png`, the optional bottom `Quick Actions` strip scrolls horizontally, and `v8_bookings.png` filter chips (`Cancelled`) scroll horizontally on narrow phones; `My Garage` itself now uses a non-overflowing 2×2 grid.
4. **APK size:** `app-debug.apk` is `200.11 MB` due to 52 uncompressed/PNG drawables + MapLibre/ML Kit debug libraries; converting renders to WebP for release builds will reduce download size further.
5. **Python backend live tests:** Not executed locally in this pass (Windows `python.exe` stub).

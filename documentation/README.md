# ParkWise AI — v3.0

**Park Smarter. Move Faster.**  
*AI-Powered Smart Parking, EV Charging, Fuel & Mobility Map, Digital Permit Management System with Premium Compose Motion, Interactive Top-View Slot Booking, Live MapLibre/OpenFreeMap + Overpass Maps, and ML Kit Gate Verification (58 Connected Screens).*

---

## Architecture Overview

- **Android Frontend (`app/`):**
  - Kotlin, Jetpack Compose, Material Design 3, MVVM (`StateFlow` + Coroutines), Navigation Compose across **50 connected screens** (Driver + Security Officer portals).
  - **Automotive Design System:** Default Dark Theme (`#0B1120` / `#151F32` / `#5064FF` / `#C1FF57`), Light Theme (`#F5F7FC` / `#FFFFFF` / `#384BEE`), and System Theme persisted via DataStore, plus instant **English & Tamil (தமிழ்)** language switching.
  - **Signature Interactive Top-View Parking Floor (`ParkingLayoutScreen`):** Zoomable & pannable `B2 / B1 / G / L1 / L2` floor map with painted driving lane arrows, top-view car & bike Canvas illustrations, entrance/exit/elevator/stairs markers, EV/Accessible/AI-recommended/Reserved/Occupied slot states, and fixed booking summary.
  - **Real-World Interactive Map System (`ParkWiseMapLibreView`):**
    - **MapLibre Native Android SDK (`11.8.0`)** + **OpenFreeMap** vector styles (`https://tiles.openfreemap.org/styles/liberty`, `.../styles/dark`, `.../styles/bright`) + OpenStreetMap data & required attribution (`© OpenFreeMap • © OpenStreetMap contributors`), zero mandatory paid API keys.
    - **Live Foreground GPS (`LocationTracker`):** FusedLocationProviderClient + `LocationManager` fallback, blue user dot + accuracy radius ring, approximate/precise location support, runtime permission handling, GPS-disabled warning & manual Chennai fallback (`13.0827, 80.2707`, zoom `13`). Foreground-only (no background location permission).
    - **Markers, Clustering & Demand Heatmap:** Custom high-DPI markers with icons, prices, and 7 status states (Green Available, Orange Limited, Red `FULL`, Blue Selected, Lime Green + Star AI Pick, Purple `EV`, Grey Unknown + `BOOKED` + `MY CAR`), native GeoJSON marker clustering, and Green→Yellow→Orange→Red `HeatmapLayer` distinguishing Current Occupancy vs Predicted Demand.
    - **Location Search & Routing (`MapServices`):** Nominatim-compatible explicit geocoding & reverse geocoding (strictly policy-compliant: explicit submit only, no keystroke calls, identifying `User-Agent`, ≥1.1s app-wide throttle, 30-min cache, replaceable provider) + OSRM-compatible blue route polyline preview + entrance-targeted external Google Maps turn-by-turn intent (`google.navigation:q=LAT,LNG&mode=d|w` with universal web fallback).
    - **30-Second Live Availability & Find My Vehicle:** Lifecycle-aware 30s foreground availability polling that pauses off-screen, server availability revalidation before booking, and a MapLibre Find My Vehicle map showing user location, saved vehicle GPS pin, OSRM walking route, floor/slot/gate metadata, pillar photo memo, and honest indoor GPS disclosure.
  - **Gate Security Scanner:** CameraX live viewfinder integrated with **Google ML Kit Barcode Scanning (QR)** and **ML Kit Text Recognition (Indian Number Plate OCR)**, flashlight torch control, animated scan laser, and character-level plate mismatch diff highlighting.
  - **Security & Offline Resilience:** Android Keystore AES-GCM encrypted JWT storage (`TokenManager`), SQLite offline permit/booking/vehicle/location cache (`AppDatabase`), ZXing QR pass generation with hardware screen brightness boost.
- **Python Flask Backend (`backend/`):**
  - Modular Flask REST API with Flask-SQLAlchemy, Flask-JWT-Extended, Flask-Migrate, PyMySQL, row-locked double-booking prevention, server-side OTP password reset, booking extension, cancellation policy/refund tracking, favourites, multi-criteria reviews, waiting queue 5-minute offers, officer shift stats/activity/incident logging, and audit trails.
- **MySQL 8 Database (`database/`):**
  - Base schema (`database/parkwise_ai.sql`) + non-destructive v2 upgrade migration (`database/migrations/001_upgrade_v2.sql`) + non-destructive geospatial maps migration (`database/migrations/002_maps_geospatial.sql` adding entrance coordinates, opening/closing times, vehicle types, status, timestamps, and `(latitude, longitude)` index).
- **AI / ML Modules (`backend/ai/`):**
  - Random Forest Demand Prediction (`demand_prediction.py`), Weighted Slot Recommendation (`recommendation.py`), Isolation Forest + Rule-Based Fraud Detection (`fraud_detection.py`), OpenCV/OCR ANPR (`number_plate_detection.py`), YOLOv8 Slot Occupancy (`parking_detection.py`), and TF-IDF Chatbot (`chatbot.py`) with transparent rule-based offline fallback on Android.

---

## Setup & Execution Instructions

### 1. MySQL Database Setup / Non-Destructive Upgrade
For a **fresh database**:
```sql
SOURCE database/parkwise_ai.sql;
SOURCE database/migrations/001_upgrade_v2.sql;
SOURCE database/migrations/002_maps_geospatial.sql;
SOURCE database/seed_data.sql;
```
For an **existing ParkWise database** (preserves all existing users, vehicles, bookings & permits):
```sql
SOURCE database/migrations/001_upgrade_v2.sql;
SOURCE database/migrations/002_maps_geospatial.sql;
```

### 2. Map Provider Configuration (Free / Open-Source & Self-Hostable)
All map, geocoding, and routing providers are configurable with zero mandatory paid API keys:
- **Map Tiles & Styles (Android — `MapModels.kt`):**
  - Light / Default: `https://tiles.openfreemap.org/styles/liberty`
  - Dark Theme: `https://tiles.openfreemap.org/styles/dark`
  - High-Contrast Bright: `https://tiles.openfreemap.org/styles/bright`
- **Backend Geocoding & Routing Providers (Flask — `backend/routes/maps_routes.py`):**
  - `NOMINATIM_BASE_URL` (default `https://nominatim.openstreetmap.org`) — replace with a self-hosted Nominatim/Pelias/Photon instance for production traffic.
  - `OSRM_BASE_URL` (default `https://router.project-osrm.org`) — replace with your own OSRM/Valhalla/GraphHopper server for production traffic (never rely on public demo routing servers in production).
  - `MAP_USER_AGENT` (default `ParkWiseAI-Backend/2.1 (+https://parkwise.local)`) — identifying User-Agent sent to Nominatim per usage policy.
- **Map & Geospatial REST Endpoints:**
  - `GET /api/parking/nearby?lat=13.0827&lng=80.2707&radius=5&sort=nearest`
  - `GET /api/parking/{id}`, `GET /api/parking/{id}/availability`, `GET /api/parking/{id}/slots`
  - `GET /api/parking/search`, `GET /api/parking/recommendations` (Distance 30%, Price 25%, Availability 25%, Predicted Demand 10%, User Preferences 10%)
  - `GET /api/parking/favourites`, `POST /api/parking/favourites`, `GET /api/bookings/active`
  - `GET /api/maps/geocode`, `GET /api/maps/reverse-geocode`, `GET /api/maps/route`
  - **ParkWise 3.0 Overpass Mobility Endpoints (`OVERPASS_API_URL`, default `https://overpass-api.de/api/interpreter`):**
    - `GET /api/map/nearby?lat=13.0827&lng=80.2707&radius=5000`
    - `GET /api/map/ev-charging`, `GET /api/map/fuel-stations`, `GET /api/map/service-centres`, `GET /api/map/place-details`

### 2. Python Flask Backend Setup
```bash
cd backend
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
python app.py
```
- Emulator connects automatically to `http://10.0.2.2:5000/`.
- Physical USB device connects to `http://127.0.0.1:5000/` (run `adb reverse tcp:5000 tcp:5000`), or configure your PC's Wi-Fi IP inside **Server URL** on Login or App Settings.

### 3. Android App Build & Run
Open `ParkWiseAI/` in Android Studio (or run from PowerShell):
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug testDebugUnitTest
```
Generated APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Optional College Presentation Demo Mode

You can toggle **Presentation Demo Mode** directly on the **Welcome Screen**, **Login Screen**, **Officer Login Screen**, or **App Settings**.
- Uses clearly labelled simulated data across **10 verified Chennai locations**: *Phoenix Marketcity, Marina Beach, Chennai Central, VR Chennai, Saveetha University, Anna Nagar, Velachery, T Nagar, Chennai Airport, and Koyambedu* (including entrance coordinates and a full hub for red `FULL` marker testing) with INR (`₹`) pricing and Indian plates (`TN01AB1234`, `TN22CD4567`, `TN09EF7890`).
- **When Demo Mode is OFF**, the app strictly communicates with your live Flask API and never silently substitutes dummy data.

### Complete Presentation Flow
`Splash` → `Onboarding (1–3)` → `Welcome (Enable Demo Mode)` → `Register` → `Location Permission` → `Add Vehicle` → `Home Dashboard` → `Find Parking / Live Map` → `AI Smart Recommendations` → `Plan Visit` → `Interactive Top-View Slot Selection` → `Review Booking` → `Demo Payment (Success / Failed)` → `Booking Confirmed` → `Apply & Open QR Entry Pass` → `Switch to Officer Portal` → `Officer Dashboard` → `ML Kit QR + Plate Scanner (Valid & Mismatch Alert)` → `Active Parking Session` → `Extend Parking` → `Find My Vehicle` → `Ratings & Reviews` → `App Settings (Dark/Light + Tamil/English)`.

### Demonstration Accounts

| Role | Credentials |
|---|---|
| **Driver** | Email: `arjun.kumar@parkwise.demo` / Password: `Password@123` |
| **Security Officer (Backend)** | Org: `City Mall Management` / Officer ID: `OFF-CM-001` / Password: `Officer@123` |
| **Security Officer (Demo Mode)** | Org: `Phoenix Marketcity Ops (Demo)` / Officer ID: `OFF-CH-001` / Password: `Officer@123` |

---

## Honest Remaining Limitations

1. **Python Backend Tests Not Executed Locally:** Python 3 is not installed on the current Windows build workstation (`python`/`py` commands are absent), so `pytest backend/tests/test_api.py` (including the new geospatial test `test_map_geospatial_endpoints_nearby_availability_recommendations_and_favourites`) and live end-to-end HTTP integration against Flask/MySQL were not executed here and should be run once Python 3.10+ & MySQL 8 are running.
2. **Instrumented Android UI / Live Map Tile & GPS Runtime Verification:** Gradle unit tests (`testDebugUnitTest`, **11/11 passing**) and full APK compilation (`assembleDebug`, 0 errors/0 warnings) passed, while on-device rendering of OpenFreeMap vector tiles, live GPS fixes, runtime permission prompts, and OSRM/Nominatim network responses require a booted Android emulator or physical device with internet/location enabled.
3. **Academic Demo Payment Checkout:** Payment screens implement a clearly labelled academic demo checkout (no real UPI/Razorpay/Stripe merchant gateway or card storage).
4. **Indoor Vehicle Positioning:** Indoor basements block GPS satellites; *Find My Vehicle* honestly guides drivers via saved bay number, floor, entrance gate, and pillar notes rather than claiming indoor GPS precision.
5. **Tamil Localization Scope:** Core navigation, greetings, search, CTAs, and settings switch instantaneously between English and Tamil (`Strings.kt` + `values-ta/strings.xml`), while secondary form descriptions and server-returned messages remain in English.

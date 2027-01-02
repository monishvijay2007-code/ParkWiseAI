package com.example.parkwiseai.ui.components

import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.parkwiseai.data.maps.GeoMath
import com.example.parkwiseai.data.maps.ParkWiseMapStyles
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.ui.motion.AnimatedMapMarkerFactory
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.NetworkUtils
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.*
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val MAP_TAG = "ParkWiseMap"

class ParkWiseMapController {
    internal var map: MapLibreMap? = null

    fun animateTo(lat: Double, lng: Double, zoom: Double = 14.8, bottomPaddingPx: Int = 0) {
        val m = map ?: return
        val pos = CameraPosition.Builder()
            .target(LatLng(lat, lng))
            .zoom(zoom)
            .padding(0.0, 0.0, 0.0, bottomPaddingPx.toDouble())
            .build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 450)
    }

    fun zoomIn() {
        val m = map ?: return
        m.animateCamera(CameraUpdateFactory.zoomIn(), 260)
    }

    fun zoomOut() {
        val m = map ?: return
        m.animateCamera(CameraUpdateFactory.zoomOut(), 260)
    }

    fun resetNorth() {
        val m = map ?: return
        val cur = m.cameraPosition
        val updated = CameraPosition.Builder(cur).bearing(0.0).tilt(0.0).build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 350)
    }

    fun fitBounds(
        points: List<GeoPoint>,
        paddingLeft: Int = 110,
        paddingTop: Int = 260,
        paddingRight: Int = 120,
        paddingBottom: Int = 260
    ) {
        val m = map ?: return
        if (points.isEmpty()) return
        if (points.size == 1) {
            animateTo(points[0].latitude, points[0].longitude, 14.6)
            return
        }
        try {
            val builder = LatLngBounds.Builder()
            points.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
            val bounds = builder.build()
            if (bounds.latitudeSpan < 0.0005 && bounds.longitudeSpan < 0.0005) {
                animateTo(bounds.center.latitude, bounds.center.longitude, 15.2)
            } else {
                m.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(bounds, paddingLeft, paddingTop, paddingRight, paddingBottom),
                    520
                )
            }
        } catch (e: Exception) {
            Log.w(MAP_TAG, "fitBounds skipped: ${e.message}")
        }
    }

    fun fitBounds(points: List<GeoPoint>, paddingPx: Int) {
        fitBounds(points, paddingPx, paddingPx, paddingPx, paddingPx)
    }

    fun getCameraCenter(): GeoPoint? {
        val target = map?.cameraPosition?.target ?: return null
        return GeoPoint(target.latitude, target.longitude)
    }

    fun getVisibleBoundsRadiusKm(): Double? {
        val m = map ?: return null
        return try {
            val region = m.projection.visibleRegion
            val bounds = region.latLngBounds
            val center = bounds.center
            val corner = bounds.northEast
            GeoMath.haversineKm(center.latitude, center.longitude, corner.latitude, corner.longitude)
                .coerceIn(0.5, 35.0)
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun rememberParkWiseMapController(): ParkWiseMapController = remember { ParkWiseMapController() }

/**
 * Production MapLibre Native Android SDK composable powered by OpenFreeMap vector tiles.
 *
 * Key upgrades:
 * - Custom **Dark** (default), **Light**, and **Minimal** automotive GL styles with zero noisy POIs
 *   and automatic fallback to OpenFreeMap Liberty if a custom style ever fails.
 * - **Unified GeoJSON clustering** (`clusterRadius = 60`, `clusterMaxZoom = 15`, `minPoints = 2`)
 *   with parking-priority cluster borders (`#C1FF57` when cluster contains parking).
 * - **Zoom-based progressive visibility**: compact clusters `< 11`, circular icons `11–13`,
 *   selective collision-aware price capsules `13.5+`, concise labels `15.2+`.
 * - **Dedicated unclustered Selected Marker layer**: always visible regardless of zoom or cluster,
 *   gently dimming unrelated markers (`0.56f`) while highlighting the selection (`38–42dp`).
 * - Smooth animated pulse on active live GPS blue marker.
 */
@Composable
fun ParkWiseMapLibreView(
    locations: List<ParkingLocation>,
    selectedLocation: ParkingLocation?,
    userLocation: UserLocationState,
    onSelectLocation: (ParkingLocation) -> Unit,
    modifier: Modifier = Modifier,
    controller: ParkWiseMapController = rememberParkWiseMapController(),
    styleOption: MapStyleOption? = null,
    showHeatmap: Boolean = false,
    heatmapMode: HeatmapDataMode = HeatmapDataMode.CURRENT,
    routeCoordinates: List<GeoPoint> = emptyList(),
    savedVehiclePoint: GeoPoint? = null,
    activeBookingLocationId: Int? = null,
    interactiveGestures: Boolean = true,
    initialCameraCenter: GeoPoint? = null,
    initialZoom: Double = UserLocationState.DEFAULT_ZOOM,
    initialBearing: Double = 0.0,
    autoFitMarkersOnFirstLoad: Boolean = false,
    stations: List<MapStation> = emptyList(),
    selectedStation: MapStation? = null,
    onSelectStation: ((MapStation) -> Unit)? = null,
    onClusterExpandRequest: ((count: Int) -> Unit)? = null,
    onOpenListFallback: (() -> Unit)? = null,
    onMapClickEmpty: (() -> Unit)? = null,
    attributionBottomPadding: androidx.compose.ui.unit.Dp = 8.dp,
    onCameraIdle: ((lat: Double, lng: Double, zoom: Double, bearing: Double, visibleRadiusKm: Double?) -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val effectiveStyle = styleOption ?: MapStyleOption.DARK
    val effectiveStyleKey = effectiveStyle.name

    val latestLocations by rememberUpdatedState(locations)
    val latestSelected by rememberUpdatedState(selectedLocation)
    val latestUserLoc by rememberUpdatedState(userLocation)
    val latestShowHeat by rememberUpdatedState(showHeatmap)
    val latestHeatMode by rememberUpdatedState(heatmapMode)
    val latestRoute by rememberUpdatedState(routeCoordinates)
    val latestVehicle by rememberUpdatedState(savedVehiclePoint)
    val latestActiveBookingId by rememberUpdatedState(activeBookingLocationId)
    val latestStations by rememberUpdatedState(stations)
    val latestSelectedStation by rememberUpdatedState(selectedStation)
    val latestOnSelect by rememberUpdatedState(onSelectLocation)
    val latestOnSelectStation by rememberUpdatedState(onSelectStation)
    val latestOnClusterExpand by rememberUpdatedState(onClusterExpandRequest)
    val latestOnEmptyClick by rememberUpdatedState(onMapClickEmpty)
    val latestOnCameraIdle by rememberUpdatedState(onCameraIdle)

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var isStyleReady by remember { mutableStateOf(false) }
    var hasAutoFittedOnce by remember { mutableStateOf(false) }
    var loadStatus by remember { mutableStateOf(MapLoadStatus.LOADING) }
    var loadErrorMessage by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var useLibertyFallback by remember { mutableStateOf(false) }

    // Static translucent accuracy halo for active live GPS current-location marker
    val gpsPulseRadius = if (userLocation.isGpsLive && interactiveGestures) 22f else 0f

    // Reset fallback flag whenever user explicitly switches style
    LaunchedEffect(effectiveStyleKey) {
        useLibertyFallback = false
    }

    // Create MapView ONCE per composable instance using TextureView mode for reliable Compose compositing
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        Log.d(MAP_TAG, "MapLibre instance ready; creating TextureView MapView")

        val startLat = initialCameraCenter?.latitude ?: UserLocationState.DEFAULT_CHENNAI_LAT
        val startLng = initialCameraCenter?.longitude ?: UserLocationState.DEFAULT_CHENNAI_LNG
        val options = MapLibreMapOptions.createFromAttributes(context, null)
            .textureMode(true)
            .camera(
                CameraPosition.Builder()
                    .target(LatLng(startLat, startLng))
                    .zoom(initialZoom)
                    .bearing(initialBearing)
                    .build()
            )

        MapView(context, options).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    Log.d(MAP_TAG, "MapView attached to window (size=${v.width}x${v.height})")
                }

                override fun onViewDetachedFromWindow(v: View) {
                    Log.d(MAP_TAG, "MapView detached from window")
                }
            })
            addOnDidFailLoadingMapListener { errorMessage ->
                Log.e(MAP_TAG, "Map loading failed: $errorMessage")
                if (!useLibertyFallback && effectiveStyle != MapStyleOption.LIBERTY) {
                    Log.w(MAP_TAG, "Falling back to OpenFreeMap Liberty style")
                    useLibertyFallback = true
                } else {
                    loadStatus = MapLoadStatus.ERROR
                    loadErrorMessage = errorMessage.ifBlank { "Map tile or style request failed." }
                }
            }
            addOnDidFinishLoadingStyleListener {
                Log.d(MAP_TAG, "Style loading finished callback fired")
            }
            addOnDidFinishLoadingMapListener {
                Log.d(MAP_TAG, "Map loaded successfully")
                loadStatus = MapLoadStatus.READY
                loadErrorMessage = null
            }
            addOnDidFinishRenderingMapListener {
                if (isStyleReady) {
                    loadStatus = MapLoadStatus.READY
                }
            }
        }
    }

    // Strict single-shot lifecycle bridge
    DisposableEffect(lifecycleOwner, mapView) {
        var isCreated = false
        var isStarted = false
        var isResumed = false
        var isDestroyed = false

        fun moveToCreated() {
            if (!isCreated && !isDestroyed) {
                mapView.onCreate(null)
                isCreated = true
            }
        }

        fun moveToStarted() {
            moveToCreated()
            if (!isStarted && !isDestroyed) {
                mapView.onStart()
                isStarted = true
            }
        }

        fun moveToResumed() {
            moveToStarted()
            if (!isResumed && !isDestroyed) {
                mapView.onResume()
                isResumed = true
            }
        }

        fun moveToPaused() {
            if (isResumed && !isDestroyed) {
                mapView.onPause()
                isResumed = false
            }
        }

        fun moveToStopped() {
            moveToPaused()
            if (isStarted && !isDestroyed) {
                mapView.onStop()
                isStarted = false
            }
        }

        fun moveToDestroyed() {
            moveToStopped()
            if (!isDestroyed) {
                isDestroyed = true
                mapView.onDestroy()
            }
        }

        when (lifecycleOwner.lifecycle.currentState) {
            Lifecycle.State.RESUMED -> moveToResumed()
            Lifecycle.State.STARTED -> moveToStarted()
            Lifecycle.State.CREATED -> moveToCreated()
            else -> moveToCreated()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> moveToCreated()
                Lifecycle.Event.ON_START -> moveToStarted()
                Lifecycle.Event.ON_RESUME -> moveToResumed()
                Lifecycle.Event.ON_PAUSE -> moveToPaused()
                Lifecycle.Event.ON_STOP -> moveToStopped()
                Lifecycle.Event.ON_DESTROY -> moveToDestroyed()
                else -> Unit
            }
        }

        val memoryCallbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            override fun onLowMemory() {
                if (!isDestroyed) mapView.onLowMemory()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        context.applicationContext.registerComponentCallbacks(memoryCallbacks)

        mapView.getMapAsync { mapLibreMap ->
            if (isDestroyed) return@getMapAsync
            mapRef = mapLibreMap
            controller.map = mapLibreMap

            mapLibreMap.uiSettings.apply {
                isAttributionEnabled = false
                isLogoEnabled = false
                isCompassEnabled = false
                isZoomGesturesEnabled = interactiveGestures
                isScrollGesturesEnabled = interactiveGestures
                isRotateGesturesEnabled = interactiveGestures
                isTiltGesturesEnabled = interactiveGestures
                isDoubleTapGesturesEnabled = interactiveGestures
            }

            // Restore saved camera position/zoom/bearing if present, otherwise default to Chennai
            val startLat = initialCameraCenter?.latitude ?: UserLocationState.DEFAULT_CHENNAI_LAT
            val startLng = initialCameraCenter?.longitude ?: UserLocationState.DEFAULT_CHENNAI_LNG
            mapLibreMap.cameraPosition = CameraPosition.Builder()
                .target(LatLng(startLat, startLng))
                .zoom(initialZoom)
                .bearing(initialBearing)
                .build()

            mapLibreMap.addOnCameraIdleListener {
                val cam = mapLibreMap.cameraPosition
                val target = cam.target
                if (target != null) {
                    val visKm = controller.getVisibleBoundsRadiusKm()
                    latestOnCameraIdle?.invoke(target.latitude, target.longitude, cam.zoom, cam.bearing, visKm)
                }
            }

            mapLibreMap.addOnMapClickListener { latLng ->
                if (!interactiveGestures) {
                    latestOnEmptyClick?.invoke()
                    return@addOnMapClickListener true
                }
                val screenPoint = mapLibreMap.projection.toScreenLocation(latLng)

                // 1. Check dedicated Selected layer + unclustered unified marker layer + price layer
                val featureHits = mapLibreMap.queryRenderedFeatures(
                    screenPoint,
                    SELECTED_MARKER_LAYER_ID,
                    UNCLUSTERED_MARKER_LAYER_ID,
                    PRICE_CAPSULE_LAYER_ID
                )
                val firstItem = featureHits.firstOrNull()
                if (firstItem != null) {
                    val kind = firstItem.getStringProperty("item_kind")
                    if (kind == "parking") {
                        val locId = firstItem.getNumberProperty("loc_id")?.toInt()
                        val found = latestLocations.firstOrNull { it.id == locId }
                        if (found != null) {
                            controller.animateTo(
                                found.latitude,
                                found.longitude,
                                zoom = maxOf(mapLibreMap.cameraPosition.zoom, 15.0)
                            )
                            latestOnSelect(found)
                            return@addOnMapClickListener true
                        }
                    } else if (kind == "station") {
                        val stId = firstItem.getStringProperty("station_id")
                        val foundSt = latestStations.firstOrNull { it.id == stId }
                        if (foundSt != null) {
                            controller.animateTo(
                                foundSt.latitude,
                                foundSt.longitude,
                                zoom = maxOf(mapLibreMap.cameraPosition.zoom, 15.0)
                            )
                            latestOnSelectStation?.invoke(foundSt)
                            return@addOnMapClickListener true
                        }
                    }
                }

                // 2. Check cluster circle tap -> native cluster expansion zoom
                val clusterFeatures = mapLibreMap.queryRenderedFeatures(screenPoint, CLUSTER_CIRCLE_LAYER_ID)
                val clusterFeature = clusterFeatures.firstOrNull()
                val clusterPt = clusterFeature?.geometry() as? Point
                if (clusterFeature != null && clusterPt != null) {
                    val count = clusterFeature.getNumberProperty("point_count")?.toInt() ?: 0
                    val currentZoom = mapLibreMap.cameraPosition.zoom
                    val expansionZoom = try {
                        mapLibreMap.style
                            ?.getSourceAs<GeoJsonSource>(UNIFIED_SOURCE_ID)
                            ?.getClusterExpansionZoom(clusterFeature)
                            ?.toDouble()
                            ?: (currentZoom + 2.2)
                    } catch (_: Exception) {
                        currentZoom + 2.2
                    }
                    if (currentZoom >= 15.6 && latestOnClusterExpand != null) {
                        latestOnClusterExpand?.invoke(count)
                    } else {
                        controller.animateTo(
                            clusterPt.latitude(),
                            clusterPt.longitude(),
                            zoom = maxOf(expansionZoom, currentZoom + 1.2).coerceAtMost(17.5)
                        )
                    }
                    return@addOnMapClickListener true
                }

                latestOnEmptyClick?.invoke()
                false
            }
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                context.applicationContext.unregisterComponentCallbacks(memoryCallbacks)
            } catch (_: Exception) {
            }
            if (controller.map === mapRef) {
                controller.map = null
            }
            mapRef = null
            moveToDestroyed()
        }
    }

    // Load or switch custom MapLibre style (preserving current camera & restoring all custom layers)
    LaunchedEffect(mapRef, effectiveStyleKey, useLibertyFallback, retryNonce) {
        val map = mapRef ?: return@LaunchedEffect
        val online = NetworkUtils.isOnline(context)
        if (!online) {
            loadStatus = MapLoadStatus.ERROR
            loadErrorMessage = "No active internet connection detected."
            return@LaunchedEffect
        }

        val savedCamera = map.cameraPosition
        isStyleReady = false
        loadStatus = MapLoadStatus.LOADING
        loadErrorMessage = null

        val styleJson = if (useLibertyFallback) null else ParkWiseMapStyles.styleJsonFor(effectiveStyle)
        val styleBuilder = if (styleJson != null) {
            Log.d(MAP_TAG, "Loading custom style: ${effectiveStyle.label}")
            Style.Builder().fromJson(styleJson)
        } else {
            Log.d(MAP_TAG, "Loading remote OpenFreeMap Liberty fallback style")
            Style.Builder().fromUri(ParkWiseMapStyles.LIBERTY_FALLBACK_URL)
        }

        try {
            map.setStyle(styleBuilder) { style ->
                Log.d(MAP_TAG, "Style ready: ${effectiveStyle.label} (fallback=$useLibertyFallback, layers=${style.layers.size})")
                installAllMapLayers(style)
                registerVectorIcons(style)
                syncUserLocationSource(style, latestUserLoc)
                syncUnifiedDataAndOverlays(
                    style = style,
                    locations = latestLocations,
                    selected = latestSelected,
                    showHeatmap = latestShowHeat,
                    heatmapMode = latestHeatMode,
                    routeCoords = latestRoute,
                    vehiclePin = latestVehicle,
                    activeBookingLocationId = latestActiveBookingId,
                    stations = latestStations,
                    selectedStation = latestSelectedStation
                )
                // Restore camera position cleanly after style swap
                if (savedCamera.target != null) {
                    map.moveCamera(CameraUpdateFactory.newCameraPosition(savedCamera))
                }
                isStyleReady = true
                loadStatus = MapLoadStatus.READY
                loadErrorMessage = null
                mapView.postInvalidate()

                if (autoFitMarkersOnFirstLoad && !hasAutoFittedOnce && latestLocations.isNotEmpty() && latestRoute.size < 2) {
                    hasAutoFittedOnce = true
                    controller.fitBounds(
                        points = latestLocations.map { GeoPoint(it.latitude, it.longitude) },
                        paddingLeft = 100,
                        paddingTop = 320,
                        paddingRight = 120,
                        paddingBottom = 280
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(MAP_TAG, "Style load threw exception: ${e.message}", e)
            if (!useLibertyFallback && effectiveStyle != MapStyleOption.LIBERTY) {
                useLibertyFallback = true
            } else {
                loadStatus = MapLoadStatus.ERROR
                loadErrorMessage = e.message ?: "Unable to initialize map style."
            }
        }
    }

    // 14s loading timeout guard
    LaunchedEffect(loadStatus, effectiveStyleKey, useLibertyFallback, retryNonce) {
        if (loadStatus == MapLoadStatus.LOADING) {
            delay(14_000L)
            if (loadStatus == MapLoadStatus.LOADING && !isStyleReady) {
                if (!useLibertyFallback && effectiveStyle != MapStyleOption.LIBERTY) {
                    useLibertyFallback = true
                } else {
                    loadStatus = MapLoadStatus.ERROR
                    loadErrorMessage = if (!NetworkUtils.isOnline(context)) {
                        "No internet connection detected."
                    } else {
                        "Map tile server timed out. Tap Retry to reload."
                    }
                }
            }
        }
    }

    // Update live GPS dot + subtle animated pulse ring without touching markers
    LaunchedEffect(isStyleReady, userLocation, gpsPulseRadius) {
        val style = mapRef?.style
        if (isStyleReady && style != null && style.isFullyLoaded) {
            syncUserLocationSource(style, userLocation)
            style.getLayer(USER_PULSE_LAYER_ID)?.setProperties(
                circleRadius(gpsPulseRadius),
                circleOpacity(
                    if (gpsPulseRadius <= 0f) 0f
                    else ((30f - gpsPulseRadius) / 14f).coerceIn(0f, 1f) * 0.34f
                )
            )
        }
    }

    // Sync unified clustered source, selected marker, price capsules, heatmap, route, and vehicle pin
    LaunchedEffect(
        isStyleReady,
        locations,
        selectedLocation,
        stations,
        selectedStation,
        showHeatmap,
        heatmapMode,
        routeCoordinates,
        savedVehiclePoint,
        activeBookingLocationId
    ) {
        val style = mapRef?.style
        if (isStyleReady && style != null && style.isFullyLoaded) {
            syncUnifiedDataAndOverlays(
                style = style,
                locations = locations,
                selected = selectedLocation,
                showHeatmap = showHeatmap,
                heatmapMode = heatmapMode,
                routeCoords = routeCoordinates,
                vehiclePin = savedVehiclePoint,
                activeBookingLocationId = activeBookingLocationId,
                stations = stations,
                selectedStation = selectedStation
            )
            mapView.postInvalidate()

            if (autoFitMarkersOnFirstLoad && !hasAutoFittedOnce && locations.isNotEmpty() && routeCoordinates.size < 2) {
                hasAutoFittedOnce = true
                controller.fitBounds(
                    points = locations.map { GeoPoint(it.latitude, it.longitude) },
                    paddingLeft = 100,
                    paddingTop = 320,
                    paddingRight = 120,
                    paddingBottom = 280
                )
            }
        }
    }

    // Smooth fit when drawing an OSRM route
    LaunchedEffect(isStyleReady, routeCoordinates) {
        if (isStyleReady && routeCoordinates.size >= 2) {
            controller.fitBounds(routeCoordinates, paddingPx = 140)
        }
    }

    Box(
        modifier = modifier.then(
            if (!interactiveGestures) Modifier.clip(RoundedCornerShape(20.dp)) else Modifier
        )
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView }
        )

        if (loadStatus == MapLoadStatus.LOADING) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.2.dp,
                        color = colors.accentLime
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Loading map...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (loadStatus == MapLoadStatus.ERROR) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(20.dp),
                color = colors.cardBackground.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = colors.warning, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Unable to load map.\nPlease check your internet connection.",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!loadErrorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(loadErrorMessage!!, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, textAlign = TextAlign.Center)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                useLibertyFallback = false
                                loadStatus = MapLoadStatus.LOADING
                                loadErrorMessage = null
                                retryNonce++
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentLime,
                                contentColor = Color(0xFF0B1120)
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                        if (onOpenListFallback != null) {
                            OutlinedButton(
                                onClick = onOpenListFallback,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Parking List", color = colors.primaryText)
                            }
                        }
                    }
                }
            }
        }

        // Compact required attribution (subtle on dark maps, always visible above bottom panels)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = attributionBottomPadding),
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFF0D1522).copy(alpha = 0.72f)
        ) {
            Text(
                text = "© OpenFreeMap, OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCBD5E1).copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

private const val UNIFIED_SOURCE_ID = "parkwise-unified-source"
private const val SELECTED_SOURCE_ID = "parkwise-selected-source"
private const val PRICE_SOURCE_ID = "parkwise-price-source"
private const val HEATMAP_SOURCE_ID = "parkwise-heatmap-source"
private const val USER_LOCATION_SOURCE_ID = "parkwise-user-source"
private const val ROUTE_SOURCE_ID = "parkwise-route-source"
private const val VEHICLE_SOURCE_ID = "parkwise-vehicle-source"

private const val HEATMAP_LAYER_ID = "parkwise-heatmap-layer"
private const val ROUTE_CASING_LAYER_ID = "parkwise-route-casing"
private const val ROUTE_LINE_LAYER_ID = "parkwise-route-line"
private const val USER_ACCURACY_LAYER_ID = "parkwise-user-accuracy"
private const val USER_PULSE_LAYER_ID = "parkwise-user-pulse"
private const val USER_DOT_LAYER_ID = "parkwise-user-dot"
private const val CLUSTER_HALO_LAYER_ID = "parkwise-cluster-halo"
private const val CLUSTER_CIRCLE_LAYER_ID = "parkwise-cluster-circles"
private const val CLUSTER_COUNT_LAYER_ID = "parkwise-cluster-count"
private const val UNCLUSTERED_MARKER_LAYER_ID = "parkwise-unclustered-markers"
private const val PRICE_CAPSULE_LAYER_ID = "parkwise-price-capsules"
private const val PLACE_NAME_LAYER_ID = "parkwise-place-names"
private const val SELECTED_MARKER_LAYER_ID = "parkwise-selected-marker"
private const val VEHICLE_PIN_LAYER_ID = "parkwise-vehicle-pin"

/**
 * Installs minimal, high-performance MapLibre sources & layers with native clustering,
 * parking visual priority, zoom-based visibility, and collision detection.
 */
private fun installAllMapLayers(style: Style) {
    // 1. Heatmap source & layer (hidden by default)
    if (style.getSource(HEATMAP_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(HEATMAP_SOURCE_ID, FeatureCollection.fromFeatures(emptyList())))
    }
    if (style.getLayer(HEATMAP_LAYER_ID) == null) {
        style.addLayer(
            HeatmapLayer(HEATMAP_LAYER_ID, HEATMAP_SOURCE_ID).withProperties(
                heatmapWeight(Expression.get("weight")),
                heatmapIntensity(1.2f),
                heatmapRadius(42f),
                heatmapOpacity(0.68f),
                heatmapColor(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.heatmapDensity(),
                        Expression.literal(0.0), Expression.rgba(34, 197, 94, 0),
                        Expression.literal(0.25), Expression.rgb(34, 197, 94),
                        Expression.literal(0.55), Expression.rgb(250, 204, 21),
                        Expression.literal(0.80), Expression.rgb(249, 115, 22),
                        Expression.literal(1.0), Expression.rgb(239, 68, 68)
                    )
                ),
                visibility(Property.NONE)
            )
        )
    }

    // 2. OSRM Blue Route Polyline
    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, FeatureCollection.fromFeatures(emptyList())))
    }
    if (style.getLayer(ROUTE_CASING_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_CASING_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor(android.graphics.Color.parseColor("#0D1522")),
                lineWidth(9f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer(ROUTE_LINE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_LINE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor(android.graphics.Color.parseColor("#5064FF")),
                lineWidth(5.5f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    // 3. Unified Mixed-Category Clustered Source (radius = 60px, maxZoom = 15, minPoints = 2 default)
    // Uses proper MapLibre supercluster accumulator expressions so parking clusters show #C1FF57 lime border!
    if (style.getSource(UNIFIED_SOURCE_ID) == null) {
        val geoOptions = GeoJsonOptions()
            .withCluster(true)
            .withClusterRadius(60)
            .withClusterMaxZoom(15)
            .withClusterProperty(
                "parking_count",
                Expression.sum(Expression.accumulated(), Expression.get("parking_count")),
                Expression.get("is_parking")
            )
            .withClusterProperty(
                "ev_count",
                Expression.sum(Expression.accumulated(), Expression.get("ev_count")),
                Expression.get("is_ev")
            )
            .withClusterProperty(
                "fuel_count",
                Expression.sum(Expression.accumulated(), Expression.get("fuel_count")),
                Expression.get("is_fuel")
            )
        style.addSource(GeoJsonSource(UNIFIED_SOURCE_ID, FeatureCollection.fromFeatures(emptyList()), geoOptions))
    }

    // Cluster border color gives Parking highest visual priority (#C1FF57 lime border when parking_count > 0)
    val clusterBorderExpr = Expression.switchCase(
        Expression.gt(Expression.coalesce(Expression.toNumber(Expression.get("parking_count")), Expression.literal(0)), Expression.literal(0)),
        Expression.color(android.graphics.Color.parseColor("#C1FF57")),
        Expression.gt(Expression.coalesce(Expression.toNumber(Expression.get("ev_count")), Expression.literal(0)), Expression.literal(0)),
        Expression.color(android.graphics.Color.parseColor("#A78BFA")),
        Expression.gt(Expression.coalesce(Expression.toNumber(Expression.get("fuel_count")), Expression.literal(0)), Expression.literal(0)),
        Expression.color(android.graphics.Color.parseColor("#FB923C")),
        Expression.color(android.graphics.Color.parseColor("#C1FF57"))
    )

    // Compact cluster radius stepped 17dp..23dp (34dp..46dp visual diameter)
    val clusterRadiusExpr = Expression.step(
        Expression.get("point_count"),
        Expression.literal(17f),
        Expression.stop(10, 19.5f),
        Expression.stop(30, 22.5f)
    )

    if (style.getLayer(CLUSTER_HALO_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(CLUSTER_HALO_LAYER_ID, UNIFIED_SOURCE_ID).apply {
                setFilter(Expression.has("point_count"))
                setProperties(
                    circleColor(clusterBorderExpr),
                    circleRadius(
                        Expression.step(
                            Expression.get("point_count"),
                            Expression.literal(22f),
                            Expression.stop(10, 25f),
                            Expression.stop(30, 28f)
                        )
                    ),
                    circleOpacity(0.14f),
                    circleBlur(0.45f)
                )
            }
        )
    }
    if (style.getLayer(CLUSTER_CIRCLE_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(CLUSTER_CIRCLE_LAYER_ID, UNIFIED_SOURCE_ID).apply {
                setFilter(Expression.has("point_count"))
                setProperties(
                    circleColor(android.graphics.Color.parseColor("#111C2E")),
                    circleRadius(clusterRadiusExpr),
                    circleStrokeWidth(2.2f),
                    circleStrokeColor(clusterBorderExpr)
                )
            }
        )
    }
    if (style.getLayer(CLUSTER_COUNT_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(CLUSTER_COUNT_LAYER_ID, UNIFIED_SOURCE_ID).apply {
                setFilter(Expression.has("point_count"))
                setProperties(
                    textField(
                        Expression.switchCase(
                            Expression.gte(Expression.toNumber(Expression.get("point_count")), Expression.literal(50)),
                            Expression.literal("50+"),
                            Expression.toString(Expression.toNumber(Expression.get("point_count")))
                        )
                    ),
                    textFont(arrayOf("Noto Sans Bold")),
                    textSize(12.5f),
                    textColor(android.graphics.Color.WHITE),
                    textIgnorePlacement(true),
                    textAllowOverlap(true)
                )
            }
        )
    }

    // 4. Unclustered Circular Markers with Zoom-Based Scaling & Collision Detection
    // Priority order via symbolSortKey (lower = wins collisions & renders on top)
    if (style.getLayer(UNCLUSTERED_MARKER_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(UNCLUSTERED_MARKER_LAYER_ID, UNIFIED_SOURCE_ID).apply {
                setFilter(Expression.neq(Expression.get("cluster"), Expression.literal(true)))
                setProperties(
                    iconImage(Expression.get("icon_id")),
                    iconSize(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.literal(10.0), Expression.literal(0.40f),
                            Expression.literal(12.5), Expression.literal(0.50f),
                            Expression.literal(15.0), Expression.literal(0.56f),
                            Expression.literal(17.0), Expression.literal(0.62f)
                        )
                    ),
                    symbolSortKey(Expression.get("priority")),
                    iconAllowOverlap(false),
                    iconIgnorePlacement(false),
                    iconPadding(2f),
                    iconOpacity(1.0f)
                )
            }
        )
    }

    // 5. Selective Price Capsule Layer (Parking only, zoom >= 13.5, collision-aware)
    if (style.getSource(PRICE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(PRICE_SOURCE_ID, FeatureCollection.fromFeatures(emptyList())))
    }
    if (style.getLayer(PRICE_CAPSULE_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(PRICE_CAPSULE_LAYER_ID, PRICE_SOURCE_ID).apply {
                minZoom = 13.5f
                setProperties(
                    iconImage(Expression.get("price_icon_id")),
                    iconSize(0.76f),
                    iconOffset(arrayOf(0f, -34f)),
                    iconAllowOverlap(false),
                    iconIgnorePlacement(false),
                    iconPadding(4f),
                    symbolSortKey(Expression.get("priority"))
                )
            }
        )
    }

    // 6. Concise Name Labels at street zoom (> 15.2, collision-aware)
    if (style.getLayer(PLACE_NAME_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(PLACE_NAME_LAYER_ID, UNIFIED_SOURCE_ID).apply {
                minZoom = 15.2f
                setFilter(Expression.neq(Expression.get("cluster"), Expression.literal(true)))
                setProperties(
                    textField(Expression.get("short_name")),
                    textFont(arrayOf("Noto Sans Regular")),
                    textSize(10.5f),
                    textColor(android.graphics.Color.parseColor("#CBD5E1")),
                    textHaloColor(android.graphics.Color.parseColor("#0D1522")),
                    textHaloWidth(1.4f),
                    textOffset(arrayOf(0f, 1.9f)),
                    textAnchor(Property.TEXT_ANCHOR_TOP),
                    textMaxWidth(9f),
                    textOptional(true),
                    textAllowOverlap(false),
                    symbolSortKey(Expression.get("priority"))
                )
            }
        )
    }

    // 7. Saved Vehicle Pin Layer (Find My Vehicle)
    if (style.getSource(VEHICLE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(VEHICLE_SOURCE_ID, FeatureCollection.fromFeatures(emptyList())))
    }
    if (style.getLayer(VEHICLE_PIN_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(VEHICLE_PIN_LAYER_ID, VEHICLE_SOURCE_ID).withProperties(
                iconImage("pw_v2_pk_bk_5064FF"),
                iconSize(0.56f),
                iconAllowOverlap(true),
                iconIgnorePlacement(true)
            )
        )
    }

    // 8. Dedicated Unclustered Selected Marker Layer (ALWAYS visible above everything!)
    if (style.getSource(SELECTED_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(SELECTED_SOURCE_ID, FeatureCollection.fromFeatures(emptyList())))
    }
    if (style.getLayer(SELECTED_MARKER_LAYER_ID) == null) {
        // Dedicated Unclustered Selected Marker Layer
        style.addLayer(
            SymbolLayer(SELECTED_MARKER_LAYER_ID, SELECTED_SOURCE_ID).withProperties(
                iconImage(Expression.get("icon_id")),
                iconSize(0.64f),
                iconAllowOverlap(true),
                iconIgnorePlacement(true)
            )
        )
    }

    // 9. Highest Priority: Current User Location Blue Marker + Accuracy Radius + Animated Pulse
    if (style.getSource(USER_LOCATION_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(USER_LOCATION_SOURCE_ID, FeatureCollection.fromFeatures(emptyList())))
    }
    if (style.getLayer(USER_ACCURACY_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(USER_ACCURACY_LAYER_ID, USER_LOCATION_SOURCE_ID).withProperties(
                circleRadius(Expression.get("accuracy_px")),
                circleColor(android.graphics.Color.parseColor("#3B82F6")),
                circleOpacity(0.14f),
                circleStrokeWidth(1.2f),
                circleStrokeColor(android.graphics.Color.parseColor("#60A5FA"))
            )
        )
    }
    if (style.getLayer(USER_PULSE_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(USER_PULSE_LAYER_ID, USER_LOCATION_SOURCE_ID).withProperties(
                circleRadius(20f),
                circleColor(android.graphics.Color.parseColor("#3B82F6")),
                circleOpacity(0.24f)
            )
        )
    }
    if (style.getLayer(USER_DOT_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(USER_DOT_LAYER_ID, USER_LOCATION_SOURCE_ID).withProperties(
                circleRadius(7.5f),
                circleColor(android.graphics.Color.parseColor("#3B82F6")),
                circleStrokeWidth(2.8f),
                circleStrokeColor(android.graphics.Color.WHITE)
            )
        )
    }
}

/**
 * Pre-registers all compact circular vector sprites ONCE per style load so GPU atlas stays tiny
 * even with 500+ map markers.
 */
private fun registerVectorIcons(style: Style) {
    val sampleParking = listOf(
        AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 0, totalCapacity = 10, availableSpaces = 8), isSelected = false, isActiveBooked = false),
        AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 0, totalCapacity = 10, availableSpaces = 8), isSelected = true, isActiveBooked = false),
        AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 0, totalCapacity = 10, availableSpaces = 8), isSelected = false, isActiveBooked = true),
        AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 0, totalCapacity = 10, availableSpaces = 8, isAiRecommended = true), isSelected = false, isActiveBooked = false),
        AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 0, totalCapacity = 10, availableSpaces = 0), isSelected = false, isActiveBooked = false),
        AnimatedMapMarkerFactory.parkingSpec(ParkingLocation(id = 0, totalCapacity = 10, availableSpaces = 1), isSelected = false, isActiveBooked = false)
    )
    val sampleStations = listOf(
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "ev", category = "ev_charging"), false),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "ev", category = "ev_charging"), true),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "fuel", category = "fuel", fuelPetrol = true), false),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "fuel", category = "fuel", fuelPetrol = true), true),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "cng", category = "fuel", fuelCng = true, fuelPetrol = false, fuelDiesel = false), false),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "cng", category = "fuel", fuelCng = true, fuelPetrol = false, fuelDiesel = false), true),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "svc", category = "service"), false),
        AnimatedMapMarkerFactory.stationSpec(MapStation(id = "svc", category = "service"), true)
    )
    (sampleParking + sampleStations).forEach { spec ->
        if (style.getImage(spec.iconId) == null) {
            style.addImage(spec.iconId, AnimatedMapMarkerFactory.renderCircularMarkerBitmap(spec))
        }
    }
}

private fun syncUserLocationSource(style: Style, userLoc: UserLocationState) {
    val accuracyPx = (userLoc.accuracyMeters / 3.8f).coerceIn(16f, 44f)
    val userFeature = Feature.fromGeometry(Point.fromLngLat(userLoc.longitude, userLoc.latitude)).apply {
        addNumberProperty("accuracy_px", accuracyPx)
    }
    style.getSourceAs<GeoJsonSource>(USER_LOCATION_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeature(userFeature))
}

private fun syncUnifiedDataAndOverlays(
    style: Style,
    locations: List<ParkingLocation>,
    selected: ParkingLocation?,
    showHeatmap: Boolean,
    heatmapMode: HeatmapDataMode,
    routeCoords: List<GeoPoint>,
    vehiclePin: GeoPoint?,
    activeBookingLocationId: Int?,
    stations: List<MapStation>,
    selectedStation: MapStation?
) {
    val hasSelection = selected != null || selectedStation != null
    val unifiedFeatures = ArrayList<Feature>(locations.size + stations.size)
    val priceFeatures = ArrayList<Feature>(locations.size)

    // 1. Add Parking Locations (highest priority)
    for (loc in locations) {
        val isSelected = selected?.id == loc.id
        if (isSelected) continue // Rendered exclusively on unclustered SELECTED_MARKER_LAYER_ID
        val isBooked = activeBookingLocationId != null && loc.id == activeBookingLocationId
        val spec = AnimatedMapMarkerFactory.parkingSpec(loc, isSelected = false, isActiveBooked = isBooked)
        if (style.getImage(spec.iconId) == null) {
            style.addImage(spec.iconId, AnimatedMapMarkerFactory.renderCircularMarkerBitmap(spec))
        }
        val pt = Point.fromLngLat(loc.longitude, loc.latitude)
        unifiedFeatures.add(
            Feature.fromGeometry(pt).apply {
                addStringProperty("item_kind", "parking")
                addNumberProperty("loc_id", loc.id)
                addStringProperty("icon_id", spec.iconId)
                addStringProperty("short_name", loc.name.take(20))
                addNumberProperty("priority", spec.priority)
                addNumberProperty("is_parking", 1)
                addNumberProperty("is_ev", 0)
                addNumberProperty("is_fuel", 0)
            }
        )
        // Selective compact price capsule sprite (cached by rounded INR price)
        val isFull = loc.totalCapacity > 0 && loc.availableSpaces <= 0
        val priceText = if (isFull) "FULL" else "₹${loc.hourlyRate.toInt()}"
        val priceIconId = "pw_price_${if (isFull) "full" else loc.hourlyRate.toInt()}"
        if (style.getImage(priceIconId) == null) {
            style.addImage(priceIconId, AnimatedMapMarkerFactory.renderPriceCapsuleBitmap(priceText, isFull))
        }
        priceFeatures.add(
            Feature.fromGeometry(pt).apply {
                addStringProperty("item_kind", "parking")
                addNumberProperty("loc_id", loc.id)
                addStringProperty("price_icon_id", priceIconId)
                addNumberProperty("priority", spec.priority)
            }
        )
    }

    // 2. Add External OSM Stations (EV, Petrol/Diesel, CNG, Service)
    for (st in stations) {
        val isSelected = selectedStation?.id == st.id
        if (isSelected) continue
        val spec = AnimatedMapMarkerFactory.stationSpec(st, isSelected = false)
        if (style.getImage(spec.iconId) == null) {
            style.addImage(spec.iconId, AnimatedMapMarkerFactory.renderCircularMarkerBitmap(spec))
        }
        val isEv = if (st.category == "ev_charging") 1 else 0
        val isFuel = if (st.category == "fuel") 1 else 0
        unifiedFeatures.add(
            Feature.fromGeometry(Point.fromLngLat(st.longitude, st.latitude)).apply {
                addStringProperty("item_kind", "station")
                addStringProperty("station_id", st.id)
                addStringProperty("icon_id", spec.iconId)
                addStringProperty("short_name", st.displayTitle.take(20))
                addNumberProperty("priority", spec.priority)
                addNumberProperty("is_parking", 0)
                addNumberProperty("is_ev", isEv)
                addNumberProperty("is_fuel", isFuel)
            }
        )
    }

    style.getSourceAs<GeoJsonSource>(UNIFIED_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(unifiedFeatures))
    style.getSourceAs<GeoJsonSource>(PRICE_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(priceFeatures))

    // Dim unrelated markers slightly when a marker is actively selected
    style.getLayer(UNCLUSTERED_MARKER_LAYER_ID)?.setProperties(
        iconOpacity(if (hasSelection) 0.56f else 1.0f)
    )
    style.getLayer(PRICE_CAPSULE_LAYER_ID)?.setProperties(
        iconOpacity(if (hasSelection) 0.45f else 0.96f)
    )

    // 3. Dedicated Unclustered Selected Marker Layer (always visible regardless of zoom/cluster)
    val selectedFeatures = buildList {
        if (selected != null) {
            val isBooked = activeBookingLocationId != null && selected.id == activeBookingLocationId
            val spec = AnimatedMapMarkerFactory.parkingSpec(selected, isSelected = true, isActiveBooked = isBooked)
            if (style.getImage(spec.iconId) == null) {
                style.addImage(spec.iconId, AnimatedMapMarkerFactory.renderCircularMarkerBitmap(spec))
            }
            add(
                Feature.fromGeometry(Point.fromLngLat(selected.longitude, selected.latitude)).apply {
                    addStringProperty("item_kind", "parking")
                    addNumberProperty("loc_id", selected.id)
                    addStringProperty("icon_id", spec.iconId)
                }
            )
        } else if (selectedStation != null) {
            val spec = AnimatedMapMarkerFactory.stationSpec(selectedStation, isSelected = true)
            if (style.getImage(spec.iconId) == null) {
                style.addImage(spec.iconId, AnimatedMapMarkerFactory.renderCircularMarkerBitmap(spec))
            }
            add(
                Feature.fromGeometry(Point.fromLngLat(selectedStation.longitude, selectedStation.latitude)).apply {
                    addStringProperty("item_kind", "station")
                    addStringProperty("station_id", selectedStation.id)
                    addStringProperty("icon_id", spec.iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(SELECTED_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(selectedFeatures))

    // 4. Heatmap Layer
    val heatFeatures = locations.map { loc ->
        val liveWeight = (loc.occupancyPct / 100.0).coerceIn(0.1, 1.0)
        val predictedWeight = (liveWeight + if (loc.hourlyRate >= 40.0) 0.14 else 0.06).coerceIn(0.15, 1.0)
        val w = if (heatmapMode == HeatmapDataMode.PREDICTED) predictedWeight else liveWeight
        Feature.fromGeometry(Point.fromLngLat(loc.longitude, loc.latitude)).apply {
            addNumberProperty("weight", w)
        }
    }
    style.getSourceAs<GeoJsonSource>(HEATMAP_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(heatFeatures))
    style.getLayer(HEATMAP_LAYER_ID)?.setProperties(
        visibility(if (showHeatmap) Property.VISIBLE else Property.NONE)
    )

    // 5. OSRM Route Polyline
    val routeCollection = if (routeCoords.size >= 2) {
        val pts = routeCoords.map { Point.fromLngLat(it.longitude, it.latitude) }
        FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(pts)))
    } else {
        FeatureCollection.fromFeatures(emptyList())
    }
    style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)?.setGeoJson(routeCollection)

    // 6. Saved Vehicle Pin
    val vehicleCollection = if (vehiclePin != null) {
        FeatureCollection.fromFeature(Feature.fromGeometry(Point.fromLngLat(vehiclePin.longitude, vehiclePin.latitude)))
    } else {
        FeatureCollection.fromFeatures(emptyList())
    }
    style.getSourceAs<GeoJsonSource>(VEHICLE_SOURCE_ID)?.setGeoJson(vehicleCollection)
}

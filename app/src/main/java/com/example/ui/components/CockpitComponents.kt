package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig
import com.example.data.model.GeoPointData
import com.example.data.model.MapEngine
import com.example.data.model.PoiCategory
import com.example.data.model.PoiItem
import com.example.data.model.RouteOption
import com.example.data.model.VehicleTelemetry
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce
import com.example.ui.theme.TelemetryCyan
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker as OsmMarker
import org.osmdroid.views.overlay.Polyline as OsmPolyline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SAMSUN_OVERVIEW = GeoPointData(41.2867, 36.3300)

private const val GOOGLE_DARK_MAP_STYLE = """
[
  {"elementType":"geometry","stylers":[{"color":"#0b1220"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#94a3b8"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#05080f"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#1e2e4a"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#00578a"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#050a14"}]},
  {"featureType":"poi","elementType":"labels","stylers":[{"visibility":"off"}]}
]
"""

@Composable
fun DualInteractiveMap(
    modifier: Modifier = Modifier,
    engine: MapEngine,
    gpsLocation: GeoPointData?,
    hasGpsPermission: Boolean,
    routes: List<RouteOption>,
    selectedRouteIndex: Int,
    destination: GeoPointData?,
    destinationTitle: String?,
    pois: List<PoiItem>,
    officialVehicleLocation: GeoPointData?,
    zoomDelta: Int,
    onZoomConsumed: () -> Unit,
    recenterTrigger: Int,
    onSwitchToOsm: () -> Unit,
    onOpenGoogleMapsExternal: () -> Unit
) {
    val rawMapsKey = BuildConfig.MAPS_API_KEY.trim()
    val mapsKeyPresent = rawMapsKey.isNotBlank() &&
        !rawMapsKey.startsWith("MY_") &&
        !rawMapsKey.contains("DEFAULT_VALUE", ignoreCase = true)

    if (engine == MapEngine.GOOGLE_MAPS && mapsKeyPresent) {
        GoogleMapsLiveView(
            modifier = modifier,
            gpsLocation = gpsLocation,
            hasGpsPermission = hasGpsPermission,
            routes = routes,
            selectedRouteIndex = selectedRouteIndex,
            destination = destination,
            destinationTitle = destinationTitle,
            pois = pois,
            officialVehicleLocation = officialVehicleLocation,
            zoomDelta = zoomDelta,
            onZoomConsumed = onZoomConsumed,
            recenterTrigger = recenterTrigger
        )
    } else if (engine == MapEngine.GOOGLE_MAPS && !mapsKeyPresent) {
        // Honest zero-fake-map notice when MAPS_API_KEY is missing
        Box(
            modifier = modifier
                .background(ObsidianBlack)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, AmberCaution.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Google Maps API Anahtarı Eksik",
                        style = MaterialTheme.typography.titleLarge,
                        color = AmberCaution
                    )
                    Text(
                        text = "Google Maps SDK, Places API ve Routes API için AI Studio Secrets panelinden MAPS_API_KEY tanımlanmalı ve Google Cloud faturalandırması etkin olmalıdır. Sahte harita veya sahte trafik gösterilmiyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureIce
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = ElectricBlue,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .clickable { onSwitchToOsm() }
                                .testTag("switch_to_osm_button")
                        ) {
                            Text(
                                text = "OpenStreetMap'e Geç",
                                color = ObsidianBlack,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                        Surface(
                            color = ElevatedNavy,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineSlate),
                            modifier = Modifier
                                .clickable { onOpenGoogleMapsExternal() }
                                .testTag("open_gmaps_from_notice")
                        ) {
                            Text(
                                text = "Google Maps'te Aç",
                                color = PureIce,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        OsmDarkMapView(
            modifier = modifier,
            gpsLocation = gpsLocation,
            routes = routes,
            selectedRouteIndex = selectedRouteIndex,
            destination = destination,
            destinationTitle = destinationTitle,
            pois = pois,
            officialVehicleLocation = officialVehicleLocation,
            zoomDelta = zoomDelta,
            onZoomConsumed = onZoomConsumed,
            recenterTrigger = recenterTrigger
        )
    }
}

@Composable
private fun OsmDarkMapView(
    modifier: Modifier,
    gpsLocation: GeoPointData?,
    routes: List<RouteOption>,
    selectedRouteIndex: Int,
    destination: GeoPointData?,
    destinationTitle: String?,
    pois: List<PoiItem>,
    officialVehicleLocation: GeoPointData?,
    zoomDelta: Int,
    onZoomConsumed: () -> Unit,
    recenterTrigger: Int
) {
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }

    LaunchedEffect(recenterTrigger, gpsLocation) {
        val target = gpsLocation ?: SAMSUN_OVERVIEW
        if (recenterTrigger > 0) {
            mapViewRef.value?.controller?.animateTo(GeoPoint(target.latitude, target.longitude), 15.0, 500L)
        }
    }

    LaunchedEffect(zoomDelta) {
        if (zoomDelta != 0) {
            val mv = mapViewRef.value
            if (mv != null) {
                val nextZoom = (mv.zoomLevelDouble + zoomDelta).coerceIn(4.0, 19.5)
                mv.controller.setZoom(nextZoom)
            }
            onZoomConsumed()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = "BYDSmartCockpit/1.0"
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                setBuiltInZoomControls(false)
                // Sleek dark OLED inversion filter for OSM tiles
                val darkMatrix = ColorMatrix(
                    floatArrayOf(
                        -0.90f, 0f, 0f, 0f, 222f,
                        0f, -0.88f, 0f, 0f, 226f,
                        0f, 0f, -0.78f, 0f, 240f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(darkMatrix))
                val initial = gpsLocation ?: SAMSUN_OVERVIEW
                controller.setZoom(if (gpsLocation != null) 14.5 else 11.5)
                controller.setCenter(GeoPoint(initial.latitude, initial.longitude))
                mapViewRef.value = this
            }
        },
        update = { mv ->
            mv.overlays.clear()

            // Alternative routes first
            routes.forEachIndexed { idx, route ->
                if (idx != selectedRouteIndex && route.polyline.isNotEmpty()) {
                    val line = OsmPolyline(mv).apply {
                        setPoints(route.polyline.map { GeoPoint(it.latitude, it.longitude) })
                        outlinePaint.color = android.graphics.Color.parseColor("#64748B")
                        outlinePaint.strokeWidth = 9f
                    }
                    mv.overlays.add(line)
                }
            }

            // Primary selected route
            routes.getOrNull(selectedRouteIndex)?.let { route ->
                if (route.polyline.isNotEmpty()) {
                    val line = OsmPolyline(mv).apply {
                        setPoints(route.polyline.map { GeoPoint(it.latitude, it.longitude) })
                        outlinePaint.color = android.graphics.Color.parseColor("#00A8FF")
                        outlinePaint.strokeWidth = 14f
                    }
                    mv.overlays.add(line)
                }
            }

            // Nearby POIs
            pois.forEach { poi ->
                val marker = OsmMarker(mv).apply {
                    position = GeoPoint(poi.location.latitude, poi.location.longitude)
                    title = "${poi.name} (${String.format(Locale("tr"), "%.1f km", poi.distanceKm)})"
                    snippet = poi.subtitle
                    setAnchor(OsmMarker.ANCHOR_CENTER, OsmMarker.ANCHOR_BOTTOM)
                }
                mv.overlays.add(marker)
            }

            // Destination marker
            if (destination != null) {
                val destMarker = OsmMarker(mv).apply {
                    position = GeoPoint(destination.latitude, destination.longitude)
                    title = destinationTitle ?: "Varış"
                    setAnchor(OsmMarker.ANCHOR_CENTER, OsmMarker.ANCHOR_BOTTOM)
                }
                mv.overlays.add(destMarker)
            }

            // Real phone GPS location
            if (gpsLocation != null) {
                val gpsMarker = OsmMarker(mv).apply {
                    position = GeoPoint(gpsLocation.latitude, gpsLocation.longitude)
                    title = "Telefon Konumu (Canlı GPS)"
                    setAnchor(OsmMarker.ANCHOR_CENTER, OsmMarker.ANCHOR_CENTER)
                }
                mv.overlays.add(gpsMarker)
            }

            // Official BYD Vehicle Location ONLY if verified data arrived
            if (officialVehicleLocation != null) {
                val carMarker = OsmMarker(mv).apply {
                    position = GeoPoint(officialVehicleLocation.latitude, officialVehicleLocation.longitude)
                    title = "BYD Seal U DM-i (Resmi API)"
                    setAnchor(OsmMarker.ANCHOR_CENTER, OsmMarker.ANCHOR_CENTER)
                }
                mv.overlays.add(carMarker)
            }

            mv.invalidate()
        }
    )
}

@Composable
private fun GoogleMapsLiveView(
    modifier: Modifier,
    gpsLocation: GeoPointData?,
    hasGpsPermission: Boolean,
    routes: List<RouteOption>,
    selectedRouteIndex: Int,
    destination: GeoPointData?,
    destinationTitle: String?,
    pois: List<PoiItem>,
    officialVehicleLocation: GeoPointData?,
    zoomDelta: Int,
    onZoomConsumed: () -> Unit,
    recenterTrigger: Int
) {
    val initial = gpsLocation ?: SAMSUN_OVERVIEW
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(initial.latitude, initial.longitude), 13.5f)
    }

    LaunchedEffect(recenterTrigger, gpsLocation) {
        if (recenterTrigger > 0) {
            val target = gpsLocation ?: SAMSUN_OVERVIEW
            cameraState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(target.latitude, target.longitude), 15f))
        }
    }

    LaunchedEffect(zoomDelta) {
        if (zoomDelta != 0) {
            cameraState.animate(CameraUpdateFactory.zoomBy(zoomDelta.toFloat()))
            onZoomConsumed()
        }
    }

    val props = remember(hasGpsPermission) {
        MapProperties(
            isMyLocationEnabled = hasGpsPermission,
            isTrafficEnabled = true,
            mapStyleOptions = MapStyleOptions(GOOGLE_DARK_MAP_STYLE)
        )
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraState,
        properties = props,
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            compassEnabled = true
        )
    ) {
        routes.forEachIndexed { idx, route ->
            if (route.polyline.isNotEmpty()) {
                val isPrimary = idx == selectedRouteIndex
                Polyline(
                    points = route.polyline.map { LatLng(it.latitude, it.longitude) },
                    color = if (isPrimary) ElectricBlue else CoolSlate,
                    width = if (isPrimary) 14f else 9f,
                    zIndex = if (isPrimary) 2f else 1f
                )
            }
        }
        if (destination != null) {
            Marker(
                state = MarkerState(LatLng(destination.latitude, destination.longitude)),
                title = destinationTitle ?: "Varış",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )
        }
        pois.forEach { poi ->
            val hue = when (poi.category) {
                PoiCategory.FUEL -> BitmapDescriptorFactory.HUE_ORANGE
                PoiCategory.EV_CHARGING -> BitmapDescriptorFactory.HUE_CYAN
                PoiCategory.PARKING -> BitmapDescriptorFactory.HUE_BLUE
                PoiCategory.SERVICE -> BitmapDescriptorFactory.HUE_GREEN
            }
            Marker(
                state = MarkerState(LatLng(poi.location.latitude, poi.location.longitude)),
                title = poi.name,
                snippet = poi.subtitle,
                icon = BitmapDescriptorFactory.defaultMarker(hue)
            )
        }
        if (officialVehicleLocation != null) {
            Marker(
                state = MarkerState(LatLng(officialVehicleLocation.latitude, officialVehicleLocation.longitude)),
                title = "BYD Seal U DM-i (Resmi API)"
            )
        }
    }
}

@Composable
fun BydTelemetryBadgeStrip(
    telemetry: VehicleTelemetry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable { onClick() }
            .testTag("byd_telemetry_strip"),
        color = GlassNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineSlate)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = "BYD Seal U DM-i",
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SEAL U DM-i",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureIce,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = AmberSoft,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "SİMÜLASYON",
                        color = AmberCaution,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactGauge(
                    icon = Icons.Rounded.BatteryChargingFull,
                    tint = TelemetryCyan,
                    value = "%${telemetry.batteryPercent}",
                    sub = "${telemetry.evRangeKm} km"
                )
                CompactGauge(
                    icon = Icons.Rounded.LocalGasStation,
                    tint = AmberCaution,
                    value = "%${telemetry.fuelPercent}",
                    sub = "${telemetry.totalRangeKm} km top"
                )
            }
        }
    }
}

@Composable
private fun CompactGauge(
    icon: ImageVector,
    tint: Color,
    value: String,
    sub: String
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Column {
            Text(value, style = MaterialTheme.typography.labelLarge, color = PureIce, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = CoolSlate)
        }
    }
}

@Composable
fun CockpitBottomDock(
    currentRoute: String,
    isOnline: Boolean,
    hasGpsFix: Boolean,
    isBtConnected: Boolean,
    onOpenAppDrawer: () -> Unit,
    onNavigate: (String) -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = com.example.ui.theme.CockpitColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (palette.isDark) Color(0xEB07101E) else palette.card,
        border = BorderStroke(1.dp, if (palette.isDark) Color(0xFF1D4E75) else palette.border),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NavDockItem(
                holoType = HoloIconType.VEHICLE_CAR,
                label = "Aracım",
                active = currentRoute == "cockpit",
                onClick = { onNavigate("cockpit") },
                tag = "nav_tab_cockpit",
                modifier = Modifier.weight(1f)
            )
            NavDockItem(
                holoType = HoloIconType.NAVIGATION_MAP,
                label = "Yolculuk",
                active = currentRoute == "map",
                onClick = { onNavigate("map") },
                tag = "nav_tab_map",
                modifier = Modifier.weight(1f)
            )
            NavDockItem(
                holoType = HoloIconType.DOORS_WINDOWS,
                label = "Komutlar",
                active = currentRoute == "remote",
                onClick = { onNavigate("remote") },
                tag = "nav_tab_remote",
                modifier = Modifier.weight(1f)
            )
            NavDockItem(
                holoType = HoloIconType.SECURITY_ALARM,
                label = "Güvenlik",
                active = currentRoute == "security",
                onClick = { onNavigate("security") },
                tag = "nav_tab_security",
                modifier = Modifier.weight(1f)
            )
            NavDockItem(
                holoType = HoloIconType.BATTERY_EV,
                label = "Enerji",
                active = currentRoute == "vehicle",
                onClick = { onNavigate("vehicle") },
                tag = "nav_tab_vehicle",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavDockItem(
    holoType: HoloIconType,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val palette = com.example.ui.theme.CockpitColors
    val activeColor = if (palette.isDark) palette.turquoise else palette.accent
    val fg = if (active) activeColor else palette.textSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 5.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Holo3DIcon(
            type = holoType,
            contentDescription = label,
            size = 40.dp,
            active = active,
            animatePulse = active,
            accentColor = activeColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun OfflineNoticeStrip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CrimsonSoft,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
            Text(
                text = "İnternet bağlantısı yok — çevrimdışı modda canlı rota, trafik ve yayınlar kullanılamıyor.",
                style = MaterialTheme.typography.bodyMedium,
                color = PureIce,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatClock(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

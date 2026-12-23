package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.hardware.LiveGpsState
import com.example.data.local.RouteHistoryEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.model.GeoPointData
import com.example.data.model.MapEngine
import com.example.data.model.PlaceResult
import com.example.data.model.PoiCategory
import com.example.data.model.TrafficStatus
import com.example.ui.components.DualInteractiveMap
import com.example.ui.components.OfflineNoticeStrip
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce
import com.example.ui.theme.TelemetryCyan
import com.example.ui.viewmodel.NavigationUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MapNavigationScreen(
    mapEngine: MapEngine,
    navState: NavigationUiState,
    gpsState: LiveGpsState,
    isOnline: Boolean,
    savedPlaces: List<SavedPlaceEntity>,
    routeHistory: List<RouteHistoryEntity>,
    officialVehicleLocation: GeoPointData?,
    zoomDelta: Int,
    recenterTrigger: Int,
    onSetMapEngine: (MapEngine) -> Unit,
    onQueryChanged: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onSelectDestination: (PlaceResult) -> Unit,
    onSavePlace: (type: String, label: String, place: PlaceResult) -> Unit,
    onDeleteSavedPlace: (String) -> Unit,
    onSelectAlternativeRoute: (Int) -> Unit,
    onCancelRoute: () -> Unit,
    onLoadPois: (PoiCategory) -> Unit,
    onClearPois: () -> Unit,
    onZoomDelta: (Int) -> Unit,
    onZoomConsumed: () -> Unit,
    onRecenter: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenGoogleMapsExternal: (PlaceResult?) -> Unit,
    onTriggerVoiceAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isOnline) {
            OfflineNoticeStrip()
        }

        // Top Search & Dual Engine Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = navState.searchQuery,
                onValueChange = onQueryChanged,
                placeholder = { Text("Adres, şehir, işletme ara...", color = CoolSlate) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricBlue) },
                trailingIcon = {
                    if (navState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = CoolSlate)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CockpitNavy,
                    unfocusedContainerColor = CockpitNavy,
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = HairlineSlate,
                    focusedTextColor = PureIce,
                    unfocusedTextColor = PureIce
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("map_search_input")
            )
            Button(
                onClick = { onSearch(null) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("map_search_btn")
            ) {
                if (navState.isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                } else {
                    Text("Ara", fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                color = ElectricBlueSoft,
                shape = CircleShape,
                border = BorderStroke(1.dp, ElectricBlue),
                modifier = Modifier
                    .clickable { onTriggerVoiceAi() }
                    .testTag("map_ai_mic_btn")
            ) {
                Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Mic, contentDescription = "BYD AI sesli asistan", tint = ElectricBlue)
                }
            }
        }

        // Engine Switcher & POI Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = mapEngine == MapEngine.OPEN_STREET_MAP,
                onClick = { onSetMapEngine(MapEngine.OPEN_STREET_MAP) },
                label = { Text("OpenStreetMap") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlueSoft, selectedLabelColor = ElectricBlue),
                modifier = Modifier.testTag("engine_osm_chip")
            )
            FilterChip(
                selected = mapEngine == MapEngine.GOOGLE_MAPS,
                onClick = { onSetMapEngine(MapEngine.GOOGLE_MAPS) },
                label = { Text("Google Maps") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlueSoft, selectedLabelColor = ElectricBlue),
                modifier = Modifier.testTag("engine_gmaps_chip")
            )
            Spacer(Modifier.width(4.dp))
            PoiCategory.entries.forEach { cat ->
                val icon = when (cat) {
                    PoiCategory.FUEL -> Icons.Rounded.LocalGasStation
                    PoiCategory.EV_CHARGING -> Icons.Rounded.EvStation
                    PoiCategory.PARKING -> Icons.Rounded.LocalParking
                    PoiCategory.SERVICE -> Icons.Rounded.Build
                }
                val selected = navState.activePoiCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { if (selected) onClearPois() else onLoadPois(cat) },
                    label = { Text(cat.label) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElevatedNavy, selectedLabelColor = TelemetryCyan),
                    modifier = Modifier.testTag("poi_chip_${cat.name.lowercase()}")
                )
            }
        }

        // Permission rationale if GPS denied
        if (!gpsState.hasPermission) {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AmberCaution.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Canlı konum için GPS izni gerekli. İzin vermeden de arama yapabilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureIce,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onRequestLocationPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberCaution, contentColor = ObsidianBlack),
                        modifier = Modifier.testTag("request_gps_permission_btn")
                    ) {
                        Text("İzin Ver")
                    }
                }
            }
        }

        // Main Interactive Map Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(CockpitNavy)
        ) {
            DualInteractiveMap(
                modifier = Modifier.fillMaxSize(),
                engine = mapEngine,
                gpsLocation = gpsState.location,
                hasGpsPermission = gpsState.hasPermission,
                routes = navState.routes,
                selectedRouteIndex = navState.selectedRouteIndex,
                destination = navState.destinationPlace?.location,
                destinationTitle = navState.destinationPlace?.name,
                pois = navState.nearbyPois,
                officialVehicleLocation = officialVehicleLocation,
                zoomDelta = zoomDelta,
                onZoomConsumed = onZoomConsumed,
                recenterTrigger = recenterTrigger,
                onSwitchToOsm = { onSetMapEngine(MapEngine.OPEN_STREET_MAP) },
                onOpenGoogleMapsExternal = { onOpenGoogleMapsExternal(null) }
            )

            // Right side zoom & recenter controls
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapControlCircle(Icons.Rounded.Add, "Yakınlaştır") { onZoomDelta(1) }
                MapControlCircle(Icons.Rounded.Remove, "Uzaklaştır") { onZoomDelta(-1) }
                MapControlCircle(Icons.Rounded.MyLocation, "GPS Konumu") { onRecenter() }
            }

            // Search results or POI dropdown overlay
            if (navState.searchResults.isNotEmpty()) {
                Surface(
                    color = GlassNavy,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    LazyColumn(modifier = Modifier.padding(6.dp)) {
                        items(navState.searchResults.take(5), key = { it.id }) { place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDestination(place) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(place.name, style = MaterialTheme.typography.titleSmall, color = PureIce, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(place.address, style = MaterialTheme.typography.bodyMedium, color = CoolSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row {
                                    IconButton(onClick = { onSavePlace("HOME", "Ev", place) }) {
                                        Icon(Icons.Rounded.Home, contentDescription = "Ev olarak kaydet", tint = TelemetryCyan, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onSavePlace("WORK", "İş", place) }) {
                                        Icon(Icons.Rounded.Work, contentDescription = "İş olarak kaydet", tint = AmberCaution, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onSavePlace("FAVORITE", place.name, place) }) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Favorilere ekle", tint = ElectricBlue, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Error messages (transparent — never fake results!)
        val errorMsg = navState.routeError ?: navState.searchError ?: navState.poiError
        if (errorMsg != null) {
            Text(text = errorMsg, style = MaterialTheme.typography.bodyMedium, color = CrimsonAlert)
        }

        // Favorites & Recent Quick Chips when no active route
        if (navState.activeRoute == null && (savedPlaces.isNotEmpty() || routeHistory.isNotEmpty())) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                savedPlaces.forEach { sp ->
                    Surface(
                        color = CockpitNavy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineSlate),
                        modifier = Modifier.clickable {
                            onSelectDestination(PlaceResult(sp.id, sp.label, sp.address, GeoPointData(sp.latitude, sp.longitude)))
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val ic = when (sp.type) {
                                "HOME" -> Icons.Rounded.Home
                                "WORK" -> Icons.Rounded.Work
                                else -> Icons.Rounded.Star
                            }
                            Icon(ic, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                            Text(sp.label, color = PureIce, style = MaterialTheme.typography.labelLarge)
                            IconButton(
                                onClick = { onDeleteSavedPlace(sp.id) }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = CoolSlate, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                routeHistory.take(4).forEach { h ->
                    Surface(
                        color = ElevatedNavy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable {
                            onSelectDestination(PlaceResult("hist_${h.id}", h.queryOrName, h.address, GeoPointData(h.latitude, h.longitude)))
                        }
                    ) {
                        Text(
                            text = "Son: ${h.queryOrName}",
                            color = CoolSlate,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // POI horizontal list when active
        if (navState.nearbyPois.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                navState.nearbyPois.take(6).forEach { poi ->
                    Surface(
                        color = CockpitNavy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable {
                            onSelectDestination(PlaceResult(poi.id, poi.name, poi.subtitle, poi.location))
                        }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(poi.name, style = MaterialTheme.typography.labelLarge, color = PureIce, maxLines = 1)
                            Text(String.format(Locale("tr"), "%.1f km • %s", poi.distanceKm, poi.subtitle), style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        }
                    }
                }
            }
        }

        // Bottom Route, ETA, Alternative Routes & Prominent "Google Maps'te Aç" Card
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeRoute = navState.activeRoute
                if (navState.isCalculatingRoute) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ElectricBlue, strokeWidth = 2.dp)
                        Text("Rota hesaplanıyor...", color = PureIce, style = MaterialTheme.typography.bodyLarge)
                    }
                } else if (activeRoute != null) {
                    val mins = (activeRoute.durationSeconds / 60.0).roundToInt()
                    val km = activeRoute.distanceMeters / 1000.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(navState.destinationPlace?.name ?: "Seçili Hedef", style = MaterialTheme.typography.titleMedium, color = PureIce, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val tColor = when (activeRoute.trafficStatus) {
                                TrafficStatus.LIGHT -> EmeraldGo
                                TrafficStatus.MODERATE -> AmberCaution
                                TrafficStatus.HEAVY -> CrimsonAlert
                                TrafficStatus.UNKNOWN -> CoolSlate
                            }
                            Text(
                                text = String.format(Locale("tr"), "%d dk • %.1f km • %s", mins, km, activeRoute.trafficStatus.label),
                                style = MaterialTheme.typography.labelLarge,
                                color = tColor
                            )
                        }
                        IconButton(onClick = onCancelRoute, modifier = Modifier.testTag("cancel_route_btn")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Rotayı iptal et", tint = CrimsonAlert)
                        }
                    }

                    if (navState.routes.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            navState.routes.forEachIndexed { idx, r ->
                                val rMin = (r.durationSeconds / 60.0).roundToInt()
                                FilterChip(
                                    selected = idx == navState.selectedRouteIndex,
                                    onClick = { onSelectAlternativeRoute(idx) },
                                    label = { Text("${r.label} ($rMin dk)") }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (navState.destinationPlace != null) "Hedef: ${navState.destinationPlace.name}" else "Bir hedef arayın veya kayıtlı adres seçin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSlate
                    )
                }

                // Prominent Google Maps Handoff Button
                Button(
                    onClick = { onOpenGoogleMapsExternal(navState.destinationPlace) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("open_in_google_maps_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Google Maps'te Aç", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MapControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        color = GlassNavy,
        shape = CircleShape,
        border = BorderStroke(1.dp, HairlineSlate),
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = PureIce, modifier = Modifier.size(22.dp))
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hardware.LiveGpsState
import com.example.data.model.CallStatusLabel
import com.example.data.model.CockpitNotification
import com.example.data.model.GeoPointData
import com.example.data.model.MapEngine
import com.example.data.model.PoiItem
import com.example.data.model.RouteOption
import com.example.data.model.TriStateStatus
import com.example.data.model.UnifiedMediaPlaybackState
import com.example.data.model.VehicleCommandAction
import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.Icon3DMedallion
import com.example.ui.components.InteractiveByd3DView
import com.example.ui.theme.CockpitColors
import com.example.ui.theme.ThemeModePreference

/**
 * Exact vertical Phone Home Screen following the user's strict ordering & proportions:
 * 1. Black background (adapts smoothly if Day mode is explicitly chosen)
 * 2. Top vehicle info area (2025 BYD Seal U DM-i Design)
 * 3. Large circular turquoise range gauge (honest "Veri mevcut değil" when unauthorized)
 * 4. Centered large interactive 3D BYD vehicle with white tappable info dots
 * 5. Climate, window, and trunk statuses
 * 6. Tire pressure indicators (4-wheel TPMS — honest when API unavailable)
 * 7. Circular control buttons (wired strictly through VehicleCommandManager)
 * 8. Clean status cards (Connection, Media, Navigation)
 * Bottom 5-item navigation menu is rendered by CockpitBottomDock in Scaffold.
 */
@Composable
fun CockpitHomeScreen(
    mapEngine: MapEngine,
    gpsState: LiveGpsState,
    isOnline: Boolean,
    routes: List<RouteOption>,
    selectedRouteIndex: Int,
    destinationTitle: String?,
    destinationPoint: GeoPointData?,
    pois: List<PoiItem>,
    telemetry: VehicleTelemetry,
    remoteSnapshot: VehicleRemoteSnapshot,
    mediaState: UnifiedMediaPlaybackState,
    notifications: List<CockpitNotification>,
    btDeviceName: String?,
    callStatus: CallStatusLabel,
    voiceGuidanceEnabled: Boolean,
    themeMode: ThemeModePreference,
    solarSummary: String,
    zoomDelta: Int,
    recenterTrigger: Int,
    onZoomConsumed: () -> Unit,
    onToggleVoiceGuidance: () -> Unit,
    onRecenter: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onDispatchCommand: (VehicleCommandRequest) -> Unit,
    onOpenMapScreen: () -> Unit,
    onOpenMediaScreen: () -> Unit,
    onOpenPhoneScreen: () -> Unit,
    onOpenVehicleScreen: () -> Unit,
    onOpenRemoteScreen: () -> Unit,
    onOpenAssistantScreen: () -> Unit,
    onSwitchToOsm: () -> Unit,
    onOpenGoogleMapsExternal: () -> Unit,
    onSpeakLatestNotification: () -> Unit,
    onTriggerVoiceAi: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    lastUpdatedLabel: String = "Doğrulanmış senkron yok",
    modelManager: com.example.data.vehicle.Vehicle3DModelManager? = null,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val cardColor = if (palette.isDark) Color(0xEB0C1728) else palette.card
    val borderColor = if (palette.isDark) Color(0xFF1F4E78) else palette.border
    val turq = palette.turquoise
    val apiAuthorized = remoteSnapshot.capabilities.officialApiAuthorized

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) listOf(Color(0xFF0A1628), Color(0xFF050A12), Color(0xFF071324))
                    else listOf(palette.background, Color(0xFFDCEBF8))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. ÜST ARAÇ BİLGİ ALANI
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "BYD Connect • Seal U DM-i",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (apiAuthorized) "Çevrimiçi • Resmî BYD API Bağlı" else "Veri bağlantısı: Resmî BYD API gerekli",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (apiAuthorized) turq else palette.textSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.example.ui.components.Holo3DIcon(
                    type = com.example.ui.components.HoloIconType.THEME_CYCLE,
                    contentDescription = "Tema: ${themeMode.label}",
                    size = 48.dp,
                    circular = true,
                    active = false,
                    onClick = onCycleThemeMode,
                    modifier = Modifier.testTag("home_theme_cycle_btn")
                )
                com.example.ui.components.Holo3DIcon(
                    type = com.example.ui.components.HoloIconType.APPS_GRID,
                    contentDescription = "Tüm modüller",
                    size = 48.dp,
                    circular = true,
                    active = true,
                    animatePulse = true,
                    onClick = onOpenAppDrawer,
                    modifier = Modifier.testTag("home_open_drawer_btn")
                )
            }
        }

        // 2. BÜYÜK HOLOGRAFİK 3D BATARYA & MENZİL GÖSTERGESİ
        com.example.ui.components.HoloBatteryRing(
            batteryPercent = telemetry.batteryPercent,
            rangeKm = telemetry.totalRangeKm,
            authorized = apiAuthorized,
            size = 188.dp,
            onClick = onOpenVehicleScreen,
            modifier = Modifier.testTag("home_range_gauge")
        )

        // 3. ORTADAKİ BÜYÜK 3D 360° DÖNEN BYD SEAL U DM-i
        InteractiveByd3DView(
            remoteSnapshot = remoteSnapshot,
            onOpenRemoteControl = onOpenRemoteScreen,
            startInPhotoMode = false,
            autoRotateByDefault = true,
            modelManager = modelManager,
            sourceDevice = com.example.data.vehicle.EcosystemDeviceType.PHONE,
            modifier = Modifier
                .fillMaxWidth()
                .height(274.dp)
        )

        // 4. KLİMA, CAM VE BAGAJ DURUMLARI
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniStatusTile(
                icon = Icons.Rounded.AcUnit,
                label = "Klima",
                value = if (apiAuthorized) remoteSnapshot.climateTempC?.let { "${it}°C" } ?: remoteSnapshot.climateStatus.label else "Veri yok",
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = turq,
                modifier = Modifier.weight(1f)
            )
            MiniStatusTile(
                icon = Icons.Rounded.Window,
                label = "Camlar",
                value = if (apiAuthorized) remoteSnapshot.driverWindowStatus.label else "Veri yok",
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = turq,
                modifier = Modifier.weight(1f)
            )
            MiniStatusTile(
                icon = Icons.Rounded.Luggage,
                label = "Bagaj",
                value = if (apiAuthorized) remoteSnapshot.trunkStatus.label else "Veri yok",
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = turq,
                modifier = Modifier.weight(1f)
            )
        }

        // 4B. KİLİT, VİTES / PARK FRENİ VE SENKRON DURUMLARI (Tüm bilgiler)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniStatusTile(
                icon = if (remoteSnapshot.doorsLockedStatus == TriStateStatus.LOCKED) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                label = "Kilit",
                value = if (apiAuthorized) remoteSnapshot.doorsLockedStatus.label else "Veri yok",
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = turq,
                modifier = Modifier.weight(1f)
            )
            MiniStatusTile(
                icon = Icons.Rounded.PowerSettingsNew,
                label = "Vites / Fren",
                value = if (apiAuthorized) "${remoteSnapshot.gearPosition} • ${if (remoteSnapshot.parkBrakeEngaged == true) "P-Fren" else "—"}" else "Bilinmiyor",
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = turq,
                modifier = Modifier.weight(1f)
            )
            MiniStatusTile(
                icon = Icons.Rounded.Schedule,
                label = "Senkron",
                value = if (apiAuthorized) lastUpdatedLabel else "API Yok",
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = turq,
                modifier = Modifier.weight(1f)
            )
        }

        // 4C. ENERJİ, BATARYA, YAKIT VE SÜRÜŞ PROFİLİ
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenVehicleScreen() }
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enerji & Sürüş Bilgileri", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (apiAuthorized) "Doğrulanmış" else "Simülasyon Profili",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (apiAuthorized) turq else palette.caution
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TirePressureCell("Batarya", "%${telemetry.batteryPercent}")
                    TirePressureCell("EV Menzil", "${telemetry.evRangeKm} km")
                    TirePressureCell("Yakıt", "%${telemetry.fuelPercent}")
                    TirePressureCell("Toplam", "${telemetry.totalRangeKm} km")
                }
                Text(
                    text = "Donanım: ${telemetry.trim.title} • Mod: ${telemetry.driveMode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }

        // 5. LASTİK BASINCI GÖSTERGELERİ (4 Lastik TPMS — gerçek veri yoksa dürüstçe veri yok)
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lastik Basıncı (TPMS)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Veri mevcut değil", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TirePressureCell("Ön Sol", "— bar")
                    TirePressureCell("Ön Sağ", "— bar")
                    TirePressureCell("Arka Sol", "— bar")
                    TirePressureCell("Arka Sağ", "— bar")
                }
            }
        }

        // 6. YUVARLAK KONTROL BUTONLARI
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularControlButton(
                icon = if (remoteSnapshot.doorsLockedStatus == TriStateStatus.LOCKED) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                label = "Kilit",
                enabled = apiAuthorized,
                onClick = {
                    val act = if (remoteSnapshot.doorsLockedStatus == TriStateStatus.LOCKED) VehicleCommandAction.UNLOCK_VEHICLE else VehicleCommandAction.LOCK_VEHICLE
                    onDispatchCommand(VehicleCommandRequest("home_lock", act))
                }
            )
            CircularControlButton(
                icon = Icons.Rounded.AcUnit,
                label = "Klima",
                enabled = apiAuthorized,
                onClick = {
                    onDispatchCommand(VehicleCommandRequest("home_cli", VehicleCommandAction.SET_CLIMATE, enabled = true, temperatureC = 22))
                }
            )
            CircularControlButton(
                icon = Icons.Rounded.Luggage,
                label = "Bagaj",
                enabled = apiAuthorized,
                onClick = {
                    onDispatchCommand(VehicleCommandRequest("home_trunk", VehicleCommandAction.OPEN_TRUNK))
                }
            )
            CircularControlButton(
                icon = Icons.Rounded.Window,
                label = "Camlar",
                enabled = apiAuthorized,
                onClick = {
                    onDispatchCommand(VehicleCommandRequest("home_win", VehicleCommandAction.CLOSE_WINDOW))
                }
            )
            CircularControlButton(
                icon = Icons.Rounded.PowerSettingsNew,
                label = "Çalıştır",
                enabled = apiAuthorized,
                onClick = {
                    onDispatchCommand(VehicleCommandRequest("home_start", VehicleCommandAction.START_VEHICLE))
                }
            )
        }

        // 7. DURUM KARTLARI
        // Araç Bağlantı & Konum Kartı
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenRemoteScreen() }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Rounded.GpsFixed,
                    contentDescription = "Araç Konum",
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Araç & Uzaktan Kontrol", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (gpsState.location != null) "Telefon GPS aktif • BYD bulut API yetkisiz"
                        else "GPS bekleniyor • BYD bulut API yetkisiz",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Text("Detay", style = MaterialTheme.typography.labelLarge, color = turq)
            }
        }

        // Aktif Medya Kartı
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenMediaScreen() }
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon3DBadge(
                    icon = Icons.Rounded.MusicNote,
                    contentDescription = "Aktif Medya",
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(mediaState.currentChannel.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        mediaState.icyTitle?.takeIf { it.isNotBlank() } ?: mediaState.currentChannel.module.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon3DMedallion(
                    icon = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (mediaState.isPlaying) "Duraklat" else "Oynat",
                    size = 48.dp,
                    iconSize = 22.dp,
                    circular = true,
                    active = mediaState.isPlaying,
                    onClick = onPlayPause
                )
            }
        }

        // Navigasyon & Bluetooth Durum Kartı
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenMapScreen() }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon3DBadge(
                    icon = if (btDeviceName != null) Icons.Rounded.Bluetooth else Icons.Rounded.Map,
                    contentDescription = "Navigasyon ve Bluetooth",
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        destinationTitle ?: "Harita & Navigasyon",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        buildString {
                            append(if (isOnline) "Çevrimiçi" else "Çevrimdışı")
                            append(" • ${mapEngine.label}")
                            if (btDeviceName != null) append(" • $btDeviceName")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun MiniStatusTile(
    icon: ImageVector,
    label: String,
    value: String,
    cardColor: Color,
    borderColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    Surface(
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon3DBadge(
                icon = icon,
                contentDescription = label,
                size = 34.dp,
                accentColor = accentColor,
                active = true
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TirePressureCell(label: String, value: String) {
    val palette = CockpitColors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}

@Composable
private fun CircularControlButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = CockpitColors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon3DMedallion(
            icon = icon,
            contentDescription = label,
            size = 56.dp,
            iconSize = 24.dp,
            circular = true,
            active = enabled,
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.testTag("home_ctrl_${label.lowercase()}")
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
    }
}

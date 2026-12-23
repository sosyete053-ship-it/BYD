package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry
import com.example.data.model.UnifiedMediaPlaybackState
import com.example.data.model.WeatherInfo
import com.example.data.vehicle.ModelLodProfile
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.Icon3DMedallion
import com.example.ui.components.InteractiveByd3DView
import com.example.ui.theme.CockpitColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Wide-screen BYD Multimedia YOLDAŞ Launcher layout.
 * Displays the user's shared BYD Seal U DM-i studio photo + live 360° 3D rotation
 * surrounded by ALL vehicle info (energy, range, lock, climate, windows, trunk,
 * TPMS, gear/park brake, AI, media, navigation, camera, Watch 7).
 */
@Composable
fun BydMultimediaScreen(
    remoteSnapshot: VehicleRemoteSnapshot,
    telemetry: VehicleTelemetry,
    mediaState: UnifiedMediaPlaybackState,
    weather: WeatherInfo?,
    btDeviceName: String?,
    onNavigate: (String) -> Unit,
    modelManager: com.example.data.vehicle.Vehicle3DModelManager? = null,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val nowTime = SimpleDateFormat("HH:mm", Locale("tr")).format(Date())
    val nowDate = SimpleDateFormat("dd MMMM EEEE", Locale("tr")).format(Date())
    val apiAuth = remoteSnapshot.capabilities.officialApiAuthorized

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (palette.isDark) Color.Black else palette.background)
            .padding(12.dp)
    ) {
        val isWide = maxWidth >= 600.dp
        val widthDp = maxWidth.value.toInt()
        val heightDp = maxHeight.value.toInt()

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Status Bar
            Surface(
                color = if (palette.isDark) Color(0xEB0C1728) else palette.card,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("YOLDAŞ Launcher • 2025 BYD Seal U DM-i", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        Text("$nowDate • ${widthDp}x${heightDp} dp • ${if (apiAuth) "Resmî API Bağlı" else "API Yetkisiz (Simülasyon Profili)"}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        weather?.let {
                            Text("${it.city} ${it.temperatureC.toInt()}°C", style = MaterialTheme.typography.labelLarge, color = palette.turquoise, fontWeight = FontWeight.Bold)
                        }
                        if (btDeviceName != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text(btDeviceName, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                            }
                        }
                        Text(nowTime, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Column: All Energy + Vehicle Status
                    Column(
                        modifier = Modifier
                            .weight(0.28f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LauncherInfoPanel(
                            title = "Enerji & Menzil",
                            lines = listOf(
                                "Batarya: %${telemetry.batteryPercent} (${telemetry.evRangeKm} km)",
                                "Yakıt: %${telemetry.fuelPercent} • Top: ${telemetry.totalRangeKm} km",
                                "Mod: ${telemetry.driveMode.label}"
                            ),
                            badge = if (apiAuth) "Canlı" else "Simülasyon",
                            modifier = Modifier.weight(1f)
                        ) { onNavigate("vehicle") }

                        LauncherInfoPanel(
                            title = "Araç Durumu",
                            lines = listOf(
                                "Kilit: ${if (apiAuth) remoteSnapshot.doorsLockedStatus.label else "Veri yok"}",
                                "Klima: ${if (apiAuth) (remoteSnapshot.climateTempC?.let { "$it°C" } ?: remoteSnapshot.climateStatus.label) else "Veri yok"}",
                                "Camlar: ${if (apiAuth) remoteSnapshot.driverWindowStatus.label else "Veri yok"} • Bagaj: ${if (apiAuth) remoteSnapshot.trunkStatus.label else "Veri yok"}"
                            ),
                            badge = "Detay",
                            modifier = Modifier.weight(1f)
                        ) { onNavigate("remote") }

                        LauncherInfoPanel(
                            title = "Lastik Basıncı (TPMS)",
                            lines = listOf(
                                "Ön Sol: — bar • Ön Sağ: — bar",
                                "Arka Sol: — bar • Arka Sağ: — bar"
                            ),
                            badge = "API Yok",
                            modifier = Modifier.weight(0.85f)
                        ) { onNavigate("security") }
                    }

                    // Centerpiece: Live 360° Auto-Rotating 3D BYD Seal U DM-i
                    InteractiveByd3DView(
                        remoteSnapshot = remoteSnapshot,
                        onOpenRemoteControl = { onNavigate("remote") },
                        lodProfile = ModelLodProfile.MULTIMEDIA_WIDE,
                        startInPhotoMode = false,
                        autoRotateByDefault = true,
                        modelManager = modelManager,
                        sourceDevice = com.example.data.vehicle.EcosystemDeviceType.BYD_MULTIMEDIA,
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                    )

                    // Right Column: Navigation, Media, AI, Camera
                    Column(
                        modifier = Modifier
                            .weight(0.28f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LauncherCard("Navigasyon", "Canlı rota & Google Maps", Icons.Rounded.Map, Modifier.weight(1f)) { onNavigate("map") }
                        LauncherCard(mediaState.currentChannel.title, mediaState.icyTitle ?: "Drive Media", Icons.Rounded.MusicNote, Modifier.weight(1f)) { onNavigate("media") }
                        LauncherCard("BYD AI Asistan", "Günlük & Otomobil Uzmanı", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) { onNavigate("assistant") }
                        LauncherCard("Kamera Modülü", "OEM 360° Durumu", Icons.Rounded.Videocam, Modifier.weight(0.85f)) { onNavigate("security") }
                    }
                }
            } else {
                // Compact portrait fallback still showing BOTH hero image/3D + ALL vehicle info
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InteractiveByd3DView(
                        remoteSnapshot = remoteSnapshot,
                        onOpenRemoteControl = { onNavigate("remote") },
                        lodProfile = ModelLodProfile.MULTIMEDIA_WIDE,
                        startInPhotoMode = false,
                        autoRotateByDefault = true,
                        modelManager = modelManager,
                        sourceDevice = com.example.data.vehicle.EcosystemDeviceType.BYD_MULTIMEDIA,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    )
                    LauncherInfoPanel(
                        title = "Enerji, Menzil & Sürüş",
                        lines = listOf(
                            "Batarya: %${telemetry.batteryPercent} (${telemetry.evRangeKm} km) • Yakıt: %${telemetry.fuelPercent}",
                            "Toplam Menzil: ${telemetry.totalRangeKm} km • Mod: ${telemetry.driveMode.label}",
                            "Donanım: ${telemetry.trim.title}"
                        ),
                        badge = if (apiAuth) "Canlı" else "Simülasyon",
                        modifier = Modifier.fillMaxWidth()
                    ) { onNavigate("vehicle") }
                    LauncherInfoPanel(
                        title = "Kilit, Klima, Cam, Bagaj & TPMS",
                        lines = listOf(
                            "Kilit: ${if (apiAuth) remoteSnapshot.doorsLockedStatus.label else "Veri yok"} • Klima: ${if (apiAuth) (remoteSnapshot.climateTempC?.let { "$it°C" } ?: remoteSnapshot.climateStatus.label) else "Veri yok"}",
                            "Camlar: ${if (apiAuth) remoteSnapshot.driverWindowStatus.label else "Veri yok"} • Bagaj: ${if (apiAuth) remoteSnapshot.trunkStatus.label else "Veri yok"}",
                            "TPMS: Ön — / — bar • Arka — / — bar"
                        ),
                        badge = if (apiAuth) "Doğrulandı" else "API Yok",
                        modifier = Modifier.fillMaxWidth()
                    ) { onNavigate("remote") }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LauncherCard("Navigasyon", "Harita & rota", Icons.Rounded.Map, Modifier.weight(1f)) { onNavigate("map") }
                        LauncherCard("AI Asistan", "Sesli uzman", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) { onNavigate("assistant") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LauncherCard("Medya", mediaState.currentChannel.title, Icons.Rounded.MusicNote, Modifier.weight(1f)) { onNavigate("media") }
                        LauncherCard("Kamera", "OEM 360°", Icons.Rounded.Videocam, Modifier.weight(1f)) { onNavigate("security") }
                    }
                }
            }

            // Dual Platform Architecture Strip
            Surface(
                color = if (palette.isDark) Color(0xCC0A182B) else palette.cardElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.turquoise.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "BYD Native Cockpit (Tam Modül) • Android Auto: Ayrı Car App / Yalnızca Ses & Rota",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.turquoise,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Ortak Repo",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            // Bottom Quick App Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickLauncherTile("YouTube", Icons.Rounded.SmartDisplay, Modifier.weight(1f)) { onNavigate("media") }
                QuickLauncherTile("Canlı TV", Icons.Rounded.LiveTv, Modifier.weight(1f)) { onNavigate("media") }
                QuickLauncherTile("Özel IPTV", Icons.Rounded.Settings, Modifier.weight(1f)) { onNavigate("private_iptv") }
                QuickLauncherTile("Radyo", Icons.Rounded.Radio, Modifier.weight(1f)) { onNavigate("media") }
                QuickLauncherTile("Watch 7", Icons.Rounded.Watch, Modifier.weight(1f)) { onNavigate("watch") }
                QuickLauncherTile("Ayarlar", Icons.Rounded.Settings, Modifier.weight(1f)) { onNavigate("settings") }
            }
        }
    }
}

@Composable
private fun LauncherInfoPanel(
    title: String,
    lines: List<String>,
    badge: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = CockpitColors
    Surface(
        color = if (palette.isDark) Color(0xEB0C1728) else palette.card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(badge, style = MaterialTheme.typography.labelSmall, color = palette.turquoise, fontWeight = FontWeight.SemiBold)
            }
            lines.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LauncherCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = CockpitColors
    Surface(
        color = if (palette.isDark) Color(0xEB0C1728) else palette.card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon3DBadge(icon = icon, contentDescription = title, size = 38.dp)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuickLauncherTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = CockpitColors
    Surface(
        color = palette.cardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border),
        shadowElevation = 5.dp,
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon3DMedallion(icon = icon, contentDescription = label, size = 36.dp, iconSize = 18.dp, active = true)
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
        }
    }
}

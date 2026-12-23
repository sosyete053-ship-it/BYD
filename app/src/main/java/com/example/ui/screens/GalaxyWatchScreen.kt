package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.VehicleCommandAction
import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry
import com.example.data.vehicle.ModelLodProfile
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.Icon3DMedallion
import com.example.ui.components.InteractiveByd3DView
import com.example.ui.theme.CockpitColors
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Samsung Galaxy Watch 7 — Wear OS Companion Screen.
 * Shows the user's exact shared BYD Seal U DM-i photo right inside the circular AMOLED bezel,
 * lets the driver toggle into interactive 360° 3D rotation, displays ALL key vehicle info,
 * and exposes 48.dp quick controls routed strictly through VehicleCommandManager.
 */
@Composable
fun GalaxyWatchScreen(
    remoteSnapshot: VehicleRemoteSnapshot,
    telemetry: VehicleTelemetry,
    lastUpdatedLabel: String,
    onDispatchCommand: (VehicleCommandRequest) -> Unit,
    onTriggerVoice: () -> Unit,
    modelManager: com.example.data.vehicle.Vehicle3DModelManager? = null,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val shared3D by (modelManager?.sharedState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(com.example.data.vehicle.SharedVehicle3DState()) })
    var localInteractive3D by remember { mutableStateOf(true) }
    val interactive3D = if (modelManager != null) !shared3D.showPhotoMode else localInteractive3D
    var targetTempC by remember { mutableIntStateOf(22) }
    val auth = remoteSnapshot.capabilities.officialApiAuthorized

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (palette.isDark) Color.Black else palette.background)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Samsung Galaxy Watch 7 • Wear OS", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
        Text(
            "Bağımsız Wear OS Data Layer eşleşmesi gerekir • Son senkron: $lastUpdatedLabel",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        // Circular Watch Bezel displaying Live 360° Holographic 3D BYD Seal U DM-i
        Surface(
            color = Color(0xFF040912),
            shape = CircleShape,
            border = BorderStroke(4.dp, Color(0xFF00C2FF)),
            shadowElevation = 16.dp,
            modifier = Modifier.size(322.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Mini Battery / Range / Connection Status
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("EV: ${telemetry.evRangeKm} km", style = MaterialTheme.typography.labelSmall, color = palette.turquoise, fontWeight = FontWeight.Bold)
                    Text("Top: ${telemetry.totalRangeKm} km", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    Text(if (auth) "Canlı" else "Sim", style = MaterialTheme.typography.labelSmall, color = if (auth) palette.success else palette.caution)
                }

                // Live 360° Auto-Rotating 3D BYD Seal U DM-i inside Watch Face
                InteractiveByd3DView(
                    remoteSnapshot = remoteSnapshot,
                    onOpenRemoteControl = {},
                    lodProfile = ModelLodProfile.WATCH_ECO_STATIC,
                    showHotspots = false,
                    showPresetBar = false,
                    startInPhotoMode = !interactive3D,
                    autoRotateByDefault = interactive3D,
                    modelManager = modelManager,
                    sourceDevice = com.example.data.vehicle.EcosystemDeviceType.GALAXY_WATCH_7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                )

                // Status Readout inside bezel
                Text(
                    text = "Batarya %${telemetry.batteryPercent} • Yakıt %${telemetry.fuelPercent} • Klima: ${if (auth) (remoteSnapshot.climateTempC?.let { "$it°C" } ?: "—") else "API Yok"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )

                // Round 48.dp Quick Controls (3D Holographic Icons)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    WatchRoundBtn(Icons.Rounded.Lock, "Kilitle") {
                        onDispatchCommand(VehicleCommandRequest("w_lock", VehicleCommandAction.LOCK_VEHICLE))
                    }
                    WatchRoundBtn(Icons.Rounded.LockOpen, "Aç") {
                        onDispatchCommand(VehicleCommandRequest("w_unlock", VehicleCommandAction.UNLOCK_VEHICLE))
                    }
                    WatchRoundBtn(Icons.Rounded.AcUnit, "Klima") {
                        onDispatchCommand(VehicleCommandRequest("w_cli_$targetTempC", VehicleCommandAction.SET_CLIMATE, enabled = true, temperatureC = targetTempC))
                    }
                    WatchRoundBtn(Icons.Rounded.Mic, "AI") { onTriggerVoice() }
                }
            }
        }

        // Complete Watch Vehicle Info Card
        Surface(
            color = if (palette.isDark) Color(0xEB0C1728) else palette.card,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Saat Üzerindeki Tüm Araç Bilgileri", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                WatchInfoRow("Batarya / EV Menzil", "%${telemetry.batteryPercent} • ${telemetry.evRangeKm} km (${if (auth) "Canlı" else "Simülasyon"})")
                WatchInfoRow("Yakıt / Toplam Menzil", "%${telemetry.fuelPercent} • ${telemetry.totalRangeKm} km")
                WatchInfoRow("Kilit Durumu", if (auth) remoteSnapshot.doorsLockedStatus.label else "Veri yok (API gerekli)")
                WatchInfoRow("Klima Durumu", if (auth) (remoteSnapshot.climateTempC?.let { "$it°C • ${remoteSnapshot.climateStatus.label}" } ?: remoteSnapshot.climateStatus.label) else "Veri yok")
                WatchInfoRow("Camlar / Bagaj", if (auth) "${remoteSnapshot.driverWindowStatus.label} / ${remoteSnapshot.trunkStatus.label}" else "Veri yok / Veri yok")
                WatchInfoRow("Vites / Park Freni", if (auth) "${remoteSnapshot.gearPosition} • ${if (remoteSnapshot.parkBrakeEngaged == true) "Çekili" else "—"}" else "Bilinmiyor")
                WatchInfoRow("Lastik Basıncı (TPMS)", "Ön — / — bar • Arka — / — bar")
            }
        }

        // Photo vs 3D 360° Toggle + Secondary Controls
        Surface(
            color = if (palette.isDark) Color(0xEB0C1728) else palette.card,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = palette.turquoise)
                        Column {
                            Text("Saatte 360° 3D Dönüş Modu", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                if (interactive3D) "Eşitli 3D • ${shared3D.lastUpdatedBy.label}"
                                else "Eşitli fotoğraf modu (Telefon / Kokpit / Saat)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = interactive3D,
                        onCheckedChange = { enabled ->
                            if (modelManager != null) {
                                modelManager.setPhotoMode(!enabled, com.example.data.vehicle.EcosystemDeviceType.GALAXY_WATCH_7)
                            } else {
                                localInteractive3D = enabled
                            }
                        },
                        modifier = Modifier.testTag("watch_3d_toggle")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Klima Sıcaklığı: ${targetTempC}°C", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WatchPillBtn("-") { targetTempC = (targetTempC - 1).coerceIn(16, 30) }
                        WatchPillBtn("+") { targetTempC = (targetTempC + 1).coerceIn(16, 30) }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WatchActionTile("Bagaj", Icons.Rounded.Luggage, Modifier.weight(1f)) {
                        onDispatchCommand(VehicleCommandRequest("w_trunk", VehicleCommandAction.OPEN_TRUNK))
                    }
                    WatchActionTile("Camlar", Icons.Rounded.Window, Modifier.weight(1f)) {
                        onDispatchCommand(VehicleCommandRequest("w_win", VehicleCommandAction.CLOSE_WINDOW))
                    }
                    WatchActionTile("Durum", Icons.Rounded.Refresh, Modifier.weight(1f)) {
                        onDispatchCommand(VehicleCommandRequest("w_status", VehicleCommandAction.CHECK_VEHICLE_STATUS))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun WatchInfoRow(label: String, value: String) {
    val palette = CockpitColors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun WatchRoundBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Icon3DMedallion(
        icon = icon,
        contentDescription = label,
        size = 48.dp,
        iconSize = 21.dp,
        circular = true,
        active = true,
        onClick = onClick
    )
}

@Composable
private fun WatchPillBtn(text: String, onClick: () -> Unit) {
    val palette = CockpitColors
    Surface(
        color = palette.cardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF00A8E8)),
        shadowElevation = 5.dp,
        modifier = Modifier
            .size(width = 48.dp, height = 48.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = palette.turquoise, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WatchActionTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = CockpitColors
    Surface(
        color = palette.cardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.border),
        shadowElevation = 5.dp,
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon3DBadge(icon = icon, contentDescription = label, size = 30.dp)
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
        }
    }
}

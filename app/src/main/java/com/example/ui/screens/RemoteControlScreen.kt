package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SensorWindow
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.VehicleCommandLogEntity
import com.example.data.model.PendingVehicleCommandConfirmation
import com.example.data.model.VehicleCommandAction
import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry
import com.example.data.model.WindowTarget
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
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce
import com.example.ui.theme.TelemetryCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemoteControlScreen(
    snapshot: VehicleRemoteSnapshot,
    telemetry: VehicleTelemetry,
    authRequirements: List<String>,
    officialAlternatives: List<String>,
    commandLogs: List<VehicleCommandLogEntity>,
    pendingConfirmation: PendingVehicleCommandConfirmation?,
    onDispatchCommand: (VehicleCommandRequest) -> Unit,
    onConfirmPending: () -> Unit,
    onDismissPending: () -> Unit,
    onTriggerVoice: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var targetTempC by remember { mutableIntStateOf(22) }
    val caps = snapshot.capabilities

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Vehicle Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CockpitNavy)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_byd_seal_u),
                    contentDescription = snapshot.vehicleLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.9f)))
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.vehicleLabel, style = MaterialTheme.typography.titleLarge, color = PureIce)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (caps.officialApiAuthorized) Icons.Rounded.DirectionsCar else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (caps.officialApiAuthorized) EmeraldGo else AmberCaution,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                snapshot.connectionState.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (caps.officialApiAuthorized) EmeraldGo else AmberCaution
                            )
                        }
                    }
                    Surface(
                        color = ElectricBlue,
                        shape = CircleShape,
                        modifier = Modifier
                            .clickable { onTriggerVoice() }
                            .testTag("remote_voice_mic_btn")
                    ) {
                        Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Sesli araç komutu", tint = ObsidianBlack)
                        }
                    }
                }
            }
        }

        // Confirmation Banner when a risky command requires approval
        if (pendingConfirmation != null) {
            item {
                Surface(
                    color = ElevatedNavy,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, AmberCaution),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(pendingConfirmation.title, style = MaterialTheme.typography.titleMedium, color = PureIce)
                        Text(pendingConfirmation.safetySummary, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onConfirmPending,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberCaution, contentColor = ObsidianBlack),
                                modifier = Modifier.testTag("remote_confirm_btn")
                            ) {
                                Text("Onayla", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onDismissPending) {
                                Text("İptal", color = PureIce)
                            }
                        }
                    }
                }
            }
        }

        // Honest Official API Missing Notice
        if (!caps.officialApiAuthorized) {
            item {
                Surface(
                    color = AmberSoft,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AmberCaution.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = AmberCaution, modifier = Modifier.size(20.dp))
                            Text("Resmî BYD Bulut API Yetkisi Gerekli", style = MaterialTheme.typography.titleMedium, color = AmberCaution)
                        }
                        Text(
                            "Özel/yetkisiz BYD protokolleri izinsiz çözümlenmez ve sahte onay üretilmez. Desteklenmeyen uzaktan butonlar devre dışıdır; 'Durum Kontrol Et' veya sesli komutla güvenlik kapısı (VehicleCommandManager) yanıtını doğrulayabilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureIce
                        )
                    }
                }
            }
        }

        // Vehicle Status Grid
        item {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Araç Durum Özeti", style = MaterialTheme.typography.titleLarge, color = PureIce)
                        Surface(color = AmberSoft, shape = RoundedCornerShape(6.dp)) {
                            Text("Enerji: SİMÜLASYON", style = MaterialTheme.typography.labelSmall, color = AmberCaution, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatTile("Batarya", "%${telemetry.batteryPercent} • ${telemetry.evRangeKm} km", Icons.Rounded.BatteryChargingFull, TelemetryCyan, Modifier.weight(1f))
                        MiniStatTile("Yakıt", "%${telemetry.fuelPercent} • ${telemetry.totalRangeKm} km top", Icons.Rounded.LocalGasStation, AmberCaution, Modifier.weight(1f))
                    }
                    StatusLine("Araç Konumu (Resmî API)", snapshot.officialLocation?.let { "%.4f, %.4f".format(it.latitude, it.longitude) } ?: "Bilinmiyor (API Bağlı Değil)")
                    StatusLine("Klima & Sıcaklık", "${snapshot.climateStatus.label}${snapshot.climateTempC?.let { " • ${it}°C" } ?: ""}")
                    StatusLine("Kapı Kilidi", snapshot.doorsLockedStatus.label)
                    StatusLine("Bagaj", snapshot.trunkStatus.label)
                    StatusLine("Araç Çalışma / Hazır", snapshot.vehicleReadyStatus.label)
                    StatusLine("Camlar (Sürücü / Yolcu)", "${snapshot.driverWindowStatus.label} / ${snapshot.passengerWindowStatus.label}")
                    StatusLine("Camlar (Sol Arka / Sağ Arka)", "${snapshot.rearLeftWindowStatus.label} / ${snapshot.rearRightWindowStatus.label}")
                    StatusLine("Vites / Park Freni", "${snapshot.gearPosition} / ${when (snapshot.parkBrakeEngaged) { true -> "Çekili"; false -> "Açık"; null -> "Bilinmiyor" }}")
                    OutlinedButton(
                        onClick = {
                            onDispatchCommand(
                                VehicleCommandRequest(
                                    idempotencyKey = "status_${System.currentTimeMillis()}",
                                    action = VehicleCommandAction.CHECK_VEHICLE_STATUS
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("remote_check_status_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Durum Kontrol Et (Doğrula)")
                    }
                }
            }
        }

        // Climate Control Module
        item {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        com.example.ui.components.Holo3DIcon(
                            type = com.example.ui.components.HoloIconType.CLIMATE,
                            contentDescription = null,
                            size = 36.dp,
                            active = true
                        )
                        Text("Uzaktan Klima • Holografik Kontrol", style = MaterialTheme.typography.titleLarge, color = PureIce)
                    }
                    com.example.ui.components.HoloClimateRing(
                        tempC = targetTempC,
                        authorized = caps.officialApiAuthorized,
                        onDecrease = { targetTempC = (targetTempC - 1).coerceAtLeast(16) },
                        onIncrease = { targetTempC = (targetTempC + 1).coerceAtMost(30) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemoteActionButton(
                            label = "Klima Aç",
                            icon = Icons.Rounded.AcUnit,
                            enabled = caps.climateControl,
                            modifier = Modifier.weight(1f).testTag("remote_climate_on_btn")
                        ) {
                            onDispatchCommand(
                                VehicleCommandRequest("cli_on_$targetTempC", VehicleCommandAction.SET_CLIMATE, enabled = true, temperatureC = targetTempC)
                            )
                        }
                        RemoteActionButton(
                            label = "15 dk",
                            icon = Icons.Rounded.AcUnit,
                            enabled = caps.climateControl,
                            modifier = Modifier.weight(0.7f)
                        ) {
                            onDispatchCommand(
                                VehicleCommandRequest("cli_15_$targetTempC", VehicleCommandAction.SET_CLIMATE, enabled = true, temperatureC = targetTempC, durationMinutes = 15)
                            )
                        }
                        RemoteActionButton(
                            label = "Kapat",
                            icon = Icons.Rounded.PowerSettingsNew,
                            enabled = caps.climateControl,
                            modifier = Modifier.weight(0.8f)
                        ) {
                            onDispatchCommand(
                                VehicleCommandRequest("cli_off", VehicleCommandAction.SET_CLIMATE, enabled = false)
                            )
                        }
                    }
                }
            }
        }

        // Doors, Start/Stop, Trunk & Windows Controls
        item {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kilit, Çalıştırma, Bagaj ve Camlar", style = MaterialTheme.typography.titleLarge, color = PureIce)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemoteActionButton("Kilitle", Icons.Rounded.Lock, caps.doorLockControl, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("lock", VehicleCommandAction.LOCK_VEHICLE))
                        }
                        RemoteActionButton("Kilidi Aç", Icons.Rounded.LockOpen, caps.doorLockControl, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("unlock", VehicleCommandAction.UNLOCK_VEHICLE))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemoteActionButton("Aracı Çalıştır", Icons.Rounded.PowerSettingsNew, caps.remoteReadyStartStop, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("start", VehicleCommandAction.START_VEHICLE))
                        }
                        RemoteActionButton("Aracı Durdur", Icons.Rounded.PowerSettingsNew, caps.remoteReadyStartStop, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("stop", VehicleCommandAction.STOP_VEHICLE))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemoteActionButton("Bagaj Aç", Icons.Rounded.Luggage, caps.trunkControl, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("trunk_open", VehicleCommandAction.OPEN_TRUNK))
                        }
                        RemoteActionButton("Bagaj Kapat", Icons.Rounded.Luggage, caps.trunkControl, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("trunk_close", VehicleCommandAction.CLOSE_TRUNK))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemoteActionButton("Camları Aç", Icons.Rounded.SensorWindow, caps.windowControl, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("win_open", VehicleCommandAction.OPEN_WINDOW, windowTarget = WindowTarget.ALL))
                        }
                        RemoteActionButton("Camları Kapat", Icons.Rounded.SensorWindow, caps.windowControl, Modifier.weight(1f)) {
                            onDispatchCommand(VehicleCommandRequest("win_close", VehicleCommandAction.CLOSE_WINDOW, windowTarget = WindowTarget.ALL))
                        }
                    }
                    Text(
                        "Güvenlik: Sadece resmî BYD API ile doğrulanan ve desteklenen kontroller aktif edilir; kilit açma, çalıştırma ve bagaj işlemleri onay gerektirir.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolSlate
                    )
                }
            }
        }

        // Required Official BYD Authorizations & Alternatives
        item {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BYD Yetkilendirme Gereksinimleri", style = MaterialTheme.typography.titleMedium, color = PureIce)
                    authRequirements.forEach { req ->
                        Text("• $req", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Resmî Alternatif Yollar", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    officialAlternatives.forEach { alt ->
                        Text("• $alt", style = MaterialTheme.typography.bodyMedium, color = PureIce)
                    }
                }
            }
        }

        // Audit Log Section
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Güvenli İşlem Kayıtları (${commandLogs.size})", style = MaterialTheme.typography.titleMedium, color = PureIce)
                if (commandLogs.isNotEmpty()) {
                    OutlinedButton(onClick = onClearLogs) {
                        Text("Temizle", color = CrimsonAlert)
                    }
                }
            }
        }
        if (commandLogs.isEmpty()) {
            item {
                Text("Henüz uzaktan araç komutu kaydı yok.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
            }
        } else {
            items(commandLogs, key = { it.id }) { log ->
                val badgeColor = when (log.status) {
                    "CONFIRMED" -> EmeraldGo
                    "SAFETY_REJECTED", "FAILED", "OFFLINE" -> CrimsonAlert
                    else -> AmberCaution
                }
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                Surface(
                    color = CockpitNavy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.actionName} • $timeStr", style = MaterialTheme.typography.titleSmall, color = PureIce)
                            Text(log.status, style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                        }
                        Text(log.payloadJson, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        Text(log.detailMessage, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(title: String, value: String, icon: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = ElevatedNavy, shape = RoundedCornerShape(14.dp)) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = CoolSlate)
                Text(value, style = MaterialTheme.typography.labelLarge, color = PureIce)
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = PureIce, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RemoteActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricBlueSoft,
            contentColor = ElectricBlue,
            disabledContainerColor = ElevatedNavy.copy(alpha = 0.6f),
            disabledContentColor = CoolSlate
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(50.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.vehicle.CameraAccessStatus
import com.example.data.vehicle.DeviceSyncEndpoint
import com.example.ui.components.Icon3DBadge
import com.example.ui.theme.CockpitColors

/**
 * Tab 4 (Güvenlik): Door/window/trunk/lock safety overview, honest OEM BYD Camera System
 * module (never substitutes phone camera!), and multi-device sync security status.
 */
@Composable
fun SecurityCameraScreen(
    remoteSnapshot: VehicleRemoteSnapshot,
    cameraStatuses: List<CameraAccessStatus>,
    cameraRequirements: List<String>,
    syncEndpoints: List<DeviceSyncEndpoint>,
    lastUpdatedLabel: String,
    onManualSync: () -> Unit,
    onOpenPhoneBt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val auth = remoteSnapshot.capabilities.officialApiAuthorized

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon3DBadge(icon = Icons.Rounded.Security, contentDescription = null, size = 40.dp, accentColor = palette.turquoise)
            Text("Güvenlik & Kamera Sistemi", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        // Vehicle Perimeter Security Status
        Surface(
            color = palette.card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (auth) palette.success else palette.border),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.Lock, contentDescription = null, size = 34.dp, accentColor = palette.turquoise)
                    Text("Çevre Güvenliği", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                StatusLine("Kapı Kilidi", remoteSnapshot.doorsLockedStatus.label)
                StatusLine("Sürücü / Yolcu Camı", "${remoteSnapshot.driverWindowStatus.label} / ${remoteSnapshot.passengerWindowStatus.label}")
                StatusLine("Bagaj", remoteSnapshot.trunkStatus.label)
                StatusLine("Son Doğrulanmış Güncelleme", lastUpdatedLabel)
            }
        }

        // Honest OEM Camera Module (NO fake phone camera substitution!)
        Surface(
            color = palette.card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.caution.copy(alpha = 0.65f)),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.VideocamOff, contentDescription = null, size = 34.dp, accentColor = palette.caution)
                    Text("BYD Orijinal Kamera Sistemi", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                cameraStatuses.forEach { cam ->
                    Surface(
                        color = palette.cardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cam.feed.label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(cam.feed.angleDesc, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Text(if (cam.isAvailable) "Canlı" else "Yetki Yok", style = MaterialTheme.typography.labelSmall, color = if (cam.isAvailable) palette.success else palette.caution, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                cameraRequirements.forEach { req ->
                    Text("• $req", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }

        // Multi-device Sync Security Status
        Surface(
            color = palette.card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.Security, contentDescription = null, size = 34.dp, accentColor = palette.accent)
                    Text("Cihazlar Arası Senkronizasyon", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                syncEndpoints.forEach { ep ->
                    StatusLine(ep.device.label, "${if (ep.isConnected) "Bağlı" else "Bağlı değil"} • ${ep.lastSyncLabel}")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onManualSync,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.turquoise, contentColor = palette.background)
                    ) {
                        Text("Durumu Eşitle", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onOpenPhoneBt,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.cardElevated, contentColor = palette.textPrimary)
                    ) {
                        Text("Telefon & BT")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    val palette = CockpitColors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, fontWeight = FontWeight.Medium)
    }
}

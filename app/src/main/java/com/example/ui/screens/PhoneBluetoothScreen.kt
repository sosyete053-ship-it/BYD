package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioOutputRoute
import com.example.data.model.BtDeviceItem
import com.example.data.model.CallStatusLabel
import com.example.data.model.CockpitNotification
import com.example.data.model.ContactItem
import com.example.data.model.PermissionSnapshot
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce

@Composable
fun PhoneBluetoothScreen(
    permissions: PermissionSnapshot,
    pairedDevices: List<BtDeviceItem>,
    audioRoute: AudioOutputRoute,
    callStatus: CallStatusLabel,
    contacts: List<ContactItem>,
    notifications: List<CockpitNotification>,
    onRefreshDevices: () -> Unit,
    onSelectAudioRoute: (AudioOutputRoute) -> Unit,
    onSearchContacts: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onSpeakNotification: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var contactQuery by remember { mutableStateOf("") }
    var dialInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bluetooth & Audio Output Section
        item {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            com.example.ui.components.Holo3DIcon(
                                type = com.example.ui.components.HoloIconType.BLUETOOTH,
                                contentDescription = "Bluetooth",
                                size = 36.dp,
                                active = true
                            )
                            Text("Bluetooth & Ses Çıkışı", style = MaterialTheme.typography.titleLarge, color = PureIce)
                        }
                        IconButton(onClick = onRefreshDevices, modifier = Modifier.testTag("bt_refresh_btn")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = ElectricBlue)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioOutputRoute.entries.forEach { route ->
                            FilterChip(
                                selected = audioRoute == route,
                                onClick = { onSelectAudioRoute(route) },
                                label = { Text(route.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlueSoft,
                                    selectedLabelColor = ElectricBlue
                                )
                            )
                        }
                    }

                    if (!permissions.bluetoothConnect) {
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberCaution, contentColor = ObsidianBlack),
                            modifier = Modifier.testTag("request_bt_perm_btn")
                        ) {
                            Text("Bluetooth İzni Ver (API 31+)")
                        }
                    } else if (pairedDevices.isEmpty()) {
                        Text("Eşleştirilmiş Bluetooth cihazı bulunamadı.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    } else {
                        pairedDevices.forEach { dev ->
                            Surface(
                                color = ElevatedNavy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, style = MaterialTheme.typography.titleSmall, color = PureIce)
                                        Text(
                                            text = if (dev.isVehicleCandidate) "Araç Bluetooth Adayı • ${dev.address}" else dev.address,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CoolSlate
                                        )
                                    }
                                    Text(
                                        text = if (dev.isConnected) "Bağlı" else "Eşleşmiş",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (dev.isConnected) EmeraldGo else CoolSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phone & Contacts Section
        item {
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            com.example.ui.components.Holo3DIcon(
                                type = com.example.ui.components.HoloIconType.PHONE,
                                contentDescription = "Telefon",
                                size = 36.dp,
                                active = true,
                                accentColor = EmeraldGo
                            )
                            Text("Telefon & Çağrı", style = MaterialTheme.typography.titleLarge, color = PureIce)
                        }
                        Text(callStatus.label, style = MaterialTheme.typography.labelLarge, color = if (callStatus == CallStatusLabel.RINGING) AmberCaution else CoolSlate)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = dialInput,
                            onValueChange = { dialInput = it },
                            placeholder = { Text("Numara girin...", color = CoolSlate) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricBlue,
                                unfocusedBorderColor = HairlineSlate,
                                focusedTextColor = PureIce,
                                unfocusedTextColor = PureIce
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onDialNumber(dialInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = ObsidianBlack),
                            modifier = Modifier.testTag("phone_dial_btn")
                        ) {
                            Text("Ara", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "Güvenli arama: Varsayılan telefon ekranı (ACTION_DIAL) açılır; acil aramalara müdahale edilmez.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolSlate
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Contacts, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                        Text("Rehber Arama", style = MaterialTheme.typography.titleMedium, color = PureIce)
                    }
                    if (!permissions.readContacts) {
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueSoft, contentColor = ElectricBlue)
                        ) {
                            Text("Rehber ve Telefon İzni Ver")
                        }
                    } else {
                        OutlinedTextField(
                            value = contactQuery,
                            onValueChange = {
                                contactQuery = it
                                onSearchContacts(it)
                            },
                            placeholder = { Text("Kişi ara (ör. Annem)...", color = CoolSlate) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricBlue) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricBlue,
                                unfocusedBorderColor = HairlineSlate,
                                focusedTextColor = PureIce,
                                unfocusedTextColor = PureIce
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        contacts.take(6).forEach { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDialNumber(c.phoneNumber) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(c.name, style = MaterialTheme.typography.titleSmall, color = PureIce)
                                    Text(c.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                                }
                                Icon(Icons.Rounded.Call, contentDescription = "Ara", tint = EmeraldGo)
                            }
                        }
                    }
                }
            }
        }

        // Compliant Notifications Section
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = ElectricBlue)
                Text("Desteklenen Bildirimler (Sesli Okuma)", style = MaterialTheme.typography.titleLarge, color = PureIce)
            }
        }
        items(notifications, key = { it.id }) { notif ->
            Surface(
                color = CockpitNavy,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(notif.title, style = MaterialTheme.typography.titleSmall, color = PureIce)
                        Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = CoolSlate, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.size(4.dp))
                        Text("${notif.source} • ${notif.timestampLabel}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    }
                    IconButton(onClick = { onSpeakNotification("${notif.title}. ${notif.message}") }) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Sesli oku", tint = ElectricBlue)
                    }
                }
            }
        }
    }
}

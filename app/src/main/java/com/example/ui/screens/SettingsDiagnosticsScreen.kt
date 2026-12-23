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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.model.GoogleMapsDiagnostic
import com.example.data.model.PermissionSnapshot
import com.example.data.vehicle.VinDecoder
import com.example.ui.components.Icon3DBadge
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce

@Composable
fun SettingsDiagnosticsScreen(
    permissions: PermissionSnapshot,
    mapsDiagnostic: GoogleMapsDiagnostic,
    youTubeApiConfigured: Boolean,
    youTubeConfigSummary: String,
    asset3DInfo: com.example.data.vehicle.Vehicle3DAssetInfo,
    themeMode: com.example.ui.theme.ThemeModePreference,
    solarSummary: String,
    updateStatusText: String,
    historyConsentEnabled: Boolean,
    vehicleVin: String,
    isOnline: Boolean,
    onSelectThemeMode: (com.example.ui.theme.ThemeModePreference) -> Unit,
    onCheckForUpdate: () -> Unit,
    onOpenPlayStoreUpdate: () -> Unit,
    onSaveVehicleVin: (String) -> Unit,
    onHistoryConsentChange: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onRequestAllPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var vinDraft by remember(vehicleVin) { mutableStateOf(vehicleVin) }
    val decodedVin = remember(vinDraft) {
        if (vinDraft.isBlank()) null else VinDecoder.decode(vinDraft)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon3DBadge(icon = Icons.Rounded.Settings, contentDescription = null, size = 40.dp, accentColor = ElectricBlue)
            Text("BYD Connect • Ayarlar & Güncelleme", style = MaterialTheme.typography.headlineMedium, color = PureIce)
        }

        // In-App Update Card (Google Play Official Flow — Zero DCL / Sideloading)
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, ElectricBlue.copy(alpha = 0.75f)),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.SystemUpdate, contentDescription = null, size = 34.dp, accentColor = ElectricBlue)
                    Text("Uygulama Güncelleme Merkezi", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text(updateStatusText, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCheckForUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = PureIce),
                        modifier = Modifier.testTag("settings_check_update_btn")
                    ) {
                        Text("Güncellemeyi Kontrol Et", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenPlayStoreUpdate,
                        modifier = Modifier.testTag("settings_open_play_update_btn")
                    ) {
                        Text("Google Play", color = PureIce)
                    }
                }
            }
        }

        // Automatic Day / Night Theme (Sunrise & Sunset)
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.BrightnessMedium, contentDescription = null, size = 34.dp, accentColor = AmberCaution)
                    Text("Otomatik Gündüz / Gece Teması", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text(solarSummary, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.theme.ThemeModePreference.entries.forEach { mode ->
                        val active = themeMode == mode
                        Button(
                            onClick = { onSelectThemeMode(mode) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) ElectricBlue else HairlineSlate,
                                contentColor = if (active) ObsidianBlack else PureIce
                            )
                        ) {
                            Text(mode.label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        // Shared 3D Vehicle Model Asset Status
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (asset3DInfo.hasLicensedGlbAsset) EmeraldGo else ElectricBlue),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.DirectionsCar, contentDescription = null, size = 34.dp, accentColor = if (asset3DInfo.hasLicensedGlbAsset) EmeraldGo else ElectricBlue)
                    Text("3D Araç Modeli Durumu", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text(asset3DInfo.activeRendererLabel, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                Text(asset3DInfo.licenseNote, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
                Text("GLB Konumu: ${asset3DInfo.expectedGlbPath}", style = MaterialTheme.typography.labelSmall, color = CoolSlate)
            }
        }

        // Local Vehicle Profile & ISO 3779 VIN Validator (device-only, never sent to servers)
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                1.dp,
                when {
                    decodedVin == null -> HairlineSlate
                    decodedVin.isFullyValid && decodedVin.isBydWmi -> EmeraldGo
                    else -> AmberCaution
                }
            ),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        size = 34.dp,
                        accentColor = if (decodedVin?.isFullyValid == true && decodedVin.isBydWmi) EmeraldGo else ElectricBlue
                    )
                    Text("Araç Profili & Şasi No (VIN)", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text(
                    "Şasi numarası gizlilik nedeniyle yalnızca bu cihazda saklanır; BYD sunucularına gönderilmez. Canlı araç verisi için resmî BYD API yetkilendirmesi gerekir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSlate
                )
                OutlinedTextField(
                    value = vinDraft,
                    onValueChange = { raw ->
                        vinDraft = VinDecoder.normalize(raw).take(17)
                    },
                    label = { Text("17 Haneli Şasi No (VIN)") },
                    placeholder = { Text("Örn. LGX...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = HairlineSlate,
                        focusedTextColor = PureIce,
                        unfocusedTextColor = PureIce
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_vin_input")
                )
                if (decodedVin != null) {
                    Text(
                        decodedVin.summaryMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (decodedVin.isFullyValid) EmeraldGo else AmberCaution,
                        fontWeight = FontWeight.Medium
                    )
                    if (decodedVin.isValidLength && decodedVin.hasValidCharacters) {
                        PermRowText("Üretici (WMI)", decodedVin.manufacturerLabel)
                        PermRowText("Model Yılı", decodedVin.modelYearLabel)
                        PermRowText("Gövde / Tip (VDS)", decodedVin.vds)
                        PermRowText("Fabrika Kodu", decodedVin.plantCode)
                        PermRowText("Seri No", decodedVin.serialNumber)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveVehicleVin(vinDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                        modifier = Modifier.testTag("settings_save_vin_btn")
                    ) {
                        Text("Yerel Kaydet", fontWeight = FontWeight.Bold)
                    }
                    if (vehicleVin.isNotEmpty() || vinDraft.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                vinDraft = ""
                                onSaveVehicleVin("")
                            },
                            modifier = Modifier.testTag("settings_clear_vin_btn")
                        ) {
                            Text("Temizle", color = CrimsonAlert)
                        }
                    }
                }
            }
        }

        // Google Maps Platform Status
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (mapsDiagnostic.apiKeyPresent) EmeraldGo else AmberCaution),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.Map, contentDescription = null, size = 34.dp, accentColor = if (mapsDiagnostic.apiKeyPresent) EmeraldGo else AmberCaution)
                    Text("Google Maps Platform Durumu", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text(
                    mapsDiagnostic.statusHeadline,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (mapsDiagnostic.apiKeyPresent) EmeraldGo else AmberCaution
                )
                mapsDiagnostic.requiredItems.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                }
            }
        }

        // Google / YouTube Data API v3 Status
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (youTubeApiConfigured) EmeraldGo else AmberCaution),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.PlayCircle, contentDescription = null, size = 34.dp, accentColor = if (youTubeApiConfigured) EmeraldGo else AmberCaution)
                    Text("Google / YouTube Data API v3 Durumu", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text(
                    youTubeConfigSummary,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (youTubeApiConfigured) EmeraldGo else AmberCaution
                )
                if (!youTubeApiConfigured) {
                    Text("• Google Cloud Console'dan YouTube Data API v3 etkinleştirin.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    Text("• AI Studio Secrets paneline YOUTUBE_API_KEY veya güvenli proxy için YOUTUBE_PROXY_URL ekleyin.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    Text("• Anahtarlar kaynak koduna gömülmez; arama sonuçları kota tasarrufu için 30 dk önbelleğe alınır.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                }
            }
        }

        // Permissions Matrix
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.AdminPanelSettings, contentDescription = null, size = 34.dp, accentColor = ElectricBlue)
                    Text("Android İzin Durumu", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                PermRow("Hassas Konum (GPS)", permissions.fineLocation)
                PermRow("Bluetooth Bağlantı (API 31+)", permissions.bluetoothConnect)
                PermRow("Mikrofon (BYD AI Sesli Komut)", permissions.recordAudio)
                PermRow("Rehber (Kişi Arama)", permissions.readContacts)
                PermRow("Telefon Durumu (Gelen Çağrı)", permissions.readPhoneState)
                PermRow("Bildirimler (POST_NOTIFICATIONS)", permissions.postNotifications)
                Button(
                    onClick = onRequestAllPermissions,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                    modifier = Modifier.testTag("settings_request_perms_btn")
                ) {
                    Text("Eksik İzinleri İste", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Privacy & History Consent
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.PrivacyTip, contentDescription = null, size = 34.dp, accentColor = ElectricBlue)
                    Text("Gizlilik ve Geçmiş", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Arama ve rota geçmişini kaydet", style = MaterialTheme.typography.titleSmall, color = PureIce)
                        Text("Yalnızca cihaz içi Room veritabanında saklanır.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    }
                    Switch(checked = historyConsentEnabled, onCheckedChange = onHistoryConsentChange)
                }
                OutlinedButton(onClick = onClearHistory, modifier = Modifier.testTag("clear_history_btn")) {
                    Text("Geçmişi Temizle", color = CrimsonAlert)
                }
            }
        }

        // Compliance & Real-Device Test Notes
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon3DBadge(icon = Icons.Rounded.Shield, contentDescription = null, size = 34.dp, accentColor = EmeraldGo)
                    Text("Politika & Gerçek Cihaz Test Notları", style = MaterialTheme.typography.titleMedium, color = PureIce)
                }
                Text("• Bağlantı: ${if (isOnline) "Çevrimiçi" else "Çevrimdışı"}", style = MaterialTheme.typography.bodyMedium, color = PureIce)
                Text("• Android Auto: Resmi Car App Library şablonlarıyla (ListTemplate/MessageTemplate) ayrı servis tanımlıdır; sürüş sırasında video veya ekran yansıtma yapılmaz.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                Text("• Bildirim & SMS Uyumluluğu: Google Play Creator Program'da yasaklı olan BIND_NOTIFICATION_LISTENER_SERVICE, READ_SMS, SEND_SMS ve READ_CALL_LOG izinleri eklenmemiştir.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                Text("• Gerçek Cihazda Test Edilecekler: Samsung Bluetooth araç eşleşmesi ve ses yönlendirme, gerçek GPS sürüş hız kilidi, Google Maps uygulaması yüklü/yüklü-değil geçiş testi, Android Auto Desktop Head Unit (DHU) bağlantısı.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
            }
        }
    }
}

@Composable
private fun PermRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PureIce)
        Text(
            text = if (granted) "Verildi" else "Gerekli",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) EmeraldGo else AmberCaution,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PermRowText(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CoolSlate)
        Text(value, style = MaterialTheme.typography.bodySmall, color = PureIce, fontWeight = FontWeight.Medium)
    }
}

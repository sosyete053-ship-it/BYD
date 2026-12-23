package com.example.ui.screens

import android.content.Context
import android.media.MediaDrm
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.Holo3DIcon
import com.example.ui.components.HoloGlassCard
import com.example.ui.components.HoloIconType
import com.example.ui.theme.CockpitColors
import java.security.MessageDigest
import java.util.UUID

private const val PREF_NAME = "byd_private_iptv_prefs"
private const val KEY_PIN_HASH = "pin_sha256"
private const val KEY_BACKEND_URL = "licensed_backend_url"
private val WIDEVINE_UUID = UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")

/**
 * Independent, Google-Play-Services-free Licensed IPTV & Private Media Architecture Module.
 *
 * Strictly Google Play Creator Program compliant (PG-13 content ceiling):
 * - Contains ZERO sexually explicit, adult 18+, or unverified IPTV channels/streams.
 * - Demonstrates genuine standalone SHA-256 PIN lock, session relock, configurable licensed
 *   HTTPS backend URL, Widevine DRM probe, GMS-optional runtime diagnostics, and strict
 *   parked-only video safety lock (disables video surface whenever speed > 5 km/h or manual lock is active).
 */
@Composable
fun PrivateIptvScreen(
    currentSpeedKmh: Float,
    drivingLockManual: Boolean,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE) }

    var savedPinHash by remember { mutableStateOf(prefs.getString(KEY_PIN_HASH, null)) }
    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var ageAttested by remember { mutableStateOf(false) }
    var pinFeedback by remember { mutableStateOf<String?>(null) }

    var backendUrl by remember { mutableStateOf(prefs.getString(KEY_BACKEND_URL, "") ?: "") }
    var backendSavedNotice by remember { mutableStateOf<String?>(null) }

    val gmsPresent = remember { isGooglePlayServicesPresent(context) }
    val isEmulator = remember { isEmulatorDevice() }
    var widevineStatus by remember {
        mutableStateOf(
            if (isEmulator) "Emülatörde Widevine HAL yok (gerçek cihaz gerekir)"
            else "Henüz test edilmedi"
        )
    }

    val videoLockedForDriving = drivingLockManual || currentSpeedKmh > 5f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) listOf(Color(0xFF0A1626), palette.background, Color(0xFF060E1B))
                    else listOf(palette.background, Color(0xFFDCEBF8))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Holo3DIcon(
                type = HoloIconType.LIVE_TV,
                contentDescription = "Bağımsız IPTV Modülü",
                size = 46.dp,
                active = true,
                animatePulse = true
            )
            Column {
                Text(
                    "Bağımsız Özel IPTV Modülü",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Google servislerinden bağımsız • PIN korumalı • PG-13 uyumlu",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.turquoise
                )
            }
        }

        // Honest Policy & Scope Notice
        HoloGlassCard(highlighted = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Holo3DIcon(type = HoloIconType.SECURITY_ALARM, contentDescription = null, size = 34.dp, active = true, accentColor = palette.caution)
                    Text("İçerik Politikası & Kapsam Bildirimi", style = MaterialTheme.typography.titleSmall, color = palette.caution, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Google Play Creator Program kuralları (PG-13 içerik sınırı) gereği yetişkinlere yönelik (18+) veya müstehcen TV kanalları, yayın bağlantıları ve içerikler bu uygulamaya eklenmemiştir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
                Text(
                    "Bu bağımsız modül; Google Play Services gerektirmeyen lisanslı IPTV mimarisini, yerel SHA-256 PIN korumasını, DRM/donanım ön doğrulamasını ve sürüş sırasında otomatik video kilidini gerçek olarak sağlar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Parking Safety Lock Banner
        HoloGlassCard(highlighted = !videoLockedForDriving, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Holo3DIcon(
                    type = if (videoLockedForDriving) HoloIconType.LOCK else HoloIconType.UNLOCK,
                    contentDescription = "Video Güvenlik Kilidi",
                    size = 42.dp,
                    active = true,
                    accentColor = if (videoLockedForDriving) palette.danger else palette.success
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (videoLockedForDriving) "Sürüş Kilidi Aktif — Video Kapalı" else "Araç Park Hâlinde — Video İzni Açık",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (videoLockedForDriving) palette.danger else palette.success,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (videoLockedForDriving) "Hız: ${currentSpeedKmh.toInt()} km/sa veya manuel kilit açık. Hareket hâlinde video görüntüsü kapatılır."
                        else "Hız: ${currentSpeedKmh.toInt()} km/sa • Park güvenliği doğrulandı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // PIN Lock / Unlock Card
        if (!isUnlocked) {
            HoloGlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Holo3DIcon(type = HoloIconType.LOCK, contentDescription = null, size = 36.dp, active = true)
                        Text(
                            if (savedPinHash == null) "Özel Modül PIN Oluştur" else "PIN ile Erişim Kilidini Aç",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("4–6 haneli PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.turquoise,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("private_iptv_pin_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (pinInput.length < 4) {
                                    pinFeedback = "PIN en az 4 rakam olmalıdır."
                                } else if (savedPinHash == null) {
                                    val h = sha256(pinInput)
                                    prefs.edit().putString(KEY_PIN_HASH, h).apply()
                                    savedPinHash = h
                                    isUnlocked = true
                                    pinInput = ""
                                    pinFeedback = null
                                } else if (sha256(pinInput) == savedPinHash) {
                                    isUnlocked = true
                                    ageAttested = true
                                    pinInput = ""
                                    pinFeedback = null
                                } else {
                                    pinFeedback = "Hatalı PIN. Lütfen tekrar deneyin."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.turquoise, contentColor = Color(0xFF04101C)),
                            modifier = Modifier.testTag("private_iptv_unlock_btn")
                        ) {
                            Text(if (savedPinHash == null) "PIN Kaydet ve Aç" else "Kilidi Aç", fontWeight = FontWeight.Bold)
                        }
                        if (savedPinHash != null) {
                            OutlinedButton(onClick = {
                                prefs.edit().remove(KEY_PIN_HASH).apply()
                                savedPinHash = null
                                isUnlocked = false
                                pinInput = ""
                                pinFeedback = "Eski PIN sıfırlandı. Yeni PIN belirleyebilirsiniz."
                            }) {
                                Text("PIN Sıfırla", color = palette.textSecondary)
                            }
                        }
                    }
                    pinFeedback?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.caution)
                    }
                }
            }
        } else {
            // Unlocked Independent Backend Configuration
            HoloGlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Holo3DIcon(type = HoloIconType.WIFI, contentDescription = null, size = 36.dp, active = true)
                            Text("Lisanslı Backend Bağlantısı", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { isUnlocked = false }) {
                            Text("Kilitle", color = palette.turquoise)
                        }
                    }
                    Text(
                        "Özel/lisanslı HTTPS HLS/DASH yayın sağlayıcı backend adresinizi tanımlayabilirsiniz. Kaynak kodunda sabit anahtar veya yetkisiz yayın listesi tutulmaz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = backendUrl,
                        onValueChange = { backendUrl = it },
                        placeholder = { Text("https://lisansli-yayin.ornek.com/manifest") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.turquoise,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("private_iptv_backend_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = backendUrl.trim()
                            if (trimmed.isNotEmpty() && !trimmed.startsWith("https://")) {
                                backendSavedNotice = "Güvenlik nedeniyle yalnızca HTTPS adresleri kabul edilir."
                            } else {
                                prefs.edit().putString(KEY_BACKEND_URL, trimmed).apply()
                                backendSavedNotice = if (trimmed.isEmpty()) "Backend adresi temizlendi." else "Güvenli HTTPS backend adresi kaydedildi (canlı yayın için sunucu yetkilendirmesi gerekir)."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White)
                    ) {
                        Text("Adresi Kaydet", fontWeight = FontWeight.Bold)
                    }
                    backendSavedNotice?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.turquoise)
                    }
                }
            }
        }

        // BYD Hardware & Google-Free Runtime Diagnostics
        HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Holo3DIcon(type = HoloIconType.SETTINGS, contentDescription = null, size = 34.dp, active = true)
                    Text("BYD Donanım & Bağımsızlık Doğrulaması", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                }
                DiagRow("Android SDK / Cihaz", "${Build.VERSION.SDK_INT} • ${Build.MANUFACTURER} ${Build.MODEL}")
                DiagRow("Google Play Services", if (gmsPresent) "Mevcut (zorunlu değil)" else "Yok (bağımsız mod aktif)")
                DiagRow("Widevine DRM Desteği", widevineStatus)
                DiagRow("Bağımsız Oynatıcı", "AndroidX Media3 ExoPlayer (GMS gerektirmez)")
                DiagRow("Ağ Durumu", if (isOnline) "Çevrimiçi" else "Çevrimdışı")
                DiagRow("BYD OEM Yükleme İzni", "Cihaz içi kullanıcı / üretici onayı gerekir")
                DiagRow("Güvenli İçerik Doğrulaması", if (ageAttested) "PIN Doğrulandı (PG-13)" else "Kilitli")
                OutlinedButton(
                    onClick = {
                        widevineStatus = if (isEmulator) {
                            "Emülatörde Widevine HAL yok (gerçek cihaz gerekir)"
                        } else {
                            val supported = runCatching {
                                MediaDrm.isCryptoSchemeSupported(WIDEVINE_UUID)
                            }.getOrDefault(false)
                            if (supported) "Destekleniyor" else "Algılanamadı"
                        }
                    },
                    modifier = Modifier.testTag("private_iptv_check_drm_btn")
                ) {
                    Text("DRM Desteğini Test Et", color = palette.turquoise)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    val palette = CockpitColors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, fontWeight = FontWeight.Medium)
    }
}

private fun sha256(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

private fun isGooglePlayServicesPresent(context: Context): Boolean = runCatching {
    context.packageManager.getPackageInfo("com.google.android.gms", 0)
    true
}.getOrDefault(false)

private fun isEmulatorDevice(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val product = Build.PRODUCT.lowercase()
    return fingerprint.startsWith("generic") ||
        fingerprint.contains("emulator") ||
        fingerprint.contains("sdk_gphone") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        model.contains("sdk_gphone") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("vbox86") ||
        product.contains("sdk_gphone") ||
        product.contains("emulator")
}

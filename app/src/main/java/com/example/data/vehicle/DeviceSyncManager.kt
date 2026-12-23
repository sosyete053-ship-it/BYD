package com.example.data.vehicle

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EcosystemDeviceType(val label: String) {
    PHONE("Samsung Telefon"),
    BYD_MULTIMEDIA("BYD Multimedya"),
    GALAXY_WATCH_7("Galaxy Watch 7 (Wear OS)")
}

data class DeviceSyncEndpoint(
    val device: EcosystemDeviceType,
    val isConnected: Boolean,
    val lastSyncLabel: String,
    val note: String
)

/**
 * Coordinates shared vehicle state snapshots across Samsung Phone, BYD Multimedia screen,
 * and Samsung Galaxy Watch 7 companion UI.
 * Clearly distinguishes real device connections from unlinked Wear OS hardware.
 */
class DeviceSyncManager(private val stateManager: VehicleStateManager) {
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale("tr"))

    private val _endpoints = MutableStateFlow(
        listOf(
            DeviceSyncEndpoint(
                device = EcosystemDeviceType.PHONE,
                isConnected = true,
                lastSyncLabel = timeFmt.format(Date()),
                note = "Ana kontrol cihazı (aktif)"
            ),
            DeviceSyncEndpoint(
                device = EcosystemDeviceType.BYD_MULTIMEDIA,
                isConnected = false,
                lastSyncLabel = "Bağlı değil",
                note = "Android Auto / BT veya YOLDAŞ ekranı bekleniyor"
            ),
            DeviceSyncEndpoint(
                device = EcosystemDeviceType.GALAXY_WATCH_7,
                isConnected = false,
                lastSyncLabel = "Eşleştirilmedi",
                note = "Wear OS Data Layer eşleşmesi gerekli"
            )
        )
    )
    val endpoints: StateFlow<List<DeviceSyncEndpoint>> = _endpoints.asStateFlow()

    fun notifyBtVehicleConnectionChanged(isBtConnected: Boolean, deviceName: String?) {
        val now = timeFmt.format(Date())
        _endpoints.value = _endpoints.value.map { ep ->
            when (ep.device) {
                EcosystemDeviceType.PHONE -> ep.copy(isConnected = true, lastSyncLabel = now)
                EcosystemDeviceType.BYD_MULTIMEDIA -> ep.copy(
                    isConnected = isBtConnected,
                    lastSyncLabel = if (isBtConnected) now else "Bağlı değil",
                    note = if (isBtConnected) "Bağlı: ${deviceName ?: "Araç BT"}" else "Araç Bluetooth bağlantısı bekleniyor"
                )
                EcosystemDeviceType.GALAXY_WATCH_7 -> ep
            }
        }
    }

    private val _model3DSyncLabel = MutableStateFlow("Telefon ↔ BYD Kokpit ↔ Watch 7 • 360° 3D eşitlendi")
    val model3DSyncLabel: StateFlow<String> = _model3DSyncLabel.asStateFlow()

    fun notifyModel3DStateChanged(state: SharedVehicle3DState) {
        val now = timeFmt.format(Date())
        val mode = when (state.viewMode) {
            Vehicle3DViewMode.SKETCHFAB_360 -> if (state.autoRotate) "Sketchfab 360°" else "Sketchfab Sabit"
            Vehicle3DViewMode.LOCAL_HOLO_3D -> if (state.autoRotate) "Holo 360° (${state.resolveYawDeg().toInt()}°)" else "Holo Sabit (${state.resolveYawDeg().toInt()}°)"
            Vehicle3DViewMode.PHOTO -> "Fotoğraf"
        }
        _model3DSyncLabel.value = "${state.lastUpdatedBy.label} → $mode • $now"
    }

    fun triggerManualSyncSnapshot(): String {
        val now = timeFmt.format(Date())
        val isApiAuth = stateManager.state.value.remoteSnapshot.capabilities.officialApiAuthorized
        _endpoints.value = _endpoints.value.map { ep ->
            if (ep.isConnected) ep.copy(lastSyncLabel = now) else ep
        }
        return if (isApiAuth) {
            "Tüm bağlı cihazlara güncel doğrulanmış araç verisi senkronize edildi ($now)."
        } else {
            "Yerel 3D model ve durum eşitlendi ($now). Gerçek araç verisi için resmî BYD API yetkisi bekleniyor."
        }
    }
}

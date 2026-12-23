package com.example.data.vehicle

import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val STALE_THRESHOLD_MS = 5 * 60 * 1000L // 5 min

data class ManagedVehicleState(
    val remoteSnapshot: VehicleRemoteSnapshot = VehicleRemoteSnapshot(),
    val telemetry: VehicleTelemetry = VehicleTelemetry(),
    val lastCloudSyncMs: Long? = null,
    val lastLocalUpdateMs: Long = System.currentTimeMillis()
) {
    val isCloudDataFresh: Boolean
        get() = lastCloudSyncMs != null &&
            remoteSnapshot.capabilities.officialApiAuthorized &&
            (System.currentTimeMillis() - lastCloudSyncMs) <= STALE_THRESHOLD_MS

    val lastUpdatedLabel: String
        get() {
            val ts = lastCloudSyncMs ?: return "Henüz doğrulanmış araç senkronu yok"
            val fmt = SimpleDateFormat("HH:mm:ss", Locale("tr"))
            val staleSuffix = if (isCloudDataFresh) "" else " (eski veri)"
            return "${fmt.format(Date(ts))}$staleSuffix"
        }
}

/**
 * Single source of truth for vehicle state shared across Phone, BYD Multimedia,
 * Galaxy Watch 7 companion, and BYD AI Assistant. Never presents stale data as live.
 */
class VehicleStateManager(initialSnapshot: VehicleRemoteSnapshot) {
    private val _state = MutableStateFlow(ManagedVehicleState(remoteSnapshot = initialSnapshot))
    val state: StateFlow<ManagedVehicleState> = _state.asStateFlow()

    fun updateFromVerifiedCloud(snapshot: VehicleRemoteSnapshot) {
        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(
            remoteSnapshot = snapshot,
            lastCloudSyncMs = if (snapshot.capabilities.officialApiAuthorized) now else _state.value.lastCloudSyncMs,
            lastLocalUpdateMs = now
        )
    }

    fun updateTelemetryProfile(telemetry: VehicleTelemetry) {
        _state.value = _state.value.copy(
            telemetry = telemetry,
            lastLocalUpdateMs = System.currentTimeMillis()
        )
    }

    fun buildAssistantSummary(): String {
        val st = _state.value
        val snap = st.remoteSnapshot
        return if (snap.capabilities.officialApiAuthorized) {
            "Doğrulanmış araç (${snap.vehicleLabel}): Kilit=${snap.doorsLockedStatus.label}, " +
                "Klima=${snap.climateStatus.label} (${snap.climateTempC ?: "?"}°C), " +
                "Bagaj=${snap.trunkStatus.label}, Cam(sürücü)=${snap.driverWindowStatus.label}, " +
                "Son güncelleme=${st.lastUpdatedLabel}."
        } else {
            "Resmî BYD Bulut API yetkisi yok: Gerçek kapı/kilit/klima/cam/bagaj/TPMS verisi mevcut değil. " +
                "Kullanıcı isterse yerel simülasyon enerji profilini (Batarya %${st.telemetry.batteryPercent}, Yakıt %${st.telemetry.fuelPercent}) açıkça simülasyon olarak belirtebilir."
        }
    }
}

package com.example.data.model

enum class WindowTarget(val label: String) {
    ALL("Tüm Camlar"),
    DRIVER("Sürücü Camı"),
    PASSENGER("Yolcu Camı"),
    REAR_LEFT("Sol Arka Cam"),
    REAR_RIGHT("Sağ Arka Cam")
}

enum class VehicleCommandAction(val wireName: String, val turkishLabel: String) {
    SET_CLIMATE("set_climate", "Klima Ayarı"),
    START_VEHICLE("start_vehicle", "Aracı Hazırla / Çalıştır"),
    STOP_VEHICLE("stop_vehicle", "Aracı Durdur"),
    OPEN_WINDOW("open_window", "Cam Aç"),
    CLOSE_WINDOW("close_window", "Cam Kapat"),
    CHECK_WINDOWS("check_windows", "Cam Durumu"),
    OPEN_TRUNK("open_trunk", "Bagaj Aç"),
    CLOSE_TRUNK("close_trunk", "Bagaj Kapat"),
    CHECK_TRUNK("check_trunk", "Bagaj Durumu"),
    LOCK_VEHICLE("lock_vehicle", "Aracı Kilitle"),
    UNLOCK_VEHICLE("unlock_vehicle", "Kilidi Aç"),
    CHECK_DOORS("check_doors", "Kapı / Kilit Durumu"),
    CHECK_VEHICLE_STATUS("check_vehicle_status", "Araç Durum Kontrolü")
}

data class VehicleCommandRequest(
    val idempotencyKey: String,
    val action: VehicleCommandAction,
    val enabled: Boolean? = null,
    val temperatureC: Int? = null,
    val durationMinutes: Int? = null,
    val windowTarget: WindowTarget = WindowTarget.ALL,
    val rawVoiceText: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun toStructuredJson(): String {
        val parts = mutableListOf<String>()
        parts += "\"action\":\"${action.wireName}\""
        if (enabled != null) parts += "\"enabled\":$enabled"
        if (temperatureC != null) {
            parts += "\"temperature\":$temperatureC"
            parts += "\"unit\":\"C\""
        }
        if (durationMinutes != null) parts += "\"durationMinutes\":$durationMinutes"
        if (action == VehicleCommandAction.OPEN_WINDOW || action == VehicleCommandAction.CLOSE_WINDOW) {
            parts += "\"window\":\"${windowTarget.name.lowercase()}\""
        }
        return "{${parts.joinToString(",")}}"
    }
}

enum class RemoteConnectionState(val label: String) {
    OFFICIAL_API_MISSING("Resmî BYD API Yetkilendirilmedi"),
    DISCONNECTED("Bağlantı Yok"),
    CONNECTED_AUTHORIZED("Yetkili Bağlantı Aktif")
}

enum class TriStateStatus(val label: String) {
    UNKNOWN("Bilinmiyor (API Bağlı Değil)"),
    CLOSED("Kapalı"),
    OPEN("Açık"),
    LOCKED("Kilitli"),
    UNLOCKED("Kilit Açık"),
    ON("Açık"),
    OFF("Kapalı")
}

data class VehicleCapabilities(
    val officialApiAuthorized: Boolean = false,
    val climateControl: Boolean = false,
    val remoteReadyStartStop: Boolean = false,
    val windowControl: Boolean = false,
    val trunkControl: Boolean = false,
    val doorLockControl: Boolean = false,
    val statusTelemetry: Boolean = false
)

data class VehicleRemoteSnapshot(
    val vehicleLabel: String = "2025 BYD Seal U DM-i Design – Türkiye",
    val connectionState: RemoteConnectionState = RemoteConnectionState.OFFICIAL_API_MISSING,
    val capabilities: VehicleCapabilities = VehicleCapabilities(),
    val climateStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val climateTempC: Int? = null,
    val climateDurationMinutes: Int? = null,
    val doorsLockedStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val trunkStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val vehicleReadyStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val driverWindowStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val passengerWindowStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val rearLeftWindowStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val rearRightWindowStatus: TriStateStatus = TriStateStatus.UNKNOWN,
    val gearPosition: String = "Bilinmiyor",
    val parkBrakeEngaged: Boolean? = null,
    val officialLocation: GeoPointData? = null,
    val lastVerifiedSyncLabel: String? = null
)

sealed interface VehicleCommandResult {
    data class ConfirmedByVehicle(
        val spokenMessage: String,
        val updatedSnapshot: VehicleRemoteSnapshot
    ) : VehicleCommandResult

    data class OfficialApiUnavailable(
        val spokenMessage: String,
        val details: String
    ) : VehicleCommandResult

    data class RejectedBySafety(
        val spokenMessage: String,
        val reason: String
    ) : VehicleCommandResult

    data class DuplicateBlocked(
        val spokenMessage: String
    ) : VehicleCommandResult

    data class ConnectionFailed(
        val spokenMessage: String,
        val reason: String
    ) : VehicleCommandResult
}

data class PendingVehicleCommandConfirmation(
    val request: VehicleCommandRequest,
    val title: String,
    val safetySummary: String,
    val spokenPrompt: String
)

enum class UnifiedIntentType {
    NONE,
    NAVIGATE_HOME,
    NAVIGATE_WORK,
    NAVIGATE_PLACE,
    FIND_FUEL,
    FIND_EV_CHARGING,
    FIND_FASTEST_ROUTE,
    OPEN_GOOGLE_MAPS,
    CANCEL_ROUTE,
    REPORT_ETA,
    CALL_CONTACT,
    PAUSE_MEDIA,
    PLAY_MEDIA,
    NEXT_TRACK,
    PREV_TRACK,
    PLAY_RADIO_BY_NAME,
    SEARCH_YOUTUBE,
    OPEN_YOUTUBE_MUSIC,
    PLAY_FAVORITE_RADIO,
    PLAY_RECENT_MEDIA,
    WEATHER,
    TRIP_SUMMARY,
    CONFIRM_PENDING,
    CANCEL_PENDING,
    // Remote vehicle commands
    VEHICLE_SET_CLIMATE,
    VEHICLE_START,
    VEHICLE_STOP,
    VEHICLE_OPEN_WINDOW,
    VEHICLE_CLOSE_WINDOW,
    VEHICLE_CHECK_WINDOWS,
    VEHICLE_OPEN_TRUNK,
    VEHICLE_CLOSE_TRUNK,
    VEHICLE_CHECK_TRUNK,
    VEHICLE_LOCK,
    VEHICLE_UNLOCK,
    VEHICLE_CHECK_DOORS,
    VEHICLE_CHECK_STATUS
}

data class VoiceCommandResult(
    val intent: UnifiedIntentType,
    val spokenReply: String,
    val query: String? = null,
    val city: String? = null,
    val enabled: Boolean? = null,
    val temperatureC: Int? = null,
    val durationMinutes: Int? = null,
    val windowTarget: WindowTarget = WindowTarget.ALL,
    val requiresConfirmation: Boolean = false
)

enum class AiAssistantMode(val label: String, val description: String) {
    CHAT("Günlük Sohbet", "Kısa, doğal günlük sohbet ve genel asistan yanıtları"),
    EXPERT("Otomobil Uzmanı", "2025 BYD Seal U DM-i hibrit sistem, 3D araç durumu ve güvenli komut uzmanı")
}

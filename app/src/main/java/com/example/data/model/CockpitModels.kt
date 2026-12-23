package com.example.data.model

import androidx.annotation.DrawableRes

data class GeoPointData(
    val latitude: Double,
    val longitude: Double
)

enum class MapEngine(val label: String) {
    OPEN_STREET_MAP("OpenStreetMap (Anahtarsız)"),
    GOOGLE_MAPS("Google Maps Platform")
}

enum class TrafficStatus(val label: String) {
    LIGHT("Akıcı Trafik"),
    MODERATE("Orta Yoğunluk"),
    HEAVY("Yoğun Trafik"),
    UNKNOWN("Trafik Verisi Yok")
}

data class PlaceResult(
    val id: String,
    val name: String,
    val address: String,
    val location: GeoPointData,
    val category: String = ""
)

data class RouteStep(
    val instruction: String,
    val streetName: String,
    val distanceMeters: Double,
    val maneuverType: String,
    val location: GeoPointData
)

data class RouteOption(
    val id: String,
    val label: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val polyline: List<GeoPointData>,
    val steps: List<RouteStep>,
    val trafficStatus: TrafficStatus,
    val sourceEngine: MapEngine
)

enum class PoiCategory(val label: String, val osmTag: String, val googleType: String) {
    FUEL("Benzin", "amenity=fuel", "gas_station"),
    EV_CHARGING("Şarj", "amenity=charging_station", "electric_vehicle_charging_station"),
    PARKING("Otopark", "amenity=parking", "parking"),
    SERVICE("Servis", "shop=car_repair", "car_repair")
}

data class PoiItem(
    val id: String,
    val name: String,
    val category: PoiCategory,
    val location: GeoPointData,
    val distanceKm: Double,
    val subtitle: String
)

enum class BydTrim(
    val title: String,
    val batteryKwh: Double,
    val wltpEvRangeKm: Int,
    val wltpTotalRangeKm: Int,
    val tankLiters: Int = 60
) {
    BOOST("Boost FWD", 18.3, 80, 1080),
    COMFORT("Comfort FWD", 26.6, 130, 1100),
    DESIGN_AWD("Design AWD", 26.6, 114, 914)
}

enum class DriveMode(val label: String) {
    EV("EV"),
    HEV("HEV"),
    ECO("ECO"),
    SPORT("SPORT")
}

data class VehicleTelemetry(
    val trim: BydTrim = BydTrim.COMFORT,
    val driveMode: DriveMode = DriveMode.HEV,
    val batteryPercent: Int = 78,
    val fuelPercent: Int = 64,
    val simulatedSpeedKmh: Int = 0,
    val isSimulated: Boolean = true,
    val officialApiConnected: Boolean = false,
    val officialVehicleLocation: GeoPointData? = null
) {
    val evRangeKm: Int
        get() = ((trim.wltpEvRangeKm * batteryPercent) / 100.0).toInt()
            .let { if (driveMode == DriveMode.SPORT) (it * 0.88).toInt() else it }

    val fuelRangeKm: Int
        get() {
            val maxFuelRange = trim.wltpTotalRangeKm - trim.wltpEvRangeKm
            val factor = if (driveMode == DriveMode.SPORT) 0.86 else if (driveMode == DriveMode.ECO) 1.04 else 1.0
            return (((maxFuelRange * fuelPercent) / 100.0) * factor).toInt()
        }

    val totalRangeKm: Int
        get() = evRangeKm + fuelRangeKm

    val fuelLitersRemaining: Int
        get() = ((trim.tankLiters * fuelPercent) / 100.0).toInt()
}

enum class MediaModuleType(val label: String) {
    RADIO("Radyo"),
    LIVE_TV("Canlı TV"),
    YOUTUBE_MUSIC("YouTube Music"),
    YOUTUBE("YouTube")
}

data class MediaChannel(
    val id: String,
    val title: String,
    val subtitle: String,
    val module: MediaModuleType,
    val streamUrl: String?,
    val externalPackage: String? = null,
    val externalUrl: String? = null,
    @DrawableRes val artRes: Int,
    val isVideo: Boolean = false,
    val isLive: Boolean = false
)

data class MediaPlaybackState(
    val currentChannel: MediaChannel,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val errorMessage: String? = null,
    val volumePercent: Int = 65,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isDrivingVideoLocked: Boolean = false
)

data class CockpitNotification(
    val id: String,
    val title: String,
    val message: String,
    val source: String,
    val timestampLabel: String,
    val isUnread: Boolean = true
)

data class BtDeviceItem(
    val name: String,
    val address: String,
    val isConnected: Boolean,
    val isVehicleCandidate: Boolean
)

enum class AudioOutputRoute(val label: String) {
    AUTO("Otomatik"),
    BLUETOOTH("Bluetooth Araç"),
    SPEAKER("Telefon Hoparlör")
}

data class ContactItem(
    val id: String,
    val name: String,
    val phoneNumber: String
)

enum class CallStatusLabel(val label: String) {
    IDLE("Çağrı Yok"),
    RINGING("Gelen Çağrı"),
    OFFHOOK("Arama Aktif"),
    UNKNOWN("İzin Gerekli")
}

data class WeatherInfo(
    val city: String,
    val temperatureC: Double,
    val apparentTempC: Double,
    val windSpeedKmh: Double,
    val conditionText: String,
    val updatedAtLabel: String
)

enum class AssistantActionType {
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
    WEATHER,
    TRIP_SUMMARY
}

data class AssistantParsedResult(
    val action: AssistantActionType,
    val spokenReply: String,
    val query: String? = null,
    val city: String? = null,
    val requiresConfirmation: Boolean = false
)

data class PendingNavConfirmation(
    val title: String,
    val subtitle: String,
    val targetPlace: PlaceResult? = null,
    val openInGoogleMaps: Boolean = false
)

data class AssistantMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actionBadge: String? = null,
    val isError: Boolean = false
)

data class PermissionSnapshot(
    val fineLocation: Boolean = false,
    val coarseLocation: Boolean = false,
    val bluetoothConnect: Boolean = false,
    val recordAudio: Boolean = false,
    val readContacts: Boolean = false,
    val readPhoneState: Boolean = false,
    val postNotifications: Boolean = false
)

data class GoogleMapsDiagnostic(
    val apiKeyPresent: Boolean,
    val activeEngine: MapEngine,
    val statusHeadline: String,
    val requiredItems: List<String>
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Listening : AiUiState
    data object Thinking : AiUiState
    data class Speaking(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

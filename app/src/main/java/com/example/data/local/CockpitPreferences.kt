package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BydTrim
import com.example.data.model.DriveMode
import com.example.data.model.MapEngine
import com.example.data.model.VehicleTelemetry
import com.example.ui.theme.ThemeModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cockpitDataStore by preferencesDataStore(name = "byd_cockpit_prefs")

data class CockpitSettings(
    val historyConsentEnabled: Boolean = true,
    val voiceGuidanceEnabled: Boolean = true,
    val mapEngine: MapEngine = MapEngine.OPEN_STREET_MAP,
    val themeMode: ThemeModePreference = ThemeModePreference.AUTO,
    val drivingLockManual: Boolean = false,
    val vehicleVin: String = "",
    val vehicleTelemetry: VehicleTelemetry = VehicleTelemetry()
)

class CockpitPreferences(private val context: Context) {
    private object Keys {
        val HISTORY_CONSENT = booleanPreferencesKey("history_consent")
        val VOICE_GUIDANCE = booleanPreferencesKey("voice_guidance")
        val MAP_ENGINE = stringPreferencesKey("map_engine")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DRIVING_LOCK_MANUAL = booleanPreferencesKey("driving_lock_manual")
        val BYD_TRIM = stringPreferencesKey("byd_trim")
        val DRIVE_MODE = stringPreferencesKey("drive_mode")
        val BATTERY_PCT = intPreferencesKey("battery_pct")
        val FUEL_PCT = intPreferencesKey("fuel_pct")
        val SIM_SPEED = intPreferencesKey("sim_speed")
        val VEHICLE_VIN = stringPreferencesKey("vehicle_vin")
    }

    val settingsFlow: Flow<CockpitSettings> = context.cockpitDataStore.data.map { prefs ->
        val engine = runCatching {
            MapEngine.valueOf(prefs[Keys.MAP_ENGINE] ?: MapEngine.OPEN_STREET_MAP.name)
        }.getOrDefault(MapEngine.OPEN_STREET_MAP)
        val theme = runCatching {
            ThemeModePreference.valueOf(prefs[Keys.THEME_MODE] ?: ThemeModePreference.AUTO.name)
        }.getOrDefault(ThemeModePreference.AUTO)
        val trim = runCatching {
            BydTrim.valueOf(prefs[Keys.BYD_TRIM] ?: BydTrim.COMFORT.name)
        }.getOrDefault(BydTrim.COMFORT)
        val mode = runCatching {
            DriveMode.valueOf(prefs[Keys.DRIVE_MODE] ?: DriveMode.HEV.name)
        }.getOrDefault(DriveMode.HEV)

        CockpitSettings(
            historyConsentEnabled = prefs[Keys.HISTORY_CONSENT] ?: true,
            voiceGuidanceEnabled = prefs[Keys.VOICE_GUIDANCE] ?: true,
            mapEngine = engine,
            themeMode = theme,
            drivingLockManual = prefs[Keys.DRIVING_LOCK_MANUAL] ?: false,
            vehicleVin = prefs[Keys.VEHICLE_VIN] ?: "",
            vehicleTelemetry = VehicleTelemetry(
                trim = trim,
                driveMode = mode,
                batteryPercent = (prefs[Keys.BATTERY_PCT] ?: 78).coerceIn(0, 100),
                fuelPercent = (prefs[Keys.FUEL_PCT] ?: 64).coerceIn(0, 100),
                simulatedSpeedKmh = (prefs[Keys.SIM_SPEED] ?: 0).coerceIn(0, 180),
                isSimulated = true,
                officialApiConnected = false,
                officialVehicleLocation = null
            )
        )
    }

    suspend fun setHistoryConsent(enabled: Boolean) {
        context.cockpitDataStore.edit { it[Keys.HISTORY_CONSENT] = enabled }
    }

    suspend fun setVoiceGuidance(enabled: Boolean) {
        context.cockpitDataStore.edit { it[Keys.VOICE_GUIDANCE] = enabled }
    }

    suspend fun setMapEngine(engine: MapEngine) {
        context.cockpitDataStore.edit { it[Keys.MAP_ENGINE] = engine.name }
    }

    suspend fun setThemeMode(mode: ThemeModePreference) {
        context.cockpitDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDrivingLockManual(locked: Boolean) {
        context.cockpitDataStore.edit { it[Keys.DRIVING_LOCK_MANUAL] = locked }
    }

    suspend fun setVehicleVin(vin: String) {
        context.cockpitDataStore.edit { it[Keys.VEHICLE_VIN] = vin }
    }

    suspend fun updateTelemetry(telemetry: VehicleTelemetry) {
        context.cockpitDataStore.edit {
            it[Keys.BYD_TRIM] = telemetry.trim.name
            it[Keys.DRIVE_MODE] = telemetry.driveMode.name
            it[Keys.BATTERY_PCT] = telemetry.batteryPercent.coerceIn(0, 100)
            it[Keys.FUEL_PCT] = telemetry.fuelPercent.coerceIn(0, 100)
            it[Keys.SIM_SPEED] = telemetry.simulatedSpeedKmh.coerceIn(0, 180)
        }
    }
}

package com.example.data.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.model.GeoPointData
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveGpsState(
    val hasPermission: Boolean = false,
    val location: GeoPointData? = null,
    val speedKmh: Float = 0f,
    val bearingDeg: Float = 0f,
    val accuracyMeters: Float = 0f,
    val isTracking: Boolean = false,
    val statusText: String = "Konum izni bekleniyor"
)

class LocationTracker(private val context: Context) {
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _gpsState = MutableStateFlow(LiveGpsState())
    val gpsState: StateFlow<LiveGpsState> = _gpsState.asStateFlow()

    private var activeHighAccuracy: Boolean = false
    private var locationCallback: LocationCallback? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startTracking(highAccuracyForNavigation: Boolean = false) {
        if (!hasLocationPermission()) {
            _gpsState.value = _gpsState.value.copy(
                hasPermission = false,
                isTracking = false,
                statusText = "Konum izni verilmedi — GPS kapalı"
            )
            return
        }

        if (locationCallback != null && activeHighAccuracy == highAccuracyForNavigation) {
            return
        }
        stopTracking()
        activeHighAccuracy = highAccuracyForNavigation

        // Seed last known location if available
        runCatching {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && _gpsState.value.location == null) {
                    applyLocation(loc, isTracking = true)
                }
            }
        }

        val request = LocationRequest.Builder(
            if (highAccuracyForNavigation) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            if (highAccuracyForNavigation) 2500L else 8000L
        ).setMinUpdateDistanceMeters(if (highAccuracyForNavigation) 5f else 20f).build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                applyLocation(loc, isTracking = true)
            }
        }
        locationCallback = callback
        _gpsState.value = _gpsState.value.copy(
            hasPermission = true,
            isTracking = true,
            statusText = "GPS sinyali aranıyor..."
        )
        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }.onFailure { err ->
            _gpsState.value = _gpsState.value.copy(
                isTracking = false,
                statusText = "GPS başlatılamadı: ${err.localizedMessage ?: "Bilinmeyen hata"}"
            )
        }
    }

    fun stopTracking() {
        locationCallback?.let { cb ->
            runCatching { fusedClient.removeLocationUpdates(cb) }
        }
        locationCallback = null
        _gpsState.value = _gpsState.value.copy(isTracking = false)
    }

    private fun applyLocation(loc: Location, isTracking: Boolean) {
        val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f).coerceAtLeast(0f) else 0f
        _gpsState.value = LiveGpsState(
            hasPermission = true,
            location = GeoPointData(loc.latitude, loc.longitude),
            speedKmh = speedKmh,
            bearingDeg = if (loc.hasBearing()) loc.bearing else 0f,
            accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 0f,
            isTracking = isTracking,
            statusText = if (loc.hasAccuracy()) "GPS Aktif (±${loc.accuracy.toInt()} m)" else "GPS Aktif"
        )
    }
}

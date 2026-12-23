package com.example.ui.theme

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class ThemeModePreference(val label: String) {
    AUTO("Otomatik"),
    DAY("Gündüz"),
    NIGHT("Gece")
}

data class SolarTimes(
    val sunriseMinutes: Int,
    val sunsetMinutes: Int,
    val isDaytimeNow: Boolean,
    val summaryLabel: String
)

/**
 * Calculates local astronomical sunrise and sunset using the NOAA solar zenith algorithm.
 * Zero network dependency — works offline using device GPS (or Türkiye reference coordinates).
 */
object SolarCalculator {
    private const val DEFAULT_LAT = 41.2867 // Türkiye / Samsun reference
    private const val DEFAULT_LON = 36.3300

    fun computeToday(
        latitude: Double? = null,
        longitude: Double? = null,
        calendar: Calendar = Calendar.getInstance()
    ): SolarTimes {
        val lat = latitude ?: DEFAULT_LAT
        val lon = longitude ?: DEFAULT_LON
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val tzOffsetHours = TimeZone.getDefault().getOffset(calendar.timeInMillis) / 3_600_000.0

        val sunrise = solarEventMinutes(dayOfYear, lat, lon, tzOffsetHours, isSunrise = true)
        val sunset = solarEventMinutes(dayOfYear, lat, lon, tzOffsetHours, isSunrise = false)
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val isDay = nowMinutes in sunrise until sunset

        val srStr = formatMinutes(sunrise)
        val ssStr = formatMinutes(sunset)
        val label = if (isDay) "Gündüz ($srStr – $ssStr)" else "Gece (Doğuş $srStr • Batış $ssStr)"
        return SolarTimes(sunrise, sunset, isDay, label)
    }

    private fun solarEventMinutes(
        dayOfYear: Int,
        latitudeDeg: Double,
        longitudeDeg: Double,
        tzOffsetHours: Double,
        isSunrise: Boolean
    ): Int {
        // Approximate equation of time & solar declination (radians)
        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val latRad = latitudeDeg * PI / 180.0
        val zenithRad = 90.833 * PI / 180.0
        val cosHa = (cos(zenithRad) / (cos(latRad) * cos(decl)) - tan(latRad) * tan(decl))
            .coerceIn(-1.0, 1.0)
        val haDeg = acos(cosHa) * 180.0 / PI

        val minutesUtc = if (isSunrise) {
            720.0 - 4.0 * (longitudeDeg + haDeg) - eqTime
        } else {
            720.0 - 4.0 * (longitudeDeg - haDeg) - eqTime
        }
        val localMinutes = (minutesUtc + tzOffsetHours * 60.0).toInt()
        return ((localMinutes % 1440) + 1440) % 1440
    }

    private fun formatMinutes(total: Int): String {
        val h = (total / 60).coerceIn(0, 23)
        val m = (total % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }
}

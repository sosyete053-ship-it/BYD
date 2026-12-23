package com.example.data.network

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.GeoPointData
import com.example.data.model.GoogleMapsDiagnostic
import com.example.data.model.MapEngine
import com.example.data.model.PlaceResult
import com.example.data.model.PoiCategory
import com.example.data.model.PoiItem
import com.example.data.model.RouteOption
import com.example.data.model.RouteStep
import com.example.data.model.TrafficStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "NavigationRepository"
private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

class NavigationRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    fun isGoogleMapsApiKeyConfigured(): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        return key.isNotBlank() &&
            !key.startsWith("MY_") &&
            !key.contains("DEFAULT_VALUE", ignoreCase = true)
    }

    fun getGoogleMapsDiagnostic(activeEngine: MapEngine): GoogleMapsDiagnostic {
        val hasKey = isGoogleMapsApiKeyConfigured()
        val items = mutableListOf<String>()
        if (!hasKey) {
            items += "MAPS_API_KEY eksik — AI Studio Secrets panelinden ekleyin."
        }
        items += "Google Cloud Console: Maps SDK for Android etkinleştirilmeli."
        items += "Google Cloud Console: Places API (New) & Routes API etkinleştirilmeli."
        items += "Faturalandırma hesabı bağlı olmalıdır."
        items += "Not: Navigation SDK ve Maps SDK aynı harita yüzeyini eş zamanlı yönetemez; uygulama içi adım adım rehberlik Routes API / OSRM üzerinden, tam sürüş modu Google Maps'e geçiş ile sağlanır."

        return GoogleMapsDiagnostic(
            apiKeyPresent = hasKey,
            activeEngine = activeEngine,
            statusHeadline = if (hasKey) {
                "MAPS_API_KEY tanımlı — Google Maps Platform etkinleştirilebilir."
            } else {
                "Google Maps API anahtarı eksik — sahte harita üretilmiyor."
            },
            requiredItems = items
        )
    }

    suspend fun searchPlaces(
        query: String,
        near: GeoPointData?,
        preferredEngine: MapEngine
    ): Result<List<PlaceResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())

        try {
            if (preferredEngine == MapEngine.GOOGLE_MAPS && isGoogleMapsApiKeyConfigured()) {
                return@withContext searchGooglePlaces(trimmed, near)
            }
            return@withContext searchNominatim(trimmed, near)
        } catch (e: Exception) {
            Log.e(TAG, "Place search failed for '$trimmed'", e)
            Result.failure(e)
        }
    }

    private fun searchGooglePlaces(query: String, near: GeoPointData?): Result<List<PlaceResult>> {
        val bodyJson = JSONObject().apply {
            put("textQuery", query)
            put("languageCode", "tr")
            put("maxResultCount", 8)
            if (near != null) {
                put(
                    "locationBias",
                    JSONObject().put(
                        "circle",
                        JSONObject()
                            .put("center", JSONObject().put("latitude", near.latitude).put("longitude", near.longitude))
                            .put("radius", 30000.0)
                    )
                )
            }
        }
        val req = Request.Builder()
            .url("https://places.googleapis.com/v1/places:searchText")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .header("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
            .header("X-Goog-FieldMask", "places.id,places.displayName,places.formattedAddress,places.location")
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                return Result.failure(IllegalStateException("Places API hatası: HTTP ${res.code} (Faturalandırma veya API etkinleştirmesini kontrol edin)."))
            }
            val root = JSONObject(res.body?.string().orEmpty())
            val arr = root.optJSONArray("places") ?: JSONArray()
            val list = mutableListOf<PlaceResult>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val loc = obj.optJSONObject("location") ?: continue
                val display = obj.optJSONObject("displayName")?.optString("text").orEmpty()
                list += PlaceResult(
                    id = obj.optString("id", "gp_$i"),
                    name = display.ifBlank { query },
                    address = obj.optString("formattedAddress", ""),
                    location = GeoPointData(loc.getDouble("latitude"), loc.getDouble("longitude")),
                    category = "Google Places"
                )
            }
            return Result.success(list)
        }
    }

    private fun searchNominatim(query: String, near: GeoPointData?): Result<List<PlaceResult>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val viewBoxParam = near?.let {
            val d = 0.8
            "&viewbox=${it.longitude - d},${it.latitude + d},${it.longitude + d},${it.latitude - d}"
        }.orEmpty()
        val url = "https://nominatim.openstreetmap.org/search?format=json&limit=8&accept-language=tr&q=$encoded$viewBoxParam"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BYDSmartCockpit/1.0 (Android Automotive Cockpit)")
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                return Result.failure(IllegalStateException("Adres arama servisi yanıt vermedi (HTTP ${res.code})."))
            }
            val arr = JSONArray(res.body?.string().orEmpty())
            val list = mutableListOf<PlaceResult>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val full = obj.optString("display_name", "")
                val shortName = obj.optString("name", "").ifBlank {
                    full.substringBefore(",").trim()
                }
                list += PlaceResult(
                    id = obj.optString("place_id", "osm_$i"),
                    name = shortName.ifBlank { query },
                    address = full,
                    location = GeoPointData(
                        obj.optString("lat").toDoubleOrNull() ?: continue,
                        obj.optString("lon").toDoubleOrNull() ?: continue
                    ),
                    category = obj.optString("type", "")
                )
            }
            return Result.success(list)
        }
    }

    suspend fun calculateRoutes(
        origin: GeoPointData,
        destination: GeoPointData,
        preferredEngine: MapEngine
    ): Result<List<RouteOption>> = withContext(Dispatchers.IO) {
        try {
            if (preferredEngine == MapEngine.GOOGLE_MAPS && isGoogleMapsApiKeyConfigured()) {
                return@withContext calculateGoogleRoutes(origin, destination)
            }
            return@withContext calculateOsrmRoutes(origin, destination)
        } catch (e: Exception) {
            Log.e(TAG, "Route calculation failed", e)
            Result.failure(e)
        }
    }

    private fun calculateGoogleRoutes(
        origin: GeoPointData,
        destination: GeoPointData
    ): Result<List<RouteOption>> {
        val body = JSONObject().apply {
            put("origin", latLngBody(origin))
            put("destination", latLngBody(destination))
            put("travelMode", "DRIVE")
            put("routingPreference", "TRAFFIC_AWARE")
            put("computeAlternativeRoutes", true)
            put("languageCode", "tr-TR")
        }
        val req = Request.Builder()
            .url("https://routes.googleapis.com/directions/v2:computeRoutes")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
            .header("X-Goog-FieldMask", "routes.distanceMeters,routes.duration,routes.staticDuration,routes.polyline.encodedPolyline,routes.legs.steps.navigationInstruction,routes.legs.steps.distanceMeters,routes.legs.steps.startLocation,routes.description")
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                return Result.failure(IllegalStateException("Google Routes API hatası: HTTP ${res.code} (API yetkisi ve faturalandırmayı kontrol edin)."))
            }
            val root = JSONObject(res.body?.string().orEmpty())
            val routes = root.optJSONArray("routes") ?: return Result.success(emptyList())
            val result = mutableListOf<RouteOption>()
            for (i in 0 until routes.length()) {
                val r = routes.getJSONObject(i)
                val dist = r.optDouble("distanceMeters", 0.0)
                val durStr = r.optString("duration", "0s").removeSuffix("s")
                val staticStr = r.optString("staticDuration", durStr).removeSuffix("s")
                val durSec = durStr.toDoubleOrNull() ?: 0.0
                val staticSec = staticStr.toDoubleOrNull() ?: durSec
                val traffic = when {
                    staticSec <= 0.0 -> TrafficStatus.UNKNOWN
                    durSec / staticSec >= 1.35 -> TrafficStatus.HEAVY
                    durSec / staticSec >= 1.15 -> TrafficStatus.MODERATE
                    else -> TrafficStatus.LIGHT
                }
                val encoded = r.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                val pts = decodePolyline(encoded)
                val steps = mutableListOf<RouteStep>()
                val legs = r.optJSONArray("legs")
                if (legs != null && legs.length() > 0) {
                    val legSteps = legs.getJSONObject(0).optJSONArray("steps") ?: JSONArray()
                    for (s in 0 until legSteps.length()) {
                        val st = legSteps.getJSONObject(s)
                        val nav = st.optJSONObject("navigationInstruction")
                        val startLatLng = st.optJSONObject("startLocation")?.optJSONObject("latLng")
                        steps += RouteStep(
                            instruction = nav?.optString("instructions").orEmpty().ifBlank { "Düz devam edin" },
                            streetName = "",
                            distanceMeters = st.optDouble("distanceMeters", 0.0),
                            maneuverType = nav?.optString("maneuver", "STRAIGHT") ?: "STRAIGHT",
                            location = if (startLatLng != null) {
                                GeoPointData(startLatLng.optDouble("latitude"), startLatLng.optDouble("longitude"))
                            } else origin
                        )
                    }
                }
                result += RouteOption(
                    id = "g_route_$i",
                    label = if (i == 0) "En Hızlı (Trafikli)" else r.optString("description", "Alternatif ${i}"),
                    distanceMeters = dist,
                    durationSeconds = durSec,
                    polyline = pts,
                    steps = steps,
                    trafficStatus = traffic,
                    sourceEngine = MapEngine.GOOGLE_MAPS
                )
            }
            return Result.success(result)
        }
    }

    private fun calculateOsrmRoutes(origin: GeoPointData, destination: GeoPointData): Result<List<RouteOption>> {
        val url = String.format(
            Locale.US,
            "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?alternatives=true&overview=full&geometries=geojson&steps=true",
            origin.longitude, origin.latitude, destination.longitude, destination.latitude
        )
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BYDSmartCockpit/1.0")
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                return Result.failure(IllegalStateException("Rota servisi yanıt vermedi (HTTP ${res.code})."))
            }
            val root = JSONObject(res.body?.string().orEmpty())
            val routes = root.optJSONArray("routes") ?: return Result.success(emptyList())
            val list = mutableListOf<RouteOption>()
            for (i in 0 until routes.length()) {
                val r = routes.getJSONObject(i)
                val dist = r.optDouble("distance", 0.0)
                val dur = r.optDouble("duration", 0.0)
                val coords = r.optJSONObject("geometry")?.optJSONArray("coordinates") ?: JSONArray()
                val polyline = mutableListOf<GeoPointData>()
                for (c in 0 until coords.length()) {
                    val pair = coords.getJSONArray(c)
                    polyline += GeoPointData(pair.getDouble(1), pair.getDouble(0))
                }
                val steps = mutableListOf<RouteStep>()
                val legs = r.optJSONArray("legs")
                if (legs != null && legs.length() > 0) {
                    val legSteps = legs.getJSONObject(0).optJSONArray("steps") ?: JSONArray()
                    for (s in 0 until legSteps.length()) {
                        val st = legSteps.getJSONObject(s)
                        val maneuver = st.optJSONObject("maneuver")
                        val mType = maneuver?.optString("type", "continue") ?: "continue"
                        val modifier = maneuver?.optString("modifier", "").orEmpty()
                        val street = st.optString("name", "").ifBlank { "Ana yol" }
                        val locArr = maneuver?.optJSONArray("location")
                        val stepPoint = if (locArr != null && locArr.length() >= 2) {
                            GeoPointData(locArr.getDouble(1), locArr.getDouble(0))
                        } else origin
                        steps += RouteStep(
                            instruction = translateManeuver(mType, modifier, street),
                            streetName = street,
                            distanceMeters = st.optDouble("distance", 0.0),
                            maneuverType = "$mType:$modifier",
                            location = stepPoint
                        )
                    }
                }
                list += RouteOption(
                    id = "osrm_$i",
                    label = if (i == 0) "Önerilen Rota" else "Alternatif $i",
                    distanceMeters = dist,
                    durationSeconds = dur,
                    polyline = polyline,
                    steps = steps,
                    // OSRM has no live traffic feed — explicitly mark UNKNOWN instead of faking!
                    trafficStatus = TrafficStatus.UNKNOWN,
                    sourceEngine = MapEngine.OPEN_STREET_MAP
                )
            }
            return Result.success(list)
        }
    }

    suspend fun findNearbyPois(
        center: GeoPointData,
        category: PoiCategory,
        radiusMeters: Int = 8000
    ): Result<List<PoiItem>> = withContext(Dispatchers.IO) {
        try {
            val tagParts = category.osmTag.split("=")
            val query = String.format(
                Locale.US,
                "[out:json][timeout:12];(node[\"%s\"=\"%s\"](around:%d,%.5f,%.5f);way[\"%s\"=\"%s\"](around:%d,%.5f,%.5f););out center 15;",
                tagParts[0], tagParts[1], radiusMeters, center.latitude, center.longitude,
                tagParts[0], tagParts[1], radiusMeters, center.latitude, center.longitude
            )
            val body = "data=${URLEncoder.encode(query, "UTF-8")}"
                .toRequestBody("application/x-www-form-urlencoded".toMediaType())
            val req = Request.Builder()
                .url("https://overpass-api.de/api/interpreter")
                .post(body)
                .header("User-Agent", "BYDSmartCockpit/1.0")
                .build()

            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("POI servisi yanıt vermedi (HTTP ${res.code})."))
                }
                val root = JSONObject(res.body?.string().orEmpty())
                val elements = root.optJSONArray("elements") ?: JSONArray()
                val list = mutableListOf<PoiItem>()
                for (i in 0 until elements.length()) {
                    val el = elements.getJSONObject(i)
                    val lat = if (el.has("lat")) el.optDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
                    val lon = if (el.has("lon")) el.optDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
                    val tags = el.optJSONObject("tags")
                    val name = tags?.optString("name")?.takeIf { it.isNotBlank() }
                        ?: tags?.optString("brand")?.takeIf { it.isNotBlank() }
                        ?: "${category.label} Noktası"
                    val dist = haversineKm(center.latitude, center.longitude, lat, lon)
                    val detail = buildString {
                        tags?.optString("operator")?.takeIf { it.isNotBlank() }?.let { append(it) }
                        if (category == PoiCategory.EV_CHARGING) {
                            tags?.optString("capacity")?.takeIf { it.isNotBlank() }?.let {
                                if (isNotEmpty()) append(" • ")
                                append("$it soket")
                            }
                        }
                    }.ifBlank { category.label }
                    list += PoiItem(
                        id = "${category.name}_${el.optLong("id")}",
                        name = name,
                        category = category,
                        location = GeoPointData(lat, lon),
                        distanceKm = dist,
                        subtitle = detail
                    )
                }
                Result.success(list.sortedBy { it.distanceKm }.take(12))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Overpass POI lookup failed", e)
            Result.failure(e)
        }
    }

    fun launchExternalGoogleMaps(
        context: Context,
        destination: PlaceResult,
        origin: GeoPointData?
    ): String {
        val lat = destination.location.latitude
        val lng = destination.location.longitude
        val mapsInstalled = try {
            context.packageManager.getPackageInfo(GOOGLE_MAPS_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            true
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(GOOGLE_MAPS_PACKAGE, 0)
                true
            } catch (_: Exception) {
                false
            }
        }

        if (mapsInstalled) {
            val navUri = Uri.parse(String.format(Locale.US, "google.navigation:q=%.6f,%.6f&mode=d", lat, lng))
            val intent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage(GOOGLE_MAPS_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return "Google Maps uygulaması açılıyor: ${destination.name}"
            }
        }

        val originParam = origin?.let { String.format(Locale.US, "&origin=%.6f,%.6f", it.latitude, it.longitude) }.orEmpty()
        val webUri = Uri.parse(
            String.format(Locale.US, "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f%s&travelmode=driving", lat, lng, originParam)
        )
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(webIntent)
            "Google Maps yüklü değil — web navigasyonu açılıyor: ${destination.name}"
        } catch (e: Exception) {
            "Navigasyon başlatılamadı: ${e.localizedMessage ?: "Uygun tarayıcı bulunamadı"}"
        }
    }

    private fun latLngBody(p: GeoPointData): JSONObject = JSONObject().put(
        "location",
        JSONObject().put("latLng", JSONObject().put("latitude", p.latitude).put("longitude", p.longitude))
    )

    private fun translateManeuver(type: String, modifier: String, street: String): String {
        val dir = when (modifier) {
            "right" -> "sağa dönün"
            "left" -> "sola dönün"
            "slight right" -> "hafif sağa yönelin"
            "slight left" -> "hafif sola yönelin"
            "sharp right" -> "keskin sağa dönün"
            "sharp left" -> "keskin sola dönün"
            "uturn" -> "U dönüşü yapın"
            else -> "düz devam edin"
        }
        return when (type) {
            "depart" -> "$street yönünde yola çıkın"
            "arrive" -> "Varış noktasına ulaştınız"
            "roundabout", "rotary" -> "Kavşaktan $dir ($street)"
            "turn", "fork", "off ramp" -> "$street için $dir"
            else -> "$street boyunca $dir"
        }
    }

    private fun decodePolyline(encoded: String): List<GeoPointData> {
        val poly = ArrayList<GeoPointData>()
        var index = 0
        var lat = 0
        var lng = 0
        while (index < encoded.length) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20 && index < encoded.length)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat
            shift = 0
            result = 0
            do {
                if (index >= encoded.length) break
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20 && index < encoded.length)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng
            poly.add(GeoPointData(lat / 1E5, lng / 1E5))
        }
        return poly
    }

    companion object {
        fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return r * 2 * asin(sqrt(a))
        }
    }
}

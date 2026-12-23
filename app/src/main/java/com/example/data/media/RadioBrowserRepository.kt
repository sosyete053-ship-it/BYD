package com.example.data.media

import com.example.R
import com.example.data.local.CockpitDao
import com.example.data.local.DiscoveredRadioEntity
import com.example.data.model.EntertainmentChannel
import com.example.data.model.MediaModuleType
import com.example.data.model.RadioCategory
import com.example.data.model.StreamHealthStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

/**
 * Dynamically discovers legally listed, currently working Turkish internet radio stations
 * from the open-source Radio Browser API (keyless) and persists them in Room.
 */
class RadioBrowserRepository(private val dao: CockpitDao) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info"
    )

    suspend fun discoverTurkishRadios(limit: Int = 45): Result<List<EntertainmentChannel>> = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        for (base in mirrors) {
            val url = "$base/json/stations/search?countrycode=TR&hidebroken=true&order=votes&reverse=true&limit=$limit"
            val attempt = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "BYD-Smart-Cockpit-Media/2.0 (Android)")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Radio Browser HTTP ${resp.code}")
                    val body = resp.body?.string().orEmpty()
                    val arr = JSONArray(body)
                    val entities = mutableListOf<DiscoveredRadioEntity>()
                    val channels = mutableListOf<EntertainmentChannel>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.optString("name").trim()
                        val streamUrl = obj.optString("url_resolved").ifBlank { obj.optString("url") }.trim()
                        val lastOk = obj.optInt("lastcheckok", 0) == 1
                        val uuid = obj.optString("stationuuid").trim()
                        if (name.isBlank() || streamUrl.isBlank() || uuid.isBlank() || !lastOk) continue
                        if (!streamUrl.startsWith("http://") && !streamUrl.startsWith("https://")) continue

                        val tags = obj.optString("tags").lowercase()
                        val cat = inferCategory(name, tags)
                        val bitrate = obj.optInt("bitrate", 0)
                        val codec = obj.optString("codec").uppercase()
                        val logo = obj.optString("favicon").takeIf { it.startsWith("https://") }
                        val stationId = "rb_$uuid"

                        entities += DiscoveredRadioEntity(
                            stationId = stationId,
                            name = name.take(60),
                            categoryLabel = cat.label,
                            streamUrl = streamUrl,
                            logoUrl = logo,
                            bitrateKbps = bitrate,
                            codec = codec,
                            lastVerifiedOk = true
                        )
                        channels += EntertainmentChannel(
                            id = stationId,
                            title = name.take(60),
                            subtitle = buildString {
                                append("Dinamik Keşif")
                                if (codec.isNotBlank()) append(" • $codec")
                                if (bitrate > 0) append(" ${bitrate}k")
                            },
                            module = MediaModuleType.RADIO,
                            streamUrl = streamUrl,
                            officialWebUrl = obj.optString("homepage").takeIf { it.startsWith("http") },
                            artRes = categoryArtRes(cat),
                            logoUrl = logo,
                            categoryLabel = cat.label,
                            radioCategory = cat,
                            qualityLabel = if (bitrate > 0) "${bitrate}k $codec".trim() else codec.ifBlank { "Canlı" },
                            isLive = true,
                            isDiscovered = true,
                            healthStatus = StreamHealthStatus.UNKNOWN
                        )
                    }
                    if (entities.isNotEmpty()) {
                        dao.upsertDiscoveredRadios(entities)
                    }
                    channels
                }
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("Radyo dizinine ulaşılamadı."))
    }

    fun entityToChannel(entity: DiscoveredRadioEntity): EntertainmentChannel {
        val cat = RadioCategory.entries.firstOrNull { it.label == entity.categoryLabel } ?: RadioCategory.ALL
        return EntertainmentChannel(
            id = entity.stationId,
            title = entity.name,
            subtitle = buildString {
                append("Dinamik Keşif")
                if (entity.codec.isNotBlank()) append(" • ${entity.codec}")
                if (entity.bitrateKbps > 0) append(" ${entity.bitrateKbps}k")
            },
            module = MediaModuleType.RADIO,
            streamUrl = entity.streamUrl,
            artRes = categoryArtRes(cat),
            logoUrl = entity.logoUrl,
            categoryLabel = cat.label,
            radioCategory = cat,
            qualityLabel = if (entity.bitrateKbps > 0) "${entity.bitrateKbps}k ${entity.codec}".trim() else "Canlı",
            isLive = true,
            isDiscovered = true,
            healthStatus = if (entity.lastVerifiedOk) StreamHealthStatus.UNKNOWN else StreamHealthStatus.OFFLINE
        )
    }

    private fun inferCategory(name: String, tags: String): RadioCategory {
        val text = "${name.lowercase()} $tags"
        return when {
            "arabesk" in text || "damar" in text || "fantazi" in text -> RadioCategory.ARABESK
            "sanat" in text || "tsm" in text || "nostalji" in text -> RadioCategory.TSM
            "turku" in text || "türkü" in text || "halk" in text || "thm" in text -> RadioCategory.THM
            "haber" in text || "news" in text || "ekonomi" in text -> RadioCategory.NEWS
            "spor" in text || "sport" in text || "futbol" in text -> RadioCategory.SPORTS
            "rock" in text || "metal" in text -> RadioCategory.ROCK
            "jazz" in text || "caz" in text -> RadioCategory.JAZZ
            "classical" in text || "klasik" in text -> RadioCategory.CLASSICAL
            "electronic" in text || "dance" in text || "club" in text || "house" in text -> RadioCategory.ELECTRONIC
            "slow" in text || "love" in text || "ballad" in text -> RadioCategory.SLOW
            "turkish pop" in text || "türkçe pop" in text || "turkce" in text -> RadioCategory.TURKISH_POP
            "pop" in text || "hit" in text || "top 40" in text -> RadioCategory.FOREIGN_POP
            else -> RadioCategory.TURKISH_POP
        }
    }

    private fun categoryArtRes(cat: RadioCategory): Int = when (cat) {
        RadioCategory.ARABESK, RadioCategory.TSM, RadioCategory.THM -> R.drawable.img_album_anatolian
        RadioCategory.JAZZ, RadioCategory.CLASSICAL, RadioCategory.ELECTRONIC, RadioCategory.SLOW -> R.drawable.img_album_night_drive
        else -> R.drawable.img_album_live_radio
    }
}

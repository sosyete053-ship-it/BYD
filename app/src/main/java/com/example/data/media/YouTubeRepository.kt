package com.example.data.media

import com.example.BuildConfig
import com.example.data.local.CockpitDao
import com.example.data.local.YouTubeCacheEntity
import com.example.data.local.YouTubeSearchHistoryEntity
import com.example.data.model.YouTubeCategory
import com.example.data.model.YouTubeItem
import com.example.data.model.YouTubeResultState
import com.example.data.model.YouTubeSearchType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val CACHE_TTL_MS = 30 * 60 * 1000L // 30 min quota-saving cache

/**
 * Official YouTube Data API v3 repository.
 * Supports:
 * 1) Recommended secure server proxy via BuildConfig.YOUTUBE_PROXY_URL (no key in APK)
 * 2) Direct testing via BuildConfig.YOUTUBE_API_KEY (injected from AI Studio Secrets)
 *
 * Strictly caches results in Room to preserve API quota and never fabricates fake videos.
 */
class YouTubeRepository(private val dao: CockpitDao) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val proxyUrl: String
        get() {
            val raw = BuildConfig.YOUTUBE_PROXY_URL.trim().trimEnd('/')
            return if (raw.startsWith("https://") && !raw.contains("your-proxy.example.com")) raw else ""
        }

    private val apiKey: String
        get() {
            val raw = BuildConfig.YOUTUBE_API_KEY.trim()
            return if (raw.isNotBlank() && !raw.startsWith("MY_") && !raw.contains("DEFAULT_VALUE", ignoreCase = true)) {
                raw
            } else {
                ""
            }
        }

    fun isConfigured(): Boolean = proxyUrl.isNotBlank() || apiKey.isNotBlank()

    fun configurationSummary(): String = when {
        proxyUrl.isNotBlank() -> "Güvenli Sunucu Proxy Etkin ($proxyUrl)"
        apiKey.isNotBlank() -> "YouTube Data API v3 Anahtarı Etkin (Secrets)"
        else -> "YouTube Data API v3 yapılandırılmadı"
    }

    suspend fun fetchByCategory(
        category: YouTubeCategory,
        searchType: YouTubeSearchType = YouTubeSearchType.VIDEO
    ): YouTubeResultState = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext notConfiguredState()
        }
        val cacheKey = "cat_${category.name}_${searchType.name}"
        getCachedItems(cacheKey)?.let {
            return@withContext YouTubeResultState.Success(it, fromCache = true)
        }

        val url = if (searchType == YouTubeSearchType.VIDEO && (category == YouTubeCategory.TRENDING || category == YouTubeCategory.POPULAR)) {
            buildEndpoint(
                path = "videos",
                params = mapOf(
                    "part" to "snippet,statistics",
                    "chart" to "mostPopular",
                    "regionCode" to "TR",
                    "hl" to "tr",
                    "maxResults" to "20"
                )
            )
        } else {
            val params = mutableMapOf(
                "part" to "snippet",
                "q" to category.defaultQuery,
                "type" to searchType.apiType,
                "regionCode" to "TR",
                "relevanceLanguage" to "tr",
                "safeSearch" to "moderate",
                "maxResults" to "20"
            )
            if (searchType == YouTubeSearchType.VIDEO && category.videoCategoryId != null) {
                params["videoCategoryId"] = category.videoCategoryId
            }
            buildEndpoint("search", params)
        }

        executeAndCache(cacheKey, url, searchType)
    }

    suspend fun search(
        query: String,
        searchType: YouTubeSearchType = YouTubeSearchType.VIDEO,
        musicOnly: Boolean = false
    ): YouTubeResultState = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext YouTubeResultState.Idle
        dao.upsertYouTubeSearch(YouTubeSearchHistoryEntity(clean))

        if (!isConfigured()) {
            return@withContext notConfiguredState()
        }

        val cacheKey = "q_${clean.lowercase()}_${searchType.name}_$musicOnly"
        getCachedItems(cacheKey)?.let {
            return@withContext YouTubeResultState.Success(it, fromCache = true)
        }

        val params = mutableMapOf(
            "part" to "snippet",
            "q" to clean,
            "type" to searchType.apiType,
            "regionCode" to "TR",
            "relevanceLanguage" to "tr",
            "safeSearch" to "moderate",
            "maxResults" to "20"
        )
        if (musicOnly && searchType == YouTubeSearchType.VIDEO) {
            params["videoCategoryId"] = "10"
        }
        val url = buildEndpoint("search", params)
        executeAndCache(cacheKey, url, searchType)
    }

    private fun buildEndpoint(path: String, params: Map<String, String>): String {
        val queryParts = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return if (proxyUrl.isNotBlank()) {
            "$proxyUrl/youtube/v3/$path?$queryParts"
        } else {
            "https://www.googleapis.com/youtube/v3/$path?$queryParts&key=${URLEncoder.encode(apiKey, "UTF-8")}"
        }
    }

    private suspend fun executeAndCache(
        cacheKey: String,
        url: String,
        fallbackType: YouTubeSearchType
    ): YouTubeResultState {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "BYD-Smart-Cockpit/2.0 (Android)")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val reason = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code}"
                    return@use YouTubeResultState.Error("YouTube API hatası: $reason")
                }
                val parsed = parseItems(body, fallbackType)
                saveCache(cacheKey, parsed)
                YouTubeResultState.Success(parsed, fromCache = false)
            }
        }.getOrElse { err ->
            YouTubeResultState.Error(err.localizedMessage ?: "YouTube API bağlantı hatası.")
        }
    }

    private fun parseItems(rawJson: String, fallbackType: YouTubeSearchType): List<YouTubeItem> {
        val root = JSONObject(rawJson)
        val items = root.optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<YouTubeItem>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val snippet = obj.optJSONObject("snippet") ?: continue
            val idNode = obj.opt("id")
            val (itemId, itemType) = when (idNode) {
                is String -> idNode to YouTubeSearchType.VIDEO
                is JSONObject -> {
                    when {
                        idNode.has("videoId") -> idNode.optString("videoId") to YouTubeSearchType.VIDEO
                        idNode.has("channelId") -> idNode.optString("channelId") to YouTubeSearchType.CHANNEL
                        idNode.has("playlistId") -> idNode.optString("playlistId") to YouTubeSearchType.PLAYLIST
                        else -> "" to fallbackType
                    }
                }
                else -> "" to fallbackType
            }
            if (itemId.isBlank()) continue
            val thumbs = snippet.optJSONObject("thumbnails")
            val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
                ?: thumbs?.optJSONObject("medium")?.optString("url")
                ?: thumbs?.optJSONObject("default")?.optString("url")
            val viewCount = obj.optJSONObject("statistics")?.optString("viewCount")
                ?.toLongOrNull()?.let { formatCompactViews(it) }

            result += YouTubeItem(
                id = itemId,
                title = decodeHtmlEntities(snippet.optString("title")),
                channelTitle = decodeHtmlEntities(snippet.optString("channelTitle")),
                thumbnailUrl = thumbUrl?.takeIf { it.startsWith("http") },
                itemType = itemType,
                publishedAt = snippet.optString("publishedAt").take(10),
                viewCountLabel = viewCount
            )
        }
        return result
    }

    private suspend fun getCachedItems(cacheKey: String): List<YouTubeItem>? {
        val cached = dao.getYouTubeCache(cacheKey) ?: return null
        if (System.currentTimeMillis() - cached.cachedAt > CACHE_TTL_MS) return null
        return runCatching {
            val arr = JSONArray(cached.payloadJson)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                YouTubeItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    channelTitle = o.getString("channelTitle"),
                    thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() && it != "null" },
                    itemType = YouTubeSearchType.valueOf(o.getString("itemType")),
                    publishedAt = o.optString("publishedAt"),
                    viewCountLabel = o.optString("viewCountLabel").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }.getOrNull()
    }

    private suspend fun saveCache(cacheKey: String, items: List<YouTubeItem>) {
        val arr = JSONArray()
        items.forEach { it ->
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("channelTitle", it.channelTitle)
                put("thumbnailUrl", it.thumbnailUrl ?: "")
                put("itemType", it.itemType.name)
                put("publishedAt", it.publishedAt)
                put("viewCountLabel", it.viewCountLabel ?: "")
            })
        }
        dao.putYouTubeCache(YouTubeCacheEntity(cacheKey, arr.toString(), System.currentTimeMillis()))
        dao.pruneYouTubeCache(System.currentTimeMillis() - 6 * CACHE_TTL_MS)
    }

    private fun notConfiguredState() = YouTubeResultState.NotConfigured(
        "Uygulama içi YouTube araması ve trend listeleri için Google Cloud'da YouTube Data API v3 etkinleştirilip " +
            "AI Studio Secrets paneline YOUTUBE_API_KEY (veya önerilen güvenli backend için YOUTUBE_PROXY_URL) eklenmelidir. " +
            "Şu anda aramalarınızı doğrudan resmî YouTube uygulamasında açabilirsiniz."
    )

    private fun formatCompactViews(count: Long): String = when {
        count >= 1_000_000 -> String.format("%.1fM görüntüleme", count / 1_000_000.0)
        count >= 1_000 -> "${count / 1_000}B görüntüleme"
        else -> "$count görüntüleme"
    }

    private fun decodeHtmlEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}

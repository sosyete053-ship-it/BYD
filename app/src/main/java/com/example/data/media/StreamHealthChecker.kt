package com.example.data.media

import com.example.data.model.EntertainmentChannel
import com.example.data.model.StreamHealthStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class StreamCheckResult(
    val channelId: String,
    val status: StreamHealthStatus,
    val resolvedUrl: String?,
    val detail: String
)

/**
 * Verifies live HTTP reachability for HLS (.m3u8), Icecast/Shoutcast audio, and .pls playlists.
 * Never marks unreachable or error-returning URLs as ONLINE.
 */
class StreamHealthChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val userAgent = "BYD-Smart-Cockpit-Media/2.0 (Android; Media3)"

    suspend fun resolvePlaylistUrlIfNeeded(rawUrl: String): String = withContext(Dispatchers.IO) {
        if (!rawUrl.lowercase().endsWith(".pls")) return@withContext rawUrl
        runCatching {
            val req = Request.Builder()
                .url(rawUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use rawUrl
                val body = resp.body?.string().orEmpty()
                body.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.startsWith("File1=", ignoreCase = true) }
                    ?.substringAfter("=")
                    ?.trim()
                    ?.takeIf { it.startsWith("http") }
                    ?: rawUrl
            }
        }.getOrDefault(rawUrl)
    }

    suspend fun checkChannel(channel: EntertainmentChannel): StreamCheckResult = withContext(Dispatchers.IO) {
        val rawUrl = channel.streamUrl
        if (rawUrl.isNullOrBlank()) {
            return@withContext StreamCheckResult(
                channelId = channel.id,
                status = StreamHealthStatus.EXTERNAL_ONLY,
                resolvedUrl = null,
                detail = channel.healthDetail ?: "Resmî uygulama veya web sitesi üzerinden açılır."
            )
        }
        val targetUrl = resolvePlaylistUrlIfNeeded(rawUrl)
        runCatching {
            val req = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", userAgent)
                .header("Icy-MetaData", "1")
                .header("Range", "bytes=0-1024")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val code = resp.code
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val icyName = resp.header("icy-name")
                val ok = resp.isSuccessful || code == 206 || code == 200
                if (!ok) {
                    return@use StreamCheckResult(
                        channelId = channel.id,
                        status = StreamHealthStatus.OFFLINE,
                        resolvedUrl = targetUrl,
                        detail = "HTTP $code — yayın şu an erişilemiyor"
                    )
                }
                val isHls = targetUrl.lowercase().contains(".m3u8") ||
                    contentType.contains("mpegurl") ||
                    contentType.contains("vnd.apple")
                val isAudio = contentType.contains("audio") ||
                    contentType.contains("octet-stream") ||
                    contentType.contains("icy") ||
                    icyName != null

                if (isHls) {
                    val sample = resp.body?.source()?.let { src ->
                        src.request(512)
                        src.buffer.snapshot().utf8()
                    }.orEmpty()
                    if (sample.contains("#EXTM3U") || sample.contains("#EXTINF") || sample.contains("#EXT-X-")) {
                        return@use StreamCheckResult(
                            channelId = channel.id,
                            status = StreamHealthStatus.ONLINE,
                            resolvedUrl = targetUrl,
                            detail = "HLS canlı doğrulandı"
                        )
                    }
                    return@use StreamCheckResult(
                        channelId = channel.id,
                        status = StreamHealthStatus.OFFLINE,
                        resolvedUrl = targetUrl,
                        detail = "Geçersiz HLS yanıtı (coğrafi kısıt veya token)"
                    )
                }

                if (isAudio || contentType.contains("video")) {
                    val br = resp.header("icy-br")?.let { " • ${it}kbps" }.orEmpty()
                    return@use StreamCheckResult(
                        channelId = channel.id,
                        status = StreamHealthStatus.ONLINE,
                        resolvedUrl = targetUrl,
                        detail = "Akış aktif$br"
                    )
                }

                // Some Icecast servers return text/html error page with 200 OK
                if (contentType.contains("text/html")) {
                    return@use StreamCheckResult(
                        channelId = channel.id,
                        status = StreamHealthStatus.OFFLINE,
                        resolvedUrl = targetUrl,
                        detail = "Akış yerine HTML sayfası döndü"
                    )
                }

                StreamCheckResult(
                    channelId = channel.id,
                    status = StreamHealthStatus.ONLINE,
                    resolvedUrl = targetUrl,
                    detail = "HTTP $code aktif"
                )
            }
        }.getOrElse { err ->
            StreamCheckResult(
                channelId = channel.id,
                status = StreamHealthStatus.OFFLINE,
                resolvedUrl = targetUrl,
                detail = err.localizedMessage?.take(60) ?: "Bağlantı zaman aşımı"
            )
        }
    }

    suspend fun verifyBatch(
        channels: List<EntertainmentChannel>,
        maxConcurrency: Int = 5
    ): Map<String, StreamCheckResult> = coroutineScope {
        val semaphore = Semaphore(maxConcurrency)
        channels.map { ch ->
            async {
                semaphore.withPermit { ch.id to checkChannel(ch) }
            }
        }.awaitAll().toMap()
    }
}

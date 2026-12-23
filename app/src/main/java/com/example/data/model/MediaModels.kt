package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class StreamHealthStatus(val label: String) {
    UNKNOWN("Doğrulanmadı"),
    CHECKING("Kontrol ediliyor"),
    ONLINE("Canlı Doğrulandı"),
    OFFLINE("Ulaşılamıyor"),
    EXTERNAL_ONLY("Resmî Sitede İzle")
}

enum class RadioCategory(val label: String) {
    ALL("Tümü"),
    TURKISH_POP("Türkçe Pop"),
    FOREIGN_POP("Yabancı Pop"),
    ROCK("Rock"),
    SLOW("Slow"),
    ARABESK("Arabesk"),
    TSM("Türk Sanat Müziği"),
    THM("Türk Halk Müziği"),
    NEWS("Haber"),
    SPORTS("Spor"),
    JAZZ("Caz"),
    ELECTRONIC("Elektronik"),
    CLASSICAL("Klasik Müzik")
}

enum class TvCategory(val label: String) {
    ALL("Tümü"),
    NATIONAL("Ulusal TV"),
    NEWS("Haber"),
    SPORTS("Spor"),
    DOCUMENTARY("Belgesel"),
    MUSIC_TV("Müzik TV"),
    CULTURE("Kültür & Sanat"),
    INTERNATIONAL("Uluslararası")
}

enum class YouTubeCategory(val label: String, val videoCategoryId: String?, val defaultQuery: String) {
    TRENDING("Trend", null, "Türkiye gündem"),
    POPULAR("Popüler", null, "popüler türkçe"),
    MUSIC("Müzik", "10", "türkçe müzik"),
    NEWS("Haber", "25", "türkiye haber canlı"),
    AUTO("Otomobil", "2", "BYD Seal U DM-i inceleme"),
    TECH("Teknoloji", "28", "teknoloji inceleme türkçe"),
    SPORTS("Spor", "17", "spor özet türkiye"),
    ENTERTAINMENT("Eğlence", "24", "eğlence türkçe"),
    DOCUMENTARY("Belgesel", "27", "belgesel türkçe"),
    KIDS("Çocuk", null, "çocuk çizgi film türkçe")
}

enum class YouTubeSearchType(val label: String, val apiType: String) {
    VIDEO("Videolar", "video"),
    CHANNEL("Kanallar", "channel"),
    PLAYLIST("Listeler", "playlist")
}

enum class MediaHubTab(val label: String) {
    RADIO("Radyo"),
    LIVE_TV("Canlı TV"),
    YOUTUBE("YouTube"),
    YOUTUBE_MUSIC("YT Music"),
    FAVORITES("Favorilerim"),
    RECENT("Son Dinlenenler")
}

data class YouTubeItem(
    val id: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String?,
    val itemType: YouTubeSearchType,
    val publishedAt: String = "",
    val viewCountLabel: String? = null,
    val durationLabel: String? = null
) {
    val externalUrl: String
        get() = when (itemType) {
            YouTubeSearchType.VIDEO -> "https://www.youtube.com/watch?v=$id"
            YouTubeSearchType.CHANNEL -> "https://www.youtube.com/channel/$id"
            YouTubeSearchType.PLAYLIST -> "https://www.youtube.com/playlist?list=$id"
        }
}

sealed interface YouTubeResultState {
    data object Idle : YouTubeResultState
    data object Loading : YouTubeResultState
    data class NotConfigured(val reason: String) : YouTubeResultState
    data class Success(val items: List<YouTubeItem>, val fromCache: Boolean) : YouTubeResultState
    data class Error(val message: String) : YouTubeResultState
}

data class EntertainmentChannel(
    val id: String,
    val title: String,
    val subtitle: String,
    val module: MediaModuleType,
    val streamUrl: String?,
    val externalPackage: String? = null,
    val externalUrl: String? = null,
    val officialWebUrl: String? = null,
    @DrawableRes val artRes: Int = R.drawable.img_album_live_radio,
    val logoUrl: String? = null,
    val categoryLabel: String = "",
    val radioCategory: RadioCategory = RadioCategory.ALL,
    val tvCategory: TvCategory = TvCategory.ALL,
    val qualityLabel: String = "",
    val isVideo: Boolean = false,
    val isLive: Boolean = false,
    val isDiscovered: Boolean = false,
    val healthStatus: StreamHealthStatus = StreamHealthStatus.UNKNOWN,
    val healthDetail: String? = null
) {
    fun toLegacyMediaChannel(): MediaChannel = MediaChannel(
        id = id,
        title = title,
        subtitle = if (categoryLabel.isNotBlank()) "$categoryLabel • $subtitle" else subtitle,
        module = module,
        streamUrl = streamUrl,
        externalPackage = externalPackage,
        externalUrl = externalUrl ?: officialWebUrl,
        artRes = artRes,
        isVideo = isVideo,
        isLive = isLive
    )
}

data class UnifiedMediaPlaybackState(
    val currentChannel: EntertainmentChannel,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isReconnecting: Boolean = false,
    val reconnectAttempt: Int = 0,
    val icyTitle: String? = null,
    val errorMessage: String? = null,
    val volumePercent: Int = 65,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isDrivingVideoLocked: Boolean = false,
    val networkAvailable: Boolean = true
)

package com.example.media

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.example.data.local.CockpitDatabase
import com.example.data.media.MediaPlaybackManager
import com.example.data.model.EntertainmentChannel
import com.example.data.model.MediaModuleType
import com.example.data.model.StreamHealthStatus
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val ROOT_ID = "byd_root"
private const val FOLDER_FAVORITES = "folder_favorites"
private const val FOLDER_RADIOS = "folder_radios"
private const val FOLDER_RECENT = "folder_recent"

/**
 * Official Android Auto Media3 MediaLibraryService.
 * Strictly exposes SAFE AUDIO-ONLY media (Internet Radio, Favorites, Recent audio).
 * Never exposes YouTube or Live TV video playback on Android Auto.
 */
@OptIn(UnstableApi::class)
class BydMediaLibraryService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var playbackManager: MediaPlaybackManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        playbackManager = MediaPlaybackManager.getInstance(this)
        val dao = CockpitDatabase.getInstance(this).dao()

        val callback = object : MediaLibrarySession.Callback {
            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val root = MediaItem.Builder()
                    .setMediaId(ROOT_ID)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("BYD Smart Cockpit Medya")
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .build()
                    )
                    .build()
                return Futures.immediateFuture(LibraryResult.ofItem(root, params))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
                serviceScope.launch {
                    runCatching {
                        val items = when (parentId) {
                            ROOT_ID -> listOf(
                                folderItem(FOLDER_FAVORITES, "Favori Radyolar"),
                                folderItem(FOLDER_RADIOS, "Türkiye İnternet Radyoları"),
                                folderItem(FOLDER_RECENT, "Son Dinlenenler")
                            )
                            FOLDER_FAVORITES -> {
                                val favIds = dao.getFavoriteStationsOnce().map { it.stationId }.toSet()
                                safeAudioChannels()
                                    .filter { it.id in favIds }
                                    .map { toPlayableMediaItem(it) }
                            }
                            FOLDER_RADIOS -> {
                                safeAudioChannels().map { toPlayableMediaItem(it) }
                            }
                            FOLDER_RECENT -> {
                                val recentIds = dao.getRecentMediaOnce()
                                    .filter { it.moduleType == MediaModuleType.RADIO.name }
                                    .map { it.itemId }
                                val byId = safeAudioChannels().associateBy { it.id }
                                recentIds.mapNotNull { byId[it] }.map { toPlayableMediaItem(it) }
                            }
                            else -> emptyList()
                        }
                        LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
                    }.onSuccess { result ->
                        future.set(result)
                    }.onFailure { err ->
                        future.setException(err)
                    }
                }
                return future
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val byId = safeAudioChannels().associateBy { it.id }
                val updated = mediaItems.mapNotNull { req ->
                    val ch = byId[req.mediaId] ?: return@mapNotNull null
                    val url = ch.streamUrl ?: return@mapNotNull null
                    req.buildUpon()
                        .setUri(url)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(ch.title)
                                .setArtist(ch.categoryLabel.ifBlank { ch.subtitle })
                                .setArtworkUri(ch.logoUrl?.let { Uri.parse(it) })
                                .setIsPlayable(true)
                                .build()
                        )
                        .build()
                }.toMutableList()
                return Futures.immediateFuture(updated)
            }
        }

        mediaLibrarySession = MediaLibrarySession.Builder(this, playbackManager.exoPlayer, callback)
            .build()
    }

    private fun safeAudioChannels(): List<EntertainmentChannel> =
        playbackManager.catalogChannels.value.filter {
            it.module == MediaModuleType.RADIO &&
                !it.isVideo &&
                !it.streamUrl.isNullOrBlank() &&
                it.healthStatus != StreamHealthStatus.OFFLINE
        }

    private fun folderItem(id: String, title: String): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setIsBrowsable(true)
                .setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
                .build()
        )
        .build()

    private fun toPlayableMediaItem(ch: EntertainmentChannel): MediaItem = MediaItem.Builder()
        .setMediaId(ch.id)
        .setUri(ch.streamUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(ch.title)
                .setArtist(ch.categoryLabel.ifBlank { ch.subtitle })
                .setArtworkUri(ch.logoUrl?.let { Uri.parse(it) })
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .build()
        )
        .build()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession

    override fun onDestroy() {
        mediaLibrarySession?.release()
        mediaLibrarySession = null
        super.onDestroy()
    }
}

package com.example.data.media

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.KeyEvent
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.model.EntertainmentChannel
import com.example.data.model.MediaModuleType
import com.example.data.model.StreamHealthStatus
import com.example.data.model.UnifiedMediaPlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MediaPlaybackManager"
private const val YTM_PACKAGE = "com.google.android.apps.youtube.music"
private const val YT_PACKAGE = "com.google.android.youtube"

/**
 * Shared singleton Media3 ExoPlayer + audio focus + ICY metadata + network monitor +
 * auto-reconnect playback manager used by BOTH the Compose cockpit UI and the
 * official Android Auto MediaLibraryService.
 */
@OptIn(UnstableApi::class)
class MediaPlaybackManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val healthChecker = StreamHealthChecker()

    private var focusRequest: AudioFocusRequest? = null
    private var reconnectJob: Job? = null
    private var onChannelPlayedCallback: ((EntertainmentChannel) -> Unit)? = null

    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("BYD-Smart-Cockpit-Media/2.0 (Android; Media3)")
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(8_000)
        .setReadTimeoutMs(12_000)
        .setDefaultRequestProperties(mapOf("Icy-MetaData" to "1"))

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 6_000,
            /* maxBufferMs = */ 30_000,
            /* bufferForPlaybackMs = */ 1_500,
            /* bufferForPlaybackAfterRebufferMs = */ 3_000
        )
        .build()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
        .setLoadControl(loadControl)
        .setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            /* handleAudioFocus = */ false
        )
        .build()

    private val _catalogChannels = MutableStateFlow<List<EntertainmentChannel>>(
        TurkishMediaCatalog.radioStations + TurkishMediaCatalog.tvChannels
    )
    val catalogChannels: StateFlow<List<EntertainmentChannel>> = _catalogChannels.asStateFlow()

    private val _healthCheckRunning = MutableStateFlow(false)
    val healthCheckRunning: StateFlow<Boolean> = _healthCheckRunning.asStateFlow()

    private val _state = MutableStateFlow(
        UnifiedMediaPlaybackState(
            currentChannel = TurkishMediaCatalog.radioStations.first(),
            volumePercent = getSystemMediaVolumePercent(),
            networkAvailable = checkNetworkConnected()
        )
    )
    val state: StateFlow<UnifiedMediaPlaybackState> = _state.asStateFlow()

    private val resolvedUrlCache = mutableMapOf<String, String>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _state.update { it.copy(networkAvailable = true) }
        }

        override fun onLost(network: Network) {
            _state.update { it.copy(networkAvailable = checkNetworkConnected()) }
        }
    }

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update {
                    it.copy(
                        isPlaying = isPlaying,
                        isBuffering = if (isPlaying) false else it.isBuffering,
                        isReconnecting = if (isPlaying) false else it.isReconnecting,
                        reconnectAttempt = if (isPlaying) 0 else it.reconnectAttempt,
                        errorMessage = if (isPlaying) null else it.errorMessage
                    )
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.update {
                    it.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    )
                }
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                // Only surface real ICY/stream metadata provided by the broadcaster
                val artist = mediaMetadata.artist?.toString()?.trim().orEmpty()
                val title = mediaMetadata.title?.toString()?.trim().orEmpty()
                val combined = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" - ")
                if (combined.isNotBlank() && combined != _state.value.currentChannel.title) {
                    _state.update { it.copy(icyTitle = combined) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback error on ${_state.value.currentChannel.title}: ${error.errorCodeName}", error)
                val ch = _state.value.currentChannel
                if (ch.isLive && _state.value.networkAvailable && _state.value.reconnectAttempt < 3) {
                    scheduleReconnect(ch)
                } else {
                    markChannelHealth(ch.id, StreamHealthStatus.OFFLINE, "Yayın hatası: ${error.errorCodeName}")
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            isReconnecting = false,
                            errorMessage = "Yayın başlatılamadı (${error.errorCodeName}). Bağlantı geçici olarak çevrimdışı işaretlendi."
                        )
                    }
                }
            }
        })

        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(req, networkCallback)
        }
    }

    fun setOnChannelPlayedListener(listener: (EntertainmentChannel) -> Unit) {
        onChannelPlayedCallback = listener
    }

    fun updateDiscoveredRadios(extraRadios: List<EntertainmentChannel>) {
        val baseIds = (TurkishMediaCatalog.radioStations + TurkishMediaCatalog.tvChannels).map { it.id }.toSet()
        val existingHealth = _catalogChannels.value.associate { it.id to (it.healthStatus to it.healthDetail) }
        val filteredExtras = extraRadios.filter { it.id !in baseIds && !it.streamUrl.isNullOrBlank() }
        val merged = (TurkishMediaCatalog.radioStations + filteredExtras + TurkishMediaCatalog.tvChannels).map { ch ->
            val prev = existingHealth[ch.id]
            if (prev != null && ch.healthStatus == StreamHealthStatus.UNKNOWN) {
                ch.copy(healthStatus = prev.first, healthDetail = prev.second)
            } else ch
        }
        _catalogChannels.value = merged
    }

    fun verifyAllStreamsAsync(onlyModule: MediaModuleType? = null) {
        if (_healthCheckRunning.value) return
        if (!checkNetworkConnected()) {
            _state.update { it.copy(networkAvailable = false) }
            return
        }
        scope.launch {
            _healthCheckRunning.value = true
            val targets = _catalogChannels.value.filter {
                it.streamUrl != null && (onlyModule == null || it.module == onlyModule)
            }
            _catalogChannels.update { list ->
                list.map { ch ->
                    if (targets.any { it.id == ch.id }) ch.copy(healthStatus = StreamHealthStatus.CHECKING)
                    else ch
                }
            }
            val results = healthChecker.verifyBatch(targets, maxConcurrency = 5)
            results.values.forEach { r ->
                if (!r.resolvedUrl.isNullOrBlank()) resolvedUrlCache[r.channelId] = r.resolvedUrl
            }
            _catalogChannels.update { list ->
                list.map { ch ->
                    val r = results[ch.id]
                    if (r != null) ch.copy(healthStatus = r.status, healthDetail = r.detail)
                    else ch
                }
            }
            // Refresh currentChannel status badge if part of verified batch
            val curResult = results[_state.value.currentChannel.id]
            if (curResult != null) {
                _state.update {
                    it.copy(
                        currentChannel = it.currentChannel.copy(
                            healthStatus = curResult.status,
                            healthDetail = curResult.detail
                        )
                    )
                }
            }
            _healthCheckRunning.value = false
        }
    }

    private fun markChannelHealth(channelId: String, status: StreamHealthStatus, detail: String) {
        _catalogChannels.update { list ->
            list.map { ch ->
                if (ch.id == channelId) ch.copy(healthStatus = status, healthDetail = detail)
                else ch
            }
        }
        if (_state.value.currentChannel.id == channelId) {
            _state.update {
                it.copy(
                    currentChannel = it.currentChannel.copy(healthStatus = status, healthDetail = detail)
                )
            }
        }
    }

    private fun scheduleReconnect(channel: EntertainmentChannel) {
        reconnectJob?.cancel()
        val nextAttempt = _state.value.reconnectAttempt + 1
        _state.update {
            it.copy(
                isReconnecting = true,
                isBuffering = true,
                reconnectAttempt = nextAttempt,
                errorMessage = "Bağlantı koptu — yeniden bağlanılıyor ($nextAttempt/3)..."
            )
        }
        reconnectJob = scope.launch {
            delay(1_800L * nextAttempt)
            startStreamInternal(channel, isRetry = true)
        }
    }

    fun selectAndPlay(channel: EntertainmentChannel) {
        reconnectJob?.cancel()
        _state.update {
            it.copy(
                currentChannel = channel,
                icyTitle = null,
                errorMessage = null,
                isReconnecting = false,
                reconnectAttempt = 0,
                isBuffering = !channel.streamUrl.isNullOrBlank(),
                isPlaying = false
            )
        }
        onChannelPlayedCallback?.invoke(channel)

        if (channel.streamUrl.isNullOrBlank()) {
            exoPlayer.stop()
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = channel.healthDetail
                        ?: "${channel.module.label} resmî uygulaması veya web sitesi üzerinden açılır."
                )
            }
            return
        }
        if (!checkNetworkConnected()) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    networkAvailable = false,
                    errorMessage = "İnternet bağlantısı yok. Çevrimdışı modda yayın açılamıyor."
                )
            }
            return
        }
        scope.launch { startStreamInternal(channel, isRetry = false) }
    }

    private suspend fun startStreamInternal(channel: EntertainmentChannel, isRetry: Boolean) {
        val rawUrl = channel.streamUrl ?: return
        val resolved = resolvedUrlCache[channel.id]
            ?: healthChecker.resolvePlaylistUrlIfNeeded(rawUrl).also { resolvedUrlCache[channel.id] = it }

        requestAudioFocus()
        runCatching {
            val metadata = MediaMetadata.Builder()
                .setTitle(channel.title)
                .setArtist(channel.categoryLabel.ifBlank { channel.subtitle })
                .setArtworkUri(channel.logoUrl?.let { Uri.parse(it) })
                .build()
            val mediaItem = MediaItem.Builder()
                .setMediaId(channel.id)
                .setUri(resolved)
                .setMediaMetadata(metadata)
                .build()
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            if (!isRetry) {
                markChannelHealth(channel.id, StreamHealthStatus.ONLINE, "Oynatılıyor")
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed to start stream ${channel.title}", err)
            markChannelHealth(channel.id, StreamHealthStatus.OFFLINE, "Akış hatası")
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Akış hatası: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                )
            }
        }
    }

    fun togglePlayPause() {
        val st = _state.value
        if (st.currentChannel.streamUrl.isNullOrBlank()) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            _state.update { it.copy(isPlaying = !it.isPlaying, errorMessage = null) }
            return
        }
        if (exoPlayer.isPlaying) {
            reconnectJob?.cancel()
            exoPlayer.pause()
        } else {
            requestAudioFocus()
            if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
                selectAndPlay(st.currentChannel)
            } else {
                exoPlayer.play()
            }
        }
    }

    fun pause() {
        reconnectJob?.cancel()
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else if (_state.value.currentChannel.streamUrl.isNullOrBlank()) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
            _state.update { it.copy(isPlaying = false) }
        }
    }

    fun playNext() {
        val playable = _catalogChannels.value.filter {
            it.module == _state.value.currentChannel.module &&
                !it.streamUrl.isNullOrBlank() &&
                it.healthStatus != StreamHealthStatus.OFFLINE
        }.ifEmpty {
            _catalogChannels.value.filter { !it.streamUrl.isNullOrBlank() }
        }
        if (playable.isEmpty()) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            return
        }
        val idx = playable.indexOfFirst { it.id == _state.value.currentChannel.id }
        val next = playable[(idx + 1).mod(playable.size)]
        selectAndPlay(next)
    }

    fun playPrevious() {
        val playable = _catalogChannels.value.filter {
            it.module == _state.value.currentChannel.module &&
                !it.streamUrl.isNullOrBlank() &&
                it.healthStatus != StreamHealthStatus.OFFLINE
        }.ifEmpty {
            _catalogChannels.value.filter { !it.streamUrl.isNullOrBlank() }
        }
        if (playable.isEmpty()) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            return
        }
        val idx = playable.indexOfFirst { it.id == _state.value.currentChannel.id }
        val prev = playable[(idx - 1).mod(playable.size)]
        selectAndPlay(prev)
    }

    fun findRadioByFuzzyName(query: String): EntertainmentChannel? {
        val normalized = normalizeTr(query)
        if (normalized.isBlank()) return null
        val radios = _catalogChannels.value.filter { it.module == MediaModuleType.RADIO }
        return radios.firstOrNull { normalizeTr(it.title) == normalized }
            ?: radios.firstOrNull { normalizeTr(it.title).contains(normalized) || normalized.contains(normalizeTr(it.title)) }
            ?: radios.firstOrNull {
                val words = normalized.split(" ").filter { it.length >= 3 }
                words.isNotEmpty() && words.all { w -> normalizeTr(it.title).contains(w) }
            }
    }

    fun updateDrivingVideoLock(locked: Boolean) {
        _state.update { it.copy(isDrivingVideoLocked = locked) }
    }

    fun setVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((clamped / 100.0) * max).toInt().coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        _state.update { it.copy(volumePercent = clamped) }
    }

    fun isYouTubeMusicInstalled(): Boolean = isPackageInstalled(YTM_PACKAGE)
    fun isYouTubeInstalled(): Boolean = isPackageInstalled(YT_PACKAGE)

    private fun isPackageInstalled(pkg: String): Boolean {
        return runCatching {
            appContext.packageManager.getLaunchIntentForPackage(pkg) != null
        }.getOrDefault(false)
    }

    fun openYouTubeMusic(searchQuery: String? = null, targetUrl: String? = null): String {
        val url = when {
            !searchQuery.isNullOrBlank() -> "https://music.youtube.com/search?q=${Uri.encode(searchQuery)}"
            !targetUrl.isNullOrBlank() -> targetUrl
            else -> "https://music.youtube.com/"
        }
        return if (isYouTubeMusicInstalled()) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage(YTM_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                appContext.startActivity(intent)
                "YouTube Music açılıyor..."
            }.getOrElse {
                openUrlFallback(url, "YouTube Music")
            }
        } else {
            openUrlFallback(url, "YouTube Music Web")
        }
    }

    fun installYouTubeMusicFromStore(): String {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$YTM_PACKAGE")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(market)
            "Google Play Store'da YouTube Music açılıyor."
        }.getOrElse {
            openUrlFallback("https://play.google.com/store/apps/details?id=$YTM_PACKAGE", "Play Store")
        }
    }

    fun openYouTubeOfficial(url: String?, searchQuery: String? = null): String {
        val target = when {
            !url.isNullOrBlank() -> url
            !searchQuery.isNullOrBlank() -> "https://www.youtube.com/results?search_query=${Uri.encode(searchQuery)}"
            else -> "https://www.youtube.com/"
        }
        if (isYouTubeInstalled()) {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                setPackage(YT_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching { appContext.startActivity(appIntent) }.isSuccess
            if (opened) return "Resmî YouTube uygulamasında açılıyor."
        }
        return openUrlFallback(target, "YouTube")
    }

    fun openOfficialWebUrl(url: String, label: String): String = openUrlFallback(url, label)

    fun dispatchExternalMediaTransport(keyCode: Int) {
        dispatchMediaKey(keyCode)
    }

    private fun openUrlFallback(url: String, label: String): String {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            "$label tarayıcıda açılıyor."
        }.getOrElse {
            "$label açılamadı: uygun uygulama bulunamadı."
        }
    }

    private fun getSystemMediaVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur * 100.0) / max).toInt().coerceIn(0, 100)
    }

    private fun checkNetworkConnected(): Boolean {
        val net = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun dispatchMediaKey(keyCode: Int) {
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun requestAudioFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        exoPlayer.pause()
                    }
                }.build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
    }

    private fun normalizeTr(input: String): String = input.lowercase()
        .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i')
        .replace('ö', 'o').replace('ş', 's').replace('ü', 'u')
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun releasePlayerOnlyIfNeeded() {
        // Keep singleton alive for MediaLibraryService / Android Auto background audio
    }

    fun release() {
        reconnectJob?.cancel()
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        focusRequest?.let { req ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioManager.abandonAudioFocusRequest(req)
            }
        }
        exoPlayer.release()
    }

    companion object {
        @Volatile
        private var INSTANCE: MediaPlaybackManager? = null

        fun getInstance(context: Context): MediaPlaybackManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MediaPlaybackManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

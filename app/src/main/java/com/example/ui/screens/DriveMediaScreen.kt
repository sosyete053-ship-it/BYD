package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.local.FavoriteStationEntity
import com.example.data.local.RecentMediaEntity
import com.example.data.local.YouTubeSearchHistoryEntity
import com.example.data.model.EntertainmentChannel
import com.example.data.model.MediaHubTab
import com.example.data.model.MediaModuleType
import com.example.data.model.RadioCategory
import com.example.data.model.StreamHealthStatus
import com.example.data.model.TvCategory
import com.example.data.model.UnifiedMediaPlaybackState
import com.example.data.model.YouTubeCategory
import com.example.data.model.YouTubeItem
import com.example.data.model.YouTubeResultState
import com.example.data.model.YouTubeSearchType
import com.example.ui.screens.media.HealthStatusChip
import com.example.ui.screens.media.MediaChannelRow
import com.example.ui.screens.media.YouTubeMusicTabContent
import com.example.ui.screens.media.YouTubeTabContent
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce

@Composable
fun DriveMediaScreen(
    exoPlayer: ExoPlayer,
    mediaState: UnifiedMediaPlaybackState,
    catalogChannels: List<EntertainmentChannel>,
    healthCheckRunning: Boolean,
    discoveringRadios: Boolean,
    favoriteEntities: List<FavoriteStationEntity>,
    recentEntities: List<RecentMediaEntity>,
    youTubeState: YouTubeResultState,
    youTubeCategory: YouTubeCategory,
    youTubeType: YouTubeSearchType,
    youTubeConfigSummary: String,
    youTubeHistory: List<YouTubeSearchHistoryEntity>,
    isYouTubeMusicInstalled: Boolean,
    connectedBtName: String?,
    onSelectChannel: (EntertainmentChannel) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleFavoriteChannel: (EntertainmentChannel) -> Unit,
    onToggleFavoriteYouTube: (YouTubeItem) -> Unit,
    onRemoveFavoriteById: (String) -> Unit,
    onOpenOfficialWeb: (String, String) -> Unit,
    onVerifyStreams: (MediaModuleType?) -> Unit,
    onDiscoverRadios: () -> Unit,
    onSelectYouTubeCategory: (YouTubeCategory) -> Unit,
    onSelectYouTubeType: (YouTubeSearchType) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onClearYouTubeHistory: () -> Unit,
    onOpenYouTubeItem: (YouTubeItem) -> Unit,
    onOpenYouTubeOfficialSearch: (String) -> Unit,
    onOpenYouTubeMusic: (String?, String?) -> Unit,
    onInstallYouTubeMusic: () -> Unit,
    onTransportMediaKey: (Int) -> Unit,
    onPlayRecent: (RecentMediaEntity) -> Unit,
    onClearRecent: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(MediaHubTab.RADIO) }
    var activeRadioCat by remember { mutableStateOf(RadioCategory.ALL) }
    var activeTvCat by remember { mutableStateOf(TvCategory.ALL) }
    var filterQuery by remember { mutableStateOf("") }
    var showOfflineChannels by remember { mutableStateOf(false) }

    val favoriteIds = remember(favoriteEntities) { favoriteEntities.map { it.stationId } }
    val ch = mediaState.currentChannel

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Entertainment Center V2 — 6 Main Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaHubTab.entries.forEach { tab ->
                val icon = when (tab) {
                    MediaHubTab.RADIO -> Icons.Rounded.Radio
                    MediaHubTab.LIVE_TV -> Icons.Rounded.Tv
                    MediaHubTab.YOUTUBE -> Icons.Rounded.SmartDisplay
                    MediaHubTab.YOUTUBE_MUSIC -> Icons.Rounded.MusicNote
                    MediaHubTab.FAVORITES -> Icons.Rounded.Favorite
                    MediaHubTab.RECENT -> Icons.Rounded.History
                }
                FilterChip(
                    selected = activeTab == tab,
                    onClick = {
                        activeTab = tab
                        if (tab == MediaHubTab.YOUTUBE && youTubeState is YouTubeResultState.Idle) {
                            onSelectYouTubeCategory(youTubeCategory)
                        }
                    },
                    label = { Text(tab.label) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlueSoft,
                        selectedLabelColor = ElectricBlue
                    ),
                    modifier = Modifier.testTag("media_hub_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Now Playing Hero Deck (collapsed nicely when browsing YouTube / YT Music for room)
        val compactHero = activeTab == MediaHubTab.YOUTUBE || activeTab == MediaHubTab.YOUTUBE_MUSIC
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(if (compactHero) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!compactHero && ch.isVideo && ch.streamUrl != null && !mediaState.isDrivingVideoLocked && mediaState.isPlaying) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                player = exoPlayer
                            }
                        },
                        update = { pv -> pv.player = exoPlayer }
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compactHero) 48.dp else 66.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            if (!ch.logoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ch.logoUrl,
                                    contentDescription = ch.title,
                                    contentScale = ContentScale.Crop,
                                    placeholder = painterResource(ch.artRes),
                                    error = painterResource(ch.artRes),
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(ch.artRes),
                                    contentDescription = ch.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ch.title, style = if (compactHero) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, color = PureIce, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = mediaState.icyTitle?.takeIf { it.isNotBlank() } ?: ch.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!mediaState.icyTitle.isNullOrBlank()) EmeraldGo else CoolSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HealthStatusChip(status = ch.healthStatus, detail = null)
                                if (connectedBtName != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Rounded.BluetoothAudio, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(13.dp))
                                        Text(connectedBtName, style = MaterialTheme.typography.labelSmall, color = ElectricBlue, maxLines = 1)
                                    }
                                }
                            }
                            if (ch.isVideo && mediaState.isDrivingVideoLocked) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberCaution, modifier = Modifier.size(14.dp))
                                    Text("Sürüş kilidi — yalnızca güvenli ses", style = MaterialTheme.typography.labelSmall, color = AmberCaution)
                                }
                            }
                            if (mediaState.errorMessage != null) {
                                Text(mediaState.errorMessage, style = MaterialTheme.typography.labelSmall, color = if (mediaState.isReconnecting) AmberCaution else CrimsonAlert, maxLines = 2)
                            }
                        }
                    }
                }

                // Controls + Volume
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki", tint = PureIce)
                    }
                    Surface(
                        color = ElectricBlue,
                        shape = CircleShape,
                        modifier = Modifier
                            .clickable { onTogglePlayPause() }
                            .testTag("drive_media_play_pause")
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            if (mediaState.isBuffering || mediaState.isReconnecting) {
                                CircularProgressIndicator(color = ObsidianBlack, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            } else {
                                Icon(
                                    imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (mediaState.isPlaying) "Duraklat" else "Oynat",
                                    tint = ObsidianBlack,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki", tint = PureIce)
                    }
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Ses", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                    Slider(
                        value = mediaState.volumePercent.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue,
                            inactiveTrackColor = HairlineSlate
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text("%${mediaState.volumePercent}", style = MaterialTheme.typography.labelSmall, color = PureIce)
                }
            }
        }

        // Active Tab Content
        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                MediaHubTab.RADIO -> {
                    val radios = remember(catalogChannels, activeRadioCat, filterQuery, showOfflineChannels) {
                        catalogChannels.filter {
                            it.module == MediaModuleType.RADIO &&
                                (activeRadioCat == RadioCategory.ALL || it.radioCategory == activeRadioCat) &&
                                (filterQuery.isBlank() || it.title.contains(filterQuery, ignoreCase = true) || it.categoryLabel.contains(filterQuery, ignoreCase = true)) &&
                                (showOfflineChannels || it.healthStatus != StreamHealthStatus.OFFLINE)
                        }
                    }
                    val offlineCount = remember(catalogChannels) {
                        catalogChannels.count { it.module == MediaModuleType.RADIO && it.healthStatus == StreamHealthStatus.OFFLINE }
                    }
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Search & Action Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                placeholder = { Text("Radyo ara...", color = CoolSlate) },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (filterQuery.isNotEmpty()) {
                                        IconButton(onClick = { filterQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = CoolSlate, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CockpitNavy,
                                    unfocusedContainerColor = CockpitNavy,
                                    focusedBorderColor = ElectricBlue,
                                    unfocusedBorderColor = HairlineSlate,
                                    focusedTextColor = PureIce,
                                    unfocusedTextColor = PureIce
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onVerifyStreams(MediaModuleType.RADIO) },
                                enabled = !healthCheckRunning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                if (healthCheckRunning) CircularProgressIndicator(color = ElectricBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Rounded.Refresh, contentDescription = "Yayınları doğrula", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = onDiscoverRadios,
                                enabled = !discoveringRadios,
                                colors = ButtonDefaults.buttonColors(containerColor = ElevatedNavy, contentColor = ElectricBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                if (discoveringRadios) CircularProgressIndicator(color = ElectricBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Rounded.Explore, contentDescription = "Yeni radyo keşfet", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Radio Genre Chips (12 Turkish genres + Tümü)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RadioCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = activeRadioCat == cat,
                                    onClick = { activeRadioCat = cat },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElevatedNavy,
                                        selectedLabelColor = PureIce
                                    )
                                )
                            }
                        }

                        if (offlineCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "$offlineCount ulaşılamayan yayın otomatik gizlendi.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberCaution
                                )
                                FilterChip(
                                    selected = showOfflineChannels,
                                    onClick = { showOfflineChannels = !showOfflineChannels },
                                    label = { Text(if (showOfflineChannels) "Gizle" else "Göster") },
                                    leadingIcon = {
                                        Icon(
                                            if (showOfflineChannels) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(radios, key = { it.id }) { item ->
                                MediaChannelRow(
                                    item = item,
                                    isSelected = item.id == ch.id,
                                    isFavorite = favoriteIds.contains(item.id),
                                    onSelect = { onSelectChannel(item) },
                                    onToggleFavorite = { onToggleFavoriteChannel(item) },
                                    onOpenOfficialWeb = item.officialWebUrl?.let { url ->
                                        { onOpenOfficialWeb(url, item.title) }
                                    }
                                )
                            }
                        }
                    }
                }

                MediaHubTab.LIVE_TV -> {
                    val tvList = remember(catalogChannels, activeTvCat, showOfflineChannels) {
                        catalogChannels.filter {
                            it.module == MediaModuleType.LIVE_TV &&
                                (activeTvCat == TvCategory.ALL || it.tvCategory == activeTvCat) &&
                                (showOfflineChannels || it.healthStatus != StreamHealthStatus.OFFLINE)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Canlı TV (Park hâlinde video, sürüşte ses)",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoolSlate
                            )
                            OutlinedButton(
                                onClick = { onVerifyStreams(MediaModuleType.LIVE_TV) },
                                enabled = !healthCheckRunning
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "TV kontrol", tint = ElectricBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Doğrula", color = PureIce)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TvCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = activeTvCat == cat,
                                    onClick = { activeTvCat = cat },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElevatedNavy,
                                        selectedLabelColor = PureIce
                                    )
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(tvList, key = { it.id }) { item ->
                                MediaChannelRow(
                                    item = item,
                                    isSelected = item.id == ch.id,
                                    isFavorite = favoriteIds.contains(item.id),
                                    onSelect = {
                                        if (item.streamUrl == null && !item.officialWebUrl.isNullOrBlank()) {
                                            onOpenOfficialWeb(item.officialWebUrl, item.title)
                                        } else {
                                            onSelectChannel(item)
                                        }
                                    },
                                    onToggleFavorite = { onToggleFavoriteChannel(item) },
                                    onOpenOfficialWeb = item.officialWebUrl?.let { url ->
                                        { onOpenOfficialWeb(url, item.title) }
                                    }
                                )
                            }
                        }
                    }
                }

                MediaHubTab.YOUTUBE -> {
                    YouTubeTabContent(
                        state = youTubeState,
                        activeCategory = youTubeCategory,
                        activeType = youTubeType,
                        configSummary = youTubeConfigSummary,
                        searchHistory = youTubeHistory,
                        favoriteIds = favoriteIds,
                        isDrivingLocked = mediaState.isDrivingVideoLocked,
                        onSelectCategory = onSelectYouTubeCategory,
                        onSelectType = onSelectYouTubeType,
                        onSearch = onSearchYouTube,
                        onClearHistory = onClearYouTubeHistory,
                        onOpenItem = onOpenYouTubeItem,
                        onToggleFavorite = onToggleFavoriteYouTube,
                        onOpenOfficialSearch = onOpenYouTubeOfficialSearch
                    )
                }

                MediaHubTab.YOUTUBE_MUSIC -> {
                    YouTubeMusicTabContent(
                        isInstalled = isYouTubeMusicInstalled,
                        favoriteIds = favoriteIds,
                        onOpenYouTubeMusic = onOpenYouTubeMusic,
                        onInstallYouTubeMusic = onInstallYouTubeMusic,
                        onTransportPrev = { onTransportMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                        onTransportPlayPause = { onTransportMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                        onTransportNext = { onTransportMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT) },
                        onToggleFavorite = onToggleFavoriteChannel
                    )
                }

                MediaHubTab.FAVORITES -> {
                    if (favoriteEntities.isEmpty()) {
                        EmptyMediaMessage("Henüz favori kanal veya video eklemediniz. Radyo, TV veya YouTube listesinden yıldız ikonuna dokunun.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(favoriteEntities, key = { it.stationId }) { fav ->
                                val liveMatch = catalogChannels.firstOrNull { it.id == fav.stationId }
                                Surface(
                                    color = CockpitNavy,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, HairlineSlate),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when {
                                                liveMatch != null -> onSelectChannel(liveMatch)
                                                !fav.externalUrl.isNullOrBlank() -> onOpenOfficialWeb(fav.externalUrl, fav.title)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            if (fav.moduleType == MediaModuleType.LIVE_TV.name) Icons.Rounded.Tv
                                            else if (fav.moduleType == MediaModuleType.YOUTUBE.name) Icons.Rounded.SmartDisplay
                                            else Icons.Rounded.Radio,
                                            contentDescription = null,
                                            tint = ElectricBlue
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(fav.title, style = MaterialTheme.typography.titleMedium, color = PureIce, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(fav.subtitle.ifBlank { fav.moduleType }, style = MaterialTheme.typography.bodySmall, color = CoolSlate, maxLines = 1)
                                        }
                                        IconButton(onClick = { onRemoveFavoriteById(fav.stationId) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Favoriden kaldır", tint = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MediaHubTab.RECENT -> {
                    if (recentEntities.isEmpty()) {
                        EmptyMediaMessage("Son dinlenen radyo, TV veya YouTube içerikleriniz burada otomatik listelenir.")
                    } else {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${recentEntities.size} son içerik", style = MaterialTheme.typography.labelLarge, color = CoolSlate)
                                OutlinedButton(onClick = onClearRecent) {
                                    Text("Temizle", color = PureIce)
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(recentEntities, key = { it.itemId }) { rec ->
                                    Surface(
                                        color = CockpitNavy,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, HairlineSlate),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPlayRecent(rec) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.History, contentDescription = null, tint = ElectricBlue)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(rec.title, style = MaterialTheme.typography.titleMedium, color = PureIce, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(rec.subtitle, style = MaterialTheme.typography.bodySmall, color = CoolSlate, maxLines = 1)
                                            }
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Oynat", tint = CoolSlate, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMediaMessage(text: String) {
    Surface(
        color = CockpitNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = CoolSlate,
            modifier = Modifier.padding(20.dp)
        )
    }
}

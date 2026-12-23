package com.example.ui.screens.media

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.YouTubeSearchHistoryEntity
import com.example.data.model.YouTubeCategory
import com.example.data.model.YouTubeItem
import com.example.data.model.YouTubeResultState
import com.example.data.model.YouTubeSearchType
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
fun YouTubeTabContent(
    state: YouTubeResultState,
    activeCategory: YouTubeCategory,
    activeType: YouTubeSearchType,
    configSummary: String,
    searchHistory: List<YouTubeSearchHistoryEntity>,
    favoriteIds: List<String>,
    isDrivingLocked: Boolean,
    onSelectCategory: (YouTubeCategory) -> Unit,
    onSelectType: (YouTubeSearchType) -> Unit,
    onSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenItem: (YouTubeItem) -> Unit,
    onToggleFavorite: (YouTubeItem) -> Unit,
    onOpenOfficialSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("YouTube video, müzik, kanal ara...", color = CoolSlate) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricBlue) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", tint = CoolSlate)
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
                modifier = Modifier
                    .weight(1f)
                    .testTag("yt_search_input")
            )
            Button(
                onClick = {
                    if (query.isNotBlank()) onSearch(query)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("yt_search_btn")
            ) {
                Text("Ara", fontWeight = FontWeight.Bold)
            }
        }

        // Content Type Toggle (Video / Kanal / Oynatma Listesi)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            YouTubeSearchType.entries.forEach { t ->
                FilterChip(
                    selected = activeType == t,
                    onClick = { onSelectType(t) },
                    label = { Text(t.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlueSoft,
                        selectedLabelColor = ElectricBlue
                    )
                )
            }
        }

        // Category Chips (Trending, Popular, Music, News, Auto, Tech, Sports, Entertainment, Doc, Kids)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            YouTubeCategory.entries.forEach { cat ->
                FilterChip(
                    selected = activeCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElevatedNavy,
                        selectedLabelColor = PureIce
                    )
                )
            }
        }

        if (isDrivingLocked) {
            Surface(
                color = AmberCaution.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AmberCaution.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Sürüş kilidi aktif: Güvenlik için video oynatma yalnızca park hâlinde önerilir.",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberCaution,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Search History Chips
        if (searchHistory.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = CoolSlate, modifier = Modifier.size(16.dp))
                searchHistory.take(8).forEach { h ->
                    Surface(
                        color = CockpitNavy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineSlate),
                        modifier = Modifier.clickable {
                            query = h.query
                            onSearch(h.query)
                        }
                    ) {
                        Text(h.query, style = MaterialTheme.typography.labelSmall, color = PureIce, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                    }
                }
                IconButton(onClick = onClearHistory) {
                    Icon(Icons.Rounded.Close, contentDescription = "Geçmişi temizle", tint = CoolSlate, modifier = Modifier.size(18.dp))
                }
            }
        }

        when (state) {
            is YouTubeResultState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = ElectricBlue, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("YouTube Data API v3 yükleniyor...", color = CoolSlate)
                }
            }

            is YouTubeResultState.NotConfigured -> {
                Surface(
                    color = CockpitNavy,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AmberCaution.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.SmartDisplay, contentDescription = null, tint = AmberCaution)
                            Text("Google / YouTube API Yapılandırması Gerekli", style = MaterialTheme.typography.titleMedium, color = PureIce)
                        }
                        Text(state.reason, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                        Text(
                            "• Güvenli mod: YOUTUBE_PROXY_URL (kendi sunucu proxy'niz)\n• Doğrudan test: AI Studio Secrets → YOUTUBE_API_KEY",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricBlue
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenOfficialSearch(query.ifBlank { activeCategory.defaultQuery }) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("yt_open_official_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Resmî YouTube'da Ara")
                            }
                        }
                    }
                }
            }

            is YouTubeResultState.Error -> {
                Surface(
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CrimsonAlert),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.message, color = PureIce, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { onOpenOfficialSearch(query.ifBlank { activeCategory.defaultQuery }) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("YouTube'da Aç", color = PureIce)
                        }
                    }
                }
            }

            is YouTubeResultState.Success -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${state.items.size} sonuç • ${if (state.fromCache) "Önbellek (kota korundu)" else "Canlı API"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.fromCache) EmeraldGo else ElectricBlue
                    )
                    Text(configSummary, style = MaterialTheme.typography.labelSmall, color = CoolSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        val isFav = favoriteIds.contains("yt_${item.id}")
                        Surface(
                            color = CockpitNavy,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenItem(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = PureIce, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        buildString {
                                            append(item.channelTitle)
                                            if (!item.viewCountLabel.isNullOrBlank()) append(" • ${item.viewCountLabel}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoolSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onToggleFavorite(item) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Favori",
                                        tint = if (isFav) AmberCaution else CoolSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is YouTubeResultState.Idle -> Unit
        }
    }
}

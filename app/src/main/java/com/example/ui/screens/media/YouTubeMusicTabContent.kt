package com.example.ui.screens.media

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.media.TurkishMediaCatalog
import com.example.data.model.EntertainmentChannel
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce

@Composable
fun YouTubeMusicTabContent(
    isInstalled: Boolean,
    favoriteIds: List<String>,
    onOpenYouTubeMusic: (searchQuery: String?, url: String?) -> Unit,
    onInstallYouTubeMusic: () -> Unit,
    onTransportPrev: () -> Unit,
    onTransportPlayPause: () -> Unit,
    onTransportNext: () -> Unit,
    onToggleFavorite: (EntertainmentChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Official App Connection Status Card
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (isInstalled) EmeraldGo.copy(alpha = 0.5f) else AmberCaution.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (isInstalled) EmeraldGo else AmberCaution)
                    Text(
                        if (isInstalled) "YouTube Music Uygulaması Bağlı" else "YouTube Music Yüklü Değil",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureIce
                    )
                }
                Text(
                    "Resmî YouTube Music uygulaması ve Android medya oturumu kontrolleri kullanılır; yetkisiz veya tersine mühendislik API'si kullanılmaz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSlate
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onOpenYouTubeMusic(null, "https://music.youtube.com/") },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("ytm_open_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isInstalled) "YouTube Music'i Aç" else "Web'de Aç")
                    }
                    if (!isInstalled) {
                        OutlinedButton(
                            onClick = onInstallYouTubeMusic,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("ytm_install_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberCaution)
                            Spacer(Modifier.width(6.dp))
                            Text("Play Store'dan Yükle", color = PureIce)
                        }
                    }
                }
            }
        }

        // Song / Artist Search Deep Link
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Şarkı, sanatçı veya albüm ara...", color = CoolSlate) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricBlue) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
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
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onOpenYouTubeMusic(searchQuery.ifBlank { null }, null) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Text("Ara", fontWeight = FontWeight.Bold)
            }
        }

        // Safe Bluetooth / MediaSession Transport Bar
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Aktif Oturum Kontrolü", style = MaterialTheme.typography.labelLarge, color = CoolSlate)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTransportPrev) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki şarkı", tint = PureIce)
                    }
                    IconButton(onClick = onTransportPlayPause) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Oynat", tint = ElectricBlue)
                    }
                    IconButton(onClick = onTransportPlayPause) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Duraklat", tint = PureIce)
                    }
                    IconButton(onClick = onTransportNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki şarkı", tint = PureIce)
                    }
                }
            }
        }

        // Shortcuts to Official Library / Playlists / Liked Music
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TurkishMediaCatalog.youtubeMusicShortcuts, key = { it.id }) { shortcut ->
                MediaChannelRow(
                    item = shortcut,
                    isSelected = false,
                    isFavorite = favoriteIds.contains(shortcut.id),
                    onSelect = { onOpenYouTubeMusic(null, shortcut.externalUrl) },
                    onToggleFavorite = { onToggleFavorite(shortcut) },
                    onOpenOfficialWeb = { onOpenYouTubeMusic(null, shortcut.externalUrl) }
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.model.AiAssistantMode
import com.example.data.model.AiUiState
import com.example.data.model.AssistantMessage
import com.example.data.model.PendingNavConfirmation
import com.example.data.model.WeatherInfo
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
import java.util.Locale

private val QUICK_COMMANDS = listOf(
    "BYD, dışarısı çok sıcak. Klimayı 30 değil, 22 dereceye ayarla.",
    "Aracımın camları kapalı mı?",
    "Bagajı aç.",
    "Aracımı kilitle.",
    "Aracımı çalıştır.",
    "BYD, eve git.",
    "Beni en yakın benzin istasyonuna götür.",
    "Yakınımdaki şarj istasyonlarını göster.",
    "En hızlı rotayı bul.",
    "Google Maps'te aç.",
    "Varış sürem ne kadar?",
    "Bana Samsun'daki hava durumunu söyle.",
    "Bugünkü yolculuğumu özetle.",
    "BYD, Power Türk'ü aç.",
    "BYD, TRT Radyo 1'i aç.",
    "BYD, YouTube'da BYD Seal U incelemesi ara.",
    "BYD, YouTube Music'i aç.",
    "BYD, favori radyomu aç.",
    "BYD, sonraki şarkıya geç.",
    "Müziği durdur."
)

@Composable
fun AiAssistantScreen(
    aiState: AiUiState,
    aiMode: AiAssistantMode,
    messages: List<AssistantMessage>,
    weather: WeatherInfo?,
    weatherError: String?,
    pendingNav: PendingNavConfirmation?,
    hasMicPermission: Boolean,
    onSelectAiMode: (AiAssistantMode) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSendCommand: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onConfirmNav: () -> Unit,
    onConfirmOpenGoogleMaps: () -> Unit,
    onDismissConfirmation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Holographic AI Orb Voice Hero Header + Weather Card
        com.example.ui.components.HoloGlassCard(
            highlighted = aiState is AiUiState.Listening || aiState is AiUiState.Speaking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("BYD AI Assistant • 3D", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                    val statusLabel = when (aiState) {
                        is AiUiState.Idle -> "Türkçe sesli veya yazılı komut hazır"
                        is AiUiState.Listening -> "Dinliyorum... Türkçe konuşun"
                        is AiUiState.Thinking -> "Gemini ile değerlendiriliyor..."
                        is AiUiState.Speaking -> "Sesli yanıt veriliyor"
                        is AiUiState.Error -> aiState.message
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (aiState is AiUiState.Error) CrimsonAlert else com.example.ui.theme.TelemetryCyan
                    )
                    if (weather != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = CoolSlate, modifier = Modifier.size(16.dp))
                            Text(
                                String.format(Locale("tr"), "%s: %.0f°C • %s", weather.city, weather.temperatureC, weather.conditionText),
                                style = MaterialTheme.typography.labelMedium,
                                color = PureIce
                            )
                        }
                    } else if (weatherError != null) {
                        Text(weatherError, style = MaterialTheme.typography.labelSmall, color = AmberCaution)
                    }
                }

                com.example.ui.components.HoloAiOrb(
                    aiState = aiState,
                    size = 92.dp,
                    onClick = {
                        when {
                            aiState is AiUiState.Listening -> onStopVoice()
                            !hasMicPermission -> onRequestMicPermission()
                            else -> onStartVoice()
                        }
                    },
                    modifier = Modifier.testTag("assistant_mic_hero_btn")
                )
            }
        }

        // Navigation Confirmation Card
        if (pendingNav != null) {
            Surface(
                color = ElevatedNavy,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, ElectricBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pendingNav.title, style = MaterialTheme.typography.titleMedium, color = PureIce)
                    Text(pendingNav.subtitle, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onConfirmNav,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = ObsidianBlack),
                            modifier = Modifier.testTag("ai_confirm_nav_btn")
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (pendingNav.openInGoogleMaps) "Evet, Aç" else "Başlat")
                        }
                        if (!pendingNav.openInGoogleMaps) {
                            OutlinedButton(onClick = onConfirmOpenGoogleMaps) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Google Maps")
                            }
                        }
                        IconButton(onClick = onDismissConfirmation) {
                            Icon(Icons.Rounded.Close, contentDescription = "İptal", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }

        // AI Mode Toggle (Günlük Sohbet / Otomobil Uzmanı)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiAssistantMode.entries.forEach { mode ->
                val active = aiMode == mode
                Surface(
                    color = if (active) ElectricBlue else CockpitNavy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) ElectricBlue else HairlineSlate),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectAiMode(mode) }
                        .testTag("ai_mode_${mode.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) ObsidianBlack else PureIce,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick Voice Command Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_COMMANDS.forEach { cmd ->
                Surface(
                    color = CockpitNavy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineSlate),
                    modifier = Modifier.clickable { onSendCommand(cmd) }
                ) {
                    Text(cmd, style = MaterialTheme.typography.labelMedium, color = PureIce, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                }
            }
        }

        // Conversation Stream
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = when {
                            msg.isError -> CrimsonAlert.copy(alpha = 0.2f)
                            msg.isUser -> ElectricBlueSoft
                            else -> CockpitNavy
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                msg.isError -> CrimsonAlert
                                msg.isUser -> ElectricBlue.copy(alpha = 0.6f)
                                else -> HairlineSlate
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (msg.actionBadge != null) {
                                Text(msg.actionBadge, style = MaterialTheme.typography.labelSmall, color = ElectricBlue, fontWeight = FontWeight.Bold)
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = PureIce)
                            if (!msg.isUser) {
                                IconButton(
                                    onClick = { onSpeakText(msg.text) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Tekrar sesli oku", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Text Command Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Türkçe komut yazın...", color = CoolSlate) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CockpitNavy,
                    unfocusedContainerColor = CockpitNavy,
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = HairlineSlate,
                    focusedTextColor = PureIce,
                    unfocusedTextColor = PureIce
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_text_input")
            )
            Surface(
                color = ElectricBlue,
                shape = CircleShape,
                modifier = Modifier
                    .clickable {
                        if (inputText.isNotBlank()) {
                            onSendCommand(inputText)
                            inputText = ""
                        }
                    }
                    .testTag("assistant_send_btn")
            ) {
                Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder", tint = ObsidianBlack)
                }
            }
        }
    }
}

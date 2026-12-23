package com.example.ui.screens.media

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.EntertainmentChannel
import com.example.data.model.StreamHealthStatus
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.PureIce

@Composable
fun MediaChannelRow(
    item: EntertainmentChannel,
    isSelected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenOfficialWeb: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) ElectricBlueSoft else CockpitNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (isSelected) ElectricBlue else HairlineSlate),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("media_row_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (!item.logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.logoUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(item.artRes),
                        error = painterResource(item.artRes),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(item.artRes),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (item.categoryLabel.isNotBlank()) append("${item.categoryLabel} • ")
                        append(item.qualityLabel.ifBlank { item.subtitle })
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HealthStatusChip(status = item.healthStatus, detail = item.healthDetail)
            }

            if (item.healthStatus == StreamHealthStatus.EXTERNAL_ONLY && onOpenOfficialWeb != null) {
                IconButton(onClick = onOpenOfficialWeb) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Resmî sitede aç",
                        tint = ElectricBlue
                    )
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) AmberCaution else CoolSlate
                )
            }
        }
    }
}

@Composable
fun HealthStatusChip(
    status: StreamHealthStatus,
    detail: String?,
    modifier: Modifier = Modifier
) {
    val (color, label) = when (status) {
        StreamHealthStatus.ONLINE -> EmeraldGo to "CANLI"
        StreamHealthStatus.OFFLINE -> CrimsonAlert to (detail?.take(28) ?: "Ulaşılamıyor")
        StreamHealthStatus.CHECKING -> ElectricBlue to "Kontrol ediliyor..."
        StreamHealthStatus.EXTERNAL_ONLY -> AmberCaution to "Resmî Oynatıcı"
        StreamHealthStatus.UNKNOWN -> CoolSlate to "Doğrulanmadı"
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (status == StreamHealthStatus.CHECKING) {
            CircularProgressIndicator(
                color = color,
                strokeWidth = 1.5.dp,
                modifier = Modifier.size(10.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

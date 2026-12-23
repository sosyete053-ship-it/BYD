package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CockpitColors

/**
 * Automatically maps any Material Icon passed into legacy Icon3DMedallion / Icon3DBadge
 * call sites to the bespoke 28-icon Holographic 3D Crystal Icon system so every screen
 * stays 100% consistent with zero flat 2D icons.
 */
@Composable
fun Icon3DMedallion(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    active: Boolean = false,
    enabled: Boolean = true,
    circular: Boolean = false,
    accentColor: Color = Color(0xFF00F0FF),
    accentHighlight: Color = Color(0xFFCFF8FF),
    accentDeep: Color = Color(0xFF005FC4),
    onClick: (() -> Unit)? = null
) {
    val mapped = mapVectorToHoloType(icon)
    if (mapped != null) {
        Holo3DIcon(
            type = mapped,
            contentDescription = contentDescription,
            modifier = modifier,
            size = size,
            active = active,
            enabled = enabled,
            circular = circular,
            accentColor = accentColor,
            onClick = onClick
        )
        return
    }

    val palette = CockpitColors
    val shape: Shape = if (circular) CircleShape else RoundedCornerShape(size * 0.30f)
    val outerBodyBrush = when {
        !enabled -> Brush.verticalGradient(listOf(Color(0xFF15202E), Color(0xFF0A111A)))
        active -> Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.45f), accentDeep.copy(alpha = 0.45f), Color(0xFF07162B)))
        else -> Brush.verticalGradient(
            if (palette.isDark) listOf(Color(0xFF182C45), Color(0xFF0C1828), Color(0xFF060E18))
            else listOf(Color.White, Color(0xFFE7F3FC), Color(0xFFD2E8F7))
        )
    }
    val rimBrush = if (active) {
        Brush.linearGradient(listOf(accentHighlight, accentColor, accentDeep))
    } else {
        Brush.linearGradient(listOf(accentHighlight.copy(alpha = 0.48f), accentColor.copy(alpha = 0.30f)))
    }
    val fgColor = when {
        !enabled -> Color(0xFF5D7388)
        active -> Color.White
        palette.isDark -> Color(0xFFDFF7FF)
        else -> Color(0xFF0A3256)
    }

    val baseMod = modifier
        .size(size)
        .shadow(if (active) 10.dp else 6.dp, shape, ambientColor = accentColor.copy(alpha = 0.5f), spotColor = accentColor.copy(alpha = 0.7f))
        .clip(shape)
        .let { if (onClick != null) it.clickable { onClick() } else it }

    Box(
        contentAlignment = Alignment.Center,
        modifier = baseMod
            .background(outerBodyBrush, shape)
            .border(BorderStroke(1.3.dp, rimBrush), shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.5.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (enabled) 0.28f else 0.08f),
                        0.45f to Color.White.copy(alpha = 0.04f),
                        1f to Color.Black.copy(alpha = 0.22f)
                    )
                )
        )
        Icon(icon, contentDescription = null, tint = Color.Black.copy(alpha = 0.42f), modifier = Modifier.size(iconSize).offset(y = 1.3.dp))
        Icon(icon, contentDescription = contentDescription, tint = fgColor, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun Icon3DBadge(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    accentColor: Color = Color(0xFF00F0FF),
    active: Boolean = true
) {
    Icon3DMedallion(
        icon = icon,
        contentDescription = contentDescription,
        size = size,
        iconSize = size * 0.52f,
        active = active,
        accentColor = accentColor,
        modifier = modifier
    )
}

@Composable
fun Card3DSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = Color(0xFF234B72),
    elevation: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    HoloGlassCard(
        modifier = modifier,
        shape = shape,
        highlighted = false,
        content = content
    )
}

private fun mapVectorToHoloType(icon: ImageVector): HoloIconType? = when (icon) {
    Icons.Rounded.DirectionsCar -> HoloIconType.VEHICLE_CAR
    Icons.Rounded.BatteryChargingFull, Icons.Rounded.Bolt -> HoloIconType.BATTERY_EV
    Icons.Rounded.LocalGasStation -> HoloIconType.FUEL_TANK
    Icons.Rounded.Speed -> HoloIconType.RANGE
    Icons.Rounded.AcUnit -> HoloIconType.CLIMATE
    Icons.Rounded.Window, Icons.Rounded.SensorWindow -> HoloIconType.DOORS_WINDOWS
    Icons.Rounded.Luggage -> HoloIconType.TRUNK
    Icons.Rounded.Lock -> HoloIconType.LOCK
    Icons.Rounded.LockOpen -> HoloIconType.UNLOCK
    Icons.Rounded.Videocam, Icons.Rounded.VideocamOff -> HoloIconType.CAMERA_360
    Icons.Rounded.Map, Icons.Rounded.GpsFixed, Icons.Rounded.Navigation -> HoloIconType.NAVIGATION_MAP
    Icons.Rounded.MusicNote, Icons.Rounded.SmartDisplay -> HoloIconType.MUSIC_MEDIA
    Icons.Rounded.Phone, Icons.Rounded.Call -> HoloIconType.PHONE
    Icons.Rounded.Bluetooth -> HoloIconType.BLUETOOTH
    Icons.Rounded.Wifi -> HoloIconType.WIFI
    Icons.Rounded.AutoAwesome -> HoloIconType.AI_ASSISTANT
    Icons.Rounded.Mic -> HoloIconType.MICROPHONE
    Icons.Rounded.Security, Icons.Rounded.Shield, Icons.Rounded.AdminPanelSettings, Icons.Rounded.PrivacyTip -> HoloIconType.SECURITY_ALARM
    Icons.Rounded.EvStation -> HoloIconType.CHARGING_STATION
    Icons.Rounded.Watch -> HoloIconType.GALAXY_WATCH
    Icons.Rounded.Settings, Icons.Rounded.Tune, Icons.Rounded.SystemUpdate -> HoloIconType.SETTINGS
    Icons.Rounded.LiveTv, Icons.Rounded.Tv -> HoloIconType.LIVE_TV
    Icons.Rounded.Radio -> HoloIconType.RADIO
    Icons.Rounded.Apps, Icons.Rounded.Dashboard -> HoloIconType.APPS_GRID
    Icons.Rounded.Schedule, Icons.Rounded.LightMode, Icons.Rounded.DarkMode, Icons.Rounded.BrightnessMedium -> HoloIconType.THEME_CYCLE
    else -> null
}

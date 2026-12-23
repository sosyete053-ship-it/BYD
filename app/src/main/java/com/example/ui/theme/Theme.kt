package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CockpitPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val turquoise: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val caution: Color,
    val danger: Color
)

private val NightPalette = CockpitPalette(
    isDark = true,
    background = ObsidianBlack,
    card = CockpitNavy,
    cardElevated = ElevatedNavy,
    border = HairlineSlate,
    accent = ElectricBlue,
    accentSoft = ElectricBlueSoft,
    turquoise = TelemetryCyan,
    textPrimary = PureIce,
    textSecondary = CoolSlate,
    success = EmeraldGo,
    caution = AmberCaution,
    danger = CrimsonAlert
)

private val DayPalette = CockpitPalette(
    isDark = false,
    background = DayMistGray,
    card = DayCardWhite,
    cardElevated = DayCardElevated,
    border = DayBorder,
    accent = DayAccentBlue,
    accentSoft = DayAccentSoft,
    turquoise = DayTurquoise,
    textPrimary = DayInkBlack,
    textSecondary = DayInkSecondary,
    success = EmeraldGo,
    caution = AmberCaution,
    danger = CrimsonAlert
)

val LocalCockpitPalette = staticCompositionLocalOf { NightPalette }

val CockpitColors: CockpitPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalCockpitPalette.current

val CockpitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BydCockpitTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val target = if (darkTheme) NightPalette else DayPalette
    val animSpec = tween<Color>(durationMillis = 550)

    val bg = animateColorAsState(target.background, animSpec, label = "theme_bg").value
    val card = animateColorAsState(target.card, animSpec, label = "theme_card").value
    val cardEl = animateColorAsState(target.cardElevated, animSpec, label = "theme_card_el").value
    val border = animateColorAsState(target.border, animSpec, label = "theme_border").value
    val accent = animateColorAsState(target.accent, animSpec, label = "theme_accent").value
    val accentSoft = animateColorAsState(target.accentSoft, animSpec, label = "theme_accent_soft").value
    val turquoise = animateColorAsState(target.turquoise, animSpec, label = "theme_turq").value
    val textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "theme_txt1").value
    val textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "theme_txt2").value

    val animatedPalette = CockpitPalette(
        isDark = darkTheme,
        background = bg,
        card = card,
        cardElevated = cardEl,
        border = border,
        accent = accent,
        accentSoft = accentSoft,
        turquoise = turquoise,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        success = EmeraldGo,
        caution = AmberCaution,
        danger = CrimsonAlert
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = ObsidianBlack,
            primaryContainer = ElectricBlueDark,
            onPrimaryContainer = PureIce,
            secondary = turquoise,
            onSecondary = ObsidianBlack,
            secondaryContainer = cardEl,
            onSecondaryContainer = textPrimary,
            tertiary = EmeraldGo,
            onTertiary = ObsidianBlack,
            background = bg,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = cardEl,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = border,
            error = CrimsonAlert,
            onError = PureIce,
            errorContainer = CrimsonSoft,
            onErrorContainer = CrimsonAlert
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accentSoft,
            onPrimaryContainer = DayInkBlack,
            secondary = turquoise,
            onSecondary = Color.White,
            secondaryContainer = cardEl,
            onSecondaryContainer = textPrimary,
            tertiary = EmeraldGo,
            onTertiary = Color.White,
            background = bg,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = cardEl,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = border,
            error = CrimsonAlert,
            onError = Color.White,
            errorContainer = CrimsonSoft,
            onErrorContainer = CrimsonAlert
        )
    }

    CompositionLocalProvider(LocalCockpitPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CockpitTypography,
            shapes = CockpitShapes,
            content = content
        )
    }
}

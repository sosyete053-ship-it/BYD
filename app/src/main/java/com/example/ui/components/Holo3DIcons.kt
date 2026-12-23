package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CockpitColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 28 bespoke 3D Holographic Icons designed specifically for the BYD Smart Cockpit Ecosystem.
 * Rendered with layered crystal, glass, metallic bevels, refraction highlights, and luminous
 * turquoise / electric-blue / ice-blue holograms — zero flat 2D icons.
 */
enum class HoloIconType {
    VEHICLE_CAR,
    BATTERY_EV,
    FUEL_TANK,
    RANGE,
    CLIMATE,
    DOORS_WINDOWS,
    TRUNK,
    LOCK,
    UNLOCK,
    TIRES_TPMS,
    CAMERA_FRONT_REAR,
    CAMERA_360,
    NAVIGATION_MAP,
    MUSIC_MEDIA,
    PHONE,
    BLUETOOTH,
    WIFI,
    AI_ASSISTANT,
    MICROPHONE,
    SECURITY_ALARM,
    CHARGING_STATION,
    TRIP_STATS,
    GALAXY_WATCH,
    SETTINGS,
    LIVE_TV,
    RADIO,
    APPS_GRID,
    THEME_CYCLE
}

/**
 * Tactile 3D Holographic Crystal Icon Medallion with:
 * - Outer luminous halo (stronger when active/selected)
 * - Glass/crystal vertical body gradient with specular top-left refraction sheen
 * - Metallic bevel rim
 * - Custom sculpted 3D geometric symbol with inner shadow & glowing highlight
 * - Interactive light-wave ripple ring triggered on every tap
 */
@Composable
fun Holo3DIcon(
    type: HoloIconType,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    active: Boolean = false,
    enabled: Boolean = true,
    circular: Boolean = false,
    animatePulse: Boolean = false,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = CockpitColors
    val primary = accentColor ?: if (palette.isDark) Color(0xFF00F0FF) else Color(0xFF0088E6)
    val electric = if (palette.isDark) Color(0xFF0099FF) else Color(0xFF005FC4)
    val ice = if (palette.isDark) Color(0xFFCFF8FF) else Color(0xFFFFFFFF)
    val shape: Shape = if (circular) CircleShape else RoundedCornerShape(size * 0.30f)

    val scope = rememberCoroutineScope()
    val rippleProgress = remember { Animatable(0f) }

    val pulse = if (animatePulse && enabled) {
        val inf = rememberInfiniteTransition(label = "holo_icon_pulse")
        val v by inf.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "holo_pulse_val"
        )
        v
    } else 1f

    val bodyBrush = when {
        !enabled -> Brush.verticalGradient(
            listOf(Color(0xFF15202E), Color(0xFF0B121C), Color(0xFF060B12))
        )
        active -> Brush.verticalGradient(
            listOf(
                primary.copy(alpha = if (palette.isDark) 0.42f else 0.30f),
                electric.copy(alpha = if (palette.isDark) 0.34f else 0.24f),
                if (palette.isDark) Color(0xFF081B33) else Color(0xFFD5EEFC)
            )
        )
        else -> Brush.verticalGradient(
            if (palette.isDark) listOf(Color(0xFF182C45), Color(0xFF0D192B), Color(0xFF070F1B))
            else listOf(Color(0xFFFFFFFF), Color(0xFFE7F3FC), Color(0xFFD3E8F7))
        )
    }

    val rimBrush = when {
        !enabled -> Brush.linearGradient(listOf(Color(0xFF283C52), Color(0xFF121C29)))
        active -> Brush.linearGradient(listOf(ice, primary, electric))
        else -> Brush.linearGradient(
            if (palette.isDark) listOf(ice.copy(alpha = 0.50f), primary.copy(alpha = 0.35f), Color(0xFF10243C))
            else listOf(Color.White, primary.copy(alpha = 0.45f), electric.copy(alpha = 0.30f))
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val clickMod = if (onClick != null) {
        modifier
            .size(size)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .shadow(
                elevation = if (active) 12.dp else 6.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = if (active) 0.72f else 0.30f),
                spotColor = electric.copy(alpha = if (active) 0.85f else 0.38f)
            )
            .clip(shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                scope.launch {
                    rippleProgress.snapTo(0.01f)
                    rippleProgress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                    rippleProgress.snapTo(0f)
                }
                onClick()
            }
    } else {
        modifier
            .size(size)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .shadow(
                elevation = if (active) 10.dp else 5.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.45f),
                spotColor = electric.copy(alpha = 0.55f)
            )
            .clip(shape)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = clickMod
            .background(bodyBrush, shape)
            .border(BorderStroke(if (active) 1.5.dp else 1.1.dp, rimBrush), shape)
    ) {
        // Specular glass dome sheen + custom 3D vector symbol + tap light-wave ripple
        Canvas(modifier = Modifier.fillMaxSize().padding(1.5.dp)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Crystal top refraction highlight
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (enabled) 0.34f else 0.08f), Color.Transparent)
                ),
                topLeft = Offset(w * 0.14f, h * 0.04f),
                size = Size(w * 0.72f, h * 0.36f)
            )

            // Holographic inner radial aura
            if (enabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = (if (active) 0.36f else 0.16f) * pulse),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = w * 0.52f
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.52f
                )
            }

            // Tap light-wave ripple
            val rp = rippleProgress.value
            if (rp > 0f && rp < 1f) {
                drawCircle(
                    color = ice.copy(alpha = (1f - rp) * 0.85f),
                    radius = w * 0.62f * rp,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.8f * (1f - rp * 0.5f))
                )
                drawCircle(
                    color = primary.copy(alpha = (1f - rp) * 0.55f),
                    radius = w * 0.42f * rp,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f)
                )
            }

            val fgPrimary = if (!enabled) Color(0xFF5D7388) else if (active) ice else if (palette.isDark) Color(0xFFE0F7FF) else Color(0xFF0A3256)
            val fgGlow = if (!enabled) Color(0xFF2B3A4A) else primary
            val fgDeep = if (!enabled) Color(0xFF1A2530) else electric

            drawHoloSymbol(
                type = type,
                cx = cx,
                cy = cy,
                u = w * 0.30f,
                fg = fgPrimary,
                glow = fgGlow,
                deep = fgDeep,
                ice = ice
            )
        }
    }
}

private fun DrawScope.drawHoloSymbol(
    type: HoloIconType,
    cx: Float,
    cy: Float,
    u: Float,
    fg: Color,
    glow: Color,
    deep: Color,
    ice: Color
) {
    val strokeW = (u * 0.17f).coerceAtLeast(1.8f)
    val glowW = strokeW * 2.1f
    val st = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val gst = Stroke(width = glowW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun glowStroke(path: Path) {
        drawPath(path, color = glow.copy(alpha = 0.34f), style = gst)
        drawPath(path, color = fg, style = st)
    }

    when (type) {
        HoloIconType.VEHICLE_CAR -> {
            val body = Path().apply {
                moveTo(cx - u * 0.95f, cy + u * 0.30f)
                lineTo(cx - u * 0.85f, cy - u * 0.10f)
                lineTo(cx - u * 0.45f, cy - u * 0.56f)
                lineTo(cx + u * 0.38f, cy - u * 0.56f)
                lineTo(cx + u * 0.86f, cy - u * 0.12f)
                lineTo(cx + u * 0.96f, cy + u * 0.30f)
                close()
            }
            drawPath(body, Brush.verticalGradient(listOf(glow.copy(alpha = 0.55f), deep.copy(alpha = 0.35f))))
            glowStroke(body)
            drawLine(ice.copy(alpha = 0.8f), Offset(cx - u * 0.55f, cy - u * 0.12f), Offset(cx + u * 0.55f, cy - u * 0.12f), strokeWidth = strokeW * 0.7f)
            drawCircle(glow, radius = u * 0.23f, center = Offset(cx - u * 0.52f, cy + u * 0.36f))
            drawCircle(ice, radius = u * 0.11f, center = Offset(cx - u * 0.52f, cy + u * 0.36f))
            drawCircle(glow, radius = u * 0.23f, center = Offset(cx + u * 0.52f, cy + u * 0.36f))
            drawCircle(ice, radius = u * 0.11f, center = Offset(cx + u * 0.52f, cy + u * 0.36f))
        }

        HoloIconType.BATTERY_EV -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(glow.copy(alpha = 0.35f), deep.copy(alpha = 0.25f))),
                topLeft = Offset(cx - u * 0.78f, cy - u * 0.46f),
                size = Size(u * 1.44f, u * 0.92f),
                cornerRadius = CornerRadius(u * 0.20f)
            )
            drawRoundRect(
                color = fg,
                topLeft = Offset(cx - u * 0.78f, cy - u * 0.46f),
                size = Size(u * 1.44f, u * 0.92f),
                cornerRadius = CornerRadius(u * 0.20f),
                style = st
            )
            drawRoundRect(color = glow, topLeft = Offset(cx + u * 0.68f, cy - u * 0.20f), size = Size(u * 0.18f, u * 0.40f), cornerRadius = CornerRadius(u * 0.08f))
            val bolt = Path().apply {
                moveTo(cx + u * 0.05f, cy - u * 0.30f)
                lineTo(cx - u * 0.22f, cy + u * 0.04f)
                lineTo(cx + u * 0.04f, cy + u * 0.04f)
                lineTo(cx - u * 0.14f, cy + u * 0.32f)
                lineTo(cx + u * 0.24f, cy - u * 0.04f)
                lineTo(cx - u * 0.04f, cy - u * 0.04f)
                close()
            }
            drawPath(bolt, glow)
            drawPath(bolt, ice, style = Stroke(width = strokeW * 0.4f))
        }

        HoloIconType.FUEL_TANK -> {
            val pump = Path().apply {
                moveTo(cx - u * 0.56f, cy + u * 0.68f)
                lineTo(cx - u * 0.56f, cy - u * 0.56f)
                lineTo(cx + u * 0.22f, cy - u * 0.56f)
                lineTo(cx + u * 0.22f, cy + u * 0.68f)
                close()
            }
            drawPath(pump, Brush.verticalGradient(listOf(glow.copy(alpha = 0.45f), deep.copy(alpha = 0.25f))))
            glowStroke(pump)
            drawRoundRect(color = ice.copy(alpha = 0.85f), topLeft = Offset(cx - u * 0.38f, cy - u * 0.38f), size = Size(u * 0.42f, u * 0.32f), cornerRadius = CornerRadius(u * 0.06f))
            val hose = Path().apply {
                moveTo(cx + u * 0.22f, cy - u * 0.18f)
                lineTo(cx + u * 0.58f, cy - u * 0.18f)
                lineTo(cx + u * 0.58f, cy + u * 0.48f)
                lineTo(cx + u * 0.38f, cy + u * 0.60f)
            }
            glowStroke(hose)
        }

        HoloIconType.RANGE -> {
            drawArc(
                color = glow.copy(alpha = 0.30f),
                startAngle = 140f, sweepAngle = 260f, useCenter = false,
                topLeft = Offset(cx - u * 0.82f, cy - u * 0.78f), size = Size(u * 1.64f, u * 1.64f),
                style = gst
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(deep, glow, ice)),
                startAngle = 140f, sweepAngle = 260f, useCenter = false,
                topLeft = Offset(cx - u * 0.82f, cy - u * 0.78f), size = Size(u * 1.64f, u * 1.64f),
                style = st
            )
            drawLine(glow.copy(alpha = 0.5f), Offset(cx, cy + u * 0.04f), Offset(cx + u * 0.46f, cy - u * 0.40f), strokeWidth = glowW)
            drawLine(ice, Offset(cx, cy + u * 0.04f), Offset(cx + u * 0.46f, cy - u * 0.40f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawCircle(glow, radius = u * 0.16f, center = Offset(cx, cy + u * 0.06f))
        }

        HoloIconType.CLIMATE -> {
            for (i in 0 until 6) {
                val a = (i * 60.0) * PI / 180.0
                val ex = cx + cos(a).toFloat() * u * 0.78f
                val ey = cy + sin(a).toFloat() * u * 0.78f
                drawLine(glow.copy(alpha = 0.40f), Offset(cx, cy), Offset(ex, ey), strokeWidth = glowW, cap = StrokeCap.Round)
                drawLine(fg, Offset(cx, cy), Offset(ex, ey), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)
                drawCircle(ice, radius = u * 0.10f, center = Offset(ex, ey))
            }
            drawCircle(glow, radius = u * 0.24f, center = Offset(cx, cy))
            drawCircle(ice, radius = u * 0.10f, center = Offset(cx, cy))
        }

        HoloIconType.DOORS_WINDOWS -> {
            val door = Path().apply {
                moveTo(cx - u * 0.62f, cy + u * 0.72f)
                lineTo(cx - u * 0.62f, cy - u * 0.20f)
                lineTo(cx - u * 0.18f, cy - u * 0.72f)
                lineTo(cx + u * 0.62f, cy - u * 0.72f)
                lineTo(cx + u * 0.62f, cy + u * 0.72f)
                close()
            }
            drawPath(door, Brush.verticalGradient(listOf(glow.copy(alpha = 0.35f), deep.copy(alpha = 0.28f))))
            glowStroke(door)
            drawLine(ice, Offset(cx - u * 0.56f, cy - u * 0.02f), Offset(cx + u * 0.56f, cy - u * 0.02f), strokeWidth = strokeW * 0.85f)
            drawLine(ice, Offset(cx + u * 0.16f, cy + u * 0.24f), Offset(cx + u * 0.44f, cy + u * 0.24f), strokeWidth = strokeW, cap = StrokeCap.Round)
        }

        HoloIconType.TRUNK -> {
            val rear = Path().apply {
                moveTo(cx - u * 0.78f, cy + u * 0.58f)
                lineTo(cx - u * 0.55f, cy - u * 0.05f)
                lineTo(cx + u * 0.62f, cy - u * 0.05f)
                lineTo(cx + u * 0.78f, cy + u * 0.58f)
                close()
            }
            val lid = Path().apply {
                moveTo(cx - u * 0.48f, cy - u * 0.08f)
                lineTo(cx + u * 0.18f, cy - u * 0.68f)
                lineTo(cx + u * 0.62f, cy - u * 0.52f)
            }
            drawPath(rear, Brush.verticalGradient(listOf(glow.copy(alpha = 0.42f), deep.copy(alpha = 0.25f))))
            glowStroke(rear)
            glowStroke(lid)
            drawCircle(ice, radius = u * 0.12f, center = Offset(cx - u * 0.42f, cy + u * 0.60f))
            drawCircle(ice, radius = u * 0.12f, center = Offset(cx + u * 0.42f, cy + u * 0.60f))
        }

        HoloIconType.LOCK, HoloIconType.UNLOCK -> {
            val shackle = Path().apply {
                if (type == HoloIconType.LOCK) {
                    moveTo(cx - u * 0.36f, cy - u * 0.10f)
                    lineTo(cx - u * 0.36f, cy - u * 0.48f)
                    cubicTo(cx - u * 0.36f, cy - u * 0.86f, cx + u * 0.36f, cy - u * 0.86f, cx + u * 0.36f, cy - u * 0.48f)
                    lineTo(cx + u * 0.36f, cy - u * 0.10f)
                } else {
                    moveTo(cx - u * 0.36f, cy - u * 0.10f)
                    lineTo(cx - u * 0.36f, cy - u * 0.56f)
                    cubicTo(cx - u * 0.36f, cy - u * 0.90f, cx + u * 0.32f, cy - u * 0.90f, cx + u * 0.36f, cy - u * 0.52f)
                }
            }
            glowStroke(shackle)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(glow.copy(alpha = 0.52f), deep.copy(alpha = 0.42f))),
                topLeft = Offset(cx - u * 0.60f, cy - u * 0.10f),
                size = Size(u * 1.20f, u * 0.86f),
                cornerRadius = CornerRadius(u * 0.20f)
            )
            drawRoundRect(
                color = fg,
                topLeft = Offset(cx - u * 0.60f, cy - u * 0.10f),
                size = Size(u * 1.20f, u * 0.86f),
                cornerRadius = CornerRadius(u * 0.20f),
                style = st
            )
            drawCircle(ice, radius = u * 0.14f, center = Offset(cx, cy + u * 0.28f))
        }

        HoloIconType.TIRES_TPMS -> {
            drawCircle(color = glow.copy(alpha = 0.32f), radius = u * 0.72f, center = Offset(cx, cy), style = gst)
            drawCircle(color = fg, radius = u * 0.72f, center = Offset(cx, cy), style = st)
            drawCircle(brush = Brush.radialGradient(listOf(ice, glow, deep)), radius = u * 0.36f, center = Offset(cx, cy))
            for (i in 0 until 5) {
                val a = (i * 72.0 - 90.0) * PI / 180.0
                drawLine(
                    deep,
                    Offset(cx, cy),
                    Offset(cx + cos(a).toFloat() * u * 0.36f, cy + sin(a).toFloat() * u * 0.36f),
                    strokeWidth = strokeW * 0.75f
                )
            }
            drawCircle(ice, radius = u * 0.10f, center = Offset(cx, cy))
        }

        HoloIconType.CAMERA_FRONT_REAR -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(glow.copy(alpha = 0.45f), deep.copy(alpha = 0.30f))),
                topLeft = Offset(cx - u * 0.76f, cy - u * 0.44f),
                size = Size(u * 1.12f, u * 0.88f),
                cornerRadius = CornerRadius(u * 0.20f)
            )
            drawRoundRect(color = fg, topLeft = Offset(cx - u * 0.76f, cy - u * 0.44f), size = Size(u * 1.12f, u * 0.88f), cornerRadius = CornerRadius(u * 0.20f), style = st)
            val lens = Path().apply {
                moveTo(cx + u * 0.36f, cy - u * 0.18f)
                lineTo(cx + u * 0.82f, cy - u * 0.42f)
                lineTo(cx + u * 0.82f, cy + u * 0.42f)
                lineTo(cx + u * 0.36f, cy + u * 0.18f)
                close()
            }
            glowStroke(lens)
            drawCircle(ice, radius = u * 0.19f, center = Offset(cx - u * 0.20f, cy))
        }

        HoloIconType.CAMERA_360 -> {
            drawArc(
                color = glow.copy(alpha = 0.38f), startAngle = 210f, sweepAngle = 300f, useCenter = false,
                topLeft = Offset(cx - u * 0.82f, cy - u * 0.36f), size = Size(u * 1.64f, u * 0.78f), style = gst
            )
            drawArc(
                color = ice, startAngle = 210f, sweepAngle = 300f, useCenter = false,
                topLeft = Offset(cx - u * 0.82f, cy - u * 0.36f), size = Size(u * 1.64f, u * 0.78f), style = st
            )
            drawCircle(brush = Brush.radialGradient(listOf(ice, glow, deep)), radius = u * 0.28f, center = Offset(cx, cy - u * 0.12f))
        }

        HoloIconType.NAVIGATION_MAP -> {
            val arrow = Path().apply {
                moveTo(cx, cy - u * 0.78f)
                lineTo(cx + u * 0.68f, cy + u * 0.64f)
                lineTo(cx, cy + u * 0.28f)
                lineTo(cx - u * 0.68f, cy + u * 0.64f)
                close()
            }
            drawPath(arrow, Brush.linearGradient(listOf(ice, glow, deep)))
            glowStroke(arrow)
        }

        HoloIconType.MUSIC_MEDIA -> {
            val note = Path().apply {
                moveTo(cx - u * 0.22f, cy + u * 0.42f)
                lineTo(cx - u * 0.22f, cy - u * 0.56f)
                lineTo(cx + u * 0.56f, cy - u * 0.72f)
                lineTo(cx + u * 0.56f, cy + u * 0.26f)
            }
            glowStroke(note)
            drawCircle(glow, radius = u * 0.24f, center = Offset(cx - u * 0.42f, cy + u * 0.46f))
            drawCircle(ice, radius = u * 0.11f, center = Offset(cx - u * 0.42f, cy + u * 0.46f))
            drawCircle(glow, radius = u * 0.24f, center = Offset(cx + u * 0.36f, cy + u * 0.30f))
            drawCircle(ice, radius = u * 0.11f, center = Offset(cx + u * 0.36f, cy + u * 0.30f))
        }

        HoloIconType.PHONE -> {
            val handset = Path().apply {
                moveTo(cx - u * 0.54f, cy - u * 0.56f)
                cubicTo(cx - u * 0.78f, cy - u * 0.30f, cx - u * 0.56f, cy + u * 0.22f, cx - u * 0.10f, cy + u * 0.54f)
                cubicTo(cx + u * 0.22f, cy + u * 0.76f, cx + u * 0.58f, cy + u * 0.66f, cx + u * 0.64f, cy + u * 0.38f)
                lineTo(cx + u * 0.36f, cy + u * 0.20f)
                lineTo(cx + u * 0.16f, cy + u * 0.32f)
                lineTo(cx - u * 0.24f, cy - u * 0.08f)
                lineTo(cx - u * 0.14f, cy - u * 0.32f)
                close()
            }
            drawPath(handset, Brush.linearGradient(listOf(ice, glow)))
            glowStroke(handset)
        }

        HoloIconType.BLUETOOTH -> {
            val bt = Path().apply {
                moveTo(cx - u * 0.36f, cy - u * 0.32f)
                lineTo(cx + u * 0.38f, cy + u * 0.32f)
                lineTo(cx, cy + u * 0.74f)
                lineTo(cx, cy - u * 0.74f)
                lineTo(cx + u * 0.38f, cy - u * 0.32f)
                lineTo(cx - u * 0.36f, cy + u * 0.32f)
            }
            glowStroke(bt)
        }

        HoloIconType.WIFI -> {
            for (i in 1..3) {
                val r = u * (0.28f * i)
                drawArc(
                    color = if (i == 3) glow else fg,
                    startAngle = 225f, sweepAngle = 90f, useCenter = false,
                    topLeft = Offset(cx - r, cy + u * 0.42f - r * 1.45f),
                    size = Size(r * 2f, r * 2f),
                    style = st
                )
            }
            drawCircle(ice, radius = u * 0.14f, center = Offset(cx, cy + u * 0.50f))
        }

        HoloIconType.AI_ASSISTANT -> {
            val star = Path().apply {
                moveTo(cx, cy - u * 0.80f)
                quadraticTo(cx + u * 0.14f, cy - u * 0.14f, cx + u * 0.80f, cy)
                quadraticTo(cx + u * 0.14f, cy + u * 0.14f, cx, cy + u * 0.80f)
                quadraticTo(cx - u * 0.14f, cy + u * 0.14f, cx - u * 0.80f, cy)
                quadraticTo(cx - u * 0.14f, cy - u * 0.14f, cx, cy - u * 0.80f)
                close()
            }
            drawCircle(brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.55f), Color.Transparent)), radius = u * 0.88f, center = Offset(cx, cy))
            drawPath(star, Brush.radialGradient(listOf(ice, glow, deep)))
            glowStroke(star)
        }

        HoloIconType.MICROPHONE -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(ice, glow)),
                topLeft = Offset(cx - u * 0.28f, cy - u * 0.72f),
                size = Size(u * 0.56f, u * 0.90f),
                cornerRadius = CornerRadius(u * 0.28f)
            )
            drawArc(
                color = fg, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(cx - u * 0.54f, cy - u * 0.34f), size = Size(u * 1.08f, u * 0.88f),
                style = st
            )
            drawLine(fg, Offset(cx, cy + u * 0.54f), Offset(cx, cy + u * 0.78f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(ice, Offset(cx - u * 0.32f, cy + u * 0.78f), Offset(cx + u * 0.32f, cy + u * 0.78f), strokeWidth = strokeW, cap = StrokeCap.Round)
        }

        HoloIconType.SECURITY_ALARM -> {
            val shield = Path().apply {
                moveTo(cx, cy - u * 0.78f)
                lineTo(cx + u * 0.66f, cy - u * 0.44f)
                cubicTo(cx + u * 0.66f, cy + u * 0.24f, cx + u * 0.32f, cy + u * 0.58f, cx, cy + u * 0.78f)
                cubicTo(cx - u * 0.32f, cy + u * 0.58f, cx - u * 0.66f, cy + u * 0.24f, cx - u * 0.66f, cy - u * 0.44f)
                close()
            }
            drawPath(shield, Brush.verticalGradient(listOf(glow.copy(alpha = 0.48f), deep.copy(alpha = 0.35f))))
            glowStroke(shield)
            val check = Path().apply {
                moveTo(cx - u * 0.26f, cy + u * 0.04f)
                lineTo(cx - u * 0.04f, cy + u * 0.26f)
                lineTo(cx + u * 0.30f, cy - u * 0.20f)
            }
            drawPath(check, ice, style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        HoloIconType.CHARGING_STATION -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(glow.copy(alpha = 0.40f), deep.copy(alpha = 0.28f))),
                topLeft = Offset(cx - u * 0.52f, cy - u * 0.62f),
                size = Size(u * 0.88f, u * 1.32f),
                cornerRadius = CornerRadius(u * 0.16f)
            )
            drawRoundRect(color = fg, topLeft = Offset(cx - u * 0.52f, cy - u * 0.62f), size = Size(u * 0.88f, u * 1.32f), cornerRadius = CornerRadius(u * 0.16f), style = st)
            val bolt = Path().apply {
                moveTo(cx - u * 0.02f, cy - u * 0.36f)
                lineTo(cx - u * 0.24f, cy + u * 0.06f)
                lineTo(cx + u * 0.02f, cy + u * 0.06f)
                lineTo(cx - u * 0.12f, cy + u * 0.42f)
                lineTo(cx + u * 0.20f, cy - u * 0.04f)
                lineTo(cx - u * 0.04f, cy - u * 0.04f)
                close()
            }
            drawPath(bolt, ice)
            val cable = Path().apply {
                moveTo(cx + u * 0.36f, cy - u * 0.20f)
                lineTo(cx + u * 0.66f, cy - u * 0.20f)
                lineTo(cx + u * 0.66f, cy + u * 0.48f)
            }
            glowStroke(cable)
        }

        HoloIconType.TRIP_STATS -> {
            val heights = listOf(0.42f, 0.72f, 0.58f, 0.96f)
            heights.forEachIndexed { idx, hf ->
                val bx = cx - u * 0.68f + idx * u * 0.38f
                val bh = u * 1.15f * hf
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(ice, glow, deep)),
                    topLeft = Offset(bx, cy + u * 0.62f - bh),
                    size = Size(u * 0.26f, bh),
                    cornerRadius = CornerRadius(u * 0.08f)
                )
            }
        }

        HoloIconType.GALAXY_WATCH -> {
            drawLine(glow, Offset(cx - u * 0.26f, cy - u * 0.78f), Offset(cx + u * 0.26f, cy - u * 0.78f), strokeWidth = strokeW * 1.5f, cap = StrokeCap.Round)
            drawLine(glow, Offset(cx - u * 0.26f, cy + u * 0.78f), Offset(cx + u * 0.26f, cy + u * 0.78f), strokeWidth = strokeW * 1.5f, cap = StrokeCap.Round)
            drawCircle(brush = Brush.radialGradient(listOf(deep, Color(0xFF040A14))), radius = u * 0.56f, center = Offset(cx, cy))
            drawCircle(color = glow, radius = u * 0.56f, center = Offset(cx, cy), style = st)
            drawLine(ice, Offset(cx, cy), Offset(cx, cy - u * 0.30f), strokeWidth = strokeW * 0.8f, cap = StrokeCap.Round)
            drawLine(glow, Offset(cx, cy), Offset(cx + u * 0.24f, cy + u * 0.08f), strokeWidth = strokeW * 0.8f, cap = StrokeCap.Round)
        }

        HoloIconType.SETTINGS -> {
            drawCircle(color = glow.copy(alpha = 0.35f), radius = u * 0.52f, center = Offset(cx, cy), style = gst)
            drawCircle(color = fg, radius = u * 0.52f, center = Offset(cx, cy), style = st)
            for (i in 0 until 8) {
                val a = (i * 45.0) * PI / 180.0
                drawLine(
                    fg,
                    Offset(cx + cos(a).toFloat() * u * 0.50f, cy + sin(a).toFloat() * u * 0.50f),
                    Offset(cx + cos(a).toFloat() * u * 0.78f, cy + sin(a).toFloat() * u * 0.78f),
                    strokeWidth = strokeW * 1.3f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(ice, radius = u * 0.18f, center = Offset(cx, cy))
        }

        HoloIconType.LIVE_TV -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(glow.copy(alpha = 0.42f), deep.copy(alpha = 0.28f))),
                topLeft = Offset(cx - u * 0.78f, cy - u * 0.50f),
                size = Size(u * 1.56f, u * 0.98f),
                cornerRadius = CornerRadius(u * 0.18f)
            )
            drawRoundRect(color = fg, topLeft = Offset(cx - u * 0.78f, cy - u * 0.50f), size = Size(u * 1.56f, u * 0.98f), cornerRadius = CornerRadius(u * 0.18f), style = st)
            val play = Path().apply {
                moveTo(cx - u * 0.18f, cy - u * 0.24f)
                lineTo(cx + u * 0.28f, cy - u * 0.01f)
                lineTo(cx - u * 0.18f, cy + u * 0.22f)
                close()
            }
            drawPath(play, ice)
            drawLine(fg, Offset(cx - u * 0.36f, cy + u * 0.68f), Offset(cx + u * 0.36f, cy + u * 0.68f), strokeWidth = strokeW, cap = StrokeCap.Round)
        }

        HoloIconType.RADIO -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(glow.copy(alpha = 0.40f), deep.copy(alpha = 0.28f))),
                topLeft = Offset(cx - u * 0.74f, cy - u * 0.36f),
                size = Size(u * 1.48f, u * 0.96f),
                cornerRadius = CornerRadius(u * 0.18f)
            )
            drawRoundRect(color = fg, topLeft = Offset(cx - u * 0.74f, cy - u * 0.36f), size = Size(u * 1.48f, u * 0.96f), cornerRadius = CornerRadius(u * 0.18f), style = st)
            drawLine(glow, Offset(cx - u * 0.38f, cy - u * 0.36f), Offset(cx + u * 0.38f, cy - u * 0.76f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawCircle(ice, radius = u * 0.22f, center = Offset(cx - u * 0.30f, cy + u * 0.14f))
            drawLine(ice, Offset(cx + u * 0.12f, cy + u * 0.02f), Offset(cx + u * 0.50f, cy + u * 0.02f), strokeWidth = strokeW * 0.8f)
            drawLine(glow, Offset(cx + u * 0.12f, cy + u * 0.26f), Offset(cx + u * 0.50f, cy + u * 0.26f), strokeWidth = strokeW * 0.8f)
        }

        HoloIconType.APPS_GRID -> {
            val offsets = listOf(-0.36f to -0.36f, 0.36f to -0.36f, -0.36f to 0.36f, 0.36f to 0.36f)
            offsets.forEachIndexed { idx, (ox, oy) ->
                drawRoundRect(
                    brush = Brush.linearGradient(if (idx == 0) listOf(ice, glow) else listOf(glow, deep)),
                    topLeft = Offset(cx + u * (ox - 0.22f), cy + u * (oy - 0.22f)),
                    size = Size(u * 0.44f, u * 0.44f),
                    cornerRadius = CornerRadius(u * 0.12f)
                )
            }
        }

        HoloIconType.THEME_CYCLE -> {
            drawCircle(brush = Brush.linearGradient(listOf(ice, glow, deep)), radius = u * 0.60f, center = Offset(cx, cy), style = st)
            val crescent = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - u * 0.34f, cy - u * 0.34f, cx + u * 0.34f, cy + u * 0.34f))
            }
            drawPath(crescent, glow.copy(alpha = 0.55f))
            drawCircle(ice, radius = u * 0.18f, center = Offset(cx - u * 0.14f, cy - u * 0.14f))
        }
    }
}

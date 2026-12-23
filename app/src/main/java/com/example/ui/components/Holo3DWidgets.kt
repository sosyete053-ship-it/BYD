package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiUiState
import com.example.ui.theme.CockpitColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Translucent Holographic Frosted Glass Panel with thin turquoise / ice-blue refraction rim
 * and ambient depth elevation. Adapts seamlessly between Dark Anthracite and Crystal Day mode.
 */
@Composable
fun HoloGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = CockpitColors
    val borderBrush = if (highlighted) {
        Brush.linearGradient(listOf(Color(0xFFCFF8FF), palette.turquoise, palette.accent))
    } else {
        Brush.linearGradient(
            if (palette.isDark) listOf(Color(0x88B8F3FF), Color(0x4400F0FF), Color(0x441B3E60))
            else listOf(Color.White, Color(0x9900B4D8), Color(0x558CC4E8))
        )
    }

    val bgBrush = if (palette.isDark) {
        Brush.verticalGradient(listOf(Color(0xE013243B), Color(0xEB0B1422), Color(0xF2070E18)))
    } else {
        Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xEBF0F8FF), Color(0xE0E0EFFA)))
    }

    val clickableMod = if (onClick != null) modifier.clickable { onClick() } else modifier

    Surface(
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(if (highlighted) 1.4.dp else 1.dp, borderBrush),
        modifier = clickableMod.shadow(
            elevation = if (highlighted) 12.dp else 6.dp,
            shape = shape,
            ambientColor = palette.turquoise.copy(alpha = if (palette.isDark) 0.35f else 0.20f),
            spotColor = palette.accent.copy(alpha = if (palette.isDark) 0.45f else 0.22f)
        )
    ) {
        Box(modifier = Modifier.background(bgBrush)) {
            content()
        }
    }
}

/**
 * Live Filling Holographic Battery & Range Gauge.
 * Animates fill sweep smoothly against real authorized telemetry; honestly renders
 * "Veri mevcut değil" when official BYD Cloud API is disconnected.
 */
@Composable
fun HoloBatteryRing(
    batteryPercent: Int,
    rangeKm: Int,
    authorized: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    onClick: (() -> Unit)? = null
) {
    val palette = CockpitColors
    val animatedPct by animateFloatAsState(
        targetValue = if (authorized) batteryPercent.coerceIn(0, 100) / 100f else 0.06f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "holo_battery_fill"
    )
    val inf = rememberInfiniteTransition(label = "holo_ring_spin")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "holo_spin"
    )

    val boxMod = if (onClick != null) modifier.size(size).clickable { onClick() } else modifier.size(size)

    Box(contentAlignment = Alignment.Center, modifier = boxMod) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val cx = w / 2f
            val cy = this.size.height / 2f
            val outerStroke = 12.dp.toPx()
            val pad = outerStroke / 2f + 10.dp.toPx()
            val arcSize = Size(w - pad * 2f, this.size.height - pad * 2f)

            // Ambient holographic core glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.turquoise.copy(alpha = if (palette.isDark) 0.22f else 0.14f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.48f
                ),
                center = Offset(cx, cy),
                radius = w * 0.48f
            )

            // Subtle rotating holographic dashed orbital ring
            rotate(spin, pivot = Offset(cx, cy)) {
                for (i in 0 until 24) {
                    val ang = (i * 15.0) * PI / 180.0
                    val r1 = w * 0.47f
                    val r2 = w * (if (i % 6 == 0) 0.50f else 0.485f)
                    drawLine(
                        color = palette.turquoise.copy(alpha = if (i % 6 == 0) 0.65f else 0.22f),
                        start = Offset(cx + cos(ang).toFloat() * r1, cy + sin(ang).toFloat() * r1),
                        end = Offset(cx + cos(ang).toFloat() * r2, cy + sin(ang).toFloat() * r2),
                        strokeWidth = if (i % 6 == 0) 3f else 1.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Track arc
            drawArc(
                color = if (palette.isDark) Color(0xFF13263E) else Color(0xFFD0E6F5),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            val sweep = 260f * animatedPct
            // Soft outer neon halo arc
            drawArc(
                color = palette.turquoise.copy(alpha = 0.35f),
                startAngle = 140f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = outerStroke * 1.9f, cap = StrokeCap.Round)
            )
            // Primary luminous crystal sweep arc
            drawArc(
                brush = Brush.sweepGradient(listOf(palette.accent, palette.turquoise, Color(0xFFCFF8FF), palette.accent)),
                startAngle = 140f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            // Glowing tip bead at end of live arc
            val tipRad = ((140f + sweep) * PI / 180.0).toFloat()
            val radius = arcSize.width / 2f
            val tipOffset = Offset(cx + cos(tipRad) * radius, cy + sin(tipRad) * radius)
            drawCircle(color = palette.turquoise.copy(alpha = 0.55f), radius = outerStroke * 0.9f, center = tipOffset)
            drawCircle(color = Color.White, radius = outerStroke * 0.42f, center = tipOffset)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (authorized) "$rangeKm" else "—",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = if (authorized) "km menzil • %$batteryPercent" else "Veri mevcut değil",
                style = MaterialTheme.typography.labelMedium,
                color = if (authorized) palette.turquoise else palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Interactive Holographic Climate Temperature Ring (16–30°C).
 * Shifts color smoothly from Ice Blue (16°C) → Turquoise → Electric Blue → Amber (30°C).
 */
@Composable
fun HoloClimateRing(
    tempC: Int,
    authorized: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val frac = ((tempC - 16f) / 14f).coerceIn(0f, 1f)
    val animatedFrac by animateFloatAsState(frac, tween(350), label = "holo_temp_ring")
    val ringColor = when {
        tempC <= 19 -> Color(0xFFB8F3FF)
        tempC <= 23 -> Color(0xFF00F0FF)
        tempC <= 26 -> Color(0xFF00A8FF)
        else -> Color(0xFFF5B014)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Holo3DIcon(
            type = HoloIconType.CLIMATE,
            contentDescription = "Sıcaklığı azalt",
            size = 48.dp,
            circular = true,
            active = true,
            accentColor = Color(0xFF8BE8FF),
            onClick = onDecrease
        )

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sw = 9.dp.toPx()
                val pad = sw / 2f + 4.dp.toPx()
                val sz = Size(size.width - pad * 2f, size.height - pad * 2f)
                drawArc(
                    color = if (palette.isDark) Color(0xFF13263E) else Color(0xFFD0E6F5),
                    startAngle = 140f, sweepAngle = 260f, useCenter = false,
                    topLeft = Offset(pad, pad), size = sz, style = Stroke(sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor.copy(alpha = 0.35f),
                    startAngle = 140f, sweepAngle = 260f * animatedFrac, useCenter = false,
                    topLeft = Offset(pad, pad), size = sz, style = Stroke(sw * 1.75f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = 140f, sweepAngle = 260f * animatedFrac, useCenter = false,
                    topLeft = Offset(pad, pad), size = sz, style = Stroke(sw, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${tempC}°C", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ringColor)
                Text(if (authorized) "Hedef" else "Önizleme", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }

        Holo3DIcon(
            type = HoloIconType.RANGE,
            contentDescription = "Sıcaklığı artır",
            size = 48.dp,
            circular = true,
            active = true,
            accentColor = Color(0xFFF5B014),
            onClick = onIncrease
        )
    }
}

/**
 * Animated 3D Holographic AI Assistant Sphere with rotating gyro orbitals and dynamic
 * voice wave pulses reacting to Idle / Listening / Thinking / Speaking states.
 */
@Composable
fun HoloAiOrb(
    aiState: AiUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val inf = rememberInfiniteTransition(label = "holo_ai_orb")
    val spinFast by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when (aiState) {
                    is AiUiState.Thinking -> 1600
                    is AiUiState.Listening, is AiUiState.Speaking -> 2400
                    else -> 6500
                },
                easing = LinearEasing
            )
        ),
        label = "orb_spin"
    )
    val wave by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when (aiState) {
                    is AiUiState.Listening, is AiUiState.Speaking -> 900
                    is AiUiState.Thinking -> 1200
                    else -> 2800
                },
                easing = FastOutSlowInEasing
            ),
            RepeatMode.Restart
        ),
        label = "orb_wave"
    )

    val coreColor = when (aiState) {
        is AiUiState.Listening -> Color(0xFF00F0FF)
        is AiUiState.Thinking -> Color(0xFF0099FF)
        is AiUiState.Speaking -> Color(0xFF10E5A5)
        is AiUiState.Error -> Color(0xFFFF4D6D)
        else -> Color(0xFF00D4FF)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clickable { onClick() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val cx = w / 2f
            val cy = this.size.height / 2f

            // Expanding audio wave ring
            val waveR = w * (0.28f + wave * 0.22f)
            drawCircle(
                color = coreColor.copy(alpha = (1f - wave) * (if (aiState is AiUiState.Idle) 0.25f else 0.72f)),
                radius = waveR,
                center = Offset(cx, cy),
                style = Stroke(width = if (aiState is AiUiState.Idle) 2f else 4f)
            )
            // Outer atmospheric crystal halo
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(coreColor.copy(alpha = 0.42f), Color(0xFF0066CC).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.46f
                ),
                radius = w * 0.46f,
                center = Offset(cx, cy)
            )

            // Rotating tilted holographic gyro rings
            rotate(spinFast, pivot = Offset(cx, cy)) {
                drawOval(
                    color = coreColor.copy(alpha = 0.75f),
                    topLeft = Offset(cx - w * 0.34f, cy - w * 0.14f),
                    size = Size(w * 0.68f, w * 0.28f),
                    style = Stroke(width = 2.6f)
                )
            }
            rotate(-spinFast * 0.7f + 55f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color(0xFFCFF8FF).copy(alpha = 0.60f),
                    topLeft = Offset(cx - w * 0.32f, cy - w * 0.12f),
                    size = Size(w * 0.64f, w * 0.24f),
                    style = Stroke(width = 2.0f)
                )
            }

            // Central luminous 3D glass sphere
            val sphereR = w * 0.23f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, coreColor, Color(0xFF004099)),
                    center = Offset(cx - sphereR * 0.28f, cy - sphereR * 0.28f),
                    radius = sphereR * 1.45f
                ),
                radius = sphereR,
                center = Offset(cx, cy)
            )
            // Specular highlight dot
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = sphereR * 0.26f,
                center = Offset(cx - sphereR * 0.30f, cy - sphereR * 0.30f)
            )
        }
    }
}

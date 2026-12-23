package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.withFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TriStateStatus
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.vehicle.CameraPresetAngle
import com.example.data.vehicle.EcosystemDeviceType
import com.example.data.vehicle.ModelLodProfile
import com.example.data.vehicle.SharedVehicle3DState
import com.example.data.vehicle.Vehicle3DModelManager
import com.example.data.vehicle.Vehicle3DViewMode
import com.example.data.vehicle.monotonicNowMs
import com.example.ui.theme.CockpitColors
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class CarHotspot(
    val label: String,
    val pos: Vec3
) {
    DOORS("Kapılar", Vec3(0.05f, 0.25f, 0.96f)),
    TRUNK("Bagaj", Vec3(-2.18f, 0.36f, 0.0f)),
    WINDOWS("Camlar", Vec3(-0.20f, 0.84f, 0.72f)),
    CLIMATE("Klima", Vec3(0.32f, 0.80f, 0.0f)),
    TIRE_FL("Ön Sol Lastik", Vec3(1.40f, -0.34f, 0.92f)),
    TIRE_FR("Ön Sağ Lastik", Vec3(1.40f, -0.34f, -0.92f)),
    TIRE_RL("Arka Sol Lastik", Vec3(-1.38f, -0.34f, 0.92f)),
    TIRE_RR("Arka Sağ Lastik", Vec3(-1.38f, -0.34f, -0.92f))
}

data class Vec3(val x: Float, val y: Float, val z: Float)

private data class Face3D(
    val verts: List<Vec3>,
    val baseColor: Color,
    val specStrength: Float = 0.55f,
    val isGlass: Boolean = false,
    val isLightBar: Boolean = false,
    val glowColor: Color? = null,
    val strokeColor: Color? = null,
    val group: CarHotspot? = null
)

private data class Projected2D(val x: Float, val y: Float, val depth: Float)

private data class BodyStation(
    val x: Float,
    val yBot: Float,
    val yBelt: Float,
    val yRoof: Float,
    val hwBot: Float,
    val hwBelt: Float,
    val hwRoof: Float
)

/**
 * Rebuilt Curved Multi-Station 3D BYD Seal U DM-i Design (Radiant Red / Crimson Metallic Edition).
 * Uses lofted SUV cross-sections (bumper nose → sculpted hood → panoramic coupe roofline →
 * fastback rear deck → diffuser), bi-color aero alloy wheels with crimson brake calipers,
 * full-width glowing LED tail bar, shark-fin antenna, satin roof rails, and a 3D crimson studio beam.
 * Always defaults to live 360° continuous rotation across Phone, BYD Multimedia, and Galaxy Watch 7.
 */
@Composable
fun InteractiveByd3DView(
    remoteSnapshot: VehicleRemoteSnapshot,
    onOpenRemoteControl: () -> Unit,
    lodProfile: ModelLodProfile = ModelLodProfile.PHONE_INTERACTIVE,
    showHotspots: Boolean = true,
    showPresetBar: Boolean = true,
    startInPhotoMode: Boolean = false,
    autoRotateByDefault: Boolean = true,
    modelManager: Vehicle3DModelManager? = null,
    sourceDevice: EcosystemDeviceType = EcosystemDeviceType.PHONE,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val sharedState by (modelManager?.sharedState?.collectAsStateWithLifecycle()
        ?: remember {
            mutableStateOf(
                SharedVehicle3DState(
                    autoRotate = autoRotateByDefault,
                    viewMode = if (startInPhotoMode) Vehicle3DViewMode.PHOTO else Vehicle3DViewMode.SKETCHFAB_360
                )
            )
        })

    var localFallbackState by remember(startInPhotoMode, autoRotateByDefault) {
        mutableStateOf(
            SharedVehicle3DState(
                autoRotate = autoRotateByDefault,
                viewMode = if (startInPhotoMode) Vehicle3DViewMode.PHOTO else Vehicle3DViewMode.SKETCHFAB_360
            )
        )
    }

    val activeState = if (modelManager != null) sharedState else localFallbackState
    val viewMode = activeState.viewMode
    val showPhotoMode = activeState.showPhotoMode
    val isLocal3D = viewMode == Vehicle3DViewMode.LOCAL_HOLO_3D
    val pitchDeg = activeState.pitchDeg
    val zoomFactor = activeState.zoomFactor
    val autoRotate = activeState.autoRotate
    val selectedHotspot = activeState.selectedHotspotKey?.let { key ->
        CarHotspot.entries.firstOrNull { it.name == key }
    }

    var yawDeg by remember { mutableFloatStateOf(activeState.resolveYawDeg()) }

    LaunchedEffect(activeState, viewMode) {
        yawDeg = activeState.resolveYawDeg()
        while (activeState.autoRotate && viewMode == Vehicle3DViewMode.LOCAL_HOLO_3D) {
            withFrameMillis {
                yawDeg = activeState.resolveYawDeg(monotonicNowMs())
            }
        }
    }

    val applyDrag: (Float, Float, Float) -> Unit = { panX, panY, zoom ->
        if (modelManager != null) {
            modelManager.applyTransformGesture(panX, panY, zoom, sourceDevice)
        } else {
            val now = monotonicNowMs()
            val curYaw = localFallbackState.resolveYawDeg(now)
            localFallbackState = localFallbackState.copy(
                viewMode = Vehicle3DViewMode.LOCAL_HOLO_3D,
                baseYawDeg = curYaw + panX * 0.58f,
                pitchDeg = (localFallbackState.pitchDeg - panY * 0.25f).coerceIn(4f, 42f),
                zoomFactor = (localFallbackState.zoomFactor * zoom).coerceIn(0.72f, 1.98f),
                autoRotate = false,
                activePreset = null,
                anchorTimeMs = now,
                lastUpdatedBy = sourceDevice
            )
        }
    }

    val setViewModeState: (Vehicle3DViewMode) -> Unit = { mode ->
        if (modelManager != null) {
            modelManager.setViewMode(mode, sourceDevice)
        } else {
            val now = monotonicNowMs()
            localFallbackState = localFallbackState.copy(
                viewMode = mode,
                baseYawDeg = localFallbackState.resolveYawDeg(now),
                autoRotate = mode != Vehicle3DViewMode.PHOTO,
                selectedHotspotKey = if (mode != Vehicle3DViewMode.LOCAL_HOLO_3D) null else localFallbackState.selectedHotspotKey,
                anchorTimeMs = now,
                lastUpdatedBy = sourceDevice
            )
        }
    }

    val setAutoRotateState: (Boolean) -> Unit = { enabled ->
        if (modelManager != null) {
            modelManager.setAutoRotate(enabled, sourceDevice)
        } else {
            val now = monotonicNowMs()
            localFallbackState = localFallbackState.copy(
                baseYawDeg = localFallbackState.resolveYawDeg(now),
                autoRotate = enabled,
                viewMode = if (enabled && localFallbackState.viewMode == Vehicle3DViewMode.PHOTO) {
                    Vehicle3DViewMode.LOCAL_HOLO_3D
                } else {
                    localFallbackState.viewMode
                },
                anchorTimeMs = now,
                lastUpdatedBy = sourceDevice
            )
        }
    }

    val selectHotspotState: (CarHotspot?) -> Unit = { spot ->
        if (modelManager != null) {
            modelManager.toggleHotspot(spot?.name, sourceDevice)
        } else {
            val now = monotonicNowMs()
            val next = if (spot != null && localFallbackState.selectedHotspotKey == spot.name) null else spot?.name
            localFallbackState = localFallbackState.copy(
                baseYawDeg = localFallbackState.resolveYawDeg(now),
                selectedHotspotKey = next,
                anchorTimeMs = now,
                lastUpdatedBy = sourceDevice
            )
        }
    }

    val applyPresetState: (CameraPresetAngle) -> Unit = { preset ->
        if (modelManager != null) {
            modelManager.applyPreset(preset, sourceDevice)
        } else {
            val now = monotonicNowMs()
            localFallbackState = localFallbackState.copy(
                viewMode = Vehicle3DViewMode.LOCAL_HOLO_3D,
                baseYawDeg = preset.yawDeg,
                pitchDeg = preset.pitchDeg,
                zoomFactor = preset.zoom,
                autoRotate = preset == CameraPresetAngle.HERO,
                activePreset = preset,
                anchorTimeMs = now,
                lastUpdatedBy = sourceDevice
            )
        }
    }

    val resetViewState: () -> Unit = {
        if (modelManager != null) {
            modelManager.reset(sourceDevice)
        } else {
            localFallbackState = SharedVehicle3DState(
                viewMode = Vehicle3DViewMode.LOCAL_HOLO_3D,
                anchorTimeMs = monotonicNowMs(),
                lastUpdatedBy = sourceDevice
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "holo_pulse")
    val pulseFactor by pulseTransition.animateFloat(
        initialValue = if (lodProfile == ModelLodProfile.WATCH_ECO_STATIC) 1.0f else 0.94f,
        targetValue = if (lodProfile == ModelLodProfile.WATCH_ECO_STATIC) 1.0f else 1.06f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val meshFaces = remember(palette.isDark, selectedHotspot) {
        buildCurvedSealUHoloMesh(
            accent = palette.accent,
            holoCyan = palette.turquoise,
            selected = selectedHotspot
        )
    }

    val isWatch = lodProfile == ModelLodProfile.WATCH_ECO_STATIC

    Surface(
        color = if (palette.isDark) Color(0xFF060C16) else Color(0xFFEAF4FC),
        shape = RoundedCornerShape(if (isWatch) 100.dp else 26.dp),
        border = BorderStroke(1.2.dp, if (palette.isDark) Color(0xFF1F5D88) else Color(0xFF7BC4E8)),
        shadowElevation = 16.dp,
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (palette.isDark) listOf(Color(0xFF0B182C), Color(0xFF050A12), Color(0xFF081424))
                        else listOf(Color(0xFFF4FAFF), Color(0xFFDCEEFB), Color(0xFFCDE5F8))
                    )
                )
        ) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
            val scale = (minOf(widthPx, heightPx) * 0.26f * zoomFactor).coerceAtLeast(26f)
            val centerOffset = Offset(widthPx * 0.5f, heightPx * 0.54f)

            Crossfade(
                targetState = viewMode,
                animationSpec = tween(320),
                label = "photo_3d_crossfade"
            ) { mode ->
                when (mode) {
                    Vehicle3DViewMode.SKETCHFAB_360 -> {
                        Sketchfab360EmbedView(
                            autoRotate = autoRotate,
                            isDark = palette.isDark,
                            compact = isWatch,
                            onFallbackToLocal3D = { setViewModeState(Vehicle3DViewMode.LOCAL_HOLO_3D) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Vehicle3DViewMode.PHOTO -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                            .pointerInput(modelManager, sourceDevice) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    if (abs(pan.x) > 4f || abs(pan.y) > 4f || abs(zoom - 1f) > 0.04f) {
                                        applyDrag(pan.x, pan.y, zoom)
                                    }
                                }
                            }
                            .testTag("byd_user_hero_photo")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.byd_seal_u_user_hero),
                            contentDescription = "2025 BYD Seal U DM-i Design",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF2B080F).copy(alpha = 0.28f),
                                            Color.Transparent,
                                            Color(0xFF0A0406).copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )
                    }
                    }
                    Vehicle3DViewMode.LOCAL_HOLO_3D -> {
                        Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(modelManager, sourceDevice) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    applyDrag(pan.x, pan.y, zoom)
                                }
                            }
                            .testTag("byd_3d_canvas")
                    ) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.54f
                        val s = (minOf(size.width, size.height) * 0.26f * zoomFactor).coerceAtLeast(26f)

                        drawHoloStudioStage(pulseFactor, palette.isDark)

                        val ringColor = when (remoteSnapshot.doorsLockedStatus) {
                            TriStateStatus.LOCKED -> palette.success
                            TriStateStatus.UNLOCKED -> palette.caution
                            else -> Color(0xFF00F0FF)
                        }
                        drawFloorTurntable(cx, cy, s, yawDeg, pitchDeg, ringColor, pulseFactor)

                        val lightKey = normalize(Vec3(-0.48f, 0.86f, 0.52f))
                        val lightRim = normalize(Vec3(0.62f, 0.35f, -0.70f))
                        val viewDir = normalize(Vec3(0f, 0.24f, 1f))

                        val sortedFaces = meshFaces.map { face ->
                            val proj = face.verts.map { projectPoint(it, yawDeg, pitchDeg, s, cx, cy) }
                            val avgDepth = proj.map { it.depth }.average().toFloat()
                            Triple(face, proj, avgDepth)
                        }.sortedBy { it.third }

                        sortedFaces.forEach { (face, proj, _) ->
                            if (proj.size < 3) return@forEach
                            val path = Path().apply {
                                moveTo(proj[0].x, proj[0].y)
                                for (i in 1 until proj.size) lineTo(proj[i].x, proj[i].y)
                                close()
                            }
                            if (face.glowColor != null) {
                                drawPath(
                                    path,
                                    color = face.glowColor.copy(alpha = 0.48f),
                                    style = Stroke(width = 10f, cap = StrokeCap.Round)
                                )
                            }
                            val fillColor = if (face.isLightBar) {
                                face.baseColor
                            } else {
                                val n = computeRotatedNormal(face.verts, yawDeg, pitchDeg)
                                val keyDiff = abs(dot(n, lightKey)).coerceIn(0.18f, 1f)
                                val rimDiff = abs(dot(n, lightRim)).coerceIn(0f, 1f) * 0.46f
                                val halfVec = normalize(add(lightKey, viewDir))
                                val spec = abs(dot(n, halfVec)).let { it * it * it * it * it * it * it * it } * face.specStrength
                                shadeHoloClearcoat(face.baseColor, keyDiff, rimDiff, spec, face.isGlass)
                            }
                            drawPath(path, color = fillColor)
                            val edge = face.strokeColor
                                ?: if (face.isGlass) Color(0xFFB8F3FF).copy(alpha = 0.24f)
                                else Color(0xFF00C2FF).copy(alpha = 0.20f)
                            drawPath(
                                path,
                                color = edge,
                                style = Stroke(width = if (face.isLightBar) 1.5f else 0.75f)
                            )
                        }

                        // Bi-color aero wheels with luminous turquoise brake calipers
                        drawAeroWheel(Vec3(1.40f, -0.34f, 0.90f), yawDeg, pitchDeg, s, cx, cy, selectedHotspot == CarHotspot.TIRE_FL)
                        drawAeroWheel(Vec3(1.40f, -0.34f, -0.90f), yawDeg, pitchDeg, s, cx, cy, selectedHotspot == CarHotspot.TIRE_FR)
                        drawAeroWheel(Vec3(-1.38f, -0.34f, 0.90f), yawDeg, pitchDeg, s, cx, cy, selectedHotspot == CarHotspot.TIRE_RL)
                        drawAeroWheel(Vec3(-1.38f, -0.34f, -0.90f), yawDeg, pitchDeg, s, cx, cy, selectedHotspot == CarHotspot.TIRE_RR)
                        }
                    }
                }
            }

            // 3D-Projected Holographic Info Dots (Local Holo 3D mode only)
            if (showHotspots && isLocal3D) {
                CarHotspot.entries.forEach { spot ->
                    val p = projectPoint(spot.pos, yawDeg, pitchDeg, scale, centerOffset.x, centerOffset.y)
                    val isSelected = selectedHotspot == spot
                    if (p.depth > -0.95f) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (p.x - 24.dp.toPx()).roundToInt(),
                                        (p.y - 24.dp.toPx()).roundToInt()
                                    )
                                }
                                .size(48.dp)
                                .clickable { selectHotspotState(spot) }
                                .testTag("hotspot_${spot.name.lowercase()}")
                        ) {
                            Surface(
                                color = if (isSelected) Color(0xFF00F0FF) else Color.White.copy(alpha = 0.95f),
                                shape = CircleShape,
                                border = BorderStroke(2.dp, if (isSelected) Color.White else Color(0xFF00A8FF)),
                                shadowElevation = 8.dp,
                                modifier = Modifier.size(if (isSelected) 16.dp else 12.dp)
                            ) {}
                        }
                    }
                }
            }

            if (!isWatch) {
                // Top Left Title & Honest Lock Status
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "2025 BYD Seal U DM-i • 3D",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val lockIcon = if (remoteSnapshot.doorsLockedStatus == TriStateStatus.UNLOCKED) Icons.Rounded.LockOpen else Icons.Rounded.Lock
                        val lockLabel = when (remoteSnapshot.doorsLockedStatus) {
                            TriStateStatus.LOCKED -> "Kilitli (Doğrulandı)"
                            TriStateStatus.UNLOCKED -> "Kilit Açık (Doğrulandı)"
                            else -> "Temsili 3D • API Bağlı Değil"
                        }
                        Icon(lockIcon, contentDescription = null, tint = palette.turquoise, modifier = Modifier.size(13.dp))
                        Text(lockLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    if (modelManager != null) {
                        val syncText = when (viewMode) {
                            Vehicle3DViewMode.SKETCHFAB_360 -> "Eşitli • Sketchfab 360° • ${activeState.lastUpdatedBy.label}"
                            Vehicle3DViewMode.LOCAL_HOLO_3D -> "Eşitli 3D • ${yawDeg.toInt()}° • ${activeState.lastUpdatedBy.label}"
                            Vehicle3DViewMode.PHOTO -> "Eşitli Fotoğraf • ${activeState.lastUpdatedBy.label}"
                        }
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.turquoise.copy(alpha = 0.88f)
                        )
                    }
                }

                // Top Right Auto-Rotate + Reset Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (!showPhotoMode) {
                        IconButton(onClick = { setAutoRotateState(!autoRotate) }) {
                            Icon(
                                imageVector = if (autoRotate) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (autoRotate) "Döndürmeyi durdur" else "360° döndür",
                                tint = palette.turquoise
                            )
                        }
                        IconButton(onClick = resetViewState) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Açıyı sıfırla", tint = palette.textSecondary)
                        }
                    }
                }
            }

            // Bottom Synced Mode Bar + Camera Presets
            if (!isWatch && selectedHotspot == null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Vehicle3DViewMode.entries.forEach { modeOption ->
                        val active = viewMode == modeOption
                        Surface(
                            color = if (active) Color(0xFF008CE6) else if (palette.isDark) Color(0xD90A1728) else Color(0xEBFFFFFF),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) Color(0xFF7CEEFF) else palette.border
                            ),
                            modifier = Modifier
                                .clickable { setViewModeState(modeOption) }
                                .testTag("mode_${modeOption.name.lowercase()}")
                        ) {
                            Text(
                                text = modeOption.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else palette.textPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (showPresetBar && isLocal3D) {
                        CameraPresetAngle.entries.forEach { preset ->
                            val isActivePreset = activeState.activePreset == preset
                            Surface(
                                color = if (isActivePreset) Color(0xFF008CE6) else if (palette.isDark) Color(0xCC0D1B2E) else Color(0xE6FFFFFF),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActivePreset) Color(0xFF7CEEFF)
                                    else if (palette.isDark) Color(0xFF1E5D8A) else Color(0xFF7BC4E8)
                                ),
                                modifier = Modifier.clickable { applyPresetState(preset) }
                            ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActivePreset) Color.White else palette.textPrimary,
                                fontWeight = if (isActivePreset) FontWeight.Bold else FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Selected Hotspot Detail Card
            AnimatedVisibility(
                visible = selectedHotspot != null && isLocal3D && !isWatch,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                selectedHotspot?.let { spot ->
                    val (statusText, detailText) = describeHotspotRealData(spot, remoteSnapshot)
                    Surface(
                        color = if (palette.isDark) Color(0xEE0A182B) else Color(0xF5FFFFFF),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, palette.turquoise),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(spot.label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                Text(statusText, style = MaterialTheme.typography.labelLarge, color = palette.turquoise)
                                Text(detailText, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onOpenRemoteControl) {
                                    Text("Kontrol", color = palette.turquoise, fontWeight = FontWeight.Bold)
                                }
                                IconButton(onClick = { selectHotspotState(null) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHoloStudioStage(pulse: Float, isDark: Boolean) {
    // Diagonal holographic cyan/electric-blue studio beam + volumetric halo
    val beam = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width * 0.28f, 0f)
        lineTo(size.width * 0.62f, size.height)
        lineTo(size.width * 0.14f, size.height)
        close()
    }
    drawPath(
        path = beam,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF00D4FF).copy(alpha = if (isDark) 0.34f else 0.20f),
                Color(0xFF0066CC).copy(alpha = if (isDark) 0.18f else 0.10f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.48f, size.height * 0.78f)
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF00E5FF).copy(alpha = (if (isDark) 0.28f else 0.18f) * pulse),
                Color(0xFF004C99).copy(alpha = if (isDark) 0.14f else 0.08f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.54f),
            radius = size.minDimension * 0.68f
        ),
        center = Offset(size.width * 0.5f, size.height * 0.54f),
        radius = size.minDimension * 0.68f
    )
}

private fun DrawScope.drawFloorTurntable(
    cx: Float,
    cy: Float,
    scale: Float,
    yawDeg: Float,
    pitchDeg: Float,
    color: Color,
    pulse: Float
) {
    val outer = Path()
    val inner = Path()
    val segs = 56
    val rx = 2.75f * pulse
    val rz = 1.54f * pulse
    for (i in 0..segs) {
        val a = (i.toFloat() / segs) * (2f * PI.toFloat())
        val p1 = projectPoint(Vec3(cos(a) * rx, -0.62f, sin(a) * rz), yawDeg, pitchDeg, scale, cx, cy)
        val p2 = projectPoint(Vec3(cos(a) * (rx * 0.86f), -0.61f, sin(a) * (rz * 0.86f)), yawDeg, pitchDeg, scale, cx, cy)
        if (i == 0) {
            outer.moveTo(p1.x, p1.y)
            inner.moveTo(p2.x, p2.y)
        } else {
            outer.lineTo(p1.x, p1.y)
            inner.lineTo(p2.x, p2.y)
        }
    }
    drawPath(outer, color = color.copy(alpha = 0.72f), style = Stroke(width = 3.2f))
    drawPath(inner, color = Color(0xFFB8F3FF).copy(alpha = 0.34f), style = Stroke(width = 1.6f))

    val shadow = Path()
    for (i in 0..36) {
        val a = (i.toFloat() / 36f) * (2f * PI.toFloat())
        val pt = projectPoint(Vec3(cos(a) * 2.34f, -0.60f, sin(a) * 1.12f), yawDeg, pitchDeg, scale, cx, cy)
        if (i == 0) shadow.moveTo(pt.x, pt.y) else shadow.lineTo(pt.x, pt.y)
    }
    drawPath(shadow, color = Color(0xFF001222).copy(alpha = 0.62f))
}

private fun DrawScope.drawAeroWheel(
    center: Vec3,
    yawDeg: Float,
    pitchDeg: Float,
    scale: Float,
    cx: Float,
    cy: Float,
    highlighted: Boolean
) {
    val r = 0.35f
    val segs = 20
    val tirePath = Path()
    val rimPath = Path()
    val pCenter = projectPoint(center, yawDeg, pitchDeg, scale, cx, cy)
    for (i in 0..segs) {
        val a = (i.toFloat() / segs) * (2f * PI.toFloat())
        val tp = projectPoint(Vec3(center.x + cos(a) * r, center.y + sin(a) * r, center.z), yawDeg, pitchDeg, scale, cx, cy)
        val rp = projectPoint(Vec3(center.x + cos(a) * (r * 0.66f), center.y + sin(a) * (r * 0.66f), center.z), yawDeg, pitchDeg, scale, cx, cy)
        if (i == 0) {
            tirePath.moveTo(tp.x, tp.y)
            rimPath.moveTo(rp.x, rp.y)
        } else {
            tirePath.lineTo(tp.x, tp.y)
            rimPath.lineTo(rp.x, rp.y)
        }
    }
    drawPath(tirePath, color = if (highlighted) Color(0xFF00F0FF).copy(alpha = 0.72f) else Color(0xFF08101A))
    drawPath(tirePath, color = if (highlighted) Color.White else Color(0xFF285578), style = Stroke(width = 2.2f))
    drawPath(rimPath, color = Color(0xFFD6ECF8))
    // Luminous electric-turquoise brake caliper
    val caliperPt = projectPoint(Vec3(center.x - 0.14f, center.y + 0.08f, center.z), yawDeg, pitchDeg, scale, cx, cy)
    drawCircle(color = Color(0xFF00E5FF), radius = (scale * 0.09f).coerceAtLeast(3f), center = Offset(caliperPt.x, caliperPt.y))
    for (i in 0 until 5) {
        val a = (i.toFloat() / 5f) * (2f * PI.toFloat())
        val sp = projectPoint(Vec3(center.x + cos(a) * (r * 0.64f), center.y + sin(a) * (r * 0.64f), center.z), yawDeg, pitchDeg, scale, cx, cy)
        drawLine(Color(0xFF0D2036), Offset(pCenter.x, pCenter.y), Offset(sp.x, sp.y), strokeWidth = 2.6f)
    }
    drawCircle(color = Color(0xFF00F0FF), radius = (scale * 0.055f).coerceAtLeast(2f), center = Offset(pCenter.x, pCenter.y))
}

private fun describeHotspotRealData(spot: CarHotspot, snap: VehicleRemoteSnapshot): Pair<String, String> {
    val auth = snap.capabilities.officialApiAuthorized
    return when (spot) {
        CarHotspot.DOORS -> snap.doorsLockedStatus.label to if (auth) "Doğrulanmış kapı kilit telemetrisi." else "Fiziksel işlem yalnızca yetkili BYD API ile yapılır."
        CarHotspot.TRUNK -> snap.trunkStatus.label to if (auth) "Doğrulanmış bagaj sensör verisi." else "Gerçek bagaj açma/kapama için resmî API gerekli."
        CarHotspot.WINDOWS -> "Sürücü: ${snap.driverWindowStatus.label} • Yolcu: ${snap.passengerWindowStatus.label}" to if (auth) "4 cam canlı sensör verisi." else "Cam durumu API yetkisi olmadan simüle edilmez."
        CarHotspot.CLIMATE -> {
            val t = snap.climateTempC?.let { "${it}°C" } ?: "Bilinmiyor"
            "${snap.climateStatus.label} • Hedef: $t" to if (auth) "Kabin iklimlendirme verisi." else "Gerçek klima kontrolü için BYD API onayı gerekli."
        }
        CarHotspot.TIRE_FL, CarHotspot.TIRE_FR, CarHotspot.TIRE_RL, CarHotspot.TIRE_RR -> {
            "Basınç: Bilinmiyor (TPMS API Bağlı Değil)" to "Sahte lastik basıncı gösterilmiyor. Resmî BYD TPMS telemetrisi gereklidir."
        }
    }
}

private fun buildCurvedSealUHoloMesh(
    accent: Color,
    holoCyan: Color,
    selected: CarHotspot?
): List<Face3D> {
    // Sleek Glacier Ice-Blue / Electric Silver-Blue Metallic clearcoat finish
    val paintMain = Color(0xFF1F5D8C)
    val paintBright = Color(0xFF4CA9DC)
    val paintDeep = Color(0xFF0E3050)
    val glassDark = Color(0xFF091828)
    val trimBlack = Color(0xFF08101A)
    val ledTail = Color(0xFF00F0FF)
    val ledCore = Color(0xFFE6FCFF)
    val headlightIce = Color(0xFFF4FCFF)

    val doorColor = if (selected == CarHotspot.DOORS) Color(0xFF00D4FF) else paintMain
    val trunkColor = if (selected == CarHotspot.TRUNK) Color(0xFF00D4FF) else paintMain
    val glassFill = if (selected == CarHotspot.WINDOWS) holoCyan.copy(alpha = 0.72f) else glassDark

    val faces = mutableListOf<Face3D>()

    val stations = listOf(
        BodyStation(-2.22f, -0.32f, 0.34f, 0.42f, 0.74f, 0.80f, 0.72f),
        BodyStation(-1.92f, -0.36f, 0.40f, 0.82f, 0.88f, 0.92f, 0.70f),
        BodyStation(-1.28f, -0.38f, 0.38f, 0.95f, 0.92f, 0.94f, 0.74f),
        BodyStation(-0.35f, -0.38f, 0.36f, 0.98f, 0.92f, 0.94f, 0.75f),
        BodyStation(0.32f, -0.38f, 0.34f, 0.96f, 0.92f, 0.94f, 0.74f),
        BodyStation(0.96f, -0.36f, 0.33f, 0.34f, 0.90f, 0.92f, 0.82f),
        BodyStation(1.88f, -0.34f, 0.25f, 0.25f, 0.86f, 0.88f, 0.78f),
        BodyStation(2.24f, -0.30f, 0.14f, 0.14f, 0.72f, 0.76f, 0.66f)
    )

    for (i in 0 until stations.size - 1) {
        val a = stations[i]
        val b = stations[i + 1]
        val isDoorSeg = i in 2..4
        val isHoodSeg = i >= 5
        val isRearSeg = i == 0

        val sidePaint = when {
            isDoorSeg -> doorColor
            isRearSeg -> trunkColor
            else -> paintMain
        }
        val sideGroup = when {
            isDoorSeg -> CarHotspot.DOORS
            isRearSeg -> CarHotspot.TRUNK
            else -> null
        }

        faces += Face3D(listOf(Vec3(a.x, a.yBot, a.hwBot), Vec3(b.x, b.yBot, b.hwBot), Vec3(b.x, b.yBelt, b.hwBelt), Vec3(a.x, a.yBelt, a.hwBelt)), sidePaint, 0.78f, group = sideGroup)
        faces += Face3D(listOf(Vec3(b.x, b.yBot, -b.hwBot), Vec3(a.x, b.yBot, -a.hwBot), Vec3(a.x, a.yBelt, -a.hwBelt), Vec3(b.x, b.yBelt, -b.hwBelt)), sidePaint, 0.78f, group = sideGroup)

        val upperIsGlass = i in 1..4
        faces += Face3D(listOf(Vec3(a.x, a.yBelt, a.hwBelt), Vec3(b.x, b.yBelt, b.hwBelt), Vec3(b.x, b.yRoof, b.hwRoof), Vec3(a.x, a.yRoof, a.hwRoof)), if (upperIsGlass) glassFill else paintBright, if (upperIsGlass) 0.92f else 0.82f, isGlass = upperIsGlass, group = if (upperIsGlass) CarHotspot.WINDOWS else sideGroup)
        faces += Face3D(listOf(Vec3(b.x, b.yBelt, -b.hwBelt), Vec3(a.x, b.yBelt, -a.hwBelt), Vec3(a.x, a.yRoof, -a.hwRoof), Vec3(b.x, b.yRoof, -b.hwRoof)), if (upperIsGlass) glassFill else paintBright, if (upperIsGlass) 0.92f else 0.82f, isGlass = upperIsGlass, group = if (upperIsGlass) CarHotspot.WINDOWS else sideGroup)

        val topIsGlass = i == 1 || i == 2 || i == 3 || i == 4
        faces += Face3D(
            listOf(Vec3(a.x, a.yRoof, -a.hwRoof), Vec3(b.x, b.yRoof, -b.hwRoof), Vec3(b.x, b.yRoof, b.hwRoof), Vec3(a.x, a.yRoof, a.hwRoof)),
            when {
                i == 4 -> glassFill
                i == 1 -> glassFill
                topIsGlass -> glassDark
                isHoodSeg -> paintBright
                else -> paintMain
            },
            if (topIsGlass) 0.96f else 0.88f,
            isGlass = topIsGlass,
            group = if (i == 1 || i == 4) CarHotspot.WINDOWS else null
        )

        faces += Face3D(listOf(Vec3(a.x, a.yBot, -a.hwBot), Vec3(a.x, a.yBot, a.hwBot), Vec3(b.x, b.yBot, b.hwBot), Vec3(b.x, b.yBot, -b.hwBot)), trimBlack, 0.1f)
    }

    val f = stations.last()
    faces += Face3D(listOf(Vec3(f.x, f.yBot, -f.hwBot), Vec3(f.x, f.yBelt, -f.hwBelt), Vec3(f.x, f.yBelt, f.hwBelt), Vec3(f.x, f.yBot, f.hwBot)), paintDeep, 0.65f)
    faces += Face3D(listOf(Vec3(f.x + 0.015f, -0.22f, -0.56f), Vec3(f.x + 0.015f, 0.02f, -0.56f), Vec3(f.x + 0.015f, 0.02f, 0.56f), Vec3(f.x + 0.015f, -0.22f, 0.56f)), trimBlack, 0.25f)
    faces += Face3D(listOf(Vec3(f.x + 0.022f, -0.14f, -0.46f), Vec3(f.x + 0.022f, -0.11f, -0.46f), Vec3(f.x + 0.022f, -0.11f, 0.46f), Vec3(f.x + 0.022f, -0.14f, 0.46f)), Color(0xFFB8F3FF), isLightBar = true)
    faces += Face3D(listOf(Vec3(f.x + 0.022f, -0.06f, -0.42f), Vec3(f.x + 0.022f, -0.03f, -0.42f), Vec3(f.x + 0.022f, -0.03f, 0.42f), Vec3(f.x + 0.022f, -0.06f, 0.42f)), Color(0xFFB8F3FF), isLightBar = true)
    faces += Face3D(listOf(Vec3(f.x + 0.025f, 0.08f, -0.74f), Vec3(f.x + 0.025f, 0.14f, -0.74f), Vec3(f.x + 0.025f, 0.14f, -0.28f), Vec3(f.x + 0.025f, 0.08f, -0.28f)), headlightIce, isLightBar = true, glowColor = Color(0xFF00F0FF))
    faces += Face3D(listOf(Vec3(f.x + 0.025f, 0.08f, 0.28f), Vec3(f.x + 0.025f, 0.14f, 0.28f), Vec3(f.x + 0.025f, 0.14f, 0.74f), Vec3(f.x + 0.025f, 0.08f, 0.74f)), headlightIce, isLightBar = true, glowColor = Color(0xFF00F0FF))

    val r = stations.first()
    faces += Face3D(listOf(Vec3(r.x, r.yBot, r.hwBot), Vec3(r.x, r.yBelt, r.hwBelt), Vec3(r.x, r.yBelt, -r.hwBelt), Vec3(r.x, r.yBot, -r.hwBot)), trunkColor, 0.78f, group = CarHotspot.TRUNK)
    faces += Face3D(listOf(Vec3(r.x - 0.015f, -0.26f, 0.42f), Vec3(r.x - 0.015f, -0.02f, 0.42f), Vec3(r.x - 0.015f, -0.02f, -0.42f), Vec3(r.x - 0.015f, -0.26f, -0.42f)), trimBlack, 0.25f)
    // Signature Holographic Turquoise Full-Width Light Bar
    faces += Face3D(listOf(Vec3(r.x - 0.025f, 0.23f, 0.80f), Vec3(r.x - 0.025f, 0.29f, 0.80f), Vec3(r.x - 0.025f, 0.29f, -0.80f), Vec3(r.x - 0.025f, 0.23f, -0.80f)), ledTail, isLightBar = true, glowColor = ledTail)
    faces += Face3D(listOf(Vec3(r.x - 0.030f, 0.25f, 0.74f), Vec3(r.x - 0.030f, 0.27f, 0.74f), Vec3(r.x - 0.030f, 0.27f, -0.74f), Vec3(r.x - 0.030f, 0.25f, -0.74f)), ledCore, isLightBar = true)

    faces += Face3D(listOf(Vec3(-1.28f, 0.95f, -0.72f), Vec3(-1.54f, 0.92f, -0.68f), Vec3(-1.54f, 0.92f, 0.68f), Vec3(-1.28f, 0.95f, 0.72f)), paintDeep, 0.75f)
    faces += Face3D(listOf(Vec3(-1.55f, 0.89f, -0.50f), Vec3(-1.55f, 0.92f, -0.50f), Vec3(-1.55f, 0.92f, 0.50f), Vec3(-1.55f, 0.89f, 0.50f)), ledTail, isLightBar = true, glowColor = ledTail)

    faces += Face3D(listOf(Vec3(-1.02f, 0.95f, 0.04f), Vec3(-1.22f, 1.10f, 0.0f), Vec3(-1.24f, 0.95f, 0.04f)), paintBright, 0.85f)
    faces += Face3D(listOf(Vec3(-1.02f, 0.95f, -0.04f), Vec3(-1.24f, 0.95f, -0.04f), Vec3(-1.22f, 1.10f, 0.0f)), paintBright, 0.85f)
    faces += Face3D(listOf(Vec3(0.24f, 0.98f, 0.68f), Vec3(-1.18f, 0.95f, 0.68f), Vec3(-1.18f, 0.99f, 0.68f), Vec3(0.24f, 1.02f, 0.68f)), Color(0xFFD6EEF8), 0.9f)
    faces += Face3D(listOf(Vec3(-1.18f, 0.95f, -0.68f), Vec3(0.24f, 0.98f, -0.68f), Vec3(0.24f, 1.02f, -0.68f), Vec3(-1.18f, 0.99f, -0.68f)), Color(0xFFD6EEF8), 0.9f)

    faces += Face3D(listOf(Vec3(0.72f, 0.42f, 0.93f), Vec3(0.58f, 0.42f, 1.15f), Vec3(0.54f, 0.52f, 1.15f), Vec3(0.68f, 0.52f, 0.93f)), paintBright, 0.8f)
    faces += Face3D(listOf(Vec3(0.72f, 0.42f, -0.93f), Vec3(0.58f, 0.42f, -1.15f), Vec3(0.54f, 0.52f, -1.15f), Vec3(0.68f, 0.52f, -0.93f)), paintBright, 0.8f)

    return faces
}

private fun projectPoint(v: Vec3, yawDeg: Float, pitchDeg: Float, scale: Float, cx: Float, cy: Float): Projected2D {
    val yaw = yawDeg * (PI / 180.0)
    val pitch = pitchDeg * (PI / 180.0)
    val cosY = cos(yaw).toFloat()
    val sinY = sin(yaw).toFloat()
    val cosP = cos(pitch).toFloat()
    val sinP = sin(pitch).toFloat()

    val x1 = v.x * cosY + v.z * sinY
    val z1 = -v.x * sinY + v.z * cosY
    val y2 = v.y * cosP - z1 * sinP
    val z2 = v.y * sinP + z1 * cosP

    val perspective = 7.4f / (7.4f - z2)
    return Projected2D(
        x = cx + x1 * scale * perspective,
        y = cy - y2 * scale * perspective,
        depth = z2
    )
}

private fun computeRotatedNormal(verts: List<Vec3>, yawDeg: Float, pitchDeg: Float): Vec3 {
    if (verts.size < 3) return Vec3(0f, 1f, 0f)
    val u = sub(verts[1], verts[0])
    val v = sub(verts[2], verts[0])
    val raw = normalize(cross(u, v))
    val yaw = yawDeg * (PI / 180.0)
    val pitch = pitchDeg * (PI / 180.0)
    val x1 = raw.x * cos(yaw).toFloat() + raw.z * sin(yaw).toFloat()
    val z1 = -raw.x * sin(yaw).toFloat() + raw.z * cos(yaw).toFloat()
    val y2 = raw.y * cos(pitch).toFloat() - z1 * sin(pitch).toFloat()
    val z2 = raw.y * sin(pitch).toFloat() + z1 * cos(pitch).toFloat()
    return normalize(Vec3(x1, y2, z2))
}

private fun shadeHoloClearcoat(
    base: Color,
    keyDiff: Float,
    rimDiff: Float,
    spec: Float,
    isGlass: Boolean
): Color {
    val boost = if (isGlass) 0.42f + 0.58f * keyDiff else 0.38f + 0.62f * keyDiff
    return Color(
        red = (base.red * boost + rimDiff * 0.14f + spec * 0.85f).coerceIn(0f, 1f),
        green = (base.green * boost + rimDiff * 0.36f + spec * 0.96f).coerceIn(0f, 1f),
        blue = (base.blue * boost + rimDiff * 0.48f + spec * 1.0f).coerceIn(0f, 1f),
        alpha = base.alpha
    )
}

private fun add(a: Vec3, b: Vec3) = Vec3(a.x + b.x, a.y + b.y, a.z + b.z)
private fun sub(a: Vec3, b: Vec3) = Vec3(a.x - b.x, a.y - b.y, a.z - b.z)
private fun dot(a: Vec3, b: Vec3) = a.x * b.x + a.y * b.y + a.z * b.z
private fun cross(a: Vec3, b: Vec3) = Vec3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x)
private fun normalize(v: Vec3): Vec3 {
    val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z).coerceAtLeast(1e-5f)
    return Vec3(v.x / len, v.y / len, v.z / len)
}

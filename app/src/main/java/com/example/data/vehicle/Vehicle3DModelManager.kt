package com.example.data.vehicle

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class ModelLodProfile(val label: String, val autoRotateAllowed: Boolean) {
    PHONE_INTERACTIVE("Telefon • Yüksek Etkileşim", true),
    MULTIMEDIA_WIDE("BYD Ekranı • Geniş Sahne", true),
    WATCH_ECO_STATIC("Galaxy Watch 7 • Düşük Pil", false)
}

enum class Vehicle3DViewMode(val label: String) {
    SKETCHFAB_360("Sketchfab 3D"),
    LOCAL_HOLO_3D("Holo 3D"),
    PHOTO("Fotoğraf")
}

enum class CameraPresetAngle(val label: String, val yawDeg: Float, val pitchDeg: Float, val zoom: Float) {
    HERO("360°", -142f, 13f, 1.06f),
    FRONT("Ön", 0f, 10f, 1.08f),
    REAR("Arka", 180f, 12f, 1.08f),
    LEFT("Sol", -90f, 10f, 1.0f),
    RIGHT("Sağ", 90f, 10f, 1.0f)
}

data class Vehicle3DAssetInfo(
    val modelName: String,
    val expectedGlbPath: String,
    val hasLicensedGlbAsset: Boolean,
    val activeRendererLabel: String,
    val licenseNote: String
)

/**
 * Single source of truth for the 360° 3D BYD Seal U DM-i view state shared across
 * Phone, BYD Native Cockpit, and Galaxy Watch 7 views.
 *
 * Continuous rotation uses a monotonic anchor timestamp so all three surfaces stay
 * mathematically locked to the exact same yaw angle with zero jump on screen switch
 * and zero background CPU polling when no 3D view is visible.
 */
data class SharedVehicle3DState(
    val viewMode: Vehicle3DViewMode = Vehicle3DViewMode.SKETCHFAB_360,
    val baseYawDeg: Float = -142f,
    val pitchDeg: Float = 13f,
    val zoomFactor: Float = 1.06f,
    val autoRotate: Boolean = true,
    val selectedHotspotKey: String? = null,
    val activePreset: CameraPresetAngle? = CameraPresetAngle.HERO,
    val autoRotateSpeedDegPerSec: Float = 30f,
    val anchorTimeMs: Long = monotonicNowMs(),
    val lastUpdatedBy: EcosystemDeviceType = EcosystemDeviceType.PHONE
) {
    val showPhotoMode: Boolean
        get() = viewMode == Vehicle3DViewMode.PHOTO

    fun resolveYawDeg(nowMs: Long = monotonicNowMs()): Float {
        if (!autoRotate || viewMode != Vehicle3DViewMode.LOCAL_HOLO_3D) return normalizeDegrees(baseYawDeg)
        val elapsedSec = ((nowMs - anchorTimeMs).coerceAtLeast(0L)) / 1000f
        return normalizeDegrees(baseYawDeg + elapsedSec * autoRotateSpeedDegPerSec)
    }

    fun compactSummary(nowMs: Long = monotonicNowMs()): String {
        val yaw = resolveYawDeg(nowMs).toInt()
        val mode = when (viewMode) {
            Vehicle3DViewMode.SKETCHFAB_360 -> if (autoRotate) "Sketchfab 360°" else "Sketchfab Sabit"
            Vehicle3DViewMode.LOCAL_HOLO_3D -> if (autoRotate) "Holo 3D ($yaw°)" else "Holo Sabit ($yaw°)"
            Vehicle3DViewMode.PHOTO -> "Fotoğraf"
        }
        return String.format(Locale("tr"), "%s • Kaynak: %s", mode, lastUpdatedBy.label)
    }
}

fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

fun normalizeDegrees(deg: Float): Float {
    val mod = deg % 360f
    return if (mod < 0f) mod + 360f else mod
}

/**
 * Manages the shared 2025 BYD Seal U DM-i Design 3D model configuration,
 * synchronized 360° camera state & Sketchfab embed mode across Phone / Native Cockpit / Watch 7,
 * camera angle presets, device-specific LOD / battery profiles, and external GLB slot check.
 */
class Vehicle3DModelManager(private val context: Context) {
    private val glbAssetPath = "models/byd_seal_u_dmi.glb"

    private val _sharedState = MutableStateFlow(SharedVehicle3DState())
    val sharedState: StateFlow<SharedVehicle3DState> = _sharedState.asStateFlow()

    private var onStateSynced: ((SharedVehicle3DState) -> Unit)? = null

    fun setOnStateSyncedListener(listener: (SharedVehicle3DState) -> Unit) {
        onStateSynced = listener
    }

    private fun updateAndNotify(transform: (SharedVehicle3DState, Long) -> SharedVehicle3DState) {
        val now = monotonicNowMs()
        var latest: SharedVehicle3DState? = null
        _sharedState.update { current ->
            val next = transform(current, now)
            latest = next
            next
        }
        latest?.let { onStateSynced?.invoke(it) }
    }

    fun setViewMode(mode: Vehicle3DViewMode, source: EcosystemDeviceType) {
        updateAndNotify { current, now ->
            val exactYaw = current.resolveYawDeg(now)
            current.copy(
                viewMode = mode,
                baseYawDeg = exactYaw,
                autoRotate = mode != Vehicle3DViewMode.PHOTO,
                selectedHotspotKey = if (mode != Vehicle3DViewMode.LOCAL_HOLO_3D) null else current.selectedHotspotKey,
                anchorTimeMs = now,
                lastUpdatedBy = source
            )
        }
    }

    fun applyTransformGesture(
        panX: Float,
        panY: Float,
        zoomChange: Float,
        source: EcosystemDeviceType
    ) {
        updateAndNotify { current, now ->
            val currentYaw = current.resolveYawDeg(now)
            current.copy(
                viewMode = Vehicle3DViewMode.LOCAL_HOLO_3D,
                baseYawDeg = normalizeDegrees(currentYaw + panX * 0.58f),
                pitchDeg = (current.pitchDeg - panY * 0.25f).coerceIn(4f, 42f),
                zoomFactor = (current.zoomFactor * zoomChange).coerceIn(0.72f, 1.98f),
                autoRotate = false,
                activePreset = null,
                anchorTimeMs = now,
                lastUpdatedBy = source
            )
        }
    }

    fun setAutoRotate(enabled: Boolean, source: EcosystemDeviceType) {
        updateAndNotify { current, now ->
            val exactYaw = current.resolveYawDeg(now)
            current.copy(
                baseYawDeg = exactYaw,
                autoRotate = enabled,
                viewMode = if (enabled && current.viewMode == Vehicle3DViewMode.PHOTO) {
                    Vehicle3DViewMode.LOCAL_HOLO_3D
                } else {
                    current.viewMode
                },
                anchorTimeMs = now,
                lastUpdatedBy = source
            )
        }
    }

    fun setPhotoMode(photoMode: Boolean, source: EcosystemDeviceType) {
        setViewMode(
            if (photoMode) Vehicle3DViewMode.PHOTO else Vehicle3DViewMode.SKETCHFAB_360,
            source
        )
    }

    fun applyPreset(preset: CameraPresetAngle, source: EcosystemDeviceType) {
        updateAndNotify { current, now ->
            current.copy(
                viewMode = Vehicle3DViewMode.LOCAL_HOLO_3D,
                baseYawDeg = normalizeDegrees(preset.yawDeg),
                pitchDeg = preset.pitchDeg,
                zoomFactor = preset.zoom,
                autoRotate = preset == CameraPresetAngle.HERO,
                activePreset = preset,
                anchorTimeMs = now,
                lastUpdatedBy = source
            )
        }
    }

    fun toggleHotspot(hotspotKey: String?, source: EcosystemDeviceType) {
        updateAndNotify { current, now ->
            val exactYaw = current.resolveYawDeg(now)
            val nextKey = if (hotspotKey != null && current.selectedHotspotKey == hotspotKey) null else hotspotKey
            current.copy(
                baseYawDeg = exactYaw,
                selectedHotspotKey = nextKey,
                anchorTimeMs = now,
                lastUpdatedBy = source
            )
        }
    }

    fun reset(source: EcosystemDeviceType) {
        updateAndNotify { _, now ->
            SharedVehicle3DState(
                viewMode = Vehicle3DViewMode.LOCAL_HOLO_3D,
                baseYawDeg = CameraPresetAngle.HERO.yawDeg,
                pitchDeg = CameraPresetAngle.HERO.pitchDeg,
                zoomFactor = CameraPresetAngle.HERO.zoom,
                autoRotate = true,
                selectedHotspotKey = null,
                activePreset = CameraPresetAngle.HERO,
                anchorTimeMs = now,
                lastUpdatedBy = source
            )
        }
    }

    fun inspectAssetInfo(): Vehicle3DAssetInfo {
        val glbExists = runCatching {
            context.assets.list("models")?.contains("byd_seal_u_dmi.glb") == true
        }.getOrDefault(false)

        return Vehicle3DAssetInfo(
            modelName = "2024/2025 BYD Seal U DM-i Design",
            expectedGlbPath = "app/src/main/assets/$glbAssetPath",
            hasLicensedGlbAsset = glbExists,
            activeRendererLabel = "Sketchfab Resmî 360° Embed + Yerleşik Holo 3D",
            licenseNote = "Çevrimiçi modda Sketchfab üzerindeki '2024 BYD Seal U DM-i' (yaratıcı: Ddiaz Design) modeli resmî embed oynatıcı ve kaynak gösterimiyle sunulur. " +
                "Çevrimdışında yerleşik hafif 3D Holo motoru devreye girer."
        )
    }

    fun presets(): List<CameraPresetAngle> = CameraPresetAngle.entries
}

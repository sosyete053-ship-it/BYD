package com.example.data.vehicle

import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleCommandResult
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry

/**
 * Unified repository combining official cloud repository state, local telemetry profile,
 * and command gatekeeper with explicit freshness metadata.
 */
class VehicleRepository(
    private val cloudRepository: VehicleCloudRepository,
    val commandManager: VehicleCommandManager
) {
    fun currentSnapshot(): VehicleRemoteSnapshot = cloudRepository.getCurrentSnapshot()

    fun authorizationRequirements(): List<String> = cloudRepository.getAuthorizationRequirements()

    fun officialAlternatives(): List<String> = cloudRepository.getOfficialAlternatives()

    suspend fun dispatchAuthorizedCommand(
        request: VehicleCommandRequest,
        effectiveSpeedKmh: Int,
        isOnline: Boolean
    ): VehicleCommandResult = commandManager.executeCommand(request, effectiveSpeedKmh, isOnline)

    fun describeTelemetrySource(telemetry: VehicleTelemetry, snapshot: VehicleRemoteSnapshot): String {
        return if (snapshot.capabilities.officialApiAuthorized) {
            "Doğrulanmış Resmî BYD Bulut API Verisi"
        } else {
            "Enerji değerleri simülasyon profili • Gerçek araç verisi için resmî API gerekli"
        }
    }
}

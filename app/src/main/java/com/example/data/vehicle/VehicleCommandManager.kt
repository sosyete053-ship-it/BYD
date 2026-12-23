package com.example.data.vehicle

import com.example.data.local.CockpitDao
import com.example.data.local.VehicleCommandLogEntity
import com.example.data.model.PendingVehicleCommandConfirmation
import com.example.data.model.VehicleCommandAction
import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleCommandResult
import com.example.data.model.VehicleRemoteSnapshot
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val DUPLICATE_COOLDOWN_MS = 4_000L

/**
 * Security gatekeeper for ALL remote vehicle commands.
 * VoiceCommandEngine/AI CANNOT call the cloud repository directly —
 * every request must pass idempotency, safety interlocks, confirmation,
 * temperature validation, official capability verification, and audit logging.
 */
class VehicleCommandManager(
    private val cloudRepository: VehicleCloudRepository,
    private val dao: CockpitDao
) {
    private val mutex = Mutex()
    private var lastCommandSignature: String? = null
    private var lastCommandAtMs: Long = 0L

    fun snapshot(): VehicleRemoteSnapshot = cloudRepository.getCurrentSnapshot()
    fun authorizationRequirements(): List<String> = cloudRepository.getAuthorizationRequirements()
    fun officialAlternatives(): List<String> = cloudRepository.getOfficialAlternatives()

    fun requiresUserConfirmation(action: VehicleCommandAction): Boolean = when (action) {
        VehicleCommandAction.START_VEHICLE,
        VehicleCommandAction.STOP_VEHICLE,
        VehicleCommandAction.OPEN_TRUNK,
        VehicleCommandAction.CLOSE_TRUNK,
        VehicleCommandAction.UNLOCK_VEHICLE -> true
        else -> false
    }

    fun isHighRiskWhileMoving(action: VehicleCommandAction): Boolean = when (action) {
        VehicleCommandAction.START_VEHICLE,
        VehicleCommandAction.STOP_VEHICLE,
        VehicleCommandAction.OPEN_TRUNK,
        VehicleCommandAction.CLOSE_TRUNK,
        VehicleCommandAction.UNLOCK_VEHICLE,
        VehicleCommandAction.OPEN_WINDOW -> true
        else -> false
    }

    fun buildConfirmationPrompt(request: VehicleCommandRequest): PendingVehicleCommandConfirmation {
        val (title, summary, spoken) = when (request.action) {
            VehicleCommandAction.START_VEHICLE -> Triple(
                "Aracı uzaktan hazırlamayı / çalıştırmayı onaylıyor musunuz?",
                "DM-i hibrit sistemde uzaktan hazırlama yalnızca P vitesinde, park freni çekili ve kapılar kapalıyken izin verilir.",
                "Aracı uzaktan çalıştırmamı onaylıyor musunuz? Güvenlik için vites P konumunda ve park freni çekili olmalıdır."
            )
            VehicleCommandAction.STOP_VEHICLE -> Triple(
                "Aracın çalışmasını durdurmayı onaylıyor musunuz?",
                "Araç duruyor ve vites P konumunda olmalıdır.",
                "Aracın çalışmasını durdurmamı onaylıyor musunuz?"
            )
            VehicleCommandAction.OPEN_TRUNK -> Triple(
                "Bagajı açmayı onaylıyor musunuz?",
                "Bagaj hareket alanının güvenli ve engelsiz olduğundan emin olun.",
                "Bagajı açmamı onaylıyor musunuz?"
            )
            VehicleCommandAction.CLOSE_TRUNK -> Triple(
                "Bagajı kapatmayı onaylıyor musunuz?",
                "Kapanma alanında kişi veya eşya olmadığından emin olun.",
                "Bagajı kapatmamı onaylıyor musunuz?"
            )
            VehicleCommandAction.UNLOCK_VEHICLE -> Triple(
                "Aracın kilidini açmayı onaylıyor musunuz?",
                "Güvenlik nedeniyle kilit açma açık onay gerektirir.",
                "Aracın kilidini açmamı onaylıyor musunuz?"
            )
            else -> Triple(
                "${request.action.turkishLabel} onaylansın mı?",
                request.toStructuredJson(),
                "${request.action.turkishLabel} işlemini onaylıyor musunuz?"
            )
        }
        return PendingVehicleCommandConfirmation(
            request = request,
            title = title,
            safetySummary = summary,
            spokenPrompt = spoken
        )
    }

    suspend fun executeCommand(
        request: VehicleCommandRequest,
        effectiveSpeedKmh: Int,
        isOnline: Boolean
    ): VehicleCommandResult = mutex.withLock {
        val now = System.currentTimeMillis()
        val signature = request.toStructuredJson()

        // 1. Prevent duplicate rapid command replay
        if (signature == lastCommandSignature && (now - lastCommandAtMs) < DUPLICATE_COOLDOWN_MS) {
            val msg = "Aynı komut az önce işlendi, tekrar gönderilmedi."
            logOutcome(request, "DUPLICATE_BLOCKED", msg)
            return@withLock VehicleCommandResult.DuplicateBlocked(msg)
        }

        // 2. Climate temperature bounds check (16–30 °C)
        if (request.action == VehicleCommandAction.SET_CLIMATE && request.temperatureC != null) {
            if (request.temperatureC !in 16..30) {
                val msg = "Klima sıcaklığı yalnızca 16 ile 30 derece arasında ayarlanabilir."
                logOutcome(request, "SAFETY_REJECTED", msg)
                return@withLock VehicleCommandResult.RejectedBySafety(msg, "Sıcaklık aralık dışı: ${request.temperatureC}°C")
            }
        }

        // 3. Driving safety interlock for risky remote commands
        if (effectiveSpeedKmh > 0 && isHighRiskWhileMoving(request.action)) {
            val msg = "Araç hareket hâlindeyken (${effectiveSpeedKmh} km/sa) bu uzaktan kontrol işlemi güvenlik nedeniyle engellendi."
            logOutcome(request, "SAFETY_REJECTED", msg)
            return@withLock VehicleCommandResult.RejectedBySafety(msg, "Hareket hâlinde engellendi: ${effectiveSpeedKmh} km/sa")
        }

        // 4. Online connectivity check
        if (!isOnline) {
            val msg = "İnternet bağlantısı yok. Araçla iletişim kurulamadığı için komut gönderilmedi."
            logOutcome(request, "OFFLINE", msg)
            return@withLock VehicleCommandResult.ConnectionFailed(msg, "İnternet bağlantısı yok")
        }

        // 5. Mark signature before dispatch so double-taps cannot replay
        lastCommandSignature = signature
        lastCommandAtMs = now

        // 6. Verify snapshot safety flags when official API is connected
        val snap = cloudRepository.getCurrentSnapshot()
        if (snap.capabilities.officialApiAuthorized && request.action == VehicleCommandAction.START_VEHICLE) {
            if (snap.gearPosition != "P" || snap.parkBrakeEngaged != true) {
                val msg = "Güvenlik koşulu sağlanmadı: Vites P konumunda ve park freni çekili değil."
                logOutcome(request, "SAFETY_REJECTED", msg)
                return@withLock VehicleCommandResult.RejectedBySafety(msg, "Vites=${snap.gearPosition}, ParkFreni=${snap.parkBrakeEngaged}")
            }
        }

        // 7. Forward strictly through official cloud repository
        val result = cloudRepository.sendVerifiedCommand(request)
        when (result) {
            is VehicleCommandResult.ConfirmedByVehicle ->
                logOutcome(request, "CONFIRMED", result.spokenMessage)
            is VehicleCommandResult.OfficialApiUnavailable ->
                logOutcome(request, "API_UNAUTHORIZED", result.details)
            is VehicleCommandResult.RejectedBySafety ->
                logOutcome(request, "SAFETY_REJECTED", result.reason)
            is VehicleCommandResult.DuplicateBlocked ->
                logOutcome(request, "DUPLICATE_BLOCKED", result.spokenMessage)
            is VehicleCommandResult.ConnectionFailed ->
                logOutcome(request, "FAILED", result.reason)
        }
        result
    }

    private suspend fun logOutcome(request: VehicleCommandRequest, status: String, detail: String) {
        runCatching {
            dao.insertVehicleCommandLog(
                VehicleCommandLogEntity(
                    actionName = request.action.turkishLabel,
                    payloadJson = request.toStructuredJson(),
                    status = status,
                    detailMessage = detail
                )
            )
        }
    }
}

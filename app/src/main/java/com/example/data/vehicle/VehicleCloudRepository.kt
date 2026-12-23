package com.example.data.vehicle

import com.example.data.model.RemoteConnectionState
import com.example.data.model.VehicleCapabilities
import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleCommandResult
import com.example.data.model.VehicleRemoteSnapshot

interface VehicleCloudRepository {
    fun getCurrentSnapshot(): VehicleRemoteSnapshot
    fun getAuthorizationRequirements(): List<String>
    fun getOfficialAlternatives(): List<String>
    suspend fun refreshVehicleStatus(): Result<VehicleRemoteSnapshot>
    suspend fun sendVerifiedCommand(request: VehicleCommandRequest): VehicleCommandResult
}

/**
 * Honest official-API-only repository implementation.
 * Does NOT reverse-engineer BYD mobile app private APIs, does NOT embed credentials,
 * and NEVER fabricates successful remote climate/lock/window/trunk/engine confirmations.
 */
class BydOfficialCloudRepository : VehicleCloudRepository {
    private val snapshot = VehicleRemoteSnapshot(
        vehicleLabel = "2025 BYD Seal U DM-i Design – Türkiye",
        connectionState = RemoteConnectionState.OFFICIAL_API_MISSING,
        capabilities = VehicleCapabilities(
            officialApiAuthorized = false,
            climateControl = false,
            remoteReadyStartStop = false,
            windowControl = false,
            trunkControl = false,
            doorLockControl = false,
            statusTelemetry = false
        )
    )

    override fun getCurrentSnapshot(): VehicleRemoteSnapshot = snapshot

    override fun getAuthorizationRequirements(): List<String> = listOf(
        "BYD Resmî Partner / Open Platform OAuth 2.0 istemci yetkilendirmesi (Türkiye bölgesi).",
        "Kullanıcı kimlik doğrulaması ve ikinci faktör / PIN doğrulama servisi (kilit açma, bagaj ve araç çalıştırma için).",
        "Telematik yetki kapsamları: klima (climate), kapı kilidi (lock), camlar (windows), bagaj (trunk), araç hazırlama (remote_ready).",
        "İstemciye gömülü şifre olmadan güvenli arka uç proxy sunucusu (mTLS / kısa ömürlü token kasası).",
        "Araçtan dönen gerçek durum onay paketi (P vitesi, park freni, kapı/cam sensör doğrulaması)."
    )

    override fun getOfficialAlternatives(): List<String> = listOf(
        "Resmî BYD Mobil Uygulaması üzerinden güvenli elle kontrol (uygulama dışı özel protokoller izinsiz çözümlenmez).",
        "BYD Türkiye / Avrupa kurumsal filo veya telematik iş ortaklığı API başvurusu.",
        "Sürücü araç içi ekranındayken yerel Bluetooth / Android Auto sesli navigasyon ve medya kontrolü."
    )

    override suspend fun refreshVehicleStatus(): Result<VehicleRemoteSnapshot> {
        return Result.failure(
            IllegalStateException("Resmî BYD bulut API bağlantısı yetkilendirilmemiş. Araçtan canlı durum alınamadı.")
        )
    }

    override suspend fun sendVerifiedCommand(request: VehicleCommandRequest): VehicleCommandResult {
        val spoken = when (request.action) {
            com.example.data.model.VehicleCommandAction.SET_CLIMATE ->
                "Araçla bağlantı kuramadım. Klima komutunu gerçekleştiremedim."
            com.example.data.model.VehicleCommandAction.START_VEHICLE,
            com.example.data.model.VehicleCommandAction.STOP_VEHICLE ->
                "Araçla bağlantı kuramadım. Araç çalıştırma veya durdurma işlemi doğrulanamadı."
            com.example.data.model.VehicleCommandAction.OPEN_WINDOW,
            com.example.data.model.VehicleCommandAction.CLOSE_WINDOW,
            com.example.data.model.VehicleCommandAction.CHECK_WINDOWS ->
                "Araçla bağlantı kuramadım. Cam komutu veya cam durumu doğrulanamadı."
            com.example.data.model.VehicleCommandAction.OPEN_TRUNK,
            com.example.data.model.VehicleCommandAction.CLOSE_TRUNK,
            com.example.data.model.VehicleCommandAction.CHECK_TRUNK ->
                "Araçla bağlantı kuramadım. Bagaj işlemi doğrulanamadı."
            com.example.data.model.VehicleCommandAction.LOCK_VEHICLE,
            com.example.data.model.VehicleCommandAction.UNLOCK_VEHICLE,
            com.example.data.model.VehicleCommandAction.CHECK_DOORS ->
                "Araçla bağlantı kuramadım. Kapı kilit durumu doğrulanamadı."
            com.example.data.model.VehicleCommandAction.CHECK_VEHICLE_STATUS ->
                "Resmî BYD bulut bağlantısı aktif olmadığı için güncel araç verisi alınamadı."
        }
        return VehicleCommandResult.OfficialApiUnavailable(
            spokenMessage = spoken,
            details = "Resmî BYD API yetkilendirmesi eksik (${request.action.turkishLabel}). Sahte onay verilmedi."
        )
    }
}

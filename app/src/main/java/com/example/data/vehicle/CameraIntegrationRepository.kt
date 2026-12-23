package com.example.data.vehicle

enum class VehicleCameraFeed(val label: String, val angleDesc: String) {
    FRONT("Ön Kamera", "Ön tampon ve yol görüşü"),
    REAR("Arka Kamera", "Geri görüş ve park çizgileri"),
    LEFT("Sol Kamera", "Sol ayna kör nokta / yan görüş"),
    RIGHT("Sağ Kamera", "Sağ ayna kör nokta / yan görüş"),
    SURROUND_360("360° Çevre Görüş", "Üstten birleştirilmiş çevre görünümü")
}

data class CameraAccessStatus(
    val feed: VehicleCameraFeed,
    val isAvailable: Boolean,
    val statusText: String,
    val requirementNote: String
)

/**
 * Honest OEM vehicle camera repository.
 * STRICT RULE: Never uses the smartphone camera as a fake substitute for vehicle cameras,
 * and never attempts to bypass Android Auto video restrictions.
 */
class CameraIntegrationRepository {
    fun getAllCameraStatuses(): List<CameraAccessStatus> = VehicleCameraFeed.entries.map { feed ->
        CameraAccessStatus(
            feed = feed,
            isAvailable = false,
            statusText = "Erişim Yok (Üretici Yetkisi Gerekli)",
            requirementNote = "BYD Seal U DM-i orijinal ${feed.label.lowercase()} akışları yalnızca araç içi yetkilendirilmiş OEM sisteminden erişilebilir. Telefon kamerası araç kamerası yerine kullanılmaz."
        )
    }

    fun manufacturerRequirements(): List<String> = listOf(
        "BYD resmî geliştirici/OEM kamera API erişimi ve araç içi donanım izinleri gereklidir.",
        "Güvenlik gereği Android Auto üzerinde canlı harici video/kamera akışı kısıtlıdır; bu kısıtlama aşılmaz.",
        "Park hâlinde gerçek araç kamerası için aracın kendi orijinal 360° çevre görüş ekranı kullanılmalıdır."
    )
}

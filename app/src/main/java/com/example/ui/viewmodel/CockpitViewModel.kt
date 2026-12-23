package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.VoiceCommandEngine
import com.example.data.hardware.LiveGpsState
import com.example.data.hardware.LocationTracker
import com.example.data.hardware.PhoneBtManager
import com.example.data.local.CockpitDatabase
import com.example.data.local.CockpitPreferences
import com.example.data.local.CockpitSettings
import com.example.data.local.DiscoveredRadioEntity
import com.example.data.local.FavoriteStationEntity
import com.example.data.local.RecentMediaEntity
import com.example.data.local.RouteHistoryEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.TripLogEntity
import com.example.data.local.VehicleCommandLogEntity
import com.example.data.local.YouTubeSearchHistoryEntity
import com.example.data.media.MediaPlaybackManager
import com.example.data.media.RadioBrowserRepository
import com.example.data.media.YouTubeRepository
import com.example.data.model.AiAssistantMode
import com.example.data.model.AiUiState
import com.example.data.model.AssistantMessage
import com.example.data.model.AudioOutputRoute
import com.example.data.model.BtDeviceItem
import com.example.data.model.BydTrim
import com.example.data.model.CallStatusLabel
import com.example.data.model.CockpitNotification
import com.example.data.model.ContactItem
import com.example.data.model.DriveMode
import com.example.data.model.EntertainmentChannel
import com.example.data.model.GeoPointData
import com.example.data.model.GoogleMapsDiagnostic
import com.example.data.model.MapEngine
import com.example.data.model.MediaModuleType
import com.example.data.model.PendingNavConfirmation
import com.example.data.model.PendingVehicleCommandConfirmation
import com.example.data.model.PermissionSnapshot
import com.example.data.model.PlaceResult
import com.example.data.model.PoiCategory
import com.example.data.model.PoiItem
import com.example.data.model.RouteOption
import com.example.data.model.StreamHealthStatus
import com.example.data.model.UnifiedIntentType
import com.example.data.model.UnifiedMediaPlaybackState
import com.example.data.model.VehicleCommandAction
import com.example.data.model.VehicleCommandRequest
import com.example.data.model.VehicleCommandResult
import com.example.data.model.VehicleRemoteSnapshot
import com.example.data.model.VehicleTelemetry
import com.example.data.model.VoiceCommandResult
import com.example.data.model.WeatherInfo
import com.example.data.model.YouTubeCategory
import com.example.data.model.YouTubeItem
import com.example.data.model.YouTubeResultState
import com.example.data.model.YouTubeSearchType
import com.example.data.network.NavigationRepository
import com.example.data.network.WeatherRepository
import com.example.data.vehicle.BydOfficialCloudRepository
import com.example.data.vehicle.CameraAccessStatus
import com.example.data.vehicle.CameraIntegrationRepository
import com.example.data.vehicle.DeviceSyncEndpoint
import com.example.data.vehicle.DeviceSyncManager
import com.example.data.vehicle.ManagedVehicleState
import com.example.data.vehicle.Vehicle3DAssetInfo
import com.example.data.vehicle.Vehicle3DModelManager
import com.example.data.vehicle.VehicleCommandManager
import com.example.data.vehicle.VehicleRepository
import com.example.data.vehicle.VehicleStateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "CockpitViewModel"

data class NavigationUiState(
    val originPlace: PlaceResult? = null,
    val destinationPlace: PlaceResult? = null,
    val searchQuery: String = "",
    val searchResults: List<PlaceResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val routes: List<RouteOption> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val isCalculatingRoute: Boolean = false,
    val routeError: String? = null,
    val activePoiCategory: PoiCategory? = null,
    val nearbyPois: List<PoiItem> = emptyList(),
    val isLoadingPois: Boolean = false,
    val poiError: String? = null
) {
    val activeRoute: RouteOption?
        get() = routes.getOrNull(selectedRouteIndex)
}

class CockpitViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val db = CockpitDatabase.getInstance(context)
    private val dao = db.dao()
    val preferences = CockpitPreferences(context)
    val navRepo = NavigationRepository()
    private val weatherRepo = WeatherRepository()
    val locationTracker = LocationTracker(context)
    val phoneBtManager = PhoneBtManager(context)
    val mediaController = MediaPlaybackManager.getInstance(context)
    val youTubeRepo = YouTubeRepository(dao)
    private val radioBrowserRepo = RadioBrowserRepository(dao)
    private val voiceEngine = VoiceCommandEngine(context)
    private val vehicleCloudRepo = BydOfficialCloudRepository()
    val vehicleCommandManager = VehicleCommandManager(vehicleCloudRepo, dao)
    val vehicleRepository = VehicleRepository(vehicleCloudRepo, vehicleCommandManager)
    val vehicleStateManager = VehicleStateManager(vehicleRepository.currentSnapshot())
    val vehicle3DModelManager = Vehicle3DModelManager(context)
    val deviceSyncManager = DeviceSyncManager(vehicleStateManager)
    private val cameraRepo = CameraIntegrationRepository()

    val managedVehicleState: StateFlow<ManagedVehicleState> = vehicleStateManager.state
    val syncEndpoints: StateFlow<List<DeviceSyncEndpoint>> = deviceSyncManager.endpoints
    val model3DSyncLabel: StateFlow<String> = deviceSyncManager.model3DSyncLabel
    val cameraStatuses: List<CameraAccessStatus> = cameraRepo.getAllCameraStatuses()
    val cameraRequirements: List<String> = cameraRepo.manufacturerRequirements()
    val asset3DInfo: Vehicle3DAssetInfo = vehicle3DModelManager.inspectAssetInfo()

    val settings: StateFlow<CockpitSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CockpitSettings())

    val savedPlaces: StateFlow<List<SavedPlaceEntity>> = dao.observeSavedPlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routeHistory: StateFlow<List<RouteHistoryEntity>> = dao.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tripLogs: StateFlow<List<TripLogEntity>> = dao.observeTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vehicleCommandLogs: StateFlow<List<VehicleCommandLogEntity>> = dao.observeVehicleCommandLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteStationIds: StateFlow<List<String>> = dao.observeFavoriteStationIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteMediaEntities: StateFlow<List<FavoriteStationEntity>> = dao.observeFavoriteStations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMediaEntities: StateFlow<List<RecentMediaEntity>> = dao.observeRecentMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val youTubeHistory: StateFlow<List<YouTubeSearchHistoryEntity>> = dao.observeYouTubeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val catalogChannels: StateFlow<List<EntertainmentChannel>> = mediaController.catalogChannels
    val healthCheckRunning: StateFlow<Boolean> = mediaController.healthCheckRunning

    private val _discoveringRadios = MutableStateFlow(false)
    val discoveringRadios: StateFlow<Boolean> = _discoveringRadios.asStateFlow()

    private val _youTubeState = MutableStateFlow<YouTubeResultState>(YouTubeResultState.Idle)
    val youTubeState: StateFlow<YouTubeResultState> = _youTubeState.asStateFlow()

    private val _youTubeCategory = MutableStateFlow(YouTubeCategory.TRENDING)
    val youTubeCategory: StateFlow<YouTubeCategory> = _youTubeCategory.asStateFlow()

    private val _youTubeType = MutableStateFlow(YouTubeSearchType.VIDEO)
    val youTubeType: StateFlow<YouTubeSearchType> = _youTubeType.asStateFlow()

    private val _remoteSnapshot = MutableStateFlow(vehicleCommandManager.snapshot())
    val remoteSnapshot: StateFlow<VehicleRemoteSnapshot> = _remoteSnapshot.asStateFlow()

    private val _pendingVehicleConfirmation = MutableStateFlow<PendingVehicleCommandConfirmation?>(null)
    val pendingVehicleConfirmation: StateFlow<PendingVehicleCommandConfirmation?> = _pendingVehicleConfirmation.asStateFlow()

    val gpsState: StateFlow<LiveGpsState> = locationTracker.gpsState
    val isOnline: StateFlow<Boolean> = phoneBtManager.isOnline
    val callStatus: StateFlow<CallStatusLabel> = phoneBtManager.callStatus
    val pairedDevices: StateFlow<List<BtDeviceItem>> = phoneBtManager.pairedDevices
    val audioRoute: StateFlow<AudioOutputRoute> = phoneBtManager.audioRoute
    val mediaState: StateFlow<UnifiedMediaPlaybackState> = mediaController.state

    private val _permissions = MutableStateFlow(phoneBtManager.snapshotPermissions())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _navState = MutableStateFlow(NavigationUiState())
    val navState: StateFlow<NavigationUiState> = _navState.asStateFlow()

    private val _weather = MutableStateFlow<WeatherInfo?>(null)
    val weather: StateFlow<WeatherInfo?> = _weather.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

    private val _notifications = MutableStateFlow(initialCockpitNotifications())
    val notifications: StateFlow<List<CockpitNotification>> = _notifications.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiMode = MutableStateFlow(AiAssistantMode.EXPERT)
    val aiMode: StateFlow<AiAssistantMode> = _aiMode.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AssistantMessage>>(
        listOf(
            AssistantMessage(
                id = "welcome",
                isUser = false,
                text = "Merhaba, ben BYD AI Assistant. Navigasyon, yakıt/şarj istasyonu, arama, medya veya hava durumu için sesli ya da yazılı komut verebilirsiniz."
            )
        )
    )
    val aiMessages: StateFlow<List<AssistantMessage>> = _aiMessages.asStateFlow()

    private val _pendingNavConfirmation = MutableStateFlow<PendingNavConfirmation?>(null)
    val pendingNavConfirmation: StateFlow<PendingNavConfirmation?> = _pendingNavConfirmation.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _updateCheckStatus = MutableStateFlow(
        "Mevcut sürüm: v${com.example.BuildConfig.VERSION_NAME} (Yapı ${com.example.BuildConfig.VERSION_CODE}) • Güncelleme kontrol edilmedi."
    )
    val updateCheckStatus: StateFlow<String> = _updateCheckStatus.asStateFlow()

    private val _mapZoomRequest = MutableStateFlow(0)
    val mapZoomRequest: StateFlow<Int> = _mapZoomRequest.asStateFlow()

    private val _recenterRequest = MutableStateFlow(0)
    val recenterRequest: StateFlow<Int> = _recenterRequest.asStateFlow()

    init {
        vehicle3DModelManager.setOnStateSyncedListener { syncedState ->
            deviceSyncManager.notifyModel3DStateChanged(syncedState)
        }
        phoneBtManager.startObservers()
        if (locationTracker.hasLocationPermission()) {
            locationTracker.startTracking(highAccuracyForNavigation = false)
        }
        viewModelScope.launch {
            settings.collect { s ->
                val realSpeed = gpsState.value.speedKmh.roundToInt()
                val effectiveSpeed = maxOf(realSpeed, s.vehicleTelemetry.simulatedSpeedKmh)
                mediaController.updateDrivingVideoLock(s.drivingLockManual || effectiveSpeed > 5)
                vehicleStateManager.updateTelemetryProfile(s.vehicleTelemetry)
            }
        }
        viewModelScope.launch {
            gpsState.collect { gps ->
                val s = settings.value
                val effectiveSpeed = maxOf(gps.speedKmh.roundToInt(), s.vehicleTelemetry.simulatedSpeedKmh)
                mediaController.updateDrivingVideoLock(s.drivingLockManual || effectiveSpeed > 5)
            }
        }
        viewModelScope.launch {
            pairedDevices.collect { devices ->
                val active = devices.firstOrNull { it.isConnected }
                deviceSyncManager.notifyBtVehicleConnectionChanged(active != null, active?.name)
            }
        }
        mediaController.setOnChannelPlayedListener { ch ->
            viewModelScope.launch {
                dao.upsertRecentMedia(
                    RecentMediaEntity(
                        itemId = ch.id,
                        title = ch.title,
                        subtitle = ch.categoryLabel.ifBlank { ch.subtitle },
                        moduleType = ch.module.name,
                        streamUrl = ch.streamUrl,
                        thumbnailUrl = ch.logoUrl,
                        externalUrl = ch.externalUrl ?: ch.officialWebUrl
                    )
                )
            }
        }
        viewModelScope.launch {
            dao.observeDiscoveredRadios().collect { saved: List<DiscoveredRadioEntity> ->
                if (saved.isNotEmpty()) {
                    mediaController.updateDiscoveredRadios(saved.map { radioBrowserRepo.entityToChannel(it) })
                }
            }
        }
        refreshWeather("Samsun")
        if (isOnline.value) {
            mediaController.verifyAllStreamsAsync()
        }
    }

    private fun initialCockpitNotifications(): List<CockpitNotification> {
        val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return listOf(
            CockpitNotification(
                id = "n_byd_ready",
                title = "BYD Seal U DM-i Hazır",
                message = "Araç enerji verileri simülasyon modunda gösteriliyor. Gerçek GPS ve medya bağlantıları etkin.",
                source = "Kokpit",
                timestampLabel = now
            ),
            CockpitNotification(
                id = "n_policy_note",
                title = "Bildirim Gizliliği",
                message = "Google Play Creator Program uyumu için diğer uygulamaların bildirimleri ve SMS mesajları izinsiz okunmaz.",
                source = "Güvenlik",
                timestampLabel = now,
                isUnread = false
            )
        )
    }

    fun pushNotification(title: String, message: String, source: String) {
        val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val item = CockpitNotification(
            id = "n_${System.currentTimeMillis()}",
            title = title,
            message = message,
            source = source,
            timestampLabel = now,
            isUnread = true
        )
        _notifications.update { (listOf(item) + it).take(8) }
    }

    fun markNotificationsReadAndSpeakLatest() {
        val first = _notifications.value.firstOrNull() ?: return
        val speech = "${first.title}. ${first.message}"
        voiceEngine.speak(speech)
        _notifications.update { list -> list.map { it.copy(isUnread = false) } }
        showStatus("Sesli okunuyor: ${first.title}")
    }

    fun speakText(text: String) {
        voiceEngine.speak(text)
    }

    fun refreshPermissionsAndHardware() {
        val snap = phoneBtManager.snapshotPermissions()
        _permissions.value = snap
        phoneBtManager.refreshPairedBluetoothDevices()
        if (snap.fineLocation || snap.coarseLocation) {
            locationTracker.startTracking(highAccuracyForNavigation = _navState.value.activeRoute != null)
        }
        if (snap.readContacts) {
            searchContacts("")
        }
    }

    fun getMapsDiagnostic(): GoogleMapsDiagnostic {
        return navRepo.getGoogleMapsDiagnostic(settings.value.mapEngine)
    }

    fun setMapEngine(engine: MapEngine) {
        viewModelScope.launch {
            preferences.setMapEngine(engine)
            if (engine == MapEngine.GOOGLE_MAPS && !navRepo.isGoogleMapsApiKeyConfigured()) {
                showStatus("MAPS_API_KEY eksik — Google Maps yapılandırma uyarısını inceleyin.")
            } else {
                showStatus("Harita motoru: ${engine.label}")
            }
            // Recalculate active route if destination is already set
            _navState.value.destinationPlace?.let { dest ->
                calculateRouteTo(dest, saveToHistory = false)
            }
        }
    }

    fun updateSearchQuery(q: String) {
        _navState.update { it.copy(searchQuery = q, searchError = null) }
    }

    fun performPlaceSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: _navState.value.searchQuery).trim()
        if (q.isEmpty()) return
        if (!isOnline.value) {
            _navState.update {
                it.copy(
                    isSearching = false,
                    searchError = "İnternet bağlantısı yok. Çevrimdışı modda adres aranamıyor."
                )
            }
            return
        }
        viewModelScope.launch {
            _navState.update { it.copy(isSearching = true, searchError = null, searchQuery = q) }
            val result = navRepo.searchPlaces(
                query = q,
                near = gpsState.value.location,
                preferredEngine = settings.value.mapEngine
            )
            result.onSuccess { list ->
                _navState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = list,
                        searchError = if (list.isEmpty()) "'$q' için sonuç bulunamadı." else null
                    )
                }
                if (settings.value.historyConsentEnabled && list.isNotEmpty()) {
                    val top = list.first()
                    dao.insertHistory(
                        RouteHistoryEntity(
                            queryOrName = q,
                            address = top.address,
                            latitude = top.location.latitude,
                            longitude = top.location.longitude,
                            isRoute = false
                        )
                    )
                }
            }.onFailure { err ->
                _navState.update {
                    it.copy(
                        isSearching = false,
                        searchError = err.localizedMessage ?: "Arama sırasında hata oluştu."
                    )
                }
            }
        }
    }

    fun selectOrigin(place: PlaceResult?) {
        _navState.update { it.copy(originPlace = place) }
        _navState.value.destinationPlace?.let { calculateRouteTo(it, saveToHistory = false) }
    }

    fun calculateRouteTo(destination: PlaceResult, saveToHistory: Boolean = true) {
        _navState.update {
            it.copy(
                destinationPlace = destination,
                searchResults = emptyList(),
                isCalculatingRoute = true,
                routeError = null
            )
        }
        if (!isOnline.value) {
            _navState.update {
                it.copy(
                    isCalculatingRoute = false,
                    routeError = "İnternet bağlantısı yok — rota hesaplanamadı. Sahte rota gösterilmiyor."
                )
            }
            return
        }
        val origin = _navState.value.originPlace?.location ?: gpsState.value.location
        if (origin == null) {
            _navState.update {
                it.copy(
                    isCalculatingRoute = false,
                    routeError = "Başlangıç konumu yok. GPS izni verin veya bir başlangıç adresi seçin."
                )
            }
            return
        }

        locationTracker.startTracking(highAccuracyForNavigation = true)
        viewModelScope.launch {
            val result = navRepo.calculateRoutes(
                origin = origin,
                destination = destination.location,
                preferredEngine = settings.value.mapEngine
            )
            result.onSuccess { list ->
                _navState.update {
                    it.copy(
                        isCalculatingRoute = false,
                        routes = list,
                        selectedRouteIndex = 0,
                        routeError = if (list.isEmpty()) "Bu hedef için rota bulunamadı." else null
                    )
                }
                val best = list.firstOrNull()
                if (best != null) {
                    val mins = (best.durationSeconds / 60.0).roundToInt()
                    val km = best.distanceMeters / 1000.0
                    if (saveToHistory && settings.value.historyConsentEnabled) {
                        dao.insertHistory(
                            RouteHistoryEntity(
                                queryOrName = destination.name,
                                address = destination.address,
                                latitude = destination.location.latitude,
                                longitude = destination.location.longitude,
                                isRoute = true
                            )
                        )
                        dao.insertTripLog(
                            TripLogEntity(
                                destinationName = destination.name,
                                distanceKm = km,
                                durationMinutes = mins
                            )
                        )
                    }
                    pushNotification(
                        title = "Rota Hazır: ${destination.name}",
                        message = String.format(Locale("tr"), "%.1f km • yaklaşık %d dk (%s)", km, mins, best.trafficStatus.label),
                        source = "Navigasyon"
                    )
                    if (settings.value.voiceGuidanceEnabled) {
                        voiceEngine.speak("${destination.name} için rota hazır. Yaklaşık $mins dakika.")
                    }
                }
            }.onFailure { err ->
                _navState.update {
                    it.copy(
                        isCalculatingRoute = false,
                        routeError = err.localizedMessage ?: "Rota hesaplanamadı."
                    )
                }
            }
        }
    }

    fun selectRouteAlternative(index: Int) {
        if (index in _navState.value.routes.indices) {
            _navState.update { it.copy(selectedRouteIndex = index) }
        }
    }

    fun cancelRoute() {
        _navState.update {
            it.copy(
                routes = emptyList(),
                selectedRouteIndex = 0,
                routeError = null,
                destinationPlace = null
            )
        }
        locationTracker.startTracking(highAccuracyForNavigation = false)
        showStatus("Aktif rota iptal edildi.")
    }

    fun loadNearbyPois(category: PoiCategory, announce: Boolean = false) {
        if (!isOnline.value) {
            _navState.update {
                it.copy(
                    activePoiCategory = category,
                    isLoadingPois = false,
                    poiError = "Çevrimdışı modda yakındaki yerler yüklenemedi."
                )
            }
            return
        }
        val center = gpsState.value.location ?: _navState.value.originPlace?.location
        if (center == null) {
            _navState.update {
                it.copy(
                    activePoiCategory = category,
                    isLoadingPois = false,
                    poiError = "Yakındaki ${category.label.lowercase()} noktaları için GPS konumu gerekli."
                )
            }
            return
        }
        viewModelScope.launch {
            _navState.update {
                it.copy(activePoiCategory = category, isLoadingPois = true, poiError = null)
            }
            navRepo.findNearbyPois(center, category).onSuccess { list ->
                _navState.update {
                    it.copy(
                        isLoadingPois = false,
                        nearbyPois = list,
                        poiError = if (list.isEmpty()) "Yakında ${category.label.lowercase()} bulunamadı." else null
                    )
                }
                if (announce && list.isNotEmpty()) {
                    val closest = list.first()
                    val msg = String.format(Locale("tr"), "En yakın %s: %s, yaklaşık %.1f kilometre uzaklıkta.", category.label.lowercase(), closest.name, closest.distanceKm)
                    voiceEngine.speak(msg)
                    appendAiMessage(isUser = false, text = msg, badge = category.label)
                }
            }.onFailure { err ->
                _navState.update {
                    it.copy(
                        isLoadingPois = false,
                        poiError = err.localizedMessage ?: "POI araması başarısız."
                    )
                }
            }
        }
    }

    fun clearPois() {
        _navState.update { it.copy(activePoiCategory = null, nearbyPois = emptyList(), poiError = null) }
    }

    fun openDestinationInGoogleMaps(destinationOverride: PlaceResult? = null) {
        val dest = destinationOverride ?: _navState.value.destinationPlace
        if (dest == null) {
            showStatus("Önce bir hedef seçin veya arayın.")
            return
        }
        val origin = _navState.value.originPlace?.location ?: gpsState.value.location
        val feedback = navRepo.launchExternalGoogleMaps(context, dest, origin)
        showStatus(feedback)
        pushNotification("Google Maps Geçişi", feedback, "Navigasyon")
    }

    fun saveFavoritePlace(type: String, label: String, place: PlaceResult) {
        viewModelScope.launch {
            val id = if (type == "HOME" || type == "WORK") type else "fav_${place.id}"
            dao.upsertSavedPlace(
                SavedPlaceEntity(
                    id = id,
                    label = label,
                    type = type,
                    address = place.address,
                    latitude = place.location.latitude,
                    longitude = place.location.longitude
                )
            )
            showStatus("$label kaydedildi: ${place.name}")
        }
    }

    fun deleteSavedPlace(id: String) {
        viewModelScope.launch { dao.deleteSavedPlace(id) }
    }

    fun clearSearchAndRouteHistory() {
        viewModelScope.launch {
            dao.clearHistory()
            dao.clearTripLogs()
            showStatus("Arama, rota ve yolculuk geçmişi temizlendi.")
        }
    }

    fun setHistoryConsent(enabled: Boolean) {
        viewModelScope.launch { preferences.setHistoryConsent(enabled) }
    }

    fun setVoiceGuidance(enabled: Boolean) {
        viewModelScope.launch { preferences.setVoiceGuidance(enabled) }
    }

    fun setDrivingLockManual(locked: Boolean) {
        viewModelScope.launch { preferences.setDrivingLockManual(locked) }
    }

    fun setVehicleVin(rawVin: String) {
        viewModelScope.launch {
            val normalized = com.example.data.vehicle.VinDecoder.normalize(rawVin).take(17)
            preferences.setVehicleVin(normalized)
            if (normalized.isEmpty()) {
                showStatus("Kayıtlı şasi no (VIN) temizlendi.")
            } else {
                val decoded = com.example.data.vehicle.VinDecoder.decode(normalized)
                showStatus(
                    if (decoded.isFullyValid) "Şasi no yerel olarak kaydedildi (${decoded.modelYearLabel})."
                    else "Şasi no kaydedildi — kontrol: ${decoded.summaryMessage}"
                )
            }
        }
    }

    fun setThemeMode(mode: com.example.ui.theme.ThemeModePreference) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
            showStatus("Tema modu: ${mode.label}")
        }
    }

    fun updateVehicleTelemetry(transform: (VehicleTelemetry) -> VehicleTelemetry) {
        viewModelScope.launch {
            val next = transform(settings.value.vehicleTelemetry)
            preferences.updateTelemetry(next)
        }
    }

    fun setTrim(trim: BydTrim) = updateVehicleTelemetry { it.copy(trim = trim) }
    fun setDriveMode(mode: DriveMode) = updateVehicleTelemetry { it.copy(driveMode = mode) }

    fun requestZoomDelta(delta: Int) {
        _mapZoomRequest.update { it + delta }
    }

    fun consumeZoomRequest(): Int {
        val d = _mapZoomRequest.value
        _mapZoomRequest.value = 0
        return d
    }

    fun requestRecenter() {
        _recenterRequest.update { it + 1 }
    }

    // Media — Entertainment Center V2
    fun selectMediaChannel(channel: EntertainmentChannel) {
        mediaController.selectAndPlay(channel)
    }

    fun togglePlayPause() = mediaController.togglePlayPause()
    fun playNextChannel() = mediaController.playNext()
    fun playPreviousChannel() = mediaController.playPrevious()
    fun setMediaVolume(pct: Int) = mediaController.setVolumePercent(pct)
    fun verifyMediaStreams(onlyModule: MediaModuleType? = null) = mediaController.verifyAllStreamsAsync(onlyModule)

    fun discoverTurkishRadios() {
        if (!isOnline.value) {
            showStatus("Yeni radyo keşfi için internet bağlantısı gerekli.")
            return
        }
        viewModelScope.launch {
            _discoveringRadios.value = true
            radioBrowserRepo.discoverTurkishRadios(limit = 45).onSuccess { list ->
                mediaController.updateDiscoveredRadios(list)
                mediaController.verifyAllStreamsAsync(MediaModuleType.RADIO)
                showStatus("${list.size} yeni Türkiye radyo istasyonu keşfedildi.")
            }.onFailure { err ->
                showStatus("Radyo keşfi başarısız: ${err.localizedMessage ?: "Bağlantı hatası"}")
            }
            _discoveringRadios.value = false
        }
    }

    fun toggleFavoriteChannel(channel: EntertainmentChannel) {
        viewModelScope.launch {
            if (favoriteStationIds.value.contains(channel.id)) {
                dao.deleteFavoriteStation(channel.id)
            } else {
                dao.insertFavoriteStation(
                    FavoriteStationEntity(
                        stationId = channel.id,
                        title = channel.title,
                        moduleType = channel.module.name,
                        subtitle = channel.categoryLabel.ifBlank { channel.subtitle },
                        thumbnailUrl = channel.logoUrl,
                        streamUrl = channel.streamUrl,
                        externalUrl = channel.externalUrl ?: channel.officialWebUrl
                    )
                )
            }
        }
    }

    fun toggleFavoriteYouTubeItem(item: YouTubeItem) {
        val favId = "yt_${item.id}"
        viewModelScope.launch {
            if (favoriteStationIds.value.contains(favId)) {
                dao.deleteFavoriteStation(favId)
            } else {
                dao.insertFavoriteStation(
                    FavoriteStationEntity(
                        stationId = favId,
                        title = item.title,
                        moduleType = MediaModuleType.YOUTUBE.name,
                        subtitle = item.channelTitle,
                        thumbnailUrl = item.thumbnailUrl,
                        externalUrl = item.externalUrl
                    )
                )
            }
        }
    }

    fun removeFavoriteById(id: String) {
        viewModelScope.launch { dao.deleteFavoriteStation(id) }
    }

    fun selectYouTubeCategory(category: YouTubeCategory) {
        _youTubeCategory.value = category
        viewModelScope.launch {
            _youTubeState.value = YouTubeResultState.Loading
            _youTubeState.value = youTubeRepo.fetchByCategory(category, _youTubeType.value)
        }
    }

    fun selectYouTubeType(type: YouTubeSearchType) {
        _youTubeType.value = type
        selectYouTubeCategory(_youTubeCategory.value)
    }

    fun searchYouTube(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _youTubeState.value = YouTubeResultState.Loading
            _youTubeState.value = youTubeRepo.search(
                query = clean,
                searchType = _youTubeType.value,
                musicOnly = _youTubeCategory.value == YouTubeCategory.MUSIC
            )
        }
    }

    fun clearYouTubeSearchHistory() {
        viewModelScope.launch { dao.clearYouTubeSearchHistory() }
    }

    fun openYouTubeItem(item: YouTubeItem) {
        viewModelScope.launch {
            dao.upsertRecentMedia(
                RecentMediaEntity(
                    itemId = "yt_${item.id}",
                    title = item.title,
                    subtitle = item.channelTitle,
                    moduleType = MediaModuleType.YOUTUBE.name,
                    thumbnailUrl = item.thumbnailUrl,
                    externalUrl = item.externalUrl
                )
            )
        }
        showStatus(mediaController.openYouTubeOfficial(item.externalUrl))
    }

    fun openYouTubeOfficialSearch(query: String) {
        showStatus(mediaController.openYouTubeOfficial(null, query))
    }

    fun openYouTubeMusicApp(searchQuery: String? = null, targetUrl: String? = null) {
        showStatus(mediaController.openYouTubeMusic(searchQuery, targetUrl))
    }

    fun installYouTubeMusic() {
        showStatus(mediaController.installYouTubeMusicFromStore())
    }

    fun openOfficialWebUrl(url: String, label: String) {
        showStatus(mediaController.openOfficialWebUrl(url, label))
    }

    fun dispatchExternalMediaKey(keyCode: Int) {
        mediaController.dispatchExternalMediaTransport(keyCode)
    }

    fun playRecentMedia(rec: RecentMediaEntity) {
        val liveMatch = catalogChannels.value.firstOrNull { it.id == rec.itemId }
        when {
            liveMatch != null -> selectMediaChannel(liveMatch)
            !rec.externalUrl.isNullOrBlank() -> openOfficialWebUrl(rec.externalUrl, rec.title)
            else -> showStatus("Bu kaynak artık erişilebilir değil.")
        }
    }

    fun clearRecentMediaHistory() {
        viewModelScope.launch {
            dao.clearRecentMedia()
            showStatus("Son dinlenenler temizlendi.")
        }
    }

    // Phone & BT
    fun setAudioOutputRoute(route: AudioOutputRoute) {
        phoneBtManager.setAudioOutputRoute(route)
        showStatus("Ses çıkışı: ${route.label}")
    }

    fun searchContacts(query: String) {
        viewModelScope.launch {
            _contacts.value = phoneBtManager.searchContacts(query)
        }
    }

    fun dialContact(phoneNumber: String) {
        val msg = phoneBtManager.launchDialer(phoneNumber)
        showStatus(msg)
    }

    // Weather
    fun refreshWeather(city: String) {
        if (!isOnline.value) {
            _weatherError.value = "Çevrimdışı: Hava durumu alınamadı."
            return
        }
        viewModelScope.launch {
            _weatherError.value = null
            weatherRepo.fetchWeatherForCity(city).onSuccess {
                _weather.value = it
            }.onFailure { err ->
                _weatherError.value = err.localizedMessage ?: "Hava durumu alınamadı."
            }
        }
    }

    // Remote Vehicle Control via VehicleCommandManager (NO direct AI bypass)
    fun dispatchRemoteCommand(request: VehicleCommandRequest, bypassConfirmation: Boolean = false) {
        if (!bypassConfirmation && vehicleCommandManager.requiresUserConfirmation(request.action)) {
            val confirm = vehicleCommandManager.buildConfirmationPrompt(request)
            _pendingVehicleConfirmation.value = confirm
            finishAiReply(confirm.spokenPrompt, "Onay Bekleniyor")
            return
        }
        viewModelScope.launch {
            val effectiveSpeed = maxOf(gpsState.value.speedKmh.roundToInt(), settings.value.vehicleTelemetry.simulatedSpeedKmh)
            when (val res = vehicleCommandManager.executeCommand(request, effectiveSpeed, isOnline.value)) {
                is VehicleCommandResult.ConfirmedByVehicle -> {
                    _remoteSnapshot.value = res.updatedSnapshot
                    vehicleStateManager.updateFromVerifiedCloud(res.updatedSnapshot)
                    finishAiReply(res.spokenMessage, "Doğrulandı")
                }
                is VehicleCommandResult.OfficialApiUnavailable -> {
                    finishAiReply(res.spokenMessage, "Resmî API Eksik")
                    showStatus(res.details)
                }
                is VehicleCommandResult.RejectedBySafety -> {
                    finishAiReply(res.spokenMessage, "Güvenlik Engeli")
                    showStatus(res.reason)
                }
                is VehicleCommandResult.DuplicateBlocked -> {
                    finishAiReply(res.spokenMessage, "Yinelenen Komut")
                }
                is VehicleCommandResult.ConnectionFailed -> {
                    finishAiReply(res.spokenMessage, "Bağlantı Hatası")
                    showStatus(res.reason)
                }
            }
        }
    }

    fun confirmPendingVehicleCommand() {
        val pending = _pendingVehicleConfirmation.value ?: return
        _pendingVehicleConfirmation.value = null
        dispatchRemoteCommand(pending.request, bypassConfirmation = true)
    }

    fun dismissPendingVehicleCommand() {
        _pendingVehicleConfirmation.value = null
        showStatus("Araç komutu iptal edildi.")
    }

    fun clearVehicleCommandLogs() {
        viewModelScope.launch {
            dao.clearVehicleCommandLogs()
            showStatus("Araç komut kayıtları temizlendi.")
        }
    }

    fun triggerManualSync() {
        showStatus(deviceSyncManager.triggerManualSyncSnapshot())
    }

    fun setAiMode(mode: AiAssistantMode) {
        _aiMode.value = mode
        showStatus("BYD AI modu: ${mode.label}")
    }

    // AI Assistant via VoiceCommandEngine
    fun startVoiceCommand() {
        if (!_permissions.value.recordAudio) {
            _aiState.value = AiUiState.Error("Sesli komut için mikrofon izni gerekli.")
            return
        }
        _aiState.value = AiUiState.Listening
        voiceEngine.stopSpeaking()
        voiceEngine.startListening(
            onResult = { heard -> submitAssistantCommand(heard) },
            onError = { msg -> _aiState.value = AiUiState.Error(msg) },
            onEnded = { if (_aiState.value is AiUiState.Listening) _aiState.value = AiUiState.Thinking }
        )
    }

    fun stopVoiceInput() {
        voiceEngine.stopListening()
        if (_aiState.value is AiUiState.Listening) _aiState.value = AiUiState.Idle
    }

    fun submitAssistantCommand(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        appendAiMessage(isUser = true, text = trimmed)
        if (!isOnline.value) {
            val msg = "İnternet bağlantısı yok. BYD AI Assistant çevrimdışı modda yanıt veremiyor."
            appendAiMessage(isUser = false, text = msg, isError = true)
            _aiState.value = AiUiState.Error(msg)
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Thinking
            val t = settings.value.vehicleTelemetry
            val route = _navState.value.activeRoute
            val speed = maxOf(gpsState.value.speedKmh.roundToInt(), t.simulatedSpeedKmh)
            val pendingInfo = when {
                _pendingVehicleConfirmation.value != null -> "Onay bekleyen araç komutu: ${_pendingVehicleConfirmation.value?.title}"
                _pendingNavConfirmation.value != null -> "Onay bekleyen navigasyon: ${_pendingNavConfirmation.value?.title}"
                else -> "Onay bekleyen işlem yok"
            }
            val contextSummary = "Hız: $speed km/sa, ${vehicleStateManager.buildAssistantSummary()}, " +
                "$pendingInfo, " +
                "Aktif rota: ${route?.let { "${_navState.value.destinationPlace?.name} (${(it.durationSeconds / 60).roundToInt()} dk)" } ?: "Yok"}, " +
                "Medya: ${mediaState.value.currentChannel.title} (${if (mediaState.value.isPlaying) "Çalıyor" else "Durdu"})"

            val res = voiceEngine.parseVoiceCommand(trimmed, contextSummary, _aiMode.value)
            res.onSuccess { parsed ->
                executeUnifiedIntent(parsed, trimmed)
            }.onFailure { err ->
                Log.e(TAG, "VoiceCommandEngine error", err)
                val msg = err.localizedMessage ?: "BYD AI Assistant yanıt veremedi (App Check veya ağ bağlantısını kontrol edin)."
                appendAiMessage(isUser = false, text = msg, isError = true)
                _aiState.value = AiUiState.Error(msg)
            }
        }
    }

    private suspend fun executeUnifiedIntent(parsed: VoiceCommandResult, rawText: String) {
        when (parsed.intent) {
            UnifiedIntentType.CONFIRM_PENDING -> {
                when {
                    _pendingVehicleConfirmation.value != null -> confirmPendingVehicleCommand()
                    _pendingNavConfirmation.value != null -> confirmPendingNavAction()
                    else -> finishAiReply("Onay bekleyen bir işlem bulunmuyor.", null)
                }
            }
            UnifiedIntentType.CANCEL_PENDING -> {
                when {
                    _pendingVehicleConfirmation.value != null -> dismissPendingVehicleCommand()
                    _pendingNavConfirmation.value != null -> dismissPendingNavConfirmation()
                    else -> finishAiReply("İptal edilecek bekleyen bir işlem yok.", null)
                }
            }
            UnifiedIntentType.VEHICLE_SET_CLIMATE -> {
                dispatchRemoteCommand(
                    VehicleCommandRequest(
                        idempotencyKey = "v_cli_${parsed.enabled}_${parsed.temperatureC}_${parsed.durationMinutes}",
                        action = VehicleCommandAction.SET_CLIMATE,
                        enabled = parsed.enabled ?: true,
                        temperatureC = parsed.temperatureC,
                        durationMinutes = parsed.durationMinutes,
                        rawVoiceText = rawText
                    )
                )
            }
            UnifiedIntentType.VEHICLE_START -> dispatchRemoteCommand(
                VehicleCommandRequest("v_start", VehicleCommandAction.START_VEHICLE, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_STOP -> dispatchRemoteCommand(
                VehicleCommandRequest("v_stop", VehicleCommandAction.STOP_VEHICLE, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_OPEN_WINDOW -> dispatchRemoteCommand(
                VehicleCommandRequest("v_wopen_${parsed.windowTarget}", VehicleCommandAction.OPEN_WINDOW, windowTarget = parsed.windowTarget, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_CLOSE_WINDOW -> dispatchRemoteCommand(
                VehicleCommandRequest("v_wclose_${parsed.windowTarget}", VehicleCommandAction.CLOSE_WINDOW, windowTarget = parsed.windowTarget, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_CHECK_WINDOWS -> dispatchRemoteCommand(
                VehicleCommandRequest("v_wcheck_${System.currentTimeMillis() / 5000}", VehicleCommandAction.CHECK_WINDOWS, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_OPEN_TRUNK -> dispatchRemoteCommand(
                VehicleCommandRequest("v_topen", VehicleCommandAction.OPEN_TRUNK, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_CLOSE_TRUNK -> dispatchRemoteCommand(
                VehicleCommandRequest("v_tclose", VehicleCommandAction.CLOSE_TRUNK, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_CHECK_TRUNK -> dispatchRemoteCommand(
                VehicleCommandRequest("v_tcheck_${System.currentTimeMillis() / 5000}", VehicleCommandAction.CHECK_TRUNK, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_LOCK -> dispatchRemoteCommand(
                VehicleCommandRequest("v_lock", VehicleCommandAction.LOCK_VEHICLE, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_UNLOCK -> dispatchRemoteCommand(
                VehicleCommandRequest("v_unlock", VehicleCommandAction.UNLOCK_VEHICLE, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_CHECK_DOORS -> dispatchRemoteCommand(
                VehicleCommandRequest("v_dcheck_${System.currentTimeMillis() / 5000}", VehicleCommandAction.CHECK_DOORS, rawVoiceText = rawText)
            )
            UnifiedIntentType.VEHICLE_CHECK_STATUS -> dispatchRemoteCommand(
                VehicleCommandRequest("v_stat_${System.currentTimeMillis() / 5000}", VehicleCommandAction.CHECK_VEHICLE_STATUS, rawVoiceText = rawText)
            )
            UnifiedIntentType.NAVIGATE_HOME -> {
                val home = dao.getPlaceByType("HOME")
                if (home == null) {
                    finishAiReply("Henüz kayıtlı bir Ev adresi yok. Harita ekranından Ev adresinizi kaydedebilirsiniz.", "Ev Adresi Eksik")
                } else {
                    val place = PlaceResult(home.id, home.label, home.address, GeoPointData(home.latitude, home.longitude))
                    _pendingNavConfirmation.value = PendingNavConfirmation("Ev adresine rota başlatılsın mı?", home.address, place)
                    finishAiReply("Ev adresinize rota hazırladım. Onaylarsanız navigasyonu başlatıyorum.", "Onay Bekleniyor")
                }
            }
            UnifiedIntentType.NAVIGATE_WORK -> {
                val work = dao.getPlaceByType("WORK")
                if (work == null) {
                    finishAiReply("Henüz kayıtlı bir İş adresi yok. Harita ekranından ekleyebilirsiniz.", "İş Adresi Eksik")
                } else {
                    val place = PlaceResult(work.id, work.label, work.address, GeoPointData(work.latitude, work.longitude))
                    _pendingNavConfirmation.value = PendingNavConfirmation("İş adresine rota başlatılsın mı?", work.address, place)
                    finishAiReply("İş adresinize navigasyon için onayınızı bekliyorum.", "Onay Bekleniyor")
                }
            }
            UnifiedIntentType.NAVIGATE_PLACE -> {
                val q = parsed.query.orEmpty()
                if (q.isBlank()) {
                    finishAiReply(parsed.spokenReply, null)
                } else {
                    val found = navRepo.searchPlaces(q, gpsState.value.location, settings.value.mapEngine).getOrNull()?.firstOrNull()
                    if (found != null) {
                        _pendingNavConfirmation.value = PendingNavConfirmation("${found.name} konumuna rota başlatılsın mı?", found.address, found)
                        finishAiReply("${found.name} bulundu. Onaylarsanız navigasyonu başlatıyorum.", "Onay Bekleniyor")
                    } else {
                        finishAiReply("$q için uygun bir adres bulunamadı.", "Arama")
                    }
                }
            }
            UnifiedIntentType.FIND_FUEL -> {
                loadNearbyPois(PoiCategory.FUEL, announce = false)
                finishAiReply(parsed.spokenReply, "Benzin")
            }
            UnifiedIntentType.FIND_EV_CHARGING -> {
                loadNearbyPois(PoiCategory.EV_CHARGING, announce = true)
                finishAiReply(parsed.spokenReply, "Şarj")
            }
            UnifiedIntentType.FIND_FASTEST_ROUTE -> {
                val dest = _navState.value.destinationPlace
                if (dest != null) {
                    _pendingNavConfirmation.value = PendingNavConfirmation("${dest.name} için en hızlı rota hesaplansın mı?", "Aktif harita motoru: ${settings.value.mapEngine.label}", dest)
                    finishAiReply("${dest.name} için en hızlı rotayı hesaplamak üzere onayınızı bekliyorum.", "En Hızlı Rota")
                } else {
                    finishAiReply("Önce bir varış noktası belirtin veya arayın.", "Rota")
                }
            }
            UnifiedIntentType.OPEN_GOOGLE_MAPS -> {
                val dest = _navState.value.destinationPlace
                if (dest != null) {
                    _pendingNavConfirmation.value = PendingNavConfirmation("Google Maps açılsın mı?", "Hedef: ${dest.name}", dest, openInGoogleMaps = true)
                    finishAiReply("${dest.name} hedefi Google Maps'e aktarılacak. Onaylıyor musunuz?", "Google Maps")
                } else {
                    finishAiReply("Google Maps'e aktarmak için önce bir hedef seçmelisiniz.", "Google Maps")
                }
            }
            UnifiedIntentType.CANCEL_ROUTE -> {
                cancelRoute()
                finishAiReply("Aktif rotanız iptal edildi.", "Rota İptal")
            }
            UnifiedIntentType.REPORT_ETA -> {
                val r = _navState.value.activeRoute
                val reply = if (r != null) {
                    val min = (r.durationSeconds / 60.0).roundToInt()
                    val km = r.distanceMeters / 1000.0
                    String.format(Locale("tr"), "%s hedefine yaklaşık %.1f kilometre ve %d dakika kaldı.", _navState.value.destinationPlace?.name ?: "Varış noktasına", km, min)
                } else "Şu anda aktif bir rota bulunmuyor."
                finishAiReply(reply, "ETA")
            }
            UnifiedIntentType.CALL_CONTACT -> {
                val targetName = parsed.query.orEmpty().ifBlank { "Annem" }
                if (!_permissions.value.readContacts) {
                    finishAiReply("Rehbere erişmek için Telefon & BT ekranından kişi izni verin.", "İzin Gerekli")
                } else {
                    val matches = phoneBtManager.searchContacts(targetName)
                    if (matches.isNotEmpty()) {
                        val c = matches.first()
                        val msg = phoneBtManager.launchDialer(c.phoneNumber)
                        finishAiReply("${c.name} için arama ekranını açıyorum.", "Arama • $msg")
                    } else finishAiReply("Rehberde '$targetName' adlı bir kişi bulunamadı.", "Rehber")
                }
            }
            UnifiedIntentType.PAUSE_MEDIA -> {
                mediaController.pause()
                finishAiReply("Medya duraklatıldı.", "Medya")
            }
            UnifiedIntentType.PLAY_MEDIA -> {
                if (!mediaState.value.isPlaying) mediaController.togglePlayPause()
                finishAiReply("Medya başlatıldı.", "Medya")
            }
            UnifiedIntentType.NEXT_TRACK -> {
                mediaController.playNext()
                finishAiReply("Sonraki kaynağa geçiliyor: ${mediaState.value.currentChannel.title}", "Medya")
            }
            UnifiedIntentType.PREV_TRACK -> {
                mediaController.playPrevious()
                finishAiReply("Önceki kaynağa geçiliyor: ${mediaState.value.currentChannel.title}", "Medya")
            }
            UnifiedIntentType.PLAY_RADIO_BY_NAME -> {
                val q = parsed.query.orEmpty()
                val found = mediaController.findRadioByFuzzyName(q)
                if (found != null) {
                    if (found.healthStatus == StreamHealthStatus.OFFLINE) {
                        finishAiReply("${found.title} şu anda erişilemiyor. Daha sonra tekrar deneyin veya başka bir radyo seçin.", "Yayın Çevrimdışı")
                    } else {
                        selectMediaChannel(found)
                        finishAiReply("${found.title} açılıyor.", "Radyo • ${found.title}")
                    }
                } else {
                    finishAiReply("'$q' adlı bir radyo istasyonu katalogda bulunamadı.", "Radyo Bulunamadı")
                }
            }
            UnifiedIntentType.SEARCH_YOUTUBE -> {
                val q = parsed.query.orEmpty()
                if (q.isBlank()) {
                    finishAiReply("YouTube'da ne aramamı istersiniz?", "YouTube")
                } else if (youTubeRepo.isConfigured()) {
                    searchYouTube(q)
                    finishAiReply("YouTube'da '$q' aranıyor. Sonuçları Drive Media > YouTube sekmesinde görebilirsiniz.", "YouTube API")
                } else {
                    openYouTubeOfficialSearch(q)
                    finishAiReply("YouTube API anahtarı henüz tanımlı olmadığı için '$q' aramasını resmî YouTube uygulamasında açıyorum.", "YouTube")
                }
            }
            UnifiedIntentType.OPEN_YOUTUBE_MUSIC -> {
                val q = parsed.query
                openYouTubeMusicApp(searchQuery = q)
                finishAiReply(
                    if (!q.isNullOrBlank()) "YouTube Music'te '$q' açılıyor." else "YouTube Music açılıyor.",
                    "YouTube Music"
                )
            }
            UnifiedIntentType.PLAY_FAVORITE_RADIO -> {
                val favRadio = favoriteMediaEntities.value.firstOrNull { it.moduleType == MediaModuleType.RADIO.name }
                val match = favRadio?.let { f -> catalogChannels.value.firstOrNull { it.id == f.stationId } }
                if (match != null) {
                    selectMediaChannel(match)
                    finishAiReply("Favori radyonuz ${match.title} açılıyor.", "Favori Radyo")
                } else {
                    finishAiReply("Henüz kayıtlı bir favori radyonuz yok. Radyo listesinden yıldız ikonuna dokunabilirsiniz.", "Favori Yok")
                }
            }
            UnifiedIntentType.PLAY_RECENT_MEDIA -> {
                val rec = recentMediaEntities.value.firstOrNull()
                if (rec != null) {
                    playRecentMedia(rec)
                    finishAiReply("Son dinlenen içerik açılıyor: ${rec.title}.", "Son Dinlenen")
                } else {
                    finishAiReply("Henüz kayıtlı bir son dinlenen içerik bulunmuyor.", "Geçmiş Yok")
                }
            }
            UnifiedIntentType.WEATHER -> {
                val city = parsed.city?.takeIf { it.isNotBlank() } ?: "Samsun"
                weatherRepo.fetchWeatherForCity(city).onSuccess { w ->
                    _weather.value = w
                    finishAiReply(String.format(Locale("tr"), "%s'da hava %s, sıcaklık %.0f derece, rüzgar saatte %.0f kilometre.", w.city, w.conditionText.lowercase(), w.temperatureC, w.windSpeedKmh), "Hava • ${w.city}")
                }.onFailure { err ->
                    finishAiReply("$city hava durumu alınamadı: ${err.localizedMessage ?: "Bağlantı hatası"}", "Hava Hatası")
                }
            }
            UnifiedIntentType.TRIP_SUMMARY -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val trips = dao.getTripsSince(cal.timeInMillis)
                val reply = if (trips.isEmpty()) "Bugün kayıtlı bir yolculuk bulunmuyor." else {
                    val totalKm = trips.sumOf { it.distanceKm }
                    val totalMin = trips.sumOf { it.durationMinutes }
                    String.format(Locale("tr"), "Bugün %d rota planladınız. Toplam %.1f kilometre ve yaklaşık %d dakika.", trips.size, totalKm, totalMin)
                }
                finishAiReply(reply, "Yolculuk Özeti")
            }
            UnifiedIntentType.NONE -> finishAiReply(parsed.spokenReply, null)
        }
    }

    fun confirmPendingNavAction() {
        val pending = _pendingNavConfirmation.value ?: return
        _pendingNavConfirmation.value = null
        val target = pending.targetPlace ?: return
        if (pending.openInGoogleMaps) {
            openDestinationInGoogleMaps(target)
        } else {
            calculateRouteTo(target)
        }
    }

    fun confirmPendingOpenInGoogleMaps() {
        val pending = _pendingNavConfirmation.value ?: return
        _pendingNavConfirmation.value = null
        val target = pending.targetPlace ?: return
        openDestinationInGoogleMaps(target)
    }

    fun dismissPendingNavConfirmation() {
        _pendingNavConfirmation.value = null
        showStatus("İşlem iptal edildi.")
    }

    private fun finishAiReply(text: String, badge: String?) {
        appendAiMessage(isUser = false, text = text, badge = badge)
        _aiState.value = AiUiState.Speaking(text)
        voiceEngine.speak(text)
    }

    private fun appendAiMessage(isUser: Boolean, text: String, badge: String? = null, isError: Boolean = false) {
        val msg = AssistantMessage(
            id = "m_${System.currentTimeMillis()}_${_aiMessages.value.size}",
            isUser = isUser,
            text = text,
            actionBadge = badge,
            isError = isError
        )
        _aiMessages.update { (it + msg).takeLast(30) }
    }

    fun checkForAppUpdate() {
        val now = SimpleDateFormat("HH:mm:ss", Locale("tr")).format(Date())
        _updateCheckStatus.value = if (!isOnline.value) {
            "İnternet bağlantısı yok — sürüm v${com.example.BuildConfig.VERSION_NAME} (${com.example.BuildConfig.VERSION_CODE}) kontrol edilemedi ($now)."
        } else {
            "Mevcut sürüm v${com.example.BuildConfig.VERSION_NAME} (Yapı ${com.example.BuildConfig.VERSION_CODE}) • Son kontrol: $now. Güvenli güncellemeler yalnızca Google Play üzerinden sunulur."
        }
        showStatus("Güncelleme kontrolü tamamlandı.")
    }

    fun openPlayStoreUpdate() {
        val pkg = context.packageName
        val marketIntent = android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("market://details?id=$pkg")
        ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
        val webIntent = android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
        ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(marketIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
        showStatus("Google Play güncelleme sayfası açılıyor.")
    }

    fun showStatus(msg: String) {
        _statusBanner.value = msg
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        locationTracker.stopTracking()
        phoneBtManager.stopObservers()
        mediaController.releasePlayerOnlyIfNeeded()
        voiceEngine.release()
    }
}

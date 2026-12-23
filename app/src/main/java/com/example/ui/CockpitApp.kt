package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.CockpitBottomDock
import com.example.ui.components.Icon3DMedallion
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BydMultimediaScreen
import com.example.ui.screens.CockpitHomeScreen
import com.example.ui.screens.DriveMediaScreen
import com.example.ui.screens.GalaxyWatchScreen
import com.example.ui.screens.MapNavigationScreen
import com.example.ui.screens.PhoneBluetoothScreen
import com.example.ui.screens.RemoteControlScreen
import com.example.ui.screens.SecurityCameraScreen
import com.example.ui.screens.SettingsDiagnosticsScreen
import com.example.ui.screens.VehicleTelemetryScreen
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.BydCockpitTheme
import com.example.ui.theme.CockpitColors
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce
import com.example.ui.theme.SolarCalculator
import com.example.ui.theme.ThemeModePreference
import com.example.ui.viewmodel.CockpitViewModel

@Composable
fun BydCockpitApp(viewModel: CockpitViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "cockpit"

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val callStatus by viewModel.callStatus.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val audioRoute by viewModel.audioRoute.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val navState by viewModel.navState.collectAsStateWithLifecycle()
    val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
    val routeHistory by viewModel.routeHistory.collectAsStateWithLifecycle()
    val favoriteMediaEntities by viewModel.favoriteMediaEntities.collectAsStateWithLifecycle()
    val recentMediaEntities by viewModel.recentMediaEntities.collectAsStateWithLifecycle()
    val catalogChannels by viewModel.catalogChannels.collectAsStateWithLifecycle()
    val healthCheckRunning by viewModel.healthCheckRunning.collectAsStateWithLifecycle()
    val discoveringRadios by viewModel.discoveringRadios.collectAsStateWithLifecycle()
    val youTubeState by viewModel.youTubeState.collectAsStateWithLifecycle()
    val youTubeCategory by viewModel.youTubeCategory.collectAsStateWithLifecycle()
    val youTubeType by viewModel.youTubeType.collectAsStateWithLifecycle()
    val youTubeHistory by viewModel.youTubeHistory.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val weatherError by viewModel.weatherError.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val pendingNav by viewModel.pendingNavConfirmation.collectAsStateWithLifecycle()
    val remoteSnapshot by viewModel.remoteSnapshot.collectAsStateWithLifecycle()
    val managedVehicleState by viewModel.managedVehicleState.collectAsStateWithLifecycle()
    val syncEndpoints by viewModel.syncEndpoints.collectAsStateWithLifecycle()
    val vehicleCommandLogs by viewModel.vehicleCommandLogs.collectAsStateWithLifecycle()
    val pendingVehicleCmd by viewModel.pendingVehicleConfirmation.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val updateCheckStatus by viewModel.updateCheckStatus.collectAsStateWithLifecycle()
    val zoomDelta by viewModel.mapZoomRequest.collectAsStateWithLifecycle()
    val recenterTrigger by viewModel.recenterRequest.collectAsStateWithLifecycle()

    var drawerVisible by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndHardware()
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndHardware()
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissionsAndHardware()
        if (granted) viewModel.startVoiceCommand()
    }

    fun requestAllCockpitPermissions() {
        val list = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list += Manifest.permission.BLUETOOTH_CONNECT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list += Manifest.permission.POST_NOTIFICATIONS
        }
        multiPermLauncher.launch(list.toTypedArray())
    }

    fun navigateSingleTop(route: String) {
        drawerVisible = false
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo("cockpit") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    val connectedBtName = pairedDevices.firstOrNull { it.isConnected }?.name
    val solar = remember(gpsState.location?.latitude, gpsState.location?.longitude) {
        SolarCalculator.computeToday(gpsState.location?.latitude, gpsState.location?.longitude)
    }
    val resolvedDarkTheme = when (settings.themeMode) {
        ThemeModePreference.AUTO -> !solar.isDaytimeNow
        ThemeModePreference.DAY -> false
        ThemeModePreference.NIGHT -> true
    }

    BydCockpitTheme(darkTheme = resolvedDarkTheme) {
        val palette = CockpitColors
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(if (palette.isDark) Color.Black else palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            containerColor = if (palette.isDark) Color.Black else palette.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            CockpitBottomDock(
                currentRoute = currentRoute,
                isOnline = isOnline,
                hasGpsFix = gpsState.location != null,
                isBtConnected = connectedBtName != null,
                onOpenAppDrawer = { drawerVisible = !drawerVisible },
                onNavigate = { route -> navigateSingleTop(route) },
                onVoiceClick = {
                    navigateSingleTop("assistant")
                    if (permissions.recordAudio) viewModel.startVoiceCommand()
                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = "cockpit",
                modifier = Modifier.fillMaxSize()
            ) {
                composable("cockpit") {
                    CockpitHomeScreen(
                        mapEngine = settings.mapEngine,
                        gpsState = gpsState,
                        isOnline = isOnline,
                        routes = navState.routes,
                        selectedRouteIndex = navState.selectedRouteIndex,
                        destinationTitle = navState.destinationPlace?.name,
                        destinationPoint = navState.destinationPlace?.location,
                        pois = navState.nearbyPois,
                        telemetry = settings.vehicleTelemetry,
                        remoteSnapshot = remoteSnapshot,
                        mediaState = mediaState,
                        modelManager = viewModel.vehicle3DModelManager,
                        notifications = notifications,
                        btDeviceName = connectedBtName,
                        callStatus = callStatus,
                        voiceGuidanceEnabled = settings.voiceGuidanceEnabled,
                        themeMode = settings.themeMode,
                        solarSummary = solar.summaryLabel,
                        zoomDelta = zoomDelta,
                        recenterTrigger = recenterTrigger,
                        onZoomConsumed = { viewModel.consumeZoomRequest() },
                        onToggleVoiceGuidance = { viewModel.setVoiceGuidance(!settings.voiceGuidanceEnabled) },
                        onRecenter = { viewModel.requestRecenter() },
                        onCycleThemeMode = {
                            val next = when (settings.themeMode) {
                                ThemeModePreference.AUTO -> ThemeModePreference.DAY
                                ThemeModePreference.DAY -> ThemeModePreference.NIGHT
                                ThemeModePreference.NIGHT -> ThemeModePreference.AUTO
                            }
                            viewModel.setThemeMode(next)
                        },
                        onDispatchCommand = { viewModel.dispatchRemoteCommand(it) },
                        onOpenMapScreen = { navigateSingleTop("map") },
                        onOpenMediaScreen = { navigateSingleTop("media") },
                        onOpenPhoneScreen = { navigateSingleTop("phone") },
                        onOpenVehicleScreen = { navigateSingleTop("vehicle") },
                        onOpenRemoteScreen = { navigateSingleTop("remote") },
                        onOpenAssistantScreen = { navigateSingleTop("assistant") },
                        onSwitchToOsm = { viewModel.setMapEngine(com.example.data.model.MapEngine.OPEN_STREET_MAP) },
                        onOpenGoogleMapsExternal = { viewModel.openDestinationInGoogleMaps() },
                        onSpeakLatestNotification = { viewModel.markNotificationsReadAndSpeakLatest() },
                        onTriggerVoiceAi = {
                            navigateSingleTop("assistant")
                            if (permissions.recordAudio) viewModel.startVoiceCommand()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onPlayPause = { viewModel.togglePlayPause() },
                        onPrevTrack = { viewModel.playPreviousChannel() },
                        onNextTrack = { viewModel.playNextChannel() },
                        onOpenAppDrawer = { drawerVisible = !drawerVisible },
                        lastUpdatedLabel = managedVehicleState.lastUpdatedLabel
                    )
                }
                composable("map") {
                    MapNavigationScreen(
                        mapEngine = settings.mapEngine,
                        navState = navState,
                        gpsState = gpsState,
                        isOnline = isOnline,
                        savedPlaces = savedPlaces,
                        routeHistory = routeHistory,
                        officialVehicleLocation = settings.vehicleTelemetry.officialVehicleLocation,
                        zoomDelta = zoomDelta,
                        recenterTrigger = recenterTrigger,
                        onSetMapEngine = { viewModel.setMapEngine(it) },
                        onQueryChanged = { viewModel.updateSearchQuery(it) },
                        onSearch = { viewModel.performPlaceSearch(it) },
                        onSelectDestination = { viewModel.calculateRouteTo(it) },
                        onSavePlace = { t, l, p -> viewModel.saveFavoritePlace(t, l, p) },
                        onDeleteSavedPlace = { viewModel.deleteSavedPlace(it) },
                        onSelectAlternativeRoute = { viewModel.selectRouteAlternative(it) },
                        onCancelRoute = { viewModel.cancelRoute() },
                        onLoadPois = { viewModel.loadNearbyPois(it) },
                        onClearPois = { viewModel.clearPois() },
                        onZoomDelta = { viewModel.requestZoomDelta(it) },
                        onZoomConsumed = { viewModel.consumeZoomRequest() },
                        onRecenter = { viewModel.requestRecenter() },
                        onRequestLocationPermission = {
                            locPermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onOpenGoogleMapsExternal = { viewModel.openDestinationInGoogleMaps(it) },
                        onTriggerVoiceAi = {
                            navigateSingleTop("assistant")
                            if (permissions.recordAudio) viewModel.startVoiceCommand()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    )
                }
                composable("media") {
                    DriveMediaScreen(
                        exoPlayer = viewModel.mediaController.exoPlayer,
                        mediaState = mediaState,
                        catalogChannels = catalogChannels,
                        healthCheckRunning = healthCheckRunning,
                        discoveringRadios = discoveringRadios,
                        favoriteEntities = favoriteMediaEntities,
                        recentEntities = recentMediaEntities,
                        youTubeState = youTubeState,
                        youTubeCategory = youTubeCategory,
                        youTubeType = youTubeType,
                        youTubeConfigSummary = viewModel.youTubeRepo.configurationSummary(),
                        youTubeHistory = youTubeHistory,
                        isYouTubeMusicInstalled = viewModel.mediaController.isYouTubeMusicInstalled(),
                        connectedBtName = connectedBtName,
                        onSelectChannel = { viewModel.selectMediaChannel(it) },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onPrev = { viewModel.playPreviousChannel() },
                        onNext = { viewModel.playNextChannel() },
                        onVolumeChange = { viewModel.setMediaVolume(it) },
                        onToggleFavoriteChannel = { viewModel.toggleFavoriteChannel(it) },
                        onToggleFavoriteYouTube = { viewModel.toggleFavoriteYouTubeItem(it) },
                        onRemoveFavoriteById = { viewModel.removeFavoriteById(it) },
                        onOpenOfficialWeb = { url, label -> viewModel.openOfficialWebUrl(url, label) },
                        onVerifyStreams = { viewModel.verifyMediaStreams(it) },
                        onDiscoverRadios = { viewModel.discoverTurkishRadios() },
                        onSelectYouTubeCategory = { viewModel.selectYouTubeCategory(it) },
                        onSelectYouTubeType = { viewModel.selectYouTubeType(it) },
                        onSearchYouTube = { viewModel.searchYouTube(it) },
                        onClearYouTubeHistory = { viewModel.clearYouTubeSearchHistory() },
                        onOpenYouTubeItem = { viewModel.openYouTubeItem(it) },
                        onOpenYouTubeOfficialSearch = { viewModel.openYouTubeOfficialSearch(it) },
                        onOpenYouTubeMusic = { q, url -> viewModel.openYouTubeMusicApp(q, url) },
                        onInstallYouTubeMusic = { viewModel.installYouTubeMusic() },
                        onTransportMediaKey = { viewModel.dispatchExternalMediaKey(it) },
                        onPlayRecent = { viewModel.playRecentMedia(it) },
                        onClearRecent = { viewModel.clearRecentMediaHistory() }
                    )
                }
                composable("phone") {
                    PhoneBluetoothScreen(
                        permissions = permissions,
                        pairedDevices = pairedDevices,
                        audioRoute = audioRoute,
                        callStatus = callStatus,
                        contacts = contacts,
                        notifications = notifications,
                        onRefreshDevices = { viewModel.refreshPermissionsAndHardware() },
                        onSelectAudioRoute = { viewModel.setAudioOutputRoute(it) },
                        onSearchContacts = { viewModel.searchContacts(it) },
                        onDialNumber = { viewModel.dialContact(it) },
                        onSpeakNotification = { viewModel.speakText(it) },
                        onRequestPermissions = { requestAllCockpitPermissions() }
                    )
                }
                composable("vehicle") {
                    VehicleTelemetryScreen(
                        telemetry = settings.vehicleTelemetry,
                        drivingLockManual = settings.drivingLockManual,
                        onSelectTrim = { viewModel.setTrim(it) },
                        onSelectDriveMode = { viewModel.setDriveMode(it) },
                        onBatteryChange = { pct -> viewModel.updateVehicleTelemetry { it.copy(batteryPercent = pct) } },
                        onFuelChange = { pct -> viewModel.updateVehicleTelemetry { it.copy(fuelPercent = pct) } },
                        onSpeedChange = { spd -> viewModel.updateVehicleTelemetry { it.copy(simulatedSpeedKmh = spd) } },
                        onManualLockChange = { viewModel.setDrivingLockManual(it) }
                    )
                }
                composable("remote") {
                    RemoteControlScreen(
                        snapshot = remoteSnapshot,
                        telemetry = settings.vehicleTelemetry,
                        authRequirements = viewModel.vehicleCommandManager.authorizationRequirements(),
                        officialAlternatives = viewModel.vehicleCommandManager.officialAlternatives(),
                        commandLogs = vehicleCommandLogs,
                        pendingConfirmation = pendingVehicleCmd,
                        onDispatchCommand = { viewModel.dispatchRemoteCommand(it) },
                        onConfirmPending = { viewModel.confirmPendingVehicleCommand() },
                        onDismissPending = { viewModel.dismissPendingVehicleCommand() },
                        onTriggerVoice = {
                            navigateSingleTop("assistant")
                            if (permissions.recordAudio) viewModel.startVoiceCommand()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onClearLogs = { viewModel.clearVehicleCommandLogs() }
                    )
                }
                composable("security") {
                    SecurityCameraScreen(
                        remoteSnapshot = remoteSnapshot,
                        cameraStatuses = viewModel.cameraStatuses,
                        cameraRequirements = viewModel.cameraRequirements,
                        syncEndpoints = syncEndpoints,
                        lastUpdatedLabel = managedVehicleState.lastUpdatedLabel,
                        onManualSync = { viewModel.triggerManualSync() },
                        onOpenPhoneBt = { navigateSingleTop("phone") }
                    )
                }
                composable("multimedia") {
                    BydMultimediaScreen(
                        remoteSnapshot = remoteSnapshot,
                        telemetry = settings.vehicleTelemetry,
                        mediaState = mediaState,
                        weather = weather,
                        btDeviceName = connectedBtName,
                        onNavigate = { navigateSingleTop(it) },
                        modelManager = viewModel.vehicle3DModelManager
                    )
                }
                composable("watch") {
                    GalaxyWatchScreen(
                        remoteSnapshot = remoteSnapshot,
                        telemetry = settings.vehicleTelemetry,
                        lastUpdatedLabel = managedVehicleState.lastUpdatedLabel,
                        onDispatchCommand = { viewModel.dispatchRemoteCommand(it) },
                        onTriggerVoice = {
                            navigateSingleTop("assistant")
                            if (permissions.recordAudio) viewModel.startVoiceCommand()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modelManager = viewModel.vehicle3DModelManager
                    )
                }
                composable("assistant") {
                    AiAssistantScreen(
                        aiState = aiState,
                        aiMode = aiMode,
                        messages = aiMessages,
                        weather = weather,
                        weatherError = weatherError,
                        pendingNav = pendingNav,
                        hasMicPermission = permissions.recordAudio,
                        onSelectAiMode = { viewModel.setAiMode(it) },
                        onStartVoice = { viewModel.startVoiceCommand() },
                        onStopVoice = { viewModel.stopVoiceInput() },
                        onRequestMicPermission = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        onSendCommand = { viewModel.submitAssistantCommand(it) },
                        onSpeakText = { viewModel.speakText(it) },
                        onConfirmNav = { viewModel.confirmPendingNavAction() },
                        onConfirmOpenGoogleMaps = { viewModel.confirmPendingOpenInGoogleMaps() },
                        onDismissConfirmation = { viewModel.dismissPendingNavConfirmation() }
                    )
                }
                composable("private_iptv") {
                    com.example.ui.screens.PrivateIptvScreen(
                        currentSpeedKmh = if (gpsState.location != null) gpsState.speedKmh else settings.vehicleTelemetry.simulatedSpeedKmh.toFloat(),
                        drivingLockManual = settings.drivingLockManual,
                        isOnline = isOnline
                    )
                }
                composable("settings") {
                    SettingsDiagnosticsScreen(
                        permissions = permissions,
                        mapsDiagnostic = viewModel.getMapsDiagnostic(),
                        youTubeApiConfigured = viewModel.youTubeRepo.isConfigured(),
                        youTubeConfigSummary = viewModel.youTubeRepo.configurationSummary(),
                        asset3DInfo = viewModel.asset3DInfo,
                        themeMode = settings.themeMode,
                        solarSummary = solar.summaryLabel,
                        updateStatusText = updateCheckStatus,
                        historyConsentEnabled = settings.historyConsentEnabled,
                        vehicleVin = settings.vehicleVin,
                        isOnline = isOnline,
                        onSelectThemeMode = { viewModel.setThemeMode(it) },
                        onCheckForUpdate = { viewModel.checkForAppUpdate() },
                        onOpenPlayStoreUpdate = { viewModel.openPlayStoreUpdate() },
                        onSaveVehicleVin = { viewModel.setVehicleVin(it) },
                        onHistoryConsentChange = { viewModel.setHistoryConsent(it) },
                        onClearHistory = { viewModel.clearSearchAndRouteHistory() },
                        onRequestAllPermissions = { requestAllCockpitPermissions() }
                    )
                }
            }

            // App Drawer Overlay (Holographic Glass Drawer)
            AnimatedVisibility(
                visible = drawerVisible,
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Surface(
                    color = if (palette.isDark) Color(0xF0081322) else palette.card,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    border = BorderStroke(1.2.dp, if (palette.isDark) Color(0xFF1F5D88) else palette.border),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BYD Connect • 3D Modüller", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                            IconButton(onClick = { drawerVisible = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = palette.textSecondary)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DrawerTile("Aracım", com.example.ui.components.HoloIconType.VEHICLE_CAR, currentRoute == "cockpit", Modifier.weight(1f)) { navigateSingleTop("cockpit") }
                            DrawerTile("Medya", com.example.ui.components.HoloIconType.MUSIC_MEDIA, currentRoute == "media", Modifier.weight(1f)) { navigateSingleTop("media") }
                            DrawerTile("AI Asistan", com.example.ui.components.HoloIconType.AI_ASSISTANT, currentRoute == "assistant", Modifier.weight(1f)) { navigateSingleTop("assistant") }
                            DrawerTile("Telefon", com.example.ui.components.HoloIconType.PHONE, currentRoute == "phone", Modifier.weight(1f)) { navigateSingleTop("phone") }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DrawerTile("YOLDAŞ", com.example.ui.components.HoloIconType.LIVE_TV, currentRoute == "multimedia", Modifier.weight(1f)) { navigateSingleTop("multimedia") }
                            DrawerTile("Watch 7", com.example.ui.components.HoloIconType.GALAXY_WATCH, currentRoute == "watch", Modifier.weight(1f)) { navigateSingleTop("watch") }
                            DrawerTile("Özel IPTV", com.example.ui.components.HoloIconType.LOCK, currentRoute == "private_iptv", Modifier.weight(1f)) { navigateSingleTop("private_iptv") }
                            DrawerTile("Ayarlar", com.example.ui.components.HoloIconType.SETTINGS, currentRoute == "settings", Modifier.weight(1f)) { navigateSingleTop("settings") }
                        }
                    }
                }
            }
        }
    }

    // Global confirmation modal when AI Assistant requests navigation from any screen
    if (pendingNav != null && currentRoute != "assistant") {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingNavConfirmation() },
            containerColor = CockpitNavy,
            title = { Text(pendingNav!!.title, color = PureIce) },
            text = { Text(pendingNav!!.subtitle, color = CoolSlate) },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmPendingNavAction() },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = ObsidianBlack)
                ) {
                    Text(if (pendingNav!!.openInGoogleMaps) "Google Maps'te Aç" else "Onayla ve Başlat")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.dismissPendingNavConfirmation() }) {
                    Text("İptal", color = PureIce)
                }
            }
        )
    }

    // Global confirmation modal when AI or UI requests risky remote vehicle action
    if (pendingVehicleCmd != null && currentRoute != "remote") {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingVehicleCommand() },
            containerColor = CockpitNavy,
            title = { Text(pendingVehicleCmd!!.title, color = PureIce) },
            text = { Text(pendingVehicleCmd!!.safetySummary, color = CoolSlate) },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmPendingVehicleCommand() },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberCaution, contentColor = ObsidianBlack)
                ) {
                    Text("Onayla")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.dismissPendingVehicleCommand() }) {
                    Text("İptal", color = PureIce)
                }
            }
        )
    }
    } // end BydCockpitTheme
}

@Composable
private fun DrawerTile(
    label: String,
    holoType: com.example.ui.components.HoloIconType,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = CockpitColors
    Surface(
        modifier = modifier.clickable { onClick() },
        color = if (active) palette.cardElevated else if (palette.isDark) Color(0xFF0A1424) else palette.card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (active) palette.turquoise else palette.border),
        shadowElevation = if (active) 8.dp else 4.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.ui.components.Holo3DIcon(
                type = holoType,
                contentDescription = label,
                size = 44.dp,
                active = active,
                animatePulse = active
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
        }
    }
}

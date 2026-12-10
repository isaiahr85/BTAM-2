package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BtamBriefingUiState
import com.example.ai.CopilotUiState
import com.example.ai.GeoOsCopilotResponse
import com.example.ai.GeoOsCopilotService
import com.example.btam.BtamBaselineCaseFactory
import com.example.btam.BtamCaseRecord
import com.example.btam.BtamCycleOrchestrator
import com.example.btam.InquiryTier
import com.example.btam.MonitoringCheckpoint
import com.example.btam.RiskConcernLevel
import com.example.bystander.AnonymousBystanderProvider
import com.example.bystander.BystanderQueueItem
import com.example.bystander.toBtamAuthorizedReport
import com.example.data.DicmPhase
import com.example.data.MapPreferencesStore
import com.example.data.OrchidlandDicmData
import com.example.model.AdsbTrack
import com.example.model.AirspaceAltitudeBand
import com.example.model.BaseMapLayerType
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.GeoOsReferenceCatalog
import com.example.model.GeospatialLayerType
import com.example.model.IslandRole
import com.example.model.MapSplitMode
import com.example.model.MapVisualThemeMode
import com.example.model.OperationalMapSnapshot
import com.example.model.PtaNoticeInfo
import com.example.model.RouteLeg
import com.example.model.TemporalFilterWindow
import com.example.model.TfrAdvisory
import com.example.model.UserWaypoint
import com.example.network.DispatchResult
import com.example.network.EonetHazardEvent
import com.example.network.FacebookConnectorParser
import com.example.network.GibsPreset
import com.example.network.HawaiiAirspaceRepository
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.HawaiiWebcamFeed
import com.example.network.HawaiiWebcamsRepository
import com.example.network.NarrativeTriageResult
import com.example.network.NasaGibsUrlBuilder
import com.example.network.NasaSatFeedRepository
import com.example.network.OpenSkyAdsbRepository
import com.example.network.ParsedSocialSignal
import com.example.network.PtaAdvisoryParser
import com.example.network.SampleNarrativeAiRepository
import com.example.network.SharedHttpClient
import com.example.network.SocialDispatchRepository
import com.example.network.TelegramConnectorParser
import com.example.security.EncryptedGeoVault
import com.example.security.LocalSecretVault
import com.example.security.PreWiredSecretSlot
import com.example.security.SecretCategory
import com.example.security.SecretEntry
import com.example.security.SecretVaultValidator
import com.example.security.VaultOperationStatus
import com.example.tools.AccessibilityAudioManager
import com.example.tools.AiVectorSimulator
import com.example.tools.AcousticEvaluationReport
import com.example.tools.AcousticStealthDefenseEngine
import com.example.tools.AcousticTelemetryInput
import com.example.tools.AudioPlaybackState
import com.example.tools.BallisticEstimate
import com.example.tools.BallisticMetrologyEngine
import com.example.tools.DeviceFix
import com.example.tools.DeviceLocationTracker
import com.example.tools.DeviceOrientationFusionTracker
import com.example.tools.DicmSnaEngine
import com.example.tools.ElaAuditResult
import com.example.tools.ErrorLevelAnalysisEngine
import com.example.tools.FaradayAuthShieldEngine
import com.example.tools.FaradayEvaluationReport
import com.example.tools.FaradayTelemetryInput
import com.example.tools.GeofenceAlertStatus
import com.example.tools.GeofenceEvaluator
import com.example.tools.NavigationRouteEngine
import com.example.tools.OfflineCacheStats
import com.example.tools.OrientationSensorSample
import com.example.tools.PredictiveTilePrefetcher
import com.example.tools.ShieldSubTab
import com.example.tools.SnaGraphSnapshot
import com.example.tools.StacObservation
import com.example.tools.SunChronoEstimate
import com.example.tools.SunChronolocationCalculator
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemePosture
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PrimaryDestination(val route: String, val label: String) {
  COMMAND("command", "Command"),
  SAT_FEED("sat_feed", "Sat Feed"),
  CATALOG("catalog", "Catalog"),
  LAB("lab", "Lab"),
  INTEL("intel", "Intel"),
}

enum class CommandSubTab(val label: String) {
  ROUNDTABLE("3D Roundtable"),
  OVERVIEW("Overview"),
  COMMUNITY_CARE("Care & Circles"),
  THREATS("7-Sector Threats"),
  BTAM("BTAM Section X"),
  DICM("Orchidland DICM"),
  SHIELD("Digital Shield"),
  AIRSPACE("Hawaiʻi Airspace"),
  HILO_CAM("Hilo Bay Cam"),
}

data class ForensicUiState(
  val activeDestination: PrimaryDestination = PrimaryDestination.COMMAND,
  val commandSubTab: CommandSubTab = CommandSubTab.ROUNDTABLE,
  val themePosture: ThemePosture = ThemePosture.WARM_LIGHT,
  val activeRole: IslandRole = IslandRole.COMMUNITY_MEDIATOR,
  val emblemWheelMode: EmblemWheelMode = EmblemWheelMode.SITEMAP,
  val rsvpedDialogueIds: Set<String> = emptySet(),
  val dicmPhase: DicmPhase = DicmPhase.DISSECT,
  val isolatedNodeIds: Set<String> = emptySet(),
  val snaSnapshot: SnaGraphSnapshot = DicmSnaEngine.analyze(),
  // Full-Viewport Immersive Modes (preserved across rotation)
  val isFullScreenRoundtable: Boolean = false,
  val isFullScreenMap: Boolean = false,
  val isMapHudVisible: Boolean = true,
  val isLegendOpen: Boolean = false,
  val arModeEnabled: Boolean = false,
  val isCopilotOpen: Boolean = false,
  val copilotState: CopilotUiState = CopilotUiState.Idle,
  val centerLat: Double = OrchidlandDicmData.ORCHIDLAND_LAT,
  val centerLon: Double = OrchidlandDicmData.ORCHIDLAND_LON,
  val zoomLevel: Float = 12.5f,
  val rotationDeg: Float = 0f,
  val baseLayer: BaseMapLayerType = BaseMapLayerType.SATELLITE_IMAGERY,
  val visualMode: MapVisualThemeMode = MapVisualThemeMode.MALAMA_WARM_LINEN,
  val splitMode: MapSplitMode = MapSplitMode.SINGLE,
  val altitudeBand: AirspaceAltitudeBand = AirspaceAltitudeBand.ALL,
  val temporalWindow: TemporalFilterWindow = TemporalFilterWindow.CURRENT,
  val activeLayers: Set<GeospatialLayerType> = setOf(
    GeospatialLayerType.TOPO_TERRAIN,
    GeospatialLayerType.TERRAIN_3D_HEATMAP,
    GeospatialLayerType.AIRSPACE_ZONES,
    GeospatialLayerType.DOPPLER_RADAR,
    GeospatialLayerType.ADSB_TRAFFIC,
    GeospatialLayerType.FLIGHT_ROUTES,
    GeospatialLayerType.GEOFENCES,
    GeospatialLayerType.WEBCAM_MARKERS,
  ),
  val dopplerOpacity: Float = 0.62f,
  val dopplerCacheBuster: Long = 0L,
  val adsbAutoRefreshEnabled: Boolean = true,
  val adsbLastUpdatedEpochMs: Long? = null,
  val selectedAdsbIcao24: String? = null,
  val isControlsCollapsed: Boolean = false,
  val sensorSample: OrientationSensorSample = OrientationSensorSample(),
  val geofenceAlerts: List<GeofenceAlertStatus> = GeofenceEvaluator.evaluate(
    OrchidlandDicmData.ORCHIDLAND_LAT,
    OrchidlandDicmData.ORCHIDLAND_LON,
  ),
  val offlineCacheStats: OfflineCacheStats = OfflineCacheStats(),
  val vaultStatus: VaultOperationStatus? = null,
  val waypoints: List<UserWaypoint> = listOf(
    UserWaypoint("wp-1", "Orchidland Ctr", 19.5519, -155.0131),
    UserWaypoint("wp-2", "Hilo Bay Cam", 19.7260, -155.0866),
  ),
  val routeLegs: List<RouteLeg> = NavigationRouteEngine.computeLegs(
    listOf(
      UserWaypoint("wp-1", "Orchidland Ctr", 19.5519, -155.0131),
      UserWaypoint("wp-2", "Hilo Bay Cam", 19.7260, -155.0866),
    ),
  ),
  val deviceFix: DeviceFix? = null,
  val isTrackingGps: Boolean = false,
  val pipEnabled: Boolean = false,
  val visualAudioEnabled: Boolean = false,
  val textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
  // Live feeds
  val selectedGibsPreset: GibsPreset = NasaGibsUrlBuilder.presets.first(),
  val selectedGibsDate: String = NasaGibsUrlBuilder.defaultIsoDate(),
  val selectedDopplerSite: HawaiiDopplerUrlBuilder.RadarSite = HawaiiDopplerUrlBuilder.RadarSite.MRMS_HAWAII,
  val eonetEvents: List<EonetHazardEvent> = emptyList(),
  val isLoadingEonet: Boolean = false,
  val eonetError: String? = null,
  val tfrs: List<TfrAdvisory> = emptyList(),
  val isLoadingTfrs: Boolean = false,
  val tfrStatusNote: String? = null,
  val ptaNotice: PtaNoticeInfo = PtaAdvisoryParser.parseNotice("R-3103 PTA Active 0600-2200 HST Ceiling 30,000 ft MSL"),
  val adsbTracks: List<AdsbTrack> = emptyList(),
  val isLoadingAdsb: Boolean = false,
  val adsbStatusNote: String? = null,
  val webcams: List<HawaiiWebcamFeed> = emptyList(),
  // Lab & Intel tools
  val sunChrono: SunChronoEstimate = SunChronolocationCalculator.evaluateShadow(
    dayOfYear = 172,
    utcHourDecimal = 22.0,
    objectHeightMeters = 2.0,
    measuredShadowMeters = 0.55,
  ),
  val elaResult: ElaAuditResult = ErrorLevelAnalysisEngine.analyzeByteBuffer(
    "VeriScope c2pa verified sensor probe buffer 1234567890".encodeToByteArray(),
  ),
  val ballisticEstimate: BallisticEstimate = BallisticMetrologyEngine.estimateTrajectory(
    craterMinorCm = 12.0,
    craterMajorCm = 24.0,
    horizontalStandOffMeters = 180.0,
    targetElevationMeters = 140.0,
  ),
  val stacItems: List<StacObservation> = emptyList(),
  val isLoadingStac: Boolean = false,
  val stacError: String? = null,
  val parsedSignals: List<ParsedSocialSignal> = emptyList(),
  val triageResults: List<NarrativeTriageResult> = emptyList(),
  val dispatchResult: DispatchResult? = null,
  // Converged Digital Shield (Acoustic Stealth + Faraday Auth Shield)
  val activeShieldTab: ShieldSubTab = ShieldSubTab.ACOUSTIC,
  val acousticInput: AcousticTelemetryInput = AcousticTelemetryInput(),
  val acousticReport: AcousticEvaluationReport = AcousticStealthDefenseEngine.evaluateAcousticTelemetry(
    AcousticTelemetryInput(),
  ),
  val fasInput: FaradayTelemetryInput = FaradayTelemetryInput(),
  val fasReport: FaradayEvaluationReport = FaradayAuthShieldEngine.evaluateIdentityTelemetry(
    FaradayTelemetryInput(),
  ),
  // BTAM Section X Digital Ecosystem Workspace
  val btamCase: BtamCaseRecord = BtamBaselineCaseFactory.buildOrchidlandCase(),
  val btamBriefingState: BtamBriefingUiState = BtamBriefingUiState.Idle,
  // On-Device Encrypted Secret Manager Vault
  val secretVaultState: SecretVaultUiState = SecretVaultUiState(),
)

data class SecretVaultUiState(
  val entries: List<SecretEntry> = emptyList(),
  val isHardwareBacked: Boolean = false,
  val isLoaded: Boolean = false,
  val statusMessage: String? = null,
) {
  fun entryForSlot(slot: PreWiredSecretSlot): SecretEntry? =
    entries.firstOrNull { it.slotKey == slot.slotKey }

  val hasAdvisoryWebhookUrl: Boolean
    get() = entryForSlot(PreWiredSecretSlot.ADVISORY_WEBHOOK_URL)?.secretValue?.isNotBlank() == true

  val hasAdvisoryBearerToken: Boolean
    get() = entryForSlot(PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN)?.secretValue?.isNotBlank() == true

  val hasAnonymousRelayUrl: Boolean
    get() = entryForSlot(PreWiredSecretSlot.ANONYMOUS_RELAY_BASE_URL)?.secretValue?.isNotBlank() == true
}

class ForensicViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsStore by lazy { MapPreferencesStore(application) }
  private val satFeedRepo by lazy { NasaSatFeedRepository() }
  private val airspaceRepo by lazy { HawaiiAirspaceRepository() }
  private val webcamsRepo by lazy { HawaiiWebcamsRepository() }
  private val adsbRepo by lazy { OpenSkyAdsbRepository() }
  private val stacSim by lazy { AiVectorSimulator() }
  private val dispatchRepo by lazy { SocialDispatchRepository() }
  private val locationTracker by lazy { DeviceLocationTracker(application) }
  private val orientationTracker by lazy { DeviceOrientationFusionTracker(application) }
  private val tilePrefetcher by lazy { PredictiveTilePrefetcher() }
  private val geoVault by lazy { EncryptedGeoVault(application) }
  private val secretVault by lazy { LocalSecretVault(application) }
  private val copilotService by lazy { GeoOsCopilotService() }
  private val btamOrchestrator by lazy { BtamCycleOrchestrator() }
  val audioManager = AccessibilityAudioManager(application)

  private val _uiState = MutableStateFlow(
    ForensicUiState(webcams = webcamsRepo.officialStillCams),
  )
  val uiState: StateFlow<ForensicUiState> = _uiState.asStateFlow()
  val audioState: StateFlow<AudioPlaybackState> = audioManager.state

  private var gpsJob: Job? = null
  private var sensorJob: Job? = null
  private var adsbPollingJob: Job? = null
  private var viewportSaveJob: Job? = null
  private var radarPrefsSaveJob: Job? = null

  init {
    viewModelScope.launch {
      val saved = withContext(Dispatchers.IO) {
        SharedHttpClient.configureDiskCache(application.cacheDir)
        prefsStore.settingsFlow.first()
      }
      _uiState.update { state ->
        state.copy(
          centerLat = saved.centerLat,
          centerLon = saved.centerLon,
          zoomLevel = saved.zoomLevel,
          rotationDeg = saved.rotationDeg,
          baseLayer = saved.baseLayer,
          visualMode = saved.visualMode,
          splitMode = saved.splitMode,
          altitudeBand = saved.altitudeBand,
          temporalWindow = saved.temporalWindow,
          activeLayers = saved.activeLayers,
          selectedDopplerSite = saved.selectedDopplerSite,
          dopplerOpacity = saved.dopplerOpacity,
          adsbAutoRefreshEnabled = saved.adsbAutoRefreshEnabled,
          geofenceAlerts = GeofenceEvaluator.evaluate(saved.centerLat, saved.centerLon),
          pipEnabled = saved.pipEnabled,
          visualAudioEnabled = saved.visualAudioEnabled,
          textScalePreset = saved.textScalePreset,
          themePosture = saved.themePosture,
          activeRole = saved.activeRole,
        )
      }
    }
    loadEncryptedSecretVault()
  }

  private fun syncRuntimeRelayFromEntries(entries: List<SecretEntry>) {
    val relayUrl = entries
      .firstOrNull { it.slotKey == PreWiredSecretSlot.ANONYMOUS_RELAY_BASE_URL.slotKey }
      ?.secretValue
    AnonymousBystanderProvider.updateRuntimeRelayUrl(relayUrl)
  }

  private fun loadEncryptedSecretVault() {
    viewModelScope.launch {
      secretVault.loadVault()
        .onSuccess { snapshot ->
          syncRuntimeRelayFromEntries(snapshot.entries)
          _uiState.update { state ->
            state.copy(
              secretVaultState = SecretVaultUiState(
                entries = snapshot.entries,
                isHardwareBacked = snapshot.isHardwareBacked,
                isLoaded = true,
                statusMessage = null,
              ),
            )
          }
        }
        .onFailure {
          _uiState.update { state ->
            state.copy(
              secretVaultState = state.secretVaultState.copy(
                isLoaded = true,
                statusMessage = "Unable to unlock local encrypted vault.",
              ),
            )
          }
        }
    }
  }

  fun saveSecretEntry(
    existingId: String?,
    slot: PreWiredSecretSlot?,
    label: String,
    category: SecretCategory,
    secretValue: String,
    notes: String,
  ) {
    val trimmedLabel = (slot?.displayTitle ?: label).trim()
    val trimmedValue = secretValue.trim()
    if (trimmedLabel.isBlank() || trimmedValue.isBlank()) {
      _uiState.update { state ->
        state.copy(
          secretVaultState = state.secretVaultState.copy(
            statusMessage = "Secret label and value are required.",
          ),
        )
      }
      return
    }
    if (slot?.requiresHttpsUrl == true) {
      val urlError = SecretVaultValidator.validateHttpsEndpoint(trimmedValue)
      if (urlError != null) {
        _uiState.update { state ->
          state.copy(
            secretVaultState = state.secretVaultState.copy(statusMessage = urlError),
          )
        }
        return
      }
    }

    val currentEntries = _uiState.value.secretVaultState.entries
    val now = System.currentTimeMillis()
    val updatedEntry = SecretEntry(
      id = existingId
        ?: currentEntries.firstOrNull { slot != null && it.slotKey == slot.slotKey }?.id
        ?: UUID.randomUUID().toString(),
      slotKey = slot?.slotKey,
      label = trimmedLabel,
      category = slot?.category ?: category,
      secretValue = trimmedValue,
      notes = notes.trim(),
      updatedAtEpochMs = now,
    )
    val nextList = currentEntries
      .filterNot { it.id == updatedEntry.id || (slot != null && it.slotKey == slot.slotKey) }
      .let { listOf(updatedEntry) + it }

    viewModelScope.launch {
      secretVault.saveEntries(nextList)
        .onSuccess { snapshot ->
          syncRuntimeRelayFromEntries(snapshot.entries)
          _uiState.update { state ->
            state.copy(
              secretVaultState = SecretVaultUiState(
                entries = snapshot.entries,
                isHardwareBacked = snapshot.isHardwareBacked,
                isLoaded = true,
                statusMessage = "Encrypted and saved \"${updatedEntry.label}\" locally.",
              ),
            )
          }
        }
        .onFailure {
          _uiState.update { state ->
            state.copy(
              secretVaultState = state.secretVaultState.copy(
                statusMessage = "Failed to encrypt secret on device.",
              ),
            )
          }
        }
    }
  }

  fun deleteSecretEntry(entryId: String) {
    val nextList = _uiState.value.secretVaultState.entries.filterNot { it.id == entryId }
    viewModelScope.launch {
      secretVault.saveEntries(nextList)
        .onSuccess { snapshot ->
          syncRuntimeRelayFromEntries(snapshot.entries)
          _uiState.update { state ->
            state.copy(
              secretVaultState = SecretVaultUiState(
                entries = snapshot.entries,
                isHardwareBacked = snapshot.isHardwareBacked,
                isLoaded = true,
                statusMessage = "Secret removed from device vault.",
              ),
            )
          }
        }
        .onFailure {
          _uiState.update { state ->
            state.copy(
              secretVaultState = state.secretVaultState.copy(
                statusMessage = "Unable to update encrypted vault.",
              ),
            )
          }
        }
    }
  }

  fun wipeAllSecrets() {
    viewModelScope.launch {
      secretVault.wipeVault()
        .onSuccess { snapshot ->
          syncRuntimeRelayFromEntries(emptyList())
          _uiState.update { state ->
            state.copy(
              secretVaultState = SecretVaultUiState(
                entries = emptyList(),
                isHardwareBacked = snapshot.isHardwareBacked,
                isLoaded = true,
                statusMessage = "Encrypted vault wiped cleanly.",
              ),
            )
          }
        }
        .onFailure {
          _uiState.update { state ->
            state.copy(
              secretVaultState = state.secretVaultState.copy(
                statusMessage = "Unable to wipe encrypted vault.",
              ),
            )
          }
        }
    }
  }

  fun clearSecretVaultStatus() {
    _uiState.update { state ->
      state.copy(
        secretVaultState = state.secretVaultState.copy(statusMessage = null),
      )
    }
  }

  fun selectActiveRole(role: IslandRole) {
    _uiState.value = _uiState.value.copy(activeRole = role)
    viewModelScope.launch {
      prefsStore.saveActiveRole(role)
    }
  }

  fun setEmblemWheelMode(mode: EmblemWheelMode) {
    _uiState.value = _uiState.value.copy(emblemWheelMode = mode)
  }

  fun navigateFromSitemap(spoke: EmblemSitemapSpoke) {
    when (spoke) {
      EmblemSitemapSpoke.CARE_CIRCLES -> {
        _uiState.value = _uiState.value.copy(
          activeDestination = PrimaryDestination.COMMAND,
          commandSubTab = CommandSubTab.COMMUNITY_CARE,
        )
      }
      EmblemSitemapSpoke.BTAM_GUIDE -> {
        _uiState.value = _uiState.value.copy(
          activeDestination = PrimaryDestination.COMMAND,
          commandSubTab = CommandSubTab.BTAM,
        )
      }
      EmblemSitemapSpoke.GEO_MAP -> {
        setFullScreenMap(true)
      }
      EmblemSitemapSpoke.ORCHIDLAND_DICM -> {
        _uiState.value = _uiState.value.copy(
          activeDestination = PrimaryDestination.COMMAND,
          commandSubTab = CommandSubTab.DICM,
        )
      }
      EmblemSitemapSpoke.DIGITAL_SHIELD -> {
        _uiState.value = _uiState.value.copy(
          activeDestination = PrimaryDestination.COMMAND,
          commandSubTab = CommandSubTab.SHIELD,
        )
      }
      EmblemSitemapSpoke.INTEL_CASEBOOK -> {
        _uiState.value = _uiState.value.copy(
          activeDestination = PrimaryDestination.INTEL,
        )
      }
    }
  }

  fun openActiveRolePrimaryAction() {
    val role = _uiState.value.activeRole
    if (role == IslandRole.FIELD_GEO_ANALYST) {
      setFullScreenMap(true)
    } else {
      _uiState.value = _uiState.value.copy(
        activeDestination = role.primaryDestination,
        commandSubTab = role.primaryCommandTab,
      )
    }
  }

  fun setThemePosture(posture: ThemePosture) {
    _uiState.value = _uiState.value.copy(themePosture = posture)
    viewModelScope.launch {
      prefsStore.saveThemePosture(posture)
    }
  }

  fun toggleThemePosture() {
    val next = when (_uiState.value.themePosture) {
      ThemePosture.WARM_LIGHT -> ThemePosture.VOLCANIC_DARK
      ThemePosture.VOLCANIC_DARK -> ThemePosture.WARM_LIGHT
      ThemePosture.SYSTEM -> ThemePosture.VOLCANIC_DARK
    }
    setThemePosture(next)
  }

  fun toggleDialogueRsvp(dialogueId: String) {
    val current = _uiState.value.rsvpedDialogueIds
    val next = if (dialogueId in current) current - dialogueId else current + dialogueId
    _uiState.value = _uiState.value.copy(rsvpedDialogueIds = next)
  }

  fun navigateTo(destination: PrimaryDestination) {
    _uiState.value = _uiState.value.copy(activeDestination = destination)
  }

  fun selectCommandSubTab(tab: CommandSubTab) {
    _uiState.value = _uiState.value.copy(commandSubTab = tab)
  }

  fun selectShieldTab(tab: ShieldSubTab) {
    _uiState.value = _uiState.value.copy(activeShieldTab = tab)
  }

  fun updateAcousticTelemetry(input: AcousticTelemetryInput) {
    _uiState.value = _uiState.value.copy(
      acousticInput = input,
      acousticReport = AcousticStealthDefenseEngine.evaluateAcousticTelemetry(input),
    )
  }

  fun updateFaradayTelemetry(input: FaradayTelemetryInput) {
    _uiState.value = _uiState.value.copy(
      fasInput = input,
      fasReport = FaradayAuthShieldEngine.evaluateIdentityTelemetry(input),
    )
  }

  fun selectDicmPhase(phase: DicmPhase) {
    _uiState.value = _uiState.value.copy(dicmPhase = phase)
  }

  fun toggleIsolateSnaNode(nodeId: String) {
    val current = _uiState.value.isolatedNodeIds
    val next = if (nodeId in current) current - nodeId else current + nodeId
    _uiState.value = _uiState.value.copy(
      isolatedNodeIds = next,
      snaSnapshot = DicmSnaEngine.analyze(isolatedNodeIds = next),
    )
  }

  fun resetSnaIsolation() {
    _uiState.value = _uiState.value.copy(
      isolatedNodeIds = emptySet(),
      snaSnapshot = DicmSnaEngine.analyze(),
    )
  }

  fun setFullScreenRoundtable(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        isFullScreenRoundtable = enabled,
        isFullScreenMap = if (enabled) false else state.isFullScreenMap,
      )
    }
  }

  fun setFullScreenMap(enabled: Boolean) {
    _uiState.value = _uiState.value.copy(
      isFullScreenMap = enabled,
      isFullScreenRoundtable = if (enabled) false else _uiState.value.isFullScreenRoundtable,
      isMapHudVisible = true,
      isControlsCollapsed = if (!enabled) false else _uiState.value.isControlsCollapsed,
      arModeEnabled = if (!enabled) false else _uiState.value.arModeEnabled,
    )
    if (enabled) {
      startSensorFusion()
      syncAdsbPollingLoop()
    } else {
      stopSensorFusion()
      stopAdsbPollingLoop()
    }
  }

  fun toggleControlsCollapsed() {
    _uiState.value = _uiState.value.copy(
      isControlsCollapsed = !_uiState.value.isControlsCollapsed,
      isMapHudVisible = true,
    )
  }

  fun zoomIn() {
    val s = _uiState.value
    updateViewport(s.centerLat, s.centerLon, s.zoomLevel + 0.75f, s.rotationDeg)
  }

  fun zoomOut() {
    val s = _uiState.value
    updateViewport(s.centerLat, s.centerLon, s.zoomLevel - 0.75f, s.rotationDeg)
  }

  fun resetNorthRotation() {
    val s = _uiState.value
    updateViewport(s.centerLat, s.centerLon, s.zoomLevel, 0f)
  }

  fun focusMapOnCoordinates(lat: Double, lon: Double, zoom: Float = 13.5f) {
    updateViewport(lat, lon, zoom, _uiState.value.rotationDeg)
    setFullScreenMap(true)
  }

  fun setArMode(enabled: Boolean) {
    _uiState.value = _uiState.value.copy(arModeEnabled = enabled)
    if (enabled) startSensorFusion()
  }

  fun setCopilotOpen(open: Boolean) {
    _uiState.value = _uiState.value.copy(isCopilotOpen = open)
  }

  fun submitCopilotPrompt(prompt: String) {
    val snap = _uiState.value
    val contextJson = JSONObject().apply {
      put("centerLat", snap.centerLat)
      put("centerLon", snap.centerLon)
      put("zoom", snap.zoomLevel.toDouble())
      put("baseLayer", snap.baseLayer.name)
      put("activeLayers", JSONArray(snap.activeLayers.map { it.name }))
      put("altitudeBand", snap.altitudeBand.name)
      put("temporalWindow", snap.temporalWindow.name)
      put("activeTfrsCount", snap.tfrs.size)
      put("adsbCount", snap.adsbTracks.size)
      put("terrainElevationFt", GeoOsReferenceCatalog.estimateTerrainElevationFeet(snap.centerLat, snap.centerLon))
      put(
        "geofenceAlerts",
        JSONArray(snap.geofenceAlerts.map { "${it.zone.name}: ${it.state.label} (${String.format(Locale.US, "%.1f", it.distanceKm)} km)" }),
      )
    }.toString()

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(
        copilotState = CopilotUiState.Streaming("Connecting to Gemini...", 0),
      )
      copilotService.runCopilotQuery(
        operatorPrompt = prompt,
        mapContextJson = contextJson,
        onProgress = { label, chars ->
          _uiState.value = _uiState.value.copy(
            copilotState = CopilotUiState.Streaming(label, chars),
          )
        },
      ).onSuccess { response ->
        _uiState.value = _uiState.value.copy(
          copilotState = CopilotUiState.Success(response),
        )
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(
          copilotState = CopilotUiState.Error(err.message ?: "Unable to reach Firebase AI Logic."),
        )
      }
    }
  }

  fun applyCopilotRecommendations(response: GeoOsCopilotResponse) {
    _uiState.update { cur ->
      val nextBase = response.recommendedBaseLayer ?: cur.baseLayer
      val nextLayers = cur.activeLayers + response.recommendedEnableLayers
      val nextAlt = response.recommendedAltitudeBand ?: cur.altitudeBand
      val nextTemp = response.recommendedTemporalWindow ?: cur.temporalWindow
      val nextWps = if (response.alternateWaypoints.isNotEmpty()) {
        cur.waypoints + response.alternateWaypoints
      } else {
        cur.waypoints
      }
      cur.copy(
        baseLayer = nextBase,
        activeLayers = nextLayers,
        altitudeBand = nextAlt,
        temporalWindow = nextTemp,
        waypoints = nextWps,
        routeLegs = NavigationRouteEngine.computeLegs(nextWps),
        isCopilotOpen = false,
      )
    }
    persistDisplayPrefs()
    syncAdsbPollingLoop()
  }

  fun revealMapHudTemporarily() {
    if (!_uiState.value.isMapHudVisible) {
      _uiState.value = _uiState.value.copy(isMapHudVisible = true)
    }
  }

  fun toggleLegendDialog(open: Boolean) {
    _uiState.value = _uiState.value.copy(isLegendOpen = open)
  }

  private fun syncAdsbPollingLoop() {
    val s = _uiState.value
    val shouldPoll = s.isFullScreenMap &&
      GeospatialLayerType.ADSB_TRAFFIC in s.activeLayers &&
      s.adsbAutoRefreshEnabled
    if (!shouldPoll) {
      stopAdsbPollingLoop()
      return
    }
    if (adsbPollingJob?.isActive == true) return
    adsbPollingJob = viewModelScope.launch {
      while (true) {
        refreshAdsbTrafficInternal()
        delay(20_000L)
      }
    }
  }

  private fun stopAdsbPollingLoop() {
    adsbPollingJob?.cancel()
    adsbPollingJob = null
  }

  fun updateViewport(lat: Double, lon: Double, zoom: Float, rotation: Float) {
    val clampedLat = lat.coerceIn(18.2, 22.8)
    val clampedLon = lon.coerceIn(-160.8, -154.2)
    val clampedZoom = zoom.coerceIn(6.5f, 17.5f)
    val wrappedRot = ((rotation % 360f) + 360f) % 360f
    _uiState.update { cur ->
      val refLat = cur.deviceFix?.latitude ?: clampedLat
      val refLon = cur.deviceFix?.longitude ?: clampedLon
      cur.copy(
        centerLat = clampedLat,
        centerLon = clampedLon,
        zoomLevel = clampedZoom,
        rotationDeg = wrappedRot,
        geofenceAlerts = GeofenceEvaluator.evaluate(refLat, refLon),
      )
    }
    viewportSaveJob?.cancel()
    viewportSaveJob = viewModelScope.launch {
      delay(350L)
      prefsStore.saveViewport(clampedLat, clampedLon, clampedZoom, wrappedRot)
    }
  }

  fun resetOrientationAndCenter() {
    updateViewport(
      lat = OrchidlandDicmData.ORCHIDLAND_LAT,
      lon = OrchidlandDicmData.ORCHIDLAND_LON,
      zoom = 12.5f,
      rotation = 0f,
    )
  }

  fun setBaseLayer(base: BaseMapLayerType) {
    _uiState.value = _uiState.value.copy(baseLayer = base)
    persistDisplayPrefs()
  }

  fun setVisualMode(mode: MapVisualThemeMode) {
    _uiState.value = _uiState.value.copy(visualMode = mode)
    persistDisplayPrefs()
  }

  fun setSplitMode(mode: MapSplitMode) {
    _uiState.value = _uiState.value.copy(splitMode = mode)
    persistDisplayPrefs()
  }

  fun setAltitudeBand(band: AirspaceAltitudeBand) {
    _uiState.value = _uiState.value.copy(altitudeBand = band)
    persistDisplayPrefs()
  }

  fun setTemporalWindow(window: TemporalFilterWindow) {
    _uiState.value = _uiState.value.copy(temporalWindow = window)
    persistDisplayPrefs()
  }

  fun toggleLayer(layer: GeospatialLayerType) {
    val current = _uiState.value.activeLayers
    val enabling = layer !in current
    val next = if (enabling) current + layer else current - layer
    _uiState.value = _uiState.value.copy(
      activeLayers = next,
      selectedAdsbIcao24 = if (layer == GeospatialLayerType.ADSB_TRAFFIC && !enabling) {
        null
      } else {
        _uiState.value.selectedAdsbIcao24
      },
    )
    persistDisplayPrefs()
    if (layer == GeospatialLayerType.ADSB_TRAFFIC) {
      if (enabling && _uiState.value.isFullScreenMap) {
        if (_uiState.value.adsbAutoRefreshEnabled) {
          syncAdsbPollingLoop()
        } else {
          refreshAdsbTraffic()
        }
      } else if (!enabling) {
        stopAdsbPollingLoop()
      }
    }
  }

  private fun persistDisplayPrefs() {
    val s = _uiState.value
    viewModelScope.launch {
      prefsStore.saveDisplayPreferences(
        baseLayer = s.baseLayer,
        visualMode = s.visualMode,
        splitMode = s.splitMode,
        altitudeBand = s.altitudeBand,
        temporalWindow = s.temporalWindow,
        activeLayers = s.activeLayers,
      )
    }
  }

  fun addWaypoint(label: String, lat: Double, lon: Double) {
    val nextList = _uiState.value.waypoints + UserWaypoint(
      id = "wp-${UUID.randomUUID().toString().take(6)}",
      label = label.ifBlank { "WP-${_uiState.value.waypoints.size + 1}" },
      latitude = lat,
      longitude = lon,
    )
    _uiState.value = _uiState.value.copy(
      waypoints = nextList,
      routeLegs = NavigationRouteEngine.computeLegs(nextList),
    )
  }

  fun clearWaypoints() {
    _uiState.value = _uiState.value.copy(waypoints = emptyList(), routeLegs = emptyList())
  }

  fun startDeviceGpsTracking() {
    if (gpsJob?.isActive == true) return
    _uiState.update { it.copy(isTrackingGps = true) }
    gpsJob = viewModelScope.launch {
      runCatching {
        locationTracker.observeLocationFixes().collect { fix ->
          _uiState.update { cur ->
            cur.copy(
              deviceFix = fix,
              geofenceAlerts = GeofenceEvaluator.evaluate(fix.latitude, fix.longitude),
            )
          }
        }
      }.onFailure {
        _uiState.update { it.copy(isTrackingGps = false) }
      }
    }
  }

  fun stopDeviceGpsTracking() {
    gpsJob?.cancel()
    gpsJob = null
    _uiState.update { it.copy(isTrackingGps = false) }
  }

  fun startSensorFusion() {
    if (sensorJob?.isActive == true) return
    sensorJob = viewModelScope.launch {
      runCatching {
        orientationTracker.observeOrientation().collect { sample ->
          _uiState.update { it.copy(sensorSample = sample) }
        }
      }
    }
  }

  fun stopSensorFusion() {
    sensorJob?.cancel()
    sensorJob = null
  }

  fun preloadPredictiveTiles() {
    val s = _uiState.value
    viewModelScope.launch {
      _uiState.update { cur ->
        cur.copy(offlineCacheStats = cur.offlineCacheStats.copy(isPrefetching = true))
      }
      val heading = if (s.sensorSample.isLiveSensorActive) s.sensorSample.azimuthDeg else s.rotationDeg
      val stats = tilePrefetcher.prefetchAlongRoute(
        centerLat = s.centerLat,
        centerLon = s.centerLon,
        zoomLevel = s.zoomLevel,
        headingDeg = heading,
        baseLayer = s.baseLayer,
        waypoints = s.waypoints,
        isoDate = s.selectedGibsDate,
      )
      _uiState.update { it.copy(offlineCacheStats = stats) }
    }
  }

  fun saveEncryptedSnapshot() {
    val s = _uiState.value
    val snapshot = OperationalMapSnapshot(
      zoom = s.zoomLevel,
      rotation = s.rotationDeg,
      baseLayer = s.baseLayer.name,
      activeLayers = s.activeLayers.map { it.name },
      selectedRoute = s.waypoints.joinToString(" -> ") { it.label },
      cameraPosition = String.format(Locale.US, "%.5f,%.5f", s.centerLat, s.centerLon),
      trackedAssets = s.adsbTracks.take(8).map { it.callsign },
      savedAtEpochMs = System.currentTimeMillis(),
    )
    viewModelScope.launch {
      geoVault.saveSnapshot(snapshot)
        .onSuccess { status ->
          _uiState.value = _uiState.value.copy(vaultStatus = status)
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            vaultStatus = VaultOperationStatus(false, false, err.message ?: "Vault encryption failed."),
          )
        }
    }
  }

  fun restoreEncryptedSnapshot() {
    viewModelScope.launch {
      geoVault.loadSnapshot()
        .onSuccess { (snap, status) ->
          val parts = snap.cameraPosition.split(",")
          val lat = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: _uiState.value.centerLat
          val lon = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: _uiState.value.centerLon
          val base = runCatching { BaseMapLayerType.valueOf(snap.baseLayer) }.getOrDefault(BaseMapLayerType.SATELLITE_IMAGERY)
          val layers = snap.activeLayers.mapNotNull {
            runCatching { GeospatialLayerType.valueOf(it) }.getOrNull()
          }.toSet().ifEmpty { _uiState.value.activeLayers }
          _uiState.update { cur ->
            cur.copy(
              centerLat = lat,
              centerLon = lon,
              zoomLevel = snap.zoom.coerceIn(6.5f, 17.5f),
              rotationDeg = ((snap.rotation % 360f) + 360f) % 360f,
              baseLayer = base,
              activeLayers = layers,
              geofenceAlerts = GeofenceEvaluator.evaluate(lat, lon),
              vaultStatus = status,
            )
          }
          persistDisplayPrefs()
          syncAdsbPollingLoop()
        }
        .onFailure { err ->
          _uiState.update { cur ->
            cur.copy(
              vaultStatus = VaultOperationStatus(false, false, err.message ?: "Unable to restore snapshot."),
            )
          }
        }
    }
  }

  fun syncIntelSignalsToBtam() {
    val updated = BtamBaselineCaseFactory.buildOrchidlandCase(
      orchestrator = btamOrchestrator,
      extraSignals = _uiState.value.parsedSignals,
    )
    _uiState.value = _uiState.value.copy(btamCase = updated)
  }

  fun runBtamGeminiBriefing() {
    val caseRecord = _uiState.value.btamCase
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(
        btamBriefingState = BtamBriefingUiState.Streaming("Connecting to Gemini BTAM...", 0),
      )
      copilotService.runBtamBriefing(
        caseRecord = caseRecord,
        onProgress = { label, chars ->
          _uiState.value = _uiState.value.copy(
            btamBriefingState = BtamBriefingUiState.Streaming(label, chars),
          )
        },
      ).onSuccess { (briefing, modelUsed) ->
        _uiState.value = _uiState.value.copy(
          btamBriefingState = BtamBriefingUiState.Success(briefing, modelUsed),
        )
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(
          btamBriefingState = BtamBriefingUiState.Error(err.message ?: "Unable to reach Firebase AI Logic."),
        )
      }
    }
  }

  fun logBtamReassessment() {
    val current = _uiState.value.btamCase
    val nextLevel = when (current.behavioralAssessment?.concernLevel) {
      RiskConcernLevel.HIGH_URGENT -> RiskConcernLevel.MODERATE_ELEVATED
      else -> RiskConcernLevel.LOW_CONTEXTUAL
    }
    val checkpoint = MonitoringCheckpoint(
      escalationIndicatorsChanged = true,
      communicationBehaviorDelta = "Supportive mediation outreach logged; communication tone stabilizing.",
      newRiskFactors = emptyList(),
      mitigationEffectivenessNotes = "EAP & community peer mediator engagement active.",
      updatedConcernLevel = nextLevel,
    )
    val updated = btamOrchestrator.reassessCase(current, checkpoint, closeIfResolved = false)
    _uiState.value = _uiState.value.copy(btamCase = updated)
  }

  fun promoteAnonymousReportToBtam(item: BystanderQueueItem) {
    val current = _uiState.value.btamCase
    val authorizedReport = item.payload.toBtamAuthorizedReport()
    val nextTier = if (item.payload.isEmergencyImminent) {
      InquiryTier.EMERGENCY_RESPONSE
    } else {
      current.inquiryTier
    }
    val nextAssessment = if (item.payload.isEmergencyImminent) {
      current.behavioralAssessment?.copy(concernLevel = RiskConcernLevel.IMMINENT_EMERGENCY)
    } else {
      current.behavioralAssessment
    }
    _uiState.value = _uiState.value.copy(
      btamCase = current.copy(
        inquiryTier = nextTier,
        reports = listOf(authorizedReport) + current.reports,
        behavioralAssessment = nextAssessment,
      ),
    )
    AnonymousBystanderProvider.previewTransport.markPromotedToBtam(item.payload.receiptHashSha256)
  }

  fun sendBtamQuestionToBystander(receiptHash: String, question: String) {
    AnonymousBystanderProvider.previewTransport.postBtamTeamQuestion(receiptHash, question)
  }

  fun setAccessibilityOptions(
    pipEnabled: Boolean = _uiState.value.pipEnabled,
    visualAudioEnabled: Boolean = _uiState.value.visualAudioEnabled,
    textScalePreset: TextScalePreset = _uiState.value.textScalePreset,
  ) {
    _uiState.value = _uiState.value.copy(
      pipEnabled = pipEnabled,
      visualAudioEnabled = visualAudioEnabled,
      textScalePreset = textScalePreset,
    )
    viewModelScope.launch {
      prefsStore.saveAccessibilityPreferences(pipEnabled, visualAudioEnabled, textScalePreset)
    }
  }

  fun speakSectionIfEnabled(title: String, body: String, forceSpeak: Boolean = false) {
    if (_uiState.value.visualAudioEnabled || forceSpeak) {
      audioManager.speakDocument(title, body)
    }
  }

  fun selectGibsPreset(preset: GibsPreset) {
    _uiState.value = _uiState.value.copy(selectedGibsPreset = preset)
  }

  fun setGibsDate(isoDate: String) {
    _uiState.value = _uiState.value.copy(selectedGibsDate = isoDate)
  }

  fun selectDopplerSite(site: HawaiiDopplerUrlBuilder.RadarSite) {
    _uiState.value = _uiState.value.copy(
      selectedDopplerSite = site,
      dopplerCacheBuster = System.currentTimeMillis(),
    )
    persistRadarAndTrafficPrefs()
  }

  fun setDopplerOpacity(opacity: Float) {
    _uiState.value = _uiState.value.copy(dopplerOpacity = opacity.coerceIn(0.2f, 0.95f))
    persistRadarAndTrafficPrefs()
  }

  fun refreshDopplerRadar() {
    _uiState.value = _uiState.value.copy(dopplerCacheBuster = System.currentTimeMillis())
  }

  fun toggleAdsbAutoRefresh() {
    val next = !_uiState.value.adsbAutoRefreshEnabled
    _uiState.value = _uiState.value.copy(adsbAutoRefreshEnabled = next)
    persistRadarAndTrafficPrefs()
    syncAdsbPollingLoop()
  }

  fun selectAdsbTrack(icao24: String?) {
    _uiState.value = _uiState.value.copy(selectedAdsbIcao24 = icao24)
  }

  fun centerOnAdsbTrack(track: AdsbTrack) {
    val cur = _uiState.value
    updateViewport(
      lat = track.latitude,
      lon = track.longitude,
      zoom = cur.zoomLevel.coerceAtLeast(11.5f),
      rotation = cur.rotationDeg,
    )
  }

  private fun persistRadarAndTrafficPrefs() {
    radarPrefsSaveJob?.cancel()
    radarPrefsSaveJob = viewModelScope.launch {
      delay(350L)
      val s = _uiState.value
      prefsStore.saveRadarAndTrafficPreferences(
        dopplerSite = s.selectedDopplerSite,
        dopplerOpacity = s.dopplerOpacity,
        adsbAutoRefreshEnabled = s.adsbAutoRefreshEnabled,
      )
    }
  }

  fun refreshEonetHazards() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingEonet = true, eonetError = null) }
      satFeedRepo.fetchEonetHazards()
        .onSuccess { events ->
          _uiState.update { it.copy(eonetEvents = events, isLoadingEonet = false) }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isLoadingEonet = false, eonetError = err.message) }
        }
    }
  }

  fun refreshHawaiiTfrs() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingTfrs = true, tfrStatusNote = null) }
      airspaceRepo.fetchHawaiiTfrs()
        .onSuccess { list ->
          _uiState.update {
            it.copy(
              tfrs = list,
              isLoadingTfrs = false,
              tfrStatusNote = if (list.isEmpty()) "0 active FAA Hawaiʻi TFR JSON records returned." else "${list.size} FAA Hawaiʻi TFR(s) loaded.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isLoadingTfrs = false,
              tfrStatusNote = "FAA TFR feed unreachable (${err.message ?: "offline"}); static catalog remains active.",
            )
          }
        }
    }
  }

  fun refreshAdsbTraffic() {
    viewModelScope.launch {
      refreshAdsbTrafficInternal()
    }
  }

  private suspend fun refreshAdsbTrafficInternal() {
    if (_uiState.value.isLoadingAdsb) return
    _uiState.update { it.copy(isLoadingAdsb = true, adsbStatusNote = null) }
    adsbRepo.fetchHawaiiTraffic()
      .onSuccess { tracks ->
        _uiState.update { cur ->
          val selected = cur.selectedAdsbIcao24
          val stillExists = selected != null && tracks.any { it.icao24 == selected }
          cur.copy(
            adsbTracks = tracks,
            isLoadingAdsb = false,
            adsbLastUpdatedEpochMs = System.currentTimeMillis(),
            selectedAdsbIcao24 = if (stillExists) selected else null,
            adsbStatusNote = "${tracks.size} live ADS-B aircraft in Hawaiʻi box.",
          )
        }
      }
      .onFailure { err ->
        _uiState.update { cur ->
          cur.copy(
            isLoadingAdsb = false,
            adsbStatusNote = "OpenSky offline (${err.message ?: "network error"}).",
          )
        }
      }
  }

  fun runSunChrono(dayOfYear: Int, utcHour: Double, objectHeight: Double, shadowMeters: Double) {
    _uiState.value = _uiState.value.copy(
      sunChrono = SunChronolocationCalculator.evaluateShadow(
        dayOfYear = dayOfYear,
        utcHourDecimal = utcHour,
        objectHeightMeters = objectHeight,
        measuredShadowMeters = shadowMeters,
      ),
    )
  }

  fun runElaAudit(probeText: String) {
    _uiState.value = _uiState.value.copy(
      elaResult = ErrorLevelAnalysisEngine.analyzeByteBuffer(probeText.encodeToByteArray()),
    )
  }

  fun runBallisticEstimate(minorCm: Double, majorCm: Double, standoffM: Double, targetElevM: Double) {
    _uiState.value = _uiState.value.copy(
      ballisticEstimate = BallisticMetrologyEngine.estimateTrajectory(minorCm, majorCm, standoffM, targetElevM),
    )
  }

  fun fetchStacObservations() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoadingStac = true, stacError = null)
      stacSim.fetchPunaStacItems()
        .onSuccess { items ->
          _uiState.value = _uiState.value.copy(stacItems = items, isLoadingStac = false)
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(isLoadingStac = false, stacError = err.message)
        }
    }
  }

  fun ingestSocialPayload(rawJson: String) {
    val fb = FacebookConnectorParser.parseWebhookPayload(rawJson)
    val tg = TelegramConnectorParser.parseUpdateJson(rawJson)
    val combined = fb + tg
    val triaged = combined.map { SampleNarrativeAiRepository.triageSignal(it) }
    _uiState.value = _uiState.value.copy(
      parsedSignals = combined,
      triageResults = triaged,
    )
  }

  fun dispatchNarrativeAdvisory(endpointUrl: String, token: String, message: String, dryRun: Boolean) {
    viewModelScope.launch {
      val vault = _uiState.value.secretVaultState
      val resolvedUrl = endpointUrl.trim().ifBlank {
        vault.entryForSlot(PreWiredSecretSlot.ADVISORY_WEBHOOK_URL)?.secretValue.orEmpty()
      }
      val resolvedToken = token.trim().ifBlank {
        vault.entryForSlot(PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN)?.secretValue.orEmpty()
      }
      val result = dispatchRepo.dispatchAdvisory(resolvedUrl, resolvedToken, message, dryRun)
      _uiState.update { it.copy(dispatchResult = result) }
    }
  }

  override fun onCleared() {
    super.onCleared()
    gpsJob?.cancel()
    sensorJob?.cancel()
    adsbPollingJob?.cancel()
    audioManager.release()
  }
}

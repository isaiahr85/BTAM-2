package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CopilotUiState
import com.example.ai.GeoOsCopilotResponse
import com.example.ai.GeoOsCopilotService
import com.example.bystander.AnonymousBystanderProvider
import com.example.bystander.BystanderQueueItem
import com.example.data.DicmPhase
import com.example.data.MapPreferencesStore
import com.example.data.OrchidlandDicmData
import com.example.groundops.coop.CommandAuthority
import com.example.groundops.coop.CoopState
import com.example.groundops.coop.OpsPosture
import com.example.groundops.coop.StayBehindStateMachine
import com.example.groundops.crypto.BystanderSanitizer
import com.example.groundops.crypto.KeystorePayloadCipher
import com.example.groundops.data.GroundOpsDatabase
import com.example.groundops.data.HubInventoryCrdtEngine
import com.example.groundops.data.HubResourceSummary
import com.example.groundops.data.HubStatusRegisterEntity
import com.example.groundops.data.ResourceKey
import com.example.groundops.export.GroundOpsDataExporter
import com.example.groundops.export.GroundOpsExportResult
import com.example.groundops.proto.HazardType
import com.example.groundops.proto.HubSite
import com.example.groundops.proto.PacketEnvelope
import com.example.groundops.proto.PacketPayload
import com.example.groundops.proto.PacketPriority
import com.example.groundops.proto.RoleMode
import com.example.groundops.transport.BleGattT114Driver
import com.example.groundops.transport.EdgeSyncSummary
import com.example.groundops.transport.LocalEdgeHttpTransport
import com.example.groundops.transport.MeshtasticLoRaTransport
import com.example.groundops.transport.NearbyStoreForwardTransport
import com.example.groundops.transport.PriorityTelecomTransport
import com.example.groundops.transport.TransportManager
import com.example.groundops.transport.TransportSnapshot
import com.example.groundops.transport.UsbHostT114Driver
import com.example.watch.AiSocialScraperEngine
import com.example.watch.MultiAgencyWatchState
import com.example.watch.WatchBriefingUiState
import com.example.watch.WatchCategory
import com.example.model.AdsbTrack
import com.example.model.AirportOperationalStatus
import com.example.model.AirspaceAltitudeBand
import com.example.model.AttributionReliability
import com.example.model.BaseMapLayerType
import com.example.model.BigIslandDistrict
import com.example.model.CrossLayerCorrelation
import com.example.model.DopplerRadarProduct
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.EmergencyOperationalNode
import com.example.model.EmergencyOverlayCategory
import com.example.model.GeoOsReferenceCatalog
import com.example.model.GeospatialLayerType
import com.example.model.GoAkamaiCameraNode
import com.example.model.GoAkamaiOverlayCategory
import com.example.model.HdotCorridorIncident
import com.example.model.HdotOverlayCategory
import com.example.model.IslandRole
import com.example.model.LayerAttribution
import com.example.model.MapSplitMode
import com.example.model.MapVisualThemeMode
import com.example.model.NwsWeatherAlert
import com.example.model.OperationalDomain
import com.example.model.OperationalMapSnapshot
import com.example.model.OperationalQuadPane
import com.example.model.PlanetaryOrbitalMode
import com.example.model.PtaNoticeInfo
import com.example.model.QuadPaneCameraAndLayerState
import com.example.model.QuadPanePresets
import com.example.model.QuadPaneStateReducer
import com.example.model.Roundtable3dCatalog
import com.example.model.RouteLeg
import com.example.model.TemporalFilterWindow
import com.example.model.TfrAdvisory
import com.example.model.TrafficColorScheme
import com.example.model.TrafficLayerConfig
import com.example.model.TrafficProviderMode
import com.example.model.TrafficSeverityThreshold
import com.example.model.UserWaypoint
import com.example.model.WeatherAutomationRuleId
import com.example.model.WeatherForecastLayer
import com.example.model.WeatherWebhookEventLog
import com.example.network.DispatchResult
import com.example.network.EonetHazardEvent
import com.example.network.FacebookConnectorParser
import com.example.network.GibsPreset
import com.example.network.HawaiiAirspaceRepository
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.HawaiiEmergencyManagementCatalog
import com.example.network.HawaiiWebcamFeed
import com.example.network.HawaiiWebcamsRepository
import com.example.network.HdotGoAkamaiRepository
import com.example.network.NarrativeTriageResult
import com.example.network.NasaGibsUrlBuilder
import com.example.network.NasaSatFeedRepository
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.NwsHawaiiAlertsRepository
import com.example.network.OpenSkyAdsbRepository
import com.example.network.ParsedSocialSignal
import com.example.network.PtaAdvisoryParser
import com.example.network.SampleNarrativeAiRepository
import com.example.network.SatelliteImageryLayer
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
import com.example.model.AdsbProviderMode
import com.example.model.CountyGisOperationalLayer
import com.example.model.FemaDisasterSummary
import com.example.model.HawaiiCountyJurisdiction
import com.example.model.HawaiiNexradSite
import com.example.model.NexradProductCode
import com.example.model.NexradRadarUiState
import com.example.model.NexradRelativeTimeStep
import com.example.model.NwsGridpointSummary
import com.example.model.ProviderHealthStatus
import com.example.model.ProviderHealthTelemetry
import com.example.network.HawaiiOfficialDataAdapters
import com.example.network.MultiProviderAdsbRepository
import com.example.tools.CrossLayerCorrelationEngine
import com.example.tools.SnaGraphSnapshot
import com.example.tools.StacObservation
import com.example.tools.SunChronoEstimate
import com.example.tools.SunChronolocationCalculator
import com.example.tools.WeatherWebhookEngine
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemePosture
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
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
  COMMAND("command", "Dashboard"),
  SAT_FEED("sat_feed", "Sat Feed"),
  CATALOG("catalog", "Radar"),
  LAB("lab", "Lab"),
  INTEL("intel", "Intel"),
}

enum class CommandSubTab(val label: String) {
  ROUNDTABLE("AI Planet Hub"),
  OVERVIEW("Overview"),
  WATCH_OPS("Watch & Scraper"),
  GROUND_OPS("GroundOps HUD"),
  COMMUNITY_CARE("Care & Circles"),
  THREATS("7-Sector Threats"),
  DICM("Orchidland DICM"),
  SHIELD("Digital Shield"),
  AIRSPACE("Hawaiʻi Airspace"),
  HILO_CAM("Hilo Bay Cam"),
}

data class ForensicUiState(
  val preferencesLoaded: Boolean = false,
  val startupDisclosureAccepted: Boolean = false,
  val orbitalMode: PlanetaryOrbitalMode = PlanetaryOrbitalMode.APP_MODULES,
  val ambientOrbitEnabled: Boolean = true,
  val reducedMotionEnabled: Boolean = false,
  val lastFocusedSatelliteId: String? = null,
  val activeDestination: PrimaryDestination = PrimaryDestination.COMMAND,
  val commandSubTab: CommandSubTab = CommandSubTab.ROUNDTABLE,
  val themePosture: ThemePosture = ThemePosture.SPACE_FORCE_GALACTIC,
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
  val visualMode: MapVisualThemeMode = MapVisualThemeMode.SPACE_FORCE_ORBITAL,
  val splitMode: MapSplitMode = MapSplitMode.SINGLE,
  val quadPaneStates: Map<OperationalQuadPane, QuadPaneCameraAndLayerState> = QuadPanePresets.defaultMap(),
  val quadSyncLocked: Boolean = false,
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
  val selectedSatelliteLayer: SatelliteImageryLayer = SatelliteImageryLayer.VIIRS_SNPP,
  val selectedGoesBand: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR,
  val satelliteCacheBuster: Long = 0L,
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
    "AlohaIsaiah AI c2pa verified sensor probe buffer 1234567890".encodeToByteArray(),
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
  // Multi-Agency Watch & AI Social Scraper Desk
  val watchState: MultiAgencyWatchState = MultiAgencyWatchState(
    trafficAnomalies = AiSocialScraperEngine.buildDigitalTrafficAnomalies(
      hdotIncidents = HdotGoAkamaiRepository.defaultBigIslandCorridors(),
      adsbTracks = emptyList(),
      nwsAlerts = emptyList(),
      watchItems = emptyList(),
      loRaConnected = false,
    ),
  ),
  // GroundOps Offline-First COOP, 4-Tier Failover & CRDT Hub Ledgers
  val coopState: CoopState = CoopState(),
  val transportSnapshot: TransportSnapshot = TransportSnapshot(),
  val pendingOutboxCount: Int = 0,
  val hubInventories: List<HubResourceSummary> = emptyList(),
  val hubRegisters: List<HubStatusRegisterEntity> = emptyList(),
  val isGroundOpsCommandUnlocked: Boolean = false,
  val lastEdgeSync: EdgeSyncSummary? = null,
  val lastGroundOpsExport: GroundOpsExportResult? = null,
  // On-Device Encrypted Secret Manager Vault
  val secretVaultState: SecretVaultUiState = SecretVaultUiState(),
  // Hawaii Multi-Agency Situational Awareness Platform State
  val selectedDistrict: BigIslandDistrict = BigIslandDistrict.BIG_ISLAND_ALL,
  val hawaiiOpsModeEnabled: Boolean = true,
  val activeHdotCategories: Set<HdotOverlayCategory> = HdotOverlayCategory.entries.toSet(),
  val activeGoAkamaiCategories: Set<GoAkamaiOverlayCategory> = GoAkamaiOverlayCategory.entries.toSet(),
  val activeEmergencyCategories: Set<EmergencyOverlayCategory> = EmergencyOverlayCategory.entries.toSet(),
  val trafficConfig: TrafficLayerConfig = TrafficLayerConfig(),
  val selectedDopplerProduct: DopplerRadarProduct = DopplerRadarProduct.REFLECTIVITY,
  val selectedForecastLayer: WeatherForecastLayer = WeatherForecastLayer.NONE,
  val hdotCorridors: List<HdotCorridorIncident> = HdotGoAkamaiRepository.defaultBigIslandCorridors(),
  val goAkamaiCameras: List<GoAkamaiCameraNode> = HdotGoAkamaiRepository.defaultGoAkamaiAndHawaiiCameras(
    NwsHawaiiAlertsRepository.formatHstTime(System.currentTimeMillis()),
  ),
  val selectedCameraId: String? = null,
  val emergencyNodes: List<EmergencyOperationalNode> = HawaiiEmergencyManagementCatalog.operationalNodes,
  val airports: List<AirportOperationalStatus> = HawaiiEmergencyManagementCatalog.airports,
  val nwsAlerts: List<NwsWeatherAlert> = emptyList(),
  val isLoadingNwsAlerts: Boolean = false,
  val enabledWeatherRules: Set<WeatherAutomationRuleId> = WeatherAutomationRuleId.entries.toSet(),
  val webhookEventLogs: List<WeatherWebhookEventLog> = emptyList(),
  val weatherOpsBanner: String? = null,
  val correlations: List<CrossLayerCorrelation> = CrossLayerCorrelationEngine.correlate(
    corridors = HdotGoAkamaiRepository.defaultBigIslandCorridors(),
    weatherAlerts = emptyList(),
    tfrs = emptyList(),
    airports = HawaiiEmergencyManagementCatalog.airports,
    emergencyNodes = HawaiiEmergencyManagementCatalog.operationalNodes,
    cameras = HdotGoAkamaiRepository.defaultGoAkamaiAndHawaiiCameras("Live"),
  ),
  val layerAttributions: List<LayerAttribution> = defaultInitialAttributions(),
  val isLoadingMultiAgency: Boolean = false,
  // Official Hawaii 4-Site NEXRAD, NOAA MERGEDGC_Last_24hr, County/State GIS & Standardized API Health
  val nexradState: NexradRadarUiState = NexradRadarUiState(),
  val useMerged24hSatellite: Boolean = false,
  val mergedSatMinutesAgo: Int = 0,
  val selectedCountyJurisdiction: HawaiiCountyJurisdiction = HawaiiCountyJurisdiction.HAWAII_COUNTY,
  val countyGisLayers: List<CountyGisOperationalLayer> = HawaiiOfficialDataAdapters.defaultCountyOperationalLayers(),
  val femaDisasters: List<FemaDisasterSummary> = emptyList(),
  val nwsGridpointSummary: NwsGridpointSummary? = null,
  val adsbProviderMode: AdsbProviderMode = AdsbProviderMode.AUTO_FAILOVER,
  val providerHealthList: List<ProviderHealthTelemetry> = HawaiiOfficialDataAdapters.buildInitialProviderHealthMap(),
  val isProbingProviderHealth: Boolean = false,
)

fun defaultInitialAttributions(): List<LayerAttribution> {
  val now = System.currentTimeMillis()
  val hst = NwsHawaiiAlertsRepository.formatHstTime(now)
  return listOf(
    LayerAttribution(
      layerId = "hdot_transportation",
      layerName = "Lane Closures & Corridors",
      domain = OperationalDomain.TRANSPORTATION,
      sourceAgency = "HDOT",
      providerName = "Hawaii DOT / Statewide GIS",
      updatedEpochMs = now,
      updatedSummary = "Updated: $hst",
      refreshFrequency = "1-5 min",
      latencyMs = 42L,
      reliability = AttributionReliability.HEALTHY,
      priority = "High",
    ),
    LayerAttribution(
      layerId = "goakamai_cameras",
      layerName = "Traffic Cameras & Incidents",
      domain = OperationalDomain.TRANSPORTATION,
      sourceAgency = "GoAkamai / HDOT",
      providerName = "GoAkamai Corridor Network",
      updatedEpochMs = now,
      updatedSummary = "Updated: $hst",
      refreshFrequency = "1-3 min",
      latencyMs = 38L,
      reliability = AttributionReliability.HEALTHY,
      priority = "High",
    ),
    LayerAttribution(
      layerId = "nws_alerts_hi",
      layerName = "Hawaii Weather Alerts & Radar",
      domain = OperationalDomain.WEATHER,
      sourceAgency = "National Weather Service",
      providerName = "NWS Honolulu (HFO)",
      updatedEpochMs = now,
      updatedSummary = "Synced: $hst",
      refreshFrequency = "1-2 min",
      latencyMs = 54L,
      reliability = AttributionReliability.ACTIVE,
      priority = "Critical",
    ),
    LayerAttribution(
      layerId = "noaa_goes18_hi",
      layerName = "GOES-18 Multispectral Imagery",
      domain = OperationalDomain.SATELLITE,
      sourceAgency = "NOAA NESDIS",
      providerName = "NOAA STAR / NASA GIBS",
      updatedEpochMs = now,
      updatedSummary = "Cadence: ~10 min",
      refreshFrequency = "10 min",
      latencyMs = 68L,
      reliability = AttributionReliability.HEALTHY,
      priority = "High",
    ),
    LayerAttribution(
      layerId = "faa_opensky_airspace",
      layerName = "FAA TFRs & Live ADS-B",
      domain = OperationalDomain.AVIATION,
      sourceAgency = "FAA / OpenSky",
      providerName = "FAA TFR + OpenSky Network",
      updatedEpochMs = now,
      updatedSummary = "Auto 20s",
      refreshFrequency = "20 sec",
      latencyMs = 61L,
      reliability = AttributionReliability.HEALTHY,
      priority = "High",
    ),
    LayerAttribution(
      layerId = "hiema_civil_defense",
      layerName = "Evacuation Zones & Shelters",
      domain = OperationalDomain.EMERGENCY,
      sourceAgency = "HI-EMA / Civil Defense",
      providerName = "Hawaiʻi County Civil Defense",
      updatedEpochMs = now,
      updatedSummary = "Watch Level 1",
      refreshFrequency = "5 min",
      latencyMs = 31L,
      reliability = AttributionReliability.HEALTHY,
      priority = "Critical",
    ),
  )
}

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

  val hasWeatherWebhookUrl: Boolean
    get() = entryForSlot(PreWiredSecretSlot.WEATHER_WEBHOOK_RELAY_URL)?.secretValue?.isNotBlank() == true ||
      hasAdvisoryWebhookUrl

  val hasGoogleMapsApiKey: Boolean
    get() = entryForSlot(PreWiredSecretSlot.GOOGLE_MAPS_API_KEY)?.secretValue?.isNotBlank() == true

  val hasAdsbExchangeApiKey: Boolean
    get() = entryForSlot(PreWiredSecretSlot.ADSB_EXCHANGE_API_KEY)?.secretValue?.isNotBlank() == true
}

class ForensicViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsStore by lazy { MapPreferencesStore(application) }
  private val satFeedRepo by lazy { NasaSatFeedRepository() }
  private val airspaceRepo by lazy { HawaiiAirspaceRepository() }
  private val webcamsRepo by lazy { HawaiiWebcamsRepository() }
  private val adsbRepo by lazy { OpenSkyAdsbRepository() }
  private val multiAdsbRepo by lazy { MultiProviderAdsbRepository(adsbRepo) }
  private val officialAdapters by lazy { HawaiiOfficialDataAdapters() }
  private val nwsAlertsRepo by lazy { NwsHawaiiAlertsRepository() }
  private val hdotRepo by lazy { HdotGoAkamaiRepository() }
  private val stacSim by lazy { AiVectorSimulator() }
  private val dispatchRepo by lazy { SocialDispatchRepository() }
  private val locationTracker by lazy { DeviceLocationTracker(application) }
  private val orientationTracker by lazy { DeviceOrientationFusionTracker(application) }
  private val tilePrefetcher by lazy { PredictiveTilePrefetcher() }
  private val geoVault by lazy { EncryptedGeoVault(application) }
  private val secretVault by lazy { LocalSecretVault(application) }
  private val copilotService by lazy { GeoOsCopilotService() }
  private val groundOpsDb by lazy { GroundOpsDatabase.getInstance(application) }
  private val groundOpsCipher by lazy { KeystorePayloadCipher(application) }
  private val crdtEngine by lazy {
    HubInventoryCrdtEngine(
      db = groundOpsDb,
      dao = groundOpsDb.crdtLedgerDao(),
      localActorId = "PUNA-FOB-40",
    )
  }
  private val stayBehindMachine by lazy { StayBehindStateMachine() }
  private val localEdgeTransport by lazy {
    LocalEdgeHttpTransport(
      edgeBaseUrlProvider = {
        _uiState.value.secretVaultState
          .entryForSlot(PreWiredSecretSlot.EDGE_HUB_SYNC_URL)
          ?.secretValue
      },
    )
  }
  private val priorityTelecomTransport by lazy { PriorityTelecomTransport(application) }
  private val meshtasticLoRaTransport by lazy {
    MeshtasticLoRaTransport(
      usbDriver = UsbHostT114Driver(application),
      bleDriver = BleGattT114Driver(),
    )
  }
  private val nearbyStoreForwardTransport by lazy { NearbyStoreForwardTransport() }
  private val transportManager by lazy {
    TransportManager(
      transports = listOf(
        localEdgeTransport,
        priorityTelecomTransport,
        meshtasticLoRaTransport,
        nearbyStoreForwardTransport,
      ),
      outboxDao = groundOpsDb.outboxDao(),
      hazardLogDao = groundOpsDb.hazardLogDao(),
      cipher = groundOpsCipher,
      loRaTransport = meshtasticLoRaTransport,
      nearbyTransport = nearbyStoreForwardTransport,
    )
  }
  val audioManager = AccessibilityAudioManager(application)

  private val _uiState = MutableStateFlow(
    ForensicUiState(webcams = webcamsRepo.officialStillCams),
  )
  val uiState: StateFlow<ForensicUiState> = _uiState.asStateFlow()
  val audioState: StateFlow<AudioPlaybackState> = audioManager.state

  private var gpsJob: Job? = null
  private var sensorJob: Job? = null
  private var adsbPollingJob: Job? = null
  private var nexradLoopJob: Job? = null
  private var viewportSaveJob: Job? = null
  private var radarPrefsSaveJob: Job? = null

  init {
    viewModelScope.launch {
      val saved = withContext(Dispatchers.IO) {
        SharedHttpClient.configureDiskCache(application.cacheDir)
        prefsStore.settingsFlow.first()
      }
      val validSavedFocus = saved.lastFocusedSatelliteId?.takeIf { id ->
        Roundtable3dCatalog.nodesForMode(saved.orbitalMode).any { it.id == id }
      }
      _uiState.update { state ->
        state.copy(
          preferencesLoaded = true,
          startupDisclosureAccepted = state.startupDisclosureAccepted || saved.startupDisclosureAccepted,
          orbitalMode = saved.orbitalMode,
          ambientOrbitEnabled = saved.ambientOrbitEnabled && !saved.reducedMotionEnabled,
          reducedMotionEnabled = saved.reducedMotionEnabled,
          lastFocusedSatelliteId = validSavedFocus,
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
          trafficConfig = state.trafficConfig.copy(
            enabled = saved.trafficEnabled,
            opacity = saved.trafficOpacity,
            colorScheme = runCatching { TrafficColorScheme.valueOf(saved.trafficColorSchemeName) }
              .getOrDefault(TrafficColorScheme.CLASSIC),
            severityThreshold = runCatching { TrafficSeverityThreshold.valueOf(saved.trafficSeverityThresholdName) }
              .getOrDefault(TrafficSeverityThreshold.ALL),
            updateFrequencySec = saved.trafficUpdateFreqSec,
          ),
        )
      }
    }
    loadEncryptedSecretVault()
    initGroundOpsSubsystem()
  }

  private fun initGroundOpsSubsystem() {
    // Launch GroundOps database, crypto, COOP state machine, and transport collectors off the
    // main thread so lazy initialization never stalls initial SurfaceSyncGroup frame rendering.
    viewModelScope.launch(Dispatchers.IO) {
      crdtEngine.seedBaselineIfEmpty()
      transportManager.refreshLinkTelemetry(stayBehindMachine.state.value.posture)
    }
    viewModelScope.launch(Dispatchers.IO) {
      stayBehindMachine.state.collect { coop ->
        _uiState.update { it.copy(coopState = coop) }
        transportManager.refreshLinkTelemetry(coop.posture)
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      transportManager.snapshot.collect { snap ->
        _uiState.update { cur ->
          val anomalies = AiSocialScraperEngine.buildDigitalTrafficAnomalies(
            hdotIncidents = cur.hdotCorridors,
            adsbTracks = cur.adsbTracks,
            nwsAlerts = cur.nwsAlerts,
            watchItems = cur.watchState.scrapedItems,
            loRaConnected = snap.loRaConnected,
          )
          cur.copy(
            transportSnapshot = snap,
            watchState = cur.watchState.copy(trafficAnomalies = anomalies),
          )
        }
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      groundOpsDb.outboxDao().observePendingCount().collect { count ->
        _uiState.update { it.copy(pendingOutboxCount = count) }
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      groundOpsDb.crdtLedgerDao().observeAllHubInventories().collect { summaries ->
        _uiState.update { it.copy(hubInventories = summaries) }
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      groundOpsDb.crdtLedgerDao().observeAllRegisters().collect { regs ->
        _uiState.update { it.copy(hubRegisters = regs) }
      }
    }
  }

  private fun syncRuntimeRelayFromEntries(entries: List<SecretEntry>) {
    val relayUrl = entries
      .firstOrNull { it.slotKey == PreWiredSecretSlot.ANONYMOUS_RELAY_BASE_URL.slotKey }
      ?.secretValue
    AnonymousBystanderProvider.updateRuntimeRelayUrl(relayUrl)
    val hasMapsKey = entries
      .firstOrNull { it.slotKey == PreWiredSecretSlot.GOOGLE_MAPS_API_KEY.slotKey }
      ?.secretValue?.isNotBlank() == true
    val nextProvider = if (hasMapsKey) {
      TrafficProviderMode.GOOGLE_TRAFFIC_ENHANCED
    } else {
      TrafficProviderMode.HDOT_GOAKAMAI_LIVE
    }
    _uiState.update { state ->
      if (state.trafficConfig.providerMode == nextProvider) state
      else state.copy(trafficConfig = state.trafficConfig.copy(providerMode = nextProvider))
    }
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
      EmblemSitemapSpoke.WATCH_DESK -> {
        _uiState.value = _uiState.value.copy(
          activeDestination = PrimaryDestination.COMMAND,
          commandSubTab = CommandSubTab.WATCH_OPS,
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

  fun acceptStartupDisclosure() {
    _uiState.update { it.copy(startupDisclosureAccepted = true) }
    viewModelScope.launch {
      prefsStore.saveStartupDisclosureAccepted(true)
    }
  }

  fun setOrbitalMode(mode: PlanetaryOrbitalMode) {
    _uiState.update { cur ->
      val focusStillValid = cur.lastFocusedSatelliteId?.takeIf { id ->
        Roundtable3dCatalog.nodesForMode(mode).any { it.id == id }
      }
      cur.copy(orbitalMode = mode, lastFocusedSatelliteId = focusStillValid)
    }
    persistDashboardPrefs()
  }

  fun setAmbientOrbitEnabled(enabled: Boolean) {
    _uiState.update { cur ->
      cur.copy(ambientOrbitEnabled = enabled && !cur.reducedMotionEnabled)
    }
    persistDashboardPrefs()
  }

  fun setReducedMotionEnabled(enabled: Boolean) {
    _uiState.update { cur ->
      cur.copy(
        reducedMotionEnabled = enabled,
        ambientOrbitEnabled = if (enabled) false else cur.ambientOrbitEnabled,
      )
    }
    persistDashboardPrefs()
  }

  fun setLastFocusedSatelliteId(nodeId: String?) {
    if (_uiState.value.lastFocusedSatelliteId == nodeId) return
    _uiState.update { it.copy(lastFocusedSatelliteId = nodeId) }
    persistDashboardPrefs()
  }

  private fun persistDashboardPrefs() {
    val s = _uiState.value
    viewModelScope.launch {
      prefsStore.saveDashboardPreferences(
        orbitalMode = s.orbitalMode,
        ambientOrbitEnabled = s.ambientOrbitEnabled,
        reducedMotionEnabled = s.reducedMotionEnabled,
        lastFocusedSatelliteId = s.lastFocusedSatelliteId,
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
      ThemePosture.SPACE_FORCE_GALACTIC -> ThemePosture.OLED_TACTICAL
      ThemePosture.OLED_TACTICAL -> ThemePosture.WARM_LIGHT
      ThemePosture.WARM_LIGHT -> ThemePosture.VOLCANIC_DARK
      ThemePosture.VOLCANIC_DARK -> ThemePosture.SPACE_FORCE_GALACTIC
      ThemePosture.SYSTEM -> ThemePosture.SPACE_FORCE_GALACTIC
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
    _uiState.update { cur ->
      cur.copy(
        isFullScreenMap = enabled,
        isFullScreenRoundtable = if (enabled) false else cur.isFullScreenRoundtable,
        isMapHudVisible = true,
        isControlsCollapsed = if (!enabled) false else cur.isControlsCollapsed,
        arModeEnabled = if (!enabled) false else cur.arModeEnabled,
        nexradState = if (!enabled) cur.nexradState.copy(isLoopPlaying = false) else cur.nexradState,
      )
    }
    if (enabled) {
      startSensorFusion()
      syncAdsbPollingLoop()
      refreshMultiAgencyOperations()
    } else {
      stopSensorFusion()
      stopAdsbPollingLoop()
      stopNexradLoopPlayback()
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
      _uiState.update { it.copy(copilotState = CopilotUiState.Streaming("Connecting to Gemini...", 0)) }
      copilotService.runCopilotQuery(
        operatorPrompt = prompt,
        mapContextJson = contextJson,
        onProgress = { label, chars ->
          _uiState.update { it.copy(copilotState = CopilotUiState.Streaming(label, chars)) }
        },
      ).onSuccess { response ->
        _uiState.update { it.copy(copilotState = CopilotUiState.Success(response)) }
      }.onFailure { err ->
        _uiState.update {
          it.copy(copilotState = CopilotUiState.Error(err.message ?: "Unable to reach Firebase AI Logic."))
        }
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
    var enabling = false
    _uiState.update { cur ->
      enabling = layer !in cur.activeLayers
      val next = if (enabling) cur.activeLayers + layer else cur.activeLayers - layer
      cur.copy(
        activeLayers = next,
        selectedAdsbIcao24 = if (layer == GeospatialLayerType.ADSB_TRAFFIC && !enabling) {
          null
        } else {
          cur.selectedAdsbIcao24
        },
        nexradState = if (layer == GeospatialLayerType.DOPPLER_RADAR && !enabling) {
          cur.nexradState.copy(isLoopPlaying = false)
        } else {
          cur.nexradState
        },
      )
    }
    persistDisplayPrefs()
    if (layer == GeospatialLayerType.DOPPLER_RADAR && !enabling) {
      stopNexradLoopPlayback()
    }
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
      try {
        locationTracker.observeLocationFixes().collect { fix ->
          _uiState.update { cur ->
            cur.copy(
              deviceFix = fix,
              geofenceAlerts = GeofenceEvaluator.evaluate(fix.latitude, fix.longitude),
            )
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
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
      try {
        orientationTracker.observeOrientation().collect { sample ->
          _uiState.update { it.copy(sensorSample = sample) }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        // Sensor unavailable on device/emulator; remain gracefully idle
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
          _uiState.update { it.copy(vaultStatus = status) }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(vaultStatus = VaultOperationStatus(false, false, err.message ?: "Vault encryption failed."))
          }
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

  // ---------------------------------------------------------------------------
  // Multi-Agency Watch Desk, AI Social Scraper & Zero-PII Bystander Triage
  // ---------------------------------------------------------------------------

  fun selectWatchCategory(category: WatchCategory?) {
    _uiState.update { cur ->
      cur.copy(watchState = cur.watchState.copy(selectedCategory = category))
    }
  }

  fun scrapeLiveSocialFeeds(customFeedUrl: String? = null) {
    viewModelScope.launch {
      _uiState.update { cur ->
        cur.copy(
          watchState = cur.watchState.copy(
            isScraping = true,
            lastScrapeSummary = "Scraping public Hawaiʻi Mastodon, NWS, and custom feeds...",
          ),
        )
      }
      val outcome = AiSocialScraperEngine.scrapeLivePublicFeeds(customFeedUrl = customFeedUrl)
      _uiState.update { cur ->
        val merged = (outcome.items + cur.watchState.scrapedItems)
          .distinctBy { it.headline.lowercase(Locale.US) }
          .sortedByDescending { it.riskScore }
          .take(40)
        val anomalies = AiSocialScraperEngine.buildDigitalTrafficAnomalies(
          hdotIncidents = cur.hdotCorridors,
          adsbTracks = cur.adsbTracks,
          nwsAlerts = cur.nwsAlerts,
          watchItems = merged,
          loRaConnected = cur.transportSnapshot.loRaConnected,
        )
        val convergences = AiSocialScraperEngine.extractConvergencePoints(merged)
        cur.copy(
          watchState = cur.watchState.copy(
            scrapedItems = merged,
            trafficAnomalies = anomalies,
            convergencePoints = convergences,
            isScraping = false,
            lastScrapeSummary = outcome.statusMessage,
            lastScrapeEpochMs = System.currentTimeMillis(),
          ),
        )
      }
    }
  }

  fun ingestSocialPayloadToWatch(rawPayload: String) {
    val parsed = AiSocialScraperEngine.parseGenericFeedOrWebhook(rawPayload)
    if (parsed.isEmpty()) return
    _uiState.update { cur ->
      val merged = (parsed + cur.watchState.scrapedItems)
        .distinctBy { it.headline.lowercase(Locale.US) }
        .sortedByDescending { it.riskScore }
        .take(40)
      val anomalies = AiSocialScraperEngine.buildDigitalTrafficAnomalies(
        hdotIncidents = cur.hdotCorridors,
        adsbTracks = cur.adsbTracks,
        nwsAlerts = cur.nwsAlerts,
        watchItems = merged,
        loRaConnected = cur.transportSnapshot.loRaConnected,
      )
      val convergences = AiSocialScraperEngine.extractConvergencePoints(merged)
      cur.copy(
        watchState = cur.watchState.copy(
          scrapedItems = merged,
          trafficAnomalies = anomalies,
          convergencePoints = convergences,
          lastScrapeSummary = "Ingested ${parsed.size} item(s) from operator webhook / manual stream.",
          lastScrapeEpochMs = System.currentTimeMillis(),
        ),
      )
    }
  }

  fun runMultiAgencyWatchBriefing() {
    val cur = _uiState.value
    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          watchState = state.watchState.copy(
            briefingState = WatchBriefingUiState.Streaming("Connecting to Gemini Watch Analyst...", 0),
          ),
        )
      }
      copilotService.runMultiAgencyWatchBriefing(
        coopPostureLabel = "${cur.coopState.posture.name} (${cur.coopState.authority.label})",
        scrapedItems = cur.watchState.scrapedItems,
        trafficAnomalies = cur.watchState.trafficAnomalies,
        onProgress = { label, chars ->
          _uiState.update { state ->
            state.copy(
              watchState = state.watchState.copy(
                briefingState = WatchBriefingUiState.Streaming(label, chars),
              ),
            )
          }
        },
      ).onSuccess { (briefing, modelUsed) ->
        _uiState.update { state ->
          state.copy(
            watchState = state.watchState.copy(
              briefingState = WatchBriefingUiState.Success(briefing, modelUsed),
            ),
          )
        }
      }.onFailure { err ->
        _uiState.update { state ->
          state.copy(
            watchState = state.watchState.copy(
              briefingState = WatchBriefingUiState.Error(err.message ?: "Unable to reach Firebase AI Logic."),
            ),
          )
        }
      }
    }
  }

  fun promoteAnonymousReportToWatch(item: BystanderQueueItem) {
    val watchItem = AiSocialScraperEngine.fromAnonymousBystander(item.payload)
    _uiState.update { cur ->
      val merged = (listOf(watchItem) + cur.watchState.scrapedItems).distinctBy { it.id }.take(40)
      val anomalies = AiSocialScraperEngine.buildDigitalTrafficAnomalies(
        hdotIncidents = cur.hdotCorridors,
        adsbTracks = cur.adsbTracks,
        nwsAlerts = cur.nwsAlerts,
        watchItems = merged,
        loRaConnected = cur.transportSnapshot.loRaConnected,
      )
      val convergences = AiSocialScraperEngine.extractConvergencePoints(merged)
      cur.copy(
        watchState = cur.watchState.copy(
          scrapedItems = merged,
          trafficAnomalies = anomalies,
          convergencePoints = convergences,
          lastScrapeSummary = "Promoted zero-PII bystander report (${item.payload.receiptHashSha256.take(8)}) into Multi-Agency Watch Feed.",
        ),
      )
    }
    AnonymousBystanderProvider.previewTransport.markPromotedToWatch(item.payload.receiptHashSha256)
  }

  fun sendWatchDeskQuestionToBystander(receiptHash: String, question: String) {
    AnonymousBystanderProvider.previewTransport.postWatchDeskQuestion(receiptHash, question)
  }

  // ---------------------------------------------------------------------------
  // GroundOps COOP, 4-Tier Failover, CRDT Hub Ledgers & GeoJSON/CSV Export
  // ---------------------------------------------------------------------------

  fun setGroundOpsCommandUnlocked(unlocked: Boolean) {
    _uiState.update { it.copy(isGroundOpsCommandUnlocked = unlocked) }
  }

  fun selectActiveFobSite(site: HubSite) {
    stayBehindMachine.selectActiveFobSite(site)
  }

  fun submitLoraBystanderHazard(
    hazardType: HazardType,
    severity: Int,
    rawNote: String,
  ) {
    val s = _uiState.value
    val lat = s.deviceFix?.latitude ?: s.centerLat
    val lon = s.deviceFix?.longitude ?: s.centerLon
    val envelope = BystanderSanitizer.buildAnonymousHazardEnvelope(
      hazardType = hazardType,
      rawLat = lat,
      rawLon = lon,
      severity = severity,
      rawNote = rawNote,
    )
    viewModelScope.launch {
      transportManager.dispatch(envelope, stayBehindMachine.state.value.posture)
    }
  }

  fun recordHubInventoryDelta(site: HubSite, resource: ResourceKey, delta: Long) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        crdtEngine.recordDelta(site, resource, delta)
      }
    }
  }

  fun triggerGroundOpsSos() {
    val s = _uiState.value
    val lat = s.deviceFix?.latitude ?: s.centerLat
    val lon = s.deviceFix?.longitude ?: s.centerLon
    val sosEnvelope = PacketEnvelope(
      createdEpochSec = System.currentTimeMillis() / 1000L,
      roleMode = RoleMode.ROLE_SECTOR_COMMAND,
      priority = PacketPriority.PRIORITY_LIFE_SAFETY_SOS,
      senderCallsign = s.coopState.designatedLeadCallsign,
      payload = PacketPayload.HazardReport(
        hazardType = HazardType.HAZARD_CRITICAL_INFRA_WATCH,
        latE5 = (lat * 100_000.0).toInt(),
        lonE5 = (lon * 100_000.0).toInt(),
        severity = 5,
        rssiDbm = 0,
        shortNote = "SOS ${s.coopState.activeFobSite.displayName}",
      ),
    )
    viewModelScope.launch {
      transportManager.dispatch(sosEnvelope, stayBehindMachine.state.value.posture)
    }
  }

  fun escalateCoopPosture(targetPosture: OpsPosture, reason: String) {
    stayBehindMachine.escalatePosture(targetPosture, reason)
  }

  fun verifySignedStandDownToGreen() {
    val cur = stayBehindMachine.state.value
    val nextSeq = cur.lastAuthoritySequenceNum + 1L
    val signedToken = stayBehindMachine.verifier.signAuthorityToken(
      sequenceNum = nextSeq,
      targetPostureCode = OpsPosture.GREEN.code,
      authorityCode = CommandAuthority.COUNTY_CENTRALIZED.code,
      activeFobSite = cur.activeFobSite,
      designatedLeadCallsign = cur.designatedLeadCallsign,
      reason = "Verified Civil Defense & Sector Lead stand-down to GREEN",
    )
    stayBehindMachine.applySignedAuthorityToken(signedToken)
  }

  fun flushGroundOpsOutbox() {
    viewModelScope.launch {
      transportManager.flushPendingOutbox(stayBehindMachine.state.value.posture)
    }
  }

  fun syncWithLocalEdgeHub() {
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        val counters = groundOpsDb.crdtLedgerDao().getCounterDeltasSince(0L)
        val registers = groundOpsDb.crdtLedgerDao().getRegisterDeltasSince(0L)
        val hazards = groundOpsDb.hazardLogDao().getAllHazards()
        localEdgeTransport.syncBidirectionalCrdt(
          sinceEpochMs = 0L,
          counters = counters,
          registers = registers,
          hazards = hazards,
          crdtEngine = crdtEngine,
        )
      }
      _uiState.update { it.copy(lastEdgeSync = result) }
      transportManager.refreshLinkTelemetry(stayBehindMachine.state.value.posture)
    }
  }

  fun exportGroundOpsGeoJson() {
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        val hazards = groundOpsDb.hazardLogDao().getAllHazards()
        GroundOpsDataExporter.writeGeoJsonToAppExports(getApplication(), hazards)
      }
      _uiState.update { it.copy(lastGroundOpsExport = result) }
    }
  }

  fun exportGroundOpsCsv() {
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        val summaries = _uiState.value.hubInventories
        GroundOpsDataExporter.writeInventoriesCsvToAppExports(getApplication(), summaries)
      }
      _uiState.update { it.copy(lastGroundOpsExport = result) }
    }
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

  fun resetGibsDateToLatest() {
    _uiState.value = _uiState.value.copy(
      selectedGibsDate = NasaGibsUrlBuilder.defaultIsoDate(),
      satelliteCacheBuster = System.currentTimeMillis(),
    )
  }

  fun selectSatelliteLayer(layer: SatelliteImageryLayer) {
    _uiState.update {
      it.copy(
        selectedSatelliteLayer = layer,
        satelliteCacheBuster = System.currentTimeMillis(),
      )
    }
  }

  fun selectGoesBand(band: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) {
    _uiState.update {
      it.copy(
        selectedGoesBand = band,
        satelliteCacheBuster = System.currentTimeMillis(),
      )
    }
  }

  fun refreshSatelliteImagery() {
    _uiState.update { it.copy(satelliteCacheBuster = System.currentTimeMillis()) }
  }

  fun selectDopplerSite(site: HawaiiDopplerUrlBuilder.RadarSite) {
    _uiState.update {
      it.copy(
        selectedDopplerSite = site,
        dopplerCacheBuster = System.currentTimeMillis(),
      )
    }
    persistRadarAndTrafficPrefs()
  }

  fun setDopplerOpacity(opacity: Float) {
    _uiState.update { it.copy(dopplerOpacity = opacity.coerceIn(0.2f, 0.95f)) }
    persistRadarAndTrafficPrefs()
  }

  fun refreshDopplerRadar() {
    _uiState.update { it.copy(dopplerCacheBuster = System.currentTimeMillis()) }
  }

  fun toggleAdsbAutoRefresh() {
    _uiState.update { it.copy(adsbAutoRefreshEnabled = !it.adsbAutoRefreshEnabled) }
    persistRadarAndTrafficPrefs()
    syncAdsbPollingLoop()
  }

  fun selectAdsbTrack(icao24: String?) {
    _uiState.update { it.copy(selectedAdsbIcao24 = icao24) }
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
    val curState = _uiState.value
    val adsbxKey = curState.secretVaultState
      .entryForSlot(PreWiredSecretSlot.ADSB_EXCHANGE_API_KEY)
      ?.secretValue
    _uiState.update { it.copy(isLoadingAdsb = true, adsbStatusNote = null) }
    val (res, telemetry) = multiAdsbRepo.fetchWithFailover(
      mode = curState.adsbProviderMode,
      adsbExchangeApiKey = adsbxKey,
    )
    res
      .onSuccess { tracks ->
        _uiState.update { cur ->
          val selected = cur.selectedAdsbIcao24
          val stillExists = selected != null && tracks.any { it.icao24 == selected }
          cur.copy(
            adsbTracks = tracks,
            isLoadingAdsb = false,
            adsbLastUpdatedEpochMs = System.currentTimeMillis(),
            selectedAdsbIcao24 = if (stillExists) selected else null,
            adsbStatusNote = "${tracks.size} live ADS-B aircraft (${tracks.firstOrNull()?.sourceProvider ?: "OpenSky"}).",
            providerHealthList = mergeProviderHealth(cur.providerHealthList, listOf(telemetry)),
          )
        }
      }
      .onFailure { err ->
        _uiState.update { cur ->
          cur.copy(
            isLoadingAdsb = false,
            adsbStatusNote = "ADS-B offline (${err.message ?: "network error"}).",
            providerHealthList = mergeProviderHealth(cur.providerHealthList, listOf(telemetry)),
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
      _uiState.update { it.copy(isLoadingStac = true, stacError = null) }
      stacSim.fetchPunaStacItems()
        .onSuccess { items ->
          _uiState.update { it.copy(stacItems = items, isLoadingStac = false) }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isLoadingStac = false, stacError = err.message) }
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

  // ---------------------------------------------------------------------------
  // Hawaii Multi-Agency Situational Awareness Operations
  // ---------------------------------------------------------------------------

  fun selectBigIslandDistrict(district: BigIslandDistrict) {
    _uiState.update { it.copy(selectedDistrict = district) }
    updateViewport(
      lat = district.centerLat,
      lon = district.centerLon,
      zoom = district.defaultZoom,
      rotation = 0f,
    )
  }

  fun activateHawaiiIslandOpsMode() {
    val opsLayers = setOf(
      GeospatialLayerType.SATELLITE_GIBS,
      GeospatialLayerType.TOPO_TERRAIN,
      GeospatialLayerType.DOPPLER_RADAR,
      GeospatialLayerType.AIRSPACE_ZONES,
      GeospatialLayerType.ADSB_TRAFFIC,
      GeospatialLayerType.GEOFENCES,
      GeospatialLayerType.WEBCAM_MARKERS,
      GeospatialLayerType.MISSION_EMERGENCY,
      GeospatialLayerType.MISSION_HAZARDS,
    )
    _uiState.update { cur ->
      cur.copy(
        hawaiiOpsModeEnabled = true,
        selectedDistrict = BigIslandDistrict.BIG_ISLAND_ALL,
        activeLayers = opsLayers,
        activeHdotCategories = HdotOverlayCategory.entries.toSet(),
        activeGoAkamaiCategories = GoAkamaiOverlayCategory.entries.toSet(),
        activeEmergencyCategories = EmergencyOverlayCategory.entries.toSet(),
        trafficConfig = cur.trafficConfig.copy(enabled = true),
        weatherOpsBanner = "Hawaiʻi Island Operations Mode armed: Traffic, Doppler, GOES-18, HDOT, FAA & Flood Monitoring active.",
      )
    }
    updateViewport(
      lat = BigIslandDistrict.BIG_ISLAND_ALL.centerLat,
      lon = BigIslandDistrict.BIG_ISLAND_ALL.centerLon,
      zoom = BigIslandDistrict.BIG_ISLAND_ALL.defaultZoom,
      rotation = 0f,
    )
    persistDisplayPrefs()
    refreshMultiAgencyOperations()
  }

  fun toggleQuadCommandView() {
    val next = if (_uiState.value.splitMode == MapSplitMode.QUAD_TACTICAL) {
      MapSplitMode.SINGLE
    } else {
      MapSplitMode.QUAD_TACTICAL
    }
    setSplitMode(next)
  }

  fun toggleQuadSyncLock() {
    _uiState.update { cur ->
      cur.copy(quadSyncLocked = !cur.quadSyncLocked)
    }
  }

  fun updateQuadPaneViewport(
    pane: OperationalQuadPane,
    lat: Double,
    lon: Double,
    zoom: Float,
    rotation: Float,
  ) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updateViewport(
          states = cur.quadPaneStates,
          pane = pane,
          lat = lat,
          lon = lon,
          zoom = zoom,
          rotation = rotation,
          syncLocked = cur.quadSyncLocked,
        ),
      )
    }
  }

  fun zoomQuadPane(pane: OperationalQuadPane, deltaZoom: Float) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.zoomPane(
          states = cur.quadPaneStates,
          pane = pane,
          deltaZoom = deltaZoom,
          syncLocked = cur.quadSyncLocked,
        ),
      )
    }
  }

  fun syncOtherQuadPanesTo(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.syncAllCamerasToPane(cur.quadPaneStates, pane),
      )
    }
  }

  fun resetQuadPane(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.resetPane(cur.quadPaneStates, pane),
      )
    }
  }

  fun resetAllQuadPanes() {
    _uiState.update { cur ->
      cur.copy(quadPaneStates = QuadPaneStateReducer.resetAllPanes())
    }
  }

  fun setQuadPaneBaseLayer(pane: OperationalQuadPane, baseLayer: BaseMapLayerType) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(baseLayer = baseLayer)
        },
      )
    }
  }

  fun toggleQuadPaneLayer(pane: OperationalQuadPane, layer: GeospatialLayerType) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.toggleLayer(cur.quadPaneStates, pane, layer),
      )
    }
  }

  fun setQuadPaneSatelliteLayer(pane: OperationalQuadPane, layer: SatelliteImageryLayer) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(
            selectedSatelliteLayer = layer,
            activeLayers = state.activeLayers + GeospatialLayerType.SATELLITE_GIBS,
          )
        },
      )
    }
  }

  fun setQuadPaneGoesBand(pane: OperationalQuadPane, band: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(
            selectedSatelliteLayer = SatelliteImageryLayer.NOAA_GOES_WEST_VIS,
            selectedGoesBand = band,
            useMerged24hSatellite = false,
            activeLayers = state.activeLayers + GeospatialLayerType.SATELLITE_GIBS,
          )
        },
      )
    }
  }

  fun setQuadPaneUseMerged24hSatellite(pane: OperationalQuadPane, enabled: Boolean) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(
            useMerged24hSatellite = enabled,
            activeLayers = if (enabled) state.activeLayers + GeospatialLayerType.SATELLITE_GIBS else state.activeLayers,
          )
        },
      )
    }
  }

  fun setQuadPaneDopplerProduct(pane: OperationalQuadPane, product: DopplerRadarProduct) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(
            selectedDopplerProduct = product,
            activeLayers = state.activeLayers + GeospatialLayerType.DOPPLER_RADAR,
          )
        },
      )
    }
  }

  fun setQuadPaneNexradProduct(pane: OperationalQuadPane, product: NexradProductCode) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(
            nexradProductCode = product,
            activeLayers = state.activeLayers + GeospatialLayerType.DOPPLER_RADAR,
          )
        },
      )
    }
  }

  fun toggleQuadPaneNexradSite(pane: OperationalQuadPane, site: HawaiiNexradSite) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.toggleNexradSite(cur.quadPaneStates, pane, site),
      )
    }
  }

  fun toggleQuadPaneTraffic(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(trafficEnabled = !state.trafficEnabled)
        },
      )
    }
  }

  fun toggleQuadPaneEmergencyNodes(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(showEmergencyNodes = !state.showEmergencyNodes)
        },
      )
    }
  }

  fun toggleQuadPaneAirports(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(showAirports = !state.showAirports)
        },
      )
    }
  }

  fun toggleQuadPaneNwsAlerts(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(showNwsAlerts = !state.showNwsAlerts)
        },
      )
    }
  }

  fun toggleQuadPaneGoAkamaiCameras(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      cur.copy(
        quadPaneStates = QuadPaneStateReducer.updatePane(cur.quadPaneStates, pane) { state ->
          state.copy(showGoAkamaiCameras = !state.showGoAkamaiCameras)
        },
      )
    }
  }

  fun expandQuadPane(pane: OperationalQuadPane) {
    _uiState.update { cur ->
      val paneState = QuadPaneStateReducer.stateFor(cur.quadPaneStates, pane)
      cur.copy(
        splitMode = MapSplitMode.SINGLE,
        centerLat = paneState.centerLat,
        centerLon = paneState.centerLon,
        zoomLevel = paneState.zoomLevel,
        rotationDeg = paneState.rotationDeg,
        baseLayer = paneState.baseLayer,
        activeLayers = paneState.activeLayers,
        selectedSatelliteLayer = paneState.selectedSatelliteLayer,
        selectedGoesBand = paneState.selectedGoesBand,
        useMerged24hSatellite = paneState.useMerged24hSatellite,
        selectedDopplerProduct = paneState.selectedDopplerProduct,
        nexradState = cur.nexradState.copy(
          enabledSites = paneState.nexradEnabledSites,
          selectedProduct = paneState.nexradProductCode,
        ),
        trafficConfig = cur.trafficConfig.copy(enabled = paneState.trafficEnabled),
        geofenceAlerts = GeofenceEvaluator.evaluate(paneState.centerLat, paneState.centerLon),
      )
    }
    persistDisplayPrefs()
    syncAdsbPollingLoop()
  }

  fun toggleHdotCategory(category: HdotOverlayCategory) {
    _uiState.update { cur ->
      val next = if (category in cur.activeHdotCategories) {
        cur.activeHdotCategories - category
      } else {
        cur.activeHdotCategories + category
      }
      cur.copy(activeHdotCategories = next)
    }
  }

  fun toggleGoAkamaiCategory(category: GoAkamaiOverlayCategory) {
    _uiState.update { cur ->
      val next = if (category in cur.activeGoAkamaiCategories) {
        cur.activeGoAkamaiCategories - category
      } else {
        cur.activeGoAkamaiCategories + category
      }
      cur.copy(activeGoAkamaiCategories = next)
    }
  }

  fun toggleEmergencyCategory(category: EmergencyOverlayCategory) {
    _uiState.update { cur ->
      val next = if (category in cur.activeEmergencyCategories) {
        cur.activeEmergencyCategories - category
      } else {
        cur.activeEmergencyCategories + category
      }
      cur.copy(activeEmergencyCategories = next)
    }
  }

  fun updateTrafficConfig(config: TrafficLayerConfig) {
    _uiState.update { it.copy(trafficConfig = config) }
    viewModelScope.launch {
      prefsStore.saveTrafficLayerPreferences(
        enabled = config.enabled,
        opacity = config.opacity,
        colorSchemeName = config.colorScheme.name,
        severityThresholdName = config.severityThreshold.name,
        updateFrequencySec = config.updateFrequencySec,
      )
    }
  }

  fun selectCamera(cameraId: String?) {
    _uiState.update { it.copy(selectedCameraId = cameraId) }
  }

  fun selectDopplerProduct(product: DopplerRadarProduct) {
    _uiState.update {
      it.copy(
        selectedDopplerProduct = product,
        dopplerCacheBuster = System.currentTimeMillis(),
      )
    }
  }

  fun selectForecastLayer(layer: WeatherForecastLayer) {
    _uiState.update {
      it.copy(
        selectedForecastLayer = layer,
        dopplerCacheBuster = System.currentTimeMillis(),
      )
    }
  }

  fun toggleWeatherAutomationRule(ruleId: WeatherAutomationRuleId) {
    _uiState.update { cur ->
      val next = if (ruleId in cur.enabledWeatherRules) {
        cur.enabledWeatherRules - ruleId
      } else {
        cur.enabledWeatherRules + ruleId
      }
      cur.copy(enabledWeatherRules = next)
    }
  }

  fun clearWeatherOpsBanner() {
    _uiState.update { it.copy(weatherOpsBanner = null) }
  }

  fun triggerWeatherRuleDrill(ruleId: WeatherAutomationRuleId) {
    val drillAlert = WeatherWebhookEngine.buildRuleDrillAlert(ruleId)
    val cur = _uiState.value
    val mergedAlerts = listOf(drillAlert) + cur.nwsAlerts.filterNot { it.isSimulatedDrill && it.category == drillAlert.category }
    applyWeatherAlertsAndRunEngine(mergedAlerts, allowAutoZoom = true)
  }

  fun refreshMultiAgencyOperations() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingMultiAgency = true, isLoadingNwsAlerts = true) }

      val hdotDeferred = launch {
        hdotRepo.fetchTransportationSnapshot()
          .onSuccess { res ->
            _uiState.update { cur ->
              val updatedAttr = mergeAttributions(cur.layerAttributions, res.attributions)
              val nextCorr = CrossLayerCorrelationEngine.correlate(
                corridors = res.incidents,
                weatherAlerts = cur.nwsAlerts,
                tfrs = cur.tfrs,
                airports = cur.airports,
                emergencyNodes = cur.emergencyNodes,
                cameras = res.cameras,
              )
              cur.copy(
                hdotCorridors = res.incidents,
                goAkamaiCameras = res.cameras,
                layerAttributions = updatedAttr,
                correlations = nextCorr,
              )
            }
          }
      }

      val nwsDeferred = launch {
        nwsAlertsRepo.fetchActiveHawaiiAlerts()
          .onSuccess { res ->
            _uiState.update { cur ->
              cur.copy(
                isLoadingNwsAlerts = false,
                layerAttributions = mergeAttributions(cur.layerAttributions, listOf(res.attribution)),
              )
            }
            val existingDrills = _uiState.value.nwsAlerts.filter { it.isSimulatedDrill }
            val combined = res.alerts + existingDrills
            applyWeatherAlertsAndRunEngine(combined, allowAutoZoom = false)
          }
          .onFailure {
            _uiState.update { cur ->
              val degraded = LayerAttribution(
                layerId = "nws_alerts_hi",
                layerName = "NWS Hawaii Alerts (Retry)",
                domain = OperationalDomain.WEATHER,
                sourceAgency = "National Weather Service",
                providerName = "NWS Honolulu (HFO) API",
                updatedEpochMs = System.currentTimeMillis(),
                updatedSummary = "Offline · Cached schema",
                refreshFrequency = "1-2 min",
                latencyMs = 0L,
                reliability = AttributionReliability.DEGRADED,
                priority = "Critical",
              )
              cur.copy(
                isLoadingNwsAlerts = false,
                layerAttributions = mergeAttributions(cur.layerAttributions, listOf(degraded)),
              )
            }
          }
      }

      hdotDeferred.join()
      nwsDeferred.join()
      _uiState.update { it.copy(isLoadingMultiAgency = false) }
    }
  }

  private fun applyWeatherAlertsAndRunEngine(
    alerts: List<NwsWeatherAlert>,
    allowAutoZoom: Boolean,
  ) {
    val cur = _uiState.value
    val plan = WeatherWebhookEngine.processAlertsThroughPipeline(
      alerts = alerts,
      enabledRules = cur.enabledWeatherRules,
      cameras = cur.goAkamaiCameras,
      outboundWebhookConfigured = cur.secretVaultState.hasWeatherWebhookUrl,
    )
    val nextCorrelations = CrossLayerCorrelationEngine.correlate(
      corridors = cur.hdotCorridors,
      weatherAlerts = alerts,
      tfrs = cur.tfrs,
      airports = cur.airports,
      emergencyNodes = cur.emergencyNodes,
      cameras = cur.goAkamaiCameras,
    )
    _uiState.update { state ->
      state.copy(
        nwsAlerts = alerts,
        activeLayers = state.activeLayers + plan.layersToEnable,
        activeHdotCategories = state.activeHdotCategories + plan.hdotCategoriesToHighlight,
        trafficConfig = if (plan.enableTrafficOverlay) state.trafficConfig.copy(enabled = true) else state.trafficConfig,
        webhookEventLogs = (plan.eventLogs + state.webhookEventLogs).distinctBy { it.id }.take(25),
        weatherOpsBanner = plan.operatorBannerMessage ?: state.weatherOpsBanner,
        selectedCameraId = if (allowAutoZoom && plan.surfacedCameraIds.isNotEmpty()) {
          plan.surfacedCameraIds.first()
        } else {
          state.selectedCameraId
        },
        correlations = nextCorrelations,
      )
    }
    if (allowAutoZoom && plan.focusCoordinates != null) {
      val (lat, lon, zoom) = plan.focusCoordinates
      updateViewport(lat, lon, zoom, 0f)
    }
    // Dispatch optional custom outbound webhook if operator configured a URL in Secret Vault
    val latestLog = plan.eventLogs.firstOrNull()
    val vault = _uiState.value.secretVaultState
    val webhookUrl = vault.entryForSlot(PreWiredSecretSlot.WEATHER_WEBHOOK_RELAY_URL)?.secretValue
      ?.takeIf { it.isNotBlank() }
      ?: vault.entryForSlot(PreWiredSecretSlot.ADVISORY_WEBHOOK_URL)?.secretValue?.takeIf { it.isNotBlank() }
    val token = vault.entryForSlot(PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN)?.secretValue
    if (latestLog != null && !webhookUrl.isNullOrBlank()) {
      viewModelScope.launch {
        val dispatchRes = WeatherWebhookEngine.dispatchCustomWeatherWebhook(webhookUrl, token, latestLog)
        val statusText = dispatchRes.fold(
          onSuccess = { it },
          onFailure = { "Relay error: ${it.message ?: "unreachable"}" },
        )
        _uiState.update { state ->
          state.copy(
            webhookEventLogs = state.webhookEventLogs.map { item ->
              if (item.id == latestLog.id) item.copy(outboundWebhookStatus = statusText) else item
            },
          )
        }
      }
    }
  }

  // ---------------------------------------------------------------------------
  // Official 4-Site Hawaii NEXRAD, MERGEDGC_Last_24hr, County/State GIS & Health
  // ---------------------------------------------------------------------------

  fun toggleNexradSite(site: HawaiiNexradSite) {
    _uiState.update { cur ->
      val current = cur.nexradState.enabledSites
      val next = if (site in current && current.size > 1) current - site else current + site
      cur.copy(nexradState = cur.nexradState.copy(enabledSites = next))
    }
  }

  fun selectNexradProduct(product: NexradProductCode) {
    _uiState.update { cur ->
      val nextHealth = cur.providerHealthList.map { h ->
        if (h.source == "IEM-RIDGE") h.copy(productCode = product.code) else h
      }
      cur.copy(
        nexradState = cur.nexradState.copy(selectedProduct = product),
        providerHealthList = nextHealth,
      )
    }
  }

  fun selectNexradTimeStep(step: NexradRelativeTimeStep) {
    _uiState.update { cur ->
      cur.copy(nexradState = cur.nexradState.copy(selectedTimeStep = step))
    }
  }

  fun toggleNexradLoopPlayback() {
    val shouldPlay = !_uiState.value.nexradState.isLoopPlaying
    nexradLoopJob?.cancel()
    _uiState.update { cur ->
      cur.copy(nexradState = cur.nexradState.copy(isLoopPlaying = shouldPlay))
    }
    if (shouldPlay) {
      nexradLoopJob = viewModelScope.launch {
        while (true) {
          delay(900L)
          _uiState.update { cur ->
            if (!cur.nexradState.isLoopPlaying) return@update cur
            cur.copy(
              nexradState = cur.nexradState.copy(
                selectedTimeStep = cur.nexradState.selectedTimeStep.nextLoopStep(),
              ),
            )
          }
        }
      }
    }
  }

  private fun stopNexradLoopPlayback() {
    nexradLoopJob?.cancel()
    nexradLoopJob = null
  }

  fun setUseMerged24hSatellite(enabled: Boolean) {
    _uiState.update { it.copy(useMerged24hSatellite = enabled) }
  }

  fun setMergedSatMinutesAgo(minutesAgo: Int) {
    val snapped = ((minutesAgo.coerceIn(0, 24 * 60) + 7) / 15) * 15
    _uiState.update { it.copy(mergedSatMinutesAgo = snapped, useMerged24hSatellite = true) }
  }

  fun selectCountyJurisdiction(jurisdiction: HawaiiCountyJurisdiction) {
    _uiState.update { cur ->
      val updatedLayers = cur.countyGisLayers.map { layer ->
        if (layer.jurisdiction == jurisdiction) layer.copy(enabled = true) else layer
      }
      cur.copy(
        selectedCountyJurisdiction = jurisdiction,
        countyGisLayers = updatedLayers,
      )
    }
    updateViewport(
      lat = jurisdiction.defaultLat,
      lon = jurisdiction.defaultLon,
      zoom = jurisdiction.defaultZoom,
      rotation = 0f,
    )
  }

  fun toggleCountyGisLayer(layerId: String) {
    _uiState.update { cur ->
      cur.copy(
        countyGisLayers = cur.countyGisLayers.map { l ->
          if (l.id == layerId) l.copy(enabled = !l.enabled) else l
        },
      )
    }
  }

  fun selectAdsbProviderMode(mode: AdsbProviderMode) {
    _uiState.update { it.copy(adsbProviderMode = mode) }
    refreshAdsbTraffic()
  }

  fun runLiveOfficialApiHealthProbe() {
    if (_uiState.value.isProbingProviderHealth) return
    viewModelScope.launch {
      _uiState.update { it.copy(isProbingProviderHealth = true) }
      val nowHst = NwsHawaiiAlertsRepository.formatHstTime(System.currentTimeMillis())

      val radarJob = launch {
        val (stationMap, radarApiHealth) = officialAdapters.fetchAllFourNexradStationStatuses()
        val (storms, iemHealth) = officialAdapters.fetchIemStormAttributes()
        val anyOp = stationMap.values.any { it.status == ProviderHealthStatus.OPERATIONAL }
        _uiState.update { cur ->
          cur.copy(
            nexradState = cur.nexradState.copy(
              stationStatuses = stationMap,
              stormAttributes = storms,
              lastRefreshedHst = nowHst,
              fallbackToGoesIrActive = !anyOp,
            ),
            providerHealthList = mergeProviderHealth(cur.providerHealthList, listOf(radarApiHealth, iemHealth)),
          )
        }
      }

      val satJob = launch {
        val satHealthList = officialAdapters.probeSatelliteEndpointsHealth()
        _uiState.update { cur ->
          cur.copy(providerHealthList = mergeProviderHealth(cur.providerHealthList, satHealthList))
        }
      }

      val gisJob = launch {
        val (updatedLayers, countyHealth, stateHealth) = officialAdapters.probeHawaiiCountyAndStateGis(
          _uiState.value.countyGisLayers,
        )
        val (disasters, femaHealth) = officialAdapters.fetchOpenFemaHawaiiDisasters()
        val grid = officialAdapters.fetchNwsGridpointSummary(_uiState.value.centerLat, _uiState.value.centerLon)
        _uiState.update { cur ->
          cur.copy(
            countyGisLayers = updatedLayers,
            femaDisasters = disasters.ifEmpty { cur.femaDisasters },
            nwsGridpointSummary = grid ?: cur.nwsGridpointSummary,
            providerHealthList = mergeProviderHealth(
              cur.providerHealthList,
              listOf(countyHealth, stateHealth, femaHealth),
            ),
          )
        }
      }

      radarJob.join()
      satJob.join()
      gisJob.join()
      _uiState.update { it.copy(isProbingProviderHealth = false) }
    }
  }

  private fun mergeProviderHealth(
    existing: List<ProviderHealthTelemetry>,
    updates: List<ProviderHealthTelemetry>,
  ): List<ProviderHealthTelemetry> {
    val map = existing.associateBy { it.source }.toMutableMap()
    updates.forEach { map[it.source] = it }
    return map.values.toList()
  }

  private fun mergeAttributions(
    existing: List<LayerAttribution>,
    updates: List<LayerAttribution>,
  ): List<LayerAttribution> {
    val map = existing.associateBy { it.layerId }.toMutableMap()
    updates.forEach { map[it.layerId] = it }
    return map.values.toList()
  }

  override fun onCleared() {
    super.onCleared()
    gpsJob?.cancel()
    sensorJob?.cancel()
    adsbPollingJob?.cancel()
    nexradLoopJob?.cancel()
    audioManager.release()
  }
}

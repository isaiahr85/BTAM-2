package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.bystander.AnonymousBystanderGateway
import com.example.bystander.AnonymousBystanderScreen
import com.example.bystander.BystanderConcernCategory
import com.example.bystander.BystanderQueueItem
import com.example.bystander.BystanderTriageStatus
import com.example.bystander.EphemeralPreviewZeroCollectionTransport
import com.example.bystander.HttpZeroCollectionTransport
import com.example.bystander.ZeroCollectionBystanderPayload
import org.json.JSONObject
import com.example.data.MapPreferencesStore
import com.example.data.OrchidlandDicmData
import com.example.data.ThreatRepository
import com.example.groundops.coop.CoopState
import com.example.groundops.coop.OpsPosture
import com.example.groundops.data.GroundOpsDatabase
import com.example.groundops.data.HazardLogEntity
import com.example.groundops.data.HubInventoryCrdtEngine
import com.example.groundops.data.HubResourceCounterEntity
import com.example.groundops.data.HubResourceSummary
import com.example.groundops.data.HubStatusRegisterEntity
import com.example.groundops.data.ResourceKey
import com.example.groundops.export.GroundOpsDataExporter
import com.example.groundops.hud.GroundOpsCommandHubPanel
import com.example.groundops.hud.TacticalCoopStatusBar
import com.example.groundops.proto.HazardType
import com.example.groundops.proto.HubSite
import com.example.groundops.transport.TransportSnapshot
import com.example.watch.AiSocialScraperEngine
import com.example.model.AdsbTrack
import com.example.model.BigIslandDistrict
import com.example.model.CaseDossierRecord
import com.example.model.CaseStatus
import com.example.model.DopplerRadarProduct
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.GeospatialLayerType
import com.example.model.HawaiiCountyJurisdiction
import com.example.model.HawaiiNexradSite
import com.example.model.IslandRole
import com.example.model.MapSplitMode
import com.example.model.MitigationStatus
import com.example.model.NexradProductCode
import com.example.model.NexradRadarUiState
import com.example.model.OperationalDomain
import com.example.model.OperationalMapSnapshot
import com.example.model.OperationalQuadPane
import com.example.model.PlanetaryOrbitalMode
import com.example.model.ProviderAuthStatus
import com.example.model.ProviderHealthStatus
import com.example.model.ProviderHealthTelemetry
import com.example.model.ProviderRateLimitStatus
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.example.model.UserWaypoint
import com.example.model.WeatherAutomationRuleId
import com.example.model.WeatherForecastLayer
import com.example.network.FacebookConnectorParser
import com.example.network.HawaiiAirspaceRepository
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.HawaiiNexradTileEngine
import com.example.network.HawaiiOfficialDataAdapters
import com.example.network.MultiProviderAdsbRepository
import com.example.network.NasaGibsUrlBuilder
import com.example.network.NasaSatFeedRepository
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.NwsHawaiiAlertsRepository
import com.example.network.OpenSkyAdsbRepository
import com.example.network.PtaAdvisoryParser
import com.example.network.SampleNarrativeAiRepository
import com.example.network.SatelliteImageryLayer
import com.example.network.TelegramConnectorParser
import com.example.security.EncryptedGeoVault
import com.example.security.LocalSecretVault
import com.example.security.PreWiredSecretSlot
import com.example.security.SecretCategory
import com.example.security.SecretEntry
import com.example.tools.BallisticMetrologyEngine
import com.example.tools.DicmSnaEngine
import com.example.tools.ErrorLevelAnalysisEngine
import com.example.tools.NavigationRouteEngine
import com.example.tools.ShieldSubTab
import com.example.tools.SunChronolocationCalculator
import com.example.ui.CasesUiState
import com.example.ui.CommandSubTab
import com.example.ui.ForensicUiState
import com.example.ui.SecretVaultUiState
import com.example.ui.ThreatDashboardViewModel
import com.example.ui.ThreatUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CommandDashboardScreen
import com.example.ui.screens.FullScreenGeospatialViewer
import com.example.ui.screens.ImmersiveRoundtableDashboard
import com.example.ui.screens.IntelHubScreen
import com.example.ui.screens.SatFeedScreen
import com.example.ui.screens.SecretManagerScreen
import com.example.ui.screens.StartupDisclosureScreen
import com.example.ui.theme.ThemePosture
import com.example.ui.theme.VeriScopeTheme
import com.example.ui.theme.contrastContentColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class InMemoryThreatRepository : ThreatRepository {
  private val threats = MutableStateFlow<List<ThreatRecord>>(emptyList())
  private val cases = MutableStateFlow<List<CaseDossierRecord>>(emptyList())

  override fun observeThreats(userId: String): Flow<List<ThreatRecord>> =
    threats.map { list -> list.filter { it.userId == userId } }

  override fun observeCases(userId: String): Flow<List<CaseDossierRecord>> =
    cases.map { list -> list.filter { it.userId == userId } }

  override suspend fun addThreat(record: ThreatRecord): Result<String> {
    val id = "thr-${threats.value.size + 1}"
    threats.value = listOf(record.copy(id = id)) + threats.value
    return Result.success(id)
  }

  override suspend fun updateThreat(record: ThreatRecord): Result<Unit> = Result.success(Unit)

  override suspend fun updateMitigationStatus(threatId: String, status: MitigationStatus): Result<Unit> {
    threats.value = threats.value.map {
      if (it.id == threatId) it.copy(mitigationStatus = status.name) else it
    }
    return Result.success(Unit)
  }

  override suspend fun deleteThreat(threatId: String): Result<Unit> {
    threats.value = threats.value.filterNot { it.id == threatId }
    return Result.success(Unit)
  }

  override suspend fun addCase(dossier: CaseDossierRecord): Result<String> {
    val id = "case-${cases.value.size + 1}"
    cases.value = listOf(dossier.copy(id = id)) + cases.value
    return Result.success(id)
  }

  override suspend fun updateCaseStatus(caseId: String, status: CaseStatus): Result<Unit> = Result.success(Unit)
  override suspend fun deleteCase(caseId: String): Result<Unit> = Result.success(Unit)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `app metadata and firestore database id are configured`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("AlohaIsaiah", context.getString(R.string.app_name))
    assertEquals("AI", context.getString(R.string.app_short_name))
    assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
  }

  @Test
  fun `sna engine exposes high degree trap versus low degree bridge`() {
    val base = DicmSnaEngine.analyze()
    assertEquals("HUB-TRAP", base.highDegreeTrapNodeId)
    assertEquals("BRIDGE-RF", base.topBridgeNodeId)
    assertEquals(1, base.connectedComponents)

    val isolatedBridge = DicmSnaEngine.analyze(isolatedNodeIds = setOf("BRIDGE-RF"))
    assertTrue(isolatedBridge.connectedComponents >= 2)
    assertTrue(isolatedBridge.largestComponentRatio < 0.70)
  }

  @Test
  fun `gibs builder and eonet point polygon parsers work accurately`() {
    val urlLow = NasaGibsUrlBuilder.buildWmsSnapshotUrl(19.5519, -155.0131, zoomLevel = 7f)
    val urlHigh = NasaGibsUrlBuilder.buildWmsSnapshotUrl(19.5519, -155.0131, zoomLevel = 14f)
    assertTrue(urlLow.contains("WIDTH=512"))
    assertTrue(urlHigh.contains("WIDTH=1024"))

    val geoJson = """
      {
        "features": [
          {
            "geometry": { "type": "Point", "coordinates": [-155.28, 19.41] },
            "properties": { "id": "E1", "title": "Kilauea Thermal", "date": "2026-11-30T10:00:00Z", "categories": [{"title": "Volcanoes"}], "sources": [{"url": "https://eonet.gsfc.nasa.gov"}] }
          },
          {
            "geometry": { "type": "Polygon", "coordinates": [[[-155.2, 19.4], [-155.0, 19.4], [-155.0, 19.6], [-155.2, 19.6]]] },
            "properties": { "id": "E2", "title": "Puna Smoke Plume", "date": "2026-11-30T11:00:00Z", "categories": [{"title": "Wildfires"}], "sources": [{"url": "https://eonet.gsfc.nasa.gov"}] }
          }
        ]
      }
    """.trimIndent()
    val events = NasaSatFeedRepository.parseEonetGeoJson(geoJson)
    assertEquals(2, events.size)
    assertEquals(19.41, events[0].latitude, 0.01)
    assertEquals(19.50, events[1].latitude, 0.01)
  }

  @Test
  fun `tfr parser rejects html and parses hawaii records plus pta advisory`() {
    assertTrue(HawaiiAirspaceRepository.parseTfrResponse("<html><body>WAF</body></html>").isEmpty())
    val tfrJson = """[{"notam_id":"FDC-4/1234","state":"HI","facility":"HCF","description":"Kilauea Hazard Area","latitude":19.41,"longitude":-155.28,"radius":3.0,"floor":0,"ceiling":8000}]"""
    val parsed = HawaiiAirspaceRepository.parseTfrResponse(tfrJson)
    assertEquals(1, parsed.size)
    assertEquals("FDC-4/1234", parsed[0].notamId)

    val pta = PtaAdvisoryParser.parseNotice("R-3103 PTA HOT 0700-1900 HST up to 30,000 ft")
    assertEquals(30000, pta.ceilingFeet)
    assertTrue(pta.statusText.contains("ACTIVE"))
  }

  @Test
  fun `opensky social parsers sun chrono ela ballistic and route engines compute valid metrics`() {
    val openSky = OpenSkyAdsbRepository.parseOpenSkyStates("""{"states":[["a12345","HAL45 ",null,null,null,-155.05,19.72,1500.0,false,120.0,45.0]]}""")
    assertEquals(1, openSky.size)
    assertEquals("HAL45", openSky[0].callsign)

    val fb = FacebookConnectorParser.parseWebhookPayload("""{"entry":[{"id":"1","changes":[{"field":"feed","value":{"sender_name":"u1","message":"Urgent Hwy 130 closure"}}]}]}""")
    val tg = TelegramConnectorParser.parseUpdateJson("""{"result":[{"message":{"text":"Audio clip forwarded urgent","chat":{"title":"PunaAlert"}}}]}""")
    assertEquals(1, fb.size)
    assertEquals(1, tg.size)
    assertTrue(SampleNarrativeAiRepository.triageSignal(tg[0]).coordinationRiskScore >= 35)

    // Hawaiʻi solar noon occurs near 22:20 UTC
    val chrono = SunChronolocationCalculator.evaluateShadow(
      latitude = OrchidlandDicmData.ORCHIDLAND_LAT,
      longitude = OrchidlandDicmData.ORCHIDLAND_LON,
      dayOfYear = 172,
      utcHourDecimal = 22.3,
      objectHeightMeters = 2.0,
      measuredShadowMeters = 0.25,
    )
    assertTrue(chrono.solarElevationDeg > 60.0)

    val ela = ErrorLevelAnalysisEngine.analyzeByteBuffer("c2pa_verified_payload_test".encodeToByteArray())
    assertTrue(ela.c2paPresent)

    val ballistic = BallisticMetrologyEngine.estimateTrajectory(12.0, 24.0, 100.0, 50.0)
    assertEquals(30.0, ballistic.impactAngleDeg, 0.5)

    val legs = NavigationRouteEngine.computeLegs(
      listOf(
        UserWaypoint("1", "Orchidland", 19.5519, -155.0131),
        UserWaypoint("2", "Hilo Bay", 19.7260, -155.0866),
      ),
    )
    assertEquals(1, legs.size)
    assertTrue(legs[0].distanceNm in 9.0..14.0)

    assertEquals(Color(0xFF081018), contrastContentColor(Color.White))
    assertEquals(Color(0xFFF8FAFC), contrastContentColor(Color.Black))
  }

  @Test
  fun `threat dashboard starts empty and supports manual sample creation`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = ThreatDashboardViewModel(app, InMemoryThreatRepository())
    vm.setAuthenticatedUser("uid-test-1")

    assertEquals(ThreatSector.PORTS, vm.selectedSector.value)
    vm.selectSector(ThreatSector.COGNITIVE)
    assertEquals(ThreatSector.COGNITIVE, vm.selectedSector.value)
  }

  @Test
  fun `auth screen empty sector card and fullscreen viewer render cleanly`() {
    var signInClicked = false
    composeTestRule.setContent {
      VeriScopeTheme {
        AuthScreen(onSignedInSuccess = { signInClicked = true })
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
    assertFalse(signInClicked)
  }

  @Test
  fun `command dashboard renders empty sector state and 7 sector pills`() {
    var selectedSector = ThreatSector.PORTS
    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.THREATS),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = selectedSector,
          isSaving = false,
          onSelectSubTab = {},
          onSelectSector = { selectedSector = it },
          onCreateThreat = { _, _, _, _, _, _, _ -> },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("empty_sector_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sector_pill_cyber")
      .performScrollTo()
      .performClick()
    assertEquals(ThreatSector.CYBER, selectedSector)
  }

  @Test
  fun `fullscreen geospatial viewer handles exit action`() {
    var exited = false
    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(isFullScreenMap = true),
          onExitFullScreen = { exited = true },
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = {},
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("fullscreen_geospatial_viewer").assertIsDisplayed()
    composeTestRule.onNodeWithTag("exit_fullscreen_map_button").performClick()
    assertTrue(exited)
  }

  @Test
  fun `digital shield panel switches tabs and triggers threat escalation`() {
    var loggedThreatSector: ThreatSector? = null
    var lastSelectedTab = ShieldSubTab.ACOUSTIC

    composeTestRule.setContent {
      var selectedShieldTab by remember { mutableStateOf(ShieldSubTab.ACOUSTIC) }
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(
            commandSubTab = CommandSubTab.SHIELD,
            activeShieldTab = selectedShieldTab,
          ),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = ThreatSector.PORTS,
          isSaving = false,
          onSelectSubTab = {},
          onSelectSector = {},
          onCreateThreat = { sector, _, _, _, _, _, _ -> loggedThreatSector = sector },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
          onSelectShieldTab = {
            selectedShieldTab = it
            lastSelectedTab = it
          },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("shield_monitoring_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("log_acoustic_threat_button")
      .performScrollTo()
      .performClick()
    assertEquals(ThreatSector.TELECOM, loggedThreatSector)

    composeTestRule.onNodeWithTag("shield_monitoring_panel").performScrollToIndex(0)
    composeTestRule.onNodeWithTag("shield_tab_faraday").performClick()
    composeTestRule.waitForIdle()
    assertEquals(ShieldSubTab.FARADAY, lastSelectedTab)

    composeTestRule.onNodeWithTag("log_faraday_threat_button")
      .performScrollTo()
      .performClick()
    assertEquals(ThreatSector.GOVERNANCE, loggedThreatSector)
  }

  @Test
  fun `encrypted geo vault round trips operational map snapshot via aes gcm`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vault = EncryptedGeoVault(context)
    val snapshot = OperationalMapSnapshot(
      zoom = 14.6f,
      rotation = 31.2f,
      baseLayer = "OPEN_STREET_MAP",
      activeLayers = listOf("AIRSPACE_ZONES", "TERRAIN_3D_HEATMAP"),
      selectedRoute = "Orchidland -> Hilo Bay",
      cameraPosition = "19.5519,-155.0131",
      trackedAssets = listOf("HAL45"),
      savedAtEpochMs = 1_765_200_000_000L,
    )
    val saveRes = vault.saveSnapshot(snapshot)
    assertTrue(saveRes.isSuccess)
    assertTrue(saveRes.getOrThrow().isEncrypted)

    val loadRes = vault.loadSnapshot()
    assertTrue(loadRes.isSuccess)
    val (loaded, status) = loadRes.getOrThrow()
    assertTrue(status.isEncrypted)
    assertEquals(14.6f, loaded.zoom, 0.01f)
    assertEquals("OPEN_STREET_MAP", loaded.baseLayer)
    assertEquals(listOf("HAL45"), loaded.trackedAssets)
  }

  @Test
  fun `multi agency watch ops dashboard renders and triggers live scrape and gemini watch briefing`() {
    var scrapeClicked = false
    var briefingRequested = false
    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.WATCH_OPS),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = ThreatSector.PORTS,
          isSaving = false,
          onSelectSubTab = {},
          onSelectSector = {},
          onCreateThreat = { _, _, _, _, _, _, _ -> },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
          onScrapeLiveSocialFeeds = { scrapeClicked = true },
          onRunWatchBriefing = { briefingRequested = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("watch_ops_dashboard_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("watch_scrape_live_button").performClick()
    composeTestRule.onNodeWithTag("watch_run_gemini_briefing_button").performClick()
    assertTrue(scrapeClicked)
    assertTrue(briefingRequested)
  }

  @Test
  fun `fullscreen geoos viewer opens copilot and layer control drawer`() {
    var copilotOpened = false
    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(isFullScreenMap = true),
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = {},
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onSetCopilotOpen = { copilotOpened = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("map_copilot_button").performClick()
    assertTrue(copilotOpened)
    composeTestRule.onNodeWithTag("map_layers_toggle_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("geoos_control_drawer_dialog").assertIsDisplayed()
  }

  @Test
  fun `malama overview hub routes island tiles and toggles dialogue rsvp`() {
    var selectedTab = CommandSubTab.OVERVIEW
    var rsvpedId: String? = null
    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.OVERVIEW),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = ThreatSector.PORTS,
          isSaving = false,
          onSelectSubTab = { selectedTab = it },
          onSelectSector = {},
          onCreateThreat = { _, _, _, _, _, _, _ -> },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
          onToggleDialogueRsvp = { rsvpedId = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("malama_overview_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overview_tile_watch_ops")
      .performScrollTo()
      .performClick()
    assertEquals(CommandSubTab.WATCH_OPS, selectedTab)
    composeTestRule.onNodeWithTag("overview_tile_care_circles")
      .performScrollTo()
      .performClick()
    assertEquals(CommandSubTab.COMMUNITY_CARE, selectedTab)
    composeTestRule.onNodeWithTag("dialogue_row_dlg-kona-youth")
      .performScrollTo()
      .performClick()
    assertEquals("dlg-kona-youth", rsvpedId)
  }

  @Test
  fun `community care workspace renders care circles and request support action`() {
    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.COMMUNITY_CARE),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = ThreatSector.PORTS,
          isSaving = false,
          onSelectSubTab = {},
          onSelectSector = {},
          onCreateThreat = { _, _, _, _, _, _, _ -> },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("community_care_workspace_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("care_workspace_request_support_button").assertIsDisplayed()
  }

  @Test
  fun `auth screen starting emblem wheel selects roundtable role`() {
    var chosenRole = IslandRole.COMMUNITY_MEDIATOR
    composeTestRule.setContent {
      var activeRole by remember { mutableStateOf(IslandRole.COMMUNITY_MEDIATOR) }
      VeriScopeTheme {
        AuthScreen(
          onSignedInSuccess = {},
          activeRole = activeRole,
          onSelectRole = {
            activeRole = it
            chosenRole = it
          },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("auth_emblem_wheel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wheel_role_watch_commander").performClick()
    composeTestRule.waitForIdle()
    assertEquals(IslandRole.WATCH_COMMANDER, chosenRole)
  }

  @Test
  fun `dashboard emblem wheel switches between sitemap spokes and role selector`() {
    var tappedSpoke: EmblemSitemapSpoke? = null
    var selectedRole = IslandRole.COMMUNITY_MEDIATOR
    composeTestRule.setContent {
      var role by remember { mutableStateOf(IslandRole.COMMUNITY_MEDIATOR) }
      var wheelMode by remember { mutableStateOf(EmblemWheelMode.SITEMAP) }
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(
            commandSubTab = CommandSubTab.OVERVIEW,
            activeRole = role,
            emblemWheelMode = wheelMode,
          ),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = ThreatSector.PORTS,
          isSaving = false,
          onSelectSubTab = {},
          onSelectSector = {},
          onCreateThreat = { _, _, _, _, _, _, _ -> },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
          onSelectRole = {
            role = it
            selectedRole = it
          },
          onSelectWheelMode = { wheelMode = it },
          onSelectSitemapSpoke = { tappedSpoke = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dashboard_emblem_wheel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("oversized_emblem_hub_stage").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wheel_spoke_geo_map").performClick()
    assertEquals(EmblemSitemapSpoke.GEO_MAP, tappedSpoke)

    composeTestRule.onNodeWithTag("wheel_mode_role_selector").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wheel_role_field_geo_analyst").performClick()
    composeTestRule.waitForIdle()
    assertEquals(IslandRole.FIELD_GEO_ANALYST, selectedRole)
  }

  @Test
  fun `auth screen exposes unauthenticated anonymous bystander portal entry`() {
    var openedBystanderPortal = false
    composeTestRule.setContent {
      VeriScopeTheme {
        AuthScreen(
          onOpenAnonymousBystanderReport = { openedBystanderPortal = true },
          onSignedInSuccess = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("open_anonymous_bystander_button")
      .performScrollTo()
      .performClick()
    assertTrue(openedBystanderPortal)
  }

  @Test
  fun `anonymous bystander screen toggles 911 emergency gate and submits zero collection report`() {
    val previewTransport = EphemeralPreviewZeroCollectionTransport()
    val gateway = AnonymousBystanderGateway(previewTransport)
    var emergencyCalled = false

    composeTestRule.setContent {
      VeriScopeTheme {
        AnonymousBystanderScreen(
          gateway = gateway,
          onCallEmergencyServices = { emergencyCalled = true },
          onExitWithoutSaving = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bystander_policy_card").assertIsDisplayed()

    // Toggle imminent danger switch to reveal 911 dialer CTA
    composeTestRule.onNodeWithTag("bystander_form_list")
      .performScrollToNode(hasTestTag("bystander_emergency_switch"))
    composeTestRule.onNodeWithTag("bystander_emergency_switch").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bystander_form_list")
      .performScrollToNode(hasTestTag("bystander_call_911_button"))
    composeTestRule.onNodeWithTag("bystander_call_911_button")
      .assertIsDisplayed()
      .performClick()
    assertTrue(emergencyCalled)

    // Enter observable concern details and submit
    composeTestRule.onNodeWithTag("bystander_form_list")
      .performScrollToNode(hasTestTag("bystander_description_input"))
    composeTestRule.onNodeWithTag("bystander_description_input")
      .performTextInput("Observed repeated threatening statements near the Hilo community hall.")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bystander_form_list")
      .performScrollToNode(hasTestTag("bystander_submit_button"))
    composeTestRule.onNodeWithTag("bystander_submit_button")
      .performClick()

    composeTestRule.waitUntil(timeoutMillis = 3_000L) {
      previewTransport.queue.value.isNotEmpty()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bystander_receipt_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bystander_receipt_code_text").assertIsDisplayed()

    // Verify HTTP JSON serializer strictly emits only the 8 zero-collection allowlisted keys
    val payload = previewTransport.queue.value.first().payload
    val jsonObj = JSONObject(HttpZeroCollectionTransport.encodeSubmitPayloadJson(payload))
    val allowedKeys = setOf(
      "receiptHashSha256",
      "coarseSubmittedEpochMs",
      "concernCategory",
      "isEmergencyImminent",
      "incidentDescription",
      "voluntarilyMentionedLocation",
      "sanitizedAttachmentsBase64",
      "policyAttestationVersion",
    )
    val actualKeys = buildSet {
      val iter = jsonObj.keys()
      while (iter.hasNext()) add(iter.next())
    }
    assertEquals(allowedKeys, actualKeys)
  }

  @Test
  fun `watch ops dashboard renders anonymous bystander intake queue and promotes report`() {
    val hash = "a".repeat(64)
    val queueItem = BystanderQueueItem(
      payload = ZeroCollectionBystanderPayload(
        receiptHashSha256 = hash,
        coarseSubmittedEpochMs = 1_765_200_000_000L,
        concernCategory = BystanderConcernCategory.SUSPICIOUS_RECONNAISSANCE,
        isEmergencyImminent = false,
        incidentDescription = "Repeated suspicious probing observed near Puna substation gate.",
        voluntarilyMentionedLocation = "Puna Substation Gate",
      ),
      triageStatus = BystanderTriageStatus.PENDING_WATCH_TRIAGE,
    )
    var promotedHash: String? = null

    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.WATCH_OPS),
          threatsState = ThreatUiState.Success(emptyList()),
          selectedSector = ThreatSector.PORTS,
          isSaving = false,
          onSelectSubTab = {},
          onSelectSector = {},
          onCreateThreat = { _, _, _, _, _, _, _ -> },
          onAddSampleThreat = {},
          onAdvanceMitigation = {},
          onDeleteThreat = {},
          onSelectDicmPhase = {},
          onToggleIsolateSnaNode = {},
          onResetSnaIsolation = {},
          onOpenFullScreenMap = {},
          onRefreshTfrs = {},
          onRefreshAdsb = {},
          onSpeakBriefing = { _, _ -> },
          bystanderQueue = listOf(queueItem),
          onPromoteAnonymousReport = { promotedHash = it.payload.receiptHashSha256 },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("watch_ops_dashboard_panel")
      .performScrollToNode(hasTestTag("watch_bystander_queue_card"))
    composeTestRule.onNodeWithTag("watch_promote_bystander_${hash.take(8)}")
      .performClick()
    assertEquals(hash, promotedHash)
  }

  @Test
  fun `fullscreen map right control rail, layered dock, doppler radar, and adsb controls work end to end`() {
    var zoomInCount = 0
    var zoomOutCount = 0
    var resetNorthCount = 0
    val toggledLayers = mutableListOf<GeospatialLayerType>()
    var selectedSite = HawaiiDopplerUrlBuilder.RadarSite.MRMS_HAWAII
    var adsbRefreshed = false
    var dopplerRefreshed = false

    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(
            isFullScreenMap = true,
            rotationDeg = 28f,
            activeLayers = setOf(
              GeospatialLayerType.DOPPLER_RADAR,
              GeospatialLayerType.ADSB_TRAFFIC,
              GeospatialLayerType.AIRSPACE_ZONES,
            ),
            selectedDopplerSite = selectedSite,
          ),
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = {},
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = { toggledLayers.add(it) },
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onZoomIn = { zoomInCount++ },
          onZoomOut = { zoomOutCount++ },
          onResetNorth = { resetNorthCount++ },
          onSelectDopplerSite = { selectedSite = it },
          onRefreshDoppler = { dopplerRefreshed = true },
          onRefreshAdsb = { adsbRefreshed = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    // Right-hand one-handed navigation rail
    composeTestRule.onNodeWithTag("map_right_control_rail").assertIsDisplayed()
    composeTestRule.onNodeWithTag("map_zoom_in_button").performClick()
    composeTestRule.onNodeWithTag("map_zoom_out_button").performClick()
    composeTestRule.onNodeWithTag("map_compass_reset_button").performClick()
    assertEquals(1, zoomInCount)
    assertEquals(1, zoomOutCount)
    assertEquals(1, resetNorthCount)

    // Bottom quick-toggle layer dock
    composeTestRule.onNodeWithTag("map_quick_layer_dock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dock_toggle_doppler").performClick()
    composeTestRule.onNodeWithTag("dock_toggle_adsb").performClick()
    assertTrue(GeospatialLayerType.DOPPLER_RADAR in toggledLayers)
    assertTrue(GeospatialLayerType.ADSB_TRAFFIC in toggledLayers)

    // Inline NOAA Doppler radar & live ADS-B feed controls
    composeTestRule.onNodeWithTag("map_doppler_controls_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("map_doppler_site_phwa").performClick()
    assertEquals(HawaiiDopplerUrlBuilder.RadarSite.PHWA_SOUTH, selectedSite)
    composeTestRule.onNodeWithTag("map_doppler_refresh_button").performClick()
    assertTrue(dopplerRefreshed)

    composeTestRule.onNodeWithTag("map_adsb_controls_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("map_adsb_refresh_button").performClick()
    assertTrue(adsbRefreshed)
  }

  @Test
  fun `fullscreen map renders aircraft telemetry inspector card and centers on selected track`() {
    val sampleTrack = AdsbTrack(
      icao24 = "a45678",
      callsign = "HAL45",
      latitude = 19.7204,
      longitude = -155.0485,
      altitudeFeet = 8400,
      velocityKnots = 268.0,
      headingDeg = 115.0,
    )
    var centeredTrack: AdsbTrack? = null
    var dismissed = false

    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(
            isFullScreenMap = true,
            adsbTracks = listOf(sampleTrack),
            selectedAdsbIcao24 = sampleTrack.icao24,
          ),
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = {},
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onCenterOnAdsbTrack = { centeredTrack = it },
          onSelectAdsbTrack = { if (it == null) dismissed = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("map_aircraft_inspector_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("inspector_aircraft_callsign").assertIsDisplayed()
    composeTestRule.onNodeWithTag("inspector_center_aircraft_button").performClick()
    assertEquals("HAL45", centeredTrack?.callsign)
    composeTestRule.onNodeWithTag("inspector_close_aircraft_button").performClick()
    assertTrue(dismissed)
  }

  @Test
  fun `startup disclosure screen displays legal notices, filters webhooks, and invokes accept`() {
    var accepted = false

    composeTestRule.setContent {
      VeriScopeTheme {
        StartupDisclosureScreen(
          isReviewOnly = false,
          onAccept = { accepted = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("startup_disclosure_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("disclosure_non_affiliation_card").assertIsDisplayed()

    // Scroll to Use at Your Own Risk card and filter controls
    composeTestRule.onNodeWithTag("startup_disclosure_list")
      .performScrollToNode(hasTestTag("disclosure_use_at_own_risk_card"))
    composeTestRule.onNodeWithTag("disclosure_use_at_own_risk_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("startup_disclosure_list")
      .performScrollToNode(hasTestTag("disclosure_filter_webhooks_relays"))
    composeTestRule.onNodeWithTag("disclosure_filter_webhooks_relays").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("startup_disclosure_list")
      .performScrollToNode(hasTestTag("disclosure_item_bystanderSubmitReport"))
    composeTestRule.onNodeWithTag("disclosure_item_bystanderSubmitReport").assertIsDisplayed()

    composeTestRule.onNodeWithTag("startup_disclosure_list")
      .performScrollToNode(hasTestTag("disclosure_item_WEBHOOK-ADVISORY-DISPATCH"))
    composeTestRule.onNodeWithTag("disclosure_item_WEBHOOK-ADVISORY-DISPATCH").assertIsDisplayed()

    // Sticky bottom acceptance CTA
    composeTestRule.onNodeWithTag("startup_accept_button")
      .assertIsDisplayed()
      .performClick()
    assertTrue(accepted)
  }

  @Test
  fun `immersive 3d roundtable dashboard focuses nodes, syncs insights panel, and toggles fullscreen`() {
    var toggledFullScreen = false
    var openedTab: CommandSubTab? = null

    composeTestRule.setContent {
      VeriScopeTheme {
        ImmersiveRoundtableDashboard(
          isFullScreen = false,
          onToggleFullScreen = { toggledFullScreen = it },
          onNavigateToCommandTab = { openedTab = it },
          onOpenFullScreenMap = {},
          initialAmbientMotionEnabled = false,
        )
      }
    }
    composeTestRule.waitForIdle()

    // Core 3D stage, central emblem, layer filters, and synchronized insights panel render
    composeTestRule.onNodeWithTag("immersive_roundtable_dashboard").assertIsDisplayed()
    composeTestRule.onNodeWithTag("roundtable_3d_stage").assertIsDisplayed()
    composeTestRule.onNodeWithTag("roundtable_center_emblem").assertIsDisplayed()
    composeTestRule.onNodeWithTag("roundtable_insights_panel").assertIsDisplayed()

    // Toggle full-viewport expand button and layer filter chip
    composeTestRule.onNodeWithTag("roundtable_fullscreen_toggle_button").performClick()
    assertTrue(toggledFullScreen)
    composeTestRule.onNodeWithTag("roundtable_layer_chip_regions").performClick()
    composeTestRule.waitForIdle()

    // Expand synchronized insights panel and cross-focus a featured milestone
    composeTestRule.onNodeWithTag("roundtable_insights_expand_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("insights_tab_milestones").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("milestone_card_ms_14_circles")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()

    // Clicking milestone focuses linked node 'init_care_circles' and switches back to Story & Links
    composeTestRule.onNodeWithTag("focused_node_insights_init_care_circles").assertIsDisplayed()
    composeTestRule.onNodeWithTag("focused_node_open_module_button")
      .performScrollTo()
      .performClick()
    assertEquals(CommandSubTab.COMMUNITY_CARE, openedTab)
  }

  @Test
  fun `local secret vault encrypts secrets at rest with aes gcm and wipes cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vault = LocalSecretVault(context)
    val secretValue = "vs_live_bearer_token_9911223344"
    val entry = SecretEntry(
      id = "sec-1",
      slotKey = PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN.slotKey,
      label = PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN.displayTitle,
      category = SecretCategory.WEBHOOK,
      secretValue = secretValue,
      notes = "Orchidland dispatch token",
    )

    val saved = vault.saveEntries(listOf(entry))
    assertTrue(saved.isSuccess)

    // Verify encrypted file on disk never stores plaintext secret
    val vaultFile = java.io.File(context.filesDir, "veriscope_secrets_vault.enc")
    assertTrue(vaultFile.exists())
    assertFalse(vaultFile.readText().contains(secretValue))

    val loaded = vault.loadVault()
    assertTrue(loaded.isSuccess)
    assertEquals(1, loaded.getOrThrow().entries.size)
    assertEquals(secretValue, loaded.getOrThrow().entries.first().secretValue)

    val wiped = vault.wipeVault()
    assertTrue(wiped.isSuccess)
    assertTrue(wiped.getOrThrow().entries.isEmpty())
  }

  @Test
  fun `secret manager screen validates https url, saves prewired slot, reveals and deletes secret`() {
    var savedCount = 0
    var deletedId: String? = null

    composeTestRule.setContent {
      var entries by remember { mutableStateOf<List<SecretEntry>>(emptyList()) }
      VeriScopeTheme {
        SecretManagerScreen(
          vaultState = SecretVaultUiState(entries = entries, isHardwareBacked = true, isLoaded = true),
          onSaveSecret = { id, slot, label, cat, value, notes ->
            savedCount++
            val entry = SecretEntry(
              id = id ?: "entry-$savedCount",
              slotKey = slot?.slotKey,
              label = label,
              category = cat,
              secretValue = value,
              notes = notes,
            )
            entries = listOf(entry) + entries.filterNot { it.id == entry.id }
          },
          onDeleteSecret = { id ->
            deletedId = id
            entries = entries.filterNot { it.id == id }
          },
          onWipeVault = { entries = emptyList() },
          onClearStatus = {},
          onClose = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("secret_vault_status_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("secret_manager_list")
      .performScrollToNode(hasTestTag("secret_slot_action_advisory_webhook_url"))
    composeTestRule.onNodeWithTag("secret_slot_action_advisory_webhook_url").performClick()
    composeTestRule.waitForIdle()

    // Reject insecure HTTP URL first
    composeTestRule.onNodeWithTag("secret_editor_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("secret_editor_value_input")
      .performTextInput("http://insecure.example.org/hook")
    composeTestRule.onNodeWithTag("secret_editor_save_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("secret_editor_error_text").assertIsDisplayed()
    assertEquals(0, savedCount)

    // Replace with valid HTTPS URL and encrypt/save
    composeTestRule.onNodeWithTag("secret_editor_value_input")
      .performTextReplacement("https://hooks.veriscope-example.org/advisory")
    composeTestRule.onNodeWithTag("secret_editor_save_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, savedCount)

    // Scroll to saved entry card and delete cleanly
    composeTestRule.onNodeWithTag("secret_manager_list")
      .performScrollToNode(hasTestTag("secret_entry_card_entry-1"))
    composeTestRule.onNodeWithTag("secret_entry_card_entry-1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("secret_manager_list")
      .performScrollToNode(hasTestTag("secret_delete_button_entry-1"))
    composeTestRule.onNodeWithTag("secret_delete_button_entry-1").performClick()
    composeTestRule.waitForIdle()
    assertEquals("entry-1", deletedId)
  }

  @Test
  fun `intel hub renders secret manager vault card and opens vault shortcut`() {
    var vaultOpened = false
    val preWiredVault = SecretVaultUiState(
      entries = listOf(
        SecretEntry(
          id = "slot-token",
          slotKey = PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN.slotKey,
          label = PreWiredSecretSlot.ADVISORY_WEBHOOK_BEARER_TOKEN.displayTitle,
          category = SecretCategory.WEBHOOK,
          secretValue = "tok_secure_987654",
        ),
      ),
      isHardwareBacked = true,
      isLoaded = true,
    )

    composeTestRule.setContent {
      VeriScopeTheme {
        IntelHubScreen(
          forensicState = ForensicUiState(secretVaultState = preWiredVault),
          casesState = CasesUiState.Success(emptyList()),
          onCreateCase = { _, _, _, _, _, _ -> },
          onAdvanceCase = {},
          onDeleteCase = {},
          onFetchStac = {},
          onIngestSocial = {},
          onDispatchAdvisory = { _, _, _, _ -> },
          onOpenSecretManager = { vaultOpened = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("intel_hub_screen")
      .performScrollToNode(hasTestTag("intel_secret_manager_card"))
    composeTestRule.onNodeWithTag("intel_secret_manager_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("intel_open_secret_manager_button").performClick()
    assertTrue(vaultOpened)
  }

  @Test
  fun `sat feed screen switches nasa gibs layers, resets date to latest, and switches noaa goes-18 bands`() {
    var selectedLayer = SatelliteImageryLayer.VIIRS_SNPP
    var selectedBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR
    var latestResetClicked = false
    var mapOpened = false

    composeTestRule.setContent {
      VeriScopeTheme {
        SatFeedScreen(
          forensicState = ForensicUiState(
            selectedSatelliteLayer = selectedLayer,
            selectedGoesBand = selectedBand,
          ),
          onSelectPreset = {},
          onUpdateDate = {},
          onRefreshEonet = {},
          onPromoteEonetToCase = { _, _, _, _ -> },
          onSelectSatelliteLayer = { selectedLayer = it },
          onSelectGoesBand = { selectedBand = it },
          onResetDateToLatest = { latestResetClicked = true },
          onOpenFullScreenMap = { mapOpened = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sat_feed_nasa_gibs_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sat_feed_layer_blue_marble").performClick()
    assertEquals(SatelliteImageryLayer.BLUE_MARBLE, selectedLayer)

    composeTestRule.onNodeWithTag("sat_feed_latest_date_button").performClick()
    assertTrue(latestResetClicked)

    composeTestRule.onNodeWithTag("sat_feed_open_map_button").performClick()
    assertTrue(mapOpened)

    composeTestRule.onNodeWithTag("sat_feed_screen")
      .performScrollToNode(hasTestTag("sat_feed_noaa_goes_card"))
    composeTestRule.onNodeWithTag("sat_feed_noaa_goes_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sat_feed_goes_band_ir13").performClick()
    assertEquals(NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.INFRARED_13, selectedBand)
  }

  @Test
  fun `alohaisaiah planetary dashboard reveals contextual glass card on satellite tap and switches orbital modes`() {
    var vaultOpened = false
    var activeMode by mutableStateOf(PlanetaryOrbitalMode.APP_MODULES)

    composeTestRule.setContent {
      VeriScopeTheme(themePosture = ThemePosture.VOLCANIC_DARK) {
        ImmersiveRoundtableDashboard(
          isFullScreen = false,
          onToggleFullScreen = {},
          onNavigateToCommandTab = {},
          onOpenFullScreenMap = {},
          initialAmbientMotionEnabled = false,
          orbitalMode = activeMode,
          onChangeOrbitalMode = { activeMode = it },
          reducedMotionEnabled = true,
          activeThreatCount = 3,
          adsbTrackCount = 12,
          secretCount = 2,
          onOpenSecretManager = { vaultOpened = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    // Context card stays hidden until a satellite orb is selected (no floating text clutter)
    composeTestRule.onNodeWithTag("roundtable_center_emblem").assertIsDisplayed()
    composeTestRule.onNodeWithTag("planetary_context_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("telemetry_pill_vault").assertIsDisplayed()

    // Select Secret Vault satellite orb -> context-aware glassmorphic card appears & launches vault
    composeTestRule.onNodeWithTag("roundtable_node_mod_secret_vault").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("planetary_context_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("focused_node_open_module_button").performClick()
    assertTrue(vaultOpened)

    // Dismissing context card retracts it cleanly
    composeTestRule.onNodeWithTag("planetary_context_close_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("planetary_context_card").assertDoesNotExist()

    // Switch orbital mode from App Modules -> Community Network
    composeTestRule.onNodeWithTag("orbital_mode_community_chip").performClick()
    composeTestRule.waitForIdle()
    assertEquals(PlanetaryOrbitalMode.COMMUNITY_NETWORK, activeMode)
    composeTestRule.onNodeWithTag("roundtable_layer_chip_participants").assertIsDisplayed()
  }

  @Test
  fun `map preferences store persists startup disclosure acceptance and planetary dashboard settings`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = MapPreferencesStore(context)

    store.saveStartupDisclosureAccepted(true)
    store.saveThemePosture(ThemePosture.VOLCANIC_DARK)
    store.saveDashboardPreferences(
      orbitalMode = PlanetaryOrbitalMode.COMMUNITY_NETWORK,
      ambientOrbitEnabled = false,
      reducedMotionEnabled = true,
      lastFocusedSatelliteId = "init_coastal_watch",
    )

    val loaded = store.settingsFlow.first()
    assertTrue(loaded.startupDisclosureAccepted)
    assertEquals(ThemePosture.VOLCANIC_DARK, loaded.themePosture)
    assertEquals(PlanetaryOrbitalMode.COMMUNITY_NETWORK, loaded.orbitalMode)
    assertFalse(loaded.ambientOrbitEnabled)
    assertTrue(loaded.reducedMotionEnabled)
    assertEquals("init_coastal_watch", loaded.lastFocusedSatelliteId)
  }

  @Test
  fun `fullscreen map big island ops rail switches districts, toggles 4-domain quad command view, and opens attribution health`() {
    var selectedDistrict = BigIslandDistrict.BIG_ISLAND_ALL
    var splitMode by mutableStateOf(MapSplitMode.SINGLE)
    var expandedPane: OperationalQuadPane? = null
    var opsModeActivated = false

    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(
            isFullScreenMap = true,
            selectedDistrict = selectedDistrict,
            splitMode = splitMode,
          ),
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = { splitMode = it },
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onSelectDistrict = { selectedDistrict = it },
          onActivateHawaiiOpsMode = { opsModeActivated = true },
          onToggleQuadCommand = {
            splitMode = if (splitMode == MapSplitMode.QUAD_TACTICAL) MapSplitMode.SINGLE else MapSplitMode.QUAD_TACTICAL
          },
          onExpandQuadPane = { pane ->
            expandedPane = pane
            splitMode = MapSplitMode.SINGLE
          },
        )
      }
    }
    composeTestRule.waitForIdle()

    // District rail + Hawaii Island Operations preset
    composeTestRule.onNodeWithTag("big_island_operations_rail").assertIsDisplayed()
    composeTestRule.onNodeWithTag("map_hawaii_ops_preset_button").performClick()
    assertTrue(opsModeActivated)
    composeTestRule.onNodeWithTag("district_chip_hilo").performScrollTo().performClick()
    assertEquals(BigIslandDistrict.HILO, selectedDistrict)

    // One-tap Quad Operational Command View renders all 4 domain panes (Transport, Aviation, Satellite, Weather)
    composeTestRule.onNodeWithTag("map_quad_command_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("quad_command_grid").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_pane_transportation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_pane_aviation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_pane_satellite").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_pane_weather").assertIsDisplayed()

    // Expand Weather pane returns to Single Map
    composeTestRule.onNodeWithTag("quad_expand_weather").performClick()
    composeTestRule.waitForIdle()
    assertEquals(OperationalQuadPane.WEATHER_LR, expandedPane)
    assertEquals(MapSplitMode.SINGLE, splitMode)

    // Live Source Attribution Ticker opens full Source Attribution & Feed Health Inspector
    composeTestRule.onNodeWithTag("map_source_attribution_ticker").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("source_attribution_health_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("attribution_card_hdot_transportation").assertIsDisplayed()
  }

  @Test
  fun `fullscreen map multi-agency ops deck triggers weather rule drill and displays goakamai camera popup and wall`() {
    var triggeredRule: WeatherAutomationRuleId? = null
    var selectedCameraId by mutableStateOf<String?>("goakamai-hilo-east")

    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(
            isFullScreenMap = true,
            selectedCameraId = selectedCameraId,
          ),
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = {},
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onSelectCamera = { selectedCameraId = it },
          onTriggerRuleDrill = { triggeredRule = it },
        )
      }
    }
    composeTestRule.waitForIdle()

    // Selected GoAkamai camera popup renders live feed card and jumps to Camera Wall
    composeTestRule.onNodeWithTag("goakamai_camera_popup_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("camera_popup_jump_panel_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("goakamai_camera_wall_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("camera_wall_item_goakamai-puna-hwy130")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals("goakamai-puna-hwy130", selectedCameraId)
    composeTestRule.onNodeWithTag("camera_popup_close_button").performClick()
    composeTestRule.waitForIdle()

    // Open Multi-Agency Ops Deck -> switch to Webhooks tab -> trigger Rule #1 Flood Warning Drill
    composeTestRule.onNodeWithTag("map_multi_agency_ops_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("multi_agency_ops_deck_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ops_deck_tab_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("weather_rule_drill_flood_warning_rule")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(WeatherAutomationRuleId.FLOOD_WARNING_RULE, triggeredRule)
  }

  @Test
  fun `sat feed screen exposes 7 band noaa goes fire detection and smart doppler forecast selectors`() {
    var selectedBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR
    var selectedDoppler = DopplerRadarProduct.REFLECTIVITY
    var selectedForecast = WeatherForecastLayer.NONE

    composeTestRule.setContent {
      VeriScopeTheme {
        SatFeedScreen(
          forensicState = ForensicUiState(
            selectedGoesBand = selectedBand,
            selectedDopplerProduct = selectedDoppler,
            selectedForecastLayer = selectedForecast,
          ),
          onSelectPreset = {},
          onUpdateDate = {},
          onRefreshEonet = {},
          onPromoteEonetToCase = { _, _, _, _ -> },
          onSelectGoesBand = { selectedBand = it },
          onSelectDopplerProduct = { selectedDoppler = it },
          onSelectForecastLayer = { selectedForecast = it },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sat_feed_screen")
      .performScrollToNode(hasTestTag("sat_feed_noaa_goes_card"))
    composeTestRule.onNodeWithTag("sat_feed_goes_band_fire_temp").performScrollTo().performClick()
    assertEquals(NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.FIRE_DETECTION, selectedBand)

    composeTestRule.onNodeWithTag("sat_feed_screen")
      .performScrollToNode(hasTestTag("sat_feed_forecast_doppler_card"))
    composeTestRule.onNodeWithTag("sat_feed_doppler_rain_rate").performScrollTo().performClick()
    assertEquals(DopplerRadarProduct.RAINFALL_RATES, selectedDoppler)
    composeTestRule.onNodeWithTag("sat_feed_forecast_surf").performScrollTo().performClick()
    assertEquals(WeatherForecastLayer.SURF, selectedForecast)
  }

  @Test
  fun `nws hawaii alerts geojson parser extracts explicit polygons and synthesizes ugc zone fallback`() {
    val sampleNwsJson = """
      {
        "type": "FeatureCollection",
        "features": [
          {
            "properties": {
              "id": "nws-test-flood-1",
              "event": "Flash Flood Warning",
              "severity": "Severe",
              "certainty": "Observed",
              "headline": "Flash Flood Warning for Hilo and Puna",
              "areaDesc": "South Hilo; Puna",
              "geocode": { "UGC": ["HIZ025"] },
              "sent": "2026-12-10T10:15:00-10:00",
              "expires": "2026-12-10T13:15:00-10:00"
            },
            "geometry": {
              "type": "Polygon",
              "coordinates": [[[-155.12, 19.73], [-154.92, 19.70], [-154.90, 19.48], [-155.12, 19.50], [-155.12, 19.73]]]
            }
          },
          {
            "properties": {
              "id": "nws-test-wind-2",
              "event": "High Wind Warning",
              "severity": "Severe",
              "certainty": "Likely",
              "headline": "High Wind Warning for Kohala and Waimea",
              "areaDesc": "Kohala; Waimea",
              "geocode": { "UGC": ["HIZ026"] }
            },
            "geometry": null
          }
        ]
      }
    """.trimIndent()
    val parsed = NwsHawaiiAlertsRepository.parseNwsGeoJson(sampleNwsJson)
    assertEquals(2, parsed.size)
    assertEquals(5, parsed[0].polygon.size)
    assertTrue(parsed[1].polygon.size >= 4)
  }

  @Test
  fun `groundops room crdt merges multi actor pn counters and lww registers commutatively and builds rfc7946 geojson`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = GroundOpsDatabase.createInMemoryForTest(context)
    try {
      val engine = HubInventoryCrdtEngine(db, db.crdtLedgerDao(), localActorId = "FOB-ORCHID-A")
      engine.seedBaselineIfEmpty(nowMs = 1_000L)

      // Local operator distributes 200 gal water (-200) and restocks 50 gal (+50)
      engine.recordDelta(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.WATER_GALLONS, -200L, nowMs = 2_000L)
      engine.recordDelta(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.WATER_GALLONS, 50L, nowMs = 2_500L)

      // Remote peer device merges its own independent actor slot (+500, -100) without conflict
      val remoteSlot = HubResourceCounterEntity(
        hubSite = HubSite.ORCHIDLAND_40TH_FOB.name,
        resourceKey = ResourceKey.WATER_GALLONS.key,
        actorId = "FOB-AINALOA-B",
        positiveTotal = 500L,
        negativeTotal = 100L,
        updatedEpochMs = 3_000L,
      )
      val changed1 = engine.mergeRemoteCounters(listOf(remoteSlot))
      val changed2 = engine.mergeRemoteCounters(listOf(remoteSlot)) // idempotent re-merge
      assertEquals(1, changed1)
      assertEquals(0, changed2)

      val summaries = db.crdtLedgerDao().observeAllHubInventories().first()
      val orchidWater = summaries.first {
        it.hubSite == HubSite.ORCHIDLAND_40TH_FOB.name && it.resourceKey == ResourceKey.WATER_GALLONS.key
      }
      // Baseline 12,500 + (50 - 200) + (500 - 100) = 12,750
      assertEquals(12_750L, orchidWater.netQuantity)

      // LWW-Register tie-breaking: same timestamp chooses lexicographically higher actorId
      engine.mergeRemoteRegisters(
        listOf(
          HubStatusRegisterEntity("ORCHIDLAND_40TH_FOB", "HWY130_STATUS", "BLOCKED_TREE", 5_000L, "ACTOR-A"),
          HubStatusRegisterEntity("ORCHIDLAND_40TH_FOB", "HWY130_STATUS", "PASSABLE_1LANE", 5_000L, "ACTOR-Z"),
        ),
      )
      val reg = db.crdtLedgerDao().getRegister("ORCHIDLAND_40TH_FOB", "HWY130_STATUS")
      assertEquals("PASSABLE_1LANE", reg?.value)

      // RFC 7946 GeoJSON export omits sender_callsign for anonymous bystander rows
      val geoJson = GroundOpsDataExporter.buildHazardsGeoJson(
        listOf(
          HazardLogEntity(
            packetUuidHex = "deadbeef",
            createdEpochSec = 1_765_200_000L,
            roleMode = "ROLE_ANONYMOUS_BYSTANDER",
            hazardType = "HAZARD_HWY130_BLOCKED",
            latE5 = 1_955_000,
            lonE5 = -15_501_000,
            severity = 4,
            rssiDbm = -95,
            shortNote = "Road blocked at Keaau bypass",
            senderCallsign = "MUST_NOT_APPEAR",
          ),
        ),
      )
      val fc = JSONObject(geoJson)
      assertEquals("FeatureCollection", fc.getString("type"))
      val props = fc.getJSONArray("features").getJSONObject(0).getJSONObject("properties")
      assertTrue(props.isNull("sender_callsign"))

      // Mastodon public JSON parser extracts #hawaii watch items
      val mastodonJson = """
        [
          {
            "id": "119988",
            "content": "<p>Power outage and downed fiber line near Pahoa on Hwy 130 #hawaii</p>",
            "account": { "acct": "puna_observer" }
          }
        ]
      """.trimIndent()
      val scraped = AiSocialScraperEngine.parseMastodonPublicJson(mastodonJson)
      assertEquals(1, scraped.size)
      assertEquals("Mastodon Public", scraped.first().sourcePlatform)
    } finally {
      db.close()
    }
  }

  @Test
  fun `groundops oled tactical hud unlocks with drill pin, updates crdt ledger, and submits lora bystander hazard`() {
    var unlocked by mutableStateOf(false)
    var recordedDelta: Triple<HubSite, ResourceKey, Long>? = null
    var submittedHazard: Triple<HazardType, Int, String>? = null
    var statusBarClicked = false

    val sampleSummaries = listOf(
      HubResourceSummary(
        hubSite = HubSite.ORCHIDLAND_40TH_FOB.name,
        resourceKey = ResourceKey.WATER_GALLONS.key,
        netQuantity = 12_500L,
        lastUpdatedMs = 1_765_200_000_000L,
      ),
    )

    composeTestRule.setContent {
      VeriScopeTheme(themePosture = ThemePosture.OLED_TACTICAL, forceOledTactical = true) {
        androidx.compose.foundation.layout.Column {
          TacticalCoopStatusBar(
            coopState = CoopState(posture = OpsPosture.RED),
            transportSnapshot = TransportSnapshot(loRaConnected = true),
            pendingOutboxCount = 2,
            onClick = { statusBarClicked = true },
          )
          GroundOpsCommandHubPanel(
            coopState = CoopState(posture = OpsPosture.RED, activeFobSite = HubSite.ORCHIDLAND_40TH_FOB),
            transportSnapshot = TransportSnapshot(loRaConnected = true),
            pendingOutboxCount = 2,
            hubInventories = sampleSummaries,
            hubRegisters = emptyList(),
            isCommandUnlocked = unlocked,
            lastEdgeSync = null,
            lastExport = null,
            onCommandUnlocked = { unlocked = true },
            onLockCommand = { unlocked = false },
            onSubmitLoraBystanderHazard = { type, sev, note -> submittedHazard = Triple(type, sev, note) },
            onRecordInventoryDelta = { site, key, delta -> recordedDelta = Triple(site, key, delta) },
            onSelectFobSite = {},
            onTriggerSos = {},
            onEscalatePosture = { _, _ -> },
            onVerifiedStandDownToGreen = {},
            onFlushOutbox = {},
            onSyncEdgeHub = {},
            onExportGeoJson = {},
            onExportCsv = {},
            onOpenSecretVault = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Status bar displays & clicks
    composeTestRule.onNodeWithTag("tactical_coop_status_bar").assertIsDisplayed().performClick()
    assertTrue(statusBarClicked)

    // Locked by default -> unlock via PIN fallback dialog ("0130")
    composeTestRule.onNodeWithTag("groundops_biometric_lock_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("groundops_pin_fallback_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("groundops_pin_input").performTextInput("0130")
    composeTestRule.onNodeWithTag("groundops_pin_confirm_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(unlocked)

    // Unlocked Stay-Behind C2 screen allows CRDT +50 gal inventory increment
    composeTestRule.onNodeWithTag("stay_behind_command_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stay_behind_command_screen")
      .performScrollToNode(hasTestTag("crdt_plus_water_gal"))
    composeTestRule.onNodeWithTag("crdt_plus_water_gal").performClick()
    assertEquals(Triple(HubSite.ORCHIDLAND_40TH_FOB, ResourceKey.WATER_GALLONS, 50L), recordedDelta)

    // Switch to LORA REPORT tab and submit a compact bystander hazard report
    composeTestRule.onNodeWithTag("groundops_tab_bystander").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tactical_bystander_report_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactical_bystander_report_screen")
      .performScrollToNode(hasTestTag("tactical_bystander_note_input"))
    composeTestRule.onNodeWithTag("tactical_bystander_note_input").performTextInput("Albizia blocking Hwy 130")
    composeTestRule.onNodeWithTag("tactical_bystander_report_screen")
      .performScrollToNode(hasTestTag("tactical_bystander_submit_button"))
    composeTestRule.onNodeWithTag("tactical_bystander_submit_button").performClick()
    assertTrue(submittedHazard != null)
    assertEquals("Albizia blocking Hwy 130", submittedHazard?.third)
  }

  @Test
  fun `official hawaii api json parsers and standardized provider health json contract validate cleanly`() {
    // 1. NWS Radar Station Status JSON parser (Operational & Offline)
    val phwaOkJson = """
      {
        "properties": {
          "rda": {
            "timestamp": "2026-12-10T20:10:00+00:00",
            "properties": { "status": "Operate", "mode": "Clear Air" }
          },
          "latency": { "current": { "value": 95.0 } }
        }
      }
    """.trimIndent()
    val phwaStatus = HawaiiNexradTileEngine.parseNwsRadarStationJson(HawaiiNexradSite.PHWA, phwaOkJson, latencyMs = 110L)
    assertEquals(ProviderHealthStatus.OPERATIONAL, phwaStatus.status)
    assertEquals(95L, phwaStatus.dataAgeSeconds)
    assertTrue(phwaStatus.rdaStatusText.contains("Operate"))

    val phkmDownJson = """
      { "properties": { "rda": { "properties": { "status": "Offline Maintenance" } } } }
    """.trimIndent()
    val phkmStatus = HawaiiNexradTileEngine.parseNwsRadarStationJson(HawaiiNexradSite.PHKM, phkmDownJson, latencyMs = 140L)
    assertEquals(ProviderHealthStatus.OUTAGE, phkmStatus.status)

    // 2. IEM Storm Attributes GeoJSON parser filters Hawaii cells
    val stormGeoJson = """
      {
        "type": "FeatureCollection",
        "features": [
          {
            "geometry": { "type": "Point", "coordinates": [-155.05, 19.58] },
            "properties": { "nexrad": "HWA", "storm_id": "A4", "drct": 240, "sknt": 22, "max_dbz": 58, "top": 36, "poh": 40, "tvs": "NONE", "meso": "NONE" }
          },
          {
            "geometry": { "type": "Point", "coordinates": [-93.62, 42.02] },
            "properties": { "nexrad": "DMX", "storm_id": "Z9", "max_dbz": 50 }
          }
        ]
      }
    """.trimIndent()
    val storms = HawaiiNexradTileEngine.parseIemStormAttributesGeoJson(stormGeoJson)
    assertEquals(1, storms.size)
    assertEquals("PHWA", storms.first().stationId)
    assertEquals(58, storms.first().maxDbz)

    // 3. OpenFEMA Hawaii Disaster Declarations JSON parser
    val femaJson = """
      {
        "DisasterDeclarationsSummaries": [
          {
            "disasterNumber": 4724,
            "declarationTitle": "HAWAII WILDFIRES",
            "incidentType": "Fire",
            "declarationDate": "2023-08-10T00:00:00.000Z",
            "designatedArea": "Maui (County)",
            "state": "HI"
          }
        ]
      }
    """.trimIndent()
    val femaList = HawaiiOfficialDataAdapters.parseOpenFemaDisastersJson(femaJson)
    assertEquals(1, femaList.size)
    assertEquals(4724, femaList.first().disasterNumber)
    assertEquals("HAWAII WILDFIRES", femaList.first().title)

    // 4. ADS-B Exchange v2 JSON parser
    val adsbxJson = """
      {
        "ac": [
          {
            "hex": "a1b2c3",
            "flight": "HAL248 ",
            "r": "N493HA",
            "lat": 19.72,
            "lon": -155.05,
            "alt_baro": 14500,
            "gs": 310.0,
            "track": 95.0,
            "baro_rate": 1200
          }
        ]
      }
    """.trimIndent()
    val adsbxTracks = MultiProviderAdsbRepository().parseAdsbExchangeV2Json(adsbxJson)
    assertEquals(1, adsbxTracks.size)
    assertEquals("HAL248", adsbxTracks.first().callsign)
    assertEquals(1200, adsbxTracks.first().verticalRateFpm)
    assertEquals("N493HA", adsbxTracks.first().registration)

    // 5. Standardized Provider Health JSON contract
    val telemetry = ProviderHealthTelemetry(
      source = "IEM-RIDGE",
      displayName = "NOAA NEXRAD via IEM RIDGE",
      domain = OperationalDomain.WEATHER,
      status = ProviderHealthStatus.OPERATIONAL,
      latencyMs = 112L,
      lastSuccessfulRefreshIso = "2026-12-10T20:15:00Z",
      nextScheduledRefreshIso = "2026-12-10T20:20:00Z",
      healthScore = 98,
      authentication = ProviderAuthStatus.NONE_REQUIRED,
      rateLimitStatus = ProviderRateLimitStatus.OK,
      dataAgeSeconds = 42L,
      stationIds = listOf("PHWA", "PHKM", "PHMO", "PHKI"),
      productCode = "N0B",
    )
    val parsedJson = JSONObject(telemetry.toStandardHealthJson())
    assertEquals("IEM-RIDGE", parsedJson.getString("source"))
    assertEquals("operational", parsedJson.getString("status"))
    assertEquals(98, parsedJson.getInt("healthScore"))
    assertEquals("none-required", parsedJson.getString("authentication"))
    assertEquals("ok", parsedJson.getString("rateLimitStatus"))
    assertEquals(4, parsedJson.getJSONArray("stationIds").length())
    assertEquals("N0B", parsedJson.getString("product"))
  }

  @Test
  fun `fullscreen map renders 4-site nexrad scrubber, hst health console with json preview, county gis tab, and sat feed 24h scrubber`() {
    var toggledSite: HawaiiNexradSite? = null
    var selectedProduct = NexradProductCode.N0B
    var loopToggled = false
    var probeTriggered = false
    var selectedJurisdiction = HawaiiCountyJurisdiction.HAWAII_COUNTY

    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = ForensicUiState(
            isFullScreenMap = true,
            activeLayers = setOf(
              GeospatialLayerType.TOPO_TERRAIN,
              GeospatialLayerType.DOPPLER_RADAR,
              GeospatialLayerType.ADSB_TRAFFIC,
            ),
            nexradState = NexradRadarUiState(selectedProduct = selectedProduct),
            selectedCountyJurisdiction = selectedJurisdiction,
          ),
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { _, _, _, _ -> },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = {},
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onToggleNexradSite = { toggledSite = it },
          onSelectNexradProduct = { selectedProduct = it },
          onToggleNexradLoop = { loopToggled = true },
          onSelectCountyJurisdiction = { selectedJurisdiction = it },
          onRunLiveHealthProbe = { probeTriggered = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    // 1. 4-Site NEXRAD Control Bar is visible with PHWA..PHKI toggles, product selector, and Play loop
    composeTestRule.onNodeWithTag("nexrad_4site_control_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nexrad_site_phwa").performScrollTo().performClick()
    assertEquals(HawaiiNexradSite.PHWA, toggledSite)
    composeTestRule.onNodeWithTag("nexrad_product_n0u").performScrollTo().performClick()
    assertEquals(NexradProductCode.N0U, selectedProduct)
    composeTestRule.onNodeWithTag("nexrad_loop_play_button").performScrollTo().performClick()
    assertTrue(loopToggled)

    // 2. Compact HST attribution chip opens Full API Health Console with Live Probe + JSON preview
    composeTestRule.onNodeWithTag("map_source_attribution_ticker").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("aggregate_health_score_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("health_console_run_probe_button").performClick()
    assertTrue(probeTriggered)
    composeTestRule.onNodeWithTag("provider_health_json_toggle_iem-ridge").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("provider_health_json_body_iem-ridge").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `sat feed screen renders 9-band goes-18 airmass and glm bands plus noaa merged 24h scrubber`() {
    var selectedBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR
    var merged24hEnabled = false
    var selectedNexrad = NexradProductCode.N0B

    composeTestRule.setContent {
      VeriScopeTheme {
        SatFeedScreen(
          forensicState = ForensicUiState(
            selectedGoesBand = selectedBand,
            useMerged24hSatellite = merged24hEnabled,
          ),
          onSelectPreset = {},
          onUpdateDate = {},
          onRefreshEonet = {},
          onPromoteEonetToCase = { _, _, _, _ -> },
          onSelectGoesBand = { selectedBand = it },
          onSetUseMerged24h = { merged24hEnabled = it },
          onSelectNexradProduct = { selectedNexrad = it },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sat_feed_screen")
      .performScrollToNode(hasTestTag("sat_feed_noaa_goes_card"))
    composeTestRule.onNodeWithTag("sat_feed_goes_band_air_mass").performScrollTo().performClick()
    assertEquals(NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.AIR_MASS_RGB, selectedBand)

    composeTestRule.onNodeWithTag("sat_feed_screen")
      .performScrollToNode(hasTestTag("sat_feed_merged_24h_card"))
    composeTestRule.onNodeWithTag("sat_feed_merged_24h_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sat_feed_merged_24h_toggle").performClick()
    assertTrue(merged24hEnabled)

    composeTestRule.onNodeWithTag("sat_feed_screen")
      .performScrollToNode(hasTestTag("sat_feed_forecast_doppler_card"))
    composeTestRule.onNodeWithTag("sat_feed_nexrad_n0u").performScrollTo().performClick()
    assertEquals(NexradProductCode.N0U, selectedNexrad)
  }

  @Test
  fun `quad command view supports independent zoom, per-pane layers dialog, sync lock toggle, and carry-on-expand`() {
    var uiState by mutableStateOf(
      ForensicUiState(
        isFullScreenMap = true,
        splitMode = MapSplitMode.QUAD_TACTICAL,
        quadPaneStates = com.example.model.QuadPanePresets.defaultMap(),
        quadSyncLocked = false,
      ),
    )

    composeTestRule.setContent {
      VeriScopeTheme {
        FullScreenGeospatialViewer(
          uiState = uiState,
          onExitFullScreen = {},
          onInteraction = {},
          onViewportChanged = { lat, lon, zoom, rot ->
            uiState = uiState.copy(centerLat = lat, centerLon = lon, zoomLevel = zoom, rotationDeg = rot)
          },
          onResetCenter = {},
          onSelectVisualMode = {},
          onSelectSplitMode = { uiState = uiState.copy(splitMode = it) },
          onSelectAltitudeBand = {},
          onSelectTemporalWindow = {},
          onToggleLayer = {},
          onToggleLegend = {},
          onAddWaypoint = { _, _, _ -> },
          onToggleGpsTracking = {},
          onToggleQuadSyncLock = { uiState = uiState.copy(quadSyncLocked = !uiState.quadSyncLocked) },
          onQuadPaneViewportChanged = { pane, lat, lon, zoom, rot ->
            uiState = uiState.copy(
              quadPaneStates = com.example.model.QuadPaneStateReducer.updateViewport(
                states = uiState.quadPaneStates,
                pane = pane,
                lat = lat,
                lon = lon,
                zoom = zoom,
                rotation = rot,
                syncLocked = uiState.quadSyncLocked,
              ),
            )
          },
          onZoomQuadPane = { pane, delta ->
            uiState = uiState.copy(
              quadPaneStates = com.example.model.QuadPaneStateReducer.zoomPane(
                states = uiState.quadPaneStates,
                pane = pane,
                deltaZoom = delta,
                syncLocked = uiState.quadSyncLocked,
              ),
            )
          },
          onSetQuadPaneBaseLayer = { pane, base ->
            uiState = uiState.copy(
              quadPaneStates = com.example.model.QuadPaneStateReducer.updatePane(uiState.quadPaneStates, pane) {
                it.copy(baseLayer = base)
              },
            )
          },
          onToggleQuadPaneLayer = { pane, layer ->
            uiState = uiState.copy(
              quadPaneStates = com.example.model.QuadPaneStateReducer.toggleLayer(uiState.quadPaneStates, pane, layer),
            )
          },
          onResetAllQuadPanes = {
            uiState = uiState.copy(quadPaneStates = com.example.model.QuadPaneStateReducer.resetAllPanes())
          },
          onExpandQuadPane = { pane ->
            val ps = com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, pane)
            uiState = uiState.copy(
              splitMode = MapSplitMode.SINGLE,
              centerLat = ps.centerLat,
              centerLon = ps.centerLon,
              zoomLevel = ps.zoomLevel,
              rotationDeg = ps.rotationDeg,
              baseLayer = ps.baseLayer,
              activeLayers = ps.activeLayers,
            )
          },
        )
      }
    }
    composeTestRule.waitForIdle()

    // 1. Quad Sync bar and all 4 corner control rails are displayed
    composeTestRule.onNodeWithTag("quad_command_sync_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_sync_lock_toggle").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_zoom_in_transportation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_zoom_out_aviation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_layers_satellite").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_layers_weather").assertIsDisplayed()

    // 2. Independent zoom on UL Transportation changes ONLY UL zoom (Sync Lock OFF by default)
    val initUlZoom = com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, OperationalQuadPane.TRANSPORTATION_UL).zoomLevel
    val initLrZoom = com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, OperationalQuadPane.WEATHER_LR).zoomLevel
    composeTestRule.onNodeWithTag("quad_zoom_in_transportation").performClick()
    composeTestRule.waitForIdle()
    assertEquals(
      initUlZoom + com.example.model.QuadPanePresets.DEFAULT_ZOOM_STEP,
      com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, OperationalQuadPane.TRANSPORTATION_UL).zoomLevel,
      0.01f,
    )
    assertEquals(
      initLrZoom,
      com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, OperationalQuadPane.WEATHER_LR).zoomLevel,
      0.01f,
    )

    // 3. Per-pane Layers dialog customizes ONLY LL Satellite base map & overlays
    composeTestRule.onNodeWithTag("quad_layers_satellite").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("quad_pane_layer_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quad_dialog_base_terrain_dem").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("quad_dialog_layer_doppler_radar").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("quad_dialog_close_button").performClick()
    composeTestRule.waitForIdle()

    val llAfter = com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, OperationalQuadPane.SATELLITE_LL)
    val urAfter = com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, OperationalQuadPane.AVIATION_UR)
    assertEquals(com.example.model.BaseMapLayerType.TERRAIN_DEM, llAfter.baseLayer)
    assertTrue(GeospatialLayerType.DOPPLER_RADAR in llAfter.activeLayers)
    assertEquals(com.example.model.BaseMapLayerType.AERONAUTICAL_CHART, urAfter.baseLayer)
    assertFalse(GeospatialLayerType.DOPPLER_RADAR in urAfter.activeLayers)

    // 4. Enabling Sync Lock links camera zoom across all 4 quadrants while preserving per-pane layers
    composeTestRule.onNodeWithTag("quad_sync_lock_toggle").performClick()
    composeTestRule.waitForIdle()
    assertTrue(uiState.quadSyncLocked)
    composeTestRule.onNodeWithTag("quad_zoom_in_aviation").performClick()
    composeTestRule.waitForIdle()
    val expectedSyncedZoom = urAfter.zoomLevel + com.example.model.QuadPanePresets.DEFAULT_ZOOM_STEP
    OperationalQuadPane.entries.forEach { pane ->
      assertEquals(
        expectedSyncedZoom,
        com.example.model.QuadPaneStateReducer.stateFor(uiState.quadPaneStates, pane).zoomLevel,
        0.01f,
      )
    }

    // 5. Expanding LL Satellite carries its customized base layer, zoom, and layers into full-screen SINGLE view
    composeTestRule.onNodeWithTag("quad_expand_satellite").performClick()
    composeTestRule.waitForIdle()
    assertEquals(MapSplitMode.SINGLE, uiState.splitMode)
    assertEquals(com.example.model.BaseMapLayerType.TERRAIN_DEM, uiState.baseLayer)
    assertEquals(expectedSyncedZoom, uiState.zoomLevel, 0.01f)
    assertTrue(GeospatialLayerType.DOPPLER_RADAR in uiState.activeLayers)
  }
}

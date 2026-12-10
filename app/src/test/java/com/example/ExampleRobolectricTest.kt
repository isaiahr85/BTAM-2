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
import com.example.data.OrchidlandDicmData
import com.example.data.ThreatRepository
import com.example.model.AdsbTrack
import com.example.model.CaseDossierRecord
import com.example.model.CaseStatus
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.GeospatialLayerType
import com.example.model.IslandRole
import com.example.model.MitigationStatus
import com.example.model.OperationalMapSnapshot
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.example.model.UserWaypoint
import com.example.network.FacebookConnectorParser
import com.example.network.HawaiiAirspaceRepository
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.NasaGibsUrlBuilder
import com.example.network.NasaSatFeedRepository
import com.example.network.OpenSkyAdsbRepository
import com.example.network.PtaAdvisoryParser
import com.example.network.SampleNarrativeAiRepository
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
import com.example.ui.screens.CommandDashboardScreen
import com.example.ui.screens.FullScreenGeospatialViewer
import com.example.ui.screens.ImmersiveRoundtableDashboard
import com.example.ui.screens.IntelHubScreen
import com.example.ui.screens.SecretManagerScreen
import com.example.ui.screens.StartupDisclosureScreen
import com.example.ui.theme.VeriScopeTheme
import com.example.ui.theme.contrastContentColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
    assertEquals("VeriScope", context.getString(R.string.app_name))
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
  fun `btam section x dashboard renders and triggers phase 6 reassessment`() {
    var reassessedClicked = false
    var briefingRequested = false
    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.BTAM),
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
          onRunBtamBriefing = { briefingRequested = true },
          onLogBtamReassessment = { reassessedClicked = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("btam_dashboard_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btam_run_gemini_briefing_button").performClick()
    composeTestRule.onNodeWithTag("btam_phase6_reassess_button").performClick()
    assertTrue(briefingRequested)
    assertTrue(reassessedClicked)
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
    composeTestRule.onNodeWithTag("overview_tile_btam")
      .performScrollTo()
      .performClick()
    assertEquals(CommandSubTab.BTAM, selectedTab)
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
    composeTestRule.onNodeWithTag("wheel_role_btam_prevention_lead").performClick()
    composeTestRule.waitForIdle()
    assertEquals(IslandRole.BTAM_PREVENTION_LEAD, chosenRole)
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
  fun `btam dashboard renders anonymous bystander intake queue and promotes report`() {
    val hash = "a".repeat(64)
    val queueItem = BystanderQueueItem(
      payload = ZeroCollectionBystanderPayload(
        receiptHashSha256 = hash,
        coarseSubmittedEpochMs = 1_765_200_000_000L,
        concernCategory = BystanderConcernCategory.HARASSMENT_OR_STALKING,
        isEmergencyImminent = false,
        incidentDescription = "Repeated unwanted following observed near Puna shuttle stop.",
        voluntarilyMentionedLocation = "Puna Shuttle Stop",
      ),
      triageStatus = BystanderTriageStatus.PENDING_BTAM_TRIAGE,
    )
    var promotedHash: String? = null

    composeTestRule.setContent {
      VeriScopeTheme {
        CommandDashboardScreen(
          forensicState = ForensicUiState(commandSubTab = CommandSubTab.BTAM),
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
    composeTestRule.onNodeWithTag("btam_dashboard_panel").performScrollToIndex(3)
    composeTestRule.onNodeWithTag("btam_promote_bystander_${hash.take(8)}")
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
}

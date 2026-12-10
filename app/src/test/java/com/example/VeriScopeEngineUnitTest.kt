package com.example

import androidx.compose.ui.graphics.Color
import com.example.btam.AiBehavioralCategory
import com.example.btam.AiBehavioralScreener
import com.example.btam.AuthorizedReport
import com.example.btam.AuthorizedSourceType
import com.example.btam.BehavioralAutomationClass
import com.example.btam.BtamBaselineCaseFactory
import com.example.btam.BtamCycleOrchestrator
import com.example.btam.BtamCyclePhase
import com.example.btam.BtamEvidenceEvaluation
import com.example.btam.CommunicationSpace
import com.example.btam.DigitalEntityCorrelator
import com.example.btam.DigitalIdentifier
import com.example.btam.DigitalObservation
import com.example.btam.IdentifierType
import com.example.btam.InquiryTier
import com.example.btam.InteractionEdge
import com.example.btam.MonitoringCheckpoint
import com.example.btam.NetworkBtamAnalyzer
import com.example.btam.NetworkRoleInterpretation
import com.example.btam.RiskConcernLevel
import com.example.btam.SocialSignalToBtamAdapter
import com.example.btam.SpatiotemporalCorrelator
import com.example.btam.SpatiotemporalEvent
import com.example.btam.SpatiotemporalEventType
import com.example.btam.SystemDomain
import com.example.data.OrchidlandDicmData
import com.example.model.AdsbTrack
import com.example.model.AirspaceAltitudeBand
import com.example.model.GeoOsReferenceCatalog
import com.example.model.IntegrationCategory
import com.example.model.LodResolutionTier
import com.example.model.MapViewportMath
import com.example.model.Roundtable3dCatalog
import com.example.model.Roundtable3dProjector
import com.example.model.RoundtableLayer
import com.example.model.StartupDisclosuresCatalog
import com.example.model.TaskAgentArchetype
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.example.model.UserWaypoint
import com.example.model.ViewportFrustumBounds
import com.example.network.HawaiiAirspaceRepository
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.NasaGibsUrlBuilder
import com.example.network.ParsedSocialSignal
import com.example.network.PtaAdvisoryParser
import com.example.tools.AcousticModulationMode
import com.example.tools.AcousticStealthDefenseEngine
import com.example.tools.AcousticTelemetryInput
import com.example.tools.BallisticMetrologyEngine
import com.example.tools.ConvergedArchitectureMatrix
import com.example.tools.DicmSnaEngine
import com.example.tools.EmpShellVerdict
import com.example.tools.EndpointTrustPosture
import com.example.tools.ErrorLevelAnalysisEngine
import com.example.tools.FaradayAuthShieldEngine
import com.example.tools.FaradayTelemetryInput
import com.example.tools.GeofenceAlertState
import com.example.tools.GeofenceEvaluator
import com.example.tools.NavigationRouteEngine
import com.example.tools.SunChronolocationCalculator
import com.example.bystander.AnonymousBystanderGateway
import com.example.bystander.AnonymousBystanderProvider
import com.example.bystander.AnonymousBystanderSession
import com.example.bystander.BystanderConcernCategory
import com.example.bystander.EphemeralPreviewZeroCollectionTransport
import com.example.bystander.NonInformationCollectionPolicy
import com.example.bystander.ZeroCollectionBystanderPayload
import com.example.bystander.ZeroCollectionSanitizer
import com.example.bystander.toBtamAuthorizedReport
import com.example.security.SecretVaultValidator
import com.example.ui.theme.contrastContentColor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VeriScopeEngineUnitTest {

  @Test
  fun `sna engine proves high degree trap vs low degree bridge`() {
    val base = DicmSnaEngine.analyze()
    assertEquals("HUB-TRAP", base.highDegreeTrapNodeId)
    assertEquals("BRIDGE-RF", base.topBridgeNodeId)
    assertEquals(1, base.connectedComponents)

    val isolatedBridge = DicmSnaEngine.analyze(isolatedNodeIds = setOf("BRIDGE-RF"))
    assertTrue(isolatedBridge.connectedComponents >= 2)
    assertTrue(isolatedBridge.largestComponentRatio < 0.70)
  }

  @Test
  fun `gibs url builder computes zoom adaptive pixel dimensions`() {
    val urlLow = NasaGibsUrlBuilder.buildWmsSnapshotUrl(19.5519, -155.0131, zoomLevel = 7f)
    val urlHigh = NasaGibsUrlBuilder.buildWmsSnapshotUrl(19.5519, -155.0131, zoomLevel = 14f)
    assertTrue(urlLow.contains("WIDTH=512"))
    assertTrue(urlHigh.contains("WIDTH=1024"))
  }

  @Test
  fun `tfr parser rejects html and pta parser extracts ceiling and status`() {
    assertTrue(HawaiiAirspaceRepository.parseTfrResponse("<html><body>WAF</body></html>").isEmpty())
    val pta = PtaAdvisoryParser.parseNotice("R-3103 PTA HOT 0700-1900 HST up to 30,000 ft")
    assertEquals(30000, pta.ceilingFeet)
    assertTrue(pta.statusText.contains("ACTIVE"))
  }

  @Test
  fun `sun chrono ela ballistic route and contrast helpers compute valid metrics`() {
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
  fun `threat model handles null indicators safely and excludes id from create map`() {
    val threat = ThreatRecord(
      id = "thr-999",
      userId = "uid-1",
      sector = ThreatSector.TELECOM.firestoreKey,
      title = "Orchidland LoRa Bridge",
      indicators = null,
    )
    assertTrue(threat.safeIndicators().isEmpty())
    val map = threat.toCreateMap("uid-1")
    assertFalse("id" in map)
    assertEquals("telecom", map["sector"])
    assertEquals("uid-1", map["userId"])
  }

  @Test
  fun `acoustic stealth defense engine computes doppler channels and firestore threat draft`() {
    val shortRange = AcousticStealthDefenseEngine.evaluateAcousticTelemetry(
      AcousticTelemetryInput(
        carrierKhz = 68.6,
        rangeMeters = 1.5,
        maskerFloorDb = 60.0,
        radialVelocityMs = 5.0,
        modulationMode = AcousticModulationMode.OOK_SHORT_RANGE,
        metamaterialFocused = true,
      ),
    )
    assertEquals(6, shortRange.channels.size)
    assertEquals(1000.0, shortRange.dopplerShiftHz, 5.0)
    assertEquals(63.0, shortRange.effectiveBitrateKbps, 0.1)
    assertTrue(shortRange.covertBypassIndex >= 70)
    assertTrue(shortRange.recommendedRegime.contains("OOK"))

    val draft = AcousticStealthDefenseEngine.toThreatDraft("uid-1", AcousticTelemetryInput(), shortRange)
    assertEquals(ThreatSector.TELECOM, draft.sectorEnum())
    assertEquals(TaskAgentArchetype.SIGINT_AG, draft.agentEnum())
  }

  @Test
  fun `faraday auth shield models covert action escalation and triggers quarantine`() {
    val safeReport = FaradayAuthShieldEngine.evaluateIdentityTelemetry(
      FaradayTelemetryInput(
        magneticFluxAnomaly = 12,
        infraredBehavioralDrift = 15,
        postBreachExposure = 18,
        endpointPosture = EndpointTrustPosture.MANAGED_HW_BOUND,
        sustainedMonths = 1,
      ),
    )
    assertEquals(EmpShellVerdict.CLEAR, safeReport.verdict)

    val highRiskReport = FaradayAuthShieldEngine.evaluateIdentityTelemetry(
      FaradayTelemetryInput(
        magneticFluxAnomaly = 82,
        infraredBehavioralDrift = 88,
        postBreachExposure = 90,
        endpointPosture = EndpointTrustPosture.LEGACY_CONTACTLESS_RSA,
        sustainedMonths = 6,
      ),
    )
    assertEquals(EmpShellVerdict.EMP_SHELL_QUARANTINE, highRiskReport.verdict)
    assertEquals(6, highRiskReport.longitudinalCurve.size)
    assertTrue(
      highRiskReport.longitudinalCurve.last().covertActionPct >
        highRiskReport.longitudinalCurve.last().microInvasionPct,
    )

    val draft = FaradayAuthShieldEngine.toThreatDraft("uid-1", FaradayTelemetryInput(), highRiskReport)
    assertEquals(TaskAgentArchetype.AI_GDV_AG, draft.agentEnum())
    assertEquals(4, ConvergedArchitectureMatrix.layers.size)
  }

  @Test
  fun `geoos lod tiers frustum bounds dem elevation and geofence breach detection work`() {
    assertEquals(LodResolutionTier.LOW, LodResolutionTier.forZoom(7.0f))
    assertEquals(LodResolutionTier.MEDIUM, LodResolutionTier.forZoom(12.5f))
    assertEquals(LodResolutionTier.MAXIMUM, LodResolutionTier.forZoom(16.5f))

    val frustum = ViewportFrustumBounds(19.0, 20.0, -156.0, -154.8)
    assertTrue(frustum.contains(19.5519, -155.0131))
    assertFalse(frustum.contains(21.3069, -157.8583))

    val maunaKeaElev = GeoOsReferenceCatalog.estimateTerrainElevationFeet(19.8207, -155.4681)
    assertTrue("Mauna Kea elevation should exceed 12,000 ft", maunaKeaElev > 12000)

    // Inside R-3103 PTA live-fire geofence center -> BREACHED
    val ptaAlerts = GeofenceEvaluator.evaluate(19.7544, -155.5332)
    assertEquals(GeofenceAlertState.BREACHED, ptaAlerts.first().state)
    assertEquals("GF-PTA-LIVE", ptaAlerts.first().zone.id)

    // Far offshore -> CLEAR
    val offshoreAlerts = GeofenceEvaluator.evaluate(18.5, -158.0)
    assertTrue(offshoreAlerts.all { it.state == GeofenceAlertState.CLEAR })
  }

  @Test
  fun `btam section x engines enforce legal auth, screen noise vs agentic, compute brandes centrality and triage`() {
    val correlator = DigitalEntityCorrelator()
    val ids = mapOf(
      "acct-a" to listOf(
        DigitalIdentifier(IdentifierType.USERNAME, "handle_1", "Facebook", 0.9),
        DigitalIdentifier(IdentifierType.DEVICE_IDENTIFIER, "dev-unauth", "Facebook", 0.95, legallyAuthorizedForDeviceData = false),
      ),
      "acct-b" to listOf(
        DigitalIdentifier(IdentifierType.USERNAME, "HANDLE_1", "Telegram", 0.85),
      ),
    )
    val obs = listOf(
      DigitalObservation("1", "acct-a", "Facebook", CommunicationSpace.PUBLIC_OPEN, 1000L, "public msg", semanticHash = "h1"),
      DigitalObservation("2", "acct-b", "Telegram", CommunicationSpace.CLOSED_OR_PRIVATE, 5000L, "private msg", semanticHash = "h2"),
    )
    val profiles = correlator.correlateEntities(ids, obs)
    assertEquals(1, profiles.size)
    assertTrue(profiles[0].migratedPublicToPrivate)
    assertTrue(profiles[0].identifiers.none { it.type == IdentifierType.DEVICE_IDENTIFIER })

    val screener = AiBehavioralScreener()
    val noiseObs = listOf(
      DigitalObservation("n1", "bot", "Telegram", CommunicationSpace.PUBLIC_OPEN, 1_000L, "spam", isContextualReply = false, semanticHash = "same"),
      DigitalObservation("n2", "bot", "Telegram", CommunicationSpace.PUBLIC_OPEN, 2_000L, "spam", isContextualReply = false, semanticHash = "same"),
      DigitalObservation("n3", "bot", "Telegram", CommunicationSpace.PUBLIC_OPEN, 3_000L, "spam", isContextualReply = false, semanticHash = "same"),
    )
    val noiseResult = screener.screenAccount("bot", noiseObs)
    assertEquals(BehavioralAutomationClass.AUTOMATED_NOISE, noiseResult.classification)
    assertEquals(AiBehavioralCategory.AUTOMATED_POSTING_SYSTEMS, noiseResult.aiCategory)
    assertFalse(noiseResult.requiresAdditionalAnalyticalReview)

    // Star/Bridge graph: hub connects leaf1, leaf2, leaf3 -> hub has highest betweenness
    val analyzer = NetworkBtamAnalyzer()
    val net = analyzer.analyzeNetwork(
      listOf(
        InteractionEdge("leaf1", "hub", 2.0, "Telegram", 10L),
        InteractionEdge("leaf2", "hub", 2.0, "Telegram", 20L),
        InteractionEdge("hub", "leaf3", 1.5, "Telegram", 30L),
      ),
    )
    val hubNode = net.first { it.accountId == "hub" }
    assertTrue(NetworkRoleInterpretation.HIGH_BETWEENNESS_BROKER in hubNode.roles)
    assertTrue(hubNode.civilLibertiesNotice.contains("Network centrality alone"))

    // Spatiotemporal convergence across 2 distinct event types within 2km & 24h
    val stCorrelator = SpatiotemporalCorrelator()
    val conv = stCorrelator.detectConvergencePoints(
      listOf(
        SpatiotemporalEvent("e1", SpatiotemporalEventType.COMMUNICATION_SPIKE, "Spike", 10_000L, 19.5519, -155.0131, "AUTH-1"),
        SpatiotemporalEvent("e2", SpatiotemporalEventType.COMMUNITY_EVENT, "Town Hall", 20_000L, 19.5530, -155.0120, "AUTH-2"),
      ),
    )
    assertEquals(1, conv.size)

    // Orchestrator triage: imminent threat bypasses to EMERGENCY_RESPONSE; Phase 6 reassessment updates phase
    val orchestrator = BtamCycleOrchestrator()
    val imminentCase = orchestrator.runAssessmentCycle(
      reports = listOf(
        AuthorizedReport(
          sourceType = AuthorizedSourceType.ORGANIZATIONAL_REPORTING_CHANNEL,
          systemDomain = SystemDomain.PHYSICAL_SECURITY,
          platform = "Internal",
          spaceType = CommunicationSpace.CLOSED_OR_PRIVATE,
          timestampEpochMs = 100L,
          rawContent = "Imminent threat report",
          legalAuthorityRef = "ORG-EMG",
          evaluation = BtamEvidenceEvaluation("Verified", 1, 0.9, 0.9),
          isImminentThreatToLife = true,
        ),
      ),
      accountIdentifiers = emptyMap(),
      observations = emptyList(),
      edges = emptyList(),
      spatiotemporalEvents = emptyList(),
      observedIndicators = emptySet(),
      observedThemes = emptySet(),
      motives = emptyList(),
      grievances = emptyList(),
      stressors = emptyList(),
      protectiveFactors = emptyList(),
    )
    assertEquals(InquiryTier.EMERGENCY_RESPONSE, imminentCase.inquiryTier)

    val baseline = BtamBaselineCaseFactory.buildOrchidlandCase(orchestrator)
    assertEquals(BtamCyclePhase.PHASE_5_THREAT_MANAGEMENT, baseline.currentPhase)
    val reassessed = orchestrator.reassessCase(
      baseline,
      MonitoringCheckpoint(
        escalationIndicatorsChanged = true,
        communicationBehaviorDelta = "Stabilized",
        newRiskFactors = emptyList(),
        mitigationEffectivenessNotes = "EAP engaged",
        updatedConcernLevel = RiskConcernLevel.LOW_CONTEXTUAL,
      ),
    )
    assertEquals(BtamCyclePhase.PHASE_6_CONTINUOUS_ASSESSMENT, reassessed.currentPhase)
    assertEquals(1, reassessed.reassessmentHistory.size)

    // Webhook adapter converts ParsedSocialSignal cleanly
    val (whReps, whObs) = SocialSignalToBtamAdapter.convert(
      listOf(ParsedSocialSignal("Telegram", "user808", "puna-public", "Highway 130 closure alert", 5000L, true)),
    )
    assertEquals(1, whReps.size)
    assertEquals(1, whObs.size)
  }

  @Test
  fun `malama hawaii theme posture and warm linen map palette are configured`() {
    val palette = com.example.model.paletteForMode(com.example.model.MapVisualThemeMode.MALAMA_WARM_LINEN)
    assertEquals(Color(0xFFFAF6EE), palette.canvasBackground)
    assertEquals(Color(0xFF3E7861), palette.legendAccent)
    assertEquals(3, com.example.ui.theme.ThemePosture.entries.size)
  }

  @Test
  fun `island roles and emblem sitemap spokes match six roundtable seats`() {
    val roles = com.example.model.IslandRole.entries
    assertEquals(6, roles.size)
    assertEquals(6, roles.map { it.seatAngleDeg }.distinct().size)
    assertEquals(
      com.example.model.IslandRole.BTAM_PREVENTION_LEAD,
      com.example.model.IslandRole.fromKey("BTAM_PREVENTION_LEAD"),
    )
    assertEquals(
      com.example.model.IslandRole.COMMUNITY_MEDIATOR,
      com.example.model.IslandRole.fromKey("UNKNOWN_ROLE"),
    )
    val spokes = com.example.model.EmblemSitemapSpoke.entries
    assertEquals(6, spokes.size)
    assertEquals(6, spokes.map { it.angleDeg }.distinct().size)

    // Center shield returns null; right (0 deg -> idx 2) and left (180 deg -> idx 5) snap cleanly
    assertEquals(
      null,
      com.example.ui.components.resolveWheelSectorIndex(
        x = 200f,
        y = 200f,
        centerX = 200f,
        centerY = 200f,
        minRimRadiusPx = 60f,
      ),
    )
    assertEquals(
      2,
      com.example.ui.components.resolveWheelSectorIndex(
        x = 340f,
        y = 200f,
        centerX = 200f,
        centerY = 200f,
        minRimRadiusPx = 60f,
      ),
    )
    assertEquals(
      5,
      com.example.ui.components.resolveWheelSectorIndex(
        x = 60f,
        y = 202f,
        centerX = 200f,
        centerY = 200f,
        minRimRadiusPx = 60f,
      ),
    )
  }

  @Test
  fun `anonymous bystander policy enforces zero collection invariants and rejects violations`() {
    val strictPolicy = NonInformationCollectionPolicy()
    strictPolicy.enforceStrictCompliance()

    var locationViolationThrown = false
    try {
      NonInformationCollectionPolicy(collectReporterLocation = true).enforceStrictCompliance()
    } catch (_: IllegalStateException) {
      locationViolationThrown = true
    }
    assertTrue(locationViolationThrown)

    var ipViolationThrown = false
    try {
      NonInformationCollectionPolicy(collectIpOrNetworkHeaders = true).enforceStrictCompliance()
    } catch (_: IllegalStateException) {
      ipViolationThrown = true
    }
    assertTrue(ipViolationThrown)

    var diskViolationThrown = false
    try {
      NonInformationCollectionPolicy(persistReportLocallyOnDevice = true).enforceStrictCompliance()
    } catch (_: IllegalStateException) {
      diskViolationThrown = true
    }
    assertTrue(diskViolationThrown)
  }

  @Test
  fun `zero collection sanitizer strips jpeg exif and com segments, quantizes timestamps, and scrubs pii`() {
    // Minimal synthetic JPEG: SOI + APP1 (EXIF/GPS) + COM (comment) + SOS + scan data + EOI
    val syntheticJpegWithExif = byteArrayOf(
      0xFF.toByte(), 0xD8.toByte(), // SOI
      0xFF.toByte(), 0xE1.toByte(), 0x00, 0x08, // APP1 length=8 (2 len bytes + 6 EXIF payload bytes)
      'E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte(), 0x00, 0x00,
      0xFF.toByte(), 0xFE.toByte(), 0x00, 0x05, // COM length=5 (2 len bytes + 3 comment bytes)
      'G'.code.toByte(), 'P'.code.toByte(), 'S'.code.toByte(),
      0xFF.toByte(), 0xDA.toByte(), 0x00, 0x04, 0x11, 0x22, // SOS + dummy scan
      0xFF.toByte(), 0xD9.toByte(), // EOI
    )
    assertFalse(ZeroCollectionSanitizer.hasNoJpegMetadataSegments(syntheticJpegWithExif))

    val stripped = ZeroCollectionSanitizer.stripJpegMetadata(syntheticJpegWithExif)
    assertTrue(ZeroCollectionSanitizer.hasNoJpegMetadataSegments(stripped))
    assertTrue(stripped.size < syntheticJpegWithExif.size)

    // Timestamp quantization rounds down cleanly to 60-minute boundary
    val oneHourMs = 60L * 60L * 1000L
    val sampleMs = 1_765_200_123_456L
    val quantized = ZeroCollectionSanitizer.quantizeTimestamp(sampleMs, bucketMinutes = 60)
    assertEquals(0L, quantized % oneHourMs)
    assertTrue(quantized <= sampleMs && sampleMs - quantized < oneHourMs)

    // PII auto-scrub redacts accidental email & phone numbers
    val scrubbed = ZeroCollectionSanitizer.scrubAccidentalContactInfo(
      text = "Contact me at witness@example.org or 808-555-1234 near the dock.",
      enabled = true,
    )
    assertFalse(scrubbed.contains("witness@example.org"))
    assertFalse(scrubbed.contains("808-555-1234"))
    assertTrue(scrubbed.contains("[REDACTED-EMAIL]"))
    assertTrue(scrubbed.contains("[REDACTED-PHONE]"))

    // Receipt hash matches 64-hex SHA-256
    val receipt = ZeroCollectionSanitizer.generateAnonymousReceipt()
    assertEquals(64, receipt.sha256HashForServer.length)
    assertEquals(receipt.sha256HashForServer, ZeroCollectionSanitizer.sha256Hex(receipt.rawPassphraseForUserOnly))
  }

  @Test
  fun `btam mapping, two way anonymous replies, and gateway memory wipe work end to end`() = runBlocking {
    val preview = EphemeralPreviewZeroCollectionTransport()
    val gateway = AnonymousBystanderGateway(preview)
    val session = AnonymousBystanderSession()
    val rawChars = "Observed threatening notes left at Puna staging shed; call witness@test.com.".toCharArray()

    val result = gateway.submitReport(
      session = session,
      category = BystanderConcernCategory.THREATENING_COMMUNICATION,
      isEmergencyImminent = true,
      rawDescription = rawChars,
      voluntaryLocationText = "Puna Staging Shed",
      rawJpegAttachments = emptyList(),
      autoScrubContactInfo = true,
    )

    // Sensitive CharArray buffer must be wiped to '\u0000' immediately after submission
    assertTrue(rawChars.all { it == '\u0000' })
    assertTrue(result.routedToEmergencyGuidance)
    assertFalse(result.deliveredViaLiveRelay)

    val queued = preview.queue.value
    assertEquals(1, queued.size)
    val payload: ZeroCollectionBystanderPayload = queued.first().payload
    assertFalse(payload.incidentDescription.contains("witness@test.com"))

    // Verify BTAM mapping preserves emergency flag and omits identity
    val btamReport = payload.toBtamAuthorizedReport()
    assertTrue(btamReport.isImminentThreatToLife)
    assertEquals("VOLUNTARY_ANONYMOUS_BYSTANDER_ZERO_COLLECTION", btamReport.legalAuthorityRef)

    // Verify anonymous two-way follow-up between BTAM analyst and bystander
    preview.postBtamTeamQuestion(payload.receiptHashSha256, "Are others currently near the shed?")
    gateway.postAnonymousFollowUp(session, result.receiptPassphrase, "Area is now clear.")
    val thread = gateway.checkFollowUpMessages(session, result.receiptPassphrase)
    assertEquals(2, thread.size)
    assertTrue(thread[0].fromBtamTeam)
    assertFalse(thread[1].fromBtamTeam)
  }

  @Test
  fun `map viewport math scales bounds with zoom, hit tests rotated adsb tracks, and builds viewport doppler wms urls`() {
    val wideBounds = MapViewportMath.computeViewportBounds(
      centerLat = OrchidlandDicmData.ORCHIDLAND_LAT,
      centerLon = OrchidlandDicmData.ORCHIDLAND_LON,
      zoomLevel = 9.0f,
      widthPx = 1080f,
      heightPx = 1920f,
    )
    val zoomedBounds = MapViewportMath.computeViewportBounds(
      centerLat = OrchidlandDicmData.ORCHIDLAND_LAT,
      centerLon = OrchidlandDicmData.ORCHIDLAND_LON,
      zoomLevel = 13.0f,
      widthPx = 1080f,
      heightPx = 1920f,
    )
    val wideLatSpan = wideBounds.maxLat - wideBounds.minLat
    val zoomedLatSpan = zoomedBounds.maxLat - zoomedBounds.minLat
    assertTrue("Higher zoom must narrow viewport lat span", zoomedLatSpan < wideLatSpan)
    assertEquals(OrchidlandDicmData.ORCHIDLAND_LAT, (zoomedBounds.minLat + zoomedBounds.maxLat) / 2.0, 0.001)
    assertEquals(OrchidlandDicmData.ORCHIDLAND_LON, (zoomedBounds.minLon + zoomedBounds.maxLon) / 2.0, 0.001)

    // Aircraft positioned slightly north-east of viewport center; verify hit-testing under 45° map rotation
    val lowAltTrack = AdsbTrack(
      icao24 = "a80801",
      callsign = "HAL45",
      latitude = OrchidlandDicmData.ORCHIDLAND_LAT + 0.04,
      longitude = OrchidlandDicmData.ORCHIDLAND_LON + 0.03,
      altitudeFeet = 6500,
      velocityKnots = 245.0,
      headingDeg = 72.0,
    )
    val highAltTrack = AdsbTrack(
      icao24 = "a80802",
      callsign = "UAL300",
      latitude = OrchidlandDicmData.ORCHIDLAND_LAT,
      longitude = OrchidlandDicmData.ORCHIDLAND_LON,
      altitudeFeet = 34000,
      velocityKnots = 460.0,
      headingDeg = 250.0,
    )
    val (projX, projY) = MapViewportMath.projectToScreen(
      lat = lowAltTrack.latitude,
      lon = lowAltTrack.longitude,
      centerLat = OrchidlandDicmData.ORCHIDLAND_LAT,
      centerLon = OrchidlandDicmData.ORCHIDLAND_LON,
      zoomLevel = 11.0f,
      rotationDeg = 45f,
      widthPx = 1000f,
      heightPx = 1600f,
    )
    val hit = MapViewportMath.findNearestTrack(
      tapX = projX + 6f,
      tapY = projY - 4f,
      tracks = listOf(lowAltTrack, highAltTrack),
      altitudeBand = AirspaceAltitudeBand.ALL,
      centerLat = OrchidlandDicmData.ORCHIDLAND_LAT,
      centerLon = OrchidlandDicmData.ORCHIDLAND_LON,
      zoomLevel = 11.0f,
      rotationDeg = 45f,
      widthPx = 1000f,
      heightPx = 1600f,
      maxRadiusPx = 40f,
    )
    assertEquals("a80801", hit?.icao24)

    // Altitude band filtering excludes high-altitude aircraft when filtered to SURFACE_TO_2500
    val filteredOut = MapViewportMath.findNearestTrack(
      tapX = 500f,
      tapY = 800f,
      tracks = listOf(highAltTrack),
      altitudeBand = AirspaceAltitudeBand.SURFACE_TO_2500,
      centerLat = OrchidlandDicmData.ORCHIDLAND_LAT,
      centerLon = OrchidlandDicmData.ORCHIDLAND_LON,
      zoomLevel = 11.0f,
      rotationDeg = 0f,
      widthPx = 1000f,
      heightPx = 1600f,
      maxRadiusPx = 40f,
    )
    assertEquals(null, filteredOut)

    // Viewport-aligned NOAA Doppler WMS URL formatting with radar site and cache buster
    val wmsUrl = HawaiiDopplerUrlBuilder.buildViewportWmsRadarUrl(
      site = HawaiiDopplerUrlBuilder.RadarSite.PHWA_SOUTH,
      bounds = ViewportFrustumBounds(19.1234, 19.9876, -155.8765, -154.6543),
      width = 768,
      height = 768,
      cacheBuster = 998877L,
    )
    assertTrue(wmsUrl.contains("LAYERS=phwa_sr_bvel"))
    assertTrue(wmsUrl.contains("BBOX=19.1234,-155.8765,19.9876,-154.6543"))
    assertTrue(wmsUrl.endsWith("&_t=998877"))
  }

  @Test
  fun `rotation aware screen pan tracks finger 1 to 1 and wms dimensions preserve viewport aspect ratio`() {
    val startLat = OrchidlandDicmData.ORCHIDLAND_LAT
    val startLon = OrchidlandDicmData.ORCHIDLAND_LON
    val zoom = 11.5f
    val w = 1080f
    val h = 1920f

    // At 0° rotation, dragging finger down (+100px) pulls northern area into center (centerLat increases)
    val (lat0, lon0) = MapViewportMath.applyScreenPan(startLat, startLon, panX = 100f, panY = 100f, zoom, 0f, w, h)
    assertTrue("Dragging down at 0° should move center North", lat0 > startLat)
    assertTrue("Dragging right at 0° should move center West", lon0 < startLon)

    // At +90° CW rotation (North points right), dragging finger right (+100px) pulls southern area into center
    val (lat90, lon90) = MapViewportMath.applyScreenPan(startLat, startLon, panX = 100f, panY = 0f, zoom, 90f, w, h)
    assertTrue("Dragging right at 90° CW should move center South", lat90 < startLat)
    assertEquals(startLon, lon90, 0.0001)

    // Exact 1:1 tracking check: dragging a projected point by (+panX, +panY) puts it at (origX + panX, origY + panY)
    val sampleLat = startLat + 0.03
    val sampleLon = startLon - 0.02
    val rot = 37f
    val (beforeX, beforeY) = MapViewportMath.projectToScreen(sampleLat, sampleLon, startLat, startLon, zoom, rot, w, h)
    val (pannedLat, pannedLon) = MapViewportMath.applyScreenPan(startLat, startLon, panX = 85f, panY = -45f, zoom, rot, w, h)
    val (afterX, afterY) = MapViewportMath.projectToScreen(sampleLat, sampleLon, pannedLat, pannedLon, zoom, rot, w, h)
    assertEquals(beforeX + 85f, afterX, 1.5f)
    assertEquals(beforeY - 45f, afterY, 1.5f)

    // Portrait and landscape aspect-matched WMS dimensions
    val (pW, pH) = MapViewportMath.aspectMatchedWmsDimensions(1080f, 1920f, maxDim = 768)
    assertEquals(768, pH)
    assertTrue("Portrait WMS width should be narrower than height", pW in 400..460)
    val (lW, lH) = MapViewportMath.aspectMatchedWmsDimensions(1920f, 1080f, maxDim = 768)
    assertEquals(768, lW)
    assertTrue("Landscape WMS height should be shorter than width", lH in 400..460)
  }

  @Test
  fun `startup disclosures catalog covers all apis and webhooks with unique ids and legal disclaimers`() {
    val all = StartupDisclosuresCatalog.allIntegrations
    assertEquals(21, all.size)

    val uniqueIds = all.map { it.id }.toSet()
    assertEquals("Every API and webhook must have a unique ID", all.size, uniqueIds.size)
    assertTrue(all.all { it.id.isNotBlank() && it.name.isNotBlank() && it.purpose.isNotBlank() && it.endpointOrTarget.isNotBlank() })

    val requiredIds = setOf(
      "NASA-GIBS-WMS",
      "NASA-EONET-V3",
      "NOAA-NCEP-WMS",
      "OPENSKY-ADSB-STATES",
      "FAA-TFR-EXPORT",
      "STAC-SENTINEL-2-L2A",
      "OSM-RASTER-TILES",
      "OPENSEAMAP-SEAMARKS",
      "bystanderSubmitReport",
      "bystanderFetchReplies",
      "bystanderPostReply",
      "WEBHOOK-FB-GRAPH-INGEST",
      "WEBHOOK-TG-BOT-INGEST",
      "WEBHOOK-ADVISORY-DISPATCH",
      "USGS-HVO-WEBCAMS",
      "faa-hilo-e",
      "UH-MKWC-WEBCAMS",
      "HILO-BAY-CAM",
      "FIREBASE-AI-LOGIC",
      "FIREBASE-AUTH-GOOGLE-CM",
      "FIREBASE-FIRESTORE",
    )
    assertTrue("Catalog missing required API/webhook IDs", uniqueIds.containsAll(requiredIds))

    // Legal text explicitly states non-affiliation, non-endorsement, and use at own risk
    assertTrue(StartupDisclosuresCatalog.NON_AFFILIATION_BODY.contains("NOT affiliated", ignoreCase = true))
    assertTrue(StartupDisclosuresCatalog.NON_ENDORSEMENT_BODY.contains("endorsement", ignoreCase = true))
    assertTrue(StartupDisclosuresCatalog.USE_AT_OWN_RISK_BODY.contains("AS IS"))
    assertTrue(StartupDisclosuresCatalog.USE_AT_OWN_RISK_BODY.contains("911"))

    // Category and query filtering
    val webhooks = StartupDisclosuresCatalog.filterIntegrations(IntegrationCategory.WEBHOOKS_RELAYS)
    assertEquals(6, webhooks.size)
    assertTrue(webhooks.any { it.id == "bystanderSubmitReport" })
    assertTrue(webhooks.any { it.id == "WEBHOOK-ADVISORY-DISPATCH" })

    val phwaMatches = StartupDisclosuresCatalog.filterIntegrations(null, "phwa_sr_bvel")
    assertEquals(1, phwaMatches.size)
    assertEquals("NOAA-NCEP-WMS", phwaMatches.first().id)
  }

  @Test
  fun `roundtable 3d projector sorts depth, computes focus camera, and verifies graph integrity`() {
    val allNodes = Roundtable3dCatalog.nodes
    val nodeIds = allNodes.map { it.id }.toSet()
    assertEquals(17, allNodes.size)
    assertEquals(allNodes.size, nodeIds.size)
    assertEquals(6, allNodes.count { it.layer == RoundtableLayer.PARTICIPANTS })
    assertEquals(6, allNodes.count { it.layer == RoundtableLayer.INITIATIVES })
    assertEquals(5, allNodes.count { it.layer == RoundtableLayer.REGIONS })

    // Every edge, milestone, and regional metric references valid node IDs
    assertTrue(Roundtable3dCatalog.edges.all { it.fromId in nodeIds && it.toId in nodeIds })
    assertTrue(Roundtable3dCatalog.milestones.all { it.linkedNodeId in nodeIds })
    assertTrue(Roundtable3dCatalog.regionalMetrics.all { it.linkedNodeId in nodeIds })

    // Perspective projection sorts strictly back-to-front by depthZ
    val projected = Roundtable3dProjector.projectNodesSorted(
      nodes = allNodes,
      yawDeg = 18f,
      pitchDeg = 34f,
      panX = 0f,
      panY = 0f,
      zoom = 1.0f,
      viewportWidth = 1080f,
      viewportHeight = 1920f,
    )
    assertEquals(allNodes.size, projected.size)
    for (i in 1 until projected.size) {
      assertTrue(projected[i].point.depthZ >= projected[i - 1].point.depthZ)
    }

    // Elevated nodes sit visually above their ground shadows on screen
    projected.forEach { item ->
      assertTrue("Elevated node should render above its tabletop shadow", item.point.screenY < item.point.groundShadowY)
    }

    // Click-to-focus computes bounded pitch/zoom and hitTest returns exact front-most node
    val target = Roundtable3dCatalog.findNodeById("init_coastal_watch")!!
    val focusCam = Roundtable3dProjector.computeFocusCamera(target)
    assertTrue(focusCam.pitchDeg in Roundtable3dProjector.MIN_PITCH_DEG..Roundtable3dProjector.MAX_PITCH_DEG)
    assertTrue(focusCam.zoom in Roundtable3dProjector.MIN_ZOOM..Roundtable3dProjector.MAX_ZOOM)

    val frontNode = projected.last()
    val hit = Roundtable3dProjector.hitTestNode(
      projectedBackToFront = projected,
      tapX = frontNode.point.screenX,
      tapY = frontNode.point.screenY,
      hitRadiusPx = 40f,
    )
    assertEquals(frontNode.node.id, hit?.id)
  }

  @Test
  fun `secret vault validator enforces https, blocks ssrf hosts, masks values, and switches runtime relay`() {
    assertEquals(null, SecretVaultValidator.validateHttpsEndpoint("https://hooks.veriscope-example.org/advisory"))
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("http://hooks.example.org/advisory") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://localhost/hook") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://127.0.0.1/hook") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://169.254.169.254/latest") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://10.0.0.5/internal") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://192.168.1.10/internal") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://172.16.0.9/internal") != null)
    assertTrue(SecretVaultValidator.validateHttpsEndpoint("https://user:pass@hooks.example.org/a") != null)

    assertEquals("••••••••7890", SecretVaultValidator.maskSecret("tok_live_1234567890"))
    assertEquals("https://hooks.example.org/••••", SecretVaultValidator.maskSecret("https://hooks.example.org/secret/path", isUrl = true))

    // Runtime Anonymous Bystander HTTPS relay override & clean revert
    AnonymousBystanderProvider.updateRuntimeRelayUrl("https://us-west1-demo.cloudfunctions.net")
    assertTrue(AnonymousBystanderProvider.isUsingLiveHttpsRelay)
    AnonymousBystanderProvider.updateRuntimeRelayUrl(null)
    assertFalse(AnonymousBystanderProvider.isUsingLiveHttpsRelay)
  }
}

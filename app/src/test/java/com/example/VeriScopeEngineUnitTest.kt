package com.example

import androidx.compose.ui.graphics.Color
import com.example.groundops.coop.CommandAuthority
import com.example.groundops.coop.CoopState
import com.example.groundops.coop.OpsPosture
import com.example.groundops.coop.StayBehindStateMachine
import com.example.groundops.crypto.AuthorityVerifier
import com.example.groundops.crypto.BystanderSanitizer
import com.example.groundops.data.HubResourceSummary
import com.example.groundops.export.GroundOpsDataExporter
import com.example.groundops.proto.GroundOpsWireCodec
import com.example.groundops.proto.HazardType
import com.example.groundops.proto.HubSite
import com.example.groundops.proto.PacketEnvelope
import com.example.groundops.proto.PacketPayload
import com.example.groundops.proto.PacketPriority
import com.example.groundops.proto.RoleMode
import com.example.groundops.transport.MeshtasticSerialFramer
import com.example.groundops.transport.PrivateAppPacketCodec
import com.example.watch.AiSocialScraperEngine
import com.example.watch.WatchCategory
import com.example.watch.WatchRiskLevel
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
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.ParsedSocialSignal
import com.example.network.PtaAdvisoryParser
import com.example.network.SatelliteImageryLayer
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
import com.example.bystander.toZeroCollectionWatchSummary
import com.example.model.AggregateSystemHealth
import com.example.model.BigIslandDistrict
import com.example.model.DopplerRadarProduct
import com.example.model.HawaiiNexradSite
import com.example.model.HdotOverlayCategory
import com.example.model.NexradProductCode
import com.example.model.NexradRelativeTimeStep
import com.example.model.NwsAlertCategory
import com.example.model.OperationalDomain
import com.example.model.ProviderHealthStatus
import com.example.model.ProviderHealthTelemetry
import com.example.model.WeatherAutomationRuleId
import com.example.model.WeatherForecastLayer
import com.example.model.WebhookPipelineStage
import com.example.network.HawaiiEmergencyManagementCatalog
import com.example.network.HawaiiNexradTileEngine
import com.example.network.HdotGoAkamaiRepository
import com.example.network.NoaaSatelliteMapsImageServerBuilder
import com.example.network.NwsHawaiiAlertsRepository
import com.example.network.WeatherForecastUrlBuilder
import com.example.security.PreWiredSecretSlot
import com.example.security.SecretVaultValidator
import com.example.tools.CrossLayerCorrelationEngine
import com.example.tools.WeatherWebhookEngine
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
  fun `groundops proto3 codec, bystander sanitizer, lora serial framing, and coop stay behind state machine work end to end`() {
    // 1. BystanderSanitizer enforces 1km grid snap, 5-min time quantization, PII/MAC/IMEI scrub, and <200B LoRa MTU
    val rawEpochSec = 1_765_200_199L
    val envelope = BystanderSanitizer.buildAnonymousHazardEnvelope(
      hazardType = HazardType.HAZARD_POWER_FIBER_CUT,
      rawLat = 19.55342,
      rawLon = -155.01489,
      severity = 4,
      rawNote = "Cut line near Orchidland MAC AA:BB:CC:DD:EE:FF IMEI 354123456789012 call 808-555-0199",
      nowEpochSec = rawEpochSec,
    )
    assertEquals(RoleMode.ROLE_ANONYMOUS_BYSTANDER, envelope.roleMode)
    assertEquals("", envelope.senderCallsign)
    assertTrue(envelope.ed25519Signature.isEmpty())
    assertEquals(0L, envelope.createdEpochSec % BystanderSanitizer.TIMESTAMP_QUANTUM_SEC)
    val haz = envelope.payload as PacketPayload.HazardReport
    assertEquals(19.55, haz.latitude, 0.001)
    assertEquals(-155.01, haz.longitude, 0.001)
    assertFalse(haz.shortNote.contains("AA:BB:CC:DD:EE:FF"))
    assertFalse(haz.shortNote.contains("808-555-0199"))
    assertTrue(haz.shortNote.length <= BystanderSanitizer.LORA_MAX_NOTE_CHARS)

    // Proto3 encode/decode round-trip & LoRa 200B MTU compliance
    val encoded = GroundOpsWireCodec.encode(envelope)
    assertTrue("LoRa bystander packet must be <= 200B, was ${encoded.size}B", encoded.size <= GroundOpsWireCodec.LORA_MAX_MTU_BYTES)
    val decoded = PacketEnvelope.parseFrom(encoded)
    assertEquals(envelope.uuidHex(), decoded.uuidHex())
    assertEquals(RoleMode.ROLE_ANONYMOUS_BYSTANDER, decoded.roleMode)
    val decodedHaz = decoded.payload as PacketPayload.HazardReport
    assertEquals(HazardType.HAZARD_POWER_FIBER_CUT, decodedHaz.hazardType)
    assertEquals(haz.latE5, decodedHaz.latE5)
    assertEquals(haz.lonE5, decodedHaz.lonE5)

    // MTU degradation strips heavy thumbnail and truncates long operator notes under 200B
    val heavyOperatorPacket = PacketEnvelope(
      roleMode = RoleMode.ROLE_FOB_LEAD,
      priority = PacketPriority.PRIORITY_HAZARD_REPORT,
      senderCallsign = "PUNA-FOB-40",
      payload = PacketPayload.HazardReport(
        hazardType = HazardType.HAZARD_ALBIZIA_DOWN,
        latE5 = 1_955_190,
        lonE5 = -15_501_310,
        severity = 4,
        shortNote = "Massive albizia trunk across both lanes of Highway 130 near 40th Ave blocking southbound traffic",
        optionalThumbnailBytes = ByteArray(1024) { 0x5A },
      ),
    )
    val degraded = heavyOperatorPacket.degradeForMtu(GroundOpsWireCodec.LORA_MAX_MTU_BYTES)
    assertTrue(GroundOpsWireCodec.encode(degraded).size <= GroundOpsWireCodec.LORA_MAX_MTU_BYTES)
    assertTrue((degraded.payload as PacketPayload.HazardReport).optionalThumbnailBytes.isEmpty())

    // 2. Meshtastic PortNum.PRIVATE_APP (256) wrapper + 0x94 0xC3 USB-OTG Serial Framer
    val toRadio = PrivateAppPacketCodec.encodeToRadio(encoded, channelIndex = 1, hopLimit = 3)
    val framed = MeshtasticSerialFramer.frame(toRadio)
    assertEquals(MeshtasticSerialFramer.START_BYTE_1, framed[0])
    assertEquals(MeshtasticSerialFramer.START_BYTE_2, framed[1])
    val decoder = MeshtasticSerialFramer.StreamDecoder()
    val part1 = decoder.feed(framed.copyOfRange(0, 7))
    val part2 = decoder.feed(framed.copyOfRange(7, framed.size))
    assertTrue(part1.isEmpty())
    assertEquals(1, part2.size)
    assertTrue(toRadio.contentEquals(part2.first()))

    // 3. Deterministic Stay-Behind COOP State Machine (30m -> RED, 24h -> BLACK, asymmetric signed stand-down)
    val baseTime = 1_765_200_000L
    val verifier = AuthorityVerifier()
    val coop = StayBehindStateMachine(
      verifier = verifier,
      initialState = CoopState(
        posture = OpsPosture.GREEN,
        authority = CommandAuthority.COUNTY_CENTRALIZED,
        lastAuthoritySequenceNum = 1L,
        lastCivilDefenseHeartbeatSec = baseTime,
      ),
    )
    // WAN lost at t=0 -> AMBER
    val sAmber = coop.evaluateConnectivity(wanReachable = false, nowEpochSec = baseTime + 10L)
    assertEquals(OpsPosture.AMBER, sAmber.posture)
    // WAN lost >= 30m -> RED + PUNA_KAU_SECTOR_LEAD + OLED Tactical auto-engage
    val sRed = coop.evaluateConnectivity(wanReachable = false, nowEpochSec = baseTime + 1_820L)
    assertEquals(OpsPosture.RED, sRed.posture)
    assertEquals(CommandAuthority.PUNA_KAU_SECTOR_LEAD, sRed.authority)
    assertTrue(sRed.posture.autoEngagesOledTactical)

    // Unverified stand-down to GREEN is strictly rejected
    assertTrue(coop.escalatePosture(OpsPosture.GREEN, "Unverified spoof").isFailure)

    // 24h Civil Defense timeout -> BLACK + LOCAL_FOB_STAY_BEHIND
    val sBlack = coop.evaluateConnectivity(wanReachable = false, nowEpochSec = baseTime + 86_500L)
    assertEquals(OpsPosture.BLACK, sBlack.posture)
    assertEquals(CommandAuthority.LOCAL_FOB_STAY_BEHIND, sBlack.authority)

    // Replay sequence number (seq <= 1) rejected even if validly signed
    val replayToken = verifier.signAuthorityToken(
      targetPostureCode = OpsPosture.GREEN.code,
      authorityCode = CommandAuthority.COUNTY_CENTRALIZED.code,
      sequenceNum = 1L,
      designatedLeadCallsign = "HCCD-OPS",
      activeFobSite = HubSite.UPPER_AINALOA_CENTRAL,
      reason = "Replay attempt",
    )
    assertTrue(coop.applySignedAuthorityToken(replayToken, nowEpochSec = baseTime + 87_000L).isFailure)

    // Tampered signature rejected
    val validToken = verifier.signAuthorityToken(
      targetPostureCode = OpsPosture.GREEN.code,
      authorityCode = CommandAuthority.COUNTY_CENTRALIZED.code,
      sequenceNum = 2L,
      designatedLeadCallsign = "HCCD-OPS",
      activeFobSite = HubSite.UPPER_AINALOA_CENTRAL,
      reason = "Official County Civil Defense stand-down",
    )
    val tampered = validToken.copy(signatureBytes = validToken.signatureBytes.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() })
    assertTrue(coop.applySignedAuthorityToken(tampered, nowEpochSec = baseTime + 87_000L).isFailure)

    // Authentic signed token with seq #2 succeeds -> returns cleanly to GREEN
    val standDown = coop.applySignedAuthorityToken(validToken, nowEpochSec = baseTime + 87_000L)
    assertTrue(standDown.isSuccess)
    assertEquals(OpsPosture.GREEN, standDown.getOrThrow().posture)
    assertEquals(2L, standDown.getOrThrow().lastAuthoritySequenceNum)

    // 4. Multi-Agency Watch AI Social Scraper deterministic classifier, convergence, & Civil Defense CSV export
    val ctItem = AiSocialScraperEngine.classifySignal(
      sourcePlatform = "Telegram Watch",
      channelLabel = "Puna Public Ops",
      text = "Suspicious perimeter breach and sabotage reported near Orchidland substation and Hwy 130.",
      timestampMs = baseTime * 1000L,
      corroborated = true,
    )
    assertEquals(WatchCategory.COUNTER_TERROR_WATCH, ctItem.watchCategory)
    assertTrue(ctItem.riskLevel == WatchRiskLevel.HIGH || ctItem.riskLevel == WatchRiskLevel.CRITICAL)
    assertTrue(ctItem.latitude != null && ctItem.longitude != null)

    val conv = AiSocialScraperEngine.extractConvergencePoints(listOf(ctItem))
    assertEquals(1, conv.size)

    val anomalies = AiSocialScraperEngine.buildDigitalTrafficAnomalies(
      hdotIncidents = HdotGoAkamaiRepository.defaultBigIslandCorridors(),
      adsbTracks = emptyList(),
      nwsAlerts = emptyList(),
      watchItems = listOf(ctItem),
      loRaConnected = false,
    )
    assertEquals(4, anomalies.size)

    val csv = GroundOpsDataExporter.buildInventoriesCsv(
      listOf(HubResourceSummary("ORCHIDLAND_40TH_FOB", "WATER_GAL", 12_500L, baseTime * 1000L)),
    )
    assertTrue(csv.contains("hub_site,resource_key,net_quantity,last_updated_ms"))
    assertTrue(csv.contains("ORCHIDLAND_40TH_FOB,WATER_GAL,12500"))
  }

  @Test
  fun `malama hawaii theme posture and warm linen map palette are configured`() {
    val palette = com.example.model.paletteForMode(com.example.model.MapVisualThemeMode.MALAMA_WARM_LINEN)
    assertEquals(Color(0xFFFAF6EE), palette.canvasBackground)
    assertEquals(Color(0xFF3E7861), palette.legendAccent)
    assertEquals(4, com.example.ui.theme.ThemePosture.entries.size)
  }

  @Test
  fun `island roles and emblem sitemap spokes match six roundtable seats`() {
    val roles = com.example.model.IslandRole.entries
    assertEquals(6, roles.size)
    assertEquals(6, roles.map { it.seatAngleDeg }.distinct().size)
    assertEquals(
      com.example.model.IslandRole.WATCH_COMMANDER,
      com.example.model.IslandRole.fromKey("WATCH_COMMANDER"),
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
  fun `watch desk mapping, two way anonymous replies, and gateway memory wipe work end to end`() = runBlocking {
    val preview = EphemeralPreviewZeroCollectionTransport()
    val gateway = AnonymousBystanderGateway(preview)
    val session = AnonymousBystanderSession()
    val rawChars = "Observed suspicious device near Puna staging shed; call witness@test.com.".toCharArray()

    val result = gateway.submitReport(
      session = session,
      category = BystanderConcernCategory.SUSPICIOUS_RECONNAISSANCE,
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

    // Verify Multi-Agency Watch Desk mapping preserves emergency flag and omits identity
    val watchSummary = payload.toZeroCollectionWatchSummary()
    assertTrue(watchSummary.contains("Zero-PII Attested"))
    val scrapedItem = AiSocialScraperEngine.fromAnonymousBystander(payload)
    assertEquals("Anonymous Bystander", scrapedItem.sourcePlatform)
    assertTrue(scrapedItem.riskScore >= 60)

    // Verify anonymous two-way follow-up between Watch Desk analyst and bystander
    preview.postWatchDeskQuestion(payload.receiptHashSha256, "Are others currently near the shed?")
    gateway.postAnonymousFollowUp(session, result.receiptPassphrase, "Area is now clear.")
    val thread = gateway.checkFollowUpMessages(session, result.receiptPassphrase)
    assertEquals(2, thread.size)
    assertTrue(thread[0].fromWatchDesk)
    assertFalse(thread[1].fromWatchDesk)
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

    // Viewport-aligned NOAA Doppler WMS URL formatting with valid GeoServer workspace, STYLES, and cache buster
    val wmsUrl = HawaiiDopplerUrlBuilder.buildViewportWmsRadarUrl(
      site = HawaiiDopplerUrlBuilder.RadarSite.PHWA_SOUTH,
      bounds = ViewportFrustumBounds(19.1234, 19.9876, -155.8765, -154.6543),
      width = 768,
      height = 768,
      cacheBuster = 998877L,
    )
    assertTrue(wmsUrl.contains("/geoserver/phwa/wms?"))
    assertTrue(wmsUrl.contains("LAYERS=phwa_sr_bref"))
    assertTrue(wmsUrl.contains("STYLES="))
    assertTrue(wmsUrl.contains("BBOX=19.1234,-155.8765,19.9876,-154.6543"))
    assertTrue(wmsUrl.endsWith("&_t=998877"))

    val velUrl = HawaiiDopplerUrlBuilder.buildViewportWmsRadarUrl(
      site = HawaiiDopplerUrlBuilder.RadarSite.PHWA_VELOCITY,
      bounds = ViewportFrustumBounds(19.1234, 19.9876, -155.8765, -154.6543),
    )
    assertTrue(velUrl.contains("/geoserver/phwa/wms?"))
    assertTrue(velUrl.contains("LAYERS=phwa_sr_bvel"))

    // Resilient NOAA radar fallback chain covers workspace WMS, root GeoServer WMS, MRMS mosaic, and nowCOAST NEXRAD
    val radarChain = HawaiiDopplerUrlBuilder.buildResilientViewportRadarUrls(
      site = HawaiiDopplerUrlBuilder.RadarSite.PHKM_KOHALA,
      bounds = ViewportFrustumBounds(19.1, 20.3, -156.1, -154.8),
    )
    assertEquals(4, radarChain.size)
    assertTrue(radarChain[0].contains("/geoserver/phkm/wms?"))
    assertTrue(radarChain[1].contains("/geoserver/wms?") && radarChain[1].contains("LAYERS=phkm:phkm_sr_bref"))
    assertTrue(radarChain[2].contains("/geoserver/hawaii/wms?") && radarChain[2].contains("LAYERS=hawaii_bref_qcd"))
    assertTrue(radarChain[3].contains("nowcoast.noaa.gov"))
  }

  @Test
  fun `nasa gibs and noaa goes satellite builders align to viewport, omit invalid dates, and provide resilient fallbacks`() {
    val bounds = ViewportFrustumBounds(19.15, 20.05, -155.85, -154.75)

    // Default Latest mode omits TIME so GIBS always serves its latest valid UTC observation
    val latestUrl = NasaGibsUrlBuilder.buildViewportWmsUrl(
      bounds = bounds,
      width = 576,
      height = 1024,
      layer = SatelliteImageryLayer.VIIRS_SNPP,
      isoDate = "",
    )
    assertTrue(latestUrl.contains("gibs.earthdata.nasa.gov/wms/epsg4326/best/wms.cgi"))
    assertTrue(latestUrl.contains("LAYERS=VIIRS_SNPP_CorrectedReflectance_TrueColor"))
    assertTrue(latestUrl.contains("STYLES=default"))
    assertTrue(latestUrl.contains("WIDTH=576&HEIGHT=1024"))
    assertFalse("Latest mode must omit TIME parameter", latestUrl.contains("TIME="))

    // Resilient chain for dated VIIRS SNPP steps through dated -> latest -> NOAA-20 -> Blue Marble
    val chain = NasaGibsUrlBuilder.buildResilientViewportUrls(
      bounds = bounds,
      width = 576,
      height = 1024,
      layer = SatelliteImageryLayer.VIIRS_SNPP,
      isoDate = "2026-10-15",
    )
    assertEquals(4, chain.size)
    assertTrue(chain[0].contains("TIME=2026-10-15"))
    assertFalse(chain[1].contains("TIME="))
    assertTrue(chain[2].contains("VIIRS_NOAA20_CorrectedReflectance_TrueColor"))
    assertTrue(chain[3].contains("BlueMarble_NextGeneration"))
    assertFalse(chain[3].contains("TIME="))

    // NOAA GOES-18 direct Hawaii sector URL & viewport WMS 1.1.1 (lon,lat order)
    val goesDirect = NoaaGoesSatelliteUrlBuilder.buildHawaiiSectorImageUrl(
      band = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR,
      resolutionPx = 1200,
      cacheBuster = 42L,
    )
    assertEquals(
      "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/GEOCOLOR/1200x1200.jpg?_t=42",
      goesDirect,
    )
    val goesWms = NasaGibsUrlBuilder.buildViewportWmsUrl(
      bounds = bounds,
      width = 640,
      height = 960,
      layer = SatelliteImageryLayer.NOAA_GOES_WEST_IR,
    )
    assertTrue(goesWms.contains("mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_ir.cgi"))
    assertTrue(goesWms.contains("VERSION=1.1.1"))
    assertTrue(goesWms.contains("SRS=EPSG:4326"))
    assertTrue(goesWms.contains("BBOX=-155.85000,19.15000,-154.75000,20.05000"))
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
    assertEquals(34, all.size)

    val uniqueIds = all.map { it.id }.toSet()
    assertEquals("Every API and webhook must have a unique ID", all.size, uniqueIds.size)
    assertTrue(all.all { it.id.isNotBlank() && it.name.isNotBlank() && it.purpose.isNotBlank() && it.endpointOrTarget.isNotBlank() })

    val requiredIds = setOf(
      "NASA-GIBS-WMS",
      "NOAA-GOES18-STAR",
      "IEM-GOES-WEST-WMS",
      "NASA-EONET-V3",
      "NOAA-NCEP-WMS",
      "OPENSKY-ADSB-STATES",
      "FAA-TFR-EXPORT",
      "STAC-SENTINEL-2-L2A",
      "OSM-RASTER-TILES",
      "OPENSEAMAP-SEAMARKS",
      "NWS-ALERTS-HI",
      "HDOT-HIGIS-TRANSPORT",
      "NOAA-SATELLITEMAPS-24H",
      "IEM-NEXRAD-RIDGE-4SITE",
      "NWS-RADAR-STATION-API",
      "HAWAII-COUNTY-GIS-CD",
      "FEMA-OPENFEMA-HI",
      "bystanderSubmitReport",
      "bystanderFetchReplies",
      "bystanderPostReply",
      "WEBHOOK-FB-GRAPH-INGEST",
      "WEBHOOK-TG-BOT-INGEST",
      "WEBHOOK-ADVISORY-DISPATCH",
      "WEBHOOK-WEATHER-AUTOMATION",
      "PUBLIC-SOCIAL-SCRAPER",
      "GROUNDOPS-EDGE-SYNC",
      "USGS-HVO-WEBCAMS",
      "faa-hilo-e",
      "UH-MKWC-WEBCAMS",
      "HILO-BAY-CAM",
      "GOAKAMAI-TRAFFIC-CAMS",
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
    assertEquals(9, webhooks.size)
    assertTrue(webhooks.any { it.id == "bystanderSubmitReport" })
    assertTrue(webhooks.any { it.id == "WEBHOOK-ADVISORY-DISPATCH" })
    assertTrue(webhooks.any { it.id == "WEBHOOK-WEATHER-AUTOMATION" })
    assertTrue(webhooks.any { it.id == "PUBLIC-SOCIAL-SCRAPER" })
    assertTrue(webhooks.any { it.id == "GROUNDOPS-EDGE-SYNC" })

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

  @Test
  fun `alohaisaiah planetary app modules constellation has unique satellites, valid edges, and clean projection`() {
    val moduleNodes = Roundtable3dCatalog.nodesForMode(com.example.model.PlanetaryOrbitalMode.APP_MODULES)
    val moduleEdges = Roundtable3dCatalog.edgesForMode(com.example.model.PlanetaryOrbitalMode.APP_MODULES)
    val ids = moduleNodes.map { it.id }.toSet()

    assertEquals(8, moduleNodes.size)
    assertEquals(8, ids.size)
    assertTrue(moduleEdges.isNotEmpty())
    assertTrue(moduleEdges.all { it.fromId in ids && it.toId in ids })
    assertEquals("mod_geospatial_map", Roundtable3dCatalog.findNodeById("mod_geospatial_map")?.id)
    assertTrue(Roundtable3dCatalog.connectedNodeIds("mod_geospatial_map").contains("mod_satellite_feeds"))

    val projected = Roundtable3dProjector.projectNodesSorted(
      nodes = moduleNodes,
      yawDeg = 12f,
      pitchDeg = 30f,
      panX = 0f,
      panY = 0f,
      zoom = 1.0f,
      viewportWidth = 1080f,
      viewportHeight = 1920f,
    )
    assertEquals(8, projected.size)
  }

  @Test
  fun `hawaii multi agency nws alerts, 8 step weather webhook rules, correlation engine, and 7 band goes urls work end to end`() {
    // 1. NWS event classification & UGC fallback polygon synthesis
    assertEquals(NwsAlertCategory.FLASH_FLOOD_WARNING, NwsHawaiiAlertsRepository.classifyNwsEvent("Flash Flood Warning"))
    assertEquals(NwsAlertCategory.WIND_ADVISORY, NwsHawaiiAlertsRepository.classifyNwsEvent("High Wind Warning"))
    assertEquals(NwsAlertCategory.HIGH_SURF_WARNING, NwsHawaiiAlertsRepository.classifyNwsEvent("High Surf Warning"))
    val punaPoly = NwsHawaiiAlertsRepository.fallbackPolygonForZones(listOf("HIZ025"), "Puna")
    val kohalaPoly = NwsHawaiiAlertsRepository.fallbackPolygonForZones(listOf("HIZ026"), "Kohala")
    assertTrue(punaPoly.size >= 4)
    assertTrue(kohalaPoly.size >= 4)

    val parsedAlerts = listOf(
      WeatherWebhookEngine.buildRuleDrillAlert(WeatherAutomationRuleId.FLOOD_WARNING_RULE),
      WeatherWebhookEngine.buildRuleDrillAlert(WeatherAutomationRuleId.HIGH_WIND_WARNING_RULE),
    )
    assertEquals(NwsAlertCategory.FLASH_FLOOD_WARNING, parsedAlerts[0].category)
    assertEquals(NwsAlertCategory.WIND_ADVISORY, parsedAlerts[1].category)

    // 2. 8-Step Weather Webhook Engine executes Rules #1, #2, #3 & surfaces nearby cameras
    val cameras = HdotGoAkamaiRepository.defaultGoAkamaiAndHawaiiCameras("10:15 HST")
    val plan = WeatherWebhookEngine.processAlertsThroughPipeline(
      alerts = parsedAlerts,
      enabledRules = WeatherAutomationRuleId.entries.toSet(),
      cameras = cameras,
      outboundWebhookConfigured = true,
    )
    assertEquals(2, plan.eventLogs.size)
    assertEquals(WebhookPipelineStage.entries.size, plan.eventLogs.first().completedStages.size)
    assertTrue(WeatherAutomationRuleId.FLOOD_WARNING_RULE in plan.eventLogs[0].triggeredRules)
    assertTrue(WeatherAutomationRuleId.HIGH_WIND_WARNING_RULE in plan.eventLogs[1].triggeredRules)
    assertTrue(HdotOverlayCategory.EVACUATION_ROUTES in plan.hdotCategoriesToHighlight)
    assertTrue(plan.enableTrafficOverlay)
    assertTrue(plan.surfacedCameraIds.isNotEmpty())
    assertTrue(plan.focusCoordinates != null)

    // 3. Cross-Layer Correlation Engine synthesizes Transport x Weather x Aviation x Emergency advisories
    val corridors = HdotGoAkamaiRepository.defaultBigIslandCorridors()
    val correlations = CrossLayerCorrelationEngine.correlate(
      corridors = corridors,
      weatherAlerts = parsedAlerts,
      tfrs = emptyList(),
      airports = HawaiiEmergencyManagementCatalog.airports,
      emergencyNodes = HawaiiEmergencyManagementCatalog.operationalNodes,
      cameras = cameras,
    )
    assertTrue(correlations.isNotEmpty())
    assertTrue(correlations.any { it.district == BigIslandDistrict.HILO || it.district == BigIslandDistrict.PUNA })
    assertTrue(correlations.any { it.title.contains("Wind", ignoreCase = true) || it.title.contains("Flood", ignoreCase = true) })

    // 4. Expanded 9-band GOES-18 + Doppler Products + NOAA Forecast WMS URL builders
    assertEquals(9, NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.entries.size)
    val fireChain = NoaaGoesSatelliteUrlBuilder.buildResilientHawaiiSectorUrls(
      band = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.FIRE_DETECTION,
      cacheBuster = 99L,
    )
    assertTrue(fireChain.size >= 4)
    assertTrue(fireChain.first().contains("/FireTemperature/"))
    assertTrue(fireChain.any { it.contains("GOES19") })

    val bounds = ViewportFrustumBounds(19.1, 20.2, -156.1, -154.8)
    val rainUrls = WeatherForecastUrlBuilder.buildDopplerProductUrls(
      product = DopplerRadarProduct.RAINFALL_RATES,
      site = HawaiiDopplerUrlBuilder.RadarSite.MRMS_HAWAII,
      bounds = bounds,
    )
    assertTrue(rainUrls.first().contains("analysis_meteohydro_sfc_qpe_time"))

    val windForecast = WeatherForecastUrlBuilder.buildForecastOverlayUrls(
      forecastLayer = WeatherForecastLayer.WIND,
      bounds = bounds,
    )
    assertEquals(1, windForecast.size)
    assertTrue(windForecast.first().contains("ndfd_windspeed"))

    // 5. New pre-wired Secret Vault slots exist
    assertTrue(PreWiredSecretSlot.WEATHER_WEBHOOK_RELAY_URL.requiresHttpsUrl)
    assertFalse(PreWiredSecretSlot.GOOGLE_MAPS_API_KEY.requiresHttpsUrl)
    assertFalse(PreWiredSecretSlot.ADSB_EXCHANGE_API_KEY.requiresHttpsUrl)
  }

  @Test
  fun `official hawaii 4-site nexrad iem ridge urls, noaa merged 24h imageserver, and aggregate api health work cleanly`() {
    // 1. Official 4 Hawaii WSR-88D sites ordered in Big Island priority z-order
    assertEquals(
      listOf("PHWA", "PHKM", "PHMO", "PHKI"),
      HawaiiNexradSite.allOrdered.map { it.icao },
    )

    // 2. Official IEM RIDGE TMS tile URL pattern (latest `0` and relative-time `m15m`)
    val liveTile = HawaiiNexradTileEngine.buildIemRidgeTileUrl(
      site = HawaiiNexradSite.PHWA,
      product = NexradProductCode.N0B,
      timeStep = NexradRelativeTimeStep.LATEST,
      z = 8,
      x = 17,
      y = 113,
    )
    assertEquals(
      "https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/ridge::PHWA-N0B-0/8/17/113.png",
      liveTile,
    )
    val histTile = HawaiiNexradTileEngine.buildIemRidgeTileUrl(
      site = HawaiiNexradSite.PHKM,
      product = NexradProductCode.N0U,
      timeStep = NexradRelativeTimeStep.M15,
      z = 8,
      x = 17,
      y = 113,
    )
    assertEquals(
      "https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/ridge::PHKM-N0U-m15m/8/17/113.png",
      histTile,
    )

    // 3. Web Mercator slippy tile projection for Big Island (z=8)
    val (tx, ty) = HawaiiNexradTileEngine.latLonToWebMercatorTile(19.55, -155.02, 8)
    assertTrue("Big Island tile X at z=8 should be around 17", tx in 16..19)
    assertTrue("Big Island tile Y at z=8 should be around 113", ty in 110..116)

    val bounds = ViewportFrustumBounds(18.8, 20.4, -156.2, -154.6)
    val ridgeWms = HawaiiNexradTileEngine.buildViewportIemRidgeWmsUrl(
      site = HawaiiNexradSite.PHWA,
      product = NexradProductCode.N0B,
      bounds = bounds,
      timeStep = NexradRelativeTimeStep.M10,
    )
    assertTrue(ridgeWms.contains("mesonet.agron.iastate.edu/cgi-bin/wms/nexrad/ridge.cgi"))
    assertTrue(ridgeWms.contains("sector=HWA"))
    assertTrue(ridgeWms.contains("prod=N0B"))
    assertTrue(ridgeWms.contains("_rel=m10m"))

    // 4. NOAA Satellite Maps MERGEDGC_Last_24hr ImageServer exportImage with time window
    val nowMs = 1_765_200_000_000L
    val mergedLive = NoaaSatelliteMapsImageServerBuilder.buildMergedGeoColorExportUrl(
      bounds = bounds,
      minutesAgo = 0,
      nowEpochMs = nowMs,
    )
    assertTrue(mergedLive.contains("satellitemaps.nesdis.noaa.gov/arcgis/rest/services/MERGEDGC_Last_24hr/ImageServer/exportImage"))
    assertFalse(mergedLive.contains("&time="))

    val mergedHist = NoaaSatelliteMapsImageServerBuilder.buildMergedGeoColorExportUrl(
      bounds = bounds,
      minutesAgo = 180,
      nowEpochMs = nowMs,
    )
    assertTrue(mergedHist.contains("&time="))
    assertTrue(NoaaSatelliteMapsImageServerBuilder.buildGoes19FailoverUrl("AirMass").contains("GOES19/ABI/FD/AirMass/"))
    assertTrue(NoaaSatelliteMapsImageServerBuilder.buildGibsWmtsCapabilitiesUrl().contains("gibs.earthdata.nasa.gov/wmts/epsg4326/best/wmts.cgi"))

    // 5. Aggregate System Health computation
    val providers = listOf(
      ProviderHealthTelemetry("NOAA-STAR", "GOES-18", OperationalDomain.SATELLITE, ProviderHealthStatus.OPERATIONAL, healthScore = 98),
      ProviderHealthTelemetry("IEM-RIDGE", "NEXRAD", OperationalDomain.WEATHER, ProviderHealthStatus.DEGRADED, healthScore = 72),
    )
    val agg = AggregateSystemHealth.compute(providers)
    assertEquals(85, agg.overallScore)
    assertEquals(ProviderHealthStatus.DEGRADED, agg.status)
    assertEquals(1, agg.operationalCount)
    assertEquals(1, agg.degradedCount)
    assertEquals(0, agg.outageCount)
  }

  @Test
  fun `bugfix regressions verify goes band viewport routing, http edge masking, and null-safe watch convergence`() {
    // 1. SecretVaultValidator.maskSecret preserves http:// for local 12V Edge Hub URLs
    assertEquals(
      "http://192.168.40.10/••••",
      SecretVaultValidator.maskSecret("http://192.168.40.10:8443/api/v1/sync", isUrl = true),
    )
    assertEquals(
      "https://ainaloa-hub.local/••••",
      SecretVaultValidator.maskSecret("https://ainaloa-hub.local:8443/api/v1/sync", isUrl = true),
    )

    // 2. NasaGibsUrlBuilder passes explicit goesBand into live GOES-West WMS URLs
    val bounds = ViewportFrustumBounds(19.0, 20.3, -156.1, -154.8)
    val wvUrls = NasaGibsUrlBuilder.buildResilientViewportUrls(
      bounds = bounds,
      layer = SatelliteImageryLayer.NOAA_GOES_WEST_VIS,
      goesBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.WATER_VAPOR_09,
    )
    assertTrue("Expected GOES-West Water Vapor WMS endpoint", wvUrls.first().contains("west_wv.cgi"))
    assertTrue("Expected GOES-West Water Vapor WMS layer", wvUrls.first().contains("LAYERS=goes_west_wv"))

    // 3. AiSocialScraperEngine.extractConvergencePoints handles mixed null/non-null coordinates cleanly
    val anchored = com.example.watch.AiSocialScraperEngine.classifySignal(
      sourcePlatform = "TestFeed",
      channelLabel = "Puna",
      text = "Hwy 130 power substation outage and suspicious drone near Orchidland",
      timestampMs = 1_765_200_000_000L,
      idHint = "reg-1",
    )
    val unanchored = anchored.copy(id = "reg-2", latitude = null, longitude = null)
    val points = com.example.watch.AiSocialScraperEngine.extractConvergencePoints(listOf(anchored, unanchored))
    assertEquals(1, points.size)
    assertEquals(anchored.latitude, points.first().latitude)
    assertEquals(anchored.longitude, points.first().longitude)
  }

  @Test
  fun `quad pane reducer enforces independent pan zoom and layers, sync lock propagation, and lazy authority verifier`() {
    val initial = com.example.model.QuadPanePresets.defaultMap()
    val ulInit = com.example.model.QuadPaneStateReducer.stateFor(initial, com.example.model.OperationalQuadPane.TRANSPORTATION_UL)
    val urInit = com.example.model.QuadPaneStateReducer.stateFor(initial, com.example.model.OperationalQuadPane.AVIATION_UR)
    val llInit = com.example.model.QuadPaneStateReducer.stateFor(initial, com.example.model.OperationalQuadPane.SATELLITE_LL)
    val lrInit = com.example.model.QuadPaneStateReducer.stateFor(initial, com.example.model.OperationalQuadPane.WEATHER_LR)

    // 1. Domain presets give each quadrant its tailored base layer & overlays
    assertEquals(com.example.model.BaseMapLayerType.OPEN_STREET_MAP, ulInit.baseLayer)
    assertEquals(com.example.model.BaseMapLayerType.AERONAUTICAL_CHART, urInit.baseLayer)
    assertEquals(com.example.model.BaseMapLayerType.SATELLITE_IMAGERY, llInit.baseLayer)
    assertEquals(com.example.model.BaseMapLayerType.TERRAIN_DEM, lrInit.baseLayer)
    assertTrue(ulInit.trafficEnabled)
    assertFalse(llInit.trafficEnabled)
    assertTrue(lrInit.showNwsAlerts)

    // 2. Independent pan & zoom updates ONLY target quadrant when Sync Lock is OFF
    val zoomedUl = com.example.model.QuadPaneStateReducer.zoomPane(
      states = initial,
      pane = com.example.model.OperationalQuadPane.TRANSPORTATION_UL,
      deltaZoom = 1.5f,
      syncLocked = false,
    )
    assertEquals(
      ulInit.zoomLevel + 1.5f,
      com.example.model.QuadPaneStateReducer.stateFor(zoomedUl, com.example.model.OperationalQuadPane.TRANSPORTATION_UL).zoomLevel,
      0.001f,
    )
    assertEquals(
      lrInit.zoomLevel,
      com.example.model.QuadPaneStateReducer.stateFor(zoomedUl, com.example.model.OperationalQuadPane.WEATHER_LR).zoomLevel,
      0.001f,
    )

    // 3. Per-pane layer toggle affects ONLY target quadrant
    val layeredLl = com.example.model.QuadPaneStateReducer.toggleLayer(
      states = zoomedUl,
      pane = com.example.model.OperationalQuadPane.SATELLITE_LL,
      layer = com.example.model.GeospatialLayerType.DOPPLER_RADAR,
    )
    assertTrue(
      com.example.model.GeospatialLayerType.DOPPLER_RADAR in
        com.example.model.QuadPaneStateReducer.stateFor(layeredLl, com.example.model.OperationalQuadPane.SATELLITE_LL).activeLayers,
    )
    assertFalse(
      com.example.model.GeospatialLayerType.DOPPLER_RADAR in
        com.example.model.QuadPaneStateReducer.stateFor(layeredLl, com.example.model.OperationalQuadPane.AVIATION_UR).activeLayers,
    )

    // 4. Sync Lock ON propagates camera across all 4 panes while preserving independent layers & base maps
    val synced = com.example.model.QuadPaneStateReducer.updateViewport(
      states = layeredLl,
      pane = com.example.model.OperationalQuadPane.AVIATION_UR,
      lat = 19.7241,
      lon = -155.0868,
      zoom = 13.0f,
      rotation = 45f,
      syncLocked = true,
    )
    com.example.model.OperationalQuadPane.entries.forEach { pane ->
      val st = com.example.model.QuadPaneStateReducer.stateFor(synced, pane)
      assertEquals(19.7241, st.centerLat, 0.0001)
      assertEquals(-155.0868, st.centerLon, 0.0001)
      assertEquals(13.0f, st.zoomLevel, 0.001f)
      assertEquals(45f, st.rotationDeg, 0.001f)
    }
    assertEquals(
      com.example.model.BaseMapLayerType.OPEN_STREET_MAP,
      com.example.model.QuadPaneStateReducer.stateFor(synced, com.example.model.OperationalQuadPane.TRANSPORTATION_UL).baseLayer,
    )
    assertEquals(
      com.example.model.BaseMapLayerType.SATELLITE_IMAGERY,
      com.example.model.QuadPaneStateReducer.stateFor(synced, com.example.model.OperationalQuadPane.SATELLITE_LL).baseLayer,
    )

    // 5. Reset single pane restores only that pane; resetAllPanes restores all four
    val resetOne = com.example.model.QuadPaneStateReducer.resetPane(synced, com.example.model.OperationalQuadPane.SATELLITE_LL)
    assertEquals(
      llInit.zoomLevel,
      com.example.model.QuadPaneStateReducer.stateFor(resetOne, com.example.model.OperationalQuadPane.SATELLITE_LL).zoomLevel,
      0.001f,
    )
    assertEquals(
      13.0f,
      com.example.model.QuadPaneStateReducer.stateFor(resetOne, com.example.model.OperationalQuadPane.AVIATION_UR).zoomLevel,
      0.001f,
    )

    // 6. Lazy AuthorityVerifier signs and verifies COOP authority tokens cleanly on first use
    val verifier = AuthorityVerifier()
    val token = verifier.signAuthorityToken(
      targetPostureCode = OpsPosture.GREEN.ordinal,
      authorityCode = CommandAuthority.COUNTY_CENTRALIZED.code,
      sequenceNum = 1L,
      designatedLeadCallsign = "HCCD-LEAD",
      activeFobSite = HubSite.ORCHIDLAND_40TH_FOB,
      reason = "All clear",
    )
    assertTrue(verifier.verify(token))
  }
}

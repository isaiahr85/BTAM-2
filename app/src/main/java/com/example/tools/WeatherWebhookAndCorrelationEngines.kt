package com.example.tools

import com.example.model.AirportOperationalStatus
import com.example.model.BigIslandDistrict
import com.example.model.CrossLayerCorrelation
import com.example.model.EmergencyOperationalNode
import com.example.model.GeospatialLayerType
import com.example.model.GoAkamaiCameraNode
import com.example.model.HdotCorridorIncident
import com.example.model.HdotOverlayCategory
import com.example.model.IncidentSeverity
import com.example.model.NwsAlertCategory
import com.example.model.NwsWeatherAlert
import com.example.model.OperationalDomain
import com.example.model.TfrAdvisory
import com.example.model.WeatherAutomationRuleId
import com.example.model.WeatherSymbolType
import com.example.model.WeatherWebhookEventLog
import com.example.model.WebhookPipelineStage
import com.example.network.NwsHawaiiAlertsRepository
import com.example.network.SharedHttpClient
import com.example.security.SecretVaultValidator
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class WeatherRuleExecutionPlan(
  val eventLogs: List<WeatherWebhookEventLog>,
  val focusCoordinates: Triple<Double, Double, Float>?,
  val layersToEnable: Set<GeospatialLayerType>,
  val hdotCategoriesToHighlight: Set<HdotOverlayCategory>,
  val surfacedCameraIds: List<String>,
  val enableTrafficOverlay: Boolean,
  val operatorBannerMessage: String?,
)

/**
 * Event-driven Weather Intelligence Webhook & Automation Rule Engine.
 * Executes the 8-step operational pipeline for incoming live NWS alerts or verified drills:
 * Receive -> Validate -> Geofence -> Create Map Object -> Generate Overlay -> Notify -> Log -> Execute Actions.
 */
object WeatherWebhookEngine {

  fun processAlertsThroughPipeline(
    alerts: List<NwsWeatherAlert>,
    enabledRules: Set<WeatherAutomationRuleId>,
    cameras: List<GoAkamaiCameraNode>,
    outboundWebhookConfigured: Boolean,
  ): WeatherRuleExecutionPlan {
    if (alerts.isEmpty()) {
      return WeatherRuleExecutionPlan(
        eventLogs = emptyList(),
        focusCoordinates = null,
        layersToEnable = emptySet(),
        hdotCategoriesToHighlight = emptySet(),
        surfacedCameraIds = emptyList(),
        enableTrafficOverlay = false,
        operatorBannerMessage = null,
      )
    }

    val logs = mutableListOf<WeatherWebhookEventLog>()
    val layersToEnable = mutableSetOf<GeospatialLayerType>()
    val hdotHighlights = mutableSetOf<HdotOverlayCategory>()
    val surfacedCameras = mutableListOf<String>()
    var focus: Triple<Double, Double, Float>? = null
    var enableTraffic = false
    var banner: String? = null

    alerts.forEach { alert ->
      val triggeredRules = mutableListOf<WeatherAutomationRuleId>()
      val actions = mutableListOf<String>()

      val isFlood = alert.category == NwsAlertCategory.FLASH_FLOOD_WARNING ||
        alert.category == NwsAlertCategory.FLOOD_ADVISORY
      val isWind = alert.category == NwsAlertCategory.WIND_ADVISORY ||
        alert.category == NwsAlertCategory.HURRICANE_WARNING ||
        alert.category == NwsAlertCategory.TROPICAL_STORM_WARNING
      val isHeavyRain = isFlood ||
        alert.category == NwsAlertCategory.SEVERE_THUNDERSTORM ||
        alert.symbolType == WeatherSymbolType.HEAVY_RAIN

      if (isFlood && WeatherAutomationRuleId.FLOOD_WARNING_RULE in enabledRules) {
        triggeredRules += WeatherAutomationRuleId.FLOOD_WARNING_RULE
        focus = focus ?: Triple(alert.centerLat, alert.centerLon, 11.4f)
        layersToEnable += setOf(
          GeospatialLayerType.DOPPLER_RADAR,
          GeospatialLayerType.WEBCAM_MARKERS,
          GeospatialLayerType.MISSION_EMERGENCY,
        )
        hdotHighlights += setOf(
          HdotOverlayCategory.EVACUATION_ROUTES,
          HdotOverlayCategory.HIGHWAY_CLOSURES,
          HdotOverlayCategory.EMERGENCY_ROUTES,
        )
        enableTraffic = true
        val nearby = findNearbyCameras(alert.centerLat, alert.centerLon, cameras)
        surfacedCameras += nearby.map { it.id }
        actions += "Zoomed to ${alert.impactedDistricts.firstOrNull()?.displayName ?: "impact area"}"
        actions += "Highlighted HDOT road network & evacuation routes"
        actions += "Surfaced ${nearby.size} nearby GoAkamai/Hawaii cameras"
        actions += "Issued operator flood warning alert"
        banner = banner ?: "Rule #1 Triggered: ${alert.event} (${alert.areaDesc}) · Evac routes & ${nearby.size} cameras active"
      }

      if (isWind && WeatherAutomationRuleId.HIGH_WIND_WARNING_RULE in enabledRules) {
        triggeredRules += WeatherAutomationRuleId.HIGH_WIND_WARNING_RULE
        focus = focus ?: Triple(alert.centerLat, alert.centerLon, 10.2f)
        layersToEnable += setOf(
          GeospatialLayerType.AIRSPACE_ZONES,
          GeospatialLayerType.ADSB_TRAFFIC,
          GeospatialLayerType.DOPPLER_RADAR,
        )
        hdotHighlights += setOf(
          HdotOverlayCategory.AIRPORT_OPERATIONS,
          HdotOverlayCategory.TRAFFIC_ADVISORIES,
          HdotOverlayCategory.INFRASTRUCTURE_STATUS,
        )
        actions += "Enabled FAA airspace & ADS-B aviation layer"
        actions += "Displayed ITO/KOA/MUE airport wind conditions"
        actions += "Flagged high-profile road hazards & alerted ops center"
        banner = banner ?: "Rule #2 Triggered: ${alert.event} · FAA airspace & airport wind monitors enabled"
      }

      if (isHeavyRain && WeatherAutomationRuleId.HEAVY_RAINFALL_RULE in enabledRules) {
        triggeredRules += WeatherAutomationRuleId.HEAVY_RAINFALL_RULE
        layersToEnable += setOf(
          GeospatialLayerType.DOPPLER_RADAR,
          GeospatialLayerType.SATELLITE_GIBS,
        )
        hdotHighlights += setOf(
          HdotOverlayCategory.STATE_HIGHWAY_CONDITIONS,
          HdotOverlayCategory.TRAFFIC_VOLUME,
        )
        enableTraffic = true
        actions += "Overlaid Doppler precipitation + live traffic flow"
        actions += "Highlighted flood-prone Hwy 11 / Hwy 130 / Bayfront corridors"
        actions += "Computed corridor speed & delay impact estimate"
        banner = banner ?: "Rule #3 Triggered: Heavy Rainfall · Radar + Traffic correlation active"
      }

      if (actions.isEmpty()) {
        actions += "Rendered NWS schematic polygon & ${alert.symbolType.label} symbol"
      }

      logs += WeatherWebhookEventLog(
        id = "wh-${UUID.randomUUID().toString().take(8)}",
        alertId = alert.id,
        eventTitle = alert.event,
        sourceAgency = "National Weather Service (HFO)",
        timestampHst = alert.issuedLabelHst,
        completedStages = WebhookPipelineStage.entries,
        triggeredRules = triggeredRules,
        executedActions = actions,
        outboundWebhookStatus = if (outboundWebhookConfigured) {
          "Ready for HTTPS Webhook Relay"
        } else {
          "Logged Locally (Configure Secret Vault URL for external POST)"
        },
        isDrill = alert.isSimulatedDrill,
      )
    }

    return WeatherRuleExecutionPlan(
      eventLogs = logs,
      focusCoordinates = focus,
      layersToEnable = layersToEnable,
      hdotCategoriesToHighlight = hdotHighlights,
      surfacedCameraIds = surfacedCameras.distinct(),
      enableTrafficOverlay = enableTraffic,
      operatorBannerMessage = banner,
    )
  }

  /**
   * Builds a safe operator verification drill alert to test any of the 3 automation rules
   * end-to-end (explicitly badged as a Drill so it is never confused with a live NWS warning).
   */
  fun buildRuleDrillAlert(ruleId: WeatherAutomationRuleId): NwsWeatherAlert {
    val nowLabel = NwsHawaiiAlertsRepository.formatHstTime(System.currentTimeMillis())
    return when (ruleId) {
      WeatherAutomationRuleId.FLOOD_WARNING_RULE -> NwsWeatherAlert(
        id = "drill-flood-${System.currentTimeMillis() % 10000}",
        event = "Flash Flood Warning (Rule Drill)",
        category = NwsAlertCategory.FLASH_FLOOD_WARNING,
        severity = "Severe",
        certainty = "Observed",
        headline = "Flash Flood Warning Drill for Hilo, Keaʻau, HPP & Lower Puna",
        description = "Verification drill for Rule #1: verifies auto-zoom, evacuation route overlay, nearby camera surfacing, and webhook dispatch.",
        areaDesc = "Hilo, Keaʻau, Hawaiian Paradise Park, Puna",
        ugcZones = listOf("HIZ025", "HIC001"),
        impactedDistricts = listOf(BigIslandDistrict.HILO, BigIslandDistrict.KEAAU, BigIslandDistrict.HPP, BigIslandDistrict.PUNA),
        polygon = NwsHawaiiAlertsRepository.fallbackPolygonForZones(listOf("HIZ025"), "Puna Hilo"),
        centerLat = 19.605,
        centerLon = -155.025,
        issuedLabelHst = nowLabel,
        expiresLabelHst = "+2h Drill",
        symbolType = WeatherSymbolType.FLOODED_ROAD,
        isSimulatedDrill = true,
      )
      WeatherAutomationRuleId.HIGH_WIND_WARNING_RULE -> NwsWeatherAlert(
        id = "drill-wind-${System.currentTimeMillis() % 10000}",
        event = "High Wind Warning (Rule Drill)",
        category = NwsAlertCategory.WIND_ADVISORY,
        severity = "Severe",
        certainty = "Likely",
        headline = "High Wind Warning Drill for Waimea, Kohala & Saddle Corridor",
        description = "Verification drill for Rule #2: activates FAA airspace & ADS-B monitors, displays airport wind conditions, and flags road hazards.",
        areaDesc = "Waimea, Kohala, Saddle Rd, Hilo/Kona Approaches",
        ugcZones = listOf("HIZ021", "HIZ023", "HIZ026"),
        impactedDistricts = listOf(BigIslandDistrict.WAIMEA, BigIslandDistrict.KOHALA),
        polygon = NwsHawaiiAlertsRepository.fallbackPolygonForZones(listOf("HIZ023"), "Waimea Kohala"),
        centerLat = 20.023,
        centerLon = -155.673,
        issuedLabelHst = nowLabel,
        expiresLabelHst = "+3h Drill",
        symbolType = WeatherSymbolType.SEVERE_STORM_CELL,
        isSimulatedDrill = true,
      )
      WeatherAutomationRuleId.HEAVY_RAINFALL_RULE -> NwsWeatherAlert(
        id = "drill-rain-${System.currentTimeMillis() % 10000}",
        event = "Heavy Rainfall & Severe Storm (Rule Drill)",
        category = NwsAlertCategory.SEVERE_THUNDERSTORM,
        severity = "Moderate",
        certainty = "Likely",
        headline = "Heavy Rainfall Drill over Hilo Bayfront & Volcano Hwy 11",
        description = "Verification drill for Rule #3: overlays Doppler rainfall + live traffic flow and calculates corridor delay impacts.",
        areaDesc = "Hilo Bayfront, Keaʻau, Volcano Corridor",
        ugcZones = listOf("HIZ024", "HIZ025"),
        impactedDistricts = listOf(BigIslandDistrict.HILO, BigIslandDistrict.VOLCANO),
        polygon = listOf(
          19.75 to -155.14,
          19.73 to -155.02,
          19.55 to -155.03,
          19.57 to -155.18,
        ),
        centerLat = 19.655,
        centerLon = -155.085,
        issuedLabelHst = nowLabel,
        expiresLabelHst = "+90m Drill",
        symbolType = WeatherSymbolType.HEAVY_RAIN,
        isSimulatedDrill = true,
      )
    }
  }

  suspend fun dispatchCustomWeatherWebhook(
    webhookUrl: String,
    bearerToken: String?,
    logEntry: WeatherWebhookEventLog,
    clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
  ): Result<String> = withContext(Dispatchers.IO) {
    val validationErr = SecretVaultValidator.validateHttpsEndpoint(webhookUrl)
    if (validationErr != null) return@withContext Result.failure(IllegalArgumentException(validationErr))
    runCatching {
      val payload = JSONObject().apply {
        put("platform", "AlohaIsaiah-AI")
        put("eventId", logEntry.id)
        put("alertId", logEntry.alertId)
        put("eventTitle", logEntry.eventTitle)
        put("sourceAgency", logEntry.sourceAgency)
        put("timestampHst", logEntry.timestampHst)
        put("isDrill", logEntry.isDrill)
        put("triggeredRules", JSONArray(logEntry.triggeredRules.map { it.name }))
        put("executedActions", JSONArray(logEntry.executedActions))
      }.toString()
      val reqBuilder = Request.Builder()
        .url(webhookUrl.trim())
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
      if (!bearerToken.isNullOrBlank()) {
        reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
      }
      clientProvider().newCall(reqBuilder.build()).execute().use { resp ->
        if (!resp.isSuccessful) error("Webhook HTTP ${resp.code}")
        "Delivered HTTPS ${resp.code}"
      }
    }
  }

  private fun findNearbyCameras(
    lat: Double,
    lon: Double,
    cameras: List<GoAkamaiCameraNode>,
  ): List<GoAkamaiCameraNode> {
    return cameras
      .sortedBy { cam ->
        kotlin.math.hypot((cam.latitude - lat) * 111.0, (cam.longitude - lon) * 104.0)
      }
      .take(2)
  }
}

/**
 * Cross-Layer Correlation Engine unifying Transportation × Weather × Aviation × Emergency Operations.
 */
object CrossLayerCorrelationEngine {
  fun correlate(
    corridors: List<HdotCorridorIncident>,
    weatherAlerts: List<NwsWeatherAlert>,
    tfrs: List<TfrAdvisory>,
    airports: List<AirportOperationalStatus>,
    emergencyNodes: List<EmergencyOperationalNode>,
    cameras: List<GoAkamaiCameraNode>,
  ): List<CrossLayerCorrelation> {
    val results = mutableListOf<CrossLayerCorrelation>()

    // 1. Correlate NWS Weather Alerts with HDOT Corridors, Shelters & Cameras
    weatherAlerts.forEach { alert ->
      val impactedRoads = corridors.filter { it.district in alert.impactedDistricts }
      val nearbyShelters = emergencyNodes.filter { it.district in alert.impactedDistricts }
      val linkedCam = cameras.firstOrNull { it.district in alert.impactedDistricts } ?: cameras.firstOrNull()
      val totalDelay = impactedRoads.sumOf { it.delayMinutes }
      val extraWeatherDelay = when (alert.category) {
        NwsAlertCategory.FLASH_FLOOD_WARNING -> 22
        NwsAlertCategory.FLOOD_ADVISORY, NwsAlertCategory.SEVERE_THUNDERSTORM -> 12
        else -> 6
      }
      val severity = when {
        alert.severity.equals("Extreme", ignoreCase = true) || alert.category == NwsAlertCategory.FLASH_FLOOD_WARNING -> IncidentSeverity.CRITICAL
        alert.severity.equals("Severe", ignoreCase = true) -> IncidentSeverity.HIGH
        else -> IncidentSeverity.MODERATE
      }
      val primaryDistrict = alert.impactedDistricts.firstOrNull() ?: BigIslandDistrict.HILO
      results += CrossLayerCorrelation(
        id = "corr-wx-${alert.id}",
        title = "${alert.category.shortLabel} × ${impactedRoads.firstOrNull()?.highway ?: primaryDistrict.primaryCorridor}",
        severity = severity,
        domains = listOf(OperationalDomain.WEATHER, OperationalDomain.TRANSPORTATION, OperationalDomain.EMERGENCY),
        district = primaryDistrict,
        summary = "${alert.event} overlaps ${impactedRoads.size} HDOT corridor(s) and ${nearbyShelters.size} Civil Defense/shelter node(s). Estimated mobility delay: +${totalDelay + extraWeatherDelay} min.",
        recommendedAction = "Inspect ${linkedCam?.name ?: "corridor cam"}, stage evacuation routes, and verify shelter readiness.",
        focusLat = alert.centerLat,
        focusLon = alert.centerLon,
        linkedCameraId = linkedCam?.id,
      )
    }

    // 2. Correlate High-Severity HDOT Congestion / Closures with Emergency Evacuation Corridors
    corridors
      .filter { it.severity.rank >= IncidentSeverity.HIGH.rank }
      .forEach { road ->
        val evacMatches = emergencyNodes.filter { it.district == road.district }
        val linkedCam = cameras.firstOrNull { it.district == road.district }
        results += CrossLayerCorrelation(
          id = "corr-tr-${road.id}",
          title = "${road.highway} Chokepoint × ${road.district.shortLabel} Egress",
          severity = road.severity,
          domains = listOf(OperationalDomain.TRANSPORTATION, OperationalDomain.EMERGENCY),
          district = road.district,
          summary = "${road.title} currently ${road.currentSpeedMph} mph (free-flow ${road.freeFlowSpeedMph} mph, +${road.delayMinutes}m delay, ${String.format(Locale.US, "%,d", road.adtDailyVehicles)} ADT) adjacent to ${evacMatches.size} emergency asset(s).",
          recommendedAction = "Monitor GoAkamai camera feed and keep alternate emergency egress routes unobstructed.",
          focusLat = road.centerLat,
          focusLon = road.centerLon,
          linkedCameraId = linkedCam?.id,
        )
      }

    // 3. Correlate Aviation (Airport Wind / TFRs) with Weather & Cross-Island Corridors
    val gustyAirports = airports.filter { it.delayMinutes > 0 || it.windSummary.contains("G", ignoreCase = true) }
    if (gustyAirports.isNotEmpty() || tfrs.isNotEmpty()) {
      val primaryAirport = gustyAirports.firstOrNull() ?: airports.first()
      results += CrossLayerCorrelation(
        id = "corr-av-${primaryAirport.icao}",
        title = "Aviation Ops (${primaryAirport.iata}) × Trade Winds & ${tfrs.size} Active TFR(s)",
        severity = if (tfrs.isNotEmpty()) IncidentSeverity.HIGH else IncidentSeverity.MODERATE,
        domains = listOf(OperationalDomain.AVIATION, OperationalDomain.WEATHER, OperationalDomain.TRANSPORTATION),
        district = primaryAirport.district,
        summary = "${primaryAirport.name} reporting ${primaryAirport.windSummary} (${primaryAirport.condition}). ${tfrs.size} FAA TFR advisory zone(s) active across Hawaiʻi airspace.",
        recommendedAction = "Cross-check FAA Class D / R-3103 boundaries and Saddle Rd / Airport Rd surface approaches.",
        focusLat = primaryAirport.latitude,
        focusLon = primaryAirport.longitude,
        linkedCameraId = cameras.firstOrNull { it.district == primaryAirport.district }?.id,
      )
    }

    return results.sortedByDescending { it.severity.rank }.take(8)
  }
}

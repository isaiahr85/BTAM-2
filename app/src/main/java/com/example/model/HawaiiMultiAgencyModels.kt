package com.example.model

import androidx.compose.ui.graphics.Color

enum class BigIslandDistrict(
  val id: String,
  val displayName: String,
  val shortLabel: String,
  val centerLat: Double,
  val centerLon: Double,
  val defaultZoom: Float,
  val primaryCorridor: String,
  val ugcZoneCodes: Set<String>,
) {
  BIG_ISLAND_ALL(
    id = "big_island",
    displayName = "Hawaiʻi Island Ops",
    shortLabel = "Big Island",
    centerLat = 19.60,
    centerLon = -155.48,
    defaultZoom = 9.4f,
    primaryCorridor = "All Island Arteries",
    ugcZoneCodes = setOf("HIC001", "HIZ019", "HIZ020", "HIZ021", "HIZ022", "HIZ023", "HIZ024", "HIZ025", "HIZ026", "HIZ027", "HIZ028"),
  ),
  HILO(
    id = "hilo",
    displayName = "Hilo",
    shortLabel = "Hilo",
    centerLat = 19.7241,
    centerLon = -155.0868,
    defaultZoom = 12.2f,
    primaryCorridor = "Hwy 11 / Hwy 19 / Bayfront",
    ugcZoneCodes = setOf("HIZ024", "HIZ025", "HIC001"),
  ),
  PUNA(
    id = "puna",
    displayName = "Puna",
    shortLabel = "Puna",
    centerLat = 19.4956,
    centerLon = -154.9472,
    defaultZoom = 11.8f,
    primaryCorridor = "Hwy 130 / Pāhoa Bypass",
    ugcZoneCodes = setOf("HIZ025", "HIZ027", "HIC001"),
  ),
  KEAAU(
    id = "keaau",
    displayName = "Keaʻau",
    shortLabel = "Keaʻau",
    centerLat = 19.6219,
    centerLon = -155.0408,
    defaultZoom = 12.6f,
    primaryCorridor = "Hwy 11 / Hwy 130 Junction",
    ugcZoneCodes = setOf("HIZ025", "HIC001"),
  ),
  HPP(
    id = "hpp",
    displayName = "Hawaiian Paradise Park",
    shortLabel = "HPP",
    centerLat = 19.5892,
    centerLon = -154.9718,
    defaultZoom = 12.5f,
    primaryCorridor = "Shower Dr / Kaloli Dr / Hwy 130",
    ugcZoneCodes = setOf("HIZ025", "HIC001"),
  ),
  VOLCANO(
    id = "volcano",
    displayName = "Volcano",
    shortLabel = "Volcano",
    centerLat = 19.4299,
    centerLon = -155.2352,
    defaultZoom = 11.8f,
    primaryCorridor = "Hwy 11 / Crater Rim Dr",
    ugcZoneCodes = setOf("HIZ027", "HIZ028", "HIC001"),
  ),
  KONA(
    id = "kona",
    displayName = "Kona",
    shortLabel = "Kona",
    centerLat = 19.6400,
    centerLon = -155.9969,
    defaultZoom = 11.8f,
    primaryCorridor = "Queen Kaʻahumanu Hwy 19 / Kuakini",
    ugcZoneCodes = setOf("HIZ019", "HIZ020", "HIC001"),
  ),
  KOHALA(
    id = "kohala",
    displayName = "Kohala",
    shortLabel = "Kohala",
    centerLat = 20.0367,
    centerLon = -155.8286,
    defaultZoom = 11.4f,
    primaryCorridor = "Akoni Pule Hwy 270 / Kawaihae",
    ugcZoneCodes = setOf("HIZ021", "HIZ026", "HIC001"),
  ),
  WAIMEA(
    id = "waimea",
    displayName = "Waimea",
    shortLabel = "Waimea",
    centerLat = 20.0234,
    centerLon = -155.6728,
    defaultZoom = 12.0f,
    primaryCorridor = "Māmalahoa Hwy 19 / Saddle Rd 200",
    ugcZoneCodes = setOf("HIZ023", "HIZ026", "HIC001"),
  ),
}

enum class HdotOverlayCategory(val label: String, val shortLabel: String) {
  ROAD_WORK_ZONES("Road Work Zones", "Road Work"),
  HIGHWAY_CLOSURES("Highway Closures", "Closures"),
  TRAFFIC_ADVISORIES("Traffic Advisories", "Advisories"),
  EMERGENCY_ROUTES("Emergency Route Designations", "Emerg Routes"),
  EVACUATION_ROUTES("Evacuation Routes", "Evac Routes"),
  STATE_HIGHWAY_CONDITIONS("State Highway Conditions", "Hwy Cond"),
  PROJECT_STATUS("Transportation Project Status", "Projects"),
  TRAFFIC_VOLUME("Traffic Volume Data", "ADT Volume"),
  INFRASTRUCTURE_STATUS("Infrastructure Status", "Infra"),
  HARBOR_OPERATIONS("Harbor Operations", "Harbors"),
  AIRPORT_OPERATIONS("Airport Operations", "Airports"),
}

enum class GoAkamaiOverlayCategory(val label: String, val shortLabel: String) {
  TRAFFIC_CAMERAS("Traffic Cameras", "Cameras"),
  ACTIVE_INCIDENTS("Active Incidents", "Incidents"),
  LANE_CLOSURES("Lane Closures", "Lane Closures"),
  ADT_COUNTS("Average Daily Traffic Counts", "ADT Counts"),
  BICYCLE_INFRASTRUCTURE("Bicycle Infrastructure", "Bike Paths"),
  ROAD_CORRIDOR_MONITORING("Road Corridor Monitoring", "Corridors"),
}

enum class EmergencyOverlayCategory(val label: String, val shortLabel: String) {
  STATE_EMERGENCY("State Emergency Management (HI-EMA)", "HI-EMA"),
  COUNTY_EMERGENCY("County Emergency Management", "County EM"),
  FIRE_INCIDENTS("Fire Department Incidents", "Fire Dept"),
  CIVIL_DEFENSE("Civil Defense Events", "Civil Def"),
  EVACUATION_ZONES("Evacuation Zones", "Evac Zones"),
  SHELTER_LOCATIONS("Shelter Locations", "Shelters"),
  EMERGENCY_ROAD_CLOSURES("Emergency Road Closures", "Emerg Closures"),
  INFRASTRUCTURE_FAILURES("Infrastructure Failures", "Infra Alerts"),
}

enum class TrafficColorScheme(val label: String) {
  CLASSIC("Classic Green-Amber-Red"),
  THERMAL("High-Contrast Thermal"),
  NIGHT_OPS("Night Ops Cyan-Magenta"),
}

enum class TrafficSeverityThreshold(val label: String, val minRank: Int) {
  ALL("All Flow", 0),
  MODERATE_PLUS("Moderate+", 1),
  SEVERE_ONLY("Severe Only", 2),
}

enum class TrafficProviderMode(val label: String) {
  HDOT_GOAKAMAI_LIVE("HDOT & GoAkamai Live Feeds"),
  GOOGLE_TRAFFIC_ENHANCED("Google Traffic + HDOT Hybrid"),
}

data class TrafficLayerConfig(
  val enabled: Boolean = true,
  val opacity: Float = 0.82f,
  val updateFrequencySec: Int = 120,
  val colorScheme: TrafficColorScheme = TrafficColorScheme.CLASSIC,
  val severityThreshold: TrafficSeverityThreshold = TrafficSeverityThreshold.ALL,
  val historicalReplayMinutesAgo: Int = 0,
  val showLiveTrafficFlow: Boolean = true,
  val showCongestionMapping: Boolean = true,
  val showRouteDelayEstimation: Boolean = true,
  val showSpeedHeatmaps: Boolean = false,
  val showAccidentIndicators: Boolean = true,
  val showTravelTimeAnalysis: Boolean = true,
  val providerMode: TrafficProviderMode = TrafficProviderMode.HDOT_GOAKAMAI_LIVE,
)

enum class IncidentSeverity(val label: String, val rank: Int) {
  LOW("Normal", 0),
  MODERATE("Moderate", 1),
  HIGH("High", 2),
  CRITICAL("Critical", 3),
}

data class HdotCorridorIncident(
  val id: String,
  val title: String,
  val highway: String,
  val district: BigIslandDistrict,
  val hdotCategory: HdotOverlayCategory,
  val goAkamaiCategory: GoAkamaiOverlayCategory,
  val severity: IncidentSeverity,
  val currentSpeedMph: Int,
  val freeFlowSpeedMph: Int,
  val delayMinutes: Int,
  val adtDailyVehicles: Int,
  val centerLat: Double,
  val centerLon: Double,
  val corridorPath: List<Pair<Double, Double>>,
  val statusDetail: String,
  val providerName: String = "HDOT / GoAkamai",
  val updatedEpochMs: Long = System.currentTimeMillis(),
)

enum class CameraHealthStatus(val label: String) {
  HEALTHY("Healthy"),
  STALE("Delayed"),
  OFFLINE("Offline"),
}

data class GoAkamaiCameraNode(
  val id: String,
  val name: String,
  val corridor: String,
  val district: BigIslandDistrict,
  val provider: String,
  val latitude: Double,
  val longitude: Double,
  val imageUrl: String,
  val fallbackImageUrl: String,
  val portalUrl: String,
  val healthStatus: CameraHealthStatus,
  val lastUpdatedLabel: String,
  val refreshIntervalSec: Int,
  val elevationFeet: Int = 0,
  val trafficSummary: String = "Flow nominal",
)

data class EmergencyOperationalNode(
  val id: String,
  val title: String,
  val category: EmergencyOverlayCategory,
  val district: BigIslandDistrict,
  val agency: String,
  val latitude: Double,
  val longitude: Double,
  val radiusKm: Double,
  val severity: IncidentSeverity,
  val statusText: String,
  val detail: String,
  val shelterCapacity: Int? = null,
)

enum class NwsAlertCategory(val label: String, val shortLabel: String) {
  FLASH_FLOOD_WARNING("Flash Flood Warning", "Flash Flood"),
  FLOOD_ADVISORY("Flood Advisory", "Flood Adv"),
  HIGH_SURF_WARNING("High Surf Warning", "High Surf"),
  WIND_ADVISORY("Wind Advisory / High Wind", "High Wind"),
  HURRICANE_WARNING("Hurricane Warning", "Hurricane"),
  TROPICAL_STORM_WARNING("Tropical Storm Warning", "Tropical Storm"),
  TSUNAMI_INFO("Tsunami Information / Watch", "Tsunami"),
  MARINE_ADVISORY("Marine / Small Craft Advisory", "Marine"),
  SEVERE_THUNDERSTORM("Severe Thunderstorm Warning", "T-Storm"),
  RED_FLAG_WARNING("Red Flag Fire Warning", "Red Flag"),
}

enum class WeatherSymbolType(val label: String, val badgeCode: String) {
  LIGHTNING("Lightning", "LTG"),
  SEVERE_STORM_CELL("Severe Storm Cell", "STM"),
  HEAVY_RAIN("Heavy Rain", "RAIN"),
  FLOODED_ROAD("Flooded Road Segment", "FLD"),
  COASTAL_HAZARD("Coastal / High Surf Hazard", "SURF"),
  TSUNAMI_WATCH("Tsunami Watch", "TSUN"),
}

data class NwsWeatherAlert(
  val id: String,
  val event: String,
  val category: NwsAlertCategory,
  val severity: String,
  val certainty: String,
  val headline: String,
  val description: String,
  val areaDesc: String,
  val ugcZones: List<String>,
  val impactedDistricts: List<BigIslandDistrict>,
  val polygon: List<Pair<Double, Double>>,
  val centerLat: Double,
  val centerLon: Double,
  val issuedLabelHst: String,
  val expiresLabelHst: String,
  val symbolType: WeatherSymbolType,
  val isSimulatedDrill: Boolean = false,
)

enum class DopplerRadarProduct(val id: String, val label: String, val shortLabel: String) {
  REFLECTIVITY("ref", "Base Reflectivity", "Reflectivity"),
  VELOCITY("vel", "Base Velocity", "Velocity"),
  RAINFALL_RATES("rain_rate", "Instant Rainfall Rates", "Rain Rate"),
  STORM_TRACKS("storm_tracks", "Storm Cell Tracks", "Storm Tracks"),
  ESTIMATED_PRECIP("precip_est", "1-Hr Est. Precipitation", "Est. Precip"),
}

enum class WeatherForecastLayer(val id: String, val label: String, val shortLabel: String) {
  NONE("none", "Forecast Off", "Off"),
  WIND("wind", "NWS Surface Wind Forecast", "Wind"),
  RAINFALL("rainfall", "QPF Rainfall Forecast", "Rainfall"),
  HURRICANE_MODELS("hurricane", "Central Pacific Cyclone Cone", "Cyclone"),
  MARINE("marine", "Marine & Channel Forecast", "Marine"),
  SURF("surf", "Hawaiʻi High Surf Forecast", "Surf"),
}

enum class WebhookPipelineStage(val order: Int, val label: String) {
  RECEIVE_EVENT(1, "Receive Event"),
  VALIDATE_SOURCE(2, "Validate Source"),
  GEOFENCE_IMPACT(3, "Geofence Impact"),
  CREATE_MAP_OBJECT(4, "Create Map Object"),
  GENERATE_OVERLAY(5, "Generate Overlay"),
  NOTIFY_USER(6, "Notify User"),
  LOG_EVENT(7, "Log Event"),
  EXECUTE_ACTIONS(8, "Execute Actions"),
}

enum class WeatherAutomationRuleId(
  val title: String,
  val triggerSummary: String,
  val actionsSummary: String,
) {
  FLOOD_WARNING_RULE(
    title = "Rule #1 · Flood Warning Response",
    triggerSummary = "Triggers on NWS Flash Flood Warning or Flood Advisory",
    actionsSummary = "Zoom to impact area · Highlight roads & evac routes · Surface nearby cameras · Notify ops",
  ),
  HIGH_WIND_WARNING_RULE(
    title = "Rule #2 · High Wind & Aviation Ops",
    triggerSummary = "Triggers on NWS High Wind Warning or Wind Advisory",
    actionsSummary = "Display road hazards · Show ITO/KOA airport status · Enable FAA layer · Alert ops center",
  ),
  HEAVY_RAINFALL_RULE(
    title = "Rule #3 · Heavy Rainfall Mobility",
    triggerSummary = "Triggers on Heavy Rain / Severe Storm / Flood-prone corridor cells",
    actionsSummary = "Overlay Doppler + Traffic · Highlight flood-prone roads · Estimate corridor delay impact",
  ),
}

data class WeatherWebhookEventLog(
  val id: String,
  val alertId: String,
  val eventTitle: String,
  val sourceAgency: String,
  val timestampHst: String,
  val completedStages: List<WebhookPipelineStage>,
  val triggeredRules: List<WeatherAutomationRuleId>,
  val executedActions: List<String>,
  val outboundWebhookStatus: String,
  val isDrill: Boolean = false,
)

enum class OperationalDomain(val label: String, val shortLabel: String, val accentColor: Color) {
  TRANSPORTATION("Transportation Operations", "Transport", Color(0xFFF59E0B)),
  AVIATION("Aviation Operations", "Aviation", Color(0xFF0EA5E9)),
  SATELLITE("Satellite Operations", "Satellite", Color(0xFF8B5CF6)),
  WEATHER("Weather Operations", "Weather", Color(0xFF10B981)),
  EMERGENCY("Emergency Operations", "Emergency", Color(0xFFEF4444)),
}

enum class AttributionReliability(val label: String) {
  HEALTHY("Healthy"),
  ACTIVE("Active"),
  DEGRADED("Degraded"),
  OFFLINE("Offline"),
}

data class LayerAttribution(
  val layerId: String,
  val layerName: String,
  val domain: OperationalDomain,
  val sourceAgency: String,
  val providerName: String,
  val updatedEpochMs: Long,
  val updatedSummary: String,
  val refreshFrequency: String,
  val latencyMs: Long,
  val reliability: AttributionReliability,
  val priority: String = "High",
)

data class CrossLayerCorrelation(
  val id: String,
  val title: String,
  val severity: IncidentSeverity,
  val domains: List<OperationalDomain>,
  val district: BigIslandDistrict,
  val summary: String,
  val recommendedAction: String,
  val focusLat: Double,
  val focusLon: Double,
  val linkedCameraId: String? = null,
)

data class AirportOperationalStatus(
  val icao: String,
  val iata: String,
  val name: String,
  val district: BigIslandDistrict,
  val latitude: Double,
  val longitude: Double,
  val windSummary: String,
  val condition: String,
  val delayMinutes: Int,
)

enum class OperationalQuadPane(
  val title: String,
  val subtitle: String,
  val domain: OperationalDomain,
) {
  TRANSPORTATION_UL(
    title = "Transportation Ops",
    subtitle = "Traffic · HDOT · GoAkamai Cams",
    domain = OperationalDomain.TRANSPORTATION,
  ),
  AVIATION_UR(
    title = "Aviation Ops",
    subtitle = "FAA TFRs · ADS-B · Airports",
    domain = OperationalDomain.AVIATION,
  ),
  SATELLITE_LL(
    title = "Satellite Ops",
    subtitle = "NOAA GOES-18 · Fire · Cloud Motion",
    domain = OperationalDomain.SATELLITE,
  ),
  WEATHER_LR(
    title = "Weather Ops",
    subtitle = "Doppler · NWS Warnings · Webhooks",
    domain = OperationalDomain.WEATHER,
  ),
}

package com.example.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Standardized API Health & Telemetry contract (Developer Appendix Section 7,
 * Expanded NOAA Satellite 1.2F, and Hawaii NEXRAD Investigation Report).
 */
enum class ProviderHealthStatus(val wireValue: String, val displayLabel: String) {
  OPERATIONAL("operational", "Operational"),
  DEGRADED("degraded", "Degraded"),
  OUTAGE("outage", "Outage"),
  UNKNOWN("unknown", "Unknown"),
}

enum class ProviderAuthStatus(val wireValue: String, val displayLabel: String) {
  VALID("valid", "Valid"),
  EXPIRING("expiring", "Expiring"),
  INVALID("invalid", "Invalid"),
  NONE_REQUIRED("none-required", "Public (No Key)"),
}

enum class ProviderRateLimitStatus(val wireValue: String, val displayLabel: String) {
  OK("ok", "OK"),
  APPROACHING("approaching", "Approaching"),
  THROTTLED("throttled", "Throttled"),
}

data class ProviderHealthTelemetry(
  val source: String,
  val displayName: String,
  val domain: OperationalDomain,
  val status: ProviderHealthStatus = ProviderHealthStatus.UNKNOWN,
  val latencyMs: Long = 0L,
  val lastSuccessfulRefreshIso: String = "",
  val nextScheduledRefreshIso: String = "",
  val healthScore: Int = 0,
  val authentication: ProviderAuthStatus = ProviderAuthStatus.NONE_REQUIRED,
  val rateLimitStatus: ProviderRateLimitStatus = ProviderRateLimitStatus.OK,
  val dataAgeSeconds: Long = 0L,
  val errorMessage: String? = null,
  val stationIds: List<String> = emptyList(),
  val productCode: String? = null,
  val hstUpdatedLabel: String = "Pending",
  val layerSummary: String = "",
  val refreshCadenceLabel: String = "5-10 min",
  val licenseSummary: String = "Official Public Government Feed",
  val failoverActive: Boolean = false,
  val failoverTarget: String? = null,
) {
  fun toStandardHealthJson(): String {
    val obj = JSONObject()
      .put("source", source)
      .put("status", status.wireValue)
      .put("latencyMs", latencyMs)
      .put("lastSuccessfulRefresh", lastSuccessfulRefreshIso)
      .put("nextScheduledRefresh", nextScheduledRefreshIso)
      .put("healthScore", healthScore.coerceIn(0, 100))
      .put("authentication", authentication.wireValue)
      .put("rateLimitStatus", rateLimitStatus.wireValue)
      .put("dataAgeSeconds", dataAgeSeconds.coerceAtLeast(0L))
      .put("errorMessage", errorMessage ?: JSONObject.NULL)
    if (stationIds.isNotEmpty()) {
      val arr = JSONArray()
      stationIds.forEach { arr.put(it) }
      obj.put("stationIds", arr)
    }
    if (!productCode.isNullOrBlank()) {
      obj.put("product", productCode)
    }
    return obj.toString(2)
  }
}

data class AggregateSystemHealth(
  val overallScore: Int,
  val status: ProviderHealthStatus,
  val operationalCount: Int,
  val degradedCount: Int,
  val outageCount: Int,
  val totalCount: Int,
) {
  companion object {
    fun compute(providers: List<ProviderHealthTelemetry>): AggregateSystemHealth {
      if (providers.isEmpty()) {
        return AggregateSystemHealth(0, ProviderHealthStatus.UNKNOWN, 0, 0, 0, 0)
      }
      val avg = providers.map { it.healthScore.coerceIn(0, 100) }.average().toInt()
      val op = providers.count { it.status == ProviderHealthStatus.OPERATIONAL }
      val deg = providers.count { it.status == ProviderHealthStatus.DEGRADED }
      val out = providers.count { it.status == ProviderHealthStatus.OUTAGE }
      val aggStatus = when {
        out >= (providers.size / 2).coerceAtLeast(1) -> ProviderHealthStatus.OUTAGE
        deg > 0 || out > 0 -> ProviderHealthStatus.DEGRADED
        op > 0 -> ProviderHealthStatus.OPERATIONAL
        else -> ProviderHealthStatus.UNKNOWN
      }
      return AggregateSystemHealth(avg, aggStatus, op, deg, out, providers.size)
    }
  }
}

/**
 * Official four Hawaii WSR-88D (NEXRAD) radar sites under NWS Honolulu WFO (HFO).
 * Ordered in Big Island priority z-order (PHWA -> PHKM -> PHMO -> PHKI).
 */
enum class HawaiiNexradSite(
  val icao: String,
  val displayName: String,
  val shortLabel: String,
  val islandLabel: String,
  val owner: String,
  val elevationFeet: Int,
  val latitude: Double,
  val longitude: Double,
  val zOrderPriority: Int,
  val coverageNotes: String,
) {
  PHWA(
    icao = "PHWA",
    displayName = "South Shore (S. Big Island)",
    shortLabel = "PHWA",
    islandLabel = "Hawaiʻi Island South",
    owner = "FAA",
    elevationFeet = 1461,
    latitude = 19.0950,
    longitude = -155.5689,
    zOrderPriority = 1,
    coverageNotes = "South & southeast Big Island (highest priority for Puna / Hilo)",
  ),
  PHKM(
    icao = "PHKM",
    displayName = "Kamuela / Kohala (N. Big Island)",
    shortLabel = "PHKM",
    islandLabel = "Hawaiʻi Island North",
    owner = "FAA",
    elevationFeet = 3966,
    latitude = 20.1255,
    longitude = -155.7780,
    zOrderPriority = 2,
    coverageNotes = "North & east Big Island, eastern Haleakalā",
  ),
  PHMO(
    icao = "PHMO",
    displayName = "Molokaʻi",
    shortLabel = "PHMO",
    islandLabel = "Molokaʻi / Oʻahu / Maui",
    owner = "FAA",
    elevationFeet = 1444,
    latitude = 21.1328,
    longitude = -157.1803,
    zOrderPriority = 3,
    coverageNotes = "Oʻahu, Molokaʻi, Lānaʻi, and most of Maui",
  ),
  PHKI(
    icao = "PHKI",
    displayName = "South Kauaʻi",
    shortLabel = "PHKI",
    islandLabel = "Kauaʻi / W. Oʻahu",
    owner = "FAA",
    elevationFeet = 340,
    latitude = 21.8942,
    longitude = -159.5525,
    zOrderPriority = 4,
    coverageNotes = "Kauaʻi, western Oʻahu, tropical cyclone surveillance",
  );

  companion object {
    val allOrdered: List<HawaiiNexradSite> = entries.sortedBy { it.zOrderPriority }
    fun fromIcao(icao: String): HawaiiNexradSite? = entries.firstOrNull { it.icao.equals(icao, ignoreCase = true) }
  }
}

/**
 * Official IEM RIDGE Level III product codes for Hawaii NEXRAD tiles.
 */
enum class NexradProductCode(
  val code: String,
  val displayName: String,
  val shortLabel: String,
) {
  N0B("N0B", "Base Reflectivity (Super-Res)", "N0B Refl"),
  N0Q("N0Q", "Base Reflectivity (High-Res)", "N0Q HiRes"),
  N0U("N0U", "Base Radial Velocity", "N0U Vel"),
  N0S("N0S", "Storm-Relative Velocity", "N0S SRV"),
  NET("NET", "Echo Tops", "NET Tops"),
}

/**
 * IEM RIDGE relative-time tile offsets (`0` for latest, `m05m`..`m55m` for 5-min loop scrubbing).
 */
enum class NexradRelativeTimeStep(
  val iemToken: String,
  val shortLabel: String,
  val minutesAgo: Int,
) {
  M55("m55m", "-55m", 55),
  M50("m50m", "-50m", 50),
  M45("m45m", "-45m", 45),
  M40("m40m", "-40m", 40),
  M35("m35m", "-35m", 35),
  M30("m30m", "-30m", 30),
  M25("m25m", "-25m", 25),
  M20("m20m", "-20m", 20),
  M15("m15m", "-15m", 15),
  M10("m10m", "-10m", 10),
  M05("m05m", "-5m", 5),
  LATEST("0", "Live", 0);

  fun nextLoopStep(): NexradRelativeTimeStep {
    val list = entries
    val idx = list.indexOf(this)
    return list[(idx + 1) % list.size]
  }
}

data class NexradStationStatus(
  val site: HawaiiNexradSite,
  val status: ProviderHealthStatus = ProviderHealthStatus.OPERATIONAL,
  val lastScanIso: String = "",
  val dataAgeSeconds: Long = 0L,
  val activeAlarms: List<String> = emptyList(),
  val latencyMs: Long = 0L,
  val rdaStatusText: String = "Operate",
)

data class NexradStormAttribute(
  val id: String,
  val stationId: String,
  val stormId: String,
  val latitude: Double,
  val longitude: Double,
  val movementDirDeg: Int,
  val movementSpeedKt: Int,
  val maxDbz: Int,
  val topsKft: Int,
  val hailProbPct: Int,
  val tvs: String = "NONE",
  val meso: String = "NONE",
  val validIso: String = "",
)

data class NexradRadarUiState(
  val enabledSites: Set<HawaiiNexradSite> = HawaiiNexradSite.allOrdered.toSet(),
  val selectedProduct: NexradProductCode = NexradProductCode.N0B,
  val selectedTimeStep: NexradRelativeTimeStep = NexradRelativeTimeStep.LATEST,
  val isLoopPlaying: Boolean = false,
  val opacity: Float = 0.68f,
  val stationStatuses: Map<HawaiiNexradSite, NexradStationStatus> = HawaiiNexradSite.allOrdered.associateWith {
    NexradStationStatus(site = it)
  },
  val stormAttributes: List<NexradStormAttribute> = emptyList(),
  val lastRefreshedHst: String = "Standby",
  val fallbackToGoesIrActive: Boolean = false,
)

/**
 * Official Hawaii County, State, and Federal GIS jurisdictions.
 */
enum class HawaiiCountyJurisdiction(
  val id: String,
  val displayName: String,
  val shortLabel: String,
  val primaryRestUrl: String,
  val portalUrl: String,
  val defaultLat: Double,
  val defaultLon: Double,
  val defaultZoom: Float,
) {
  HAWAII_COUNTY(
    id = "hawaii_county",
    displayName = "Hawaiʻi County (Big Island)",
    shortLabel = "Big Island",
    primaryRestUrl = "https://gis.hawaiicounty.gov/arcgis/rest/services",
    portalUrl = "https://hawaii-county-civil-defense-agency-hawaiicountygis.hub.arcgis.com/",
    defaultLat = 19.60,
    defaultLon = -155.48,
    defaultZoom = 9.6f,
  ),
  STATEWIDE_HI(
    id = "statewide_hi",
    displayName = "State of Hawaiʻi Statewide GIS",
    shortLabel = "State GIS",
    primaryRestUrl = "https://geodata.hawaii.gov/arcgis/rest/services",
    portalUrl = "https://geoportal.hawaii.gov",
    defaultLat = 20.65,
    defaultLon = -157.40,
    defaultZoom = 7.4f,
  ),
  HONOLULU(
    id = "honolulu",
    displayName = "City & County of Honolulu (HoLIS)",
    shortLabel = "Oʻahu",
    primaryRestUrl = "https://honolulu-cchnl.opendata.arcgis.com/",
    portalUrl = "https://data.honolulu.gov/",
    defaultLat = 21.44,
    defaultLon = -157.96,
    defaultZoom = 10.6f,
  ),
  MAUI_COUNTY(
    id = "maui_county",
    displayName = "Maui County GIS",
    shortLabel = "Maui",
    primaryRestUrl = "https://mauicounty.maps.arcgis.com/home/index.html",
    portalUrl = "https://mauicounty.maps.arcgis.com/",
    defaultLat = 20.80,
    defaultLon = -156.33,
    defaultZoom = 10.3f,
  ),
  KAUAI_COUNTY(
    id = "kauai_county",
    displayName = "Kauaʻi County GIS",
    shortLabel = "Kauaʻi",
    primaryRestUrl = "https://kauai-open-data-kauaigis.hub.arcgis.com/",
    portalUrl = "https://www.kauai.gov/Home-M/GIS",
    defaultLat = 22.07,
    defaultLon = -159.52,
    defaultZoom = 10.6f,
  ),
}

data class CountyGisOperationalLayer(
  val id: String,
  val jurisdiction: HawaiiCountyJurisdiction,
  val title: String,
  val category: String,
  val restUrl: String,
  val stateFallbackUrl: String,
  val enabled: Boolean = true,
  val isUsingStateFallback: Boolean = false,
  val serviceCount: Int = 0,
  val currencyLabel: String = "Official REST",
  val attributionAgency: String,
)

data class FemaDisasterSummary(
  val disasterNumber: Int,
  val title: String,
  val incidentType: String,
  val declarationDate: String,
  val designatedArea: String,
  val state: String = "HI",
)

data class NwsGridpointSummary(
  val officeId: String,
  val gridX: Int,
  val gridY: Int,
  val shortForecast: String,
  val temperatureF: Int?,
  val windSummary: String,
  val updatedHst: String,
)

enum class AdsbProviderMode(val label: String) {
  AUTO_FAILOVER("Auto Failover (OpenSky → ADS-Bx)"),
  OPENSKY_NETWORK("OpenSky Network (Public)"),
  ADSB_EXCHANGE("ADS-B Exchange (Key)"),
}

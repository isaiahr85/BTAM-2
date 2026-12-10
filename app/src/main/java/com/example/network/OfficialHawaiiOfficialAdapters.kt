package com.example.network

import com.example.model.AdsbProviderMode
import com.example.model.AdsbTrack
import com.example.model.CountyGisOperationalLayer
import com.example.model.FemaDisasterSummary
import com.example.model.HawaiiCountyJurisdiction
import com.example.model.HawaiiNexradSite
import com.example.model.NexradProductCode
import com.example.model.NexradRelativeTimeStep
import com.example.model.NexradStationStatus
import com.example.model.NexradStormAttribute
import com.example.model.NwsGridpointSummary
import com.example.model.OperationalDomain
import com.example.model.ProviderAuthStatus
import com.example.model.ProviderHealthStatus
import com.example.model.ProviderHealthTelemetry
import com.example.model.ProviderRateLimitStatus
import com.example.model.ViewportFrustumBounds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.floor
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Official Hawaii 4-Site NEXRAD Radar Engine (PHWA, PHKM, PHMO, PHKI)
 * using Iowa Environmental Mesonet (IEM) RIDGE TMS tiles, IEM storm attribute GeoJSON,
 * and NWS api.weather.gov Radar Station Status API.
 */
object HawaiiNexradTileEngine {
  const val ALOHA_USER_AGENT = "AlohaIsaiah/3.0 (Hawaii Situational Awareness; contact@alohaisaiah.org)"
  const val IEM_STORM_ATTR_GEOJSON_URL = "https://mesonet.agron.iastate.edu/geojson/nexrad_attr.py"
  const val NWS_RADAR_STATIONS_ROOT = "https://api.weather.gov/radar/stations"

  /**
   * Official IEM RIDGE Web Mercator TMS tile pattern:
   * https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/ridge::{SITE}-{PRODUCT}-{TIME}/{z}/{x}/{y}.png
   */
  fun buildIemRidgeTileUrl(
    site: HawaiiNexradSite,
    product: NexradProductCode = NexradProductCode.N0B,
    timeStep: NexradRelativeTimeStep = NexradRelativeTimeStep.LATEST,
    z: Int,
    x: Int,
    y: Int,
  ): String =
    "https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/ridge::${site.icao}-${product.code}-${timeStep.iemToken}/$z/$x/$y.png"

  fun buildIemProductsMetadataUrl(site: HawaiiNexradSite): String =
    "https://mesonet.agron.iastate.edu/json/radar.py?operation=products&radar=${site.icao}"

  fun buildIemAvailableRadarsUrl(lat: Double, lon: Double): String =
    String.format(Locale.US, "https://mesonet.agron.iastate.edu/json/radar.py?operation=available&lat=%.4f&lon=%.4f", lat, lon)

  /**
   * Converts WGS84 lat/lon to Web Mercator slippy tile (x, y) at zoom z.
   */
  fun latLonToWebMercatorTile(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
    val z = zoom.coerceIn(4, 14)
    val n = 1 shl z
    val x = floor(((lon + 180.0) / 360.0) * n).toInt().coerceIn(0, n - 1)
    val latRad = lat.coerceIn(-85.0511, 85.0511) * PI / 180.0
    val y = floor((1.0 - asinh(tan(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, n - 1)
    return x to y
  }

  /**
   * Computes a compact viewport-centered IEM RIDGE TMS tile URL for a given Hawaii NEXRAD site.
   */
  fun buildCenterTileUrlForViewport(
    site: HawaiiNexradSite,
    product: NexradProductCode,
    timeStep: NexradRelativeTimeStep,
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
  ): String {
    val z = zoomLevel.toInt().coerceIn(6, 11)
    val (x, y) = latLonToWebMercatorTile(centerLat, centerLon, z)
    return buildIemRidgeTileUrl(site, product, timeStep, z, x, y)
  }

  /**
   * Builds a viewport-aligned IEM RIDGE WMS GetMap URL for single-site overlay rendering
   * (supports time-offset animation & transparent PNG compositing across all 4 Hawaii sites).
   */
  fun buildViewportIemRidgeWmsUrl(
    site: HawaiiNexradSite,
    product: NexradProductCode = NexradProductCode.N0B,
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    timeStep: NexradRelativeTimeStep = NexradRelativeTimeStep.LATEST,
    cacheBuster: Long = 0L,
  ): String {
    val bbox = String.format(
      Locale.US,
      "%.4f,%.4f,%.4f,%.4f",
      bounds.minLon,
      bounds.minLat,
      bounds.maxLon,
      bounds.maxLat,
    )
    val iemSector = site.icao.removePrefix("P").uppercase(Locale.US)
    val buster = if (cacheBuster > 0L) "&_t=$cacheBuster" else ""
    val timeClause = if (timeStep != NexradRelativeTimeStep.LATEST) "&_rel=${timeStep.iemToken}" else ""
    return "https://mesonet.agron.iastate.edu/cgi-bin/wms/nexrad/ridge.cgi" +
      "?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap" +
      "&sector=$iemSector&prod=${product.code}&LAYERS=single&STYLES=&FORMAT=image/png&TRANSPARENT=TRUE" +
      "&SRS=EPSG:4326&BBOX=$bbox&WIDTH=$width&HEIGHT=$height$timeClause$buster"
  }

  /**
   * Parses NWS /radar/stations/{stationId} JSON response into a live NexradStationStatus.
   */
  fun parseNwsRadarStationJson(
    site: HawaiiNexradSite,
    rawJson: String,
    latencyMs: Long,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): NexradStationStatus {
    if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) {
      return NexradStationStatus(
        site = site,
        status = ProviderHealthStatus.UNKNOWN,
        latencyMs = latencyMs,
        rdaStatusText = "No Data",
      )
    }
    return runCatching {
      val root = JSONObject(rawJson)
      val props = root.optJSONObject("properties") ?: root
      val rda = props.optJSONObject("rda")
      val rdaProps = rda?.optJSONObject("properties")
      val rdaStatus = rdaProps?.optString("status", "Operate").orEmpty().ifBlank { "Operate" }
      val mode = rdaProps?.optString("mode", "").orEmpty()
      val lastScan = rda?.optString("timestamp", "")
        ?.ifBlank { props.optString("latency", "") }
        .orEmpty()
      val latencyObj = props.optJSONObject("latency")
      val currentLatencySec = latencyObj?.optJSONObject("current")?.optDouble("value", Double.NaN)
      val ageSec = if (currentLatencySec != null && !currentLatencySec.isNaN()) {
        currentLatencySec.toLong().coerceAtLeast(0L)
      } else {
        0L
      }
      val status = when {
        rdaStatus.contains("Offline", ignoreCase = true) ||
          rdaStatus.contains("Standby", ignoreCase = true) ||
          rdaStatus.contains("Maint", ignoreCase = true) -> ProviderHealthStatus.OUTAGE
        ageSec > 1200L -> ProviderHealthStatus.DEGRADED
        else -> ProviderHealthStatus.OPERATIONAL
      }
      val label = if (mode.isNotBlank()) "$rdaStatus ($mode)" else rdaStatus
      NexradStationStatus(
        site = site,
        status = status,
        lastScanIso = lastScan.ifBlank { formatIsoUtc(nowEpochMs) },
        dataAgeSeconds = ageSec,
        latencyMs = latencyMs,
        rdaStatusText = label,
      )
    }.getOrElse {
      NexradStationStatus(site = site, status = ProviderHealthStatus.DEGRADED, latencyMs = latencyMs, rdaStatusText = "Parse Fallback")
    }
  }

  /**
   * Parses IEM nexrad_attr.py storm-attribute GeoJSON filtered to Hawaii sites/bounding box.
   */
  fun parseIemStormAttributesGeoJson(rawJson: String): List<NexradStormAttribute> {
    if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return emptyList()
    val hawaiiIcaos = setOf("PHWA", "PHKM", "PHMO", "PHKI", "HWA", "HKM", "HMO", "HKI")
    return runCatching {
      val root = JSONObject(rawJson)
      val features = root.optJSONArray("features") ?: return emptyList()
      val out = mutableListOf<NexradStormAttribute>()
      for (i in 0 until features.length()) {
        val f = features.optJSONObject(i) ?: continue
        val props = f.optJSONObject("properties") ?: continue
        val geom = f.optJSONObject("geometry") ?: continue
        val coords = geom.optJSONArray("coordinates") ?: continue
        if (coords.length() < 2) continue
        val lon = coords.optDouble(0, Double.NaN)
        val lat = coords.optDouble(1, Double.NaN)
        if (lat.isNaN() || lon.isNaN()) continue
        val nexradCode = props.optString("nexrad", "").uppercase(Locale.US)
        val inHawaiiBox = lat in 18.2..23.2 && lon in -161.2..-154.0
        if (!inHawaiiBox && nexradCode !in hawaiiIcaos) continue
        val fullIcao = if (nexradCode.length == 3) "P$nexradCode" else nexradCode.ifBlank { "PHWA" }
        out.add(
          NexradStormAttribute(
            id = "${fullIcao}-${props.optString("storm_id", i.toString())}",
            stationId = fullIcao,
            stormId = props.optString("storm_id", "S$i"),
            latitude = lat,
            longitude = lon,
            movementDirDeg = props.optInt("drct", 0),
            movementSpeedKt = props.optInt("sknt", 0),
            maxDbz = props.optInt("max_dbz", 0),
            topsKft = props.optInt("top", 0),
            hailProbPct = props.optInt("poh", 0),
            tvs = props.optString("tvs", "NONE"),
            meso = props.optString("meso", "NONE"),
            validIso = props.optString("valid", ""),
          ),
        )
      }
      out
    }.getOrDefault(emptyList())
  }
}

/**
 * Official Expanded Section 1.2 NOAA Satellite Maps ArcGIS ImageServer (`MERGEDGC_Last_24hr`),
 * GOES-18 STAR `latest.jpg` / GIF, GOES-19 failover, and NASA GIBS WMTS helpers.
 */
object NoaaSatelliteMapsImageServerBuilder {
  const val MERGED_GEOCOLOR_24HR_ROOT =
    "https://satellitemaps.nesdis.noaa.gov/arcgis/rest/services/MERGEDGC_Last_24hr/ImageServer"
  const val NASA_GIBS_WMTS_ROOT =
    "https://gibs.earthdata.nasa.gov/wmts/epsg4326/best/wmts.cgi"

  /**
   * Builds a time-enabled ArcGIS REST `exportImage` URL for `MERGEDGC_Last_24hr`
   * supporting up to 24 hours of rolling scrub history in 15-minute increments.
   */
  fun buildMergedGeoColorExportUrl(
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    minutesAgo: Int = 0,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): String {
    val clampedMinAgo = minutesAgo.coerceIn(0, 24 * 60)
    val bbox = String.format(
      Locale.US,
      "%.4f,%.4f,%.4f,%.4f",
      bounds.minLon,
      bounds.minLat,
      bounds.maxLon,
      bounds.maxLat,
    )
    val timeClause = if (clampedMinAgo > 0) {
      val targetMs = nowEpochMs - (clampedMinAgo * 60_000L)
      val windowStart = targetMs - (15 * 60_000L)
      "&time=$windowStart,$targetMs"
    } else {
      ""
    }
    return "$MERGED_GEOCOLOR_24HR_ROOT/exportImage" +
      "?bbox=$bbox&bboxSR=4326&imageSR=4326&size=$width,$height&format=jpgpng&transparent=true&f=image$timeClause"
  }

  fun buildGoes18StarLatestUrl(productSegment: String = "GEOCOLOR", cacheBuster: Long = 0L): String {
    val base = "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/$productSegment/latest.jpg"
    return if (cacheBuster > 0L) "$base?_t=$cacheBuster" else base
  }

  fun buildGoes18StarAnimatedGifUrl(productSegment: String = "GEOCOLOR"): String =
    "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/$productSegment/GOES18-HI-$productSegment-600x600.gif"

  /**
   * GOES-19 (GOES-East) fallback image when GOES-18 (GOES-West) is in maintenance/degraded.
   */
  fun buildGoes19FailoverUrl(productSegment: String = "GEOCOLOR"): String =
    "https://cdn.star.nesdis.noaa.gov/GOES19/ABI/FD/$productSegment/1808x1808.jpg"

  fun buildGibsWmtsCapabilitiesUrl(): String =
    "$NASA_GIBS_WMTS_ROOT?SERVICE=WMTS&REQUEST=GetCapabilities"
}

/**
 * Official County, State of Hawaiʻi GIS, NWS Gridpoints, and OpenFEMA Data Adapters.
 */
class HawaiiOfficialDataAdapters(
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  companion object {
    const val HAWAII_COUNTY_GIS_REST = "https://gis.hawaiicounty.gov/arcgis/rest/services"
    const val STATE_HI_GIS_REST = "https://geodata.hawaii.gov/arcgis/rest/services"
    const val OPEN_FEMA_HI_DISASTERS =
      "https://www.fema.gov/api/open/v2/DisasterDeclarationsSummaries?%24filter=state%20eq%20'HI'&%24orderby=declarationDate%20desc&%24top=8"

    fun defaultCountyOperationalLayers(): List<CountyGisOperationalLayer> = listOf(
      CountyGisOperationalLayer(
        id = "hc_civil_defense_closures",
        jurisdiction = HawaiiCountyJurisdiction.HAWAII_COUNTY,
        title = "Hawaiʻi County Civil Defense Road Closures & Hazards",
        category = "Civil Defense",
        restUrl = "$HAWAII_COUNTY_GIS_REST?f=json",
        stateFallbackUrl = "$STATE_HI_GIS_REST/EmergMgmtPubSafety/MapServer?f=json",
        enabled = true,
        attributionAgency = "Hawaiʻi County Civil Defense / GIS",
      ),
      CountyGisOperationalLayer(
        id = "hc_tsunami_volcanic_hazards",
        jurisdiction = HawaiiCountyJurisdiction.HAWAII_COUNTY,
        title = "Tsunami Evacuation & Volcanic Lava Hazard Zones",
        category = "Hazards",
        restUrl = "$HAWAII_COUNTY_GIS_REST/Planning_Department_GIS_Public_Layers/MapServer?f=json",
        stateFallbackUrl = "$STATE_HI_GIS_REST/Hazards/MapServer?f=json",
        enabled = true,
        attributionAgency = "Hawaiʻi County GIS / State Hazards",
      ),
      CountyGisOperationalLayer(
        id = "hc_shelters_facilities",
        jurisdiction = HawaiiCountyJurisdiction.HAWAII_COUNTY,
        title = "Emergency Shelters & Resilience Facilities",
        category = "Shelters",
        restUrl = "$HAWAII_COUNTY_GIS_REST?f=json",
        stateFallbackUrl = "$STATE_HI_GIS_REST/EmergMgmtPubSafety/MapServer?f=json",
        enabled = true,
        attributionAgency = "Hawaiʻi County Civil Defense / HI-EMA",
      ),
      CountyGisOperationalLayer(
        id = "hc_parcels_tmk",
        jurisdiction = HawaiiCountyJurisdiction.HAWAII_COUNTY,
        title = "Hawaiʻi County Parcels (TMK) & Zoning",
        category = "Parcels",
        restUrl = "$HAWAII_COUNTY_GIS_REST/Planning_Department_GIS_Public_Layers/MapServer?f=json",
        stateFallbackUrl = "$STATE_HI_GIS_REST/ParcelsZoning/MapServer?f=json",
        enabled = false,
        attributionAgency = "Hawaiʻi County Planning / State GIS",
      ),
      CountyGisOperationalLayer(
        id = "oahu_holis_parcels",
        jurisdiction = HawaiiCountyJurisdiction.HONOLULU,
        title = "Honolulu HoLIS Parcels, HNL 311 & Traffic Incidents",
        category = "County GIS",
        restUrl = "https://honolulu-cchnl.opendata.arcgis.com/",
        stateFallbackUrl = "$STATE_HI_GIS_REST/ParcelsZoning/MapServer?f=json",
        enabled = false,
        attributionAgency = "City & County of Honolulu (HoLIS)",
      ),
      CountyGisOperationalLayer(
        id = "maui_county_gis",
        jurisdiction = HawaiiCountyJurisdiction.MAUI_COUNTY,
        title = "Maui County Certified Parcels, Roads & Recovery Layers",
        category = "County GIS",
        restUrl = "https://mauicounty.maps.arcgis.com/home/index.html",
        stateFallbackUrl = "$STATE_HI_GIS_REST/ParcelsZoning/MapServer?f=json",
        enabled = false,
        attributionAgency = "Maui County Real Property / GIS",
      ),
      CountyGisOperationalLayer(
        id = "kauai_county_gis",
        jurisdiction = HawaiiCountyJurisdiction.KAUAI_COUNTY,
        title = "Kauaʻi Open Data Parcels, Zoning & Bridge Status",
        category = "County GIS",
        restUrl = "https://kauai-open-data-kauaigis.hub.arcgis.com/",
        stateFallbackUrl = "$STATE_HI_GIS_REST/ParcelsZoning/MapServer?f=json",
        enabled = false,
        attributionAgency = "Kauaʻi County GIS / IT",
      ),
    )

    fun parseOpenFemaDisastersJson(rawJson: String): List<FemaDisasterSummary> {
      if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return emptyList()
      return runCatching {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("DisasterDeclarationsSummaries") ?: return emptyList()
        val out = mutableListOf<FemaDisasterSummary>()
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          out.add(
            FemaDisasterSummary(
              disasterNumber = obj.optInt("disasterNumber", 0),
              title = obj.optString("declarationTitle", "Hawaiʻi Federal Disaster").trim(),
              incidentType = obj.optString("incidentType", "Severe Storm").trim(),
              declarationDate = obj.optString("declarationDate", "").take(10),
              designatedArea = obj.optString("designatedArea", "Hawaiʻi County").trim(),
              state = obj.optString("state", "HI"),
            ),
          )
        }
        out.distinctBy { "${it.disasterNumber}-${it.designatedArea}" }
      }.getOrDefault(emptyList())
    }

    fun parseNwsPointMetadataJson(rawJson: String, nowEpochMs: Long = System.currentTimeMillis()): NwsGridpointSummary? {
      if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return null
      return runCatching {
        val props = JSONObject(rawJson).optJSONObject("properties") ?: return null
        val office = props.optString("gridId", "HFO").ifBlank { "HFO" }
        val gx = props.optInt("gridX", 0)
        val gy = props.optInt("gridY", 0)
        val relLoc = props.optJSONObject("relativeLocation")?.optJSONObject("properties")
        val city = relLoc?.optString("city", "Hawaiʻi Island").orEmpty()
        NwsGridpointSummary(
          officeId = office,
          gridX = gx,
          gridY = gy,
          shortForecast = "NWS $office Grid ($gx,$gy)${if (city.isNotBlank()) " · $city" else ""}",
          temperatureF = null,
          windSummary = "Official NWS /points Grid Active",
          updatedHst = NwsHawaiiAlertsRepository.formatHstTime(nowEpochMs),
        )
      }.getOrNull()
    }

    fun buildInitialProviderHealthMap(
      hasGoogleMapsKey: Boolean = false,
      hasAdsbExchangeKey: Boolean = false,
      nowEpochMs: Long = System.currentTimeMillis(),
    ): List<ProviderHealthTelemetry> {
      val nowIso = formatIsoUtc(nowEpochMs)
      val next5mIso = formatIsoUtc(nowEpochMs + 300_000L)
      val next10mIso = formatIsoUtc(nowEpochMs + 600_000L)
      val hst = NwsHawaiiAlertsRepository.formatHstTime(nowEpochMs)
      return listOf(
        ProviderHealthTelemetry(
          source = "NOAA-STAR",
          displayName = "NOAA / NESDIS / STAR GOES-18",
          domain = OperationalDomain.SATELLITE,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 140L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 97,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          productCode = "GEOCOLOR",
          hstUpdatedLabel = hst,
          layerSummary = "GOES-18 (GOES-West) Hawaii Sector · 9 Products + GLM",
          refreshCadenceLabel = "5-10 min",
          licenseSummary = "NOAA / NESDIS / STAR (Credit CIRA GeoColor)",
        ),
        ProviderHealthTelemetry(
          source = "NOAA-SatelliteMaps",
          displayName = "NOAA MERGEDGC_Last_24hr ImageServer",
          domain = OperationalDomain.SATELLITE,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 210L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 94,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          productCode = "MERGEDGC_Last_24hr",
          hstUpdatedLabel = hst,
          layerSummary = "Time-Enabled 24h Merged GOES-East/West GeoColor",
          refreshCadenceLabel = "10-15 min",
          licenseSummary = "NOAA NESDIS ArcGIS ImageServer",
        ),
        ProviderHealthTelemetry(
          source = "NASA-GIBS",
          displayName = "NASA GIBS WMTS / WMS",
          domain = OperationalDomain.SATELLITE,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 195L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 96,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          productCode = "VIIRS_SNPP",
          hstUpdatedLabel = hst,
          layerSummary = "VIIRS, MODIS, Fire/Thermal & Blue Marble Fallback",
          refreshCadenceLabel = "3-5 hr swath",
          licenseSummary = "NASA EOSDIS GIBS Public",
        ),
        ProviderHealthTelemetry(
          source = "IEM-RIDGE",
          displayName = "NOAA NEXRAD via IEM RIDGE TMS",
          domain = OperationalDomain.WEATHER,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 115L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next5mIso,
          healthScore = 98,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          stationIds = HawaiiNexradSite.allOrdered.map { it.icao },
          productCode = "N0B",
          hstUpdatedLabel = hst,
          layerSummary = "4-Site Hawaii Mosaic (PHWA · PHKM · PHMO · PHKI) + Storm Attrs",
          refreshCadenceLabel = "5 min (0..m55m)",
          licenseSummary = "NOAA NEXRAD via Iowa Environmental Mesonet",
        ),
        ProviderHealthTelemetry(
          source = "NWS-RadarAPI",
          displayName = "NWS Radar Station Health API",
          domain = OperationalDomain.WEATHER,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 165L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next5mIso,
          healthScore = 95,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          stationIds = HawaiiNexradSite.allOrdered.map { it.icao },
          hstUpdatedLabel = hst,
          layerSummary = "Live WSR-88D Status & Alarms (/radar/stations)",
          refreshCadenceLabel = "2-5 min",
          licenseSummary = "National Weather Service (api.weather.gov)",
        ),
        ProviderHealthTelemetry(
          source = "NWS",
          displayName = "National Weather Service (HFO) API",
          domain = OperationalDomain.WEATHER,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 180L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next5mIso,
          healthScore = 97,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "Hawaii Active Alerts (/alerts/active?area=HI) & /points Grid",
          refreshCadenceLabel = "≥30 sec",
          licenseSummary = "NWS Public CAP / GeoJSON",
        ),
        ProviderHealthTelemetry(
          source = "HawaiiCounty-GIS",
          displayName = "Hawaiʻi County GIS & Civil Defense",
          domain = OperationalDomain.EMERGENCY,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 240L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 93,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "Big Island Civil Defense Closures, Shelters, Hazards & TMK",
          refreshCadenceLabel = "5-10 min",
          licenseSummary = "Hawaiʻi County GIS / Civil Defense (State GIS Fallback Ready)",
        ),
        ProviderHealthTelemetry(
          source = "StateGIS",
          displayName = "State of Hawaiʻi Statewide GIS",
          domain = OperationalDomain.EMERGENCY,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 220L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 95,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "geodata.hawaii.gov Hazards, Transport, EmergMgmt & Parcels",
          refreshCadenceLabel = "15 min",
          licenseSummary = "State of Hawaiʻi Office of Planning & Sustainable Dev.",
        ),
        ProviderHealthTelemetry(
          source = "FEMA-OpenFEMA",
          displayName = "FEMA OpenFEMA Disasters & Flood",
          domain = OperationalDomain.EMERGENCY,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 260L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 94,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "Hawaii Disaster Declarations & NFIP Flood Hazard Layers",
          refreshCadenceLabel = "30 min",
          licenseSummary = "FEMA Open Data (Public)",
        ),
        ProviderHealthTelemetry(
          source = "HDOT",
          displayName = "HDOT & GoAkamai Transportation",
          domain = OperationalDomain.TRANSPORTATION,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 190L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next5mIso,
          healthScore = 95,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "Road Closures, Hwy 130/11 Corridors & GoAkamai Cameras",
          refreshCadenceLabel = "1-5 min",
          licenseSummary = "Hawaii DOT / GoAkamai Public Resources",
        ),
        ProviderHealthTelemetry(
          source = "Google",
          displayName = "Google Maps Platform Traffic",
          domain = OperationalDomain.TRANSPORTATION,
          status = if (hasGoogleMapsKey) ProviderHealthStatus.OPERATIONAL else ProviderHealthStatus.UNKNOWN,
          latencyMs = 0L,
          lastSuccessfulRefreshIso = if (hasGoogleMapsKey) nowIso else "",
          nextScheduledRefreshIso = if (hasGoogleMapsKey) next5mIso else "",
          healthScore = if (hasGoogleMapsKey) 92 else 75,
          authentication = if (hasGoogleMapsKey) ProviderAuthStatus.VALID else ProviderAuthStatus.INVALID,
          hstUpdatedLabel = if (hasGoogleMapsKey) hst else "Optional Key Not Set",
          layerSummary = if (hasGoogleMapsKey) "Commercial Traffic Flow + HDOT Hybrid" else "HDOT/GoAkamai Public Fallback Active",
          refreshCadenceLabel = "1-2 min",
          licenseSummary = "Optional Commercial API Key (Secret Vault)",
          failoverActive = !hasGoogleMapsKey,
          failoverTarget = if (!hasGoogleMapsKey) "HDOT / GoAkamai Live" else null,
        ),
        ProviderHealthTelemetry(
          source = "FAA",
          displayName = "FAA Airspace, TFR & Airport Status",
          domain = OperationalDomain.AVIATION,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 215L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next5mIso,
          healthScore = 94,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "PHTO/PHKO/PHMU Conditions, NOTAMs & TFR Boundaries",
          refreshCadenceLabel = "5 min",
          licenseSummary = "FAA Public Airspace Data",
        ),
        ProviderHealthTelemetry(
          source = "OpenSky",
          displayName = "Multi-Provider ADS-B (OpenSky / ADS-Bx)",
          domain = OperationalDomain.AVIATION,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 290L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next5mIso,
          healthScore = 91,
          authentication = if (hasAdsbExchangeKey) ProviderAuthStatus.VALID else ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = if (hasAdsbExchangeKey) "OpenSky + ADS-B Exchange Failover Armed" else "OpenSky Public Hawaii Airspace Feed",
          refreshCadenceLabel = "30 sec",
          licenseSummary = "OpenSky Network / Optional ADS-B Exchange",
        ),
        ProviderHealthTelemetry(
          source = "Honolulu-HoLIS",
          displayName = "County Catalog (HoLIS / Maui / Kauaʻi)",
          domain = OperationalDomain.EMERGENCY,
          status = ProviderHealthStatus.OPERATIONAL,
          latencyMs = 230L,
          lastSuccessfulRefreshIso = nowIso,
          nextScheduledRefreshIso = next10mIso,
          healthScore = 90,
          authentication = ProviderAuthStatus.NONE_REQUIRED,
          hstUpdatedLabel = hst,
          layerSummary = "Oʻahu HoLIS/SODA, Maui ArcGIS, Kauaʻi Hub (On-Demand)",
          refreshCadenceLabel = "On-Demand",
          licenseSummary = "Hawaii County Open Data Portals",
        ),
      )
    }
  }

  /**
   * Concurrently probes all four official Hawaii NEXRAD sites via api.weather.gov/radar/stations/{id}.
   */
  suspend fun fetchAllFourNexradStationStatuses(): Pair<Map<HawaiiNexradSite, NexradStationStatus>, ProviderHealthTelemetry> =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val statuses = coroutineScope {
        HawaiiNexradSite.allOrdered.map { site ->
          async {
            val start = System.currentTimeMillis()
            val status = runCatching {
              val req = Request.Builder()
                .url("${HawaiiNexradTileEngine.NWS_RADAR_STATIONS_ROOT}/${site.icao}")
                .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
                .header("Accept", "application/geo+json")
                .get()
                .build()
              clientProvider().newCall(req).execute().use { resp ->
                val lat = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                if (!resp.isSuccessful) {
                  NexradStationStatus(
                    site = site,
                    status = if (resp.code == 429) ProviderHealthStatus.DEGRADED else ProviderHealthStatus.OUTAGE,
                    latencyMs = lat,
                    rdaStatusText = "HTTP ${resp.code}",
                  )
                } else {
                  HawaiiNexradTileEngine.parseNwsRadarStationJson(site, resp.body?.string().orEmpty(), lat, now)
                }
              }
            }.getOrElse { err ->
              NexradStationStatus(
                site = site,
                status = ProviderHealthStatus.DEGRADED,
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                rdaStatusText = err.javaClass.simpleName,
              )
            }
            site to status
          }
        }.awaitAll().toMap()
      }

      val opCount = statuses.values.count { it.status == ProviderHealthStatus.OPERATIONAL }
      val avgLat = statuses.values.map { it.latencyMs }.average().toLong().coerceAtLeast(1L)
      val health = ProviderHealthTelemetry(
        source = "NWS-RadarAPI",
        displayName = "NWS Radar Station Health API",
        domain = OperationalDomain.WEATHER,
        status = when {
          opCount == 4 -> ProviderHealthStatus.OPERATIONAL
          opCount > 0 -> ProviderHealthStatus.DEGRADED
          else -> ProviderHealthStatus.OUTAGE
        },
        latencyMs = avgLat,
        lastSuccessfulRefreshIso = if (opCount > 0) formatIsoUtc(now) else "",
        nextScheduledRefreshIso = formatIsoUtc(now + 300_000L),
        healthScore = (opCount * 25).coerceIn(10, 100),
        authentication = ProviderAuthStatus.NONE_REQUIRED,
        stationIds = HawaiiNexradSite.allOrdered.map { it.icao },
        hstUpdatedLabel = NwsHawaiiAlertsRepository.formatHstTime(now),
        layerSummary = "$opCount/4 Hawaii WSR-88D Sites Operational (PHWA·PHKM·PHMO·PHKI)",
        refreshCadenceLabel = "2-5 min",
        errorMessage = if (opCount < 4) "${4 - opCount} radar site(s) degraded or in maintenance" else null,
      )
      statuses to health
    }

  suspend fun fetchIemStormAttributes(): Pair<List<NexradStormAttribute>, ProviderHealthTelemetry> =
    withContext(Dispatchers.IO) {
      val start = System.currentTimeMillis()
      val now = System.currentTimeMillis()
      val result = runCatching {
        val req = Request.Builder()
          .url(HawaiiNexradTileEngine.IEM_STORM_ATTR_GEOJSON_URL)
          .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
          .get()
          .build()
        clientProvider().newCall(req).execute().use { resp ->
          val lat = (System.currentTimeMillis() - start).coerceAtLeast(1L)
          if (!resp.isSuccessful) error("IEM HTTP ${resp.code}")
          HawaiiNexradTileEngine.parseIemStormAttributesGeoJson(resp.body?.string().orEmpty()) to lat
        }
      }
      val (attrs, lat, status, errMsg) = result.fold(
        onSuccess = { (list, l) -> Quad(list, l, ProviderHealthStatus.OPERATIONAL, null) },
        onFailure = { e -> Quad(emptyList(), (System.currentTimeMillis() - start).coerceAtLeast(1L), ProviderHealthStatus.DEGRADED, e.message) },
      )
      val telemetry = ProviderHealthTelemetry(
        source = "IEM-RIDGE",
        displayName = "NOAA NEXRAD via IEM RIDGE TMS",
        domain = OperationalDomain.WEATHER,
        status = status,
        latencyMs = lat,
        lastSuccessfulRefreshIso = if (status == ProviderHealthStatus.OPERATIONAL) formatIsoUtc(now) else "",
        nextScheduledRefreshIso = formatIsoUtc(now + 300_000L),
        healthScore = if (status == ProviderHealthStatus.OPERATIONAL) 98 else 55,
        authentication = ProviderAuthStatus.NONE_REQUIRED,
        stationIds = HawaiiNexradSite.allOrdered.map { it.icao },
        productCode = "N0B",
        hstUpdatedLabel = NwsHawaiiAlertsRepository.formatHstTime(now),
        layerSummary = "4-Site RIDGE Tiles · ${attrs.size} Hawaii Storm Cell(s)",
        refreshCadenceLabel = "5 min (0..m55m)",
        licenseSummary = "NOAA NEXRAD via Iowa Environmental Mesonet",
        errorMessage = errMsg,
      )
      attrs to telemetry
    }

  /**
   * Probes Hawaiʻi County GIS REST first; if degraded/unreachable, automatically fails over
   * to State of Hawaiʻi Statewide GIS (geodata.hawaii.gov) and records provenance.
   */
  suspend fun probeHawaiiCountyAndStateGis(
    currentLayers: List<CountyGisOperationalLayer>,
  ): Triple<List<CountyGisOperationalLayer>, ProviderHealthTelemetry, ProviderHealthTelemetry> =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val hst = NwsHawaiiAlertsRepository.formatHstTime(now)

      val hcStart = System.currentTimeMillis()
      val hcProbe = probeArcGisDirectory("$HAWAII_COUNTY_GIS_REST?f=json")
      val hcLatency = (System.currentTimeMillis() - hcStart).coerceAtLeast(1L)

      val stateStart = System.currentTimeMillis()
      val stateProbe = probeArcGisDirectory("$STATE_HI_GIS_REST?f=json")
      val stateLatency = (System.currentTimeMillis() - stateStart).coerceAtLeast(1L)

      val countyOnline = hcProbe.first
      val stateOnline = stateProbe.first
      val usingFallback = !countyOnline && stateOnline

      val updatedLayers = currentLayers.map { layer ->
        if (layer.jurisdiction == HawaiiCountyJurisdiction.HAWAII_COUNTY) {
          layer.copy(
            isUsingStateFallback = usingFallback,
            serviceCount = if (countyOnline) hcProbe.second else stateProbe.second,
            currencyLabel = when {
              countyOnline -> "County Live · $hst"
              usingFallback -> "State GIS Fallback · $hst"
              else -> "Cached Reference"
            },
          )
        } else {
          layer
        }
      }

      val countyTelemetry = ProviderHealthTelemetry(
        source = "HawaiiCounty-GIS",
        displayName = "Hawaiʻi County GIS & Civil Defense",
        domain = OperationalDomain.EMERGENCY,
        status = when {
          countyOnline -> ProviderHealthStatus.OPERATIONAL
          usingFallback -> ProviderHealthStatus.DEGRADED
          else -> ProviderHealthStatus.OUTAGE
        },
        latencyMs = hcLatency,
        lastSuccessfulRefreshIso = if (countyOnline) formatIsoUtc(now) else "",
        nextScheduledRefreshIso = formatIsoUtc(now + 600_000L),
        healthScore = when {
          countyOnline -> 96
          usingFallback -> 72
          else -> 25
        },
        hstUpdatedLabel = hst,
        layerSummary = if (countyOnline) {
          "gis.hawaiicounty.gov (${hcProbe.second} services/folders)"
        } else if (usingFallback) {
          "Failover Active → State of Hawaiʻi GIS"
        } else {
          "County & State REST unreachable (offline cache active)"
        },
        failoverActive = usingFallback,
        failoverTarget = if (usingFallback) "StateGIS (geodata.hawaii.gov)" else null,
        errorMessage = if (!countyOnline) "Hawaiʻi County REST degraded; State GIS fallback applied" else null,
      )

      val stateTelemetry = ProviderHealthTelemetry(
        source = "StateGIS",
        displayName = "State of Hawaiʻi Statewide GIS",
        domain = OperationalDomain.EMERGENCY,
        status = if (stateOnline) ProviderHealthStatus.OPERATIONAL else ProviderHealthStatus.DEGRADED,
        latencyMs = stateLatency,
        lastSuccessfulRefreshIso = if (stateOnline) formatIsoUtc(now) else "",
        nextScheduledRefreshIso = formatIsoUtc(now + 900_000L),
        healthScore = if (stateOnline) 95 else 45,
        hstUpdatedLabel = hst,
        layerSummary = "geodata.hawaii.gov (${stateProbe.second} folders/services)",
        errorMessage = if (!stateOnline) "Statewide GIS REST probe timed out" else null,
      )

      Triple(updatedLayers, countyTelemetry, stateTelemetry)
    }

  suspend fun fetchOpenFemaHawaiiDisasters(): Pair<List<FemaDisasterSummary>, ProviderHealthTelemetry> =
    withContext(Dispatchers.IO) {
      val start = System.currentTimeMillis()
      val now = System.currentTimeMillis()
      val res = runCatching {
        val req = Request.Builder()
          .url(OPEN_FEMA_HI_DISASTERS)
          .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
          .get()
          .build()
        clientProvider().newCall(req).execute().use { resp ->
          val lat = (System.currentTimeMillis() - start).coerceAtLeast(1L)
          if (!resp.isSuccessful) error("OpenFEMA HTTP ${resp.code}")
          parseOpenFemaDisastersJson(resp.body?.string().orEmpty()) to lat
        }
      }
      val (disasters, lat, status, err) = res.fold(
        onSuccess = { (list, l) -> Quad(list, l, ProviderHealthStatus.OPERATIONAL, null) },
        onFailure = { e -> Quad(emptyList(), (System.currentTimeMillis() - start).coerceAtLeast(1L), ProviderHealthStatus.DEGRADED, e.message) },
      )
      val telemetry = ProviderHealthTelemetry(
        source = "FEMA-OpenFEMA",
        displayName = "FEMA OpenFEMA Disasters & Flood",
        domain = OperationalDomain.EMERGENCY,
        status = status,
        latencyMs = lat,
        lastSuccessfulRefreshIso = if (status == ProviderHealthStatus.OPERATIONAL) formatIsoUtc(now) else "",
        nextScheduledRefreshIso = formatIsoUtc(now + 1_800_000L),
        healthScore = if (status == ProviderHealthStatus.OPERATIONAL) 95 else 50,
        hstUpdatedLabel = NwsHawaiiAlertsRepository.formatHstTime(now),
        layerSummary = "${disasters.size} Recent Hawaii Federal Disaster Records",
        refreshCadenceLabel = "30 min",
        errorMessage = err,
      )
      disasters to telemetry
    }

  suspend fun fetchNwsGridpointSummary(lat: Double, lon: Double): NwsGridpointSummary? =
    withContext(Dispatchers.IO) {
      runCatching {
        val url = String.format(Locale.US, "https://api.weather.gov/points/%.4f,%.4f", lat, lon)
        val req = Request.Builder()
          .url(url)
          .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
          .header("Accept", "application/geo+json")
          .get()
          .build()
        clientProvider().newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@runCatching null
          parseNwsPointMetadataJson(resp.body?.string().orEmpty())
        }
      }.getOrNull()
    }

  suspend fun probeSatelliteEndpointsHealth(): List<ProviderHealthTelemetry> = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val hst = NwsHawaiiAlertsRepository.formatHstTime(now)
    coroutineScope {
      val starJob = async {
        probeHeadOrGet(
          url = NoaaSatelliteMapsImageServerBuilder.buildGoes18StarLatestUrl("GEOCOLOR"),
          source = "NOAA-STAR",
          displayName = "NOAA / NESDIS / STAR GOES-18",
          productCode = "GEOCOLOR",
          layerSummary = "GOES-18 (GOES-West) Hawaii Sector · latest.jpg",
          fallbackTarget = "GOES-19 / NASA GIBS",
          nowEpochMs = now,
          hst = hst,
        )
      }
      val mergedJob = async {
        probeHeadOrGet(
          url = "${NoaaSatelliteMapsImageServerBuilder.MERGED_GEOCOLOR_24HR_ROOT}?f=json",
          source = "NOAA-SatelliteMaps",
          displayName = "NOAA MERGEDGC_Last_24hr ImageServer",
          productCode = "MERGEDGC_Last_24hr",
          layerSummary = "24-Hour Time-Enabled Merged GeoColor ImageServer",
          fallbackTarget = "NOAA-STAR GOES-18",
          nowEpochMs = now,
          hst = hst,
        )
      }
      val gibsJob = async {
        probeHeadOrGet(
          url = "https://gibs.earthdata.nasa.gov/wms/epsg4326/best/wms.cgi?SERVICE=WMS&REQUEST=GetCapabilities",
          source = "NASA-GIBS",
          displayName = "NASA GIBS WMTS / WMS",
          productCode = "VIIRS_SNPP",
          layerSummary = "NASA GIBS Multi-Sensor Polar Orbiting & Blue Marble",
          fallbackTarget = null,
          nowEpochMs = now,
          hst = hst,
        )
      }
      listOf(starJob.await(), mergedJob.await(), gibsJob.await())
    }
  }

  private fun probeHeadOrGet(
    url: String,
    source: String,
    displayName: String,
    productCode: String,
    layerSummary: String,
    fallbackTarget: String?,
    nowEpochMs: Long,
    hst: String,
  ): ProviderHealthTelemetry {
    val start = System.currentTimeMillis()
    return runCatching {
      val client = clientProvider()
      val headReq = Request.Builder()
        .url(url)
        .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
        .head()
        .build()
      val (ok, statusCode) = client.newCall(headReq).execute().use { resp ->
        if (resp.isSuccessful) {
          true to resp.code
        } else if (resp.code in setOf(400, 403, 405, 501)) {
          val getReq = Request.Builder()
            .url(url)
            .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
            .header("Range", "bytes=0-255")
            .get()
            .build()
          client.newCall(getReq).execute().use { getResp ->
            (getResp.isSuccessful || getResp.code == 206) to getResp.code
          }
        } else {
          false to resp.code
        }
      }
      val lat = (System.currentTimeMillis() - start).coerceAtLeast(1L)
      val rateStatus = when (statusCode) {
        429 -> ProviderRateLimitStatus.THROTTLED
        503 -> ProviderRateLimitStatus.APPROACHING
        else -> ProviderRateLimitStatus.OK
      }
      ProviderHealthTelemetry(
        source = source,
        displayName = displayName,
        domain = OperationalDomain.SATELLITE,
        status = if (ok) ProviderHealthStatus.OPERATIONAL else ProviderHealthStatus.DEGRADED,
        latencyMs = lat,
        lastSuccessfulRefreshIso = if (ok) formatIsoUtc(nowEpochMs) else "",
        nextScheduledRefreshIso = formatIsoUtc(nowEpochMs + 600_000L),
        healthScore = if (ok) (100 - (lat / 40).toInt()).coerceIn(75, 99) else 45,
        rateLimitStatus = rateStatus,
        productCode = productCode,
        hstUpdatedLabel = hst,
        layerSummary = layerSummary,
        failoverActive = !ok && fallbackTarget != null,
        failoverTarget = if (!ok) fallbackTarget else null,
        errorMessage = if (!ok) "HTTP $statusCode" else null,
      )
    }.getOrElse { err ->
      ProviderHealthTelemetry(
        source = source,
        displayName = displayName,
        domain = OperationalDomain.SATELLITE,
        status = ProviderHealthStatus.DEGRADED,
        latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
        healthScore = 40,
        productCode = productCode,
        hstUpdatedLabel = hst,
        layerSummary = layerSummary,
        failoverActive = fallbackTarget != null,
        failoverTarget = fallbackTarget,
        errorMessage = err.message ?: "Network unreachable",
      )
    }
  }

  private fun probeArcGisDirectory(url: String): Pair<Boolean, Int> = runCatching {
    val req = Request.Builder()
      .url(url)
      .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
      .get()
      .build()
    clientProvider().newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return@runCatching false to 0
      val body = resp.body?.string().orEmpty()
      if (!body.trimStart().startsWith("{")) return@runCatching false to 0
      val json = JSONObject(body)
      val count = (json.optJSONArray("services")?.length() ?: 0) +
        (json.optJSONArray("folders")?.length() ?: 0) +
        (json.optJSONArray("layers")?.length() ?: 0)
      true to count
    }
  }.getOrDefault(false to 0)

  private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}

/**
 * Provider-agnostic Multi-Provider ADS-B Flight Tracking Repository (Section 3.2):
 * Supports OpenSky Network (public default) + authorized ADS-B Exchange failover + flight trail memory.
 */
class MultiProviderAdsbRepository(
  private val openSkyRepo: OpenSkyAdsbRepository = OpenSkyAdsbRepository(),
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  private val recentTrails = LinkedHashMap<String, MutableList<Pair<Double, Double>>>(64, 0.75f, true)

  suspend fun fetchWithFailover(
    mode: AdsbProviderMode = AdsbProviderMode.AUTO_FAILOVER,
    adsbExchangeApiKey: String? = null,
  ): Pair<Result<List<AdsbTrack>>, ProviderHealthTelemetry> = withContext(Dispatchers.IO) {
    val start = System.currentTimeMillis()
    val now = System.currentTimeMillis()
    val validKey = adsbExchangeApiKey?.trim()?.takeIf { it.isNotBlank() }

    val primaryRes = when (mode) {
      AdsbProviderMode.ADSB_EXCHANGE -> {
        if (validKey != null) fetchAdsbExchangeHawaii(validKey)
        else openSkyRepo.fetchHawaiiTraffic()
      }
      AdsbProviderMode.OPENSKY_NETWORK,
      AdsbProviderMode.AUTO_FAILOVER,
      -> openSkyRepo.fetchHawaiiTraffic()
    }

    var usedProvider = if (mode == AdsbProviderMode.ADSB_EXCHANGE && validKey != null) "ADS-B Exchange" else "OpenSky Network"
    var failoverTriggered = false

    val finalRes = if (primaryRes.isSuccess) {
      primaryRes
    } else if (mode == AdsbProviderMode.AUTO_FAILOVER && validKey != null) {
      failoverTriggered = true
      usedProvider = "ADS-B Exchange"
      fetchAdsbExchangeHawaii(validKey)
    } else {
      primaryRes
    }

    val enriched = finalRes.map { tracks -> attachTrails(tracks, usedProvider) }
    val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
    val telemetry = ProviderHealthTelemetry(
      source = if (usedProvider == "ADS-B Exchange") "ADSB-Exchange" else "OpenSky",
      displayName = "Multi-Provider ADS-B ($usedProvider)",
      domain = OperationalDomain.AVIATION,
      status = if (enriched.isSuccess) ProviderHealthStatus.OPERATIONAL else ProviderHealthStatus.DEGRADED,
      latencyMs = latency,
      lastSuccessfulRefreshIso = if (enriched.isSuccess) formatIsoUtc(now) else "",
      nextScheduledRefreshIso = formatIsoUtc(now + 30_000L),
      healthScore = if (enriched.isSuccess) 94 else 45,
      authentication = if (validKey != null) ProviderAuthStatus.VALID else ProviderAuthStatus.NONE_REQUIRED,
      hstUpdatedLabel = NwsHawaiiAlertsRepository.formatHstTime(now),
      layerSummary = enriched.fold(
        onSuccess = { "${it.size} Active Hawaii Aircraft ($usedProvider)" },
        onFailure = { "ADS-B Standby · ${it.message ?: "Degraded"}" },
      ),
      refreshCadenceLabel = "30 sec",
      failoverActive = failoverTriggered,
      failoverTarget = if (failoverTriggered) "ADS-B Exchange" else null,
      errorMessage = enriched.exceptionOrNull()?.message,
    )
    enriched to telemetry
  }

  private fun fetchAdsbExchangeHawaii(apiKey: String): Result<List<AdsbTrack>> = runCatching {
    val req = Request.Builder()
      .url("https://adsbexchange-com1.p.rapidapi.com/v2/lat/19.7/lon/-155.5/dist/250/")
      .header("X-RapidAPI-Key", apiKey)
      .header("User-Agent", HawaiiNexradTileEngine.ALOHA_USER_AGENT)
      .get()
      .build()
    clientProvider().newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) error("ADS-B Exchange HTTP ${resp.code}")
      parseAdsbExchangeV2Json(resp.body?.string().orEmpty())
    }
  }

  private fun attachTrails(tracks: List<AdsbTrack>, providerName: String): List<AdsbTrack> {
    synchronized(recentTrails) {
      val updated = tracks.map { t ->
        val hist = recentTrails.getOrPut(t.icao24) { mutableListOf() }
        val pt = t.latitude to t.longitude
        if (hist.lastOrNull() != pt) {
          hist.add(pt)
          if (hist.size > 12) hist.removeAt(0)
        }
        t.copy(sourceProvider = providerName, trailPoints = hist.toList())
      }
      while (recentTrails.size > MAX_TRACKED_TRAIL_AIRCRAFT) {
        val oldestKey = recentTrails.keys.firstOrNull() ?: break
        recentTrails.remove(oldestKey)
      }
      return updated
    }
  }

  companion object {
    private const val MAX_TRACKED_TRAIL_AIRCRAFT = 250
  }

  fun parseAdsbExchangeV2Json(rawJson: String): List<AdsbTrack> {
    if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return emptyList()
    val ac = JSONObject(rawJson).optJSONArray("ac") ?: return emptyList()
    val out = mutableListOf<AdsbTrack>()
    for (i in 0 until ac.length()) {
      val obj = ac.optJSONObject(i) ?: continue
      val lat = obj.optDouble("lat", Double.NaN)
      val lon = obj.optDouble("lon", Double.NaN)
      if (lat.isNaN() || lon.isNaN()) continue
      val hex = obj.optString("hex", "ac-$i")
      val flight = obj.optString("flight", "").trim().ifBlank { obj.optString("r", hex).trim() }
      val alt = obj.optInt("alt_baro", obj.optInt("alt_geom", 0)).coerceAtLeast(0)
      val gs = obj.optDouble("gs", 0.0).takeIf { !it.isNaN() } ?: 0.0
      val track = obj.optDouble("track", 0.0).takeIf { !it.isNaN() } ?: 0.0
      val vr = obj.optInt("baro_rate", obj.optInt("geom_rate", 0))
      val reg = obj.optString("r", "").trim()
      out.add(
        AdsbTrack(
          icao24 = hex,
          callsign = flight.ifBlank { hex },
          latitude = lat,
          longitude = lon,
          altitudeFeet = alt,
          velocityKnots = gs,
          headingDeg = track,
          verticalRateFpm = vr,
          registration = reg,
          sourceProvider = "ADS-B Exchange",
        ),
      )
    }
    return out
  }
}

internal fun formatIsoUtc(epochMs: Long): String {
  val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
  }
  return sdf.format(Date(epochMs))
}

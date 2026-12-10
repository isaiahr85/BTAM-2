package com.example.network

import com.example.model.AdsbTrack
import com.example.model.PtaNoticeInfo
import com.example.model.TfrAdvisory
import com.example.model.ViewportFrustumBounds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class GibsPreset(
  val id: String,
  val label: String,
  val latitude: Double,
  val longitude: Double,
  val halfSpanDeg: Double,
)

enum class SatelliteImageryLayer(
  val id: String,
  val label: String,
  val shortLabel: String,
  val provider: String,
  val wmsLayerId: String,
  val supportsDate: Boolean = true,
  val isNoaaGoes: Boolean = false,
) {
  VIIRS_SNPP(
    id = "viirs_snpp",
    label = "NASA VIIRS SNPP True Color",
    shortLabel = "VIIRS SNPP",
    provider = "NASA GIBS",
    wmsLayerId = "VIIRS_SNPP_CorrectedReflectance_TrueColor",
    supportsDate = true,
  ),
  VIIRS_NOAA20(
    id = "viirs_noaa20",
    label = "NASA/NOAA-20 VIIRS True Color",
    shortLabel = "NOAA-20",
    provider = "NASA GIBS",
    wmsLayerId = "VIIRS_NOAA20_CorrectedReflectance_TrueColor",
    supportsDate = true,
  ),
  MODIS_TERRA(
    id = "modis_terra",
    label = "NASA MODIS Terra True Color",
    shortLabel = "MODIS",
    provider = "NASA GIBS",
    wmsLayerId = "MODIS_Terra_CorrectedReflectance_TrueColor",
    supportsDate = true,
  ),
  BLUE_MARBLE(
    id = "blue_marble",
    label = "NASA Blue Marble (Cloud-Free)",
    shortLabel = "Blue Marble",
    provider = "NASA GIBS",
    wmsLayerId = "BlueMarble_NextGeneration",
    supportsDate = false,
  ),
  NOAA_GOES_WEST_VIS(
    id = "goes_west_vis",
    label = "NOAA GOES-18 Visible (Live)",
    shortLabel = "GOES Vis",
    provider = "NOAA GOES-West",
    wmsLayerId = "goes_west_vis",
    supportsDate = false,
    isNoaaGoes = true,
  ),
  NOAA_GOES_WEST_IR(
    id = "goes_west_ir",
    label = "NOAA GOES-18 Infrared (Live)",
    shortLabel = "GOES IR",
    provider = "NOAA GOES-West",
    wmsLayerId = "goes_west_ir",
    supportsDate = false,
    isNoaaGoes = true,
  ),
}

data class EonetHazardEvent(
  val id: String,
  val title: String,
  val category: String,
  val dateIso: String,
  val latitude: Double,
  val longitude: Double,
  val sourceUrl: String,
)

data class HawaiiWebcamFeed(
  val id: String,
  val name: String,
  val provider: String,
  val imageUrl: String,
  val portalUrl: String,
  val latitude: Double,
  val longitude: Double,
  val elevationFeet: Int,
)

object NoaaGoesSatelliteUrlBuilder {
  enum class GoesHawaiiBand(
    val id: String,
    val label: String,
    val shortLabel: String,
    val starPathSegment: String,
    val fallbackStarSegment: String,
    val iemWmsEndpoint: String,
    val iemWmsLayer: String,
    val isMotionLoop: Boolean = false,
  ) {
    GEOCOLOR(
      id = "geocolor",
      label = "GOES-18 GeoColor (Day/Night)",
      shortLabel = "GeoColor",
      starPathSegment = "GEOCOLOR",
      fallbackStarSegment = "02",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_vis.cgi",
      iemWmsLayer = "goes_west_vis",
    ),
    VISIBLE_02(
      id = "vis02",
      label = "GOES-18 Visible (Band 02)",
      shortLabel = "Visible",
      starPathSegment = "02",
      fallbackStarSegment = "GEOCOLOR",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_vis.cgi",
      iemWmsLayer = "goes_west_vis",
    ),
    INFRARED_13(
      id = "ir13",
      label = "GOES-18 Clean IR (Band 13)",
      shortLabel = "Infrared",
      starPathSegment = "13",
      fallbackStarSegment = "14",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_ir.cgi",
      iemWmsLayer = "goes_west_ir",
    ),
    WATER_VAPOR_09(
      id = "wv09",
      label = "GOES-18 Water Vapor (Band 09)",
      shortLabel = "Water Vapor",
      starPathSegment = "09",
      fallbackStarSegment = "08",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_wv.cgi",
      iemWmsLayer = "goes_west_wv",
    ),
    CLOUD_TOP_PHASE(
      id = "cloud_top",
      label = "GOES-18 Cloud-Top Microphysics (Ch 11)",
      shortLabel = "Cloud-Top",
      starPathSegment = "DayNightCloudMicroCombo",
      fallbackStarSegment = "11",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_ir.cgi",
      iemWmsLayer = "goes_west_ir",
    ),
    FIRE_DETECTION(
      id = "fire_temp",
      label = "GOES-18 Fire & Volcanic Thermal (Ch 07)",
      shortLabel = "Fire Detect",
      starPathSegment = "FireTemperature",
      fallbackStarSegment = "07",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_ir.cgi",
      iemWmsLayer = "goes_west_ir",
    ),
    CLOUD_MOTION(
      id = "cloud_motion",
      label = "GOES-18 Cloud Motion Loop (HI Sector)",
      shortLabel = "Cloud Motion",
      starPathSegment = "GEOCOLOR",
      fallbackStarSegment = "13",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_vis.cgi",
      iemWmsLayer = "goes_west_vis",
      isMotionLoop = true,
    ),
    AIR_MASS_RGB(
      id = "air_mass",
      label = "GOES-18 Air Mass RGB (Atmosphere)",
      shortLabel = "Air Mass",
      starPathSegment = "AirMass",
      fallbackStarSegment = "09",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_wv.cgi",
      iemWmsLayer = "goes_west_wv",
    ),
    GLM_LIGHTNING_GEOCOLOR(
      id = "glm_geocolor",
      label = "GOES-18 GLM Lightning + GeoColor",
      shortLabel = "GLM + Geo",
      starPathSegment = "GLM",
      fallbackStarSegment = "GEOCOLOR",
      iemWmsEndpoint = "https://mesonet.agron.iastate.edu/cgi-bin/wms/goes/west_ir.cgi",
      iemWmsLayer = "goes_west_ir",
    ),
  }

  /**
   * Direct NOAA NESDIS STAR GOES-18 Hawaii sector imagery (updated every ~10 minutes).
   */
  fun buildHawaiiSectorImageUrl(
    band: GoesHawaiiBand = GoesHawaiiBand.GEOCOLOR,
    resolutionPx: Int = 1200,
    cacheBuster: Long = 0L,
  ): String {
    val size = when {
      resolutionPx <= 600 -> 600
      resolutionPx <= 1200 -> 1200
      else -> 2400
    }
    val base = "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/${band.starPathSegment}/${size}x${size}.jpg"
    return if (cacheBuster > 0L) "$base?_t=$cacheBuster" else base
  }

  /**
   * Resilient ordered URL chain for any GOES-18 band (primary STAR product -> alternate band -> 600px -> NASA Blue Marble).
   */
  fun buildResilientHawaiiSectorUrls(
    band: GoesHawaiiBand = GoesHawaiiBand.GEOCOLOR,
    resolutionPx: Int = 1200,
    cacheBuster: Long = 0L,
  ): List<String> {
    val size = if (resolutionPx <= 600) 600 else 1200
    val suffix = if (cacheBuster > 0L) "?_t=$cacheBuster" else ""
    return listOf(
      "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/${band.starPathSegment}/${size}x${size}.jpg$suffix",
      "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/${band.starPathSegment}/latest.jpg$suffix",
      "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/${band.fallbackStarSegment}/${size}x${size}.jpg$suffix",
      "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/SECTOR/hi/${band.starPathSegment}/600x600.jpg$suffix",
      NoaaSatelliteMapsImageServerBuilder.buildGoes19FailoverUrl(
        if (band == GoesHawaiiBand.GEOCOLOR) "GEOCOLOR" else "13",
      ),
      NasaGibsUrlBuilder.buildWmsSnapshotUrl(
        centerLat = 19.8,
        centerLon = -156.5,
        halfSpanDeg = 2.6,
        layer = SatelliteImageryLayer.BLUE_MARBLE.wmsLayerId,
        isoDate = "",
        zoomLevel = 9f,
      ),
    ).distinct()
  }

  /**
   * Viewport-aligned live NOAA GOES-West WMS 1.1.1 overlay (EPSG:4326 lon,lat axis order).
   */
  fun buildViewportWmsUrl(
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    isInfrared: Boolean = false,
    band: GoesHawaiiBand? = null,
    cacheBuster: Long = 0L,
  ): String {
    val resolvedBand = band ?: if (isInfrared) GoesHawaiiBand.INFRARED_13 else GoesHawaiiBand.VISIBLE_02
    val bbox = String.format(
      Locale.US,
      "%.5f,%.5f,%.5f,%.5f",
      bounds.minLon,
      bounds.minLat,
      bounds.maxLon,
      bounds.maxLat,
    )
    val base = "${resolvedBand.iemWmsEndpoint}?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap" +
      "&LAYERS=${resolvedBand.iemWmsLayer}&STYLES=&FORMAT=image/png&TRANSPARENT=TRUE" +
      "&SRS=EPSG:4326&BBOX=$bbox&WIDTH=$width&HEIGHT=$height"
    return if (cacheBuster > 0L) "$base&_t=$cacheBuster" else base
  }
}

object NasaGibsUrlBuilder {
  private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

  val presets = listOf(
    GibsPreset("orchidland", "Orchidland (Puna)", 19.5519, -155.0131, 0.22),
    GibsPreset("kilauea", "Kīlauea Caldera", 19.4069, -155.2834, 0.28),
    GibsPreset("mauna_loa", "Mauna Loa Summit", 19.4721, -155.5922, 0.35),
    GibsPreset("hilo_bay", "Hilo Bay / Harbor", 19.7260, -155.0866, 0.18),
    GibsPreset("pta_saddle", "Pohakuloa / Saddle", 19.7544, -155.5332, 0.32),
    GibsPreset("big_island", "Full Hawaiʻi Island", 19.58, -155.55, 1.10),
  )

  /**
   * Empty string selects NASA GIBS "Latest" mode (omitting TIME so GIBS serves
   * its most recent valid swath regardless of device clock or UTC ingest lag).
   */
  fun defaultIsoDate(): String = ""

  fun yesterdayUtcIsoDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(System.currentTimeMillis() - 86_400_000L))
  }

  fun sanitizeIsoDate(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed.equals("latest", ignoreCase = true)) return null
    return trimmed.takeIf { ISO_DATE_REGEX.matches(it) }
  }

  fun pixelExtentForZoom(zoomLevel: Float): Pair<Int, Int> {
    return when {
      zoomLevel < 8f -> 512 to 512
      zoomLevel < 12f -> 768 to 768
      else -> 1024 to 1024
    }
  }

  fun buildWmsSnapshotUrl(
    centerLat: Double,
    centerLon: Double,
    halfSpanDeg: Double = 0.25,
    layer: String = SatelliteImageryLayer.VIIRS_SNPP.wmsLayerId,
    isoDate: String = defaultIsoDate(),
    zoomLevel: Float = 11f,
    cacheBuster: Long = 0L,
  ): String {
    val latSpan = halfSpanDeg.coerceIn(0.05, 4.0)
    val lonSpan = (latSpan / cos(centerLat * PI / 180.0).coerceAtLeast(0.25)).coerceIn(0.05, 4.5)
    val bounds = ViewportFrustumBounds(
      minLat = (centerLat - latSpan).coerceIn(-89.0, 89.0),
      maxLat = (centerLat + latSpan).coerceIn(-89.0, 89.0),
      minLon = (centerLon - lonSpan).coerceIn(-179.9, 179.9),
      maxLon = (centerLon + lonSpan).coerceIn(-179.9, 179.9),
    )
    val (width, height) = pixelExtentForZoom(zoomLevel)
    return buildRawGibsWmsUrl(
      bounds = bounds,
      width = width,
      height = height,
      wmsLayerId = layer,
      isoDate = isoDate,
      cacheBuster = cacheBuster,
    )
  }

  fun buildViewportWmsUrl(
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    layer: SatelliteImageryLayer = SatelliteImageryLayer.VIIRS_SNPP,
    isoDate: String = defaultIsoDate(),
    cacheBuster: Long = 0L,
    goesBand: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand? = null,
  ): String {
    if (layer.isNoaaGoes) {
      return NoaaGoesSatelliteUrlBuilder.buildViewportWmsUrl(
        bounds = bounds,
        width = width,
        height = height,
        isInfrared = layer == SatelliteImageryLayer.NOAA_GOES_WEST_IR,
        band = goesBand,
        cacheBuster = cacheBuster,
      )
    }
    return buildRawGibsWmsUrl(
      bounds = bounds,
      width = width,
      height = height,
      wmsLayerId = layer.wmsLayerId,
      isoDate = if (layer.supportsDate) isoDate else "",
      cacheBuster = cacheBuster,
    )
  }

  /**
   * Builds a resilient ordered URL chain so NASA/NOAA satellite imagery never
   * stalls on a bad date, clock skew, or orbital swath gap.
   */
  fun buildResilientViewportUrls(
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    layer: SatelliteImageryLayer = SatelliteImageryLayer.VIIRS_SNPP,
    isoDate: String = defaultIsoDate(),
    cacheBuster: Long = 0L,
    goesBand: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand? = null,
  ): List<String> = buildList {
    add(buildViewportWmsUrl(bounds, width, height, layer, isoDate, cacheBuster, goesBand))
    if (layer.supportsDate && sanitizeIsoDate(isoDate) != null) {
      add(buildViewportWmsUrl(bounds, width, height, layer, "", cacheBuster))
    }
    if (layer == SatelliteImageryLayer.VIIRS_SNPP) {
      add(buildViewportWmsUrl(bounds, width, height, SatelliteImageryLayer.VIIRS_NOAA20, "", cacheBuster))
    }
    if (layer != SatelliteImageryLayer.BLUE_MARBLE) {
      add(buildViewportWmsUrl(bounds, width, height, SatelliteImageryLayer.BLUE_MARBLE, "", cacheBuster))
    }
  }.distinct()

  fun buildResilientSnapshotUrls(
    centerLat: Double,
    centerLon: Double,
    halfSpanDeg: Double = 0.25,
    layer: SatelliteImageryLayer = SatelliteImageryLayer.VIIRS_SNPP,
    isoDate: String = defaultIsoDate(),
    zoomLevel: Float = 11f,
    cacheBuster: Long = 0L,
    goesBand: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand? = null,
  ): List<String> {
    val latSpan = halfSpanDeg.coerceIn(0.05, 4.0)
    val lonSpan = (latSpan / cos(centerLat * PI / 180.0).coerceAtLeast(0.25)).coerceIn(0.05, 4.5)
    val bounds = ViewportFrustumBounds(
      minLat = (centerLat - latSpan).coerceIn(-89.0, 89.0),
      maxLat = (centerLat + latSpan).coerceIn(-89.0, 89.0),
      minLon = (centerLon - lonSpan).coerceIn(-179.9, 179.9),
      maxLon = (centerLon + lonSpan).coerceIn(-179.9, 179.9),
    )
    val (width, height) = pixelExtentForZoom(zoomLevel)
    return buildResilientViewportUrls(bounds, width, height, layer, isoDate, cacheBuster, goesBand)
  }

  private fun buildRawGibsWmsUrl(
    bounds: ViewportFrustumBounds,
    width: Int,
    height: Int,
    wmsLayerId: String,
    isoDate: String,
    cacheBuster: Long,
  ): String {
    val bbox = String.format(
      Locale.US,
      "%.5f,%.5f,%.5f,%.5f",
      bounds.minLat,
      bounds.minLon,
      bounds.maxLat,
      bounds.maxLon,
    )
    val validDate = if (wmsLayerId == SatelliteImageryLayer.BLUE_MARBLE.wmsLayerId) {
      null
    } else {
      sanitizeIsoDate(isoDate)
    }
    val timeClause = if (validDate != null) "&TIME=$validDate" else ""
    val busterClause = if (cacheBuster > 0L) "&_t=$cacheBuster" else ""
    return "https://gibs.earthdata.nasa.gov/wms/epsg4326/best/wms.cgi" +
      "?SERVICE=WMS&REQUEST=GetMap&VERSION=1.3.0" +
      "&LAYERS=$wmsLayerId&STYLES=default&FORMAT=image/jpeg" +
      "&CRS=EPSG:4326&BBOX=$bbox" +
      "&WIDTH=$width&HEIGHT=$height$timeClause$busterClause"
  }
}

object HawaiiDopplerUrlBuilder {
  enum class RadarSite(
    val id: String,
    val label: String,
    val shortLabel: String,
    val workspace: String,
    val layerId: String,
  ) {
    MRMS_HAWAII("MRMS", "NWS Hawaii Mosaic (MRMS)", "MRMS Mosaic", "hawaii", "hawaii_bref_qcd"),
    PHWA_SOUTH("PHWA", "South Hawaiʻi Reflectivity (PHWA)", "PHWA Puna", "phwa", "phwa_sr_bref"),
    PHWA_VELOCITY("PHWA_VEL", "South Hawaiʻi Velocity (PHWA)", "PHWA Vel", "phwa", "phwa_sr_bvel"),
    PHKM_KOHALA("PHKM", "Kohala / Waimea (PHKM)", "PHKM Kohala", "phkm", "phkm_sr_bref"),
  }

  fun buildWmsRadarUrl(
    site: RadarSite = RadarSite.MRMS_HAWAII,
    minLat: Double = 18.8,
    minLon: Double = -156.2,
    maxLat: Double = 20.4,
    maxLon: Double = -154.6,
    width: Int = 768,
    height: Int = 768,
    cacheBuster: Long = 0L,
  ): String {
    val bbox = formatBbox(minLat, minLon, maxLat, maxLon)
    val base = "https://opengeo.ncep.noaa.gov/geoserver/${site.workspace}/wms" +
      "?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap" +
      "&LAYERS=${site.layerId}&STYLES=&FORMAT=image/png&TRANSPARENT=TRUE" +
      "&CRS=EPSG:4326&BBOX=$bbox" +
      "&WIDTH=$width&HEIGHT=$height"
    return if (cacheBuster > 0L) "$base&_t=$cacheBuster" else base
  }

  fun buildViewportWmsRadarUrl(
    site: RadarSite,
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    cacheBuster: Long = 0L,
  ): String = buildWmsRadarUrl(
    site = site,
    minLat = bounds.minLat,
    minLon = bounds.minLon,
    maxLat = bounds.maxLat,
    maxLon = bounds.maxLon,
    width = width,
    height = height,
    cacheBuster = cacheBuster,
  )

  /**
   * Builds a 3-tier resilient NOAA radar fallback chain:
   * 1) Dedicated GeoServer workspace WMS (`opengeo.ncep.noaa.gov/geoserver/{workspace}/wms`)
   * 2) Root GeoServer WMS with workspace-qualified layer (`LAYERS={workspace}:{layerId}`)
   * 3) NOAA nowCOAST NEXRAD WMS (`nowcoast.noaa.gov`) as secondary live radar source
   */
  fun buildResilientViewportRadarUrls(
    site: RadarSite,
    bounds: ViewportFrustumBounds,
    width: Int = 768,
    height: Int = 768,
    cacheBuster: Long = 0L,
  ): List<String> = buildResilientRadarUrls(
    site = site,
    minLat = bounds.minLat,
    minLon = bounds.minLon,
    maxLat = bounds.maxLat,
    maxLon = bounds.maxLon,
    width = width,
    height = height,
    cacheBuster = cacheBuster,
  )

  fun buildResilientRadarUrls(
    site: RadarSite = RadarSite.MRMS_HAWAII,
    minLat: Double = 18.8,
    minLon: Double = -156.2,
    maxLat: Double = 20.4,
    maxLon: Double = -154.6,
    width: Int = 768,
    height: Int = 768,
    cacheBuster: Long = 0L,
  ): List<String> {
    val bbox = formatBbox(minLat, minLon, maxLat, maxLon)
    val buster = if (cacheBuster > 0L) "&_t=$cacheBuster" else ""
    val primary = buildWmsRadarUrl(site, minLat, minLon, maxLat, maxLon, width, height, cacheBuster)
    val rootGeoServer = "https://opengeo.ncep.noaa.gov/geoserver/wms" +
      "?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap" +
      "&LAYERS=${site.workspace}:${site.layerId}&STYLES=&FORMAT=image/png&TRANSPARENT=TRUE" +
      "&CRS=EPSG:4326&BBOX=$bbox&WIDTH=$width&HEIGHT=$height$buster"
    val mrmsFallback = if (site != RadarSite.MRMS_HAWAII) {
      buildWmsRadarUrl(RadarSite.MRMS_HAWAII, minLat, minLon, maxLat, maxLon, width, height, cacheBuster)
    } else {
      null
    }
    val nowCoastFallback = "https://nowcoast.noaa.gov/arcgis/services/nowcoast/radar_meteo_imagery_nexrad_time/MapServer/WmsServer" +
      "?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap" +
      "&LAYERS=1&STYLES=&FORMAT=image/png&TRANSPARENT=TRUE" +
      "&CRS=EPSG:4326&BBOX=$bbox&WIDTH=$width&HEIGHT=$height$buster"
    return listOfNotNull(primary, rootGeoServer, mrmsFallback, nowCoastFallback).distinct()
  }

  private fun formatBbox(minLat: Double, minLon: Double, maxLat: Double, maxLon: Double): String =
    String.format(Locale.US, "%.4f,%.4f,%.4f,%.4f", minLat, minLon, maxLat, maxLon)
}

object SharedHttpClient {
  @Volatile
  private var diskCacheDir: java.io.File? = null

  @Volatile
  private var cachedClient: OkHttpClient? = null

  fun configureDiskCache(cacheDir: java.io.File) {
    val targetDir = java.io.File(cacheDir, "geoos_tile_cache")
    synchronized(this) {
      if (diskCacheDir?.absolutePath == targetDir.absolutePath && cachedClient != null) {
        return
      }
      targetDir.mkdirs()
      diskCacheDir = targetDir
      // Keep any existing client's DiskLruCache intact if already built on this directory
      if (cachedClient == null) {
        cachedClient = null
      }
    }
  }

  val instance: OkHttpClient
    get() = cachedClient ?: synchronized(this) {
      cachedClient ?: OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .apply {
          diskCacheDir?.let { dir ->
            cache(okhttp3.Cache(dir, 32L * 1024L * 1024L))
          }
        }
        .addInterceptor { chain ->
          val original = chain.request()
          val req = if (original.header("User-Agent").isNullOrBlank()) {
            original.newBuilder()
              .header("User-Agent", "AlohaIsaiah/3.0 (Hawaii Situational Awareness; contact@alohaisaiah.org)")
              .build()
          } else {
            original
          }
          chain.proceed(req)
        }
        .build()
        .also { cachedClient = it }
    }
}

class NasaSatFeedRepository(
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  suspend fun fetchEonetHazards(limit: Int = 18): Result<List<EonetHazardEvent>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val url = "https://eonet.gsfc.nasa.gov/api/v3/events/geojson?status=open&limit=$limit"
        val req = Request.Builder().url(url).get().build()
        clientProvider().newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("NASA EONET HTTP ${resp.code}")
          val body = resp.body?.string().orEmpty()
          parseEonetGeoJson(body)
        }
      }
    }

  companion object {
    fun parseEonetGeoJson(rawJson: String): List<EonetHazardEvent> {
      if (rawJson.isBlank()) return emptyList()
      val root = JSONObject(rawJson)
      val features = root.optJSONArray("features") ?: return emptyList()
      val out = mutableListOf<EonetHazardEvent>()
      for (i in 0 until features.length()) {
        val f = features.optJSONObject(i) ?: continue
        val props = f.optJSONObject("properties") ?: continue
        val geom = f.optJSONObject("geometry") ?: continue
        val type = geom.optString("type")
        val coordsPair = extractLatLon(type, geom.optJSONArray("coordinates")) ?: continue
        val cats = props.optJSONArray("categories")
        val catTitle = cats?.optJSONObject(0)?.optString("title") ?: "Natural Hazard"
        val sources = props.optJSONArray("sources")
        val sourceUrl = sources?.optJSONObject(0)?.optString("url") ?: "https://eonet.gsfc.nasa.gov"
        out.add(
          EonetHazardEvent(
            id = props.optString("id", "eonet-$i"),
            title = props.optString("title", "Unnamed Hazard"),
            category = catTitle,
            dateIso = props.optString("date", ""),
            latitude = coordsPair.first,
            longitude = coordsPair.second,
            sourceUrl = sourceUrl,
          ),
        )
      }
      return out
    }

    private fun extractLatLon(type: String, coords: JSONArray?): Pair<Double, Double>? {
      if (coords == null) return null
      return when (type.lowercase(Locale.US)) {
        "point" -> {
          if (coords.length() < 2) null
          else coords.optDouble(1) to coords.optDouble(0)
        }
        "polygon" -> {
          val ring = coords.optJSONArray(0) ?: return null
          if (ring.length() == 0) return null
          var sumLat = 0.0
          var sumLon = 0.0
          var count = 0
          for (j in 0 until ring.length()) {
            val pt = ring.optJSONArray(j) ?: continue
            if (pt.length() >= 2) {
              sumLon += pt.optDouble(0)
              sumLat += pt.optDouble(1)
              count++
            }
          }
          if (count == 0) null else (sumLat / count) to (sumLon / count)
        }
        else -> null
      }
    }
  }
}

object PtaAdvisoryParser {
  fun parseNotice(rawText: String): PtaNoticeInfo {
    val ceilingMatch = Regex("""(\d{1,2},?\d{3})\s*(?:ft|FEET)""", RegexOption.IGNORE_CASE).find(rawText)
    val ceiling = ceilingMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toIntOrNull() ?: 30000
    val windowMatches = Regex("""\b\d{4}\s*[-–]\s*\d{4}\s*(?:HST|L)?\b""", RegexOption.IGNORE_CASE)
      .findAll(rawText)
      .map { it.value.trim() }
      .toList()
    val status = if (rawText.contains("HOT", ignoreCase = true) || rawText.contains("ACTIVE", ignoreCase = true)) {
      "ACTIVE LIVE FIRE / R-3103"
    } else {
      "SCHEDULED / CHECK DAILY"
    }
    return PtaNoticeInfo(
      areaId = "R-3101 / R-3103 PTA",
      statusText = status,
      ceilingFeet = ceiling,
      activeWindows = windowMatches.ifEmpty { listOf("0600-2200 HST Advisory Window") },
    )
  }
}

class HawaiiAirspaceRepository(
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  suspend fun fetchHawaiiTfrs(): Result<List<TfrAdvisory>> = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url("https://tfr.faa.gov/tfrapi/exportTfrList")
        .get()
        .build()
      clientProvider().newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) error("FAA TFR feed HTTP ${resp.code}")
        val body = resp.body?.string().orEmpty()
        parseTfrResponse(body)
      }
    }
  }

  companion object {
    fun parseTfrResponse(rawBody: String): List<TfrAdvisory> {
      val trimmed = rawBody.trim()
      if (trimmed.isEmpty() || trimmed.startsWith("<")) {
        // Reject HTML error/WAF/XML payloads cleanly instead of crashing JSONObject
        return emptyList()
      }
      return when {
        trimmed.startsWith("[") -> parseTfrJsonArray(JSONArray(trimmed))
        trimmed.startsWith("{") -> parseTfrGeoJson(JSONObject(trimmed))
        else -> emptyList()
      }
    }

    private fun parseTfrJsonArray(array: JSONArray): List<TfrAdvisory> {
      val out = mutableListOf<TfrAdvisory>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val state = obj.optString("state")
        val facility = obj.optString("facility")
        val desc = obj.optString("description")
        val isHawaii = state.equals("HI", ignoreCase = true) ||
          facility.contains("HCF", ignoreCase = true) ||
          facility.contains("ITO", ignoreCase = true) ||
          desc.contains("Hawaii", ignoreCase = true) ||
          desc.contains("Kilauea", ignoreCase = true) ||
          desc.contains("Hilo", ignoreCase = true)
        if (!isHawaii) continue

        val lat = obj.optDouble("latitude", 19.45).takeIf { !it.isNaN() } ?: 19.45
        val lon = obj.optDouble("longitude", -155.28).takeIf { !it.isNaN() } ?: -155.28
        out.add(
          TfrAdvisory(
            notamId = obj.optString("notam_id", "FDC-${i + 1}"),
            title = desc.ifBlank { "Hawaiʻi Flight Restriction" },
            centerLat = lat,
            centerLon = lon,
            radiusNm = obj.optDouble("radius", 3.0).takeIf { !it.isNaN() && it > 0.0 } ?: 3.0,
            floorFeet = obj.optInt("floor", 0),
            ceilingFeet = obj.optInt("ceiling", 10000),
            detail = "Facility: ${facility.ifBlank { "HCF" }}",
          ),
        )
      }
      return out
    }

    private fun parseTfrGeoJson(root: JSONObject): List<TfrAdvisory> {
      val features = root.optJSONArray("features") ?: return emptyList()
      val out = mutableListOf<TfrAdvisory>()
      for (i in 0 until features.length()) {
        val feat = features.optJSONObject(i) ?: continue
        val props = feat.optJSONObject("properties") ?: JSONObject()
        val geom = feat.optJSONObject("geometry") ?: continue
        val coords = geom.optJSONArray("coordinates") ?: continue
        if (coords.length() < 2) continue
        val lon = coords.optDouble(0)
        val lat = coords.optDouble(1)
        if (lat !in 18.0..23.0 || lon !in -161.0..-154.0) continue
        out.add(
          TfrAdvisory(
            notamId = props.optString("notamId", "GEO-$i"),
            title = props.optString("title", "Hawaiʻi TFR"),
            centerLat = lat,
            centerLon = lon,
            radiusNm = props.optDouble("radiusNm", 3.0),
            floorFeet = props.optInt("floorFeet", 0),
            ceilingFeet = props.optInt("ceilingFeet", 10000),
            detail = props.optString("detail", ""),
          ),
        )
      }
      return out
    }
  }
}

class HawaiiWebcamsRepository {
  val officialStillCams: List<HawaiiWebcamFeed> = listOf(
    HawaiiWebcamFeed(
      id = "hvo-pgcam",
      name = "USGS HVO Puʻu ʻŌʻō / East Rift (PGcam)",
      provider = "USGS Hawaiian Volcano Observatory",
      imageUrl = "https://volcanoes.usgs.gov/observatories/hvo/cams/PGcam/images/M.jpg",
      portalUrl = "https://www.usgs.gov/observatories/hvo/webcams",
      latitude = 19.386,
      longitude = -155.105,
      elevationFeet = 2250,
    ),
    HawaiiWebcamFeed(
      id = "hvo-f1cam",
      name = "USGS HVO Halemaʻumaʻu Thermal (F1cam)",
      provider = "USGS Hawaiian Volcano Observatory",
      imageUrl = "https://volcanoes.usgs.gov/observatories/hvo/cams/F1cam/images/M.jpg",
      portalUrl = "https://www.usgs.gov/observatories/hvo/webcams",
      latitude = 19.406,
      longitude = -155.281,
      elevationFeet = 4070,
    ),
    HawaiiWebcamFeed(
      id = "hvo-mlcam",
      name = "USGS HVO Mauna Loa North Rim (MLcam)",
      provider = "USGS Hawaiian Volcano Observatory",
      imageUrl = "https://volcanoes.usgs.gov/observatories/hvo/cams/MLcam/images/M.jpg",
      portalUrl = "https://www.usgs.gov/observatories/hvo/webcams",
      latitude = 19.475,
      longitude = -155.591,
      elevationFeet = 13680,
    ),
    HawaiiWebcamFeed(
      id = "faa-hilo-e",
      name = "FAA WeatherCam Hilo East",
      provider = "FAA WeatherCams",
      imageUrl = "https://weathercams.faa.gov/api/sites/291/camera/1/latest-image",
      portalUrl = "https://weathercams.faa.gov/",
      latitude = 19.7202,
      longitude = -155.0485,
      elevationFeet = 38,
    ),
    HawaiiWebcamFeed(
      id = "uh-maunakea",
      name = "UH MKWC Mauna Kea Summit North",
      provider = "University of Hawaiʻi",
      imageUrl = "https://mkwc.ifa.hawaii.edu/current/cams/cfht/cfht-latest.jpg",
      portalUrl = "https://mkwc.ifa.hawaii.edu/current/cams/",
      latitude = 19.8253,
      longitude = -155.4689,
      elevationFeet = 13796,
    ),
    HawaiiWebcamFeed(
      id = "uh-gemini",
      name = "UH MKWC Gemini West Horizon",
      provider = "University of Hawaiʻi",
      imageUrl = "https://mkwc.ifa.hawaii.edu/current/cams/gemini/gemini-latest.jpg",
      portalUrl = "https://mkwc.ifa.hawaii.edu/current/cams/",
      latitude = 19.8238,
      longitude = -155.4690,
      elevationFeet = 13820,
    ),
  )
}

class OpenSkyAdsbRepository(
  private val clientProvider: () -> OkHttpClient = { SharedHttpClient.instance },
) {
  suspend fun fetchHawaiiTraffic(): Result<List<AdsbTrack>> = withContext(Dispatchers.IO) {
    runCatching {
      val url = "https://opensky-network.org/api/states/all?lamin=18.8&lomin=-160.5&lamax=22.4&lomax=-154.6"
      val req = Request.Builder().url(url).get().build()
      clientProvider().newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) error("OpenSky HTTP ${resp.code}")
        val body = resp.body?.string().orEmpty()
        parseOpenSkyStates(body)
      }
    }
  }

  companion object {
    fun parseOpenSkyStates(rawJson: String): List<AdsbTrack> {
      if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return emptyList()
      val root = JSONObject(rawJson)
      val states = root.optJSONArray("states") ?: return emptyList()
      val tracks = mutableListOf<AdsbTrack>()
      for (i in 0 until states.length()) {
        val row = states.optJSONArray(i) ?: continue
        val lon = row.optDouble(5, Double.NaN)
        val lat = row.optDouble(6, Double.NaN)
        if (lat.isNaN() || lon.isNaN()) continue
        val meters = row.optDouble(7, 0.0).takeIf { !it.isNaN() } ?: 0.0
        val altFeet = (meters * 3.28084).toInt().coerceAtLeast(0)
        val mps = row.optDouble(9, 0.0).takeIf { !it.isNaN() } ?: 0.0
        val knots = mps * 1.94384
        val heading = row.optDouble(10, 0.0).takeIf { !it.isNaN() } ?: 0.0
        val vertRateMps = row.optDouble(11, 0.0).takeIf { !it.isNaN() } ?: 0.0
        val vertRateFpm = (vertRateMps * 196.8504).toInt()
        tracks.add(
          AdsbTrack(
            icao24 = row.optString(0, "unk"),
            callsign = row.optString(1, "").trim().ifBlank { row.optString(0, "VFR") },
            latitude = lat,
            longitude = lon,
            altitudeFeet = altFeet,
            velocityKnots = knots,
            headingDeg = heading,
            verticalRateFpm = vertRateFpm,
            sourceProvider = "OpenSky Network",
          ),
        )
      }
      return tracks
    }
  }
}

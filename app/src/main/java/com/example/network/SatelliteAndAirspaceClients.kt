package com.example.network

import com.example.model.AdsbTrack
import com.example.model.PtaNoticeInfo
import com.example.model.TfrAdvisory
import com.example.model.ViewportFrustumBounds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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

object NasaGibsUrlBuilder {
  val presets = listOf(
    GibsPreset("orchidland", "Orchidland (Puna)", 19.5519, -155.0131, 0.22),
    GibsPreset("kilauea", "Kīlauea Caldera", 19.4069, -155.2834, 0.28),
    GibsPreset("mauna_loa", "Mauna Loa Summit", 19.4721, -155.5922, 0.35),
    GibsPreset("hilo_bay", "Hilo Bay / Harbor", 19.7260, -155.0866, 0.18),
    GibsPreset("pta_saddle", "Pohakuloa / Saddle", 19.7544, -155.5332, 0.32),
    GibsPreset("big_island", "Full Hawaiʻi Island", 19.58, -155.55, 1.10),
  )

  fun defaultIsoDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    // Yesterday UTC guarantees full GIBS swath availability
    return sdf.format(Date(System.currentTimeMillis() - 86_400_000L))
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
    layer: String = "VIIRS_SNPP_CorrectedReflectance_TrueColor",
    isoDate: String = defaultIsoDate(),
    zoomLevel: Float = 11f,
  ): String {
    val latSpan = halfSpanDeg.coerceIn(0.05, 4.0)
    val lonSpan = (latSpan / cos(centerLat * PI / 180.0).coerceAtLeast(0.25)).coerceIn(0.05, 4.5)
    val minLat = (centerLat - latSpan).coerceIn(-89.0, 89.0)
    val maxLat = (centerLat + latSpan).coerceIn(-89.0, 89.0)
    val minLon = (centerLon - lonSpan).coerceIn(-179.9, 179.9)
    val maxLon = (centerLon + lonSpan).coerceIn(-179.9, 179.9)
    val (width, height) = pixelExtentForZoom(zoomLevel)

    return "https://gibs.earthdata.nasa.gov/wms/epsg4326/best/wms.cgi" +
      "?SERVICE=WMS&REQUEST=GetMap&VERSION=1.3.0" +
      "&LAYERS=$layer&STYLES=&FORMAT=image/jpeg" +
      "&CRS=EPSG:4326&BBOX=$minLat,$minLon,$maxLat,$maxLon" +
      "&WIDTH=$width&HEIGHT=$height&TIME=$isoDate"
  }
}

object HawaiiDopplerUrlBuilder {
  enum class RadarSite(val id: String, val label: String, val shortLabel: String, val layerId: String) {
    MRMS_HAWAII("MRMS", "NWS Hawaii Mosaic (MRMS)", "MRMS Mosaic", "hawaii_bref_qcd"),
    PHWA_SOUTH("PHWA", "South Hawaiʻi (Pāhala / Puna)", "PHWA Puna", "phwa_sr_bvel"),
    PHKM_KOHALA("PHKM", "Kohala / Waimea", "PHKM Kohala", "phkm_sr_bref"),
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
    val bbox = String.format(
      Locale.US,
      "%.4f,%.4f,%.4f,%.4f",
      minLat,
      minLon,
      maxLat,
      maxLon,
    )
    val base = "https://opengeo.ncep.noaa.gov/geoserver/${site.layerId}/ows" +
      "?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap" +
      "&LAYERS=${site.layerId}&FORMAT=image/png&TRANSPARENT=true" +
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
}

object SharedHttpClient {
  @Volatile
  private var diskCacheDir: java.io.File? = null

  @Volatile
  private var cachedClient: OkHttpClient? = null

  fun configureDiskCache(cacheDir: java.io.File) {
    diskCacheDir = java.io.File(cacheDir, "geoos_tile_cache").apply { mkdirs() }
    cachedClient = null
  }

  val instance: OkHttpClient
    get() = cachedClient ?: synchronized(this) {
      cachedClient ?: OkHttpClient.Builder()
        .apply {
          diskCacheDir?.let { dir ->
            cache(okhttp3.Cache(dir, 24L * 1024L * 1024L))
          }
        }
        .addInterceptor { chain ->
          val req = chain.request().newBuilder()
            .header("User-Agent", "VeriScope-GeoOS/1.0 (Android Geospatial Platform)")
            .build()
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
        tracks.add(
          AdsbTrack(
            icao24 = row.optString(0, "unk"),
            callsign = row.optString(1, "").trim().ifBlank { row.optString(0, "VFR") },
            latitude = lat,
            longitude = lon,
            altitudeFeet = altFeet,
            velocityKnots = knots,
            headingDeg = heading,
          ),
        )
      }
      return tracks
    }
  }
}

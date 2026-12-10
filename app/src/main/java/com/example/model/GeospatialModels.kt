package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AirspaceClassA
import com.example.ui.theme.AirspaceClassB
import com.example.ui.theme.AirspaceClassC
import com.example.ui.theme.AirspaceClassD
import com.example.ui.theme.AirspaceClassE
import com.example.ui.theme.AirspaceRestricted
import com.example.ui.theme.AirspaceTfr

enum class MapVisualThemeMode(val displayName: String, val shortCode: String) {
  SPACE_FORCE_ORBITAL("Space Force Orbital", "USSF"),
  MALAMA_WARM_LINEN("Mālama Linen", "MLM"),
  TACTICAL_DARK("Tactical Dark", "TDK"),
  DAYLIGHT_AVIATION("Daylight Aviation", "DAY"),
  NIGHT_VISION("Night Vision", "NVG"),
  HIGH_CONTRAST("High Contrast", "HC"),
  COLOR_BLIND("Color Blind Safe", "CVD"),
  SUNLIGHT_READABILITY("Sunlight Readability", "SUN"),
}

data class MapVisualPalette(
  val canvasBackground: Color,
  val gridLine: Color,
  val terrainLine: Color,
  val waterFill: Color,
  val routeStroke: Color,
  val adsbMarker: Color,
  val hudSurface: Color,
  val hudInk: Color,
  val legendAccent: Color,
)

fun paletteForMode(mode: MapVisualThemeMode): MapVisualPalette {
  return when (mode) {
    MapVisualThemeMode.SPACE_FORCE_ORBITAL -> MapVisualPalette(
      canvasBackground = Color(0xFF03060D),
      gridLine = Color(0xFF172C52),
      terrainLine = Color(0xFF285296),
      waterFill = Color(0xFF050E20),
      routeStroke = Color(0xFF38F2FF),
      adsbMarker = Color(0xFF3B82F6),
      hudSurface = Color(0xE6050B17),
      hudInk = Color(0xFFEBF3FF),
      legendAccent = Color(0xFF38F2FF),
    )
    MapVisualThemeMode.MALAMA_WARM_LINEN -> MapVisualPalette(
      canvasBackground = Color(0xFFFAF6EE),
      gridLine = Color(0xFFD6CCB5),
      terrainLine = Color(0xFF4F7D65),
      waterFill = Color(0xFFD3E6EE),
      routeStroke = Color(0xFF1F5173),
      adsbMarker = Color(0xFFBD7F38),
      hudSurface = Color(0xEDFAF6EE),
      hudInk = Color(0xFF1C1B18),
      legendAccent = Color(0xFF3E7861),
    )
    MapVisualThemeMode.TACTICAL_DARK -> MapVisualPalette(
      canvasBackground = Color(0xFF071019),
      gridLine = Color(0xFF1D334A),
      terrainLine = Color(0xFF284B63),
      waterFill = Color(0xFF0A1D2E),
      routeStroke = Color(0xFF66FCF1),
      adsbMarker = Color(0xFF00B4FF),
      hudSurface = Color(0xCC0D1826),
      hudInk = Color(0xFFF1F5F9),
      legendAccent = Color(0xFF45A29E),
    )
    MapVisualThemeMode.DAYLIGHT_AVIATION -> MapVisualPalette(
      canvasBackground = Color(0xFFF3EFE6),
      gridLine = Color(0xFFB5B0A1),
      terrainLine = Color(0xFF8C7A5B),
      waterFill = Color(0xFFD0E5F5),
      routeStroke = Color(0xFF9E1F63),
      adsbMarker = Color(0xFF0057B8),
      hudSurface = Color(0xE6FFFFFF),
      hudInk = Color(0xFF111822),
      legendAccent = Color(0xFF0057B8),
    )
    MapVisualThemeMode.NIGHT_VISION -> MapVisualPalette(
      canvasBackground = Color(0xFF020B03),
      gridLine = Color(0xFF144219),
      terrainLine = Color(0xFF1E6626),
      waterFill = Color(0xFF041406),
      routeStroke = Color(0xFF39FF14),
      adsbMarker = Color(0xFF8BFF73),
      hudSurface = Color(0xCC061A09),
      hudInk = Color(0xFF9BFF88),
      legendAccent = Color(0xFF39FF14),
    )
    MapVisualThemeMode.HIGH_CONTRAST -> MapVisualPalette(
      canvasBackground = Color(0xFF000000),
      gridLine = Color(0xFF5A5A5A),
      terrainLine = Color(0xFFFFFFFF),
      waterFill = Color(0xFF001429),
      routeStroke = Color(0xFFFFFF00),
      adsbMarker = Color(0xFF00FFFF),
      hudSurface = Color(0xF0000000),
      hudInk = Color(0xFFFFFFFF),
      legendAccent = Color(0xFFFFFF00),
    )
    MapVisualThemeMode.COLOR_BLIND -> MapVisualPalette(
      // Okabe-Ito color-vision-deficiency safe high-separation hues
      canvasBackground = Color(0xFF0D1420),
      gridLine = Color(0xFF2B3E59),
      terrainLine = Color(0xFF4B678A),
      waterFill = Color(0xFF091D34),
      routeStroke = Color(0xFFE69F00),
      adsbMarker = Color(0xFF56B4E9),
      hudSurface = Color(0xDC0F1926),
      hudInk = Color(0xFFF8FAFC),
      legendAccent = Color(0xFFF0E442),
    )
    MapVisualThemeMode.SUNLIGHT_READABILITY -> MapVisualPalette(
      canvasBackground = Color(0xFFFFFFFF),
      gridLine = Color(0xFF6B7280),
      terrainLine = Color(0xFF1F2937),
      waterFill = Color(0xFFBFDBFE),
      routeStroke = Color(0xFFB91C1C),
      adsbMarker = Color(0xFF1D4ED8),
      hudSurface = Color(0xF2FFFFFF),
      hudInk = Color(0xFF000000),
      legendAccent = Color(0xFF1D4ED8),
    )
  }
}

enum class MapSplitMode(val label: String, val panelCount: Int) {
  SINGLE("1-Pane", 1),
  SAT_AIRSPACE("2-Pane: Sat + Airspace", 2),
  WEATHER_ROUTES("2-Pane: Radar + Routes", 2),
  QUAD_TACTICAL("4-Pane Quad Tactical", 4),
}

enum class AirspaceAltitudeBand(
  val label: String,
  val minFeet: Int,
  val maxFeet: Int,
) {
  ALL("All Altitudes", 0, 60000),
  LOW_UAS("GND – 400 ft (Part 107)", 0, 400),
  SURFACE_TO_2500("400 – 2,500 ft (Class D/Low)", 400, 2500),
  TERMINAL_2500_10K("2,500 – 10,000 ft (Terminal)", 2500, 10000),
  HIGH_10K_FL180("10,000 – FL180 (Enroute)", 10000, 18000),
  FL180_PLUS("FL180+ (Class A High)", 18000, 60000);

  fun intersects(floorFt: Int, ceilingFt: Int): Boolean {
    if (this == ALL) return true
    return ceilingFt >= minFeet && floorFt <= maxFeet
  }
}

enum class TemporalFilterWindow(val label: String, val offsetHours: Int) {
  CURRENT("Current", 0),
  PLUS_1H("+1h", 1),
  PLUS_6H("+6h", 6),
  PLUS_24H("+24h", 24),
  CUSTOM("Custom", 12),
}

enum class BaseMapLayerType(val label: String, val shortLabel: String) {
  SATELLITE_IMAGERY("Satellite Imagery (GIBS)", "Satellite"),
  OPEN_STREET_MAP("OpenStreetMap", "OSM"),
  AERONAUTICAL_CHART("Aeronautical Sectional", "Aero"),
  TERRAIN_DEM("Terrain Relief (DEM)", "Terrain"),
  MARINE_NAV_CHART("Marine Nav Chart", "Marine"),
}

enum class LodResolutionTier(val label: String, val gridStepDeg: Double, val pixelExtent: Int) {
  LOW("Low Res (Z1–8)", 0.25, 512),
  MEDIUM("Med Res (Z9–15)", 0.08, 768),
  MAXIMUM("Max Res (Z16+)", 0.02, 1024);

  companion object {
    fun forZoom(zoom: Float): LodResolutionTier = when {
      zoom <= 8.5f -> LOW
      zoom < 16.0f -> MEDIUM
      else -> MAXIMUM
    }
  }
}

enum class LayerCategory(val label: String) {
  DYNAMIC("Dynamic Overlays"),
  MISSION("Mission Layers"),
  TERRAIN("3D Terrain & Obstacles"),
}

enum class GeospatialLayerType(val label: String, val category: LayerCategory = LayerCategory.DYNAMIC) {
  SATELLITE_GIBS("Satellite Imagery Feed", LayerCategory.DYNAMIC),
  TOPO_TERRAIN("Terrain Contours & Grid", LayerCategory.TERRAIN),
  TERRAIN_3D_HEATMAP("3D DEM Heatmap & Obstacles", LayerCategory.TERRAIN),
  AIRSPACE_ZONES("Airspace, NOTAMs & TFRs", LayerCategory.DYNAMIC),
  DOPPLER_RADAR("Weather Doppler Radar", LayerCategory.DYNAMIC),
  LIGHTNING_CELLS("Lightning Cells", LayerCategory.DYNAMIC),
  ADSB_TRAFFIC("ADS-B Live Traffic", LayerCategory.DYNAMIC),
  FLIGHT_ROUTES("Flight Paths & Routes", LayerCategory.DYNAMIC),
  GEOFENCES("Geofence Perimeters", LayerCategory.DYNAMIC),
  WEBCAM_MARKERS("Live Cam Nodes", LayerCategory.DYNAMIC),
  MISSION_SAR("Search & Rescue Sectors", LayerCategory.MISSION),
  MISSION_EMERGENCY("Emergency Response Zones", LayerCategory.MISSION),
  MISSION_UTILITIES("Utility Infrastructure", LayerCategory.MISSION),
  MISSION_DRONE_CORRIDORS("UAS Drone Corridors", LayerCategory.MISSION),
  MISSION_HAZARDS("Volcanic & Field Hazards", LayerCategory.MISSION),
}

data class ViewportFrustumBounds(
  val minLat: Double,
  val maxLat: Double,
  val minLon: Double,
  val maxLon: Double,
) {
  fun contains(lat: Double, lon: Double, padDeg: Double = 0.05): Boolean =
    lat in (minLat - padDeg)..(maxLat + padDeg) && lon in (minLon - padDeg)..(maxLon + padDeg)
}

data class TerrainObstacleMarker(
  val id: String,
  val label: String,
  val latitude: Double,
  val longitude: Double,
  val elevationFeetMsl: Int,
  val heightFeetAgl: Int,
  val type: String,
)

data class GeofenceZone(
  val id: String,
  val name: String,
  val centerLat: Double,
  val centerLon: Double,
  val radiusKm: Double,
  val severity: String,
  val advisory: String,
)

data class MissionFeatureNode(
  val id: String,
  val layer: GeospatialLayerType,
  val label: String,
  val latitude: Double,
  val longitude: Double,
  val detail: String,
)

data class LightningCell(
  val id: String,
  val latitude: Double,
  val longitude: Double,
  val intensityKiloAmps: Int,
)

data class OperationalMapSnapshot(
  val zoom: Float,
  val rotation: Float,
  val baseLayer: String,
  val activeLayers: List<String>,
  val selectedRoute: String,
  val cameraPosition: String,
  val trackedAssets: List<String>,
  val savedAtEpochMs: Long,
)

data class AirspaceClassification(
  val code: String,
  val name: String,
  val ceilingFeet: Int,
  val floorFeet: Int,
  val color: Color,
  val operationalNote: String,
)

data class AirspaceZoneGeometry(
  val id: String,
  val name: String,
  val classificationCode: String,
  val centerLat: Double,
  val centerLon: Double,
  val radiusNm: Double,
  val floorFeet: Int,
  val ceilingFeet: Int,
  val advisory: String,
)

data class TfrAdvisory(
  val notamId: String,
  val title: String,
  val centerLat: Double,
  val centerLon: Double,
  val radiusNm: Double,
  val floorFeet: Int,
  val ceilingFeet: Int,
  val effectiveHoursOffset: Int = 0,
  val detail: String = "",
)

data class PtaNoticeInfo(
  val areaId: String,
  val statusText: String,
  val ceilingFeet: Int,
  val activeWindows: List<String>,
)

data class AdsbTrack(
  val icao24: String,
  val callsign: String,
  val latitude: Double,
  val longitude: Double,
  val altitudeFeet: Int,
  val velocityKnots: Double,
  val headingDeg: Double,
  val verticalRateFpm: Int = 0,
  val registration: String = "",
  val sourceProvider: String = "OpenSky Network",
  val trailPoints: List<Pair<Double, Double>> = emptyList(),
)

data class UserWaypoint(
  val id: String,
  val label: String,
  val latitude: Double,
  val longitude: Double,
)

data class RouteLeg(
  val fromLabel: String,
  val toLabel: String,
  val distanceNm: Double,
  val bearingDeg: Double,
  val estimatedMinutes: Double,
)

data class HiloCamSpec(
  val name: String,
  val pageUrl: String,
  val latitude: Double,
  val longitude: Double,
  val streetAddress: String,
  val refreshHint: String,
  val bandwidthWarning: String,
)

object HiloDowntownCamReference {
  val HILO_BAY_CAM = HiloCamSpec(
    name = "Hilo Downtown Cam",
    pageUrl = "https://tsunami.org/hilobaycam/",
    latitude = 19.726,
    longitude = -155.0866,
    streetAddress = "Kalakaua Park / 154 Waianuenue Ave, Hilo, HI",
    refreshHint = "Browser stream portal (~3-second refresh cadence via official portal)",
    bandwidthWarning = "Live stream view opens in browser/portal; check metered bandwidth before leaving continuous preview open.",
  )
}

object HawaiiAirspaceClassificationsCatalog {
  val classifications = listOf(
    AirspaceClassification("A", "Class A (FL180–FL600)", 60000, 18000, AirspaceClassA, "IFR only above 18,000 ft MSL"),
    AirspaceClassification("B", "Class B (HNL Surface–10,000 ft)", 10000, 0, AirspaceClassB, "Honolulu Terminal Area ATC clearance required"),
    AirspaceClassification("C", "Class C (OGG Surface–4,000 ft)", 4000, 0, AirspaceClassC, "Kahului two-way radio + Mode C transponder"),
    AirspaceClassification("D", "Class D (ITO / KOA Surface–2,500 ft)", 2500, 0, AirspaceClassD, "Hilo & Kona towers; LAANC required for UAS"),
    AirspaceClassification("E", "Class E (700/1,200 ft AGL–18,000 ft)", 18000, 700, AirspaceClassE, "Controlled transition corridors"),
    AirspaceClassification("R", "Restricted / PTA (R-3101 / R-3103)", 30000, 0, AirspaceRestricted, "Pohakuloa Training Area & Saddle danger zones"),
    AirspaceClassification("TFR", "Volcano / Wildfire / VIP TFR", 14000, 0, AirspaceTfr, "FAA 91.137/91.138 temporary flight restrictions"),
  )

  fun colorForCode(code: String): Color =
    classifications.firstOrNull { it.code.equals(code, ignoreCase = true) }?.color ?: AirspaceClassE
}

object HawaiiAirspaceReference {
  val staticZones = listOf(
    AirspaceZoneGeometry(
      id = "ITO-CLASS-D",
      name = "PHTO Hilo Intl Class D",
      classificationCode = "D",
      centerLat = 19.7202,
      centerLon = -155.0485,
      radiusNm = 4.4,
      floorFeet = 0,
      ceilingFeet = 2500,
      advisory = "Hilo Tower Class D surface to 2,500 ft MSL — 12 NM north of Orchidland.",
    ),
    AirspaceZoneGeometry(
      id = "R-3103-PTA",
      name = "R-3103 Pohakuloa Restricted",
      classificationCode = "R",
      centerLat = 19.7544,
      centerLon = -155.5332,
      radiusNm = 7.5,
      floorFeet = 0,
      ceilingFeet = 30000,
      advisory = "Active artillery/live-fire hazard area per USAG Pohakuloa daily notices.",
    ),
    AirspaceZoneGeometry(
      id = "KOA-CLASS-D",
      name = "PHKO Ellison Onizuka Kona Class D",
      classificationCode = "D",
      centerLat = 19.7388,
      centerLon = -156.0456,
      radiusNm = 4.3,
      floorFeet = 0,
      ceilingFeet = 2500,
      advisory = "Kona Tower Class D surface to 2,500 ft MSL.",
    ),
    AirspaceZoneGeometry(
      id = "HVNP-VOLCANO-ADVISORY",
      name = "Kīlauea Summit Overflight Advisory",
      classificationCode = "E",
      centerLat = 19.4069,
      centerLon = -155.2834,
      radiusNm = 3.5,
      floorFeet = 0,
      ceilingFeet = 10000,
      advisory = "Hawaiʻi Volcanoes National Park 2,000 ft AGL minimum advisory & UAS prohibition.",
    ),
    AirspaceZoneGeometry(
      id = "ORCHIDLAND-UAS-CORRIDOR",
      name = "Orchidland Part 107 Survey Grid",
      classificationCode = "E",
      centerLat = 19.5519,
      centerLon = -155.0131,
      radiusNm = 2.2,
      floorFeet = 0,
      ceilingFeet = 400,
      advisory = "Class G surface to 700 ft AGL; Part 107 <400 ft AGL & State v. Quiday compliant.",
    ),
  )
}

object GeoOsReferenceCatalog {
  val obstacles = listOf(
    TerrainObstacleMarker("OBS-MAUNAKEA", "Mauna Kea Summit Ridge", 19.8207, -155.4681, 13796, 13796, "Peak"),
    TerrainObstacleMarker("OBS-MAUNALOA", "Mauna Loa Caldera Rim", 19.4721, -155.5922, 13679, 13679, "Peak"),
    TerrainObstacleMarker("OBS-KULANI", "Kulani Communications Tower", 19.5535, -155.3025, 5590, 295, "Tower"),
    TerrainObstacleMarker("OBS-HILO-ANT", "Hilo Bay Broadcast Mast", 19.7180, -155.0680, 380, 310, "Mast"),
    TerrainObstacleMarker("OBS-PAHOA-SUB", "Pāhoa HV Transmission Span", 19.4975, -154.9460, 740, 145, "Utility"),
  )

  val geofences = listOf(
    GeofenceZone(
      id = "GF-PTA-LIVE",
      name = "R-3103 PTA Live-Fire Perimeter",
      centerLat = 19.7544,
      centerLon = -155.5332,
      radiusKm = 13.8,
      severity = "CRITICAL",
      advisory = "Active military restricted airspace; maintain exterior clearance.",
    ),
    GeofenceZone(
      id = "GF-KILAUEA-CALD",
      name = "Kīlauea Caldera Hazard Geofence",
      centerLat = 19.4069,
      centerLon = -155.2834,
      radiusKm = 6.5,
      severity = "WARNING",
      advisory = "Volcanic gas & UAS no-fly boundary inside HVNP.",
    ),
    GeofenceZone(
      id = "GF-ITO-SURF",
      name = "PHTO Hilo Airport Surface Area",
      centerLat = 19.7202,
      centerLon = -155.0485,
      radiusKm = 8.1,
      severity = "CAUTION",
      advisory = "Class D surface area; ATC / LAANC authorization required.",
    ),
  )

  val missionFeatures = listOf(
    MissionFeatureNode("SAR-PUNA-1", GeospatialLayerType.MISSION_SAR, "SAR Staging Alpha (Keaʻau)", 19.6219, -155.0408, "HFD/Civil Defense ground staging"),
    MissionFeatureNode("SAR-SADDLE", GeospatialLayerType.MISSION_SAR, "SAR Helispot Saddle", 19.6870, -155.4620, "High-altitude LZ 6,600 ft MSL"),
    MissionFeatureNode("EMERG-HILO-MED", GeospatialLayerType.MISSION_EMERGENCY, "Hilo Medical Center ER", 19.7189, -155.1112, "Regional trauma & helipad"),
    MissionFeatureNode("EMERG-PAHOA-FS", GeospatialLayerType.MISSION_EMERGENCY, "Pāhoa Fire & EOC Hub", 19.4956, -154.9472, "Lower Puna response station"),
    MissionFeatureNode("UTIL-PGV", GeospatialLayerType.MISSION_UTILITIES, "Puna Geothermal Substation", 19.4787, -154.8886, "Grid generation & feeder node"),
    MissionFeatureNode("UTIL-HELCO-KEAAU", GeospatialLayerType.MISSION_UTILITIES, "HELCO Keaʻau Tie-Line", 19.6150, -155.0340, "69 kV transmission hub"),
    MissionFeatureNode("UAS-ORCHID", GeospatialLayerType.MISSION_DRONE_CORRIDORS, "Orchidland Part 107 Corridor", 19.5519, -155.0131, "Survey corridor <400 ft AGL"),
    MissionFeatureNode("UAS-HILO-PORT", GeospatialLayerType.MISSION_DRONE_CORRIDORS, "Hilo Breakwater Maritime UAS", 19.7390, -155.0690, "Pier 1 coastal inspection"),
    MissionFeatureNode("HAZ-LERZ", GeospatialLayerType.MISSION_HAZARDS, "Lower East Rift Zone Thermal", 19.4610, -154.9060, "Active geological rift corridor"),
    MissionFeatureNode("HAZ-HWY130", GeospatialLayerType.MISSION_HAZARDS, "Hwy 130 Chokepoint Watch", 19.5910, -155.0250, "Primary Puna egress artery"),
  )

  val lightningCells = listOf(
    LightningCell("LTG-1", 19.635, -155.210, 42),
    LightningCell("LTG-2", 19.485, -155.145, 68),
    LightningCell("LTG-3", 19.690, -155.340, 31),
  )

  fun osmTileUrl(lat: Double, lon: Double, zoom: Int): String {
    val z = zoom.coerceIn(4, 16)
    val n = 1 shl z
    val x = (((lon + 180.0) / 360.0) * n).toInt().coerceIn(0, n - 1)
    val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    val y = ((1.0 - kotlin.math.ln(kotlin.math.tan(latRad) + 1.0 / kotlin.math.cos(latRad)) / kotlin.math.PI) / 2.0 * n)
      .toInt()
      .coerceIn(0, n - 1)
    return "https://tile.openstreetmap.org/$z/$x/$y.png"
  }

  fun openSeaMapOverlayUrl(lat: Double, lon: Double, zoom: Int): String {
    val z = zoom.coerceIn(4, 15)
    val n = 1 shl z
    val x = (((lon + 180.0) / 360.0) * n).toInt().coerceIn(0, n - 1)
    val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    val y = ((1.0 - kotlin.math.ln(kotlin.math.tan(latRad) + 1.0 / kotlin.math.cos(latRad)) / kotlin.math.PI) / 2.0 * n)
      .toInt()
      .coerceIn(0, n - 1)
    return "https://tiles.openseamap.org/seamark/$z/$x/$y.png"
  }

  fun estimateTerrainElevationFeet(lat: Double, lon: Double): Int {
    val dMk = kotlin.math.hypot((lat - 19.8207) * 60.0, (lon + 155.4681) * 56.0)
    val dMl = kotlin.math.hypot((lat - 19.4721) * 60.0, (lon + 155.5922) * 56.0)
    val dKil = kotlin.math.hypot((lat - 19.4069) * 60.0, (lon + 155.2834) * 56.0)
    val mk = 13796.0 * kotlin.math.exp(-(dMk * dMk) / 140.0)
    val ml = 13679.0 * kotlin.math.exp(-(dMl * dMl) / 210.0)
    val kil = 4090.0 * kotlin.math.exp(-(dKil * dKil) / 95.0)
    return (mk + ml * 0.72 + kil * 0.55).toInt().coerceIn(0, 13800)
  }
}

/**
 * Shared projection & hit-testing math guaranteeing that NOAA Doppler WMS overlays,
 * NASA GIBS satellite snapshots, and vector Canvas features share one coordinate frame.
 */
object MapViewportMath {
  fun pxPerDegree(zoomLevel: Float, minDimensionPx: Float): Double {
    val safeMin = minDimensionPx.coerceAtLeast(1f).toDouble()
    return safeMin * 0.25 * Math.pow(2.0, (zoomLevel - 9.5f).toDouble())
  }

  fun computeViewportBounds(
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    widthPx: Float,
    heightPx: Float,
  ): ViewportFrustumBounds {
    val safeW = widthPx.coerceAtLeast(1f).toDouble()
    val safeH = heightPx.coerceAtLeast(1f).toDouble()
    val pxPerDeg = pxPerDegree(zoomLevel, minOf(widthPx, heightPx))
    val cosLat = kotlin.math.cos(Math.toRadians(centerLat)).coerceAtLeast(0.25)
    val halfLatDeg = ((safeH / 2.0) / pxPerDeg).coerceIn(0.015, 6.0)
    val halfLonDeg = ((safeW / 2.0) / (pxPerDeg * cosLat)).coerceIn(0.015, 8.0)
    return ViewportFrustumBounds(
      minLat = (centerLat - halfLatDeg).coerceIn(-85.0, 85.0),
      maxLat = (centerLat + halfLatDeg).coerceIn(-85.0, 85.0),
      minLon = (centerLon - halfLonDeg).coerceIn(-179.9, 179.9),
      maxLon = (centerLon + halfLonDeg).coerceIn(-179.9, 179.9),
    )
  }

  fun projectToScreen(
    lat: Double,
    lon: Double,
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    rotationDeg: Float,
    widthPx: Float,
    heightPx: Float,
  ): Pair<Float, Float> {
    val pxPerDeg = pxPerDegree(zoomLevel, minOf(widthPx, heightPx))
    val cosLat = kotlin.math.cos(Math.toRadians(centerLat))
    val dx = ((lon - centerLon) * cosLat * pxPerDeg).toFloat()
    val dy = -((lat - centerLat) * pxPerDeg).toFloat()
    val rad = Math.toRadians(rotationDeg.toDouble())
    val cosR = kotlin.math.cos(rad).toFloat()
    val sinR = kotlin.math.sin(rad).toFloat()
    val rx = dx * cosR - dy * sinR
    val ry = dx * sinR + dy * cosR
    return (widthPx / 2f + rx) to (heightPx / 2f + ry)
  }

  fun findNearestTrack(
    tapX: Float,
    tapY: Float,
    tracks: List<AdsbTrack>,
    altitudeBand: AirspaceAltitudeBand,
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    rotationDeg: Float,
    widthPx: Float,
    heightPx: Float,
    maxRadiusPx: Float,
  ): AdsbTrack? {
    var bestTrack: AdsbTrack? = null
    var bestDist = maxRadiusPx
    for (track in tracks) {
      if (!altitudeBand.intersects(track.altitudeFeet, track.altitudeFeet)) continue
      val (sx, sy) = projectToScreen(
        lat = track.latitude,
        lon = track.longitude,
        centerLat = centerLat,
        centerLon = centerLon,
        zoomLevel = zoomLevel,
        rotationDeg = rotationDeg,
        widthPx = widthPx,
        heightPx = heightPx,
      )
      val dist = kotlin.math.hypot((tapX - sx).toDouble(), (tapY - sy).toDouble()).toFloat()
      if (dist <= bestDist) {
        bestDist = dist
        bestTrack = track
      }
    }
    return bestTrack
  }

  /**
   * Converts a screen-space drag delta (panX, panY) into the exact updated map center (lat, lon),
   * accounting for current map rotation, zoom scale, and latitude cosine projection so panning
   * tracks the user's finger 1:1 at any compass heading.
   */
  fun applyScreenPan(
    centerLat: Double,
    centerLon: Double,
    panX: Float,
    panY: Float,
    zoomLevel: Float,
    rotationDeg: Float,
    widthPx: Float,
    heightPx: Float,
  ): Pair<Double, Double> {
    val pxPerDeg = pxPerDegree(zoomLevel, minOf(widthPx, heightPx)).coerceAtLeast(1.0)
    val cosLat = kotlin.math.cos(Math.toRadians(centerLat)).coerceAtLeast(0.25)
    val rad = Math.toRadians(rotationDeg.toDouble())
    val cosR = kotlin.math.cos(rad)
    val sinR = kotlin.math.sin(rad)
    val unrotDx = panX * cosR + panY * sinR
    val unrotDy = -panX * sinR + panY * cosR
    val nextLat = centerLat + (unrotDy / pxPerDeg)
    val nextLon = centerLon - (unrotDx / (pxPerDeg * cosLat))
    return nextLat to nextLon
  }

  /**
   * Computes WMS GetMap pixel dimensions preserving the viewport aspect ratio (clamped to 256..maxDim)
   * so NOAA Doppler radar pixels align cleanly with the canvas without stretching.
   */
  fun aspectMatchedWmsDimensions(
    widthPx: Float,
    heightPx: Float,
    maxDim: Int = 768,
  ): Pair<Int, Int> {
    val safeW = widthPx.coerceAtLeast(1f)
    val safeH = heightPx.coerceAtLeast(1f)
    return if (safeW >= safeH) {
      val h = ((safeH / safeW) * maxDim).toInt().coerceIn(256, maxDim)
      maxDim to h
    } else {
      val w = ((safeW / safeH) * maxDim).toInt().coerceIn(256, maxDim)
      w to maxDim
    }
  }
}

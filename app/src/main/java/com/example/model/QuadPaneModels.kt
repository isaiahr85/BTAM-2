package com.example.model

import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.SatelliteImageryLayer

/**
 * Independent camera, base map, and tactical overlay state for a single quadrant
 * inside the 4-pane Quad Command View.
 */
data class QuadPaneCameraAndLayerState(
  val pane: OperationalQuadPane,
  val centerLat: Double,
  val centerLon: Double,
  val zoomLevel: Float,
  val rotationDeg: Float = 0f,
  val baseLayer: BaseMapLayerType,
  val activeLayers: Set<GeospatialLayerType>,
  val selectedSatelliteLayer: SatelliteImageryLayer = SatelliteImageryLayer.NOAA_GOES_WEST_VIS,
  val selectedGoesBand: NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR,
  val useMerged24hSatellite: Boolean = false,
  val selectedDopplerProduct: DopplerRadarProduct = DopplerRadarProduct.REFLECTIVITY,
  val nexradEnabledSites: Set<HawaiiNexradSite> = HawaiiNexradSite.allOrdered.toSet(),
  val nexradProductCode: NexradProductCode = NexradProductCode.N0B,
  val trafficEnabled: Boolean = false,
  val showEmergencyNodes: Boolean = false,
  val showAirports: Boolean = false,
  val showNwsAlerts: Boolean = false,
  val showGoAkamaiCameras: Boolean = false,
) {
  /** Total active overlay badge count shown on the quadrant's corner Layers button. */
  val activeOverlayCount: Int
    get() = activeLayers.size +
      (if (trafficEnabled) 1 else 0) +
      (if (showEmergencyNodes) 1 else 0) +
      (if (showAirports) 1 else 0) +
      (if (showNwsAlerts) 1 else 0) +
      (if (showGoAkamaiCameras) 1 else 0)
}

fun OperationalQuadPane.tagSuffix(): String = when (this) {
  OperationalQuadPane.TRANSPORTATION_UL -> "transportation"
  OperationalQuadPane.AVIATION_UR -> "aviation"
  OperationalQuadPane.SATELLITE_LL -> "satellite"
  OperationalQuadPane.WEATHER_LR -> "weather"
}

/**
 * Domain-tailored default presets for each of the four Quad Command View panes.
 */
object QuadPanePresets {
  const val MIN_ZOOM = 6.5f
  const val MAX_ZOOM = 17.5f
  const val DEFAULT_ZOOM_STEP = 0.75f

  fun defaultFor(pane: OperationalQuadPane): QuadPaneCameraAndLayerState = when (pane) {
    OperationalQuadPane.TRANSPORTATION_UL -> QuadPaneCameraAndLayerState(
      pane = pane,
      centerLat = 19.6219,
      centerLon = -155.0408,
      zoomLevel = 11.2f,
      rotationDeg = 0f,
      baseLayer = BaseMapLayerType.OPEN_STREET_MAP,
      activeLayers = setOf(
        GeospatialLayerType.TOPO_TERRAIN,
        GeospatialLayerType.WEBCAM_MARKERS,
        GeospatialLayerType.MISSION_EMERGENCY,
        GeospatialLayerType.MISSION_HAZARDS,
      ),
      selectedSatelliteLayer = SatelliteImageryLayer.VIIRS_SNPP,
      trafficEnabled = true,
      showEmergencyNodes = true,
      showGoAkamaiCameras = true,
    )
    OperationalQuadPane.AVIATION_UR -> QuadPaneCameraAndLayerState(
      pane = pane,
      centerLat = 19.6400,
      centerLon = -155.4800,
      zoomLevel = 9.4f,
      rotationDeg = 0f,
      baseLayer = BaseMapLayerType.AERONAUTICAL_CHART,
      activeLayers = setOf(
        GeospatialLayerType.TOPO_TERRAIN,
        GeospatialLayerType.AIRSPACE_ZONES,
        GeospatialLayerType.ADSB_TRAFFIC,
        GeospatialLayerType.FLIGHT_ROUTES,
        GeospatialLayerType.GEOFENCES,
      ),
      showAirports = true,
    )
    OperationalQuadPane.SATELLITE_LL -> QuadPaneCameraAndLayerState(
      pane = pane,
      centerLat = 19.6000,
      centerLon = -155.4800,
      zoomLevel = 8.4f,
      rotationDeg = 0f,
      baseLayer = BaseMapLayerType.SATELLITE_IMAGERY,
      activeLayers = setOf(
        GeospatialLayerType.SATELLITE_GIBS,
        GeospatialLayerType.TOPO_TERRAIN,
        GeospatialLayerType.MISSION_HAZARDS,
      ),
      selectedSatelliteLayer = SatelliteImageryLayer.NOAA_GOES_WEST_VIS,
      selectedGoesBand = NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.GEOCOLOR,
      useMerged24hSatellite = false,
    )
    OperationalQuadPane.WEATHER_LR -> QuadPaneCameraAndLayerState(
      pane = pane,
      centerLat = 19.8500,
      centerLon = -155.8500,
      zoomLevel = 8.2f,
      rotationDeg = 0f,
      baseLayer = BaseMapLayerType.TERRAIN_DEM,
      activeLayers = setOf(
        GeospatialLayerType.TOPO_TERRAIN,
        GeospatialLayerType.DOPPLER_RADAR,
        GeospatialLayerType.LIGHTNING_CELLS,
        GeospatialLayerType.MISSION_EMERGENCY,
      ),
      selectedDopplerProduct = DopplerRadarProduct.REFLECTIVITY,
      nexradEnabledSites = HawaiiNexradSite.allOrdered.toSet(),
      nexradProductCode = NexradProductCode.N0B,
      showEmergencyNodes = true,
      showNwsAlerts = true,
    )
  }

  fun defaultMap(): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> =
    OperationalQuadPane.entries.associateWith { defaultFor(it) }
}

/**
 * Pure deterministic reducer for per-quadrant camera movement, Sync Lock propagation,
 * isolated layer customization, and preset resets.
 */
object QuadPaneStateReducer {
  fun stateFor(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
  ): QuadPaneCameraAndLayerState = states[pane] ?: QuadPanePresets.defaultFor(pane)

  fun updateViewport(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
    lat: Double,
    lon: Double,
    zoom: Float,
    rotation: Float,
    syncLocked: Boolean,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> {
    val clampedLat = lat.coerceIn(-85.0, 85.0)
    val clampedLon = lon.coerceIn(-179.9, 179.9)
    val clampedZoom = zoom.coerceIn(QuadPanePresets.MIN_ZOOM, QuadPanePresets.MAX_ZOOM)
    val normRot = ((rotation % 360f) + 360f) % 360f

    return if (syncLocked) {
      OperationalQuadPane.entries.associateWith { target ->
        stateFor(states, target).copy(
          centerLat = clampedLat,
          centerLon = clampedLon,
          zoomLevel = clampedZoom,
          rotationDeg = normRot,
        )
      }
    } else {
      val next = states.toMutableMap()
      next[pane] = stateFor(states, pane).copy(
        centerLat = clampedLat,
        centerLon = clampedLon,
        zoomLevel = clampedZoom,
        rotationDeg = normRot,
      )
      next
    }
  }

  fun zoomPane(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
    deltaZoom: Float,
    syncLocked: Boolean,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> {
    val current = stateFor(states, pane)
    return updateViewport(
      states = states,
      pane = pane,
      lat = current.centerLat,
      lon = current.centerLon,
      zoom = current.zoomLevel + deltaZoom,
      rotation = current.rotationDeg,
      syncLocked = syncLocked,
    )
  }

  fun syncAllCamerasToPane(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    sourcePane: OperationalQuadPane,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> {
    val source = stateFor(states, sourcePane)
    return updateViewport(
      states = states,
      pane = sourcePane,
      lat = source.centerLat,
      lon = source.centerLon,
      zoom = source.zoomLevel,
      rotation = source.rotationDeg,
      syncLocked = true,
    )
  }

  fun resetPane(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> {
    val next = states.toMutableMap()
    next[pane] = QuadPanePresets.defaultFor(pane)
    return next
  }

  fun resetAllPanes(): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> =
    QuadPanePresets.defaultMap()

  fun updatePane(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
    transform: (QuadPaneCameraAndLayerState) -> QuadPaneCameraAndLayerState,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> {
    val next = states.toMutableMap()
    next[pane] = transform(stateFor(states, pane))
    return next
  }

  fun toggleLayer(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
    layer: GeospatialLayerType,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> = updatePane(states, pane) { cur ->
    val nextLayers = if (layer in cur.activeLayers) cur.activeLayers - layer else cur.activeLayers + layer
    cur.copy(activeLayers = nextLayers)
  }

  fun toggleNexradSite(
    states: Map<OperationalQuadPane, QuadPaneCameraAndLayerState>,
    pane: OperationalQuadPane,
    site: HawaiiNexradSite,
  ): Map<OperationalQuadPane, QuadPaneCameraAndLayerState> = updatePane(states, pane) { cur ->
    val nextSites = if (site in cur.nexradEnabledSites && cur.nexradEnabledSites.size > 1) {
      cur.nexradEnabledSites - site
    } else {
      cur.nexradEnabledSites + site
    }
    cur.copy(nexradEnabledSites = nextSites)
  }
}

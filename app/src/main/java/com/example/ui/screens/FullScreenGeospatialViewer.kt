package com.example.ui.screens

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import com.example.ai.GeoOsCopilotResponse
import com.example.data.OrchidlandDicmData
import com.example.model.AdsbTrack
import com.example.model.AirspaceAltitudeBand
import com.example.model.BaseMapLayerType
import com.example.model.BigIslandDistrict
import com.example.model.DopplerRadarProduct
import com.example.model.EmergencyOverlayCategory
import com.example.model.GeoOsReferenceCatalog
import com.example.model.GeospatialLayerType
import com.example.model.GoAkamaiOverlayCategory
import com.example.model.HawaiiAirspaceClassificationsCatalog
import com.example.model.HawaiiAirspaceReference
import com.example.model.HdotOverlayCategory
import com.example.model.HiloDowntownCamReference
import com.example.model.LayerAttribution
import com.example.model.LodResolutionTier
import com.example.model.MapSplitMode
import com.example.model.MapViewportMath
import com.example.model.MapVisualPalette
import com.example.model.MapVisualThemeMode
import com.example.model.OperationalDomain
import com.example.model.OperationalQuadPane
import com.example.model.TemporalFilterWindow
import com.example.model.TfrAdvisory
import com.example.model.TrafficLayerConfig
import com.example.model.UserWaypoint
import com.example.model.WeatherAutomationRuleId
import com.example.model.WeatherForecastLayer
import com.example.model.paletteForMode
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.NasaGibsUrlBuilder
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.SatelliteImageryLayer
import com.example.network.WeatherForecastUrlBuilder
import com.example.tools.GeofenceAlertState
import com.example.ui.ForensicUiState
import com.example.ui.components.MapFeedLoadStatus
import com.example.ui.components.ResilientMapAsyncImage
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertWarning
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.cos

@Composable
fun FullScreenGeospatialViewer(
  uiState: ForensicUiState,
  onExitFullScreen: () -> Unit,
  onInteraction: () -> Unit,
  onViewportChanged: (Double, Double, Float, Float) -> Unit,
  onResetCenter: () -> Unit,
  onSelectVisualMode: (MapVisualThemeMode) -> Unit,
  onSelectSplitMode: (MapSplitMode) -> Unit,
  onSelectAltitudeBand: (AirspaceAltitudeBand) -> Unit,
  onSelectTemporalWindow: (TemporalFilterWindow) -> Unit,
  onToggleLayer: (GeospatialLayerType) -> Unit,
  onToggleLegend: (Boolean) -> Unit,
  onAddWaypoint: (String, Double, Double) -> Unit,
  onToggleGpsTracking: () -> Unit,
  onSelectBaseLayer: (BaseMapLayerType) -> Unit = {},
  onSetArMode: (Boolean) -> Unit = {},
  onSetCopilotOpen: (Boolean) -> Unit = {},
  onSubmitCopilotPrompt: (String) -> Unit = {},
  onApplyCopilotRecommendations: (GeoOsCopilotResponse) -> Unit = {},
  onPrefetchTiles: () -> Unit = {},
  onSaveVault: () -> Unit = {},
  onRestoreVault: () -> Unit = {},
  onZoomIn: () -> Unit = {
    onViewportChanged(
      uiState.centerLat,
      uiState.centerLon,
      (uiState.zoomLevel + 0.75f).coerceIn(6.5f, 17.5f),
      uiState.rotationDeg,
    )
  },
  onZoomOut: () -> Unit = {
    onViewportChanged(
      uiState.centerLat,
      uiState.centerLon,
      (uiState.zoomLevel - 0.75f).coerceIn(6.5f, 17.5f),
      uiState.rotationDeg,
    )
  },
  onResetNorth: () -> Unit = {
    onViewportChanged(uiState.centerLat, uiState.centerLon, uiState.zoomLevel, 0f)
  },
  onToggleControlsCollapsed: () -> Unit = {},
  onSelectDopplerSite: (HawaiiDopplerUrlBuilder.RadarSite) -> Unit = {},
  onChangeDopplerOpacity: (Float) -> Unit = {},
  onRefreshDoppler: () -> Unit = {},
  onSelectSatelliteLayer: (SatelliteImageryLayer) -> Unit = {},
  onRefreshSatellite: () -> Unit = {},
  onToggleAdsbAutoRefresh: () -> Unit = {},
  onRefreshAdsb: () -> Unit = {},
  onSelectAdsbTrack: (String?) -> Unit = {},
  onCenterOnAdsbTrack: (AdsbTrack) -> Unit = { track ->
    onViewportChanged(track.latitude, track.longitude, uiState.zoomLevel.coerceAtLeast(11.5f), uiState.rotationDeg)
  },
  onSelectDistrict: (BigIslandDistrict) -> Unit = {},
  onActivateHawaiiOpsMode: () -> Unit = {},
  onToggleQuadCommand: () -> Unit = {},
  onExpandQuadPane: (OperationalQuadPane) -> Unit = {},
  onSelectCamera: (String?) -> Unit = {},
  onToggleRule: (WeatherAutomationRuleId) -> Unit = {},
  onTriggerRuleDrill: (WeatherAutomationRuleId) -> Unit = {},
  onToggleHdotCategory: (HdotOverlayCategory) -> Unit = {},
  onToggleGoAkamaiCategory: (GoAkamaiOverlayCategory) -> Unit = {},
  onToggleEmergencyCategory: (EmergencyOverlayCategory) -> Unit = {},
  onUpdateTrafficConfig: (TrafficLayerConfig) -> Unit = {},
  onSelectDopplerProduct: (DopplerRadarProduct) -> Unit = {},
  onSelectForecastLayer: (WeatherForecastLayer) -> Unit = {},
  onSelectGoesBand: (NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) -> Unit = {},
  onRefreshMultiAgency: () -> Unit = {},
  onClearWeatherBanner: () -> Unit = {},
  onOpenSecretManager: () -> Unit = {},
) {
  if (uiState.arModeEnabled) {
    ArNavigationOverlay(
      centerLat = uiState.deviceFix?.latitude ?: uiState.centerLat,
      centerLon = uiState.deviceFix?.longitude ?: uiState.centerLon,
      waypoints = uiState.waypoints,
      sensorSample = uiState.sensorSample,
      onExitAr = { onSetArMode(false) },
    )
    return
  }

  BackHandler { onExitFullScreen() }

  val context = LocalContext.current
  DisposableEffect(context) {
    val window = (context as? Activity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
    controller?.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller?.hide(WindowInsetsCompat.Type.systemBars())
    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  val palette = remember(uiState.visualMode) { paletteForMode(uiState.visualMode) }
  var showLayerDrawer by remember { mutableStateOf(false) }
  var showOpsDeck by remember { mutableStateOf(false) }
  var showCameraWall by remember { mutableStateOf(false) }
  var showAttributionDialog by remember { mutableStateOf(false) }
  var satelliteFeedStatus by remember { mutableStateOf<MapFeedLoadStatus>(MapFeedLoadStatus.Loading) }
  var dopplerFeedStatus by remember { mutableStateOf<MapFeedLoadStatus>(MapFeedLoadStatus.Loading) }
  val selectedTrack = remember(uiState.adsbTracks, uiState.selectedAdsbIcao24) {
    uiState.selectedAdsbIcao24?.let { id -> uiState.adsbTracks.firstOrNull { it.icao24 == id } }
  }
  val selectedCamera = remember(uiState.goAkamaiCameras, uiState.selectedCameraId) {
    uiState.selectedCameraId?.let { id -> uiState.goAkamaiCameras.firstOrNull { it.id == id } }
  }
  val showControls = uiState.isMapHudVisible && !uiState.isControlsCollapsed

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvasBackground)
      .testTag("fullscreen_geospatial_viewer"),
  ) {
    // 1 / 2 / 4-panel Multi-Layer Geospatial Rendering Stack
    when (uiState.splitMode) {
      MapSplitMode.SINGLE -> {
        GeospatialCanvasPane(
          paneTitle = "Hawaiʻi Multi-Agency Composite",
          uiState = uiState,
          palette = palette,
          showGibsUnderlay = GeospatialLayerType.SATELLITE_GIBS in uiState.activeLayers,
          showDopplerUnderlay = GeospatialLayerType.DOPPLER_RADAR in uiState.activeLayers,
          onInteraction = onInteraction,
          onViewportChanged = onViewportChanged,
          onZoomIn = onZoomIn,
          onSelectAdsbTrack = onSelectAdsbTrack,
          onSelectCamera = onSelectCamera,
          onSatelliteStatusChanged = { satelliteFeedStatus = it },
          onDopplerStatusChanged = { dopplerFeedStatus = it },
          modifier = Modifier.fillMaxSize(),
        )
      }
      MapSplitMode.SAT_AIRSPACE -> {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          GeospatialCanvasPane(
            paneTitle = "NASA GIBS Satellite",
            uiState = uiState,
            palette = palette,
            showGibsUnderlay = true,
            showDopplerUnderlay = false,
            onInteraction = onInteraction,
            onViewportChanged = onViewportChanged,
            onZoomIn = onZoomIn,
            onSelectAdsbTrack = onSelectAdsbTrack,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
          GeospatialCanvasPane(
            paneTitle = "Hawaiʻi Airspace + ADS-B",
            uiState = uiState,
            palette = palette,
            showGibsUnderlay = false,
            showDopplerUnderlay = false,
            onInteraction = onInteraction,
            onViewportChanged = onViewportChanged,
            onZoomIn = onZoomIn,
            onSelectAdsbTrack = onSelectAdsbTrack,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
        }
      }
      MapSplitMode.WEATHER_ROUTES -> {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          GeospatialCanvasPane(
            paneTitle = "NOAA ${uiState.selectedDopplerSite.shortLabel}",
            uiState = uiState,
            palette = palette,
            showGibsUnderlay = false,
            showDopplerUnderlay = true,
            onInteraction = onInteraction,
            onViewportChanged = onViewportChanged,
            onZoomIn = onZoomIn,
            onSelectAdsbTrack = onSelectAdsbTrack,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
          GeospatialCanvasPane(
            paneTitle = "Route Telemetry & Terrain",
            uiState = uiState,
            palette = palette,
            showGibsUnderlay = false,
            showDopplerUnderlay = false,
            onInteraction = onInteraction,
            onViewportChanged = onViewportChanged,
            onZoomIn = onZoomIn,
            onSelectAdsbTrack = onSelectAdsbTrack,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
        }
      }
      MapSplitMode.QUAD_TACTICAL -> {
        val hdotAttr = uiState.layerAttributions.firstOrNull { it.domain == OperationalDomain.TRANSPORTATION }
        val aviationAttr = uiState.layerAttributions.firstOrNull { it.domain == OperationalDomain.AVIATION }
        val satAttr = uiState.layerAttributions.firstOrNull { it.domain == OperationalDomain.SATELLITE }
        val weatherAttr = uiState.layerAttributions.firstOrNull { it.domain == OperationalDomain.WEATHER }
        Column(
          modifier = Modifier
            .fillMaxSize()
            .testTag("quad_command_grid"),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            GeospatialCanvasPane(
              paneTitle = "UL · ${OperationalQuadPane.TRANSPORTATION_UL.title}",
              uiState = uiState,
              palette = palette,
              showGibsUnderlay = false,
              showDopplerUnderlay = false,
              paneDomain = OperationalDomain.TRANSPORTATION,
              paneAttribution = hdotAttr,
              onExpandPane = { onExpandQuadPane(OperationalQuadPane.TRANSPORTATION_UL) },
              paneExpandTestTag = "quad_expand_transportation",
              onInteraction = onInteraction,
              onViewportChanged = onViewportChanged,
              onZoomIn = onZoomIn,
              onSelectAdsbTrack = onSelectAdsbTrack,
              onSelectCamera = onSelectCamera,
              modifier = Modifier.weight(1f).fillMaxHeight().testTag("quad_pane_transportation"),
            )
            GeospatialCanvasPane(
              paneTitle = "UR · ${OperationalQuadPane.AVIATION_UR.title}",
              uiState = uiState,
              palette = palette,
              showGibsUnderlay = false,
              showDopplerUnderlay = false,
              paneDomain = OperationalDomain.AVIATION,
              paneAttribution = aviationAttr,
              onExpandPane = { onExpandQuadPane(OperationalQuadPane.AVIATION_UR) },
              paneExpandTestTag = "quad_expand_aviation",
              onInteraction = onInteraction,
              onViewportChanged = onViewportChanged,
              onZoomIn = onZoomIn,
              onSelectAdsbTrack = onSelectAdsbTrack,
              onSelectCamera = onSelectCamera,
              modifier = Modifier.weight(1f).fillMaxHeight().testTag("quad_pane_aviation"),
            )
          }
          Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            GeospatialCanvasPane(
              paneTitle = "LL · ${OperationalQuadPane.SATELLITE_LL.title}",
              uiState = uiState,
              palette = palette,
              showGibsUnderlay = true,
              showDopplerUnderlay = false,
              paneDomain = OperationalDomain.SATELLITE,
              paneAttribution = satAttr,
              onExpandPane = { onExpandQuadPane(OperationalQuadPane.SATELLITE_LL) },
              paneExpandTestTag = "quad_expand_satellite",
              onInteraction = onInteraction,
              onViewportChanged = onViewportChanged,
              onZoomIn = onZoomIn,
              onSelectAdsbTrack = onSelectAdsbTrack,
              onSelectCamera = onSelectCamera,
              modifier = Modifier.weight(1f).fillMaxHeight().testTag("quad_pane_satellite"),
            )
            GeospatialCanvasPane(
              paneTitle = "LR · ${OperationalQuadPane.WEATHER_LR.title}",
              uiState = uiState,
              palette = palette,
              showGibsUnderlay = false,
              showDopplerUnderlay = true,
              paneDomain = OperationalDomain.WEATHER,
              paneAttribution = weatherAttr,
              onExpandPane = { onExpandQuadPane(OperationalQuadPane.WEATHER_LR) },
              paneExpandTestTag = "quad_expand_weather",
              onInteraction = onInteraction,
              onViewportChanged = onViewportChanged,
              onZoomIn = onZoomIn,
              onSelectAdsbTrack = onSelectAdsbTrack,
              onSelectCamera = onSelectCamera,
              modifier = Modifier.weight(1f).fillMaxHeight().testTag("quad_pane_weather"),
            )
          }
        }
      }
    }

    // Minimal restore pill when user explicitly collapses controls into Clean Canvas mode
    if (!showControls) {
      Surface(
        color = palette.hudSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, palette.legendAccent),
        tonalElevation = 4.dp,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(12.dp),
      ) {
        IconButton(
          onClick = onToggleControlsCollapsed,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_restore_controls_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Visibility,
            contentDescription = "Show map controls",
            tint = palette.hudInk,
          )
        }
      }
    }

    // Structured non-overlapping persistent HUD overlay (Top Telemetry Bar -> Right Thumb Rail -> Bottom Layer Dock)
    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Persistent Top Telemetry Bar (two compact rows so Exit and all actions remain 48dp touch targets on every width)
        Surface(
          color = palette.hudSurface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
          tonalElevation = 4.dp,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                IconButton(
                  onClick = onExitFullScreen,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("exit_fullscreen_map_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Exit full-screen map",
                    tint = palette.hudInk,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  val lodTier = LodResolutionTier.forZoom(uiState.zoomLevel)
                  val demElevFt = GeoOsReferenceCatalog.estimateTerrainElevationFeet(uiState.centerLat, uiState.centerLon)
                  Text(
                    text = String.format(
                      Locale.US,
                      "%.4f°, %.4f° · z%.1f · %d°",
                      uiState.centerLat,
                      uiState.centerLon,
                      uiState.zoomLevel,
                      uiState.rotationDeg.toInt(),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.hudInk,
                    maxLines = 1,
                  )
                  val hdgText = if (uiState.sensorSample.isLiveSensorActive) {
                    " · HDG ${uiState.sensorSample.azimuthDeg.toInt()}°"
                  } else {
                    ""
                  }
                  Text(
                    text = "${uiState.baseLayer.shortLabel} · ${lodTier.label} · DEM ${demElevFt}ft$hdgText",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.legendAccent,
                    maxLines = 1,
                  )
                }
              }
              Surface(
                color = palette.legendAccent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.5f)),
                modifier = Modifier
                  .clickable {
                    onInteraction()
                    showAttributionDialog = true
                  }
                  .testTag("map_source_attribution_ticker"),
              ) {
                Text(
                  text = "${uiState.layerAttributions.size} Feeds ✓",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = palette.legendAccent,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
              }
              IconButton(
                onClick = onToggleControlsCollapsed,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_toggle_collapse_button"),
              ) {
                Icon(
                  Icons.Filled.VisibilityOff,
                  contentDescription = "Hide map controls for clean view",
                  tint = palette.hudInk,
                )
              }
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              IconButton(
                onClick = {
                  onInteraction()
                  onSetArMode(true)
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_ar_mode_button"),
              ) {
                Icon(Icons.Filled.ViewInAr, contentDescription = "Open AR Navigation overlay", tint = palette.hudInk)
              }
              IconButton(
                onClick = {
                  onInteraction()
                  onSetCopilotOpen(true)
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_copilot_button"),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Open GeoOS AI Copilot", tint = palette.legendAccent)
              }
              IconButton(
                onClick = {
                  onInteraction()
                  showLayerDrawer = true
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_layers_toggle_button"),
              ) {
                Icon(Icons.Filled.Layers, contentDescription = "Open GeoOS layers, cache and vault", tint = palette.hudInk)
              }
              IconButton(
                onClick = {
                  onInteraction()
                  val modes = MapSplitMode.entries
                  onSelectSplitMode(modes[(modes.indexOf(uiState.splitMode) + 1) % modes.size])
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_split_cycle_button"),
              ) {
                Icon(Icons.Filled.Splitscreen, contentDescription = "Cycle split mode", tint = palette.hudInk)
              }
              IconButton(
                onClick = {
                  onInteraction()
                  val themes = MapVisualThemeMode.entries
                  onSelectVisualMode(themes[(themes.indexOf(uiState.visualMode) + 1) % themes.size])
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_theme_cycle_button"),
              ) {
                Icon(Icons.Filled.Palette, contentDescription = "Cycle visual theme mode", tint = palette.hudInk)
              }
              IconButton(
                onClick = {
                  onInteraction()
                  onToggleLegend(true)
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("map_legend_button"),
              ) {
                Icon(Icons.Filled.Info, contentDescription = "Open airspace legend", tint = palette.hudInk)
              }
            }

            val activeAlert = uiState.geofenceAlerts.firstOrNull {
              it.state == GeofenceAlertState.BREACHED || it.state == GeofenceAlertState.PROXIMITY
            }
            if (activeAlert != null) {
              val alertColor = if (activeAlert.state == GeofenceAlertState.BREACHED) AlertCritical else AlertWarning
              Surface(
                color = alertColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, alertColor),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("geoos_geofence_alert_banner"),
              ) {
                Text(
                  text = String.format(
                    Locale.US,
                    "GEOFENCE %s: %s (%.1f km) — %s",
                    activeAlert.state.label,
                    activeAlert.zone.name,
                    activeAlert.distanceKm,
                    activeAlert.zone.advisory,
                  ),
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.hudInk,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        // Hawaii Island Operations District Rail + Quad Command + Multi-Agency Ops Deck + Camera Wall
        BigIslandOperationsRail(
          selectedDistrict = uiState.selectedDistrict,
          splitMode = uiState.splitMode,
          alertCount = uiState.nwsAlerts.size,
          correlationCount = uiState.correlations.size,
          palette = palette,
          onSelectDistrict = { district ->
            onInteraction()
            onSelectDistrict(district)
          },
          onActivateOpsMode = {
            onInteraction()
            onActivateHawaiiOpsMode()
          },
          onToggleQuadCommand = {
            onInteraction()
            onToggleQuadCommand()
          },
          onOpenOpsDeck = {
            onInteraction()
            showOpsDeck = true
          },
          onOpenCameraWall = {
            onInteraction()
            showCameraWall = true
          },
        )

        uiState.weatherOpsBanner?.let { bannerText ->
          Surface(
            color = AlertWarning.copy(alpha = 0.24f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AlertWarning),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 2.dp)
              .testTag("map_weather_ops_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = bannerText,
                style = MaterialTheme.typography.labelSmall,
                color = palette.hudInk,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onClearWeatherBanner,
                modifier = Modifier.size(32.dp).testTag("map_weather_ops_banner_dismiss"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss operational banner", tint = palette.hudInk, modifier = Modifier.size(16.dp))
              }
            }
          }
        }

        // Unobstructed middle & bottom viewport zone: Right Navigation Rail + Bottom Layer Dock
        if (uiState.splitMode != MapSplitMode.QUAD_TACTICAL) {
          BoxWithConstraints(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            val useCompactHorizontal = maxHeight < 420.dp
            MapBottomLayerDockCluster(
              baseLayer = uiState.baseLayer,
              activeLayers = uiState.activeLayers,
              selectedSatelliteLayer = uiState.selectedSatelliteLayer,
              satelliteFeedStatus = satelliteFeedStatus,
              selectedDopplerSite = uiState.selectedDopplerSite,
              dopplerOpacity = uiState.dopplerOpacity,
              dopplerFeedStatus = dopplerFeedStatus,
              adsbTrackCount = uiState.adsbTracks.size,
              isLoadingAdsb = uiState.isLoadingAdsb,
              adsbAutoRefreshEnabled = uiState.adsbAutoRefreshEnabled,
              adsbLastUpdatedEpochMs = uiState.adsbLastUpdatedEpochMs,
              adsbStatusNote = uiState.adsbStatusNote,
              selectedTrack = selectedTrack,
              palette = palette,
              onCycleBaseLayer = {
                onInteraction()
                val all = BaseMapLayerType.entries
                onSelectBaseLayer(all[(all.indexOf(uiState.baseLayer) + 1) % all.size])
              },
              onToggleLayer = { layer ->
                onInteraction()
                onToggleLayer(layer)
              },
              onSelectSatelliteLayer = { layer ->
                onInteraction()
                onSelectSatelliteLayer(layer)
              },
              onRefreshSatellite = {
                onInteraction()
                onRefreshSatellite()
              },
              onSelectDopplerSite = { site ->
                onInteraction()
                onSelectDopplerSite(site)
              },
              onChangeDopplerOpacity = onChangeDopplerOpacity,
              onRefreshDoppler = {
                onInteraction()
                onRefreshDoppler()
              },
              onToggleAdsbAutoRefresh = {
                onInteraction()
                onToggleAdsbAutoRefresh()
              },
              onRefreshAdsb = {
                onInteraction()
                onRefreshAdsb()
              },
              onCenterOnTrack = { track ->
                onInteraction()
                onCenterOnAdsbTrack(track)
              },
              onDismissSelectedTrack = { onSelectAdsbTrack(null) },
              onOpenAllLayersDrawer = {
                onInteraction()
                showLayerDrawer = true
              },
              modifier = Modifier.align(Alignment.BottomCenter),
            )
            if (!useCompactHorizontal || selectedTrack == null) {
              MapRightControlRail(
                rotationDeg = uiState.rotationDeg,
                isTrackingGps = uiState.isTrackingGps,
                palette = palette,
                compactHorizontal = useCompactHorizontal,
                onZoomIn = {
                  onInteraction()
                  onZoomIn()
                },
                onZoomOut = {
                  onInteraction()
                  onZoomOut()
                },
                onResetNorth = {
                  onInteraction()
                  onResetNorth()
                },
                onToggleGps = {
                  onInteraction()
                  onToggleGpsTracking()
                },
                onResetCenter = {
                  onInteraction()
                  onResetCenter()
                },
                onDropWaypoint = {
                  onInteraction()
                  onAddWaypoint(
                    "WP-${uiState.waypoints.size + 1}",
                    uiState.centerLat,
                    uiState.centerLon,
                  )
                },
                modifier = Modifier
                  .align(if (useCompactHorizontal) Alignment.TopEnd else Alignment.CenterEnd)
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }

    // Floating GoAkamai Camera Popup Card (does not squeeze map controls on compact screens)
    selectedCamera?.let { cam ->
      GoAkamaiCameraPopupCard(
        camera = cam,
        palette = palette,
        onJumpToCameraWall = {
          onInteraction()
          showCameraWall = true
        },
        onCenterOnCamera = {
          onInteraction()
          onViewportChanged(cam.latitude, cam.longitude, uiState.zoomLevel.coerceAtLeast(12.2f), 0f)
        },
        onDismiss = { onSelectCamera(null) },
        modifier = Modifier
          .align(Alignment.Center)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 14.dp),
      )
    }

    if (showLayerDrawer) {
      GeoOsControlDrawerDialog(
        baseLayer = uiState.baseLayer,
        activeLayers = uiState.activeLayers,
        altitudeBand = uiState.altitudeBand,
        temporalWindow = uiState.temporalWindow,
        geofenceAlerts = uiState.geofenceAlerts,
        cacheStats = uiState.offlineCacheStats,
        vaultStatus = uiState.vaultStatus,
        onSelectBaseLayer = onSelectBaseLayer,
        onToggleLayer = onToggleLayer,
        onSelectAltitudeBand = onSelectAltitudeBand,
        onSelectTemporalWindow = onSelectTemporalWindow,
        onPrefetchTiles = onPrefetchTiles,
        onSaveVault = onSaveVault,
        onRestoreVault = onRestoreVault,
        onDismiss = { showLayerDrawer = false },
        selectedSatelliteLayer = uiState.selectedSatelliteLayer,
        onSelectSatelliteLayer = onSelectSatelliteLayer,
        selectedDopplerSite = uiState.selectedDopplerSite,
        dopplerOpacity = uiState.dopplerOpacity,
        adsbTrackCount = uiState.adsbTracks.size,
        adsbAutoRefreshEnabled = uiState.adsbAutoRefreshEnabled,
        onSelectDopplerSite = onSelectDopplerSite,
        onChangeDopplerOpacity = onChangeDopplerOpacity,
        onRefreshDoppler = onRefreshDoppler,
        onToggleAdsbAutoRefresh = onToggleAdsbAutoRefresh,
        onRefreshAdsb = onRefreshAdsb,
      )
    }

    if (uiState.isCopilotOpen) {
      GeoOsCopilotSheet(
        copilotState = uiState.copilotState,
        onSubmitPrompt = onSubmitCopilotPrompt,
        onApplyRecommendation = onApplyCopilotRecommendations,
        onDismiss = { onSetCopilotOpen(false) },
      )
    }

    if (uiState.isLegendOpen) {
      AirspaceLegendDialog(onDismiss = { onToggleLegend(false) })
    }

    if (showOpsDeck) {
      MultiAgencyOpsDeckDialog(
        uiState = uiState,
        onFocusCoordinates = { lat, lon, zoom ->
          onViewportChanged(lat, lon, zoom, 0f)
        },
        onSelectCamera = { camId -> onSelectCamera(camId) },
        onToggleRule = onToggleRule,
        onTriggerRuleDrill = onTriggerRuleDrill,
        onToggleHdotCategory = onToggleHdotCategory,
        onToggleGoAkamaiCategory = onToggleGoAkamaiCategory,
        onToggleEmergencyCategory = onToggleEmergencyCategory,
        onUpdateTrafficConfig = onUpdateTrafficConfig,
        onSelectDopplerProduct = onSelectDopplerProduct,
        onSelectForecastLayer = onSelectForecastLayer,
        onSelectGoesBand = onSelectGoesBand,
        onRefreshMultiAgency = onRefreshMultiAgency,
        onOpenSecretManager = onOpenSecretManager,
        onDismiss = { showOpsDeck = false },
      )
    }

    if (showCameraWall) {
      GoAkamaiCameraWallDialog(
        cameras = uiState.goAkamaiCameras,
        onSelectCameraOnMap = { cam ->
          onSelectCamera(cam.id)
          onViewportChanged(cam.latitude, cam.longitude, uiState.zoomLevel.coerceAtLeast(12.2f), 0f)
        },
        onDismiss = { showCameraWall = false },
      )
    }

    if (showAttributionDialog) {
      SourceAttributionHealthDialog(
        attributions = uiState.layerAttributions,
        onRefreshAll = onRefreshMultiAgency,
        onDismiss = { showAttributionDialog = false },
      )
    }
  }
}

@Composable
private fun GeospatialCanvasPane(
  paneTitle: String,
  uiState: ForensicUiState,
  palette: MapVisualPalette,
  showGibsUnderlay: Boolean,
  showDopplerUnderlay: Boolean,
  onInteraction: () -> Unit,
  onViewportChanged: (Double, Double, Float, Float) -> Unit,
  onZoomIn: () -> Unit,
  onSelectAdsbTrack: (String?) -> Unit,
  onSelectCamera: (String?) -> Unit = {},
  paneDomain: OperationalDomain? = null,
  paneAttribution: LayerAttribution? = null,
  onExpandPane: (() -> Unit)? = null,
  paneExpandTestTag: String? = null,
  onSatelliteStatusChanged: (MapFeedLoadStatus) -> Unit = {},
  onDopplerStatusChanged: (MapFeedLoadStatus) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var canvasSize by remember { mutableStateOf(IntSize(768, 768)) }
  val density = LocalDensity.current
  val hitRadiusPx = with(density) { 28.dp.toPx() }
  val latestUiState by rememberUpdatedState(uiState)
  val latestCanvasSize by rememberUpdatedState(canvasSize)
  val latestOnInteraction by rememberUpdatedState(onInteraction)
  val latestOnViewportChanged by rememberUpdatedState(onViewportChanged)
  val latestOnZoomIn by rememberUpdatedState(onZoomIn)
  val latestOnSelectAdsbTrack by rememberUpdatedState(onSelectAdsbTrack)
  val latestOnSelectCamera by rememberUpdatedState(onSelectCamera)

  val useSatellite = showGibsUnderlay || uiState.baseLayer == BaseMapLayerType.SATELLITE_IMAGERY

  // Debounced, viewport-aligned resilient NASA GIBS & NOAA GOES-West satellite URL chain
  var debouncedSatelliteUrls by remember {
    val (satW, satH) = MapViewportMath.aspectMatchedWmsDimensions(
      canvasSize.width.toFloat(),
      canvasSize.height.toFloat(),
      maxDim = 1024,
    )
    mutableStateOf(
      NasaGibsUrlBuilder.buildResilientViewportUrls(
        bounds = MapViewportMath.computeViewportBounds(
          centerLat = uiState.centerLat,
          centerLon = uiState.centerLon,
          zoomLevel = uiState.zoomLevel,
          widthPx = canvasSize.width.toFloat(),
          heightPx = canvasSize.height.toFloat(),
        ),
        width = satW,
        height = satH,
        layer = uiState.selectedSatelliteLayer,
        isoDate = uiState.selectedGibsDate,
        cacheBuster = uiState.satelliteCacheBuster,
      ),
    )
  }

  LaunchedEffect(
    useSatellite,
    uiState.selectedSatelliteLayer,
    uiState.selectedGibsDate,
    uiState.satelliteCacheBuster,
    uiState.centerLat,
    uiState.centerLon,
    uiState.zoomLevel,
    canvasSize,
  ) {
    if (!useSatellite) return@LaunchedEffect
    delay(260L)
    val bounds = MapViewportMath.computeViewportBounds(
      centerLat = uiState.centerLat,
      centerLon = uiState.centerLon,
      zoomLevel = uiState.zoomLevel,
      widthPx = canvasSize.width.toFloat(),
      heightPx = canvasSize.height.toFloat(),
    )
    val (satW, satH) = MapViewportMath.aspectMatchedWmsDimensions(
      canvasSize.width.toFloat(),
      canvasSize.height.toFloat(),
      maxDim = 1024,
    )
    debouncedSatelliteUrls = NasaGibsUrlBuilder.buildResilientViewportUrls(
      bounds = bounds,
      width = satW,
      height = satH,
      layer = uiState.selectedSatelliteLayer,
      isoDate = uiState.selectedGibsDate,
      cacheBuster = uiState.satelliteCacheBuster,
    )
  }

  // Debounced, viewport-aligned resilient NOAA Doppler WMS URL chain (respects DopplerRadarProduct)
  var debouncedRadarUrls by remember {
    val (wmsW, wmsH) = MapViewportMath.aspectMatchedWmsDimensions(
      canvasSize.width.toFloat(),
      canvasSize.height.toFloat(),
    )
    mutableStateOf(
      WeatherForecastUrlBuilder.buildDopplerProductUrls(
        product = uiState.selectedDopplerProduct,
        site = uiState.selectedDopplerSite,
        bounds = MapViewportMath.computeViewportBounds(
          centerLat = uiState.centerLat,
          centerLon = uiState.centerLon,
          zoomLevel = uiState.zoomLevel,
          widthPx = canvasSize.width.toFloat(),
          heightPx = canvasSize.height.toFloat(),
        ),
        width = wmsW,
        height = wmsH,
        cacheBuster = uiState.dopplerCacheBuster,
      ),
    )
  }

  val showForecastUnderlay = uiState.selectedForecastLayer != WeatherForecastLayer.NONE &&
    (paneDomain == null || paneDomain == OperationalDomain.WEATHER)

  var debouncedForecastUrls by remember {
    mutableStateOf<List<String>>(emptyList())
  }

  LaunchedEffect(
    showDopplerUnderlay,
    uiState.selectedDopplerSite,
    uiState.selectedDopplerProduct,
    uiState.centerLat,
    uiState.centerLon,
    uiState.zoomLevel,
    uiState.dopplerCacheBuster,
    canvasSize,
  ) {
    if (!showDopplerUnderlay) return@LaunchedEffect
    delay(320L)
    val bounds = MapViewportMath.computeViewportBounds(
      centerLat = uiState.centerLat,
      centerLon = uiState.centerLon,
      zoomLevel = uiState.zoomLevel,
      widthPx = canvasSize.width.toFloat(),
      heightPx = canvasSize.height.toFloat(),
    )
    val (wmsW, wmsH) = MapViewportMath.aspectMatchedWmsDimensions(
      canvasSize.width.toFloat(),
      canvasSize.height.toFloat(),
    )
    debouncedRadarUrls = WeatherForecastUrlBuilder.buildDopplerProductUrls(
      product = uiState.selectedDopplerProduct,
      site = uiState.selectedDopplerSite,
      bounds = bounds,
      width = wmsW,
      height = wmsH,
      cacheBuster = uiState.dopplerCacheBuster,
    )
  }

  LaunchedEffect(
    showForecastUnderlay,
    uiState.selectedForecastLayer,
    uiState.centerLat,
    uiState.centerLon,
    uiState.zoomLevel,
    uiState.dopplerCacheBuster,
    canvasSize,
  ) {
    if (!showForecastUnderlay) {
      debouncedForecastUrls = emptyList()
      return@LaunchedEffect
    }
    delay(320L)
    val bounds = MapViewportMath.computeViewportBounds(
      centerLat = uiState.centerLat,
      centerLon = uiState.centerLon,
      zoomLevel = uiState.zoomLevel,
      widthPx = canvasSize.width.toFloat(),
      heightPx = canvasSize.height.toFloat(),
    )
    val (wmsW, wmsH) = MapViewportMath.aspectMatchedWmsDimensions(
      canvasSize.width.toFloat(),
      canvasSize.height.toFloat(),
    )
    debouncedForecastUrls = WeatherForecastUrlBuilder.buildForecastOverlayUrls(
      forecastLayer = uiState.selectedForecastLayer,
      bounds = bounds,
      width = wmsW,
      height = wmsH,
      cacheBuster = uiState.dopplerCacheBuster,
    )
  }

  Box(
    modifier = modifier
      .clipToBounds()
      .background(palette.canvasBackground)
      .border(0.5.dp, palette.gridLine.copy(alpha = 0.6f))
      .onSizeChanged { if (it.width > 0 && it.height > 0) canvasSize = it }
      .pointerInput(Unit) {
        detectTapGestures(
          onDoubleTap = {
            latestOnInteraction()
            latestOnZoomIn()
          },
          onTap = { offset ->
            latestOnInteraction()
            val s = latestUiState
            val sz = latestCanvasSize
            val showCamerasHere = (paneDomain == null || paneDomain == OperationalDomain.TRANSPORTATION) &&
              GoAkamaiOverlayCategory.TRAFFIC_CAMERAS in s.activeGoAkamaiCategories
            val camHit = if (showCamerasHere) {
              findNearestGoAkamaiCamera(
                tapX = offset.x,
                tapY = offset.y,
                cameras = s.goAkamaiCameras,
                centerLat = s.centerLat,
                centerLon = s.centerLon,
                zoomLevel = s.zoomLevel,
                rotationDeg = s.rotationDeg,
                widthPx = sz.width.toFloat(),
                heightPx = sz.height.toFloat(),
                maxRadiusPx = hitRadiusPx,
              )
            } else {
              null
            }
            if (camHit != null) {
              latestOnSelectAdsbTrack(null)
              latestOnSelectCamera(camHit.id)
              return@detectTapGestures
            }
            latestOnSelectCamera(null)
            if (GeospatialLayerType.ADSB_TRAFFIC in s.activeLayers && s.adsbTracks.isNotEmpty()) {
              val hit = MapViewportMath.findNearestTrack(
                tapX = offset.x,
                tapY = offset.y,
                tracks = s.adsbTracks,
                altitudeBand = s.altitudeBand,
                centerLat = s.centerLat,
                centerLon = s.centerLon,
                zoomLevel = s.zoomLevel,
                rotationDeg = s.rotationDeg,
                widthPx = sz.width.toFloat(),
                heightPx = sz.height.toFloat(),
                maxRadiusPx = hitRadiusPx,
              )
              latestOnSelectAdsbTrack(hit?.icao24)
            } else {
              latestOnSelectAdsbTrack(null)
            }
          },
        )
      }
      .pointerInput(Unit) {
        detectTransformGestures { _, pan, zoom, rotation ->
          latestOnInteraction()
          val s = latestUiState
          val sz = latestCanvasSize
          val (nextLat, nextLon) = MapViewportMath.applyScreenPan(
            centerLat = s.centerLat,
            centerLon = s.centerLon,
            panX = pan.x,
            panY = pan.y,
            zoomLevel = s.zoomLevel,
            rotationDeg = s.rotationDeg,
            widthPx = sz.width.toFloat(),
            heightPx = sz.height.toFloat(),
          )
          val nextZoom = (s.zoomLevel + (zoom - 1f) * 2.2f).coerceIn(6.5f, 17.5f)
          val nextRot = s.rotationDeg + rotation
          latestOnViewportChanged(nextLat, nextLon, nextZoom, nextRot)
        }
      },
  ) {
    if (useSatellite) {
      ResilientMapAsyncImage(
        urls = debouncedSatelliteUrls,
        contentDescription = "${uiState.selectedSatelliteLayer.label} viewport-aligned satellite imagery",
        contentScale = ContentScale.FillBounds,
        alpha = if (uiState.baseLayer == BaseMapLayerType.SATELLITE_IMAGERY) 0.84f else 0.58f,
        onStatusChanged = onSatelliteStatusChanged,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer { rotationZ = uiState.rotationDeg }
          .testTag("map_satellite_imagery_layer"),
      )
    } else if (uiState.baseLayer == BaseMapLayerType.OPEN_STREET_MAP ||
      uiState.baseLayer == BaseMapLayerType.MARINE_NAV_CHART
    ) {
      val tileUrl = remember(uiState.centerLat, uiState.centerLon, uiState.zoomLevel.toInt()) {
        GeoOsReferenceCatalog.osmTileUrl(uiState.centerLat, uiState.centerLon, uiState.zoomLevel.toInt())
      }
      AsyncImage(
        model = tileUrl,
        contentDescription = "OpenStreetMap raster tile layer",
        contentScale = ContentScale.Crop,
        alpha = 0.52f,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer { rotationZ = uiState.rotationDeg },
      )
      if (uiState.baseLayer == BaseMapLayerType.MARINE_NAV_CHART) {
        val seaUrl = remember(uiState.centerLat, uiState.centerLon, uiState.zoomLevel.toInt()) {
          GeoOsReferenceCatalog.openSeaMapOverlayUrl(uiState.centerLat, uiState.centerLon, uiState.zoomLevel.toInt())
        }
        AsyncImage(
          model = seaUrl,
          contentDescription = "OpenSeaMap marine navigation seamark overlay",
          contentScale = ContentScale.Crop,
          alpha = 0.72f,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = uiState.rotationDeg },
        )
      }
    }

    if (showDopplerUnderlay) {
      ResilientMapAsyncImage(
        urls = debouncedRadarUrls,
        contentDescription = "Viewport-aligned NOAA Hawaii Doppler ${uiState.selectedDopplerProduct.label} layer",
        contentScale = ContentScale.FillBounds,
        alpha = uiState.dopplerOpacity,
        onStatusChanged = onDopplerStatusChanged,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer { rotationZ = uiState.rotationDeg }
          .testTag("map_doppler_radar_image"),
      )
    }

    if (showForecastUnderlay && debouncedForecastUrls.isNotEmpty()) {
      ResilientMapAsyncImage(
        urls = debouncedForecastUrls,
        contentDescription = "Viewport-aligned ${uiState.selectedForecastLayer.label} forecast overlay",
        contentScale = ContentScale.FillBounds,
        alpha = 0.55f,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer { rotationZ = uiState.rotationDeg }
          .testTag("map_forecast_overlay_image"),
      )
    }

    val labelPaint = remember(palette.hudInk) {
      Paint().apply {
        isAntiAlias = true
        color = palette.hudInk.toArgb()
        textSize = 26f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }
    }
    val labelBgPaint = remember(palette.hudSurface) {
      Paint().apply {
        isAntiAlias = true
        color = palette.hudSurface.toArgb()
        style = Paint.Style.FILL
      }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
      val centerLat = uiState.centerLat
      val centerLon = uiState.centerLon
      val pxPerDeg = MapViewportMath.pxPerDegree(uiState.zoomLevel, size.minDimension).toFloat()

      fun project(lat: Double, lon: Double): Offset {
        val x = size.width / 2f + ((lon - centerLon) * cos(centerLat * Math.PI / 180.0) * pxPerDeg).toFloat()
        val y = size.height / 2f - ((lat - centerLat) * pxPerDeg).toFloat()
        return Offset(x, y)
      }

      fun isInFrustum(pt: Offset, marginPx: Float = 160f): Boolean {
        return pt.x in -marginPx..(size.width + marginPx) && pt.y in -marginPx..(size.height + marginPx)
      }

      rotate(degrees = uiState.rotationDeg, pivot = center) {
        // 1. Dynamic LOD Grid & Terrain Outline
        if (GeospatialLayerType.TOPO_TERRAIN in uiState.activeLayers) {
          val step = if (uiState.zoomLevel >= 12f) 0.05 else 0.15
          val startLat = ((centerLat - 1.2) / step).toInt() * step
          val startLon = ((centerLon - 1.2) / step).toInt() * step
          var lat = startLat
          while (lat <= centerLat + 1.2) {
            val p1 = project(lat, centerLon - 1.5)
            val p2 = project(lat, centerLon + 1.5)
            drawLine(palette.gridLine.copy(alpha = 0.45f), p1, p2, strokeWidth = 1f)
            lat += step
          }
          var lon = startLon
          while (lon <= centerLon + 1.2) {
            val p1 = project(centerLat - 1.5, lon)
            val p2 = project(centerLat + 1.5, lon)
            drawLine(palette.gridLine.copy(alpha = 0.45f), p1, p2, strokeWidth = 1f)
            lon += step
          }

          // Approximate Hawaiʻi Island coastline polygon for spatial orientation
          val bigIslandPoly = listOf(
            19.73 to -155.08, // Hilo Bay
            19.52 to -154.82, // Cape Kumukahi
            19.35 to -154.98, // Kalapana
            18.91 to -155.68, // South Point (Ka Lae)
            19.50 to -155.93, // Kealakekua
            19.83 to -156.04, // Kona Airport
            20.27 to -155.85, // Upolu Point
            20.06 to -155.46, // Honokaʻa
          )
          val path = Path()
          bigIslandPoly.forEachIndexed { idx, (pLat, pLon) ->
            val pt = project(pLat, pLon)
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
          }
          path.close()
          drawPath(path, color = palette.terrainLine, style = Stroke(width = 2.5f))

          // Orchidland Parcel Box
          val orchCenter = project(OrchidlandDicmData.ORCHIDLAND_LAT, OrchidlandDicmData.ORCHIDLAND_LON)
          if (isInFrustum(orchCenter)) {
            drawRect(
              color = palette.legendAccent.copy(alpha = 0.25f),
              topLeft = Offset(orchCenter.x - 18f, orchCenter.y - 14f),
              size = Size(36f, 28f),
              style = Stroke(width = 2f),
            )
          }
        }

        // 2. Airspace & TFR Zones (filtered by altitude band & frustum culling)
        if (GeospatialLayerType.AIRSPACE_ZONES in uiState.activeLayers) {
          HawaiiAirspaceReference.staticZones.forEach { zone ->
            if (uiState.altitudeBand.intersects(zone.floorFeet, zone.ceilingFeet)) {
              val pt = project(zone.centerLat, zone.centerLon)
              if (isInFrustum(pt, 300f)) {
                val radiusPx = ((zone.radiusNm / 60.0) * pxPerDeg).toFloat().coerceAtLeast(14f)
                val zColor = HawaiiAirspaceClassificationsCatalog.colorForCode(zone.classificationCode)
                drawCircle(zColor.copy(alpha = 0.16f), radius = radiusPx, center = pt)
                drawCircle(zColor, radius = radiusPx, center = pt, style = Stroke(width = 2.2f))
              }
            }
          }
          uiState.tfrs.forEach { tfr: TfrAdvisory ->
            if (uiState.altitudeBand.intersects(tfr.floorFeet, tfr.ceilingFeet) &&
              tfr.effectiveHoursOffset <= uiState.temporalWindow.offsetHours
            ) {
              val pt = project(tfr.centerLat, tfr.centerLon)
              if (isInFrustum(pt, 250f)) {
                val rPx = ((tfr.radiusNm / 60.0) * pxPerDeg).toFloat().coerceAtLeast(18f)
                val tColor = HawaiiAirspaceClassificationsCatalog.colorForCode("TFR")
                drawCircle(tColor.copy(alpha = 0.24f), radius = rPx, center = pt)
                drawCircle(tColor, radius = rPx, center = pt, style = Stroke(width = 3f))
              }
            }
          }
        }

        // 3. Routes & Waypoints
        if (GeospatialLayerType.FLIGHT_ROUTES in uiState.activeLayers && uiState.waypoints.isNotEmpty()) {
          val pts = uiState.waypoints.map { wp: UserWaypoint -> project(wp.latitude, wp.longitude) }
          for (i in 0 until pts.lastIndex) {
            drawLine(
              color = palette.routeStroke,
              start = pts[i],
              end = pts[i + 1],
              strokeWidth = 3f,
              cap = StrokeCap.Round,
            )
          }
          pts.forEach { pt ->
            if (isInFrustum(pt)) {
              drawCircle(palette.routeStroke, radius = 6f, center = pt)
            }
          }
        }

        // 4. OpenSky Live ADS-B Directional Aircraft Icons + Callsign/Altitude Tags
        if (GeospatialLayerType.ADSB_TRAFFIC in uiState.activeLayers) {
          uiState.adsbTracks.forEach { track: AdsbTrack ->
            if (uiState.altitudeBand.intersects(track.altitudeFeet, track.altitudeFeet)) {
              val pt = project(track.latitude, track.longitude)
              if (isInFrustum(pt)) {
                val isSelected = track.icao24 == uiState.selectedAdsbIcao24
                drawDirectionalAircraft(
                  center = pt,
                  headingDeg = track.headingDeg.toFloat(),
                  fillColor = palette.adsbMarker,
                  outlineColor = palette.canvasBackground,
                  isSelected = isSelected,
                )
                val flHundreds = (track.altitudeFeet / 100).coerceAtLeast(0)
                val tag = "${track.callsign.ifBlank { track.icao24.take(5) }} · ${flHundreds}h"
                val textWidth = labelPaint.measureText(tag)
                val tx = pt.x + 14f
                val ty = pt.y + 8f
                drawContext.canvas.nativeCanvas.apply {
                  save()
                  rotate(-uiState.rotationDeg, pt.x, pt.y)
                  drawRoundRect(
                    tx - 5f,
                    ty - 22f,
                    tx + textWidth + 7f,
                    ty + 6f,
                    6f,
                    6f,
                    labelBgPaint,
                  )
                  drawText(tag, tx, ty, labelPaint)
                  restore()
                }
              }
            }
          }
        }

        // 5. Webcam Markers including Hilo Downtown Cam
        if (GeospatialLayerType.WEBCAM_MARKERS in uiState.activeLayers) {
          val hiloPt = project(
            HiloDowntownCamReference.HILO_BAY_CAM.latitude,
            HiloDowntownCamReference.HILO_BAY_CAM.longitude,
          )
          if (isInFrustum(hiloPt)) {
            drawCircle(Color(0xFFFFD60A), radius = 6.5f, center = hiloPt)
          }
          uiState.webcams.forEach { cam ->
            val camPt = project(cam.latitude, cam.longitude)
            if (isInFrustum(camPt)) {
              drawCircle(Color(0xFF38BDF8), radius = 4.5f, center = camPt)
            }
          }
        }

        // 1b. 3D Terrain Elevation Heatmap, Hillshade & Obstacles
        if (GeospatialLayerType.TERRAIN_3D_HEATMAP in uiState.activeLayers ||
          uiState.baseLayer == BaseMapLayerType.TERRAIN_DEM
        ) {
          drawTerrainHeatmapAndObstacles(
            project = ::project,
            isInFrustum = ::isInFrustum,
            pxPerDeg = pxPerDeg,
            lodTier = LodResolutionTier.forZoom(uiState.zoomLevel),
          )
        }

        // 1c. Mission Layers, Geofences, Lightning & Multi-Agency Watch Convergence Points
        drawMissionAndGeofenceLayers(
          activeLayers = uiState.activeLayers,
          geofenceAlerts = uiState.geofenceAlerts,
          watchConvergences = uiState.watchState.convergencePoints,
          project = ::project,
          isInFrustum = ::isInFrustum,
          pxPerDeg = pxPerDeg,
        )

        // 1d. Hawaii Multi-Agency Layers (HDOT/Traffic, NWS Schematic Polygons, Emergency Mgmt, Airports, GoAkamai Cams)
        if (paneDomain == null || paneDomain == OperationalDomain.TRANSPORTATION) {
          drawHdotAndTrafficCorridors(
            corridors = uiState.hdotCorridors,
            trafficConfig = uiState.trafficConfig,
            activeHdotCategories = uiState.activeHdotCategories,
            activeGoAkamaiCategories = uiState.activeGoAkamaiCategories,
            rotationDeg = uiState.rotationDeg,
            labelPaint = labelPaint,
            labelBgPaint = labelBgPaint,
            project = ::project,
            isInFrustum = ::isInFrustum,
          )
        }
        if (paneDomain == null || paneDomain == OperationalDomain.WEATHER) {
          drawNwsWeatherSchematic(
            alerts = uiState.nwsAlerts,
            rotationDeg = uiState.rotationDeg,
            labelPaint = labelPaint,
            labelBgPaint = labelBgPaint,
            project = ::project,
            isInFrustum = ::isInFrustum,
          )
        }
        if (paneDomain == null || paneDomain == OperationalDomain.TRANSPORTATION || paneDomain == OperationalDomain.WEATHER) {
          drawEmergencyManagementLayer(
            nodes = uiState.emergencyNodes,
            activeCategories = uiState.activeEmergencyCategories,
            pxPerDeg = pxPerDeg,
            rotationDeg = uiState.rotationDeg,
            labelPaint = labelPaint,
            labelBgPaint = labelBgPaint,
            project = ::project,
            isInFrustum = ::isInFrustum,
          )
        }
        if (paneDomain == null || paneDomain == OperationalDomain.AVIATION) {
          drawAirportOpsMarkers(
            airports = uiState.airports,
            rotationDeg = uiState.rotationDeg,
            labelPaint = labelPaint,
            labelBgPaint = labelBgPaint,
            project = ::project,
            isInFrustum = ::isInFrustum,
          )
        }
        if ((paneDomain == null || paneDomain == OperationalDomain.TRANSPORTATION) &&
          GoAkamaiOverlayCategory.TRAFFIC_CAMERAS in uiState.activeGoAkamaiCategories
        ) {
          drawGoAkamaiCameraMarkers(
            cameras = uiState.goAkamaiCameras,
            selectedCameraId = uiState.selectedCameraId,
            rotationDeg = uiState.rotationDeg,
            labelPaint = labelPaint,
            labelBgPaint = labelBgPaint,
            project = ::project,
            isInFrustum = ::isInFrustum,
          )
        }

        // 6. Device GPS Fix
        uiState.deviceFix?.let { fix ->
          val gpsPt = project(fix.latitude, fix.longitude)
          if (isInFrustum(gpsPt)) {
            drawCircle(Color(0xFF00E676).copy(alpha = 0.25f), radius = 16f, center = gpsPt)
            drawCircle(Color(0xFF00E676), radius = 6f, center = gpsPt)
          }
        }
      }

      // Center Reticle
      drawReticle(palette.legendAccent)
    }

    // Operational Pane Header + Live Source Attribution Badge + Expand Control (visible in Split/Quad modes)
    if (uiState.splitMode != MapSplitMode.SINGLE) {
      Surface(
        color = palette.hudSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, (paneDomain?.accentColor ?: palette.legendAccent).copy(alpha = 0.7f)),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(6.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Column {
            Text(
              text = paneTitle,
              style = MaterialTheme.typography.labelSmall,
              color = palette.hudInk,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
            paneAttribution?.let { attr ->
              Text(
                text = "Source: ${attr.sourceAgency} · ${attr.reliability.label}",
                style = MaterialTheme.typography.labelSmall,
                color = paneDomain?.accentColor ?: palette.legendAccent,
                maxLines = 1,
              )
            }
          }
          if (onExpandPane != null) {
            Box(
              modifier = Modifier
                .size(26.dp)
                .background(palette.legendAccent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                .clickable(onClick = onExpandPane)
                .then(if (paneExpandTestTag != null) Modifier.testTag(paneExpandTestTag) else Modifier),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.OpenInFull,
                contentDescription = "Expand $paneTitle to full screen",
                tint = palette.hudInk,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Draws a crisp directional aircraft silhouette rotated to the live ADS-B heading,
 * plus a short leading vector and a selection halo when tapped for inspection.
 */
private fun DrawScope.drawDirectionalAircraft(
  center: Offset,
  headingDeg: Float,
  fillColor: Color,
  outlineColor: Color,
  isSelected: Boolean,
) {
  if (isSelected) {
    drawCircle(fillColor.copy(alpha = 0.28f), radius = 24f, center = center)
    drawCircle(fillColor, radius = 24f, center = center, style = Stroke(width = 2.4f))
  }
  rotate(degrees = headingDeg, pivot = center) {
    // Leading heading vector tick
    drawLine(
      color = fillColor.copy(alpha = 0.78f),
      start = Offset(center.x, center.y - 12f),
      end = Offset(center.x, center.y - 24f),
      strokeWidth = 2f,
      cap = StrokeCap.Round,
    )
    // Sleek directional aircraft chevron silhouette
    val scale = if (isSelected) 1.25f else 1.0f
    val plane = Path().apply {
      moveTo(center.x, center.y - 11f * scale) // nose
      lineTo(center.x + 9f * scale, center.y + 6f * scale) // right wingtip
      lineTo(center.x + 2.5f * scale, center.y + 3.5f * scale) // right wing root
      lineTo(center.x + 4.5f * scale, center.y + 9.5f * scale) // right tail
      lineTo(center.x, center.y + 7.5f * scale) // tail center
      lineTo(center.x - 4.5f * scale, center.y + 9.5f * scale) // left tail
      lineTo(center.x - 2.5f * scale, center.y + 3.5f * scale) // left wing root
      lineTo(center.x - 9f * scale, center.y + 6f * scale) // left wingtip
      close()
    }
    drawPath(plane, color = fillColor)
    drawPath(plane, color = outlineColor, style = Stroke(width = 1.6f))
  }
}

private fun DrawScope.drawReticle(color: Color) {
  val cx = size.width / 2f
  val cy = size.height / 2f
  val gap = 8f
  val arm = 18f
  drawLine(color, Offset(cx - arm, cy), Offset(cx - gap, cy), strokeWidth = 1.5f)
  drawLine(color, Offset(cx + gap, cy), Offset(cx + arm, cy), strokeWidth = 1.5f)
  drawLine(color, Offset(cx, cy - arm), Offset(cx, cy - gap), strokeWidth = 1.5f)
  drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + arm), strokeWidth = 1.5f)
}

@Composable
fun AirspaceLegendDialog(onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Hawaiʻi Airspace & Symbology Legend") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HawaiiAirspaceClassificationsCatalog.classifications.forEach { cls ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(16.dp)
                .background(cls.color, RoundedCornerShape(4.dp)),
            )
            Column {
              Text(cls.name, style = MaterialTheme.typography.titleSmall)
              Text(cls.operationalNote, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

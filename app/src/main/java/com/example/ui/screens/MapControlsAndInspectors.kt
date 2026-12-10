package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterTiltShift
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdsbTrack
import com.example.model.BaseMapLayerType
import com.example.model.GeospatialLayerType
import com.example.model.MapVisualPalette
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.SatelliteImageryLayer
import com.example.ui.components.MapFeedLoadStatus
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persistent right-hand one-handed navigation rail for the full-screen map:
 * Zoom In (+), Zoom Out (-), live rotating Compass (tap snaps North-up),
 * GPS Track toggle, Recenter Orchidland, and Drop Waypoint.
 */
@Composable
fun MapRightControlRail(
  rotationDeg: Float,
  isTrackingGps: Boolean,
  palette: MapVisualPalette,
  onZoomIn: () -> Unit,
  onZoomOut: () -> Unit,
  onResetNorth: () -> Unit,
  onToggleGps: () -> Unit,
  onResetCenter: () -> Unit,
  onDropWaypoint: () -> Unit,
  compactHorizontal: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val animatedCompassAngle by animateFloatAsState(
    targetValue = -rotationDeg,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "compass_needle_rotation",
  )
  val isRotated = (rotationDeg % 360f) > 1f && (rotationDeg % 360f) < 359f

  if (compactHorizontal) {
    Surface(
      color = palette.hudSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.6f)),
      tonalElevation = 4.dp,
      modifier = modifier.testTag("map_right_control_rail"),
    ) {
      Row(
        modifier = Modifier
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onZoomIn,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_zoom_in_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = palette.hudInk)
        }
        IconButton(
          onClick = onZoomOut,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_zoom_out_button"),
        ) {
          Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = palette.hudInk)
        }
        IconButton(
          onClick = onResetNorth,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_compass_reset_button"),
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Filled.Explore,
              contentDescription = "Reset map compass to North up",
              tint = if (isRotated) palette.legendAccent else palette.hudInk,
              modifier = Modifier
                .size(20.dp)
                .rotate(animatedCompassAngle),
            )
            Text(
              text = "N",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = palette.legendAccent,
            )
          }
        }
        IconButton(
          onClick = onToggleGps,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_gps_track_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.MyLocation,
            contentDescription = "Toggle device GPS tracking",
            tint = if (isTrackingGps) palette.legendAccent else palette.hudInk,
          )
        }
        IconButton(
          onClick = onResetCenter,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_reset_center_button"),
        ) {
          Icon(Icons.Filled.Home, contentDescription = "Recenter on Orchidland and reset North", tint = palette.hudInk)
        }
        IconButton(
          onClick = onDropWaypoint,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_drop_waypoint_button"),
        ) {
          Icon(Icons.Filled.AddLocationAlt, contentDescription = "Drop waypoint at reticle", tint = palette.hudInk)
        }
      }
    }
    return
  }

  Row(
    modifier = modifier.testTag("map_right_control_rail"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Secondary tactical utilities column: GPS fix, Recenter Orchidland, Drop Waypoint
    Column(
      verticalArrangement = Arrangement.spacedBy(6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = if (isTrackingGps) palette.legendAccent else palette.hudSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, palette.legendAccent),
        tonalElevation = 4.dp,
      ) {
        IconButton(
          onClick = onToggleGps,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_gps_track_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.MyLocation,
            contentDescription = "Toggle device GPS tracking",
            tint = if (isTrackingGps) palette.canvasBackground else palette.hudInk,
          )
        }
      }

      Surface(
        color = palette.hudSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.65f)),
        tonalElevation = 4.dp,
      ) {
        IconButton(
          onClick = onResetCenter,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_reset_center_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Home,
            contentDescription = "Recenter on Orchidland and reset North",
            tint = palette.hudInk,
          )
        }
      }

      Surface(
        color = palette.hudSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.65f)),
        tonalElevation = 4.dp,
      ) {
        IconButton(
          onClick = onDropWaypoint,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_drop_waypoint_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.AddLocationAlt,
            contentDescription = "Drop waypoint at reticle",
            tint = palette.hudInk,
          )
        }
      }
    }

    // Primary right-edge thumb column: Grouped Zoom +/- capsule & interactive Compass North reset
    Column(
      verticalArrangement = Arrangement.spacedBy(6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = palette.hudSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
        tonalElevation = 4.dp,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(
            onClick = onZoomIn,
            modifier = Modifier
              .size(48.dp)
              .testTag("map_zoom_in_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "Zoom in",
              tint = palette.hudInk,
            )
          }
          HorizontalDivider(
            color = palette.legendAccent.copy(alpha = 0.25f),
            modifier = Modifier.width(30.dp),
          )
          IconButton(
            onClick = onZoomOut,
            modifier = Modifier
              .size(48.dp)
              .testTag("map_zoom_out_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Remove,
              contentDescription = "Zoom out",
              tint = palette.hudInk,
            )
          }
        }
      }

      Surface(
        color = if (isRotated) palette.legendAccent else palette.hudSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, palette.legendAccent),
        tonalElevation = 4.dp,
      ) {
        IconButton(
          onClick = onResetNorth,
          modifier = Modifier
            .size(48.dp)
            .testTag("map_compass_reset_button"),
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Filled.Explore,
              contentDescription = "Reset map compass to North up",
              tint = if (isRotated) palette.canvasBackground else palette.hudInk,
              modifier = Modifier
                .size(20.dp)
                .rotate(animatedCompassAngle),
            )
            Text(
              text = "N",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = if (isRotated) palette.canvasBackground else palette.legendAccent,
            )
          }
        }
      }
    }
  }
}

/**
 * Bottom floating cluster containing:
 * 1. Tap-to-inspect Aircraft Telemetry Card (when an aircraft is selected)
 * 2. Contextual Live Doppler Radar & ADS-B Air Traffic control bar (collapsible)
 * 3. Persistent one-tap Quick-Toggle Layer Dock
 */
@Composable
fun MapBottomLayerDockCluster(
  baseLayer: BaseMapLayerType,
  activeLayers: Set<GeospatialLayerType>,
  selectedDopplerSite: HawaiiDopplerUrlBuilder.RadarSite,
  dopplerOpacity: Float,
  adsbTrackCount: Int,
  isLoadingAdsb: Boolean,
  adsbAutoRefreshEnabled: Boolean,
  adsbLastUpdatedEpochMs: Long?,
  adsbStatusNote: String?,
  selectedTrack: AdsbTrack?,
  palette: MapVisualPalette,
  onCycleBaseLayer: () -> Unit,
  onToggleLayer: (GeospatialLayerType) -> Unit,
  onSelectDopplerSite: (HawaiiDopplerUrlBuilder.RadarSite) -> Unit,
  onChangeDopplerOpacity: (Float) -> Unit,
  onRefreshDoppler: () -> Unit,
  onToggleAdsbAutoRefresh: () -> Unit,
  onRefreshAdsb: () -> Unit,
  onCenterOnTrack: (AdsbTrack) -> Unit,
  onDismissSelectedTrack: () -> Unit,
  onOpenAllLayersDrawer: () -> Unit,
  selectedSatelliteLayer: SatelliteImageryLayer = SatelliteImageryLayer.VIIRS_SNPP,
  satelliteFeedStatus: MapFeedLoadStatus = MapFeedLoadStatus.Loading,
  dopplerFeedStatus: MapFeedLoadStatus = MapFeedLoadStatus.Loading,
  onSelectSatelliteLayer: (SatelliteImageryLayer) -> Unit = {},
  onRefreshSatellite: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val satelliteActive = baseLayer == BaseMapLayerType.SATELLITE_IMAGERY ||
    GeospatialLayerType.SATELLITE_GIBS in activeLayers
  val dopplerActive = GeospatialLayerType.DOPPLER_RADAR in activeLayers
  val adsbActive = GeospatialLayerType.ADSB_TRAFFIC in activeLayers
  var showFeedControls by remember { mutableStateOf(true) }
  var showSatellitePicker by remember { mutableStateOf(!dopplerActive && !adsbActive) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    // 1. Selected Aircraft Tap-to-Inspect Card
    AnimatedVisibility(
      visible = selectedTrack != null,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      selectedTrack?.let { track ->
        AircraftInspectorCard(
          track = track,
          palette = palette,
          onCenterOnTrack = { onCenterOnTrack(track) },
          onDismiss = onDismissSelectedTrack,
        )
      }
    }

    // 2. Inline Satellite, Doppler Radar & Live Air Traffic Control Pill
    AnimatedVisibility(
      visible = (satelliteActive || dopplerActive || adsbActive) && selectedTrack == null,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Surface(
        color = palette.hudSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.5f)),
        tonalElevation = 4.dp,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("map_live_feeds_control_card"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          // Header strip showing live Satellite, Doppler & ADS-B summary + collapse toggle
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .weight(1f)
                .clickable { showFeedControls = !showFeedControls }
                .padding(vertical = 2.dp),
            ) {
              val anyFailed = (satelliteActive && satelliteFeedStatus is MapFeedLoadStatus.Failed) ||
                (dopplerActive && dopplerFeedStatus is MapFeedLoadStatus.Failed) ||
                (adsbActive && adsbStatusNote?.contains("offline", ignoreCase = true) == true)
              val anyLoading = isLoadingAdsb ||
                (satelliteActive && satelliteFeedStatus is MapFeedLoadStatus.Loading) ||
                (dopplerActive && dopplerFeedStatus is MapFeedLoadStatus.Loading)
              val statusDotColor = when {
                anyFailed -> AlertCritical
                anyLoading -> AlertWarning
                else -> AlertNormal
              }
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(statusDotColor),
              )
              val summaryParts = buildList {
                if (satelliteActive) {
                  val satTag = when (val st = satelliteFeedStatus) {
                    is MapFeedLoadStatus.Loading -> "…"
                    is MapFeedLoadStatus.Loaded -> if (st.fallbackTier > 0) " (Fallback)" else ""
                    is MapFeedLoadStatus.Failed -> " (Retry)"
                  }
                  add("${selectedSatelliteLayer.shortLabel}$satTag")
                }
                if (dopplerActive) {
                  val radTag = when (val st = dopplerFeedStatus) {
                    is MapFeedLoadStatus.Loading -> "…"
                    is MapFeedLoadStatus.Loaded -> if (st.fallbackTier > 0) " (Alt)" else ""
                    is MapFeedLoadStatus.Failed -> " (Offline)"
                  }
                  add("NOAA ${selectedDopplerSite.shortLabel} ${(dopplerOpacity * 100).toInt()}%$radTag")
                }
                if (adsbActive) {
                  val timeTag = adsbLastUpdatedEpochMs?.let { formatShortTime(it) }
                  val airLabel = if (timeTag != null) "ADS-B $adsbTrackCount ($timeTag)" else "ADS-B $adsbTrackCount"
                  add(airLabel)
                }
              }
              Text(
                text = summaryParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.hudInk,
                maxLines = 1,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (satelliteActive) {
                Text(
                  text = if (showSatellitePicker) "Sat ▴" else "Sat ▾",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.legendAccent,
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                      showFeedControls = true
                      showSatellitePicker = !showSatellitePicker
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("map_sat_source_toggle"),
                )
              }
              Text(
                text = if (showFeedControls) "Hide" else "Controls",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.legendAccent,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { showFeedControls = !showFeedControls }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
                  .testTag("map_feed_controls_toggle"),
              )
            }
          }

          AnimatedVisibility(visible = showFeedControls) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              if (satelliteActive && showSatellitePicker) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_satellite_controls_panel"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    SatelliteImageryLayer.entries.forEach { satLayer ->
                      FilterChip(
                        selected = satLayer == selectedSatelliteLayer,
                        onClick = { onSelectSatelliteLayer(satLayer) },
                        label = {
                          Text(
                            text = satLayer.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                          )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                          selectedContainerColor = palette.legendAccent,
                          selectedLabelColor = palette.canvasBackground,
                        ),
                        modifier = Modifier.testTag("map_sat_layer_${satLayer.id}"),
                      )
                    }
                  }
                  IconButton(
                    onClick = onRefreshSatellite,
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("map_satellite_refresh_button"),
                  ) {
                    if (satelliteFeedStatus is MapFeedLoadStatus.Loading) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = palette.legendAccent,
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh satellite imagery layer",
                        tint = palette.legendAccent,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
                if (dopplerActive || adsbActive) {
                  HorizontalDivider(color = palette.legendAccent.copy(alpha = 0.22f))
                }
              }

              if (dopplerActive) {
                Column(
                  modifier = Modifier.testTag("map_doppler_controls_panel"),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      HawaiiDopplerUrlBuilder.RadarSite.entries.forEach { site ->
                        val isSelected = site == selectedDopplerSite
                        FilterChip(
                          selected = isSelected,
                          onClick = { onSelectDopplerSite(site) },
                          label = {
                            Text(
                              text = site.shortLabel,
                              style = MaterialTheme.typography.labelSmall,
                            )
                          },
                          colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.legendAccent,
                            selectedLabelColor = palette.canvasBackground,
                          ),
                          modifier = Modifier.testTag("map_doppler_site_${site.id.lowercase(Locale.US)}"),
                        )
                      }
                    }
                    IconButton(
                      onClick = onRefreshDoppler,
                      modifier = Modifier
                        .size(48.dp)
                        .testTag("map_doppler_refresh_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh NOAA Doppler radar",
                        tint = palette.legendAccent,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "Radar ${(dopplerOpacity * 100).toInt()}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.hudInk,
                      modifier = Modifier.width(68.dp),
                    )
                    Slider(
                      value = dopplerOpacity,
                      onValueChange = onChangeDopplerOpacity,
                      valueRange = 0.2f..0.95f,
                      colors = SliderDefaults.colors(
                        thumbColor = palette.legendAccent,
                        activeTrackColor = palette.legendAccent,
                      ),
                      modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .testTag("map_doppler_opacity_slider"),
                    )
                  }
                }
              }

              if (dopplerActive && adsbActive) {
                HorizontalDivider(color = palette.legendAccent.copy(alpha = 0.22f))
              }

              if (adsbActive) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_adsb_controls_panel"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isLoadingAdsb) {
                        "Polling OpenSky live air traffic..."
                      } else {
                        adsbStatusNote ?: "$adsbTrackCount live aircraft · Tap any aircraft icon to inspect"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.hudInk,
                    )
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = if (adsbAutoRefreshEnabled) {
                        palette.legendAccent.copy(alpha = 0.22f)
                      } else {
                        palette.gridLine.copy(alpha = 0.25f)
                      },
                      border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleAdsbAutoRefresh)
                        .testTag("map_adsb_autorefresh_toggle"),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                      ) {
                        Icon(
                          imageVector = if (adsbAutoRefreshEnabled) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                          contentDescription = "Toggle ADS-B 20 second auto refresh",
                          tint = palette.hudInk,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = if (adsbAutoRefreshEnabled) "Auto 20s" else "Paused",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = palette.hudInk,
                        )
                      }
                    }
                    IconButton(
                      onClick = onRefreshAdsb,
                      enabled = !isLoadingAdsb,
                      modifier = Modifier
                        .size(48.dp)
                        .testTag("map_adsb_refresh_button"),
                    ) {
                      if (isLoadingAdsb) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(16.dp),
                          strokeWidth = 2.dp,
                          color = palette.legendAccent,
                        )
                      } else {
                        Icon(
                          imageVector = Icons.Filled.Refresh,
                          contentDescription = "Refresh live OpenSky air traffic",
                          tint = palette.legendAccent,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // 3. Persistent Bottom Quick-Toggle Layer Dock
    Surface(
      color = palette.hudSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("map_quick_layer_dock"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DockLayerChip(
          label = baseLayer.shortLabel,
          icon = Icons.Filled.Map,
          selected = true,
          palette = palette,
          onClick = onCycleBaseLayer,
          testTagName = "dock_base_layer_cycle",
        )
        DockLayerChip(
          label = "Doppler",
          icon = Icons.Filled.Radar,
          selected = dopplerActive,
          palette = palette,
          onClick = { onToggleLayer(GeospatialLayerType.DOPPLER_RADAR) },
          testTagName = "dock_toggle_doppler",
        )
        DockLayerChip(
          label = if (adsbTrackCount > 0) "Air ($adsbTrackCount)" else "Air Traffic",
          icon = Icons.Filled.AirplanemodeActive,
          selected = adsbActive,
          palette = palette,
          onClick = { onToggleLayer(GeospatialLayerType.ADSB_TRAFFIC) },
          testTagName = "dock_toggle_adsb",
        )
        DockLayerChip(
          label = "Airspace",
          icon = Icons.Filled.Security,
          selected = GeospatialLayerType.AIRSPACE_ZONES in activeLayers,
          palette = palette,
          onClick = { onToggleLayer(GeospatialLayerType.AIRSPACE_ZONES) },
          testTagName = "dock_toggle_airspace",
        )
        DockLayerChip(
          label = "3D DEM",
          icon = Icons.Filled.Terrain,
          selected = GeospatialLayerType.TERRAIN_3D_HEATMAP in activeLayers,
          palette = palette,
          onClick = { onToggleLayer(GeospatialLayerType.TERRAIN_3D_HEATMAP) },
          testTagName = "dock_toggle_terrain",
        )
        DockLayerChip(
          label = "Geofences",
          icon = Icons.Filled.FilterTiltShift,
          selected = GeospatialLayerType.GEOFENCES in activeLayers,
          palette = palette,
          onClick = { onToggleLayer(GeospatialLayerType.GEOFENCES) },
          testTagName = "dock_toggle_geofences",
        )
        DockLayerChip(
          label = "Cams",
          icon = Icons.Filled.Videocam,
          selected = GeospatialLayerType.WEBCAM_MARKERS in activeLayers,
          palette = palette,
          onClick = { onToggleLayer(GeospatialLayerType.WEBCAM_MARKERS) },
          testTagName = "dock_toggle_webcams",
        )
        DockLayerChip(
          label = "All Layers",
          icon = Icons.Filled.Layers,
          selected = false,
          palette = palette,
          onClick = onOpenAllLayersDrawer,
          testTagName = "dock_open_all_layers",
        )
      }
    }
  }
}

@Composable
private fun DockLayerChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  palette: MapVisualPalette,
  onClick: () -> Unit,
  testTagName: String,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) palette.legendAccent else Color.Transparent,
    border = BorderStroke(
      width = 1.dp,
      color = if (selected) palette.legendAccent else palette.hudInk.copy(alpha = 0.25f),
    ),
    modifier = Modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag(testTagName),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) palette.canvasBackground else palette.hudInk,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) palette.canvasBackground else palette.hudInk,
      )
    }
  }
}

/**
 * Tap-to-inspect telemetry card for a live OpenSky ADS-B aircraft selected on the map.
 */
@Composable
fun AircraftInspectorCard(
  track: AdsbTrack,
  palette: MapVisualPalette,
  onCenterOnTrack: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = palette.hudSurface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, palette.adsbMarker),
    tonalElevation = 6.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("map_aircraft_inspector_card"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(palette.adsbMarker.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AirplanemodeActive,
              contentDescription = null,
              tint = palette.adsbMarker,
              modifier = Modifier
                .size(20.dp)
                .rotate(track.headingDeg.toFloat()),
            )
          }
          Column {
            Text(
              text = track.callsign.ifBlank { track.icao24.uppercase(Locale.US) },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = palette.hudInk,
              modifier = Modifier.testTag("inspector_aircraft_callsign"),
            )
            Text(
              text = "ICAO24 ${track.icao24.uppercase(Locale.US)} · Live OpenSky ADS-B",
              style = MaterialTheme.typography.labelSmall,
              color = palette.legendAccent,
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("inspector_close_aircraft_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close aircraft details",
            tint = palette.hudInk,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TelemetryStatBlock(
          label = "ALTITUDE",
          value = String.format(Locale.US, "%,d ft", track.altitudeFeet),
          palette = palette,
        )
        TelemetryStatBlock(
          label = "SPEED",
          value = String.format(Locale.US, "%.0f kts", track.velocityKnots),
          palette = palette,
        )
        TelemetryStatBlock(
          label = "HEADING",
          value = String.format(Locale.US, "%03d°", track.headingDeg.toInt().coerceIn(0, 359)),
          palette = palette,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = String.format(Locale.US, "Pos %.4f° N, %.4f° W", track.latitude, -track.longitude),
          style = MaterialTheme.typography.labelSmall,
          color = palette.hudInk.copy(alpha = 0.8f),
        )
        Button(
          onClick = onCenterOnTrack,
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.legendAccent,
            contentColor = palette.canvasBackground,
          ),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("inspector_center_aircraft_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.CenterFocusStrong,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Center", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun TelemetryStatBlock(
  label: String,
  value: String,
  palette: MapVisualPalette,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = palette.hudInk.copy(alpha = 0.65f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = palette.hudInk,
    )
  }
}

private fun formatShortTime(epochMs: Long): String {
  val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
  return sdf.format(Date(epochMs))
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BaseMapLayerType
import com.example.model.DopplerRadarProduct
import com.example.model.GeospatialLayerType
import com.example.model.HawaiiNexradSite
import com.example.model.MapVisualPalette
import com.example.model.NexradProductCode
import com.example.model.OperationalQuadPane
import com.example.model.QuadPaneCameraAndLayerState
import com.example.model.tagSuffix
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.SatelliteImageryLayer
import java.util.Locale

/**
 * Compact top HUD control strip shown in 4-Pane Quad Command View.
 * Provides one-tap Sync Lock (independent vs. linked cameras across panes) and Reset 4 Panes.
 */
@Composable
fun QuadCommandSyncBar(
  syncLocked: Boolean,
  palette: MapVisualPalette,
  onToggleSyncLock: () -> Unit,
  onResetAllPanes: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = palette.hudSurface.copy(alpha = 0.94f),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
    tonalElevation = 4.dp,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 1.dp)
      .testTag("quad_command_sync_bar"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = if (syncLocked) palette.legendAccent else palette.canvasBackground.copy(alpha = 0.55f),
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, palette.legendAccent),
        modifier = Modifier
          .heightIn(min = 34.dp)
          .clip(RoundedCornerShape(9.dp))
          .clickable(role = Role.Switch, onClick = onToggleSyncLock)
          .testTag("quad_sync_lock_toggle"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = if (syncLocked) Icons.Filled.Link else Icons.Filled.LinkOff,
            contentDescription = if (syncLocked) "Unlock quad camera sync" else "Lock quad camera sync across panes",
            tint = if (syncLocked) palette.canvasBackground else palette.legendAccent,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (syncLocked) {
              stringResource(R.string.quad_sync_locked_label)
            } else {
              stringResource(R.string.quad_independent_label)
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (syncLocked) palette.canvasBackground else palette.hudInk,
          )
        }
      }

      Surface(
        color = palette.canvasBackground.copy(alpha = 0.5f),
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, palette.hudInk.copy(alpha = 0.3f)),
        modifier = Modifier
          .heightIn(min = 34.dp)
          .clip(RoundedCornerShape(9.dp))
          .clickable(role = Role.Button, onClick = onResetAllPanes)
          .testTag("quad_reset_all_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Reset all four quadrants to domain presets",
            tint = palette.hudInk,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = stringResource(R.string.quad_reset_all_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.hudInk,
          )
        }
      }

      Text(
        text = if (syncLocked) {
          "Cameras linked · Per-pane layers independent"
        } else {
          "Pan, pinch & customize layers per pane"
        },
        style = MaterialTheme.typography.labelSmall,
        color = palette.hudInk.copy(alpha = 0.8f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Compact corner zoom (+ / -) and per-pane Layers button rail anchored cleanly inside each
 * quadrant of the Quad Command View without colliding with the top HUD or bottom-left title pill.
 */
@Composable
fun QuadPaneCornerControls(
  pane: OperationalQuadPane,
  paneState: QuadPaneCameraAndLayerState,
  palette: MapVisualPalette,
  accentColor: Color,
  onZoomIn: () -> Unit,
  onZoomOut: () -> Unit,
  onOpenLayers: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val suffix = pane.tagSuffix()
  Surface(
    color = palette.hudSurface.copy(alpha = 0.92f),
    shape = RoundedCornerShape(9.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
    tonalElevation = 4.dp,
    modifier = modifier.testTag("quad_controls_$suffix"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(1.dp),
      modifier = Modifier.padding(2.dp),
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(6.dp))
          .clickable(role = Role.Button, onClick = onZoomOut)
          .testTag("quad_zoom_out_$suffix"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Remove,
          contentDescription = "Zoom out ${pane.title}",
          tint = palette.hudInk,
          modifier = Modifier.size(16.dp),
        )
      }
      Box(
        modifier = Modifier
          .size(width = 1.dp, height = 18.dp)
          .background(palette.hudInk.copy(alpha = 0.18f)),
      )
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(6.dp))
          .clickable(role = Role.Button, onClick = onZoomIn)
          .testTag("quad_zoom_in_$suffix"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Zoom in ${pane.title}",
          tint = palette.hudInk,
          modifier = Modifier.size(16.dp),
        )
      }
      Box(
        modifier = Modifier
          .size(width = 1.dp, height = 18.dp)
          .background(palette.hudInk.copy(alpha = 0.18f)),
      )
      Row(
        modifier = Modifier
          .heightIn(min = 30.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(accentColor.copy(alpha = 0.18f))
          .clickable(role = Role.Button, onClick = onOpenLayers)
          .padding(horizontal = 6.dp, vertical = 4.dp)
          .testTag("quad_layers_$suffix"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Layers,
          contentDescription = "Configure layers for ${pane.title}",
          tint = accentColor,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = paneState.activeOverlayCount.toString(),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp),
          fontWeight = FontWeight.ExtraBold,
          color = palette.hudInk,
          modifier = Modifier.testTag("quad_layer_count_$suffix"),
        )
      }
    }
  }
}

/**
 * Per-pane Layer & Base Map Configurator Dialog scoped exclusively to one quadrant
 * of the Quad Command View.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuadPaneLayerConfigDialog(
  paneState: QuadPaneCameraAndLayerState,
  onSelectBaseLayer: (BaseMapLayerType) -> Unit,
  onToggleLayer: (GeospatialLayerType) -> Unit,
  onSelectSatelliteLayer: (SatelliteImageryLayer) -> Unit,
  onSelectGoesBand: (NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) -> Unit,
  onSetUseMerged24h: (Boolean) -> Unit,
  onSelectDopplerProduct: (DopplerRadarProduct) -> Unit,
  onSelectNexradProduct: (NexradProductCode) -> Unit,
  onToggleNexradSite: (HawaiiNexradSite) -> Unit,
  onToggleTraffic: () -> Unit,
  onToggleEmergencyNodes: () -> Unit,
  onToggleAirports: () -> Unit,
  onToggleNwsAlerts: () -> Unit,
  onToggleGoAkamaiCameras: () -> Unit,
  onSyncOthersHere: () -> Unit,
  onResetPanePreset: () -> Unit,
  onDismiss: () -> Unit,
) {
  val pane = paneState.pane
  val suffix = pane.tagSuffix()

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("quad_pane_layer_dialog"),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "${pane.title} · Layers",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = String.format(
            Locale.US,
            "%.4f°, %.4f° · z%.1f · %s",
            paneState.centerLat,
            paneState.centerLon,
            paneState.zoomLevel,
            paneState.baseLayer.shortLabel,
          ),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Quick Pane Actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onSyncOthersHere,
            modifier = Modifier
              .weight(1f)
              .testTag("quad_dialog_sync_others_$suffix"),
          ) {
            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
              text = stringResource(R.string.quad_sync_others_here_label),
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 4.dp),
            )
          }
          OutlinedButton(
            onClick = onResetPanePreset,
            modifier = Modifier
              .weight(1f)
              .testTag("quad_dialog_reset_pane_$suffix"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
              text = stringResource(R.string.quad_reset_pane_label),
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 4.dp),
            )
          }
        }

        HorizontalDivider()

        // 1. Base Map Selector
        Text("Base Map (This Pane Only)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          BaseMapLayerType.entries.forEach { base ->
            FilterChip(
              selected = paneState.baseLayer == base,
              onClick = { onSelectBaseLayer(base) },
              label = { Text(base.shortLabel) },
              modifier = Modifier.testTag("quad_dialog_base_${base.name.lowercase(Locale.US)}"),
            )
          }
        }

        HorizontalDivider()

        // 2. Multi-Agency Operational Feeds
        Text("Operational Feeds", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          FilterChip(
            selected = paneState.trafficEnabled,
            onClick = onToggleTraffic,
            label = { Text("HDOT Traffic") },
            modifier = Modifier.testTag("quad_dialog_toggle_traffic"),
          )
          FilterChip(
            selected = paneState.showGoAkamaiCameras,
            onClick = onToggleGoAkamaiCameras,
            label = { Text("GoAkamai Cams") },
            modifier = Modifier.testTag("quad_dialog_toggle_cameras"),
          )
          FilterChip(
            selected = paneState.showNwsAlerts,
            onClick = onToggleNwsAlerts,
            label = { Text("NWS Alerts") },
            modifier = Modifier.testTag("quad_dialog_toggle_nws_alerts"),
          )
          FilterChip(
            selected = paneState.showEmergencyNodes,
            onClick = onToggleEmergencyNodes,
            label = { Text("Civil Defense / Shelters") },
            modifier = Modifier.testTag("quad_dialog_toggle_emergency"),
          )
          FilterChip(
            selected = paneState.showAirports,
            onClick = onToggleAirports,
            label = { Text("Airport Ops") },
            modifier = Modifier.testTag("quad_dialog_toggle_airports"),
          )
        }

        HorizontalDivider()

        // 3. Geospatial Overlays
        Text("Tactical Overlays", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          GeospatialLayerType.entries.forEach { layer ->
            val enabled = layer in paneState.activeLayers
            FilterChip(
              selected = enabled,
              onClick = { onToggleLayer(layer) },
              label = { Text(layer.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              modifier = Modifier.testTag("quad_dialog_layer_${layer.name.lowercase(Locale.US)}"),
            )
          }
        }

        HorizontalDivider()

        // 4. Satellite Imagery Source
        Text("Satellite Feed & GOES-18 Band", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "NOAA 24h Merged GeoColor",
            style = MaterialTheme.typography.bodySmall,
          )
          Switch(
            checked = paneState.useMerged24hSatellite,
            onCheckedChange = onSetUseMerged24h,
            modifier = Modifier.testTag("quad_dialog_merged_24h"),
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SatelliteImageryLayer.entries.forEach { sat ->
            FilterChip(
              selected = paneState.selectedSatelliteLayer == sat && !paneState.useMerged24hSatellite,
              onClick = { onSelectSatelliteLayer(sat) },
              label = { Text(sat.shortLabel) },
              modifier = Modifier.testTag("quad_dialog_sat_${sat.name.lowercase(Locale.US)}"),
            )
          }
        }
        if (paneState.selectedSatelliteLayer.isNoaaGoes && !paneState.useMerged24hSatellite) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.entries.forEach { band ->
              FilterChip(
                selected = paneState.selectedGoesBand == band,
                onClick = { onSelectGoesBand(band) },
                label = { Text(band.shortLabel) },
                modifier = Modifier.testTag("quad_dialog_goes_${band.name.lowercase(Locale.US)}"),
              )
            }
          }
        }

        HorizontalDivider()

        // 5. Hawaii NEXRAD Sites & Doppler Product
        Text("NEXRAD Radar Sites & Product", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          HawaiiNexradSite.allOrdered.forEach { site ->
            FilterChip(
              selected = site in paneState.nexradEnabledSites,
              onClick = { onToggleNexradSite(site) },
              label = { Text(site.icao) },
              modifier = Modifier.testTag("quad_dialog_nexrad_${site.icao.lowercase(Locale.US)}"),
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          NexradProductCode.entries.forEach { prod ->
            FilterChip(
              selected = paneState.nexradProductCode == prod,
              onClick = { onSelectNexradProduct(prod) },
              label = { Text(prod.shortLabel) },
              modifier = Modifier.testTag("quad_dialog_nexrad_prod_${prod.code.lowercase(Locale.US)}"),
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          DopplerRadarProduct.entries.forEach { prod ->
            FilterChip(
              selected = paneState.selectedDopplerProduct == prod,
              onClick = { onSelectDopplerProduct(prod) },
              label = { Text(prod.shortLabel) },
              modifier = Modifier.testTag("quad_dialog_doppler_${prod.id.lowercase(Locale.US)}"),
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("quad_dialog_close_button"),
      ) {
        Text(stringResource(R.string.quad_pane_layers_close))
      }
    },
  )
}

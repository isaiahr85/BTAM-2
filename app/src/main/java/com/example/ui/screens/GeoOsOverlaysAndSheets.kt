package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.CopilotUiState
import com.example.ai.GeoOsCopilotResponse
import com.example.watch.WatchConvergencePoint
import com.example.model.AirspaceAltitudeBand
import com.example.model.BaseMapLayerType
import com.example.model.GeoOsReferenceCatalog
import com.example.model.GeospatialLayerType
import com.example.model.LayerCategory
import com.example.model.LodResolutionTier
import com.example.model.TemporalFilterWindow
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.SatelliteImageryLayer
import com.example.security.VaultOperationStatus
import com.example.tools.GeofenceAlertState
import com.example.tools.GeofenceAlertStatus
import com.example.tools.OfflineCacheStats
import com.example.ui.theme.AlertCaution
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertInfo
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.util.Locale

fun DrawScope.drawTerrainHeatmapAndObstacles(
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
  pxPerDeg: Float,
  lodTier: LodResolutionTier,
) {
  // 3D Elevation Heatmap & Directional Hillshade Rings around Hawaiʻi Volcano Summits
  val peaks = listOf(
    Triple(19.8207, -155.4681, 0.24), // Mauna Kea
    Triple(19.4721, -155.5922, 0.28), // Mauna Loa
    Triple(19.4069, -155.2834, 0.14), // Kīlauea
  )
  val rings = when (lodTier) {
    LodResolutionTier.LOW -> 2
    LodResolutionTier.MEDIUM -> 4
    LodResolutionTier.MAXIMUM -> 6
  }
  val heatPalette = listOf(
    Color(0xFF00D26A),
    Color(0xFFFFE600),
    Color(0xFFFFAA00),
    Color(0xFFFF5722),
    Color(0xFFFF0000),
    Color(0xFFE0F7FA),
  )

  peaks.forEach { (lat, lon, spanDeg) ->
    val center = project(lat, lon)
    if (!isInFrustum(center, 360f)) return@forEach
    val maxR = (spanDeg * pxPerDeg).toFloat().coerceAtLeast(24f)
    // Mountain directional hillshade shadow (SE offset)
    drawCircle(
      color = Color.Black.copy(alpha = 0.22f),
      radius = maxR * 0.92f,
      center = Offset(center.x + maxR * 0.14f, center.y + maxR * 0.12f),
    )
    for (rIdx in 0 until rings) {
      val frac = 1f - (rIdx.toFloat() / rings)
      val ringColor = heatPalette[rIdx.coerceAtMost(heatPalette.lastIndex)]
      drawCircle(
        color = ringColor.copy(alpha = 0.14f),
        radius = maxR * frac,
        center = center,
      )
      drawCircle(
        color = ringColor.copy(alpha = 0.55f),
        radius = maxR * frac,
        center = center,
        style = Stroke(width = 1.4f),
      )
    }
  }

  // Vertical Obstacles (Peaks, Towers, Masts, Utility Spans)
  GeoOsReferenceCatalog.obstacles.forEach { obs ->
    val pt = project(obs.latitude, obs.longitude)
    if (!isInFrustum(pt, 120f)) return@forEach
    val tri = Path().apply {
      moveTo(pt.x, pt.y - 9f)
      lineTo(pt.x + 8f, pt.y + 6f)
      lineTo(pt.x - 8f, pt.y + 6f)
      close()
    }
    val obsColor = if (obs.elevationFeetMsl >= 5000) AlertCritical else AlertWarning
    drawPath(tri, color = obsColor.copy(alpha = 0.35f))
    drawPath(tri, color = obsColor, style = Stroke(width = 2f))
  }
}

fun DrawScope.drawMissionAndGeofenceLayers(
  activeLayers: Set<GeospatialLayerType>,
  geofenceAlerts: List<GeofenceAlertStatus>,
  watchConvergences: List<WatchConvergencePoint>,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
  pxPerDeg: Float,
) {
  // 1. Geofence Alert Perimeters
  if (GeospatialLayerType.GEOFENCES in activeLayers) {
    geofenceAlerts.forEach { alert ->
      val pt = project(alert.zone.centerLat, alert.zone.centerLon)
      if (!isInFrustum(pt, 320f)) return@forEach
      val rPx = ((alert.zone.radiusKm / 111.32) * pxPerDeg).toFloat().coerceAtLeast(18f)
      val strokeColor = when (alert.state) {
        GeofenceAlertState.BREACHED -> AlertCritical
        GeofenceAlertState.PROXIMITY -> AlertWarning
        GeofenceAlertState.CLEAR -> AlertCaution.copy(alpha = 0.65f)
      }
      drawCircle(strokeColor.copy(alpha = if (alert.state == GeofenceAlertState.BREACHED) 0.24f else 0.10f), rPx, pt)
      drawCircle(strokeColor, rPx, pt, style = Stroke(width = if (alert.state == GeofenceAlertState.BREACHED) 3.2f else 1.8f))
    }
  }

  // 2. Lightning Cells
  if (GeospatialLayerType.LIGHTNING_CELLS in activeLayers) {
    GeoOsReferenceCatalog.lightningCells.forEach { cell ->
      val pt = project(cell.latitude, cell.longitude)
      if (!isInFrustum(pt, 120f)) return@forEach
      val bolt = Path().apply {
        moveTo(pt.x + 2f, pt.y - 10f)
        lineTo(pt.x - 5f, pt.y + 1f)
        lineTo(pt.x + 1f, pt.y + 1f)
        lineTo(pt.x - 3f, pt.y + 11f)
        lineTo(pt.x + 6f, pt.y - 2f)
        lineTo(pt.x, pt.y - 2f)
        close()
      }
      drawPath(bolt, color = AlertCaution)
    }
  }

  // 3. Mission Layers (SAR, Emergency, Utilities, Drone Corridors, Hazards)
  GeoOsReferenceCatalog.missionFeatures.forEach { node ->
    if (node.layer !in activeLayers) return@forEach
    val pt = project(node.latitude, node.longitude)
    if (!isInFrustum(pt, 140f)) return@forEach
    val color = when (node.layer) {
      GeospatialLayerType.MISSION_SAR -> AlertWarning
      GeospatialLayerType.MISSION_EMERGENCY -> AlertCritical
      GeospatialLayerType.MISSION_UTILITIES -> AlertCaution
      GeospatialLayerType.MISSION_DRONE_CORRIDORS -> AlertInfo
      GeospatialLayerType.MISSION_HAZARDS -> Color(0xFFFF5722)
      else -> AlertNormal
    }
    drawCircle(color.copy(alpha = 0.25f), radius = 14f, center = pt)
    drawCircle(color, radius = 6f, center = pt)
    drawCircle(Color.White, radius = 6f, center = pt, style = Stroke(width = 1.2f))
  }

  // 4. Multi-Agency Watch Spatiotemporal Convergence Points
  watchConvergences.forEach { cp ->
    val pt = project(cp.latitude, cp.longitude)
    if (!isInFrustum(pt, 180f)) return@forEach
    drawCircle(Color(0xFFE040FB).copy(alpha = 0.24f), radius = 22f, center = pt)
    drawCircle(Color(0xFFE040FB), radius = 22f, center = pt, style = Stroke(width = 2.4f))
    drawCircle(Color(0xFFE040FB), radius = 5f, center = pt)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeoOsControlDrawerDialog(
  baseLayer: BaseMapLayerType,
  activeLayers: Set<GeospatialLayerType>,
  altitudeBand: AirspaceAltitudeBand,
  temporalWindow: TemporalFilterWindow,
  geofenceAlerts: List<GeofenceAlertStatus>,
  cacheStats: OfflineCacheStats,
  vaultStatus: VaultOperationStatus?,
  onSelectBaseLayer: (BaseMapLayerType) -> Unit,
  onToggleLayer: (GeospatialLayerType) -> Unit,
  onSelectAltitudeBand: (AirspaceAltitudeBand) -> Unit,
  onSelectTemporalWindow: (TemporalFilterWindow) -> Unit,
  onPrefetchTiles: () -> Unit,
  onSaveVault: () -> Unit,
  onRestoreVault: () -> Unit,
  onDismiss: () -> Unit,
  selectedSatelliteLayer: SatelliteImageryLayer = SatelliteImageryLayer.VIIRS_SNPP,
  onSelectSatelliteLayer: (SatelliteImageryLayer) -> Unit = {},
  selectedDopplerSite: HawaiiDopplerUrlBuilder.RadarSite = HawaiiDopplerUrlBuilder.RadarSite.MRMS_HAWAII,
  dopplerOpacity: Float = 0.62f,
  adsbTrackCount: Int = 0,
  adsbAutoRefreshEnabled: Boolean = true,
  onSelectDopplerSite: (HawaiiDopplerUrlBuilder.RadarSite) -> Unit = {},
  onChangeDopplerOpacity: (Float) -> Unit = {},
  onRefreshDoppler: () -> Unit = {},
  onToggleAdsbAutoRefresh: () -> Unit = {},
  onRefreshAdsb: () -> Unit = {},
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("GeoOS Layer, Cache & Vault Control") },
    text = {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .testTag("geoos_control_drawer_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Base Map Layer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BaseMapLayerType.entries.forEach { base ->
            FilterChip(
              selected = baseLayer == base,
              onClick = { onSelectBaseLayer(base) },
              label = { Text(base.shortLabel, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("base_layer_${base.name.lowercase(Locale.US)}"),
            )
          }
        }

        Text("Satellite Source (NASA GIBS / NOAA GOES-18)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SatelliteImageryLayer.entries.forEach { sat ->
            FilterChip(
              selected = selectedSatelliteLayer == sat,
              onClick = { onSelectSatelliteLayer(sat) },
              label = { Text(sat.shortLabel, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("drawer_sat_layer_${sat.id}"),
            )
          }
        }

        LayerCategory.entries.forEach { cat ->
          Text(cat.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GeospatialLayerType.entries.filter { it.category == cat }.forEach { layer ->
              FilterChip(
                selected = layer in activeLayers,
                onClick = { onToggleLayer(layer) },
                label = { Text(layer.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("drawer_layer_${layer.name.lowercase(Locale.US)}"),
              )
            }
          }
        }

        HorizontalDivider()

        // NOAA Doppler Radar Site & Opacity Settings
        Text("NOAA Hawaiʻi Doppler Radar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          HawaiiDopplerUrlBuilder.RadarSite.entries.forEach { site ->
            FilterChip(
              selected = selectedDopplerSite == site,
              onClick = { onSelectDopplerSite(site) },
              label = { Text(site.shortLabel, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Text(
          text = "Radar Opacity: ${(dopplerOpacity * 100).toInt()}%",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
          value = dopplerOpacity,
          onValueChange = onChangeDopplerOpacity,
          valueRange = 0.2f..0.95f,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onRefreshDoppler) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Refresh Radar")
          }
          OutlinedButton(onClick = onRefreshAdsb) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Poll ADS-B ($adsbTrackCount)")
          }
        }
        FilterChip(
          selected = adsbAutoRefreshEnabled,
          onClick = onToggleAdsbAutoRefresh,
          label = {
            Text(
              if (adsbAutoRefreshEnabled) "Live ADS-B Auto-Refresh: ON (20s)" else "Live ADS-B Auto-Refresh: Paused",
              style = MaterialTheme.typography.labelSmall,
            )
          },
        )

        HorizontalDivider()

        Text("Altitude Band & Temporal Filter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AirspaceAltitudeBand.entries.forEach { band ->
            FilterChip(
              selected = altitudeBand == band,
              onClick = { onSelectAltitudeBand(band) },
              label = { Text(band.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TemporalFilterWindow.entries.forEach { win ->
            FilterChip(
              selected = temporalWindow == win,
              onClick = { onSelectTemporalWindow(win) },
              label = { Text(win.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        HorizontalDivider()

        // Predictive Offline Tile Cache
        Text("Predictive Offline Tile Cache", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(
          text = "${cacheStats.lastPrefetchNote} (${cacheStats.cachedTileCount} tiles · ${cacheStats.estimatedKb} KB)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = onPrefetchTiles,
          enabled = !cacheStats.isPrefetching,
          modifier = Modifier.testTag("geoos_prefetch_tiles_button"),
        ) {
          Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (cacheStats.isPrefetching) "Prefetching Corridor..." else "Prefetch Heading & Route Tiles")
        }

        // Local Geofence Telemetry
        Text("Local Geofence Perimeter Monitor", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        geofenceAlerts.forEach { alert ->
          val badgeColor = when (alert.state) {
            GeofenceAlertState.BREACHED -> MaterialTheme.colorScheme.error
            GeofenceAlertState.PROXIMITY -> MaterialTheme.colorScheme.tertiary
            GeofenceAlertState.CLEAR -> MaterialTheme.colorScheme.primary
          }
          Text(
            text = String.format(
              Locale.US,
              "[%s] %s · %.1f km",
              alert.state.label,
              alert.zone.name,
              alert.distanceKm,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = badgeColor,
          )
        }

        HorizontalDivider()

        // Hardware-Backed Encrypted Snapshot Vault
        Text("Encrypted GeoOS Vault (AES-256-GCM)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        vaultStatus?.let { st ->
          Text(
            text = st.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onSaveVault,
            modifier = Modifier.testTag("geoos_vault_save_button"),
          ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Save Vault")
          }
          OutlinedButton(
            onClick = onRestoreVault,
            modifier = Modifier.testTag("geoos_vault_restore_button"),
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Restore")
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeoOsCopilotSheet(
  copilotState: CopilotUiState,
  onSubmitPrompt: (String) -> Unit,
  onApplyRecommendation: (GeoOsCopilotResponse) -> Unit,
  onDismiss: () -> Unit,
) {
  var promptText by remember { mutableStateOf("") }
  val quickPrompts = remember {
    listOf(
      "Show weather within 50 miles",
      "Highlight restricted airspace",
      "Plot alternate route around storm",
      "Display satellite imagery from last 24 hours",
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("GeoOS AI Tactical Copilot")
      }
    },
    text = {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .testTag("geoos_copilot_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          "Issue natural-language geospatial commands or correlate airspace, weather, terrain, and geofence alerts via Gemini.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          quickPrompts.forEach { preset ->
            AssistChip(
              onClick = {
                promptText = preset
                onSubmitPrompt(preset)
              },
              label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        OutlinedTextField(
          value = promptText,
          onValueChange = { promptText = it },
          label = { Text("Command or Correlation Query") },
          maxLines = 3,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("copilot_prompt_input"),
        )

        Button(
          onClick = { if (promptText.isNotBlank()) onSubmitPrompt(promptText.trim()) },
          enabled = promptText.isNotBlank() && copilotState !is CopilotUiState.Streaming,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("copilot_submit_button"),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (copilotState is CopilotUiState.Streaming) "Streaming Gemini..." else "Run Tactical Copilot")
        }

        when (copilotState) {
          CopilotUiState.Idle -> Unit
          is CopilotUiState.Streaming -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text(
                "${copilotState.statusLabel} (${copilotState.receivedChars} chars)",
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
          is CopilotUiState.Error -> {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = copilotState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          is CopilotUiState.Success -> {
            val res = copilotState.response
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  "Briefing (${res.modelUsed})",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
                Text(res.summary, style = MaterialTheme.typography.bodySmall)
                if (res.correlatedAlerts.isNotEmpty()) {
                  Text("Correlated Alerts:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                  res.correlatedAlerts.forEach { alert ->
                    Text("• $alert", style = MaterialTheme.typography.bodySmall)
                  }
                }
                if (res.recommendedEnableLayers.isNotEmpty() || res.recommendedBaseLayer != null || res.alternateWaypoints.isNotEmpty()) {
                  Button(
                    onClick = { onApplyRecommendation(res) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("copilot_apply_button"),
                  ) {
                    Text("Apply Recommendations to Map")
                  }
                }
              }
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

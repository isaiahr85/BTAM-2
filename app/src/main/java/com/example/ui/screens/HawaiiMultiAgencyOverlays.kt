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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdsbProviderMode
import com.example.model.AttributionReliability
import com.example.model.BigIslandDistrict
import com.example.model.CameraHealthStatus
import com.example.model.CrossLayerCorrelation
import com.example.model.DopplerRadarProduct
import com.example.model.EmergencyOverlayCategory
import com.example.model.GoAkamaiCameraNode
import com.example.model.GoAkamaiOverlayCategory
import com.example.model.HawaiiCountyJurisdiction
import com.example.model.HdotOverlayCategory
import com.example.model.IncidentSeverity
import com.example.model.LayerAttribution
import com.example.model.MapSplitMode
import com.example.model.MapVisualPalette
import com.example.model.ProviderHealthTelemetry
import com.example.model.TrafficColorScheme
import com.example.model.TrafficLayerConfig
import com.example.model.TrafficProviderMode
import com.example.model.TrafficSeverityThreshold
import com.example.model.WeatherAutomationRuleId
import com.example.model.WeatherForecastLayer
import com.example.model.WebhookPipelineStage
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.ui.ForensicUiState
import com.example.ui.components.ResilientMapAsyncImage
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.util.Locale

/**
 * Compact Hawaii Island Operations District Rail + One-Tap Quad Command & Ops Center triggers.
 */
@Composable
fun BigIslandOperationsRail(
  selectedDistrict: BigIslandDistrict,
  splitMode: MapSplitMode,
  alertCount: Int,
  correlationCount: Int,
  palette: MapVisualPalette,
  onSelectDistrict: (BigIslandDistrict) -> Unit,
  onActivateOpsMode: () -> Unit,
  onToggleQuadCommand: () -> Unit,
  onOpenOpsDeck: () -> Unit,
  onOpenCameraWall: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 10.dp, vertical = 1.dp)
      .testTag("big_island_operations_rail"),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // One-tap Quad Operational Command toggle
    val isQuad = splitMode == MapSplitMode.QUAD_TACTICAL
    Surface(
      color = if (isQuad) palette.legendAccent else palette.hudSurface,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, palette.legendAccent),
      modifier = Modifier
        .heightIn(min = 32.dp)
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onToggleQuadCommand)
        .testTag("map_quad_command_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.GridView,
          contentDescription = "Toggle Quad Operational Command View",
          tint = if (isQuad) palette.canvasBackground else palette.legendAccent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (isQuad) "Single Map" else "Quad View",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (isQuad) palette.canvasBackground else palette.hudInk,
        )
      }
    }

    // One-tap Hawaii Island Operations Mode preset
    Surface(
      color = palette.hudSurface,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, AlertNormal.copy(alpha = 0.75f)),
      modifier = Modifier
        .heightIn(min = 38.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onActivateOpsMode)
        .testTag("map_hawaii_ops_preset_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Bolt,
          contentDescription = "Activate Hawaii Island Operations Mode",
          tint = AlertNormal,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = "HI Ops",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = palette.hudInk,
        )
      }
    }

    // Multi-Agency Ops, Webhooks & Cross-Layer Correlation Deck trigger
    Surface(
      color = if (alertCount > 0) AlertCritical.copy(alpha = 0.22f) else palette.hudSurface,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, if (alertCount > 0) AlertCritical else palette.legendAccent.copy(alpha = 0.65f)),
      modifier = Modifier
        .heightIn(min = 38.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onOpenOpsDeck)
        .testTag("map_multi_agency_ops_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Hub,
          contentDescription = "Open multi-agency rules, traffic and correlation deck",
          tint = if (alertCount > 0) AlertCritical else palette.legendAccent,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = "Ops · $alertCount Alerts · $correlationCount Corr",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = palette.hudInk,
        )
      }
    }

    // GoAkamai Camera Wall shortcut
    Surface(
      color = palette.hudSurface,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
      modifier = Modifier
        .heightIn(min = 38.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onOpenCameraWall)
        .testTag("map_camera_wall_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Videocam,
          contentDescription = "Open GoAkamai camera wall",
          tint = palette.legendAccent,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = "Cams",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = palette.hudInk,
        )
      }
    }

    // Big Island District Quick-Jump Chips
    BigIslandDistrict.entries.forEach { district ->
      val active = selectedDistrict == district
      Surface(
        color = if (active) palette.legendAccent else palette.hudSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
          1.dp,
          if (active) palette.legendAccent else palette.hudInk.copy(alpha = 0.2f),
        ),
        modifier = Modifier
          .heightIn(min = 38.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { onSelectDistrict(district) }
          .testTag("district_chip_${district.id}"),
      ) {
        Text(
          text = district.shortLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          color = if (active) palette.canvasBackground else palette.hudInk,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
      }
    }
  }
}

/**
 * Compact live Source Attribution Ticker displayed across the map HUD.
 * Tapping opens the complete per-layer Source Attribution & Feed Health Inspector.
 */
@Composable
fun SourceAttributionTicker(
  attributions: List<LayerAttribution>,
  palette: MapVisualPalette,
  onOpenInspector: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hdot = attributions.firstOrNull { it.layerId == "hdot_transportation" }
  val nws = attributions.firstOrNull { it.layerId == "nws_alerts_hi" }
  val headline = buildString {
    if (hdot != null) {
      append("Source: ${hdot.sourceAgency} · ${hdot.layerName} · ${hdot.reliability.label}")
    }
    if (nws != null) {
      if (isNotEmpty()) append("  |  ")
      append("Source: ${nws.sourceAgency} · ${nws.updatedSummary} · ${nws.reliability.label}")
    }
  }.ifBlank { "Multi-Agency Sources: HDOT · GoAkamai · NWS · NOAA GOES-18 · FAA" }

  Surface(
    color = palette.hudSurface.copy(alpha = 0.85f),
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.35f)),
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .clickable(onClick = onOpenInspector)
      .testTag("map_source_attribution_ticker"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.VerifiedUser,
        contentDescription = "Inspect data source attribution and health",
        tint = AlertNormal,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = headline,
        style = MaterialTheme.typography.labelSmall,
        color = palette.hudInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "${attributions.size} Feeds",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = palette.legendAccent,
      )
    }
  }
}

/**
 * Map-linked GoAkamai & Hawaii Traffic Camera Popup displaying live snapshot,
 * camera health badge, last update timestamp, corridor metadata, and Camera Wall jump.
 */
@Composable
fun GoAkamaiCameraPopupCard(
  camera: GoAkamaiCameraNode,
  palette: MapVisualPalette,
  onJumpToCameraWall: () -> Unit,
  onCenterOnCamera: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var retryNonce by remember(camera.id) { mutableIntStateOf(0) }
  val healthColor = when (camera.healthStatus) {
    CameraHealthStatus.HEALTHY -> AlertNormal
    CameraHealthStatus.STALE -> AlertWarning
    CameraHealthStatus.OFFLINE -> AlertCritical
  }

  Surface(
    color = palette.hudSurface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, palette.legendAccent),
    tonalElevation = 6.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("goakamai_camera_popup_card"),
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
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(healthColor),
            )
            Text(
              text = camera.name,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = palette.hudInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("camera_popup_title"),
            )
          }
          Text(
            text = "${camera.corridor} · ${camera.district.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.legendAccent,
          )
        }
        IconButton(
          onClick = { retryNonce++ },
          modifier = Modifier.size(40.dp).testTag("camera_popup_refresh_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = "Refresh camera image", tint = palette.legendAccent)
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(40.dp).testTag("camera_popup_close_button"),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Close camera popup", tint = palette.hudInk)
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(145.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF0A1420)),
      ) {
        ResilientMapAsyncImage(
          urls = listOf(camera.imageUrl, camera.fallbackImageUrl),
          contentDescription = "Live feed from ${camera.name}",
          contentScale = ContentScale.Crop,
          retryNonce = retryNonce,
          modifier = Modifier.fillMaxWidth().height(145.dp),
        )
        Surface(
          color = Color(0xCC0B1520),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
        ) {
          Text(
            text = "${camera.healthStatus.label} · Updated ${camera.lastUpdatedLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Text(
        text = "${camera.trafficSummary} · Source: ${camera.provider} (Refresh ${camera.refreshIntervalSec}s)",
        style = MaterialTheme.typography.labelSmall,
        color = palette.hudInk.copy(alpha = 0.85f),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onCenterOnCamera,
          modifier = Modifier.weight(1f).testTag("camera_popup_focus_button"),
        ) {
          Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Focus")
        }
        Button(
          onClick = onJumpToCameraWall,
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.legendAccent,
            contentColor = palette.canvasBackground,
          ),
          modifier = Modifier.weight(1.3f).testTag("camera_popup_jump_panel_button"),
        ) {
          Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(5.dp))
          Text("Camera Panel")
        }
      }
    }
  }
}

/**
 * Full GoAkamai & Hawaii Corridor Camera Wall Dialog.
 */
@Composable
fun GoAkamaiCameraWallDialog(
  cameras: List<GoAkamaiCameraNode>,
  onSelectCameraOnMap: (GoAkamaiCameraNode) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("goakamai_camera_wall_dialog"),
    title = {
      Column {
        Text("GoAkamai & Hawaiʻi Corridor Cameras", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          "Source: GoAkamai / HDOT / USGS HVO / FAA WeatherCams · Refresh 15s–180s",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        cameras.forEach { cam ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                onSelectCameraOnMap(cam)
                onDismiss()
              }
              .testTag("camera_wall_item_${cam.id}"),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(cam.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                  text = cam.healthStatus.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (cam.healthStatus == CameraHealthStatus.HEALTHY) AlertNormal else AlertWarning,
                )
              }
              Text(
                text = "${cam.corridor} · ${cam.district.displayName} · Updated ${cam.lastUpdatedLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = cam.trafficSummary,
                style = MaterialTheme.typography.bodySmall,
              )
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

/**
 * Full Source Attribution & Feed Reliability Health Inspector Dialog.
 */
@Composable
fun SourceAttributionHealthDialog(
  attributions: List<LayerAttribution>,
  onRefreshAll: () -> Unit,
  onDismiss: () -> Unit,
  providerHealthList: List<ProviderHealthTelemetry> = emptyList(),
  isProbingHealth: Boolean = false,
  onRunLiveHealthProbe: () -> Unit = onRefreshAll,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("source_attribution_health_dialog"),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("API Health & HST Attribution Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "Official endpoints, 0-100 health scores, latency, rate limits & HST timestamps",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = onRefreshAll, modifier = Modifier.testTag("attribution_refresh_all_button")) {
          Icon(Icons.Filled.Refresh, contentDescription = "Refresh all agency feeds")
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 480.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OfficialApiHealthSummaryHeader(
          providers = providerHealthList,
          isProbing = isProbingHealth,
          onRunLiveProbe = onRunLiveHealthProbe,
        )
        Text(
          text = "Operational Map Layer Provenance",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        attributions.forEach { attr ->
          val relColor = when (attr.reliability) {
            AttributionReliability.HEALTHY -> AlertNormal
            AttributionReliability.ACTIVE -> MaterialTheme.colorScheme.primary
            AttributionReliability.DEGRADED -> AlertWarning
            AttributionReliability.OFFLINE -> AlertCritical
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, relColor.copy(alpha = 0.45f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("attribution_card_${attr.layerId}"),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Source: ${attr.sourceAgency}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                Surface(
                  color = relColor.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = attr.reliability.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = relColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text("Layer: ${attr.layerName}", style = MaterialTheme.typography.bodySmall)
              Text(
                text = "Provider: ${attr.providerName} · ${attr.updatedSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Refresh: ${attr.refreshFrequency} · Latency: ${attr.latencyMs}ms · Priority: ${attr.priority}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
        OfficialApiHealthProviderList(providers = providerHealthList)
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}

/**
 * Tabbed Multi-Agency Operational Control Deck:
 * 0: Cross-Layer Correlations
 * 1: Weather Webhooks & 3 Automation Rules
 * 2: HDOT / GoAkamai & Traffic Intelligence Controls
 * 3: Emergency Management, Doppler Products, GOES-18 Bands & Forecasts
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiAgencyOpsDeckDialog(
  uiState: ForensicUiState,
  onFocusCoordinates: (Double, Double, Float) -> Unit,
  onSelectCamera: (String) -> Unit,
  onToggleRule: (WeatherAutomationRuleId) -> Unit,
  onTriggerRuleDrill: (WeatherAutomationRuleId) -> Unit,
  onToggleHdotCategory: (HdotOverlayCategory) -> Unit,
  onToggleGoAkamaiCategory: (GoAkamaiOverlayCategory) -> Unit,
  onToggleEmergencyCategory: (EmergencyOverlayCategory) -> Unit,
  onUpdateTrafficConfig: (TrafficLayerConfig) -> Unit,
  onSelectDopplerProduct: (DopplerRadarProduct) -> Unit,
  onSelectForecastLayer: (WeatherForecastLayer) -> Unit,
  onSelectGoesBand: (NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) -> Unit,
  onRefreshMultiAgency: () -> Unit,
  onOpenSecretManager: () -> Unit,
  onDismiss: () -> Unit,
  onSelectCountyJurisdiction: (HawaiiCountyJurisdiction) -> Unit = {},
  onToggleCountyGisLayer: (String) -> Unit = {},
  onSelectAdsbProviderMode: (AdsbProviderMode) -> Unit = {},
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Correlations", "Webhooks", "Traffic/HDOT", "EM & Weather", "GIS / FEMA")

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("multi_agency_ops_deck_dialog"),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Hawaiʻi Multi-Agency Ops Deck", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              "HDOT · GoAkamai · NWS · NEXRAD · County GIS · FEMA",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(onClick = onRefreshMultiAgency, modifier = Modifier.testTag("ops_deck_refresh_button")) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh multi-agency feeds")
          }
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          tabs.forEachIndexed { idx, label ->
            FilterChip(
              selected = selectedTab == idx,
              onClick = { selectedTab = idx },
              label = { Text(label, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("ops_deck_tab_$idx"),
            )
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (selectedTab) {
          0 -> CorrelationsTabContent(
            correlations = uiState.correlations,
            onFocusCoordinates = { lat, lon ->
              onFocusCoordinates(lat, lon, 11.8f)
              onDismiss()
            },
            onSelectCamera = { camId ->
              onSelectCamera(camId)
              onDismiss()
            },
          )
          1 -> WeatherWebhooksTabContent(
            uiState = uiState,
            onToggleRule = onToggleRule,
            onTriggerRuleDrill = { rule ->
              onTriggerRuleDrill(rule)
              onDismiss()
            },
            onOpenSecretManager = {
              onDismiss()
              onOpenSecretManager()
            },
          )
          2 -> TrafficAndHdotTabContent(
            uiState = uiState,
            onToggleHdotCategory = onToggleHdotCategory,
            onToggleGoAkamaiCategory = onToggleGoAkamaiCategory,
            onUpdateTrafficConfig = onUpdateTrafficConfig,
            onOpenSecretManager = {
              onDismiss()
              onOpenSecretManager()
            },
          )
          3 -> EmergencyAndWeatherTabContent(
            uiState = uiState,
            onToggleEmergencyCategory = onToggleEmergencyCategory,
            onSelectDopplerProduct = onSelectDopplerProduct,
            onSelectForecastLayer = onSelectForecastLayer,
            onSelectGoesBand = onSelectGoesBand,
          )
          else -> CountyGisAndFemaOpsSection(
            selectedJurisdiction = uiState.selectedCountyJurisdiction,
            countyLayers = uiState.countyGisLayers,
            femaDisasters = uiState.femaDisasters,
            nwsGridpoint = uiState.nwsGridpointSummary,
            adsbProviderMode = uiState.adsbProviderMode,
            hasAdsbExchangeKey = uiState.secretVaultState.hasAdsbExchangeApiKey,
            onSelectJurisdiction = onSelectCountyJurisdiction,
            onToggleCountyLayer = onToggleCountyGisLayer,
            onSelectAdsbProviderMode = onSelectAdsbProviderMode,
            onOpenSecretManager = {
              onDismiss()
              onOpenSecretManager()
            },
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun CorrelationsTabContent(
  correlations: List<CrossLayerCorrelation>,
  onFocusCoordinates: (Double, Double) -> Unit,
  onSelectCamera: (String) -> Unit,
) {
  Text(
    "Cross-Layer Correlation Engine (Transport × Weather × Aviation × Emergency)",
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
  )
  correlations.forEach { corr ->
    val badgeColor = when (corr.severity) {
      IncidentSeverity.CRITICAL -> AlertCritical
      IncidentSeverity.HIGH -> AlertWarning
      else -> AlertNormal
    }
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("correlation_card_${corr.id}"),
    ) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(corr.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
          Text(corr.severity.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = badgeColor)
        }
        Text(
          text = corr.domains.joinToString(" × ") { it.shortLabel } + " · ${corr.district.displayName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(corr.summary, style = MaterialTheme.typography.bodySmall)
        Text(
          text = "Action: ${corr.recommendedAction}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { onFocusCoordinates(corr.focusLat, corr.focusLon) },
            modifier = Modifier.testTag("correlation_focus_${corr.id}"),
          ) {
            Text("Focus Map", style = MaterialTheme.typography.labelSmall)
          }
          corr.linkedCameraId?.let { camId ->
            OutlinedButton(
              onClick = { onSelectCamera(camId) },
              modifier = Modifier.testTag("correlation_cam_${corr.id}"),
            ) {
              Text("Open Cam", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WeatherWebhooksTabContent(
  uiState: ForensicUiState,
  onToggleRule: (WeatherAutomationRuleId) -> Unit,
  onTriggerRuleDrill: (WeatherAutomationRuleId) -> Unit,
  onOpenSecretManager: () -> Unit,
) {
  // 8-Step Webhook Architecture Summary
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("8-Step Weather Webhook Pipeline", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(
          text = if (uiState.secretVaultState.hasWeatherWebhookUrl) "Relay Armed" else "Local Log",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (uiState.secretVaultState.hasWeatherWebhookUrl) AlertNormal else AlertWarning,
        )
      }
      Text(
        text = WebhookPipelineStage.entries.joinToString(" → ") { "${it.order}.${it.label}" },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = onOpenSecretManager,
        modifier = Modifier.testTag("ops_configure_weather_webhook_button"),
      ) {
        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text("Configure Custom Webhook URL in Vault", style = MaterialTheme.typography.labelSmall)
      }
    }
  }

  Text("Event-Driven Weather Automation Rules", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  WeatherAutomationRuleId.entries.forEach { rule ->
    val enabled = rule in uiState.enabledWeatherRules
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("weather_rule_card_${rule.name.lowercase(Locale.US)}"),
    ) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(rule.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
          Switch(
            checked = enabled,
            onCheckedChange = { onToggleRule(rule) },
            modifier = Modifier.testTag("weather_rule_switch_${rule.name.lowercase(Locale.US)}"),
          )
        }
        Text(rule.triggerSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(rule.actionsSummary, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(
          onClick = { onTriggerRuleDrill(rule) },
          modifier = Modifier.testTag("weather_rule_drill_${rule.name.lowercase(Locale.US)}"),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Run Rule Verification Drill", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }

  if (uiState.webhookEventLogs.isNotEmpty()) {
    Text("Recent Webhook Event Log (${uiState.webhookEventLogs.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    uiState.webhookEventLogs.take(5).forEach { log ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("webhook_log_${log.id}"),
      ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text("${log.eventTitle} · ${log.timestampHst}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Text("8/8 Stages · ${log.outboundWebhookStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
          Text(log.executedActions.joinToString(" · "), style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrafficAndHdotTabContent(
  uiState: ForensicUiState,
  onToggleHdotCategory: (HdotOverlayCategory) -> Unit,
  onToggleGoAkamaiCategory: (GoAkamaiOverlayCategory) -> Unit,
  onUpdateTrafficConfig: (TrafficLayerConfig) -> Unit,
  onOpenSecretManager: () -> Unit,
) {
  val cfg = uiState.trafficConfig
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("traffic_layer_controls_card"),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Commercial & Corridor Traffic Layer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          Text(
            text = "Active Mode: ${cfg.providerMode.label}",
            style = MaterialTheme.typography.labelSmall,
            color = if (cfg.providerMode == TrafficProviderMode.GOOGLE_TRAFFIC_ENHANCED) AlertNormal else MaterialTheme.colorScheme.primary,
          )
        }
        Switch(
          checked = cfg.enabled,
          onCheckedChange = { onUpdateTrafficConfig(cfg.copy(enabled = it)) },
          modifier = Modifier.testTag("traffic_layer_master_switch"),
        )
      }

      Text("Opacity: ${(cfg.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
      Slider(
        value = cfg.opacity,
        onValueChange = { onUpdateTrafficConfig(cfg.copy(opacity = it)) },
        valueRange = 0.2f..1.0f,
        modifier = Modifier.testTag("traffic_opacity_slider"),
      )

      Text(
        text = if (cfg.historicalReplayMinutesAgo == 0) "Historical Replay: Live Now" else "Historical Replay: -${cfg.historicalReplayMinutesAgo} min",
        style = MaterialTheme.typography.labelSmall,
      )
      Slider(
        value = cfg.historicalReplayMinutesAgo.toFloat(),
        onValueChange = { onUpdateTrafficConfig(cfg.copy(historicalReplayMinutesAgo = it.toInt())) },
        valueRange = 0f..180f,
        modifier = Modifier.testTag("traffic_replay_slider"),
      )

      Text("Color Scheme", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TrafficColorScheme.entries.forEach { scheme ->
          FilterChip(
            selected = cfg.colorScheme == scheme,
            onClick = { onUpdateTrafficConfig(cfg.copy(colorScheme = scheme)) },
            label = { Text(scheme.label, style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.testTag("traffic_scheme_${scheme.name.lowercase(Locale.US)}"),
          )
        }
      }

      Text("Severity Threshold & Update Cadence", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TrafficSeverityThreshold.entries.forEach { thr ->
          FilterChip(
            selected = cfg.severityThreshold == thr,
            onClick = { onUpdateTrafficConfig(cfg.copy(severityThreshold = thr)) },
            label = { Text(thr.label, style = MaterialTheme.typography.labelSmall) },
          )
        }
        listOf(60, 120, 300).forEach { sec ->
          FilterChip(
            selected = cfg.updateFrequencySec == sec,
            onClick = { onUpdateTrafficConfig(cfg.copy(updateFrequencySec = sec)) },
            label = { Text("${sec / 60}m", style = MaterialTheme.typography.labelSmall) },
          )
        }
      }

      Text("Traffic Analytics Overlays", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilterChip(
          selected = cfg.showLiveTrafficFlow,
          onClick = { onUpdateTrafficConfig(cfg.copy(showLiveTrafficFlow = !cfg.showLiveTrafficFlow)) },
          label = { Text("Live Flow", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
          selected = cfg.showCongestionMapping,
          onClick = { onUpdateTrafficConfig(cfg.copy(showCongestionMapping = !cfg.showCongestionMapping)) },
          label = { Text("Congestion", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
          selected = cfg.showRouteDelayEstimation,
          onClick = { onUpdateTrafficConfig(cfg.copy(showRouteDelayEstimation = !cfg.showRouteDelayEstimation)) },
          label = { Text("Route Delay", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
          selected = cfg.showSpeedHeatmaps,
          onClick = { onUpdateTrafficConfig(cfg.copy(showSpeedHeatmaps = !cfg.showSpeedHeatmaps)) },
          label = { Text("Speed Heatmap", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
          selected = cfg.showAccidentIndicators,
          onClick = { onUpdateTrafficConfig(cfg.copy(showAccidentIndicators = !cfg.showAccidentIndicators)) },
          label = { Text("Accidents", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
          selected = cfg.showTravelTimeAnalysis,
          onClick = { onUpdateTrafficConfig(cfg.copy(showTravelTimeAnalysis = !cfg.showTravelTimeAnalysis)) },
          label = { Text("Travel Time", style = MaterialTheme.typography.labelSmall) },
        )
      }

      OutlinedButton(
        onClick = onOpenSecretManager,
        modifier = Modifier.testTag("traffic_optional_maps_key_button"),
      ) {
        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          if (uiState.secretVaultState.hasGoogleMapsApiKey) "Google Maps Key Active (Manage)" else "Add Optional Google Maps Key",
          style = MaterialTheme.typography.labelSmall,
        )
      }
    }
  }

  Text("HDOT Transportation Overlays (11 Categories)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    HdotOverlayCategory.entries.forEach { cat ->
      FilterChip(
        selected = cat in uiState.activeHdotCategories,
        onClick = { onToggleHdotCategory(cat) },
        label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("hdot_cat_${cat.name.lowercase(Locale.US)}"),
      )
    }
  }

  Text("GoAkamai Overlays (6 Categories)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    GoAkamaiOverlayCategory.entries.forEach { cat ->
      FilterChip(
        selected = cat in uiState.activeGoAkamaiCategories,
        onClick = { onToggleGoAkamaiCategory(cat) },
        label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("goakamai_cat_${cat.name.lowercase(Locale.US)}"),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmergencyAndWeatherTabContent(
  uiState: ForensicUiState,
  onToggleEmergencyCategory: (EmergencyOverlayCategory) -> Unit,
  onSelectDopplerProduct: (DopplerRadarProduct) -> Unit,
  onSelectForecastLayer: (WeatherForecastLayer) -> Unit,
  onSelectGoesBand: (NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) -> Unit,
) {
  Text("Emergency Management Layers (HI-EMA / County)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    EmergencyOverlayCategory.entries.forEach { cat ->
      FilterChip(
        selected = cat in uiState.activeEmergencyCategories,
        onClick = { onToggleEmergencyCategory(cat) },
        label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("em_cat_${cat.name.lowercase(Locale.US)}"),
      )
    }
  }

  HorizontalDivider()
  Text("Smart Doppler Radar Products", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    DopplerRadarProduct.entries.forEach { prod ->
      FilterChip(
        selected = uiState.selectedDopplerProduct == prod,
        onClick = { onSelectDopplerProduct(prod) },
        label = { Text(prod.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("doppler_prod_${prod.id}"),
      )
    }
  }

  HorizontalDivider()
  Text("NOAA / NWS Forecast Layers", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    WeatherForecastLayer.entries.forEach { fcst ->
      FilterChip(
        selected = uiState.selectedForecastLayer == fcst,
        onClick = { onSelectForecastLayer(fcst) },
        label = { Text(fcst.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("forecast_layer_${fcst.id}"),
      )
    }
  }

  HorizontalDivider()
  Text("NOAA GOES-18 Satellite Channels", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.entries.forEach { band ->
      FilterChip(
        selected = uiState.selectedGoesBand == band,
        onClick = { onSelectGoesBand(band) },
        label = { Text(band.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("ops_goes_band_${band.id}"),
      )
    }
  }
}

package com.example.ui.screens

import android.graphics.Paint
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdsbProviderMode
import com.example.model.AdsbTrack
import com.example.model.AggregateSystemHealth
import com.example.model.CountyGisOperationalLayer
import com.example.model.FemaDisasterSummary
import com.example.model.HawaiiCountyJurisdiction
import com.example.model.HawaiiNexradSite
import com.example.model.MapVisualPalette
import com.example.model.NexradProductCode
import com.example.model.NexradRadarUiState
import com.example.model.NexradRelativeTimeStep
import com.example.model.NexradStormAttribute
import com.example.model.NwsGridpointSummary
import com.example.model.ProviderHealthStatus
import com.example.model.ProviderHealthTelemetry
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Compact 4-Site Hawaii NEXRAD Radar Control Bar (PHWA, PHKM, PHMO, PHKI)
 * with live NWS station health dots, IEM RIDGE product selector, and 5-minute time-scrubber + loop playback.
 */
@Composable
fun HawaiiNexrad4SiteControlBar(
  nexradState: NexradRadarUiState,
  palette: MapVisualPalette,
  onToggleSite: (HawaiiNexradSite) -> Unit,
  onSelectProduct: (NexradProductCode) -> Unit,
  onSelectTimeStep: (NexradRelativeTimeStep) -> Unit,
  onToggleLoopPlay: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val steps = NexradRelativeTimeStep.entries
  val currentIdx = steps.indexOf(nexradState.selectedTimeStep).coerceAtLeast(0)

  Surface(
    color = palette.hudSurface.copy(alpha = 0.94f),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = 0.55f)),
    tonalElevation = 4.dp,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 1.dp)
      .testTag("nexrad_4site_control_bar"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 3.dp),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Radar,
        contentDescription = "Hawaii 4-Site NEXRAD Controls",
        tint = palette.legendAccent,
        modifier = Modifier.size(15.dp),
      )
      HawaiiNexradSite.allOrdered.forEach { site ->
        val enabled = site in nexradState.enabledSites
        val st = nexradState.stationStatuses[site]?.status ?: ProviderHealthStatus.OPERATIONAL
        val dotColor = when (st) {
          ProviderHealthStatus.OPERATIONAL -> AlertNormal
          ProviderHealthStatus.DEGRADED -> AlertWarning
          ProviderHealthStatus.OUTAGE -> AlertCritical
          ProviderHealthStatus.UNKNOWN -> palette.hudInk.copy(alpha = 0.5f)
        }
        Surface(
          color = if (enabled) palette.legendAccent.copy(alpha = 0.24f) else Color.Transparent,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(
            width = 1.dp,
            color = if (enabled) palette.legendAccent else palette.hudInk.copy(alpha = 0.25f),
          ),
          modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggleSite(site) }
            .testTag("nexrad_site_${site.icao.lowercase(Locale.US)}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
            )
            Text(
              text = site.icao,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
              color = palette.hudInk,
            )
          }
        }
      }

      NexradProductCode.entries.forEach { product ->
        val active = nexradState.selectedProduct == product
        Surface(
          color = if (active) palette.legendAccent else palette.canvasBackground.copy(alpha = 0.5f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, palette.legendAccent.copy(alpha = if (active) 1f else 0.35f)),
          modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onSelectProduct(product) }
            .testTag("nexrad_product_${product.code.lowercase(Locale.US)}"),
        ) {
          Text(
            text = product.code,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) palette.canvasBackground else palette.hudInk,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
          )
        }
      }

      IconButton(
        onClick = onToggleLoopPlay,
        modifier = Modifier
          .size(34.dp)
          .testTag("nexrad_loop_play_button"),
      ) {
        Icon(
          imageVector = if (nexradState.isLoopPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (nexradState.isLoopPlaying) "Pause NEXRAD radar loop" else "Play NEXRAD 5-minute radar loop",
          tint = palette.legendAccent,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = "${nexradState.selectedProduct.code} · ${nexradState.selectedTimeStep.shortLabel}",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = palette.legendAccent,
        modifier = Modifier.testTag("nexrad_time_step_label"),
      )
      Slider(
        value = currentIdx.toFloat(),
        onValueChange = { raw ->
          val idx = raw.roundToInt().coerceIn(0, steps.lastIndex)
          onSelectTimeStep(steps[idx])
        },
        valueRange = 0f..steps.lastIndex.toFloat(),
        steps = (steps.size - 2).coerceAtLeast(0),
        colors = SliderDefaults.colors(
          thumbColor = palette.legendAccent,
          activeTrackColor = palette.legendAccent,
        ),
        modifier = Modifier
          .width(120.dp)
          .height(26.dp)
          .testTag("nexrad_time_scrubber"),
      )
      if (nexradState.fallbackToGoesIrActive) {
        Surface(
          color = AlertWarning.copy(alpha = 0.25f),
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(1.dp, AlertWarning),
          modifier = Modifier.testTag("nexrad_goes_ir_fallback_badge"),
        ) {
          Text(
            text = "GOES-IR Fallback",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = palette.hudInk,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

/**
 * Full Standardized API Health & Telemetry Console embedded inside the Source Attribution Dialog.
 * Displays Aggregate System Health, Live Probe trigger, per-provider 0-100 health scores,
 * latency, rate-limit status, HST timestamps, NEXRAD station IDs, and expandable JSON contracts.
 */
@Composable
fun OfficialApiHealthSummaryHeader(
  providers: List<ProviderHealthTelemetry>,
  isProbing: Boolean,
  onRunLiveProbe: () -> Unit,
) {
  if (providers.isEmpty()) return
  val aggregate = remember(providers) { AggregateSystemHealth.compute(providers) }
  val aggColor = when (aggregate.status) {
    ProviderHealthStatus.OPERATIONAL -> AlertNormal
    ProviderHealthStatus.DEGRADED -> AlertWarning
    ProviderHealthStatus.OUTAGE -> AlertCritical
    ProviderHealthStatus.UNKNOWN -> MaterialTheme.colorScheme.outline
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = aggColor.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, aggColor.copy(alpha = 0.6f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("aggregate_health_score_badge"),
  ) {
    Column(
      modifier = Modifier.padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "System API Health: ${aggregate.overallScore}/100 · ${aggregate.status.displayLabel}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = aggColor,
          )
          Text(
            text = "${aggregate.operationalCount} Op · ${aggregate.degradedCount} Deg · ${aggregate.outageCount} Out (${aggregate.totalCount} Feeds)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = Icons.Filled.CloudDone,
          contentDescription = null,
          tint = aggColor,
          modifier = Modifier.size(20.dp),
        )
      }

      Button(
        onClick = onRunLiveProbe,
        enabled = !isProbing,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 38.dp)
          .testTag("health_console_run_probe_button"),
      ) {
        if (isProbing) {
          CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(6.dp))
          Text("Probing NWS · GOES · GIS · FEMA...", style = MaterialTheme.typography.labelSmall)
        } else {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(5.dp))
          Text("Run Live Official API Health Probe", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}

@Composable
fun OfficialApiHealthProviderList(
  providers: List<ProviderHealthTelemetry>,
) {
  if (providers.isEmpty()) return
  HorizontalDivider()
  Text(
    text = "Standardized Provider Telemetry & JSON Contract",
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
  )

  providers.forEach { provider ->
    var showRawJson by remember(provider.source) { mutableStateOf(false) }
    val statusColor = when (provider.status) {
      ProviderHealthStatus.OPERATIONAL -> AlertNormal
      ProviderHealthStatus.DEGRADED -> AlertWarning
      ProviderHealthStatus.OUTAGE -> AlertCritical
      ProviderHealthStatus.UNKNOWN -> MaterialTheme.colorScheme.outline
    }
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("provider_health_card_${provider.source.lowercase(Locale.US)}"),
    ) {
      Column(
        modifier = Modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = provider.displayName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Surface(
            color = statusColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = "${provider.status.displayLabel} · ${provider.healthScore}%",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = statusColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "Layer: ${provider.layerSummary.ifBlank { provider.source }} · Updated: ${provider.hstUpdatedLabel}",
          style = MaterialTheme.typography.bodySmall,
        )
        Text(
          text = "Latency: ${provider.latencyMs}ms · Age: ${provider.dataAgeSeconds}s · Auth: ${provider.authentication.displayLabel} · Rate: ${provider.rateLimitStatus.displayLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (provider.stationIds.isNotEmpty()) {
          Text(
            text = "Stations: ${provider.stationIds.joinToString(", ")} · Product: ${provider.productCode ?: "N0B"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        if (provider.failoverActive && !provider.failoverTarget.isNullOrBlank()) {
          Text(
            text = "Failover Active → ${provider.failoverTarget}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = AlertWarning,
          )
        }
        provider.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
          Text(
            text = "Note: $err",
            style = MaterialTheme.typography.labelSmall,
            color = AlertCritical,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${provider.licenseSummary} · Cadence: ${provider.refreshCadenceLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .clickable { showRawJson = !showRawJson }
              .testTag("provider_health_json_toggle_${provider.source.lowercase(Locale.US)}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(Icons.Filled.Code, contentDescription = "Toggle standard JSON telemetry", modifier = Modifier.size(13.dp))
              Text(if (showRawJson) "Hide JSON" else "JSON", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
        if (showRawJson) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("provider_health_json_body_${provider.source.lowercase(Locale.US)}"),
          ) {
            Text(
              text = provider.toStandardHealthJson(),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              modifier = Modifier.padding(8.dp),
            )
          }
        }
      }
    }
  }
  HorizontalDivider()
}

/**
 * Official Hawaii County GIS, Statewide GIS Failover, OpenFEMA Hawaii Disasters,
 * NWS Gridpoint Forecast, and Multi-Provider ADS-B Failover Controls inside Ops Deck.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CountyGisAndFemaOpsSection(
  selectedJurisdiction: HawaiiCountyJurisdiction,
  countyLayers: List<CountyGisOperationalLayer>,
  femaDisasters: List<FemaDisasterSummary>,
  nwsGridpoint: NwsGridpointSummary?,
  adsbProviderMode: AdsbProviderMode,
  hasAdsbExchangeKey: Boolean,
  onSelectJurisdiction: (HawaiiCountyJurisdiction) -> Unit,
  onToggleCountyLayer: (String) -> Unit,
  onSelectAdsbProviderMode: (AdsbProviderMode) -> Unit,
  onOpenSecretManager: () -> Unit,
) {
  Text(
    text = "Hawaiʻi County & Statewide GIS Jurisdictions",
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
  )
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    HawaiiCountyJurisdiction.entries.forEach { jur ->
      FilterChip(
        selected = selectedJurisdiction == jur,
        onClick = { onSelectJurisdiction(jur) },
        label = { Text(jur.shortLabel, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("county_gis_jurisdiction_${jur.id}"),
      )
    }
  }

  Text(
    text = "Active Jurisdiction: ${selectedJurisdiction.displayName}",
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  countyLayers.forEach { layer ->
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(
        1.dp,
        if (layer.isUsingStateFallback) AlertWarning.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("county_gis_layer_${layer.id}"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(layer.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "${layer.attributionAgency} · ${layer.currencyLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = if (layer.isUsingStateFallback) AlertWarning else MaterialTheme.colorScheme.primary,
          )
        }
        Switch(
          checked = layer.enabled,
          onCheckedChange = { onToggleCountyLayer(layer.id) },
          modifier = Modifier.testTag("county_gis_switch_${layer.id}"),
        )
      }
    }
  }

  nwsGridpoint?.let { gp ->
    HorizontalDivider()
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("nws_gridpoint_summary_card"),
    ) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = "NWS Point Forecast (${gp.officeId} ${gp.gridX},${gp.gridY})",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${gp.shortForecast}${gp.temperatureF?.let { " · ${it}°F" } ?: ""} · Wind: ${gp.windSummary}",
          style = MaterialTheme.typography.bodySmall,
        )
        Text(
          text = "Updated ${gp.updatedHst} · api.weather.gov/points",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }

  HorizontalDivider()
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("fema_disasters_section"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = "FEMA OpenFEMA Hawaiʻi Disaster Declarations (${femaDisasters.size})",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
    if (femaDisasters.isEmpty()) {
      Text(
        text = "Run Live Health Probe or Refresh Multi-Agency to pull latest OpenFEMA v2 Hawaii declarations.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      femaDisasters.take(4).forEach { dec ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "DR-${dec.disasterNumber} · ${dec.title}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${dec.incidentType} · ${dec.designatedArea} · ${dec.declarationDate.take(10)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  HorizontalDivider()
  Text(
    text = "ADS-B Multi-Provider Flight Tracking",
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
  )
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    AdsbProviderMode.entries.forEach { mode ->
      FilterChip(
        selected = adsbProviderMode == mode,
        onClick = { onSelectAdsbProviderMode(mode) },
        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("adsb_provider_${mode.name.lowercase(Locale.US)}"),
      )
    }
  }
  Text(
    text = if (hasAdsbExchangeKey) {
      "ADS-B Exchange API Key configured in Local Secret Vault (failover ready)."
    } else {
      "Using public OpenSky Network. Add optional ADS-B Exchange key in Secret Vault for dual-provider failover."
    },
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.clickable(onClick = onOpenSecretManager),
  )
}

/**
 * Draws the 4 Hawaii WSR-88D NEXRAD radar domes (PHWA, PHKM, PHMO, PHKI)
 * with live station status rings, plus IEM storm attribute cells & movement vectors.
 */
fun DrawScope.drawHawaiiNexradSitesAndStorms(
  nexradState: NexradRadarUiState,
  rotationDeg: Float,
  labelPaint: Paint,
  labelBgPaint: Paint,
  project: (Double, Double) -> Offset,
  isInFrustum: (Offset, Float) -> Boolean,
) {
  HawaiiNexradSite.allOrdered.forEach { site ->
    val enabled = site in nexradState.enabledSites
    val pt = project(site.latitude, site.longitude)
    if (!isInFrustum(pt, 180f)) return@forEach
    val status = nexradState.stationStatuses[site]?.status ?: ProviderHealthStatus.OPERATIONAL
    val ringColor = when {
      !enabled -> Color(0xFF64748B)
      status == ProviderHealthStatus.OPERATIONAL -> AlertNormal
      status == ProviderHealthStatus.DEGRADED -> AlertWarning
      else -> AlertCritical
    }
    drawCircle(ringColor.copy(alpha = if (enabled) 0.14f else 0.05f), radius = 22f, center = pt)
    drawCircle(ringColor, radius = 9f, center = pt, style = Stroke(width = 2.2f))
    drawCircle(ringColor, radius = 3.5f, center = pt)

    val tag = "${site.icao}${if (!enabled) " (OFF)" else ""}"
    val tw = labelPaint.measureText(tag)
    val tx = pt.x + 12f
    val ty = pt.y - 10f
    drawContext.canvas.nativeCanvas.apply {
      save()
      rotate(-rotationDeg, pt.x, pt.y)
      drawRoundRect(tx - 4f, ty - 20f, tx + tw + 6f, ty + 5f, 5f, 5f, labelBgPaint)
      drawText(tag, tx, ty, labelPaint)
      restore()
    }
  }

  // IEM Storm Attributes (Cells, dBZ, movement arrows)
  nexradState.stormAttributes.forEach { storm: NexradStormAttribute ->
    val pt = project(storm.latitude, storm.longitude)
    if (!isInFrustum(pt, 160f)) return@forEach
    val stormColor = when {
      storm.tvs != "NONE" || storm.maxDbz >= 60 -> AlertCritical
      storm.maxDbz >= 45 || storm.hailProbPct >= 30 -> AlertWarning
      else -> Color(0xFF38BDF8)
    }
    drawCircle(stormColor.copy(alpha = 0.28f), radius = 14f, center = pt)
    drawCircle(stormColor, radius = 14f, center = pt, style = Stroke(width = 2f))
    // Movement vector arrow
    if (storm.movementSpeedKt > 0) {
      val rad = Math.toRadians((storm.movementDirDeg - 90).toDouble())
      val len = (18f + storm.movementSpeedKt * 0.6f).coerceAtMost(48f)
      val end = Offset(pt.x + (cos(rad) * len).toFloat(), pt.y + (sin(rad) * len).toFloat())
      drawLine(stormColor, pt, end, strokeWidth = 2.5f, cap = StrokeCap.Round)
    }
    val cellLabel = "${storm.stormId} ${storm.maxDbz}dBZ"
    val tw = labelPaint.measureText(cellLabel)
    val tx = pt.x + 15f
    val ty = pt.y + 6f
    drawContext.canvas.nativeCanvas.apply {
      save()
      rotate(-rotationDeg, pt.x, pt.y)
      drawRoundRect(tx - 4f, ty - 20f, tx + tw + 6f, ty + 5f, 5f, 5f, labelBgPaint)
      drawText(cellLabel, tx, ty, labelPaint)
      restore()
    }
  }
}

/**
 * Draws historical ADS-B breadcrumb flight trail lines for active tracks.
 */
fun DrawScope.drawAdsbFlightTrails(
  tracks: List<AdsbTrack>,
  trailColor: Color,
  project: (Double, Double) -> Offset,
) {
  tracks.forEach { track ->
    if (track.trailPoints.size < 2) return@forEach
    val path = Path()
    track.trailPoints.forEachIndexed { idx, (lat, lon) ->
      val pt = project(lat, lon)
      if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    drawPath(path, color = trailColor.copy(alpha = 0.45f), style = Stroke(width = 2f, cap = StrokeCap.Round))
  }
}

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.OrchidlandDicmData
import com.example.model.CaseDossierRecord
import com.example.model.CaseStatus
import com.example.model.DopplerRadarProduct
import com.example.model.HawaiiNexradSite
import com.example.model.NexradProductCode
import com.example.model.OperationalDomain
import com.example.model.ThreatSector
import com.example.model.ViewportFrustumBounds
import com.example.model.WeatherForecastLayer
import com.example.network.GibsPreset
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.NasaGibsUrlBuilder
import com.example.network.NoaaGoesSatelliteUrlBuilder
import com.example.network.NoaaSatelliteMapsImageServerBuilder
import com.example.network.SatelliteImageryLayer
import com.example.ui.CasesUiState
import com.example.ui.ForensicUiState
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import com.example.ui.components.MapFeedLoadStatus
import com.example.ui.components.ResilientMapAsyncImage
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SatFeedScreen(
  forensicState: ForensicUiState,
  onSelectPreset: (GibsPreset) -> Unit,
  onUpdateDate: (String) -> Unit,
  onRefreshEonet: () -> Unit,
  onPromoteEonetToCase: (title: String, lat: Double, lon: Double, notes: String) -> Unit,
  onSelectSatelliteLayer: (SatelliteImageryLayer) -> Unit = {},
  onSelectGoesBand: (NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand) -> Unit = {},
  onResetDateToLatest: () -> Unit = { onUpdateDate("") },
  onRefreshSatellite: () -> Unit = {},
  onOpenFullScreenMap: () -> Unit = {},
  onSelectDopplerProduct: (DopplerRadarProduct) -> Unit = {},
  onSelectForecastLayer: (WeatherForecastLayer) -> Unit = {},
  onSetUseMerged24h: (Boolean) -> Unit = {},
  onSetMerged24hMinutesAgo: (Int) -> Unit = {},
  onSelectNexradProduct: (NexradProductCode) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var gibsRetryNonce by remember { mutableIntStateOf(0) }
  var goesRetryNonce by remember { mutableIntStateOf(0) }
  var gibsStatus by remember { mutableStateOf<MapFeedLoadStatus>(MapFeedLoadStatus.Loading) }
  var goesStatus by remember { mutableStateOf<MapFeedLoadStatus>(MapFeedLoadStatus.Loading) }

  val snapshotUrls = remember(
    forensicState.selectedGibsPreset,
    forensicState.selectedSatelliteLayer,
    forensicState.selectedGibsDate,
    forensicState.zoomLevel,
    forensicState.satelliteCacheBuster,
  ) {
    NasaGibsUrlBuilder.buildResilientSnapshotUrls(
      centerLat = forensicState.selectedGibsPreset.latitude,
      centerLon = forensicState.selectedGibsPreset.longitude,
      halfSpanDeg = forensicState.selectedGibsPreset.halfSpanDeg,
      layer = forensicState.selectedSatelliteLayer,
      isoDate = forensicState.selectedGibsDate,
      zoomLevel = forensicState.zoomLevel,
      cacheBuster = forensicState.satelliteCacheBuster,
    )
  }

  val goesUrls = remember(forensicState.selectedGoesBand, forensicState.satelliteCacheBuster) {
    NoaaGoesSatelliteUrlBuilder.buildResilientHawaiiSectorUrls(
      band = forensicState.selectedGoesBand,
      cacheBuster = forensicState.satelliteCacheBuster,
    )
  }
  val satAttribution = remember(forensicState.layerAttributions) {
    forensicState.layerAttributions.firstOrNull { it.domain == OperationalDomain.SATELLITE }
  }
  val weatherAttribution = remember(forensicState.layerAttributions) {
    forensicState.layerAttributions.firstOrNull { it.domain == OperationalDomain.WEATHER }
  }

  val adaptiveLayout = com.example.ui.theme.LocalAdaptiveLayout.current

  LazyColumn(
    contentPadding = PaddingValues(horizontal = adaptiveLayout.contentHorizontalPadding, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize().testTag("sat_feed_screen"),
  ) {
    item {
      MalamaSubScreenHeroHeader(
        eyebrow = "Pacific Orbital Feed",
        title = "NASA & NOAA Satellite Watch",
        subtitle = "Live NASA GIBS Earth observation swaths, NOAA GOES-18 Hawaiʻi sector imagery, and EONET hazards.",
        icon = Icons.Filled.SatelliteAlt,
        tone = IslandTone.PACIFIC,
        activeRole = forensicState.activeRole,
      )
    }
    item {
      com.example.ui.theme.AdaptiveTwoPaneLayout(
        spacing = 14.dp,
        modifier = if (adaptiveLayout.isExpanded) Modifier.testTag("sat_feed_tablet_two_pane") else Modifier,
        left = {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.testTag("sat_feed_nasa_gibs_card"),
          ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(forensicState.selectedSatelliteLayer.label, style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${forensicState.selectedSatelliteLayer.provider} · ${if (forensicState.selectedGibsDate.isBlank()) "Latest UTC Swath" else forensicState.selectedGibsDate}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  gibsRetryNonce++
                  onRefreshSatellite()
                },
                modifier = Modifier.size(48.dp).testTag("sat_feed_gibs_refresh_button"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh NASA satellite imagery")
              }
              OutlinedButton(
                onClick = onOpenFullScreenMap,
                modifier = Modifier.testTag("sat_feed_open_map_button"),
              ) {
                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Map")
              }
            }
          }

          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SatelliteImageryLayer.entries.forEach { layer ->
              FilterChip(
                selected = forensicState.selectedSatelliteLayer == layer,
                onClick = { onSelectSatelliteLayer(layer) },
                label = { Text(layer.shortLabel, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sat_feed_layer_${layer.id}"),
              )
            }
          }

          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NasaGibsUrlBuilder.presets.forEach { preset ->
              FilterChip(
                selected = forensicState.selectedGibsPreset.id == preset.id,
                onClick = { onSelectPreset(preset) },
                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sat_feed_preset_${preset.id}"),
              )
            }
          }

          if (forensicState.selectedSatelliteLayer.supportsDate) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = forensicState.selectedGibsDate,
                onValueChange = onUpdateDate,
                label = { Text("UTC Date (blank = Latest)") },
                placeholder = { Text("Latest available UTC swath") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("sat_feed_date_input"),
              )
              OutlinedButton(
                onClick = onResetDateToLatest,
                modifier = Modifier.testTag("sat_feed_latest_date_button"),
              ) {
                Text("Latest")
              }
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF0A1622)),
            contentAlignment = Alignment.Center,
          ) {
            ResilientMapAsyncImage(
              urls = snapshotUrls,
              contentDescription = "${forensicState.selectedSatelliteLayer.label} swath for ${forensicState.selectedGibsPreset.label}",
              contentScale = ContentScale.Crop,
              retryNonce = gibsRetryNonce,
              onStatusChanged = { gibsStatus = it },
              modifier = Modifier.fillMaxSize(),
            )
            when (val status = gibsStatus) {
              MapFeedLoadStatus.Loading -> {
                CircularProgressIndicator(
                  modifier = Modifier.size(28.dp),
                  color = Color.White,
                  strokeWidth = 2.5.dp,
                )
              }
              is MapFeedLoadStatus.Failed -> {
                Surface(
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "Feed unavailable (${status.message})",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    TextButton(onClick = { gibsRetryNonce++ }) {
                      Text("Retry")
                    }
                  }
                }
              }
              is MapFeedLoadStatus.Loaded -> {
                if (status.fallbackTier > 0) {
                  Surface(
                    color = Color(0xCC0D1826),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                  ) {
                    Text(
                      text = "Auto-fallback imagery active (latest clear swath)",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }
          Text(
            text = "Source: NASA EOSDIS GIBS · Adaptive LOD ${NasaGibsUrlBuilder.pixelExtentForZoom(forensicState.zoomLevel).first}px · Refresh: Daily UTC Swath · Auto-Failover Active",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
        },
        right = {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.testTag("sat_feed_noaa_goes_card"),
          ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("NOAA GOES-18 Hawaiʻi Satellite (9-Band · GOES-West)", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${forensicState.selectedGoesBand.label} · ${satAttribution?.sourceAgency ?: "NOAA NESDIS STAR"} (${satAttribution?.refreshFrequency ?: "5–10 min"} · Failover: GOES-19 / GIBS)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = {
                goesRetryNonce++
                onRefreshSatellite()
              },
              modifier = Modifier.size(48.dp).testTag("sat_feed_goes_refresh_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = "Refresh NOAA GOES-18 Hawaii sector image")
            }
          }

          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.entries.forEach { band ->
              FilterChip(
                selected = forensicState.selectedGoesBand == band,
                onClick = { onSelectGoesBand(band) },
                label = { Text(band.shortLabel, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sat_feed_goes_band_${band.id}"),
              )
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF06101B)),
            contentAlignment = Alignment.Center,
          ) {
            ResilientMapAsyncImage(
              urls = goesUrls,
              contentDescription = "NOAA GOES-18 ${forensicState.selectedGoesBand.label} Hawaii sector satellite map",
              contentScale = ContentScale.Crop,
              retryNonce = goesRetryNonce,
              onStatusChanged = { goesStatus = it },
              modifier = Modifier.fillMaxSize(),
            )
            if (forensicState.selectedGoesBand == NoaaGoesSatelliteUrlBuilder.GoesHawaiiBand.CLOUD_MOTION) {
              Surface(
                color = Color(0xCC0D1826),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
              ) {
                Text(
                  text = "GOES-18 Cloud Motion Loop · Tap Refresh for latest frame",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
            when (val status = goesStatus) {
              MapFeedLoadStatus.Loading -> {
                CircularProgressIndicator(
                  modifier = Modifier.size(28.dp),
                  color = Color.White,
                  strokeWidth = 2.5.dp,
                )
              }
              is MapFeedLoadStatus.Failed -> {
                Surface(
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "NOAA GOES feed offline",
                      style = MaterialTheme.typography.labelSmall,
                    )
                    TextButton(onClick = { goesRetryNonce++ }) {
                      Text("Retry")
                    }
                  }
                }
              }
              is MapFeedLoadStatus.Loaded -> Unit
            }
          }
          Text(
            text = "Source: NOAA / NESDIS / STAR · Satellite: GOES-18 (GOES-West) · Bands: GeoColor, Visible, IR, WV, AirMass RGB, GLM+Geo, Fire, Cloud-Top, Motion · Failover: GOES-19 / NASA GIBS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
        },
      )
    }

    item {
      val merged24hBounds = remember(forensicState.selectedGibsPreset) {
        val p = forensicState.selectedGibsPreset
        val span = p.halfSpanDeg.coerceAtLeast(1.8)
        ViewportFrustumBounds(
          minLat = (p.latitude - span).coerceAtLeast(17.5),
          maxLat = (p.latitude + span).coerceAtMost(23.5),
          minLon = (p.longitude - span).coerceAtLeast(-162.0),
          maxLon = (p.longitude + span).coerceAtMost(-153.5),
        )
      }
      val merged24hUrls = remember(merged24hBounds, forensicState.mergedSatMinutesAgo, forensicState.satelliteCacheBuster) {
        listOf(
          NoaaSatelliteMapsImageServerBuilder.buildMergedGeoColorExportUrl(
            bounds = merged24hBounds,
            width = 800,
            height = 520,
            minutesAgo = forensicState.mergedSatMinutesAgo,
          ),
          NoaaSatelliteMapsImageServerBuilder.buildGoes18StarLatestUrl("GEOCOLOR"),
        )
      }
      val hrsAgo = forensicState.mergedSatMinutesAgo / 60
      val remMin = forensicState.mergedSatMinutesAgo % 60
      val offsetText = if (forensicState.mergedSatMinutesAgo == 0) {
        "Live Latest (0m)"
      } else {
        String.format(Locale.US, "-%dh %02dm ago", hrsAgo, remMin)
      }

      com.example.ui.theme.AdaptiveTwoPaneLayout(
        spacing = 14.dp,
        left = {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.testTag("sat_feed_merged_24h_card"),
          ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("NOAA 24-Hour Merged GeoColor (ImageServer)", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "MERGEDGC_Last_24hr · Time Offset: $offsetText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Switch(
              checked = forensicState.useMerged24hSatellite,
              onCheckedChange = onSetUseMerged24h,
              modifier = Modifier.testTag("sat_feed_merged_24h_toggle"),
            )
          }

          Slider(
            value = forensicState.mergedSatMinutesAgo.toFloat(),
            onValueChange = { raw ->
              val snapped = ((raw / 15f).roundToInt() * 15).coerceIn(0, 24 * 60)
              onSetMerged24hMinutesAgo(snapped)
            },
            valueRange = 0f..(24 * 60).toFloat(),
            modifier = Modifier.testTag("sat_feed_merged_24h_slider"),
          )

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(190.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF06101B)),
            contentAlignment = Alignment.Center,
          ) {
            ResilientMapAsyncImage(
              urls = merged24hUrls,
              contentDescription = "NOAA MERGEDGC_Last_24hr rolling satellite export at $offsetText",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Text(
            text = "Source: NOAA Satellite Maps ArcGIS REST (MERGEDGC_Last_24hr) · Refresh: 10–15 min · Toggle ON to sync 24h scrub onto live map.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
        },
        right = {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.testTag("sat_feed_forecast_doppler_card"),
          ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Hawaiʻi 4-Site NEXRAD & Forecast Overlays", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Sites: ${HawaiiNexradSite.allOrdered.joinToString(" · ") { it.icao }} · ${weatherAttribution?.sourceAgency ?: "NWS / IEM RIDGE"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            OutlinedButton(
              onClick = onOpenFullScreenMap,
              modifier = Modifier.testTag("sat_feed_launch_ops_map_button"),
            ) {
              Text("View on Map")
            }
          }
          Text("IEM RIDGE Level-III NEXRAD Products", style = MaterialTheme.typography.labelMedium)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NexradProductCode.entries.forEach { prod ->
              FilterChip(
                selected = forensicState.nexradState.selectedProduct == prod,
                onClick = { onSelectNexradProduct(prod) },
                label = { Text(prod.shortLabel, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sat_feed_nexrad_${prod.code.lowercase(Locale.US)}"),
              )
            }
          }
          Text("Doppler Products", style = MaterialTheme.typography.labelMedium)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DopplerRadarProduct.entries.forEach { prod ->
              FilterChip(
                selected = forensicState.selectedDopplerProduct == prod,
                onClick = { onSelectDopplerProduct(prod) },
                label = { Text(prod.shortLabel, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sat_feed_doppler_${prod.id}"),
              )
            }
          }
          Text("NOAA Forecast Layers", style = MaterialTheme.typography.labelMedium)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            WeatherForecastLayer.entries.forEach { layer ->
              FilterChip(
                selected = forensicState.selectedForecastLayer == layer,
                onClick = { onSelectForecastLayer(layer) },
                label = { Text(layer.shortLabel, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sat_feed_forecast_${layer.id}"),
              )
            }
          }
        }
      }
        },
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("NASA EONET Live Hazards", style = MaterialTheme.typography.titleMedium)
        Button(
          onClick = onRefreshEonet,
          enabled = !forensicState.isLoadingEonet,
          modifier = Modifier.testTag("fetch_eonet_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (forensicState.isLoadingEonet) "Syncing..." else "Refresh EONET")
        }
      }
      forensicState.eonetError?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }
    }

    if (forensicState.eonetEvents.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text(
            text = "Tap Refresh EONET to fetch active Point & Polygon global hazard events.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      item {
        com.example.ui.theme.AdaptiveCardGrid(
          items = forensicState.eonetEvents,
          columns = adaptiveLayout.gridColumnCount,
          horizontalSpacing = 12.dp,
          verticalSpacing = 12.dp,
        ) { event ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(event.title, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "${event.category} · ${String.format(Locale.US, "%.2f, %.2f", event.latitude, event.longitude)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              OutlinedButton(
                onClick = {
                  onPromoteEonetToCase(
                    event.title,
                    event.latitude,
                    event.longitude,
                    "Promoted from NASA EONET (${event.category}) ${event.dateIso}",
                  )
                },
              ) {
                Text("To Case")
              }
            }
          }
        }
      }
          }
        },
      )
    }
  }
}

@Composable
fun CatalogScreen(
  forensicState: ForensicUiState,
  onSelectDopplerSite: (HawaiiDopplerUrlBuilder.RadarSite) -> Unit,
  onOpenFullScreenMap: () -> Unit,
  onRefreshDoppler: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var dopplerRetryNonce by remember { mutableIntStateOf(0) }
  var dopplerStatus by remember { mutableStateOf<MapFeedLoadStatus>(MapFeedLoadStatus.Loading) }

  // Matched Hawaiʻi Island geographic bounds so NOAA Doppler radar aligns cleanly over NASA Blue Marble base map
  val hawaiiBounds = remember {
    com.example.model.ViewportFrustumBounds(
      minLat = 18.8,
      maxLat = 20.4,
      minLon = -156.2,
      maxLon = -154.6,
    )
  }
  val hawaiiBaseUrls = remember {
    listOf(
      NasaGibsUrlBuilder.buildViewportWmsUrl(
        bounds = hawaiiBounds,
        width = 768,
        height = 768,
        layer = SatelliteImageryLayer.BLUE_MARBLE,
        isoDate = "",
      ),
    )
  }
  val radarUrls = remember(forensicState.selectedDopplerSite, forensicState.dopplerCacheBuster) {
    HawaiiDopplerUrlBuilder.buildResilientViewportRadarUrls(
      site = forensicState.selectedDopplerSite,
      bounds = hawaiiBounds,
      width = 768,
      height = 768,
      cacheBuster = forensicState.dopplerCacheBuster,
    )
  }

  val catalogLayout = com.example.ui.theme.LocalAdaptiveLayout.current

  LazyColumn(
    contentPadding = PaddingValues(horizontal = catalogLayout.contentHorizontalPadding, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize().testTag("catalog_screen"),
  ) {
    item {
      MalamaSubScreenHeroHeader(
        eyebrow = "Hawaiʻi Sensor Catalog",
        title = "Doppler & Island Cameras",
        subtitle = "NOAA/NWS island weather radar overlays and live Mauna Kea / Kīlauea summit feeds.",
        icon = Icons.Filled.Public,
        tone = IslandTone.PACIFIC,
        activeRole = forensicState.activeRole,
      )
    }
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.testTag("catalog_noaa_doppler_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("NOAA / NWS Hawaii Doppler", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  dopplerRetryNonce++
                  onRefreshDoppler()
                },
                modifier = Modifier.size(48.dp).testTag("catalog_doppler_refresh_button"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh NOAA Hawaii Doppler radar")
              }
              Button(onClick = onOpenFullScreenMap) {
                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Map Overlay")
              }
            }
          }
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            HawaiiDopplerUrlBuilder.RadarSite.entries.forEach { site ->
              FilterChip(
                selected = forensicState.selectedDopplerSite == site,
                onClick = { onSelectDopplerSite(site) },
                label = { Text(site.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("catalog_doppler_site_${site.id.lowercase(Locale.US)}"),
              )
            }
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF0A1D2E)),
            contentAlignment = Alignment.Center,
          ) {
            ResilientMapAsyncImage(
              urls = hawaiiBaseUrls,
              contentDescription = "Hawaiʻi Island satellite base map under Doppler radar",
              contentScale = ContentScale.FillBounds,
              alpha = 0.88f,
              modifier = Modifier.fillMaxSize(),
            )
            ResilientMapAsyncImage(
              urls = radarUrls,
              contentDescription = "NOAA NWS Doppler WMS preview for ${forensicState.selectedDopplerSite.label}",
              contentScale = ContentScale.FillBounds,
              alpha = 0.82f,
              retryNonce = dopplerRetryNonce,
              onStatusChanged = { dopplerStatus = it },
              modifier = Modifier.fillMaxSize(),
            )
            when (val status = dopplerStatus) {
              MapFeedLoadStatus.Loading -> {
                CircularProgressIndicator(
                  modifier = Modifier.size(26.dp),
                  color = Color.White,
                  strokeWidth = 2.5.dp,
                )
              }
              is MapFeedLoadStatus.Failed -> {
                Surface(
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text("Radar temporarily unavailable", style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { dopplerRetryNonce++ }) {
                      Text("Retry")
                    }
                  }
                }
              }
              is MapFeedLoadStatus.Loaded -> {
                Surface(
                  color = Color(0xCC0D1826),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                ) {
                  Text(
                    text = if (status.fallbackTier == 0) {
                      "NOAA Live · ${forensicState.selectedDopplerSite.shortLabel}"
                    } else {
                      "NOAA Fallback Radar Active"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      com.example.ui.theme.AdaptiveCardGrid(
        items = forensicState.webcams,
        columns = catalogLayout.gridColumnCount,
        horizontalSpacing = 12.dp,
        verticalSpacing = 12.dp,
      ) { cam ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(cam.name, style = MaterialTheme.typography.titleSmall)
                Text(
                  "${cam.provider} · ${cam.elevationFeet} ft",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              IconButton(
                onClick = {
                  runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cam.portalUrl)))
                  }
                },
              ) {
                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open ${cam.name} portal")
              }
            }
            AsyncImage(
              model = cam.imageUrl,
              contentDescription = "Live still camera image from ${cam.name}",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(10.dp)),
            )
          }
        }
      }
          }
        },
      )
    }
  }
}

@Composable
fun ForensicLabScreen(
  forensicState: ForensicUiState,
  onRunSunChrono: (Int, Double, Double, Double) -> Unit,
  onRunEla: (String) -> Unit,
  onRunBallistic: (Double, Double, Double, Double) -> Unit,
  modifier: Modifier = Modifier,
  onOpenDigitalShield: () -> Unit = {},
) {
  var dayStr by remember { mutableStateOf("172") }
  var utcStr by remember { mutableStateOf("22.0") }
  var heightStr by remember { mutableStateOf("2.0") }
  var shadowStr by remember { mutableStateOf("0.55") }
  var elaProbe by remember { mutableStateOf("AlohaIsaiah AI c2pa verified sensor probe buffer 1234567890") }
  var minorStr by remember { mutableStateOf("12.0") }
  var majorStr by remember { mutableStateOf("24.0") }
  var standoffStr by remember { mutableStateOf("180.0") }

  val labLayout = com.example.ui.theme.LocalAdaptiveLayout.current

  LazyColumn(
    contentPadding = PaddingValues(horizontal = labLayout.contentHorizontalPadding, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize().testTag("forensic_lab_screen"),
  ) {
    item {
      MalamaSubScreenHeroHeader(
        eyebrow = "Verification & Metrology",
        title = "Forensic Verification Lab",
        subtitle = "Solar shadow chronolocation, Error Level Analysis (ELA/C2PA), and ballistic geometry.",
        icon = Icons.Filled.Science,
        tone = IslandTone.KOA,
        activeRole = forensicState.activeRole,
      )
    }
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Converged Shield Stream",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = "Ultrasonic (40–110 kHz) & Faraday Auth (${forensicState.fasReport.empShellThreatIndex}% Risk)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          OutlinedButton(
            onClick = onOpenDigitalShield,
            modifier = Modifier.testTag("lab_open_shield_button"),
          ) {
            Text("Open Shield")
          }
        }
      }
    }
    item {
      com.example.ui.theme.AdaptiveTwoPaneLayout(
        spacing = 14.dp,
        modifier = if (labLayout.isExpanded) Modifier.testTag("forensic_lab_tablet_two_pane") else Modifier,
        left = {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Sun Chronolocation (Orchidland -155.01°)", style = MaterialTheme.typography.titleMedium)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = dayStr,
              onValueChange = { dayStr = it },
              label = { Text("Day (1-365)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = utcStr,
              onValueChange = { utcStr = it },
              label = { Text("UTC Hour") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = heightStr,
              onValueChange = { heightStr = it },
              label = { Text("Obj Height (m)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = shadowStr,
              onValueChange = { shadowStr = it },
              label = { Text("Shadow (m)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Button(
            onClick = {
              onRunSunChrono(
                dayStr.toIntOrNull() ?: 172,
                utcStr.toDoubleOrNull() ?: 22.0,
                heightStr.toDoubleOrNull() ?: 2.0,
                shadowStr.toDoubleOrNull() ?: 0.55,
              )
            },
            modifier = Modifier.testTag("run_sun_chrono_button"),
          ) {
            Text("Verify Solar Shadow")
          }
          val sc = forensicState.sunChrono
          Text(
            text = String.format(
              Locale.US,
              "Elev: %.1f° | Azimuth: %.1f° | Pred Ratio: %.2f | Dev: %.1f%% (%s)",
              sc.solarElevationDeg,
              sc.solarAzimuthDeg,
              sc.predictedShadowRatio,
              sc.deviationPercent,
              if (sc.timeConsistent) "CONSISTENT" else "MISMATCH",
            ),
            style = MaterialTheme.typography.labelMedium,
            color = if (sc.timeConsistent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          )
        }
      }
        },
        right = {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Error Level Analysis (ELA) & C2PA Audit", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                  value = elaProbe,
                  onValueChange = { elaProbe = it },
                  label = { Text("Byte Probe / JUMBF Header String") },
                  modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { onRunEla(elaProbe) }) { Text("Run ELA + C2PA Check") }
                val ela = forensicState.elaResult
                Text(
                  text = "${ela.verdict} (Mean Δ=${String.format(Locale.US, "%.2f", ela.meanResidual)}, C2PA=${ela.c2paPresent})",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }

            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Ballistic Impact Metrology", style = MaterialTheme.typography.titleMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = minorStr,
              onValueChange = { minorStr = it },
              label = { Text("Minor (cm)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = majorStr,
              onValueChange = { majorStr = it },
              label = { Text("Major (cm)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = standoffStr,
              onValueChange = { standoffStr = it },
              label = { Text("Run (m)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Button(
            onClick = {
              onRunBallistic(
                minorStr.toDoubleOrNull() ?: 12.0,
                majorStr.toDoubleOrNull() ?: 24.0,
                standoffStr.toDoubleOrNull() ?: 180.0,
                140.0,
              )
            },
          ) {
            Text("Compute Trajectory Vector")
          }
          val bal = forensicState.ballisticEstimate
          Text(
            text = String.format(
              Locale.US,
              "Impact Angle: %.1f° · Estimated Origin Alt: %.1f m MSL",
              bal.impactAngleDeg,
              bal.estimatedOriginAltitudeMeters,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@Composable
fun IntelHubScreen(
  forensicState: ForensicUiState,
  casesState: CasesUiState,
  onCreateCase: (String, String, ThreatSector, Double, Double, String) -> Unit,
  onAdvanceCase: (CaseDossierRecord) -> Unit,
  onDeleteCase: (String) -> Unit,
  onFetchStac: () -> Unit,
  onIngestSocial: (String) -> Unit,
  onDispatchAdvisory: (String, String, String, Boolean) -> Unit,
  onOpenSecretManager: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var caseNumber by remember { mutableStateOf("CASE-ORCH-01") }
  var caseTitle by remember { mutableStateOf("") }
  var caseNotes by remember { mutableStateOf("") }
  var webhookJson by remember {
    mutableStateOf(
      """{"entry":[{"id":"orchidland-watch","changes":[{"field":"feed","value":{"sender_name":"AlertBot808","message":"Urgent: Hwy 130 evacuation rumor shared immediately"}}]}]}""",
    )
  }
  var webhookUrl by remember { mutableStateOf("") }
  var dryRun by remember { mutableStateOf(true) }

  val cases = (casesState as? CasesUiState.Success)?.cases.orEmpty()
  val intelLayout = com.example.ui.theme.LocalAdaptiveLayout.current

  LazyColumn(
    contentPadding = PaddingValues(horizontal = intelLayout.contentHorizontalPadding, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize().testTag("intel_hub_screen"),
  ) {
    item {
      MalamaSubScreenHeroHeader(
        eyebrow = "Casebook & Corroboration",
        title = "Island Intel & Care Dossiers",
        subtitle = "Encrypted Firestore dossiers, Puna STAC spectral ingestion, and narrative triage.",
        icon = Icons.Filled.FolderSpecial,
        tone = IslandTone.SAGE,
        activeRole = forensicState.activeRole,
      )
    }

    item {
      com.example.ui.theme.AdaptiveTwoPaneLayout(
        spacing = 16.dp,
        modifier = if (intelLayout.isExpanded) Modifier.testTag("intel_hub_tablet_two_pane") else Modifier,
        left = {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 1. Firestore Casebook Creation
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Firestore Corroborated Casebook", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = caseNumber,
                    onValueChange = { caseNumber = it },
                    label = { Text("Case #") },
                    singleLine = true,
                    modifier = Modifier.weight(0.42f),
                  )
                  OutlinedTextField(
                    value = caseTitle,
                    onValueChange = { caseTitle = it },
                    label = { Text("Case Title") },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f).testTag("case_title_input"),
                  )
                }
                OutlinedTextField(
                  value = caseNotes,
                  onValueChange = { caseNotes = it },
                  label = { Text("Corroboration Notes") },
                  modifier = Modifier.fillMaxWidth(),
                )
                Button(
                  onClick = {
                    onCreateCase(
                      caseNumber,
                      caseTitle,
                      ThreatSector.GOVERNANCE,
                      OrchidlandDicmData.ORCHIDLAND_LAT,
                      OrchidlandDicmData.ORCHIDLAND_LON,
                      caseNotes,
                    )
                    caseTitle = ""
                    caseNotes = ""
                  },
                  enabled = caseTitle.trim().length >= 3 && caseNumber.trim().length >= 3,
                  modifier = Modifier.testTag("create_case_button"),
                ) {
                  Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("File Case Dossier")
                }
              }
            }

            if (cases.isEmpty()) {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Text(
                  text = "No cases in Firestore Casebook yet. File a case above, log a Community Care request, or promote an EONET / STAC observation.",
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(16.dp),
                )
              }
            } else {
              cases.forEach { dossier ->
                Card(
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text("${dossier.caseNumber} · ${dossier.title}", style = MaterialTheme.typography.titleSmall)
                      IconButton(onClick = { onDeleteCase(dossier.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete case ${dossier.caseNumber}")
                      }
                    }
                    Text(
                      text = "${dossier.statusEnum().label} · ${String.format(Locale.US, "%.4f, %.4f", dossier.latitude, dossier.longitude)}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.secondary,
                    )
                    dossier.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    if (dossier.statusEnum() != CaseStatus.ARCHIVED) {
                      OutlinedButton(onClick = { onAdvanceCase(dossier) }) {
                        Text(if (dossier.statusEnum() == CaseStatus.OPEN) "Corroborate" else "Archive Case")
                      }
                    }
                  }
                }
              }
            }
          }
        },
        right = {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 2. AI Vector / STAC Extraction
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("STAC Spectral Vector Ingestion (Puna)", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onFetchStac, enabled = !forensicState.isLoadingStac) {
              Text(if (forensicState.isLoadingStac) "Loading..." else "Query STAC")
            }
          }
          forensicState.stacError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
          forensicState.stacItems.forEach { item ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(item.itemId, style = MaterialTheme.typography.labelMedium)
                Text(
                  String.format(Locale.US, "Cloud %.1f%% · Anomaly %.2f", item.cloudCoverPct, item.anomalyIndex),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              OutlinedButton(
                onClick = {
                  onCreateCase(
                    "STAC-${item.itemId.takeLast(6)}",
                    "STAC Anomaly ${item.itemId.take(28)}",
                    ThreatSector.CYBER,
                    item.latitude,
                    item.longitude,
                    "Cloud ${item.cloudCoverPct}% · Spectral Anomaly ${item.anomalyIndex}",
                  )
                },
              ) {
                Text("Promote")
              }
            }
          }
        }
      }

            // 3. Narrative Ops Webhook Ingest & Dry-Run Dispatch
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Narrative Ops (Facebook / Telegram Webhook)", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(
            value = webhookJson,
            onValueChange = { webhookJson = it },
            label = { Text("Webhook JSON Payload") },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
          )
          Button(onClick = { onIngestSocial(webhookJson) }) {
            Text("Parse & Run Heuristic Triage")
          }
          forensicState.triageResults.forEach { triage ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(triage.summary, style = MaterialTheme.typography.titleSmall)
                Text(triage.disclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
          // On-Device Secret Manager Shortcut & Live Pre-Wired Credential Status
          val vaultState = forensicState.secretVaultState
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("intel_secret_manager_card"),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Filled.EnhancedEncryption,
                    contentDescription = "On-device encrypted Secret Manager",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Secret Manager Vault",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                OutlinedButton(
                  onClick = onOpenSecretManager,
                  modifier = Modifier.testTag("intel_open_secret_manager_button"),
                ) {
                  Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(Modifier.width(5.dp))
                  Text("Manage Vault")
                }
              }
              Text(
                text = buildString {
                  append("Webhook URL: ")
                  append(if (vaultState.hasAdvisoryWebhookUrl) "Vault Linked" else "Manual")
                  append(" · Bearer Token: ")
                  append(if (vaultState.hasAdvisoryBearerToken) "Encrypted & Ready" else "Not Set")
                  append(" · Relay: ")
                  append(if (vaultState.hasAnonymousRelayUrl) "Custom HTTPS" else "Default")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }

          OutlinedTextField(
            value = webhookUrl,
            onValueChange = { webhookUrl = it },
            label = {
              Text(
                if (vaultState.hasAdvisoryWebhookUrl) {
                  "Dispatch Webhook URL (Blank = Use Vault)"
                } else {
                  "Dispatch Webhook URL (Optional)"
                },
              )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Dry-Run Validation Mode", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = dryRun, onCheckedChange = { dryRun = it })
          }
          OutlinedButton(
            onClick = {
              onDispatchAdvisory(
                webhookUrl,
                "",
                "AlohaIsaiah (AI) Orchidland Advisory Check",
                dryRun,
              )
            },
          ) {
            Text(
              if (vaultState.hasAdvisoryBearerToken) {
                "Run Advisory Dispatch (Vault Auth)"
              } else {
                "Run Advisory Dispatch"
              },
            )
          }
          forensicState.dispatchResult?.let { res ->
            Text(res.detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
        }
      }
    }
  }
}

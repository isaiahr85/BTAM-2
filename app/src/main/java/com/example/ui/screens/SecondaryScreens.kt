package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.OrchidlandDicmData
import com.example.model.CaseDossierRecord
import com.example.model.CaseStatus
import com.example.model.ThreatSector
import com.example.network.GibsPreset
import com.example.network.HawaiiDopplerUrlBuilder
import com.example.network.NasaGibsUrlBuilder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SatelliteAlt
import com.example.ui.CasesUiState
import com.example.ui.ForensicUiState
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import java.util.Locale

@Composable
fun SatFeedScreen(
  forensicState: ForensicUiState,
  onSelectPreset: (GibsPreset) -> Unit,
  onUpdateDate: (String) -> Unit,
  onRefreshEonet: () -> Unit,
  onPromoteEonetToCase: (title: String, lat: Double, lon: Double, notes: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val snapshotUrl = remember(
    forensicState.selectedGibsPreset,
    forensicState.selectedGibsDate,
    forensicState.zoomLevel,
  ) {
    NasaGibsUrlBuilder.buildWmsSnapshotUrl(
      centerLat = forensicState.selectedGibsPreset.latitude,
      centerLon = forensicState.selectedGibsPreset.longitude,
      halfSpanDeg = forensicState.selectedGibsPreset.halfSpanDeg,
      isoDate = forensicState.selectedGibsDate,
      zoomLevel = forensicState.zoomLevel,
    )
  }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier.fillMaxSize().testTag("sat_feed_screen"),
  ) {
    item {
      MalamaSubScreenHeroHeader(
        eyebrow = "Pacific Orbital Feed",
        title = "Satellite & EONET Watch",
        subtitle = "NASA GIBS VIIRS true-color swaths and live global natural hazard telemetry.",
        icon = Icons.Filled.SatelliteAlt,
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
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("NASA GIBS VIIRS True Color Snapshot", style = MaterialTheme.typography.titleMedium)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NasaGibsUrlBuilder.presets.forEach { preset ->
              FilterChip(
                selected = forensicState.selectedGibsPreset.id == preset.id,
                onClick = { onSelectPreset(preset) },
                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          OutlinedTextField(
            value = forensicState.selectedGibsDate,
            onValueChange = onUpdateDate,
            label = { Text("UTC Swath Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          AsyncImage(
            model = snapshotUrl,
            contentDescription = "NASA GIBS satellite swath for ${forensicState.selectedGibsPreset.label}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
          Text(
            text = "Resolution: ${NasaGibsUrlBuilder.pixelExtentForZoom(forensicState.zoomLevel).first}px adaptive LOD",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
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
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
      items(forensicState.eonetEvents, key = { it.id }) { event ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                color = MaterialTheme.colorScheme.primary,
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
}

@Composable
fun CatalogScreen(
  forensicState: ForensicUiState,
  onSelectDopplerSite: (HawaiiDopplerUrlBuilder.RadarSite) -> Unit,
  onOpenFullScreenMap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val radarUrl = remember(forensicState.selectedDopplerSite) {
    HawaiiDopplerUrlBuilder.buildWmsRadarUrl(forensicState.selectedDopplerSite)
  }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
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
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("NOAA / NWS Hawaii Doppler", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onOpenFullScreenMap) {
              Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Map Overlay")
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
              )
            }
          }
          AsyncImage(
            model = radarUrl,
            contentDescription = "NOAA NWS Doppler WMS preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .height(180.dp)
              .clip(RoundedCornerShape(10.dp)),
          )
        }
      }
    }

    items(forensicState.webcams, key = { it.id }) { cam ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                color = MaterialTheme.colorScheme.primary,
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
  var elaProbe by remember { mutableStateOf("VeriScope c2pa verified sensor probe buffer 1234567890") }
  var minorStr by remember { mutableStateOf("12.0") }
  var majorStr by remember { mutableStateOf("24.0") }
  var standoffStr by remember { mutableStateOf("180.0") }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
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
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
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

    // 1. Firestore Casebook Creation
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
    }

    if (cases.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text(
            text = "No cases in Firestore Casebook yet. File a case above, log a Community Care request, or promote an EONET / STAC observation.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(cases, key = { it.id }) { dossier ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
              color = MaterialTheme.colorScheme.primary,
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

    // 2. AI Vector / STAC Extraction
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
    }

    // 3. Narrative Ops Webhook Ingest & Dry-Run Dispatch
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                "VeriScope Orchidland Advisory Check",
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

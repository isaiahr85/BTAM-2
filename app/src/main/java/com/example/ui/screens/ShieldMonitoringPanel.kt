package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ThreatSector
import com.example.tools.AcousticChannelTelemetry
import com.example.tools.AcousticEvaluationReport
import com.example.tools.AcousticModulationMode
import com.example.tools.AcousticStealthSeverity
import com.example.tools.AcousticTelemetryInput
import com.example.tools.ConvergedArchitectureMatrix
import com.example.tools.EmpShellVerdict
import com.example.tools.EndpointTrustPosture
import com.example.tools.FaradayEvaluationReport
import com.example.tools.FaradayTelemetryInput
import com.example.tools.LongitudinalRiskPoint
import com.example.tools.ShieldSubTab
import com.example.ui.ForensicUiState
import com.example.ui.ThreatUiState
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldMonitoringPanel(
  forensicState: ForensicUiState,
  threatsState: ThreatUiState,
  isSaving: Boolean,
  onSelectShieldTab: (ShieldSubTab) -> Unit,
  onUpdateAcoustic: (AcousticTelemetryInput) -> Unit,
  onUpdateFaraday: (FaradayTelemetryInput) -> Unit,
  onLogAcousticThreat: (AcousticTelemetryInput, AcousticEvaluationReport) -> Unit,
  onLogFaradayThreat: (FaradayTelemetryInput, FaradayEvaluationReport) -> Unit,
  onFileFaradayCase: (FaradayTelemetryInput, FaradayEvaluationReport) -> Unit,
  onOpenDicmSna: () -> Unit,
  onOpenForensicLab: () -> Unit,
  onSpeakBriefing: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeTab = forensicState.activeShieldTab

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier
      .fillMaxSize()
      .testTag("shield_monitoring_panel"),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MalamaSubScreenHeroHeader(
          eyebrow = "Digital Shield · Signal & Identity",
          title = "Converged Shield Monitor",
          subtitle = "40–110 kHz ultrasonic stealth telemetry and Faraday zero-trust behavioral monitoring.",
          icon = Icons.Filled.Security,
          tone = IslandTone.LEHUA,
          activeRole = forensicState.activeRole,
        )
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = "Signal Profile & Zero-Trust Telemetry Simulation · Escalates directly to Firestore Threat Console & Orchidland DICM",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ShieldSubTab.entries.forEach { tab ->
              FilterChip(
                selected = activeTab == tab,
                onClick = { onSelectShieldTab(tab) },
                label = { Text(tab.label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("shield_tab_${tab.name.lowercase(Locale.US)}"),
              )
            }
          }
        }
        }
      }
    }

    when (activeTab) {
      ShieldSubTab.ACOUSTIC -> {
        item {
          AcousticMonitorSection(
            input = forensicState.acousticInput,
            report = forensicState.acousticReport,
            isSaving = isSaving,
            onUpdate = onUpdateAcoustic,
            onLogThreat = { onLogAcousticThreat(forensicState.acousticInput, forensicState.acousticReport) },
            onSpeak = {
              onSpeakBriefing("Acoustic Stealth Monitor", forensicState.acousticReport.briefingSummary)
            },
          )
        }
      }
      ShieldSubTab.FARADAY -> {
        item {
          FaradayShieldSection(
            input = forensicState.fasInput,
            report = forensicState.fasReport,
            isSaving = isSaving,
            onUpdate = onUpdateFaraday,
            onLogThreat = { onLogFaradayThreat(forensicState.fasInput, forensicState.fasReport) },
            onFileCase = { onFileFaradayCase(forensicState.fasInput, forensicState.fasReport) },
            onSpeak = {
              onSpeakBriefing("Faraday Authentication Shield", forensicState.fasReport.briefingSummary)
            },
          )
        }
      }
      ShieldSubTab.CONVERGED -> {
        item {
          ConvergedMatrixHeaderCard(
            threatsState = threatsState,
            onOpenDicmSna = onOpenDicmSna,
            onOpenForensicLab = onOpenForensicLab,
          )
        }
        items(ConvergedArchitectureMatrix.layers, key = { it.layerName }) { mapping ->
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
                Text(mapping.layerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = mapping.veriscopeSector.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
              Text(
                text = "Acoustic Scope: ${mapping.acousticScope}",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = "Identity Scope: ${mapping.identityScope}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Agents: ${mapping.linkedAgents.joinToString(", ") { it.code }} · ${mapping.nistControl}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcousticMonitorSection(
  input: AcousticTelemetryInput,
  report: AcousticEvaluationReport,
  isSaving: Boolean,
  onUpdate: (AcousticTelemetryInput) -> Unit,
  onLogThreat: () -> Unit,
  onSpeak: () -> Unit,
) {
  val sevColor = when (report.severity) {
    AcousticStealthSeverity.CRITICAL -> AlertCritical
    AcousticStealthSeverity.ELEVATED -> AlertWarning
    AcousticStealthSeverity.LOW -> AlertNormal
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("50–110 kHz Channel & Masker Spectrum", style = MaterialTheme.typography.titleSmall)
          }
          Surface(color = sevColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
            Text(
              text = "Bypass ${report.covertBypassIndex}%",
              style = MaterialTheme.typography.labelMedium,
              color = sevColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        AcousticSpectrumCanvas(channels = report.channels, maskerFloorDb = input.maskerFloorDb)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          MetricTile("Doppler Δf", String.format(Locale.US, "%+.0f Hz", report.dopplerShiftHz), Modifier.weight(1f))
          MetricTile("Rate", String.format(Locale.US, "%.1f kb/s", report.effectiveBitrateKbps), Modifier.weight(1f))
          MetricTile("Pinna Shield", "${report.eavesdropResistanceScore}%", Modifier.weight(1f))
        }

        Text(
          text = report.recommendedRegime,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        Text(
          text = String.format(Locale.US, "Carrier Frequency: %.0f kHz (PAL ≥ 40 kHz)", input.carrierKhz),
          style = MaterialTheme.typography.labelMedium,
        )
        Slider(
          value = input.carrierKhz.toFloat(),
          onValueChange = { onUpdate(input.copy(carrierKhz = it.toDouble())) },
          valueRange = 40f..110f,
          modifier = Modifier.testTag("acoustic_carrier_slider"),
        )

        Text(
          text = String.format(Locale.US, "LoS Range: %.1f m (OOK <2m · BPSK >5m)", input.rangeMeters),
          style = MaterialTheme.typography.labelMedium,
        )
        Slider(
          value = input.rangeMeters.toFloat(),
          onValueChange = { onUpdate(input.copy(rangeMeters = it.toDouble())) },
          valueRange = 1f..15f,
        )

        Text(
          text = String.format(Locale.US, "Masker Noise Floor: %.0f dB · Radial Velocity: %+.1f m/s", input.maskerFloorDb, input.radialVelocityMs),
          style = MaterialTheme.typography.labelMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Slider(
            value = input.maskerFloorDb.toFloat(),
            onValueChange = { onUpdate(input.copy(maskerFloorDb = it.toDouble())) },
            valueRange = 20f..85f,
            modifier = Modifier.weight(1f),
          )
          Slider(
            value = input.radialVelocityMs.toFloat(),
            onValueChange = { onUpdate(input.copy(radialVelocityMs = it.toDouble())) },
            valueRange = -10f..10f,
            modifier = Modifier.weight(1f),
          )
        }

        Text("Modulation & Stego Mode", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AcousticModulationMode.entries.forEach { mode ->
            FilterChip(
              selected = input.modulationMode == mode,
              onClick = { onUpdate(input.copy(modulationMode = mode)) },
              label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Metamaterial Pinna Focus (ρ<0, K<0)", style = MaterialTheme.typography.bodySmall)
          Switch(
            checked = input.metamaterialFocused,
            onCheckedChange = { onUpdate(input.copy(metamaterialFocused = it)) },
          )
        }
      }
    }

    MitigationActionCard(
      title = "Recommended Physical & DSP Mitigations",
      mitigations = report.mitigations,
      primaryActionLabel = "Log to Firestore Threats",
      isSaving = isSaving,
      onPrimaryAction = onLogThreat,
      onSpeak = onSpeak,
      primaryTag = "log_acoustic_threat_button",
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaradayShieldSection(
  input: FaradayTelemetryInput,
  report: FaradayEvaluationReport,
  isSaving: Boolean,
  onUpdate: (FaradayTelemetryInput) -> Unit,
  onLogThreat: () -> Unit,
  onFileCase: () -> Unit,
  onSpeak: () -> Unit,
) {
  val verdictColor = when (report.verdict) {
    EmpShellVerdict.EMP_SHELL_QUARANTINE -> AlertCritical
    EmpShellVerdict.STEP_UP_CHALLENGE -> AlertWarning
    EmpShellVerdict.CLEAR -> AlertNormal
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = verdictColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = report.verdict.label,
              style = MaterialTheme.typography.labelLarge,
              color = verdictColor,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "EMP Shell Threat Index: ${report.empShellThreatIndex}% · Longitudinal Window: Month ${input.sustainedMonths}",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          MetricTile("Magnetic Flux", "${report.magneticFluxScore}%", Modifier.weight(1f))
          MetricTile("IR Behavioral", "${report.infraredBehavioralScore}%", Modifier.weight(1f))
          MetricTile("Time Risk", "${report.timeBasedRiskScore}%", Modifier.weight(1f))
        }

        Text(
          text = "Longitudinal Escalation: Micro Invasion vs. Covert Action (Months 1–6)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        LongitudinalEscalationCanvas(
          curve = report.longitudinalCurve,
          selectedMonth = input.sustainedMonths,
        )

        Text("Endpoint & Credential Binding Posture", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          EndpointTrustPosture.entries.forEach { posture ->
            FilterChip(
              selected = input.endpointPosture == posture,
              onClick = { onUpdate(input.copy(endpointPosture = posture)) },
              label = { Text(posture.label, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("posture_${posture.name.lowercase(Locale.US)}"),
            )
          }
        }

        Text("Magnetic Flux (13.56MHz RFID / Geo-Velocity Anomaly): ${input.magneticFluxAnomaly}%", style = MaterialTheme.typography.labelMedium)
        Slider(
          value = input.magneticFluxAnomaly.toFloat(),
          onValueChange = { onUpdate(input.copy(magneticFluxAnomaly = it.roundToInt())) },
          valueRange = 0f..100f,
        )

        Text("Infrared (Keystroke / Stylometry / Deepfake Drift): ${input.infraredBehavioralDrift}%", style = MaterialTheme.typography.labelMedium)
        Slider(
          value = input.infraredBehavioralDrift.toFloat(),
          onValueChange = { onUpdate(input.copy(infraredBehavioralDrift = it.roundToInt())) },
          valueRange = 0f..100f,
        )

        Text("Breach & Offboarding Exposure: ${input.postBreachExposure}% · Active Month: ${input.sustainedMonths}", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Slider(
            value = input.postBreachExposure.toFloat(),
            onValueChange = { onUpdate(input.copy(postBreachExposure = it.roundToInt())) },
            valueRange = 0f..100f,
            modifier = Modifier.weight(1f),
          )
          Slider(
            value = input.sustainedMonths.toFloat(),
            onValueChange = { onUpdate(input.copy(sustainedMonths = it.roundToInt().coerceIn(1, 6))) },
            valueRange = 1f..6f,
            steps = 4,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    MitigationActionCard(
      title = "Faraday EMP Shell Mitigations",
      mitigations = report.mitigations,
      primaryActionLabel = "Escalate to Threat Console",
      isSaving = isSaving,
      onPrimaryAction = onLogThreat,
      secondaryActionLabel = "File Case Dossier",
      onSecondaryAction = onFileCase,
      onSpeak = onSpeak,
      primaryTag = "log_faraday_threat_button",
    )
  }
}

@Composable
private fun ConvergedMatrixHeaderCard(
  threatsState: ThreatUiState,
  onOpenDicmSna: () -> Unit,
  onOpenForensicLab: () -> Unit,
) {
  val threats = (threatsState as? ThreatUiState.Success)?.threats.orEmpty()
  val trackedCount = remember(threats) {
    threats.count {
      it.sectorEnum() in setOf(
        ThreatSector.TELECOM,
        ThreatSector.CYBER,
        ThreatSector.COGNITIVE,
        ThreatSector.GOVERNANCE,
      )
    }
  }
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("AlohaIsaiah (AI) Investigative Stream Integration", style = MaterialTheme.typography.titleMedium)
      Text(
        text = "Active Firestore records in correlated Shield sectors (Telecom, Cyber, Cognitive, Governance): $trackedCount",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
      LinearProgressIndicator(
        progress = { (trackedCount.coerceAtMost(10) / 10f).coerceAtLeast(0.12f) },
        modifier = Modifier.fillMaxWidth(),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onOpenDicmSna, modifier = Modifier.weight(1f)) {
          Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("DICM & SNA")
        }
        OutlinedButton(onClick = onOpenForensicLab, modifier = Modifier.weight(1f)) {
          Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Forensic Lab")
        }
      }
    }
  }
}

@Composable
private fun MitigationActionCard(
  title: String,
  mitigations: List<String>,
  primaryActionLabel: String,
  isSaving: Boolean,
  onPrimaryAction: () -> Unit,
  onSpeak: () -> Unit,
  primaryTag: String,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
) {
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
        Text(title, style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = onSpeak) {
          Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read briefing aloud", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Briefing")
        }
      }
      mitigations.forEach { step ->
        Text("• $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = onPrimaryAction,
          enabled = !isSaving,
          modifier = Modifier.weight(1f).testTag(primaryTag),
        ) {
          Icon(Icons.Filled.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(primaryActionLabel)
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
          OutlinedButton(
            onClick = onSecondaryAction,
            enabled = !isSaving,
            modifier = Modifier.weight(1f).testTag("file_faraday_case_button"),
          ) {
            Icon(Icons.Filled.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(secondaryActionLabel)
          }
        }
      }
    }
  }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier.padding(horizontal = 3.dp),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun AcousticSpectrumCanvas(
  channels: List<AcousticChannelTelemetry>,
  maskerFloorDb: Double,
) {
  val primary = MaterialTheme.colorScheme.primary
  val inactiveColor = MaterialTheme.colorScheme.outline
  val maskerColor = AlertWarning
  val bg = MaterialTheme.colorScheme.surfaceContainerLowest

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(140.dp)
      .semantics { contentDescription = "6-channel ultrasonic spectrum from 50 to 110 kilohertz" },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRoundRect(color = bg, cornerRadius = CornerRadius(18f, 18f))
      val pad = 20f
      val usableW = (size.width - pad * 2).coerceAtLeast(10f)
      val usableH = (size.height - pad * 2).coerceAtLeast(10f)
      val slotW = usableW / channels.size.coerceAtLeast(1)
      val barW = slotW * 0.56f

      channels.forEachIndexed { i, ch ->
        val norm = ((ch.signalLevelDb - 15.0) / 85.0).toFloat().coerceIn(0.08f, 1f)
        val barH = usableH * norm
        val left = pad + i * slotW + (slotW - barW) / 2f
        val top = size.height - pad - barH
        drawRoundRect(
          color = if (ch.active) primary else inactiveColor.copy(alpha = 0.45f),
          topLeft = Offset(left, top),
          size = Size(barW, barH),
          cornerRadius = CornerRadius(8f, 8f),
        )
      }

      val maskerNorm = ((maskerFloorDb - 15.0) / 85.0).toFloat().coerceIn(0.05f, 0.95f)
      val maskerY = size.height - pad - usableH * maskerNorm
      drawLine(
        color = maskerColor,
        start = Offset(pad, maskerY),
        end = Offset(size.width - pad, maskerY),
        strokeWidth = 4f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
      )
    }
  }
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    channels.forEach { ch ->
      Text(
        text = "${ch.centerFreqKhz.roundToInt()}k",
        style = MaterialTheme.typography.labelSmall,
        color = if (ch.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun LongitudinalEscalationCanvas(
  curve: List<LongitudinalRiskPoint>,
  selectedMonth: Int,
) {
  val microColor = MaterialTheme.colorScheme.secondary
  val covertColor = AlertCritical
  val markerColor = MaterialTheme.colorScheme.primary
  val bg = MaterialTheme.colorScheme.surfaceContainerLowest

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(145.dp)
      .semantics { contentDescription = "Longitudinal escalation chart comparing micro invasion versus covert action over 6 months" },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRoundRect(color = bg, cornerRadius = CornerRadius(18f, 18f))
      val pad = 22f
      val usableW = (size.width - pad * 2).coerceAtLeast(10f)
      val usableH = (size.height - pad * 2).coerceAtLeast(10f)
      val denom = (curve.size - 1).coerceAtLeast(1)

      val microPath = Path()
      val covertPath = Path()

      curve.forEachIndexed { idx, pt ->
        val x = pad + (idx.toFloat() / denom) * usableW
        val microY = size.height - pad - (pt.microInvasionPct / 100f) * usableH
        val covertY = size.height - pad - (pt.covertActionPct / 100f) * usableH
        if (idx == 0) {
          microPath.moveTo(x, microY)
          covertPath.moveTo(x, covertY)
        } else {
          microPath.lineTo(x, microY)
          covertPath.lineTo(x, covertY)
        }
      }

      drawPath(microPath, color = microColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
      drawPath(covertPath, color = covertColor, style = Stroke(width = 6f, cap = StrokeCap.Round))

      val activeIdx = (selectedMonth - 1).coerceIn(0, curve.lastIndex)
      val selX = pad + (activeIdx.toFloat() / denom) * usableW
      drawLine(
        color = markerColor.copy(alpha = 0.7f),
        start = Offset(selX, pad),
        end = Offset(selX, size.height - pad),
        strokeWidth = 3f,
      )
      val pt = curve[activeIdx]
      drawCircle(
        color = covertColor,
        radius = 9f,
        center = Offset(selX, size.height - pad - (pt.covertActionPct / 100f) * usableH),
      )
      drawCircle(
        color = microColor,
        radius = 8f,
        center = Offset(selX, size.height - pad - (pt.microInvasionPct / 100f) * usableH),
      )
    }
  }
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text("Legend: Micro Invasion (Teal) vs. Covert Action (Red)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("M1 → M6", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
  }
}

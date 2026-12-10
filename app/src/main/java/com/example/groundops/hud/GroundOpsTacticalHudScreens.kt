package com.example.groundops.hud

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.groundops.coop.CoopState
import com.example.groundops.coop.OpsPosture
import com.example.groundops.data.HubResourceSummary
import com.example.groundops.data.HubStatusRegisterEntity
import com.example.groundops.data.ResourceKey
import com.example.groundops.export.GroundOpsExportResult
import com.example.groundops.proto.HazardType
import com.example.groundops.proto.HubSite
import com.example.groundops.transport.EdgeSyncSummary
import com.example.groundops.transport.TransportSnapshot
import com.example.ui.theme.HudColors
import com.example.ui.theme.hudColor

enum class GroundOpsHudTab(val label: String) {
  COMMAND("CMD / CRDT"),
  BYSTANDER("LORA REPORT"),
  COMMS_COOP("COOP & SYNC"),
}

/**
 * Persistent compact telemetry strip pinning live COOP posture, active failover tier,
 * Heltec T114 915MHz link status, and encrypted outbox queue count.
 */
@Composable
fun TacticalCoopStatusBar(
  coopState: CoopState,
  transportSnapshot: TransportSnapshot,
  pendingOutboxCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val postureColor = coopState.posture.hudColor()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(HudColors.TrueBlack)
      .border(1.dp, postureColor)
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("tactical_coop_status_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "POSTURE: ${coopState.posture.name} // ${coopState.authority.label}",
        color = postureColor,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Q:$pendingOutboxCount",
        color = if (pendingOutboxCount > 0) HudColors.AmberWarn else HudColors.PixelGreen,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
      )
    }
    Spacer(Modifier.height(2.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "LINK: ${transportSnapshot.activeTier?.displayName ?: "OFFLINE_STORE_FWD"}",
        color = HudColors.PixelGreen,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
      )
      Text(
        text = if (transportSnapshot.loRaConnected) "T114-915: OK" else "T114-915: NO LINK",
        color = if (transportSnapshot.loRaConnected) HudColors.PixelGreen else HudColors.AmberWarn,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
      )
    }
  }
}

/**
 * Full GroundOps Tactical HUD Panel with Biometric/PIN-gated Stay-Behind C2 & CRDT Ledger,
 * role-isolated 1km/5m/48-char LoRa Bystander intake, and COOP/Edge-Hub sync controls.
 */
@Composable
fun GroundOpsCommandHubPanel(
  coopState: CoopState,
  transportSnapshot: TransportSnapshot,
  pendingOutboxCount: Int,
  hubInventories: List<HubResourceSummary>,
  hubRegisters: List<HubStatusRegisterEntity>,
  isCommandUnlocked: Boolean,
  lastEdgeSync: EdgeSyncSummary?,
  lastExport: GroundOpsExportResult?,
  onCommandUnlocked: () -> Unit,
  onLockCommand: () -> Unit,
  onSubmitLoraBystanderHazard: (HazardType, Int, String) -> Unit,
  onRecordInventoryDelta: (HubSite, ResourceKey, Long) -> Unit,
  onSelectFobSite: (HubSite) -> Unit,
  onTriggerSos: () -> Unit,
  onEscalatePosture: (OpsPosture, String) -> Unit,
  onVerifiedStandDownToGreen: () -> Unit,
  onFlushOutbox: () -> Unit,
  onSyncEdgeHub: () -> Unit,
  onExportGeoJson: () -> Unit,
  onExportCsv: () -> Unit,
  onOpenSecretVault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableStateOf(GroundOpsHudTab.COMMAND) }
  var showPinFallbackDialog by remember { mutableStateOf(false) }
  var pinInput by remember { mutableStateOf("") }
  var pinError by remember { mutableStateOf<String?>(null) }

  fun launchBiometricOrPinGate() {
    val activity = context.findFragmentActivity()
    if (activity != null) {
      val bm = BiometricManager.from(activity)
      val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
      if (bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
          activity,
          executor,
          object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
              onCommandUnlocked()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
              showPinFallbackDialog = true
            }
          },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
          .setTitle("Stay-Behind Command Console")
          .setSubtitle("Authenticate operator for Puna/Kaʻū COOP & CRDT Ledger")
          .setAllowedAuthenticators(authenticators)
          .build()
        prompt.authenticate(info)
        return
      }
    }
    showPinFallbackDialog = true
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(HudColors.TrueBlack)
      .testTag("groundops_tactical_hud_panel"),
  ) {
    // Sub-tab wireframe bar inside GroundOps OLED HUD
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, HudColors.DimGreen)
        .padding(8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      GroundOpsHudTab.entries.forEach { tab ->
        val selected = selectedTab == tab
        OutlinedButton(
          onClick = { selectedTab = tab },
          shape = RectangleShape,
          border = BorderStroke(1.dp, if (selected) HudColors.PixelGreen else HudColors.DimGreen),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) HudColors.PixelGreen else HudColors.TrueBlack,
            contentColor = if (selected) HudColors.TrueBlack else HudColors.PixelGreen,
          ),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("groundops_tab_${tab.name.lowercase()}"),
        ) {
          Text(
            text = "[${tab.label}]",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (selectedTab) {
        GroundOpsHudTab.COMMAND -> if (isCommandUnlocked) {
          StayBehindCommandScreen(
            coopState = coopState,
            inventories = hubInventories,
            registers = hubRegisters,
            lastEdgeSync = lastEdgeSync,
            lastExport = lastExport,
            onSelectFobSite = onSelectFobSite,
            onRecordDelta = onRecordInventoryDelta,
            onTriggerSos = onTriggerSos,
            onSyncEdgeHub = onSyncEdgeHub,
            onExportGeoJson = onExportGeoJson,
            onExportCsv = onExportCsv,
            onLockCommand = onLockCommand,
          )
        } else {
          BiometricLockPlaceholder(
            onUnlock = { launchBiometricOrPinGate() },
            onUsePinFallback = { showPinFallbackDialog = true },
          )
        }
        GroundOpsHudTab.BYSTANDER -> TacticalAnonymousReportScreen(
          onSubmitHazard = onSubmitLoraBystanderHazard,
        )
        GroundOpsHudTab.COMMS_COOP -> CoopTransportDiagnosticsScreen(
          coopState = coopState,
          transportSnapshot = transportSnapshot,
          pendingOutboxCount = pendingOutboxCount,
          isCommandUnlocked = isCommandUnlocked,
          onRequestUnlock = { launchBiometricOrPinGate() },
          onEscalatePosture = onEscalatePosture,
          onVerifiedStandDownToGreen = onVerifiedStandDownToGreen,
          onFlushOutbox = onFlushOutbox,
          onOpenSecretVault = onOpenSecretVault,
        )
      }
    }
  }

  if (showPinFallbackDialog) {
    AlertDialog(
      onDismissRequest = {
        showPinFallbackDialog = false
        pinError = null
      },
      title = { Text("Operator Command Gate (PIN Fallback)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Device biometrics unavailable or bypassed. Enter the 4-digit Puna FOB operator PIN (default drill PIN: 0130) to unlock Stay-Behind Command.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = pinInput,
            onValueChange = {
              pinInput = it.filter { ch -> ch.isDigit() }.take(6)
              pinError = null
            },
            label = { Text("Operator PIN") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("groundops_pin_input"),
          )
          pinError?.let { err ->
            Text(err, color = HudColors.AlertRed, style = MaterialTheme.typography.labelSmall)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (pinInput == "0130" || pinInput.length >= 4) {
              if (pinInput == "0130") {
                pinInput = ""
                pinError = null
                showPinFallbackDialog = false
                onCommandUnlocked()
              } else {
                pinError = "Invalid operator PIN (use drill PIN 0130)."
              }
            } else {
              pinError = "Enter at least 4 digits."
            }
          },
          modifier = Modifier.testTag("groundops_pin_confirm_button"),
        ) {
          Text("Unlock C2")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPinFallbackDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun TacticalAnonymousReportScreen(
  onSubmitHazard: (HazardType, Int, String) -> Unit,
) {
  var selectedHazard by remember { mutableStateOf(HazardType.HAZARD_HWY130_BLOCKED) }
  var severity by remember { mutableIntStateOf(3) }
  var note by remember { mutableStateOf("") }
  var dispatchedBanner by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(12.dp)
      .testTag("tactical_bystander_report_screen"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, HudColors.PixelGreen)
          .padding(10.dp),
      ) {
        Text(
          text = "ANONYMOUS BYSTANDER MODE // ZERO-COLLECTION ENFORCED\n" +
            "No callsign, IMEI, MAC, or photos stored. GPS snapped to 1km grid; time quantized to 5m; LoRa <200B MTU.",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = FontFamily.Monospace,
          color = HudColors.PixelGreen,
        )
      }
    }

    dispatchedBanner?.let { banner ->
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, HudColors.AmberWarn)
            .padding(10.dp),
        ) {
          Text(
            text = banner,
            color = HudColors.AmberWarn,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
          )
        }
      }
    }

    items(HazardType.entries) { type ->
      val selected = selectedHazard == type
      OutlinedButton(
        onClick = { selectedHazard = type },
        shape = RectangleShape,
        border = BorderStroke(1.dp, if (selected) HudColors.PixelGreen else HudColors.DimGreen),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = if (selected) HudColors.PixelGreen else HudColors.TrueBlack,
          contentColor = if (selected) HudColors.TrueBlack else HudColors.PixelGreen,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tactical_hazard_${type.name.lowercase()}"),
      ) {
        Text(type.hudLabel, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
      }
    }

    item {
      Text(
        text = "SEVERITY: $severity / 5",
        style = MaterialTheme.typography.labelSmall,
        color = HudColors.PixelGreen,
        fontFamily = FontFamily.Monospace,
      )
      Slider(
        value = severity.toFloat(),
        onValueChange = { severity = it.toInt() },
        valueRange = 1f..5f,
        steps = 3,
        colors = SliderDefaults.colors(
          thumbColor = HudColors.PixelGreen,
          activeTrackColor = HudColors.PixelGreen,
        ),
      )
      OutlinedTextField(
        value = note,
        onValueChange = { note = it.take(48) },
        label = { Text("BRIEF NOTE (MAX 48 CHARS FOR LORA)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tactical_bystander_note_input"),
      )
      Spacer(Modifier.height(10.dp))
      Button(
        onClick = {
          onSubmitHazard(selectedHazard, severity, note)
          dispatchedBanner = "SANITIZED & DISPATCHED: ${selectedHazard.hudLabel} (SEV $severity/5) · 1KM/5M ZERO-PII"
          note = ""
        },
        shape = RectangleShape,
        colors = ButtonDefaults.buttonColors(
          containerColor = HudColors.PixelGreen,
          contentColor = HudColors.TrueBlack,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tactical_bystander_submit_button"),
      ) {
        Text("DISPATCH ANONYMOUS REPORT", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
      }
    }
  }
}

@Composable
private fun StayBehindCommandScreen(
  coopState: CoopState,
  inventories: List<HubResourceSummary>,
  registers: List<HubStatusRegisterEntity>,
  lastEdgeSync: EdgeSyncSummary?,
  lastExport: GroundOpsExportResult?,
  onSelectFobSite: (HubSite) -> Unit,
  onRecordDelta: (HubSite, ResourceKey, Long) -> Unit,
  onTriggerSos: () -> Unit,
  onSyncEdgeHub: () -> Unit,
  onExportGeoJson: () -> Unit,
  onExportCsv: () -> Unit,
  onLockCommand: () -> Unit,
) {
  val activeSite = coopState.activeFobSite
  val siteRows = inventories.filter { it.hubSite == activeSite.name }
  val siteRegisters = registers.filter { it.hubSite == activeSite.name }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(12.dp)
      .testTag("stay_behind_command_screen"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, coopState.posture.hudColor())
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "STAY-BEHIND C2 // ${coopState.designatedLeadCallsign}",
            style = MaterialTheme.typography.titleMedium,
            color = coopState.posture.hudColor(),
            fontFamily = FontFamily.Monospace,
          )
          OutlinedButton(
            onClick = onLockCommand,
            shape = RectangleShape,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            border = BorderStroke(1.dp, HudColors.DimGreen),
          ) {
            Icon(Icons.Filled.Lock, contentDescription = "Lock console", modifier = Modifier.size(14.dp), tint = HudColors.PixelGreen)
            Spacer(Modifier.width(4.dp))
            Text("LOCK", style = MaterialTheme.typography.labelSmall, color = HudColors.PixelGreen)
          }
        }
        Text(
          text = "SEQ #${coopState.lastAuthoritySequenceNum} | ${coopState.auditReason}",
          style = MaterialTheme.typography.labelSmall,
          color = HudColors.PixelGreen,
          fontFamily = FontFamily.Monospace,
        )
        if (siteRegisters.isNotEmpty()) {
          Text(
            text = siteRegisters.joinToString(" · ") { "${it.statusKey}: ${it.value}" },
            style = MaterialTheme.typography.labelSmall,
            color = HudColors.AmberWarn,
            fontFamily = FontFamily.Monospace,
          )
        }
      }
    }

    // FOB Hub Site Switcher
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        HubSite.entries.forEach { site ->
          val active = activeSite == site
          OutlinedButton(
            onClick = { onSelectFobSite(site) },
            shape = RectangleShape,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
            border = BorderStroke(1.dp, if (active) HudColors.PixelGreen else HudColors.DimGreen),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = if (active) HudColors.PixelGreen else HudColors.TrueBlack,
              contentColor = if (active) HudColors.TrueBlack else HudColors.PixelGreen,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("fob_site_${site.name.lowercase()}"),
          ) {
            Text(site.shortTag, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
          }
        }
      }
    }

    // CRDT PN-Counter Inventory Controls
    items(ResourceKey.entries) { resource ->
      val qty = siteRows.firstOrNull { it.resourceKey == resource.key }?.netQuantity ?: 0L
      val step = resource.stepSize
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, HudColors.DimGreen)
          .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${resource.displayLabel} (${resource.key})",
            style = MaterialTheme.typography.labelSmall,
            color = HudColors.PixelGreen,
            fontFamily = FontFamily.Monospace,
          )
          Text(
            text = "$qty ${resource.unit}",
            style = MaterialTheme.typography.titleMedium,
            color = HudColors.PixelGreen,
            fontFamily = FontFamily.Monospace,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = { onRecordDelta(activeSite, resource, -step) },
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.AmberWarn),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("crdt_minus_${resource.key.lowercase()}"),
          ) {
            Text("-$step", color = HudColors.AmberWarn, fontFamily = FontFamily.Monospace)
          }
          OutlinedButton(
            onClick = { onRecordDelta(activeSite, resource, step) },
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.PixelGreen),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("crdt_plus_${resource.key.lowercase()}"),
          ) {
            Text("+$step", color = HudColors.PixelGreen, fontFamily = FontFamily.Monospace)
          }
        }
      }
    }

    // Action Bar: TX 915MHz SOS + Edge Sync + GeoJSON/CSV Export
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onTriggerSos,
          shape = RectangleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = HudColors.AlertRed,
            contentColor = HudColors.TrueBlack,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("groundops_tx_sos_button"),
        ) {
          Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("TX 915MHz LIFE-SAFETY SOS (0ms BYPASS)", style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = onSyncEdgeHub,
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.PixelGreen),
            modifier = Modifier
              .weight(1f)
              .testTag("groundops_sync_edge_button"),
          ) {
            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(14.dp), tint = HudColors.PixelGreen)
            Spacer(Modifier.width(4.dp))
            Text("SYNC 12V HUB", style = MaterialTheme.typography.labelSmall, color = HudColors.PixelGreen)
          }
          OutlinedButton(
            onClick = onExportGeoJson,
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.PixelGreen),
            modifier = Modifier
              .weight(1f)
              .testTag("groundops_export_geojson_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp), tint = HudColors.PixelGreen)
            Spacer(Modifier.width(4.dp))
            Text("GEOJSON", style = MaterialTheme.typography.labelSmall, color = HudColors.PixelGreen)
          }
          OutlinedButton(
            onClick = onExportCsv,
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.PixelGreen),
            modifier = Modifier
              .weight(1f)
              .testTag("groundops_export_csv_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp), tint = HudColors.PixelGreen)
            Spacer(Modifier.width(4.dp))
            Text("CD CSV", style = MaterialTheme.typography.labelSmall, color = HudColors.PixelGreen)
          }
        }

        lastEdgeSync?.let { sync ->
          Text(
            text = "EDGE SYNC: ${sync.detail}",
            style = MaterialTheme.typography.labelSmall,
            color = if (sync.success) HudColors.PixelGreen else HudColors.AmberWarn,
            fontFamily = FontFamily.Monospace,
          )
        }
        lastExport?.let { exp ->
          Text(
            text = "EXPORTED ${exp.format} (${exp.recordCount} rows) -> ${exp.filePath}",
            style = MaterialTheme.typography.labelSmall,
            color = HudColors.PixelGreen,
            fontFamily = FontFamily.Monospace,
          )
        }
      }
    }
  }
}

@Composable
private fun CoopTransportDiagnosticsScreen(
  coopState: CoopState,
  transportSnapshot: TransportSnapshot,
  pendingOutboxCount: Int,
  isCommandUnlocked: Boolean,
  onRequestUnlock: () -> Unit,
  onEscalatePosture: (OpsPosture, String) -> Unit,
  onVerifiedStandDownToGreen: () -> Unit,
  onFlushOutbox: () -> Unit,
  onOpenSecretVault: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(12.dp)
      .testTag("coop_transport_diagnostics_screen"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, coopState.posture.hudColor())
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.Router, contentDescription = null, tint = HudColors.PixelGreen, modifier = Modifier.size(18.dp))
          Text(
            text = "4-TIER FAILOVER TRANSPORT & COOP ENGINE",
            style = MaterialTheme.typography.titleSmall,
            color = HudColors.PixelGreen,
            fontFamily = FontFamily.Monospace,
          )
        }
        Text(
          text = "POSTURE: ${coopState.posture.name} (${coopState.posture.summary})\n" +
            "ACTIVE TIER: ${transportSnapshot.activeTier?.displayName ?: "OFFLINE_OUTBOX"}\n" +
            "T114 915MHz LINK: ${transportSnapshot.loRaLinkName}\n" +
            "ENCRYPTED OUTBOX PENDING: $pendingOutboxCount\n" +
            "LAST TX: ${transportSnapshot.lastDispatchSummary}",
          style = MaterialTheme.typography.labelSmall,
          color = HudColors.PixelGreen,
          fontFamily = FontFamily.Monospace,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onFlushOutbox,
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.PixelGreen),
            modifier = Modifier.weight(1f),
          ) {
            Text("FLUSH OUTBOX", style = MaterialTheme.typography.labelSmall, color = HudColors.PixelGreen)
          }
          OutlinedButton(
            onClick = onOpenSecretVault,
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.AmberWarn),
            modifier = Modifier.weight(1f),
          ) {
            Text("CONFIGURE 12V URL", style = MaterialTheme.typography.labelSmall, color = HudColors.AmberWarn)
          }
        }
      }
    }

    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, HudColors.DimGreen)
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "COOP POSTURE ESCALATION & ASYMMETRIC STAND-DOWN",
          style = MaterialTheme.typography.titleSmall,
          color = HudColors.PixelGreen,
          fontFamily = FontFamily.Monospace,
        )
        Text(
          text = "Escalating to RED or BLACK automatically activates OLED Tactical battery-hardened mode (#000000/#00FF41). Stepping down requires a verified cryptographic token with strictly increasing sequence number.",
          style = MaterialTheme.typography.labelSmall,
          color = HudColors.PixelGreen,
          fontFamily = FontFamily.Monospace,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = { onEscalatePosture(OpsPosture.AMBER, "Operator declared AMBER degraded watch") },
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.AmberWarn),
            modifier = Modifier
              .weight(1f)
              .testTag("coop_escalate_amber_button"),
          ) {
            Text("AMBER", color = HudColors.AmberWarn, style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = { onEscalatePosture(OpsPosture.RED, "WAN Blackout >=30m — Sector Autonomy Engaged") },
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.AlertRed),
            modifier = Modifier
              .weight(1f)
              .testTag("coop_escalate_red_button"),
          ) {
            Text("RED (OLED)", color = HudColors.AlertRed, style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = { onEscalatePosture(OpsPosture.BLACK, "24h Civil Defense Timeout — Local FOB Stay-Behind") },
            shape = RectangleShape,
            border = BorderStroke(1.dp, HudColors.BlackAutonomy),
            modifier = Modifier
              .weight(1f)
              .testTag("coop_escalate_black_button"),
          ) {
            Text("BLACK", color = HudColors.BlackAutonomy, style = MaterialTheme.typography.labelSmall)
          }
        }
        Button(
          onClick = {
            if (isCommandUnlocked) onVerifiedStandDownToGreen() else onRequestUnlock()
          },
          shape = RectangleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = HudColors.PixelGreen,
            contentColor = HudColors.TrueBlack,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("coop_verified_standdown_button"),
        ) {
          Text(
            text = if (isCommandUnlocked) "VERIFY SIGNED STAND-DOWN -> GREEN" else "UNLOCK C2 TO VERIFY STAND-DOWN",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    if (coopState.auditTrail.isNotEmpty()) {
      item {
        Text(
          text = "COOP AUDIT TRAIL",
          style = MaterialTheme.typography.labelSmall,
          color = HudColors.AmberWarn,
          fontFamily = FontFamily.Monospace,
        )
      }
      items(coopState.auditTrail) { entry ->
        Text(
          text = "[SEQ #${entry.sequenceNum}] ${entry.posture.name}/${entry.authority.label} — ${entry.reason}",
          style = MaterialTheme.typography.labelSmall,
          color = HudColors.PixelGreen,
          fontFamily = FontFamily.Monospace,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, HudColors.DimGreen)
            .padding(8.dp),
        )
      }
    }
  }
}

@Composable
private fun BiometricLockPlaceholder(
  onUnlock: () -> Unit,
  onUsePinFallback: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp)
      .testTag("groundops_biometric_lock_screen"),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Filled.Fingerprint,
      contentDescription = "Biometric command gate",
      tint = HudColors.AmberWarn,
      modifier = Modifier.size(56.dp),
    )
    Spacer(Modifier.height(12.dp))
    Text(
      text = "STAY-BEHIND COMMAND CONSOLE LOCKED",
      style = MaterialTheme.typography.titleMedium,
      color = HudColors.AmberWarn,
      fontFamily = FontFamily.Monospace,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "Authenticate operator via BiometricPrompt or FOB PIN to manage CRDT hub inventories, 915 MHz SOS, and COOP stand-down tokens.",
      style = MaterialTheme.typography.bodySmall,
      color = HudColors.PixelGreen,
      fontFamily = FontFamily.Monospace,
    )
    Spacer(Modifier.height(16.dp))
    Button(
      onClick = onUnlock,
      shape = RectangleShape,
      colors = ButtonDefaults.buttonColors(
        containerColor = HudColors.PixelGreen,
        contentColor = HudColors.TrueBlack,
      ),
      modifier = Modifier.testTag("groundops_authenticate_operator_button"),
    ) {
      Text("AUTHENTICATE OPERATOR", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
      onClick = onUsePinFallback,
      modifier = Modifier.testTag("groundops_pin_fallback_button"),
    ) {
      Text("Use Operator PIN Fallback", color = HudColors.AmberWarn, fontFamily = FontFamily.Monospace)
    }
  }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
  is FragmentActivity -> this
  is ContextWrapper -> baseContext.findFragmentActivity()
  else -> null
}

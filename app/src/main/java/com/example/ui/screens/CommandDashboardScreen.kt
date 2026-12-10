package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bystander.BystanderQueueItem
import com.example.data.DicmPhase
import com.example.data.OrchidlandDicmData
import com.example.groundops.coop.OpsPosture
import com.example.groundops.data.ResourceKey
import com.example.groundops.hud.GroundOpsCommandHubPanel
import com.example.groundops.proto.HazardType
import com.example.groundops.proto.HubSite
import com.example.watch.MultiAgencyWatchDashboardPanel
import com.example.watch.WatchCategory
import com.example.model.EmblemSitemapSpoke
import com.example.model.EmblemWheelMode
import com.example.model.HawaiiAirspaceReference
import com.example.model.HiloDowntownCamReference
import com.example.model.IslandRole
import com.example.model.MitigationStatus
import com.example.model.PlanetaryOrbitalMode
import com.example.model.SnaSignature
import com.example.model.TaskAgentArchetype
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.example.model.ThreatSeverity
import com.example.tools.AcousticStealthDefenseEngine
import com.example.tools.AcousticTelemetryInput
import com.example.tools.FaradayAuthShieldEngine
import com.example.tools.FaradayTelemetryInput
import com.example.tools.ShieldSubTab
import com.example.ui.CommandSubTab
import com.example.ui.ForensicUiState
import com.example.ui.PrimaryDestination
import com.example.ui.ThreatUiState
import com.example.ui.components.EmptySectorStateCard
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import com.example.ui.components.SeverityBadge
import java.util.Locale

@Composable
fun CommandDashboardScreen(
  forensicState: ForensicUiState,
  threatsState: ThreatUiState,
  selectedSector: ThreatSector,
  isSaving: Boolean,
  onSelectSubTab: (CommandSubTab) -> Unit,
  onSelectSector: (ThreatSector) -> Unit,
  onCreateThreat: (
    sector: ThreatSector,
    title: String,
    summary: String,
    severity: ThreatSeverity,
    agent: TaskAgentArchetype,
    sna: SnaSignature,
    indicators: List<String>,
  ) -> Unit,
  onAddSampleThreat: (ThreatSector) -> Unit,
  onAdvanceMitigation: (ThreatRecord) -> Unit,
  onDeleteThreat: (String) -> Unit,
  onSelectDicmPhase: (DicmPhase) -> Unit,
  onToggleIsolateSnaNode: (String) -> Unit,
  onResetSnaIsolation: () -> Unit,
  onOpenFullScreenMap: () -> Unit,
  onRefreshTfrs: () -> Unit,
  onRefreshAdsb: () -> Unit,
  onSpeakBriefing: (String, String) -> Unit,
  modifier: Modifier = Modifier,
  onSelectShieldTab: (ShieldSubTab) -> Unit = {},
  onUpdateAcoustic: (AcousticTelemetryInput) -> Unit = {},
  onUpdateFaraday: (FaradayTelemetryInput) -> Unit = {},
  onCreateCase: (String, String, ThreatSector, Double, Double, String) -> Unit = { _, _, _, _, _, _ -> },
  onOpenForensicLab: () -> Unit = {},
  onScrapeLiveSocialFeeds: (String?) -> Unit = {},
  onIngestWatchPayload: (String) -> Unit = {},
  onSelectWatchCategory: (WatchCategory?) -> Unit = {},
  onRunWatchBriefing: () -> Unit = {},
  onLocateConvergenceOnMap: (Double, Double) -> Unit = { _, _ -> },
  onGroundOpsCommandUnlocked: () -> Unit = {},
  onGroundOpsLockCommand: () -> Unit = {},
  onSubmitLoraBystanderHazard: (HazardType, Int, String) -> Unit = { _, _, _ -> },
  onRecordHubInventoryDelta: (HubSite, ResourceKey, Long) -> Unit = { _, _, _ -> },
  onSelectActiveFobSite: (HubSite) -> Unit = {},
  onTriggerGroundOpsSos: () -> Unit = {},
  onEscalateCoopPosture: (OpsPosture, String) -> Unit = { _, _ -> },
  onVerifyStandDownToGreen: () -> Unit = {},
  onFlushGroundOpsOutbox: () -> Unit = {},
  onSyncLocalEdgeHub: () -> Unit = {},
  onExportGroundOpsGeoJson: () -> Unit = {},
  onExportGroundOpsCsv: () -> Unit = {},
  rsvpedDialogueIds: Set<String> = emptySet(),
  onToggleDialogueRsvp: (String) -> Unit = {},
  onSelectRole: (IslandRole) -> Unit = {},
  onSelectWheelMode: (EmblemWheelMode) -> Unit = {},
  onSelectSitemapSpoke: (EmblemSitemapSpoke) -> Unit = {},
  onOpenRolePrimaryAction: () -> Unit = {},
  bystanderQueue: List<BystanderQueueItem> = emptyList(),
  onOpenAnonymousBystanderReport: () -> Unit = {},
  onPromoteAnonymousReport: (BystanderQueueItem) -> Unit = {},
  onReplyToAnonymousReport: (String, String) -> Unit = { _, _ -> },
  onOpenFullScreenRoundtable: () -> Unit = {},
  onChangeOrbitalMode: (PlanetaryOrbitalMode) -> Unit = {},
  onAmbientMotionPreferenceChanged: (Boolean) -> Unit = {},
  onToggleReducedMotion: (Boolean) -> Unit = {},
  onFocusedNodeChanged: (String?) -> Unit = {},
  onNavigateToPrimaryDestination: (PrimaryDestination) -> Unit = {},
  onOpenSecretManager: () -> Unit = {},
) {
  var showAddThreatDialog by remember { mutableStateOf(false) }
  var showCareRequestDialog by remember { mutableStateOf(false) }
  val activeThreatCount = (threatsState as? ThreatUiState.Success)?.threats?.size ?: 0

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    // Sub-tab switcher with active state highlighting (no reloads)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CommandSubTab.entries.forEach { tab ->
        val selected = forensicState.commandSubTab == tab
        FilterChip(
          selected = selected,
          onClick = { onSelectSubTab(tab) },
          label = { Text(tab.label) },
          colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier.testTag("command_subtab_${tab.name.lowercase(Locale.US)}"),
        )
      }
      OutlinedButton(
        onClick = onOpenFullScreenMap,
        modifier = Modifier.testTag("launch_fullscreen_map_button"),
      ) {
        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Full-Screen Map")
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    when (forensicState.commandSubTab) {
      CommandSubTab.ROUNDTABLE -> ImmersiveRoundtableDashboard(
        isFullScreen = false,
        onToggleFullScreen = { if (it) onOpenFullScreenRoundtable() },
        onNavigateToCommandTab = onSelectSubTab,
        onOpenFullScreenMap = onOpenFullScreenMap,
        initialAmbientMotionEnabled = forensicState.ambientOrbitEnabled,
        orbitalMode = forensicState.orbitalMode,
        onChangeOrbitalMode = onChangeOrbitalMode,
        onAmbientMotionPreferenceChanged = onAmbientMotionPreferenceChanged,
        reducedMotionEnabled = forensicState.reducedMotionEnabled,
        onToggleReducedMotion = onToggleReducedMotion,
        initialFocusedNodeId = forensicState.lastFocusedSatelliteId,
        onFocusedNodeChanged = onFocusedNodeChanged,
        activeThreatCount = activeThreatCount,
        adsbTrackCount = forensicState.adsbTracks.size,
        secretCount = forensicState.secretVaultState.entries.size,
        eonetHazardCount = forensicState.eonetEvents.size,
        onNavigateToPrimaryDestination = onNavigateToPrimaryDestination,
        onOpenSecretManager = onOpenSecretManager,
        onOpenAnonymousBystanderReport = onOpenAnonymousBystanderReport,
        modifier = Modifier.weight(1f).fillMaxWidth(),
      )
      CommandSubTab.OVERVIEW -> LazyColumn(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        item(key = "malama-overview-hub") {
          MalamaCommandOverviewPanel(
            forensicState = forensicState,
            activeThreatCount = activeThreatCount,
            rsvpedDialogueIds = rsvpedDialogueIds,
            onSelectCommandTab = onSelectSubTab,
            onToggleDialogueRsvp = onToggleDialogueRsvp,
            onOpenFullScreenMap = onOpenFullScreenMap,
            onRequestCommunityCare = { showCareRequestDialog = true },
            onSelectRole = onSelectRole,
            onSelectWheelMode = onSelectWheelMode,
            onSelectSitemapSpoke = onSelectSitemapSpoke,
            onOpenRolePrimaryAction = onOpenRolePrimaryAction,
          )
        }
      }
      CommandSubTab.WATCH_OPS -> MultiAgencyWatchDashboardPanel(
        watchState = forensicState.watchState,
        coopPostureLabel = "${forensicState.coopState.posture.name} · ${forensicState.coopState.authority.label}",
        bystanderQueue = bystanderQueue,
        onScrapeLiveFeeds = onScrapeLiveSocialFeeds,
        onIngestSocialPayload = onIngestWatchPayload,
        onSelectCategory = onSelectWatchCategory,
        onRunGeminiWatchBriefing = onRunWatchBriefing,
        onLocateOnMap = onLocateConvergenceOnMap,
        onOpenAnonymousBystanderReport = onOpenAnonymousBystanderReport,
        onPromoteAnonymousReport = onPromoteAnonymousReport,
        onReplyToAnonymousReport = onReplyToAnonymousReport,
      )
      CommandSubTab.GROUND_OPS -> GroundOpsCommandHubPanel(
        coopState = forensicState.coopState,
        transportSnapshot = forensicState.transportSnapshot,
        pendingOutboxCount = forensicState.pendingOutboxCount,
        hubInventories = forensicState.hubInventories,
        hubRegisters = forensicState.hubRegisters,
        isCommandUnlocked = forensicState.isGroundOpsCommandUnlocked,
        lastEdgeSync = forensicState.lastEdgeSync,
        lastExport = forensicState.lastGroundOpsExport,
        onCommandUnlocked = onGroundOpsCommandUnlocked,
        onLockCommand = onGroundOpsLockCommand,
        onSubmitLoraBystanderHazard = onSubmitLoraBystanderHazard,
        onRecordInventoryDelta = onRecordHubInventoryDelta,
        onSelectFobSite = onSelectActiveFobSite,
        onTriggerSos = onTriggerGroundOpsSos,
        onEscalatePosture = onEscalateCoopPosture,
        onVerifiedStandDownToGreen = onVerifyStandDownToGreen,
        onFlushOutbox = onFlushGroundOpsOutbox,
        onSyncEdgeHub = onSyncLocalEdgeHub,
        onExportGeoJson = onExportGroundOpsGeoJson,
        onExportCsv = onExportGroundOpsCsv,
        onOpenSecretVault = onOpenSecretManager,
      )
      CommandSubTab.COMMUNITY_CARE -> LazyColumn(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        item(key = "community-care-panel") {
          CommunityCareWorkspacePanel(
            rsvpedDialogueIds = rsvpedDialogueIds,
            onToggleDialogueRsvp = onToggleDialogueRsvp,
            onRequestCommunityCare = { showCareRequestDialog = true },
            onOpenWatchDesk = { onSelectSubTab(CommandSubTab.WATCH_OPS) },
            onOpenAnonymousBystanderReport = onOpenAnonymousBystanderReport,
            activeRole = forensicState.activeRole,
          )
        }
      }
      CommandSubTab.THREATS -> SevenSectorThreatConsole(
        threatsState = threatsState,
        selectedSector = selectedSector,
        isSaving = isSaving,
        onSelectSector = onSelectSector,
        onOpenAddDialog = { showAddThreatDialog = true },
        onAddSample = { onAddSampleThreat(selectedSector) },
        onAdvanceMitigation = onAdvanceMitigation,
        onDeleteThreat = onDeleteThreat,
        onSpeakBriefing = onSpeakBriefing,
      )
      CommandSubTab.DICM -> OrchidlandDicmWorkspace(
        forensicState = forensicState,
        onSelectPhase = onSelectDicmPhase,
        onToggleIsolateNode = onToggleIsolateSnaNode,
        onResetIsolation = onResetSnaIsolation,
        onSpeakBriefing = onSpeakBriefing,
      )
      CommandSubTab.SHIELD -> ShieldMonitoringPanel(
        forensicState = forensicState,
        threatsState = threatsState,
        isSaving = isSaving,
        onSelectShieldTab = onSelectShieldTab,
        onUpdateAcoustic = onUpdateAcoustic,
        onUpdateFaraday = onUpdateFaraday,
        onLogAcousticThreat = { input, report ->
          val draft = AcousticStealthDefenseEngine.toThreatDraft("local", input, report)
          onCreateThreat(
            draft.sectorEnum(),
            draft.title,
            draft.summary.orEmpty(),
            draft.severityEnum(),
            draft.agentEnum(),
            draft.snaEnum(),
            draft.safeIndicators(),
          )
        },
        onLogFaradayThreat = { input, report ->
          val draft = FaradayAuthShieldEngine.toThreatDraft("local", input, report)
          onCreateThreat(
            draft.sectorEnum(),
            draft.title,
            draft.summary.orEmpty(),
            draft.severityEnum(),
            draft.agentEnum(),
            draft.snaEnum(),
            draft.safeIndicators(),
          )
        },
        onFileFaradayCase = { input, report ->
          val dossier = FaradayAuthShieldEngine.toCaseDraft(
            userId = "local",
            lat = OrchidlandDicmData.ORCHIDLAND_LAT,
            lon = OrchidlandDicmData.ORCHIDLAND_LON,
            input = input,
            report = report,
          )
          onCreateCase(
            dossier.caseNumber,
            dossier.title,
            dossier.sectorEnum(),
            dossier.latitude,
            dossier.longitude,
            dossier.notes.orEmpty(),
          )
        },
        onOpenDicmSna = { onSelectSubTab(CommandSubTab.DICM) },
        onOpenForensicLab = onOpenForensicLab,
        onSpeakBriefing = onSpeakBriefing,
      )
      CommandSubTab.AIRSPACE -> HawaiiAirspacePanel(
        forensicState = forensicState,
        onRefreshTfrs = onRefreshTfrs,
        onRefreshAdsb = onRefreshAdsb,
        onOpenFullScreenMap = onOpenFullScreenMap,
      )
      CommandSubTab.HILO_CAM -> HiloDowntownCamPanel(
        activeRole = forensicState.activeRole,
        onOpenFullScreenMap = onOpenFullScreenMap,
      )
    }
  }

  if (showAddThreatDialog) {
    AddThreatDialog(
      initialSector = selectedSector,
      onDismiss = { showAddThreatDialog = false },
      onSubmit = { sec, title, summary, sev, agent, sna, indicators ->
        onCreateThreat(sec, title, summary, sev, agent, sna, indicators)
        showAddThreatDialog = false
      },
    )
  }

  if (showCareRequestDialog) {
    RequestCommunityCareDialog(
      onDismiss = { showCareRequestDialog = false },
      onSubmitCareRequest = { title, summary, sector, severity, district ->
        onCreateCase(
          "CARE-${System.currentTimeMillis() % 10000}",
          title,
          sector,
          OrchidlandDicmData.ORCHIDLAND_LAT,
          OrchidlandDicmData.ORCHIDLAND_LON,
          "District: $district · Priority: ${severity.label} · $summary",
        )
        showCareRequestDialog = false
      },
    )
  }
}

@Composable
private fun SevenSectorThreatConsole(
  threatsState: ThreatUiState,
  selectedSector: ThreatSector,
  isSaving: Boolean,
  onSelectSector: (ThreatSector) -> Unit,
  onOpenAddDialog: () -> Unit,
  onAddSample: () -> Unit,
  onAdvanceMitigation: (ThreatRecord) -> Unit,
  onDeleteThreat: (String) -> Unit,
  onSpeakBriefing: (String, String) -> Unit,
) {
  val allThreats = (threatsState as? ThreatUiState.Success)?.threats.orEmpty()
  val sectorCounts = remember(allThreats) {
    ThreatSector.entries.associateWith { sec ->
      allThreats.count { it.sectorEnum() == sec }
    }
  }
  val filtered = remember(allThreats, selectedSector) {
    allThreats.filter { it.sectorEnum() == selectedSector }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // 7-Sector Navigation Strip with active highlighting & counts
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ThreatSector.entries.forEach { sector ->
        val isSelected = selectedSector == sector
        val count = sectorCounts[sector] ?: 0
        FilterChip(
          selected = isSelected,
          onClick = { onSelectSector(sector) },
          label = { Text("${sector.label} ($count)") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
          ),
          modifier = Modifier.testTag("sector_pill_${sector.firestoreKey}"),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${selectedSector.label} Sector Workspace",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = selectedSector.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = onOpenAddDialog,
        enabled = !isSaving,
        modifier = Modifier.testTag("log_threat_button"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Log Threat")
      }
    }

    when (threatsState) {
      ThreatUiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is ThreatUiState.Error -> {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = if (threatsState.isPermissionDenied) "Firestore Access Denied" else "Firestore Stream Error",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              text = threatsState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }
      is ThreatUiState.Success -> {
        val adaptiveLayout = com.example.ui.theme.LocalAdaptiveLayout.current
        LazyColumn(
          contentPadding = PaddingValues(horizontal = adaptiveLayout.contentHorizontalPadding, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          if (filtered.isEmpty()) {
            item(key = "empty-${selectedSector.firestoreKey}") {
              EmptySectorStateCard(
                sectorLabel = selectedSector.label,
                sectorSubtitle = selectedSector.subtitle,
                onLogThreat = onOpenAddDialog,
                onAddSample = onAddSample,
              )
            }
          } else {
            item(key = "threat-grid-${selectedSector.firestoreKey}") {
              com.example.ui.theme.AdaptiveCardGrid(
                items = filtered,
                columns = adaptiveLayout.gridColumnCount,
                horizontalSpacing = 12.dp,
                verticalSpacing = 12.dp,
              ) { threat ->
                ThreatRecordCard(
                  threat = threat,
                  onAdvanceMitigation = { onAdvanceMitigation(threat) },
                  onDelete = { onDeleteThreat(threat.id) },
                  onSpeak = {
                    onSpeakBriefing(
                      threat.title,
                      "${threat.severityEnum().label} threat in ${threat.sectorEnum().label}. ${threat.summary.orEmpty()}",
                    )
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreatRecordCard(
  threat: ThreatRecord,
  onAdvanceMitigation: () -> Unit,
  onDelete: () -> Unit,
  onSpeak: () -> Unit,
) {
  val status = threat.statusEnum()
  val isLocked = status == MitigationStatus.MITIGATED
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("threat_card_${threat.id}"),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          SeverityBadge(threat.severityEnum())
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = threat.agentEnum().code,
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_threat_${threat.id}"),
        ) {
          Icon(
            Icons.Filled.Delete,
            contentDescription = "Delete threat ${threat.title}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(threat.title, style = MaterialTheme.typography.titleMedium)

      if (!threat.summary.isNullOrBlank()) {
        Text(
          text = threat.summary,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = "SNA Signature: ${threat.snaEnum().label}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      val indicators = threat.safeIndicators()
      if (indicators.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          indicators.forEach { ind ->
            AssistChip(
              onClick = onSpeak,
              label = { Text(ind, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Status: ${status.label}",
          style = MaterialTheme.typography.labelLarge,
          color = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
        )
        if (!isLocked) {
          OutlinedButton(
            onClick = onAdvanceMitigation,
            modifier = Modifier.testTag("advance_threat_${threat.id}"),
          ) {
            Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              if (status == MitigationStatus.OPEN) "Contain" else "Mark Mitigated",
            )
          }
        } else {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "MITIGATED · LOCKED",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddThreatDialog(
  initialSector: ThreatSector,
  onDismiss: () -> Unit,
  onSubmit: (
    sector: ThreatSector,
    title: String,
    summary: String,
    severity: ThreatSeverity,
    agent: TaskAgentArchetype,
    sna: SnaSignature,
    indicators: List<String>,
  ) -> Unit,
) {
  var sector by remember { mutableStateOf(initialSector) }
  var title by remember { mutableStateOf("") }
  var summary by remember { mutableStateOf("") }
  var severity by remember { mutableStateOf(ThreatSeverity.WARNING) }
  var agent by remember { mutableStateOf(TaskAgentArchetype.SIGINT_AG) }
  var sna by remember { mutableStateOf(SnaSignature.LOW_DEGREE_HIGH_BETWEENNESS) }
  var indicatorsRaw by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Log Verified Threat Record") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Sector", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ThreatSector.entries.forEach { s ->
            FilterChip(
              selected = sector == s,
              onClick = { sector = s },
              label = { Text(s.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title (3–120 chars)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("threat_title_input"),
        )
        OutlinedTextField(
          value = summary,
          onValueChange = { summary = it },
          label = { Text("Operational Summary") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Severity", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ThreatSeverity.entries.forEach { sev ->
            FilterChip(
              selected = severity == sev,
              onClick = { severity = sev },
              label = { Text(sev.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Text("Task Agent Archetype", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TaskAgentArchetype.entries.forEach { ag ->
            FilterChip(
              selected = agent == ag,
              onClick = { agent = ag },
              label = { Text(ag.code, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Text("SNA Signature", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SnaSignature.entries.forEach { sig ->
            FilterChip(
              selected = sna == sig,
              onClick = { sna = sig },
              label = { Text(sig.label.take(22), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = indicatorsRaw,
          onValueChange = { indicatorsRaw = it },
          label = { Text("Indicators (comma-separated)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val indList = indicatorsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
          onSubmit(sector, title, summary, severity, agent, sna, indList)
        },
        enabled = title.trim().length >= 3,
        modifier = Modifier.testTag("submit_threat_button"),
      ) {
        Text("Save to Firestore")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun HawaiiAirspacePanel(
  forensicState: ForensicUiState,
  onRefreshTfrs: () -> Unit,
  onRefreshAdsb: () -> Unit,
  onOpenFullScreenMap: () -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      MalamaSubScreenHeroHeader(
        eyebrow = "Hawaiʻi Aviation & PTA",
        title = "Island Airspace Intelligence",
        subtitle = "FAA Hawaiʻi TFR advisories, Pohakuloa Restricted notices, and live OpenSky ADS-B tracks.",
        icon = Icons.Filled.FlightTakeoff,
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Hawaiʻi Island Airspace & PTA", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onOpenFullScreenMap) {
              Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Open Map")
            }
          }
          Text(
            text = "${forensicState.ptaNotice.areaId}: ${forensicState.ptaNotice.statusText} (Ceiling ${forensicState.ptaNotice.ceilingFeet} ft MSL)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Windows: ${forensicState.ptaNotice.activeWindows.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRefreshTfrs, enabled = !forensicState.isLoadingTfrs) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (forensicState.isLoadingTfrs) "Loading TFRs..." else "Fetch FAA TFRs")
            }
            OutlinedButton(onClick = onRefreshAdsb, enabled = !forensicState.isLoadingAdsb) {
              Icon(Icons.Filled.FlightTakeoff, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (forensicState.isLoadingAdsb) "Polling..." else "Poll OpenSky ADS-B")
            }
          }
          forensicState.tfrStatusNote?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
          }
          forensicState.adsbStatusNote?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
          }
        }
      }
    }

    items(HawaiiAirspaceReference.staticZones, key = { it.id }) { zone ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(zone.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Class ${zone.classificationCode}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
          Text(
            text = "${zone.floorFeet}–${zone.ceilingFeet} ft MSL · Radius ${zone.radiusNm} NM",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(zone.advisory, style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}

@Composable
private fun HiloDowntownCamPanel(
  activeRole: IslandRole,
  onOpenFullScreenMap: () -> Unit,
) {
  val context = LocalContext.current
  val cam = HiloDowntownCamReference.HILO_BAY_CAM
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    MalamaSubScreenHeroHeader(
      eyebrow = "East Hawaiʻi Visual Feed",
      title = cam.name,
      subtitle = cam.streetAddress,
      icon = Icons.Filled.Videocam,
      tone = IslandTone.SAGE,
      activeRole = activeRole,
    )
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
          }
          Column {
            Text(cam.name, style = MaterialTheme.typography.titleMedium)
            Text(cam.streetAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Text(
          text = String.format(Locale.US, "Coordinates: %.4f° N, %.4f° W", cam.latitude, -cam.longitude),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(cam.refreshHint, style = MaterialTheme.typography.bodyMedium)

        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = "Bandwidth Advisory: ${cam.bandwidthWarning}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(12.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = {
              val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cam.pageUrl))
              runCatching { context.startActivity(intent) }
            },
            modifier = Modifier.testTag("open_hilo_cam_portal_button"),
          ) {
            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open Official Hilo Portal")
          }
          OutlinedButton(onClick = onOpenFullScreenMap) {
            Text("Locate on Map")
          }
        }
      }
    }
  }
}

package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.bystander.AnonymousBystanderProvider
import com.example.model.ThreatSector
import com.example.ui.AuthHelper
import com.example.ui.CommandSubTab
import com.example.ui.ForensicViewModel
import com.example.ui.PrimaryDestination
import com.example.ui.ThreatDashboardViewModel
import com.example.ui.components.AccessibilitySettingsDialog
import com.example.ui.components.ActiveRoleBadgePill
import com.example.ui.components.FloatingAudioPlayerBar
import com.example.ui.components.MalamaEmblemBadge
import com.example.ui.components.PiPMiniMapOverlay
import com.example.ui.components.QuickEmblemWheelDialog
import com.example.ui.theme.ThemePosture
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeriScopeAppShell(
  currentUserId: String,
  userDisplayName: String?,
  threatViewModel: ThreatDashboardViewModel,
  forensicViewModel: ForensicViewModel,
  onOpenAnonymousBystanderReport: () -> Unit = {},
  onOpenDisclosures: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val forensicState by forensicViewModel.uiState.collectAsStateWithLifecycle()
  val audioState by forensicViewModel.audioState.collectAsStateWithLifecycle()
  val bystanderQueue by AnonymousBystanderProvider.previewTransport.queue.collectAsStateWithLifecycle()
  val threatsState by threatViewModel.threatsState.collectAsStateWithLifecycle()
  val casesState by threatViewModel.casesState.collectAsStateWithLifecycle()
  val selectedSector by threatViewModel.selectedSector.collectAsStateWithLifecycle()
  val actionMessage by threatViewModel.actionMessage.collectAsStateWithLifecycle()
  val isSaving by threatViewModel.isSaving.collectAsStateWithLifecycle()

  var showA11yDialog by remember { mutableStateOf(false) }
  var showQuickEmblemWheel by remember { mutableStateOf(false) }
  var showSecretManager by remember { mutableStateOf(false) }

  val greetingFirstName = remember(userDisplayName, currentUserId) {
    val raw = userDisplayName?.trim().orEmpty()
    when {
      raw.contains(" ") -> raw.substringBefore(" ")
      raw.contains("@") -> raw.substringBefore("@").replaceFirstChar { it.uppercase() }
      raw.isNotBlank() -> raw
      else -> "Member"
    }
  }

  LaunchedEffect(currentUserId) {
    threatViewModel.setAuthenticatedUser(currentUserId)
  }

  LaunchedEffect(actionMessage) {
    val msg = actionMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    threatViewModel.clearMessage()
  }

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      forensicViewModel.startDeviceGpsTracking()
    } else {
      scope.launch {
        snackbarHostState.showSnackbar("Location permission denied; map stays anchored on Orchidland coordinates.")
      }
    }
  }

  fun toggleGpsWithPermission() {
    if (forensicState.isTrackingGps) {
      forensicViewModel.stopDeviceGpsTracking()
      return
    }
    val hasFine = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    if (hasFine) {
      forensicViewModel.startDeviceGpsTracking()
    } else {
      locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }
  }

  // On-Device Encrypted Secret Manager Screen
  if (showSecretManager) {
    SecretManagerScreen(
      vaultState = forensicState.secretVaultState,
      onSaveSecret = { id, slot, label, cat, value, notes ->
        forensicViewModel.saveSecretEntry(id, slot, label, cat, value, notes)
      },
      onDeleteSecret = { forensicViewModel.deleteSecretEntry(it) },
      onWipeVault = { forensicViewModel.wipeAllSecrets() },
      onClearStatus = { forensicViewModel.clearSecretVaultStatus() },
      onClose = { showSecretManager = false },
    )
    return
  }

  // Full-Viewport Near-3D Collaborative Community Roundtable Mode
  if (forensicState.isFullScreenRoundtable) {
    ImmersiveRoundtableDashboard(
      isFullScreen = true,
      onToggleFullScreen = { forensicViewModel.setFullScreenRoundtable(it) },
      onNavigateToCommandTab = { tab ->
        forensicViewModel.setFullScreenRoundtable(false)
        forensicViewModel.selectCommandSubTab(tab)
      },
      onOpenFullScreenMap = {
        forensicViewModel.setFullScreenRoundtable(false)
        forensicViewModel.setFullScreenMap(true)
      },
    )
    return
  }

  // Full-Screen Immersive Geospatial Mode takes over the entire viewport when enabled
  if (forensicState.isFullScreenMap) {
    FullScreenGeospatialViewer(
      uiState = forensicState,
      onExitFullScreen = { forensicViewModel.setFullScreenMap(false) },
      onInteraction = { forensicViewModel.revealMapHudTemporarily() },
      onViewportChanged = { lat, lon, zoom, rot ->
        forensicViewModel.updateViewport(lat, lon, zoom, rot)
      },
      onResetCenter = { forensicViewModel.resetOrientationAndCenter() },
      onSelectVisualMode = { forensicViewModel.setVisualMode(it) },
      onSelectSplitMode = { forensicViewModel.setSplitMode(it) },
      onSelectAltitudeBand = { forensicViewModel.setAltitudeBand(it) },
      onSelectTemporalWindow = { forensicViewModel.setTemporalWindow(it) },
      onToggleLayer = { forensicViewModel.toggleLayer(it) },
      onToggleLegend = { forensicViewModel.toggleLegendDialog(it) },
      onAddWaypoint = { label, lat, lon -> forensicViewModel.addWaypoint(label, lat, lon) },
      onToggleGpsTracking = { toggleGpsWithPermission() },
      onSelectBaseLayer = { forensicViewModel.setBaseLayer(it) },
      onSetArMode = { forensicViewModel.setArMode(it) },
      onSetCopilotOpen = { forensicViewModel.setCopilotOpen(it) },
      onSubmitCopilotPrompt = { forensicViewModel.submitCopilotPrompt(it) },
      onApplyCopilotRecommendations = { forensicViewModel.applyCopilotRecommendations(it) },
      onPrefetchTiles = { forensicViewModel.preloadPredictiveTiles() },
      onSaveVault = { forensicViewModel.saveEncryptedSnapshot() },
      onRestoreVault = { forensicViewModel.restoreEncryptedSnapshot() },
      onZoomIn = { forensicViewModel.zoomIn() },
      onZoomOut = { forensicViewModel.zoomOut() },
      onResetNorth = { forensicViewModel.resetNorthRotation() },
      onToggleControlsCollapsed = { forensicViewModel.toggleControlsCollapsed() },
      onSelectDopplerSite = { forensicViewModel.selectDopplerSite(it) },
      onChangeDopplerOpacity = { forensicViewModel.setDopplerOpacity(it) },
      onRefreshDoppler = { forensicViewModel.refreshDopplerRadar() },
      onToggleAdsbAutoRefresh = { forensicViewModel.toggleAdsbAutoRefresh() },
      onRefreshAdsb = { forensicViewModel.refreshAdsbTraffic() },
      onSelectAdsbTrack = { forensicViewModel.selectAdsbTrack(it) },
      onCenterOnAdsbTrack = { forensicViewModel.centerOnAdsbTrack(it) },
    )
    return
  }

  // Back button on non-Command tabs returns smoothly to Command center
  if (forensicState.activeDestination != PrimaryDestination.COMMAND) {
    BackHandler {
      forensicViewModel.navigateTo(PrimaryDestination.COMMAND)
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp
    val isDarkPosture = forensicState.themePosture == ThemePosture.VOLCANIC_DARK

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        Column {
          TopAppBar(
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { showQuickEmblemWheel = true }
                  .padding(horizontal = 4.dp, vertical = 4.dp)
                  .testTag("topbar_emblem_hub_button"),
              ) {
                MalamaEmblemBadge(size = 38.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "Aloha, $greetingFirstName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  ActiveRoleBadgePill(role = forensicState.activeRole)
                }
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
            actions = {
              IconButton(
                onClick = { forensicViewModel.toggleThemePosture() },
                modifier = Modifier.testTag("topbar_theme_toggle_button"),
              ) {
                Icon(
                  imageVector = if (isDarkPosture) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription = if (isDarkPosture) "Switch to Warm Linen light mode" else "Switch to Volcanic Night dark mode",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = { showSecretManager = true },
                modifier = Modifier.testTag("topbar_secret_manager_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Key,
                  contentDescription = "Open on-device encrypted Secret Manager",
                  tint = if (forensicState.secretVaultState.entries.isNotEmpty()) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
              }
              IconButton(
                onClick = { forensicViewModel.setFullScreenMap(true) },
                modifier = Modifier.testTag("topbar_fullscreen_map_button"),
              ) {
                Icon(
                  Icons.Filled.Map,
                  contentDescription = "Open full-screen geospatial map",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(
                onClick = {
                  val nextAudio = !forensicState.visualAudioEnabled
                  forensicViewModel.setAccessibilityOptions(visualAudioEnabled = nextAudio)
                  if (nextAudio) {
                    forensicViewModel.speakSectionIfEnabled(
                      "VeriScope Overview",
                      "Visual audio enabled on ${forensicState.activeDestination.label}.",
                      forceSpeak = true,
                    )
                  } else {
                    forensicViewModel.audioManager.stop()
                  }
                },
                modifier = Modifier.testTag("topbar_audio_toggle_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription = "Toggle visual audio narration",
                  tint = if (forensicState.visualAudioEnabled) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
              }
              IconButton(
                onClick = { showA11yDialog = true },
                modifier = Modifier.testTag("topbar_a11y_button"),
              ) {
                Icon(
                  Icons.Filled.AccessibilityNew,
                  contentDescription = "Accessibility and overlay settings",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  scope.launch {
                    threatViewModel.setAuthenticatedUser(null)
                    AuthHelper.signOut(context)
                  }
                },
                modifier = Modifier.testTag("sign_out_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.ExitToApp,
                  contentDescription = stringResource(R.string.sign_out),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      },
      bottomBar = {
        if (!useRail) {
          Column {
            FloatingAudioPlayerBar(
              audioState = audioState,
              onPauseResume = { forensicViewModel.audioManager.pauseOrResume() },
              onSkip = { forensicViewModel.audioManager.skipNext() },
              onStop = { forensicViewModel.audioManager.stop() },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              tonalElevation = 0.dp,
            ) {
              PrimaryDestination.entries.forEach { dest ->
                NavigationBarItem(
                  selected = forensicState.activeDestination == dest,
                  onClick = { forensicViewModel.navigateTo(dest) },
                  icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                  label = { Text(dest.label, maxLines = 1) },
                  colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  modifier = Modifier.testTag("nav_${dest.route}"),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            PrimaryDestination.entries.forEach { dest ->
              NavigationRailItem(
                selected = forensicState.activeDestination == dest,
                onClick = { forensicViewModel.navigateTo(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                  indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  selectedIconColor = MaterialTheme.colorScheme.onSurface,
                  selectedTextColor = MaterialTheme.colorScheme.onSurface,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          Column(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
              FloatingAudioPlayerBar(
                audioState = audioState,
                onPauseResume = { forensicViewModel.audioManager.pauseOrResume() },
                onSkip = { forensicViewModel.audioManager.skipNext() },
                onStop = { forensicViewModel.audioManager.stop() },
              )
            }

            AnimatedContent(
              targetState = forensicState.activeDestination,
              transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
              },
              label = "veriscope_destination_transition",
              modifier = Modifier.weight(1f).fillMaxSize(),
            ) { dest ->
              when (dest) {
                PrimaryDestination.COMMAND -> CommandDashboardScreen(
                  forensicState = forensicState,
                  threatsState = threatsState,
                  selectedSector = selectedSector,
                  isSaving = isSaving,
                  onSelectSubTab = { forensicViewModel.selectCommandSubTab(it) },
                  onSelectSector = { threatViewModel.selectSector(it) },
                  onCreateThreat = { sec, title, summary, sev, agent, sna, ind ->
                    threatViewModel.createThreat(sec, title, summary, sev, agent, sna, ind)
                  },
                  onAddSampleThreat = { threatViewModel.loadSampleRecordForSector(it) },
                  onAdvanceMitigation = { threatViewModel.advanceMitigationStatus(it) },
                  onDeleteThreat = { threatViewModel.deleteThreat(it) },
                  onSelectDicmPhase = { forensicViewModel.selectDicmPhase(it) },
                  onToggleIsolateSnaNode = { forensicViewModel.toggleIsolateSnaNode(it) },
                  onResetSnaIsolation = { forensicViewModel.resetSnaIsolation() },
                  onOpenFullScreenMap = { forensicViewModel.setFullScreenMap(true) },
                  onRefreshTfrs = { forensicViewModel.refreshHawaiiTfrs() },
                  onRefreshAdsb = { forensicViewModel.refreshAdsbTraffic() },
                  onSelectShieldTab = { forensicViewModel.selectShieldTab(it) },
                  onUpdateAcoustic = { forensicViewModel.updateAcousticTelemetry(it) },
                  onUpdateFaraday = { forensicViewModel.updateFaradayTelemetry(it) },
                  onCreateCase = { num, title, sec, lat, lon, notes ->
                    threatViewModel.createCaseDossier(num, title, sec, lat, lon, notes)
                  },
                  onOpenForensicLab = { forensicViewModel.navigateTo(PrimaryDestination.LAB) },
                  onRunBtamBriefing = { forensicViewModel.runBtamGeminiBriefing() },
                  onLogBtamReassessment = { forensicViewModel.logBtamReassessment() },
                  onSyncBtamWebhooks = { forensicViewModel.syncIntelSignalsToBtam() },
                  onLocateConvergenceOnMap = { lat, lon -> forensicViewModel.focusMapOnCoordinates(lat, lon) },
                  onSpeakBriefing = { title, body ->
                    forensicViewModel.speakSectionIfEnabled(title, body, forceSpeak = true)
                  },
                  rsvpedDialogueIds = forensicState.rsvpedDialogueIds,
                  onToggleDialogueRsvp = { forensicViewModel.toggleDialogueRsvp(it) },
                  onSelectRole = { forensicViewModel.selectActiveRole(it) },
                  onSelectWheelMode = { forensicViewModel.setEmblemWheelMode(it) },
                  onSelectSitemapSpoke = { forensicViewModel.navigateFromSitemap(it) },
                  onOpenRolePrimaryAction = { forensicViewModel.openActiveRolePrimaryAction() },
                  bystanderQueue = bystanderQueue,
                  onOpenAnonymousBystanderReport = onOpenAnonymousBystanderReport,
                  onPromoteAnonymousReport = { forensicViewModel.promoteAnonymousReportToBtam(it) },
                  onReplyToAnonymousReport = { hash, question ->
                    forensicViewModel.sendBtamQuestionToBystander(hash, question)
                  },
                  onOpenFullScreenRoundtable = { forensicViewModel.setFullScreenRoundtable(true) },
                )
                PrimaryDestination.SAT_FEED -> SatFeedScreen(
                  forensicState = forensicState,
                  onSelectPreset = { forensicViewModel.selectGibsPreset(it) },
                  onUpdateDate = { forensicViewModel.setGibsDate(it) },
                  onRefreshEonet = { forensicViewModel.refreshEonetHazards() },
                  onPromoteEonetToCase = { title, lat, lon, notes ->
                    threatViewModel.createCaseDossier(
                      caseNumber = "EONET-${System.currentTimeMillis() % 10000}",
                      title = title,
                      sector = ThreatSector.GOVERNANCE,
                      latitude = lat,
                      longitude = lon,
                      notes = notes,
                    )
                  },
                )
                PrimaryDestination.CATALOG -> CatalogScreen(
                  forensicState = forensicState,
                  onSelectDopplerSite = { forensicViewModel.selectDopplerSite(it) },
                  onOpenFullScreenMap = { forensicViewModel.setFullScreenMap(true) },
                )
                PrimaryDestination.LAB -> ForensicLabScreen(
                  forensicState = forensicState,
                  onRunSunChrono = { d, u, h, s -> forensicViewModel.runSunChrono(d, u, h, s) },
                  onRunEla = { forensicViewModel.runElaAudit(it) },
                  onRunBallistic = { minC, majC, runM, elevM ->
                    forensicViewModel.runBallisticEstimate(minC, majC, runM, elevM)
                  },
                  onOpenDigitalShield = {
                    forensicViewModel.selectCommandSubTab(CommandSubTab.SHIELD)
                    forensicViewModel.navigateTo(PrimaryDestination.COMMAND)
                  },
                )
                PrimaryDestination.INTEL -> IntelHubScreen(
                  forensicState = forensicState,
                  casesState = casesState,
                  onCreateCase = { num, title, sec, lat, lon, notes ->
                    threatViewModel.createCaseDossier(num, title, sec, lat, lon, notes)
                  },
                  onAdvanceCase = { threatViewModel.advanceCaseStatus(it) },
                  onDeleteCase = { threatViewModel.deleteCase(it) },
                  onFetchStac = { forensicViewModel.fetchStacObservations() },
                  onIngestSocial = { forensicViewModel.ingestSocialPayload(it) },
                  onDispatchAdvisory = { url, token, msg, dry ->
                    forensicViewModel.dispatchNarrativeAdvisory(url, token, msg, dry)
                  },
                  onOpenSecretManager = { showSecretManager = true },
                )
              }
            }
          }

          if (forensicState.pipEnabled) {
            PiPMiniMapOverlay(
              centerLat = forensicState.centerLat,
              centerLon = forensicState.centerLon,
              zoomLevel = forensicState.zoomLevel,
              onExpand = { forensicViewModel.setFullScreenMap(true) },
              onDismiss = { forensicViewModel.setAccessibilityOptions(pipEnabled = false) },
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp),
            )
          }
        }
      }
    }
  }

  if (showQuickEmblemWheel) {
    QuickEmblemWheelDialog(
      activeRole = forensicState.activeRole,
      wheelMode = forensicState.emblemWheelMode,
      onSelectRole = { forensicViewModel.selectActiveRole(it) },
      onSelectMode = { forensicViewModel.setEmblemWheelMode(it) },
      onSelectSitemapSpoke = { forensicViewModel.navigateFromSitemap(it) },
      onCenterEmblemClick = { forensicViewModel.openActiveRolePrimaryAction() },
      onDismiss = { showQuickEmblemWheel = false },
    )
  }

  if (showA11yDialog) {
    AccessibilitySettingsDialog(
      pipEnabled = forensicState.pipEnabled,
      visualAudioEnabled = forensicState.visualAudioEnabled,
      speechRate = audioState.speechRate,
      textScalePreset = forensicState.textScalePreset,
      onUpdatePrefs = { pip, audio, scale ->
        forensicViewModel.setAccessibilityOptions(pip, audio, scale)
      },
      onUpdateRate = { forensicViewModel.audioManager.setSpeechRate(it) },
      onOpenDisclosures = {
        showA11yDialog = false
        onOpenDisclosures()
      },
      onDismiss = { showA11yDialog = false },
    )
  }
}

private fun iconForDestination(dest: PrimaryDestination) = when (dest) {
  PrimaryDestination.COMMAND -> Icons.Filled.Shield
  PrimaryDestination.SAT_FEED -> Icons.Filled.SatelliteAlt
  PrimaryDestination.CATALOG -> Icons.Filled.Public
  PrimaryDestination.LAB -> Icons.Filled.Science
  PrimaryDestination.INTEL -> Icons.Filled.FolderSpecial
}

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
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
import com.example.groundops.hud.TacticalCoopStatusBar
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

  // Full-Viewport 3D Planetary Mission-Control Mode
  val activeThreatCount = (threatsState as? com.example.ui.ThreatUiState.Success)?.threats?.size ?: 0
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
      initialAmbientMotionEnabled = forensicState.ambientOrbitEnabled,
      orbitalMode = forensicState.orbitalMode,
      onChangeOrbitalMode = { forensicViewModel.setOrbitalMode(it) },
      onAmbientMotionPreferenceChanged = { forensicViewModel.setAmbientOrbitEnabled(it) },
      reducedMotionEnabled = forensicState.reducedMotionEnabled,
      onToggleReducedMotion = { forensicViewModel.setReducedMotionEnabled(it) },
      initialFocusedNodeId = forensicState.lastFocusedSatelliteId,
      onFocusedNodeChanged = { forensicViewModel.setLastFocusedSatelliteId(it) },
      activeThreatCount = activeThreatCount,
      adsbTrackCount = forensicState.adsbTracks.size,
      secretCount = forensicState.secretVaultState.entries.size,
      eonetHazardCount = forensicState.eonetEvents.size,
      onNavigateToPrimaryDestination = { dest ->
        forensicViewModel.setFullScreenRoundtable(false)
        forensicViewModel.navigateTo(dest)
      },
      onOpenSecretManager = {
        forensicViewModel.setFullScreenRoundtable(false)
        showSecretManager = true
      },
      onOpenAnonymousBystanderReport = {
        forensicViewModel.setFullScreenRoundtable(false)
        onOpenAnonymousBystanderReport()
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
      onSelectSatelliteLayer = { forensicViewModel.selectSatelliteLayer(it) },
      onRefreshSatellite = { forensicViewModel.refreshSatelliteImagery() },
      onToggleAdsbAutoRefresh = { forensicViewModel.toggleAdsbAutoRefresh() },
      onRefreshAdsb = { forensicViewModel.refreshAdsbTraffic() },
      onSelectAdsbTrack = { forensicViewModel.selectAdsbTrack(it) },
      onCenterOnAdsbTrack = { forensicViewModel.centerOnAdsbTrack(it) },
      onSelectDistrict = { forensicViewModel.selectBigIslandDistrict(it) },
      onActivateHawaiiOpsMode = { forensicViewModel.activateHawaiiIslandOpsMode() },
      onToggleQuadCommand = { forensicViewModel.toggleQuadCommandView() },
      onExpandQuadPane = { forensicViewModel.expandQuadPane(it) },
      onSelectCamera = { forensicViewModel.selectCamera(it) },
      onToggleRule = { forensicViewModel.toggleWeatherAutomationRule(it) },
      onTriggerRuleDrill = { forensicViewModel.triggerWeatherRuleDrill(it) },
      onToggleHdotCategory = { forensicViewModel.toggleHdotCategory(it) },
      onToggleGoAkamaiCategory = { forensicViewModel.toggleGoAkamaiCategory(it) },
      onToggleEmergencyCategory = { forensicViewModel.toggleEmergencyCategory(it) },
      onUpdateTrafficConfig = { forensicViewModel.updateTrafficConfig(it) },
      onSelectDopplerProduct = { forensicViewModel.selectDopplerProduct(it) },
      onSelectForecastLayer = { forensicViewModel.selectForecastLayer(it) },
      onSelectGoesBand = { forensicViewModel.selectGoesBand(it) },
      onRefreshMultiAgency = { forensicViewModel.refreshMultiAgencyOperations() },
      onClearWeatherBanner = { forensicViewModel.clearWeatherOpsBanner() },
      onOpenSecretManager = {
        forensicViewModel.setFullScreenMap(false)
        showSecretManager = true
      },
      onToggleNexradSite = { forensicViewModel.toggleNexradSite(it) },
      onSelectNexradProduct = { forensicViewModel.selectNexradProduct(it) },
      onSelectNexradTimeStep = { forensicViewModel.selectNexradTimeStep(it) },
      onToggleNexradLoop = { forensicViewModel.toggleNexradLoopPlayback() },
      onSelectCountyJurisdiction = { forensicViewModel.selectCountyJurisdiction(it) },
      onToggleCountyGisLayer = { forensicViewModel.toggleCountyGisLayer(it) },
      onSelectAdsbProviderMode = { forensicViewModel.selectAdsbProviderMode(it) },
      onRunLiveHealthProbe = { forensicViewModel.runLiveOfficialApiHealthProbe() },
      onToggleQuadSyncLock = { forensicViewModel.toggleQuadSyncLock() },
      onQuadPaneViewportChanged = { pane, lat, lon, zoom, rot ->
        forensicViewModel.updateQuadPaneViewport(pane, lat, lon, zoom, rot)
      },
      onZoomQuadPane = { pane, delta -> forensicViewModel.zoomQuadPane(pane, delta) },
      onSyncOtherQuadPanesTo = { forensicViewModel.syncOtherQuadPanesTo(it) },
      onResetQuadPane = { forensicViewModel.resetQuadPane(it) },
      onResetAllQuadPanes = { forensicViewModel.resetAllQuadPanes() },
      onSetQuadPaneBaseLayer = { pane, base -> forensicViewModel.setQuadPaneBaseLayer(pane, base) },
      onToggleQuadPaneLayer = { pane, layer -> forensicViewModel.toggleQuadPaneLayer(pane, layer) },
      onSetQuadPaneSatelliteLayer = { pane, sat -> forensicViewModel.setQuadPaneSatelliteLayer(pane, sat) },
      onSetQuadPaneGoesBand = { pane, band -> forensicViewModel.setQuadPaneGoesBand(pane, band) },
      onSetQuadPaneUseMerged24h = { pane, enabled -> forensicViewModel.setQuadPaneUseMerged24hSatellite(pane, enabled) },
      onSetQuadPaneDopplerProduct = { pane, prod -> forensicViewModel.setQuadPaneDopplerProduct(pane, prod) },
      onSetQuadPaneNexradProduct = { pane, prod -> forensicViewModel.setQuadPaneNexradProduct(pane, prod) },
      onToggleQuadPaneNexradSite = { pane, site -> forensicViewModel.toggleQuadPaneNexradSite(pane, site) },
      onToggleQuadPaneTraffic = { forensicViewModel.toggleQuadPaneTraffic(it) },
      onToggleQuadPaneEmergencyNodes = { forensicViewModel.toggleQuadPaneEmergencyNodes(it) },
      onToggleQuadPaneAirports = { forensicViewModel.toggleQuadPaneAirports(it) },
      onToggleQuadPaneNwsAlerts = { forensicViewModel.toggleQuadPaneNwsAlerts(it) },
      onToggleQuadPaneGoAkamaiCameras = { forensicViewModel.toggleQuadPaneGoAkamaiCameras(it) },
    )
    return
  }

  // Back button on non-Command tabs returns smoothly to Command center
  if (forensicState.activeDestination != PrimaryDestination.COMMAND) {
    BackHandler {
      forensicViewModel.navigateTo(PrimaryDestination.COMMAND)
    }
  }

  com.example.ui.theme.AdaptiveLayoutProvider { adaptiveLayout ->
    val useRail = adaptiveLayout.useNavigationRail
    val useExpandedRail = adaptiveLayout.useExpandedCommandRail
    val isDarkPosture = forensicState.themePosture == ThemePosture.SPACE_FORCE_GALACTIC ||
      forensicState.themePosture == ThemePosture.VOLCANIC_DARK ||
      forensicState.themePosture == ThemePosture.OLED_TACTICAL ||
      forensicState.coopState.posture.autoEngagesOledTactical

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
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = stringResource(R.string.app_name),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.ExtraBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    androidx.compose.material3.Surface(
                      color = MaterialTheme.colorScheme.primary,
                      shape = RoundedCornerShape(999.dp),
                      modifier = Modifier.testTag("topbar_ai_short_badge"),
                    ) {
                      Text(
                        text = stringResource(R.string.app_short_name),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                      )
                    }
                  }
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
                  contentDescription = "Cycle theme posture (Space Force Galactic / OLED Tactical / Warm Mālama / Obsidian Space)",
                  tint = MaterialTheme.colorScheme.secondary,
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
                      "AlohaIsaiah (AI) Overview",
                      "Visual audio enabled on ${forensicState.activeDestination.label} for $greetingFirstName.",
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
          TacticalCoopStatusBar(
            coopState = forensicState.coopState,
            transportSnapshot = forensicState.transportSnapshot,
            pendingOutboxCount = forensicState.pendingOutboxCount,
            onClick = {
              forensicViewModel.navigateTo(PrimaryDestination.COMMAND)
              forensicViewModel.selectCommandSubTab(CommandSubTab.GROUND_OPS)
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
        if (useExpandedRail) {
          SpaceForceExpandedCommandRail(
            activeDestination = forensicState.activeDestination,
            themePostureLabel = forensicState.themePosture.label,
            activeThreatCount = activeThreatCount,
            adsbTrackCount = forensicState.adsbTracks.size,
            onNavigate = { forensicViewModel.navigateTo(it) },
            onOpenFullScreenMap = { forensicViewModel.setFullScreenMap(true) },
          )
          VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        } else if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.testTag("compact_navigation_rail"),
          ) {
            PrimaryDestination.entries.forEach { dest ->
              NavigationRailItem(
                selected = forensicState.activeDestination == dest,
                onClick = { forensicViewModel.navigateTo(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedIconColor = MaterialTheme.colorScheme.secondary,
                  selectedTextColor = MaterialTheme.colorScheme.onSurface,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
          VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                  onScrapeLiveSocialFeeds = { forensicViewModel.scrapeLiveSocialFeeds(it) },
                  onIngestWatchPayload = { forensicViewModel.ingestSocialPayloadToWatch(it) },
                  onSelectWatchCategory = { forensicViewModel.selectWatchCategory(it) },
                  onRunWatchBriefing = { forensicViewModel.runMultiAgencyWatchBriefing() },
                  onLocateConvergenceOnMap = { lat, lon -> forensicViewModel.focusMapOnCoordinates(lat, lon) },
                  onGroundOpsCommandUnlocked = { forensicViewModel.setGroundOpsCommandUnlocked(true) },
                  onGroundOpsLockCommand = { forensicViewModel.setGroundOpsCommandUnlocked(false) },
                  onSubmitLoraBystanderHazard = { type, sev, note ->
                    forensicViewModel.submitLoraBystanderHazard(type, sev, note)
                  },
                  onRecordHubInventoryDelta = { site, res, delta ->
                    forensicViewModel.recordHubInventoryDelta(site, res, delta)
                  },
                  onSelectActiveFobSite = { forensicViewModel.selectActiveFobSite(it) },
                  onTriggerGroundOpsSos = { forensicViewModel.triggerGroundOpsSos() },
                  onEscalateCoopPosture = { posture, reason ->
                    forensicViewModel.escalateCoopPosture(posture, reason)
                  },
                  onVerifyStandDownToGreen = { forensicViewModel.verifySignedStandDownToGreen() },
                  onFlushGroundOpsOutbox = { forensicViewModel.flushGroundOpsOutbox() },
                  onSyncLocalEdgeHub = { forensicViewModel.syncWithLocalEdgeHub() },
                  onExportGroundOpsGeoJson = { forensicViewModel.exportGroundOpsGeoJson() },
                  onExportGroundOpsCsv = { forensicViewModel.exportGroundOpsCsv() },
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
                  onPromoteAnonymousReport = { forensicViewModel.promoteAnonymousReportToWatch(it) },
                  onReplyToAnonymousReport = { hash, question ->
                    forensicViewModel.sendWatchDeskQuestionToBystander(hash, question)
                  },
                  onOpenFullScreenRoundtable = { forensicViewModel.setFullScreenRoundtable(true) },
                  onChangeOrbitalMode = { forensicViewModel.setOrbitalMode(it) },
                  onAmbientMotionPreferenceChanged = { forensicViewModel.setAmbientOrbitEnabled(it) },
                  onToggleReducedMotion = { forensicViewModel.setReducedMotionEnabled(it) },
                  onFocusedNodeChanged = { forensicViewModel.setLastFocusedSatelliteId(it) },
                  onNavigateToPrimaryDestination = { forensicViewModel.navigateTo(it) },
                  onOpenSecretManager = { showSecretManager = true },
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
                  onSelectSatelliteLayer = { forensicViewModel.selectSatelliteLayer(it) },
                  onSelectGoesBand = { forensicViewModel.selectGoesBand(it) },
                  onResetDateToLatest = { forensicViewModel.resetGibsDateToLatest() },
                  onRefreshSatellite = { forensicViewModel.refreshSatelliteImagery() },
                  onOpenFullScreenMap = { forensicViewModel.setFullScreenMap(true) },
                  onSelectDopplerProduct = { forensicViewModel.selectDopplerProduct(it) },
                  onSelectForecastLayer = { forensicViewModel.selectForecastLayer(it) },
                  onSetUseMerged24h = { forensicViewModel.setUseMerged24hSatellite(it) },
                  onSetMerged24hMinutesAgo = { forensicViewModel.setMergedSatMinutesAgo(it) },
                  onSelectNexradProduct = { forensicViewModel.selectNexradProduct(it) },
                )
                PrimaryDestination.CATALOG -> CatalogScreen(
                  forensicState = forensicState,
                  onSelectDopplerSite = { forensicViewModel.selectDopplerSite(it) },
                  onOpenFullScreenMap = { forensicViewModel.setFullScreenMap(true) },
                  onRefreshDoppler = { forensicViewModel.refreshDopplerRadar() },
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
      themePosture = forensicState.themePosture,
      onSelectThemePosture = { forensicViewModel.setThemePosture(it) },
      reducedMotionEnabled = forensicState.reducedMotionEnabled,
      onToggleReducedMotion = { forensicViewModel.setReducedMotionEnabled(it) },
    )
  }
}

@Composable
private fun SpaceForceExpandedCommandRail(
  activeDestination: PrimaryDestination,
  themePostureLabel: String,
  activeThreatCount: Int,
  adsbTrackCount: Int,
  onNavigate: (PrimaryDestination) -> Unit,
  onOpenFullScreenMap: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .width(214.dp)
      .fillMaxHeight()
      .testTag("expanded_orbital_command_rail"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.orbital_rail_section_label),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
        PrimaryDestination.entries.forEach { dest ->
          val selected = activeDestination == dest
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
            border = if (selected) {
              BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
            } else {
              null
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onNavigate(dest) }
              .testTag("rail_${dest.route}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = iconForDestination(dest),
                contentDescription = dest.label,
                tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = dest.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "TELEMETRY STATUS",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = themePostureLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$activeThreatCount threats · $adsbTrackCount ADS-B",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Button(
          onClick = onOpenFullScreenMap,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("orbital_rail_launch_map_button"),
        ) {
          Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.orbital_rail_launch_map_cta),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

private fun iconForDestination(dest: PrimaryDestination) = when (dest) {
  PrimaryDestination.COMMAND -> Icons.Filled.Shield
  PrimaryDestination.SAT_FEED -> Icons.Filled.SatelliteAlt
  PrimaryDestination.CATALOG -> Icons.Filled.Public
  PrimaryDestination.LAB -> Icons.Filled.Science
  PrimaryDestination.INTEL -> Icons.Filled.FolderSpecial
}

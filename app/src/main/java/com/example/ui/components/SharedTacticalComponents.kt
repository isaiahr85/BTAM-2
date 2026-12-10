package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ThreatSeverity
import com.example.tools.AudioPlaybackState
import com.example.ui.theme.AlertCaution
import com.example.ui.theme.AlertCritical
import com.example.ui.theme.AlertInfo
import com.example.ui.theme.AlertNormal
import com.example.ui.theme.AlertWarning
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemePosture
import com.example.ui.theme.contrastContentColor
import java.util.Locale

fun severityColor(severity: ThreatSeverity): Color = when (severity) {
  ThreatSeverity.CRITICAL -> AlertCritical
  ThreatSeverity.WARNING -> AlertWarning
  ThreatSeverity.CAUTION -> AlertCaution
  ThreatSeverity.INFO -> AlertInfo
  ThreatSeverity.NORMAL -> AlertNormal
}

@Composable
fun SeverityBadge(severity: ThreatSeverity, modifier: Modifier = Modifier) {
  val bg = severityColor(severity)
  val fg = contrastContentColor(bg)
  Surface(
    color = bg,
    shape = RoundedCornerShape(6.dp),
    modifier = modifier.semantics { contentDescription = "Severity ${severity.label}" },
  ) {
    Text(
      text = severity.label.uppercase(Locale.US),
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun EmptySectorStateCard(
  sectorLabel: String,
  sectorSubtitle: String,
  onLogThreat: () -> Unit,
  onAddSample: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("empty_sector_card"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "No $sectorLabel Threat Records Available",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "$sectorSubtitle. Your personal Firestore subcollection starts empty so you can verify empty-state handling or log your first real indicator.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onLogThreat,
          modifier = Modifier.testTag("empty_log_threat_button"),
        ) {
          Text("Log Threat")
        }
        OutlinedButton(
          onClick = onAddSample,
          modifier = Modifier.testTag("empty_add_sample_button"),
        ) {
          Text("Add Sample Record")
        }
      }
    }
  }
}

@Composable
fun FloatingAudioPlayerBar(
  audioState: AudioPlaybackState,
  onPauseResume: () -> Unit,
  onSkip: () -> Unit,
  onStop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!audioState.isSpeaking && !audioState.isPaused && audioState.activeTitle.isBlank()) return
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("floating_audio_bar"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Visual audio active",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text = audioState.activeTitle.ifBlank { "AlohaIsaiah (AI) Audio Briefing" },
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Chunk ${audioState.currentChunkIndex + 1} / ${audioState.totalChunks.coerceAtLeast(1)} · ${String.format(Locale.US, "%.1fx", audioState.speechRate)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Row {
          IconButton(
            onClick = onPauseResume,
            modifier = Modifier.testTag("audio_play_pause_button"),
          ) {
            Icon(
              imageVector = if (audioState.isSpeaking) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (audioState.isSpeaking) "Pause audio" else "Resume audio",
            )
          }
          IconButton(
            onClick = onSkip,
            modifier = Modifier.testTag("audio_skip_button"),
          ) {
            Icon(Icons.Filled.SkipNext, contentDescription = "Skip next chunk")
          }
          IconButton(
            onClick = onStop,
            modifier = Modifier.testTag("audio_stop_button"),
          ) {
            Icon(Icons.Filled.Stop, contentDescription = "Stop audio")
          }
        }
      }
      val progress = if (audioState.totalChunks > 0) {
        (audioState.currentChunkIndex + 1).toFloat() / audioState.totalChunks.toFloat()
      } else {
        0f
      }
      LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .clip(RoundedCornerShape(2.dp)),
      )
    }
  }
}

@Composable
fun PiPMiniMapOverlay(
  centerLat: Double,
  centerLon: Double,
  zoomLevel: Float,
  onExpand: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .size(width = 168.dp, height = 112.dp)
      .clip(RoundedCornerShape(14.dp))
      .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
      .clickable(onClick = onExpand)
      .testTag("pip_mini_map"),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 8.dp,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      val gridColor = MaterialTheme.colorScheme.outlineVariant
      val accent = MaterialTheme.colorScheme.primary
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cols = 4
        val rows = 3
        for (c in 1 until cols) {
          val x = size.width * c / cols
          drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        }
        for (r in 1 until rows) {
          val y = size.height * r / rows
          drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        drawCircle(
          color = accent.copy(alpha = 0.25f),
          radius = size.minDimension * 0.28f,
          center = center,
        )
        drawCircle(
          color = accent,
          radius = 5.dp.toPx(),
          center = center,
        )
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
          .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = String.format(Locale.US, "%.2f, %.2f", centerLat, centerLon),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row {
          Icon(
            imageVector = Icons.Filled.OpenInFull,
            contentDescription = "Expand mini map",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .size(16.dp)
              .clickable(onClick = onExpand),
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close mini map",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .size(16.dp)
              .clickable(onClick = onDismiss),
          )
        }
      }
      Text(
        text = "z${String.format(Locale.US, "%.1f", zoomLevel)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(6.dp),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccessibilitySettingsDialog(
  pipEnabled: Boolean,
  visualAudioEnabled: Boolean,
  speechRate: Float,
  textScalePreset: TextScalePreset,
  onUpdatePrefs: (Boolean, Boolean, TextScalePreset) -> Unit,
  onUpdateRate: (Float) -> Unit,
  onOpenDisclosures: () -> Unit = {},
  onDismiss: () -> Unit,
  themePosture: ThemePosture = ThemePosture.SPACE_FORCE_GALACTIC,
  onSelectThemePosture: (ThemePosture) -> Unit = {},
  reducedMotionEnabled: Boolean = false,
  onToggleReducedMotion: (Boolean) -> Unit = {},
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("AlohaIsaiah (AI) Display & Motion") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Visual Atmosphere", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ThemePosture.entries.forEach { posture ->
            FilterChip(
              selected = themePosture == posture,
              onClick = { onSelectThemePosture(posture) },
              label = { Text(posture.label, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("a11y_theme_${posture.name.lowercase(Locale.US)}"),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Reduced Motion", style = MaterialTheme.typography.titleSmall)
            Text("Pause orbital drift & simplify 3D transitions", style = MaterialTheme.typography.bodySmall)
          }
          Switch(
            checked = reducedMotionEnabled,
            onCheckedChange = onToggleReducedMotion,
            modifier = Modifier.testTag("a11y_reduced_motion_switch"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Floating Map Mini-Pane", style = MaterialTheme.typography.titleSmall)
            Text("Keep persistent geospatial thumbnail above secondary tabs", style = MaterialTheme.typography.bodySmall)
          }
          Switch(
            checked = pipEnabled,
            onCheckedChange = { onUpdatePrefs(it, visualAudioEnabled, textScalePreset) },
            modifier = Modifier.testTag("a11y_pip_switch"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Visual Audio Narration", style = MaterialTheme.typography.titleSmall)
            Text("Read section briefings aloud with playback bar", style = MaterialTheme.typography.bodySmall)
          }
          Switch(
            checked = visualAudioEnabled,
            onCheckedChange = { onUpdatePrefs(pipEnabled, it, textScalePreset) },
            modifier = Modifier.testTag("a11y_audio_switch"),
          )
        }
        Text(
          text = "Speech Speed: ${String.format(Locale.US, "%.1fx", speechRate)}",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = speechRate,
          onValueChange = onUpdateRate,
          valueRange = 0.7f..1.8f,
        )
        Text("Typography Scale", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextScalePreset.entries.forEach { preset ->
            FilterChip(
              selected = textScalePreset == preset,
              onClick = { onUpdatePrefs(pipEnabled, visualAudioEnabled, preset) },
              label = { Text(preset.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedButton(
          onClick = onOpenDisclosures,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("a11y_open_disclosures_button"),
        ) {
          Text("Legal Notice & API / Webhook Registry")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}

@Composable
fun FirebaseConfigErrorView(detail: String) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Filled.Warning,
            contentDescription = "Configuration error",
            tint = MaterialTheme.colorScheme.onError,
          )
        }
        Text(
          text = "Firebase Configuration Error",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
          text = "Check project credentials and database configuration before continuing.\n$detail",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
      }
    }
  }
}

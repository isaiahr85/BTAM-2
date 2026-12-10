package com.example.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.PreWiredSecretSlot
import com.example.security.SecretCategory
import com.example.security.SecretEntry
import com.example.security.SecretVaultValidator
import com.example.ui.SecretVaultUiState
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REVEAL_DURATION_SECONDS = 10

private data class SecretEditorRequest(
  val existingEntry: SecretEntry? = null,
  val preWiredSlot: PreWiredSecretSlot? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretManagerScreen(
  vaultState: SecretVaultUiState,
  onSaveSecret: (
    existingId: String?,
    slot: PreWiredSecretSlot?,
    label: String,
    category: SecretCategory,
    secretValue: String,
    notes: String,
  ) -> Unit,
  onDeleteSecret: (String) -> Unit,
  onWipeVault: () -> Unit,
  onClearStatus: () -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf<SecretCategory?>(null) }
  var revealedEntryId by remember { mutableStateOf<String?>(null) }
  var revealSecondsLeft by remember { mutableIntStateOf(0) }
  var editorRequest by remember { mutableStateOf<SecretEditorRequest?>(null) }
  var showWipeConfirmDialog by remember { mutableStateOf(false) }

  // Surface vault status updates via snackbar
  LaunchedEffect(vaultState.statusMessage) {
    val msg = vaultState.statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearStatus()
  }

  // Timed 10-second auto-re-mask for revealed secrets
  LaunchedEffect(revealedEntryId) {
    if (revealedEntryId == null) {
      revealSecondsLeft = 0
      return@LaunchedEffect
    }
    for (sec in REVEAL_DURATION_SECONDS downTo 1) {
      revealSecondsLeft = sec
      delay(1_000L)
    }
    revealedEntryId = null
    revealSecondsLeft = 0
  }

  val filteredEntries = remember(vaultState.entries, searchQuery, selectedCategory) {
    val q = searchQuery.trim().lowercase(Locale.US)
    vaultState.entries.filter { entry ->
      val catOk = selectedCategory == null || entry.category == selectedCategory
      val queryOk = q.isEmpty() ||
        entry.label.lowercase(Locale.US).contains(q) ||
        entry.notes.lowercase(Locale.US).contains(q) ||
        entry.category.label.lowercase(Locale.US).contains(q) ||
        (entry.slotKey?.lowercase(Locale.US)?.contains(q) == true)
      catOk && queryOk
    }
  }

  fun copySecretSecurely(entry: SecretEntry) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard != null) {
      val clip = ClipData.newPlainText(entry.label, entry.secretValue).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
          }
        }
      }
      clipboard.setPrimaryClip(clip)
      scope.launch {
        snackbarHostState.showSnackbar("Copied \"${entry.label}\" securely to clipboard.")
      }
    }
  }

  Scaffold(
    modifier = Modifier
      .fillMaxSize()
      .testTag("secret_manager_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Secret Manager",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "On-Device Encrypted Credential Vault",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("secret_manager_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Close Secret Manager",
            )
          }
        },
        actions = {
          if (vaultState.entries.isNotEmpty()) {
            IconButton(
              onClick = { showWipeConfirmDialog = true },
              modifier = Modifier.testTag("secret_wipe_all_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = "Wipe all stored secrets",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
          titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { editorRequest = SecretEditorRequest() },
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text("Add Secret", fontWeight = FontWeight.Bold) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("secret_add_button"),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .testTag("secret_manager_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 1. Hardware Keystore Encryption Status Banner
        item(key = "vault_status_banner") {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("secret_vault_status_banner"),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.EnhancedEncryption,
                  contentDescription = "Hardware encrypted vault active",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(22.dp),
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = if (vaultState.isHardwareBacked) {
                    "Android Keystore · AES-256-GCM"
                  } else {
                    "Local AES-256-GCM Encrypted Vault"
                  },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = "${vaultState.entries.size} encrypted ${if (vaultState.entries.size == 1) "secret" else "secrets"} stored strictly on this device. Never synced to Firestore or written to logs.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                  lineHeight = 17.sp,
                )
              }
            }
          }
        }

        // 2. Pre-Wired Integrations Section
        item(key = "prewired_header") {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Pre-Wired AlohaIsaiah (AI) Credentials",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Saved values wire automatically into Intel Hub advisory dispatch and the Anonymous Bystander relay.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        items(PreWiredSecretSlot.entries, key = { it.slotKey }) { slot ->
          val existing = vaultState.entryForSlot(slot)
          val isConfigured = existing != null && existing.secretValue.isNotBlank()
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
              1.dp,
              if (isConfigured) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.outlineVariant
              },
            ),
            tonalElevation = 1.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("secret_slot_card_${slot.name.lowercase(Locale.US)}"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = if (slot.requiresHttpsUrl) Icons.Filled.Link else Icons.Filled.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = slot.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = if (isConfigured) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                  },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (isConfigured) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Configured",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                      )
                    }
                    Text(
                      text = if (isConfigured) "Configured" else "Not Set",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (isConfigured) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      },
                    )
                  }
                }
              }

              Text(
                text = slot.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (existing != null && existing.secretValue.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = SecretVaultValidator.maskSecret(
                      existing.secretValue,
                      isUrl = slot.requiresHttpsUrl,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = {
                    editorRequest = SecretEditorRequest(
                      existingEntry = existing,
                      preWiredSlot = slot,
                    )
                  },
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("secret_slot_action_${slot.name.lowercase(Locale.US)}"),
                ) {
                  Icon(
                    imageVector = if (isConfigured) Icons.Filled.Edit else Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(if (isConfigured) "Update" else "Configure")
                }
                if (existing != null && existing.secretValue.isNotBlank()) {
                  TextButton(
                    onClick = { onDeleteSecret(existing.id) },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("secret_slot_clear_${slot.name.lowercase(Locale.US)}"),
                  ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }

        // 3. Stored Vault Entries + Search & Category Filter
        item(key = "vault_entries_controls") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "All Encrypted Vault Entries (${vaultState.entries.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Search stored secrets by label or note...") },
              leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = "Search secrets")
              },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("secret_search_input"),
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All") },
                modifier = Modifier.testTag("secret_filter_all"),
              )
              SecretCategory.entries.forEach { category ->
                FilterChip(
                  selected = selectedCategory == category,
                  onClick = {
                    selectedCategory = if (selectedCategory == category) null else category
                  },
                  label = { Text(category.label) },
                  modifier = Modifier.testTag("secret_filter_${category.name.lowercase(Locale.US)}"),
                )
              }
            }
          }
        }

        if (filteredEntries.isEmpty()) {
          item(key = "vault_empty_state") {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("secret_empty_state_card"),
            ) {
              Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Key,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(30.dp),
                )
                Text(
                  text = if (vaultState.entries.isEmpty()) {
                    "Your Encrypted Vault Is Empty"
                  } else {
                    "No Matching Secrets"
                  },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (vaultState.entries.isEmpty()) {
                    "Configure a pre-wired webhook/relay above or tap Add Secret to store custom API keys and passphrases securely on this device."
                  } else {
                    "Try clearing your search filter to inspect all encrypted entries."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          items(filteredEntries, key = { it.id }) { entry ->
            val isRevealed = revealedEntryId == entry.id
            val preWired = PreWiredSecretSlot.entries.firstOrNull { it.slotKey == entry.slotKey }

            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              tonalElevation = 1.dp,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("secret_entry_card_${entry.id}"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.label,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = entry.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                      )
                      if (preWired != null) {
                        Text(
                          text = "· Pre-Wired",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.tertiary,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                  AnimatedVisibility(visible = isRevealed && revealSecondsLeft > 0) {
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                      Text(
                        text = "Hides in ${revealSecondsLeft}s",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                  }
                }

                // Masked or timed-revealed value box
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = if (isRevealed) {
                      entry.secretValue
                    } else {
                      SecretVaultValidator.maskSecret(
                        entry.secretValue,
                        isUrl = preWired?.requiresHttpsUrl == true,
                      )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                      .padding(horizontal = 10.dp, vertical = 8.dp)
                      .testTag("secret_value_text_${entry.id}"),
                  )
                }

                if (entry.notes.isNotBlank()) {
                  Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                // Action toolbar (48dp touch targets, start-aligned to avoid bottom-right FAB overlap)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  IconButton(
                    onClick = {
                      revealedEntryId = if (isRevealed) null else entry.id
                    },
                    modifier = Modifier.testTag("secret_reveal_button_${entry.id}"),
                  ) {
                    Icon(
                      imageVector = if (isRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                      contentDescription = if (isRevealed) "Hide secret value" else "Reveal secret for 10 seconds",
                    )
                  }
                  IconButton(
                    onClick = { copySecretSecurely(entry) },
                    modifier = Modifier.testTag("secret_copy_button_${entry.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.ContentCopy,
                      contentDescription = "Copy secret securely to clipboard",
                    )
                  }
                  IconButton(
                    onClick = {
                      editorRequest = SecretEditorRequest(
                        existingEntry = entry,
                        preWiredSlot = preWired,
                      )
                    },
                    modifier = Modifier.testTag("secret_edit_button_${entry.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Edit,
                      contentDescription = "Edit secret ${entry.label}",
                    )
                  }
                  IconButton(
                    onClick = {
                      if (revealedEntryId == entry.id) revealedEntryId = null
                      onDeleteSecret(entry.id)
                    },
                    modifier = Modifier.testTag("secret_delete_button_${entry.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Delete,
                      contentDescription = "Delete secret ${entry.label}",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  editorRequest?.let { req ->
    SecretEditorDialog(
      request = req,
      onDismiss = { editorRequest = null },
      onSave = { label, category, value, notes ->
        onSaveSecret(
          req.existingEntry?.id,
          req.preWiredSlot,
          label,
          category,
          value,
          notes,
        )
        editorRequest = null
      },
    )
  }

  if (showWipeConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showWipeConfirmDialog = false },
      modifier = Modifier.testTag("secret_wipe_confirm_dialog"),
      title = { Text("Wipe Encrypted Vault?") },
      text = {
        Text(
          "This permanently deletes all ${vaultState.entries.size} encrypted secrets from this device and disconnects pre-wired webhook and relay credentials. This action cannot be undone.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showWipeConfirmDialog = false
            revealedEntryId = null
            onWipeVault()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("secret_wipe_confirm_button"),
        ) {
          Text("Wipe Vault")
        }
      },
      dismissButton = {
        TextButton(onClick = { showWipeConfirmDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun SecretEditorDialog(
  request: SecretEditorRequest,
  onDismiss: () -> Unit,
  onSave: (String, SecretCategory, String, String) -> Unit,
) {
  val slot = request.preWiredSlot
  var label by remember(request) {
    mutableStateOf(slot?.displayTitle ?: request.existingEntry?.label.orEmpty())
  }
  var category by remember(request) {
    mutableStateOf(slot?.category ?: request.existingEntry?.category ?: SecretCategory.API_KEY)
  }
  var secretValue by remember(request) {
    mutableStateOf(request.existingEntry?.secretValue.orEmpty())
  }
  var notes by remember(request) {
    mutableStateOf(request.existingEntry?.notes.orEmpty())
  }
  var showPlaintext by remember(request) { mutableStateOf(slot?.requiresHttpsUrl == true) }
  var validationError by remember(request) { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("secret_editor_dialog"),
    title = {
      Text(
        text = when {
          slot != null -> slot.displayTitle
          request.existingEntry != null -> "Edit Secret"
          else -> "Add Encrypted Secret"
        },
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (slot == null) {
          OutlinedTextField(
            value = label,
            onValueChange = {
              label = it
              validationError = null
            },
            label = { Text("Secret Label") },
            placeholder = { Text("e.g., Puna Mesh Webhook Token") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("secret_editor_label_input"),
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SecretCategory.entries.forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        } else {
          Text(
            text = slot.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        OutlinedTextField(
          value = secretValue,
          onValueChange = {
            secretValue = it
            validationError = null
          },
          label = { Text(if (slot?.requiresHttpsUrl == true) "HTTPS Endpoint URL" else "Secret Value") },
          placeholder = { Text(slot?.placeholderHint ?: "Paste token, key, or passphrase") },
          singleLine = true,
          visualTransformation = if (showPlaintext) {
            VisualTransformation.None
          } else {
            PasswordVisualTransformation()
          },
          trailingIcon = {
            IconButton(onClick = { showPlaintext = !showPlaintext }) {
              Icon(
                imageVector = if (showPlaintext) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPlaintext) "Mask input" else "Show input",
              )
            }
          },
          isError = validationError != null,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("secret_editor_value_input"),
        )

        if (validationError != null) {
          Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("secret_editor_error_text"),
          )
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Operator Note (Optional)") },
          maxLines = 2,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("secret_editor_notes_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmedLabel = (slot?.displayTitle ?: label).trim()
          val trimmedValue = secretValue.trim()
          if (trimmedLabel.isBlank()) {
            validationError = "Please enter a label for this secret."
            return@Button
          }
          if (trimmedValue.isBlank()) {
            validationError = "Secret value cannot be blank."
            return@Button
          }
          if (slot?.requiresHttpsUrl == true) {
            val urlErr = SecretVaultValidator.validateHttpsEndpoint(trimmedValue)
            if (urlErr != null) {
              validationError = urlErr
              return@Button
            }
          }
          onSave(trimmedLabel, slot?.category ?: category, trimmedValue, notes.trim())
        },
        modifier = Modifier.testTag("secret_editor_save_button"),
      ) {
        Text("Encrypt & Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

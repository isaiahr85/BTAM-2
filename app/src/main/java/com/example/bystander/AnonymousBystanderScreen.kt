package com.example.bystander

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.IslandTone
import com.example.ui.components.MalamaSubScreenHeroHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnonymousBystanderScreen(
  gateway: AnonymousBystanderGateway,
  onCallEmergencyServices: () -> Unit,
  onExitWithoutSaving: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onExitWithoutSaving)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val session = remember { AnonymousBystanderSession() }

  var selectedCategory by remember { mutableStateOf(BystanderConcernCategory.SUSPICIOUS_RECONNAISSANCE) }
  var isImminentEmergency by remember { mutableStateOf(false) }
  var description by remember { mutableStateOf("") }
  var voluntaryLocation by remember { mutableStateOf("") }
  var autoScrubPii by remember { mutableStateOf(true) }
  var attachments by remember { mutableStateOf<List<SanitizedAttachmentDraft>>(emptyList()) }
  var isProcessingPhoto by remember { mutableStateOf(false) }
  var isSubmitting by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var submissionResult by remember { mutableStateOf<AnonymousSubmissionResult?>(null) }

  // Two-way anonymous follow-up state (receipt passphrase hashed locally via SHA-256)
  var checkReceiptInput by remember { mutableStateOf("") }
  var followUpChecked by remember { mutableStateOf(false) }
  var followUpMessages by remember { mutableStateOf<List<TwoWayAnonymousMessage>>(emptyList()) }
  var followUpReplyDraft by remember { mutableStateOf("") }
  var followUpStatus by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri == null || attachments.size >= ZeroCollectionSanitizer.MAX_ATTACHMENTS) return@rememberLauncherForActivityResult
    scope.launch {
      isProcessingPhoto = true
      errorMessage = null
      val res = withContext(Dispatchers.IO) {
        ZeroCollectionSanitizer.sanitizePickedImageUri(context, uri, attachments.size)
      }
      res.onSuccess { sanitized ->
        attachments = attachments + sanitized
      }.onFailure { err ->
        errorMessage = err.message ?: "Unable to strip metadata from selected photo."
      }
      isProcessingPhoto = false
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      Column {
        TopAppBar(
          navigationIcon = {
            IconButton(
              onClick = onExitWithoutSaving,
              modifier = Modifier.testTag("bystander_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Close without saving",
              )
            }
          },
          title = {
            Column {
              Text(
                text = "Anonymous Bystander Report",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (gateway.transport.isLiveEdgeRelay) {
                  "Live Edge Privacy Relay · Zero Collection"
                } else {
                  "Ephemeral Preview Mode · Zero Disk Storage"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          },
          actions = {
            TextButton(
              onClick = onExitWithoutSaving,
              modifier = Modifier.testTag("bystander_close_button"),
            ) {
              Text("Close")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
    modifier = modifier
      .fillMaxSize()
      .testTag("anonymous_bystander_screen"),
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp)
        .testTag("bystander_form_list"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(vertical = 14.dp),
    ) {
      // 1. Hero + Non-Information Collection Guarantee
      item {
        MalamaSubScreenHeroHeader(
          eyebrow = "Role: Anonymous Bystander · No Sign-In",
          title = "Zero-Collection Safety Report",
          subtitle = "No login, no GPS, no device ID, no IP logging, no analytics, and zero local history stored on your device.",
          icon = Icons.Filled.PrivacyTip,
          tone = IslandTone.SAGE,
        )
      }

      // 2. Explicit Policy Verification Card
      item {
        OutlinedCard(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, IslandTone.SAGE.badgeTint.copy(alpha = 0.45f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("bystander_policy_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = IslandTone.SAGE.badgeTint,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "ACTIVE POLICY: NON-INFORMATION COLLECTION",
                style = MaterialTheme.typography.labelMedium,
                color = IslandTone.SAGE.badgeTint,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "• Reporter identity, email, phone, and account tokens are never requested or sent.\n" +
                "• GPS/location sensors and analytics SDKs are disabled in this role.\n" +
                "• Photo EXIF/GPS tags are stripped locally; timestamps are rounded to the hour.\n" +
                "• Sensitive text buffers are wiped in RAM and nothing is written to device storage.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // 3. NTAC Emergency Triage Gate
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = IslandTone.LEHUA.softContainer,
          ),
          border = BorderStroke(1.dp, IslandTone.LEHUA.badgeTint.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Filled.Warning,
                  contentDescription = null,
                  tint = IslandTone.LEHUA.onSoftContainer,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "Is someone in immediate danger right now?",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = IslandTone.LEHUA.onSoftContainer,
                )
              }
              Switch(
                checked = isImminentEmergency,
                onCheckedChange = { isImminentEmergency = it },
                modifier = Modifier.testTag("bystander_emergency_switch"),
              )
            }
            if (isImminentEmergency) {
              Text(
                text = "Imminent life-safety threats require immediate 911 emergency response rather than standard Watch Desk intake.",
                style = MaterialTheme.typography.bodySmall,
                color = IslandTone.LEHUA.onSoftContainer,
              )
              Button(
                onClick = onCallEmergencyServices,
                colors = ButtonDefaults.buttonColors(
                  containerColor = IslandTone.LEHUA.badgeTint,
                  contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("bystander_call_911_button"),
              ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Call 911 / Emergency Security Now", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // 4. Concern Category Chips
      item {
        Text(
          text = "What did you observe?",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          BystanderConcernCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
              modifier = Modifier.testTag("bystander_category_${cat.name.lowercase()}"),
            )
          }
        }
      }

      // 5. Observable Details (Zero Reporter Fields)
      item {
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Observable behavior or concern (do not include your own name)") },
          minLines = 4,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("bystander_description_input"),
        )
      }

      item {
        OutlinedTextField(
          value = voluntaryLocation,
          onValueChange = { voluntaryLocation = it },
          label = { Text("Optional: Workplace or site name (GPS is NEVER collected)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("bystander_location_input"),
        )
      }

      // 6. Zero-Permission Photo Picker with On-Device JPEG EXIF/GPS Stripping
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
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
                  text = "Optional Photo Evidence (${attachments.size}/${ZeroCollectionSanitizer.MAX_ATTACHMENTS})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "Zero storage permissions · EXIF, GPS & camera metadata stripped on-device.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                enabled = !isProcessingPhoto && attachments.size < ZeroCollectionSanitizer.MAX_ATTACHMENTS,
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("bystander_attach_photo_button"),
              ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isProcessingPhoto) "Stripping..." else "Add Photo")
              }
            }

            if (attachments.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                attachments.forEach { draft ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IslandTone.SAGE.softContainer,
                    border = BorderStroke(1.dp, IslandTone.SAGE.badgeTint.copy(alpha = 0.45f)),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = IslandTone.SAGE.badgeTint,
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = "${draft.displayLabel} (${draft.sizeKb} KB)",
                        style = MaterialTheme.typography.labelSmall,
                        color = IslandTone.SAGE.onSoftContainer,
                        fontWeight = FontWeight.SemiBold,
                      )
                      IconButton(
                        onClick = { attachments = attachments.filterNot { it.id == draft.id } },
                        modifier = Modifier.size(28.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Close,
                          contentDescription = "Remove photo",
                          tint = IslandTone.SAGE.onSoftContainer,
                          modifier = Modifier.size(15.dp),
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

      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Auto-scrub accidental emails & phone numbers",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = autoScrubPii,
            onCheckedChange = { autoScrubPii = it },
            modifier = Modifier.testTag("bystander_pii_scrub_switch"),
          )
        }
      }

      errorMessage?.let { err ->
        item {
          Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }

      // 7. Submit Button
      item {
        Button(
          enabled = !isSubmitting && description.trim().length >= 10,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = IslandTone.SAGE.badgeTint,
            contentColor = Color.White,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("bystander_submit_button"),
          onClick = {
            scope.launch {
              isSubmitting = true
              errorMessage = null
              val chars = description.toCharArray()
              val photoBytes = attachments.map { it.strippedJpegBytes }
              runCatching {
                gateway.submitReport(
                  session = session,
                  category = selectedCategory,
                  isEmergencyImminent = isImminentEmergency,
                  rawDescription = chars,
                  voluntaryLocationText = voluntaryLocation,
                  rawJpegAttachments = photoBytes,
                  autoScrubContactInfo = autoScrubPii,
                )
              }.onSuccess { result ->
                submissionResult = result
                description = ""
                voluntaryLocation = ""
                attachments = emptyList()
                isImminentEmergency = false
              }.onFailure { ex ->
                errorMessage = ex.message ?: "Unable to submit report."
              }
              isSubmitting = false
            }
          },
        ) {
          Text(
            text = if (isSubmitting) "Submitting Anonymously..." else "Submit Anonymous Report",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // 8. Anonymous Two-Way Follow-Up Lookup (Receipt Code Only)
      item {
        HorizontalDivider(
          color = MaterialTheme.colorScheme.outlineVariant,
          modifier = Modifier.padding(vertical = 6.dp),
        )
        Text(
          text = "Anonymous Two-Way Follow-Up",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Enter a prior receipt code to check questions from the Multi-Agency Watch Desk and reply anonymously without revealing your identity.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = checkReceiptInput,
            onValueChange = { checkReceiptInput = it },
            placeholder = { Text("XXXX-XXXX-XXXX-XXXX") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("bystander_receipt_lookup_input"),
          )
          FilledTonalButton(
            enabled = checkReceiptInput.trim().length >= 8,
            onClick = {
              scope.launch {
                followUpStatus = null
                runCatching {
                  gateway.checkFollowUpMessages(session, checkReceiptInput)
                }.onSuccess { msgs ->
                  followUpMessages = msgs
                  followUpChecked = true
                }.onFailure { err ->
                  followUpStatus = err.message ?: "Unable to look up follow-up thread."
                }
              }
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("bystander_check_replies_button"),
          ) {
            Text("Check")
          }
        }

        if (followUpChecked) {
          Spacer(Modifier.height(8.dp))
          if (followUpMessages.isEmpty()) {
            Text(
              text = "No Watch Desk follow-up questions yet for this receipt code. You can still post an anonymous update below.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              followUpMessages.forEach { msg ->
                Card(
                  shape = RoundedCornerShape(12.dp),
                  colors = CardDefaults.cardColors(
                    containerColor = if (msg.fromWatchDesk) {
                      IslandTone.PACIFIC.softContainer
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                  ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = if (msg.fromWatchDesk) "Multi-Agency Watch Desk" else "You (Anonymous Bystander)",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (msg.fromWatchDesk) IslandTone.PACIFIC.onSoftContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(msg.body, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = followUpReplyDraft,
              onValueChange = { followUpReplyDraft = it },
              placeholder = { Text("Add anonymous follow-up detail...") },
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("bystander_reply_input"),
            )
            Button(
              enabled = followUpReplyDraft.trim().length >= 2 && checkReceiptInput.trim().length >= 8,
              onClick = {
                scope.launch {
                  followUpStatus = null
                  runCatching {
                    gateway.postAnonymousFollowUp(
                      session = session,
                      userReceiptPassphrase = checkReceiptInput,
                      messageText = followUpReplyDraft,
                      autoScrubContactInfo = autoScrubPii,
                    )
                    gateway.checkFollowUpMessages(session, checkReceiptInput)
                  }.onSuccess { updated ->
                    followUpMessages = updated
                    followUpReplyDraft = ""
                    followUpStatus = "Anonymous reply delivered."
                  }.onFailure { err ->
                    followUpStatus = err.message ?: "Unable to deliver follow-up reply."
                  }
                }
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("bystander_send_reply_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send anonymous reply", modifier = Modifier.size(16.dp))
            }
          }
        }

        followUpStatus?.let { status ->
          Spacer(Modifier.height(4.dp))
          Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
      }
    }
  }

  // One-Time Receipt Code Dialog (Never Saved to Device Storage)
  submissionResult?.let { result ->
    AlertDialog(
      onDismissRequest = { submissionResult = null },
      modifier = Modifier.testTag("bystander_receipt_dialog"),
      title = {
        Text(
          text = "Report Submitted Anonymously",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "No identifying information was collected or saved on this device. " +
              "Write down this one-time receipt code if you want to check for anonymous follow-up questions from the Multi-Agency Watch Desk:",
            style = MaterialTheme.typography.bodySmall,
          )
          Surface(
            color = IslandTone.SAGE.softContainer,
            border = BorderStroke(1.dp, IslandTone.SAGE.badgeTint),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = result.receiptPassphrase,
              style = MaterialTheme.typography.titleMedium,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              color = IslandTone.SAGE.onSoftContainer,
              modifier = Modifier
                .padding(14.dp)
                .testTag("bystander_receipt_code_text"),
            )
          }
          Text(
            text = if (result.deliveredViaLiveRelay) {
              "Delivered via zero-collection HTTPS edge privacy relay."
            } else {
              "Delivered to ephemeral in-session Watch Desk queue (zero disk storage; configure local Edge Hub or VERISCOPE_ANONYMOUS_RELAY_URL for live relay)."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            checkReceiptInput = result.receiptPassphrase
            submissionResult = null
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("bystander_receipt_dismiss_button"),
        ) {
          Text("I Saved It — Clear Screen")
        }
      },
    )
  }
}

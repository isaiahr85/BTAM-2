package com.example.bystander

import com.example.btam.AuthorizedReport
import com.example.btam.AuthorizedSourceType
import com.example.btam.BtamEvidenceEvaluation
import com.example.btam.CommunicationSpace
import com.example.btam.SystemDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Transport interface implemented with an unauthenticated, header-stripped HTTP/Relay
 * or ephemeral in-memory preview store that disables IP logging and user auth.
 */
interface ZeroCollectionTransport {
  val isLiveEdgeRelay: Boolean

  /**
   * MUST NOT attach Authorization headers, Firebase Auth tokens, Instance IDs,
   * App Check user identifiers, or device User-Agent strings.
   */
  suspend fun dispatchAnonymousReport(
    payload: ZeroCollectionBystanderPayload,
    strippedHeaders: Map<String, String>,
  )

  suspend fun fetchTwoWayReplies(
    receiptHashSha256: String,
    strippedHeaders: Map<String, String>,
  ): List<TwoWayAnonymousMessage>

  suspend fun sendTwoWayReply(
    receiptHashSha256: String,
    sanitizedMessage: String,
    coarseTimestampEpochMs: Long,
    strippedHeaders: Map<String, String>,
  )
}

data class AnonymousSubmissionResult(
  val receiptPassphrase: String,
  val coarseSubmittedEpochMs: Long,
  val routedToEmergencyGuidance: Boolean,
  val deliveredViaLiveRelay: Boolean,
)

class AnonymousBystanderGateway(
  val transport: ZeroCollectionTransport,
) {
  // Fixed, generic header set to avoid device/OS fingerprinting
  private val anonymizedHeaders = mapOf(
    "Content-Type" to "application/json",
    "User-Agent" to "VeriScope-Anonymous-Intake/1.0",
    "Cache-Control" to "no-store",
    "DNT" to "1",
  )

  /**
   * Submits a bystander report under strict Non-Information Collection enforcement,
   * writing nothing to local storage and zeroing sensitive buffers on completion.
   */
  suspend fun submitReport(
    session: AnonymousBystanderSession,
    category: BystanderConcernCategory,
    isEmergencyImminent: Boolean,
    rawDescription: CharArray,
    voluntaryLocationText: String?,
    rawJpegAttachments: List<ByteArray> = emptyList(),
    autoScrubContactInfo: Boolean = true,
  ): AnonymousSubmissionResult = withContext(Dispatchers.IO) {
    // 1. Enforce zero-collection invariants before touching payload
    session.policy.enforceStrictCompliance()
    check(session.authUid == null && session.deviceFingerprint == null && !session.telemetryActive) {
      "Refusing submission: session contains non-anonymous state."
    }

    val receipt = ZeroCollectionSanitizer.generateAnonymousReceipt()
    val coarseTime = ZeroCollectionSanitizer.quantizeTimestamp(
      epochMs = System.currentTimeMillis(),
      bucketMinutes = session.policy.coarseTimestampBucketMinutes,
    )

    try {
      val cleanedText = ZeroCollectionSanitizer.scrubAccidentalContactInfo(
        text = String(rawDescription),
        enabled = autoScrubContactInfo,
      )
      require(cleanedText.length >= 10) {
        "Please include enough observable detail for the BTAM team to assess safety."
      }
      require(rawJpegAttachments.size <= ZeroCollectionSanitizer.MAX_ATTACHMENTS) {
        "Up to ${ZeroCollectionSanitizer.MAX_ATTACHMENTS} sanitized photo attachments are permitted."
      }

      val strippedImages = rawJpegAttachments.map {
        ZeroCollectionSanitizer.encodeSanitizedAttachment(it)
      }

      val payload = ZeroCollectionBystanderPayload(
        receiptHashSha256 = receipt.sha256HashForServer,
        coarseSubmittedEpochMs = coarseTime,
        concernCategory = category,
        isEmergencyImminent = isEmergencyImminent,
        incidentDescription = cleanedText,
        voluntarilyMentionedLocation = voluntaryLocationText?.trim()?.takeIf { it.isNotEmpty() },
        sanitizedAttachmentsBase64 = strippedImages,
      )

      transport.dispatchAnonymousReport(payload, anonymizedHeaders)

      AnonymousSubmissionResult(
        receiptPassphrase = receipt.rawPassphraseForUserOnly,
        coarseSubmittedEpochMs = coarseTime,
        routedToEmergencyGuidance = isEmergencyImminent,
        deliveredViaLiveRelay = transport.isLiveEdgeRelay,
      )
    } finally {
      // Wipe sensitive in-memory input buffer immediately
      rawDescription.fill('\u0000')
    }
  }

  suspend fun checkFollowUpMessages(
    session: AnonymousBystanderSession,
    userReceiptPassphrase: String,
  ): List<TwoWayAnonymousMessage> = withContext(Dispatchers.IO) {
    session.policy.enforceStrictCompliance()
    val hash = ZeroCollectionSanitizer.sha256Hex(userReceiptPassphrase)
    transport.fetchTwoWayReplies(hash, anonymizedHeaders)
  }

  suspend fun postAnonymousFollowUp(
    session: AnonymousBystanderSession,
    userReceiptPassphrase: String,
    messageText: String,
    autoScrubContactInfo: Boolean = true,
  ) = withContext(Dispatchers.IO) {
    session.policy.enforceStrictCompliance()
    val hash = ZeroCollectionSanitizer.sha256Hex(userReceiptPassphrase)
    val cleaned = ZeroCollectionSanitizer.scrubAccidentalContactInfo(messageText, autoScrubContactInfo)
    require(cleaned.length >= 2) { "Please enter a brief follow-up reply." }
    val coarseTime = ZeroCollectionSanitizer.quantizeTimestamp(
      System.currentTimeMillis(),
      session.policy.coarseTimestampBucketMinutes,
    )
    transport.sendTwoWayReply(hash, cleaned, coarseTime, anonymizedHeaders)
  }
}

/**
 * BTAM-side mapper converting an incoming zero-collection bystander submission
 * into VeriScope's BTAM Section X AuthorizedReport without any reporter identity fields.
 */
fun ZeroCollectionBystanderPayload.toBtamAuthorizedReport(): AuthorizedReport =
  AuthorizedReport(
    sourceType = AuthorizedSourceType.ORGANIZATIONAL_REPORTING_CHANNEL,
    systemDomain = SystemDomain.SUPERVISORS_AND_COWORKERS,
    platform = "VeriScope Anonymous Bystander Portal",
    spaceType = CommunicationSpace.CLOSED_OR_PRIVATE,
    timestampEpochMs = coarseSubmittedEpochMs,
    rawContent = incidentDescription,
    legalAuthorityRef = "VOLUNTARY_ANONYMOUS_BYSTANDER_ZERO_COLLECTION",
    evaluation = BtamEvidenceEvaluation(
      contextNotes = buildString {
        append("Category: ${concernCategory.label}.")
        voluntarilyMentionedLocation?.let { append(" Voluntary site ref: $it.") }
        if (sanitizedAttachmentsBase64.isNotEmpty()) {
          append(" ${sanitizedAttachmentsBase64.size} EXIF-stripped photo(s) attached.")
        }
        append(" Reporter identity not collected per policy.")
      },
      corroborationCount = 0,
      credibilityScore = 0.5,
      behavioralSignificance = if (concernCategory.isObjectivelyConcerning) 0.8 else 0.55,
    ),
    isImminentThreatToLife = isEmergencyImminent,
  )

package com.example.bystander

/**
 * Explicit VeriScope role definition enforcing a strict Zero-Collection posture
 * for unauthenticated bystander reporters.
 */
enum class VeriScopeRole {
  ANONYMOUS_BYSTANDER,
  WATCH_ANALYST,
  SECTOR_COMMAND_LEAD,
}

/**
 * Immutable policy contract attached to every Anonymous Bystander session.
 * All collection toggles are hardcoded to false and verified before any network dispatch.
 */
data class NonInformationCollectionPolicy(
  val role: VeriScopeRole = VeriScopeRole.ANONYMOUS_BYSTANDER,
  val requireAuthentication: Boolean = false,
  val collectAccountUidOrEmail: Boolean = false,
  val collectDeviceIdentifiers: Boolean = false,
  val collectIpOrNetworkHeaders: Boolean = false,
  val collectReporterLocation: Boolean = false,
  val collectAnalyticsOrCrashTelemetry: Boolean = false,
  val persistReportLocallyOnDevice: Boolean = false,
  val stripAttachmentMetadata: Boolean = true,
  val coarseTimestampBucketMinutes: Int = 60,
) {
  /**
   * Runtime invariant check executed before transmission. Throws if any prohibited
   * collection capability is ever enabled for the Anonymous Bystander role.
   */
  fun enforceStrictCompliance() {
    require(role == VeriScopeRole.ANONYMOUS_BYSTANDER) {
      "NonInformationCollectionPolicy applies exclusively to ANONYMOUS_BYSTANDER."
    }
    check(
      !requireAuthentication &&
        !collectAccountUidOrEmail &&
        !collectDeviceIdentifiers &&
        !collectIpOrNetworkHeaders &&
        !collectReporterLocation &&
        !collectAnalyticsOrCrashTelemetry &&
        !persistReportLocallyOnDevice &&
        stripAttachmentMetadata,
    ) {
      "Policy Violation: Attempted to enable prohibited information collection for ANONYMOUS_BYSTANDER."
    }
  }
}

/**
 * Ephemeral, in-memory-only session object. Holds no Firebase Auth UID, no device ID,
 * and no persistent session cookie.
 */
class AnonymousBystanderSession(
  val policy: NonInformationCollectionPolicy = NonInformationCollectionPolicy(),
) {
  val authUid: String? = null
  val deviceFingerprint: String? = null
  val telemetryActive: Boolean = false

  init {
    policy.enforceStrictCompliance()
  }
}

enum class BystanderConcernCategory(val label: String, val isObjectivelyConcerning: Boolean) {
  SUSPICIOUS_RECONNAISSANCE("Suspicious surveillance or site probing", true),
  INFRASTRUCTURE_TAMPERING("Power, water, road, or comms tampering", true),
  THREATENING_COMMUNICATION("Direct or veiled threatening statements", true),
  WEAPON_OR_VIOLENCE_CONCERN("Weapons, explosives, or violent intent", true),
  ROAD_OR_UTILITY_HAZARD("Downed lines, road block, or fire hazard", false),
  COMMUNITY_DISTRESS_CRISIS("Community distress or urgent welfare need", false),
}

enum class BystanderTriageStatus(val label: String) {
  IMMINENT_EMERGENCY_FLAGGED("Imminent Emergency"),
  PENDING_WATCH_TRIAGE("Pending Watch Desk Triage"),
  PROMOTED_TO_WATCH_CASE("Promoted to Watch Feed"),
}

/**
 * Strictly scoped payload allowed to leave the device.
 * Contains ONLY incident details voluntarily entered by the bystander—zero reporter fields.
 */
data class ZeroCollectionBystanderPayload(
  val receiptHashSha256: String,
  val coarseSubmittedEpochMs: Long,
  val concernCategory: BystanderConcernCategory,
  val isEmergencyImminent: Boolean,
  val incidentDescription: String,
  val voluntarilyMentionedLocation: String?,
  val sanitizedAttachmentsBase64: List<String> = emptyList(),
  val policyAttestationVersion: String = "ALOHAISAIAH-ZERO-COLLECT-2.0",
)

data class TwoWayAnonymousMessage(
  val messageId: String,
  val fromWatchDesk: Boolean,
  val body: String,
  val coarseTimestampEpochMs: Long,
)

/**
 * Analyst-facing representation of an incoming zero-collection bystander report
 * inside the Multi-Agency Watch Desk intake queue (zero reporter identity fields).
 */
data class BystanderQueueItem(
  val payload: ZeroCollectionBystanderPayload,
  val triageStatus: BystanderTriageStatus,
  val messages: List<TwoWayAnonymousMessage> = emptyList(),
)

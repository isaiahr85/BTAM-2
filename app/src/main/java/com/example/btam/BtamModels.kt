package com.example.btam

import java.util.UUID

// ============================================================================
// MULTI-SOURCE INFORMATION INTEGRATION & SYSTEMS APPROACH (NTAC 2026)
// ============================================================================

enum class AuthorizedSourceType {
  PUBLIC_OSINT_SOCIAL_MEDIA,
  PUBLIC_COMMUNITY_REPORTING,
  ORGANIZATIONAL_REPORTING_CHANNEL,
  VICTIM_WITNESS_VOLUNTARY_EVIDENCE,
  OPEN_SOURCE_TECHNICAL_INDICATOR,
  LAW_ENFORCEMENT_OR_SECURITY_PARTNER,
}

enum class SystemDomain(val isInternal: Boolean) {
  SUPERVISORS_AND_COWORKERS(true),
  HUMAN_RESOURCES(true),
  PHYSICAL_SECURITY(true),
  LEGAL(true),
  INFORMATION_TECHNOLOGY(true),
  CYBERSECURITY_AND_INSIDER_THREAT(true),
  LAW_ENFORCEMENT(false),
  JUDICIAL(false),
  MENTAL_HEALTH(false),
  ONLINE_AND_SOCIAL_MEDIA(false),
  FAMILY_AND_COMMUNITY(false),
}

data class BtamEvidenceEvaluation(
  val contextNotes: String,
  val corroborationCount: Int,
  val credibilityScore: Double,
  val behavioralSignificance: Double,
) {
  val meetsActionableThreshold: Boolean
    get() = credibilityScore >= 0.4 && (corroborationCount >= 1 || behavioralSignificance >= 0.6)
}

enum class CommunicationSpace {
  PUBLIC_OPEN,
  SEMI_PUBLIC_GROUP,
  CLOSED_OR_PRIVATE,
}

data class AuthorizedReport(
  val id: String = UUID.randomUUID().toString(),
  val sourceType: AuthorizedSourceType,
  val systemDomain: SystemDomain,
  val platform: String,
  val spaceType: CommunicationSpace,
  val timestampEpochMs: Long,
  val rawContent: String,
  val legalAuthorityRef: String,
  val evaluation: BtamEvidenceEvaluation,
  val isImminentThreatToLife: Boolean = false,
)

// ============================================================================
// DIGITAL ENTITY CORRELATION
// ============================================================================

enum class IdentifierType {
  USERNAME,
  PROFILE_ALIAS,
  CONTACT_INFO,
  EMAIL_ADDRESS,
  DEVICE_IDENTIFIER,
  BEHAVIORAL_SIGNATURE,
  LINGUISTIC_PATTERN,
}

data class DigitalIdentifier(
  val type: IdentifierType,
  val value: String,
  val platform: String,
  val confidence: Double,
  val legallyAuthorizedForDeviceData: Boolean = false,
)

data class DigitalObservation(
  val id: String = UUID.randomUUID().toString(),
  val accountId: String,
  val platform: String,
  val spaceType: CommunicationSpace,
  val timestampEpochMs: Long,
  val content: String,
  val replyTargetAccountId: String? = null,
  val isContextualReply: Boolean = false,
  val semanticHash: String,
  val latitude: Double? = null,
  val longitude: Double? = null,
)

data class CorrelatedEntityProfile(
  val entityId: String = UUID.randomUUID().toString(),
  val linkedAccountIds: Set<String>,
  val identifiers: List<DigitalIdentifier>,
  val platformsObserved: Set<String>,
  val migratedPublicToPrivate: Boolean,
  val behavioralContinuityScore: Double,
  val escalationPathwayNotes: List<String>,
  val communicationPathways: List<String>,
  val identifiedSupportNetworks: List<String>,
  val riskFactors: List<String>,
  val protectiveFactors: List<String>,
)

// ============================================================================
// AI-AUGMENTED BEHAVIORAL SCREENING & AI RISK LAYER
// ============================================================================

enum class BehavioralAutomationClass {
  HUMAN_ORGANIC,
  AUTOMATED_NOISE,
  ADAPTIVE_OR_AGENTIC,
  HUMAN_AI_HYBRID_UNCERTAIN,
}

enum class AiBehavioralCategory(val btamConsideration: String) {
  AUTOMATED_POSTING_SYSTEMS("Environmental noise assessment"),
  GOAL_ORIENTED_AI_AGENTS("Amplification and targeting assessment"),
  AUTONOMOUS_AI_WORKFLOWS("Coordination and escalation monitoring"),
  HUMAN_AI_HYBRID_OPERATIONS("Attribution uncertainty assessment"),
}

data class AiScreeningResult(
  val accountId: String,
  val classification: BehavioralAutomationClass,
  val aiCategory: AiBehavioralCategory?,
  val repetitivePostingRatio: Double,
  val identicalMessagingRatio: Double,
  val contextualAdaptationScore: Double,
  val crossPlatformMigrationDetected: Boolean,
  val coordinatedSchedulingScore: Double,
  val requiresAdditionalAnalyticalReview: Boolean,
  val rationale: String,
)

// ============================================================================
// NETWORK-AWARE BTAM ANALYSIS
// ============================================================================

data class InteractionEdge(
  val sourceAccountId: String,
  val targetAccountId: String,
  val weight: Double = 1.0,
  val platform: String,
  val timestampEpochMs: Long,
)

enum class NetworkRoleInterpretation {
  HIGH_BETWEENNESS_BROKER,
  HIGH_INFLUENCE_ACTOR,
  HIGH_ACTIVITY_PARTICIPANT,
  PERIPHERAL_PARTICIPANT,
}

data class NetworkNodeAssessment(
  val accountId: String,
  val betweennessCentrality: Double,
  val influenceScore: Double,
  val activityCount: Int,
  val roles: List<NetworkRoleInterpretation>,
  val preventionOpportunityNotes: String,
  val civilLibertiesNotice: String =
    "Network centrality alone does not indicate elevated threat potential; evaluate alongside corroborating behavioral indicators.",
)

// ============================================================================
// SPATIOTEMPORAL RISK CORRELATION
// ============================================================================

enum class SpatiotemporalEventType {
  COMMUNICATION_SPIKE,
  REPORTED_INCIDENT,
  COMMUNITY_EVENT,
  ORGANIZATIONAL_FACILITY_ACTIVITY,
}

data class SpatiotemporalEvent(
  val id: String = UUID.randomUUID().toString(),
  val type: SpatiotemporalEventType,
  val label: String,
  val timestampEpochMs: Long,
  val latitude: Double,
  val longitude: Double,
  val legalAuthorizationRef: String,
)

data class ConvergencePoint(
  val centerLatitude: Double,
  val centerLongitude: Double,
  val windowStartEpochMs: Long,
  val windowEndEpochMs: Long,
  val correlatedEvents: List<SpatiotemporalEvent>,
  val convergenceScore: Double,
  val recommendedActions: List<String>,
)

// ============================================================================
// PHASE 3: BEHAVIORAL INDICATORS & NTAC 20 ASSESSMENT THEMES
// ============================================================================

enum class WarningBehaviorIndicator {
  LEAKAGE,
  FIXATION,
  IDENTIFICATION,
  NOVEL_AGGRESSION,
  ENERGY_BURST,
  DIGITAL_ESCALATION_PATTERN,
}

enum class NtacAssessmentTheme(val category: String) {
  STRESSORS("Contextual"),
  HOME_LIFE("Contextual"),
  MENTAL_HEALTH("Contextual"),
  CRIMINAL_HISTORY("Contextual"),
  INTERPERSONAL_DIFFICULTIES("Contextual"),
  LACK_OF_CONSEQUENCES("Contextual"),
  CONCERNING_OR_THREATENING_COMMUNICATIONS("Behavioral"),
  INTEREST_IN_VIOLENT_TOPICS("Behavioral"),
  HISTORY_OF_VIOLENCE("Behavioral"),
  STALKING_HARASSING_OR_BULLYING("Behavioral"),
  EXTREME_BELIEFS("Behavioral"),
  FIXATIONS("Behavioral"),
  BEHAVIOR_CHANGES("Behavioral"),
  DESPERATION_OR_DESPAIR("Behavioral"),
  INTENSE_ANGER_OR_AGGRESSION("Behavioral"),
  INCONSISTENCY("Behavioral"),
  PLANNING_AND_FINAL_ACTS("Behavioral"),
  ELICITED_CONCERN_IN_OTHERS("Summative"),
  MOTIVE("Summative"),
  ACCESS_TO_WEAPONS("Summative"),
}

// ============================================================================
// MANAGEMENT, INTERVENTION & 6-PHASE BTAM CYCLE
// ============================================================================

enum class BtamCyclePhase(val order: Int, val title: String) {
  PHASE_1_IDENTIFICATION(1, "Identification"),
  PHASE_2_INFORMATION_COLLECTION(2, "Information Collection"),
  PHASE_3_BEHAVIORAL_ANALYSIS(3, "Behavioral Analysis"),
  PHASE_4_NETWORK_AND_ECOSYSTEM_ASSESSMENT(4, "Network & Ecosystem Assessment"),
  PHASE_5_THREAT_MANAGEMENT(5, "Threat Management"),
  PHASE_6_CONTINUOUS_ASSESSMENT(6, "Continuous Assessment"),
}

enum class InquiryTier {
  EMERGENCY_RESPONSE,
  REFERRAL_TO_ALTERNATIVE_RESOURCES,
  PRELIMINARY_INQUIRY,
  FULL_ASSESSMENT,
}

enum class RiskConcernLevel {
  LOW_CONTEXTUAL,
  MODERATE_ELEVATED,
  HIGH_URGENT,
  IMMINENT_EMERGENCY,
}

enum class InterventionType {
  THREAT_MANAGEMENT_PLAN,
  WELFARE_CHECK,
  COMMUNITY_INTERVENTION,
  EMPLOYER_ENGAGEMENT,
  SCHOOL_ENGAGEMENT,
  BEHAVIORAL_HEALTH_REFERRAL,
  SAFETY_PLANNING,
  ALTERNATIVE_DISPUTE_RESOLUTION,
}

data class BehavioralAssessmentSummary(
  val intentNotes: String,
  val capabilityNotes: String,
  val motives: List<String>,
  val grievances: List<String>,
  val stressors: List<String>,
  val protectiveFactors: List<String>,
  val warningBehaviors: Set<WarningBehaviorIndicator>,
  val ntacThemesObserved: Set<NtacAssessmentTheme>,
  val concernLevel: RiskConcernLevel,
)

data class ManagementIntervention(
  val type: InterventionType,
  val ownerRole: String,
  val description: String,
  val targetDateIso: String,
  val status: String = "PLANNED",
)

data class MonitoringCheckpoint(
  val checkpointId: String = UUID.randomUUID().toString(),
  val reviewedAtEpochMs: Long = System.currentTimeMillis(),
  val escalationIndicatorsChanged: Boolean,
  val communicationBehaviorDelta: String,
  val newRiskFactors: List<String>,
  val mitigationEffectivenessNotes: String,
  val updatedConcernLevel: RiskConcernLevel,
)

data class BtamCaseRecord(
  val caseId: String = UUID.randomUUID().toString(),
  val currentPhase: BtamCyclePhase,
  val inquiryTier: InquiryTier,
  val reports: List<AuthorizedReport>,
  val correlatedProfiles: List<CorrelatedEntityProfile>,
  val aiScreenings: List<AiScreeningResult>,
  val networkAssessments: List<NetworkNodeAssessment>,
  val convergencePoints: List<ConvergencePoint>,
  val behavioralAssessment: BehavioralAssessmentSummary?,
  val managementPlan: List<ManagementIntervention>,
  val reassessmentHistory: List<MonitoringCheckpoint>,
  val isClosed: Boolean = false,
)

data class GeminiBtamBriefing(
  val behavioralSignificanceSummary: String,
  val detectedWarningBehaviors: List<WarningBehaviorIndicator>,
  val detectedNtacThemes: List<NtacAssessmentTheme>,
  val aiEcosystemAssessment: String,
  val attributionUncertaintyNotes: String,
  val recommendedSupportiveInterventions: List<String>,
  val protectiveFactorsToReinforce: List<String>,
)

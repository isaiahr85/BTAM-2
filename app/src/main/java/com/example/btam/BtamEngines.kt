package com.example.btam

import com.example.network.ParsedSocialSignal
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import org.json.JSONArray
import org.json.JSONObject

// ============================================================================
// 1. DIGITAL ENTITY CORRELATOR
// ============================================================================

class DigitalEntityCorrelator {
  fun correlateEntities(
    accountIdentifiers: Map<String, List<DigitalIdentifier>>,
    observations: List<DigitalObservation>,
    supportNetworks: Map<String, List<String>> = emptyMap(),
    protectiveFactors: Map<String, List<String>> = emptyMap(),
  ): List<CorrelatedEntityProfile> {
    val accounts = accountIdentifiers.keys.toList()
    val parent = accounts.associateWith { it }.toMutableMap()

    fun find(x: String): String {
      var cur = x
      while (parent[cur] != cur) cur = parent[cur]!!
      return cur
    }

    fun union(a: String, b: String) {
      val ra = find(a)
      val rb = find(b)
      if (ra != rb) parent[ra] = rb
    }

    val sanitized = accountIdentifiers.mapValues { (_, ids) ->
      ids.filter {
        it.type != IdentifierType.DEVICE_IDENTIFIER || it.legallyAuthorizedForDeviceData
      }
    }

    val index = mutableMapOf<Pair<IdentifierType, String>, MutableList<String>>()
    sanitized.forEach { (accountId, ids) ->
      ids.filter { it.confidence >= 0.65 }.forEach { id ->
        val normalized = id.value.trim().lowercase()
        index.getOrPut(id.type to normalized) { mutableListOf() }.add(accountId)
      }
    }
    index.values.forEach { linked ->
      for (i in 1 until linked.size) union(linked[0], linked[i])
    }

    val clusters = accounts.groupBy { find(it) }
    return clusters.values.map { clusterAccounts ->
      val accountSet = clusterAccounts.toSet()
      val clusterIds = clusterAccounts.flatMap { sanitized[it].orEmpty() }
      val clusterObs = observations
        .filter { it.accountId in accountSet }
        .sortedBy { it.timestampEpochMs }

      val platforms = (clusterIds.map { it.platform } + clusterObs.map { it.platform }).toSet()
      val migratedToPrivate = detectPublicToPrivateMigration(clusterObs)
      val continuityScore = calculateContinuityScore(clusterIds, platforms.size)

      val escalationNotes = buildList {
        if (migratedToPrivate) {
          add("Observed migration from public platform activity into closed/private communication space.")
        }
        if (platforms.size >= 3) {
          add("Cross-platform behavioral continuity detected across ${platforms.size} platforms.")
        }
      }

      CorrelatedEntityProfile(
        linkedAccountIds = accountSet,
        identifiers = clusterIds,
        platformsObserved = platforms,
        migratedPublicToPrivate = migratedToPrivate,
        behavioralContinuityScore = continuityScore,
        escalationPathwayNotes = escalationNotes,
        communicationPathways = clusterObs.map { "${it.platform}:${it.spaceType}" }.distinct(),
        identifiedSupportNetworks = clusterAccounts.flatMap { supportNetworks[it].orEmpty() }.distinct(),
        riskFactors = escalationNotes,
        protectiveFactors = clusterAccounts.flatMap { protectiveFactors[it].orEmpty() }.distinct(),
      )
    }
  }

  private fun detectPublicToPrivateMigration(sortedObs: List<DigitalObservation>): Boolean {
    val firstPublic = sortedObs.firstOrNull { it.spaceType == CommunicationSpace.PUBLIC_OPEN }
    val laterPrivate = sortedObs.lastOrNull { it.spaceType == CommunicationSpace.CLOSED_OR_PRIVATE }
    return firstPublic != null && laterPrivate != null &&
      laterPrivate.timestampEpochMs > firstPublic.timestampEpochMs
  }

  private fun calculateContinuityScore(ids: List<DigitalIdentifier>, platformCount: Int): Double {
    if (ids.isEmpty()) return 0.0
    val avgConf = ids.map { it.confidence }.average()
    val crossPlatformFactor = (platformCount.coerceAtMost(4) / 4.0)
    return ((avgConf * 0.6) + (crossPlatformFactor * 0.4)).coerceIn(0.0, 1.0)
  }
}

// ============================================================================
// 2. AI-AUGMENTED BEHAVIORAL SCREENER
// ============================================================================

class AiBehavioralScreener {
  fun screenAccount(
    accountId: String,
    observations: List<DigitalObservation>,
    peerObservations: List<DigitalObservation> = emptyList(),
  ): AiScreeningResult {
    val sorted = observations.filter { it.accountId == accountId }.sortedBy { it.timestampEpochMs }
    if (sorted.size < 2) {
      return AiScreeningResult(
        accountId = accountId,
        classification = BehavioralAutomationClass.HUMAN_ORGANIC,
        aiCategory = null,
        repetitivePostingRatio = 0.0,
        identicalMessagingRatio = 0.0,
        contextualAdaptationScore = 1.0,
        crossPlatformMigrationDetected = false,
        coordinatedSchedulingScore = 0.0,
        requiresAdditionalAnalyticalReview = false,
        rationale = "Insufficient activity volume to indicate automated or agentic patterns.",
      )
    }

    val uniqueHashes = sorted.map { it.semanticHash }.toSet().size
    val identicalRatio = 1.0 - (uniqueHashes.toDouble() / sorted.size)

    val intervals = sorted.zipWithNext { a, b -> (b.timestampEpochMs - a.timestampEpochMs).toDouble() }
      .filter { it > 0 }
    val repetitiveRatio = if (intervals.size >= 2) {
      val mean = intervals.average()
      val stdDev = sqrt(intervals.map { (it - mean).pow(2) }.average())
      val cv = if (mean > 0) stdDev / mean else 1.0
      (1.0 - cv.coerceIn(0.0, 1.0))
    } else 0.0

    val contextualAdaptation = sorted.count { it.isContextualReply }.toDouble() / sorted.size
    val platforms = sorted.map { it.platform }.distinct()
    val crossPlatformMigration = platforms.size >= 2

    val coordinatedHits = sorted.count { obs ->
      peerObservations.any { peer ->
        peer.accountId != accountId &&
          peer.semanticHash == obs.semanticHash &&
          abs(peer.timestampEpochMs - obs.timestampEpochMs) <= 60_000L
      }
    }
    val coordinatedScheduling = coordinatedHits.toDouble() / sorted.size

    return when {
      identicalRatio >= 0.6 && contextualAdaptation < 0.2 && coordinatedScheduling < 0.4 -> AiScreeningResult(
        accountId = accountId,
        classification = BehavioralAutomationClass.AUTOMATED_NOISE,
        aiCategory = AiBehavioralCategory.AUTOMATED_POSTING_SYSTEMS,
        repetitivePostingRatio = repetitiveRatio,
        identicalMessagingRatio = identicalRatio,
        contextualAdaptationScore = contextualAdaptation,
        crossPlatformMigrationDetected = crossPlatformMigration,
        coordinatedSchedulingScore = coordinatedScheduling,
        requiresAdditionalAnalyticalReview = false,
        rationale = "Repetitive posting and identical messaging with minimal contextual adaptation; treated as environmental noise.",
      )
      coordinatedScheduling >= 0.4 && crossPlatformMigration -> AiScreeningResult(
        accountId = accountId,
        classification = BehavioralAutomationClass.ADAPTIVE_OR_AGENTIC,
        aiCategory = AiBehavioralCategory.AUTONOMOUS_AI_WORKFLOWS,
        repetitivePostingRatio = repetitiveRatio,
        identicalMessagingRatio = identicalRatio,
        contextualAdaptationScore = contextualAdaptation,
        crossPlatformMigrationDetected = true,
        coordinatedSchedulingScore = coordinatedScheduling,
        requiresAdditionalAnalyticalReview = true,
        rationale = "Coordinated multi-account scheduling and cross-platform migration; flag for coordination and escalation monitoring.",
      )
      contextualAdaptation >= 0.5 && repetitiveRatio >= 0.5 -> AiScreeningResult(
        accountId = accountId,
        classification = BehavioralAutomationClass.ADAPTIVE_OR_AGENTIC,
        aiCategory = AiBehavioralCategory.GOAL_ORIENTED_AI_AGENTS,
        repetitivePostingRatio = repetitiveRatio,
        identicalMessagingRatio = identicalRatio,
        contextualAdaptationScore = contextualAdaptation,
        crossPlatformMigrationDetected = crossPlatformMigration,
        coordinatedSchedulingScore = coordinatedScheduling,
        requiresAdditionalAnalyticalReview = true,
        rationale = "Persistent, context-sensitive interaction cadence; review for targeted engagement or amplification.",
      )
      (repetitiveRatio >= 0.4 || identicalRatio >= 0.35) && contextualAdaptation >= 0.25 -> AiScreeningResult(
        accountId = accountId,
        classification = BehavioralAutomationClass.HUMAN_AI_HYBRID_UNCERTAIN,
        aiCategory = AiBehavioralCategory.HUMAN_AI_HYBRID_OPERATIONS,
        repetitivePostingRatio = repetitiveRatio,
        identicalMessagingRatio = identicalRatio,
        contextualAdaptationScore = contextualAdaptation,
        crossPlatformMigrationDetected = crossPlatformMigration,
        coordinatedSchedulingScore = coordinatedScheduling,
        requiresAdditionalAnalyticalReview = true,
        rationale = "Mixed organic adaptation and scripted cadence; evaluate under attribution uncertainty safeguards.",
      )
      else -> AiScreeningResult(
        accountId = accountId,
        classification = BehavioralAutomationClass.HUMAN_ORGANIC,
        aiCategory = null,
        repetitivePostingRatio = repetitiveRatio,
        identicalMessagingRatio = identicalRatio,
        contextualAdaptationScore = contextualAdaptation,
        crossPlatformMigrationDetected = crossPlatformMigration,
        coordinatedSchedulingScore = coordinatedScheduling,
        requiresAdditionalAnalyticalReview = false,
        rationale = "Activity aligns with organic human interaction patterns.",
      )
    }
  }
}

// ============================================================================
// 3. NETWORK-AWARE BTAM ANALYZER (BRANDES BETWEENNESS + ROLE MAPPING)
// ============================================================================

class NetworkBtamAnalyzer {
  fun analyzeNetwork(edges: List<InteractionEdge>): List<NetworkNodeAssessment> {
    val nodes = edges.flatMap { listOf(it.sourceAccountId, it.targetAccountId) }.distinct()
    if (nodes.isEmpty()) return emptyList()

    val adj = nodes.associateWith { mutableSetOf<String>() }
    val inWeight = nodes.associateWith { 0.0 }.toMutableMap()
    val activity = nodes.associateWith { 0 }.toMutableMap()

    edges.forEach { e ->
      adj[e.sourceAccountId]?.add(e.targetAccountId)
      adj[e.targetAccountId]?.add(e.sourceAccountId)
      inWeight[e.targetAccountId] = (inWeight[e.targetAccountId] ?: 0.0) + e.weight
      activity[e.sourceAccountId] = (activity[e.sourceAccountId] ?: 0) + 1
      activity[e.targetAccountId] = (activity[e.targetAccountId] ?: 0) + 1
    }

    val betweenness = computeBrandesBetweenness(nodes, adj)
    val maxBetweenness = betweenness.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val maxInWeight = inWeight.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val maxActivity = activity.values.maxOrNull()?.takeIf { it > 0 } ?: 1

    return nodes.map { node ->
      val normBetweenness = (betweenness[node] ?: 0.0) / maxBetweenness
      val normInfluence = (inWeight[node] ?: 0.0) / maxInWeight
      val actCount = activity[node] ?: 0
      val normActivity = actCount.toDouble() / maxActivity

      val roles = mutableListOf<NetworkRoleInterpretation>()
      if (normBetweenness >= 0.65) roles.add(NetworkRoleInterpretation.HIGH_BETWEENNESS_BROKER)
      if (normInfluence >= 0.65) roles.add(NetworkRoleInterpretation.HIGH_INFLUENCE_ACTOR)
      if (normActivity >= 0.70) roles.add(NetworkRoleInterpretation.HIGH_ACTIVITY_PARTICIPANT)
      if (roles.isEmpty()) roles.add(NetworkRoleInterpretation.PERIPHERAL_PARTICIPANT)

      val preventionNotes = buildString {
        if (NetworkRoleInterpretation.HIGH_BETWEENNESS_BROKER in roles) {
          append("Potential information broker or trusted intermediary; assess alongside behavioral indicators. ")
        }
        if (NetworkRoleInterpretation.HIGH_INFLUENCE_ACTOR in roles) {
          append("High narrative influence; evaluate as a potential positive stakeholder for de-escalation and prevention. ")
        }
        if (NetworkRoleInterpretation.HIGH_ACTIVITY_PARTICIPANT in roles) {
          append("High visibility/activity participant; visibility alone does not indicate elevated threat.")
        }
        if (isEmpty()) append("Standard peripheral participant.")
      }.trim()

      NetworkNodeAssessment(
        accountId = node,
        betweennessCentrality = normBetweenness,
        influenceScore = normInfluence,
        activityCount = actCount,
        roles = roles,
        preventionOpportunityNotes = preventionNotes,
      )
    }.sortedByDescending { it.betweennessCentrality + it.influenceScore }
  }

  private fun computeBrandesBetweenness(
    nodes: List<String>,
    adj: Map<String, Set<String>>,
  ): Map<String, Double> {
    val cb = nodes.associateWith { 0.0 }.toMutableMap()
    for (s in nodes) {
      val stack = ArrayDeque<String>()
      val pred = nodes.associateWith { mutableListOf<String>() }
      val sigma = nodes.associateWith { 0.0 }.toMutableMap().apply { put(s, 1.0) }
      val dist = nodes.associateWith { -1 }.toMutableMap().apply { put(s, 0) }
      val queue = ArrayDeque<String>().apply { add(s) }

      while (queue.isNotEmpty()) {
        val v = queue.removeFirst()
        stack.addFirst(v)
        for (w in adj[v].orEmpty()) {
          if (dist[w]!! < 0) {
            queue.addLast(w)
            dist[w] = dist[v]!! + 1
          }
          if (dist[w] == dist[v]!! + 1) {
            sigma[w] = sigma[w]!! + sigma[v]!!
            pred[w]!!.add(v)
          }
        }
      }

      val delta = nodes.associateWith { 0.0 }.toMutableMap()
      while (stack.isNotEmpty()) {
        val w = stack.removeFirst()
        for (v in pred[w].orEmpty()) {
          val ratio = (sigma[v]!! / sigma[w]!!) * (1.0 + delta[w]!!)
          delta[v] = delta[v]!! + ratio
        }
        if (w != s) {
          cb[w] = cb[w]!! + delta[w]!!
        }
      }
    }
    return cb.mapValues { it.value / 2.0 }
  }
}

// ============================================================================
// 4. SPATIOTEMPORAL RISK CORRELATOR
// ============================================================================

class SpatiotemporalCorrelator {
  fun detectConvergencePoints(
    events: List<SpatiotemporalEvent>,
    radiusKm: Double = 2.0,
    timeWindowHours: Long = 24L,
  ): List<ConvergencePoint> {
    val authorizedEvents = events.filter { it.legalAuthorizationRef.isNotBlank() }
    val windowMs = timeWindowHours * 3_600_000L
    val visited = mutableSetOf<String>()
    val results = mutableListOf<ConvergencePoint>()

    for (seed in authorizedEvents) {
      if (seed.id in visited) continue
      val cluster = authorizedEvents.filter { other ->
        abs(other.timestampEpochMs - seed.timestampEpochMs) <= windowMs &&
          haversineKm(seed.latitude, seed.longitude, other.latitude, other.longitude) <= radiusKm
      }

      val distinctTypes = cluster.map { it.type }.toSet()
      if (cluster.size >= 2 && distinctTypes.size >= 2) {
        cluster.forEach { visited.add(it.id) }
        val avgLat = cluster.map { it.latitude }.average()
        val avgLon = cluster.map { it.longitude }.average()
        val score = (distinctTypes.size / 4.0 * 0.6 + (cluster.size.coerceAtMost(5) / 5.0) * 0.4)
          .coerceIn(0.0, 1.0)

        results.add(
          ConvergencePoint(
            centerLatitude = avgLat,
            centerLongitude = avgLon,
            windowStartEpochMs = cluster.minOf { it.timestampEpochMs },
            windowEndEpochMs = cluster.maxOf { it.timestampEpochMs },
            correlatedEvents = cluster,
            convergenceScore = score,
            recommendedActions = buildProtectiveRecommendations(distinctTypes),
          ),
        )
      }
    }
    return results.sortedByDescending { it.convergenceScore }
  }

  private fun buildProtectiveRecommendations(types: Set<SpatiotemporalEventType>): List<String> = buildList {
    if (SpatiotemporalEventType.ORGANIZATIONAL_FACILITY_ACTIVITY in types) {
      add("Review facility access controls and coordinate protective measures with Physical Security.")
    }
    if (SpatiotemporalEventType.COMMUNITY_EVENT in types) {
      add("Coordinate community outreach, event safety planning, and local partner liaison.")
    }
    if (SpatiotemporalEventType.REPORTED_INCIDENT in types) {
      add("Allocate multidisciplinary BTAM resources for immediate safety assessment and victim support.")
    }
    if (isEmpty()) {
      add("Monitor spatiotemporal cluster and validate context before resource escalation.")
    }
  }

  private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(a).coerceIn(0.0, 1.0))
  }
}

// ============================================================================
// 5. 6-PHASE BTAM CYCLE ORCHESTRATOR
// ============================================================================

class BtamCycleOrchestrator(
  private val entityCorrelator: DigitalEntityCorrelator = DigitalEntityCorrelator(),
  private val aiScreener: AiBehavioralScreener = AiBehavioralScreener(),
  private val networkAnalyzer: NetworkBtamAnalyzer = NetworkBtamAnalyzer(),
  private val spatiotemporalCorrelator: SpatiotemporalCorrelator = SpatiotemporalCorrelator(),
) {
  fun runAssessmentCycle(
    reports: List<AuthorizedReport>,
    accountIdentifiers: Map<String, List<DigitalIdentifier>>,
    observations: List<DigitalObservation>,
    edges: List<InteractionEdge>,
    spatiotemporalEvents: List<SpatiotemporalEvent>,
    observedIndicators: Set<WarningBehaviorIndicator>,
    observedThemes: Set<NtacAssessmentTheme>,
    motives: List<String>,
    grievances: List<String>,
    stressors: List<String>,
    protectiveFactors: List<String>,
  ): BtamCaseRecord {
    val inquiryTier = determineInquiryTier(reports, observedIndicators)
    if (inquiryTier == InquiryTier.EMERGENCY_RESPONSE) {
      return BtamCaseRecord(
        currentPhase = BtamCyclePhase.PHASE_5_THREAT_MANAGEMENT,
        inquiryTier = InquiryTier.EMERGENCY_RESPONSE,
        reports = reports,
        correlatedProfiles = emptyList(),
        aiScreenings = emptyList(),
        networkAssessments = emptyList(),
        convergencePoints = emptyList(),
        behavioralAssessment = BehavioralAssessmentSummary(
          intentNotes = "Imminent threat reported; bypass standard inquiry for immediate safety response.",
          capabilityNotes = "Verify with emergency responders.",
          motives = motives,
          grievances = grievances,
          stressors = stressors,
          protectiveFactors = protectiveFactors,
          warningBehaviors = observedIndicators,
          ntacThemesObserved = observedThemes,
          concernLevel = RiskConcernLevel.IMMINENT_EMERGENCY,
        ),
        managementPlan = listOf(
          ManagementIntervention(
            type = InterventionType.SAFETY_PLANNING,
            ownerRole = "Security & Local Law Enforcement",
            description = "Initiate emergency response protocol immediately; stabilize situation before Full Assessment.",
            targetDateIso = "IMMEDIATE",
          ),
        ),
        reassessmentHistory = emptyList(),
      )
    }

    val profiles = entityCorrelator.correlateEntities(accountIdentifiers, observations)
    val allAccounts = observations.map { it.accountId }.distinct()
    val aiScreenings = allAccounts.map { acct -> aiScreener.screenAccount(acct, observations, observations) }
    val networkAssessments = networkAnalyzer.analyzeNetwork(edges)
    val convergences = spatiotemporalCorrelator.detectConvergencePoints(spatiotemporalEvents)

    val concernLevel = evaluateConcernLevel(
      observedIndicators = observedIndicators,
      observedThemes = observedThemes,
      migratedToPrivate = profiles.any { it.migratedPublicToPrivate },
      adaptiveAiCount = aiScreenings.count { it.requiresAdditionalAnalyticalReview },
      convergenceCount = convergences.size,
      protectiveFactorCount = protectiveFactors.size,
    )

    val assessment = BehavioralAssessmentSummary(
      intentNotes = "Evaluated via ${reports.size} authorized reports across ${reports.map { it.systemDomain }.distinct().size} systems.",
      capabilityNotes = if (NtacAssessmentTheme.ACCESS_TO_WEAPONS in observedThemes) {
        "Weapons access theme flagged; assess protective legal/safety options."
      } else {
        "No direct weapons capability reported; continue contextual validation."
      },
      motives = motives,
      grievances = grievances,
      stressors = stressors,
      protectiveFactors = protectiveFactors,
      warningBehaviors = observedIndicators,
      ntacThemesObserved = observedThemes,
      concernLevel = concernLevel,
    )

    val plan = buildInterventionPlan(assessment, convergences, networkAssessments)

    return BtamCaseRecord(
      currentPhase = BtamCyclePhase.PHASE_5_THREAT_MANAGEMENT,
      inquiryTier = inquiryTier,
      reports = reports,
      correlatedProfiles = profiles,
      aiScreenings = aiScreenings,
      networkAssessments = networkAssessments,
      convergencePoints = convergences,
      behavioralAssessment = assessment,
      managementPlan = plan,
      reassessmentHistory = emptyList(),
    )
  }

  fun reassessCase(
    caseRecord: BtamCaseRecord,
    checkpoint: MonitoringCheckpoint,
    closeIfResolved: Boolean = false,
  ): BtamCaseRecord {
    val updatedHistory = caseRecord.reassessmentHistory + checkpoint
    val updatedAssessment = caseRecord.behavioralAssessment?.copy(
      concernLevel = checkpoint.updatedConcernLevel,
    )
    return caseRecord.copy(
      currentPhase = BtamCyclePhase.PHASE_6_CONTINUOUS_ASSESSMENT,
      behavioralAssessment = updatedAssessment,
      reassessmentHistory = updatedHistory,
      isClosed = closeIfResolved && checkpoint.updatedConcernLevel == RiskConcernLevel.LOW_CONTEXTUAL,
    )
  }

  private fun determineInquiryTier(
    reports: List<AuthorizedReport>,
    indicators: Set<WarningBehaviorIndicator>,
  ): InquiryTier {
    if (reports.any { it.isImminentThreatToLife }) return InquiryTier.EMERGENCY_RESPONSE
    val actionable = reports.filter { it.evaluation.meetsActionableThreshold }
    if (actionable.isEmpty()) return InquiryTier.REFERRAL_TO_ALTERNATIVE_RESOURCES

    val highSeverityIndicators = setOf(
      WarningBehaviorIndicator.LEAKAGE,
      WarningBehaviorIndicator.NOVEL_AGGRESSION,
      WarningBehaviorIndicator.DIGITAL_ESCALATION_PATTERN,
    )
    return if (indicators.any { it in highSeverityIndicators } || actionable.size >= 2) {
      InquiryTier.FULL_ASSESSMENT
    } else {
      InquiryTier.PRELIMINARY_INQUIRY
    }
  }

  private fun evaluateConcernLevel(
    observedIndicators: Set<WarningBehaviorIndicator>,
    observedThemes: Set<NtacAssessmentTheme>,
    migratedToPrivate: Boolean,
    adaptiveAiCount: Int,
    convergenceCount: Int,
    protectiveFactorCount: Int,
  ): RiskConcernLevel {
    var score = 0
    score += observedIndicators.size * 2
    if (NtacAssessmentTheme.PLANNING_AND_FINAL_ACTS in observedThemes) score += 5
    if (NtacAssessmentTheme.ACCESS_TO_WEAPONS in observedThemes) score += 3
    if (NtacAssessmentTheme.DESPERATION_OR_DESPAIR in observedThemes) score += 2
    if (migratedToPrivate) score += 2
    if (adaptiveAiCount > 0) score += 1
    if (convergenceCount > 0) score += 2
    score = (score - protectiveFactorCount).coerceAtLeast(0)

    return when {
      score >= 9 -> RiskConcernLevel.HIGH_URGENT
      score >= 4 -> RiskConcernLevel.MODERATE_ELEVATED
      else -> RiskConcernLevel.LOW_CONTEXTUAL
    }
  }

  private fun buildInterventionPlan(
    assessment: BehavioralAssessmentSummary,
    convergences: List<ConvergencePoint>,
    networkAssessments: List<NetworkNodeAssessment>,
  ): List<ManagementIntervention> = buildList {
    if (NtacAssessmentTheme.MENTAL_HEALTH in assessment.ntacThemesObserved ||
      NtacAssessmentTheme.DESPERATION_OR_DESPAIR in assessment.ntacThemesObserved
    ) {
      add(
        ManagementIntervention(
          type = InterventionType.BEHAVIORAL_HEALTH_REFERRAL,
          ownerRole = "EAP / Community Mental Health Partner",
          description = "Offer trauma-informed counseling, EAP support, and crisis resources.",
          targetDateIso = "Within 48 hours",
        ),
      )
    }
    if (assessment.grievances.isNotEmpty()) {
      add(
        ManagementIntervention(
          type = InterventionType.EMPLOYER_ENGAGEMENT,
          ownerRole = "HR / Ombudsman / Management",
          description = "Address workplace or community grievances via fair mediation and alternative dispute resolution.",
          targetDateIso = "Within 72 hours",
        ),
      )
    }
    if (assessment.concernLevel == RiskConcernLevel.HIGH_URGENT) {
      add(
        ManagementIntervention(
          type = InterventionType.WELFARE_CHECK,
          ownerRole = "BTAM Lead & Local Law Enforcement Liaison",
          description = "Coordinate non-punitive welfare check and implement individualized threat management & safety plan.",
          targetDateIso = "Within 24 hours",
        ),
      )
    }
    if (convergences.isNotEmpty()) {
      add(
        ManagementIntervention(
          type = InterventionType.SAFETY_PLANNING,
          ownerRole = "Physical Security & Facility Management",
          description = "Implement protective measures and outreach around ${convergences.size} spatiotemporal convergence point(s).",
          targetDateIso = "Prior to scheduled event window",
        ),
      )
    }
    if (networkAssessments.any { NetworkRoleInterpretation.HIGH_INFLUENCE_ACTOR in it.roles }) {
      add(
        ManagementIntervention(
          type = InterventionType.COMMUNITY_INTERVENTION,
          ownerRole = "Community Safety Liaison",
          description = "Engage prosocial high-influence community stakeholders to encourage de-escalation and support.",
          targetDateIso = "Within 1 week",
        ),
      )
    }
    if (isEmpty()) {
      add(
        ManagementIntervention(
          type = InterventionType.THREAT_MANAGEMENT_PLAN,
          ownerRole = "BTAM Team",
          description = "Maintain low-threshold monitoring and document supportive check-in schedule.",
          targetDateIso = "Next scheduled BTAM review",
        ),
      )
    }
  }
}

// ============================================================================
// 6. FACEBOOK / TELEGRAM WEBHOOK ADAPTER + SERIALIZATION + BASELINE SCENARIO
// ============================================================================

object SocialSignalToBtamAdapter {
  fun convert(
    signals: List<ParsedSocialSignal>,
    legalAuthorityRef: String = "AUTH-WEBHOOK-PUBLIC-OSINT",
  ): Pair<List<AuthorizedReport>, List<DigitalObservation>> {
    val reports = mutableListOf<AuthorizedReport>()
    val observations = mutableListOf<DigitalObservation>()

    signals.forEachIndexed { idx, sig ->
      val lower = sig.messageText.lowercase()
      val isPrivate = sig.channel.contains("dm", ignoreCase = true) ||
        sig.channel.contains("private", ignoreCase = true) ||
        sig.channel.contains("group", ignoreCase = true)
      val space = when {
        sig.channel.contains("private", ignoreCase = true) -> CommunicationSpace.CLOSED_OR_PRIVATE
        isPrivate -> CommunicationSpace.SEMI_PUBLIC_GROUP
        else -> CommunicationSpace.PUBLIC_OPEN
      }
      val hasUrgentMarker = listOf("evacuate", "lockdown", "closure", "confront", "target").any { lower.contains(it) }
      val sigScore = if (hasUrgentMarker) 0.72 else 0.45

      reports.add(
        AuthorizedReport(
          id = "wh-rep-$idx-${sig.timestampMs}",
          sourceType = AuthorizedSourceType.PUBLIC_OSINT_SOCIAL_MEDIA,
          systemDomain = SystemDomain.ONLINE_AND_SOCIAL_MEDIA,
          platform = sig.platform,
          spaceType = space,
          timestampEpochMs = sig.timestampMs,
          rawContent = sig.messageText,
          legalAuthorityRef = legalAuthorityRef,
          evaluation = BtamEvidenceEvaluation(
            contextNotes = "Ingested from ${sig.platform} channel '${sig.channel}' via VeriScope webhook.",
            corroborationCount = if (sig.hasExternalLink) 1 else 0,
            credibilityScore = 0.65,
            behavioralSignificance = sigScore,
          ),
          isImminentThreatToLife = false,
        ),
      )

      observations.add(
        DigitalObservation(
          id = "wh-obs-$idx-${sig.timestampMs}",
          accountId = "${sig.platform.lowercase()}:${sig.senderId}",
          platform = sig.platform,
          spaceType = space,
          timestampEpochMs = sig.timestampMs,
          content = sig.messageText,
          isContextualReply = sig.messageText.contains("@") || sig.messageText.contains("reply", ignoreCase = true),
          semanticHash = normalizeHash(sig.messageText),
          latitude = 19.5519,
          longitude = -155.0131,
        ),
      )
    }
    return reports to observations
  }

  private fun normalizeHash(text: String): String {
    val tokens = text.lowercase()
      .replace(Regex("[^a-z0-9 ]"), "")
      .split(Regex("\\s+"))
      .filter { it.length > 3 }
      .take(6)
    return if (tokens.isEmpty()) "empty" else tokens.joinToString("-")
  }
}

object BtamCaseJsonSerializer {
  fun toJsonString(record: BtamCaseRecord): String {
    return JSONObject().apply {
      put("caseId", record.caseId)
      put("phase", record.currentPhase.name)
      put("inquiryTier", record.inquiryTier.name)
      put("reportCount", record.reports.size)
      put("concernLevel", record.behavioralAssessment?.concernLevel?.name ?: "PENDING")
      put("intentNotes", record.behavioralAssessment?.intentNotes ?: "")
      put("warningBehaviors", JSONArray(record.behavioralAssessment?.warningBehaviors?.map { it.name }.orEmpty()))
      put("ntacThemes", JSONArray(record.behavioralAssessment?.ntacThemesObserved?.map { it.name }.orEmpty()))
      put("grievances", JSONArray(record.behavioralAssessment?.grievances.orEmpty()))
      put("stressors", JSONArray(record.behavioralAssessment?.stressors.orEmpty()))
      put("protectiveFactors", JSONArray(record.behavioralAssessment?.protectiveFactors.orEmpty()))
      put(
        "aiScreenings",
        JSONArray().apply {
          record.aiScreenings.forEach { s ->
            put(
              JSONObject().apply {
                put("accountId", s.accountId)
                put("classification", s.classification.name)
                put("aiCategory", s.aiCategory?.name ?: "NONE")
                put("requiresReview", s.requiresAdditionalAnalyticalReview)
                put("rationale", s.rationale)
              },
            )
          }
        },
      )
      put(
        "networkAssessments",
        JSONArray().apply {
          record.networkAssessments.take(5).forEach { n ->
            put(
              JSONObject().apply {
                put("accountId", n.accountId)
                put("betweenness", n.betweennessCentrality)
                put("influence", n.influenceScore)
                put("roles", JSONArray(n.roles.map { it.name }))
              },
            )
          }
        },
      )
      put("convergenceCount", record.convergencePoints.size)
    }.toString()
  }
}

object BtamBaselineCaseFactory {
  fun buildOrchidlandCase(
    orchestrator: BtamCycleOrchestrator = BtamCycleOrchestrator(),
    extraSignals: List<ParsedSocialSignal> = emptyList(),
  ): BtamCaseRecord {
    val baseTs = 1_765_200_000_000L
    val (whReports, whObs) = SocialSignalToBtamAdapter.convert(extraSignals)

    val reports = listOf(
      AuthorizedReport(
        id = "rep-org-1",
        sourceType = AuthorizedSourceType.ORGANIZATIONAL_REPORTING_CHANNEL,
        systemDomain = SystemDomain.HUMAN_RESOURCES,
        platform = "Internal Portal",
        spaceType = CommunicationSpace.CLOSED_OR_PRIVATE,
        timestampEpochMs = baseTs,
        rawContent = "Coworker reported acute workplace stress and verbal frustration following schedule reorganization.",
        legalAuthorityRef = "ORG-BTAM-POLICY-2026",
        evaluation = BtamEvidenceEvaluation(
          contextNotes = "Corroborated by supervisor check-in; no direct threat stated.",
          corroborationCount = 2,
          credibilityScore = 0.82,
          behavioralSignificance = 0.68,
        ),
      ),
      AuthorizedReport(
        id = "rep-osint-2",
        sourceType = AuthorizedSourceType.PUBLIC_OSINT_SOCIAL_MEDIA,
        systemDomain = SystemDomain.ONLINE_AND_SOCIAL_MEDIA,
        platform = "Telegram",
        spaceType = CommunicationSpace.PUBLIC_OPEN,
        timestampEpochMs = baseTs + 3_600_000L,
        rawContent = "Public community forum posts expressing unresolved grievance over Puna corridor closure and community meeting.",
        legalAuthorityRef = "PUBLIC-OSINT-AUDIT-04",
        evaluation = BtamEvidenceEvaluation(
          contextNotes = "Open-source public board observation; evaluated for leakage vs. venting.",
          corroborationCount = 1,
          credibilityScore = 0.70,
          behavioralSignificance = 0.62,
        ),
      ),
    ) + whReports

    val identifiers = mapOf(
      "acct_community_alpha" to listOf(
        DigitalIdentifier(IdentifierType.USERNAME, "puna_watch_808", "Facebook", 0.85),
        DigitalIdentifier(IdentifierType.LINGUISTIC_PATTERN, "puna-road-grievance-sig", "Facebook", 0.78),
      ),
      "acct_tg_alpha" to listOf(
        DigitalIdentifier(IdentifierType.USERNAME, "puna_watch_808", "Telegram", 0.88),
      ),
      "acct_bot_noise" to listOf(
        DigitalIdentifier(IdentifierType.USERNAME, "hi_alert_mirror_09", "Telegram", 0.72),
      ),
      "acct_mediator_hub" to listOf(
        DigitalIdentifier(IdentifierType.USERNAME, "orchidland_neighborhood_lead", "Facebook", 0.90),
      ),
    )

    val observations = listOf(
      DigitalObservation("obs-1", "acct_community_alpha", "Facebook", CommunicationSpace.PUBLIC_OPEN, baseTs, "Public post about community meeting dispute.", isContextualReply = true, semanticHash = "meeting-dispute-1", latitude = 19.5519, longitude = -155.0131),
      DigitalObservation("obs-2", "acct_tg_alpha", "Telegram", CommunicationSpace.CLOSED_OR_PRIVATE, baseTs + 7_200_000L, "Moved discussion to smaller private group after thread lock.", isContextualReply = true, semanticHash = "private-followup-2", latitude = 19.5530, longitude = -155.0145),
      DigitalObservation("obs-3", "acct_bot_noise", "Telegram", CommunicationSpace.PUBLIC_OPEN, baseTs + 60_000L, "BREAKING: Highway 130 update share now", isContextualReply = false, semanticHash = "hwy130-spam"),
      DigitalObservation("obs-4", "acct_bot_noise", "Telegram", CommunicationSpace.PUBLIC_OPEN, baseTs + 120_000L, "BREAKING: Highway 130 update share now", isContextualReply = false, semanticHash = "hwy130-spam"),
      DigitalObservation("obs-5", "acct_bot_noise", "Telegram", CommunicationSpace.PUBLIC_OPEN, baseTs + 180_000L, "BREAKING: Highway 130 update share now", isContextualReply = false, semanticHash = "hwy130-spam"),
      DigitalObservation("obs-6", "acct_mediator_hub", "Facebook", CommunicationSpace.PUBLIC_OPEN, baseTs + 5_400_000L, "Let's coordinate calmly at the Keaʻau community center.", isContextualReply = true, semanticHash = "deescalate-keaau"),
    ) + whObs

    val edges = listOf(
      InteractionEdge("acct_community_alpha", "acct_mediator_hub", 2.0, "Facebook", baseTs + 1_000L),
      InteractionEdge("acct_mediator_hub", "acct_tg_alpha", 1.5, "Telegram", baseTs + 2_000L),
      InteractionEdge("acct_bot_noise", "acct_mediator_hub", 1.0, "Telegram", baseTs + 3_000L),
      InteractionEdge("acct_mediator_hub", "acct_community_beta", 1.8, "Facebook", baseTs + 4_000L),
    )

    val events = listOf(
      SpatiotemporalEvent(
        id = "st-comm-1",
        type = SpatiotemporalEventType.COMMUNICATION_SPIKE,
        label = "Public Forum Grievance Burst (Orchidland)",
        timestampEpochMs = baseTs + 1_800_000L,
        latitude = 19.5519,
        longitude = -155.0131,
        legalAuthorizationRef = "PUBLIC-OSINT-AUDIT-04",
      ),
      SpatiotemporalEvent(
        id = "st-event-2",
        type = SpatiotemporalEventType.COMMUNITY_EVENT,
        label = "Orchidland Community Town Hall",
        timestampEpochMs = baseTs + 7_200_000L,
        latitude = 19.5542,
        longitude = -155.0110,
        legalAuthorizationRef = "COMMUNITY-CALENDAR-PUBLIC",
      ),
      SpatiotemporalEvent(
        id = "st-fac-3",
        type = SpatiotemporalEventType.ORGANIZATIONAL_FACILITY_ACTIVITY,
        label = "Keaʻau Regional Facility Shift Change",
        timestampEpochMs = baseTs + 10_800_000L,
        latitude = 19.6219,
        longitude = -155.0408,
        legalAuthorizationRef = "ORG-FACILITY-SCHEDULE",
      ),
    )

    return orchestrator.runAssessmentCycle(
      reports = reports,
      accountIdentifiers = identifiers,
      observations = observations,
      edges = edges,
      spatiotemporalEvents = events,
      observedIndicators = setOf(
        WarningBehaviorIndicator.FIXATION,
        WarningBehaviorIndicator.DIGITAL_ESCALATION_PATTERN,
      ),
      observedThemes = setOf(
        NtacAssessmentTheme.STRESSORS,
        NtacAssessmentTheme.INTERPERSONAL_DIFFICULTIES,
        NtacAssessmentTheme.CONCERNING_OR_THREATENING_COMMUNICATIONS,
        NtacAssessmentTheme.ELICITED_CONCERN_IN_OTHERS,
      ),
      motives = listOf("Perceived procedural unfairness during community/workplace change"),
      grievances = listOf("Unresolved scheduling and Puna access-corridor dispute"),
      stressors = listOf("Recent shift reorganization", "Commute disruption on Highway 130"),
      protectiveFactors = listOf("Active neighborhood peer mediator", "Willingness to engage EAP support"),
    )
  }
}

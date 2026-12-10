package com.example.groundops.coop

import com.example.groundops.crypto.AuthorityVerifier
import com.example.groundops.crypto.SignedAuthorityToken
import com.example.groundops.proto.HubSite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Operational Continuity-of-Operations (COOP) postures for Hawaiʻi Island GroundOps.
 */
enum class OpsPosture(val code: Int, val label: String, val summary: String) {
  GREEN(0, "GREEN", "Nominal Multi-Agency Cloud & WAN Connected"),
  AMBER(1, "AMBER", "Degraded WAN / Elevated Watch Posture"),
  RED(2, "RED", "WAN Blackout (>=30m) · Sector Autonomy & OLED HUD"),
  BLACK(3, "BLACK", "Stay-Behind FOB Autonomy (>=24h No Civil Defense Heartbeat)");

  val autoEngagesOledTactical: Boolean get() = this == RED || this == BLACK

  companion object {
    fun fromCode(code: Int): OpsPosture = entries.firstOrNull { it.code == code } ?: GREEN
  }
}

enum class CommandAuthority(val code: Int, val label: String) {
  COUNTY_CENTRALIZED(0, "COUNTY_CENTRALIZED"),
  PUNA_KAU_SECTOR_LEAD(1, "PUNA_KAU_SECTOR_LEAD"),
  LOCAL_FOB_STAY_BEHIND(2, "LOCAL_FOB_STAY_BEHIND");

  companion object {
    fun fromCode(code: Int): CommandAuthority = entries.firstOrNull { it.code == code } ?: COUNTY_CENTRALIZED
  }
}

data class CoopAuditEntry(
  val epochSec: Long,
  val posture: OpsPosture,
  val authority: CommandAuthority,
  val sequenceNum: Long,
  val reason: String,
)

data class CoopState(
  val posture: OpsPosture = OpsPosture.GREEN,
  val authority: CommandAuthority = CommandAuthority.COUNTY_CENTRALIZED,
  val activeFobSite: HubSite = HubSite.ORCHIDLAND_40TH_FOB,
  val designatedLeadCallsign: String = "PUNA-FOB-40",
  val lastAuthoritySequenceNum: Long = 1L,
  val wanOutageStartedEpochSec: Long? = null,
  val lastCivilDefenseHeartbeatSec: Long = System.currentTimeMillis() / 1000L,
  val auditReason: String = "Nominal Hawaiʻi multi-agency connectivity",
  val auditTrail: List<CoopAuditEntry> = emptyList(),
)

/**
 * Deterministic COOP Stay-Behind State Machine.
 *
 * Escalation rules:
 *  - WAN lost (<30m) -> AMBER
 *  - WAN lost >= 30 minutes (1800s) -> RED + PUNA_KAU_SECTOR_LEAD
 *  - Civil Defense heartbeat timeout >= 24 hours (86400s) -> BLACK + LOCAL_FOB_STAY_BEHIND
 *
 * Asymmetric Stand-Down rule:
 *  - Stepping DOWN from RED/BLACK requires a cryptographically verified Ed25519/ECDSA
 *    [SignedAuthorityToken] AND strictly increasing `sequenceNum > lastAuthoritySequenceNum`
 *    to prevent replay or spoofing during contested communications.
 */
class StayBehindStateMachine(
  val verifier: AuthorityVerifier = AuthorityVerifier(),
  initialState: CoopState = CoopState(),
) {
  companion object {
    const val WAN_BLACKOUT_RED_THRESHOLD_SEC = 30L * 60L // 30 minutes
    const val CD_HEARTBEAT_BLACK_THRESHOLD_SEC = 24L * 60L * 60L // 24 hours
  }

  private val _state = MutableStateFlow(initialState)
  val state: StateFlow<CoopState> = _state.asStateFlow()

  fun selectActiveFobSite(site: HubSite, callsign: String? = null) {
    val cur = _state.value
    _state.value = cur.copy(
      activeFobSite = site,
      designatedLeadCallsign = callsign?.takeIf { it.isNotBlank() } ?: defaultCallsignFor(site),
    )
  }

  /**
   * Evaluates live WAN and Civil Defense heartbeat telemetry and deterministically escalates
   * posture when blackout thresholds are crossed. Never auto-de-escalates from RED or BLACK.
   */
  fun evaluateConnectivity(
    wanReachable: Boolean,
    nowEpochSec: Long = System.currentTimeMillis() / 1000L,
    civilDefenseHeartbeatReceived: Boolean = false,
  ): CoopState {
    val cur = _state.value
    val updatedHeartbeat = if (civilDefenseHeartbeatReceived) nowEpochSec else cur.lastCivilDefenseHeartbeatSec
    val wanOutageStart = when {
      wanReachable -> null
      cur.wanOutageStartedEpochSec != null -> cur.wanOutageStartedEpochSec
      else -> nowEpochSec
    }

    val outageDurationSec = if (wanOutageStart != null) (nowEpochSec - wanOutageStart).coerceAtLeast(0L) else 0L
    val heartbeatAgeSec = (nowEpochSec - updatedHeartbeat).coerceAtLeast(0L)

    val candidate = when {
      heartbeatAgeSec >= CD_HEARTBEAT_BLACK_THRESHOLD_SEC -> {
        cur.copy(
          posture = OpsPosture.BLACK,
          authority = CommandAuthority.LOCAL_FOB_STAY_BEHIND,
          wanOutageStartedEpochSec = wanOutageStart,
          lastCivilDefenseHeartbeatSec = updatedHeartbeat,
          auditReason = "24h Civil Defense heartbeat timeout (${heartbeatAgeSec / 3600}h) -> BLACK Stay-Behind",
        )
      }
      !wanReachable && outageDurationSec >= WAN_BLACKOUT_RED_THRESHOLD_SEC -> {
        val nextPosture = if (cur.posture.code >= OpsPosture.RED.code) cur.posture else OpsPosture.RED
        val nextAuth = if (cur.authority.code >= CommandAuthority.PUNA_KAU_SECTOR_LEAD.code) {
          cur.authority
        } else {
          CommandAuthority.PUNA_KAU_SECTOR_LEAD
        }
        cur.copy(
          posture = nextPosture,
          authority = nextAuth,
          wanOutageStartedEpochSec = wanOutageStart,
          lastCivilDefenseHeartbeatSec = updatedHeartbeat,
          auditReason = "WAN blackout >=30m (${outageDurationSec / 60}m) -> ${nextPosture.name} Sector Autonomy",
        )
      }
      !wanReachable && cur.posture == OpsPosture.GREEN -> {
        cur.copy(
          posture = OpsPosture.AMBER,
          wanOutageStartedEpochSec = wanOutageStart,
          lastCivilDefenseHeartbeatSec = updatedHeartbeat,
          auditReason = "WAN intermittent / degraded -> AMBER watch posture",
        )
      }
      wanReachable && cur.posture == OpsPosture.AMBER -> {
        cur.copy(
          posture = OpsPosture.GREEN,
          wanOutageStartedEpochSec = null,
          lastCivilDefenseHeartbeatSec = updatedHeartbeat,
          auditReason = "WAN restored from AMBER -> GREEN nominal",
        )
      }
      else -> {
        // RED and BLACK never auto-stand-down merely because WAN flickers back
        cur.copy(
          wanOutageStartedEpochSec = wanOutageStart,
          lastCivilDefenseHeartbeatSec = updatedHeartbeat,
        )
      }
    }

    if (candidate.posture != cur.posture || candidate.authority != cur.authority) {
      val entry = CoopAuditEntry(
        epochSec = nowEpochSec,
        posture = candidate.posture,
        authority = candidate.authority,
        sequenceNum = candidate.lastAuthoritySequenceNum,
        reason = candidate.auditReason,
      )
      _state.value = candidate.copy(auditTrail = (listOf(entry) + cur.auditTrail).take(20))
    } else {
      _state.value = candidate
    }
    return _state.value
  }

  /**
   * Escalates posture explicitly (e.g., field commander declares RED/BLACK during grid loss).
   * Rejects unverified downward transitions.
   */
  fun escalatePosture(
    targetPosture: OpsPosture,
    reason: String,
    nowEpochSec: Long = System.currentTimeMillis() / 1000L,
  ): Result<CoopState> {
    val cur = _state.value
    if (targetPosture.code < cur.posture.code) {
      return Result.failure(
        SecurityException("Asymmetric COOP Guard: Stepping down from ${cur.posture.name} requires a verified signed authority token."),
      )
    }
    val nextAuthority = when (targetPosture) {
      OpsPosture.GREEN, OpsPosture.AMBER -> cur.authority
      OpsPosture.RED -> if (cur.authority.code < CommandAuthority.PUNA_KAU_SECTOR_LEAD.code) {
        CommandAuthority.PUNA_KAU_SECTOR_LEAD
      } else {
        cur.authority
      }
      OpsPosture.BLACK -> CommandAuthority.LOCAL_FOB_STAY_BEHIND
    }
    val nextState = cur.copy(
      posture = targetPosture,
      authority = nextAuthority,
      auditReason = reason,
      auditTrail = (listOf(
        CoopAuditEntry(nowEpochSec, targetPosture, nextAuthority, cur.lastAuthoritySequenceNum, reason),
      ) + cur.auditTrail).take(20),
    )
    _state.value = nextState
    return Result.success(nextState)
  }

  /**
   * Applies a cryptographically signed Civil Defense / Sector Command authority delegation
   * or stand-down token. Enforces both signature verification AND strictly monotonic sequenceNum.
   */
  fun applySignedAuthorityToken(
    token: SignedAuthorityToken,
    nowEpochSec: Long = System.currentTimeMillis() / 1000L,
  ): Result<CoopState> {
    val cur = _state.value
    if (token.sequenceNum <= cur.lastAuthoritySequenceNum) {
      return Result.failure(
        SecurityException("Replay rejected: token seq #${token.sequenceNum} <= current seq #${cur.lastAuthoritySequenceNum}."),
      )
    }
    if (!verifier.verify(token)) {
      return Result.failure(
        SecurityException("Cryptographic signature verification failed for authority token seq #${token.sequenceNum}."),
      )
    }
    val nextPosture = OpsPosture.fromCode(token.targetPostureCode)
    val nextAuthority = CommandAuthority.fromCode(token.authorityCode)
    val auditEntry = CoopAuditEntry(
      epochSec = nowEpochSec,
      posture = nextPosture,
      authority = nextAuthority,
      sequenceNum = token.sequenceNum,
      reason = "Verified ${token.algorithm} token #${token.sequenceNum}: ${token.reason}",
    )
    val nextState = cur.copy(
      posture = nextPosture,
      authority = nextAuthority,
      activeFobSite = token.activeFobSite,
      designatedLeadCallsign = token.designatedLeadCallsign.ifBlank { cur.designatedLeadCallsign },
      lastAuthoritySequenceNum = token.sequenceNum,
      lastCivilDefenseHeartbeatSec = nowEpochSec,
      wanOutageStartedEpochSec = if (nextPosture == OpsPosture.GREEN) null else cur.wanOutageStartedEpochSec,
      auditReason = auditEntry.reason,
      auditTrail = (listOf(auditEntry) + cur.auditTrail).take(20),
    )
    _state.value = nextState
    return Result.success(nextState)
  }

  private fun defaultCallsignFor(site: HubSite): String = when (site) {
    HubSite.UPPER_AINALOA_CENTRAL -> "AINALOA-CENTRAL"
    HubSite.HPP_EAST -> "HPP-EAST-02"
    HubSite.NANAWALE_LEHUA -> "NANAWALE-LEHUA"
    HubSite.ORCHIDLAND_40TH_FOB -> "PUNA-FOB-40"
    HubSite.KAU_MOBILE_RELAY -> "KAU-RELAY-05"
  }
}

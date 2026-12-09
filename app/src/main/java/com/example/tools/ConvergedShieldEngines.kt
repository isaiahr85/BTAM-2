package com.example.tools

import com.example.model.CaseDossierRecord
import com.example.model.MitigationStatus
import com.example.model.SnaSignature
import com.example.model.TaskAgentArchetype
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.example.model.ThreatSeverity
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ShieldSubTab(val label: String) {
  ACOUSTIC("Acoustic Monitor"),
  FARADAY("Faraday Auth Shield"),
  CONVERGED("Converged Matrix"),
}

enum class AcousticModulationMode(val label: String, val nominalRateKbps: Double) {
  OOK_SHORT_RANGE("OOK 5-Ch (<2m)", 63.0),
  BPSK_MID_RANGE("BPSK 3-Ch (>5m)", 30.0),
  ECHO_STEGO_MASKED("Echo/Phase Stego", 24.0),
}

enum class AcousticStealthSeverity {
  LOW,
  ELEVATED,
  CRITICAL,
}

data class AcousticTelemetryInput(
  val carrierKhz: Double = 62.0,
  val rangeMeters: Double = 4.5,
  val maskerFloorDb: Double = 48.0,
  val radialVelocityMs: Double = 1.8,
  val modulationMode: AcousticModulationMode = AcousticModulationMode.BPSK_MID_RANGE,
  val metamaterialFocused: Boolean = true,
)

data class AcousticChannelTelemetry(
  val channelIndex: Int,
  val centerFreqKhz: Double,
  val signalLevelDb: Double,
  val maskerFloorDb: Double,
  val snrMarginDb: Double,
  val active: Boolean,
)

data class AcousticEvaluationReport(
  val channels: List<AcousticChannelTelemetry>,
  val dopplerShiftHz: Double,
  val effectiveBitrateKbps: Double,
  val covertBypassIndex: Int,
  val eavesdropResistanceScore: Int,
  val recommendedRegime: String,
  val severity: AcousticStealthSeverity,
  val mitigations: List<String>,
  val briefingSummary: String,
)

object AcousticStealthDefenseEngine {
  private const val SPEED_OF_SOUND_MS = 343.0
  private val CHANNEL_CENTERS_KHZ = listOf(50.0, 62.0, 74.0, 86.0, 98.0, 110.0)

  fun evaluateAcousticTelemetry(input: AcousticTelemetryInput): AcousticEvaluationReport {
    val freqKhz = input.carrierKhz.coerceIn(40.0, 110.0)
    val rangeM = input.rangeMeters.coerceIn(1.0, 15.0)
    val maskerDb = input.maskerFloorDb.coerceIn(20.0, 85.0)
    val velocity = input.radialVelocityMs.coerceIn(-12.0, 12.0)

    // Acoustic Doppler equation: Δf = f_c * (v / 343 m/s)
    val dopplerHz = (freqKhz * 1000.0) * (velocity / SPEED_OF_SOUND_MS)

    val activeChannelLimit = when (input.modulationMode) {
      AcousticModulationMode.OOK_SHORT_RANGE -> 5
      AcousticModulationMode.BPSK_MID_RANGE -> 3
      AcousticModulationMode.ECHO_STEGO_MASKED -> 4
    }

    val metamaterialGainDb = if (input.metamaterialFocused) 14.0 else 3.0
    val spreadingLossDb = 20.0 * ln(max(rangeM, 1.0)) / ln(10.0) * 1.45

    val channels = CHANNEL_CENTERS_KHZ.mapIndexed { idx, centerKhz ->
      val active = idx < activeChannelLimit
      val freqAttenuationDb = ((centerKhz - 40.0) / 70.0) * 8.5
      val signalDb = if (active) {
        (78.0 + metamaterialGainDb - spreadingLossDb - freqAttenuationDb).coerceIn(18.0, 96.0)
      } else {
        (maskerDb - 4.0).coerceAtLeast(15.0)
      }
      val snr = signalDb - maskerDb
      AcousticChannelTelemetry(
        channelIndex = idx + 1,
        centerFreqKhz = centerKhz,
        signalLevelDb = signalDb,
        maskerFloorDb = maskerDb,
        snrMarginDb = snr,
        active = active,
      )
    }

    val regime = when {
      rangeM < 2.0 -> "Short-Range OOK Optimal (~63 kb/s, minimal PAL power)"
      rangeM <= 5.0 -> "Transition Corridor (2–5 m): Dynamic Equalizer + PLL Lock"
      else -> "Extended LoS BPSK Optimal (~30 kb/s, noise-resilient)"
    }

    val effectiveRate = when (input.modulationMode) {
      AcousticModulationMode.OOK_SHORT_RANGE ->
        if (rangeM <= 3.0) 63.0 else (63.0 - (rangeM - 3.0) * 3.8).coerceAtLeast(18.0)
      AcousticModulationMode.BPSK_MID_RANGE ->
        (30.0 - max(0.0, rangeM - 8.0) * 1.4).coerceAtLeast(14.0)
      AcousticModulationMode.ECHO_STEGO_MASKED -> 24.0
    }

    val rfBypassBase = 48.0
    val maskerStealthBoost = (maskerDb - 30.0).coerceAtLeast(0.0) * 0.45
    val stegoBoost = if (input.modulationMode == AcousticModulationMode.ECHO_STEGO_MASKED) 14.0 else 4.0
    val focusBoost = if (input.metamaterialFocused) 12.0 else 0.0
    val covertBypassIndex = (rfBypassBase + maskerStealthBoost + stegoBoost + focusBoost).roundToInt().coerceIn(0, 100)

    val avgActiveSnr = channels.filter { it.active }.map { it.snrMarginDb }.average()
    val eavesdropResistance = (
      35.0 +
        (if (input.metamaterialFocused) 28.0 else 8.0) +
        (maskerDb * 0.32) -
        (if (avgActiveSnr > 22.0) 8.0 else 0.0)
      ).roundToInt().coerceIn(10, 99)

    val severity = when {
      covertBypassIndex >= 75 -> AcousticStealthSeverity.CRITICAL
      covertBypassIndex >= 55 -> AcousticStealthSeverity.ELEVATED
      else -> AcousticStealthSeverity.LOW
    }

    val mitigations = buildList {
      add("Deploy sweeping 40–110 kHz wideband ultrasonic spectrum analyzer probes at facility boundaries.")
      if (input.metamaterialFocused) {
        add("Introduce randomized acoustic baffle / scattering surfaces to disrupt metamaterial pinna transfer function (ρ<0, K<0 focus).")
      }
      if (abs(dopplerHz) > 250.0) {
        add(String.format(Locale.US, "Flagged Doppler Δf=%.0f Hz (v=%.1f m/s): monitor PLL carrier drift across air-gap zones.", dopplerHz, velocity))
      }
      if (maskerDb >= 55.0) {
        add("Elevated broadband ultrasonic masker floor detected; apply phase-randomizing counter-masking to collapse SNR margin.")
      }
      if (input.modulationMode == AcousticModulationMode.ECHO_STEGO_MASKED) {
        add("Enable cepstral echo-hiding & phase-coding steganography inspection on internal comms feeds.")
      }
    }

    val briefing = String.format(
      Locale.US,
      "Acoustic Stealth Monitor: %.0f kHz carrier at %.1f meters. Doppler shift %.0f Hertz. Covert bypass index %d percent. %s",
      freqKhz,
      rangeM,
      dopplerHz,
      covertBypassIndex,
      regime,
    )

    return AcousticEvaluationReport(
      channels = channels,
      dopplerShiftHz = dopplerHz,
      effectiveBitrateKbps = effectiveRate,
      covertBypassIndex = covertBypassIndex,
      eavesdropResistanceScore = eavesdropResistance,
      recommendedRegime = regime,
      severity = severity,
      mitigations = mitigations,
      briefingSummary = briefing,
    )
  }

  fun toThreatDraft(
    userId: String,
    input: AcousticTelemetryInput,
    report: AcousticEvaluationReport,
  ): ThreatRecord {
    val sev = when (report.severity) {
      AcousticStealthSeverity.CRITICAL -> ThreatSeverity.CRITICAL
      AcousticStealthSeverity.ELEVATED -> ThreatSeverity.WARNING
      AcousticStealthSeverity.LOW -> ThreatSeverity.CAUTION
    }
    return ThreatRecord(
      userId = userId,
      sector = ThreatSector.TELECOM.firestoreKey,
      title = String.format(
        Locale.US,
        "Ultrasonic Stealth Channel %.0f kHz (Bypass %d%%)",
        input.carrierKhz,
        report.covertBypassIndex,
      ),
      summary = String.format(
        Locale.US,
        "%s · Range %.1fm · Masker %.0fdB · Δf=%.0fHz · Rate %.1f kb/s.",
        input.modulationMode.label,
        input.rangeMeters,
        input.maskerFloorDb,
        report.dopplerShiftHz,
        report.effectiveBitrateKbps,
      ),
      severity = sev.name,
      agentArchetype = TaskAgentArchetype.SIGINT_AG.code,
      snaSignature = SnaSignature.LOW_DEGREE_HIGH_BETWEENNESS.firestoreKey,
      indicators = listOf(
        "${input.carrierKhz.roundToInt()}kHz PAL",
        input.modulationMode.label,
        "Doppler ${report.dopplerShiftHz.roundToInt()}Hz",
        if (input.metamaterialFocused) "Metamaterial Pinna Rx" else "Open Rx",
      ),
      mitigationStatus = MitigationStatus.OPEN.name,
    )
  }
}

enum class EndpointTrustPosture(val label: String, val riskPenalty: Int) {
  MANAGED_HW_BOUND("Managed HW-Bound (GFE)", 6),
  UNMANAGED_BYOD_PIVD("Unmanaged Mobile PIV-D", 32),
  LEGACY_CONTACTLESS_RSA("Legacy 13.56MHz Contactless", 38),
}

enum class EmpShellVerdict(val label: String) {
  CLEAR("CLEAR · Continuous Zero-Trust Verified"),
  STEP_UP_CHALLENGE("STEP-UP CHALLENGE · Behavioral/Biometric Re-Auth"),
  EMP_SHELL_QUARANTINE("EMP SHELL QUARANTINE · Revoke Token & Isolate"),
}

data class FaradayTelemetryInput(
  val magneticFluxAnomaly: Int = 34,
  val infraredBehavioralDrift: Int = 42,
  val postBreachExposure: Int = 55,
  val endpointPosture: EndpointTrustPosture = EndpointTrustPosture.UNMANAGED_BYOD_PIVD,
  val sustainedMonths: Int = 3,
)

data class LongitudinalRiskPoint(
  val month: Int,
  val microInvasionPct: Int,
  val covertActionPct: Int,
)

data class FaradayEvaluationReport(
  val magneticFluxScore: Int,
  val infraredBehavioralScore: Int,
  val timeBasedRiskScore: Int,
  val empShellThreatIndex: Int,
  val verdict: EmpShellVerdict,
  val longitudinalCurve: List<LongitudinalRiskPoint>,
  val mitigations: List<String>,
  val briefingSummary: String,
)

object FaradayAuthShieldEngine {
  fun evaluateIdentityTelemetry(input: FaradayTelemetryInput): FaradayEvaluationReport {
    val months = input.sustainedMonths.coerceIn(1, 6)
    val magScore = (input.magneticFluxAnomaly.coerceIn(0, 100) * 0.72 + input.endpointPosture.riskPenalty * 0.85)
      .roundToInt()
      .coerceIn(0, 100)
    val irScore = input.infraredBehavioralDrift.coerceIn(0, 100)
    val breachScore = input.postBreachExposure.coerceIn(0, 100)

    // Model longitudinal probability curves across Months 1..6:
    // Micro Invasion spikes early on acute intrusion then plateaus (~52-66%).
    // Covert Action compounds over time via sustained synthetic persona & credential abuse (~25% -> ~92%).
    val baselineIntensity = ((magScore + irScore + breachScore) / 300.0).coerceIn(0.25, 1.0)
    val curve = (1..6).map { m ->
      val microBase = 62.0 * (1.0 - exp(-0.75 * m))
      val covertBase = 16.0 + 78.0 * (1.0 / (1.0 + exp(-0.95 * (m - 3.1))))
      val microScaled = (microBase * (0.65 + 0.35 * baselineIntensity)).roundToInt().coerceIn(5, 96)
      val covertScaled = (covertBase * (0.68 + 0.34 * baselineIntensity)).roundToInt().coerceIn(8, 99)
      LongitudinalRiskPoint(
        month = m,
        microInvasionPct = microScaled,
        covertActionPct = covertScaled,
      )
    }

    val activePoint = curve[months - 1]
    val timeRisk = max(activePoint.microInvasionPct, activePoint.covertActionPct)

    val compositeThreat = (
      magScore * 0.32 +
        irScore * 0.33 +
        timeRisk * 0.25 +
        breachScore * 0.10
      ).roundToInt().coerceIn(0, 100)

    val verdict = when {
      compositeThreat >= 68 -> EmpShellVerdict.EMP_SHELL_QUARANTINE
      compositeThreat >= 42 -> EmpShellVerdict.STEP_UP_CHALLENGE
      else -> EmpShellVerdict.CLEAR
    }

    val mitigations = buildList {
      if (input.endpointPosture != EndpointTrustPosture.MANAGED_HW_BOUND) {
        add("Enforce hardware-backed device-bound derived credentials (SP 800-157); disallow unmanaged BYOD PIV-D tokens.")
      }
      if (magScore >= 45) {
        add("Rotate legacy smart-card RSA keys to PQC/ECC FIPS 201-3 profiles and enforce 13.56 MHz reader anti-emulation checks.")
      }
      if (irScore >= 40) {
        add("Trigger continuous behavioral biometrics (keystroke cadence, stylometry drift, voice anti-spoof jitter) before privilege elevation.")
      }
      if (breachScore >= 50 || months >= 3) {
        add("Run post-offboarding credential sweep & immutable issuance audit to counter longitudinal Covert Action impersonation.")
      }
      if (verdict == EmpShellVerdict.EMP_SHELL_QUARANTINE) {
        add("Activate EMP Shell Zero-Trust lock: revoke active X.509 session certs and require in-person biometric re-vetting.")
      }
    }

    val briefing = String.format(
      Locale.US,
      "Faraday Auth Shield verdict: %s. Magnetic flux %d percent, infrared behavioral drift %d percent, month %d covert risk %d percent.",
      verdict.label,
      magScore,
      irScore,
      months,
      activePoint.covertActionPct,
    )

    return FaradayEvaluationReport(
      magneticFluxScore = magScore,
      infraredBehavioralScore = irScore,
      timeBasedRiskScore = timeRisk,
      empShellThreatIndex = compositeThreat,
      verdict = verdict,
      longitudinalCurve = curve,
      mitigations = mitigations,
      briefingSummary = briefing,
    )
  }

  fun toThreatDraft(
    userId: String,
    input: FaradayTelemetryInput,
    report: FaradayEvaluationReport,
  ): ThreatRecord {
    val sev = when (report.verdict) {
      EmpShellVerdict.EMP_SHELL_QUARANTINE -> ThreatSeverity.CRITICAL
      EmpShellVerdict.STEP_UP_CHALLENGE -> ThreatSeverity.WARNING
      EmpShellVerdict.CLEAR -> ThreatSeverity.INFO
    }
    val sector = if (report.infraredBehavioralScore > report.magneticFluxScore) {
      ThreatSector.COGNITIVE
    } else {
      ThreatSector.GOVERNANCE
    }
    val agent = if (report.infraredBehavioralScore >= 50) {
      TaskAgentArchetype.AI_GDV_AG
    } else {
      TaskAgentArchetype.AI_SRX_AG
    }
    return ThreatRecord(
      userId = userId,
      sector = sector.firestoreKey,
      title = "FAS Alert: ${input.endpointPosture.label} (Risk ${report.empShellThreatIndex}%)",
      summary = String.format(
        Locale.US,
        "MagFlux %d%% · IR Behavioral %d%% · Month %d Time-Risk %d%% · Verdict: %s.",
        report.magneticFluxScore,
        report.infraredBehavioralScore,
        input.sustainedMonths,
        report.timeBasedRiskScore,
        report.verdict.name,
      ),
      severity = sev.name,
      agentArchetype = agent.code,
      snaSignature = SnaSignature.HIGH_EIGENVECTOR.firestoreKey,
      indicators = listOf(
        "MagFlux ${report.magneticFluxScore}%",
        "IR Drift ${report.infraredBehavioralScore}%",
        input.endpointPosture.label,
        "M${input.sustainedMonths} Covert Risk ${report.timeBasedRiskScore}%",
      ),
      mitigationStatus = MitigationStatus.OPEN.name,
    )
  }

  fun toCaseDraft(
    userId: String,
    lat: Double,
    lon: Double,
    input: FaradayTelemetryInput,
    report: FaradayEvaluationReport,
  ): CaseDossierRecord {
    return CaseDossierRecord(
      userId = userId,
      caseNumber = "FAS-${(System.currentTimeMillis() % 9000 + 1000)}",
      title = "FAS Identity Shield Review (${report.empShellThreatIndex}% Risk)",
      sector = ThreatSector.GOVERNANCE.firestoreKey,
      latitude = lat,
      longitude = lon,
      notes = "Posture: ${input.endpointPosture.label}; MagFlux=${report.magneticFluxScore}%, IR=${report.infraredBehavioralScore}%, Month=${input.sustainedMonths} CovertRisk=${report.timeBasedRiskScore}%. ${report.mitigations.firstOrNull().orEmpty()}",
    )
  }
}

data class ConvergedLayerMapping(
  val layerName: String,
  val acousticScope: String,
  val identityScope: String,
  val veriscopeSector: ThreatSector,
  val linkedAgents: List<TaskAgentArchetype>,
  val nistControl: String,
)

object ConvergedArchitectureMatrix {
  val layers: List<ConvergedLayerMapping> = listOf(
    ConvergedLayerMapping(
      layerName = "1. Physical & Air-Gap Channel",
      acousticScope = "PAL >=40 kHz nonlinear beams + Metamaterial Pinna (ρ<0, K<0) lock-and-key Rx",
      identityScope = "13.56 MHz contactless smart-card emulation, ROCA / EM side-channel capture",
      veriscopeSector = ThreatSector.TELECOM,
      linkedAgents = listOf(TaskAgentArchetype.SIGINT_AG, TaskAgentArchetype.DRONE_FCE_AG),
      nistControl = "NIST CSF DE.CM-1 · Ultrasonic + NFC Boundary Sensing",
    ),
    ConvergedLayerMapping(
      layerName = "2. Protocol & Credential Binding",
      acousticScope = "50–110 kHz 6x12 kHz channels, OOK/BPSK adaptive framing, Sinc preamble + Guard interval",
      identityScope = "FIPS 201-3 PKI & SP 800-157 Derived Mobile (PIV-D) on unmanaged endpoints",
      veriscopeSector = ThreatSector.CYBER,
      linkedAgents = listOf(TaskAgentArchetype.AI_AUT_AG, TaskAgentArchetype.SIGINT_AG),
      nistControl = "NIST SP 800-78-5 · Hardware-Bound Key Attestation",
    ),
    ConvergedLayerMapping(
      layerName = "3. Cognitive & Behavioral Identity",
      acousticScope = "Broadband masker + echo-hiding/phase steganography & covert ESP simulation",
      identityScope = "AI voice/video impersonation, keystroke & stylometric drift across Months 1–6",
      veriscopeSector = ThreatSector.COGNITIVE,
      linkedAgents = listOf(TaskAgentArchetype.AI_GDV_AG, TaskAgentArchetype.AI_SRX_AG),
      nistControl = "Faraday IR Telemetry · Continuous Behavioral Drift Scoring",
    ),
    ConvergedLayerMapping(
      layerName = "4. Zero-Trust EMP & DICM Containment",
      acousticScope = "PLL Doppler watch, acoustic baffle detuning & counter-masking randomization",
      identityScope = "EMP Shell Quarantine, post-offboarding revocation & immutable issuance audit",
      veriscopeSector = ThreatSector.GOVERNANCE,
      linkedAgents = listOf(TaskAgentArchetype.HUM_OPR_AG, TaskAgentArchetype.HYBRID),
      nistControl = "Orchidland DICM Phase IV · Isolate Low-Degree Bridge & Core Nodes",
    ),
  )
}

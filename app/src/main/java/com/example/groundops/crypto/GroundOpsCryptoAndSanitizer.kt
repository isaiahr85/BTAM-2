package com.example.groundops.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.bystander.ZeroCollectionSanitizer
import com.example.groundops.proto.HazardType
import com.example.groundops.proto.HubSite
import com.example.groundops.proto.PacketEnvelope
import com.example.groundops.proto.PacketPayload
import com.example.groundops.proto.PacketPriority
import com.example.groundops.proto.RoleMode
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.roundToInt

/**
 * GroundOps Zero-Collection Bystander Sanitizer.
 * Strips all sender callsigns, signatures, MAC/IMEI patterns, EXIF metadata, snaps coordinates
 * to a 1 km grid (~0.01 deg), and quantizes timestamps to 5-minute (300s) buckets.
 */
object BystanderSanitizer {
  const val GRID_STEP_DEG = 0.01 // ~1.1 km at Hawaiʻi latitudes
  const val TIMESTAMP_QUANTUM_SEC = 300L // 5-minute quantization window
  const val LORA_MAX_NOTE_CHARS = 48

  private val macRegex = Regex("\\b(?:[0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}\\b")
  private val imeiRegex = Regex("\\b\\d{14,16}\\b")

  fun snapCoordinateTo1KmGrid(degrees: Double): Double {
    return (degrees / GRID_STEP_DEG).roundToInt() * GRID_STEP_DEG
  }

  fun quantizeEpochSeconds5Min(epochSec: Long): Long {
    return (epochSec / TIMESTAMP_QUANTUM_SEC) * TIMESTAMP_QUANTUM_SEC
  }

  fun sanitizeNoteForBystander(rawNote: String, capToLoraMtu: Boolean = true): String {
    val scrubbed = ZeroCollectionSanitizer.scrubAccidentalContactInfo(rawNote, enabled = true)
      .replace(macRegex, "[REDACTED-MAC]")
      .replace(imeiRegex, "[REDACTED-ID]")
      .filter { it.code in 32..126 }
      .trim()
    return if (capToLoraMtu) scrubbed.take(LORA_MAX_NOTE_CHARS) else scrubbed.take(120)
  }

  /**
   * Builds a strictly zero-identity, LoRa-MTU-safe HazardReport PacketEnvelope.
   * No senderCallsign, no signature, no thumbnails, 1 km coordinate snap, 5-min time quantization.
   */
  fun buildAnonymousHazardEnvelope(
    hazardType: HazardType,
    rawLat: Double,
    rawLon: Double,
    severity: Int,
    rawNote: String,
    nowEpochSec: Long = System.currentTimeMillis() / 1000L,
    rssiDbm: Int = -95,
  ): PacketEnvelope {
    val snappedLat = snapCoordinateTo1KmGrid(rawLat.coerceIn(18.8, 20.4))
    val snappedLon = snapCoordinateTo1KmGrid(rawLon.coerceIn(-156.2, -154.7))
    val quantizedSec = quantizeEpochSeconds5Min(nowEpochSec)
    val cleanNote = sanitizeNoteForBystander(rawNote, capToLoraMtu = true)

    return PacketEnvelope(
      packetUuid = PacketEnvelope.randomUuidBytes(),
      createdEpochSec = quantizedSec,
      roleMode = RoleMode.ROLE_ANONYMOUS_BYSTANDER,
      priority = if (severity >= 5) PacketPriority.PRIORITY_LIFE_SAFETY_SOS else PacketPriority.PRIORITY_HAZARD_REPORT,
      hopTtl = 4,
      senderCallsign = "",
      payload = PacketPayload.HazardReport(
        hazardType = hazardType,
        latE5 = PacketEnvelope.toFixedPointE5(snappedLat),
        lonE5 = PacketEnvelope.toFixedPointE5(snappedLon),
        severity = severity.coerceIn(1, 5),
        rssiDbm = rssiDbm,
        shortNote = cleanNote,
        optionalThumbnailBytes = ByteArray(0),
      ),
      ed25519Signature = ByteArray(0),
    )
  }
}

/**
 * Cryptographic authority token signer & verifier for asymmetric COOP stand-down commands.
 * Uses Ed25519 when available in the JCA provider (Android API 33+ / modern JVM) and falls back
 * transparently to ECDSA-SHA256 (secp256r1) on API 24-32 devices without ever weakening verification.
 */
data class SignedAuthorityToken(
  val targetPostureCode: Int,
  val authorityCode: Int,
  val sequenceNum: Long,
  val designatedLeadCallsign: String,
  val activeFobSite: HubSite,
  val reason: String,
  val algorithm: String,
  val signatureBytes: ByteArray,
)

class AuthorityVerifier(
  trustedKeyPair: KeyPair? = null,
) {
  private val keyPair: KeyPair by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    trustedKeyPair ?: generateSigningKeyPair()
  }
  val algorithmName: String
    get() = if (keyPair.public.algorithm.equals("Ed25519", ignoreCase = true) ||
      keyPair.public.algorithm.equals("EdDSA", ignoreCase = true)
    ) {
      "Ed25519"
    } else {
      "SHA256withECDSA"
    }

  val trustedPublicKey: PublicKey get() = keyPair.public

  fun canonicalPayloadBytes(
    targetPostureCode: Int,
    authorityCode: Int,
    sequenceNum: Long,
    designatedLeadCallsign: String,
    activeFobSite: HubSite,
    reason: String,
  ): ByteArray {
    val canonical = "COOP|$targetPostureCode|$authorityCode|$sequenceNum|$designatedLeadCallsign|${activeFobSite.name}|$reason"
    return canonical.toByteArray(Charsets.UTF_8)
  }

  /**
   * Signs an official Civil Defense / Sector Command delegation or stand-down token
   * using the trusted private authority key (used by authorized command drills & tokens).
   */
  fun signAuthorityToken(
    targetPostureCode: Int,
    authorityCode: Int,
    sequenceNum: Long,
    designatedLeadCallsign: String,
    activeFobSite: HubSite,
    reason: String,
  ): SignedAuthorityToken {
    val data = canonicalPayloadBytes(
      targetPostureCode,
      authorityCode,
      sequenceNum,
      designatedLeadCallsign,
      activeFobSite,
      reason,
    )
    val sig = Signature.getInstance(algorithmName).apply {
      initSign(keyPair.private)
      update(data)
    }.sign()

    return SignedAuthorityToken(
      targetPostureCode = targetPostureCode,
      authorityCode = authorityCode,
      sequenceNum = sequenceNum,
      designatedLeadCallsign = designatedLeadCallsign,
      activeFobSite = activeFobSite,
      reason = reason,
      algorithm = algorithmName,
      signatureBytes = sig,
    )
  }

  /**
   * Verifies a signed COOP stand-down or delegation token against the trusted public key.
   */
  fun verify(token: SignedAuthorityToken): Boolean = runCatching {
    if (token.signatureBytes.isEmpty()) return@runCatching false
    val data = canonicalPayloadBytes(
      token.targetPostureCode,
      token.authorityCode,
      token.sequenceNum,
      token.designatedLeadCallsign,
      token.activeFobSite,
      token.reason,
    )
    val sig = Signature.getInstance(token.algorithm.ifBlank { algorithmName })
    sig.initVerify(trustedPublicKey)
    sig.update(data)
    sig.verify(token.signatureBytes)
  }.getOrDefault(false)

  companion object {
    fun generateSigningKeyPair(): KeyPair {
      return runCatching {
        KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
      }.getOrElse {
        KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
      }
    }
  }
}

/**
 * Hardware-backed Android Keystore AES-256-GCM cipher used to encrypt GroundOps Outbox payloads
 * at rest inside Room SQLite WAL storage (with an in-memory software fallback for JVM tests).
 */
class KeystorePayloadCipher(private val context: Context?) {
  private val keyAlias = "alohaisaiah_groundops_outbox_kek"
  private val random = SecureRandom()

  @Volatile
  private var fallbackKey: SecretKey? = null

  val isHardwareKeystoreAvailable: Boolean
    get() = runCatching {
      KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
      true
    }.getOrDefault(false)

  fun encrypt(plainBytes: ByteArray): ByteArray {
    val key = getOrCreateKey()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key)
    val iv = cipher.iv
    val ct = cipher.doFinal(plainBytes)
    return ByteArray(1 + iv.size + ct.size).apply {
      this[0] = iv.size.toByte()
      System.arraycopy(iv, 0, this, 1, iv.size)
      System.arraycopy(ct, 0, this, 1 + iv.size, ct.size)
    }
  }

  fun decrypt(wrappedBytes: ByteArray): ByteArray {
    if (wrappedBytes.size < 14) return wrappedBytes
    val ivLen = wrappedBytes[0].toInt() and 0xFF
    if (ivLen !in 12..16 || wrappedBytes.size <= 1 + ivLen) return wrappedBytes
    val iv = wrappedBytes.copyOfRange(1, 1 + ivLen)
    val ct = wrappedBytes.copyOfRange(1 + ivLen, wrappedBytes.size)
    val key = getOrCreateKey()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
    return cipher.doFinal(ct)
  }

  private fun getOrCreateKey(): SecretKey {
    runCatching {
      val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
      (ks.getKey(keyAlias, null) as? SecretKey)?.let { return it }
      val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
      val spec = KeyGenParameterSpec.Builder(
        keyAlias,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
      keyGen.init(spec)
      return keyGen.generateKey()
    }
    fallbackKey?.let { return it }
    val raw = ByteArray(32)
    val seed = (context?.packageName ?: "groundops-test-vault").toByteArray(Charsets.UTF_8)
    val digest = MessageDigest.getInstance("SHA-256").digest(seed)
    System.arraycopy(digest, 0, raw, 0, 32)
    return SecretKeySpec(raw, "AES").also { fallbackKey = it }
  }

  fun fingerprintHex(): String {
    val encoded = runCatching {
      val prefs = context?.getSharedPreferences("groundops_vault_meta", Context.MODE_PRIVATE)
      val existing = prefs?.getString("vault_fp", null)
      if (existing != null) return existing
      val bytes = ByteArray(8).also { random.nextBytes(it) }
      val fp = Base64.encodeToString(bytes, Base64.NO_WRAP)
      prefs?.edit()?.putString("vault_fp", fp)?.apply()
      fp
    }.getOrDefault("JVM-TEST-VAULT")
    return encoded
  }
}

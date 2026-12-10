package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.net.InetAddress
import java.net.URI
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class SecretCategory(val label: String) {
  WEBHOOK("Webhook"),
  RELAY("Relay"),
  API_KEY("API Key"),
  PASSPHRASE("Passphrase"),
}

enum class PreWiredSecretSlot(
  val slotKey: String,
  val displayTitle: String,
  val description: String,
  val category: SecretCategory,
  val requiresHttpsUrl: Boolean,
  val placeholderHint: String,
) {
  ADVISORY_WEBHOOK_URL(
    slotKey = "ADVISORY_WEBHOOK_URL",
    displayTitle = "Advisory Dispatch Webhook URL",
    description = "Auto-populates Intel Hub's outbound advisory dispatcher endpoint.",
    category = SecretCategory.WEBHOOK,
    requiresHttpsUrl = true,
    placeholderHint = "https://hooks.example.org/veriscope-advisory",
  ),
  ADVISORY_WEBHOOK_BEARER_TOKEN(
    slotKey = "ADVISORY_WEBHOOK_BEARER_TOKEN",
    displayTitle = "Advisory Dispatch Bearer Token",
    description = "Injected in memory as Authorization: Bearer when dispatching advisories.",
    category = SecretCategory.WEBHOOK,
    requiresHttpsUrl = false,
    placeholderHint = "Paste bearer token or webhook signing secret",
  ),
  ANONYMOUS_RELAY_BASE_URL(
    slotKey = "ANONYMOUS_RELAY_BASE_URL",
    displayTitle = "Anonymous Bystander Relay URL",
    description = "Routes zero-collection anonymous reports through your HTTPS Cloud Functions relay.",
    category = SecretCategory.RELAY,
    requiresHttpsUrl = true,
    placeholderHint = "https://us-west1-your-project.cloudfunctions.net",
  ),
  WEATHER_WEBHOOK_RELAY_URL(
    slotKey = "WEATHER_WEBHOOK_RELAY_URL",
    displayTitle = "Weather Alert Webhook Relay URL",
    description = "Receives automated JSON POST dispatches when NWS Hawaii weather rules trigger.",
    category = SecretCategory.WEBHOOK,
    requiresHttpsUrl = true,
    placeholderHint = "https://hooks.example.org/hawaii-weather-ops",
  ),
  GOOGLE_MAPS_API_KEY(
    slotKey = "GOOGLE_MAPS_API_KEY",
    displayTitle = "Optional Google Maps Traffic Key",
    description = "Optional key to enhance public HDOT & GoAkamai live feeds with Google Traffic overlays.",
    category = SecretCategory.API_KEY,
    requiresHttpsUrl = false,
    placeholderHint = "Optional AIza... key (public HDOT/GoAkamai work without it)",
  ),
  EDGE_HUB_SYNC_URL(
    slotKey = "EDGE_HUB_SYNC_URL",
    displayTitle = "Tier 1 Local 12V Edge Hub URL",
    description = "Local Puna/Kaʻū 12V FastAPI edge server endpoint for bidirectional CRDT & hazard sync (/api/v1/sync).",
    category = SecretCategory.RELAY,
    requiresHttpsUrl = false,
    placeholderHint = "http://192.168.40.10:8443 or https://ainaloa-hub.local:8443",
  ),
  ADSB_EXCHANGE_API_KEY(
    slotKey = "ADSB_EXCHANGE_API_KEY",
    displayTitle = "Optional ADS-B Exchange API Key",
    description = "Optional authorized commercial ADS-B Exchange failover key (OpenSky public feed works without it).",
    category = SecretCategory.API_KEY,
    requiresHttpsUrl = false,
    placeholderHint = "Optional ADS-B Exchange key for multi-provider failover",
  ),
}

data class SecretEntry(
  val id: String = UUID.randomUUID().toString(),
  val slotKey: String? = null,
  val label: String,
  val category: SecretCategory,
  val secretValue: String,
  val notes: String = "",
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

data class SecretVaultSnapshot(
  val entries: List<SecretEntry> = emptyList(),
  val isHardwareBacked: Boolean = false,
  val lastUpdatedEpochMs: Long? = null,
)

object SecretVaultValidator {

  /**
   * Validates HTTPS endpoint URLs for pre-wired webhook and relay slots,
   * rejecting non-HTTPS schemes, credentials in authority, loopback, link-local,
   * and RFC1918 private network addresses.
   */
  fun validateHttpsEndpoint(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return "URL cannot be blank."
    val uri = runCatching { URI(trimmed) }.getOrNull()
      ?: return "Enter a valid HTTPS URL."
    if (!uri.scheme.equals("https", ignoreCase = true)) {
      return "Only secure https:// URLs are permitted."
    }
    if (!uri.userInfo.isNullOrBlank()) {
      return "Do not embed username/password credentials inside the URL."
    }
    val host = uri.host?.lowercase()?.trim()
      ?: return "URL must include a valid host name."
    if (host.isEmpty() || !host.contains(".")) {
      return "Host must be a public domain name."
    }
    if (
      host == "localhost" ||
      host.endsWith(".local") ||
      host.endsWith(".internal") ||
      host == "metadata.google.internal"
    ) {
      return "Local, loopback, and metadata hosts are not allowed."
    }
    if (isPrivateOrLoopbackIpLiteral(host)) {
      return "Private or loopback IP addresses are blocked."
    }
    return null
  }

  private fun isPrivateOrLoopbackIpLiteral(host: String): Boolean {
    val cleaned = host.removePrefix("[").removeSuffix("]")
    val ipv4Match = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(cleaned)
    if (ipv4Match != null) {
      val a = ipv4Match.groupValues[1].toIntOrNull() ?: return true
      val b = ipv4Match.groupValues[2].toIntOrNull() ?: return true
      val c = ipv4Match.groupValues[3].toIntOrNull() ?: return true
      val d = ipv4Match.groupValues[4].toIntOrNull() ?: return true
      if (a !in 0..255 || b !in 0..255 || c !in 0..255 || d !in 0..255) return true
      return a == 0 ||
        a == 10 ||
        a == 127 ||
        (a == 169 && b == 254) ||
        (a == 172 && b in 16..31) ||
        (a == 192 && b == 168) ||
        (a == 100 && b in 64..127)
    }
    if (cleaned.contains(":")) {
      val addr = runCatching { InetAddress.getByName(cleaned) }.getOrNull() ?: return true
      return addr.isAnyLocalAddress ||
        addr.isLoopbackAddress ||
        addr.isLinkLocalAddress ||
        addr.isSiteLocalAddress ||
        cleaned.startsWith("fc") ||
        cleaned.startsWith("fd")
    }
    return false
  }

  fun maskSecret(value: String, isUrl: Boolean = false): String {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return "••••••••"
    if (isUrl) {
      val parsed = runCatching { URI(trimmed) }.getOrNull()
      val host = parsed?.host
      if (!host.isNullOrBlank()) {
        val scheme = parsed.scheme?.lowercase(Locale.US)?.takeIf { it == "http" || it == "https" } ?: "https"
        return "$scheme://$host/••••"
      }
    }
    return if (trimmed.length <= 6) {
      "••••••••"
    } else {
      "••••••••${trimmed.takeLast(4)}"
    }
  }
}

/**
 * Hardware-backed Android Keystore AES-256-GCM local vault for operator secrets,
 * webhook tokens, and HTTPS relay URLs. Never syncs to Firestore or writes plaintext logs.
 */
class LocalSecretVault(context: Context) {
  private val appContext = context.applicationContext
  private val vaultFile: File get() = File(appContext.filesDir, "veriscope_secrets_vault.enc")
  private val fallbackKeyFile: File get() = File(appContext.filesDir, ".veriscope_secrets_local.key")

  private var hardwareBackedKey: Boolean = false

  private fun getOrCreateAesKey(): SecretKey {
    val ksResult = runCatching {
      val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
      if (existing != null) {
        hardwareBackedKey = true
        return@runCatching existing
      }
      val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
      val spec = KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
      keyGenerator.init(spec)
      hardwareBackedKey = true
      keyGenerator.generateKey()
    }
    if (ksResult.isSuccess) return ksResult.getOrThrow()

    // Fallback for JVM/Robolectric test environments without AndroidKeyStore
    hardwareBackedKey = false
    val rawKey = if (fallbackKeyFile.exists() && fallbackKeyFile.length() == 32L) {
      fallbackKeyFile.readBytes()
    } else {
      ByteArray(32).also { bytes ->
        SecureRandom().nextBytes(bytes)
        fallbackKeyFile.writeBytes(bytes)
      }
    }
    return SecretKeySpec(rawKey, "AES")
  }

  suspend fun loadVault(): Result<SecretVaultSnapshot> = withContext(Dispatchers.IO) {
    runCatching {
      val key = getOrCreateAesKey()
      if (!vaultFile.exists()) {
        return@runCatching SecretVaultSnapshot(
          entries = emptyList(),
          isHardwareBacked = hardwareBackedKey,
          lastUpdatedEpochMs = null,
        )
      }
      val envelope = JSONObject(vaultFile.readText(Charsets.UTF_8))
      val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
      val ct = Base64.decode(envelope.getString("ct"), Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      val plain = String(cipher.doFinal(ct), Charsets.UTF_8)
      val entries = deserializeEntries(plain)
      val latest = entries.maxOfOrNull { it.updatedAtEpochMs }
      SecretVaultSnapshot(
        entries = entries,
        isHardwareBacked = hardwareBackedKey,
        lastUpdatedEpochMs = latest,
      )
    }
  }

  suspend fun saveEntries(entries: List<SecretEntry>): Result<SecretVaultSnapshot> =
    withContext(Dispatchers.IO) {
      runCatching {
        val key = getOrCreateAesKey()
        val plaintext = serializeEntries(entries).toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        val envelope = JSONObject().apply {
          put("v", 1)
          put("alg", TRANSFORMATION)
          put("hw", hardwareBackedKey)
          put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
          put("ct", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }
        vaultFile.writeText(envelope.toString(), Charsets.UTF_8)

        SecretVaultSnapshot(
          entries = entries,
          isHardwareBacked = hardwareBackedKey,
          lastUpdatedEpochMs = entries.maxOfOrNull { it.updatedAtEpochMs } ?: System.currentTimeMillis(),
        )
      }
    }

  suspend fun wipeVault(): Result<SecretVaultSnapshot> = withContext(Dispatchers.IO) {
    runCatching {
      if (vaultFile.exists()) {
        vaultFile.delete()
      }
      getOrCreateAesKey()
      SecretVaultSnapshot(
        entries = emptyList(),
        isHardwareBacked = hardwareBackedKey,
        lastUpdatedEpochMs = null,
      )
    }
  }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "veriscope_secret_manager_aes256_gcm_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun serializeEntries(entries: List<SecretEntry>): String {
      val array = JSONArray()
      entries.forEach { entry ->
        array.put(
          JSONObject().apply {
            put("id", entry.id)
            if (entry.slotKey != null) put("slotKey", entry.slotKey)
            put("label", entry.label)
            put("category", entry.category.name)
            put("secretValue", entry.secretValue)
            put("notes", entry.notes)
            put("updatedAtEpochMs", entry.updatedAtEpochMs)
          },
        )
      }
      return JSONObject().apply {
        put("entries", array)
      }.toString()
    }

    fun deserializeEntries(rawJson: String): List<SecretEntry> {
      val root = JSONObject(rawJson)
      val arr = root.optJSONArray("entries") ?: return emptyList()
      return buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val catName = obj.optString("category", SecretCategory.API_KEY.name)
          val category = runCatching { SecretCategory.valueOf(catName) }
            .getOrDefault(SecretCategory.API_KEY)
          val slotRaw = obj.optString("slotKey", "").takeIf { it.isNotBlank() }
          add(
            SecretEntry(
              id = obj.optString("id", UUID.randomUUID().toString()),
              slotKey = slotRaw,
              label = obj.optString("label", "Untitled Secret"),
              category = category,
              secretValue = obj.optString("secretValue", ""),
              notes = obj.optString("notes", ""),
              updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
            ),
          )
        }
      }
    }
  }
}

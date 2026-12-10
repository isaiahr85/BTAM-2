package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.model.OperationalMapSnapshot
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class VaultOperationStatus(
  val isEncrypted: Boolean,
  val isHardwareBacked: Boolean,
  val message: String,
  val lastSavedEpochMs: Long? = null,
)

class EncryptedGeoVault(context: Context) {
  private val appContext = context.applicationContext
  private val vaultFile: File get() = File(appContext.filesDir, "geoos_vault.enc")
  private val fallbackKeyFile: File get() = File(appContext.filesDir, ".geoos_local_aes.key")

  private var hardwareBackedKey: Boolean = false

  private fun getOrCreateAesKey(): SecretKey {
    // Prefer AndroidKeyStore hardware-backed AES-256-GCM key on device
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

    // Fallback for JVM/Robolectric unit test environments without AndroidKeyStore provider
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

  suspend fun saveSnapshot(snapshot: OperationalMapSnapshot): Result<VaultOperationStatus> =
    withContext(Dispatchers.IO) {
      runCatching {
        val key = getOrCreateAesKey()
        val plaintext = serializeSnapshot(snapshot).toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        val envelope = JSONObject().apply {
          put("alg", TRANSFORMATION)
          put("hw", hardwareBackedKey)
          put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
          put("ct", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }
        vaultFile.writeText(envelope.toString(), Charsets.UTF_8)

        VaultOperationStatus(
          isEncrypted = true,
          isHardwareBacked = hardwareBackedKey,
          message = if (hardwareBackedKey) {
            "Snapshot encrypted with Android Keystore AES-256-GCM."
          } else {
            "Snapshot encrypted with local AES-256-GCM vault."
          },
          lastSavedEpochMs = snapshot.savedAtEpochMs,
        )
      }
    }

  suspend fun loadSnapshot(): Result<Pair<OperationalMapSnapshot, VaultOperationStatus>> =
    withContext(Dispatchers.IO) {
      runCatching {
        if (!vaultFile.exists()) {
          error("No encrypted GeoOS snapshot found yet.")
        }
        val envelope = JSONObject(vaultFile.readText(Charsets.UTF_8))
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val ct = Base64.decode(envelope.getString("ct"), Base64.NO_WRAP)
        val key = getOrCreateAesKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = String(cipher.doFinal(ct), Charsets.UTF_8)
        val snapshot = deserializeSnapshot(plain)

        val status = VaultOperationStatus(
          isEncrypted = true,
          isHardwareBacked = hardwareBackedKey,
          message = "Decrypted GeoOS snapshot (${snapshot.baseLayer}, z${String.format(Locale.US, "%.1f", snapshot.zoom)}).",
          lastSavedEpochMs = snapshot.savedAtEpochMs,
        )
        snapshot to status
      }
    }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "veriscope_geoos_aes256_gcm_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun serializeSnapshot(snapshot: OperationalMapSnapshot): String {
      return JSONObject().apply {
        put("zoom", snapshot.zoom.toDouble())
        put("rotation", snapshot.rotation.toDouble())
        put("baseLayer", snapshot.baseLayer)
        put("activeLayers", JSONArray(snapshot.activeLayers))
        put("selectedRoute", snapshot.selectedRoute)
        put("cameraPosition", snapshot.cameraPosition)
        put("trackedAssets", JSONArray(snapshot.trackedAssets))
        put("savedAtEpochMs", snapshot.savedAtEpochMs)
      }.toString()
    }

    fun deserializeSnapshot(rawJson: String): OperationalMapSnapshot {
      val obj = JSONObject(rawJson)
      val layers = mutableListOf<String>()
      val layersArr = obj.optJSONArray("activeLayers")
      if (layersArr != null) {
        for (i in 0 until layersArr.length()) {
          layers.add(layersArr.optString(i))
        }
      }
      val assets = mutableListOf<String>()
      val assetsArr = obj.optJSONArray("trackedAssets")
      if (assetsArr != null) {
        for (i in 0 until assetsArr.length()) {
          assets.add(assetsArr.optString(i))
        }
      }
      return OperationalMapSnapshot(
        zoom = obj.optDouble("zoom", 12.5).toFloat(),
        rotation = obj.optDouble("rotation", 0.0).toFloat(),
        baseLayer = obj.optString("baseLayer", "SATELLITE_IMAGERY"),
        activeLayers = layers,
        selectedRoute = obj.optString("selectedRoute", ""),
        cameraPosition = obj.optString("cameraPosition", "19.5519,-155.0131"),
        trackedAssets = assets,
        savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L),
      )
    }
  }
}

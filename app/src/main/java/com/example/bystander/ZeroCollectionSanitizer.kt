package com.example.bystander

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

data class EphemeralReceiptCredentials(
  val rawPassphraseForUserOnly: String,
  val sha256HashForServer: String,
)

data class SanitizedAttachmentDraft(
  val id: String,
  val displayLabel: String,
  val strippedJpegBytes: ByteArray,
  val sizeKb: Int,
)

object ZeroCollectionSanitizer {

  private val secureRandom = SecureRandom()
  private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
  private val phoneRegex = Regex("\\b(?:\\+?1[-.\\s]?)?(?:\\(?\\d{3}\\)?[-.\\s]?)\\d{3}[-.\\s]?\\d{4}\\b")
  private val base64Alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray()

  const val MAX_ATTACHMENTS = 3
  private const val MAX_IMAGE_DIM_PX = 1280

  /**
   * Generates a 128-bit cryptographic receipt code so the bystander can check
   * for Watch Desk follow-up questions without ever creating an account or disclosing identity.
   */
  fun generateAnonymousReceipt(): EphemeralReceiptCredentials {
    val bytes = ByteArray(16)
    secureRandom.nextBytes(bytes)
    val rawCode = bytes.joinToString("") { String.format(Locale.US, "%02X", it) }
      .chunked(4)
      .joinToString("-")

    return EphemeralReceiptCredentials(
      rawPassphraseForUserOnly = rawCode,
      sha256HashForServer = sha256Hex(rawCode),
    )
  }

  fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
      .digest(input.trim().uppercase(Locale.US).toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { String.format(Locale.US, "%02x", it) }
  }

  /**
   * Rounds submission time down to a coarse bucket (default: 60 minutes)
   * to reduce network/clock timing correlation against the reporter.
   */
  fun quantizeTimestamp(epochMs: Long, bucketMinutes: Int): Long {
    val bucketMs = bucketMinutes.coerceAtLeast(15) * 60_000L
    return (epochMs / bucketMs) * bucketMs
  }

  /**
   * Optional safety scrub to strip accidental self-identifying email addresses or
   * phone numbers if the bystander enables "Auto-Scrub Contact Info".
   */
  fun scrubAccidentalContactInfo(text: String, enabled: Boolean): String {
    if (!enabled) return text.trim()
    return text
      .replace(emailRegex, "[REDACTED-EMAIL]")
      .replace(phoneRegex, "[REDACTED-PHONE]")
      .trim()
  }

  /**
   * Pure-Kotlin JPEG metadata stripper. Removes EXIF/XMP/GPS (APP1), ICC/custom APP2-APP15,
   * and COM comment segments before any image leaves the device.
   * Non-JPEG payloads are rejected to prevent unstripped metadata leakage.
   */
  fun stripJpegMetadata(rawBytes: ByteArray): ByteArray {
    require(rawBytes.size >= 4 && rawBytes[0] == 0xFF.toByte() && rawBytes[1] == 0xD8.toByte()) {
      "Only JPEG attachments are permitted under strict EXIF-stripping policy."
    }

    val out = ByteArrayOutputStream(rawBytes.size)
    out.write(0xFF)
    out.write(0xD8) // SOI

    var pos = 2
    while (pos + 1 < rawBytes.size) {
      if (rawBytes[pos] != 0xFF.toByte()) break
      while (pos < rawBytes.size && rawBytes[pos] == 0xFF.toByte()) pos++
      if (pos >= rawBytes.size) break

      val marker = rawBytes[pos].toInt() and 0xFF
      pos++

      // Start of Scan (0xDA) or End of Image (0xD9): copy remainder verbatim
      if (marker == 0xDA || marker == 0xD9) {
        out.write(0xFF)
        out.write(marker)
        out.write(rawBytes, pos, rawBytes.size - pos)
        break
      }

      // Standalone restart markers have no length field
      if (marker in 0xD0..0xD7 || marker == 0x01) {
        out.write(0xFF)
        out.write(marker)
        continue
      }

      if (pos + 1 >= rawBytes.size) break
      val segLen = ((rawBytes[pos].toInt() and 0xFF) shl 8) or (rawBytes[pos + 1].toInt() and 0xFF)
      if (segLen < 2 || pos + segLen > rawBytes.size) break

      val isMetadataSegment = (marker in 0xE1..0xEF) || marker == 0xFE // APP1..APP15, COM
      if (!isMetadataSegment) {
        out.write(0xFF)
        out.write(marker)
        out.write(rawBytes, pos, segLen)
      }
      pos += segLen
    }
    return out.toByteArray()
  }

  /**
   * Byte-level verification matching the server relay check: confirms the JPEG contains
   * zero EXIF/APP1-APP15 or COM metadata segments before reaching the scan payload.
   */
  fun hasNoJpegMetadataSegments(bytes: ByteArray): Boolean {
    if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) return false
    var pos = 2
    while (pos + 1 < bytes.size) {
      if (bytes[pos] != 0xFF.toByte()) return false
      while (pos < bytes.size && bytes[pos] == 0xFF.toByte()) pos++
      if (pos >= bytes.size) break
      val marker = bytes[pos++].toInt() and 0xFF
      if (marker == 0xDA || marker == 0xD9) return true
      if (marker in 0xD0..0xD7 || marker == 0x01) continue
      if (pos + 1 >= bytes.size) return false
      if (marker in 0xE1..0xEF || marker == 0xFE) return false
      val segLen = ((bytes[pos].toInt() and 0xFF) shl 8) or (bytes[pos + 1].toInt() and 0xFF)
      if (segLen < 2 || pos + segLen > bytes.size) return false
      pos += segLen
    }
    return false
  }

  /**
   * API-24-compatible pure-Kotlin RFC-4648 Base64 encoder (avoids java.util.Base64 API 26+).
   */
  fun encodeBase64(data: ByteArray): String {
    if (data.isEmpty()) return ""
    val sb = StringBuilder(((data.size + 2) / 3) * 4)
    var i = 0
    while (i < data.size) {
      val b0 = data[i].toInt() and 0xFF
      val hasB1 = i + 1 < data.size
      val hasB2 = i + 2 < data.size
      val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
      val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0

      sb.append(base64Alphabet[(b0 ushr 2) and 0x3F])
      sb.append(base64Alphabet[((b0 and 0x03) shl 4) or ((b1 ushr 4) and 0x0F)])
      sb.append(if (hasB1) base64Alphabet[((b1 and 0x0F) shl 2) or ((b2 ushr 6) and 0x03)] else '=')
      sb.append(if (hasB2) base64Alphabet[b2 and 0x3F] else '=')
      i += 3
    }
    return sb.toString()
  }

  fun encodeSanitizedAttachment(jpegBytes: ByteArray): String {
    val stripped = stripJpegMetadata(jpegBytes)
    require(hasNoJpegMetadataSegments(stripped)) {
      "Sanitized JPEG failed post-strip metadata verification."
    }
    return encodeBase64(stripped)
  }

  /**
   * Reads a photo selected via Android's zero-permission Photo Picker (PickVisualMedia),
   * downscales & re-encodes as fresh JPEG in memory, strips all APP1-APP15/COM segments,
   * and verifies zero metadata remains. Never writes anything to device storage.
   */
  fun sanitizePickedImageUri(context: Context, uri: Uri, index: Int): Result<SanitizedAttachmentDraft> =
    runCatching {
      val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalArgumentException("Unable to read selected image.")
      val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
        ?: throw IllegalArgumentException("Unsupported image format.")

      val scaled = scaleBitmapIfNeeded(bitmap, MAX_IMAGE_DIM_PX)
      val jpegOut = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, 82, jpegOut)
      if (scaled !== bitmap) scaled.recycle()
      bitmap.recycle()

      val stripped = stripJpegMetadata(jpegOut.toByteArray())
      require(hasNoJpegMetadataSegments(stripped)) {
        "Unable to verify zero EXIF/GPS metadata on selected image."
      }
      SanitizedAttachmentDraft(
        id = "att-${System.nanoTime()}-$index",
        displayLabel = "Photo #${index + 1} · EXIF/GPS Stripped",
        strippedJpegBytes = stripped,
        sizeKb = (stripped.size / 1024).coerceAtLeast(1),
      )
    }

  private fun scaleBitmapIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
    val targetW = (w * scale).toInt().coerceAtLeast(1)
    val targetH = (h * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, targetW, targetH, true)
  }
}

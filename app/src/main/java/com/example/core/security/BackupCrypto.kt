package com.example.core.security

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypto {
  private const val MAGIC = 0x4344424B // "CDBK"
  private const val SALT_LEN = 16
  private const val IV_LEN = 12
  private const val TAG_BITS = 128
  private const val PBKDF2_ITERS = 100_000

  fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun encrypt(plaintext: ByteArray, password: String): ByteArray {
    val random = SecureRandom()
    val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
    val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
    val key = deriveAesKey(password, salt)

    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
    val ciphertext = cipher.doFinal(plaintext)

    val buffer = ByteBuffer.allocate(4 + SALT_LEN + IV_LEN + ciphertext.size)
    buffer.putInt(MAGIC)
    buffer.put(salt)
    buffer.put(iv)
    buffer.put(ciphertext)
    return buffer.array()
  }

  fun decrypt(blob: ByteArray, password: String): ByteArray {
    require(blob.size > 4 + SALT_LEN + IV_LEN) { "Backup payload is truncated or corrupted." }
    val buffer = ByteBuffer.wrap(blob)
    val magic = buffer.int
    require(magic == MAGIC) { "Invalid encrypted ChurchDesk backup header." }
    val salt = ByteArray(SALT_LEN).also { buffer.get(it) }
    val iv = ByteArray(IV_LEN).also { buffer.get(it) }
    val ciphertext = ByteArray(buffer.remaining()).also { buffer.get(it) }

    val key = deriveAesKey(password, salt)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
    return cipher.doFinal(ciphertext)
  }

  private fun deriveAesKey(password: String, salt: ByteArray): SecretKeySpec {
    val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERS, 256)
    return try {
      val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
      SecretKeySpec(keyBytes, "AES")
    } finally {
      spec.clearPassword()
    }
  }
}

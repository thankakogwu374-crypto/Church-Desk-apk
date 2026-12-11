package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
  private const val ITERATIONS = 100_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"

  data class HashedPassword(val hash: String, val salt: String)

  fun hashPassword(password: String): HashedPassword {
    val salt = ByteArray(SALT_BYTES).apply { SecureRandom().nextBytes(this) }
    val hashBytes = pbkdf2(password.toCharArray(), salt)
    return HashedPassword(
      hash = Base64.encodeToString(hashBytes, Base64.NO_WRAP),
      salt = Base64.encodeToString(salt, Base64.NO_WRAP),
    )
  }

  fun verifyPassword(password: String, expectedHashBase64: String, saltBase64: String): Boolean {
    return try {
      val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
      val expectedHash = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
      val actualHash = pbkdf2(password.toCharArray(), salt)
      MessageDigest.isEqual(expectedHash, actualHash)
    } catch (_: Exception) {
      false
    }
  }

  private fun pbkdf2(password: CharArray, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      val factory = SecretKeyFactory.getInstance(ALGORITHM)
      factory.generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
  }
}

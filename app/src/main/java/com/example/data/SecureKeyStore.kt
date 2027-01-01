package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the user-entered Gemini API key locally with an Android Keystore AES-256-GCM key.
 * Keys are never logged, never backed up, and never transmitted except to Gemini's API header.
 */
class SecureKeyStore(context: Context) {

  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun saveApiKey(apiKey: String) {
    val clean = apiKey.trim()
    if (clean.isEmpty()) {
      clearApiKey()
      return
    }
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
    val iv = cipher.iv
    val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
    prefs.edit()
      .putString(KEY_API_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
      .putString(KEY_API_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
      .apply()
  }

  fun getApiKey(): String {
    val encryptedB64 = prefs.getString(KEY_API_CIPHERTEXT, null) ?: return ""
    val ivB64 = prefs.getString(KEY_API_IV, null) ?: return ""
    return runCatching {
      val encrypted = Base64.decode(encryptedB64, Base64.NO_WRAP)
      val iv = Base64.decode(ivB64, Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
      String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrDefault("")
  }

  fun hasApiKey(): Boolean = getApiKey().isNotBlank()

  fun clearApiKey() {
    prefs.edit()
      .remove(KEY_API_CIPHERTEXT)
      .remove(KEY_API_IV)
      .apply()
  }

  fun saveLastTask(task: String) {
    prefs.edit().putString(KEY_LAST_TASK, task.trim().take(400)).apply()
  }

  fun getLastTask(): String = prefs.getString(KEY_LAST_TASK, "").orEmpty()

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null)
    if (existing is SecretKey) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  companion object {
    private const val PREFS_NAME = "vm_secure_prefs"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "virtual_man_gemini_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_API_CIPHERTEXT = "api_ciphertext"
    private const val KEY_API_IV = "api_iv"
    private const val KEY_LAST_TASK = "last_task"
  }
}

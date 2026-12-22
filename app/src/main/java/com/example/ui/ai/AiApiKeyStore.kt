package com.example.ui.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "AiApiKeyStore"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "glass_calc_personal_ai_api_key"
private const val PREFS_NAME = "glass_calc_ai_key_store"
private const val PREF_API_KEY_ENC = "api_key_gcm"
private const val PREF_MODEL_OVERRIDE = "model_override"
private const val PREF_MID_FAST_MODEL = "resolved_mid_fast_model"
private const val PREF_TURBO_FAST_MODEL = "resolved_turbo_fast_model"
private const val GCM_TAG_BITS = 128

data class StoredAiKeyConfig(
    val apiKey: String?,
    val modelOverride: String,
    val resolvedMidFastModel: String?,
    val resolvedTurboFastModel: String?
) {
    val hasCustomKey: Boolean get() = !apiKey.isNullOrBlank()
    val maskedKey: String get() = maskApiKey(apiKey)
}

fun maskApiKey(rawKey: String?): String {
    val key = rawKey?.trim().orEmpty()
    if (key.isEmpty()) return ""
    if (key.length <= 8) return "•".repeat(key.length)
    return "${key.take(4)}••••••${key.takeLast(4)}"
}

/**
 * Stores an optional end-user-supplied Gemini API key encrypted with an Android Keystore
 * AES-256-GCM key strictly on this device. Never synced to cloud or logged.
 */
class AiApiKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(encoded: String): String? {
        val parts = encoded.split(':', limit = 2)
        if (parts.size != 2) return null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val data = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(data), Charsets.UTF_8)
    }

    fun loadConfig(): StoredAiKeyConfig {
        val encrypted = prefs.getString(PREF_API_KEY_ENC, null)
        val apiKey = if (!encrypted.isNullOrBlank()) {
            try {
                decrypt(encrypted)?.trim()?.takeIf { it.isNotEmpty() }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to decrypt stored API key; clearing stale entry", e)
                prefs.edit().remove(PREF_API_KEY_ENC).commit()
                null
            }
        } else {
            null
        }
        return StoredAiKeyConfig(
            apiKey = apiKey,
            modelOverride = prefs.getString(PREF_MODEL_OVERRIDE, "").orEmpty().trim(),
            resolvedMidFastModel = prefs.getString(PREF_MID_FAST_MODEL, null)?.takeIf { it.isNotBlank() },
            resolvedTurboFastModel = prefs.getString(PREF_TURBO_FAST_MODEL, null)?.takeIf { it.isNotBlank() }
        )
    }

    fun saveConfig(
        rawApiKey: String,
        modelOverride: String = "",
        resolvedMidFastModel: String? = null,
        resolvedTurboFastModel: String? = null
    ) {
        val cleanedKey = rawApiKey.trim()
        require(cleanedKey.isNotEmpty()) { "API key cannot be blank." }
        val encrypted = encrypt(cleanedKey)
        prefs.edit()
            .putString(PREF_API_KEY_ENC, encrypted)
            .putString(PREF_MODEL_OVERRIDE, modelOverride.trim())
            .putString(PREF_MID_FAST_MODEL, resolvedMidFastModel?.trim().orEmpty())
            .putString(PREF_TURBO_FAST_MODEL, resolvedTurboFastModel?.trim().orEmpty())
            .commit()
    }

    fun clearConfig() {
        prefs.edit()
            .remove(PREF_API_KEY_ENC)
            .remove(PREF_MODEL_OVERRIDE)
            .remove(PREF_MID_FAST_MODEL)
            .remove(PREF_TURBO_FAST_MODEL)
            .commit()
    }
}

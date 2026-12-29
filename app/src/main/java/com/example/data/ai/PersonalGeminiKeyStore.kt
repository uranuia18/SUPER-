package com.example.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and stores an optional user-supplied Gemini API key strictly on-device
 * using Android Keystore (AES/GCM/NoPadding). Never uploads or logs the key.
 */
class PersonalGeminiKeyStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _maskedKey = MutableStateFlow(readInitialMaskedKey())
    val maskedKey: StateFlow<String?> = _maskedKey.asStateFlow()

    private val _hasKey = MutableStateFlow(_maskedKey.value != null)
    val hasKey: StateFlow<Boolean> = _hasKey.asStateFlow()

    private val _preferredModel = MutableStateFlow(prefs.getString(KEY_PREFERRED_MODEL, null))
    val preferredModel: StateFlow<String?> = _preferredModel.asStateFlow()

    fun hasSavedKey(): Boolean = _hasKey.value

    fun getKey(): String? {
        val cipherB64 = prefs.getString(KEY_CIPHER_DATA, null) ?: return null
        val ivB64 = prefs.getString(KEY_CIPHER_IV, null) ?: return null
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(cipherB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8).trim()
            plain.takeIf { it.isNotEmpty() }
        } catch (_: GeneralSecurityException) {
            clearKey()
            null
        } catch (_: IllegalArgumentException) {
            clearKey()
            null
        }
    }

    fun getPreferredModel(): String? = _preferredModel.value

    fun saveKey(rawKey: String, preferredModel: String? = null) {
        val clean = rawKey.trim()
        if (clean.isEmpty()) {
            clearKey()
            return
        }
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        val modelClean = preferredModel?.trim()?.takeIf { it.isNotEmpty() }

        prefs.edit()
            .putString(KEY_CIPHER_DATA, dataB64)
            .putString(KEY_CIPHER_IV, ivB64)
            .apply {
                if (modelClean != null) {
                    putString(KEY_PREFERRED_MODEL, modelClean)
                }
            }
            .apply()

        _maskedKey.value = maskKey(clean)
        _hasKey.value = true
        if (modelClean != null) {
            _preferredModel.value = modelClean
        }
    }

    fun updatePreferredModel(model: String) {
        val clean = model.trim()
        if (clean.isEmpty()) return
        prefs.edit().putString(KEY_PREFERRED_MODEL, clean).apply()
        _preferredModel.value = clean
    }

    fun clearKey() {
        prefs.edit()
            .remove(KEY_CIPHER_DATA)
            .remove(KEY_CIPHER_IV)
            .remove(KEY_PREFERRED_MODEL)
            .apply()
        _maskedKey.value = null
        _hasKey.value = false
        _preferredModel.value = null
    }

    private fun readInitialMaskedKey(): String? {
        return getKey()?.let { maskKey(it) }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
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

    companion object {
        private const val PREFS_NAME = "personal_gemini_prefs"
        private const val KEY_ALIAS = "super_personal_gemini_key_v1"
        private const val KEY_CIPHER_DATA = "enc_data"
        private const val KEY_CIPHER_IV = "enc_iv"
        private const val KEY_PREFERRED_MODEL = "preferred_model"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128

        fun maskKey(raw: String): String {
            val clean = raw.trim()
            if (clean.length <= 8) return "••••"
            return "${clean.take(4)}••••${clean.takeLast(4)}"
        }
    }
}

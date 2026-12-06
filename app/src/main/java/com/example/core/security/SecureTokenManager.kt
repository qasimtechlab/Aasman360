package com.example.core.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface TokenCipher {
    fun encrypt(plainText: String): Pair<ByteArray, ByteArray>
    fun decrypt(iv: ByteArray, cipherText: ByteArray): String
}

class AndroidKeystoreTokenCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : TokenCipher {

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun encrypt(plainText: String): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val cipherText = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        return cipher.iv to cipherText
    }

    override fun decrypt(iv: ByteArray, cipherText: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
        val plainBytes = cipher.doFinal(cipherText)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "aasman360_ai_token_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}

class SecureTokenManager(
    context: Context,
    private val cipher: TokenCipher = AndroidKeystoreTokenCipher()
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _hasTokenFlow = MutableStateFlow(hasTokenInternal())
    val hasTokenFlow: StateFlow<Boolean> = _hasTokenFlow.asStateFlow()

    private val _selectedModelFlow = MutableStateFlow(getPreferredModel())
    val selectedModelFlow: StateFlow<String?> = _selectedModelFlow.asStateFlow()

    fun saveToken(rawToken: String): Boolean {
        val trimmed = rawToken.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            val (iv, cipherText) = cipher.encrypt(trimmed)
            prefs.edit()
                .putString(KEY_TOKEN_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_TOKEN_DATA, Base64.encodeToString(cipherText, Base64.NO_WRAP))
                .apply()
            _hasTokenFlow.value = true
            true
        }.getOrDefault(false)
    }

    fun getToken(): String? {
        val ivEncoded = prefs.getString(KEY_TOKEN_IV, null) ?: return null
        val dataEncoded = prefs.getString(KEY_TOKEN_DATA, null) ?: return null
        return runCatching {
            val iv = Base64.decode(ivEncoded, Base64.NO_WRAP)
            val data = Base64.decode(dataEncoded, Base64.NO_WRAP)
            cipher.decrypt(iv, data).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun deleteToken() {
        prefs.edit()
            .remove(KEY_TOKEN_IV)
            .remove(KEY_TOKEN_DATA)
            .remove(KEY_PREFERRED_MODEL)
            .apply()
        _hasTokenFlow.value = false
        _selectedModelFlow.value = null
    }

    fun hasToken(): Boolean = hasTokenInternal()

    fun savePreferredModel(modelName: String) {
        prefs.edit().putString(KEY_PREFERRED_MODEL, modelName).apply()
        _selectedModelFlow.value = modelName
    }

    fun getPreferredModel(): String? = prefs.getString(KEY_PREFERRED_MODEL, null)

    private fun hasTokenInternal(): Boolean {
        return !prefs.getString(KEY_TOKEN_DATA, null).isNullOrBlank() &&
            !prefs.getString(KEY_TOKEN_IV, null).isNullOrBlank()
    }

    companion object {
        private const val PREFS_NAME = "aasman360_secure_vault"
        private const val KEY_TOKEN_IV = "enc_token_iv"
        private const val KEY_TOKEN_DATA = "enc_token_payload"
        private const val KEY_PREFERRED_MODEL = "preferred_ai_model"
    }
}

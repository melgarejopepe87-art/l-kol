package com.example.auth

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.sessionDataStore by preferencesDataStore(name = "nande_mercadito_session")

class SessionManager(private val context: Context) {

    companion object {
        const val STORE_USERNAME = "Daisy"
        const val OWNER_DISPLAY_NAME = "Daisy Mabel"
        const val ACCOUNT_TYPE_LABEL = "Cuenta principal"
        const val OWNER_ROLE_LABEL = "Dueña"
        private const val STORE_PASSWORD = "daisy050491"

        private val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_LEGACY_CUSTOM_PASSWORD = stringPreferencesKey("custom_password")
        private val KEY_LEGACY_APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        private val KEY_CUSTOM_PASSWORD_HASH = stringPreferencesKey("custom_password_hash")
        private val KEY_APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")

        private val secureRandom = SecureRandom()

        fun verifyCredentials(username: String, password: String): Boolean {
            return username.trim().equals(STORE_USERNAME, ignoreCase = true) &&
                password == STORE_PASSWORD
        }

        private fun hashWithRandomSalt(secret: String): String {
            val salt = ByteArray(16)
            secureRandom.nextBytes(salt)
            val saltHex = salt.joinToString("") { "%02x".format(it) }
            val digest = sha256Hex("$saltHex:$secret")
            return "$saltHex:$digest"
        }

        private fun verifySaltedHash(secret: String, stored: String): Boolean {
            val parts = stored.split(':')
            if (parts.size != 2) return false
            val saltHex = parts[0]
            val expectedHash = parts[1]
            val actualHash = sha256Hex("$saltHex:$secret")
            return MessageDigest.isEqual(
                actualHash.toByteArray(Charsets.UTF_8),
                expectedHash.toByteArray(Charsets.UTF_8)
            )
        }

        private fun sha256Hex(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    val isLoggedInFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_IS_LOGGED_IN] ?: false
    }

    val usernameFlow: Flow<String> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_USERNAME] ?: STORE_USERNAME
    }

    val appLockEnabledFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        !prefs[KEY_APP_LOCK_PIN_HASH].isNullOrBlank() || !prefs[KEY_LEGACY_APP_LOCK_PIN].isNullOrBlank()
    }

    val appLockPinFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        if (!prefs[KEY_APP_LOCK_PIN_HASH].isNullOrBlank() || !prefs[KEY_LEGACY_APP_LOCK_PIN].isNullOrBlank()) {
            "PROTECTED"
        } else {
            null
        }
    }

    private fun verifyStoredPassword(password: String, customHash: String?, legacyPlain: String?): Boolean {
        return when {
            !customHash.isNullOrBlank() -> verifySaltedHash(password, customHash)
            !legacyPlain.isNullOrBlank() -> password == legacyPlain
            else -> password == STORE_PASSWORD
        }
    }

    suspend fun login(username: String, password: String): Boolean {
        val prefs = context.sessionDataStore.data.first()
        val customHash = prefs[KEY_CUSTOM_PASSWORD_HASH]
        val legacyPlain = prefs[KEY_LEGACY_CUSTOM_PASSWORD]
        val valid = username.trim().equals(STORE_USERNAME, ignoreCase = true) &&
            verifyStoredPassword(password, customHash, legacyPlain)
        if (!valid) return false

        context.sessionDataStore.edit { editor ->
            editor[KEY_IS_LOGGED_IN] = true
            editor[KEY_USERNAME] = STORE_USERNAME
            // Transparently upgrade any legacy plaintext password/PIN to salted hash
            if (!legacyPlain.isNullOrBlank() && customHash.isNullOrBlank()) {
                editor[KEY_CUSTOM_PASSWORD_HASH] = hashWithRandomSalt(legacyPlain)
            }
            editor.remove(KEY_LEGACY_CUSTOM_PASSWORD)
            val legacyPin = editor[KEY_LEGACY_APP_LOCK_PIN]
            if (!legacyPin.isNullOrBlank() && editor[KEY_APP_LOCK_PIN_HASH].isNullOrBlank()) {
                editor[KEY_APP_LOCK_PIN_HASH] = hashWithRandomSalt(legacyPin)
            }
            editor.remove(KEY_LEGACY_APP_LOCK_PIN)
        }
        return true
    }

    suspend fun markGoogleSignedIn(displayName: String? = null) {
        val safeName = displayName?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() } ?: STORE_USERNAME
        context.sessionDataStore.edit { editor ->
            editor[KEY_IS_LOGGED_IN] = true
            editor[KEY_USERNAME] = safeName
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val trimmedNew = newPassword.trim()
        if (trimmedNew.length < 4) {
            return Result.failure(IllegalArgumentException("La nueva contraseña debe tener al menos 4 caracteres."))
        }
        val prefs = context.sessionDataStore.data.first()
        if (!verifyStoredPassword(currentPassword, prefs[KEY_CUSTOM_PASSWORD_HASH], prefs[KEY_LEGACY_CUSTOM_PASSWORD])) {
            return Result.failure(IllegalArgumentException("La contraseña actual no coincide."))
        }
        context.sessionDataStore.edit { editor ->
            editor[KEY_CUSTOM_PASSWORD_HASH] = hashWithRandomSalt(trimmedNew)
            editor.remove(KEY_LEGACY_CUSTOM_PASSWORD)
        }
        return Result.success(Unit)
    }

    suspend fun setAppLockPin(pin: String?) {
        val cleaned = pin?.trim()?.filter { it.isDigit() }
        context.sessionDataStore.edit { editor ->
            editor.remove(KEY_LEGACY_APP_LOCK_PIN)
            if (cleaned.isNullOrBlank() || cleaned.length < 4) {
                editor.remove(KEY_APP_LOCK_PIN_HASH)
            } else {
                editor[KEY_APP_LOCK_PIN_HASH] = hashWithRandomSalt(cleaned.take(6))
            }
        }
    }

    suspend fun verifyAppLockPin(pin: String): Boolean {
        val cleaned = pin.trim().filter { it.isDigit() }
        if (cleaned.isEmpty()) return false
        val prefs = context.sessionDataStore.data.first()
        val storedHash = prefs[KEY_APP_LOCK_PIN_HASH]
        if (!storedHash.isNullOrBlank()) {
            return verifySaltedHash(cleaned, storedHash)
        }
        val legacyPlain = prefs[KEY_LEGACY_APP_LOCK_PIN]
        if (!legacyPlain.isNullOrBlank() && cleaned == legacyPlain) {
            context.sessionDataStore.edit { editor ->
                editor[KEY_APP_LOCK_PIN_HASH] = hashWithRandomSalt(legacyPlain)
                editor.remove(KEY_LEGACY_APP_LOCK_PIN)
            }
            return true
        }
        return false
    }

    suspend fun logout() {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = false
        }
    }
}

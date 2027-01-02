package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.magallSetDataStore by preferencesDataStore(name = "magallset_prefs")

data class SavedAccountInfo(
    val uid: String,
    val displayName: String?,
    val email: String,
    val photoUrl: String?,
)

data class StartupPreferences(
    val themePreference: ThemePreference,
    val presentationStyle: PresentationStyle,
    val hasSeenWelcome: Boolean,
    val lastAccount: SavedAccountInfo?,
    val pinOwnerUid: String?,
    val pinEnabled: Boolean,
    val pinFailedAttempts: Int,
    val pinLockoutUntilMs: Long,
) {
    fun isPinEnabledFor(uid: String): Boolean = pinEnabled && pinOwnerUid == uid
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Wrong(val remainingAttempts: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Int) : PinVerifyResult
}

private const val PIN_LENGTH = 4
private const val PIN_MAX_ATTEMPTS = 5
private const val PIN_LOCKOUT_MS = 30_000L
private const val PBKDF2_ITERATIONS = 120_000
private const val PBKDF2_KEY_BITS = 256
private const val SALT_BYTES = 16

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_preference")
    private val styleKey = stringPreferencesKey("presentation_style")
    private val welcomeSeenKey = booleanPreferencesKey("has_seen_welcome")
    private val pinOwnerUidKey = stringPreferencesKey("pin_owner_uid")
    private val pinHashKey = stringPreferencesKey("pin_hash")
    private val pinSaltKey = stringPreferencesKey("pin_salt")
    private val pinFailedAttemptsKey = intPreferencesKey("pin_failed_attempts")
    private val pinLockoutUntilKey = longPreferencesKey("pin_lockout_until_ms")
    private val lastUidKey = stringPreferencesKey("last_account_uid")
    private val lastNameKey = stringPreferencesKey("last_account_name")
    private val lastEmailKey = stringPreferencesKey("last_account_email")
    private val lastPhotoKey = stringPreferencesKey("last_account_photo_url")

    val startupPreferences: Flow<StartupPreferences> = context.magallSetDataStore.data.map { prefs ->
        val hash = prefs[pinHashKey]
        val salt = prefs[pinSaltKey]
        val owner = prefs[pinOwnerUidKey]
        val lastUid = prefs[lastUidKey]
        val lastEmail = prefs[lastEmailKey]
        val savedAccount = if (!lastUid.isNullOrBlank() && !lastEmail.isNullOrBlank()) {
            SavedAccountInfo(
                uid = lastUid,
                displayName = prefs[lastNameKey]?.takeIf { it.isNotBlank() },
                email = lastEmail,
                photoUrl = prefs[lastPhotoKey]?.takeIf { it.isNotBlank() },
            )
        } else null
        StartupPreferences(
            themePreference = ThemePreference.fromRaw(prefs[themeKey]),
            presentationStyle = PresentationStyle.fromRaw(prefs[styleKey]),
            hasSeenWelcome = prefs[welcomeSeenKey] ?: false,
            lastAccount = savedAccount,
            pinOwnerUid = owner,
            pinEnabled = !hash.isNullOrBlank() && !salt.isNullOrBlank() && !owner.isNullOrBlank(),
            pinFailedAttempts = prefs[pinFailedAttemptsKey] ?: 0,
            pinLockoutUntilMs = prefs[pinLockoutUntilKey] ?: 0L,
        )
    }

    val themePreference: Flow<ThemePreference> = context.magallSetDataStore.data.map { prefs ->
        ThemePreference.fromRaw(prefs[themeKey])
    }

    val presentationStyle: Flow<PresentationStyle> = context.magallSetDataStore.data.map { prefs ->
        PresentationStyle.fromRaw(prefs[styleKey])
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.magallSetDataStore.edit { prefs ->
            prefs[themeKey] = theme.name
        }
    }

    suspend fun setPresentationStyle(style: PresentationStyle) {
        context.magallSetDataStore.edit { prefs ->
            prefs[styleKey] = style.name
        }
    }

    suspend fun setHasSeenWelcome(seen: Boolean) {
        context.magallSetDataStore.edit { prefs ->
            prefs[welcomeSeenKey] = seen
        }
    }

    suspend fun saveLastAccount(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?,
    ) {
        if (uid.isBlank() || email.isNullOrBlank()) return
        context.magallSetDataStore.edit { prefs ->
            prefs[lastUidKey] = uid
            prefs[lastEmailKey] = email
            if (!displayName.isNullOrBlank()) {
                prefs[lastNameKey] = displayName
            } else {
                prefs.remove(lastNameKey)
            }
            if (!photoUrl.isNullOrBlank()) {
                prefs[lastPhotoKey] = photoUrl
            } else {
                prefs.remove(lastPhotoKey)
            }
        }
    }

    suspend fun savePin(ownerUid: String, pin: String) {
        require(ownerUid.isNotBlank()) { "Usuario inválido para configurar PIN." }
        require(pin.length == PIN_LENGTH && pin.all(Char::isDigit)) { "El PIN debe tener $PIN_LENGTH dígitos." }
        val (saltB64, hashB64) = hashPinWithNewSalt(pin)
        context.magallSetDataStore.edit { prefs ->
            prefs[pinOwnerUidKey] = ownerUid
            prefs[pinSaltKey] = saltB64
            prefs[pinHashKey] = hashB64
            prefs[pinFailedAttemptsKey] = 0
            prefs[pinLockoutUntilKey] = 0L
        }
    }

    suspend fun verifyPin(ownerUid: String, pin: String): PinVerifyResult {
        val prefs = context.magallSetDataStore.data.first()
        val storedOwner = prefs[pinOwnerUidKey]
        val saltB64 = prefs[pinSaltKey]
        val hashB64 = prefs[pinHashKey]
        if (storedOwner != ownerUid || saltB64.isNullOrBlank() || hashB64.isNullOrBlank()) {
            return PinVerifyResult.Wrong(PIN_MAX_ATTEMPTS)
        }

        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[pinLockoutUntilKey] ?: 0L
        if (now < lockoutUntil) {
            val remainingSec = ((lockoutUntil - now + 999L) / 1000L).toInt().coerceAtLeast(1)
            return PinVerifyResult.LockedOut(remainingSec)
        }

        val matches = verifyPinHash(pin, saltB64, hashB64)
        return if (matches) {
            context.magallSetDataStore.edit { mutable ->
                mutable[pinFailedAttemptsKey] = 0
                mutable[pinLockoutUntilKey] = 0L
            }
            PinVerifyResult.Success
        } else {
            val newAttempts = (prefs[pinFailedAttemptsKey] ?: 0) + 1
            if (newAttempts >= PIN_MAX_ATTEMPTS) {
                val until = now + PIN_LOCKOUT_MS
                context.magallSetDataStore.edit { mutable ->
                    mutable[pinFailedAttemptsKey] = 0
                    mutable[pinLockoutUntilKey] = until
                }
                PinVerifyResult.LockedOut((PIN_LOCKOUT_MS / 1000L).toInt())
            } else {
                context.magallSetDataStore.edit { mutable ->
                    mutable[pinFailedAttemptsKey] = newAttempts
                    mutable[pinLockoutUntilKey] = 0L
                }
                PinVerifyResult.Wrong((PIN_MAX_ATTEMPTS - newAttempts).coerceAtLeast(1))
            }
        }
    }

    suspend fun clearPin() {
        context.magallSetDataStore.edit { prefs ->
            prefs.remove(pinOwnerUidKey)
            prefs.remove(pinSaltKey)
            prefs.remove(pinHashKey)
            prefs.remove(pinFailedAttemptsKey)
            prefs.remove(pinLockoutUntilKey)
        }
    }

    private suspend fun hashPinWithNewSalt(pin: String): Pair<String, String> = withContext(Dispatchers.Default) {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(pin, salt)
        Base64.encodeToString(salt, Base64.NO_WRAP) to Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private suspend fun verifyPinHash(pin: String, saltB64: String, expectedHashB64: String): Boolean =
        withContext(Dispatchers.Default) {
            try {
                val salt = Base64.decode(saltB64, Base64.NO_WRAP)
                val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
                val actualHash = pbkdf2(pin, salt)
                MessageDigest.isEqual(actualHash, expectedHash)
            } catch (_: Exception) {
                false
            }
        }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

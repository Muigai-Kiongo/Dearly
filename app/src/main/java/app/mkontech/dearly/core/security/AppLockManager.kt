package app.mkontech.dearly.core.security

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

private val Context.securityStore: DataStore<Preferences> by preferencesDataStore(name = "security")

data class AppLockSettings(
    val isLockEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false
)

/**
 * App lock: a 4–6 digit PIN, optionally unlocked with the phone's own
 * authentication (fingerprint, face, or device PIN/pattern).
 *
 * The PIN is never stored, only a salted SHA-256 hash of it.
 * The app locks on launch and again after [RELOCK_AFTER_MS] in the background.
 */
@Singleton
class AppLockManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private companion object {
        val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        const val RELOCK_AFTER_MS = 30_000L
        const val MAX_ATTEMPTS = 5
        const val COOLDOWN_MS = 30_000L
    }

    val settings: Flow<AppLockSettings> = context.securityStore.data.map {
        AppLockSettings(
            isLockEnabled = (it[LOCK_ENABLED] ?: false) && it[PIN_HASH] != null,
            isBiometricEnabled = it[BIOMETRIC_ENABLED] ?: false
        )
    }

    // Read once, synchronously, so the very first frame is already the lock
    // screen and app content never flashes before it.
    private val _isLocked = MutableStateFlow(runBlocking { settings.first().isLockEnabled })
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var backgroundedAt: Long? = null
    private var failedAttempts = 0
    private var lockedOutUntil = 0L

    fun onAppBackgrounded() {
        backgroundedAt = SystemClock.elapsedRealtime()
    }

    suspend fun onAppForegrounded() {
        val since = backgroundedAt ?: return
        backgroundedAt = null
        if (SystemClock.elapsedRealtime() - since >= RELOCK_AFTER_MS && settings.first().isLockEnabled) {
            _isLocked.value = true
        }
    }

    /** Millis left before another PIN try is allowed, or 0. */
    fun lockoutRemainingMs(): Long = (lockedOutUntil - SystemClock.elapsedRealtime()).coerceAtLeast(0)

    sealed interface PinResult {
        data object Success : PinResult
        data class Wrong(val attemptsLeft: Int) : PinResult
        data class LockedOut(val seconds: Long) : PinResult
    }

    suspend fun tryUnlockWithPin(pin: String): PinResult {
        lockoutRemainingMs().takeIf { it > 0 }?.let { return PinResult.LockedOut(it / 1000 + 1) }
        if (verifyPin(pin)) {
            failedAttempts = 0
            _isLocked.value = false
            return PinResult.Success
        }
        failedAttempts++
        if (failedAttempts >= MAX_ATTEMPTS) {
            failedAttempts = 0
            lockedOutUntil = SystemClock.elapsedRealtime() + COOLDOWN_MS
            return PinResult.LockedOut(COOLDOWN_MS / 1000)
        }
        return PinResult.Wrong(MAX_ATTEMPTS - failedAttempts)
    }

    fun unlockWithDeviceAuth() {
        failedAttempts = 0
        _isLocked.value = false
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.securityStore.data.first()
        val salt = prefs[PIN_SALT] ?: return false
        return hash(pin, salt) == prefs[PIN_HASH]
    }

    /** Turns the lock on (or changes the PIN). */
    suspend fun setPin(pin: String) {
        require(pin.length in 4..6 && pin.all { it.isDigit() })
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        context.securityStore.edit {
            it[PIN_SALT] = salt
            it[PIN_HASH] = hash(pin, salt)
            it[LOCK_ENABLED] = true
        }
    }

    suspend fun disableLock() {
        context.securityStore.edit {
            it.remove(PIN_HASH)
            it.remove(PIN_SALT)
            it[LOCK_ENABLED] = false
            it[BIOMETRIC_ENABLED] = false
        }
        _isLocked.value = false
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.securityStore.edit { it[BIOMETRIC_ENABLED] = enabled }
    }

    private fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()).toHex()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}

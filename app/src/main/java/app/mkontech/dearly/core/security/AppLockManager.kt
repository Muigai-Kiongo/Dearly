package app.mkontech.dearly.core.security

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    val isBiometricEnabled: Boolean = false,
    /** Fingerprint unlock was switched off because the phone's biometrics or screen lock changed. */
    val biometricInvalidated: Boolean = false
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
        val PIN_LENGTH = intPreferencesKey("pin_length")
        // Fingerprint unlock: a random token encrypted with the keystore key.
        val BIO_CIPHERTEXT = stringPreferencesKey("bio_ct")
        val BIO_IV = stringPreferencesKey("bio_iv")
        val BIO_TOKEN_HASH = stringPreferencesKey("bio_token_hash")
        val BIO_INVALIDATED = booleanPreferencesKey("bio_invalidated")
        const val RELOCK_AFTER_MS = 30_000L
        const val MAX_ATTEMPTS = 5
        const val COOLDOWN_MS = 30_000L
    }

    val settings: Flow<AppLockSettings> = context.securityStore.data.map {
        AppLockSettings(
            isLockEnabled = (it[LOCK_ENABLED] ?: false) && it[PIN_HASH] != null,
            isBiometricEnabled = (it[BIOMETRIC_ENABLED] ?: false) && it[BIO_CIPHERTEXT] != null,
            biometricInvalidated = it[BIO_INVALIDATED] ?: false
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
        // Catch fingerprint / screen-lock changes made while Dearly was closed.
        checkFingerprintIntegrity()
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

    // ---- Fingerprint unlock ----

    /** IV of the saved fingerprint token, or null if fingerprint unlock isn't set up. */
    suspend fun fingerprintIv(): ByteArray? = context.securityStore.data.first()[BIO_IV]?.fromHex()

    /**
     * Saves fingerprint unlock after a successful fingerprint scan on the
     * set-up prompt: encrypts a random token with the freshly-authorised key.
     */
    suspend fun saveFingerprint(cipher: javax.crypto.Cipher): Boolean = runCatching {
        val token = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val ct = cipher.doFinal(token)
        context.securityStore.edit {
            it[BIO_CIPHERTEXT] = ct.toHex()
            it[BIO_IV] = cipher.iv.toHex()
            it[BIO_TOKEN_HASH] = MessageDigest.getInstance("SHA-256").digest(token).toHex()
            it[BIOMETRIC_ENABLED] = true
            it[BIO_INVALIDATED] = false
        }
        true
    }.getOrElse { false }

    /**
     * Counter-checks a fingerprint unlock: the cipher the prompt authorised
     * must decrypt the saved token to the same value. Only then does the app open.
     */
    suspend fun unlockWithFingerprint(cipher: javax.crypto.Cipher): Boolean {
        val prefs = context.securityStore.data.first()
        val ct = prefs[BIO_CIPHERTEXT]?.fromHex() ?: return false
        val ok = runCatching {
            MessageDigest.getInstance("SHA-256").digest(cipher.doFinal(ct)).toHex() == prefs[BIO_TOKEN_HASH]
        }.getOrElse { false }
        if (ok) {
            failedAttempts = 0
            _isLocked.value = false
        }
        return ok
    }

    /**
     * Checks fingerprint unlock still matches the phone. If fingerprints were
     * added/removed or the screen lock changed, the keystore key is gone:
     * fingerprint unlock is switched off and the PIN is required.
     * Returns true when it had to switch it off.
     */
    suspend fun checkFingerprintIntegrity(): Boolean {
        val prefs = context.securityStore.data.first()
        if (prefs[BIOMETRIC_ENABLED] != true) return false
        val iv = prefs[BIO_IV]?.fromHex()
        val invalid = iv == null ||
            FingerprintLock.availability(context) != FingerprintLock.Availability.READY ||
            FingerprintLock.unlockCipher(iv) is FingerprintLock.CipherResult.Invalidated
        if (invalid) markFingerprintInvalidated()
        return invalid
    }

    suspend fun markFingerprintInvalidated() {
        FingerprintLock.deleteKey()
        context.securityStore.edit {
            clearFingerprint(it)
            it[BIO_INVALIDATED] = true
        }
        // A security change always means "prove it with the PIN".
        if (settings.first().isLockEnabled) _isLocked.value = true
    }

    /** The user saw the "fingerprints changed" notice (re-enabled or chose not to). */
    suspend fun dismissFingerprintNotice() {
        context.securityStore.edit { it[BIO_INVALIDATED] = false }
    }

    private fun clearFingerprint(p: androidx.datastore.preferences.core.MutablePreferences) {
        p[BIOMETRIC_ENABLED] = false
        p.remove(BIO_CIPHERTEXT)
        p.remove(BIO_IV)
        p.remove(BIO_TOKEN_HASH)
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.securityStore.data.first()
        val salt = prefs[PIN_SALT] ?: return false
        val ok = hash(pin, salt) == prefs[PIN_HASH]
        // PINs set before the length was stored learn it on first correct entry.
        if (ok && prefs[PIN_LENGTH] == null) context.securityStore.edit { it[PIN_LENGTH] = pin.length }
        return ok
    }

    /** Number of digits in the PIN, so entry can finish on the last digit. Null if not known yet. */
    suspend fun pinLength(): Int? = context.securityStore.data.first()[PIN_LENGTH]

    /** Turns the lock on (or changes the PIN). */
    suspend fun setPin(pin: String) {
        require(pin.length in 4..6 && pin.all { it.isDigit() })
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        context.securityStore.edit {
            it[PIN_SALT] = salt
            it[PIN_HASH] = hash(pin, salt)
            it[PIN_LENGTH] = pin.length
            it[LOCK_ENABLED] = true
        }
    }

    suspend fun disableLock() {
        context.securityStore.edit {
            it.remove(PIN_HASH)
            it.remove(PIN_SALT)
            it.remove(PIN_LENGTH)
            it[LOCK_ENABLED] = false
            clearFingerprint(it)
            it[BIO_INVALIDATED] = false
        }
        FingerprintLock.deleteKey()
        _isLocked.value = false
    }

    /** Turning it on goes through [saveFingerprint]; this only turns it off. */
    suspend fun disableFingerprint() {
        FingerprintLock.deleteKey()
        context.securityStore.edit { clearFingerprint(it) }
    }

    private fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()).toHex()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    private fun String.fromHex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}

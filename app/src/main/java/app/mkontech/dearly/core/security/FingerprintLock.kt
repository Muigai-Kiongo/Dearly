package app.mkontech.dearly.core.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Fingerprint unlock backed by an Android Keystore key.
 *
 * - Only BIOMETRIC_STRONG (Class 3) sensors are accepted, and the phone's own
 *   screen-lock PIN is not offered as a fallback. Face unlock on most phones is
 *   Class 2 ("weak"), so it can't open the key.
 * - The key needs a fresh biometric for every use and is created with
 *   setInvalidatedByBiometricEnrollment(true): adding or removing a
 *   fingerprint, or removing the screen lock, destroys it. Dearly sees that as
 *   [CipherResult.Invalidated] and falls back to its own PIN.
 */
object FingerprintLock {
    private const val KEY_ALIAS = "dearly_fingerprint_unlock_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    enum class Availability { READY, NO_HARDWARE, NONE_ENROLLED, UNAVAILABLE }

    fun availability(context: Context): Availability = when (BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG)) {
        BiometricManager.BIOMETRIC_SUCCESS -> Availability.READY
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Availability.NONE_ENROLLED
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE, BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
        BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> Availability.NO_HARDWARE
        else -> Availability.UNAVAILABLE
    }

    fun isAvailable(context: Context) = availability(context) == Availability.READY

    sealed interface CipherResult {
        data class Ready(val cipher: Cipher) : CipherResult
        /** The phone's biometrics or screen lock changed since fingerprint unlock was set up. */
        data object Invalidated : CipherResult
        data class Error(val message: String) : CipherResult
    }

    private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun existingKey(): SecretKey? = keyStore().getKey(KEY_ALIAS, null) as? SecretKey

    /** Replaces any old key with a fresh one tied to today's enrolled fingerprints. */
    private fun createKey(): SecretKey {
        deleteKey()
        val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    // Every use needs a fresh Class 3 biometric; no device-credential fallback.
                    setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                }
            }
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(spec)
            generateKey()
        }
    }

    fun deleteKey() {
        runCatching { keyStore().deleteEntry(KEY_ALIAS) }
    }

    /** Cipher for setting fingerprint unlock up: makes a new key. */
    fun enrolCipher(): CipherResult = try {
        CipherResult.Ready(Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, createKey()) })
    } catch (e: Exception) {
        CipherResult.Error(e.message ?: "Couldn't set up fingerprint unlock")
    }

    /** Cipher for unlocking with the saved key, or Invalidated if the key is gone or broken. */
    fun unlockCipher(iv: ByteArray): CipherResult {
        val key = try { existingKey() } catch (e: Exception) { null } ?: return CipherResult.Invalidated
        return try {
            CipherResult.Ready(Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv)) })
        } catch (e: KeyPermanentlyInvalidatedException) {
            CipherResult.Invalidated
        } catch (e: java.security.UnrecoverableKeyException) {
            CipherResult.Invalidated
        } catch (e: Exception) {
            CipherResult.Error(e.message ?: "Fingerprint unlock isn't working")
        }
    }

    /** Shows the system fingerprint sheet, bound to [cipher]. "Use PIN" closes it. */
    fun prompt(
        activity: FragmentActivity,
        cipher: Cipher,
        title: String,
        subtitle: String,
        onSuccess: (Cipher) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val c = result.cryptoObject?.cipher
                    if (c != null) onSuccess(c) else onError("Fingerprint check failed. Use your PIN.")
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) onError(errString.toString())
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .setNegativeButtonText("Use PIN")
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }
}

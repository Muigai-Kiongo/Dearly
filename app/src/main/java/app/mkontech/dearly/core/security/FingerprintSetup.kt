package app.mkontech.dearly.core.security

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import app.mkontech.dearly.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Sets fingerprint unlock up: makes a new keystore key and asks for a
 * fingerprint to authorise it. Only a successful scan saves anything.
 * [onResult] gets null on success, or a message to show.
 */
fun enrolFingerprint(
    activity: FragmentActivity,
    lockManager: AppLockManager,
    scope: CoroutineScope,
    onResult: (String?) -> Unit
) {
    when (FingerprintLock.availability(activity)) {
        FingerprintLock.Availability.NO_HARDWARE -> return onResult("This phone has no fingerprint sensor Dearly can use.")
        FingerprintLock.Availability.NONE_ENROLLED -> return onResult("Add a fingerprint in your phone's settings first.")
        FingerprintLock.Availability.UNAVAILABLE -> return onResult("Fingerprint isn't available right now.")
        FingerprintLock.Availability.READY -> Unit
    }
    when (val r = FingerprintLock.enrolCipher()) {
        is FingerprintLock.CipherResult.Ready -> FingerprintLock.prompt(
            activity, r.cipher,
            title = "Set up fingerprint unlock",
            subtitle = "Touch the sensor to confirm it's you",
            onSuccess = { c -> scope.launch { onResult(if (lockManager.saveFingerprint(c)) null else "Couldn't save fingerprint unlock. Try again.") } },
            onError = { onResult(it) }
        )
        is FingerprintLock.CipherResult.Error -> onResult(r.message)
        FingerprintLock.CipherResult.Invalidated -> onResult("Couldn't set up fingerprint unlock. Try again.")
    }
}

/**
 * After a security change forced a PIN unlock, offers to turn fingerprint
 * unlock back on with the phone's current fingerprints.
 */
@Composable
fun FingerprintChangedDialog(lockManager: AppLockManager) {
    val activity = LocalContext.current as? FragmentActivity ?: return
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    val canEnrol = remember { FingerprintLock.isAvailable(activity) }
    AlertDialog(
        onDismissRequest = {},
        containerColor = SurfaceDark,
        icon = { Icon(Icons.Default.Fingerprint, contentDescription = null, tint = VibrantAmber) },
        title = { Text("Phone security changed", color = PureWhite) },
        text = {
            Text(
                (error ?: if (canEnrol)
                    "Fingerprints or the screen lock on this phone changed, so fingerprint unlock was turned off and your PIN was needed. Turn it back on with your current fingerprint?"
                else
                    "Fingerprints or the screen lock on this phone changed, so fingerprint unlock was turned off. Add a fingerprint in your phone's settings, then turn it on again in Settings."),
                color = TechGray
            )
        },
        confirmButton = {
            if (canEnrol) {
                Button(
                    onClick = { enrolFingerprint(activity, lockManager, scope) { msg -> error = msg } },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBlack)
                ) { Text("Turn on") }
            } else {
                TextButton(onClick = { scope.launch { lockManager.dismissFingerprintNotice() } }) { Text("OK", color = ElectricCyan) }
            }
        },
        dismissButton = {
            if (canEnrol) TextButton(onClick = { scope.launch { lockManager.dismissFingerprintNotice() } }) { Text("Not now", color = TechGray) }
        }
    )
}

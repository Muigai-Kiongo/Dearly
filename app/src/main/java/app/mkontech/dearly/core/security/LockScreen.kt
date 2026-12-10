package app.mkontech.dearly.core.security

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import app.mkontech.dearly.R
import app.mkontech.dearly.ui.theme.*

/** Full-screen lock shown over the app until the PIN or device auth succeeds. */
@Composable
fun LockScreen(lockManager: AppLockManager) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val settings by lockManager.settings.collectAsState(initial = AppLockSettings())
    val canUseDevice = settings.isBiometricEnabled && activity != null && remember(settings) { FingerprintLock.isAvailable(context) }

    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }
    // Known PIN length: unlock as soon as the last digit goes in, no Continue tap.
    val pinLength by produceState<Int?>(null) { value = lockManager.pinLength() }
    var checking by remember { mutableStateOf(false) }

    fun askDevice() {
        if (!canUseDevice) return
        scope.launch {
            val iv = lockManager.fingerprintIv() ?: return@launch
            when (val r = FingerprintLock.unlockCipher(iv)) {
                is FingerprintLock.CipherResult.Ready -> FingerprintLock.prompt(
                    activity!!, r.cipher,
                    title = "Unlock Dearly",
                    subtitle = "Use your fingerprint",
                    onSuccess = { c ->
                        scope.launch {
                            if (!lockManager.unlockWithFingerprint(c)) message = "Fingerprint didn't match. Use your PIN."
                        }
                    },
                    onError = { message = it }
                )
                // Fingerprints or screen lock changed: PIN only from here.
                FingerprintLock.CipherResult.Invalidated -> lockManager.markFingerprintInvalidated()
                is FingerprintLock.CipherResult.Error -> message = r.message
            }
        }
    }

    // Back on the lock screen leaves the app instead of reaching content behind it.
    androidx.activity.compose.BackHandler { activity?.moveTaskToBack(true) }

    // Offer fingerprint/face straight away, like a banking app.
    LaunchedEffect(canUseDevice) {
        if (canUseDevice && !lockManager.checkFingerprintIntegrity()) askDevice()
    }

    fun submit(entered: String) = scope.launch {
        checking = true
        val r = lockManager.tryUnlockWithPin(entered)
        checking = false
        when (r) {
            AppLockManager.PinResult.Success -> Unit
            is AppLockManager.PinResult.Wrong -> {
                message = "Wrong PIN · ${r.attemptsLeft} ${if (r.attemptsLeft == 1) "try" else "tries"} left"
                pin = ""
                for (x in listOf(16f, -16f, 10f, -10f, 0f)) shake.animateTo(x, spring(stiffness = 4000f))
            }
            is AppLockManager.PinResult.LockedOut -> {
                pin = ""
                message = "Too many tries. Wait ${r.seconds}s"
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBlack) {
        PinEntryLayout(
            title = "Enter your PIN",
            pin = pin,
            maxLength = 6,
            message = message ?: if (settings.biometricInvalidated)
                "Your phone's fingerprints or screen lock changed. Enter your PIN to continue." else null,
            shakeOffset = shake.value,
            onDigit = { d ->
                if (pin.length < 6 && !checking) {
                    pin += d
                    message = null
                    val known = pinLength
                    // A PIN set before its length was saved uses Continue once; the
                    // length is stored on that unlock. Every try counts toward the limit.
                    if (known != null && pin.length == known) submit(pin)
                }
            },
            onBackspace = { pin = pin.dropLast(1) },
            onConfirm = if (pin.length >= 4) ({ submit(pin) }) else null,
            showConfirm = pinLength == null,
            dotCount = pinLength,
            extraKey = if (canUseDevice) Icons.Default.Fingerprint to { askDevice() } else null
        )
    }
}

/**
 * Logo, PIN dots and a 3x4 number pad. Reused by the lock screen and by the
 * Settings "set PIN" flow so both look the same.
 */
@Composable
fun PinEntryLayout(
    title: String,
    pin: String,
    maxLength: Int,
    message: String?,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: (() -> Unit)?,
    showConfirm: Boolean = true,
    /** Exact number of dots to show when the PIN length is known. */
    dotCount: Int? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    shakeOffset: Float = 0f,
    extraKey: Pair<ImageVector, () -> Unit>? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Image(painterResource(R.drawable.ic_logo_dearly), contentDescription = null, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TechGray, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.offset(x = shakeOffset.dp)
        ) {
            // Show at least 4 dots; grow as the user types up to maxLength.
            repeat(dotCount ?: maxOf(4, pin.length).coerceAtMost(maxLength)) { i ->
                val filled = i < pin.length
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) ElectricCyan else ObsidianBlack)
                        .border(1.5.dp, if (filled) ElectricCyan else TechGray, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            message ?: " ",
            color = MkonDanger,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))

        val rows = listOf("123", "456", "789")
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                row.forEach { d -> PadKey(label = d.toString()) { onDigit(d) } }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            if (extraKey != null) {
                PadIconKey(extraKey.first, "Use fingerprint or screen lock", onClick = extraKey.second)
            } else {
                Spacer(Modifier.size(72.dp))
            }
            PadKey(label = "0") { onDigit('0') }
            PadIconKey(Icons.AutoMirrored.Filled.Backspace, "Delete", onClick = onBackspace)
        }
        if (showConfirm) {
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { onConfirm?.invoke() },
            enabled = onConfirm != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBlack)
        ) { Text("Continue", fontWeight = FontWeight.Bold) }
        } else {
            // Unlocks on the last digit; keep the layout height steady.
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun PadKey(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(SurfaceDark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = PureWhite, fontSize = 26.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PadIconKey(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = ElectricCyan, modifier = Modifier.size(28.dp))
    }
}

/** Two-step "choose PIN → confirm PIN" screen used from Settings. */
@Composable
fun SetPinFlow(
    onPinChosen: (String) -> Unit,
    onCancel: () -> Unit
) {
    var first by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    androidx.activity.compose.BackHandler(onBack = onCancel)
    Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBlack) {
        PinEntryLayout(
            title = if (first == null) "Choose a PIN" else "Confirm your PIN",
            subtitle = if (first == null) "4 to 6 digits. You'll use it to open Dearly." else "Enter the same PIN again",
            pin = pin,
            maxLength = 6,
            message = message,
            onDigit = {
                if (pin.length < 6) {
                    pin += it
                    message = null
                    // Confirm step: check as soon as it's as long as the first entry.
                    val chosen = first
                    if (chosen != null && pin.length == chosen.length) {
                        if (chosen == pin) onPinChosen(pin) else {
                            first = null
                            pin = ""
                            message = "PINs didn't match. Start again."
                        }
                    }
                }
            },
            onBackspace = { pin = pin.dropLast(1) },
            showConfirm = first == null,
            dotCount = first?.length,
            onConfirm = if (pin.length >= 4) ({
                val chosen = first
                if (chosen == null) {
                    first = pin
                    pin = ""
                } else if (chosen == pin) {
                    onPinChosen(pin)
                } else {
                    first = null
                    pin = ""
                    message = "PINs didn't match. Start again."
                }
            }) else null
        )
    }
}

/** Asks for the current PIN before a sensitive change (turning the lock off, changing PIN). */
@Composable
fun VerifyPinFlow(
    lockManager: AppLockManager,
    title: String,
    onVerified: () -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val pinLength by produceState<Int?>(null) { value = lockManager.pinLength() }

    fun check(entered: String) = scope.launch {
        if (lockManager.verifyPin(entered)) onVerified() else {
            message = "Wrong PIN"
            pin = ""
        }
    }

    androidx.activity.compose.BackHandler(onBack = onCancel)
    Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBlack) {
        PinEntryLayout(
            title = title,
            subtitle = "Enter your current PIN",
            pin = pin,
            maxLength = 6,
            message = message,
            showConfirm = pinLength == null,
            dotCount = pinLength,
            onDigit = {
                if (pin.length < 6) {
                    pin += it
                    message = null
                    if (pinLength != null && pin.length == pinLength) check(pin)
                }
            },
            onBackspace = { pin = pin.dropLast(1) },
            onConfirm = if (pin.length >= 4) ({
                scope.launch {
                    if (lockManager.verifyPin(pin)) onVerified() else {
                        message = "Wrong PIN"
                        pin = ""
                    }
                }
            }) else null
        )
    }
}

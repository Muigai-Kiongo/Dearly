package app.mkontech.dearly

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.security.AppLockManager
import app.mkontech.dearly.core.security.LockScreen
import app.mkontech.dearly.core.ui.AmountVisibility
import app.mkontech.dearly.core.ui.LocalAmountVisibility
import app.mkontech.dearly.ui.theme.DearlyTheme
import javax.inject.Inject

/** FragmentActivity (not plain ComponentActivity) because BiometricPrompt needs it. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var lockManager: AppLockManager

    @Inject
    lateinit var notifier: app.mkontech.dearly.core.notification.AppNotifier

    /** Screen requested by a widget tap ("calendar", "add_task"), consumed once. */
    private val pendingDestination = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Fast splash: hold just long enough for the logo to draw itself
        // (~0.4 s, only on a cold start), then zoom-and-fade out in 200 ms.
        val splash = installSplashScreen()
        val splashStart = android.os.SystemClock.uptimeMillis()
        if (savedInstanceState == null) {
            splash.setKeepOnScreenCondition { android.os.SystemClock.uptimeMillis() - splashStart < SPLASH_HOLD_MS }
        }
        splash.setOnExitAnimationListener { provider ->
            // On Android 12+ the icon view can be missing (e.g. warm starts); the fade still runs.
            runCatching { provider.iconView }.getOrNull()?.animate()
                ?.scaleX(1.25f)?.scaleY(1.25f)?.setDuration(200)
                ?.setInterpolator(android.view.animation.AccelerateInterpolator())?.start()
            provider.view.animate().alpha(0f).setDuration(200)
                .withEndAction { provider.remove() }.start()
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingDestination.value = intent.getStringExtra(EXTRA_OPEN)
            markTappedNotificationRead(intent)
        }

        setContent {
            DearlyTheme {
                val isLocked by lockManager.isLocked.collectAsState()
                val amountVisibility = remember { AmountVisibility(initiallyHidden = true) }
                val destination by pendingDestination.collectAsState()

                // Re-hide amounts whenever the app locks again.
                LaunchedEffect(isLocked) { if (isLocked) amountVisibility.hide() }

                CompositionLocalProvider(LocalAmountVisibility provides amountVisibility) {
                    Box {
                        DearlyApp(
                            pendingDestination = destination.takeUnless { isLocked },
                            onDestinationHandled = { pendingDestination.value = null }
                        )
                        AnimatedVisibility(visible = isLocked, enter = fadeIn(), exit = fadeOut()) {
                            LockScreen(lockManager)
                        }
                        // In-app pop-ups for reminders; they wait while the app is locked.
                        app.mkontech.dearly.core.notification.ui.ReminderBannerHost(
                            notifier = notifier,
                            enabled = !isLocked,
                            onOpen = { pendingDestination.value = app.mkontech.dearly.core.notification.AppNotifier.destinationFor(it) }
                        )
                    }
                    if (!isLocked) RequestNotificationPermission()
                    val lockSettings by lockManager.settings.collectAsState(initial = app.mkontech.dearly.core.security.AppLockSettings())
                    if (!isLocked && lockSettings.isLockEnabled && lockSettings.biometricInvalidated) {
                        app.mkontech.dearly.core.security.FingerprintChangedDialog(lockManager)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN)?.let { pendingDestination.value = it }
        markTappedNotificationRead(intent)
    }

    /** A tray notification that was tapped counts as read in the inbox. */
    private fun markTappedNotificationRead(intent: Intent?) {
        val id = intent?.getIntExtra(app.mkontech.dearly.core.notification.AppNotifier.EXTRA_NOTIFICATION_ID, -1) ?: -1
        if (id != -1) lifecycleScope.launch { notifier.markRead(id) }
    }

    override fun onStart() {
        super.onStart()
        app.mkontech.dearly.core.notification.AppVisibility.isForeground = true
        app.mkontech.dearly.core.notification.DeadlineCheckWorker.runNow(this)
        lifecycleScope.launch { lockManager.onAppForegrounded() }
    }

    override fun onStop() {
        super.onStop()
        app.mkontech.dearly.core.notification.AppVisibility.isForeground = false
        // Ignore stops caused by rotation etc.; only real backgrounding counts.
        if (!isChangingConfigurations) lockManager.onAppBackgrounded()
    }

    companion object {
        private const val SPLASH_HOLD_MS = 380L
        const val EXTRA_OPEN = "dearly.open"
        const val OPEN_CALENDAR = "calendar"
        const val OPEN_ADD_TASK = "add_task"
        const val OPEN_NOTIFICATIONS = "notifications"
    }
}

/** Android 13+ hides reminders and the running-timer notification until this is granted. */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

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

    /** Screen requested by a widget tap ("calendar", "add_task"), consumed once. */
    private val pendingDestination = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pendingDestination.value = intent.getStringExtra(EXTRA_OPEN)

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
                    }
                    if (!isLocked) RequestNotificationPermission()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN)?.let { pendingDestination.value = it }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { lockManager.onAppForegrounded() }
    }

    override fun onStop() {
        super.onStop()
        // Ignore stops caused by rotation etc.; only real backgrounding counts.
        if (!isChangingConfigurations) lockManager.onAppBackgrounded()
    }

    companion object {
        const val EXTRA_OPEN = "dearly.open"
        const val OPEN_CALENDAR = "calendar"
        const val OPEN_ADD_TASK = "add_task"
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

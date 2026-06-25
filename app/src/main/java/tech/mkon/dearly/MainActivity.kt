// Path: app/src/main/java/com/mkon/dearly/MainActivity.kt
package tech.mkon.dearly

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import tech.mkon.dearly.core.ui.SplashScreen
import tech.mkon.dearly.ui.theme.DearlyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            DearlyTheme {
                var showSplashScreen by remember { mutableStateOf(true) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Crossfade(
                        targetState = showSplashScreen,
                        animationSpec = tween(durationMillis = 800),
                        label = "splash_crossfade"
                    ) { isShowingSplash ->
                        if (isShowingSplash) {
                            SplashScreen(onAnimationFinished = {
                                showSplashScreen = false
                            })
                        } else {
                            DearlyApp()
                        }
                    }
                }
            }
        }
    }
}
// Path: app/src/main/java/com/mkon/dearly/MainActivity.kt
package com.mkon.dearly

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.mkon.dearly.core.navigation.DearlyNavGraph
import com.mkon.dearly.ui.theme.DearlyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DearlyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Replace TaskListScreenRoot() with the entire Nav Graph
                    DearlyNavGraph()
                }
            }
        }
    }
}
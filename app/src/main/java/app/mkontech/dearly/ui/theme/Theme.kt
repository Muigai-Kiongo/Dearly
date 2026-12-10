package app.mkontech.dearly.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBlack,
    secondary = TechGray,
    onSecondary = PureWhite,
    tertiary = VibrantAmber,
    background = ObsidianBlack,
    surface = ObsidianBlack,
    onBackground = PureWhite,
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = TechGray,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceVariantDark,
    error = MkonDanger,
    outline = Color(0xFF3A3A3A)
)

/**
 * Dearly ships one brand look (dark, cyan accent) on every device.
 * Material You dynamic colour is off by default because most screens use the
 * brand constants directly, and mixing the two gave light/odd palettes on
 * Android 12+ phones while older phones looked different.
 */
@Composable
fun DearlyTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current)
    } else {
        DarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

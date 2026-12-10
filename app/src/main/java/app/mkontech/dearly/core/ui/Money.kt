package app.mkontech.dearly.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.mkontech.dearly.ui.theme.ElectricCyan
import app.mkontech.dearly.ui.theme.TechGray
import java.text.NumberFormat
import java.util.Locale

/**
 * Whether money amounts are on screen. Amounts start hidden every time the
 * app opens (and again whenever the app lock engages); the eye button in a
 * screen's top bar shows them for the rest of the session.
 */
@Stable
class AmountVisibility(initiallyHidden: Boolean = true) {
    var isHidden by mutableStateOf(initiallyHidden)
        private set

    fun toggle() { isHidden = !isHidden }
    fun hide() { isHidden = true }
}

val LocalAmountVisibility = compositionLocalOf { AmountVisibility() }

const val CURRENCY_PREFIX = "KSh"
private const val MASK = "••••"

/** Plain formatting, e.g. "KSh 12,500.00". Use [money] in UI so masking applies. */
fun formatMoney(amount: Double, decimals: Int = 2): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
    return "$CURRENCY_PREFIX ${nf.format(amount)}"
}

/** Formats an amount for display, or "KSh ••••" while amounts are hidden. */
@Composable
fun money(amount: Double?, decimals: Int = 2): String {
    val hidden = LocalAmountVisibility.current.isHidden
    return if (hidden) "$CURRENCY_PREFIX $MASK" else formatMoney(amount ?: 0.0, decimals)
}

/** Eye button for top bars: shows/hides all amounts across the app. */
@Composable
fun AmountVisibilityToggle() {
    val visibility = LocalAmountVisibility.current
    IconButton(onClick = { visibility.toggle() }) {
        Icon(
            imageVector = if (visibility.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
            contentDescription = if (visibility.isHidden) "Show amounts" else "Hide amounts",
            tint = if (visibility.isHidden) TechGray else ElectricCyan
        )
    }
}

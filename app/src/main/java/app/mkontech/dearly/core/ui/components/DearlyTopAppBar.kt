package app.mkontech.dearly.core.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.mkontech.dearly.core.ui.AmountVisibilityToggle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.mkontech.dearly.ui.theme.ElectricCyan
import app.mkontech.dearly.ui.theme.ObsidianBlack
import app.mkontech.dearly.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DearlyTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    /** Adds the eye button that shows/hides money amounts app-wide. */
    showAmountsToggle: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title.toSentenceCase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (showBackButton) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ElectricCyan
                    )
                }
            }
        },
        actions = {
            if (showAmountsToggle) AmountVisibilityToggle()
            actions()
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = ObsidianBlack,
            titleContentColor = PureWhite,
            navigationIconContentColor = ElectricCyan,
            actionIconContentColor = PureWhite
        )
    )
}

/** "EDIT TASK" -> "Edit task"; already mixed-case titles are left alone. */
private fun String.toSentenceCase(): String =
    if (this == uppercase()) lowercase().replaceFirstChar { it.titlecase() } else this

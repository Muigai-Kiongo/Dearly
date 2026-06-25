package tech.mkon.dearly.features.settings.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.ui.theme.*

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                viewModel.onGoogleSignInSuccess(account.email)
            } catch (e: ApiException) {
                e.printStackTrace()
            }
        }
    }

    Scaffold(
        topBar = {
            DearlyTopAppBar(title = "INTEGRATIONS", showBackButton = false)
        },
        containerColor = ObsidianBlack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Section: Connected Accounts
            SettingsSectionHeader("CONNECTED ACCOUNTS")
            AccountCard(
                email = state.connectedGoogleEmail,
                onConnect = { launcher.launch(viewModel.getSignInIntent()) },
                onDisconnect = { viewModel.disconnectGoogle() }
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Section: Automations
            SettingsSectionHeader("AUTOMATIONS")
            AutomationToggle(
                title = "Calendar Sync",
                subtitle = "Pull 7-day agenda automatically",
                enabled = state.connectedGoogleEmail != null,
                checked = state.isCalendarSyncEnabled,
                onCheckedChange = { viewModel.toggleCalendarSync(it) }
            )
            AutomationToggle(
                title = "Drive Auto-Backup",
                subtitle = "Upload PDF invoices to Drive",
                enabled = state.connectedGoogleEmail != null,
                checked = state.isDriveBackupEnabled,
                onCheckedChange = { viewModel.toggleDriveBackup(it) }
            )
        }
    }
}

@Composable
fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = ElectricCyan,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun AccountCard(
    email: String?,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (email == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                TextButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Connect Google Workspace",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Google Workspace", color = PureWhite, fontWeight = FontWeight.SemiBold)
                    Text(email, color = TechGray, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onDisconnect) {
                    Text("Disconnect", color = MkonDanger)
                }
            }
        }
    }
}

@Composable
fun AutomationToggle(
    title: String,
    subtitle: String,
    enabled: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        color = if (enabled) SurfaceDark else SurfaceDark.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (enabled) PureWhite else TechGray,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = TechGray,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ElectricCyan,
                    checkedTrackColor = ElectricCyan.copy(alpha = 0.5f),
                    uncheckedThumbColor = TechGray,
                    uncheckedTrackColor = SurfaceDark.copy(alpha = 0.2f)
                )
            )
        }
    }
}

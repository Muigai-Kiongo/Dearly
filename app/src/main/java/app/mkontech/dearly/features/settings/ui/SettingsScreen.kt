package app.mkontech.dearly.features.settings.ui

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.draw.clip

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.clickable

import androidx.compose.foundation.background

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import app.mkontech.dearly.core.security.SetPinFlow
import app.mkontech.dearly.core.security.VerifyPinFlow
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.ui.theme.*

private enum class PinDialog { SET, CHANGE_VERIFY, DISABLE_VERIFY }

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {},
    onOpenInvoiceDesign: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val state = ui.settings
    val snackbarHostState = remember { SnackbarHostState() }
    var notice by remember { mutableStateOf<String?>(null) }
    val fingerprintActivity = androidx.compose.ui.platform.LocalContext.current as? androidx.fragment.app.FragmentActivity
    val fingerprintScope = rememberCoroutineScope()
    var pinDialog by remember { mutableStateOf<PinDialog?>(null) }

    LaunchedEffect(notice) {
        notice?.let {
            snackbarHostState.showSnackbar(it, withDismissAction = true)
            notice = null
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        // Parse even when not RESULT_OK: Google returns the failure reason in data.
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            viewModel.onGoogleSignInSuccess(account.email)
        } catch (e: ApiException) {
            notice = when (e.statusCode) {
                12501 -> null // user cancelled
                7 -> "No internet connection. Try again when you're online."
                10 -> "Google sign-in isn't configured for this build (developer error 10)."
                else -> "Google sign-in failed (code ${e.statusCode}). Please try again."
            }
        }
    }

    Scaffold(
        topBar = { DearlyTopAppBar(title = "Settings", showBackButton = true, onBackClick = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = ObsidianBlack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            app.mkontech.dearly.core.ui.components.HeroHeader(
                title = "Your setup",
                subtitle = state.connectedGoogleEmail ?: "Not connected to Google",
                stats = listOf(
                    app.mkontech.dearly.core.ui.components.HeroStat(
                        "App lock", if (ui.lock.isLockEnabled) "On" else "Off", Icons.Default.Lock,
                        if (ui.lock.isLockEnabled) MkonSuccess else TechGray
                    ),
                    app.mkontech.dearly.core.ui.components.HeroStat(
                        "Calendar", if (state.isCalendarSyncEnabled) "Syncing" else "Off", Icons.Default.CalendarMonth,
                        if (state.lastCalendarSyncError != null) MkonDanger else if (state.isCalendarSyncEnabled) ElectricCyan else TechGray
                    ),
                    app.mkontech.dearly.core.ui.components.HeroStat(
                        "Backup", if (state.isDriveBackupEnabled) "On" else "Off", Icons.Default.CloudUpload,
                        if (state.isDriveBackupEnabled) MkonSuccess else TechGray
                    )
                )
            )
            Spacer(Modifier.height(24.dp))

            // ---------- Security ----------
            SettingsSectionHeader("SECURITY")
            SettingsCard {
                ToggleRow(
                    icon = Icons.Default.Lock,
                    title = "App lock",
                    subtitle = if (ui.lock.isLockEnabled) "PIN required to open Dearly" else "Protect Dearly with a PIN",
                    checked = ui.lock.isLockEnabled,
                    onCheckedChange = { on -> pinDialog = if (on) PinDialog.SET else PinDialog.DISABLE_VERIFY }
                )
                if (ui.lock.isLockEnabled) {
                    RowDivider()
                    ToggleRow(
                        icon = Icons.Default.Fingerprint,
                        title = "Unlock with fingerprint",
                        subtitle = when {
                            !ui.canUseDeviceAuth -> "Add a fingerprint in your phone's settings first"
                            ui.lock.isBiometricEnabled -> "Fingerprint only, not face. Turns off if your phone's fingerprints change"
                            else -> "Fingerprint only, not face. Your PIN still works"
                        },
                        checked = ui.lock.isBiometricEnabled && ui.canUseDeviceAuth,
                        enabled = ui.canUseDeviceAuth,
                        onCheckedChange = { on ->
                            if (!on) viewModel.disableFingerprint()
                            else (fingerprintActivity)?.let { act ->
                                app.mkontech.dearly.core.security.enrolFingerprint(act, viewModel.appLockManager, fingerprintScope) { msg ->
                                    notice = msg ?: "Fingerprint unlock is on"
                                }
                            }
                        }
                    )
                    RowDivider()
                    ActionRow(icon = Icons.Default.Password, title = "Change PIN") { pinDialog = PinDialog.CHANGE_VERIFY }
                }
            }
            Text(
                "Money amounts are hidden by default. Tap the eye icon at the top of Home, Clients or Invoices to show them.",
                style = MaterialTheme.typography.bodySmall,
                color = TechGray,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
            )

            Spacer(Modifier.height(28.dp))

            // ---------- Google ----------
            SettingsSectionHeader("GOOGLE ACCOUNT")
            AccountCard(
                email = state.connectedGoogleEmail,
                onConnect = { launcher.launch(viewModel.getSignInIntent()) },
                onDisconnect = { viewModel.disconnectGoogle() }
            )

            if (ui.needsCalendarReconnect) {
                Spacer(Modifier.height(8.dp))
                WarningCard(
                    text = "To add your tasks and events to Google Calendar, Dearly needs permission to edit your calendar.",
                    action = "Reconnect"
                ) { viewModel.reconnect { launcher.launch(it) } }
            }

            Spacer(Modifier.height(28.dp))
            SettingsSectionHeader("GOOGLE CALENDAR")
            val connected = state.connectedGoogleEmail != null
            SettingsCard {
                ToggleRow(
                    icon = Icons.Default.Sync,
                    title = "Two-way calendar sync",
                    subtitle = "Google events appear in Dearly; events you add here go to Google",
                    checked = state.isCalendarSyncEnabled,
                    enabled = connected,
                    onCheckedChange = { viewModel.toggleCalendarSync(it) }
                )
                RowDivider()
                ToggleRow(
                    icon = Icons.Default.TaskAlt,
                    title = "Add tasks to Google Calendar",
                    subtitle = "Tasks with a date show as all-day items, ticked off when done",
                    checked = state.isTaskCalendarSyncEnabled,
                    enabled = connected && state.isCalendarSyncEnabled,
                    onCheckedChange = { viewModel.toggleTaskCalendarSync(it) }
                )
                if (connected && state.isCalendarSyncEnabled) {
                    RowDivider()
                    SyncStatusRow(
                        lastSyncAt = state.lastCalendarSyncAt,
                        error = state.lastCalendarSyncError,
                        onSyncNow = {
                            viewModel.syncNow()
                            notice = "Syncing with Google Calendar…"
                        }
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            SettingsSectionHeader("INVOICES")
            SettingsCard {
                Surface(onClick = onOpenInvoiceDesign, color = SurfaceDark) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Default.Palette, ElectricCyan)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Invoice design", color = PureWhite, fontWeight = FontWeight.SemiBold)
                            Text("Business name, logo, payment details, colour", color = TechGray, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TechGray)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            SettingsSectionHeader("BACKUP")
            SettingsCard {
                ToggleRow(
                    icon = Icons.Default.CloudUpload,
                    title = "Drive auto-backup",
                    subtitle = "Upload PDF invoices to Google Drive",
                    checked = state.isDriveBackupEnabled,
                    enabled = connected,
                    onCheckedChange = { viewModel.toggleDriveBackup(it) }
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    // Full-screen PIN flows
    pinDialog?.let { dialog ->
        Dialog(
            onDismissRequest = { pinDialog = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            when (dialog) {
                PinDialog.SET -> SetPinFlow(
                    onPinChosen = {
                        viewModel.setPin(it)
                        pinDialog = null
                        notice = "App lock is on"
                    },
                    onCancel = { pinDialog = null }
                )
                PinDialog.CHANGE_VERIFY -> VerifyPinFlow(
                    lockManager = viewModel.lockManager,
                    title = "Change PIN",
                    onVerified = { pinDialog = PinDialog.SET },
                    onCancel = { pinDialog = null }
                )
                PinDialog.DISABLE_VERIFY -> VerifyPinFlow(
                    lockManager = viewModel.lockManager,
                    title = "Turn off app lock",
                    onVerified = {
                        viewModel.disableLock()
                        pinDialog = null
                        notice = "App lock is off"
                    },
                    onCancel = { pinDialog = null }
                )
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = ElectricCyan,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
}

/** Same rounded, outlined group as form sections, for one look app-wide. */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceVariantDark)
    ) {
        Column(content = content)
    }
}

/** Round tinted icon used at the start of every settings row. */
@Composable
private fun IconBadge(icon: ImageVector, tint: Color, enabled: Boolean = true) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background((if (enabled) tint else TechGray).copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = if (enabled) tint else TechGray, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun RowDivider() = HorizontalDivider(color = SurfaceVariantDark, thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, ElectricCyan, enabled)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (enabled) PureWhite else TechGray, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TechGray, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = TechGray,
                uncheckedTrackColor = SurfaceVariantDark,
                uncheckedBorderColor = TechGray.copy(alpha = 0.4f),
                disabledUncheckedThumbColor = TechGray.copy(alpha = 0.5f),
                disabledUncheckedTrackColor = SurfaceVariantDark.copy(alpha = 0.5f),
                disabledUncheckedBorderColor = TechGray.copy(alpha = 0.25f),
                disabledCheckedThumbColor = ObsidianBlack,
                disabledCheckedTrackColor = ElectricCyan.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, ElectricCyan)
        Spacer(Modifier.width(14.dp))
        Text(title, color = PureWhite, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TechGray)
    }
}

@Composable
private fun SyncStatusRow(lastSyncAt: Long?, error: String?, onSyncNow: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(
            if (error != null) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
            if (error != null) MkonDanger else MkonSuccess
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                when {
                    error != null -> error
                    lastSyncAt != null -> "Synced " + DateUtils.getRelativeTimeSpanString(lastSyncAt)
                    else -> "Not synced yet"
                },
                color = if (error != null) MkonDanger else PureWhite,
                style = MaterialTheme.typography.bodyMedium
            )
            if (error != null && lastSyncAt != null) {
                Text(
                    "Last good sync " + DateUtils.getRelativeTimeSpanString(lastSyncAt),
                    color = TechGray,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        TextButton(onClick = onSyncNow) { Text("Sync now", color = ElectricCyan) }
    }
}

@Composable
private fun WarningCard(text: String, action: String, onAction: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MkonWarning.copy(alpha = 0.12f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MkonWarning)
            Spacer(Modifier.width(12.dp))
            Text(text, color = PureWhite, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onAction) { Text(action, color = MkonWarning, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun AccountCard(
    email: String?,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(), color = SurfaceDark, shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceVariantDark)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (email != null) app.mkontech.dearly.core.ui.components.Avatar(email, 44.dp)
            else app.mkontech.dearly.core.ui.components.Avatar("Google", 44.dp, icon = Icons.Default.AccountCircle, color = TechGray)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Google Workspace", color = PureWhite, fontWeight = FontWeight.SemiBold)
                Text(email ?: "Not connected", color = TechGray, style = MaterialTheme.typography.bodySmall)
            }
            if (email == null) {
                Button(
                    onClick = onConnect,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBlack)
                ) { Text("Connect", fontWeight = FontWeight.Bold) }
            } else {
                TextButton(onClick = onDisconnect) { Text("Disconnect", color = MkonDanger) }
            }
        }
    }
}

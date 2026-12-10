package app.mkontech.dearly.features.settings.ui

import android.app.Application
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.auth.AuthStore
import app.mkontech.dearly.core.auth.GoogleAuthManager
import app.mkontech.dearly.core.security.AppLockManager
import app.mkontech.dearly.core.security.AppLockSettings
import app.mkontech.dearly.core.security.FingerprintLock
import app.mkontech.dearly.features.events.logic.CalendarPushWorker
import app.mkontech.dearly.features.events.logic.CalendarSyncScheduler
import app.mkontech.dearly.features.settings.domain.SettingsRepository
import app.mkontech.dearly.features.settings.domain.SettingsState
import javax.inject.Inject
import androidx.glance.appwidget.updateAll
import app.mkontech.dearly.core.widget.DearlyWidget

data class SettingsUiState(
    val settings: SettingsState = SettingsState(),
    val lock: AppLockSettings = AppLockSettings(),
    val canUseDeviceAuth: Boolean = false,
    /** Signed in, but the account only allowed read-only calendar access. */
    val needsCalendarReconnect: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val googleAuthManager: GoogleAuthManager,
    private val authStore: AuthStore,
    private val settingsRepository: SettingsRepository,
    val lockManager: AppLockManager
) : AndroidViewModel(application) {

    private val app get() = getApplication<Application>()
    private val authRefresh = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsState,
        lockManager.settings,
        authRefresh
    ) { settings, lock, _ ->
        SettingsUiState(
            settings = settings,
            lock = lock,
            canUseDeviceAuth = FingerprintLock.isAvailable(app),
            needsCalendarReconnect = settings.connectedGoogleEmail != null && !googleAuthManager.hasCalendarWriteAccess()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    // ---- Google ----

    fun onGoogleSignInSuccess(email: String?) {
        viewModelScope.launch {
            authStore.saveGoogleEmail(email)
            authRefresh.value++
            val s = settingsRepository.settingsState.first()
            if (s.isCalendarSyncEnabled) {
                CalendarSyncScheduler.syncNow(app)
                if (s.isTaskCalendarSyncEnabled) CalendarPushWorker.syncAllTasks(app)
            }
        }
    }

    fun toggleCalendarSync(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCalendarSync(enabled)
            if (enabled) {
                CalendarSyncScheduler.scheduleCalendarSync(app)
                CalendarSyncScheduler.syncNow(app)
                if (settingsRepository.settingsState.first().isTaskCalendarSyncEnabled) {
                    CalendarPushWorker.syncAllTasks(app)
                }
            } else {
                CalendarSyncScheduler.cancelCalendarSync(app)
            }
        }
    }

    fun toggleTaskCalendarSync(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTaskCalendarSync(enabled)
            if (enabled) CalendarPushWorker.syncAllTasks(app)
        }
    }

    fun syncNow() {
        CalendarSyncScheduler.syncNow(app)
        viewModelScope.launch {
            if (settingsRepository.settingsState.first().isTaskCalendarSyncEnabled) CalendarPushWorker.syncAllTasks(app)
        }
    }

    fun toggleDriveBackup(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDriveBackup(enabled) }
    }

    fun disconnectGoogle() {
        viewModelScope.launch {
            CalendarSyncScheduler.cancelCalendarSync(app)
            googleAuthManager.signOut {
                viewModelScope.launch {
                    try {
                        CredentialManager.create(app).clearCredentialState(ClearCredentialStateRequest())
                    } catch (_: Exception) {
                        // Nothing stored to clear; sign-out above already succeeded.
                    }
                    authStore.saveGoogleEmail(null)
                    settingsRepository.setCalendarSync(false)
                    settingsRepository.setDriveBackup(false)
                    authRefresh.value++
                }
            }
        }
    }

    fun getSignInIntent() = googleAuthManager.googleSignInClient.signInIntent

    /** Signs out locally first so Google shows the consent screen for the new calendar permission. */
    fun reconnect(launch: (android.content.Intent) -> Unit) {
        googleAuthManager.signOut { launch(getSignInIntent()) }
    }

    // ---- App lock ----

    // The widget switches between full agenda and counts-only with the lock, so redraw it.
    fun setPin(pin: String) = viewModelScope.launch { lockManager.setPin(pin); DearlyWidget().updateAll(app) }
    fun disableLock() = viewModelScope.launch { lockManager.disableLock(); DearlyWidget().updateAll(app) }
    fun disableFingerprint() = viewModelScope.launch { lockManager.disableFingerprint() }

    /** Exposed so the screen can run the fingerprint set-up prompt. */
    val appLockManager get() = lockManager
}

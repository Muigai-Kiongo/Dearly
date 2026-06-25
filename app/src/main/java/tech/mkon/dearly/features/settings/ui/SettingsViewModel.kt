package tech.mkon.dearly.features.settings.ui

import android.app.Application
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tech.mkon.dearly.core.auth.AuthStore
import tech.mkon.dearly.core.auth.GoogleAuthManager
import tech.mkon.dearly.features.events.logic.CalendarSyncScheduler
import tech.mkon.dearly.features.settings.domain.SettingsRepository
import tech.mkon.dearly.features.settings.domain.SettingsState
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val googleAuthManager: GoogleAuthManager,
    private val authStore: AuthStore,
    private val settingsRepository: SettingsRepository
) : AndroidViewModel(application) {

    val uiState: StateFlow<SettingsState> = settingsRepository.settingsState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsState()
        )

    fun onGoogleSignInSuccess(email: String?) {
        viewModelScope.launch {
            authStore.saveGoogleEmail(email)
        }
    }

    fun toggleCalendarSync(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCalendarSync(enabled)
            if (enabled) {
                CalendarSyncScheduler.scheduleCalendarSync(getApplication())
            } else {
                CalendarSyncScheduler.cancelCalendarSync(getApplication())
            }
        }
    }

    fun toggleDriveBackup(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDriveBackup(enabled)
            // Drive backup logic would go here if it used WorkManager
        }
    }

    fun disconnectGoogle() {
        viewModelScope.launch {
            // 1. Cancel Background Tasks First for Safety
            CalendarSyncScheduler.cancelCalendarSync(getApplication())
            // Any other background task cancellations (e.g. Drive if it exists)
            
            // 2. Clear Google Sign-In Session
            googleAuthManager.signOut {
                viewModelScope.launch {
                    // 3. Wipe Session with Credential Manager
                    val credentialManager = CredentialManager.create(getApplication())
                    try {
                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    // 4. Clear Local Auth State
                    authStore.saveGoogleEmail(null)
                    
                    // 5. Reset Automations in DataStore
                    settingsRepository.setCalendarSync(false)
                    settingsRepository.setDriveBackup(false)
                }
            }
        }
    }

    fun getSignInIntent() = googleAuthManager.googleSignInClient.signInIntent
}

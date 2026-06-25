package tech.mkon.dearly.features.settings.domain

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import tech.mkon.dearly.core.auth.AuthStore
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

data class SettingsState(
    val isCalendarSyncEnabled: Boolean = false,
    val isDriveBackupEnabled: Boolean = false,
    val connectedGoogleEmail: String? = null
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authStore: AuthStore
) {
    private val CALENDAR_SYNC = booleanPreferencesKey("is_calendar_sync_enabled")
    private val DRIVE_BACKUP = booleanPreferencesKey("is_drive_backup_enabled")

    val settingsState: Flow<SettingsState> = combine(
        context.dataStore.data,
        authStore.googleEmail
    ) { prefs, email ->
        SettingsState(
            isCalendarSyncEnabled = prefs[CALENDAR_SYNC] ?: false,
            isDriveBackupEnabled = prefs[DRIVE_BACKUP] ?: false,
            connectedGoogleEmail = email
        )
    }

    suspend fun setCalendarSync(enabled: Boolean) {
        context.dataStore.edit { it[CALENDAR_SYNC] = enabled }
    }

    suspend fun setDriveBackup(enabled: Boolean) {
        context.dataStore.edit { it[DRIVE_BACKUP] = enabled }
    }
}

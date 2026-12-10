package app.mkontech.dearly.features.settings.domain

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import app.mkontech.dearly.core.auth.AuthStore
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

data class SettingsState(
    /** Two-way sync of events with Google Calendar (pull + push). */
    val isCalendarSyncEnabled: Boolean = false,
    /** Also add dated tasks to Google Calendar. */
    val isTaskCalendarSyncEnabled: Boolean = true,
    val isDriveBackupEnabled: Boolean = false,
    val connectedGoogleEmail: String? = null,
    val lastCalendarSyncAt: Long? = null,
    val lastCalendarSyncError: String? = null
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authStore: AuthStore
) {
    private val CALENDAR_SYNC = booleanPreferencesKey("is_calendar_sync_enabled")
    private val TASK_CALENDAR_SYNC = booleanPreferencesKey("is_task_calendar_sync_enabled")
    private val DRIVE_BACKUP = booleanPreferencesKey("is_drive_backup_enabled")
    private val LAST_SYNC_AT = longPreferencesKey("last_calendar_sync_at")
    private val LAST_SYNC_ERROR = stringPreferencesKey("last_calendar_sync_error")

    val settingsState: Flow<SettingsState> = combine(
        context.dataStore.data,
        authStore.googleEmail
    ) { prefs, email ->
        SettingsState(
            isCalendarSyncEnabled = prefs[CALENDAR_SYNC] ?: false,
            isTaskCalendarSyncEnabled = prefs[TASK_CALENDAR_SYNC] ?: true,
            isDriveBackupEnabled = prefs[DRIVE_BACKUP] ?: false,
            connectedGoogleEmail = email,
            lastCalendarSyncAt = prefs[LAST_SYNC_AT],
            lastCalendarSyncError = prefs[LAST_SYNC_ERROR]
        )
    }

    suspend fun setCalendarSync(enabled: Boolean) {
        context.dataStore.edit { it[CALENDAR_SYNC] = enabled }
    }

    suspend fun setTaskCalendarSync(enabled: Boolean) {
        context.dataStore.edit { it[TASK_CALENDAR_SYNC] = enabled }
    }

    suspend fun setDriveBackup(enabled: Boolean) {
        context.dataStore.edit { it[DRIVE_BACKUP] = enabled }
    }

    suspend fun recordSyncSuccess() {
        context.dataStore.edit {
            it[LAST_SYNC_AT] = System.currentTimeMillis()
            it.remove(LAST_SYNC_ERROR)
        }
    }

    suspend fun recordSyncError(message: String) {
        context.dataStore.edit { it[LAST_SYNC_ERROR] = message }
    }
}

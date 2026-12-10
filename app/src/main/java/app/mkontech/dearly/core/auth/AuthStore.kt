package app.mkontech.dearly.core.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

@Singleton
class AuthStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val GOOGLE_EMAIL = stringPreferencesKey("google_email")
    }

    val googleEmail: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[GOOGLE_EMAIL]
        }

    suspend fun saveGoogleEmail(email: String?) {
        context.dataStore.edit { preferences ->
            if (email == null) {
                preferences.remove(GOOGLE_EMAIL)
            } else {
                preferences[GOOGLE_EMAIL] = email
            }
        }
    }
}

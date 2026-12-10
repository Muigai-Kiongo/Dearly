package app.mkontech.dearly.features.events.data

import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.calendar.Calendar
import dagger.hilt.android.qualifiers.ApplicationContext
import app.mkontech.dearly.core.auth.GoogleAuthManager
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Builds an authorised Google Calendar API client for the signed-in account. */
@Singleton
class GoogleCalendarClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val googleAuthManager: GoogleAuthManager
) {
    /** Returns null when no Google account is connected. */
    fun service(requireWrite: Boolean): Calendar? {
        val email = googleAuthManager.getSignedInAccount()?.email ?: return null
        val canWrite = googleAuthManager.hasCalendarWriteAccess()
        if (requireWrite && !canWrite) throw NeedsReconnectException()
        val scope = if (canWrite) GoogleAuthManager.CALENDAR_EVENTS_SCOPE else GoogleAuthManager.CALENDAR_READONLY_SCOPE
        val credential = GoogleAccountCredential.usingOAuth2(context, listOf(scope))
            .apply { selectedAccountName = email }
        return Calendar.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
            .setApplicationName("Dearly")
            .build()
    }

    /** Thrown when the account must be reconnected to grant calendar write access. */
    class NeedsReconnectException : IOException("Reconnect Google to allow calendar updates")

    companion object {
        /** Private tag on events Dearly creates, so the pull sync doesn't import them back as duplicates. */
        const val DEARLY_SOURCE_KEY = "dearlySource"

        /** Plain-language reason for a sync failure, shown in Settings. */
        fun describe(e: Throwable): String = when (e) {
            is NeedsReconnectException, is UserRecoverableAuthIOException ->
                "Google needs your permission again. Tap Reconnect."
            is GoogleJsonResponseException -> when (e.statusCode) {
                401, 403 -> "Google refused access (${e.statusCode}). Tap Reconnect."
                404 -> "Event no longer exists in Google Calendar."
                else -> "Google Calendar error ${e.statusCode}."
            }
            is java.net.UnknownHostException, is java.net.SocketTimeoutException ->
                "No connection. Will retry automatically."
            else -> e.message ?: "Sync failed."
        }

        fun isPermanent(e: Throwable): Boolean =
            e is NeedsReconnectException || e is UserRecoverableAuthIOException ||
                (e is GoogleJsonResponseException && e.statusCode in setOf(400, 401, 403))
    }
}

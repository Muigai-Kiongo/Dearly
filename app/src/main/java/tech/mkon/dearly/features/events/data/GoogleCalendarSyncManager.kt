package tech.mkon.dearly.features.events.data

import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.CalendarScopes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tech.mkon.dearly.core.domain.model.Event
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleCalendarSyncManager @Inject constructor() {

    // Note: To use this, you need a valid GCP Client ID and the user's account name.
    // The accountName should be obtained via Google Sign-In or Credential Manager.
    
    suspend fun fetchUpcomingEvents(context: Context, accountName: String): List<Event> = withContext(Dispatchers.IO) {
        try {
            val credential = GoogleAccountCredential.usingOAuth2(
                context, Collections.singleton(CalendarScopes.CALENDAR_READONLY)
            ).apply {
                selectedAccountName = accountName
            }

            val service = com.google.api.services.calendar.Calendar.Builder(
                com.google.api.client.http.javanet.NetHttpTransport(),
                com.google.api.client.json.gson.GsonFactory.getDefaultInstance(),
                credential
            ).setApplicationName("Dearly").build()

            val now = DateTime(System.currentTimeMillis())
            val events = service.events().list("primary")
                .setMaxResults(10)
                .setTimeMin(now)
                .setOrderBy("startTime")
                .setSingleEvents(true)
                .execute()

            events.items.map { googleEvent ->
                Event(
                    title = googleEvent.summary ?: "No Title",
                    description = googleEvent.description,
                    startTime = googleEvent.start.dateTime?.value ?: googleEvent.start.date.value,
                    endTime = googleEvent.end.dateTime?.value ?: googleEvent.end.date.value,
                    location = googleEvent.location,
                    clients = emptyList()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}

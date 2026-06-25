package tech.mkon.dearly.features.events.logic

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.CalendarScopes
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import tech.mkon.dearly.core.auth.GoogleAuthManager
import tech.mkon.dearly.core.database.dao.EventDao
import tech.mkon.dearly.core.database.entity.EventEntity
import java.util.Collections

@HiltWorker
class GoogleCalendarSyncWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val googleAuthManager: GoogleAuthManager,
    private val eventDao: EventDao
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val account = googleAuthManager.getSignedInAccount() ?: return Result.success()
        val accountName = account.email ?: return Result.failure()

        return try {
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
            val sevenDaysFromNow = DateTime(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000)

            val googleEvents = service.events().list("primary")
                .setTimeMin(now)
                .setTimeMax(sevenDaysFromNow)
                .setSingleEvents(true)
                .setOrderBy("startTime")
                .execute()

            val entities = googleEvents.items.map { gEvent ->
                val start = gEvent.start.dateTime?.value ?: gEvent.start.date.value
                val end = gEvent.end.dateTime?.value ?: gEvent.end.date.value
                
                EventEntity(
                    googleEventId = gEvent.id,
                    title = gEvent.summary ?: "No Title",
                    description = gEvent.description,
                    startTime = start,
                    endTime = end,
                    location = gEvent.location
                )
            }

            eventDao.upsertSyncEvents(entities)
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}

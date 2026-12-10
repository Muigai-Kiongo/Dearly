package app.mkontech.dearly.features.events.logic

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.model.EventDateTime
import java.time.LocalDate
import java.time.ZoneId
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import app.mkontech.dearly.core.database.dao.CalendarLinkDao
import app.mkontech.dearly.core.database.dao.EventDao
import app.mkontech.dearly.core.database.entity.EventEntity
import app.mkontech.dearly.core.widget.WidgetUpdateHelper
import app.mkontech.dearly.features.events.data.GoogleCalendarClient
import app.mkontech.dearly.features.settings.domain.SettingsRepository

/**
 * Pulls the next [DAYS_AHEAD] days of Google Calendar into Dearly.
 *
 * - Events Dearly itself created (tasks and local events) are skipped, so
 *   nothing shows up twice.
 * - Events deleted in Google are removed locally.
 * - Local-only fields (reminder, repeat) survive a refresh.
 */
@HiltWorker
class GoogleCalendarSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val calendarClient: GoogleCalendarClient,
    private val eventDao: EventDao,
    private val linkDao: CalendarLinkDao,
    private val settingsRepository: SettingsRepository,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val service = calendarClient.service(requireWrite = false) ?: return Result.success()
            val now = System.currentTimeMillis()
            val windowStart = now - DAY_MS // keep today's earlier events
            val windowEnd = now + DAYS_AHEAD * DAY_MS

            val items = buildList {
                var pageToken: String? = null
                do {
                    val page = service.events().list("primary")
                        .setTimeMin(DateTime(windowStart))
                        .setTimeMax(DateTime(windowEnd))
                        .setSingleEvents(true)
                        .setOrderBy("startTime")
                        .setMaxResults(250)
                        .setPageToken(pageToken)
                        .execute()
                    addAll(page.items.orEmpty())
                    pageToken = page.nextPageToken
                } while (pageToken != null)
            }

            val ownIds = linkDao.allGoogleIds().toSet()
            val fetchedIds = mutableSetOf<String>()

            for (g in items) {
                if (g.status == "cancelled") continue
                val fromDearly = g.extendedProperties?.private?.containsKey(GoogleCalendarClient.DEARLY_SOURCE_KEY) == true
                // Recurring Dearly events come back as instances with new ids; the tag catches those too.
                if (fromDearly || g.id in ownIds || g.recurringEventId in ownIds) continue

                val start = g.start?.toLocalMillis() ?: continue
                val end = g.end?.toLocalMillis() ?: start
                fetchedIds += g.id

                val existing = eventDao.getEventByGoogleId(g.id)
                val entity = EventEntity(
                    id = existing?.id ?: 0,
                    googleEventId = g.id,
                    title = g.summary ?: "(No title)",
                    description = g.description,
                    startTime = start,
                    endTime = end,
                    location = g.location,
                    createdAt = existing?.createdAt ?: now,
                    repeatFrequency = existing?.repeatFrequency ?: app.mkontech.dearly.core.domain.model.RepeatFrequency.NONE,
                    reminderMinutesBefore = existing?.reminderMinutesBefore
                )
                if (existing == null) eventDao.insertEvent(entity) else eventDao.updateEvent(entity)
            }

            // Anything Google-sourced in the window that Google no longer returns was deleted there.
            eventDao.getGoogleEventsInRange(windowStart, windowEnd)
                .filter { it.googleEventId !in fetchedIds }
                .forEach { eventDao.deleteEvent(it) }

            settingsRepository.recordSyncSuccess()
            widgetUpdateHelper.updateWidgets()
            Result.success()
        } catch (e: Exception) {
            settingsRepository.recordSyncError(GoogleCalendarClient.describe(e))
            if (GoogleCalendarClient.isPermanent(e)) Result.failure() else Result.retry()
        }
    }

    /** Timed events use their instant; all-day dates become local midnight (not UTC). */
    private fun EventDateTime.toLocalMillis(): Long? =
        dateTime?.value ?: date?.let {
            LocalDate.parse(it.toStringRfc3339().take(10)).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

    companion object {
        private const val DAY_MS = 24L * 60 * 60 * 1000
        const val DAYS_AHEAD = 14L
    }
}

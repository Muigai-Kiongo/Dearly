package app.mkontech.dearly.features.events.logic

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.model.EventDateTime
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import app.mkontech.dearly.core.database.dao.CalendarLinkDao
import app.mkontech.dearly.core.database.dao.EventDao
import app.mkontech.dearly.core.database.dao.TaskDao
import app.mkontech.dearly.core.database.entity.CalendarLinkEntity
import app.mkontech.dearly.core.database.entity.CalendarLinkEntity.Companion.KIND_EVENT
import app.mkontech.dearly.core.database.entity.CalendarLinkEntity.Companion.KIND_TASK
import app.mkontech.dearly.core.database.entity.EventEntity
import app.mkontech.dearly.core.database.model.TaskWithClients
import app.mkontech.dearly.core.domain.model.RepeatFrequency
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.features.events.data.GoogleCalendarClient
import app.mkontech.dearly.features.settings.domain.SettingsRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import com.google.api.services.calendar.model.Event as GEvent

/**
 * Sends one Dearly change (a task or event saved or deleted) to Google
 * Calendar. Queued per item, needs a network, and retries with backoff, so
 * edits made offline go up once the phone reconnects.
 */
@HiltWorker
class CalendarPushWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val calendarClient: GoogleCalendarClient,
    private val settingsRepository: SettingsRepository,
    private val linkDao: CalendarLinkDao,
    private val taskDao: TaskDao,
    private val eventDao: EventDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val kind = inputData.getString(KEY_KIND) ?: return Result.failure()
        val op = inputData.getString(KEY_OP) ?: return Result.failure()
        val localId = inputData.getInt(KEY_ID, -1)
        val settings = settingsRepository.settingsState.first()
        if (settings.connectedGoogleEmail == null) return Result.success()

        val isDelete = op == OP_DELETE
        val enabled = settings.isCalendarSyncEnabled &&
            (kind != KIND_TASK && kind != KIND_ALL_TASKS || settings.isTaskCalendarSyncEnabled)
        // Deletes still go through so turning sync off never leaves stale copies behind.
        if (!enabled && !isDelete) return Result.success()

        return try {
            val service = calendarClient.service(requireWrite = true) ?: return Result.success()
            when (kind) {
                KIND_TASK -> if (isDelete) deleteLinked(service, KIND_TASK, localId, null) else pushTask(service, localId)
                KIND_EVENT -> if (isDelete) deleteLinked(service, KIND_EVENT, localId, inputData.getString(KEY_GOOGLE_ID))
                              else pushEvent(service, localId)
                KIND_ALL_TASKS -> taskDao.getDatedTaskIds().forEach { pushTask(service, it) }
            }
            settingsRepository.recordSyncSuccess()
            Result.success()
        } catch (e: Exception) {
            settingsRepository.recordSyncError(GoogleCalendarClient.describe(e))
            if (GoogleCalendarClient.isPermanent(e) || runAttemptCount >= 5) Result.failure() else Result.retry()
        }
    }

    // ---- Tasks → all-day events on the task's scheduled date (or deadline) ----

    private suspend fun pushTask(service: Calendar, taskId: Int) {
        val twc = taskDao.getTaskById(taskId)
        val day = twc?.let { taskDay(it.task.scheduledDate ?: it.task.deadline) }
        if (twc == null || day == null) {
            // Task gone or no longer dated: remove its calendar copy.
            deleteLinked(service, KIND_TASK, taskId, null)
            return
        }
        val body = taskToGoogle(twc, day)
        upsert(service, KIND_TASK, taskId, existingGoogleId = null, body = body)
    }

    private fun taskToGoogle(twc: TaskWithClients, day: LocalDate): GEvent {
        val task = twc.task
        val done = task.status == TaskStatus.DONE
        val details = buildList {
            task.description?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (twc.clients.isNotEmpty()) add("Client: " + twc.clients.joinToString { it.name })
            if (task.deadline != null && task.scheduledDate != null) add("Deadline: ${taskDay(task.deadline)}")
            add("Task from Dearly")
        }
        return GEvent()
            .setSummary((if (done) "✓ " else "☐ ") + task.title)
            .setDescription(details.joinToString("\n"))
            .setStart(EventDateTime().setDate(DateTime(day.toString())))
            .setEnd(EventDateTime().setDate(DateTime(day.plusDays(1).toString())))
            .setTransparency("transparent") // a task shouldn't show you as busy
            .setExtendedProperties(dearlyTag("task:${task.id}"))
    }

    // ---- Events → timed Google events ----

    private suspend fun pushEvent(service: Calendar, eventId: Int) {
        val entity = eventDao.getEventById(eventId) ?: run {
            deleteLinked(service, KIND_EVENT, eventId, null)
            return
        }
        upsert(service, KIND_EVENT, eventId, existingGoogleId = entity.googleEventId, body = eventToGoogle(entity))
    }

    private fun eventToGoogle(e: EventEntity): GEvent {
        val tz = TimeZone.getDefault().id
        val g = GEvent()
            .setSummary(e.title)
            .setDescription(e.description)
            .setLocation(e.location)
            .setStart(EventDateTime().setDateTime(DateTime(e.startTime)).setTimeZone(tz))
            .setEnd(EventDateTime().setDateTime(DateTime(maxOf(e.endTime, e.startTime))).setTimeZone(tz))
        // Events that came from Google keep their own identity; only Dearly-made ones get our tag.
        if (e.googleEventId == null) {
            g.extendedProperties = dearlyTag("event:${e.id}")
            when (e.repeatFrequency) {
                RepeatFrequency.DAILY -> g.recurrence = listOf("RRULE:FREQ=DAILY")
                RepeatFrequency.WEEKLY -> g.recurrence = listOf("RRULE:FREQ=WEEKLY")
                RepeatFrequency.MONTHLY -> g.recurrence = listOf("RRULE:FREQ=MONTHLY")
                RepeatFrequency.NONE -> Unit
            }
        }
        return g
    }

    // ---- Shared ----

    /** Patch the known Google event, or create one if it doesn't exist (yet / any more). */
    private suspend fun upsert(service: Calendar, kind: String, localId: Int, existingGoogleId: String?, body: GEvent) {
        val googleId = existingGoogleId ?: linkDao.get(kind, localId)?.googleEventId
        if (googleId != null) {
            try {
                service.events().patch(CALENDAR_ID, googleId, body).execute()
                if (existingGoogleId == null) linkDao.upsert(CalendarLinkEntity(kind, localId, googleId))
                return
            } catch (e: GoogleJsonResponseException) {
                if (e.statusCode != 404 && e.statusCode != 410) throw e
                // Deleted in Google: if it was born there, respect that; otherwise recreate.
                if (existingGoogleId != null) return
            }
        }
        val created = service.events().insert(CALENDAR_ID, body).execute()
        linkDao.upsert(CalendarLinkEntity(kind, localId, created.id))
    }

    private suspend fun deleteLinked(service: Calendar, kind: String, localId: Int, knownGoogleId: String?) {
        val googleId = knownGoogleId ?: linkDao.get(kind, localId)?.googleEventId
        if (googleId != null) {
            try {
                service.events().delete(CALENDAR_ID, googleId).execute()
            } catch (e: GoogleJsonResponseException) {
                if (e.statusCode != 404 && e.statusCode != 410) throw e
            }
        }
        linkDao.delete(kind, localId)
    }

    private fun dearlyTag(value: String) = GEvent.ExtendedProperties()
        .setPrivate(mapOf(GoogleCalendarClient.DEARLY_SOURCE_KEY to value))

    companion object {
        private const val CALENDAR_ID = "primary"
        private const val KEY_KIND = "kind"
        private const val KEY_OP = "op"
        private const val KEY_ID = "id"
        private const val KEY_GOOGLE_ID = "googleId"
        private const val OP_UPSERT = "upsert"
        private const val OP_DELETE = "delete"
        private const val KIND_ALL_TASKS = "all_tasks"

        /**
         * Task dates come from the Material date picker (UTC midnight) or from
         * local-midnight timestamps elsewhere; read each in the zone it was made in.
         */
        fun taskDay(millis: Long?): LocalDate? {
            millis ?: return null
            val zone = if (millis % 86_400_000L == 0L) ZoneOffset.UTC else ZoneId.systemDefault()
            return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        }

        fun syncTask(context: Context, taskId: Int) = enqueue(context, KIND_TASK, OP_UPSERT, taskId)
        fun removeTask(context: Context, taskId: Int) = enqueue(context, KIND_TASK, OP_DELETE, taskId)
        fun syncEvent(context: Context, eventId: Int) = enqueue(context, KIND_EVENT, OP_UPSERT, eventId)
        fun removeEvent(context: Context, eventId: Int, googleEventId: String?) =
            enqueue(context, KIND_EVENT, OP_DELETE, eventId, googleEventId)
        /** Pushes every dated task, e.g. right after task sync is switched on. */
        fun syncAllTasks(context: Context) = enqueue(context, KIND_ALL_TASKS, OP_UPSERT, 0)

        private fun enqueue(context: Context, kind: String, op: String, id: Int, googleId: String? = null) {
            val request = OneTimeWorkRequestBuilder<CalendarPushWorker>()
                .setInputData(workDataOf(KEY_KIND to kind, KEY_OP to op, KEY_ID to id, KEY_GOOGLE_ID to googleId))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            // One queue per item, run in order, so a quick edit-then-delete can't race.
            WorkManager.getInstance(context)
                .enqueueUniqueWork("calendar_push_${kind}_$id", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}

package app.mkontech.dearly.features.events.logic

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.mkontech.dearly.MainActivity
import app.mkontech.dearly.R
import app.mkontech.dearly.features.events.domain.EventRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EventAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var eventRepository: EventRepository

    @Inject
    lateinit var eventAlarmScheduler: EventAlarmScheduler

    @Inject
    lateinit var notifier: app.mkontech.dearly.core.notification.AppNotifier

    /** Start time of the occurrence this alarm is for (repeating events move forward). */
    private fun nextOccurrence(start: Long, repeat: app.mkontech.dearly.core.domain.model.RepeatFrequency, now: Long): Long {
        val step = when (repeat) {
            app.mkontech.dearly.core.domain.model.RepeatFrequency.DAILY -> 86_400_000L
            app.mkontech.dearly.core.domain.model.RepeatFrequency.WEEKLY -> 7 * 86_400_000L
            app.mkontech.dearly.core.domain.model.RepeatFrequency.MONTHLY -> 30 * 86_400_000L
            else -> return start
        }
        var t = start
        while (t < now - 60_000) t += step
        return t
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            rescheduleAllEvents(context)
            return
        }

        val eventTitle = intent.getStringExtra("EVENT_TITLE") ?: "Event"
        val eventId = intent.getIntExtra("EVENT_ID", -1)

        // Saved to the inbox, then shown as a pop-up (app open) or a phone notification.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val event = if (eventId != -1) eventRepository.getEventById(eventId) else null
                val now = System.currentTimeMillis()
                val start = event?.startTime?.let { nextOccurrence(it, event.repeatFrequency, now) }
                val body = when {
                    start == null -> "Your event is starting soon."
                    start - now <= 60_000 -> "Starting now."
                    else -> {
                        val mins = ((start - now) / 60_000).toInt()
                        val clock = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(start))
                        if (mins < 60) "Starts in $mins min, at $clock." else "Starts at $clock."
                    }
                }
                notifier.post(
                    app.mkontech.dearly.core.notification.NotificationKind.EVENT,
                    event?.title ?: eventTitle, body, eventId.takeIf { it != -1 },
                    // One per occurrence, so repeating events remind every time.
                    "event_${eventId}_${start ?: now / 60_000}"
                )
            } finally {
                pending.finish()
            }
        }

        // Reschedule if repeating
        if (eventId != -1) {
            rescheduleRepeatingEvent(eventId)
        }
    }

    private fun rescheduleAllEvents(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            eventRepository.getAllEvents().collect { events ->
                events.forEach { event ->
                    if (event.reminderMinutesBefore != null && event.startTime > System.currentTimeMillis()) {
                        eventAlarmScheduler.schedule(event)
                    }
                }
            }
        }
    }

    private fun rescheduleRepeatingEvent(eventId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            val event = eventRepository.getEventById(eventId)
            if (event != null && event.repeatFrequency != app.mkontech.dearly.core.domain.model.RepeatFrequency.NONE) {
                // If it's a repeating event, the setRepeating already handles DAILY/WEEKLY.
                // But for MONTHLY (which we implemented as 30 days), we might want to be more precise 
                // by manually scheduling the next one here if we want to support true monthly.
                // Current implementation uses setRepeating which is okay for basic needs.
            }
        }
    }
}

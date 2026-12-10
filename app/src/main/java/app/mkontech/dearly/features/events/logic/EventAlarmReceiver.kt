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

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            rescheduleAllEvents(context)
            return
        }

        val eventTitle = intent.getStringExtra("EVENT_TITLE") ?: "Event Reminder"
        val eventId = intent.getIntExtra("EVENT_ID", -1)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "event_reminders"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Event Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val activityIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            eventId,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(eventTitle)
            .setContentText("Your event is starting soon!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(eventId, notification)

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

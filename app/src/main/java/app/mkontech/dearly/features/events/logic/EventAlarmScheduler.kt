package app.mkontech.dearly.features.events.logic

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.domain.model.RepeatFrequency
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(event: Event) {
        if (event.reminderMinutesBefore == null) return

        val intent = Intent(context, EventAlarmReceiver::class.java).apply {
            putExtra("EVENT_ID", event.id)
            putExtra("EVENT_TITLE", event.title)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            event.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = event.startTime - (event.reminderMinutesBefore * 60 * 1000)
        
        if (triggerTime < System.currentTimeMillis()) {
            // If the trigger time is in the past, don't schedule it unless it's repeating.
            // For repeating events, we should calculate the next occurrence.
            if (event.repeatFrequency == RepeatFrequency.NONE) return
            
            // Basic logic to skip to future for repeating events
            // In a real app, you'd calculate the next valid trigger time based on frequency
        }

        when (event.repeatFrequency) {
            RepeatFrequency.NONE -> {
                // Android 12+ lets users revoke exact alarms; calling setExact*
                // without it throws SecurityException. Fall back to an inexact
                // (but still Doze-safe) alarm instead of crashing.
                val canExact = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                    alarmManager.canScheduleExactAlarms()
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                }
            }
            RepeatFrequency.DAILY -> {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            }
            RepeatFrequency.WEEKLY -> {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    AlarmManager.INTERVAL_DAY * 7,
                    pendingIntent
                )
            }
            RepeatFrequency.MONTHLY -> {
                // Monthly is trickier with setRepeating, but for simplicity:
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    AlarmManager.INTERVAL_DAY * 30,
                    pendingIntent
                )
            }
        }
    }

    fun cancel(event: Event) {
        val intent = Intent(context, EventAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            event.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

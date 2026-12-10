package app.mkontech.dearly.core.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import app.mkontech.dearly.MainActivity
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.core.security.AppLockManager
import app.mkontech.dearly.features.events.domain.EventRepository
import app.mkontech.dearly.features.events.logic.CalendarPushWorker
import app.mkontech.dearly.features.events.logic.CalendarSyncScheduler
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Home-screen agenda: today plus the next 7 days of events (including ones
 * pulled from Google Calendar) and dated tasks.
 *
 * Small sizes show today only; taller sizes add the coming days. When the
 * app lock is on, titles are replaced by counts so the home screen doesn't
 * reveal what the lock protects.
 */
class DearlyWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun taskRepository(): TaskRepository
        fun eventRepository(): EventRepository
        fun appLockManager(): AppLockManager
    }

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val start = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.plusDays(DAYS_AHEAD + 1).atStartOfDay(zone).toInstant().toEpochMilli() - 1

        val tasks = ep.taskRepository().getCalendarTasks(start, end).first()
        val events = ep.eventRepository().getEventsForDateRange(start, end).first()
        val privateMode = ep.appLockManager().settings.first().isLockEnabled

        val rows = (events.map { e ->
            val s = Instant.ofEpochMilli(e.startTime).atZone(zone)
            val allDay = s.toLocalTime().toSecondOfDay() == 0 &&
                Instant.ofEpochMilli(e.endTime).atZone(zone).toLocalTime().toSecondOfDay() == 0 && e.endTime > e.startTime
            WidgetRow(
                day = s.toLocalDate(),
                sort = e.startTime,
                time = if (allDay) "All day" else s.format(TIME),
                title = e.title,
                isTask = false,
                isDone = false,
                fromGoogle = e.isFromGoogle
            )
        } + tasks.mapNotNull { t ->
            val ts = t.scheduledDate ?: t.deadline ?: return@mapNotNull null
            val day = CalendarPushWorker.taskDay(ts) ?: return@mapNotNull null
            WidgetRow(
                day = day,
                sort = Long.MIN_VALUE + ts, // tasks first within a day
                time = if (t.scheduledDate == null) "Due" else "Task",
                title = t.title,
                isTask = true,
                isDone = t.status == TaskStatus.DONE,
                fromGoogle = false
            )
        }).filter { it.day in today..today.plusDays(DAYS_AHEAD) }
            // Finished tasks only matter today.
            .filterNot { it.isDone && it.day != today }
            .sortedWith(compareBy({ it.day }, { it.sort }))

        provideContent { WidgetContent(today, rows, privateMode) }
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun WidgetContent(today: LocalDate, rows: List<WidgetRow>, privateMode: Boolean) {
        val showUpcoming = LocalSize.current.height >= TALL.height
        val todayRows = rows.filter { it.day == today }
        val upcoming = if (showUpcoming) rows.filter { it.day != today } else emptyList()

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(BG)
                .cornerRadius(20.dp)
                .padding(14.dp)
        ) {
            // Header: date, refresh, add task
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openIntent(LocalContext.current, MainActivity.OPEN_CALENDAR)))
                ) {
                    Text(today.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())), style = text(CYAN, 15.sp, FontWeight.Bold))
                    Text(today.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault())), style = text(GRAY, 12.sp))
                }
                HeaderButton("⟳", actionRunCallback<RefreshAction>())
                Spacer(GlanceModifier.width(6.dp))
                HeaderButton("+", actionStartActivity(openIntent(LocalContext.current, MainActivity.OPEN_ADD_TASK)), filled = true)
            }
            Spacer(GlanceModifier.height(10.dp))

            if (privateMode) {
                PrivateSummary(todayRows, upcoming)
                return@Column
            }

            if (todayRows.isEmpty() && upcoming.isEmpty()) {
                Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Nothing planned. You're a day early.", style = text(GRAY, 13.sp))
                }
                return@Column
            }

            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                if (todayRows.isEmpty()) {
                    item { Text("Nothing else today", style = text(GRAY, 12.sp), modifier = GlanceModifier.padding(vertical = 6.dp)) }
                } else {
                    items(todayRows) { AgendaRow(it) }
                }
                var lastDay: LocalDate? = null
                upcoming.forEach { row ->
                    if (row.day != lastDay) {
                        val label = if (row.day == today.plusDays(1)) "Tomorrow"
                                    else row.day.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
                        item { DayHeader(label) }
                        lastDay = row.day
                    }
                    item { AgendaRow(row) }
                }
            }
        }
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun PrivateSummary(today: List<WidgetRow>, upcoming: List<WidgetRow>) {
        val ev = today.count { !it.isTask }
        val tk = today.count { it.isTask && !it.isDone }
        Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent(LocalContext.current, MainActivity.OPEN_CALENDAR)))) {
            Text("Today", style = text(WHITE, 14.sp, FontWeight.Bold))
            Text("$ev event${if (ev == 1) "" else "s"} · $tk open task${if (tk == 1) "" else "s"}", style = text(GRAY, 13.sp))
            if (upcoming.isNotEmpty()) {
                Spacer(GlanceModifier.height(8.dp))
                Text("${upcoming.size} more in the next $DAYS_AHEAD days", style = text(GRAY, 12.sp))
            }
            Spacer(GlanceModifier.height(8.dp))
            Text("🔒 Unlock Dearly to see details", style = text(GRAY, 11.sp))
        }
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun DayHeader(label: String) {
        Text(
            label.uppercase(),
            style = text(GRAY, 10.sp, FontWeight.Bold),
            modifier = GlanceModifier.padding(top = 10.dp, bottom = 2.dp)
        )
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun AgendaRow(row: WidgetRow) {
        val accent = when {
            row.isTask && row.isDone -> GREEN
            row.isTask -> CYAN
            else -> AMBER
        }
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clickable(actionStartActivity(openIntent(LocalContext.current, MainActivity.OPEN_CALENDAR))),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = GlanceModifier.width(3.dp).height(30.dp).background(accent).cornerRadius(2.dp)) {}
            Spacer(GlanceModifier.width(8.dp))
            Text(
                if (row.isTask) (if (row.isDone) "✓" else "○") else row.time,
                style = text(accent, if (row.isTask) 14.sp else 11.sp, FontWeight.Bold),
                modifier = GlanceModifier.width(if (row.isTask) 18.dp else 46.dp)
            )
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    row.title,
                    style = TextStyle(
                        color = ColorProvider(if (row.isDone) GRAY else WHITE),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (row.isDone) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1
                )
                val sub = when {
                    row.isTask && row.time == "Due" -> "Deadline"
                    row.fromGoogle -> "Google Calendar"
                    else -> null
                }
                if (sub != null) Text(sub, style = text(GRAY, 10.sp), maxLines = 1)
            }
        }
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun HeaderButton(label: String, action: androidx.glance.action.Action, filled: Boolean = false) {
        Box(
            modifier = GlanceModifier
                .size(32.dp)
                .cornerRadius(16.dp)
                .background(if (filled) CYAN else SURFACE)
                .clickable(action),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = text(if (filled) BG else WHITE, 17.sp, FontWeight.Bold))
        }
    }

    @SuppressLint("RestrictedApi")
    private fun text(color: Color, size: TextUnit, weight: FontWeight = FontWeight.Normal) =
        TextStyle(color = ColorProvider(color), fontSize = size, fontWeight = weight)

    private data class WidgetRow(
        val day: LocalDate,
        val sort: Long,
        val time: String,
        val title: String,
        val isTask: Boolean,
        val isDone: Boolean,
        val fromGoogle: Boolean
    )

    companion object {
        private const val DAYS_AHEAD = 7L
        private val SMALL = DpSize(180.dp, 110.dp)
        private val TALL = DpSize(180.dp, 220.dp)
        private val TIME = DateTimeFormatter.ofPattern("HH:mm")
        private val BG = Color(0xFF0A0A0A)
        private val SURFACE = Color(0xFF222222)
        private val CYAN = Color(0xFF00F0FF)
        private val AMBER = Color(0xFFFFB300)
        private val GREEN = Color(0xFF00FF66)
        private val WHITE = Color(0xFFFFFFFF)
        private val GRAY = Color(0xFF888888)
    }
}

private fun openIntent(context: Context, destination: String) =
    Intent(context, MainActivity::class.java)
        .putExtra(MainActivity.EXTRA_OPEN, destination)
        // Distinct data so each button gets its own PendingIntent.
        .setData(android.net.Uri.parse("dearly://widget/$destination"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** Widget ⟳ button: pull Google Calendar now and redraw. */
class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        CalendarSyncScheduler.syncNow(context)
        DearlyWidget().updateAll(context)
    }
}

class DearlyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DearlyWidget()
}

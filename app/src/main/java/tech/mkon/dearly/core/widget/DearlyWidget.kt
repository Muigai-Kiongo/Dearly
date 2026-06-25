package tech.mkon.dearly.core.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import tech.mkon.dearly.MainActivity
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.events.domain.EventRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

class DearlyWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun taskRepository(): TaskRepository
        fun eventRepository(): EventRepository
        fun clientRepository(): ClientRepository
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        
        val taskRepo = entryPoint.taskRepository()
        val eventRepo = entryPoint.eventRepository()

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfDay = calendar.timeInMillis

        // Fetch data snapshot for this update cycle
        val tasks = taskRepo.getTasksForDateRange(startOfDay, endOfDay).first()
        val events = eventRepo.getEventsForDay(startOfDay, endOfDay).first()
        
        val timelineItems = (events.map { TimelineItem.FromEvent(it) } + 
                             tasks.map { TimelineItem.FromTask(it) })
                            .sortedBy { it.sortTime }

        provideContent {
            GlanceTheme {
                WidgetContent(timelineItems)
            }
        }
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun WidgetContent(items: List<TimelineItem>) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0A)) // Obsidian Black
                .cornerRadius(16.dp)
                .padding(12.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Text(
                text = "Dearly",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF00F0FF)), // Electric Cyan
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (items.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "You are a Day Early. No tasks today.",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF888888)), // Tech Gray
                            fontSize = 14.sp
                        )
                    )
                }
            } else {
                LazyColumn(modifier = GlanceModifier.fillMaxWidth()) {
                    itemsIndexed(items) { index, item ->
                        TimelineRow(item)
                        if (index < items.size - 1) {
                            Spacer(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color(0xFF888888).copy(alpha = 0.3f)) // Subtle divider
                            )
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("RestrictedApi")
    @Composable
    private fun TimelineRow(item: TimelineItem) {
        val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time / Label Column
            Column(modifier = GlanceModifier.width(50.dp)) {
                Text(
                    text = if (item is TimelineItem.FromEvent) timeFormatter.format(Date(item.event.startTime)) else "Task",
                    style = TextStyle(
                        color = ColorProvider(Color.White), // Pure White as requested
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            
            Spacer(modifier = GlanceModifier.width(12.dp))
            
            // Content Column
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = item.title,
                    style = TextStyle(
                        color = ColorProvider(Color.White), // Pure White
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                if (item.clientName != null) {
                    Text(
                        text = item.clientName!!,
                        style = TextStyle(
                            color = ColorProvider(Color.White.copy(alpha = 0.7f)), // Softened white for hierarchy
                            fontSize = 12.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

sealed class TimelineItem {
    abstract val title: String
    abstract val clientName: String?
    abstract val sortTime: Long

    data class FromEvent(val event: Event) : TimelineItem() {
        override val title = event.title
        override val clientName = event.clients.joinToString(", ") { it.name }.takeIf { it.isNotEmpty() }
        override val sortTime = event.startTime
    }

    data class FromTask(val task: Task) : TimelineItem() {
        override val title = task.title
        override val clientName = task.clients.joinToString(", ") { it.name }.takeIf { it.isNotEmpty() }
        override val sortTime = task.scheduledDate ?: Long.MAX_VALUE
    }
}

class DearlyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DearlyWidget()
}

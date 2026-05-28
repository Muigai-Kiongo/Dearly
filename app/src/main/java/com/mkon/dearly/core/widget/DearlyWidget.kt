package com.mkon.dearly.core.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DearlyWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun taskRepository(): TaskRepository
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val repository = entryPoint.taskRepository()

        provideContent {
            val tasks by repository.getAllTasks().collectAsState(initial = emptyList())
            val today = LocalDate.now()
            val todaysTasks = tasks.filter { task ->
                task.deadline?.let { deadlineMs ->
                    Instant.ofEpochMilli(deadlineMs)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate() == today
                } ?: false
            }

            GlanceTheme {
                WidgetContent(todaysTasks)
            }
        }
    }

    @Composable
    private fun WidgetContent(tasks: List<Task>) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0A)) // Obsidian
                .padding(12.dp)
        ) {
            Text(
                text = "TODAY'S TASKS",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF00F0FF)), // Cyan
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (tasks.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks for today",
                        style = TextStyle(color = ColorProvider(Color.Gray), fontSize = 12.sp)
                    )
                }
            } else {
                LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                    items(tasks) { task ->
                        TaskItem(task)
                    }
                }
            }
        }
    }

    @Composable
    private fun TaskItem(task: Task) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(8.dp)
                    .background(if (task.isCompleted) Color(0xFF00F0FF) else Color.Gray)
            ) {}
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = task.title,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 13.sp
                ),
                maxLines = 1
            )
        }
    }
}

class DearlyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DearlyWidget()
}

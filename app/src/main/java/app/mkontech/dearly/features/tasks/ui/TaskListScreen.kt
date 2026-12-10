package app.mkontech.dearly.features.tasks.ui

import android.content.Intent
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.features.events.logic.CalendarPushWorker
import app.mkontech.dearly.features.time_tracking.service.TimeTrackerService
import app.mkontech.dearly.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

@Composable
fun TaskListScreenRoot(
    onNavigateToAddItem: () -> Unit,
    onNavigateToTaskDetail: (Int) -> Unit,
    onNavigateToEditTask: (Int) -> Unit,
    viewModel: TaskListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    TaskListScreen(
        state = state,
        onEditTask = onNavigateToEditTask,
        onEvent = { event ->
            when (event) {
                TaskListEvent.OnAddTaskClicked -> onNavigateToAddItem()
                is TaskListEvent.OnTaskClick -> onNavigateToTaskDetail(event.taskId)
                is TaskListEvent.OnToggleTimer -> {
                    val taskWithClient = state.tasks.find { it.task.id == event.taskId }
                    if (taskWithClient?.isTimerActive == true) {
                        val intent = Intent(context, TimeTrackerService::class.java).apply {
                            action = TimeTrackerService.ACTION_STOP
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(intent)
                        } else {
                            context.startService(intent)
                        }
                    } else {
                        val intent = Intent(context, TimeTrackerService::class.java).apply {
                            action = TimeTrackerService.ACTION_START
                            putExtra(TimeTrackerService.EXTRA_TASK_ID, event.taskId)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(intent)
                        } else {
                            context.startService(intent)
                        }
                    }
                }
                else -> viewModel.onEvent(event)
            }
        }
    )
}

@Composable
fun TaskListScreen(
    state: TaskListState,
    onEditTask: (Int) -> Unit,
    onEvent: (TaskListEvent) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Task?>(null) }
    pendingDelete?.let { t ->
        ConfirmDeleteDialog(
            title = "Delete this task?",
            message = "\"${t.title}\" and its tracked time are removed. This can't be undone.",
            onConfirm = { onEvent(TaskListEvent.OnDeleteTask(t)) },
            onDismiss = { pendingDelete = null }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = { DearlyTopAppBar(title = "Tasks") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEvent(TaskListEvent.OnAddTaskClicked) },
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack,
                icon = { Icon(Icons.Default.AddTask, contentDescription = null) },
                text = { Text("New task") }
            )
        }
    ) { padding ->
        val sections = remember(state.tasks, state.filter) { groupTasks(state.tasks, state.filter) }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                HeroHeader(
                    title = "${state.pendingCount} to do",
                    subtitle = "${state.completedCount} done so far",
                    stats = listOf(
                        HeroStat("Pending", state.pendingCount.toString(), Icons.Default.PendingActions, VibrantAmber),
                        HeroStat("Done", state.completedCount.toString(), Icons.Default.TaskAlt, MkonNeonGreen),
                        HeroStat("Tracked", formatMs(state.trackedMs), Icons.Default.Timer)
                    ),
                    modifier = Modifier.padding(16.dp)
                )
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SearchBarField(state.searchQuery, { onEvent(TaskListEvent.OnSearchQueryChange(it)) }, "Search tasks")
                    Row(Modifier.horizontalScrollCompat()) {
                        FilterChipRow(TaskFilter.entries, state.filter, { it.label }, { onEvent(TaskListEvent.OnFilterChange(it)) })
                    }
                }
            }
            if (state.isLoading) {
                item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) } }
            } else if (state.tasks.isEmpty()) {
                item {
                    when (state.filter) {
                        TaskFilter.TODO, TaskFilter.TODAY -> EmptyState(Icons.Default.Celebration, "All clear", "Nothing left to do here. Enjoy it, or plan what's next.", "New task") { onEvent(TaskListEvent.OnAddTaskClicked) }
                        else -> EmptyState(Icons.Default.Checklist, "No tasks", "Nothing matches this view yet.", "New task") { onEvent(TaskListEvent.OnAddTaskClicked) }
                    }
                }
            } else {
                sections.forEach { (label, tasks) ->
                    item(key = "h_$label") { SectionLabel(label, trailing = { Text("${tasks.size}", color = TechGray) }) }
                    items(tasks, key = { it.task.id }) { twc ->
                        TaskRow(twc, onEvent, onEdit = { onEditTask(twc.task.id) }, onDelete = { pendingDelete = twc.task })
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    twc: TaskWithClient,
    onEvent: (TaskListEvent) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val task = twc.task
    val done = task.status == TaskStatus.DONE
    val day = (task.scheduledDate ?: task.deadline)?.let { CalendarPushWorker.taskDay(it) }
    val overdue = !done && day != null && day.isBefore(LocalDate.now())
    val toggleDone = { onEvent(TaskListEvent.OnTaskStatusChange(task.id, if (done) TaskStatus.TODO else TaskStatus.DONE)) }

    SwipeActions(onEdit = onEdit, onDelete = onDelete) {
        ItemRow(
            title = task.title,
            titleColor = if (done) TechGray else PureWhite,
            subtitle = listOfNotNull(twc.clientName ?: "Personal", task.description?.takeIf { it.isNotBlank() }).joinToString(" · "),
            leading = { DoneCircle(done, onClick = toggleDone) },
            meta = {
                day?.let { StatusPill(friendlyDay(it), if (overdue) MkonDanger else TechGray, if (task.scheduledDate != null) Icons.Default.Event else Icons.Default.Flag) }
                if (twc.totalDuration > 0 || twc.isTimerActive) {
                    MetaText(Icons.Default.Timer, formatMs(twc.totalDuration), if (twc.isTimerActive) ElectricCyan else TechGray)
                }
                when {
                    twc.isBilled -> StatusPill("Billed", ElectricCyan, Icons.Default.ReceiptLong)
                    task.isBillable && (task.amount ?: 0.0) > 0 -> StatusPill(money(task.amount, 0), MkonNeonGreen)
                }
                if (task.isSuspended) StatusPill("Paused", VibrantAmber, Icons.Default.PauseCircle)
            },
            trailing = {
                if (!done) {
                    QuickIconButton(
                        if (twc.isTimerActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                        if (twc.isTimerActive) "Stop timer" else "Start timer",
                        if (twc.isTimerActive) MkonDanger else ElectricCyan
                    ) { onEvent(TaskListEvent.OnToggleTimer(task.id)) }
                }
            },
            menu = buildList {
                add(MenuAction(if (done) "Mark as to do" else "Mark done", if (done) Icons.Default.Undo else Icons.Default.TaskAlt, onClick = toggleDone))
                if (!done) add(MenuAction(if (twc.isTimerActive) "Stop timer" else "Start timer", Icons.Default.Timer) { onEvent(TaskListEvent.OnToggleTimer(task.id)) })
                add(MenuAction(if (task.isSuspended) "Resume" else "Pause", if (task.isSuspended) Icons.Default.PlayCircle else Icons.Default.PauseCircle) {
                    onEvent(TaskListEvent.OnTaskSuspendedChange(task.id, !task.isSuspended))
                })
                add(editAction(onEdit))
                add(deleteAction(onDelete))
            },
            onClick = { onEvent(TaskListEvent.OnTaskClick(task.id)) }
        )
    }
}

/** Round tick-box: tap to complete. */
@Composable
private fun DoneCircle(done: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (done) MkonNeonGreen else Color.Transparent, label = "done")
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(bg)
                .border(2.dp, if (done) MkonNeonGreen else TechGray, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (done) Icon(Icons.Default.Check, contentDescription = "Done", tint = ObsidianBlack, modifier = Modifier.size(18.dp))
        }
    }
}

private fun groupTasks(tasks: List<TaskWithClient>, filter: TaskFilter): List<Pair<String, List<TaskWithClient>>> {
    if (filter == TaskFilter.DONE) return listOf("Completed" to tasks.sortedByDescending { it.task.createdAt })
    val today = LocalDate.now()
    fun dayOf(t: TaskWithClient) = (t.task.scheduledDate ?: t.task.deadline)?.let { CalendarPushWorker.taskDay(it) }
    val (doneTasks, open) = tasks.partition { it.task.status == TaskStatus.DONE }
    val sorted = open.sortedBy { dayOf(it) ?: LocalDate.MAX }
    return listOf(
        "Overdue" to sorted.filter { dayOf(it)?.isBefore(today) == true },
        "Today" to sorted.filter { dayOf(it) == today },
        "Upcoming" to sorted.filter { dayOf(it)?.isAfter(today) == true },
        "No date" to sorted.filter { dayOf(it) == null },
        "Done" to doneTasks
    ).filter { it.second.isNotEmpty() }
}

private fun friendlyDay(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(DateTimeFormatter.ofPattern(if (d.year == today.year) "EEE d MMM" else "d MMM yyyy"))
    }
}

private fun formatMs(ms: Long): String {
    val h = TimeUnit.MILLISECONDS.toHours(ms)
    val m = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

@Composable
private fun Modifier.horizontalScrollCompat(): Modifier =
    this.then(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()))

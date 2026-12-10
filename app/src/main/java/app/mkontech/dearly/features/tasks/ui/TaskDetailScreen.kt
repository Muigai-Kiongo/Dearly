package app.mkontech.dearly.features.tasks.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TimeLog
import app.mkontech.dearly.core.navigation.AddEditTaskRoute
import app.mkontech.dearly.core.navigation.TaskDetailRoute
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.core.domain.model.BillingMode
import androidx.compose.material.icons.automirrored.filled.Assignment
import kotlinx.coroutines.ExperimentalCoroutinesApi
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.features.time_tracking.domain.TimeRepository
import app.mkontech.dearly.features.time_tracking.service.TimeTrackerService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class TaskDetailState(
    val task: Task? = null,
    val clientNames: List<String> = emptyList(),
    val projectName: String? = null,
    val timeLogs: List<TimeLog> = emptyList(),
    val isLoading: Boolean = true,
    val isTimerRunning: Boolean = false,
    val formattedTime: String = "00:00:00"
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val clientRepository: ClientRepository,
    private val projectRepository: ProjectRepository,
    private val timeRepository: TimeRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<TaskDetailRoute>()

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            taskRepository.getTaskById(navArgs.taskId)?.let { taskRepository.deleteTask(it) }
            onDeleted()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val _taskDetailFlow = taskRepository.getAllTasks()
        .map { all -> all.firstOrNull { it.id == navArgs.taskId } }
        .distinctUntilChanged()
        .mapLatest { task ->
            task?.let {
                val project = it.projectId?.let { id -> projectRepository.getProjectById(id) }
                Triple(it, it.clients.map { c -> c.name }, project?.title)
            }
        }

    fun toggleDone() {
        val task = state.value.task ?: return
        viewModelScope.launch {
            taskRepository.updateTaskStatus(task.id, if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE)
        }
    }

    fun toggleSuspended() {
        val task = state.value.task ?: return
        viewModelScope.launch { taskRepository.toggleTaskSuspended(task.id, !task.isSuspended) }
    }

    val state: StateFlow<TaskDetailState> = combine(
        _taskDetailFlow,
        timeRepository.getTimeLogsForTask(navArgs.taskId),
        timeRepository.activeTaskId,
        timeRepository.elapsedSeconds
    ) { detail, logs, activeId, elapsed ->
        if (detail == null) {
            TaskDetailState(isLoading = false)
        } else {
            val (task, clientNames, projectName) = detail
            val isActive = activeId == task.id
            TaskDetailState(
                task = task,
                clientNames = clientNames,
                projectName = projectName,
                timeLogs = logs.sortedByDescending { it.startTime },
                isLoading = false,
                isTimerRunning = isActive,
                formattedTime = if (isActive) formatDurationSeconds(elapsed) else "00:00:00"
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskDetailState()
    )
}

private fun formatDurationSeconds(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreenRoot(
    viewModel: TaskDetailViewModel = hiltViewModel(),
    onNavigateToEditTask: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete this task?",
            message = "The task and its tracked time are removed. This can't be undone.",
            onConfirm = { viewModel.delete(onNavigateBack) },
            onDismiss = { confirmDelete = false }
        )
    }
    val toggleTimer: (Task) -> Unit = { task ->
        val intent = Intent(context, TimeTrackerService::class.java).apply {
            if (state.isTimerRunning) action = TimeTrackerService.ACTION_STOP
            else {
                action = TimeTrackerService.ACTION_START
                putExtra(TimeTrackerService.EXTRA_TASK_ID, task.id)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "Task",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    state.task?.let { task ->
                        IconButton(onClick = { onNavigateToEditTask(task.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit task")
                        }
                        OverflowMenuButton(listOf(
                            MenuAction(if (task.isSuspended) "Resume" else "Pause", if (task.isSuspended) Icons.Default.PlayArrow else Icons.Default.Pause) { viewModel.toggleSuspended() },
                            deleteAction { confirmDelete = true }
                        ))
                    }
                }
            )
        }
    ) { padding ->
        val task = state.task
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) }
            task == null -> EmptyState(Icons.Default.SearchOff, "Task not found", "It may have been deleted.", modifier = Modifier.padding(padding))
            else -> {
                val (statusText, statusColor) = when {
                    task.status == TaskStatus.DONE -> "Done" to MkonSuccess
                    task.isSuspended -> "Paused" to MkonDanger
                    task.deadline != null && task.deadline < System.currentTimeMillis() -> "Overdue" to MkonDanger
                    task.status == TaskStatus.IN_PROGRESS -> "In progress" to ElectricCyan
                    task.status == TaskStatus.TODO -> "To do" to VibrantAmber
                    else -> task.status.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() } to VibrantAmber
                }
                val totalSeconds = state.timeLogs.sumOf { it.durationInSeconds }
                val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()) }
                val price = task.fixedPriceAmount ?: task.amount

                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        HeroHeader(
                            title = task.title,
                            subtitle = state.projectName ?: if (task.clients.isEmpty()) "Personal task" else null,
                            accent = statusColor,
                            leading = {
                                Avatar(task.title, 52.dp, icon = if (task.status == TaskStatus.DONE) Icons.Default.TaskAlt else Icons.AutoMirrored.Filled.Assignment, color = statusColor)
                            },
                            badges = {
                                StatusPill(statusText, statusColor)
                                if (task.clients.isEmpty()) StatusPill("Personal", Color(0xFF7C4DFF))
                                else if (task.isBillable) StatusPill(if (task.invoiceId != null) "Invoiced" else "Billable", MkonSuccess, Icons.Default.Payments)
                            },
                            stats = listOf(
                                HeroStat("Time tracked", formatDuration(totalSeconds), Icons.Default.Timer, ElectricCyan),
                                HeroStat("Sessions", state.timeLogs.size.toString(), Icons.Default.History, VibrantAmber),
                                HeroStat("Due", task.deadline?.let { SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(it)) } ?: "—", Icons.Default.Flag,
                                    if (statusText == "Overdue") MkonDanger else MkonSuccess)
                            )
                        )
                    }

                    item {
                        QuickActionBar {
                            QuickAction(
                                if (task.status == TaskStatus.DONE) Icons.Default.Undo else Icons.Default.Check,
                                if (task.status == TaskStatus.DONE) "Reopen" else "Done",
                                MkonSuccess
                            ) { viewModel.toggleDone() }
                            QuickAction(
                                if (state.isTimerRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                if (state.isTimerRunning) "Stop" else "Start",
                                if (state.isTimerRunning) MkonDanger else ElectricCyan,
                                enabled = task.status != TaskStatus.DONE || state.isTimerRunning
                            ) { toggleTimer(task) }
                            QuickAction(Icons.Default.Edit, "Edit", VibrantAmber) { onNavigateToEditTask(task.id) }
                            QuickAction(Icons.Default.DeleteOutline, "Delete", MkonDanger) { confirmDelete = true }
                        }
                    }

                    // Live timer
                    item {
                        AnimatedVisibility(visible = state.isTimerRunning, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(ElectricCyan.copy(alpha = 0.25f), SurfaceDark)), RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = ElectricCyan)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Tracking now", color = ElectricCyan, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(state.formattedTime, color = PureWhite, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { toggleTimer(task) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = MkonDanger, contentColor = PureWhite)
                                ) { Icon(Icons.Default.Stop, null); Spacer(Modifier.width(4.dp)); Text("Stop") }
                            }
                        }
                    }

                    if (!task.description.isNullOrBlank()) {
                        item {
                            DetailSection("Notes") {
                                Text(task.description, color = PureWhite.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                            }
                        }
                    }

                    item {
                        DetailSection("Details") {
                            InfoLine(Icons.Default.Folder, "Project", state.projectName ?: "No project", tint = Color(0xFF7C4DFF))
                            InfoLine(Icons.Default.People, "Clients", state.clientNames.joinToString().ifEmpty { "Personal — no client" },
                                trailing = if (state.clientNames.isNotEmpty()) ({ AvatarStack(state.clientNames) }) else null)
                            InfoLine(Icons.Default.Event, "Scheduled", task.scheduledDate?.let { dateFmt.format(Date(it)) } ?: "Not scheduled", tint = VibrantAmber)
                            InfoLine(Icons.Default.Flag, "Deadline", task.deadline?.let { dateFmt.format(Date(it)) } ?: "No deadline",
                                tint = if (statusText == "Overdue") MkonDanger else MkonSuccess,
                                valueColor = if (statusText == "Overdue") MkonDanger else PureWhite)
                            if (task.clients.isNotEmpty()) {
                                InfoLine(Icons.Default.Payments, "Billing",
                                    if (!task.isBillable || task.billingMode == BillingMode.NON_BILLABLE) "Not billable"
                                    else "Fixed price" + (price?.let { " · ${app.mkontech.dearly.core.ui.money(it)}" } ?: ""),
                                    tint = MkonSuccess, showDivider = false)
                            } else {
                                InfoLine(Icons.Default.CalendarToday, "Created", dateFmt.format(Date(task.createdAt)), tint = TechGray, showDivider = false)
                            }
                        }
                    }

                    item {
                        DetailSection("Time log", trailing = {
                            if (totalSeconds > 0) Text("Total ${formatDuration(totalSeconds)}", color = TechGray, style = MaterialTheme.typography.labelMedium)
                        }) {
                            if (state.timeLogs.isEmpty()) {
                                SectionEmpty("No time logged yet. Tap Start to begin tracking.")
                            } else {
                                val cols = listOf(TableColumn("Date", 1.4f), TableColumn("Time", 1f), TableColumn("Length", 0.9f, alignEnd = true))
                                TableHeader(cols)
                                val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                                val dayFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                                state.timeLogs.forEachIndexed { i, log ->
                                    TableRow(cols, i) { c ->
                                        when (c) {
                                            0 -> CellText(dayFmt.format(Date(log.startTime)))
                                            1 -> CellText(timeFmt.format(Date(log.startTime)) + (log.endTime?.let { " – " + timeFmt.format(Date(it)) } ?: ""), TechGray)
                                            else -> CellText(formatDuration(log.durationInSeconds), ElectricCyan, bold = true, mono = true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
fun TimeTrackerControl(
    isRunning: Boolean,
    formattedTime: String,
    onToggle: () -> Unit
) {
    Surface(
        color = SurfaceVariantDark,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isRunning) "ACTIVE SESSION" else "READY TO TRACK",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isRunning) ElectricCyan else TechGray,
                    letterSpacing = 1.sp
                )
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(56.dp)
                    .background(if (isRunning) MkonErrorRed else MkonNeonGreen, CircleShape)
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) "Stop" else "Start",
                    tint = ObsidianBlack
                )
            }
        }
    }
}

@Composable
fun TimerFAB(
    isActive: Boolean,
    formattedTime: String,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    ExtendedFloatingActionButton(
        onClick = { if (isActive) onStop() else onStart() },
        containerColor = if (isActive) ElectricCyan else TechGray,
        contentColor = ObsidianBlack,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null
            )
        },
        text = {
            Text(
                text = if (isActive) formattedTime else "START TIMER",
                fontWeight = FontWeight.Bold
            )
        }
    )
}

@Composable
fun TimeLogItem(log: TimeLog) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val dateStr = dateFormat.format(Date(log.startTime))
    val durationStr = formatDuration(log.durationInSeconds)

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = dateStr, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                if (!log.note.isNullOrBlank()) {
                    Text(text = log.note!!, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
            Text(
                text = durationStr,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }
}

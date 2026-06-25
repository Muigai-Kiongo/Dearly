package tech.mkon.dearly.features.tasks.ui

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
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.domain.model.TimeLog
import tech.mkon.dearly.core.navigation.AddEditTaskRoute
import tech.mkon.dearly.core.navigation.TaskDetailRoute
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.projects.domain.ProjectRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import tech.mkon.dearly.features.time_tracking.domain.TimeRepository
import tech.mkon.dearly.features.time_tracking.service.TimeTrackerService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import tech.mkon.dearly.ui.theme.*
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

    private val _taskDetailFlow = flow {
        val task = taskRepository.getTaskById(navArgs.taskId)
        if (task != null) {
            val clientNames = task.clients.map { it.name }
            val project = task.projectId?.let { projectRepository.getProjectById(it) }
            emit(Triple(task, clientNames, project?.title))
        } else {
            emit(null)
        }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailScreenRoot(
    viewModel: TaskDetailViewModel = hiltViewModel(),
    onNavigateToEditTask: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "TASK DETAILS",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    state.task?.let { task ->
                        IconButton(onClick = { onNavigateToEditTask(task.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Task")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            state.task?.let { task ->
                TimerFAB(
                    isActive = state.isTimerRunning,
                    formattedTime = state.formattedTime,
                    onStart = {
                        val intent = Intent(context, TimeTrackerService::class.java).apply {
                            action = TimeTrackerService.ACTION_START
                            putExtra(TimeTrackerService.EXTRA_TASK_ID, task.id)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(intent)
                        } else {
                            context.startService(intent)
                        }
                    },
                    onStop = {
                        val intent = Intent(context, TimeTrackerService::class.java).apply {
                            action = TimeTrackerService.ACTION_STOP
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(intent)
                        } else {
                            context.startService(intent)
                        }
                    }
                )
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.task == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Task not found.")
            }
        } else {
            val task = state.task!!
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (!task.description.isNullOrBlank()) {
                    item {
                        Text(
                            text = task.description!!,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    TimeTrackerControl(
                        isRunning = state.isTimerRunning,
                        formattedTime = state.formattedTime,
                        onToggle = {
                            if (state.isTimerRunning) {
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
                                    putExtra(TimeTrackerService.EXTRA_TASK_ID, task.id)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            }
                        }
                    )
                }

                item {
                    if (state.clientNames.isNotEmpty() || state.projectName != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.clientNames.forEach {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(it.uppercase()) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = SurfaceVariantDark,
                                        labelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    border = null
                                )
                            }
                            state.projectName?.let {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(it.uppercase()) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = SurfaceVariantDark,
                                        labelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (task.deadline != null) {
                            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(task.deadline!!))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Deadline: $dateStr",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (task.isCompleted) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = MkonSuccess,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Completed", color = MkonSuccess)
                            } else if (task.isSuspended) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Suspended",
                                    tint = MkonDanger,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Suspended", color = MkonDanger)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .border(2.dp, VibrantAmber, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pending", color = VibrantAmber)
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(color = SurfaceVariantDark, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "TIME TRACKING HISTORY",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Gray,
                        letterSpacing = 1.sp
                    )
                }

                if (state.timeLogs.isEmpty()) {
                    item {
                        Text(
                            "No time logged yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.DarkGray,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(state.timeLogs) { log ->
                        TimeLogItem(log)
                    }
                }
                
                item {
                    Spacer(modifier = Modifier.height(80.dp))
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

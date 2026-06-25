package tech.mkon.dearly.features.tasks.ui

import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.mkon.dearly.core.domain.model.TaskStatus
import tech.mkon.dearly.features.dashboard.ui.StatusChip
import tech.mkon.dearly.ui.theme.ElectricCyan
import tech.mkon.dearly.ui.theme.MkonNeonGreen
import tech.mkon.dearly.ui.theme.VibrantAmber
import tech.mkon.dearly.ui.theme.ObsidianBlack
import tech.mkon.dearly.ui.theme.SurfaceVariantDark
import java.util.concurrent.TimeUnit

import android.content.Intent
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import tech.mkon.dearly.features.time_tracking.service.TimeTrackerService

@Composable
fun TaskListScreenRoot(
    onNavigateToAddItem: () -> Unit,
    onNavigateToTaskDetail: (Int) -> Unit,
    onNavigateToClients: () -> Unit,
    onNavigateToProjects: () -> Unit,
    onNavigateToInvoices: () -> Unit,
    onNavigateToImport: () -> Unit,
    viewModel: TaskListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    TaskListScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                TaskListEvent.OnAddTaskClicked -> onNavigateToAddItem()
                TaskListEvent.OnViewClientsClicked -> onNavigateToClients()
                TaskListEvent.OnViewProjectsClicked -> onNavigateToProjects()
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
        },
        onNavigateToInvoices = onNavigateToInvoices,
        onNavigateToImport = onNavigateToImport
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    state: TaskListState,
    onEvent: (TaskListEvent) -> Unit,
    onNavigateToInvoices: () -> Unit,
    onNavigateToImport: () -> Unit
) {
    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            Column(modifier = Modifier.background(ObsidianBlack)) {
                DearlyTopAppBar(
                    title = "DEARLY",
                    actions = {
                        IconButton(onClick = { onEvent(TaskListEvent.OnToggleBilledFilter) }) {
                            Icon(
                                imageVector = if (state.showBilled) Icons.Default.FilterListOff else Icons.Default.FilterList,
                                contentDescription = "Toggle Billed Tasks",
                                tint = if (state.showBilled) ElectricCyan else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onNavigateToInvoices) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = "Invoices", tint = ElectricCyan)
                        }
                        IconButton(onClick = onNavigateToImport) {
                            Icon(Icons.Default.FileUpload, contentDescription = "Import", tint = VibrantAmber)
                        }
                    }
                )
                
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { onEvent(TaskListEvent.OnSearchQueryChange(it)) },
                    placeholder = { Text("Search tasks...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onEvent(TaskListEvent.OnSearchQueryChange("")) }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = ElectricCyan.copy(alpha = 0.5f)
                    )
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(TaskListEvent.OnAddTaskClicked) },
                containerColor = ElectricCyan,
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.tasks, key = { it.task.id }) { taskWithClient ->
                    TaskItem(
                        taskWithClient = taskWithClient,
                        onStatusChange = { status ->
                            onEvent(TaskListEvent.OnTaskStatusChange(taskWithClient.task.id, status))
                        },
                        onSuspendedChange = { isSuspended ->
                            onEvent(TaskListEvent.OnTaskSuspendedChange(taskWithClient.task.id, isSuspended))
                        },
                        onToggleTimer = {
                            onEvent(TaskListEvent.OnToggleTimer(taskWithClient.task.id))
                        },
                        onClick = {
                            onEvent(TaskListEvent.OnTaskClick(taskWithClient.task.id))
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskItem(
    taskWithClient: TaskWithClient,
    onStatusChange: (TaskStatus) -> Unit,
    onSuspendedChange: (Boolean) -> Unit,
    onToggleTimer: () -> Unit,
    onClick: () -> Unit
) {
    val task = taskWithClient.task
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            when (it) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onStatusChange(if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE)
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSuspendedChange(!task.isSuspended)
                    false
                }
                else -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val color = when (dismissState.targetValue) {
                SwipeToDismissBoxValue.StartToEnd -> ElectricCyan
                SwipeToDismissBoxValue.EndToStart -> VibrantAmber
                else -> Color.Transparent
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp)
                    .background(color, RoundedCornerShape(8.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd)
                    Alignment.CenterStart else Alignment.CenterEnd
            ) {
                val icon = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd)
                    Icons.Default.Check else Icons.Default.Close
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black
                )
            }
        }
    ) {
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (taskWithClient.isTimerActive) {
                        Modifier.border(1.dp, ElectricCyan, RoundedCornerShape(8.dp))
                    } else Modifier
                ),
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = when {
                    task.status == TaskStatus.DONE -> MkonNeonGreen.copy(alpha = 0.1f)
                    task.isSuspended -> VibrantAmber.copy(alpha = 0.1f)
                    else -> SurfaceVariantDark
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusChip(status = task.status, onClick = {
                    val nextStatus = when (task.status) {
                        TaskStatus.BACKLOG -> TaskStatus.TODO
                        TaskStatus.TODO -> TaskStatus.IN_PROGRESS
                        TaskStatus.IN_PROGRESS -> TaskStatus.REVIEW
                        TaskStatus.REVIEW -> TaskStatus.DONE
                        TaskStatus.DONE -> TaskStatus.TODO
                    }
                    onStatusChange(nextStatus)
                })

                Spacer(modifier = Modifier.width(12.dp))

                // Timer Toggler
                Box(contentAlignment = Alignment.Center) {
                    if (taskWithClient.isTimerActive) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = ElectricCyan,
                            strokeWidth = 2.dp
                        )
                    }
                    IconButton(
                        onClick = onToggleTimer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (taskWithClient.isTimerActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Toggle Timer",
                            tint = if (taskWithClient.isTimerActive) ElectricCyan else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (taskWithClient.clientName != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Text(
                                    text = taskWithClient.clientName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        
                        if (task.isBillable) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = if (taskWithClient.isBilled) ElectricCyan.copy(alpha = 0.2f) else MkonNeonGreen.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Text(
                                    text = if (taskWithClient.isBilled) "✓ BILLED" else "$ BILLABLE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = if (taskWithClient.isBilled) ElectricCyan else MkonNeonGreen
                                )
                            }
                        }
                    }

                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textDecoration = if (task.status == TaskStatus.DONE) TextDecoration.LineThrough else null,
                        color = if (task.status == TaskStatus.DONE) Color.Gray else Color.White
                    )
                    
                    if (taskWithClient.totalDuration > 0L) {
                        val hours = TimeUnit.MILLISECONDS.toHours(taskWithClient.totalDuration)
                        val minutes = TimeUnit.MILLISECONDS.toMinutes(taskWithClient.totalDuration) % 60
                        val seconds = TimeUnit.MILLISECONDS.toSeconds(taskWithClient.totalDuration) % 60
                        val timeStr = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                        
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                color = if (taskWithClient.isTimerActive) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
                
                if (task.status == TaskStatus.DONE) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Completed",
                        tint = MkonNeonGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

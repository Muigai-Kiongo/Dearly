package com.mkon.dearly.features.tasks.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.navigation.AddEditTaskRoute
import com.mkon.dearly.core.navigation.TaskDetailRoute
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class TaskDetailState(
    val task: Task? = null,
    val clientName: String? = null,
    val projectName: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val clientRepository: ClientRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<TaskDetailRoute>()

    val state: StateFlow<TaskDetailState> = flow {
        val task = taskRepository.getTaskById(navArgs.taskId)
        if (task != null) {
            val client = task.clientId?.let { clientRepository.getClientById(it) }
            val project = task.projectId?.let { projectRepository.getProjectById(it) }
            emit(TaskDetailState(task = task, clientName = client?.name, projectName = project?.title, isLoading = false))
        } else {
            emit(TaskDetailState(isLoading = false))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskDetailState()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreenRoot(
    viewModel: TaskDetailViewModel = hiltViewModel(),
    onNavigateToEditTask: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Task Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    state.task?.let { task ->
                        IconButton(onClick = { onNavigateToEditTask(task.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Task")
                        }
                    }
                }
            )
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
            Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = task.title, style = MaterialTheme.typography.headlineMedium)
                
                if (state.clientName != null || state.projectName != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.clientName?.let {
                            SuggestionChip(onClick = {}, label = { Text(it.uppercase()) })
                        }
                        state.projectName?.let {
                            SuggestionChip(onClick = {}, label = { Text(it.uppercase()) })
                        }
                    }
                }

                if (!task.description.isNullOrBlank()) {
                    Text(text = task.description!!, style = MaterialTheme.typography.bodyLarge)
                }

                if (task.deadline != null) {
                    val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(task.deadline!!))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Deadline: $dateStr", color = MaterialTheme.colorScheme.primary)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Completed", color = MaterialTheme.colorScheme.primary)
                    } else if (task.isSuspended) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Suspended",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Suspended", color = MaterialTheme.colorScheme.tertiary)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pending")
                    }
                }
            }
        }
    }
}

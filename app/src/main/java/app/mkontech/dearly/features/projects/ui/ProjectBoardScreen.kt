package app.mkontech.dearly.features.projects.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.domain.model.Project
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.core.navigation.ProjectBoardRoute
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.ui.theme.*
import javax.inject.Inject

data class ProjectBoardState(
    val project: Project? = null,
    val tasks: List<Task> = emptyList(),
    val progress: Int = 0,
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectBoardViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<ProjectBoardRoute>()

    val state: StateFlow<ProjectBoardState> = combine(
        flow { emit(projectRepository.getProjectById(navArgs.projectId)) },
        taskRepository.getAllTasks().map { tasks -> tasks.filter { it.projectId == navArgs.projectId } }
    ) { project, tasks ->
        val progress = if (tasks.isEmpty()) 0 else {
            (tasks.count { it.status == TaskStatus.DONE }.toFloat() / tasks.size * 100).toInt()
        }
        ProjectBoardState(
            project = project,
            tasks = tasks,
            progress = progress,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectBoardState()
    )

    fun onToggleTaskStatus(task: Task) {
        viewModelScope.launch {
            val newStatus = if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE
            taskRepository.updateTaskStatus(task.id, newStatus)
        }
    }
}

@Composable
fun ProjectBoardScreenRoot(
    viewModel: ProjectBoardViewModel = hiltViewModel(),
    onNavigateToAddTask: (Int, Int?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ProjectBoardScreen(
        state = state,
        onToggleTaskStatus = viewModel::onToggleTaskStatus,
        onAddTaskClick = {
            state.project?.let { onNavigateToAddTask(it.id, it.clients.firstOrNull()?.id) }
        },
        onBackClick = onNavigateBack
    )
}

@Composable
fun ProjectBoardScreen(
    state: ProjectBoardState,
    onToggleTaskStatus: (Task) -> Unit,
    onAddTaskClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            DearlyTopAppBar(
                title = state.project?.title ?: "Project Board",
                showBackButton = true,
                onBackClick = onBackClick
            )
        },
        containerColor = ObsidianBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTaskClick,
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Step")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = ElectricCyan)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Header Section with Progress
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = state.project?.title ?: "",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        state.project?.let { project ->
                            if (project.clients.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    project.clients.forEach { client ->
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(SurfaceVariantDark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = client.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = project.clients.joinToString { it.name },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TechGray
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        LinearProgressIndicator(
                            progress = { state.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = ElectricCyan,
                            trackColor = TechGray.copy(alpha = 0.2f),
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "${state.progress}% Complete",
                            color = PureWhite,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Task List
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(state.tasks) { task ->
                            TaskBoardItem(
                                task = task,
                                onToggleStatus = { onToggleTaskStatus(task) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskBoardItem(
    task: Task,
    onToggleStatus: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SurfaceVariantDark,
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Medium
                )
                if (!task.description.isNullOrBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TechGray,
                        maxLines = 1
                    )
                }
            }
            
            Checkbox(
                checked = task.status == TaskStatus.DONE,
                onCheckedChange = { onToggleStatus() },
                colors = CheckboxDefaults.colors(
                    checkedColor = ElectricCyan,
                    uncheckedColor = TechGray,
                    checkmarkColor = ObsidianBlack
                )
            )
        }
    }
}

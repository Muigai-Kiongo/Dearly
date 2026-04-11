package com.mkon.dearly.features.projects.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.navigation.ProjectDetailRoute
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectDetailState(
    val project: Project? = null,
    val tasks: List<Task> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<ProjectDetailRoute>()

    val state: StateFlow<ProjectDetailState> = combine(
        flow { emit(projectRepository.getProjectById(navArgs.projectId)) },
        taskRepository.getAllTasks().map { tasks -> tasks.filter { it.projectId == navArgs.projectId } }
    ) { project, tasks ->
        ProjectDetailState(project = project, tasks = tasks, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectDetailState()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreenRoot(
    viewModel: ProjectDetailViewModel = hiltViewModel(),
    onNavigateToEditProject: (Int) -> Unit,
    onNavigateToAddTask: (Int, Int?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.project?.title ?: "Project Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    state.project?.let { project ->
                        IconButton(onClick = { onNavigateToEditProject(project.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Project")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            state.project?.let { project ->
                FloatingActionButton(onClick = { onNavigateToAddTask(project.id, project.clientId) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                Text("Tasks in this project:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (state.tasks.isEmpty()) {
                    Text("No tasks yet.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.tasks) { task ->
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = task.isCompleted, onCheckedChange = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(task.title)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

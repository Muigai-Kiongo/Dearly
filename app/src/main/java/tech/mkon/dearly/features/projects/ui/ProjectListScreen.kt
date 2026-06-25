package tech.mkon.dearly.features.projects.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.core.domain.model.Project
import tech.mkon.dearly.ui.theme.ElectricCyan
import tech.mkon.dearly.ui.theme.ObsidianBlack
import tech.mkon.dearly.ui.theme.PureWhite
import tech.mkon.dearly.ui.theme.SurfaceVariantDark
import tech.mkon.dearly.ui.theme.TechGray
import tech.mkon.dearly.features.projects.domain.ProjectRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectWithStats(
    val project: Project,
    val completedTasks: Int,
    val totalTasks: Int
)

data class ProjectListState(
    val projects: List<ProjectWithStats> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectListViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    val state: StateFlow<ProjectListState> = combine(
        projectRepository.getAllProjects(),
        taskRepository.getAllTasks()
    ) { projects, tasks ->
        val projectsWithStats = projects.map { project ->
            val projectTasks = tasks.filter { it.projectId == project.id }
            ProjectWithStats(
                project = project,
                completedTasks = projectTasks.count { it.isCompleted },
                totalTasks = projectTasks.size
            )
        }
        ProjectListState(projects = projectsWithStats, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectListState()
    )

    fun deleteProject(project: Project) {
        viewModelScope.launch { projectRepository.deleteProject(project) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreenRoot(
    viewModel: ProjectListViewModel = hiltViewModel(),
    onNavigateToAddProject: () -> Unit,
    onNavigateToProjectDetail: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "PROJECTS"
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddProject,
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Project") }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else if (state.projects.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No projects yet.", color = tech.mkon.dearly.ui.theme.TechGray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 16.dp,
                    bottom = padding.calculateBottomPadding() + 80.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.projects, key = { it.project.id }) { item ->
                    val project = item.project
                    val progress = if (item.totalTasks > 0) {
                        item.completedTasks.toFloat() / item.totalTasks
                    } else 0f

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onNavigateToProjectDetail(project.id) },
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = SurfaceVariantDark
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = project.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.completedTasks}/${item.totalTasks} Tasks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TechGray
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = ElectricCyan,
                                trackColor = TechGray.copy(alpha = 0.2f),
                            )
                        }
                    }
                }
            }
        }
    }
}

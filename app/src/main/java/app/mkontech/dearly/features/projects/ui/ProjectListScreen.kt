package app.mkontech.dearly.features.projects.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import app.mkontech.dearly.core.domain.model.Project
import app.mkontech.dearly.ui.theme.ElectricCyan
import app.mkontech.dearly.ui.theme.ObsidianBlack
import app.mkontech.dearly.ui.theme.PureWhite
import app.mkontech.dearly.ui.theme.SurfaceVariantDark
import app.mkontech.dearly.ui.theme.TechGray
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectWithStats(
    val project: Project,
    val completedTasks: Int,
    val totalTasks: Int
)

enum class ProjectFilter(val label: String) { ALL("All"), CLIENT("Client"), PERSONAL("Personal"), DONE("Finished") }

data class ProjectListState(
    val projects: List<ProjectWithStats> = emptyList(),
    val total: Int = 0,
    val active: Int = 0,
    val overdue: Int = 0,
    val filter: ProjectFilter = ProjectFilter.ALL,
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectListViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val filter = MutableStateFlow(ProjectFilter.ALL)
    fun setFilter(f: ProjectFilter) { filter.value = f }

    val state: StateFlow<ProjectListState> = combine(
        projectRepository.getAllProjects(),
        taskRepository.getAllTasks(),
        filter
    ) { projects, tasks, f ->
        val projectsWithStats = projects.map { project ->
            val projectTasks = tasks.filter { it.projectId == project.id }
            ProjectWithStats(
                project = project,
                completedTasks = projectTasks.count { it.isCompleted },
                totalTasks = projectTasks.size
            )
        }
        val now = System.currentTimeMillis()
        fun done(p: ProjectWithStats) = p.totalTasks > 0 && p.completedTasks == p.totalTasks
        ProjectListState(
            projects = projectsWithStats.filter {
                when (f) {
                    ProjectFilter.ALL -> true
                    ProjectFilter.CLIENT -> it.project.clients.isNotEmpty()
                    ProjectFilter.PERSONAL -> it.project.clients.isEmpty()
                    ProjectFilter.DONE -> done(it)
                }
            }.sortedWith(compareBy<ProjectWithStats> { done(it) }.thenBy { it.project.deadline ?: Long.MAX_VALUE }),
            total = projects.size,
            active = projectsWithStats.count { !done(it) },
            overdue = projectsWithStats.count { !done(it) && (it.project.deadline ?: Long.MAX_VALUE) < now },
            filter = f,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectListState()
    )

    fun deleteProject(project: Project) {
        viewModelScope.launch { projectRepository.deleteProject(project) }
    }
}

@Composable
fun ProjectListScreenRoot(
    viewModel: ProjectListViewModel = hiltViewModel(),
    onNavigateToAddProject: () -> Unit,
    onNavigateToProjectDetail: (Int) -> Unit,
    onNavigateToEditProject: (Int) -> Unit,
    onNavigateToAddTask: (projectId: Int, clientId: Int?) -> Unit,
    onNavigateToBoard: (Int) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Project?>(null) }

    pendingDelete?.let { p ->
        ConfirmDeleteDialog(
            title = "Delete ${p.title}?",
            message = "The project and its tasks and payment plan are removed. This can't be undone.",
            onConfirm = { viewModel.deleteProject(p) },
            onDismiss = { pendingDelete = null }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = { DearlyTopAppBar(title = "Projects", showAmountsToggle = true) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddProject,
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack,
                icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                text = { Text("New project") }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                HeroHeader(
                    title = "${state.active} active project${if (state.active == 1) "" else "s"}",
                    subtitle = "${state.total} in total",
                    stats = listOf(
                        HeroStat("Active", state.active.toString(), Icons.Default.RocketLaunch),
                        HeroStat("Overdue", state.overdue.toString(), Icons.Default.Alarm, MkonDanger),
                        HeroStat("Finished", (state.total - state.active).toString(), Icons.Default.TaskAlt, MkonNeonGreen)
                    ),
                    modifier = Modifier.padding(16.dp),
                    accent = Color(0xFF7C4DFF)
                )
            }
            item {
                FilterChipRow(ProjectFilter.entries, state.filter, { it.label }, viewModel::setFilter, Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(8.dp))
            }
            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) }
                }
                state.projects.isEmpty() -> item {
                    if (state.total == 0) EmptyState(
                        Icons.Default.FolderOpen, "No projects yet",
                        "Group tasks into projects, for a client or just for yourself.",
                        "New project", onAction = onNavigateToAddProject
                    ) else EmptyState(Icons.Default.FilterAltOff, "Nothing here", "No projects match this filter.")
                }
                else -> items(state.projects, key = { it.project.id }) { item ->
                    val project = item.project
                    val progress = if (item.totalTasks > 0) item.completedTasks.toFloat() / item.totalTasks else 0f
                    val finished = item.totalTasks > 0 && item.completedTasks == item.totalTasks
                    val overdue = !finished && (project.deadline ?: Long.MAX_VALUE) < System.currentTimeMillis()
                    val personal = project.clients.isEmpty()
                    val firstClientId = project.clients.firstOrNull()?.id
                    SwipeActions(onEdit = { onNavigateToEditProject(project.id) }, onDelete = { pendingDelete = project }) {
                        ItemRow(
                            title = project.title,
                            subtitle = if (personal) "Personal" else project.clients.joinToString { it.name },
                            leading = {
                                ProgressRing(progress, 46.dp, color = if (finished) MkonNeonGreen else if (overdue) MkonDanger else ElectricCyan)
                            },
                            meta = {
                                MetaText(Icons.Default.Checklist, "${item.completedTasks}/${item.totalTasks}")
                                project.deadline?.let {
                                    StatusPill(shortDate(it), if (overdue) MkonDanger else TechGray, Icons.Default.Flag)
                                }
                                project.totalFixedPrice?.let { StatusPill(money(it, 0), MkonNeonGreen) }
                                if (personal) StatusPill("Personal", Color(0xFF7C4DFF), Icons.Default.Person)
                            },
                            trailing = {
                                if (!personal) AvatarStack(project.clients.map { it.name }, 22.dp, 2)
                                Spacer(Modifier.width(6.dp))
                                QuickIconButton(Icons.Default.AddTask, "Add task to ${project.title}") {
                                    onNavigateToAddTask(project.id, firstClientId)
                                }
                            },
                            menu = listOf(
                                MenuAction("Add task", Icons.Default.AddTask) { onNavigateToAddTask(project.id, firstClientId) },
                                MenuAction("Open board", Icons.Default.ViewKanban) { onNavigateToBoard(project.id) },
                                editAction { onNavigateToEditProject(project.id) },
                                deleteAction { pendingDelete = project }
                            ),
                            onClick = { onNavigateToProjectDetail(project.id) }
                        )
                    }
                }
            }
        }
    }
}

private fun shortDate(millis: Long): String {
    val f = SimpleDateFormat("d MMM", Locale.getDefault())
    if (millis % 86_400_000L == 0L) f.timeZone = TimeZone.getTimeZone("UTC")
    return f.format(Date(millis))
}

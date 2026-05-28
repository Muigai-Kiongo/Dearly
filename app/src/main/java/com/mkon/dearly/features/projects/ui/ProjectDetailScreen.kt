package com.mkon.dearly.features.projects.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mkon.dearly.core.domain.model.PaymentMilestone
import com.mkon.dearly.core.domain.model.PaymentStatus
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.navigation.ProjectDetailRoute
import com.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import com.mkon.dearly.features.tasks.domain.TaskRepository
import com.mkon.dearly.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class ProjectDetailState(
    val project: Project? = null,
    val tasks: List<Task> = emptyList(),
    val paymentMilestones: List<PaymentMilestone> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val paymentRepository: PaymentMilestoneRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<ProjectDetailRoute>()

    val state: StateFlow<ProjectDetailState> = combine(
        flow { emit(projectRepository.getProjectById(navArgs.projectId)) },
        taskRepository.getAllTasks().map { tasks -> tasks.filter { it.projectId == navArgs.projectId } },
        paymentRepository.getMilestonesForProject(navArgs.projectId)
    ) { project, tasks, payments ->
        ProjectDetailState(
            project = project,
            tasks = tasks,
            paymentMilestones = payments,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectDetailState()
    )

    fun onTogglePaymentStatus(milestone: PaymentMilestone) {
        viewModelScope.launch {
            val newStatus = if (milestone.status == PaymentStatus.PAID) PaymentStatus.PENDING else PaymentStatus.PAID
            paymentRepository.updateMilestoneStatus(milestone.id, newStatus)
        }
    }

    fun addMilestone(title: String, amount: Double, dueDate: Long) {
        viewModelScope.launch {
            state.value.project?.let { project ->
                paymentRepository.addMilestone(
                    PaymentMilestone(
                        projectId = project.id,
                        clientId = project.clientId,
                        title = title,
                        amount = amount,
                        dueDate = dueDate,
                        status = PaymentStatus.PENDING
                    )
                )
            }
        }
    }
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
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    Text("Tasks", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.tasks.isEmpty()) {
                        Text("No tasks yet.", color = TechGray)
                    }
                }

                items(state.tasks) { task ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = SurfaceVariantDark)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = task.isCompleted, onCheckedChange = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(task.title, color = PureWhite)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Payment Plan", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        var showAddPaymentDialog by remember { mutableStateOf(false) }
                        IconButton(onClick = { showAddPaymentDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add Payment", tint = ElectricCyan)
                        }

                        if (showAddPaymentDialog) {
                            AddPaymentDialog(
                                onDismiss = { showAddPaymentDialog = false },
                                onConfirm = { title, amount, dueDate ->
                                    viewModel.addMilestone(title, amount, dueDate)
                                    showAddPaymentDialog = false
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.paymentMilestones.isEmpty()) {
                        Text("No payment milestones defined.", color = TechGray)
                    }
                }

                items(state.paymentMilestones) { milestone ->
                    PaymentMilestoneItem(
                        milestone = milestone,
                        onToggleStatus = { viewModel.onTogglePaymentStatus(milestone) }
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentMilestoneItem(
    milestone: PaymentMilestone,
    onToggleStatus: () -> Unit
) {
    val statusColor = when (milestone.status) {
        PaymentStatus.PAID -> Color(0xFF00FF66)
        PaymentStatus.PARTIALLY_PAID -> ElectricCyan
        PaymentStatus.PENDING -> if (milestone.dueDate < System.currentTimeMillis()) Color(0xFFFF4C4C) else Color(0xFFFFB300)
        PaymentStatus.OVERDUE -> Color(0xFFFF4C4C)
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = SurfaceVariantDark)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(milestone.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text(
                    "Due: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(milestone.dueDate))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TechGray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "$${milestone.amount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    onClick = onToggleStatus,
                    color = statusColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        milestone.status.name,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
fun AddPaymentDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(System.currentTimeMillis()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Payment Milestone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount") })
                // Simple date selection placeholder
                Text("Due Date: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(dueDate))}")
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, amount.toDoubleOrNull() ?: 0.0, dueDate) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

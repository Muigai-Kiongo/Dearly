package tech.mkon.dearly.features.projects.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import tech.mkon.dearly.core.domain.model.PaymentMilestone
import tech.mkon.dearly.core.domain.model.PaymentStatus
import tech.mkon.dearly.core.domain.model.Project
import tech.mkon.dearly.core.domain.model.RepeatFrequency
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.navigation.ProjectDetailRoute
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.features.payments.domain.PaymentMilestoneRepository
import tech.mkon.dearly.features.projects.domain.ProjectRepository
import tech.mkon.dearly.features.tasks.domain.TaskRepository
import tech.mkon.dearly.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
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

    fun addMilestonesToClients(title: String, amount: Double, dueDate: Long, clientIds: List<Int>, isRecurring: Boolean = false, frequency: RepeatFrequency = RepeatFrequency.NONE) {
        viewModelScope.launch {
            state.value.project?.let { project ->
                clientIds.forEach { clientId ->
                    paymentRepository.addMilestone(
                        PaymentMilestone(
                            projectId = project.id,
                            clientId = clientId,
                            title = title,
                            amount = amount,
                            dueDate = dueDate,
                            status = PaymentStatus.PENDING,
                            isRecurring = isRecurring,
                            repeatFrequency = frequency
                        )
                    )
                }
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
    onNavigateToProjectBoard: (Int) -> Unit,
    onNavigateToSprintBoard: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = state.project?.title ?: "PROJECT DETAILS",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    state.project?.let { project ->
                        TextButton(onClick = onNavigateToSprintBoard) {
                            Text("SPRINT", color = ElectricCyan)
                        }
                        TextButton(onClick = { onNavigateToProjectBoard(project.id) }) {
                            Text("BOARD", color = ElectricCyan)
                        }
                        IconButton(onClick = { onNavigateToEditProject(project.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Project")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            state.project?.let { project ->
                FloatingActionButton(
                    onClick = { onNavigateToAddTask(project.id, project.clients.firstOrNull()?.id) },
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBlack
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 16.dp,
                    bottom = padding.calculateBottomPadding() + 80.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    state.project?.let { project ->
                        Column {
                            Text(
                                text = project.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            if (project.clients.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    project.clients.forEach { client ->
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(SurfaceVariantDark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = client.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.bodyMedium,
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
                    }
                }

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
                                clients = state.project?.clients ?: emptyList(),
                                onDismiss = { showAddPaymentDialog = false },
                                onConfirm = { title, amount, dueDate, clientIds, isRecurring, frequency ->
                                    viewModel.addMilestonesToClients(title, amount, dueDate, clientIds, isRecurring, frequency)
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
        PaymentStatus.PAID -> MkonNeonGreen
        PaymentStatus.PARTIALLY_PAID -> ElectricCyan
        PaymentStatus.PENDING -> if (milestone.dueDate < System.currentTimeMillis()) MkonErrorRed else VibrantAmber
        PaymentStatus.OVERDUE -> MkonErrorRed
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
                val amountText = try {
                    NumberFormat.getCurrencyInstance(Locale("en", "KE")).format(milestone.amount).replace("KES", "KSh")
                } catch (e: Exception) {
                    "KSh ${String.format(Locale.getDefault(), "%.2f", milestone.amount)}"
                }
                
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                if (milestone.paidAmount > 0) {
                    val paidText = try {
                        NumberFormat.getCurrencyInstance(Locale("en", "KE")).format(milestone.paidAmount).replace("KES", "KSh")
                    } catch (e: Exception) {
                        "Paid: KSh ${String.format(Locale.getDefault(), "%.2f", milestone.paidAmount)}"
                    }
                    val balanceText = try {
                        NumberFormat.getCurrencyInstance(Locale("en", "KE")).format(milestone.balance).replace("KES", "KSh")
                    } catch (e: Exception) {
                        "Bal: KSh ${String.format(Locale.getDefault(), "%.2f", milestone.balance)}"
                    }

                    Text(
                        text = paidText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MkonNeonGreen
                    )
                    Text(
                        text = "Bal: $balanceText",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddPaymentDialog(
    clients: List<tech.mkon.dearly.core.domain.model.Client>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Long, List<Int>, Boolean, RepeatFrequency) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedClientIds by remember { mutableStateOf(setOf<Int>()) }
    var isRecurring by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf(RepeatFrequency.MONTHLY) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = ElectricCyan,
        textContentColor = PureWhite,
        title = {
            Text(
                "NEW MILESTONE",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Milestone Title") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray,
                        focusedLabelColor = ElectricCyan,
                        cursorColor = ElectricCyan
                    )
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) amount = it },
                    label = { Text("Amount (KSh)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray,
                        focusedLabelColor = ElectricCyan
                    )
                )

                Column {
                    Text(
                        "BILL TO (MULTI-SELECT)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TechGray,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (clients.isEmpty()) {
                        Text("No clients linked to project", color = Color.Red, style = MaterialTheme.typography.bodySmall)
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            clients.forEach { client ->
                                val isSelected = selectedClientIds.contains(client.id)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedClientIds = if (isSelected) {
                                            selectedClientIds - client.id
                                        } else {
                                            selectedClientIds + client.id
                                        }
                                    },
                                    label = { Text(client.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                        selectedLabelColor = ElectricCyan,
                                        labelColor = TechGray
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        selectedBorderColor = ElectricCyan,
                                        borderColor = TechGray
                                    )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "DUE DATE",
                            style = MaterialTheme.typography.labelLarge,
                            color = TechGray,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(datePickerState.selectedDateMillis ?: System.currentTimeMillis())),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite
                        )
                    }
                    TextButton(onClick = { showDatePicker = true }) {
                        Text("CHANGE", color = ElectricCyan)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it },
                        colors = CheckboxDefaults.colors(checkedColor = ElectricCyan)
                    )
                    Text("Recurring Payment", color = PureWhite)
                }

                if (isRecurring) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RepeatFrequency.entries.filter { it != RepeatFrequency.NONE }.forEach { freq ->
                            FilterChip(
                                selected = frequency == freq,
                                onClick = { frequency = freq },
                                label = { Text(freq.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MkonNeonGreen.copy(alpha = 0.2f),
                                    selectedLabelColor = MkonNeonGreen
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = frequency == freq,
                                    selectedBorderColor = MkonNeonGreen,
                                    borderColor = TechGray
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        title,
                        amount.toDoubleOrNull() ?: 0.0,
                        datePickerState.selectedDateMillis ?: System.currentTimeMillis(),
                        selectedClientIds.toList(),
                        isRecurring,
                        if (isRecurring) frequency else RepeatFrequency.NONE
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                enabled = title.isNotBlank() && amount.isNotBlank() && selectedClientIds.isNotEmpty()
            ) {
                Text("ADD MILESTONE", color = ObsidianBlack, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TechGray)
            }
        }
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("OK", color = ElectricCyan)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

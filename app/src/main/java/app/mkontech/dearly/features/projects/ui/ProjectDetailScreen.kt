package app.mkontech.dearly.features.projects.ui

import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.domain.model.TaskStatus
import androidx.compose.material.icons.filled.*
import java.util.Date
import java.util.Locale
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
import app.mkontech.dearly.core.domain.model.PaymentMilestone
import app.mkontech.dearly.core.domain.model.PaymentStatus
import app.mkontech.dearly.core.domain.model.Project
import app.mkontech.dearly.core.domain.model.RepeatFrequency
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.navigation.ProjectDetailRoute
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.features.payments.domain.PaymentMilestoneRepository
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.ui.theme.*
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

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            projectRepository.getProjectById(navArgs.projectId)?.let { projectRepository.deleteProject(it) }
            onDeleted()
        }
    }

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

    fun toggleTaskDone(task: Task) {
        viewModelScope.launch {
            taskRepository.updateTaskStatus(task.id, if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE)
        }
    }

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
    onNavigateBack: () -> Unit,
    onNavigateToTask: (Int) -> Unit = {},
    onNavigateToClient: (Int) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var showAddPayment by remember { mutableStateOf(false) }
    var taskFilter by remember { mutableStateOf("Open") }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete ${state.project?.title ?: "project"}?",
            message = "The project, its tasks and its payment plan are removed. This can't be undone.",
            onConfirm = { viewModel.delete(onNavigateBack) },
            onDismiss = { confirmDelete = false }
        )
    }
    if (showAddPayment) {
        AddPaymentDialog(
            clients = state.project?.clients ?: emptyList(),
            onDismiss = { showAddPayment = false },
            onConfirm = { title, amount, dueDate, clientIds, isRecurring, frequency ->
                viewModel.addMilestonesToClients(title, amount, dueDate, clientIds, isRecurring, frequency)
                showAddPayment = false
            }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "Project",
                showAmountsToggle = true,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    state.project?.let { project ->
                        IconButton(onClick = { onNavigateToEditProject(project.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit project")
                        }
                        OverflowMenuButton(listOf(
                            MenuAction("Sprint board", Icons.Default.ViewKanban) { onNavigateToSprintBoard() },
                            deleteAction { confirmDelete = true }
                        ))
                    }
                }
            )
        }
    ) { padding ->
        val project = state.project
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
            project == null -> EmptyState(Icons.Default.SearchOff, "Project not found", "It may have been deleted.", modifier = Modifier.padding(padding))
            else -> {
                val now = System.currentTimeMillis()
                val done = state.tasks.count { it.status == TaskStatus.DONE }
                val progress = if (state.tasks.isEmpty()) project.progressPercentage / 100f else done / state.tasks.size.toFloat()
                val overdue = project.deadline != null && project.deadline < now && progress < 1f
                val daysLeft = project.deadline?.let { ((it - now) / 86_400_000L).toInt() }
                val billed = state.paymentMilestones.sumOf { it.amount }
                val received = state.paymentMilestones.sumOf { it.paidAmount }
                val personal = project.clients.isEmpty()
                val dayFmt = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }
                val shown = when (taskFilter) {
                    "Open" -> state.tasks.filter { it.status != TaskStatus.DONE }
                    "Done" -> state.tasks.filter { it.status == TaskStatus.DONE }
                    else -> state.tasks
                }.sortedBy { it.deadline ?: Long.MAX_VALUE }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        HeroHeader(
                            title = project.title,
                            subtitle = if (personal) "Personal project" else project.clients.joinToString { it.name },
                            accent = if (overdue) MkonDanger else ElectricCyan,
                            leading = {
                                ProgressRing(progress, 60.dp, if (progress >= 1f) MkonSuccess else ElectricCyan, 6.dp, "${(progress * 100).toInt()}%")
                            },
                            badges = {
                                when {
                                    progress >= 1f -> StatusPill("Complete", MkonSuccess, Icons.Default.CheckCircle)
                                    overdue -> StatusPill("Overdue", MkonDanger, Icons.Default.Warning)
                                    daysLeft != null -> StatusPill("$daysLeft days left", VibrantAmber, Icons.Default.Schedule)
                                    else -> StatusPill("Active", ElectricCyan)
                                }
                                if (personal) StatusPill("Personal", Color(0xFF7C4DFF))
                                else AvatarStack(project.clients.map { it.name })
                            },
                            stats = listOf(
                                HeroStat("Tasks done", "$done/${state.tasks.size}", Icons.Default.TaskAlt, MkonSuccess),
                                HeroStat("Budget", project.totalFixedPrice?.let { money(it) } ?: "—", Icons.Default.AccountBalanceWallet, VibrantAmber),
                                HeroStat("Received", money(received), Icons.Default.Payments, ElectricCyan)
                            )
                        )
                    }

                    item {
                        QuickActionBar {
                            QuickAction(Icons.Default.AddTask, "Add task") { onNavigateToAddTask(project.id, project.clients.firstOrNull()?.id) }
                            QuickAction(Icons.Default.ViewKanban, "Board", Color(0xFF7C4DFF)) { onNavigateToProjectBoard(project.id) }
                            QuickAction(Icons.Default.Payments, "Payment", MkonSuccess, enabled = !personal) { showAddPayment = true }
                            QuickAction(Icons.Default.Edit, "Edit", VibrantAmber) { onNavigateToEditProject(project.id) }
                        }
                    }

                    item {
                        DetailSection("Overview") {
                            InfoLine(Icons.Default.Flag, "Deadline", project.deadline?.let { dayFmt.format(Date(it)) } ?: "No deadline",
                                tint = if (overdue) MkonDanger else MkonSuccess, valueColor = if (overdue) MkonDanger else PureWhite)
                            InfoLine(Icons.Default.AccountBalanceWallet, "Budget", project.totalFixedPrice?.let { money(it) } ?: "Not set", tint = VibrantAmber)
                            if (!personal) {
                                InfoLine(Icons.Default.ReceiptLong, "Payment plan", "${money(received)} of ${money(billed)} received", tint = ElectricCyan, showDivider = false)
                            } else {
                                InfoLine(Icons.Default.Person, "Type", "Personal — no client billing", tint = Color(0xFF7C4DFF), showDivider = false)
                            }
                        }
                    }

                    if (!personal) {
                        item {
                            DetailSection("Clients") {
                                project.clients.forEachIndexed { i, c ->
                                    ItemRow(
                                        title = c.name,
                                        subtitle = c.contactPhone ?: c.email,
                                        leading = { Avatar(c.name, 40.dp) },
                                        trailing = { Icon(Icons.Default.ChevronRight, null, tint = TechGray) },
                                        onClick = { onNavigateToClient(c.id) },
                                        showDivider = i < project.clients.lastIndex
                                    )
                                }
                            }
                        }
                    }

                    item {
                        DetailSection("Tasks", trailing = {
                            FilterChipRow(listOf("Open", "Done", "All"), taskFilter, { it }, { taskFilter = it })
                        }) {
                            if (shown.isEmpty()) SectionEmpty(if (state.tasks.isEmpty()) "No tasks yet. Tap Add task to start." else "Nothing here.")
                            shown.forEachIndexed { i, t ->
                                val isDone = t.status == TaskStatus.DONE
                                val late = !isDone && t.deadline != null && t.deadline < now
                                ItemRow(
                                    title = t.title,
                                    subtitle = t.deadline?.let { (if (late) "Overdue · " else "Due ") + dayFmt.format(Date(it)) },
                                    titleColor = if (isDone) TechGray else PureWhite,
                                    leading = {
                                        IconButton(onClick = { viewModel.toggleTaskDone(t) }, modifier = Modifier.size(36.dp)) {
                                            Icon(if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = if (isDone) "Mark not done" else "Mark done",
                                                tint = if (isDone) MkonSuccess else if (late) MkonDanger else TechGray)
                                        }
                                    },
                                    trailing = { if (t.isSuspended) StatusPill("Paused", MkonDanger) },
                                    onClick = { onNavigateToTask(t.id) },
                                    showDivider = i < shown.lastIndex
                                )
                            }
                        }
                    }

                    if (!personal) {
                        item {
                            DetailSection("Payment plan", trailing = {
                                TextButton(onClick = { showAddPayment = true }) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Text(" Add") }
                            }) {
                                if (state.paymentMilestones.isEmpty()) {
                                    SectionEmpty("No milestones yet. Split the budget into payments clients can track.")
                                } else {
                                    val names = project.clients.associate { it.id to it.name }
                                    val cols = listOf(TableColumn("Milestone", 1.4f), TableColumn("Client", 1f), TableColumn("Amount", 1f, alignEnd = true))
                                    TableHeader(cols)
                                    state.paymentMilestones.sortedBy { it.dueDate }.forEachIndexed { i, m ->
                                        val paid = m.status == PaymentStatus.PAID
                                        TableRow(cols, i, onClick = { viewModel.onTogglePaymentStatus(m) }) { c ->
                                            when (c) {
                                                0 -> CellText(m.title)
                                                1 -> CellText(names[m.clientId] ?: "—", TechGray)
                                                else -> CellText(if (paid) "✓ " + money(m.amount) else money(m.amount),
                                                    if (paid) MkonSuccess else if (m.dueDate < now) MkonDanger else PureWhite, bold = true)
                                            }
                                        }
                                    }
                                    Text("Tap a row to mark it paid or unpaid", color = TechGray,
                                        style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(12.dp))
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
                val amountText = money(milestone.amount)
                
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                if (milestone.paidAmount > 0) {
                    val paidText = "Paid: ${money(milestone.paidAmount)}"
                    val balanceText = money(milestone.balance)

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
    clients: List<app.mkontech.dearly.core.domain.model.Client>,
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

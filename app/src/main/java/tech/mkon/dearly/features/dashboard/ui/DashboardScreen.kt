package tech.mkon.dearly.features.dashboard.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.domain.model.PaymentMilestone
import tech.mkon.dearly.core.domain.model.PaymentStatus
import tech.mkon.dearly.core.domain.model.Project
import tech.mkon.dearly.core.domain.model.Sprint
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.domain.model.TaskStatus
import tech.mkon.dearly.features.time_tracking.service.TimeTrackerService
import tech.mkon.dearly.ui.theme.ElectricCyan
import tech.mkon.dearly.ui.theme.ObsidianBlack
import tech.mkon.dearly.ui.theme.PureWhite
import tech.mkon.dearly.ui.theme.SurfaceDark
import tech.mkon.dearly.ui.theme.SurfaceVariantDark
import tech.mkon.dearly.ui.theme.TechGray
import tech.mkon.dearly.ui.theme.MkonSuccess
import tech.mkon.dearly.ui.theme.MkonDanger
import tech.mkon.dearly.ui.theme.MkonWarning
import tech.mkon.dearly.ui.theme.MkonNeonGreen
import tech.mkon.dearly.ui.theme.MkonErrorRed
import tech.mkon.dearly.ui.theme.VibrantAmber
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.*

@Composable
fun DashboardScreenRoot(
    onNavigateToProjectDetail: (Int) -> Unit,
    onNavigateToAddProject: () -> Unit,
    onNavigateToAddTask: () -> Unit,
    onNavigateToTaskDetail: (Int) -> Unit,
    onNavigateToEventDetail: (Int) -> Unit,
    onNavigateToImport: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    DashboardScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                is DashboardEvent.OnProjectClick -> onNavigateToProjectDetail(event.projectId)
                is DashboardEvent.OnEventClick -> onNavigateToEventDetail(event.eventId)
                is DashboardEvent.OnTaskClick -> onNavigateToTaskDetail(event.taskId)
                else -> viewModel.onEvent(event)
            }
        },
        onNavigateToAddProject = onNavigateToAddProject,
        onNavigateToAddTask = onNavigateToAddTask,
        onNavigateToImport = onNavigateToImport,
        onNavigateToTaskDetail = onNavigateToTaskDetail
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    onEvent: (DashboardEvent) -> Unit,
    onNavigateToAddProject: () -> Unit,
    onNavigateToAddTask: () -> Unit,
    onNavigateToImport: () -> Unit,
    onNavigateToTaskDetail: (Int) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { onEvent(DashboardEvent.OnExportData(it)) }
    }

    LaunchedEffect(state.exportSuccess) {
        if (state.exportSuccess) {
            snackbarHostState.showSnackbar(
                message = "Data exported successfully",
                duration = SnackbarDuration.Short
            )
            onEvent(DashboardEvent.OnExportSuccessDismissed)
        }
    }

    Scaffold(
        snackbarHost = { 
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    containerColor = MkonSuccess,
                    contentColor = ObsidianBlack,
                    snackbarData = data
                )
            }
        },
        containerColor = ObsidianBlack,
        topBar = {
            var showMenu by remember { mutableStateOf(false) }
            DearlyTopAppBar(
                title = "DASHBOARD",
                actions = {
                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = ElectricCyan)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(SurfaceVariantDark)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export Data", color = PureWhite) },
                            onClick = {
                                showMenu = false
                                exportLauncher.launch("dearly_backup_${System.currentTimeMillis()}.csv")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Import Data", color = PureWhite) },
                            onClick = {
                                showMenu = false
                                onNavigateToImport()
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                SmallFloatingActionButton(
                    onClick = onNavigateToAddProject,
                    containerColor = SurfaceVariantDark,
                    contentColor = ElectricCyan,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = "Add Project")
                }
                FloatingActionButton(
                    onClick = onNavigateToAddTask,
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBlack,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item {
                WelcomeHeader()

                Spacer(modifier = Modifier.height(16.dp))

                CalendarHeader(
                    selectedDate = state.selectedDate,
                    onDateSelected = { onEvent(DashboardEvent.OnDateSelected(it)) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                DashboardGlobalMetrics(
                    totalPending = state.totalPendingAmount,
                    totalPaid = state.totalPaidAmount
                )

                Spacer(modifier = Modifier.height(16.dp))

                DashboardQuickActions(
                    onNewProject = onNavigateToAddProject,
                    onNewClient = { /* TODO */ },
                    onNewInvoice = { /* TODO */ }
                )

                Spacer(modifier = Modifier.height(24.dp))

                state.activeSprint?.let { sprint ->
                    SprintProgressHeader(sprint = sprint, tasks = state.tasks)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                FinancialPipelineSummary(
                    totalPending = state.totalPendingAmount,
                    totalPaid = state.totalPaidAmount,
                    totalBalance = state.totalBalanceAmount,
                    upcomingPayments = state.upcomingPayments
                )

                Spacer(modifier = Modifier.height(24.dp))

                UrgentTasksSection(
                    tasks = state.urgentTasks,
                    onTaskClick = { onNavigateToTaskDetail(it.id) },
                    activeTaskId = state.activeTaskId,
                    elapsedSeconds = state.elapsedSeconds,
                    onToggleTimer = { taskId, isTracking ->
                        val intent = Intent(context, TimeTrackerService::class.java).apply {
                            action = if (isTracking) TimeTrackerService.ACTION_STOP else TimeTrackerService.ACTION_START
                            putExtra(TimeTrackerService.EXTRA_TASK_ID, taskId)
                        }
                        context.startService(intent)
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (state.selectedDate == LocalDate.now()) "Today's Agenda" 
                           else "Agenda for ${state.selectedDate.dayOfMonth} ${state.selectedDate.month.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (state.isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF00F0FF))
                    }
                }
            } else if (state.projects.isEmpty() && state.dailyAgenda.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                "No deadlines or events for this day",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            } else {
                if (state.dailyAgenda.isNotEmpty()) {
                    item {
                        Text(
                            "Agenda",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF00F0FF),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                        )
                    }
                    items(state.dailyAgenda) { item ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            when (item) {
                                is AgendaItem.TaskItem -> {
                                    TaskAgendaItem(
                                        task = item.task,
                                        isTracking = item.isTracking,
                                        elapsedSeconds = item.elapsedSeconds,
                                        onStatusChange = { newStatus ->
                                            onEvent(DashboardEvent.OnTaskStatusChange(item.task.id, newStatus))
                                        },
                                        onToggleTimer = { taskId, isTracking ->
                                            val intent = Intent(context, TimeTrackerService::class.java).apply {
                                                action = if (isTracking) TimeTrackerService.ACTION_STOP else TimeTrackerService.ACTION_START
                                                putExtra(TimeTrackerService.EXTRA_TASK_ID, taskId)
                                            }
                                            context.startService(intent)
                                        },
                                        onClick = { onNavigateToTaskDetail(item.task.id) }
                                    )
                                }
                                is AgendaItem.EventItem -> {
                                    EventAgendaItem(
                                        event = item.event,
                                        onClick = { onEvent(DashboardEvent.OnEventClick(item.event.id)) }
                                    )
                                }
                                is AgendaItem.PaymentItem -> {
                                    PaymentAgendaItem(
                                        milestone = item.milestone
                                    )
                                }
                                is AgendaItem.TaskDeadlineItem -> {
                                    TaskDeadlineAgendaItem(
                                        task = item.task,
                                        onStatusChange = { onEvent(DashboardEvent.OnTaskStatusChange(item.task.id, it)) }
                                    )
                                }
                                is AgendaItem.AgileCheckupItem -> {
                                    AgileCheckupAgendaItem(
                                        sprint = item.sprint,
                                        type = item.type
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.projects.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Project Deadlines",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFB300),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                        )
                    }
                    items(state.projects) { project ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            ProjectDeadlineItem(
                                project = project,
                                onClick = { onEvent(DashboardEvent.OnProjectClick(project.id)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WelcomeHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "HELLO, MUIGAI",
            style = MaterialTheme.typography.labelMedium,
            color = TechGray,
            letterSpacing = 2.sp
        )
        Text(
            text = "Focus on what matters.",
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DashboardGlobalMetrics(
    totalPending: Double,
    totalPaid: Double
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MetricCard(
            label = "OUTSTANDING",
            amount = totalPending,
            color = MkonErrorRed,
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            label = "COLLECTED (30D)",
            amount = totalPaid,
            color = MkonNeonGreen,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun MetricCard(
    label: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SurfaceVariantDark)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TechGray,
                letterSpacing = 1.sp
            )
            Text(
                text = "KSh ${String.format(Locale.getDefault(), "%,.0f", amount)}",
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun DashboardQuickActions(
    onNewProject: () -> Unit,
    onNewClient: () -> Unit,
    onNewInvoice: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SuggestionChip(
                onClick = onNewProject,
                label = { Text("New Project") },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = SurfaceVariantDark,
                    labelColor = PureWhite
                ),
                border = BorderStroke(1.dp, TechGray.copy(alpha = 0.2f))
            )
        }
        item {
            SuggestionChip(
                onClick = onNewClient,
                label = { Text("New Client") },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = SurfaceVariantDark,
                    labelColor = PureWhite
                ),
                border = BorderStroke(1.dp, TechGray.copy(alpha = 0.2f))
            )
        }
        item {
            SuggestionChip(
                onClick = onNewInvoice,
                label = { Text("New Invoice") },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = SurfaceVariantDark,
                    labelColor = PureWhite
                ),
                border = BorderStroke(1.dp, TechGray.copy(alpha = 0.2f))
            )
        }
    }
}

@Composable
fun UrgentTasksSection(
    tasks: List<Task>,
    onTaskClick: (Task) -> Unit,
    activeTaskId: Int? = null,
    elapsedSeconds: Long = 0L,
    onToggleTimer: (Int, Boolean) -> Unit = { _, _ -> }
) {
    if (tasks.isEmpty()) return

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "Urgent Tasks",
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        tasks.forEach { task ->
            UrgentTaskItem(
                task = task,
                onClick = { onTaskClick(task) },
                isTracking = task.id == activeTaskId,
                elapsedSeconds = if (task.id == activeTaskId) elapsedSeconds else 0L,
                onToggleTimer = { onToggleTimer(task.id, task.id == activeTaskId) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun UrgentTaskItem(
    task: Task,
    onClick: () -> Unit,
    isTracking: Boolean = false,
    elapsedSeconds: Long = 0L,
    onToggleTimer: () -> Unit = {}
) {
    val today = LocalDate.now()
    val dueDate = task.scheduledDate?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    
    val isDueSoonOrOverdue = dueDate != null && (dueDate == today || dueDate.isBefore(today))
    val dateColor = if (isDueSoonOrOverdue) MkonWarning else TechGray

    Surface(
        onClick = onClick,
        color = SurfaceDark,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isTracking) ElectricCyan.copy(alpha = 0.5f) else TechGray.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = task.clients.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = TechGray
                    )
                    if (isTracking) {
                        Text(
                            text = " • ${formatElapsedTime(elapsedSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                dueDate?.let {
                    Text(
                        text = it.format(DateTimeFormatter.ofPattern("MMM dd")),
                        style = MaterialTheme.typography.labelMedium,
                        color = dateColor,
                        fontWeight = if (isDueSoonOrOverdue) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(
                    onClick = { onToggleTimer() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isTracking) Icons.Default.Refresh else Icons.Default.PlayArrow,
                        contentDescription = if (isTracking) "Stop Timer" else "Start Timer",
                        tint = if (isTracking) ElectricCyan else TechGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun formatElapsedTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
    }
}

@Composable
fun FinancialPipelineSummary(
    totalPending: Double,
    totalPaid: Double,
    totalBalance: Double,
    upcomingPayments: List<PaymentMilestone>
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = SurfaceVariantDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TechGray.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "FINANCIAL PIPELINE",
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryStat(label = "PAID", amount = totalPaid, color = MkonSuccess)
                SummaryStat(label = "PENDING", amount = totalPending, color = MkonWarning)
                SummaryStat(label = "BALANCE", amount = totalBalance, color = PureWhite)
            }
            
            if (upcomingPayments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "UPCOMING",
                    style = MaterialTheme.typography.labelSmall,
                    color = TechGray,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                upcomingPayments.forEach { payment ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = payment.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = TechGray
                        )
                        val statusColor = when (payment.status) {
                            PaymentStatus.PAID -> MkonSuccess
                            PaymentStatus.PARTIALLY_PAID -> ElectricCyan
                            PaymentStatus.PENDING -> if (payment.dueDate < System.currentTimeMillis()) Color(0xFFFF4C4C) else MkonWarning
                            PaymentStatus.OVERDUE -> Color(0xFFFF4C4C)
                        }
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%.2f", payment.amount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryStat(label: String, amount: Double, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(
            text = "$${String.format(Locale.getDefault(), "%.0f", amount)}",
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SprintProgressHeader(sprint: Sprint, tasks: List<Task>) {
    val sprintTasks = tasks.filter { it.sprintId == sprint.id }
    val completedTasks = sprintTasks.count { it.status == TaskStatus.DONE }
    val totalTasks = sprintTasks.size
    val progress = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = SurfaceVariantDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TechGray.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sprint.name.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$completedTasks / $totalTasks DONE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MkonSuccess
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MkonSuccess,
                trackColor = TechGray.copy(alpha = 0.2f)
            )
        }
    }
}

@Composable
fun TaskAgendaItem(
    task: Task,
    isTracking: Boolean = false,
    elapsedSeconds: Long = 0L,
    onStatusChange: (TaskStatus) -> Unit,
    onToggleTimer: (Int, Boolean) -> Unit = { _, _ -> },
    onClick: () -> Unit = {}
) {
    val scale by animateFloatAsState(
        targetValue = if (task.status == TaskStatus.DONE) 0.95f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "TaskScale"
    )

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(onClick = onClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceVariantDark
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.status == TaskStatus.DONE,
                onCheckedChange = { isChecked ->
                    onStatusChange(if (isChecked) TaskStatus.DONE else TaskStatus.TODO)
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = ElectricCyan,
                    uncheckedColor = TechGray,
                    checkmarkColor = ObsidianBlack
                )
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.status == TaskStatus.DONE) TechGray else PureWhite,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!task.description.isNullOrBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TechGray,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (isTracking) {
                        if (!task.description.isNullOrBlank()) {
                            Text(text = " • ", style = MaterialTheme.typography.bodySmall, color = TechGray)
                        }
                        Text(
                            text = formatElapsedTime(elapsedSeconds),
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = { onToggleTimer(task.id, isTracking) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isTracking) Icons.Default.Refresh else Icons.Default.PlayArrow,
                    contentDescription = if (isTracking) "Stop Timer" else "Start Timer",
                    tint = if (isTracking) ElectricCyan else TechGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun StatusChip(status: TaskStatus, onClick: () -> Unit) {
    val color = when (status) {
        TaskStatus.BACKLOG -> TechGray
        TaskStatus.TODO -> PureWhite
        TaskStatus.IN_PROGRESS -> ElectricCyan
        TaskStatus.REVIEW -> MkonWarning
        TaskStatus.DONE -> MkonSuccess
    }

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = status.name,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TaskDeadlineItem(
    task: Task,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when {
                            task.isCompleted -> Color(0xFF00F0FF) // Cyan
                            task.isSuspended -> Color(0xFFEE9B00) // Amber
                            else -> MaterialTheme.colorScheme.outline
                        }
                    )
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                )
                if (task.description?.isNotEmpty() == true) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun TaskDeadlineAgendaItem(
    task: Task,
    onStatusChange: (TaskStatus) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0xFFFF4C4C).copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFFF4C4C),
                modifier = Modifier.size(20.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "TASK DEADLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFF4C4C),
                    letterSpacing = 1.sp
                )
            }

            Checkbox(
                checked = task.status == TaskStatus.DONE,
                onCheckedChange = { isChecked ->
                    onStatusChange(if (isChecked) TaskStatus.DONE else TaskStatus.TODO)
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = MkonSuccess,
                    uncheckedColor = TechGray
                )
            )
        }
    }
}

@Composable
fun AgileCheckupAgendaItem(
    sprint: Sprint,
    type: AgendaItem.CheckupType
) {
    val (label, color) = when (type) {
        AgendaItem.CheckupType.START -> "SPRINT START" to ElectricCyan
        AgendaItem.CheckupType.END -> "SPRINT END" to Color(0xFFFF4C4C)
        AgendaItem.CheckupType.DAILY -> "DAILY STANDUP" to MkonSuccess
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceVariantDark,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (type) {
                        AgendaItem.CheckupType.START -> Icons.Default.PlayArrow
                        AgendaItem.CheckupType.END -> Icons.Default.Check
                        AgendaItem.CheckupType.DAILY -> Icons.Default.Refresh
                    },
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = sprint.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun CalendarHeader(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit
) {
    val days = remember(selectedDate) {
        val startOfWeek = selectedDate.minusDays(selectedDate.dayOfWeek.value.toLong() - 1)
        (0..13).map { startOfWeek.plusDays(it.toLong()) }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${selectedDate.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${selectedDate.year}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp),
            fontWeight = FontWeight.Bold
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(days) { date ->
                DayItem(
                    date = date,
                    isSelected = date == selectedDate,
                    onClick = { onDateSelected(date) }
                )
            }
        }
    }
}

@Composable
fun DayItem(
    date: LocalDate,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val dayName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    val dayNumber = date.dayOfMonth.toString()

    Column(
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dayName.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = dayNumber,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun PaymentAgendaItem(
    milestone: PaymentMilestone
) {
    val statusColor = when (milestone.status) {
        PaymentStatus.PAID -> MkonSuccess
        PaymentStatus.PARTIALLY_PAID -> ElectricCyan
        PaymentStatus.PENDING -> if (milestone.dueDate < System.currentTimeMillis()) Color(0xFFFF4C4C) else MkonWarning
        PaymentStatus.OVERDUE -> Color(0xFFFF4C4C)
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceVariantDark
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = statusColor
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                Text(
                    text = "Payment Due",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
            Text(
                text = "$${String.format(Locale.getDefault(), "%.2f", milestone.amount)}",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EventAgendaItem(
    event: Event,
    onClick: () -> Unit
) {
    val startTime = Instant.ofEpochMilli(event.startTime).atZone(ZoneId.systemDefault()).toLocalTime()
    val endTime = Instant.ofEpochMilli(event.endTime).atZone(ZoneId.systemDefault()).toLocalTime()
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceVariantDark
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = startTime.format(timeFormatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = MkonSuccess
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(20.dp)
                        .background(ElectricCyan)
                )
                Text(
                    text = endTime.format(timeFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    color = TechGray
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
                if (!event.location.isNullOrBlank()) {
                    Text(
                        text = event.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = TechGray
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectDeadlineItem(
    project: Project,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceVariantDark
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MkonWarning)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "Project Deadline",
                        style = MaterialTheme.typography.labelSmall,
                        color = MkonWarning
                    )
                }
            }

            if (project.clients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    project.clients.forEach { client ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(SurfaceDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = client.name.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (project.clients.size > 1) {
                        Text(
                            text = "${project.clients.size} Clients",
                            style = MaterialTheme.typography.labelSmall,
                            color = TechGray,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    } else {
                        Text(
                            text = project.clients.first().name,
                            style = MaterialTheme.typography.labelSmall,
                            color = TechGray,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

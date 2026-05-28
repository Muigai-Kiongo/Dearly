package com.mkon.dearly.features.dashboard.ui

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mkon.dearly.core.domain.model.Event
import com.mkon.dearly.core.domain.model.PaymentMilestone
import com.mkon.dearly.core.domain.model.PaymentStatus
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.domain.model.Sprint
import com.mkon.dearly.core.domain.model.Task
import com.mkon.dearly.core.domain.model.TaskStatus
import com.mkon.dearly.ui.theme.ElectricCyan
import com.mkon.dearly.ui.theme.PureWhite
import com.mkon.dearly.ui.theme.SurfaceVariantDark
import com.mkon.dearly.ui.theme.TechGray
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
                else -> viewModel.onEvent(event)
            }
        },
        onNavigateToAddProject = onNavigateToAddProject,
        onNavigateToAddTask = onNavigateToAddTask,
        onNavigateToImport = onNavigateToImport
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    onEvent: (DashboardEvent) -> Unit,
    onNavigateToAddProject: () -> Unit,
    onNavigateToAddTask: () -> Unit,
    onNavigateToImport: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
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
                    containerColor = Color(0xFF00FF66), // MkonSuccess Green
                    contentColor = Color.Black,
                    snackbarData = data
                )
            }
        },
        containerColor = Color(0xFF000000), // Strict Black
        topBar = {
            var showMenu by remember { mutableStateOf(false) }
            CenterAlignedTopAppBar(
                title = { Text("DASHBOARD", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold) },
                actions = {
                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(Color(0xFF141414))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export Data", color = Color.White) },
                            onClick = {
                                showMenu = false
                                exportLauncher.launch("dearly_backup_${System.currentTimeMillis()}.csv")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Import Data", color = Color.White) },
                            onClick = {
                                showMenu = false
                                onNavigateToImport()
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF0A0A0A),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                SmallFloatingActionButton(
                    onClick = onNavigateToAddProject,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = Color(0xFF00F0FF),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = "Add Project")
                }
                FloatingActionButton(
                    onClick = onNavigateToAddTask,
                    containerColor = Color(0xFF00F0FF),
                    contentColor = Color.Black,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            CalendarHeader(
                selectedDate = state.selectedDate,
                onDateSelected = { onEvent(DashboardEvent.OnDateSelected(it)) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            state.activeSprint?.let { sprint ->
                SprintProgressHeader(sprint = sprint, tasks = state.tasks)
                Spacer(modifier = Modifier.height(16.dp))
            }

            FinancialPipelineSummary(
                totalPending = state.totalPendingAmount,
                upcomingPayments = state.upcomingPayments
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (state.selectedDate == LocalDate.now()) "Today's Agenda" 
                       else "Agenda for ${state.selectedDate.dayOfMonth} ${state.selectedDate.month.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF00F0FF))
                }
            } else if (state.projects.isEmpty() && state.dailyAgenda.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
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
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.dailyAgenda.isNotEmpty()) {
                        item {
                            Text(
                                "Agenda",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF00F0FF),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(state.dailyAgenda) { item ->
                            when (item) {
                                is AgendaItem.TaskItem -> {
                                    TaskAgendaItem(
                                        task = item.task,
                                        onStatusChange = { newStatus ->
                                            onEvent(DashboardEvent.OnTaskStatusChange(item.task.id, newStatus))
                                        }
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

                    if (state.projects.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Project Deadlines",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFFB300),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(state.projects) { project ->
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
fun FinancialPipelineSummary(
    totalPending: Double,
    upcomingPayments: List<PaymentMilestone>
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF333333))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FINANCIAL PIPELINE",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$${String.format(Locale.getDefault(), "%.2f", totalPending)} PENDING",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFB300)
                )
            }
            
            if (upcomingPayments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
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
                            color = Color.Gray
                        )
                        val statusColor = when (payment.status) {
                            PaymentStatus.PAID -> Color(0xFF00FF66)
                            PaymentStatus.PARTIALLY_PAID -> Color(0xFF00F0FF)
                            PaymentStatus.PENDING -> if (payment.dueDate < System.currentTimeMillis()) Color(0xFFFF4C4C) else Color(0xFFFFB300)
                            PaymentStatus.OVERDUE -> Color(0xFFFF4C4C)
                        }
                        Text(
                            text = "$${payment.amount}",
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
fun SprintProgressHeader(sprint: Sprint, tasks: List<Task>) {
    val sprintTasks = tasks.filter { it.sprintId == sprint.id }
    val completedTasks = sprintTasks.count { it.status == TaskStatus.DONE }
    val totalTasks = sprintTasks.size
    val progress = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF333333))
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
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$completedTasks / $totalTasks DONE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF00FF66)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF00FF66),
                trackColor = Color(0xFF333333)
            )
        }
    }
}

@Composable
fun TaskAgendaItem(
    task: Task,
    onStatusChange: (TaskStatus) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (task.status == TaskStatus.DONE) 0.95f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "TaskScale"
    )

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color(0xFF141414)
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
                    checkedColor = Color(0xFF00F0FF),
                    uncheckedColor = Color.Gray,
                    checkmarkColor = Color.Black
                )
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.status == TaskStatus.DONE) Color.Gray else Color.White,
                    fontWeight = FontWeight.Medium
                )
                if (!task.description.isNullOrBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatusChip(status: TaskStatus, onClick: () -> Unit) {
    val color = when (status) {
        TaskStatus.BACKLOG -> Color(0xFF888888)
        TaskStatus.TODO -> Color(0xFFFFFFFF)
        TaskStatus.IN_PROGRESS -> Color(0xFF00F0FF)
        TaskStatus.REVIEW -> Color(0xFFFFB300)
        TaskStatus.DONE -> Color(0xFF00FF66)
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
                    color = Color.White,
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
                    checkedColor = Color(0xFF00FF66),
                    uncheckedColor = Color.Gray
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
        AgendaItem.CheckupType.START -> "SPRINT START" to Color(0xFF00F0FF)
        AgendaItem.CheckupType.END -> "SPRINT END" to Color(0xFFFF4C4C)
        AgendaItem.CheckupType.DAILY -> "DAILY STANDUP" to Color(0xFF00FF66)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141414),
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
                    color = Color.White,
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
        PaymentStatus.PAID -> Color(0xFF00FF66)
        PaymentStatus.PARTIALLY_PAID -> Color(0xFF00F0FF)
        PaymentStatus.PENDING -> if (milestone.dueDate < System.currentTimeMillis()) Color(0xFFFF4C4C) else Color(0xFFFFB300)
        PaymentStatus.OVERDUE -> Color(0xFFFF4C4C)
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color(0xFF141414)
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
                    color = Color.White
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
                color = Color.White,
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
            containerColor = Color(0xFF141414)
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
                    color = Color(0xFF00FF66)
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(20.dp)
                        .background(Color(0xFF00F0FF))
                )
                Text(
                    text = endTime.format(timeFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (!event.location.isNullOrBlank()) {
                    Text(
                        text = event.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Deadline reached",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

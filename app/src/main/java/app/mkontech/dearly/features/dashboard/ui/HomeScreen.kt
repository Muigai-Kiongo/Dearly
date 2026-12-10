package app.mkontech.dearly.features.dashboard.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.billing.InvoiceBrandingRepository
import app.mkontech.dearly.core.contacts.ContactActions
import app.mkontech.dearly.core.domain.model.*
import app.mkontech.dearly.core.ui.AmountVisibilityToggle
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.features.events.domain.EventRepository
import app.mkontech.dearly.features.events.logic.CalendarPushWorker
import app.mkontech.dearly.features.import_export.domain.CsvImportExportManager
import app.mkontech.dearly.features.invoicing.domain.InvoiceRepository
import app.mkontech.dearly.features.invoicing.ui.color
import app.mkontech.dearly.features.invoicing.ui.effectiveStatus
import app.mkontech.dearly.features.invoicing.ui.label
import app.mkontech.dearly.features.payments.domain.PaymentMilestoneRepository
import app.mkontech.dearly.features.projects.domain.ProjectRepository
import app.mkontech.dearly.features.tasks.domain.TaskRepository
import app.mkontech.dearly.features.time_tracking.domain.TimeRepository
import app.mkontech.dearly.features.time_tracking.service.TimeTrackerService
import app.mkontech.dearly.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// ------------------------------------------------------------------ State

data class HomeProject(val project: Project, val done: Int, val total: Int) {
    val progress get() = if (total == 0) 0f else done.toFloat() / total
}

/** One line in Home's "Today" list. */
sealed class TodayItem(val sortKey: Long) {
    class TaskEntry(val task: Task) : TodayItem(task.scheduledDate ?: task.deadline ?: 0L)
    class EventEntry(val event: Event) : TodayItem(event.startTime)
}

data class HomeState(
    val greetingName: String = "",
    val today: List<TodayItem> = emptyList(),
    val overdue: List<Task> = emptyList(),
    val projects: List<HomeProject> = emptyList(),
    val owingClients: List<Client> = emptyList(),
    val unpaidInvoices: List<Invoice> = emptyList(),
    val clientNames: Map<Int, String> = emptyMap(),
    val outstanding: Double = 0.0,
    val collected30d: Double = 0.0,
    val openTasks: Int = 0,
    val activeTask: Task? = null,
    val elapsedSeconds: Long = 0,
    val hasAnyData: Boolean = true,
    val isLoading: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    projectRepository: ProjectRepository,
    clientRepository: ClientRepository,
    eventRepository: EventRepository,
    invoiceRepository: InvoiceRepository,
    paymentRepository: PaymentMilestoneRepository,
    timeRepository: TimeRepository,
    brandingRepository: InvoiceBrandingRepository,
    private val csvManager: CsvImportExportManager
) : ViewModel() {

    private val zone = ZoneId.systemDefault()
    private val todayDate = LocalDate.now()
    private val dayStart = todayDate.atStartOfDay(zone).toInstant().toEpochMilli()
    private val dayEnd = todayDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1

    private val workFlow = combine(
        taskRepository.getAllTasks(),
        projectRepository.getAllProjects(),
        eventRepository.getEventsForDateRange(dayStart, dayEnd),
        timeRepository.activeTaskId,
        timeRepository.elapsedSeconds
    ) { tasks, projects, events, activeId, elapsed -> WorkData(tasks, projects, events, activeId, elapsed) }

    private val moneyFlow = combine(
        clientRepository.getClientFinancialSummaries(),
        invoiceRepository.getAllInvoices(),
        paymentRepository.getRecentCollectedRevenue(todayDate.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()),
        brandingRepository.branding
    ) { clients, invoices, collected, branding -> MoneyData(clients, invoices, collected, branding.businessName) }

    val state: StateFlow<HomeState> = combine(workFlow, moneyFlow) { w, m ->
        fun dayOf(t: Task) = (t.scheduledDate ?: t.deadline)?.let { CalendarPushWorker.taskDay(it) }
        val open = w.tasks.filter { it.status != TaskStatus.DONE }
        val todayTasks = w.tasks.filter { dayOf(it) == todayDate }
        val today = (todayTasks.map { TodayItem.TaskEntry(it) } + w.events.map { TodayItem.EventEntry(it) })
            .sortedWith(compareBy<TodayItem> { if (it is TodayItem.TaskEntry) 0 else 1 }.thenBy { it.sortKey })
        val projects = w.projects.map { p ->
            val pt = w.tasks.filter { it.projectId == p.id }
            HomeProject(p, pt.count { it.status == TaskStatus.DONE }, pt.size)
        }.filter { it.total == 0 || it.done < it.total }
            .sortedBy { it.project.deadline ?: Long.MAX_VALUE }
        val owing = m.clients.filter { (it.pendingDues ?: 0.0) > 0 }.sortedByDescending { it.pendingDues }
        HomeState(
            greetingName = m.businessName,
            today = today,
            overdue = open.filter { dayOf(it)?.isBefore(todayDate) == true }.sortedBy { dayOf(it) },
            projects = projects.take(4),
            owingClients = owing.take(4),
            unpaidInvoices = m.invoices.filter { it.status != InvoiceStatus.PAID }.sortedBy { it.dueDate ?: Long.MAX_VALUE }.take(4),
            clientNames = m.clients.associate { it.id to it.name },
            outstanding = owing.sumOf { it.pendingDues ?: 0.0 },
            collected30d = m.collected,
            openTasks = open.size,
            activeTask = w.activeId?.let { id -> w.tasks.find { it.id == id } },
            elapsedSeconds = w.elapsed,
            hasAnyData = w.tasks.isNotEmpty() || w.projects.isNotEmpty() || m.clients.isNotEmpty(),
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState())

    private val _exportDone = MutableStateFlow<Boolean?>(null)
    val exportDone: StateFlow<Boolean?> = _exportDone.asStateFlow()

    fun toggleDone(task: Task) {
        viewModelScope.launch {
            taskRepository.updateTaskStatus(task.id, if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE)
        }
    }

    fun export(uri: Uri) {
        viewModelScope.launch {
            _exportDone.value = try { csvManager.exportData(uri); true } catch (e: Exception) { false }
        }
    }

    fun exportShown() { _exportDone.value = null }

    private data class WorkData(val tasks: List<Task>, val projects: List<Project>, val events: List<Event>, val activeId: Int?, val elapsed: Long)
    private data class MoneyData(val clients: List<Client>, val invoices: List<Invoice>, val collected: Double, val businessName: String)
}

// ------------------------------------------------------------------ Screen

data class HomeNavigation(
    val toTask: (Int) -> Unit,
    val toProject: (Int) -> Unit,
    val toClient: (Int) -> Unit,
    val toInvoice: (Int) -> Unit,
    val toEvent: (Int) -> Unit,
    val addTask: () -> Unit,
    val addProject: () -> Unit,
    val addClient: () -> Unit,
    val addInvoice: () -> Unit,
    val addEvent: () -> Unit,
    val calendar: () -> Unit,
    val settings: () -> Unit,
    val notifications: () -> Unit,
    val import: () -> Unit,
    val tasks: () -> Unit,
    val projects: () -> Unit,
    val clients: () -> Unit,
    val invoices: () -> Unit
)

@Composable
fun HomeScreenRoot(nav: HomeNavigation, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exportDone by viewModel.exportDone.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var menu by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::export)
    }

    LaunchedEffect(exportDone) {
        exportDone?.let {
            snackbar.showSnackbar(if (it) "Data exported" else "Export failed. Try again.")
            viewModel.exportShown()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            DearlyTopAppBar(
                title = "Dearly",
                actions = {
                    AmountVisibilityToggle()
                    IconButton(onClick = nav.calendar) { Icon(Icons.Default.CalendarMonth, contentDescription = "Calendar") }
                    app.mkontech.dearly.core.notification.ui.NotificationBell(onClick = nav.notifications)
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More") }
                        ActionMenu(
                            expanded = menu,
                            onDismiss = { menu = false },
                            actions = listOf(
                                MenuAction("Settings", Icons.Default.Settings, onClick = nav.settings),
                                MenuAction("Export data (CSV)", Icons.Default.FileDownload) { exportLauncher.launch("dearly_export.csv") },
                                MenuAction("Import data", Icons.Default.FileUpload, onClick = nav.import)
                            )
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { Greeting(state, Modifier.padding(16.dp)) }
            item { QuickActionsRow(nav) }

            state.activeTask?.let { task ->
                item {
                    TimerBanner(task, state.elapsedSeconds, onOpen = { nav.toTask(task.id) }) {
                        val intent = Intent(context, TimeTrackerService::class.java).apply { action = TimeTrackerService.ACTION_STOP }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
                    }
                }
            }

            if (!state.isLoading && !state.hasAnyData) {
                item {
                    EmptyState(
                        Icons.Default.WavingHand, "Welcome to Dearly",
                        "Start by adding a client or a personal task. Everything you plan shows up here.",
                        "Add a task", onAction = nav.addTask
                    )
                }
                return@LazyColumn
            }

            // Today
            item {
                SectionLabel("Today · ${LocalDate.now().format(DateTimeFormatter.ofPattern("EEE d MMM"))}", trailing = {
                    TextButton(onClick = nav.calendar) { Text("Calendar", color = ElectricCyan) }
                })
            }
            if (state.today.isEmpty()) {
                item {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WbSunny, contentDescription = null, tint = VibrantAmber)
                        Spacer(Modifier.width(10.dp))
                        Text("Nothing scheduled today.", color = TechGray)
                    }
                }
            } else {
                items(state.today, key = { if (it is TodayItem.TaskEntry) "t${it.task.id}" else "e${(it as TodayItem.EventEntry).event.id}" }) { item ->
                    when (item) {
                        is TodayItem.TaskEntry -> TaskLine(item.task, overdue = false, onToggle = viewModel::toggleDone) { nav.toTask(item.task.id) }
                        is TodayItem.EventEntry -> EventLine(item.event) { nav.toEvent(item.event.id) }
                    }
                }
            }

            // Overdue
            if (state.overdue.isNotEmpty()) {
                item { SectionLabel("Overdue", trailing = { StatusPill("${state.overdue.size}", MkonDanger) }) }
                items(state.overdue.take(5), key = { "o${it.id}" }) { task ->
                    TaskLine(task, overdue = true, onToggle = viewModel::toggleDone) { nav.toTask(task.id) }
                }
                if (state.overdue.size > 5) item { SeeAll("See all ${state.overdue.size} tasks", nav.tasks) }
            }

            // Projects
            if (state.projects.isNotEmpty()) {
                item { SectionLabel("Active projects", trailing = { TextButton(onClick = nav.projects) { Text("All", color = ElectricCyan) } }) }
                item {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        state.projects.forEach { ProjectTile(it) { nav.toProject(it.project.id) } }
                    }
                }
            }

            // Who owes
            if (state.owingClients.isNotEmpty()) {
                item { SectionLabel("Waiting on payment", trailing = { TextButton(onClick = nav.clients) { Text("Clients", color = ElectricCyan) } }) }
                items(state.owingClients, key = { "c${it.id}" }) { client ->
                    val phone = client.contactPhone?.takeIf { it.isNotBlank() }
                    ItemRow(
                        title = client.name,
                        subtitle = phone ?: client.email,
                        leading = { Avatar(client.name, 40.dp) },
                        meta = { StatusPill("Owes ${money(client.pendingDues, 0)}", MkonDanger, Icons.Default.ArrowUpward) },
                        trailing = {
                            if (phone != null) {
                                QuickIconButton(Icons.Default.Call, "Call ${client.name}") { ContactActions.call(context, phone) }
                                Spacer(Modifier.width(6.dp))
                                QuickIconButton(Icons.AutoMirrored.Filled.Chat, "WhatsApp ${client.name}", Color(0xFF25D366)) {
                                    ContactActions.whatsApp(context, phone, "Hi ${client.name.substringBefore(' ')}, a friendly reminder about the outstanding balance.")
                                }
                            }
                        },
                        onClick = { nav.toClient(client.id) }
                    )
                }
            }

            // Unpaid invoices table
            if (state.unpaidInvoices.isNotEmpty()) {
                item { SectionLabel("Unpaid invoices", trailing = { TextButton(onClick = nav.invoices) { Text("Invoices", color = ElectricCyan) } }) }
                val cols = listOf(TableColumn("Client", 1.6f), TableColumn("Due", 1f), TableColumn("Amount", 1.2f, true), TableColumn("Status", 1f, true))
                item { TableHeader(cols) }
                items(state.unpaidInvoices.size) { i ->
                    val inv = state.unpaidInvoices[i]
                    val st = inv.effectiveStatus()
                    TableRow(cols, i, onClick = { nav.toInvoice(inv.id) }) { col ->
                        when (col) {
                            0 -> CellText(state.clientNames[inv.clientId] ?: "—")
                            1 -> CellText(inv.dueDate?.let { shortDate(it) } ?: "—", TechGray)
                            2 -> CellText(money(inv.amount, 0), bold = true)
                            else -> StatusPill(st.label(), st.color())
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Pieces

@Composable
private fun Greeting(state: HomeState, modifier: Modifier) {
    val hour = LocalTime.now().hour
    val hello = when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
    HeroHeader(
        title = if (state.greetingName.isNotBlank()) "$hello, ${state.greetingName}" else hello,
        subtitle = when {
            state.today.isEmpty() && state.overdue.isEmpty() -> "A clear day ahead"
            state.overdue.isNotEmpty() -> "${state.today.size} today · ${state.overdue.size} overdue"
            else -> "${state.today.size} thing${if (state.today.size == 1) "" else "s"} on today"
        },
        stats = listOf(
            HeroStat("Owed to you", money(state.outstanding, 0), Icons.Default.AccountBalanceWallet, VibrantAmber),
            HeroStat("Paid (30 days)", money(state.collected30d, 0), Icons.Default.Paid, MkonNeonGreen),
            HeroStat("Open tasks", state.openTasks.toString(), Icons.Default.Checklist)
        ),
        modifier = modifier
    )
}

@Composable
private fun QuickActionsRow(nav: HomeNavigation) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        QuickAction(Icons.Default.AddTask, "Task", onClick = nav.addTask)
        QuickAction(Icons.Default.Event, "Event", Color(0xFF448AFF), onClick = nav.addEvent)
        QuickAction(Icons.Default.CreateNewFolder, "Project", Color(0xFF7C4DFF), onClick = nav.addProject)
        QuickAction(Icons.Default.PersonAdd, "Client", Color(0xFFFF6E40), onClick = nav.addClient)
        QuickAction(Icons.Default.PostAdd, "Invoice", MkonNeonGreen, onClick = nav.addInvoice)
    }
}

@Composable
private fun TimerBanner(task: Task, elapsed: Long, onOpen: () -> Unit, onStop: () -> Unit) {
    val total = task.accumulatedTime / 1000 + elapsed
    Row(
        Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(ElectricCyan.copy(alpha = 0.25f), SurfaceDark)))
            .clickable(onClick = onOpen).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(ElectricCyan), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Timer, contentDescription = null, tint = ObsidianBlack)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Tracking time", color = ElectricCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text(task.title, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            String.format(java.util.Locale.getDefault(), "%d:%02d:%02d", total / 3600, (total / 60) % 60, total % 60),
            color = PureWhite, fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
        Spacer(Modifier.width(8.dp))
        QuickIconButton(Icons.Default.Stop, "Stop timer", MkonDanger, onClick = onStop)
    }
}

@Composable
private fun TaskLine(task: Task, overdue: Boolean, onToggle: (Task) -> Unit, onClick: () -> Unit) {
    val done = task.status == TaskStatus.DONE
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (done) MkonNeonGreen else Color.Transparent)
                .border(2.dp, if (done) MkonNeonGreen else if (overdue) MkonDanger else VibrantAmber, CircleShape)
                .clickable { onToggle(task) },
            contentAlignment = Alignment.Center
        ) { if (done) Icon(Icons.Default.Check, contentDescription = "Done", tint = ObsidianBlack, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.title, color = if (done) TechGray else PureWhite, fontWeight = FontWeight.SemiBold,
                textDecoration = if (done) TextDecoration.LineThrough else null, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(task.clients.firstOrNull()?.name ?: "Personal", color = TechGray, fontSize = 12.sp)
        }
        if (overdue) {
            (task.scheduledDate ?: task.deadline)?.let { CalendarPushWorker.taskDay(it) }?.let {
                StatusPill(it.format(DateTimeFormatter.ofPattern("d MMM")), MkonDanger, Icons.Default.Flag)
            }
        }
    }
}

@Composable
private fun EventLine(event: Event, onClick: () -> Unit) {
    val z = ZoneId.systemDefault()
    val f = DateTimeFormatter.ofPattern("HH:mm")
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(4.dp).height(36.dp).clip(CircleShape).background(ElectricCyan))
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(event.title, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    "${Instant.ofEpochMilli(event.startTime).atZone(z).format(f)} – ${Instant.ofEpochMilli(event.endTime).atZone(z).format(f)}",
                    event.location?.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                color = TechGray, fontSize = 12.sp, maxLines = 1
            )
        }
        if (event.isFromGoogle) Icon(Icons.Default.Cloud, contentDescription = "From Google Calendar", tint = TechGray, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ProjectTile(p: HomeProject, onClick: () -> Unit) {
    val personal = p.project.clients.isEmpty()
    val accent = if (personal) Color(0xFF7C4DFF) else ElectricCyan
    Column(
        Modifier.width(168.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), SurfaceDark)))
            .clickable(onClick = onClick).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(p.progress, 44.dp, color = accent)
            Spacer(Modifier.weight(1f))
            if (!personal) AvatarStack(p.project.clients.map { it.name }, 22.dp, 2)
            else Icon(Icons.Default.Person, contentDescription = "Personal", tint = accent)
        }
        Spacer(Modifier.height(12.dp))
        Text(p.project.title, color = PureWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${p.done}/${p.total} tasks", color = TechGray, fontSize = 12.sp)
        p.project.deadline?.let {
            val overdue = it < System.currentTimeMillis()
            Spacer(Modifier.height(6.dp))
            StatusPill(shortDate(it), if (overdue) MkonDanger else TechGray, Icons.Default.Flag)
        }
    }
}

@Composable
private fun SeeAll(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(start = 8.dp)) { Text(text, color = ElectricCyan) }
}

private fun shortDate(millis: Long): String {
    val f = java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault())
    if (millis % 86_400_000L == 0L) f.timeZone = java.util.TimeZone.getTimeZone("UTC")
    return f.format(java.util.Date(millis))
}

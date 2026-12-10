package app.mkontech.dearly.features.clients.ui

import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.core.ui.components.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import app.mkontech.dearly.core.contacts.ContactActions
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.domain.model.BillingMode
import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.domain.model.PaymentMilestone
import app.mkontech.dearly.core.domain.model.PaymentStatus
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreenRoot(
    viewModel: ClientDetailViewModel = hiltViewModel(),
    onNavigateToEditClient: (Int) -> Unit,
    onNavigateToAddProject: (Int) -> Unit,
    onNavigateToProjectDetail: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToTask: (Int) -> Unit = {},
    onNavigateToAddTask: (Int) -> Unit = {},
    onNavigateToCreateInvoice: (Int) -> Unit = {},
    onNavigateToEvent: (Int) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        app.mkontech.dearly.core.ui.components.ConfirmDeleteDialog(
            title = "Delete ${state.client?.name ?: "client"}?",
            message = "Their invoices, payment plans and subscriptions are deleted too. This can't be undone.",
            onConfirm = { viewModel.delete(onNavigateBack) },
            onDismiss = { confirmDelete = false }
        )
    }
    
    var editingMilestone by remember { mutableStateOf<PaymentMilestone?>(null) }
    val sheetState = rememberModalBottomSheetState()
    var showBottomSheet by remember { mutableStateOf(false) }

    if (showBottomSheet && editingMilestone != null) {
        val milestone = editingMilestone!!
        var paidAmountStr by remember { mutableStateOf(milestone.paidAmount.toString()) }
        var isPaid by remember { mutableStateOf(milestone.status == PaymentStatus.PAID) }
        
        ModalBottomSheet(
            onDismissRequest = { 
                showBottomSheet = false
                editingMilestone = null
            },
            sheetState = sheetState,
            containerColor = ObsidianBlack,
            dragHandle = { BottomSheetDefaults.DragHandle(color = TechGray) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Update Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                
                Text(
                    milestone.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ElectricCyan
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mark as Fully Paid", color = PureWhite)
                    Switch(
                        checked = isPaid,
                        onCheckedChange = { 
                            isPaid = it
                            if (it) paidAmountStr = milestone.amount.toString()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ElectricCyan,
                            checkedTrackColor = ElectricCyan.copy(alpha = 0.5f)
                        )
                    )
                }

                OutlinedTextField(
                    value = paidAmountStr,
                    onValueChange = { paidAmountStr = it },
                    label = { Text("Amount Paid (KSh)") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray,
                        focusedLabelColor = ElectricCyan,
                        unfocusedLabelColor = TechGray,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    )
                )

                Button(
                    onClick = {
                        val amount = paidAmountStr.toDoubleOrNull() ?: 0.0
                        viewModel.onUpdatePaymentAmount(milestone, amount)
                        showBottomSheet = false
                        editingMilestone = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                    shape = CircleShape
                ) {
                    Text("Save payment", color = ObsidianBlack, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            DearlyTopAppBar(
                title = "Client",
                showAmountsToggle = true,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    state.client?.id?.let { id ->
                        IconButton(onClick = { onNavigateToEditClient(id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Client", tint = ElectricCyan)
                        }
                    app.mkontech.dearly.core.ui.components.OverflowMenuButton(listOf(
                        app.mkontech.dearly.core.ui.components.deleteAction { confirmDelete = true }
                    ))
                    }
                }
            )
        },
        containerColor = ObsidianBlack
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            ClientDetailContent(
                state = state,
                padding = padding,
                onAddProjectClick = {
                    state.client?.id?.let { onNavigateToAddProject(it) }
                },
                onProjectClick = onNavigateToProjectDetail,
                onTaskClick = onNavigateToTask,
                onAddTask = { state.client?.id?.let(onNavigateToAddTask) },
                onCreateInvoice = { state.client?.id?.let(onNavigateToCreateInvoice) },
                onEventClick = onNavigateToEvent,
                onTogglePaymentStatus = viewModel::onTogglePaymentStatus,
                onUpdatePaymentClick = { 
                    editingMilestone = it
                    showBottomSheet = true
                },
                onUpdateDateClick = { /* Handled in sheet for now or kept separate */ }
            )
        }
    }
}

@Composable
fun ClientDetailContent(
    state: ClientProfileState,
    padding: PaddingValues,
    onAddProjectClick: () -> Unit,
    onProjectClick: (Int) -> Unit,
    onTogglePaymentStatus: (PaymentMilestone) -> Unit,
    onUpdatePaymentClick: (PaymentMilestone) -> Unit,
    onUpdateDateClick: (PaymentMilestone) -> Unit,
    onTaskClick: (Int) -> Unit = {},
    onAddTask: () -> Unit = {},
    onCreateInvoice: () -> Unit = {},
    onEventClick: (Int) -> Unit = {}
) {
    val client = state.client ?: run {
        EmptyState(Icons.Default.PersonOff, "Client not found", "They may have been deleted.", modifier = Modifier.padding(padding))
        return
    }
    val context = LocalContext.current
    val phone = client.contactPhone?.takeIf { it.isNotBlank() }
    val email = client.email?.takeIf { it.isNotBlank() }
    val firstName = client.name.trim().substringBefore(' ')
    val openTasks = state.tasks.count { it.status != app.mkontech.dearly.core.domain.model.TaskStatus.DONE }
    val dayFmt = remember { java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }
    val now = System.currentTimeMillis()
    val upcoming = state.events.filter { it.endTime >= now }.sortedBy { it.startTime }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack).padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HeroHeader(
                title = client.name,
                subtitle = listOfNotNull(phone, email).joinToString(" · ").ifEmpty { "No contact details yet" },
                leading = { Avatar(client.name, 60.dp) },
                badges = {
                    if (state.totalOutstanding > 0) StatusPill("Owes ${money(state.totalOutstanding)}", MkonDanger, Icons.Default.Schedule)
                    else StatusPill("All paid up", MkonSuccess, Icons.Default.CheckCircle)
                },
                stats = listOf(
                    HeroStat("Paid", money(state.totalPaid), Icons.Default.Payments, MkonSuccess),
                    HeroStat("Outstanding", money(state.totalOutstanding), Icons.Default.HourglassTop,
                        if (state.totalOutstanding > 0) MkonDanger else TechGray),
                    HeroStat("Open tasks", openTasks.toString(), Icons.AutoMirrored.Filled.Assignment, VibrantAmber)
                )
            )
        }

        item {
            QuickActionBar {
                QuickAction(Icons.Default.Call, "Call", MkonSuccess, enabled = phone != null) { phone?.let { ContactActions.call(context, it) } }
                QuickAction(Icons.Default.Sms, "SMS", ElectricCyan, enabled = phone != null) { phone?.let { ContactActions.sms(context, it) } }
                QuickAction(Icons.AutoMirrored.Filled.Chat, "WhatsApp", Color(0xFF25D366), enabled = phone != null) {
                    phone?.let { ContactActions.whatsApp(context, it, "Hi $firstName, ") }
                }
                QuickAction(Icons.Default.Email, "Email", VibrantAmber, enabled = email != null) { email?.let { ContactActions.email(context, it) } }
                QuickAction(Icons.Default.ReceiptLong, "Invoice", Color(0xFF7C4DFF)) { onCreateInvoice() }
            }
        }

        if (!client.notes.isNullOrBlank()) {
            item {
                DetailSection("Notes") {
                    Text(client.notes, color = PureWhite.copy(alpha = 0.9f), modifier = Modifier.padding(16.dp))
                }
            }
        }

        item {
            DetailSection("Contact") {
                InfoLine(Icons.Default.Phone, "Phone", phone ?: "Not set", tint = MkonSuccess,
                    onClick = phone?.let { p -> { ContactActions.call(context, p) } })
                InfoLine(Icons.Default.Email, "Email", email ?: "Not set", tint = VibrantAmber,
                    onClick = email?.let { e -> { ContactActions.email(context, e) } })
                InfoLine(Icons.Default.PersonAdd, "Phone contacts", "Save to your contacts", tint = ElectricCyan, showDivider = false,
                    onClick = { ContactActions.saveToPhonebook(context, client.name, phone, email, client.notes) })
            }
        }

        item {
            DetailSection("Payment plan") {
                if (state.paymentMilestones.isEmpty()) {
                    SectionEmpty("No payment milestones. Add them from a project's page.")
                } else {
                    val cols = listOf(TableColumn("Milestone", 1.5f), TableColumn("Due", 0.9f), TableColumn("Balance", 1.1f, alignEnd = true))
                    TableHeader(cols)
                    state.paymentMilestones.sortedBy { it.dueDate }.forEachIndexed { i, m ->
                        val color = when (m.status) {
                            PaymentStatus.PAID -> MkonSuccess
                            PaymentStatus.OVERDUE -> MkonDanger
                            PaymentStatus.PARTIALLY_PAID -> VibrantAmber
                            else -> PureWhite
                        }
                        TableRow(cols, i, onClick = { onUpdatePaymentClick(m) }, onLongClick = { onTogglePaymentStatus(m) }) { c ->
                            when (c) {
                                0 -> CellText(m.title)
                                1 -> CellText(java.text.SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(m.dueDate)),
                                    if (m.status == PaymentStatus.OVERDUE) MkonDanger else TechGray)
                                else -> CellText(if (m.status == PaymentStatus.PAID) "Paid" else money(m.balance), color, bold = true)
                            }
                        }
                    }
                    Text("Tap to record a payment · long-press to mark paid", color = TechGray,
                        style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(12.dp))
                }
            }
        }

        item {
            DetailSection("Projects", trailing = {
                TextButton(onClick = onAddProjectClick) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Text(" New") }
            }) {
                if (state.projects.isEmpty()) SectionEmpty("No projects yet.")
                state.projects.forEachIndexed { i, p ->
                    ItemRow(
                        title = p.title,
                        subtitle = p.deadline?.let { "Due " + dayFmt.format(Date(it)) } ?: "No deadline",
                        leading = { ProgressRing(p.progressPercentage / 100f, 40.dp, label = "${p.progressPercentage}%") },
                        trailing = { p.totalFixedPrice?.let { Text(money(it), color = TechGray, style = MaterialTheme.typography.labelMedium) } },
                        onClick = { onProjectClick(p.id) },
                        showDivider = i < state.projects.lastIndex
                    )
                }
            }
        }

        item {
            DetailSection("Tasks", trailing = {
                TextButton(onClick = onAddTask) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Text(" New") }
            }) {
                if (state.tasks.isEmpty()) SectionEmpty("No tasks for this client.")
                val sorted = state.tasks.sortedWith(compareBy({ it.status == app.mkontech.dearly.core.domain.model.TaskStatus.DONE }, { it.deadline ?: Long.MAX_VALUE }))
                sorted.take(8).forEachIndexed { i, t ->
                    val done = t.status == app.mkontech.dearly.core.domain.model.TaskStatus.DONE
                    val overdue = !done && t.deadline != null && t.deadline < now
                    ItemRow(
                        title = t.title,
                        subtitle = t.deadline?.let { (if (overdue) "Overdue · " else "Due ") + dayFmt.format(Date(it)) },
                        titleColor = if (done) TechGray else PureWhite,
                        leading = {
                            Icon(if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null,
                                tint = if (done) MkonSuccess else if (overdue) MkonDanger else TechGray, modifier = Modifier.size(26.dp))
                        },
                        trailing = { if (t.invoiceId != null) StatusPill("Invoiced", MkonSuccess) },
                        onClick = { onTaskClick(t.id) },
                        showDivider = i < minOf(sorted.size, 8) - 1
                    )
                }
                if (sorted.size > 8) Text("+${sorted.size - 8} more", color = TechGray, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(12.dp))
            }
        }

        item {
            DetailSection("Upcoming events") {
                if (upcoming.isEmpty()) SectionEmpty("Nothing scheduled with ${firstName}.")
                upcoming.take(5).forEachIndexed { i, e ->
                    ItemRow(
                        title = e.title,
                        subtitle = java.text.SimpleDateFormat("EEE d MMM · HH:mm", Locale.getDefault()).format(Date(e.startTime)) + (e.location?.let { " · $it" } ?: ""),
                        leading = { Avatar(e.title, 40.dp, icon = Icons.Default.Event, color = ElectricCyan) },
                        onClick = { onEventClick(e.id) },
                        showDivider = i < minOf(upcoming.size, 5) - 1
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun FinancialMetricCard(
    title: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceVariantDark,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = TechGray)
            Text(
                money(amount, decimals = 0),
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ClientProjectCard(project: app.mkontech.dearly.core.domain.model.Project, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DateRange, contentDescription = null, tint = ElectricCyan)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = project.title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                project.deadline?.let { deadline ->
                    val date = Instant.ofEpochMilli(deadline).atZone(ZoneId.systemDefault()).toLocalDate()
                    Text(
                        text = "Deadline: ${date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))}",
                        color = Color.Gray,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
fun ClientTaskCard(task: Task) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = task.title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                if (task.billingMode == BillingMode.FIXED_PRICE && task.fixedPriceAmount != null) {
                    Text(
                        text = money(task.fixedPriceAmount),
                        color = ElectricCyan,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            if (task.isCompleted) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00FF66))
            }
        }
    }
}

@Composable
fun ClientEventCard(event: Event) {
    val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm")
    val startTime = Instant.ofEpochMilli(event.startTime).atZone(ZoneId.systemDefault()).toLocalDateTime()
    
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DateRange, contentDescription = null, tint = ElectricCyan)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = event.title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = startTime.format(dateFormatter),
                    color = Color.Gray,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun PaymentMilestoneItem(
    milestone: PaymentMilestone,
    onToggleStatus: () -> Unit,
    onUpdatePayment: () -> Unit,
    onUpdateDate: () -> Unit
) {
    val statusColor = when (milestone.status) {
        PaymentStatus.PAID -> MkonNeonGreen
        PaymentStatus.PARTIALLY_PAID -> ElectricCyan
        PaymentStatus.PENDING -> if (milestone.dueDate < System.currentTimeMillis()) MkonErrorRed else VibrantAmber
        PaymentStatus.OVERDUE -> MkonErrorRed
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).clickable { onUpdateDate() }) {
                Text(milestone.title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Text(
                    "Due: ${java.text.SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(java.util.Date(milestone.dueDate))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    money(milestone.amount),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onUpdatePayment() }
                )
                if (milestone.paidAmount > 0) {
                    Text(
                        "Paid: ${money(milestone.paidAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MkonNeonGreen
                    )
                    Text(
                        "Bal: ${money(milestone.balance)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (milestone.status == PaymentStatus.OVERDUE) MkonErrorRed else Color.Gray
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

@Composable
private fun ClientContactCard(client: app.mkontech.dearly.core.domain.model.Client) {
    val context = LocalContext.current
    val phone = client.contactPhone?.takeIf { it.isNotBlank() }
    val email = client.email?.takeIf { it.isNotBlank() }

    Surface(color = SurfaceDark, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            if (phone == null && email == null) {
                Text("No phone or email saved for this client.", color = TechGray, style = MaterialTheme.typography.bodyMedium)
            }
            phone?.let { Text(it, color = PureWhite, style = MaterialTheme.typography.bodyLarge) }
            email?.let { Text(it, color = TechGray, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ContactAction(Icons.Default.Call, "Call", enabled = phone != null) { ContactActions.call(context, phone!!) }
                ContactAction(Icons.Default.Sms, "SMS", enabled = phone != null) { ContactActions.sms(context, phone!!) }
                ContactAction(Icons.Default.Chat, "WhatsApp", enabled = phone != null, tint = Color(0xFF25D366)) {
                    ContactActions.whatsApp(context, phone!!, "Hi ${client.name.substringBefore(' ')}, ")
                }
                ContactAction(Icons.Default.Email, "Email", enabled = email != null) { ContactActions.email(context, email!!) }
                ContactAction(Icons.Default.PersonAdd, "Save", enabled = phone != null || email != null) {
                    ContactActions.saveToPhonebook(context, client.name, phone, email, client.notes)
                }
            }
        }
    }
}

@Composable
private fun ContactAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = ElectricCyan,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = SurfaceVariantDark,
                contentColor = tint,
                disabledContainerColor = SurfaceVariantDark.copy(alpha = 0.4f),
                disabledContentColor = TechGray.copy(alpha = 0.5f)
            ),
            modifier = Modifier.size(48.dp)
        ) { Icon(icon, contentDescription = label) }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (enabled) PureWhite else TechGray)
    }
}

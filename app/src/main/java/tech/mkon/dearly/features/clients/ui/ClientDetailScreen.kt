package tech.mkon.dearly.features.clients.ui

import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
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
import tech.mkon.dearly.core.domain.model.BillingMode
import tech.mkon.dearly.core.domain.model.Event
import tech.mkon.dearly.core.domain.model.PaymentMilestone
import tech.mkon.dearly.core.domain.model.PaymentStatus
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.ui.theme.*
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
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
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
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("SAVE CHANGES", color = ObsidianBlack, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            DearlyTopAppBar(
                title = state.client?.name ?: "Client Profile",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    state.client?.id?.let { id ->
                        IconButton(onClick = { onNavigateToEditClient(id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Client", tint = ElectricCyan)
                        }
                    }
                }
            )
        },
        containerColor = ObsidianBlack
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            ClientDetailContent(
                state = state,
                padding = padding,
                onCallClick = { phone ->
                    val intent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:$phone")
                    }
                    context.startActivity(intent)
                },
                onEmailClick = { email ->
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:$email")
                    }
                    context.startActivity(intent)
                },
                onAddProjectClick = {
                    state.client?.id?.let { onNavigateToAddProject(it) }
                },
                onProjectClick = onNavigateToProjectDetail,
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
    onCallClick: (String) -> Unit,
    onEmailClick: (String) -> Unit,
    onAddProjectClick: () -> Unit,
    onProjectClick: (Int) -> Unit,
    onTogglePaymentStatus: (PaymentMilestone) -> Unit,
    onUpdatePaymentClick: (PaymentMilestone) -> Unit,
    onUpdateDateClick: (PaymentMilestone) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Financial Overview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinancialMetricCard(
                    title = "Total Paid",
                    amount = state.totalPaid,
                    color = MkonNeonGreen,
                    modifier = Modifier.weight(1f)
                )
                FinancialMetricCard(
                    title = "Outstanding",
                    amount = state.totalOutstanding,
                    color = if (state.totalOutstanding > 0) MkonErrorRed else ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Contact Header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                state.client?.email?.let { email ->
                    Text(text = email, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                }
                state.client?.contactPhone?.let { phone ->
                    Text(text = phone, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { state.client?.contactPhone?.let { onCallClick(it) } },
                        modifier = Modifier.weight(1f),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(ElectricCyan)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call", color = ElectricCyan)
                    }
                    
                    OutlinedButton(
                        onClick = { state.client?.email?.let { onEmailClick(it) } },
                        modifier = Modifier.weight(1f),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(ElectricCyan)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Email", color = ElectricCyan)
                    }
                }
            }
        }

        // Divider
        item {
            HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f), thickness = 1.dp)
        }

        // Payment Plan Section
        item {
            Text(
                text = "Payment Plan",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.paymentMilestones.isEmpty()) {
            item {
                Text("No payment milestones.", color = Color.Gray)
            }
        } else {
            items(state.paymentMilestones) { milestone ->
                PaymentMilestoneItem(
                    milestone = milestone,
                    onToggleStatus = { onTogglePaymentStatus(milestone) },
                    onUpdatePayment = { onUpdatePaymentClick(milestone) },
                    onUpdateDate = { onUpdateDateClick(milestone) }
                )
            }
        }

        // Projects Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Projects",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onAddProjectClick) {
                    Icon(Icons.Default.Add, contentDescription = "Add Project", tint = ElectricCyan)
                }
            }
        }

        if (state.projects.isEmpty()) {
            item {
                Text("No projects yet.", color = Color.Gray)
            }
        } else {
            items(state.projects) { project ->
                ClientProjectCard(
                    project = project,
                    onClick = { onProjectClick(project.id) }
                )
            }
        }

        // Tasks Section
        item {
            Text(
                text = "Project Tasks",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.tasks.isEmpty()) {
            item {
                Text("No tasks assigned.", color = Color.Gray)
            }
        } else {
            items(state.tasks) { task ->
                ClientTaskCard(task = task)
            }
        }

        // Events Section
        item {
            Text(
                text = "Upcoming Events",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.events.isEmpty()) {
            item {
                Text("No scheduled events.", color = Color.Gray)
            }
        } else {
            items(state.events) { event ->
                ClientEventCard(event = event)
            }
        }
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
                "KSh ${String.format(Locale.getDefault(), "%,.0f", amount)}",
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ClientProjectCard(project: tech.mkon.dearly.core.domain.model.Project, onClick: () -> Unit) {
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
                        text = "$${String.format(Locale.getDefault(), "%.2f", task.fixedPriceAmount)}",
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
                    "$${String.format(Locale.getDefault(), "%.2f", milestone.amount)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onUpdatePayment() }
                )
                if (milestone.paidAmount > 0) {
                    Text(
                        "Paid: $${String.format(Locale.getDefault(), "%.2f", milestone.paidAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MkonNeonGreen
                    )
                    Text(
                        "Bal: $${String.format(Locale.getDefault(), "%.2f", milestone.balance)}",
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

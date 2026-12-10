package app.mkontech.dearly.features.invoicing.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.form.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

@Composable
fun AddEditInvoiceScreen(
    onBack: () -> Unit,
    viewModel: AddEditInvoiceViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    var pickDue by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }

    if (pickDue) {
        DearlyDatePickerDialog(state.dueDate, { onEvent(AddEditInvoiceEvent.OnDueDateChange(it)) }, { pickDue = false })
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = if (state.isEditMode) "Edit invoice" else "New invoice",
                showBackButton = true, onBackClick = onBack, showAmountsToggle = true
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) }
            return@Scaffold
        }
        val count = state.lines.size
        val totalLabel = money(state.totalAmount, 0)
        FormScaffoldContent(
            padding = padding,
            saveLabel = (if (state.isEditMode) "Save changes" else "Create invoice") + if (count == 0) "" else " · $totalLabel",
            onSave = { onEvent(AddEditInvoiceEvent.OnGenerateInvoice) },
            isSaving = state.isSaving,
            errorSummary = state.error,
            header = { TotalBanner(state) }
        ) {
            FormSection("How to fill it") {
                ChoiceToggle(
                    options = InvoiceMode.entries,
                    selected = state.mode,
                    label = { if (it == InvoiceMode.FROM_TASKS) "From tasks" else "Manual" },
                    icon = { if (it == InvoiceMode.FROM_TASKS) Icons.Default.Checklist else Icons.Default.EditNote },
                    onSelect = { onEvent(AddEditInvoiceEvent.OnModeChange(it)) }
                )
                Text(
                    if (state.mode == InvoiceMode.FROM_TASKS) "Tick finished tasks, then adjust names, quantities or prices below."
                    else "Type each line yourself. Pick a client or type a new one.",
                    color = TechGray, style = MaterialTheme.typography.bodySmall
                )
            }

            FormSection("Bill to") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.mode == InvoiceMode.MANUAL) {
                        ClientChip("New", state.isNewClient, icon = Icons.Default.PersonAdd) { onEvent(AddEditInvoiceEvent.OnNewClientToggle(true)) }
                    }
                    state.clients.forEach { client ->
                        ClientChip(client.name, !state.isNewClient && state.selectedClient?.id == client.id) {
                            onEvent(AddEditInvoiceEvent.OnClientSelected(client))
                        }
                    }
                }
                if (state.isNewClient) {
                    DearlyTextField(
                        value = state.newClientName, onValueChange = { onEvent(AddEditInvoiceEvent.OnNewClientName(it)) },
                        label = "Client name", leadingIcon = Icons.Default.Person, required = true,
                        capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words,
                        error = if (state.showErrors) state.clientError else null
                    )
                    DearlyTextField(
                        value = state.newClientPhone, onValueChange = { onEvent(AddEditInvoiceEvent.OnNewClientPhone(it)) },
                        label = "Phone (optional)", leadingIcon = Icons.Default.Phone,
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone,
                        helper = "They're saved as a new client when you create the invoice"
                    )
                } else if (state.showErrors && state.clientError != null) {
                    Text(state.clientError!!, color = MkonDanger, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (state.mode == InvoiceMode.FROM_TASKS && state.selectedClient != null) {
                val ticked = state.selectedTaskIds
                FormSection(
                    "Finished, unbilled tasks",
                    trailing = {
                        if (state.availableTasks.isNotEmpty()) {
                            val all = state.availableTasks.all { it.id in ticked }
                            TextButton(onClick = { onEvent(AddEditInvoiceEvent.OnSelectAll(!all)) }) {
                                Text(if (all) "Clear all" else "Select all", color = ElectricCyan)
                            }
                        }
                    }
                ) {
                    if (state.availableTasks.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = TechGray)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Nothing to bill for ${state.selectedClient!!.name} yet. Mark their tasks done, or switch to Manual.",
                                color = TechGray, style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        state.availableTasks.forEach { task ->
                            InvoiceTaskRow(task, task.id in ticked) { onEvent(AddEditInvoiceEvent.OnTaskToggle(task.id)) }
                        }
                    }
                }
            }

            FormSection(
                "Invoice lines",
                trailing = {
                    TextButton(onClick = { onEvent(AddEditInvoiceEvent.OnAddLine) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                        Text(" Add line", color = ElectricCyan)
                    }
                }
            ) {
                if (state.lines.isEmpty()) {
                    Text(
                        if (state.mode == InvoiceMode.FROM_TASKS) "Ticked tasks appear here so you can edit them before saving."
                        else "No lines yet. Tap Add line.",
                        color = TechGray, style = MaterialTheme.typography.bodySmall
                    )
                }
                state.lines.forEachIndexed { i, line ->
                    LineEditor(
                        index = i + 1,
                        line = line,
                        showErrors = state.showErrors,
                        onChange = { onEvent(AddEditInvoiceEvent.OnLineChange(it)) },
                        onRemove = { onEvent(AddEditInvoiceEvent.OnRemoveLine(line.key)) }
                    )
                }
                if (state.lines.isNotEmpty()) {
                    HorizontalDivider(color = SurfaceVariantDark)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Total", color = TechGray, modifier = Modifier.weight(1f))
                        Text(money(state.totalAmount), color = PureWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            FormSection("Terms") {
                PickerField(
                    label = "Payment due",
                    value = state.dueDate?.let { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(it)) },
                    placeholder = "On receipt",
                    icon = Icons.Default.Event,
                    onClick = { pickDue = true },
                    onClear = { onEvent(AddEditInvoiceEvent.OnDueDateChange(null)) }
                )
                DearlyTextField(
                    value = state.notes, onValueChange = { onEvent(AddEditInvoiceEvent.OnNotesChange(it)) },
                    label = "Note on this invoice (optional)", leadingIcon = Icons.Default.Notes,
                    singleLine = false, minLines = 2,
                    helper = "Printed above the totals, e.g. a thank-you or a reference number"
                )
                Text(
                    "Logo, business details and payment info come from Settings › Invoice design.",
                    color = TechGray, style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun TotalBanner(state: AddEditInvoiceState) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(MkonNeonGreen.copy(alpha = 0.28f), ElectricCyan.copy(alpha = 0.12f), SurfaceDark)))
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar("Invoice", 52.dp, icon = Icons.Default.ReceiptLong, color = MkonSuccess)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Invoice total · ${state.numberPreview}", color = PureWhite.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                Text(money(state.totalAmount), color = PureWhite, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val n = state.lines.size
                    MetaText(Icons.Default.Checklist, "$n line${if (n == 1) "" else "s"}", PureWhite.copy(alpha = 0.7f))
                    val who = if (state.isNewClient) state.newClientName.ifBlank { "New client" } else state.selectedClient?.name
                    who?.let { MetaText(Icons.Default.Person, it, PureWhite.copy(alpha = 0.7f)) }
                }
            }
        }
    }
}

@Composable
private fun ClientChip(name: String, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Column(
        Modifier.width(72.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.border(if (selected) 3.dp else 0.dp, if (selected) ElectricCyan else Color.Transparent, CircleShape).padding(3.dp)) {
            if (icon != null) Avatar(name, 50.dp, icon = icon, color = SurfaceVariantDark) else Avatar(name, 50.dp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            name, color = if (selected) ElectricCyan else PureWhite, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** One editable line: description, quantity × price, line total and remove. */
@Composable
private fun LineEditor(index: Int, line: LineDraft, showErrors: Boolean, onChange: (LineDraft) -> Unit, onRemove: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianBlack)
            .border(1.dp, SurfaceVariantDark, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(ElectricCyan.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Text("$index", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            if (line.taskId != null) StatusPill("From task", VibrantAmber, Icons.Default.Link) else StatusPill("Manual", ElectricCyan)
            Spacer(Modifier.weight(1f))
            Text(money(line.total), color = PureWhite, fontWeight = FontWeight.Bold)
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Remove line $index", tint = TechGray)
            }
        }
        DearlyTextField(
            value = line.description, onValueChange = { onChange(line.copy(description = it)) },
            label = "Description", error = if (showErrors) line.descriptionError else null
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DearlyTextField(
                value = line.quantity, onValueChange = { onChange(line.copy(quantity = it)) },
                label = "Qty", modifier = Modifier.weight(0.7f),
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                error = if (showErrors) line.quantityError else null
            )
            DearlyTextField(
                value = line.unitPrice, onValueChange = { onChange(line.copy(unitPrice = it)) },
                label = "Unit price", prefix = "KSh ", modifier = Modifier.weight(1.3f),
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                error = if (showErrors) line.priceError else null
            )
        }
    }
}

@Composable
private fun InvoiceTaskRow(task: Task, selected: Boolean, onToggle: () -> Unit) {
    val bg by animateColorAsState(if (selected) ElectricCyan.copy(alpha = 0.10f) else Color.Transparent, label = "sel")
    val amount = task.fixedPriceAmount ?: task.amount ?: 0.0
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onToggle).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (selected) ElectricCyan else Color.Transparent)
                .border(2.dp, if (selected) ElectricCyan else TechGray, CircleShape),
            contentAlignment = Alignment.Center
        ) { if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(task.title, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (task.accumulatedTime > 0) {
                val h = TimeUnit.MILLISECONDS.toHours(task.accumulatedTime)
                val m = TimeUnit.MILLISECONDS.toMinutes(task.accumulatedTime) % 60
                MetaText(Icons.Default.Timer, "${h}h ${m}m tracked")
            }
        }
        Text(money(amount, 0), color = if (selected) PureWhite else TechGray, fontWeight = FontWeight.Bold)
    }
}

package app.mkontech.dearly.features.invoicing.ui.detail

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.contacts.ContactActions
import app.mkontech.dearly.core.domain.model.BillingMode
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.features.invoicing.ui.color
import app.mkontech.dearly.features.invoicing.ui.effectiveStatus
import app.mkontech.dearly.features.invoicing.ui.label
import app.mkontech.dearly.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun InvoiceDetailScreenRoot(
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Int) -> Unit = {},
    viewModel: InvoiceDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Pick up edits made in the invoice form.
    var resumedOnce by remember { mutableStateOf(false) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        if (resumedOnce) viewModel.reload() else resumedOnce = true
        onPauseOrDispose { }
    }

    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onNavigateBack() }

    LaunchedEffect(state.generatedPdf) {
        state.generatedPdf?.let { file ->
            sharePdf(context, file)
            viewModel.onEvent(InvoiceDetailEvent.ResetPdf)
        }
    }

    InvoiceDetailScreen(
        state = state,
        onEvent = { event ->
            if (event is InvoiceDetailEvent.OnBackClick) {
                onNavigateBack()
            } else if (event is InvoiceDetailEvent.OnEdit) {
                state.invoice?.let { onNavigateToEdit(it.id) }
            } else {
                viewModel.onEvent(event)
            }
        }
    )
}

@Composable
fun InvoiceDetailScreen(
    state: InvoiceDetailState,
    onEvent: (InvoiceDetailEvent) -> Unit
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete invoice ${state.number ?: ""}?",
            message = "Its tasks become unbilled again so you can re-invoice them. This can't be undone.",
            onConfirm = { onEvent(InvoiceDetailEvent.OnDelete) },
            onDismiss = { confirmDelete = false }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = state.number ?: "Invoice",
                showAmountsToggle = true,
                showBackButton = true,
                onBackClick = { onEvent(InvoiceDetailEvent.OnBackClick) },
                actions = {
                    IconButton(onClick = { onEvent(InvoiceDetailEvent.OnEdit) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit invoice")
                    }
                    OverflowMenuButton(listOf(deleteAction { confirmDelete = true }))
                }
            )
        }
    ) { padding ->
        val invoice = state.invoice
        val client = state.client
        if (state.isLoading || invoice == null || client == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (state.error != null) Text(state.error, color = TechGray) else CircularProgressIndicator(color = ElectricCyan)
            }
            return@Scaffold
        }
        val status = invoice.effectiveStatus()
        val df = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
        val columns = listOf(TableColumn("Item", 2f), TableColumn("Qty × price", 1.3f), TableColumn("Amount", 1.1f, alignEnd = true))

        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 32.dp)) {
            // Summary banner
            item {
                Box(
                    Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(status.color().copy(alpha = 0.30f), SurfaceDark)))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Total", color = PureWhite.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                            StatusPill(status.label(), status.color())
                        }
                        Text(money(invoice.amount), color = PureWhite, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            MetaText(Icons.Default.CalendarToday, "Issued ${df.format(Date(invoice.issuedDate))}", PureWhite.copy(alpha = 0.7f))
                            invoice.dueDate?.let { MetaText(Icons.Default.Flag, "Due ${df.format(Date(it))}", if (status == InvoiceStatus.OVERDUE) MkonDanger else PureWhite.copy(alpha = 0.7f)) }
                        }
                    }
                }
            }
            // Quick actions
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (invoice.status != InvoiceStatus.PAID) {
                        QuickAction(Icons.Default.Paid, "Mark paid", MkonNeonGreen) { onEvent(InvoiceDetailEvent.OnSetStatus(InvoiceStatus.PAID)) }
                    } else {
                        QuickAction(Icons.Default.Undo, "Unpaid", VibrantAmber) { onEvent(InvoiceDetailEvent.OnSetStatus(InvoiceStatus.SENT)) }
                    }
                    QuickAction(Icons.Default.Share, "Share PDF") { onEvent(InvoiceDetailEvent.OnShareClick) }
                    val phone = client.contactPhone?.takeIf { it.isNotBlank() }
                    QuickAction(Icons.Default.Chat, "WhatsApp", androidx.compose.ui.graphics.Color(0xFF25D366), enabled = phone != null) {
                        ContactActions.whatsApp(context, phone!!, "Hi ${client.name.substringBefore(' ')}, here is invoice ${state.number ?: "#" + invoice.id} for ${app.mkontech.dearly.core.ui.formatMoney(invoice.amount)}.")
                    }
                    QuickAction(Icons.Default.Edit, "Edit", VibrantAmber) { onEvent(InvoiceDetailEvent.OnEdit) }
                }
            }
            // Bill to
            item {
                SectionLabel("Bill to")
                ItemRow(
                    title = client.name,
                    subtitle = listOfNotNull(client.contactPhone, client.email).joinToString(" · ").ifBlank { null },
                    leading = { Avatar(client.name) },
                    onClick = {},
                    showDivider = false
                )
            }
            // Line items table
            item {
                SectionLabel("Line items", trailing = {
                    TextButton(onClick = { onEvent(InvoiceDetailEvent.OnEdit) }) { Text("Edit lines", color = ElectricCyan) }
                })
            }
            item { TableHeader(columns) }
            itemsIndexed(state.lines) { i, line ->
                TableRow(columns, i, onClick = { onEvent(InvoiceDetailEvent.OnEdit) }) { col ->
                    when (col) {
                        0 -> CellText(line.description)
                        1 -> CellText(
                            (if (line.quantity % 1.0 == 0.0) line.quantity.toLong().toString() else line.quantity.toString()) + " × " + money(line.unitPrice, 0),
                            TechGray
                        )
                        else -> CellText(money(line.total, 0), bold = true)
                    }
                }
            }
            if (state.lines.isEmpty()) item { Text("No lines yet. Tap Edit to add them.", color = TechGray, modifier = Modifier.padding(16.dp)) }
            invoice.notes?.takeIf { it.isNotBlank() }?.let { note ->
                item {
                    Row(Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Notes, contentDescription = null, tint = TechGray, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(note, color = TechGray)
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().background(SurfaceDark).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total due", color = PureWhite, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(money(invoice.amount), color = MkonNeonGreen, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                }
            }
            invoice.googleDriveLink?.let {
                item { Spacer(Modifier.height(12.dp)); MetaText(Icons.Default.CloudDone, "Backed up to Google Drive", MkonNeonGreen); }
            }
        }
    }
}

private fun taskAmount(task: Task) = when (task.billingMode) {
    BillingMode.FIXED_PRICE -> task.fixedPriceAmount ?: task.amount ?: 0.0
    BillingMode.NON_BILLABLE -> 0.0
}

private fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
}

package app.mkontech.dearly.features.invoicing.ui

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun InvoiceListScreenRoot(
    onNavigateToCreateInvoice: () -> Unit,
    onNavigateToInvoiceDetail: (Int) -> Unit,
    viewModel: InvoiceListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.pdfToShare) {
        state.pdfToShare?.let { file ->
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
            viewModel.onEvent(InvoiceListEvent.OnPdfShared)
        }
    }

    InvoiceListScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                InvoiceListEvent.OnCreateInvoiceClicked -> onNavigateToCreateInvoice()
                is InvoiceListEvent.OnInvoiceClicked -> onNavigateToInvoiceDetail(event.invoiceId)
                else -> viewModel.onEvent(event)
            }
        }
    )
}

@Composable
fun InvoiceListScreen(
    state: InvoiceListState,
    onEvent: (InvoiceListEvent) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Invoice?>(null) }
    var menuFor by remember { mutableStateOf<Invoice?>(null) }

    pendingDelete?.let { inv ->
        ConfirmDeleteDialog(
            title = "Delete invoice ${state.numberPrefix}${inv.id.toString().padStart(4, '0')}?",
            message = "Its tasks become unbilled again so you can re-invoice them. This can't be undone.",
            onConfirm = { onEvent(InvoiceListEvent.OnDeleteInvoice(inv)) },
            onDismiss = { pendingDelete = null }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = { DearlyTopAppBar(title = "Invoices", showAmountsToggle = true) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEvent(InvoiceListEvent.OnCreateInvoiceClicked) },
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack,
                icon = { Icon(Icons.Default.PostAdd, contentDescription = null) },
                text = { Text("New invoice") }
            )
        }
    ) { padding ->
        val columns = listOf(
            TableColumn("No.", 0.55f),
            TableColumn("Client", 1.5f),
            TableColumn("Issued", 0.95f),
            TableColumn("Amount", 1.25f, alignEnd = true),
            TableColumn("Status", 1.05f, alignEnd = true)
        )
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                HeroHeader(
                    title = money(state.totalUnpaid, 0),
                    subtitle = "Waiting to be paid",
                    stats = listOf(
                        HeroStat("Billed", money(state.totalBilled, 0), Icons.Default.ReceiptLong),
                        HeroStat("Paid", money(state.totalPaid, 0), Icons.Default.Paid, MkonNeonGreen),
                        HeroStat("Unpaid", money(state.totalUnpaid, 0), Icons.Default.HourglassTop, VibrantAmber)
                    ),
                    modifier = Modifier.padding(16.dp),
                    accent = MkonNeonGreen
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    FilterChipRow(InvoiceFilter.entries, state.filter, { it.label }, { onEvent(InvoiceListEvent.OnFilterChange(it)) })
                }
                Spacer(Modifier.height(12.dp))
            }
            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) }
                }
                state.invoices.isEmpty() -> item {
                    EmptyState(
                        Icons.Default.Receipt, "No invoices here",
                        "Bill completed tasks in a couple of taps. Dearly builds the PDF for you.",
                        "New invoice"
                    ) { onEvent(InvoiceListEvent.OnCreateInvoiceClicked) }
                }
                else -> {
                    item { TableHeader(columns, Modifier.padding(horizontal = 0.dp)) }
                    itemsIndexed(state.invoices, key = { _, it -> it.id }) { index, inv ->
                        val status = inv.effectiveStatus()
                        Box {
                            TableRow(
                                columns = columns,
                                index = index,
                                onClick = { onEvent(InvoiceListEvent.OnInvoiceClicked(inv.id)) },
                                onLongClick = { menuFor = inv }
                            ) { col ->
                                when (col) {
                                    0 -> CellText(inv.id.toString().padStart(4, '0'), TechGray, mono = true)
                                    1 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        val name = state.clientNames[inv.clientId] ?: "Unknown"
                                        Avatar(name, 24.dp)
                                        Spacer(Modifier.width(6.dp))
                                        CellText(name)
                                    }
                                    2 -> CellText(shortDate(inv.issuedDate), TechGray)
                                    3 -> CellText(money(inv.amount, 0), PureWhite, bold = true)
                                    else -> StatusPill(status.label(), status.color())
                                }
                            }
                            InvoiceRowMenu(
                                expanded = menuFor == inv,
                                invoice = inv,
                                onDismiss = { menuFor = null },
                                onEvent = onEvent,
                                onDelete = { pendingDelete = inv }
                            )
                        }
                    }
                    item {
                        Text(
                            "Tap a row to open it. Press and hold for quick actions.",
                            color = TechGray,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceRowMenu(
    expanded: Boolean,
    invoice: Invoice,
    onDismiss: () -> Unit,
    onEvent: (InvoiceListEvent) -> Unit,
    onDelete: () -> Unit
) {
    ActionMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        actions = buildList {
            if (invoice.status != InvoiceStatus.PAID) {
                add(MenuAction("Mark paid", Icons.Default.Paid) { onEvent(InvoiceListEvent.OnSetStatus(invoice, InvoiceStatus.PAID)) })
            } else {
                add(MenuAction("Mark unpaid", Icons.Default.Undo) { onEvent(InvoiceListEvent.OnSetStatus(invoice, InvoiceStatus.SENT)) })
            }
            if (invoice.status == InvoiceStatus.DRAFT) {
                add(MenuAction("Mark sent", Icons.Default.Send) { onEvent(InvoiceListEvent.OnSetStatus(invoice, InvoiceStatus.SENT)) })
            }
            add(MenuAction("Share PDF", Icons.Default.Share) { onEvent(InvoiceListEvent.OnShareInvoiceClicked(invoice)) })
            add(MenuAction("Open", Icons.Default.OpenInNew) { onEvent(InvoiceListEvent.OnInvoiceClicked(invoice.id)) })
            add(deleteAction(onDelete))
        }
    )
}

fun InvoiceStatus.label() = name.lowercase().replaceFirstChar { it.uppercase() }

fun InvoiceStatus.color(): Color = when (this) {
    InvoiceStatus.PAID -> MkonNeonGreen
    InvoiceStatus.SENT -> ElectricCyan
    InvoiceStatus.DRAFT -> TechGray
    InvoiceStatus.OVERDUE -> MkonDanger
}

private fun shortDate(millis: Long) = SimpleDateFormat("d MMM yy", Locale.getDefault()).format(Date(millis))

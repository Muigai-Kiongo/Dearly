package com.mkon.dearly.features.invoicing.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mkon.dearly.core.domain.model.Invoice
import com.mkon.dearly.core.domain.model.InvoiceStatus
import com.mkon.dearly.ui.theme.ElectricCyan
import com.mkon.dearly.ui.theme.MkonNeonGreen
import com.mkon.dearly.ui.theme.ObsidianBlack
import com.mkon.dearly.ui.theme.VibrantAmber
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun InvoiceListScreenRoot(
    onNavigateBack: () -> Unit,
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
        },
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceListScreen(
    state: InvoiceListState,
    onEvent: (InvoiceListEvent) -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "INVOICES",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricCyan)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = ObsidianBlack)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(InvoiceListEvent.OnCreateInvoiceClicked) },
                containerColor = ElectricCyan,
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Invoice")
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else if (state.invoices.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No invoices yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.invoices, key = { it.id }) { invoice ->
                    InvoiceItem(
                        invoice = invoice,
                        onShareClick = { onEvent(InvoiceListEvent.OnShareInvoiceClicked(invoice)) },
                        onItemClick = { onEvent(InvoiceListEvent.OnInvoiceClicked(invoice.id)) }
                    )
                }
            }
        }
    }
}

@Composable
fun InvoiceItem(
    invoice: Invoice,
    onShareClick: () -> Unit,
    onItemClick: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onItemClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "INV-#${invoice.id.toString().padStart(4, '0')}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = ElectricCyan
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Issued: ${dateFormatter.format(Date(invoice.issuedDate))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            IconButton(onClick = onShareClick) {
                Icon(Icons.Default.Share, contentDescription = "Share PDF", tint = ElectricCyan)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${String.format(Locale.US, "%.2f", invoice.amount)}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MkonNeonGreen
                )
                
                Surface(
                    color = when (invoice.status) {
                        InvoiceStatus.PAID -> MkonNeonGreen.copy(alpha = 0.2f)
                        InvoiceStatus.SENT -> ElectricCyan.copy(alpha = 0.2f)
                        InvoiceStatus.OVERDUE -> Color.Red.copy(alpha = 0.2f)
                        InvoiceStatus.DRAFT -> VibrantAmber.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = invoice.status.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        color = when (invoice.status) {
                            InvoiceStatus.PAID -> MkonNeonGreen
                            InvoiceStatus.SENT -> ElectricCyan
                            InvoiceStatus.OVERDUE -> Color.Red
                            InvoiceStatus.DRAFT -> VibrantAmber
                        }
                    )
                }
            }
        }
    }
}

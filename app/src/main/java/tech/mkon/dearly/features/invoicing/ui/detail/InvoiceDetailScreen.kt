package tech.mkon.dearly.features.invoicing.ui.detail

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.mkon.dearly.core.domain.model.BillingMode
import tech.mkon.dearly.core.domain.model.Task
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.ui.theme.ElectricCyan
import tech.mkon.dearly.ui.theme.MkonNeonGreen
import tech.mkon.dearly.ui.theme.ObsidianBlack
import tech.mkon.dearly.ui.theme.TechGray
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun InvoiceDetailScreenRoot(
    onNavigateBack: () -> Unit,
    viewModel: InvoiceDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
            } else {
                viewModel.onEvent(event)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailScreen(
    state: InvoiceDetailState,
    onEvent: (InvoiceDetailEvent) -> Unit
) {
    Scaffold(
        topBar = {
            DearlyTopAppBar(
                title = "INVOICE DETAIL",
                showBackButton = true,
                onBackClick = { onEvent(InvoiceDetailEvent.OnBackClick) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(InvoiceDetailEvent.OnShareClick) },
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share PDF")
            }
        },
        containerColor = ObsidianBlack
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else if (state.invoice != null && state.client != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "INVOICE #${state.invoice.id}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Issued: ${dateFormat.format(Date(state.invoice.issuedDate))}",
                            color = TechGray,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        state.invoice.dueDate?.let {
                            Text(
                                text = "Due: ${dateFormat.format(Date(it))}",
                                color = TechGray,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                item {
                    HorizontalDivider(color = TechGray.copy(alpha = 0.3f))
                }

                item {
                    Column {
                        Text(
                            text = "BILL TO",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                        Text(
                            text = state.client.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        state.client.email?.let {
                            Text(text = it, color = TechGray)
                        }
                    }
                }

                item {
                    Text(
                        text = "TASKS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                }

                items(state.tasks) { task ->
                    TaskSummaryItem(task, TechGray)
                }

                item {
                    HorizontalDivider(color = TechGray.copy(alpha = 0.3f))
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL DUE",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(Locale.US, "$%.2f", state.invoice.amount),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MkonNeonGreen,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaskSummaryItem(task: Task, techGray: Color) {
    val amount = when (task.billingMode) {
        BillingMode.FIXED_PRICE -> task.fixedPriceAmount ?: task.amount ?: 0.0
        BillingMode.NON_BILLABLE -> 0.0
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = task.title, color = Color.White, modifier = Modifier.weight(1f))
            Text(
                text = String.format(Locale.US, "$%.2f", amount),
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = if (task.clients.size > 1) {
                "${task.billingMode.name.lowercase().replaceFirstChar { it.uppercase() }} (Shared with ${task.clients.size - 1} others)"
            } else {
                task.billingMode.name.lowercase().replaceFirstChar { it.uppercase() }
            },
            style = MaterialTheme.typography.bodySmall,
            color = techGray
        )
    }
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

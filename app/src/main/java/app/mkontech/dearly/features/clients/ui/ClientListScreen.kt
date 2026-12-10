package app.mkontech.dearly.features.clients.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.contacts.ContactActions
import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.money
import app.mkontech.dearly.features.clients.domain.ClientRepository
import app.mkontech.dearly.ui.theme.*
import javax.inject.Inject

enum class ClientFilter(val label: String) { ALL("All"), OWING("Owing"), CLEARED("Cleared") }

data class ClientListState(
    val clients: List<Client> = emptyList(),
    val totalClients: Int = 0,
    val totalOutstanding: Double = 0.0,
    val owingCount: Int = 0,
    val query: String = "",
    val filter: ClientFilter = ClientFilter.ALL,
    val isLoading: Boolean = true
)

@HiltViewModel
class ClientListViewModel @Inject constructor(
    private val repository: ClientRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(ClientFilter.ALL)

    val state: StateFlow<ClientListState> = combine(
        repository.getClientFinancialSummaries(), query, filter
    ) { all, q, f ->
        val owing = all.filter { (it.pendingDues ?: 0.0) > 0 }
        ClientListState(
            clients = all
                .filter { c ->
                    q.isBlank() || c.name.contains(q, true) || c.email?.contains(q, true) == true ||
                        c.contactPhone?.filter(Char::isDigit)?.contains(q.filter(Char::isDigit).ifEmpty { "\u0000" }) == true
                }
                .filter {
                    when (f) {
                        ClientFilter.ALL -> true
                        ClientFilter.OWING -> (it.pendingDues ?: 0.0) > 0
                        ClientFilter.CLEARED -> (it.pendingDues ?: 0.0) <= 0
                    }
                }
                .sortedBy { it.name.lowercase() },
            totalClients = all.size,
            totalOutstanding = owing.sumOf { it.pendingDues ?: 0.0 },
            owingCount = owing.size,
            query = q,
            filter = f,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ClientListState())

    fun setQuery(q: String) { query.value = q }
    fun setFilter(f: ClientFilter) { filter.value = f }
    fun delete(client: Client) { viewModelScope.launch { repository.deleteClient(client) } }
}

@Composable
fun ClientListScreenRoot(
    viewModel: ClientListViewModel = hiltViewModel(),
    onNavigateToAddClient: () -> Unit,
    onNavigateToClientDetail: (Int) -> Unit,
    onNavigateToEditClient: (Int) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Client?>(null) }

    pendingDelete?.let { c ->
        ConfirmDeleteDialog(
            title = "Delete ${c.name}?",
            message = "Their projects links, invoices, payment plans and subscriptions are deleted too. This can't be undone.",
            onConfirm = { viewModel.delete(c) },
            onDismiss = { pendingDelete = null }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = { DearlyTopAppBar(title = "Clients", showAmountsToggle = true) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddClient,
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack,
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("New client") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item {
                HeroHeader(
                    title = "${state.totalClients} client${if (state.totalClients == 1) "" else "s"}",
                    subtitle = "Who you work for, and who owes you",
                    stats = listOf(
                        HeroStat("Outstanding", money(state.totalOutstanding, 0), Icons.Default.AccountBalanceWallet, MkonDanger),
                        HeroStat("Owing", state.owingCount.toString(), Icons.Default.HourglassTop, VibrantAmber),
                        HeroStat("Cleared", (state.totalClients - state.owingCount).toString(), Icons.Default.Verified, MkonNeonGreen)
                    ),
                    modifier = Modifier.padding(16.dp)
                )
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SearchBarField(state.query, viewModel::setQuery, "Search name, phone or email")
                    FilterChipRow(ClientFilter.entries, state.filter, { it.label }, viewModel::setFilter)
                }
                Spacer(Modifier.height(8.dp))
            }

            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) }
                }
                state.clients.isEmpty() -> item {
                    if (state.totalClients == 0) EmptyState(
                        Icons.Default.Groups, "No clients yet",
                        "Add the people you work for, or import them straight from your phone contacts.",
                        "Add client", onAction = onNavigateToAddClient
                    ) else EmptyState(Icons.Default.SearchOff, "No matches", "Try a different name or filter.")
                }
                else -> items(state.clients, key = { it.id }) { client ->
                    val phone = client.contactPhone?.takeIf { it.isNotBlank() }
                    val email = client.email?.takeIf { it.isNotBlank() }
                    val dues = client.pendingDues ?: 0.0
                    SwipeActions(
                        onEdit = { onNavigateToEditClient(client.id) },
                        onDelete = { pendingDelete = client }
                    ) {
                        ItemRow(
                            title = client.name,
                            subtitle = phone ?: email ?: "No contact details",
                            leading = { Avatar(client.name) },
                            meta = {
                                if (dues > 0) StatusPill("Owes ${money(dues, 0)}", MkonDanger, Icons.Default.ArrowUpward)
                                else StatusPill("Cleared", MkonNeonGreen, Icons.Default.Check)
                            },
                            trailing = {
                                if (phone != null) {
                                    QuickIconButton(Icons.Default.Call, "Call ${client.name}") { ContactActions.call(context, phone) }
                                    Spacer(Modifier.width(6.dp))
                                    QuickIconButton(Icons.AutoMirrored.Filled.Chat, "WhatsApp ${client.name}", Color(0xFF25D366)) {
                                        ContactActions.whatsApp(context, phone)
                                    }
                                }
                            },
                            menu = buildList {
                                if (phone != null) add(MenuAction("Send SMS", Icons.Default.Sms) { ContactActions.sms(context, phone) })
                                if (email != null) add(MenuAction("Email", Icons.Default.Email) { ContactActions.email(context, email) })
                                add(MenuAction("Save to phone contacts", Icons.Default.PersonAddAlt) {
                                    ContactActions.saveToPhonebook(context, client.name, phone, email, client.notes)
                                })
                                add(editAction { onNavigateToEditClient(client.id) })
                                add(deleteAction { pendingDelete = client })
                            },
                            onClick = { onNavigateToClientDetail(client.id) }
                        )
                    }
                }
            }
        }
    }
}

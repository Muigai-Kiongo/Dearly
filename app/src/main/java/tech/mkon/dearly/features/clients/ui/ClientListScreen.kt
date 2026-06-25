package tech.mkon.dearly.features.clients.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.ui.theme.ElectricCyan
import tech.mkon.dearly.ui.theme.ObsidianBlack
import tech.mkon.dearly.ui.theme.PureWhite
import tech.mkon.dearly.ui.theme.SurfaceVariantDark
import tech.mkon.dearly.ui.theme.TechGray
import tech.mkon.dearly.ui.theme.MkonNeonGreen
import tech.mkon.dearly.ui.theme.MkonErrorRed
import java.text.NumberFormat
import java.util.Locale
import tech.mkon.dearly.features.clients.domain.ClientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// --- 1. CONTRACT ---
data class ClientListState(
    val clients: List<Client> = emptyList(),
    val isLoading: Boolean = true,
    val showOnlyDebtors: Boolean = false
)

sealed interface ClientEvent {
    object OnAddClientClicked : ClientEvent
    data class OnDeleteClient(val client: Client) : ClientEvent
    data class OnClientClick(val clientId: Int) : ClientEvent
    object ToggleDebtorsFilter : ClientEvent
}

// --- 2. VIEWMODEL ---
@HiltViewModel
class ClientListViewModel @Inject constructor(
    private val repository: ClientRepository
) : ViewModel() {

    private val _showOnlyDebtors = MutableStateFlow(false)

    val state: StateFlow<ClientListState> = combine(
        repository.getClientFinancialSummaries(),
        _showOnlyDebtors
    ) { clients, showOnlyDebtors ->
        val filteredClients = if (showOnlyDebtors) {
            clients.filter { (it.pendingDues ?: 0.0) > 0 }
        } else {
            clients
        }
        ClientListState(
            clients = filteredClients,
            isLoading = false,
            showOnlyDebtors = showOnlyDebtors
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClientListState()
    )

    fun onEvent(event: ClientEvent) {
        when (event) {
            is ClientEvent.OnAddClientClicked -> {
                // Navigation handled in UI
            }
            is ClientEvent.OnDeleteClient -> {
                viewModelScope.launch { repository.deleteClient(event.client) }
            }
            is ClientEvent.OnClientClick -> {
                // Handled in Root
            }
            is ClientEvent.ToggleDebtorsFilter -> {
                _showOnlyDebtors.value = !_showOnlyDebtors.value
            }
        }
    }
}

// --- 3. COMPOSE UI ---
@Composable
fun ClientListScreenRoot(
    viewModel: ClientListViewModel = hiltViewModel(),
    onNavigateToAddClient: () -> Unit,
    onNavigateToClientDetail: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ClientListScreen(
        state = state,
        onEvent = { event ->
            if (event is ClientEvent.OnAddClientClicked) {
                onNavigateToAddClient()
            } else if (event is ClientEvent.OnClientClick) {
                onNavigateToClientDetail(event.clientId)
            } else {
                viewModel.onEvent(event)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientListScreen(
    state: ClientListState,
    onEvent: (ClientEvent) -> Unit
) {
    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "CLIENTS"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(ClientEvent.OnAddClientClicked) },
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Client")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                FilterChip(
                    selected = state.showOnlyDebtors,
                    onClick = { onEvent(ClientEvent.ToggleDebtorsFilter) },
                    label = { Text("Outstanding Balances") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.1f),
                        selectedLabelColor = ElectricCyan,
                        labelColor = TechGray
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = TechGray,
                        selectedBorderColor = ElectricCyan,
                        borderWidth = 1.dp,
                        selectedBorderWidth = 1.dp,
                        enabled = true,
                        selected = state.showOnlyDebtors
                    )
                )
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            } else if (state.clients.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.showOnlyDebtors) "No clients with outstanding balances." else "No clients yet.",
                        color = TechGray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.clients, key = { it.id }) { client ->
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onEvent(ClientEvent.OnClientClick(client.id)) },
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = SurfaceVariantDark
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = client.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    )
                                    if (client.email != null) {
                                        Text(
                                            text = client.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TechGray
                                        )
                                    }
                                }

                                val pendingAmount = client.pendingDues ?: 0.0
                                val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("en", "KE"))
                                val formattedAmount = try {
                                    currencyFormatter.format(pendingAmount).replace("KES", "KSh")
                                } catch (e: Exception) {
                                    "KSh ${String.format(Locale.getDefault(), "%.2f", pendingAmount)}"
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (pendingAmount > 0) formattedAmount else "CLEARED",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (pendingAmount > 0) MkonErrorRed else MkonNeonGreen,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "OUTSTANDING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TechGray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

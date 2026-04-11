package com.mkon.dearly.features.clients.ui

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
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.features.clients.domain.ClientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// --- 1. CONTRACT ---
data class ClientListState(
    val clients: List<Client> = emptyList(),
    val isLoading: Boolean = true
)

sealed interface ClientEvent {
    object OnAddClientClicked : ClientEvent
    data class OnDeleteClient(val client: Client) : ClientEvent
    data class OnClientClick(val clientId: Int) : ClientEvent
}

// --- 2. VIEWMODEL ---
@HiltViewModel
class ClientListViewModel @Inject constructor(
    private val repository: ClientRepository
) : ViewModel() {

    val state: StateFlow<ClientListState> = repository.getAllClients()
        .map { ClientListState(clients = it, isLoading = false) }
        .stateIn(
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
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Clients", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "${state.clients.size} Total Clients",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEvent(ClientEvent.OnAddClientClicked) }) {
                Icon(Icons.Default.Add, contentDescription = "Add Client")
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.clients.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No clients yet. Let's get some work!")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.clients, key = { it.id }) { client ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEvent(ClientEvent.OnClientClick(client.id)) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = client.name, style = MaterialTheme.typography.titleMedium)
                            if (client.email != null) {
                                Text(
                                    text = client.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.mkon.dearly.features.clients.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.navigation.ClientDetailRoute
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClientDetailState(
    val client: Client? = null,
    val projects: List<Project> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ClientDetailViewModel @Inject constructor(
    private val clientRepository: ClientRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<ClientDetailRoute>()

    val state: StateFlow<ClientDetailState> = combine(
        flow { emit(clientRepository.getClientById(navArgs.clientId)) },
        projectRepository.getAllProjects().map { projects -> projects.filter { it.clientId == navArgs.clientId } }
    ) { client, projects ->
        ClientDetailState(client = client, projects = projects, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClientDetailState()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreenRoot(
    viewModel: ClientDetailViewModel = hiltViewModel(),
    onNavigateToEditClient: (Int) -> Unit,
    onNavigateToAddProject: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.client?.name ?: "Client Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    state.client?.let { client ->
                        IconButton(onClick = { onNavigateToEditClient(client.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Client")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            state.client?.let { client ->
                FloatingActionButton(onClick = { onNavigateToAddProject(client.id) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Project")
                }
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                state.client?.email?.let { email ->
                    Text("Email: $email", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                Text("Projects for this client:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (state.projects.isEmpty()) {
                    Text("No projects yet.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.projects) { project ->
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(project.title)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

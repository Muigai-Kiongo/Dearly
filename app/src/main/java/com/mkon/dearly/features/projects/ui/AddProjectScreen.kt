package com.mkon.dearly.features.projects.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val clientRepository: ClientRepository
) : ViewModel() {
    var title by mutableStateOf("")
    var selectedClient by mutableStateOf<Client?>(null)
    var isSaved by mutableStateOf(false)
    var isDropdownExpanded by mutableStateOf(false)

    val clients = clientRepository.getAllClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveProject() {
        val clientId = selectedClient?.id ?: return
        if (title.isBlank()) return
        viewModelScope.launch {
            projectRepository.addProject(Project(id = 0, clientId = clientId, title = title))
            isSaved = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProjectScreenRoot(
    viewModel: AddProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    if (viewModel.isSaved) {
        LaunchedEffect(Unit) { onNavigateBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add New Project") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::saveProject) {
                Icon(Icons.Default.Check, contentDescription = "Save")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            
            val clients by viewModel.clients.collectAsStateWithLifecycle()
            
            ExposedDropdownMenuBox(
                expanded = viewModel.isDropdownExpanded,
                onExpandedChange = { viewModel.isDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = viewModel.selectedClient?.name ?: "Select Client",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Client") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = viewModel.isDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = viewModel.isDropdownExpanded,
                    onDismissRequest = { viewModel.isDropdownExpanded = false }
                ) {
                    clients.forEach { client ->
                        DropdownMenuItem(
                            text = { Text(client.name) },
                            onClick = {
                                viewModel.selectedClient = client
                                viewModel.isDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = viewModel.title,
                onValueChange = { viewModel.title = it },
                label = { Text("Project Title") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
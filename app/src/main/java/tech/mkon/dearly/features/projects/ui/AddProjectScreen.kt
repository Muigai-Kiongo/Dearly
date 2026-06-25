package tech.mkon.dearly.features.projects.ui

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
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Project
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.features.clients.domain.ClientRepository
import tech.mkon.dearly.features.projects.domain.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val clientRepository: ClientRepository,
    savedStateHandle: androidx.lifecycle.SavedStateHandle
) : ViewModel() {
    private val projectId: Int? = savedStateHandle["projectId"]
    var title by mutableStateOf("")
    val selectedClients = mutableStateListOf<Client>()
    var isSaved by mutableStateOf(false)
    var isDropdownExpanded by mutableStateOf(false)

    val isEditing get() = projectId != null

    val clients = clientRepository.getAllClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        projectId?.let { id ->
            viewModelScope.launch {
                projectRepository.getProjectById(id)?.let { project ->
                    title = project.title
                    selectedClients.clear()
                    selectedClients.addAll(project.clients)
                }
            }
        }
    }

    fun toggleClient(client: Client) {
        if (selectedClients.contains(client)) {
            selectedClients.remove(client)
        } else {
            selectedClients.add(client)
        }
    }

    fun saveProject() {
        if (title.isBlank() || selectedClients.isEmpty()) return
        viewModelScope.launch {
            val project = Project(
                id = projectId ?: 0,
                title = title,
                clients = selectedClients.toList()
            )
            if (projectId == null) {
                projectRepository.addProject(project)
            } else {
                projectRepository.updateProject(project)
            }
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
            DearlyTopAppBar(
                title = if (viewModel.isEditing) "EDIT PROJECT" else "ADD NEW PROJECT",
                showBackButton = true,
                onBackClick = onNavigateBack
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
                    value = if (viewModel.selectedClients.isEmpty()) "Select Clients" else viewModel.selectedClients.joinToString { it.name },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Clients") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = viewModel.isDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = viewModel.isDropdownExpanded,
                    onDismissRequest = { viewModel.isDropdownExpanded = false }
                ) {
                    clients.forEach { client ->
                        val isSelected = viewModel.selectedClients.contains(client)
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Checkbox(checked = isSelected, onCheckedChange = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(client.name)
                                }
                            },
                            onClick = {
                                viewModel.toggleClient(client)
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
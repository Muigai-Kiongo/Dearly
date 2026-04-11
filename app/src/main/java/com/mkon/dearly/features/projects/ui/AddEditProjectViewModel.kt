package com.mkon.dearly.features.projects.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.core.domain.model.Project
import com.mkon.dearly.core.navigation.AddEditProjectRoute
import com.mkon.dearly.features.clients.domain.ClientRepository
import com.mkon.dearly.features.projects.domain.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddEditProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val clientRepository: ClientRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val navArgs = savedStateHandle.toRoute<AddEditProjectRoute>()
    
    var title by mutableStateOf("")
    var selectedClient by mutableStateOf<Client?>(null)
    var isSaved by mutableStateOf(false)
    var isDropdownExpanded by mutableStateOf(false)
    var isEditMode by mutableStateOf(false)

    val clients = clientRepository.getAllClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        navArgs.projectId?.let { id ->
            isEditMode = true
            viewModelScope.launch {
                projectRepository.getProjectById(id)?.let { project ->
                    title = project.title
                    clientRepository.getClientById(project.clientId)?.let { client ->
                        selectedClient = client
                    }
                }
            }
        } ?: run {
            navArgs.clientId?.let { clientId ->
                viewModelScope.launch {
                    clientRepository.getClientById(clientId)?.let { client ->
                        selectedClient = client
                    }
                }
            }
        }
    }

    fun saveProject() {
        val clientId = selectedClient?.id ?: return
        if (title.isBlank()) return
        viewModelScope.launch {
            projectRepository.addProject(
                Project(
                    id = navArgs.projectId ?: 0, 
                    clientId = clientId, 
                    title = title
                )
            )
            isSaved = true
        }
    }
}

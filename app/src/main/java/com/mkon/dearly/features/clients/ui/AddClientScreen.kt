package com.mkon.dearly.features.clients.ui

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
import androidx.lifecycle.viewModelScope
import com.mkon.dearly.core.domain.model.Client
import com.mkon.dearly.features.clients.domain.ClientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddClientViewModel @Inject constructor(
    private val repository: ClientRepository
) : ViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var isSaved by mutableStateOf(false)

    fun saveClient() {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addClient(Client(id = 0, name = name, email = email.ifBlank { null }))
            isSaved = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddClientScreenRoot(
    viewModel: AddClientViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    if (viewModel.isSaved) {
        LaunchedEffect(Unit) { onNavigateBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add New Client") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::saveClient) {
                Icon(Icons.Default.Check, contentDescription = "Save")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(value = viewModel.name, onValueChange = { viewModel.name = it }, label = { Text("Client Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.email, onValueChange = { viewModel.email = it }, label = { Text("Email (Optional)") }, modifier = Modifier.fillMaxWidth())
        }
    }
}
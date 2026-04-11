package com.mkon.dearly.features.tasks.ui.addedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AddEditTaskScreenRoot(
    viewModel: AddEditTaskViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.hasTaskBeenSaved) {
        if (state.hasTaskBeenSaved) {
            onNavigateBack()
        }
    }

    AddEditTaskScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskScreen(
    state: AddEditTaskState,
    onEvent: (AddEditTaskEvent) -> Unit,
    onNavigateBack: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = state.deadline ?: System.currentTimeMillis()
    )
    
    if (state.isDatePickerVisible) {
        DatePickerDialog(
            onDismissRequest = { onEvent(AddEditTaskEvent.OnDatePickerVisibilityChange(false)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(AddEditTaskEvent.OnDeadlineChange(datePickerState.selectedDateMillis))
                        onEvent(AddEditTaskEvent.OnDatePickerVisibilityChange(false))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(AddEditTaskEvent.OnDatePickerVisibilityChange(false)) }) {
                    Text("Cancel")
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                    todayContentColor = MaterialTheme.colorScheme.primary,
                    todayDateBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        if (state.title.isEmpty()) "NEW TASK" else "EDIT TASK",
                        style = MaterialTheme.typography.titleLarge
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(AddEditTaskEvent.OnSaveTaskClicked) },
                containerColor = if (state.title.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (state.title.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save Task")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Client Dropdown
            ExposedDropdownMenuBox(
                expanded = state.isClientDropdownExpanded,
                onExpandedChange = { onEvent(AddEditTaskEvent.OnClientDropdownExpandedChange(it)) }
            ) {
                OutlinedTextField(
                    value = state.selectedClient?.name ?: "Personal Task (No Client)",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Assign to Client") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = state.isClientDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
                ExposedDropdownMenu(
                    expanded = state.isClientDropdownExpanded,
                    onDismissRequest = { onEvent(AddEditTaskEvent.OnClientDropdownExpandedChange(false)) }
                ) {
                    DropdownMenuItem(
                        text = { Text("Personal Task (No Client)") },
                        onClick = {
                            onEvent(AddEditTaskEvent.OnClientSelected(null))
                            onEvent(AddEditTaskEvent.OnClientDropdownExpandedChange(false))
                        }
                    )
                    state.clients.forEach { client ->
                        DropdownMenuItem(
                            text = { Text(client.name) },
                            onClick = {
                                onEvent(AddEditTaskEvent.OnClientSelected(client))
                                onEvent(AddEditTaskEvent.OnClientDropdownExpandedChange(false))
                            }
                        )
                    }
                }
            }

            // Project Dropdown
            ExposedDropdownMenuBox(
                expanded = state.isProjectDropdownExpanded,
                onExpandedChange = { onEvent(AddEditTaskEvent.OnProjectDropdownExpandedChange(it)) }
            ) {
                OutlinedTextField(
                    value = state.selectedProject?.title ?: "No Project",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Assign to Project") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = state.isProjectDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
                ExposedDropdownMenu(
                    expanded = state.isProjectDropdownExpanded,
                    onDismissRequest = { onEvent(AddEditTaskEvent.OnProjectDropdownExpandedChange(false)) }
                ) {
                    DropdownMenuItem(
                        text = { Text("No Project") },
                        onClick = {
                            onEvent(AddEditTaskEvent.OnProjectSelected(null))
                            onEvent(AddEditTaskEvent.OnProjectDropdownExpandedChange(false))
                        }
                    )
                    state.projects.filter { it.clientId == state.selectedClient?.id || state.selectedClient == null }.forEach { project ->
                        DropdownMenuItem(
                            text = { Text(project.title) },
                            onClick = {
                                onEvent(AddEditTaskEvent.OnProjectSelected(project))
                                onEvent(AddEditTaskEvent.OnProjectDropdownExpandedChange(false))
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = { onEvent(AddEditTaskEvent.OnTitleChange(it)) },
                label = { Text("Task Title") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = { onEvent(AddEditTaskEvent.OnDescriptionChange(it)) },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            )

            // Deadline Picker
            val deadlineText = state.deadline?.let {
                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it))
            } ?: "No deadline set"

            Box(modifier = Modifier.fillMaxWidth().clickable { onEvent(AddEditTaskEvent.OnDatePickerVisibilityChange(true)) }) {
                OutlinedTextField(
                    value = deadlineText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Deadline") },
                    leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLeadingIconColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

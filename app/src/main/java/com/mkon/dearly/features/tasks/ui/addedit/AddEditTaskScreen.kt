package com.mkon.dearly.features.tasks.ui.addedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mkon.dearly.core.domain.model.BillingMode
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AddEditTaskScreenRoot(
    onNavigateBack: () -> Unit,
    viewModel: AddEditTaskViewModel = hiltViewModel()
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
        DatePickerModal(
            onDateSelected = { onEvent(AddEditTaskEvent.OnDeadlineChange(it)) },
            onDismiss = { onEvent(AddEditTaskEvent.OnDatePickerVisibilityChange(false)) }
        )
    }

    if (state.isScheduledDatePickerVisible) {
        DatePickerModal(
            onDateSelected = { onEvent(AddEditTaskEvent.OnScheduledDateChange(it)) },
            onDismiss = { onEvent(AddEditTaskEvent.OnScheduledDatePickerVisibilityChange(false)) }
        )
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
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

            // Scheduled Date Picker
            val scheduledText = state.scheduledDate?.let {
                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it))
            } ?: "Not scheduled"

            Box(modifier = Modifier.fillMaxWidth().clickable { onEvent(AddEditTaskEvent.OnScheduledDatePickerVisibilityChange(true)) }) {
                OutlinedTextField(
                    value = scheduledText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Schedule for Date (Agile Target)") },
                    leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, tint = Color(0xFF00F0FF)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLeadingIconColor = Color(0xFF00F0FF)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bill Client for this Task?", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = state.isBillable,
                    onCheckedChange = { onEvent(AddEditTaskEvent.OnBillableChange(it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }

            if (state.isBillable) {
                OutlinedTextField(
                    value = state.fixedPriceAmount,
                    onValueChange = { onEvent(AddEditTaskEvent.OnFixedPriceAmountChange(it)) },
                    label = { Text("Price ($)") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerModal(
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onDateSelected(datePickerState.selectedDateMillis)
                onDismiss()
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

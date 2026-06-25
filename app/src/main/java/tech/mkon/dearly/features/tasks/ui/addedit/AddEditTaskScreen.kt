package tech.mkon.dearly.features.tasks.ui.addedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.mkon.dearly.core.domain.model.BillingMode
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.ui.theme.ElectricCyan
import tech.mkon.dearly.ui.theme.ObsidianBlack
import tech.mkon.dearly.ui.theme.SurfaceDark
import tech.mkon.dearly.ui.theme.TechGray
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
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = if (state.title.isEmpty()) "NEW TASK" else "EDIT TASK",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(AddEditTaskEvent.OnSaveTaskClicked) },
                containerColor = if (state.title.isNotBlank()) ElectricCyan else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (state.title.isNotBlank()) ObsidianBlack else MaterialTheme.colorScheme.onSurfaceVariant,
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
            // Clients Multi-select Dropdown
            val selectedClientsText = if (state.selectedClients.isEmpty()) "Personal Task (No Client)"
            else state.selectedClients.joinToString(", ") { it.name }

            ExposedDropdownMenuBox(
                expanded = state.isClientDropdownExpanded,
                onExpandedChange = { onEvent(AddEditTaskEvent.OnClientDropdownExpandedChange(it)) }
            ) {
                OutlinedTextField(
                    value = selectedClientsText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Assign to Clients") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = state.isClientDropdownExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark
                    )
                )
                ExposedDropdownMenu(
                    expanded = state.isClientDropdownExpanded,
                    onDismissRequest = { onEvent(AddEditTaskEvent.OnClientDropdownExpandedChange(false)) }
                ) {
                    state.clients.forEach { client ->
                        val isSelected = state.selectedClients.any { it.id == client.id }
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(client.name)
                                }
                            },
                            onClick = {
                                val newSelectedClients = if (isSelected) {
                                    state.selectedClients.filter { it.id != client.id }
                                } else {
                                    state.selectedClients + client
                                }
                                onEvent(AddEditTaskEvent.OnClientsChanged(newSelectedClients))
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark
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
                    state.projects.filter { project ->
                        state.selectedClients.isEmpty() || project.clients.any { pc ->
                            state.selectedClients.any { sc -> sc.id == pc.id }
                        }
                    }.forEach { project ->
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
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark
                )
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = { onEvent(AddEditTaskEvent.OnDescriptionChange(it)) },
                label = { Text("Description") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark
                )
            )

            // Deadline Picker
            val deadlineText = state.deadline?.let {
                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it))
            } ?: "No deadline set"

            Box(modifier = Modifier
                .fillMaxWidth()
                .clickable { onEvent(AddEditTaskEvent.OnDatePickerVisibilityChange(true)) }) {
                OutlinedTextField(
                    value = deadlineText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Deadline") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = TechGray.copy(alpha = 0.5f),
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLeadingIconColor = ElectricCyan,
                        disabledContainerColor = SurfaceDark
                    )
                )
            }

            // Scheduled Date Picker
            val scheduledText = state.scheduledDate?.let {
                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it))
            } ?: "Not scheduled"

            Box(modifier = Modifier
                .fillMaxWidth()
                .clickable { onEvent(AddEditTaskEvent.OnScheduledDatePickerVisibilityChange(true)) }) {
                OutlinedTextField(
                    value = scheduledText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Schedule for Date (Agile Target)") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = TechGray.copy(alpha = 0.5f),
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLeadingIconColor = ElectricCyan,
                        disabledContainerColor = SurfaceDark
                    )
                )
            }

            // Payment Plan Section
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = TechGray.copy(alpha = 0.2f))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("PAYMENT PLAN", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                Switch(
                    checked = state.isBillable,
                    onCheckedChange = { onEvent(AddEditTaskEvent.OnBillableChange(it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ElectricCyan,
                        checkedTrackColor = ElectricCyan.copy(alpha = 0.5f)
                    )
                )
            }

            if (state.isBillable) {
                Text("BILL TO (SCROLL TO TOGGLE):", style = MaterialTheme.typography.labelSmall, color = TechGray)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(state.clients) { client ->
                        val isSelected = state.selectedClients.any { it.id == client.id }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val newSelectedClients = if (isSelected) {
                                    state.selectedClients.filter { it.id != client.id }
                                } else {
                                    state.selectedClients + client
                                }
                                onEvent(AddEditTaskEvent.OnClientsChanged(newSelectedClients))
                            },
                            label = { Text(client.name.uppercase()) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.15f),
                                selectedLabelColor = ElectricCyan,
                                selectedLeadingIconColor = ElectricCyan,
                                containerColor = SurfaceDark,
                                labelColor = TechGray
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = TechGray.copy(alpha = 0.5f),
                                selectedBorderColor = ElectricCyan,
                                borderWidth = 1.dp
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = state.fixedPriceAmount,
                    onValueChange = { onEvent(AddEditTaskEvent.OnFixedPriceAmountChange(it)) },
                    label = { Text("Quoted Price ($)") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark
                    )
                )

                OutlinedTextField(
                    value = state.taskAmount,
                    onValueChange = { onEvent(AddEditTaskEvent.OnTaskAmountChange(it)) },
                    label = { Text("Billable Amount ($)") },
                    prefix = { Text("$") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark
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

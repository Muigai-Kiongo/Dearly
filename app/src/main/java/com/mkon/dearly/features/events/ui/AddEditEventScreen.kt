package com.mkon.dearly.features.events.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mkon.dearly.core.domain.model.RepeatFrequency
import com.mkon.dearly.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddEditEventViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            onNavigateBack()
        }
    }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    if (showStartDatePicker) {
        DatePickerModal(
            initialDateMillis = state.startTime,
            onDateSelected = { millis ->
                millis?.let {
                    val current = Calendar.getInstance().apply { timeInMillis = state.startTime }
                    val selected = Calendar.getInstance().apply { timeInMillis = it }
                    current.set(Calendar.YEAR, selected.get(Calendar.YEAR))
                    current.set(Calendar.DAY_OF_YEAR, selected.get(Calendar.DAY_OF_YEAR))
                    viewModel.onEvent(AddEditEventEvent.OnStartTimeChange(current.timeInMillis))
                }
            },
            onDismiss = { showStartDatePicker = false }
        )
    }

    if (showStartTimePicker) {
        TimePickerModal(
            initialTimeMillis = state.startTime,
            onTimeSelected = { hour, minute ->
                val current = Calendar.getInstance().apply { timeInMillis = state.startTime }
                current.set(Calendar.HOUR_OF_DAY, hour)
                current.set(Calendar.MINUTE, minute)
                viewModel.onEvent(AddEditEventEvent.OnStartTimeChange(current.timeInMillis))
            },
            onDismiss = { showStartTimePicker = false }
        )
    }

    if (showEndDatePicker) {
        DatePickerModal(
            initialDateMillis = state.endTime,
            onDateSelected = { millis ->
                millis?.let {
                    val current = Calendar.getInstance().apply { timeInMillis = state.endTime }
                    val selected = Calendar.getInstance().apply { timeInMillis = it }
                    current.set(Calendar.YEAR, selected.get(Calendar.YEAR))
                    current.set(Calendar.DAY_OF_YEAR, selected.get(Calendar.DAY_OF_YEAR))
                    viewModel.onEvent(AddEditEventEvent.OnEndTimeChange(current.timeInMillis))
                }
            },
            onDismiss = { showEndDatePicker = false }
        )
    }

    if (showEndTimePicker) {
        TimePickerModal(
            initialTimeMillis = state.endTime,
            onTimeSelected = { hour, minute ->
                val current = Calendar.getInstance().apply { timeInMillis = state.endTime }
                current.set(Calendar.HOUR_OF_DAY, hour)
                current.set(Calendar.MINUTE, minute)
                viewModel.onEvent(AddEditEventEvent.OnEndTimeChange(current.timeInMillis))
            },
            onDismiss = { showEndTimePicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    val isEditing = state.title.isNotEmpty() || state.description.isNotEmpty()
                    Text(
                        if (isEditing) "Edit Event" else "New Event",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.onEvent(AddEditEventEvent.OnSaveClick) },
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save Event")
            }
        },
        containerColor = ObsidianBlack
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
                onExpandedChange = { viewModel.onEvent(AddEditEventEvent.OnClientDropdownExpandedChange(it)) }
            ) {
                OutlinedTextField(
                    value = state.selectedClient?.name ?: "Personal Event (No Client)",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Assign to Client") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = state.isClientDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedLabelColor = ElectricCyan,
                        unfocusedLabelColor = TechGray
                    )
                )
                ExposedDropdownMenu(
                    expanded = state.isClientDropdownExpanded,
                    onDismissRequest = { viewModel.onEvent(AddEditEventEvent.OnClientDropdownExpandedChange(false)) },
                    modifier = Modifier.background(SurfaceDark)
                ) {
                    DropdownMenuItem(
                        text = { Text("Personal Event (No Client)", color = PureWhite) },
                        onClick = {
                            viewModel.onEvent(AddEditEventEvent.OnClientSelected(null))
                            viewModel.onEvent(AddEditEventEvent.OnClientDropdownExpandedChange(false))
                        }
                    )
                    state.clients.forEach { client ->
                        DropdownMenuItem(
                            text = { Text(client.name, color = PureWhite) },
                            onClick = {
                                viewModel.onEvent(AddEditEventEvent.OnClientSelected(client))
                                viewModel.onEvent(AddEditEventEvent.OnClientDropdownExpandedChange(false))
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = { viewModel.onEvent(AddEditEventEvent.OnTitleChange(it)) },
                label = { Text("Event Title") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceVariantDark,
                    unfocusedContainerColor = SurfaceVariantDark,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                    focusedLabelColor = ElectricCyan,
                    unfocusedLabelColor = TechGray
                )
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = { viewModel.onEvent(AddEditEventEvent.OnDescriptionChange(it)) },
                label = { Text("Description (Optional)") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceVariantDark,
                    unfocusedContainerColor = SurfaceVariantDark,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                    focusedLabelColor = ElectricCyan,
                    unfocusedLabelColor = TechGray
                )
            )

            OutlinedTextField(
                value = state.location,
                onValueChange = { viewModel.onEvent(AddEditEventEvent.OnLocationChange(it)) },
                label = { Text("Location (Optional)") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = ElectricCyan) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceVariantDark,
                    unfocusedContainerColor = SurfaceVariantDark,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                    focusedLabelColor = ElectricCyan,
                    unfocusedLabelColor = TechGray
                )
            )

            // Start Time
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateTimePickerField(
                    label = "Start Date",
                    value = formatDate(state.startTime),
                    icon = Icons.Default.DateRange,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartDatePicker = true }
                )
                DateTimePickerField(
                    label = "Start Time",
                    value = formatTime(state.startTime),
                    icon = Icons.Default.AccessTime,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartTimePicker = true }
                )
            }

            // End Time
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateTimePickerField(
                    label = "End Date",
                    value = formatDate(state.endTime),
                    icon = Icons.Default.DateRange,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndDatePicker = true }
                )
                DateTimePickerField(
                    label = "End Time",
                    value = formatTime(state.endTime),
                    icon = Icons.Default.AccessTime,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndTimePicker = true }
                )
            }

            // Repeat Frequency Dropdown
            ExposedDropdownMenuBox(
                expanded = state.isRepeatDropdownExpanded,
                onExpandedChange = { viewModel.onEvent(AddEditEventEvent.OnRepeatDropdownExpandedChange(it)) }
            ) {
                OutlinedTextField(
                    value = state.repeatFrequency.name.lowercase().replaceFirstChar { it.uppercase() },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Repeat") },
                    leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null, tint = ElectricCyan) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = state.isRepeatDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedLabelColor = ElectricCyan,
                        unfocusedLabelColor = TechGray
                    )
                )
                ExposedDropdownMenu(
                    expanded = state.isRepeatDropdownExpanded,
                    onDismissRequest = { viewModel.onEvent(AddEditEventEvent.OnRepeatDropdownExpandedChange(false)) },
                    modifier = Modifier.background(SurfaceDark)
                ) {
                    RepeatFrequency.values().forEach { frequency ->
                        DropdownMenuItem(
                            text = { Text(frequency.name.lowercase().replaceFirstChar { it.uppercase() }, color = PureWhite) },
                            onClick = {
                                viewModel.onEvent(AddEditEventEvent.OnRepeatFrequencySelected(frequency))
                                viewModel.onEvent(AddEditEventEvent.OnRepeatDropdownExpandedChange(false))
                            }
                        )
                    }
                }
            }

            // Reminder Dropdown
            val reminderOptions = listOf(
                null to "No Reminder",
                0 to "At time of event",
                5 to "5 minutes before",
                15 to "15 minutes before",
                30 to "30 minutes before",
                60 to "1 hour before",
                1440 to "1 day before"
            )

            ExposedDropdownMenuBox(
                expanded = state.isReminderDropdownExpanded,
                onExpandedChange = { viewModel.onEvent(AddEditEventEvent.OnReminderDropdownExpandedChange(it)) }
            ) {
                OutlinedTextField(
                    value = reminderOptions.find { it.first == state.reminderMinutesBefore }?.second ?: "No Reminder",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Reminder") },
                    leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null, tint = ElectricCyan) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = state.isReminderDropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = TechGray.copy(alpha = 0.5f),
                        focusedLabelColor = ElectricCyan,
                        unfocusedLabelColor = TechGray
                    )
                )
                ExposedDropdownMenu(
                    expanded = state.isReminderDropdownExpanded,
                    onDismissRequest = { viewModel.onEvent(AddEditEventEvent.OnReminderDropdownExpandedChange(false)) },
                    modifier = Modifier.background(SurfaceDark)
                ) {
                    reminderOptions.forEach { (minutes, label) ->
                        DropdownMenuItem(
                            text = { Text(label, color = PureWhite) },
                            onClick = {
                                viewModel.onEvent(AddEditEventEvent.OnReminderMinutesSelected(minutes))
                                viewModel.onEvent(AddEditEventEvent.OnReminderDropdownExpandedChange(false))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DateTimePickerField(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(modifier = modifier.clickable { onClick() }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, tint = ElectricCyan) },
            modifier = Modifier.fillMaxWidth(),
            enabled = false,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                disabledContainerColor = SurfaceVariantDark,
                disabledTextColor = PureWhite,
                disabledBorderColor = TechGray.copy(alpha = 0.5f),
                disabledLabelColor = TechGray,
                disabledLeadingIconColor = ElectricCyan
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerModal(
    initialDateMillis: Long,
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onDateSelected(datePickerState.selectedDateMillis)
                onDismiss()
            }) {
                Text("OK", color = ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TechGray)
            }
        },
        colors = DatePickerDefaults.colors(
            containerColor = SurfaceDark
        )
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModal(
    initialTimeMillis: Long,
    onTimeSelected: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initialTimeMillis }
    val timePickerState = rememberTimePickerState(
        initialHour = calendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = calendar.get(Calendar.MINUTE)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onTimeSelected(timePickerState.hour, timePickerState.minute)
                onDismiss()
            }) {
                Text("OK", color = ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TechGray)
            }
        },
        text = {
            TimePicker(state = timePickerState)
        },
        containerColor = SurfaceDark
    )
}

fun formatDate(millis: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(millis))
}

fun formatTime(millis: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
}

package app.mkontech.dearly.features.events.ui

import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Event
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
import app.mkontech.dearly.core.domain.model.RepeatFrequency
import app.mkontech.dearly.ui.theme.*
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
                    val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = it }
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
                    val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = it }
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

    var confirmDeleteEvent by remember { mutableStateOf(false) }
    if (confirmDeleteEvent) {
        app.mkontech.dearly.core.ui.components.ConfirmDeleteDialog(
            title = "Delete this event?",
            message = "It's removed from Dearly and from Google Calendar if synced. This can't be undone.",
            onConfirm = { viewModel.deleteEvent() },
            onDismiss = { confirmDeleteEvent = false }
        )
    }

    val reminderOptions = listOf<Int?>(null, 0, 5, 15, 30, 60, 1440)
    fun reminderLabel(m: Int?) = when (m) {
        null -> "No reminder"
        0 -> "At the start"
        60 -> "1 hour before"
        1440 -> "1 day before"
        else -> "$m minutes before"
    }
    val dateFmt = java.text.SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
    val timeFmt = java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
    val durationMin = ((state.endTime - state.startTime) / 60_000L).coerceAtLeast(0)

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = if (viewModel.isEditMode) "Edit event" else "New event",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    if (viewModel.isEditMode) {
                        IconButton(onClick = { confirmDeleteEvent = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete event", tint = MkonDanger)
                        }
                    }
                }
            )
        }
    ) { padding ->
        app.mkontech.dearly.core.ui.form.FormScaffoldContent(
            padding = padding,
            saveLabel = if (viewModel.isEditMode) "Save changes" else "Add event",
            onSave = { viewModel.onEvent(AddEditEventEvent.OnSaveClick) },
            errorSummary = if (state.showErrors && (state.titleError != null || state.endError != null)) "Fix the highlighted fields" else null,
            header = {
                app.mkontech.dearly.core.ui.form.FormHeader(
                    title = if (viewModel.isEditMode) "Edit event" else "New event",
                    subtitle = "A meeting, call or anything with a time",
                    icon = androidx.compose.material.icons.Icons.Default.let { it.Event },
                    accent = androidx.compose.ui.graphics.Color(0xFF448AFF)
                )
            }
        ) {
            app.mkontech.dearly.core.ui.form.FormSection("Event") {
                app.mkontech.dearly.core.ui.form.DearlyTextField(
                    value = state.title,
                    onValueChange = { viewModel.onEvent(AddEditEventEvent.OnTitleChange(it)) },
                    label = "Title",
                    required = true,
                    leadingIcon = Icons.Default.Event,
                    error = state.titleError
                )
                app.mkontech.dearly.core.ui.form.DearlyTextField(
                    value = state.location,
                    onValueChange = { viewModel.onEvent(AddEditEventEvent.OnLocationChange(it)) },
                    label = "Location or meeting link",
                    leadingIcon = Icons.Default.LocationOn
                )
                app.mkontech.dearly.core.ui.form.DearlyTextField(
                    value = state.description,
                    onValueChange = { viewModel.onEvent(AddEditEventEvent.OnDescriptionChange(it)) },
                    label = "Notes",
                    singleLine = false,
                    minLines = 3,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Default
                )
            }

            app.mkontech.dearly.core.ui.form.FormSection(
                "When",
                trailing = { Text(if (durationMin >= 60) "${durationMin / 60}h ${durationMin % 60}m" else "${durationMin}m", color = TechGray) }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    app.mkontech.dearly.core.ui.form.PickerField("Starts", dateFmt.format(Date(state.startTime)), "", Icons.Default.DateRange,
                        { showStartDatePicker = true }, Modifier.weight(1.6f))
                    app.mkontech.dearly.core.ui.form.PickerField("Time", timeFmt.format(Date(state.startTime)), "", Icons.Default.AccessTime,
                        { showStartTimePicker = true }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    app.mkontech.dearly.core.ui.form.PickerField("Ends", dateFmt.format(Date(state.endTime)), "", Icons.Default.DateRange,
                        { showEndDatePicker = true }, Modifier.weight(1.6f), error = state.endError)
                    app.mkontech.dearly.core.ui.form.PickerField("Time", timeFmt.format(Date(state.endTime)), "", Icons.Default.AccessTime,
                        { showEndTimePicker = true }, Modifier.weight(1f))
                }
                app.mkontech.dearly.core.ui.form.SelectField(
                    label = "Repeat",
                    selected = state.repeatFrequency,
                    options = RepeatFrequency.entries,
                    optionLabel = { if (it == RepeatFrequency.NONE) "Does not repeat" else it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                    onSelect = { viewModel.onEvent(AddEditEventEvent.OnRepeatFrequencySelected(it)) },
                    icon = Icons.Default.Repeat
                )
                app.mkontech.dearly.core.ui.form.SelectField(
                    label = "Reminder",
                    selected = state.reminderMinutesBefore,
                    options = reminderOptions,
                    optionLabel = ::reminderLabel,
                    onSelect = { viewModel.onEvent(AddEditEventEvent.OnReminderMinutesSelected(it)) },
                    icon = Icons.Default.Notifications
                )
            }

            app.mkontech.dearly.core.ui.form.FormSection("With") {
                app.mkontech.dearly.core.ui.form.ChipSelector(
                    options = state.clients,
                    isSelected = { c -> state.selectedClients.any { it.id == c.id } },
                    label = { it.name },
                    onToggle = { viewModel.onEvent(AddEditEventEvent.OnToggleClient(it)) },
                    emptyText = "No clients yet. Leave empty for a personal event."
                )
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

package app.mkontech.dearly.features.tasks.ui.addedit

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.domain.model.Project
import app.mkontech.dearly.core.ui.CURRENCY_PREFIX
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.core.ui.form.*
import app.mkontech.dearly.ui.theme.ObsidianBlack
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AddEditTaskScreenRoot(
    onNavigateBack: () -> Unit,
    viewModel: AddEditTaskViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.hasTaskBeenSaved) {
        if (state.hasTaskBeenSaved) onNavigateBack()
    }

    AddEditTaskScreen(
        state = state,
        viewModel = viewModel,
        onEvent = viewModel::onEvent,
        onNavigateBack = onNavigateBack
    )
}

@Composable
fun AddEditTaskScreen(
    state: AddEditTaskState,
    viewModel: AddEditTaskViewModel,
    onEvent: (AddEditTaskEvent) -> Unit,
    onNavigateBack: () -> Unit
) {
    var picker by remember { mutableStateOf<String?>(null) } // "deadline" | "scheduled"
    val personal = state.workType == WorkType.PERSONAL

    when (picker) {
        "deadline" -> DearlyDatePickerDialog(state.deadline, { onEvent(AddEditTaskEvent.OnDeadlineChange(it)) }, { picker = null })
        "scheduled" -> DearlyDatePickerDialog(state.scheduledDate, { onEvent(AddEditTaskEvent.OnScheduledDateChange(it)) }, { picker = null })
    }

    val titleError = viewModel.titleError(state)
    val clientsError = viewModel.clientsError(state)
    val priceError = viewModel.priceError(state)
    val deadlineError = viewModel.deadlineError(state)
    val anyError = listOf(titleError, clientsError, priceError, deadlineError).any { it != null }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = if (state.isEditMode) "Edit task" else "New task",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        FormScaffoldContent(
            padding = padding,
            saveLabel = if (state.isEditMode) "Save changes" else "Add task",
            onSave = { onEvent(AddEditTaskEvent.OnSaveTaskClicked) },
            isSaving = state.isSaving,
            errorSummary = if (anyError) "Fix the highlighted fields" else null,
            header = {
                app.mkontech.dearly.core.ui.form.FormHeader(
                    title = if (state.isEditMode) "Edit task" else "New task",
                    subtitle = "Something to get done, for a client or for yourself",
                    icon = androidx.compose.material.icons.Icons.Default.let { it.AddTask },
                    accent = app.mkontech.dearly.ui.theme.ElectricCyan
                )
            }
        ) {
            ChoiceToggle(
                options = WorkType.entries,
                selected = state.workType,
                label = { it.label },
                onSelect = { onEvent(AddEditTaskEvent.OnWorkTypeChange(it)) },
                icon = { if (it == WorkType.PERSONAL) Icons.Default.Person else Icons.Default.BusinessCenter }
            )

            FormSection("Task") {
                DearlyTextField(
                    value = state.title,
                    onValueChange = { onEvent(AddEditTaskEvent.OnTitleChange(it)) },
                    label = "What needs doing?",
                    required = true,
                    error = titleError
                )
                DearlyTextField(
                    value = state.description,
                    onValueChange = { onEvent(AddEditTaskEvent.OnDescriptionChange(it)) },
                    label = "Details",
                    singleLine = false,
                    minLines = 3,
                    imeAction = ImeAction.Default
                )
            }

            if (!personal) {
                FormSection("Client") {
                    ChipSelector(
                        options = state.clients,
                        isSelected = { c -> state.selectedClients.any { it.id == c.id } },
                        label = { it.name },
                        onToggle = { onEvent(AddEditTaskEvent.OnToggleClient(it)) },
                        error = clientsError,
                        emptyText = "No clients yet. Add one from the Clients tab, or switch to Personal."
                    )
                }
            }

            FormSection("Project") {
                val options: List<Project?> = listOf<Project?>(null) + state.availableProjects
                SelectField(
                    label = if (personal) "Personal project" else "Project",
                    selected = state.selectedProject,
                    options = options,
                    optionLabel = { it?.title ?: "No project" },
                    onSelect = { onEvent(AddEditTaskEvent.OnProjectSelected(it)) },
                    icon = Icons.Default.Folder,
                    helper = if (state.availableProjects.isEmpty())
                        (if (personal) "No personal projects yet" else "No projects for the chosen client yet") else null
                )
            }

            FormSection("When") {
                PickerField(
                    label = "Do it on",
                    value = state.scheduledDate?.let(::formatDay),
                    placeholder = "Not scheduled",
                    icon = Icons.Default.Event,
                    onClick = { picker = "scheduled" },
                    onClear = { onEvent(AddEditTaskEvent.OnScheduledDateChange(null)) }
                )
                PickerField(
                    label = "Deadline",
                    value = state.deadline?.let(::formatDay),
                    placeholder = "No deadline",
                    icon = Icons.Default.Flag,
                    onClick = { picker = "deadline" },
                    onClear = { onEvent(AddEditTaskEvent.OnDeadlineChange(null)) },
                    error = deadlineError
                )
            }

            if (!personal) {
                FormSection("Billing") {
                    SwitchRow(
                        title = "Billable",
                        subtitle = if (state.isBillable) "Added to the client's dues when marked done" else "Not charged to the client",
                        checked = state.isBillable,
                        onCheckedChange = { onEvent(AddEditTaskEvent.OnBillableChange(it)) },
                        icon = Icons.Default.Payments
                    )
                    if (state.isBillable) {
                        DearlyTextField(
                            value = state.price,
                            onValueChange = { onEvent(AddEditTaskEvent.OnPriceChange(it)) },
                            label = "Price",
                            prefix = CURRENCY_PREFIX,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                            error = priceError,
                            helper = "Leave empty if you'll price it later"
                        )
                    }
                }
            }
        }
    }
}

private fun formatDay(millis: Long): String {
    // Picker dates are UTC midnight; format in UTC so the day never shifts.
    val f = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
    if (millis % 86_400_000L == 0L) f.timeZone = TimeZone.getTimeZone("UTC")
    return f.format(Date(millis))
}

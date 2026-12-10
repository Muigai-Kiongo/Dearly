package app.mkontech.dearly.features.projects.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.ui.CURRENCY_PREFIX
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.core.ui.form.*
import app.mkontech.dearly.features.tasks.ui.addedit.WorkType
import app.mkontech.dearly.ui.theme.ObsidianBlack
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AddEditProjectScreenRoot(
    viewModel: AddEditProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    LaunchedEffect(viewModel.isSaved) { if (viewModel.isSaved) onNavigateBack() }

    val clients by viewModel.clients.collectAsStateWithLifecycle()
    var showDeadlinePicker by remember { mutableStateOf(false) }
    val personal = viewModel.workType == WorkType.PERSONAL

    if (showDeadlinePicker) {
        DearlyDatePickerDialog(viewModel.deadline, { viewModel.deadline = it }, { showDeadlinePicker = false })
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = if (viewModel.isEditMode) "Edit project" else "New project",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        FormScaffoldContent(
            padding = padding,
            saveLabel = if (viewModel.isEditMode) "Save changes" else "Create project",
            onSave = viewModel::saveProject,
            isSaving = viewModel.isSaving,
            errorSummary = if (viewModel.showErrors && viewModel.hasErrors) "Fix the highlighted fields" else null,
            header = {
                app.mkontech.dearly.core.ui.form.FormHeader(
                    title = if (viewModel.isEditMode) "Edit project" else "New project",
                    subtitle = "Group tasks, set a deadline and a budget",
                    icon = androidx.compose.material.icons.Icons.Default.let { it.CreateNewFolder },
                    accent = androidx.compose.ui.graphics.Color(0xFF7C4DFF)
                )
            }
        ) {
            ChoiceToggle(
                options = WorkType.entries,
                selected = viewModel.workType,
                label = { it.label },
                onSelect = viewModel::onWorkTypeChange,
                icon = { if (it == WorkType.PERSONAL) Icons.Default.Person else Icons.Default.BusinessCenter }
            )

            FormSection("Project") {
                DearlyTextField(
                    value = viewModel.title,
                    onValueChange = { viewModel.title = it },
                    label = "Project name",
                    required = true,
                    capitalization = KeyboardCapitalization.Words,
                    leadingIcon = Icons.Default.Folder,
                    error = viewModel.titleError,
                    helper = if (personal) "Your own goal, side project or errands" else null
                )
                PickerField(
                    label = "Deadline",
                    value = viewModel.deadline?.let(::formatDay),
                    placeholder = "No deadline",
                    icon = Icons.Default.Flag,
                    onClick = { showDeadlinePicker = true },
                    onClear = { viewModel.deadline = null }
                )
            }

            if (!personal) {
                FormSection("Client") {
                    ChipSelector(
                        options = clients,
                        isSelected = { c -> viewModel.selectedClients.any { it.id == c.id } },
                        label = { it.name },
                        onToggle = viewModel::toggleClient,
                        error = viewModel.clientsError,
                        emptyText = "No clients yet. Add one from the Clients tab, or switch to Personal."
                    )
                }
                FormSection("Budget") {
                    DearlyTextField(
                        value = viewModel.budget,
                        onValueChange = { v -> viewModel.budget = v.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = "Agreed price",
                        prefix = CURRENCY_PREFIX,
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                        error = viewModel.budgetError,
                        helper = "Optional. The fixed price agreed for the whole project"
                    )
                }
            }
        }
    }
}

private fun formatDay(millis: Long): String {
    val f = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
    if (millis % 86_400_000L == 0L) f.timeZone = TimeZone.getTimeZone("UTC")
    return f.format(Date(millis))
}

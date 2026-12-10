package app.mkontech.dearly.features.clients.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.mkontech.dearly.core.contacts.ContactActions
import app.mkontech.dearly.core.contacts.PickPhoneContact
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.core.ui.form.*
import app.mkontech.dearly.ui.theme.*

@Composable
fun AddEditClientScreenRoot(
    viewModel: AddEditClientViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var pickFailed by remember { mutableStateOf(false) }

    val pickContact = rememberLauncherForActivityResult(PickPhoneContact()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val contact = ContactActions.readPickedContact(context, uri)
        if (contact != null) viewModel.fillFromContact(contact) else pickFailed = true
    }

    LaunchedEffect(viewModel.savedClient) {
        val client = viewModel.savedClient ?: return@LaunchedEffect
        if (viewModel.alsoSaveToPhonebook) {
            ContactActions.saveToPhonebook(context, client.name, client.contactPhone, client.email, client.notes)
        }
        onNavigateBack()
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = if (viewModel.isEditMode) "Edit client" else "New client",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        FormScaffoldContent(
            padding = padding,
            saveLabel = if (viewModel.isEditMode) "Save changes" else "Add client",
            onSave = viewModel::saveClient,
            isSaving = viewModel.isSaving,
            errorSummary = if (viewModel.showErrors && viewModel.hasErrors) "Fix the highlighted fields" else null,
            header = {
                app.mkontech.dearly.core.ui.form.FormHeader(
                    title = if (viewModel.isEditMode) "Edit client" else "New client",
                    subtitle = "Who you work for, and how to reach them",
                    icon = androidx.compose.material.icons.Icons.Default.let { it.PersonAdd },
                    accent = androidx.compose.ui.graphics.Color(0xFFFF7043)
                )
            }
        ) {
            if (!viewModel.isEditMode) {
                OutlinedButton(
                    onClick = { pickContact.launch(Unit) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
                ) {
                    Icon(Icons.Default.Contacts, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Import from phone contacts", color = ElectricCyan, fontWeight = FontWeight.SemiBold)
                }
                if (pickFailed) {
                    Text("Couldn't read that contact. Enter the details below.", color = MkonDanger, style = MaterialTheme.typography.bodySmall)
                }
            }

            FormSection("Client") {
                DearlyTextField(
                    value = viewModel.name,
                    onValueChange = { viewModel.name = it },
                    label = "Name or business",
                    required = true,
                    leadingIcon = Icons.Default.Person,
                    capitalization = KeyboardCapitalization.Words,
                    error = viewModel.nameError
                )
            }

            FormSection("Contact") {
                DearlyTextField(
                    value = viewModel.phone,
                    onValueChange = { viewModel.phone = it },
                    label = "Phone",
                    leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone,
                    error = viewModel.phoneError,
                    helper = "Used for calls, SMS and WhatsApp. 07… numbers are saved as +254…"
                )
                DearlyTextField(
                    value = viewModel.email,
                    onValueChange = { viewModel.email = it.trim() },
                    label = "Email",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    capitalization = KeyboardCapitalization.None,
                    error = viewModel.emailError
                )
            }

            FormSection("Notes") {
                DearlyTextField(
                    value = viewModel.notes,
                    onValueChange = { viewModel.notes = it },
                    label = "Notes",
                    singleLine = false,
                    minLines = 3,
                    imeAction = ImeAction.Default,
                    helper = "Billing details, preferences, anything useful"
                )
            }

            if (!viewModel.isEditMode) {
                FormSection("Phone contacts") {
                    SwitchRow(
                        title = "Also save to phone contacts",
                        subtitle = "Opens your contacts app with these details filled in",
                        checked = viewModel.alsoSaveToPhonebook,
                        onCheckedChange = { viewModel.alsoSaveToPhonebook = it },
                        icon = Icons.Default.PersonAdd
                    )
                }
            }
        }
    }
}

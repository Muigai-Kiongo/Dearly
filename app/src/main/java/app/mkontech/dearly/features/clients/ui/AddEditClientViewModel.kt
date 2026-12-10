package app.mkontech.dearly.features.clients.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.contacts.PickedContact
import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.navigation.AddEditClientRoute
import app.mkontech.dearly.core.ui.form.Validators
import app.mkontech.dearly.features.clients.domain.ClientRepository
import javax.inject.Inject

@HiltViewModel
class AddEditClientViewModel @Inject constructor(
    private val repository: ClientRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navArgs = savedStateHandle.toRoute<AddEditClientRoute>()
    val isEditMode = navArgs.clientId != null

    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var notes by mutableStateOf("")
    /** Optional: open the phone's "new contact" screen after saving. */
    var alsoSaveToPhonebook by mutableStateOf(false)

    /** Errors only appear after the first save attempt, then update live. */
    var showErrors by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var savedClient by mutableStateOf<Client?>(null)
        private set

    val nameError get() = if (showErrors) Validators.required(name, "Name", minLength = 2) else null
    val emailError get() = if (showErrors) Validators.email(email) else null
    val phoneError get() = if (showErrors) Validators.phone(phone) else null
    val hasErrors get() = listOf(
        Validators.required(name, "Name", 2), Validators.email(email), Validators.phone(phone)
    ).any { it != null }

    init {
        navArgs.clientId?.let { id ->
            viewModelScope.launch {
                repository.getClientById(id)?.let { client ->
                    name = client.name
                    email = client.email.orEmpty()
                    phone = client.contactPhone.orEmpty()
                    notes = client.notes.orEmpty()
                }
            }
        }
    }

    fun fillFromContact(contact: PickedContact) {
        if (contact.name.isNotBlank()) name = contact.name
        contact.phone?.let { phone = it }
        contact.email?.let { email = it }
    }

    fun saveClient() {
        showErrors = true
        if (hasErrors || isSaving) return
        isSaving = true
        viewModelScope.launch {
            val client = Client(
                id = navArgs.clientId ?: 0,
                name = name.trim(),
                email = email.trim().ifBlank { null },
                contactPhone = Validators.normalizePhone(phone).ifBlank { null },
                notes = notes.trim().ifBlank { null }
            )
            repository.addClient(client)
            savedClient = client
            isSaving = false
        }
    }
}

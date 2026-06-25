package tech.mkon.dearly.features.tasks.ui.addedit

import tech.mkon.dearly.core.domain.model.BillingMode
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Project

data class AddEditTaskState(
    val title: String = "",
    val description: String = "",
    val deadline: Long? = null,
    val scheduledDate: Long? = null,
    val clients: List<Client> = emptyList(),
    val selectedClients: List<Client> = emptyList(),
    val projects: List<Project> = emptyList(),
    val selectedProject: Project? = null,
    val isClientDropdownExpanded: Boolean = false,
    val isProjectDropdownExpanded: Boolean = false,
    val isDatePickerVisible: Boolean = false,
    val isScheduledDatePickerVisible: Boolean = false,
    val isBillable: Boolean = true,
    val billingMode: BillingMode = BillingMode.FIXED_PRICE,
    val fixedPriceAmount: String = "",
    val taskAmount: String = "",
    val hasTaskBeenSaved: Boolean = false
)

sealed interface AddEditTaskEvent {
    data class OnTitleChange(val newTitle: String) : AddEditTaskEvent
    data class OnDescriptionChange(val newDescription: String) : AddEditTaskEvent
    data class OnDeadlineChange(val newDeadline: Long?) : AddEditTaskEvent
    data class OnClientsChanged(val clients: List<Client>) : AddEditTaskEvent
    data class OnProjectSelected(val project: Project?) : AddEditTaskEvent
    data class OnClientDropdownExpandedChange(val isExpanded: Boolean) : AddEditTaskEvent
    data class OnProjectDropdownExpandedChange(val isExpanded: Boolean) : AddEditTaskEvent
    data class OnDatePickerVisibilityChange(val isVisible: Boolean) : AddEditTaskEvent
    data class OnScheduledDatePickerVisibilityChange(val isVisible: Boolean) : AddEditTaskEvent
    data class OnScheduledDateChange(val newDate: Long?) : AddEditTaskEvent
    data class OnBillableChange(val isBillable: Boolean) : AddEditTaskEvent
    data class OnBillingModeChange(val newMode: BillingMode) : AddEditTaskEvent
    data class OnFixedPriceAmountChange(val amount: String) : AddEditTaskEvent
    data class OnTaskAmountChange(val amount: String) : AddEditTaskEvent
    object OnSaveTaskClicked : AddEditTaskEvent
}

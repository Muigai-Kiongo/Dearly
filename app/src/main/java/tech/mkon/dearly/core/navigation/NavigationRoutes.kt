package tech.mkon.dearly.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

sealed interface Route

@Serializable
object DashboardRoute : Route

@Serializable
object TaskListRoute : Route

@Serializable
data class TaskDetailRoute(val taskId: Int) : Route

@Serializable
data class AddEditTaskRoute(
    val taskId: Int? = null,
    val projectId: Int? = null,
    val clientId: Int? = null
) : Route

@Serializable
object ClientListRoute : Route

@Serializable
data class ClientDetailRoute(val clientId: Int) : Route

@Serializable
data class AddEditClientRoute(val clientId: Int? = null) : Route

@Serializable
object ProjectListRoute : Route

@Serializable
data class ProjectDetailRoute(val projectId: Int) : Route

@Serializable
data class ProjectBoardRoute(val projectId: Int) : Route

@Serializable
data class AddEditProjectRoute(
    val projectId: Int? = null,
    val clientId: Int? = null
) : Route

@Serializable
object SprintBoardRoute : Route

@Serializable
object InvoiceListRoute : Route

@Serializable
object EventsRoute : Route

@Serializable
data class AddEditEventRoute(val eventId: Int? = null) : Route

@Serializable
data class InvoiceDetailRoute(val invoiceId: Int) : Route

@Serializable
data class AddEditInvoiceRoute(val clientId: Int? = null) : Route

@Serializable
object ImportMappingRoute : Route

@Serializable
object SettingsRoute : Route

// Top-level destinations for Bottom Bar and Drawer
enum class TopLevelDestination(
    val route: Any,
    val icon: ImageVector,
    val label: String
) {
    DASHBOARD(DashboardRoute, Icons.Default.Dashboard, "Agenda"),
    TASKS(TaskListRoute, Icons.AutoMirrored.Filled.Assignment, "Kanban"),
    CLIENTS(ClientListRoute, Icons.Default.People, "Clients"),
    EVENTS(EventsRoute, Icons.Default.Event, "Events"),
    INVOICES(InvoiceListRoute, Icons.Default.Receipt, "Invoices"),
    SETTINGS(SettingsRoute, Icons.Default.Settings, "Settings")
}

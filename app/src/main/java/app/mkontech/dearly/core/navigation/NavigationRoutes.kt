package app.mkontech.dearly.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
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
data class AddEditInvoiceRoute(val clientId: Int? = null, val invoiceId: Int? = null) : Route

@Serializable
object ImportMappingRoute : Route

@Serializable
object SettingsRoute : Route

@Serializable
object InvoiceDesignRoute : Route

@Serializable
object NotificationsRoute : Route

// The five tabs shown in the bottom bar. Everything else (events, settings,
// import, detail and edit screens) is pushed on top of one of these tabs.
enum class TopLevelDestination(
    val route: Route,
    val icon: ImageVector,
    val label: String
) {
    HOME(DashboardRoute, Icons.Default.Home, "Home"),
    TASKS(TaskListRoute, Icons.AutoMirrored.Filled.Assignment, "Tasks"),
    PROJECTS(ProjectListRoute, Icons.Default.Folder, "Projects"),
    CLIENTS(ClientListRoute, Icons.Default.People, "Clients"),
    INVOICES(InvoiceListRoute, Icons.Default.Receipt, "Invoices")
}

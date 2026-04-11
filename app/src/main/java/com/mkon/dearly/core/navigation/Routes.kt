package com.mkon.dearly.core.navigation

import kotlinx.serialization.Serializable

@Serializable
object DashboardRoute

@Serializable
object TaskListRoute

@Serializable
data class TaskDetailRoute(val taskId: Int)

@Serializable
data class AddEditTaskRoute(
    val taskId: Int? = null,
    val projectId: Int? = null,
    val clientId: Int? = null
)

@Serializable
object ClientListRoute

@Serializable
data class ClientDetailRoute(val clientId: Int)

@Serializable
data class AddEditClientRoute(val clientId: Int? = null)

@Serializable
object ProjectListRoute

@Serializable
data class ProjectDetailRoute(val projectId: Int)

@Serializable
data class AddEditProjectRoute(
    val projectId: Int? = null,
    val clientId: Int? = null
)

// Legacy compatibility (to be removed once fully refactored)
typealias AddClientRoute = AddEditClientRoute
typealias AddProjectRoute = AddEditProjectRoute

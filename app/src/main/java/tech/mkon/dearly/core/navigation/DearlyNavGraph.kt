package tech.mkon.dearly.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import tech.mkon.dearly.features.clients.ui.AddEditClientScreenRoot
import tech.mkon.dearly.features.clients.ui.ClientDetailScreenRoot
import tech.mkon.dearly.features.clients.ui.ClientListScreenRoot
import tech.mkon.dearly.features.dashboard.ui.DashboardScreenRoot
import tech.mkon.dearly.features.import_export.ui.ImportMappingScreen
import tech.mkon.dearly.features.invoicing.ui.AddEditInvoiceScreen
import tech.mkon.dearly.features.invoicing.ui.InvoiceListScreenRoot
import tech.mkon.dearly.features.invoicing.ui.detail.InvoiceDetailScreenRoot
import androidx.compose.material.icons.filled.Event
import tech.mkon.dearly.features.events.ui.AddEditEventScreen
import tech.mkon.dearly.features.events.ui.EventsScreen
import tech.mkon.dearly.features.projects.ui.AddEditProjectScreenRoot
import tech.mkon.dearly.features.projects.ui.ProjectBoardScreenRoot
import tech.mkon.dearly.features.projects.ui.ProjectDetailScreenRoot
import tech.mkon.dearly.features.projects.ui.ProjectListScreenRoot
import tech.mkon.dearly.features.settings.ui.SettingsScreen
import tech.mkon.dearly.features.tasks.ui.TaskDetailScreenRoot
import tech.mkon.dearly.features.tasks.ui.TaskListScreenRoot
import tech.mkon.dearly.features.tasks.ui.addedit.AddEditTaskScreenRoot

@Composable
fun DearlyNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Improved route checks using type-safe hasRoute
    val isDashboardSelected = currentDestination?.hierarchy?.any { it.hasRoute<DashboardRoute>() } == true
    val isTasksSelected = currentDestination?.hierarchy?.any { it.hasRoute<TaskListRoute>() } == true
    val isProjectsSelected = currentDestination?.hierarchy?.any { it.hasRoute<ProjectListRoute>() } == true
    val isClientsSelected = currentDestination?.hierarchy?.any { it.hasRoute<ClientListRoute>() } == true
    val isEventsSelected = currentDestination?.hierarchy?.any { it.hasRoute<EventsRoute>() } == true

    val showBottomBar = isDashboardSelected || isTasksSelected || isProjectsSelected || isClientsSelected || isEventsSelected

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        selected = isDashboardSelected,
                        onClick = {
                            navController.navigate(DashboardRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Tasks") },
                        label = { Text("Tasks") },
                        selected = isTasksSelected,
                        onClick = {
                            navController.navigate(TaskListRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Projects") },
                        label = { Text("Projects") },
                        selected = isProjectsSelected,
                        onClick = {
                            navController.navigate(ProjectListRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = "Clients") },
                        label = { Text("Clients") },
                        selected = isClientsSelected,
                        onClick = {
                            navController.navigate(ClientListRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Event, contentDescription = "Events") },
                        label = { Text("Events") },
                        selected = isEventsSelected,
                        onClick = {
                            navController.navigate(EventsRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<DashboardRoute> {
                DashboardScreenRoot(
                    onNavigateToProjectDetail = { projectId ->
                        navController.navigate(ProjectDetailRoute(projectId))
                    },
                    onNavigateToAddProject = {
                        navController.navigate(AddEditProjectRoute(projectId = null))
                    },
                    onNavigateToAddTask = {
                        navController.navigate(AddEditTaskRoute(taskId = null))
                    },
                    onNavigateToTaskDetail = { taskId ->
                        navController.navigate(TaskDetailRoute(taskId))
                    },
                    onNavigateToEventDetail = { eventId ->
                        navController.navigate(AddEditEventRoute(eventId))
                    },
                    onNavigateToImport = {
                        navController.navigate(ImportMappingRoute)
                    }
                )
            }

            composable<TaskListRoute> {
                TaskListScreenRoot(
                    onNavigateToAddItem = {
                        navController.navigate(AddEditTaskRoute(taskId = null))
                    },
                    onNavigateToTaskDetail = { taskId ->
                        navController.navigate(TaskDetailRoute(taskId))
                    },
                    onNavigateToClients = {
                        navController.navigate(ClientListRoute)
                    },
                    onNavigateToProjects = {
                        navController.navigate(ProjectListRoute)
                    },
                    onNavigateToInvoices = {
                        navController.navigate(InvoiceListRoute)
                    },
                    onNavigateToImport = {
                        navController.navigate(ImportMappingRoute)
                    }
                )
            }

            composable<ImportMappingRoute> {
                ImportMappingScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<InvoiceListRoute> {
                InvoiceListScreenRoot(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToCreateInvoice = {
                        navController.navigate(AddEditInvoiceRoute())
                    },
                    onNavigateToInvoiceDetail = { invoiceId ->
                        navController.navigate(InvoiceDetailRoute(invoiceId))
                    }
                )
            }

            composable<InvoiceDetailRoute> {
                InvoiceDetailScreenRoot(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<AddEditInvoiceRoute> {
                AddEditInvoiceScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<AddEditTaskRoute> {
                AddEditTaskScreenRoot(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<ClientListRoute> {
                ClientListScreenRoot(
                    onNavigateToAddClient = {
                        navController.navigate(AddEditClientRoute(clientId = null))
                    },
                    onNavigateToClientDetail = { clientId ->
                        navController.navigate(ClientDetailRoute(clientId))
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<AddEditClientRoute> {
                AddEditClientScreenRoot(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<ProjectListRoute> {
                ProjectListScreenRoot(
                    onNavigateToAddProject = {
                        navController.navigate(AddEditProjectRoute(projectId = null))
                    },
                    onNavigateToProjectDetail = { projectId ->
                        navController.navigate(ProjectDetailRoute(projectId))
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<AddEditProjectRoute> {
                AddEditProjectScreenRoot(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<TaskDetailRoute> {
                TaskDetailScreenRoot(
                    onNavigateToEditTask = { taskId ->
                        navController.navigate(AddEditTaskRoute(taskId))
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<ClientDetailRoute> {
                ClientDetailScreenRoot(
                    onNavigateToEditClient = { clientId ->
                        navController.navigate(AddEditClientRoute(clientId))
                    },
                    onNavigateToAddProject = { clientId: Int ->
                        navController.navigate(AddEditProjectRoute(clientId = clientId))
                    },
                    onNavigateToProjectDetail = { projectId ->
                        navController.navigate(ProjectDetailRoute(projectId))
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<ProjectDetailRoute> {
                ProjectDetailScreenRoot(
                    onNavigateToEditProject = { projectId ->
                        navController.navigate(AddEditProjectRoute(projectId))
                    },
                    onNavigateToAddTask = { projectId: Int, clientId: Int? ->
                        navController.navigate(AddEditTaskRoute(projectId = projectId, clientId = clientId))
                    },
                    onNavigateToProjectBoard = { projectId ->
                        navController.navigate(ProjectBoardRoute(projectId))
                    },
                    onNavigateToSprintBoard = {
                        navController.navigate(SprintBoardRoute)
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<ProjectBoardRoute> {
                ProjectBoardScreenRoot(
                    onNavigateToAddTask = { projectId, clientId ->
                        navController.navigate(AddEditTaskRoute(projectId = projectId, clientId = clientId))
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<EventsRoute> {
                EventsScreen(
                    onAddEventClick = {
                        navController.navigate(AddEditEventRoute())
                    },
                    onEventClick = { eventId ->
                        navController.navigate(AddEditEventRoute(eventId))
                    },
                    onTaskClick = { taskId ->
                        navController.navigate(TaskDetailRoute(taskId))
                    }
                )
            }

            composable<AddEditEventRoute> {
                AddEditEventScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<SettingsRoute> {
                SettingsScreen()
            }
        }
    }
}

package tech.mkon.dearly

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import tech.mkon.dearly.core.navigation.*
import tech.mkon.dearly.features.clients.ui.AddEditClientScreenRoot
import tech.mkon.dearly.features.clients.ui.ClientDetailScreenRoot
import tech.mkon.dearly.features.clients.ui.ClientListScreenRoot
import tech.mkon.dearly.features.dashboard.ui.DashboardScreenRoot
import tech.mkon.dearly.features.events.ui.AddEditEventScreen
import tech.mkon.dearly.features.events.ui.EventsScreen
import tech.mkon.dearly.features.import_export.ui.ImportMappingScreen
import tech.mkon.dearly.features.invoicing.ui.AddEditInvoiceScreen
import tech.mkon.dearly.features.invoicing.ui.InvoiceListScreenRoot
import tech.mkon.dearly.features.invoicing.ui.detail.InvoiceDetailScreenRoot
import tech.mkon.dearly.features.projects.ui.AddEditProjectScreenRoot
import tech.mkon.dearly.features.projects.ui.ProjectBoardScreenRoot
import tech.mkon.dearly.features.projects.ui.ProjectDetailScreenRoot
import tech.mkon.dearly.features.projects.ui.ProjectListScreenRoot
import tech.mkon.dearly.features.settings.ui.SettingsScreen
import tech.mkon.dearly.features.sprints.ui.SprintBoardScreenRoot
import tech.mkon.dearly.features.tasks.ui.TaskDetailScreenRoot
import tech.mkon.dearly.features.tasks.ui.TaskListScreenRoot
import tech.mkon.dearly.features.tasks.ui.addedit.AddEditTaskScreenRoot
import tech.mkon.dearly.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun DearlyApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val topLevelDestinations = TopLevelDestination.entries

    val isTopLevelDestination = topLevelDestinations.any { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isTopLevelDestination,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SurfaceDark,
                drawerContentColor = Color.White
            ) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "DEARLY OS",
                    modifier = Modifier.padding(16.dp),
                    color = ElectricCyan,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = TechGray.copy(alpha = 0.2f))
                Spacer(Modifier.height(12.dp))
                topLevelDestinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
                    NavigationDrawerItem(
                        label = { Text(destination.label) },
                        selected = selected,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = SurfaceVariantDark,
                            selectedIconColor = ElectricCyan,
                            selectedTextColor = ElectricCyan,
                            unselectedIconColor = TechGray,
                            unselectedTextColor = TechGray
                        ),
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    ) {
        Scaffold(
            containerColor = ObsidianBlack,
            bottomBar = {
                if (isTopLevelDestination) {
                    NavigationBar(
                        containerColor = ObsidianBlack,
                        contentColor = TechGray,
                        tonalElevation = 0.dp
                    ) {
                        topLevelDestinations.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = { Text(destination.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = SurfaceVariantDark,
                                    unselectedIconColor = TechGray,
                                    unselectedTextColor = TechGray
                                )
                            )
                        }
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
                        // --- ADD THESE 3 LINES ---
                        onNavigateToTaskDetail = { taskId ->
                            navController.navigate(TaskDetailRoute(taskId))
                        },
                        // -------------------------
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

                composable<SprintBoardRoute> {
                    SprintBoardScreenRoot(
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
}

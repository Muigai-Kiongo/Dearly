package app.mkontech.dearly

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import app.mkontech.dearly.core.ui.components.LocalSwipeRowsEnabled
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.mkontech.dearly.core.navigation.*
import app.mkontech.dearly.features.clients.ui.AddEditClientScreenRoot
import app.mkontech.dearly.features.clients.ui.ClientDetailScreenRoot
import app.mkontech.dearly.features.clients.ui.ClientListScreenRoot
import app.mkontech.dearly.features.events.ui.AddEditEventScreen
import app.mkontech.dearly.features.events.ui.EventsScreen
import app.mkontech.dearly.features.import_export.ui.ImportMappingScreen
import app.mkontech.dearly.features.invoicing.ui.AddEditInvoiceScreen
import app.mkontech.dearly.features.invoicing.ui.InvoiceListScreenRoot
import app.mkontech.dearly.features.invoicing.ui.detail.InvoiceDetailScreenRoot
import app.mkontech.dearly.features.projects.ui.AddEditProjectScreenRoot
import app.mkontech.dearly.features.projects.ui.ProjectBoardScreenRoot
import app.mkontech.dearly.features.projects.ui.ProjectDetailScreenRoot
import app.mkontech.dearly.features.projects.ui.ProjectListScreenRoot
import app.mkontech.dearly.features.settings.ui.SettingsScreen
import app.mkontech.dearly.features.sprints.ui.SprintBoardScreenRoot
import app.mkontech.dearly.features.tasks.ui.TaskDetailScreenRoot
import app.mkontech.dearly.features.tasks.ui.TaskListScreenRoot
import app.mkontech.dearly.features.tasks.ui.addedit.AddEditTaskScreenRoot
import app.mkontech.dearly.ui.theme.*

/**
 * App shell: one NavHost. Its start screen holds the five main tabs in a
 * swipeable pager (Home · Tasks · Projects · Clients · Invoices) with the
 * branded bottom bar. Every other screen slides in on top with a back arrow.
 */
@Composable
fun DearlyApp(
    pendingDestination: String? = null,
    onDestinationHandled: () -> Unit = {}
) {
    val navController = rememberNavController()

    // Widget taps can ask for a specific screen.
    LaunchedEffect(pendingDestination) {
        when (pendingDestination) {
            MainActivity.OPEN_CALENDAR -> navController.navigate(EventsRoute) { launchSingleTop = true }
            MainActivity.OPEN_ADD_TASK -> navController.navigate(AddEditTaskRoute())
            MainActivity.OPEN_NOTIFICATIONS -> navController.navigate(NotificationsRoute) { launchSingleTop = true }
            null -> return@LaunchedEffect
            else -> {
                // Reminder taps: "task:12", "event:3", "invoice:5".
                val id = pendingDestination.substringAfter(':', "").toIntOrNull()
                when (pendingDestination.substringBefore(':')) {
                    "task" -> id?.let { navController.navigate(TaskDetailRoute(it)) }
                    "event" -> id?.let { navController.navigate(AddEditEventRoute(it)) }
                    "invoice" -> id?.let { navController.navigate(InvoiceDetailRoute(it)) }
                }
            }
        }
        onDestinationHandled()
    }

    val motion = tween<IntOffset>(320, easing = FastOutSlowInEasing)
    val fade = tween<Float>(260)
    NavHost(
        navController = navController,
        startDestination = DashboardRoute,
        modifier = Modifier.background(ObsidianBlack),
        enterTransition = { slideInHorizontally(motion) { it / 3 } + fadeIn(fade) },
        exitTransition = { slideOutHorizontally(motion) { -it / 8 } + fadeOut(fade) },
        popEnterTransition = { slideInHorizontally(motion) { -it / 8 } + fadeIn(fade) },
        popExitTransition = { slideOutHorizontally(motion) { it / 3 } + fadeOut(fade) }
    ) {
        dearlyGraph(navController)
    }
}

/** The five tabs as swipeable pages, kept in sync with the bottom bar. */
@Composable
private fun MainTabs(nav: NavHostController) {
    val tabs = TopLevelDestination.entries
    val pager = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    val goTo: (TopLevelDestination) -> Unit = { tab -> scope.launch { pager.animateScrollToPage(tab.ordinal) } }

    // Back on any tab other than Home returns to Home first.
    BackHandler(enabled = pager.currentPage != 0) { goTo(TopLevelDestination.HOME) }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { DearlyBottomBar(selected = tabs[pager.targetPage], onSelect = goTo) }
    ) { inner ->
        CompositionLocalProvider(LocalSwipeRowsEnabled provides false) {
            HorizontalPager(
                state = pager,
                beyondViewportPageCount = 1,
                key = { tabs[it].name },
                modifier = Modifier.fillMaxSize().padding(inner).consumeWindowInsets(inner)
            ) { page ->
                // Subtle depth while swiping: the outgoing page shrinks and fades a little.
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        val scale = 1f - 0.06f * offset
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.35f * offset
                    }
                ) {
                    when (tabs[page]) {
                        TopLevelDestination.HOME -> HomeTab(nav, goTo)
                        TopLevelDestination.TASKS -> TaskListScreenRoot(
                            onNavigateToAddItem = { nav.navigate(AddEditTaskRoute()) },
                            onNavigateToTaskDetail = { nav.navigate(TaskDetailRoute(it)) },
                            onNavigateToEditTask = { nav.navigate(AddEditTaskRoute(it)) }
                        )
                        TopLevelDestination.PROJECTS -> ProjectListScreenRoot(
                            onNavigateToAddProject = { nav.navigate(AddEditProjectRoute()) },
                            onNavigateToProjectDetail = { nav.navigate(ProjectDetailRoute(it)) },
                            onNavigateToEditProject = { nav.navigate(AddEditProjectRoute(it)) },
                            onNavigateToAddTask = { projectId, clientId -> nav.navigate(AddEditTaskRoute(projectId = projectId, clientId = clientId)) },
                            onNavigateToBoard = { nav.navigate(ProjectBoardRoute(it)) }
                        )
                        TopLevelDestination.CLIENTS -> ClientListScreenRoot(
                            onNavigateToAddClient = { nav.navigate(AddEditClientRoute()) },
                            onNavigateToClientDetail = { nav.navigate(ClientDetailRoute(it)) },
                            onNavigateToEditClient = { nav.navigate(AddEditClientRoute(it)) }
                        )
                        TopLevelDestination.INVOICES -> InvoiceListScreenRoot(
                            onNavigateToCreateInvoice = { nav.navigate(AddEditInvoiceRoute()) },
                            onNavigateToInvoiceDetail = { nav.navigate(InvoiceDetailRoute(it)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTab(nav: NavHostController, goTo: (TopLevelDestination) -> Unit) {
    app.mkontech.dearly.features.dashboard.ui.HomeScreenRoot(
        app.mkontech.dearly.features.dashboard.ui.HomeNavigation(
            toTask = { nav.navigate(TaskDetailRoute(it)) },
            toProject = { nav.navigate(ProjectDetailRoute(it)) },
            toClient = { nav.navigate(ClientDetailRoute(it)) },
            toInvoice = { nav.navigate(InvoiceDetailRoute(it)) },
            toEvent = { nav.navigate(AddEditEventRoute(it)) },
            addTask = { nav.navigate(AddEditTaskRoute()) },
            addProject = { nav.navigate(AddEditProjectRoute()) },
            addClient = { nav.navigate(AddEditClientRoute()) },
            addInvoice = { nav.navigate(AddEditInvoiceRoute()) },
            addEvent = { nav.navigate(AddEditEventRoute()) },
            calendar = { nav.navigate(EventsRoute) },
            settings = { nav.navigate(SettingsRoute) },
            notifications = { nav.navigate(NotificationsRoute) { launchSingleTop = true } },
            import = { nav.navigate(ImportMappingRoute) },
            tasks = { goTo(TopLevelDestination.TASKS) },
            projects = { goTo(TopLevelDestination.PROJECTS) },
            clients = { goTo(TopLevelDestination.CLIENTS) },
            invoices = { goTo(TopLevelDestination.INVOICES) }
        )
    )
}

/**
 * Floating pill bar. The selected tab grows into a cyan capsule with its
 * label; the others show just their icon.
 */
@Composable
private fun DearlyBottomBar(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack, ObsidianBlack)))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(SurfaceDark)
                .border(1.dp, SurfaceVariantDark, RoundedCornerShape(32.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopLevelDestination.entries.forEach { tab ->
                val isSel = tab == selected
                val bg by animateColorAsState(if (isSel) ElectricCyan else Color.Transparent, tween(250), label = "tabBg")
                val fg by animateColorAsState(if (isSel) ObsidianBlack else TechGray, tween(250), label = "tabFg")
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            role = Role.Tab,
                            onClickLabel = tab.label
                        ) { onSelect(tab) }
                        .animateContentSize(tween(250, easing = FastOutSlowInEasing))
                        .padding(horizontal = if (isSel) 16.dp else 12.dp, vertical = 10.dp)
                        .semantics { this.selected = isSel; contentDescription = tab.label },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(tab.icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                    if (isSel) {
                        Spacer(Modifier.width(8.dp))
                        Text(tab.label, color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun androidx.navigation.NavGraphBuilder.dearlyGraph(nav: NavHostController) {
    val back: () -> Unit = { nav.popBackStack() }

    // ---- Main tabs (swipeable pager) ----
    composable<DashboardRoute> { MainTabs(nav) }

    // ---- Opened from Home ----
    composable<EventsRoute> {
        EventsScreen(
            onAddEventClick = { nav.navigate(AddEditEventRoute()) },
            onAddTaskClick = { nav.navigate(AddEditTaskRoute()) },
            onEventClick = { nav.navigate(AddEditEventRoute(it)) },
            onTaskClick = { nav.navigate(TaskDetailRoute(it)) },
            onNavigateBack = back
        )
    }
    composable<SettingsRoute> { SettingsScreen(onNavigateBack = back, onOpenInvoiceDesign = { nav.navigate(InvoiceDesignRoute) }) }
    composable<NotificationsRoute> {
        app.mkontech.dearly.core.notification.ui.NotificationsScreen(
            onNavigateBack = back,
            onOpen = { n ->
                val id = n.targetId
                when {
                    id == null -> Unit
                    n.kind == app.mkontech.dearly.core.notification.NotificationKind.EVENT.name -> nav.navigate(AddEditEventRoute(id))
                    n.kind == app.mkontech.dearly.core.notification.NotificationKind.INVOICE_OVERDUE.name -> nav.navigate(InvoiceDetailRoute(id))
                    else -> nav.navigate(TaskDetailRoute(id))
                }
            }
        )
    }
    composable<InvoiceDesignRoute> { app.mkontech.dearly.features.settings.ui.InvoiceDesignScreen(onNavigateBack = back) }
    composable<ImportMappingRoute> { ImportMappingScreen(onNavigateBack = back) }

    // ---- Detail screens ----
    composable<TaskDetailRoute> {
        TaskDetailScreenRoot(
            onNavigateToEditTask = { nav.navigate(AddEditTaskRoute(it)) },
            onNavigateBack = back
        )
    }
    composable<ProjectDetailRoute> {
        ProjectDetailScreenRoot(
            onNavigateToEditProject = { nav.navigate(AddEditProjectRoute(it)) },
            onNavigateToAddTask = { projectId: Int, clientId: Int? ->
                nav.navigate(AddEditTaskRoute(projectId = projectId, clientId = clientId))
            },
            onNavigateToProjectBoard = { nav.navigate(ProjectBoardRoute(it)) },
            onNavigateToSprintBoard = { nav.navigate(SprintBoardRoute) },
            onNavigateBack = back,
            onNavigateToTask = { nav.navigate(TaskDetailRoute(it)) },
            onNavigateToClient = { nav.navigate(ClientDetailRoute(it)) }
        )
    }
    composable<ProjectBoardRoute> {
        ProjectBoardScreenRoot(
            onNavigateToAddTask = { projectId, clientId ->
                nav.navigate(AddEditTaskRoute(projectId = projectId, clientId = clientId))
            },
            onNavigateBack = back
        )
    }
    composable<SprintBoardRoute> { SprintBoardScreenRoot(onNavigateBack = back) }
    composable<ClientDetailRoute> {
        ClientDetailScreenRoot(
            onNavigateToEditClient = { nav.navigate(AddEditClientRoute(it)) },
            onNavigateToAddProject = { clientId: Int -> nav.navigate(AddEditProjectRoute(clientId = clientId)) },
            onNavigateToProjectDetail = { nav.navigate(ProjectDetailRoute(it)) },
            onNavigateBack = back,
            onNavigateToTask = { nav.navigate(TaskDetailRoute(it)) },
            onNavigateToAddTask = { nav.navigate(AddEditTaskRoute(clientId = it)) },
            onNavigateToCreateInvoice = { nav.navigate(AddEditInvoiceRoute(clientId = it)) },
            onNavigateToEvent = { nav.navigate(AddEditEventRoute(it)) }
        )
    }
    composable<InvoiceDetailRoute> {
        InvoiceDetailScreenRoot(
            onNavigateBack = back,
            onNavigateToEdit = { nav.navigate(AddEditInvoiceRoute(invoiceId = it)) }
        )
    }

    // ---- Add / edit forms ----
    composable<AddEditTaskRoute> { AddEditTaskScreenRoot(onNavigateBack = back) }
    composable<AddEditProjectRoute> { AddEditProjectScreenRoot(onNavigateBack = back) }
    composable<AddEditClientRoute> { AddEditClientScreenRoot(onNavigateBack = back) }
    composable<AddEditInvoiceRoute> { AddEditInvoiceScreen(onBack = back) }
    composable<AddEditEventRoute> { AddEditEventScreen(onNavigateBack = back) }
}

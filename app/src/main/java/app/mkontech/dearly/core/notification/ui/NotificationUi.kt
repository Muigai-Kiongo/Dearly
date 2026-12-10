package app.mkontech.dearly.core.notification.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.mkontech.dearly.core.database.entity.AppNotificationEntity
import app.mkontech.dearly.core.notification.AppNotifier
import app.mkontech.dearly.core.notification.NotificationKind
import app.mkontech.dearly.core.ui.components.ConfirmDeleteDialog
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.core.ui.components.EmptyState
import app.mkontech.dearly.core.ui.components.SectionLabel
import app.mkontech.dearly.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/** Icon, accent colour and short label for each kind of reminder. */
data class KindStyle(val icon: ImageVector, val color: Color, val label: String)

fun kindStyle(kind: String): KindStyle = when (kind) {
    NotificationKind.EVENT.name -> KindStyle(Icons.Outlined.Event, ElectricCyan, "Event")
    NotificationKind.DUE_TODAY.name -> KindStyle(Icons.Outlined.Schedule, MkonWarning, "Due today")
    NotificationKind.DUE_TOMORROW.name -> KindStyle(Icons.Outlined.Today, Color(0xFF7C4DFF), "Due tomorrow")
    NotificationKind.OVERDUE.name -> KindStyle(Icons.Outlined.ErrorOutline, MkonDanger, "Overdue")
    NotificationKind.INVOICE_OVERDUE.name -> KindStyle(Icons.Default.ReceiptLong, MkonDanger, "Invoice")
    else -> KindStyle(Icons.Outlined.Notifications, ElectricCyan, "Reminder")
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val notifier: AppNotifier) : ViewModel() {
    val items: StateFlow<List<AppNotificationEntity>> =
        notifier.inbox.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unread: StateFlow<Int> =
        notifier.unreadCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun markRead(id: Int) = viewModelScope.launch { notifier.markRead(id) }
    fun markAllRead() = viewModelScope.launch { notifier.markAllRead() }
    fun delete(id: Int) = viewModelScope.launch { notifier.delete(id) }
    fun clearAll() = viewModelScope.launch { notifier.clearAll() }
}

// ---------------------------------------------------------------- Bell

/** Bell for top bars, with a red count of unread reminders. */
@Composable
fun NotificationBell(onClick: () -> Unit, viewModel: NotificationsViewModel = hiltViewModel()) {
    val unread by viewModel.unread.collectAsState()
    IconButton(onClick = onClick) {
        BadgedBox(badge = {
            if (unread > 0) Badge(containerColor = MkonDanger, contentColor = PureWhite) {
                Text(if (unread > 9) "9+" else unread.toString(), fontSize = 10.sp)
            }
        }) {
            Icon(
                if (unread > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                contentDescription = if (unread > 0) "Notifications, $unread unread" else "Notifications"
            )
        }
    }
}

// ---------------------------------------------------------------- Pop-up banner

/**
 * Slides reminders in from the top while the app is open. Each stays 6 seconds;
 * tap to open, swipe up or tap × to dismiss. Waits while [enabled] is false (app locked).
 */
@Composable
fun ReminderBannerHost(notifier: AppNotifier, enabled: Boolean, onOpen: (AppNotificationEntity) -> Unit) {
    var current by remember { mutableStateOf<AppNotificationEntity?>(null) }
    var visible by remember { mutableStateOf(false) }
    var dismissed by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        notifier.banners.collect { item ->
            current = item
            visible = true
            val shownFor = dismissed
            // Hold for 6 s unless the user dismisses it first.
            repeat(60) { if (dismissed == shownFor) delay(100) }
            visible = false
            delay(250) // let the exit animation finish before the next one
        }
    }

    fun dismiss() { dismissed++; visible = false }

    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        AnimatedVisibility(
            visible = visible && current != null,
            enter = slideInVertically(tween(260)) { -it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(180))
        ) {
            val item = current ?: return@AnimatedVisibility
            val style = kindStyle(item.kind)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceVariantDark,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, style.color.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .pointerInput(item.id) {
                        detectVerticalDragGestures { _, drag -> if (drag < -8f) dismiss() }
                    }
                    .clickable {
                        dismiss()
                        scope.launch { notifier.markRead(item.id) }
                        onOpen(item)
                    }
            ) {
                Row(
                    Modifier
                        .background(Brush.horizontalGradient(listOf(style.color.copy(alpha = 0.16f), Color.Transparent)))
                        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KindBadge(item.kind, 42)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(style.label.uppercase(), color = style.color, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(item.title, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.body, color = TechGray, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { dismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TechGray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun KindBadge(kind: String, size: Int) {
    val style = kindStyle(kind)
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(style.color.copy(alpha = 0.30f), style.color.copy(alpha = 0.10f)))),
        contentAlignment = Alignment.Center
    ) { Icon(style.icon, contentDescription = null, tint = style.color, modifier = Modifier.size((size * 0.5f).dp)) }
}

// ---------------------------------------------------------------- Inbox screen

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    onOpen: (AppNotificationEntity) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsState()
    val unread by viewModel.unread.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(title = "Notifications", showBackButton = true, onBackClick = onNavigateBack, actions = {
                if (unread > 0) TextButton(onClick = { viewModel.markAllRead() }) { Text("Mark all read", color = ElectricCyan) }
                if (items.isNotEmpty()) IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear all")
                }
            })
        }
    ) { padding ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "You're all caught up",
                    message = "Event reminders, deadlines and overdue invoices will show up here."
                )
            }
            return@Scaffold
        }
        val startOfToday = remember {
            Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        }
        val today = items.filter { it.createdAt >= startOfToday }
        val earlier = items.filter { it.createdAt < startOfToday }

        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (unread > 0) item {
                Text(
                    "$unread unread", color = TechGray, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
            if (today.isNotEmpty()) {
                item { SectionLabel("Today", Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
                items(today, key = { it.id }) { n ->
                    NotificationRow(n, onClick = { viewModel.markRead(n.id); onOpen(n) }, onDelete = { viewModel.delete(n.id) })
                }
            }
            if (earlier.isNotEmpty()) {
                item { SectionLabel("Earlier", Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
                items(earlier, key = { it.id }) { n ->
                    NotificationRow(n, onClick = { viewModel.markRead(n.id); onOpen(n) }, onDelete = { viewModel.delete(n.id) })
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDeleteDialog(
            title = "Clear all notifications?",
            message = "This empties the list. Your tasks, events and invoices aren't affected.",
            onConfirm = { viewModel.clearAll(); confirmClear = false },
            onDismiss = { confirmClear = false },
            confirmLabel = "Clear"
        )
    }
}

@Composable
private fun NotificationRow(item: AppNotificationEntity, onClick: () -> Unit, onDelete: () -> Unit) {
    val style = kindStyle(item.kind)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (!item.isRead) style.color.copy(alpha = 0.05f) else Color.Transparent)
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        KindBadge(item.kind, 40)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title, color = PureWhite, modifier = Modifier.weight(1f, fill = false),
                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (!item.isRead) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(style.color))
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(item.body, color = TechGray, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text("${style.label} · ${relativeTime(item.createdAt)}", color = style.color.copy(alpha = 0.8f), fontSize = 11.sp)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = TechGray, modifier = Modifier.size(18.dp))
        }
    }
    HorizontalDivider(color = SurfaceVariantDark, modifier = Modifier.padding(start = 74.dp))
}

private fun relativeTime(t: Long): String {
    val diff = System.currentTimeMillis() - t
    return when {
        diff < 60_000 -> "just now"
        diff < 3_600_000 -> "${diff / 60_000} min ago"
        diff < 86_400_000 -> "${diff / 3_600_000} h ago"
        diff < 7 * 86_400_000L -> SimpleDateFormat("EEE h:mm a", Locale.getDefault()).format(Date(t))
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(t))
    }
}

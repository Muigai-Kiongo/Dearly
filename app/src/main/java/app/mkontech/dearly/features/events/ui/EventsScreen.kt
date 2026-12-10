package app.mkontech.dearly.features.events.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.domain.model.Event
import app.mkontech.dearly.core.ui.components.*
import app.mkontech.dearly.core.ui.form.ChoiceToggle
import app.mkontech.dearly.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.*

private val EventColor = ElectricCyan
private val TaskColor = VibrantAmber
private val DoneColor = MkonNeonGreen
private val HourHeight = 60.dp

/**
 * Calendar with Day, Week and Month views (Google Calendar style), plus a
 * Today button. Tasks show alongside events.
 */
@Composable
fun EventsScreen(
    onAddEventClick: () -> Unit,
    onAddTaskClick: () -> Unit,
    onEventClick: (Int) -> Unit,
    onTaskClick: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: EventsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var addMenu by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Event?>(null) }

    pendingDelete?.let { e ->
        ConfirmDeleteDialog(
            title = "Delete ${e.title}?",
            message = "It's removed from Dearly and from Google Calendar if synced.",
            onConfirm = { viewModel.deleteEvent(e) },
            onDismiss = { pendingDelete = null }
        )
    }

    val rowActions = AgendaActions(
        onEventClick = onEventClick,
        onTaskClick = onTaskClick,
        onToggleTask = viewModel::toggleTaskDone,
        onDeleteEvent = { pendingDelete = it }
    )

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "Calendar",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    val isToday = state.selected == LocalDate.now()
                    OutlinedButton(
                        onClick = viewModel::goToday,
                        enabled = !isToday,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isToday) SurfaceVariantDark else ElectricCyan),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (isToday) TechGray else ElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Today", color = if (isToday) TechGray else ElectricCyan)
                    }
                    Spacer(Modifier.width(8.dp))
                }
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { addMenu = true }, containerColor = ElectricCyan, contentColor = ObsidianBlack, shape = CircleShape) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
                ActionMenu(
                    expanded = addMenu,
                    onDismiss = { addMenu = false },
                    actions = listOf(
                        MenuAction("New event", Icons.Default.Event, onClick = onAddEventClick),
                        MenuAction("New task", Icons.Default.AddTask, onClick = onAddTaskClick)
                    )
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // View switcher + period navigation
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ChoiceToggle(
                    options = CalendarMode.entries,
                    selected = state.mode,
                    label = { it.label },
                    onSelect = viewModel::setMode,
                    icon = {
                        when (it) {
                            CalendarMode.DAY -> Icons.Default.ViewDay
                            CalendarMode.WEEK -> Icons.Default.ViewWeek
                            CalendarMode.MONTH -> Icons.Default.CalendarMonth
                        }
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.step(false) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous", tint = PureWhite)
                    }
                    Text(
                        periodTitle(state.mode, state.selected),
                        color = PureWhite,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.step(true) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = PureWhite)
                    }
                }
                FilterChipRow(AgendaFilter.entries, state.filter, { it.label }, viewModel::setFilter)
            }

            AnimatedContent(targetState = state.mode, label = "mode", modifier = Modifier.weight(1f)) { mode ->
                when (mode) {
                    CalendarMode.DAY -> DayView(state, viewModel::select, rowActions)
                    CalendarMode.WEEK -> WeekView(state, viewModel::select, rowActions)
                    CalendarMode.MONTH -> MonthView(state, viewModel::select, rowActions)
                }
            }
        }
    }
}

private data class AgendaActions(
    val onEventClick: (Int) -> Unit,
    val onTaskClick: (Int) -> Unit,
    val onToggleTask: (AgendaItem.TaskItem) -> Unit,
    val onDeleteEvent: (Event) -> Unit
)

// ------------------------------------------------------------------ Day view

@Composable
private fun DayView(state: CalendarUiState, onSelect: (LocalDate) -> Unit, actions: AgendaActions) {
    val items = state.itemsForSelected
    val tasks = items.filterIsInstance<AgendaItem.TaskItem>()
    val events = items.filterIsInstance<AgendaItem.EventItem>()
    val scroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current

    // Open the timeline near the first event (or 8am).
    LaunchedEffect(state.selected) {
        val firstHour = events.minOfOrNull { hourOf(it.event.startTime) } ?: 8
        scroll.scrollTo(with(density) { (HourHeight * (firstHour - 1).coerceAtLeast(0)).roundToPx() })
    }

    Column {
        WeekStrip(state, onSelect)
        if (tasks.isNotEmpty()) {
            SectionLabel("Tasks", trailing = { Text("${tasks.size}", color = TechGray) })
            tasks.forEach { AgendaRow(it, actions, compact = true) }
        }
        if (events.isEmpty() && tasks.isEmpty()) {
            EmptyState(Icons.Default.WbSunny, "Nothing planned", "Your ${friendly(state.selected).lowercase()} is free.")
        } else {
            SectionLabel("Schedule")
            Box(Modifier.fillMaxWidth().verticalScroll(scroll)) {
                HourGrid()
                EventBlocks(events, actions)
                if (state.selected == LocalDate.now()) NowLine()
            }
        }
    }
}

@Composable
private fun HourGrid() {
    Column {
        for (h in 0..23) {
            Row(Modifier.height(HourHeight).fillMaxWidth()) {
                Text(
                    String.format(Locale.getDefault(), "%02d:00", h),
                    color = TechGray,
                    fontSize = 11.sp,
                    modifier = Modifier.width(56.dp).padding(start = 12.dp)
                )
                HorizontalDivider(color = SurfaceVariantDark, thickness = 0.5.dp, modifier = Modifier.padding(top = 7.dp))
            }
        }
    }
}

/** Events placed by time; overlapping events share the width in lanes. */
@Composable
private fun EventBlocks(events: List<AgendaItem.EventItem>, actions: AgendaActions) {
    val lanes = remember(events) { assignLanes(events.map { it.event }) }
    val laneCount = (lanes.values.maxOrNull() ?: 0) + 1
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 60.dp, end = 12.dp).height(HourHeight * 24)) {
        val laneWidth = maxWidth / laneCount
        events.forEach { item ->
            val e = item.event
            val startMin = minuteOfDay(e.startTime)
            val duration = ((e.endTime - e.startTime) / 60_000L).toInt().coerceIn(20, 24 * 60 - startMin)
            val lane = lanes[e.id] ?: 0
            Column(
                Modifier
                    .offset(x = laneWidth * lane, y = HourHeight * (startMin / 60f) + 8.dp)
                    .width(laneWidth - 4.dp)
                    .height(HourHeight * (duration / 60f) - 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EventColor.copy(alpha = 0.22f))
                    .border(width = 0.dp, color = Color.Transparent, shape = RoundedCornerShape(10.dp))
                    .clickable { actions.onEventClick(e.id) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(e.title, color = PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${time(e.startTime)} – ${time(e.endTime)}", color = PureWhite.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1)
                e.location?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = PureWhite.copy(alpha = 0.6f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun NowLine() {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(60_000); now = LocalTime.now() } }
    val y = HourHeight * (now.hour + now.minute / 60f) + 8.dp
    Row(Modifier.offset(y = y - 4.dp).padding(start = 54.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(MkonDanger))
        HorizontalDivider(color = MkonDanger, thickness = 1.5.dp)
    }
}

private fun assignLanes(events: List<Event>): Map<Int, Int> {
    val laneEnds = mutableListOf<Long>()
    val result = mutableMapOf<Int, Int>()
    events.sortedBy { it.startTime }.forEach { e ->
        val lane = laneEnds.indexOfFirst { it <= e.startTime }.takeIf { it >= 0 } ?: laneEnds.size.also { laneEnds.add(0L) }
        laneEnds[lane] = maxOf(e.endTime, e.startTime + 20 * 60_000L)
        result[e.id] = lane
    }
    return result
}

// ------------------------------------------------------------------ Week view

@Composable
private fun WeekView(state: CalendarUiState, onSelect: (LocalDate) -> Unit, actions: AgendaActions) {
    val week = state.days.keys.sorted()
    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
        item { WeekStrip(state, onSelect) }
        week.forEach { day ->
            val items = state.days[day].orEmpty()
            item(key = "d$day") { DayHeader(day, items.size, highlighted = day == state.selected) { onSelect(day) } }
            if (items.isEmpty()) {
                item(key = "e$day") {
                    Text("Free", color = TechGray, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 74.dp, bottom = 8.dp))
                }
            } else {
                items(items, key = { "${day}_${it.id}" }) { AgendaRow(it, actions) }
            }
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate, count: Int, highlighted: Boolean, onClick: () -> Unit) {
    val today = day == LocalDate.now()
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(), color = if (today) ElectricCyan else TechGray, fontSize = 11.sp)
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(if (today) ElectricCyan else if (highlighted) SurfaceVariantDark else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text("${day.dayOfMonth}", color = if (today) ObsidianBlack else PureWhite, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(friendly(day), color = PureWhite, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (count > 0) StatusPill("$count", ElectricCyan)
    }
}

// ------------------------------------------------------------------ Month view

@Composable
private fun MonthView(state: CalendarUiState, onSelect: (LocalDate) -> Unit, actions: AgendaActions) {
    val days = state.days.keys.sorted()
    val month = state.selected.month
    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Column(Modifier.padding(horizontal = 8.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    DayOfWeek.entries.forEach {
                        Text(
                            it.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            color = TechGray, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            MonthCell(
                                day = day,
                                items = state.days[day].orEmpty(),
                                inMonth = day.month == month,
                                selected = day == state.selected,
                                modifier = Modifier.weight(1f)
                            ) { onSelect(day) }
                        }
                    }
                }
            }
        }
        item { SectionLabel(friendly(state.selected), trailing = { Text("${state.itemsForSelected.size}", color = TechGray) }) }
        if (state.itemsForSelected.isEmpty()) {
            item { Text("Nothing planned.", color = TechGray, modifier = Modifier.padding(start = 16.dp, top = 4.dp)) }
        } else {
            items(state.itemsForSelected, key = { it.id }) { AgendaRow(it, actions) }
        }
    }
}

@Composable
private fun MonthCell(day: LocalDate, items: List<AgendaItem>, inMonth: Boolean, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val today = day == LocalDate.now()
    Column(
        modifier
            .height(64.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ElectricCyan.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (today) ElectricCyan else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${day.dayOfMonth}",
                color = when {
                    today -> ObsidianBlack
                    !inMonth -> TechGray.copy(alpha = 0.4f)
                    else -> PureWhite
                },
                fontSize = 13.sp,
                fontWeight = if (today || selected) FontWeight.Bold else FontWeight.Normal
            )
        }
        Spacer(Modifier.height(4.dp))
        // Up to two tiny bars, then "+n".
        items.take(2).forEach { item ->
            Box(
                Modifier.padding(horizontal = 4.dp, vertical = 1.dp).fillMaxWidth().height(4.dp).clip(CircleShape)
                    .background(itemColor(item).copy(alpha = if (inMonth) 1f else 0.4f))
            )
        }
        if (items.size > 2) Text("+${items.size - 2}", color = TechGray, fontSize = 9.sp)
    }
}

// ------------------------------------------------------------------ Shared pieces

/** Seven day bubbles with dots for busy days. */
@Composable
private fun WeekStrip(state: CalendarUiState, onSelect: (LocalDate) -> Unit) {
    val monday = state.selected.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        (0L..6L).map { monday.plusDays(it) }.forEach { day ->
            val sel = day == state.selected
            val today = day == LocalDate.now()
            val count = state.days[day]?.size ?: 0
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (sel) ElectricCyan else Color.Transparent)
                    .clickable { onSelect(day) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    fontSize = 11.sp,
                    color = if (sel) ObsidianBlack else if (today) ElectricCyan else TechGray
                )
                Text(
                    "${day.dayOfMonth}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = if (sel) ObsidianBlack else if (today) ElectricCyan else PureWhite
                )
                Box(
                    Modifier.size(5.dp).clip(CircleShape)
                        .background(if (count == 0) Color.Transparent else if (sel) ObsidianBlack else ElectricCyan)
                )
            }
        }
    }
}

/** One event or task in a list: colour bar, time, title, quick tick for tasks. */
@Composable
private fun AgendaRow(item: AgendaItem, actions: AgendaActions, compact: Boolean = false) {
    var menu by remember { mutableStateOf(false) }
    val color = itemColor(item)
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    when (item) {
                        is AgendaItem.EventItem -> actions.onEventClick(item.event.id)
                        is AgendaItem.TaskItem -> actions.onTaskClick(item.task.id)
                    }
                }
                .padding(start = 16.dp, end = 4.dp, top = if (compact) 4.dp else 6.dp, bottom = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time column
            Text(
                when (item) {
                    is AgendaItem.EventItem -> time(item.event.startTime)
                    is AgendaItem.TaskItem -> if (item.isDueOnly) "DUE" else "ALL DAY"
                },
                color = TechGray, fontSize = 11.sp, modifier = Modifier.width(48.dp)
            )
            Spacer(Modifier.width(10.dp))
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.12f)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(4.dp).height(32.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val done = item is AgendaItem.TaskItem && item.isDone
                    Text(
                        item.title,
                        color = if (done) TechGray else PureWhite,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    val sub = when (item) {
                        is AgendaItem.EventItem -> listOfNotNull(
                            "${time(item.event.startTime)} – ${time(item.event.endTime)}",
                            item.event.location?.takeIf { it.isNotBlank() },
                            item.event.clients.firstOrNull()?.name
                        ).joinToString(" · ")
                        is AgendaItem.TaskItem -> item.task.clients.firstOrNull()?.name ?: "Personal task"
                    }
                    Text(sub, color = TechGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                when (item) {
                    is AgendaItem.TaskItem -> IconButton(onClick = { actions.onToggleTask(item) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (item.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (item.isDone) "Mark as to do" else "Mark done",
                            tint = if (item.isDone) DoneColor else TaskColor
                        )
                    }
                    is AgendaItem.EventItem -> if (item.event.isFromGoogle) {
                        Icon(Icons.Default.Cloud, contentDescription = "From Google Calendar", tint = TechGray, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (item is AgendaItem.EventItem) {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = TechGray) }
            } else {
                Spacer(Modifier.width(48.dp))
            }
        }
        if (item is AgendaItem.EventItem) {
            Box(Modifier.align(Alignment.TopEnd)) {
                ActionMenu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    actions = listOf(
                        editAction { actions.onEventClick(item.event.id) },
                        deleteAction { actions.onDeleteEvent(item.event) }
                    )
                )
            }
        }
    }
}

private fun itemColor(item: AgendaItem): Color = when (item) {
    is AgendaItem.EventItem -> EventColor
    is AgendaItem.TaskItem -> if (item.isDone) DoneColor else TaskColor
}

private fun zoned(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
private fun hourOf(millis: Long) = zoned(millis).hour
private fun minuteOfDay(millis: Long) = zoned(millis).let { it.hour * 60 + it.minute }
private fun time(millis: Long): String = zoned(millis).format(DateTimeFormatter.ofPattern("HH:mm"))

private fun friendly(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    }
}

private fun periodTitle(mode: CalendarMode, day: LocalDate): String = when (mode) {
    CalendarMode.DAY -> friendly(day).let { if (it == "Today" || it == "Tomorrow" || it == "Yesterday") "$it · ${day.format(DateTimeFormatter.ofPattern("d MMM"))}" else it }
    CalendarMode.WEEK -> {
        val mon = day.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sun = mon.plusDays(6)
        if (mon.month == sun.month) "${mon.dayOfMonth} – ${sun.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}"
        else "${mon.format(DateTimeFormatter.ofPattern("d MMM"))} – ${sun.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}"
    }
    CalendarMode.MONTH -> day.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
}

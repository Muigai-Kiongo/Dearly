package tech.mkon.dearly.features.events.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.mkon.dearly.core.ui.components.DearlyTopAppBar
import tech.mkon.dearly.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

@Composable
fun EventsScreen(
    viewModel: EventsViewModel = hiltViewModel(),
    onAddEventClick: () -> Unit,
    onEventClick: (Int) -> Unit,
    onTaskClick: (Int) -> Unit
) {
    val agendaByDay by viewModel.agendaByDay.collectAsStateWithLifecycle()
    val expandedDays by viewModel.expandedDays.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            DearlyTopAppBar(
                title = "7-DAY AGENDA",
                showBackButton = false
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddEventClick,
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event")
            }
        },
        containerColor = ObsidianBlack
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            val sortedDays = agendaByDay.keys.sorted()
            
            items(sortedDays) { date ->
                val items = agendaByDay[date] ?: emptyList()
                val isExpanded = expandedDays.contains(date)
                
                AgendaDaySection(
                    date = date,
                    items = items,
                    isExpanded = isExpanded,
                    onHeaderClick = { viewModel.toggleDayExpansion(date) },
                    onItemClick = { agendaItem ->
                        when (agendaItem) {
                            is AgendaItem.EventItem -> onEventClick(agendaItem.event.id)
                            is AgendaItem.TaskItem -> onTaskClick(agendaItem.task.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun AgendaDaySection(
    date: LocalDate,
    items: List<AgendaItem>,
    isExpanded: Boolean,
    onHeaderClick: () -> Unit,
    onItemClick: (AgendaItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceDark)
                .clickable { onHeaderClick() }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val formatter = DateTimeFormatter.ofPattern("EEEE, MMM dd", Locale.getDefault())
            val headerText = when (date) {
                LocalDate.now() -> "Today"
                LocalDate.now().plusDays(1) -> "Tomorrow"
                else -> date.format(formatter)
            }

            Text(
                text = headerText,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            
            if (items.isNotEmpty()) {
                Text(
                    text = "${items.size} items",
                    style = MaterialTheme.typography.bodySmall,
                    color = TechGray,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = TechGray
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .padding(top = 8.dp, start = 8.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { item ->
                    AgendaCard(item = item, onClick = { onItemClick(item) })
                }
            }
        }
    }
}

@Composable
fun AgendaCard(
    item: AgendaItem,
    onClick: () -> Unit
) {
    val borderColor = when (item) {
        is AgendaItem.TaskItem -> ElectricCyan
        is AgendaItem.EventItem -> MkonWarning
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = SurfaceDark.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Left Border Accent
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(borderColor)
            )

            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val label = when (item) {
                        is AgendaItem.TaskItem -> "TASK"
                        is AgendaItem.EventItem -> "EVENT"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = borderColor,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (item is AgendaItem.EventItem) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
                        val startTime = java.time.Instant.ofEpochMilli(item.event.startTime)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(timeFormatter)
                        val endTime = java.time.Instant.ofEpochMilli(item.event.endTime)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(timeFormatter)
                        
                        Text(
                            text = "$startTime - $endTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = TechGray
                        )
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )

                when (item) {
                    is AgendaItem.TaskItem -> {
                        item.task.clients.firstOrNull()?.let { client ->
                            Text(
                                text = "Client: ${client.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TechGray
                            )
                        }
                    }
                    is AgendaItem.EventItem -> {
                        item.event.location?.let { loc ->
                            if (loc.isNotBlank()) {
                                Text(
                                    text = loc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TechGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

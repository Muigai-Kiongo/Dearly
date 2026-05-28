package com.mkon.dearly.features.events.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mkon.dearly.ui.theme.ElectricCyan
import com.mkon.dearly.ui.theme.ObsidianBlack
import com.mkon.dearly.ui.theme.PureWhite
import com.mkon.dearly.ui.theme.SurfaceDark
import com.mkon.dearly.ui.theme.TechGray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    viewModel: EventsViewModel = hiltViewModel(),
    onAddEventClick: () -> Unit,
    onEventClick: (Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Itinerary / Events", 
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack,
                    titleContentColor = PureWhite
                )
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
                .padding(horizontal = 16.dp)
        ) {
            uiState.groupedEvents.forEach { (dateHeader, events) ->
                item {
                    Text(
                        text = dateHeader,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                itemsIndexed(events) { index, eventItem ->
                    TimelineEventItem(
                        eventItem = eventItem,
                        isLast = index == events.size - 1,
                        onClick = { onEventClick(eventItem.event.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineEventItem(
    eventItem: EventItemUiState,
    isLast: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp) // Fixed height for vertical line consistency
    ) {
        // Left-side: Timeline Node and Line
        Box(
            modifier = Modifier
                .width(40.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Connecting Line
            if (!isLast) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = TechGray.copy(alpha = 0.3f),
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            } else {
                // If it's the last one, still draw a partial line or handle as needed
                // For a continuous look across headers, we might need more logic, 
                // but for now, let's just draw half line
                 Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = TechGray.copy(alpha = 0.3f),
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, 24.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Timeline Node (Circle)
            Canvas(modifier = Modifier
                .size(12.dp)
                .padding(top = 8.dp)
            ) {
                drawCircle(
                    color = ElectricCyan,
                    radius = 6.dp.toPx(),
                    center = Offset(size.width / 2, 8.dp.toPx())
                )
            }
        }

        // Right-side: Card content
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 12.dp),
            onClick = onClick,
            color = SurfaceDark,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
                    val startTime = timeFormatter.format(Date(eventItem.event.startTime))
                    val endTime = timeFormatter.format(Date(eventItem.event.endTime))
                    
                    Text(
                        text = "$startTime - $endTime",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )

                    if (eventItem.event.repeatFrequency != com.mkon.dearly.core.domain.model.RepeatFrequency.NONE) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Repeating",
                            tint = ElectricCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    
                    if (eventItem.event.reminderMinutesBefore != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Reminder set",
                            tint = ElectricCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = eventItem.event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                eventItem.client?.let { client ->
                    Text(
                        text = client.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = TechGray
                    )
                }
            }
        }
    }
}

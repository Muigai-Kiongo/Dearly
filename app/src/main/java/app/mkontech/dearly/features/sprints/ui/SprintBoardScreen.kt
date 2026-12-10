package app.mkontech.dearly.features.sprints.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.features.dashboard.ui.StatusChip
import app.mkontech.dearly.features.dashboard.ui.TaskAgendaItem

@Composable
fun SprintBoardScreenRoot(
    viewModel: SprintBoardViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SprintBoardScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SprintBoardScreen(
    state: SprintBoardState,
    onEvent: (SprintBoardEvent) -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = Color(0xFF0A0A0A),
        topBar = {
            DearlyTopAppBar(
                title = "SPRINT BOARD",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    if (state.activeSprint != null) {
                        TextButton(onClick = { onEvent(SprintBoardEvent.OnFinishSprint) }) {
                            Text("FINISH", color = Color(0xFF00FF66))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.activeSprint == null) {
                EmptySprintState()
            } else {
                SprintBoardContent(
                    state = state,
                    onEvent = onEvent
                )
            }
        }
    }
}

@Composable
fun SprintBoardContent(
    state: SprintBoardState,
    onEvent: (SprintBoardEvent) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = state.activeSprint?.name ?: "",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            modifier = Modifier.padding(16.dp),
            fontWeight = FontWeight.Bold
        )

        Row(modifier = Modifier.fillMaxSize()) {
            // Backlog Column
            Column(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF141414))) {
                Text(
                    "BACKLOG",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray,
                    modifier = Modifier.padding(16.dp)
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.backlogTasks) { task ->
                        BacklogTaskItem(task = task, onAssign = { 
                            onEvent(SprintBoardEvent.OnAssignToSprint(task.id, state.activeSprint?.id))
                        })
                    }
                }
            }

            // Active Sprint Column
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    "ACTIVE SPRINT",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF00F0FF),
                    modifier = Modifier.padding(16.dp)
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.sprintTasks) { task ->
                        TaskAgendaItem(
                            task = task,
                            onStatusChange = { newStatus ->
                                onEvent(SprintBoardEvent.OnTaskStatusChange(task.id, newStatus))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BacklogTaskItem(task: Task, onAssign: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF1A1A1A))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onAssign) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Assign", tint = Color(0xFF00F0FF))
            }
        }
    }
}

@Composable
fun EmptySprintState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No active sprint", color = Color.Gray)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { /* TODO: Show Create Sprint Dialog */ },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00F0FF), contentColor = Color.Black)
            ) {
                Text("CREATE SPRINT")
            }
        }
    }
}
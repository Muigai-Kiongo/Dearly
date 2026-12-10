package app.mkontech.dearly.features.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.mkontech.dearly.core.domain.model.TaskStatus
import app.mkontech.dearly.ui.theme.*

/** Tappable task-status label (used on the sprint board). */
@Composable
fun StatusChip(status: TaskStatus, onClick: () -> Unit) {
    val color = when (status) {
        TaskStatus.BACKLOG -> TechGray
        TaskStatus.TODO -> PureWhite
        TaskStatus.IN_PROGRESS -> ElectricCyan
        TaskStatus.REVIEW -> MkonWarning
        TaskStatus.DONE -> MkonSuccess
    }
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = status.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Sprint-board task row: title, client and a status chip that cycles on tap. */
@Composable
fun TaskAgendaItem(task: app.mkontech.dearly.core.domain.model.Task, onStatusChange: (TaskStatus) -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        app.mkontech.dearly.core.ui.components.Avatar(task.clients.firstOrNull()?.name ?: task.title, 36.dp)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 12.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(task.title, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(task.clients.firstOrNull()?.name ?: "Personal", color = TechGray, style = MaterialTheme.typography.bodySmall)
        }
        StatusChip(task.status) {
            val all = TaskStatus.entries
            onStatusChange(all[(all.indexOf(task.status) + 1) % all.size])
        }
    }
}
